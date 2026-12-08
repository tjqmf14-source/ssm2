package com.ssm.app;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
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
            int[] largeIds = manager.getAppWidgetIds(new ComponentName(app, SsmWidgetLargeProvider.class));
            if (largeIds != null && largeIds.length > 0) updateLarge(app, manager, largeIds);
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
            views.setTextViewText(R.id.widget_wide_label, state.locked ? "지출냥이 잠금됨" : state.monthLabel + " 순소비");
            views.setTextViewText(R.id.widget_wide_amount, state.privacyHidden ? "•••• 원" : WON.format(state.expense) + "원");
            views.setTextViewText(R.id.widget_wide_sub, wideSubtitle(state));
            views.setOnClickPendingIntent(R.id.widget_wide_root, openApp);
            views.setOnClickPendingIntent(R.id.widget_wide_add, quickAdd);
            manager.updateAppWidget(id, views);
        }
    }

    static void updateLarge(Context context, AppWidgetManager manager, int[] ids) {
        WidgetState state = loadState(context);
        PendingIntent openApp = openIntent(context, false, null, 7104);
        PendingIntent quickAdd = openIntent(context, true, null, 7105);
        PendingIntent openAdventure = openIntent(context, false, "ADVENTURE", 7106);

        Bitmap catIcon = null;
        try {
            PixelCatSprites.Pose pose = state.overBudget ? PixelCatSprites.Pose.TIRED_0 : PixelCatSprites.Pose.HAPPY_0;
            Bitmap raw = PixelCatSprites.cat(pose, state.hat, state.scarf, state.pack);
            catIcon = Bitmap.createScaledBitmap(raw, PixelCatSprites.WIDTH * 5, PixelCatSprites.HEIGHT * 5, false);
        } catch (RuntimeException ignored) {
            // Fall back to default pixel vector drawable if bitmap creation is unavailable.
        }

        for (int id : ids) {
            RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_ssm_large);
            if (catIcon != null) {
                views.setImageViewBitmap(R.id.widget_large_cat, catIcon);
            }
            views.setTextViewText(R.id.widget_large_label,
                    state.locked ? "지출냥이 잠금됨" : state.monthLabel + " 순소비");
            views.setTextViewText(R.id.widget_large_level,
                    "Lv." + state.level + " · " + state.moodLabel);
            views.setTextViewText(R.id.widget_large_amount,
                    state.privacyHidden ? "•••• 원" : WON.format(state.expense) + "원");
            views.setTextViewText(R.id.widget_large_today,
                    state.privacyHidden ? "••••" : formatCompactWon(state.todayExpense));

            if (state.privacyHidden) {
                views.setTextViewText(R.id.widget_large_right_label, "상태");
                views.setTextViewText(R.id.widget_large_right_value, state.locked ? "잠금 중" : "금액 숨김");
                views.setProgressBar(R.id.widget_large_progress, 100, 0, false);
                views.setTextViewText(R.id.widget_large_quote,
                        state.locked ? "앱을 열어 잠금을 해제해 주세요." : "금액 숨김 모드가 켜져 있어요.");
            } else {
                if (state.budget > 0) {
                    long left = state.budget - state.expense;
                    views.setTextViewText(R.id.widget_large_right_label, left >= 0 ? "남은 예산" : "예산 초과");
                    views.setTextViewText(R.id.widget_large_right_value, formatCompactWon(Math.abs(left)));
                    int pct = (int) Math.max(0L, Math.min(100L, Math.round(state.expense * 100.0 / state.budget)));
                    views.setProgressBar(R.id.widget_large_progress, 100, pct, false);
                } else {
                    views.setTextViewText(R.id.widget_large_right_label, "이번 달 기록");
                    views.setTextViewText(R.id.widget_large_right_value, state.count + "건");
                    views.setProgressBar(R.id.widget_large_progress, 100, state.count > 0 ? 35 : 0, false);
                }
                views.setTextViewText(R.id.widget_large_quote, "“" + state.quote + "”");
            }

            views.setOnClickPendingIntent(R.id.widget_large_root, openApp);
            views.setOnClickPendingIntent(R.id.widget_large_cat, openAdventure);
            views.setOnClickPendingIntent(R.id.widget_large_add, quickAdd);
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
        return openIntent(context, quickAdd, null, requestCode);
    }

    private static PendingIntent openIntent(Context context, boolean quickAdd, String targetPage, int requestCode) {
        Intent intent = new Intent(context, MainActivity.class)
                .setAction(quickAdd ? MainActivity.ACTION_WIDGET_QUICK_ADD : MainActivity.ACTION_WIDGET_OPEN)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        if (quickAdd) intent.putExtra(MainActivity.EXTRA_QUICK_ADD, true);
        if (targetPage != null) intent.putExtra(MainActivity.EXTRA_OPEN_PAGE, targetPage);
        return PendingIntent.getActivity(context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static WidgetState loadState(Context context) {
        SharedPreferences prefs = context.getSharedPreferences("visual_preferences", Context.MODE_PRIVATE);
        boolean locked = prefs.getBoolean("app_lock", false);
        boolean hidden = locked || prefs.getBoolean("hide_amounts", false);
        YearMonth now = YearMonth.now();
        LocalDate today = LocalDate.now();
        String monthLabel = now.getMonthValue() + "월";
        long expense = 0L;
        long todayExpense = 0L;
        int count = 0;
        int review = 0;
        long budget = 0L;
        int level = 1;
        String hat = "";
        String scarf = "";
        String pack = "";
        String moodLabel = "산행 중";
        String quote = "오늘도 천천히 가보자냥!";
        boolean overBudget = false;
        try {
            SsmGameEngine.PlayerProfile prof = SsmGameEngine.loadProfile(context);
            level = prof.level();
            hat = prof.equippedHat();
            scarf = prof.equippedScarf();
            pack = prof.equippedPack();
        } catch (RuntimeException ignored) {
            // Keep default profile fallback.
        }
        if (!hidden) {
            long start = millis(now.atDay(1));
            long end = millis(now.plusMonths(1).atDay(1));
            long todayStart = millis(today);
            long todayEnd = millis(today.plusDays(1));
            try (TransactionDb db = new TransactionDb(context)) {
                expense = db.sumByTypeBetween(Transaction.TYPE_EXPENSE, start, end);
                todayExpense = db.sumByTypeBetween(Transaction.TYPE_EXPENSE, todayStart, todayEnd);
                count = db.countBetween(start, end);
                review = db.reviewCount();
                java.util.List<TransactionDb.CategoryTotal> cats = db.getExpenseCategories(start, end);
                int foundAnimals = 0;
                java.util.Set<String> disc = AdventureDex.discoveredIds(context);
                for (AnimalCatalog.Species sp : AnimalCatalog.ALL) {
                    if (disc.contains(sp.dexId())) foundAnimals++;
                }
                budget = LedgerPreferences.readBudget(context, now.toString());
                moodLabel = WorldAdventureEngine.computeMonthlyTitle(cats, expense, budget, count, foundAnimals);
            } catch (RuntimeException ignored) {
                // Keep zero fallback if storage is temporarily unavailable.
            }
            if (budget <= 0L) budget = LedgerPreferences.readBudget(context, now.toString());
            long fixedBudget = Math.max(0L, prefs.getLong("fixed_budget_" + now, 0L));
            TerrainEngine.BudgetMetrics metrics = TerrainEngine.evaluateBudget(
                    now, today.getDayOfMonth(), todayExpense, expense, budget, fixedBudget, TerrainEngine.Slope.FLAT);
            quote = metrics.statusMessage();
            overBudget = metrics.monthlyOverBudget();
        }
        return new WidgetState(monthLabel, expense, todayExpense, count, review, budget,
                level, hat, scarf, pack, moodLabel, quote, overBudget, locked, hidden);
    }

    private static long millis(LocalDate date) {
        return date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    private record WidgetState(String monthLabel, long expense, long todayExpense, int count, int reviewCount,
                               long budget, int level, String hat, String scarf, String pack,
                               String moodLabel, String quote, boolean overBudget,
                               boolean locked, boolean privacyHidden) {}
}
