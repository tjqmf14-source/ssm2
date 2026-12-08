package com.ssm.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Pattern;

public final class LedgerPreferences {
    static final String BUDGET_TABLE = "ledger_budget";
    static final String CATEGORY_TABLE = "ledger_categories";
    private static final Pattern PERIOD = Pattern.compile("[0-9]{4}-(0[1-9]|1[0-2])");

    private LedgerPreferences() {}

    static void ensureSchema(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + BUDGET_TABLE
                + " (period TEXT NOT NULL PRIMARY KEY, amount INTEGER NOT NULL CHECK (amount > 0))");
        db.execSQL("CREATE TABLE IF NOT EXISTS " + CATEGORY_TABLE + " (name TEXT NOT NULL PRIMARY KEY)");
    }

    public static long readBudget(Context context, String period) {
        if (!validPeriod(period)) throw new IllegalArgumentException("Invalid budget period");
        try (TransactionDb helper = new TransactionDb(context);
             Cursor cursor = helper.getReadableDatabase().query(BUDGET_TABLE, new String[]{"amount"},
                     "period=?", new String[]{period}, null, null, null)) {
            return cursor.moveToFirst() ? cursor.getLong(0) : 0;
        }
    }

    public static void saveBudget(Context context, String period, long amount) {
        if (!validPeriod(period) || amount < 0) throw new IllegalArgumentException("Invalid monthly budget");
        try (TransactionDb helper = new TransactionDb(context)) {
            SQLiteDatabase db = helper.getWritableDatabase();
            if (amount == 0) {
                db.delete(BUDGET_TABLE, "period=?", new String[]{period});
                return;
            }
            ContentValues values = new ContentValues();
            values.put("period", period);
            values.put("amount", amount);
            db.insertWithOnConflict(BUDGET_TABLE, null, values, SQLiteDatabase.CONFLICT_REPLACE);
        }
    }

    public static Set<String> customCategories(Context context) {
        Set<String> categories = new LinkedHashSet<>();
        try (TransactionDb helper = new TransactionDb(context);
             Cursor cursor = helper.getReadableDatabase().query(CATEGORY_TABLE, new String[]{"name"},
                     null, null, null, null, "name")) {
            while (cursor.moveToNext()) categories.add(cursor.getString(0));
        }
        return categories;
    }

    public static void saveCustomCategory(Context context, String name) {
        String normalized = name == null ? "" : name.trim();
        if (!validCategory(normalized)) throw new IllegalArgumentException("Invalid category");
        try (TransactionDb helper = new TransactionDb(context)) {
            ContentValues values = new ContentValues();
            values.put("name", normalized);
            helper.getWritableDatabase().insertWithOnConflict(CATEGORY_TABLE, null, values,
                    SQLiteDatabase.CONFLICT_IGNORE);
        }
    }

    static boolean validPeriod(String value) {
        return value != null && PERIOD.matcher(value).matches() && !value.startsWith("0000");
    }

    static boolean validCategory(String value) {
        return value != null && !value.trim().isEmpty() && value.equals(value.trim())
                && value.length() <= 80 && value.chars().noneMatch(Character::isISOControl);
    }
}
