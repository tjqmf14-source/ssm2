package com.ssm.app;

import android.content.Context;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/** A consistent read snapshot, loaded away from the UI thread. */
final class LedgerSnapshot {
    final YearMonth month;
    final long expense;
    final long income;
    final long previousExpense;
    final int count;
    final int reviewCount;
    final List<Transaction> recent;
    final List<TransactionDb.CategoryTotal> categories;
    final long[] days;
    final long[] weeks;
    final List<List<TransactionDb.CategoryTotal>> weekCategories;

    private LedgerSnapshot(YearMonth month, long expense, long income, long previousExpense,
                           int count, int reviewCount, List<Transaction> recent,
                           List<TransactionDb.CategoryTotal> categories, long[] days,
                           long[] weeks, List<List<TransactionDb.CategoryTotal>> weekCategories) {
        this.month = month;
        this.expense = expense;
        this.income = income;
        this.previousExpense = previousExpense;
        this.count = count;
        this.reviewCount = reviewCount;
        this.recent = recent;
        this.categories = categories;
        this.days = days;
        this.weeks = weeks;
        this.weekCategories = weekCategories;
    }

    static LedgerSnapshot load(Context context, YearMonth month) {
        try (TransactionDb db = new TransactionDb(context)) {
            var connection = db.getReadableDatabase();
            connection.beginTransactionNonExclusive();
            try {
                long start = time(month.atDay(1));
                long end = time(month.plusMonths(1).atDay(1));
                long expense = db.sumByTypeBetween(Transaction.TYPE_EXPENSE, start, end);
                long income = db.sumByTypeBetween(Transaction.TYPE_INCOME, start, end);
                int count = db.countBetween(start, end);
                int reviewCount = db.reviewCount();
                var recent = db.getTransactions(start, end, null, "", 5);
                var categories = db.getExpenseCategories(start, end);
                int day = month.equals(YearMonth.now()) ? LocalDate.now().getDayOfMonth() : month.lengthOfMonth();
                YearMonth previous = month.minusMonths(1);
                long comparison = db.sumByTypeBetween(Transaction.TYPE_EXPENSE, time(previous.atDay(1)),
                        time(previous.atDay(Math.min(day, previous.lengthOfMonth())).plusDays(1)));
                long[] days = new long[month.lengthOfMonth()];
                for (int i = 0; i < days.length; i++) {
                    days[i] = db.sumByTypeBetween(Transaction.TYPE_EXPENSE,
                            time(month.atDay(i + 1)), time(month.atDay(i + 1).plusDays(1)));
                }
                long[] weeks = new long[(days.length + 6) / 7];
                List<List<TransactionDb.CategoryTotal>> weekCategories = new ArrayList<>();
                for (int week = 0; week < weeks.length; week++) {
                    long from = time(month.atDay(week * 7 + 1));
                    long until = time(month.atDay(Math.min((week + 1) * 7, month.lengthOfMonth())).plusDays(1));
                    weeks[week] = db.sumByTypeBetween(Transaction.TYPE_EXPENSE, from, until);
                    weekCategories.add(db.getExpenseCategories(from, until));
                }
                connection.setTransactionSuccessful();
                return new LedgerSnapshot(month, expense, income, comparison, count, reviewCount,
                        recent, categories, days, weeks, weekCategories);
            } finally { connection.endTransaction(); }
        }
    }

    private static long time(LocalDate date) {
        return date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }
}
