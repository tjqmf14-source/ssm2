package com.ssm.app;

import android.app.Notification;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class PaymentNotificationListener extends NotificationListenerService {
    public static final String ACTION_TRANSACTION_CHANGED = "com.ssm.app.TRANSACTION_CHANGED";
    private static final String DIAGNOSTICS = "notification_diagnostics";
    private static final String SOURCE_PREFERENCES = "source_preferences";
    private static final ExecutorService NOTIFICATIONS = Executors.newSingleThreadExecutor();
    private static volatile boolean connected;

    @Override public void onListenerConnected() {
        super.onListenerConnected();
        connected = true;
        diagnosticPrefs(this).edit().putLong("connected_at", System.currentTimeMillis()).apply();
        NOTIFICATIONS.execute(this::recoverActiveNotifications);
    }

    @Override public void onListenerDisconnected() {
        connected = false;
        super.onListenerDisconnected();
    }

    @Override public void onDestroy() {
        connected = false;
        super.onDestroy();
    }

    @Override public void onNotificationPosted(StatusBarNotification notification) {
        if (notification != null && !getPackageName().equals(notification.getPackageName())
                && NotificationParser.isSupportedSource(notification.getPackageName())) {
            long receivedAt = System.currentTimeMillis();
            NOTIFICATIONS.execute(() -> {
                if (process(notification, receivedAt)) notifyLedgerChanged();
            });
        }
    }

    private void recoverActiveNotifications() {
        if (!connected) return;
        try {
            StatusBarNotification[] active = getActiveNotifications();
            if (active == null || active.length == 0) return;
            Arrays.sort(active, Comparator.nullsLast(Comparator.comparingLong(StatusBarNotification::getPostTime)));
            boolean changed = false;
            long receivedAt = System.currentTimeMillis();
            for (StatusBarNotification notification : active) {
                if (!connected) break;
                if (notification != null && NotificationParser.isSupportedSource(notification.getPackageName())) {
                    changed |= process(notification, receivedAt);
                }
            }
            if (changed) notifyLedgerChanged();
        } catch (RuntimeException failure) {
            diagnosticPrefs(this).edit().putString("last_result", "활성 알림을 확인하지 못했어요").apply();
        }
    }

    private boolean process(StatusBarNotification posted, long receivedAt) {
        SharedPreferences.Editor diagnostics = diagnosticPrefs(this).edit()
                .putLong("last_received_at", receivedAt);
        try {
            String source = posted.getPackageName();
            if (!isSourceEnabled(this, source)) {
                diagnostics.putString("last_result", "기록이 꺼진 출처");
                return false;
            }
            Notification notification = posted.getNotification();
            if (notification == null || notification.extras == null
                    || (notification.flags & Notification.FLAG_GROUP_SUMMARY) != 0) {
                diagnostics.putString("last_result", "거래 본문이 없는 알림");
                return false;
            }
            Bundle extras = notification.extras;
            String title = text(extras.getCharSequence(Notification.EXTRA_TITLE));
            String body = text(extras.getCharSequence(Notification.EXTRA_TEXT));
            Transaction tx = NotificationParser.parse(posted.getKey(), source,
                    title, body, supplementalText(extras, title, body), posted.getPostTime());
            if (tx == null) {
                diagnostics.putString("last_result", "거래 형식이 아닌 알림");
                return false;
            }
            if (!new TransactionRepository(getApplicationContext()).addParsed(tx, receivedAt)) {
                diagnostics.putString("last_result", "이미 기록된 알림");
                return false;
            }
            diagnostics.putLong("last_saved_at", System.currentTimeMillis()).putString("last_result", "거래 저장");
            return true;
        } catch (RuntimeException failure) {
            diagnostics.putString("last_result", "거래 처리 오류");
            return false;
        } finally {
            diagnostics.apply();
        }
    }

    private void notifyLedgerChanged() {
        SsmWidgetHelper.updateAll(getApplicationContext());
        BudgetAlertHelper.checkAndNotifyBudgetThreshold(getApplicationContext());
        Intent changed = new Intent(ACTION_TRANSACTION_CHANGED);
        changed.setPackage(getPackageName());
        sendBroadcast(changed);
    }

    private static String supplementalText(Bundle extras, String title, String body) {
        Set<String> parts = new LinkedHashSet<>();
        parts.add(text(extras.getCharSequence(Notification.EXTRA_BIG_TEXT)));
        parts.add(text(extras.getCharSequence(Notification.EXTRA_SUB_TEXT)));
        CharSequence[] lines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES);
        if (lines != null) for (CharSequence line : lines) parts.add(text(line));
        parts.remove(title);
        parts.remove(body);
        parts.remove("");
        return String.join("\n", parts);
    }

    private static String text(CharSequence value) { return value == null ? "" : value.toString(); }

    private static SharedPreferences diagnosticPrefs(Context context) {
        return context.getSharedPreferences(DIAGNOSTICS, Context.MODE_PRIVATE);
    }

    public static Diagnostics diagnostics(Context context) {
        SharedPreferences prefs = diagnosticPrefs(context);
        return new Diagnostics(connected, prefs.getLong("connected_at", 0),
                prefs.getLong("last_received_at", 0), prefs.getLong("last_saved_at", 0),
                prefs.getString("last_result", ""));
    }

    public static Map<String, String> supportedSources() { return NotificationParser.supportedSources(); }

    public static boolean isSourceEnabled(Context context, String packageName) {
        return NotificationParser.isSupportedSource(packageName)
                && !context.getSharedPreferences(SOURCE_PREFERENCES, Context.MODE_PRIVATE)
                .getBoolean("disabled_" + packageName, false);
    }

    public static void setSourceEnabled(Context context, String packageName, boolean enabled) {
        if (!NotificationParser.isSupportedSource(packageName)) return;
        context.getSharedPreferences(SOURCE_PREFERENCES, Context.MODE_PRIVATE)
                .edit().putBoolean("disabled_" + packageName, !enabled).apply();
    }

    public record Diagnostics(boolean connected, long connectedAt, long lastReceivedAt, long lastSavedAt,
                              String lastResult) {}
}
