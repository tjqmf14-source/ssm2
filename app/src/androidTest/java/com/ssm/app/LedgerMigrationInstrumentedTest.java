package com.ssm.app;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class LedgerMigrationInstrumentedTest {
    @Test public void upgradesVersionThreePreserving181TransactionsAndPausingOldMappings() {
        Context context = ApplicationProvider.getApplicationContext();
        String name = "synthetic-ledger-v3-migration.db";
        long timestamp = 1_700_000_000_000L;
        context.deleteDatabase(name);
        try {
            try (SQLiteDatabase old = context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null)) {
                old.execSQL("CREATE TABLE transactions (id INTEGER PRIMARY KEY AUTOINCREMENT,transaction_id TEXT NOT NULL UNIQUE,"
                        + "source_key TEXT NOT NULL,source_package TEXT NOT NULL,merchant TEXT NOT NULL,amount INTEGER NOT NULL,"
                        + "type TEXT NOT NULL,category TEXT NOT NULL,payment_method TEXT NOT NULL,occurred_at INTEGER NOT NULL,"
                        + "raw_text TEXT NOT NULL,manual INTEGER NOT NULL DEFAULT 0,created_at INTEGER NOT NULL,updated_at INTEGER NOT NULL)");
                old.execSQL("CREATE TABLE sync_targets (id INTEGER PRIMARY KEY,transaction_id TEXT NOT NULL,target TEXT NOT NULL,"
                        + "status TEXT NOT NULL,remote_id TEXT,attempts INTEGER NOT NULL DEFAULT 0,last_error TEXT,"
                        + "next_retry_at INTEGER NOT NULL DEFAULT 0,updated_at INTEGER NOT NULL,UNIQUE(transaction_id,target))");
                old.execSQL("CREATE TABLE delete_queue (id INTEGER PRIMARY KEY,transaction_id TEXT NOT NULL,target TEXT NOT NULL,"
                        + "remote_id TEXT NOT NULL,attempts INTEGER NOT NULL DEFAULT 0,last_error TEXT,"
                        + "next_retry_at INTEGER NOT NULL DEFAULT 0,updated_at INTEGER NOT NULL,UNIQUE(transaction_id,target))");
                old.execSQL("CREATE TABLE merchant_rules (merchant_key TEXT PRIMARY KEY,category TEXT NOT NULL,updated_at INTEGER NOT NULL)");
                for (int row = 0; row < 181; row++) {
                    boolean income = row == 180;
                    long time = timestamp + row * 60_000L;
                    old.execSQL("INSERT INTO transactions VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                            new Object[]{row + 1, "import_" + row, "legacy-key-" + row, "com.hyundaicard.appcard",
                                    "가맹점 " + row, income ? 300_000 : 1_000, income ? "income" : "expense", "생활",
                                    "카드", time, "가맹점 " + row + " 1,000원 승인", income ? 1 : 0, time + 1, time + 2});
                }
                old.execSQL("INSERT INTO sync_targets VALUES(1,'import_0',?,'pending','remote-legacy',0,NULL,0,?)",
                        new Object[]{CalendarSync.TARGET_GOOGLE, timestamp});
                old.execSQL("INSERT INTO delete_queue VALUES(1,'already-gone',?,'remote-gone',0,NULL,0,?)",
                        new Object[]{CalendarSync.TARGET_GOOGLE, timestamp});
                old.execSQL("INSERT INTO merchant_rules VALUES('가맹점 0','생활',?)", new Object[]{timestamp});
                old.setVersion(3);
            }
            try (TransactionDb db = new TransactionDb(context, name)) {
                long end = timestamp + 181 * 60_000L;
                assertEquals(181, db.countBetween(timestamp, end));
                assertEquals(180_000L, db.getLedgerTotals(timestamp, end).spending());
                assertEquals(300_000L, db.getLedgerTotals(timestamp, end).income());
                assertEquals(0, db.reviewCount());

                Transaction first = db.find("import_0");
                assertEquals("legacy-key-0", first.sourceKey);
                assertEquals("가맹점 0", first.merchant);
                assertEquals("생활", first.category);
                assertEquals("카드", first.paymentMethod);
                assertEquals("가맹점 0 1,000원 승인", first.rawText);
                assertEquals(timestamp, first.occurredAt);
                assertFalse(first.manual);
                assertTrue(db.find("import_180").manual);
                assertEquals(1, db.getNotificationEvents(first.transactionId).size());
                assertTrue(db.hasNotificationEvent("new-parser-event-id", first));
                assertEquals("생활", db.findMerchantRule("가맹점 0"));
                assertEquals(0, db.pendingSyncCount());
                assertTrue(db.getDueSyncItems(20).isEmpty());
                assertTrue(db.getDueDeleteItems(20).isEmpty());
                try (Cursor c = db.getReadableDatabase().rawQuery("SELECT remote_id,status FROM sync_targets", null)) {
                    assertTrue(c.moveToFirst());
                    assertEquals("remote-legacy", c.getString(0));
                    assertEquals("paused", c.getString(1));
                }
            }
        } finally {
            context.deleteDatabase(name);
        }
    }

    @Test public void notificationPreferencesCanDisableOnlyKnownSources() {
        Context context = ApplicationProvider.getApplicationContext();
        String packageName = "viva.republica.toss";
        assertTrue(PaymentNotificationListener.supportedSources().containsKey(packageName));
        boolean old = PaymentNotificationListener.isSourceEnabled(context, packageName);
        try {
            PaymentNotificationListener.setSourceEnabled(context, packageName, false);
            assertFalse(PaymentNotificationListener.isSourceEnabled(context, packageName));
            PaymentNotificationListener.setSourceEnabled(context, packageName, true);
            assertTrue(PaymentNotificationListener.isSourceEnabled(context, packageName));
            PaymentNotificationListener.setSourceEnabled(context, "com.kakao.talk", true);
            assertFalse(PaymentNotificationListener.isSourceEnabled(context, "com.kakao.talk"));
        } finally {
            PaymentNotificationListener.setSourceEnabled(context, packageName, old);
        }
    }
}
