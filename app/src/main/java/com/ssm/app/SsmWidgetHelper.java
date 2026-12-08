package com.ssm.app;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.RemoteViews;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Locale;

/** Builds and refreshes the 1x1 and 2x1 home screen widgets while respecting privacy settings. */
final class SsmWidgetHelper {
    private static final NumberFormat WON = NumberFormat.getIntegerInstance(Locale.KOREA);

    private SsmWidgetHelper() {}

    static void updateAll(Context context) {
        if (context == null) return;
        try {
            Context app = context.getApplicationContext();
            AppWidgetManager manager = AppWidgetManager.getInstance(app);
            if (manager == null) return;
            int[] smallIds = manager.getAppWidgetIds(new ComponentName(app, SsmWidgetSmallProvider.class));
            if (smallIds != null && smallIds.length > 0) updateSmall(app, manager, smallIds);
            int[] wideIds = manager.getAppWidgetIds(new ComponentName(app, SsmWidgetWideProvider.class));
            if (wideIds != null && wideIds.length > 0) updateWide(app, manager, wideIds);
        } catch (RuntimeException ignored) {
            // Widget hosts may be unavailable during unit tests or early boot.
        }
    }

    static void updateSmall(Context context, AppWidgetManager manager, int[] ids) {
        WidgetState state = loadState(context);
        PendingIntent openApp = openIntent(context, false, 7101);
        for (int id : ids) {
            RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_ssm_small);
            views.setTextViewText(R.id.widget_small_month, state.monthLabel);
            views.setTextViewText(R.id.widget_small_amount, state.privacyHidden ? "••••" : formatCompactWon(state.expense));
            views.setOnClickPendingIntent(R.id.widget_small_root, openApp);
            manager.updateAppWidget(id, views);
        }
    }

    static void updateWide(Context context, AppWidgetManager manager, int[] ids) {
        WidgetState state = loadState(context);
        PendingIntent openApp = openIntent(context, false, 7102);
        PendingIntent quickAdd = openIntent(context, true, 7103);
        for (int id : ids) {
            RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_ssm_wide);
            views.setTextViewText(R.id.widget_wide_label, state.locked ? "씀 잠금됨" : state.monthLabel + " 순소비");
            views.setTextViewText(R.id.widget_wide_amount, state.privacyHidden ? "•••• 원" : WON.format(state.expense) + "원");
            views.setTextViewText(R.id.widget_wide_sub, wideSubtitle(state));
            views.setOnClickPendingIntent(R.id.widget_wide_root, openApp);
            views.setOnClickPendingIntent(R.id.widget_wide_add, quickAdd);
            manager.updateAppWidget(id, views);
        }
    }

    static String formatCompactWon(long amount) {
        if (amount == 0L) return "0원";
        String sign = amount < 0 ? "−" : "";
        long abs = Math.abs(amount);
        if (abs < 10_000L) return sign + WON.format(abs) + "원";
        if (abs < 1_000_000L) {
            long tenths = Math.round(abs / 1_000.0);
            long whole = tenths / 10L;
            long frac = tenths % 10L;
            return sign + whole + (frac == 0 ? "" : "." + frac) + "만";
        }
        if (abs < 100_000_000L) {
            return sign + WON.format(Math.round(abs / 10_000.0)) + "만";
        }
        long tenths = Math.round(abs / 10_000_000.0);
        long whole = tenths / 10L;
        long frac = tenths % 10L;
        return sign + whole + (frac == 0 ? "" : "." + frac) + "억";
    }

    private static String wideSubtitle(WidgetState state) {
        if (state.privacyHidden) return state.locked ? "잠금 해제 후 확인" : "금액 숨김 중";
        if (state.budget > 0) {
            long left = state.budget - state.expense;
            return left >= 0 ? "남은 예산 " + formatCompactWon(left) : "예산 초과 " + formatCompactWon(Math.abs(left));
        }
        return state.reviewCount > 0
                ? state.count + "건 · 확인 " + state.reviewCount
                : state.count + "건 기록";
    }

    private static PendingIntent openIntent(Context context, boolean quickAdd, int requestCode) {
        Intent intent = new Intent(context, MainActivity.class)
                .setAction(quickAdd ? MainActivity.ACTION_WIDGET_QUICK_ADD : MainActivity.ACTION_WIDGET_OPEN)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        if (quickAdd) intent.putExtra(MainActivity.EXTRA_QUICK_ADD, true);
        return PendingIntent.getActivity(context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static WidgetState loadState(Context context) {
        SharedPreferences prefs = context.getSharedPreferences("visual_preferences", Context.MODE_PRIVATE);
        boolean locked = prefs.getBoolean("app_lock", false);
        boolean hidden = locked || prefs.getBoolean("hide_amounts", false);
        YearMonth now = YearMonth.now();
        String monthLabel = now.getMonthValue() + "월";
        long expense = 0L;
        int count = 0;
        int review = 0;
        long budget = 0L;
        if (!hidden) {
            long start = millis(now.atDay(1));
            long end = millis(now.plusMonths(1).atDay(1));
            try (TransactionDb db = new TransactionDb(context)) {
                expense = db.sumByTypeBetween(Transaction.TYPE_EXPENSE, start, end);
                count = db.countBetween(start, end);
                review = db.reviewCount();
            } catch (RuntimeException ignored) {
                // Keep zero fallback if storage is temporarily unavailable.
            }
            budget = LedgerPreferences.readBudget(context, now.toString());
        }
        return new WidgetState(monthLabel, expense, count, review, budget, locked, hidden);
    }

    private static long millis(LocalDate date) {
        return date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    private record WidgetState(String monthLabel, long expense, int count, int reviewCount,
                               long budget, boolean locked, boolean privacyHidden) {}
}
