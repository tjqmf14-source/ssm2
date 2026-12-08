package com.ssm.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.sqlite.SQLiteException;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class TransactionFlowInstrumentedTest {
    private Context context;

    @Before public void resetDb() {
        context = ApplicationProvider.getApplicationContext();
        context.deleteDatabase("ssm.db");
    }

    private Transaction sample(String id, String merchant) {
        return new Transaction(
                0L, id, "notification-key", "com.example.card", merchant,
                12_300L, Transaction.TYPE_EXPENSE, "기타", "카드",
                1_700_000_000_000L, "12,300원 승인 " + merchant, false);
    }

    @Test public void duplicateParsedTransactionIsIgnoredAndKeepsOneSourceEvent() {
        TransactionRepository repository = new TransactionRepository(context);
        Transaction tx = sample("tx_duplicate", "테스트상점");

        assertTrue(repository.addParsed(tx));
        assertFalse(repository.addParsed(tx));

        try (TransactionDb db = new TransactionDb(context)) {
            assertEquals(1, db.getRecent(20).size());
            assertEquals(1, db.getNotificationEvents(tx.transactionId).size());
            assertEquals(0, db.pendingSyncCount());
        }
    }

    @Test public void manualTransactionPersistsWithoutExternalConnectivity() {
        TransactionRepository repository = new TransactionRepository(context);
        Transaction created = repository.createManual(
                9_900L, Transaction.TYPE_EXPENSE, "오프라인상점", "식비", "현금");

        try (TransactionDb db = new TransactionDb(context)) {
            Transaction saved = db.find(created.transactionId);
            assertNotNull(saved);
            assertTrue(saved.manual);
            assertEquals(9_900L, saved.amount);
            assertEquals(0, db.pendingSyncCount());
        }
    }

    @Test public void manualDateAndCategoryStayAsEnteredAndSearchUsesLiteralText() {
        long time = 1_700_000_000_000L;
        try (TransactionDb db = new TransactionDb(context)) {
            db.saveMerchantRule("테스트 50% 상점", "교통");
        }
        Transaction saved = new TransactionRepository(context).createManual(
                5_000L, Transaction.TYPE_EXPENSE, "테스트 50% 상점", "쇼핑", "토스페이", time);
        try (TransactionDb db = new TransactionDb(context)) {
            Transaction stored = db.find(saved.transactionId);
            assertEquals(time, stored.occurredAt);
            assertEquals("쇼핑", stored.category);
            assertEquals(1, db.getTransactions(time, time + 1, Transaction.TYPE_EXPENSE, "50%", 10).size());
            assertTrue(db.getTransactions(time, time + 1, Transaction.TYPE_INCOME, "", 10).isEmpty());
            assertEquals(5_000L, db.getExpenseCategories(time, time + 1).get(0).amount());
        }
    }

    @Test public void correctionUpdatesEditableFieldsLearnsAliasesAndRecordsHistory() {
        TransactionRepository repository = new TransactionRepository(context);
        Transaction original = sample("tx_edit", "STARBUCKS 부산");
        assertTrue(repository.addParsed(original));

        long changedTime = original.occurredAt + 86_400_000L;
        assertTrue(repository.correct(
                original.transactionId,
                55_000L,
                Transaction.TYPE_INCOME,
                "스타벅스 부산대점",
                "카페",
                "삼성페이",
                changedTime));

        try (TransactionDb db = new TransactionDb(context)) {
            Transaction changed = db.find(original.transactionId);
            assertNotNull(changed);
            assertEquals(original.transactionId, changed.transactionId);
            assertEquals(55_000L, changed.amount);
            assertEquals(Transaction.TYPE_INCOME, changed.type);
            assertEquals("스타벅스 부산대점", changed.merchant);
            assertEquals("카페", changed.category);
            assertEquals("삼성페이", changed.paymentMethod);
            assertEquals(changedTime, changed.occurredAt);
            assertEquals("카페", db.findMerchantRule("STARBUCKS 부산"));
            assertEquals("카페", db.findMerchantRule("스타벅스 부산대점"));

            assertEquals(0, db.pendingSyncCount());
            assertEquals(1, db.getEditHistory(original.transactionId).size());
            assertTrue(db.getEditHistory(original.transactionId).get(0).previousSnapshot().contains("12300"));
        }
    }

    @Test public void failedTargetRemainsPendingButIsBackedOff() {
        TransactionRepository repository = new TransactionRepository(context);
        Transaction tx = sample("tx_retry", "재시도상점");
        assertTrue(repository.addParsed(tx));

        try (TransactionDb db = new TransactionDb(context)) {
            db.ensureSyncTarget(tx.transactionId, CalendarSync.TARGET_GOOGLE);
            db.ensureSyncTarget(tx.transactionId, CalendarSync.TARGET_SAMSUNG);
            db.ensureSyncTarget(tx.transactionId, NotionSync.TARGET);
            assertEquals(3, db.getDueSyncItems(10).size());
            db.markSyncFailure(tx.transactionId, NotionSync.TARGET, "offline");

            List<TransactionDb.SyncItem> immediatelyDue = db.getDueSyncItems(10);
            assertEquals(2, immediatelyDue.size());
            for (TransactionDb.SyncItem item : immediatelyDue) {
                assertNotEquals(NotionSync.TARGET, item.target);
            }
            assertEquals(3, db.pendingSyncCount());
        }
    }

    @Test public void deleteHidesTheTransactionAndRestorePreservesItsIdentity() {
        TransactionRepository repository = new TransactionRepository(context);
        Transaction tx = sample("tx_delete", "삭제상점");
        assertTrue(repository.addParsed(tx));

        assertTrue(repository.delete(tx.transactionId));

        try (TransactionDb db = new TransactionDb(context)) {
            assertNull(db.find(tx.transactionId));
            assertEquals(tx.transactionId, db.getTrash(10).get(0).transactionId);
            assertTrue(db.getDueDeleteItems(10).isEmpty());
        }
        assertTrue(repository.restore(tx.transactionId));
        try (TransactionDb db = new TransactionDb(context)) {
            assertEquals(tx.transactionId, db.find(tx.transactionId).transactionId);
            assertTrue(db.getTrash(10).isEmpty());
        }
    }

    @Test public void crossAppReviewMergeAndUndoPreserveBothDeliveryEvents() {
        long time = 1_700_000_000_000L;
        Transaction one = NotificationParser.parse("card-key", "com.hyundaicard.appcard", "현대카드 승인",
                "스타벅스 5,500원", "", time);
        Transaction two = NotificationParser.parse("pay-key", "viva.republica.toss", "토스페이 결제 완료",
                "스타벅스 5,500원", "", time + 15_000);
        TransactionRepository repository = new TransactionRepository(context);
        assertTrue(repository.addParsed(one));
        assertTrue(repository.addParsed(two));
        try (TransactionDb db = new TransactionDb(context)) {
            List<Transaction> review = db.getReview(10);
            assertEquals(1, review.size());
            assertEquals(two.transactionId, review.get(0).transactionId);
            assertEquals(5_500L, db.getLedgerTotals(time, time + 20_000).netConsumption());
        }
        assertTrue(repository.mergeDuplicate(two.transactionId, one.transactionId));
        assertFalse(repository.addParsed(two));
        try (TransactionDb db = new TransactionDb(context)) {
            assertEquals(0, db.reviewCount());
            assertEquals(2, db.getNotificationEvents(one.transactionId).size());
        }
        assertTrue(repository.restore(two.transactionId));
        try (TransactionDb db = new TransactionDb(context)) {
            assertEquals(1, db.getNotificationEvents(one.transactionId).size());
            assertEquals(1, db.getNotificationEvents(two.transactionId).size());
            assertTrue(db.find(two.transactionId).needsReview());
        }
    }

    @Test public void linkedRefundReducesConsumptionOnRefundDateAndCannotExceedOriginal() {
        long time = 1_700_000_000_000L;
        TransactionRepository repository = new TransactionRepository(context);
        Transaction expense = repository.createManual(10_000, Transaction.TYPE_EXPENSE, "마트", "생활", "카드", time);
        Transaction refund = repository.createManual(4_000, Transaction.TYPE_REFUND, "마트", "기타", "카드", time + 30_000);
        Transaction tooLarge = repository.createManual(7_000, Transaction.TYPE_REFUND, "마트", "기타", "카드", time + 40_000);
        repository.createManual(20_000, Transaction.TYPE_TRANSFER, "내 계좌", "기타", "계좌이체", time);
        repository.createManual(1_000, Transaction.TYPE_REWARD, "환급", "기타", "계좌이체", time);
        repository.createManual(100_000, Transaction.TYPE_INCOME, "급여", "기타", "계좌이체", time);
        assertFalse(repository.confirm(refund.transactionId));
        assertTrue(repository.linkRefund(refund.transactionId, expense.transactionId));
        assertFalse(repository.linkRefund(tooLarge.transactionId, expense.transactionId));
        try (TransactionDb db = new TransactionDb(context)) {
            assertEquals(6_000L, db.getLedgerTotals(time, time + 50_000).netConsumption());
            assertEquals(100_000L, db.getLedgerTotals(time, time + 50_000).income());
            assertEquals(1_000L, db.getLedgerTotals(time, time + 50_000).rewards());
            assertEquals(-4_000L, db.getLedgerTotals(time + 20_000, time + 50_000).netConsumption());
            assertEquals("생활", db.getExpenseCategories(time + 20_000, time + 50_000).get(0).name());
        }
        assertTrue(repository.setExcluded(expense.transactionId, true));
        try (TransactionDb db = new TransactionDb(context)) {
            assertEquals(0L, db.getLedgerTotals(time, time + 50_000).netConsumption());
        }
    }

    @Test public void categoryDrillDownMatchesNetConsumptionInRefundOnlyMonth() {
        long monthStart = 1_700_000_000_000L;
        long monthEnd = monthStart + 30 * 86_400_000L;
        TransactionRepository repository = new TransactionRepository(context);
        Transaction expense = repository.createManual(10_000, Transaction.TYPE_EXPENSE, "마트", "생활", "카드",
                monthStart - 86_400_000L);
        Transaction refund = repository.createManual(4_000, Transaction.TYPE_REFUND, "마트 환불", "기타", "카드",
                monthStart + 86_400_000L);
        repository.createManual(1_000, Transaction.TYPE_REFUND, "미확인 환불", "생활", "카드", monthStart);
        repository.createManual(20_000, Transaction.TYPE_TRANSFER, "계좌 이체", "생활", "카드", monthStart);
        assertTrue(repository.linkRefund(refund.transactionId, expense.transactionId));

        try (TransactionDb db = new TransactionDb(context)) {
            List<TransactionDb.CategoryTotal> totals = db.getExpenseCategories(monthStart, monthEnd);
            assertEquals(1, totals.size());
            assertEquals("생활", totals.get(0).name());
            assertEquals(-4_000L, totals.get(0).amount());

            List<Transaction> rows = db.getConsumptionTransactions(monthStart, monthEnd, "생활", "생활", 10);
            assertEquals(totals.get(0).count(), rows.size());
            Transaction listed = rows.get(0);
            assertEquals(refund.transactionId, listed.transactionId);
            assertEquals(Transaction.TYPE_REFUND, listed.kind);
            assertEquals("생활", listed.category);
            assertEquals(totals.get(0).amount(), -listed.amount);
            assertTrue(db.getConsumptionTransactions(monthStart, monthEnd, "", "기타", 10).isEmpty());
        }

        assertTrue(repository.setExcluded(expense.transactionId, true));
        try (TransactionDb db = new TransactionDb(context)) {
            assertTrue(db.getExpenseCategories(monthStart, monthEnd).isEmpty());
            assertTrue(db.getConsumptionTransactions(monthStart, monthEnd, "", "생활", 10).isEmpty());
        }
    }

    @Test public void failedQueueInsertRollsBackTransactionAndOriginalEvent() {
        SharedPreferences prefs = context.getSharedPreferences("integration_settings", Context.MODE_PRIVATE);
        String previous = prefs.getString("notion_data_source", null);
        prefs.edit().putString("notion_data_source", "qa-no-external-token").apply();
        TransactionRepository repository = new TransactionRepository(context);
        Transaction tx = sample("tx_atomic", "가상 가맹점");
        try {
            try (TransactionDb db = new TransactionDb(context)) {
                db.getWritableDatabase().execSQL("CREATE TRIGGER fail_sync_insert BEFORE INSERT ON sync_targets"
                        + " BEGIN SELECT RAISE(ABORT,'test queue failure'); END");
            }
            assertThrows(SQLiteException.class, () -> repository.addParsed(tx));
            try (TransactionDb db = new TransactionDb(context)) {
                assertNull(db.find(tx.transactionId));
                assertTrue(db.getNotificationEvents(tx.transactionId).isEmpty());
                assertEquals(0, db.pendingSyncCount());
                db.getWritableDatabase().execSQL("DROP TRIGGER fail_sync_insert");
            }
            assertTrue(repository.addParsed(tx));
            try (TransactionDb db = new TransactionDb(context)) {
                assertEquals(1, db.getDueSyncItems(NotionSync.TARGET, 10).size());
                assertTrue(db.getDueSyncItems(CalendarSync.TARGET_GOOGLE, 10).isEmpty());
            }
        } finally {
            prefs.edit().putString("notion_data_source", previous).apply();
        }
    }

    @Test public void staleSyncRevisionCannotMarkEditedTransactionAsSynced() {
        TransactionRepository repository = new TransactionRepository(context);
        Transaction tx = sample("tx_stale_job", "가맹점");
        assertTrue(repository.addParsed(tx));
        long revision;
        try (TransactionDb db = new TransactionDb(context)) {
            db.ensureSyncTarget(tx.transactionId, NotionSync.TARGET);
            revision = db.getDueSyncItems(NotionSync.TARGET, 1).get(0).revision;
        }
        assertTrue(repository.correct(tx.transactionId, 25_000, tx.kind, tx.merchant, tx.category,
                tx.paymentMethod, tx.occurredAt));
        try (TransactionDb db = new TransactionDb(context)) {
            assertFalse(db.markSyncSuccess(tx.transactionId, NotionSync.TARGET, "stale-remote-id", revision));
            TransactionDb.SyncItem current = db.getDueSyncItems(NotionSync.TARGET, 1).get(0);
            assertEquals(25_000, current.transaction.amount);
            assertNull(current.remoteId);
        }
    }

    @Test public void refreshingHistoryOnSameDestinationPreservesBackedOffRemoteDelete() {
        String target = NotionSync.TARGET;
        Transaction tx = sample("tx_remote_delete", "가맹점");
        assertTrue(new TransactionRepository(context).addParsed(tx));
        try (TransactionDb db = new TransactionDb(context)) {
            db.ensureSyncTarget(tx.transactionId, target);
            assertTrue(db.markSyncSuccess(tx.transactionId, target, "remote-page", 1));
            assertTrue(db.delete(tx.transactionId));
            db.enqueueRemoteDelete(tx.transactionId, List.of(target));
            db.markDeleteFailure(tx.transactionId, target, "offline");
            long originalRetry = db.nextRetryAt(target);
            assertTrue(originalRetry > System.currentTimeMillis());

            db.reconfigureSyncTarget(target, true, true);
            assertEquals(1, db.pendingTargetCount(target));
            assertEquals(originalRetry, db.nextRetryAt(target));
            db.retrySyncTarget(target);
            List<TransactionDb.DeleteItem> items = db.getDueDeleteItems(target, 10);
            assertEquals(1, items.size());
            assertEquals("remote-page", items.get(0).remoteId);

            db.reconfigureSyncTarget(target, true, false);
            assertTrue(db.getDueDeleteItems(target, 10).isEmpty());
        }
    }
}
