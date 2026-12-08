package com.ssm.app;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;

import java.util.List;
import java.util.UUID;

public final class TransactionRepository {
    /** Serializes ledger transitions with external sync work and backup restoration. */
    public static final Object SYNC_LOCK = new Object();

    private final Context context;

    public TransactionRepository(Context context) { this.context = context.getApplicationContext(); }

    public boolean addParsed(Transaction transaction) {
        return addParsed(transaction, System.currentTimeMillis());
    }

    public boolean addParsed(Transaction transaction, long receivedAt) {
        if (transaction == null || transaction.amount <= 0 || !Transaction.isValidKind(transaction.kind)) return false;
        return write((db, targets) -> {
            Transaction prepared = transaction;
            String eventId = transaction.notificationEventId != null ? transaction.notificationEventId
                    : TransactionId.notificationEvent(transaction.sourcePackage, transaction.sourceKey,
                            transaction.occurredAt, transaction.rawText);
            if (!transaction.manual) {
                if (db.hasNotificationEvent(eventId, transaction)) return false;
                if (!db.duplicateCandidates(transaction, 1).isEmpty()) {
                    String reason = transaction.reviewReason.isBlank() ? "중복 의심" : "중복 의심 · " + transaction.reviewReason;
                    prepared = transaction.withReviewReason(reason);
                }
                String rule = db.findMerchantRule(transaction.merchant);
                if (rule != null) prepared = withCategory(prepared, rule);
            }

            if (db.insertOrIgnore(prepared) <= 0) return false;
            if (!prepared.manual) {
                db.saveNotificationEvent(new TransactionDb.NotificationEvent(eventId, prepared.transactionId,
                        prepared.sourcePackage, prepared.sourceKey, receivedAt, prepared.occurredAt,
                        NotificationParser.minimizeRawText(prepared.rawText), NotificationParser.VERSION));
            }
            if (prepared.isSyncable()) enroll(db, prepared.transactionId, targets);
            return true;
        });
    }

    public Transaction createManual(long amount, String kind, String merchant, String category, String paymentMethod) {
        return createManual(amount, kind, merchant, category, paymentMethod, System.currentTimeMillis());
    }

    public Transaction createManual(long amount, String kind, String merchant, String category,
                                    String paymentMethod, long occurredAt) {
        if (amount <= 0 || !Transaction.isValidKind(kind) || merchant == null || merchant.isBlank()) {
            throw new IllegalArgumentException("Invalid manual transaction");
        }
        String key = "manual:" + UUID.randomUUID();
        String id = TransactionId.create("manual", key, amount, kind, occurredAt, merchant);
        boolean refund = Transaction.TYPE_REFUND.equals(kind);
        Transaction tx = new Transaction(0L, id, key, "manual", merchant.trim(), amount, kind,
                defaultLabel(category), defaultLabel(paymentMethod), occurredAt, "직접 입력", true,
                refund ? Transaction.STATUS_REVIEW : Transaction.STATUS_CONFIRMED, false, 0, null,
                refund ? "원거래 확인" : "", 1);
        addParsed(tx);
        return tx;
    }

    public boolean correct(String transactionId, long amount, String kind, String merchant,
                           String category, String paymentMethod, long occurredAt) {
        if (amount <= 0 || !Transaction.isValidKind(kind) || merchant == null || merchant.isBlank()) return false;
        return write((db, targets) -> {
            Transaction old = db.find(transactionId);
            if (old == null) return false;
            long refunded = db.getRefundedAmount(transactionId);
            if (refunded > 0 && (!Transaction.TYPE_EXPENSE.equals(kind) || amount < refunded
                    || db.hasRefundBefore(transactionId, occurredAt))) return false;

            boolean refund = Transaction.TYPE_REFUND.equals(kind);
            String originalId = refund ? old.originalTransactionId : null;
            if (originalId != null && !canLinkRefund(db, old.transactionId, originalId, amount, occurredAt)) return false;
            boolean unresolvedRefund = refund && originalId == null;
            String status = unresolvedRefund ? Transaction.STATUS_REVIEW : old.status;
            String reason = unresolvedRefund && !old.reviewReason.contains("원거래") ? "원거래 확인" : old.reviewReason;
            Transaction fixed = new Transaction(old.id, old.transactionId, old.sourceKey, old.sourcePackage,
                    merchant.trim(), amount, kind, defaultLabel(category), defaultLabel(paymentMethod), occurredAt,
                    old.rawText, old.manual, status, old.excluded, 0, originalId, reason, old.revision);
            if (!db.updateWithHistory(old, fixed, "edit")) return false;

            // Corrections apply the category to the parser's original name and the corrected alias.
            db.saveMerchantRule(old.merchant, fixed.category);
            db.saveMerchantRule(fixed.merchant, fixed.category);
            if (fixed.isSyncable()) db.resetSyncTargets(transactionId, targets);
            return true;
        });
    }

    public boolean confirm(String transactionId) {
        return write((db, targets) -> {
            Transaction tx = db.find(transactionId);
            if (tx == null || !tx.needsReview() || tx.excluded || !confirmedRefundIsValid(db, tx)) return false;
            if (!db.changeState(tx, Transaction.STATUS_CONFIRMED, false, 0, tx.originalTransactionId, "", "confirm")) return false;
            enroll(db, transactionId, targets);
            db.resetSyncTargets(transactionId, targets);
            return true;
        });
    }

    public boolean ignore(String transactionId) { return setExcluded(transactionId, true, "ignore"); }

    public boolean setExcluded(String transactionId, boolean excluded) {
        return setExcluded(transactionId, excluded, excluded ? "exclude" : "include");
    }

    private boolean setExcluded(String transactionId, boolean excluded, String action) {
        return write((db, targets) -> {
            Transaction tx = db.find(transactionId);
            if (tx == null || tx.excluded == excluded) return false;
            if (!db.changeState(tx, tx.status, excluded, 0, tx.originalTransactionId, tx.reviewReason, action)) return false;
            if (!excluded && !tx.needsReview()) db.resetSyncTargets(transactionId, targets);
            return true;
        });
    }

    public boolean linkRefund(String refundId, String originalTransactionId) {
        return write((db, targets) -> {
            Transaction refund = db.find(refundId);
            if (refund == null || !Transaction.TYPE_REFUND.equals(refund.kind)
                    || !canLinkRefund(db, refundId, originalTransactionId, refund.amount, refund.occurredAt)) return false;
            if (!refund.needsReview() && originalTransactionId.equals(refund.originalTransactionId)) return false;
            boolean wasInReview = refund.needsReview();
            if (!db.changeState(refund, Transaction.STATUS_CONFIRMED, refund.excluded, 0,
                    originalTransactionId, "", "link_refund")) return false;
            if (!refund.excluded) {
                if (wasInReview) enroll(db, refundId, targets);
                db.resetSyncTargets(refundId, targets);
            }
            return true;
        });
    }

    public boolean mergeDuplicate(String duplicateId, String keepId) {
        return write((db, targets) -> {
            Transaction duplicate = db.find(duplicateId);
            Transaction keep = db.find(keepId);
            if (duplicate == null || keep == null || !duplicate.needsReview() || !keep.isSyncable()) return false;
            if (!db.isDuplicateCandidate(duplicate, keep)) return false;
            if (!db.changeState(duplicate, duplicate.status, duplicate.excluded, System.currentTimeMillis(),
                    keepId, "중복 병합", "merge_duplicate")) return false;
            db.moveNotificationEvents(duplicateId, keepId);
            db.recordHistory(keep, "merge_source");
            return true;
        });
    }

    public boolean delete(String transactionId) { return delete(transactionId, false); }

    public boolean delete(String transactionId, boolean deleteRemotely) {
        return write((db, targets) -> {
            if (!db.delete(transactionId)) return false;
            if (deleteRemotely) db.enqueueRemoteDelete(transactionId, targets);
            return true;
        });
    }

    public boolean restore(String transactionId) {
        return write((db, targets) -> {
            Transaction tx = db.findIncludingTrash(transactionId);
            if (tx == null || !tx.isDeleted()) return false;
            boolean merged = "중복 병합".equals(tx.reviewReason);
            boolean requiresRefundReview = Transaction.TYPE_REFUND.equals(tx.kind)
                    && (merged || !confirmedRefundIsValid(db, tx));
            String status = merged || requiresRefundReview ? Transaction.STATUS_REVIEW : tx.status;
            String originalId = merged || requiresRefundReview ? null : tx.originalTransactionId;
            String reason = requiresRefundReview ? "원거래 확인" : merged ? "중복 의심" : tx.reviewReason;
            if (!db.changeState(tx, status, tx.excluded, 0, originalId, reason, merged ? "undo_merge" : "restore")) return false;
            if (merged) db.restoreNotificationEvents(transactionId);
            db.cancelRemoteDelete(transactionId);
            if (Transaction.STATUS_CONFIRMED.equals(status) && !tx.excluded) {
                db.resetSyncTargets(transactionId, targets);
            }
            return true;
        });
    }

    private boolean write(LedgerWrite operation) {
        synchronized (SYNC_LOCK) {
            try (TransactionDb db = new TransactionDb(context)) {
                SQLiteDatabase connection = db.getWritableDatabase();
                connection.beginTransaction();
                try {
                    if (!operation.apply(db, IntegrationSettings.targets(context))) return false;
                    connection.setTransactionSuccessful();
                } finally { connection.endTransaction(); }
            }
        }
        try {
            SyncCoordinator.schedule(context);
        } catch (RuntimeException failure) {
            // Scheduling can be retried from the durable queue. The ledger write is already committed.
            Log.w("SSMLedger", "Could not schedule external sync", failure);
        }
        SsmWidgetHelper.updateAll(context);
        return true;
    }

    private static boolean confirmedRefundIsValid(TransactionDb db, Transaction tx) {
        return !Transaction.TYPE_REFUND.equals(tx.kind)
                || canLinkRefund(db, tx.transactionId, tx.originalTransactionId, tx.amount, tx.occurredAt);
    }

    private static boolean canLinkRefund(TransactionDb db, String refundId, String originalId,
                                         long amount, long occurredAt) {
        Transaction original = db.find(originalId);
        if (original == null || !original.isExpense() || original.needsReview() || original.excluded
                || original.occurredAt > occurredAt || amount > original.amount) return false;
        return db.linkedRefundAmount(originalId, refundId) <= original.amount - amount;
    }

    private static void enroll(TransactionDb db, String transactionId, List<String> targets) {
        for (String target : targets) db.ensureSyncTarget(transactionId, target);
    }

    private static Transaction withCategory(Transaction tx, String category) {
        return new Transaction(tx.id, tx.transactionId, tx.sourceKey, tx.sourcePackage, tx.merchant,
                tx.amount, tx.kind, category, tx.paymentMethod, tx.occurredAt, tx.rawText, tx.manual,
                tx.status, tx.excluded, tx.deletedAt, tx.originalTransactionId, tx.reviewReason, tx.revision);
    }

    private static String defaultLabel(String value) { return value == null || value.isBlank() ? "기타" : value.trim(); }

    @FunctionalInterface
    private interface LedgerWrite {
        boolean apply(TransactionDb db, List<String> targets);
    }
}
