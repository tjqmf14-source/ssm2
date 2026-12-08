package com.ssm.app;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

public final class IntegrationSettings {
    private static final String PREFS = "integration_settings";
    private static final String CALENDAR_ID = "calendar_id";
    private static final String CALENDAR_IDENTITY = "calendar_identity";
    private static final String NOTION_SOURCE = "notion_data_source";

    private IntegrationSettings() {}

    public static List<String> targets(Context context) {
        List<String> targets = new ArrayList<>(2);
        if (calendarId(context) >= 0) targets.add(CalendarSync.TARGET_GOOGLE);
        if (notionDataSource(context) != null) targets.add(NotionSync.TARGET);
        return targets;
    }

    public static long calendarId(Context context) {
        return prefs(context).getLong(CALENDAR_ID, -1L);
    }

    static String calendarIdentity(Context context) {
        return prefs(context).getString(CALENDAR_IDENTITY, null);
    }

    public static String notionDataSource(Context context) {
        return prefs(context).getString(NOTION_SOURCE, null);
    }

    public static void setCalendar(Context context, long id) {
        setCalendar(context, id, false);
    }

    public static void setCalendar(Context context, long id, boolean includeHistory) {
        synchronized (TransactionRepository.SYNC_LOCK) {
            CalendarSync.CalendarItem calendar = CalendarSync.writableCalendar(context, id);
            if (calendar == null) throw new IllegalArgumentException("쓰기 가능한 캘린더를 선택해 주세요.");
            boolean same = id == calendarId(context) && calendar.identity.equals(calendarIdentity(context));
            if (!same) {
                requireCommit(clearDiagnostics(prefs(context).edit(), CalendarSync.TARGET_GOOGLE)
                        .remove(CALENDAR_ID).remove(CALENDAR_IDENTITY));
            }
            reconfigure(context, CalendarSync.TARGET_GOOGLE, includeHistory, same);
            requireCommit(prefs(context).edit().putLong(CALENDAR_ID, id).putString(CALENDAR_IDENTITY, calendar.identity));
        }
        SyncCoordinator.schedule(context);
    }

    public static void disconnectCalendar(Context context) {
        synchronized (TransactionRepository.SYNC_LOCK) {
            requireCommit(clearDiagnostics(prefs(context).edit(), CalendarSync.TARGET_GOOGLE)
                    .remove(CALENDAR_ID).remove(CALENDAR_IDENTITY));
        }
        SyncCoordinator.schedule(context);
    }

    public static void setNotion(Context context, String dataSourceId) throws Exception {
        setNotion(context, dataSourceId, false);
    }

    public static void setNotion(Context context, String dataSourceId, boolean includeHistory) throws Exception {
        setNotion(context, null, dataSourceId, includeHistory);
    }

    public static void setNotion(Context context, String token, String dataSourceId, boolean includeHistory)
            throws Exception {
        String sourceId = NotionSync.normalizeId(dataSourceId);
        synchronized (TransactionRepository.SYNC_LOCK) {
            String previousToken = SecretStore.getNotionToken(context);
            String chosenToken = token == null ? previousToken : token.trim();
            if (chosenToken == null || chosenToken.isEmpty()) {
                throw new IllegalArgumentException("Notion 연동 토큰을 입력해 주세요.");
            }
            boolean same = sourceId.equals(notionDataSource(context));
            if (!same) {
                requireCommit(clearDiagnostics(prefs(context).edit(), NotionSync.TARGET).remove(NOTION_SOURCE));
            }
            if (!chosenToken.equals(previousToken)) SecretStore.saveNotionToken(context, chosenToken);
            reconfigure(context, NotionSync.TARGET, includeHistory, same);
            requireCommit(prefs(context).edit().putString(NOTION_SOURCE, sourceId));
        }
        SyncCoordinator.schedule(context);
    }

    public static void disconnectNotion(Context context) throws Exception {
        try {
            synchronized (TransactionRepository.SYNC_LOCK) {
                requireCommit(clearDiagnostics(prefs(context).edit(), NotionSync.TARGET).remove(NOTION_SOURCE));
                SecretStore.clearNotionToken(context);
            }
        } finally {
            SyncCoordinator.schedule(context);
        }
    }

    public static Diagnostics diagnostics(Context context, String target) {
        SharedPreferences preferences = prefs(context);
        return new Diagnostics(preferences.getLong(target + "_success_at", 0L),
                preferences.getLong(target + "_error_at", 0L), preferences.getString(target + "_error", null));
    }

    static long nextAttemptAt(Context context, String target) {
        return prefs(context).getLong(target + "_next_attempt_at", 0L);
    }

    static void clearBackoff(Context context, String target) {
        prefs(context).edit().remove(target + "_next_attempt_at").apply();
    }

    static void recordSuccess(Context context, String target) {
        clearDiagnostics(prefs(context).edit(), target)
                .putLong(target + "_success_at", System.currentTimeMillis()).apply();
    }

    static void recordError(Context context, String target, String message, long nextAttemptAt) {
        prefs(context).edit().putLong(target + "_error_at", System.currentTimeMillis())
                .putString(target + "_error", message).putLong(target + "_next_attempt_at", nextAttemptAt).apply();
    }

    private static SharedPreferences.Editor clearDiagnostics(SharedPreferences.Editor editor, String target) {
        return editor.remove(target + "_success_at").remove(target + "_error_at").remove(target + "_error")
                .remove(target + "_next_attempt_at");
    }

    private static void reconfigure(Context context, String target, boolean includeHistory, boolean same) {
        if (includeHistory || !same) {
            try (TransactionDb db = new TransactionDb(context)) {
                db.reconfigureSyncTarget(target, includeHistory, same);
            }
        }
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static void requireCommit(SharedPreferences.Editor editor) {
        if (!editor.commit()) throw new IllegalStateException("외부 연동 설정을 저장할 수 없습니다.");
    }

    public static final class Diagnostics {
        public final long lastSuccessAt;
        public final long lastErrorAt;
        public final String lastError;

        Diagnostics(long lastSuccessAt, long lastErrorAt, String lastError) {
            this.lastSuccessAt = lastSuccessAt;
            this.lastErrorAt = lastErrorAt;
            this.lastError = lastError;
        }
    }
}
