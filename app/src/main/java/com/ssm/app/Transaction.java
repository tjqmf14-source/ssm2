package com.ssm.app;

public final class Transaction {
    public static final String TYPE_EXPENSE = "expense";
    public static final String TYPE_INCOME = "income";
    public static final String TYPE_REFUND = "refund";
    public static final String TYPE_TRANSFER = "transfer";
    public static final String TYPE_REWARD = "reward";
    public static final String STATUS_CONFIRMED = "confirmed";
    public static final String STATUS_REVIEW = "review";
    public final long id;
    public final String transactionId;
    public final String sourceKey;
    public final String sourcePackage;
    public final String merchant;
    public final long amount;
    public final String type;
    public final String kind;
    public final String category;
    public final String paymentMethod;
    public final long occurredAt;
    public final String rawText;
    public final boolean manual;
    public final String status;
    public final boolean excluded;
    public final long deletedAt;
    public final String originalTransactionId;
    public final String reviewReason;
    public final long revision;
    final String notificationEventId;

    public Transaction(long id, String transactionId, String sourceKey, String sourcePackage,
                       String merchant, long amount, String type, String category, String paymentMethod,
                       long occurredAt, String rawText, boolean manual) {
        this(id, transactionId, sourceKey, sourcePackage, merchant, amount, type, category,
                paymentMethod, occurredAt, rawText, manual, STATUS_CONFIRMED, false, 0, null, "", 1);
    }

    public Transaction(long id, String transactionId, String sourceKey, String sourcePackage,
                       String merchant, long amount, String kind, String category, String paymentMethod,
                       long occurredAt, String rawText, boolean manual, String status, boolean excluded,
                       long deletedAt, String originalTransactionId, String reviewReason, long revision) {
        this(id, transactionId, sourceKey, sourcePackage, merchant, amount, kind, category, paymentMethod,
                occurredAt, rawText, manual, status, excluded, deletedAt, originalTransactionId, reviewReason,
                revision, null);
    }

    Transaction(long id, String transactionId, String sourceKey, String sourcePackage,
                String merchant, long amount, String kind, String category, String paymentMethod,
                long occurredAt, String rawText, boolean manual, String status, boolean excluded,
                long deletedAt, String originalTransactionId, String reviewReason, long revision,
                String notificationEventId) {
        this.id = id;
        this.transactionId = transactionId;
        this.sourceKey = sourceKey;
        this.sourcePackage = sourcePackage;
        this.merchant = merchant;
        this.amount = amount;
        this.type = kind;
        this.kind = kind;
        this.category = category;
        this.paymentMethod = paymentMethod;
        this.occurredAt = occurredAt;
        this.rawText = rawText;
        this.manual = manual;
        this.status = status;
        this.excluded = excluded;
        this.deletedAt = deletedAt;
        this.originalTransactionId = originalTransactionId;
        this.reviewReason = reviewReason;
        this.revision = revision;
        this.notificationEventId = notificationEventId;
    }

    public boolean isExpense() { return TYPE_EXPENSE.equals(kind); }
    public boolean needsReview() { return STATUS_REVIEW.equals(status); }
    public boolean isDeleted() { return deletedAt > 0; }
    public boolean isSyncable() { return !isDeleted() && !needsReview() && !excluded; }

    public static boolean isValidKind(String kind) {
        return TYPE_EXPENSE.equals(kind) || TYPE_INCOME.equals(kind) || TYPE_REFUND.equals(kind)
                || TYPE_TRANSFER.equals(kind) || TYPE_REWARD.equals(kind);
    }

    Transaction withReviewReason(String reason) {
        return new Transaction(id, transactionId, sourceKey, sourcePackage, merchant, amount, kind,
                category, paymentMethod, occurredAt, rawText, manual, STATUS_REVIEW, excluded,
                deletedAt, originalTransactionId, reason, revision);
    }
}
