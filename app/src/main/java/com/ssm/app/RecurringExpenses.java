package com.ssm.app;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 매월 반복되는 고정지출(월세·통신비·구독 등)을 저장하고,
 * 지정된 날짜가 도래하면 중복 없이(idempotent) 1회 자동 기입하는 로컬 스케줄러.
 */
final class RecurringExpenses {
    private static final String PREFS = "recurring_expenses";
    private static final String KEY_ITEMS = "items_json";
    private static final String KEY_POSTED_PREFIX = "posted_";

    record Item(String id, String title, long amount, String category, int dayOfMonth) {}

    private RecurringExpenses() {}

    static List<Item> loadAll(Context context) {
        List<Item> result = new ArrayList<>();
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String raw = prefs.getString(KEY_ITEMS, "[]");
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String id = o.optString("id", "");
                String title = o.optString("title", "");
                long amount = o.optLong("amount", 0L);
                String category = o.optString("category", "구독");
                int day = Math.max(1, Math.min(28, o.optInt("day", 1)));
                if (!id.isEmpty() && !title.isEmpty() && amount > 0L) {
                    result.add(new Item(id, title, amount, category, day));
                }
            }
        } catch (JSONException ignored) {
            // 손상 시 빈 목록으로 안전 복구
        }
        return result;
    }

    static void add(Context context, String title, long amount, String category, int dayOfMonth) {
        if (title == null || title.isBlank() || amount <= 0L) return;
        List<Item> items = loadAll(context);
        items.add(new Item(UUID.randomUUID().toString(), title.trim(), amount,
                category == null || category.isBlank() ? "구독" : category,
                Math.max(1, Math.min(28, dayOfMonth))));
        saveAll(context, items);
    }

    static void remove(Context context, String id) {
        List<Item> items = loadAll(context);
        items.removeIf(item -> item.id().equals(id));
        saveAll(context, items);
    }

    /** 등록된 반복 고정지출의 월 합계 금액 반환 (월 고정비 자동 연동용). */
    static long totalMonthlyAmount(Context context) {
        long sum = 0L;
        for (Item item : loadAll(context)) {
            sum += Math.max(0L, item.amount());
        }
        return sum;
    }

    static String exportRawJson(Context context) {
        if (context == null) return "[]";
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_ITEMS, "[]");
    }

    static void importRawJson(Context context, String rawJson) {
        if (context == null || rawJson == null || rawJson.isBlank()) return;
        try {
            JSONArray incoming = new JSONArray(rawJson);
            List<Item> merged = new ArrayList<>(loadAll(context));
            java.util.Set<String> existingIds = new java.util.HashSet<>();
            for (Item item : merged) existingIds.add(item.id());
            for (int i = 0; i < incoming.length(); i++) {
                JSONObject o = incoming.optJSONObject(i);
                if (o == null) continue;
                String id = o.optString("id", "");
                String title = o.optString("title", "");
                long amount = o.optLong("amount", 0L);
                String category = o.optString("category", "구독");
                int day = Math.max(1, Math.min(28, o.optInt("day", 1)));
                if (!id.isEmpty() && !title.isEmpty() && amount > 0L && existingIds.add(id)) {
                    merged.add(new Item(id, title, amount, category, day));
                }
            }
            saveAll(context, merged);
        } catch (JSONException ignored) {
            // 손상된 백업 JSON은 안전하게 무시
        }
    }

    private static void saveAll(Context context, List<Item> items) {
        JSONArray arr = new JSONArray();
        for (Item item : items) {
            JSONObject o = new JSONObject();
            try {
                o.put("id", item.id());
                o.put("title", item.title());
                o.put("amount", item.amount());
                o.put("category", item.category());
                o.put("day", item.dayOfMonth());
                arr.put(o);
            } catch (JSONException ignored) { }
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString(KEY_ITEMS, arr.toString()).apply();
    }

    /** 이번 달 기준 결제일이 도래한 미기입 반복 고정지출을 중복 없이 자동 기록. */
    static int applyDueForCurrentMonth(Context context, LocalDate today) {
        List<Item> items = loadAll(context);
        if (items.isEmpty()) return 0;
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        YearMonth ym = YearMonth.from(today);
        int inserted = 0;
        TransactionRepository repo = new TransactionRepository(context.getApplicationContext());
        for (Item item : items) {
            int dueDay = Math.min(item.dayOfMonth(), ym.lengthOfMonth());
            if (today.getDayOfMonth() < dueDay) continue;
            String postKey = KEY_POSTED_PREFIX + item.id() + "_" + ym;
            if (prefs.getBoolean(postKey, false)) continue;
            long occurredAt = ym.atDay(dueDay).atTime(9, 0)
                    .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
            repo.createManual(item.amount(), Transaction.TYPE_EXPENSE, item.title(),
                    item.category(), "자동이체", occurredAt);
            prefs.edit().putBoolean(postKey, true).apply();
            inserted++;
        }
        if (inserted > 0) SsmWidgetHelper.updateAll(context);
        return inserted;
    }
}
