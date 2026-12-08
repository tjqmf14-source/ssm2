package com.ssm.app;

import android.Manifest;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.provider.CalendarContract.Calendars;
import android.provider.CalendarContract.Events;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

public final class CalendarSync {
    public static final String TARGET_GOOGLE = "calendar_google";
    public static final String TARGET_SAMSUNG = "calendar_samsung";
    private static final String MARKER_HEADER = "씀 가계부 2.0\ntransaction_id=";

    private CalendarSync() {}

    public static boolean hasPermission(Context context) {
        return context.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
                && context.checkSelfPermission(Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED;
    }

    public static List<CalendarItem> listWritableCalendars(Context context) {
        List<CalendarItem> calendars = new ArrayList<>();
        if (!hasPermission(context)) return calendars;
        String[] projection = {Calendars._ID, Calendars.CALENDAR_DISPLAY_NAME,
                Calendars.ACCOUNT_NAME, Calendars.ACCOUNT_TYPE, Calendars.NAME};
        try (Cursor cursor = context.getContentResolver().query(Calendars.CONTENT_URI, projection,
                Calendars.CALENDAR_ACCESS_LEVEL + ">=?",
                new String[]{String.valueOf(Calendars.CAL_ACCESS_CONTRIBUTOR)},
                Calendars.IS_PRIMARY + " DESC, " + Calendars.CALENDAR_DISPLAY_NAME + " COLLATE NOCASE ASC")) {
            if (cursor == null) return calendars;
            while (cursor.moveToNext()) {
                calendars.add(new CalendarItem(cursor.getLong(0), cursor.getString(1), cursor.getString(2),
                        cursor.getString(3), cursor.getString(4)));
            }
        }
        return calendars;
    }

    public static CalendarItem validateConnection(Context context) {
        if (!hasPermission(context)) throw new IllegalStateException("캘린더 읽기 및 쓰기 권한을 허용해 주세요.");
        CalendarItem calendar = writableCalendar(context, IntegrationSettings.calendarId(context));
        if (calendar == null || !calendar.identity.equals(IntegrationSettings.calendarIdentity(context))) {
            throw new IllegalStateException("쓰기 가능한 캘린더를 다시 선택해 주세요.");
        }
        return calendar;
    }

    static CalendarItem writableCalendar(Context context, long calendarId) {
        for (CalendarItem item : listWritableCalendars(context)) {
            if (item.id == calendarId) return item;
        }
        return null;
    }

    static String upsertTransactionEvent(Context context, Transaction transaction, String remoteId)
            throws IOException, InterruptedException {
        long calendarId = validateConnection(context).id;
        ContentResolver resolver = context.getContentResolver();
        OwnedEvent existing = ownedEvent(resolver, calendarId, transaction.transactionId, remoteId);
        checkInterrupted();

        ContentValues values = new ContentValues();
        values.put(Events.TITLE, String.format(Locale.KOREA, "%,d원 · %s",
                transaction.amount, SyncCoordinator.normalizedField(transaction.merchant, 180)));
        values.put(Events.DESCRIPTION, transactionDescription(transaction));
        values.put(Events.DTSTART, transaction.occurredAt);
        values.put(Events.DTEND, transaction.occurredAt + 5 * 60_000L);
        values.put(Events.EVENT_TIMEZONE, TimeZone.getDefault().getID());

        if (existing != null) {
            if (resolver.update(Events.CONTENT_URI, values, OwnedEvent.SELECTION, existing.args()) == 0) {
                throw new IOException("캘린더 일정이 동기화 중에 변경됐습니다.");
            }
            return existing.id;
        }

        values.put(Events.CALENDAR_ID, calendarId);
        android.net.Uri inserted = resolver.insert(Events.CONTENT_URI, values);
        if (inserted == null) throw new IOException("캘린더 일정을 만들 수 없습니다.");
        return Long.toString(android.content.ContentUris.parseId(inserted));
    }

    static void deleteTransactionEvent(Context context, String transactionId, String remoteId)
            throws IOException, InterruptedException {
        long calendarId = validateConnection(context).id;
        ContentResolver resolver = context.getContentResolver();
        OwnedEvent existing = ownedEvent(resolver, calendarId, transactionId, remoteId);
        if (existing == null) return;
        checkInterrupted();
        if (resolver.delete(Events.CONTENT_URI, OwnedEvent.SELECTION, existing.args()) == 0) {
            throw new IOException("캘린더 일정이 삭제 중에 변경됐습니다.");
        }
    }

    static String transactionDescription(Transaction transaction) {
        return MARKER_HEADER + transaction.transactionId
                + "\n카테고리=" + SyncCoordinator.normalizedField(transaction.category, 120)
                + "\n결제수단=" + SyncCoordinator.normalizedField(transaction.paymentMethod, 120);
    }

    static boolean hasTransactionMarker(String transactionId, String description) {
        String marker = MARKER_HEADER + transactionId;
        return description != null && (description.equals(marker) || description.startsWith(marker + "\n"));
    }

    private static OwnedEvent ownedEvent(ContentResolver resolver, long calendarId, String transactionId,
                                         String remoteId) throws IOException, InterruptedException {
        checkInterrupted();
        String selection = Events.CALENDAR_ID + "=? AND " + Events.DELETED + "=0";
        if (remoteId != null && remoteId.matches("[0-9]+")) {
            OwnedEvent saved = selectOwnedEvent(resolver, calendarId, transactionId,
                    Events._ID + "=? AND " + selection, new String[]{remoteId, Long.toString(calendarId)});
            if (saved != null) return saved;
        }
        return selectOwnedEvent(resolver, calendarId, transactionId, selection + " AND " + Events.DESCRIPTION + " LIKE ?",
                new String[]{Long.toString(calendarId), MARKER_HEADER + transactionId + "%"});
    }

    private static OwnedEvent selectOwnedEvent(ContentResolver resolver, long calendarId, String transactionId,
                                                String selection, String[] arguments)
            throws IOException, InterruptedException {
        checkInterrupted();
        String[] projection = {Events._ID, Events.DESCRIPTION};
        try (Cursor cursor = resolver.query(Events.CONTENT_URI, projection, selection, arguments, Events._ID)) {
            if (cursor == null) throw new IOException("캘린더 일정을 확인할 수 없습니다.");
            while (cursor.moveToNext()) {
                String description = cursor.getString(1);
                if (hasTransactionMarker(transactionId, description)) {
                    return new OwnedEvent(cursor.getString(0), calendarId, description);
                }
            }
            return null;
        }
    }

    private static void checkInterrupted() throws InterruptedException {
        if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
    }

    private static final class OwnedEvent {
        static final String SELECTION = Events._ID + "=? AND " + Events.CALENDAR_ID + "=? AND "
                + Events.DESCRIPTION + "=? AND " + Events.DELETED + "=0";
        final String id;
        final long calendarId;
        final String description;

        OwnedEvent(String id, long calendarId, String description) {
            this.id = id;
            this.calendarId = calendarId;
            this.description = description;
        }

        String[] args() { return new String[]{id, Long.toString(calendarId), description}; }
    }

    public static final class CalendarItem {
        public final long id;
        public final String displayName;
        public final String accountName;
        public final String accountType;
        final String identity;

        CalendarItem(long id, String displayName, String accountName, String accountType, String providerName) {
            this.id = id;
            this.displayName = displayName == null ? "" : displayName;
            this.accountName = accountName == null ? "" : accountName;
            this.accountType = accountType == null ? "" : accountType;
            this.identity = this.accountType + "\n" + this.accountName + "\n" + providerName;
        }
    }
}
