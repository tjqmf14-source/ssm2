package com.ssm.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import org.json.JSONException;
import org.json.JSONObject;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class TransactionDb extends SQLiteOpenHelper implements AutoCloseable {
    private static final String DB_NAME = "ssm.db";
    private static final int DB_VERSION = 5;
    private static final String ELIGIBLE = "deleted_at=0 AND status='confirmed' AND excluded=0";
    private static final String ELIGIBLE_TX = "t.deleted_at=0 AND t.status='confirmed' AND t.excluded=0";
    private static final String ELIGIBLE_ORIGINAL = "o.deleted_at=0 AND o.status='confirmed' AND o.excluded=0 AND o.kind='expense'";
    private static final String CONSUMPTION = "(t.kind='expense' OR (t.kind='refund' AND " + ELIGIBLE_ORIGINAL + "))";
    private static final String EFFECTIVE_CATEGORY = "CASE WHEN t.kind='refund' THEN o.category ELSE t.category END";
    private static final String CONSUMPTION_ROWS = " FROM transactions t LEFT JOIN transactions o"
            + " ON o.transaction_id=t.original_transaction_id WHERE " + ELIGIBLE_TX + " AND " + CONSUMPTION
            + " AND t.occurred_at>=? AND t.occurred_at<?";
    private static final long DUPLICATE_WINDOW_MS = 120_000L;
    private static final String[] TRANSACTION_COLUMNS = {"id", "transaction_id", "source_key",
            "source_package", "merchant", "amount", "type", "category", "payment_method",
            "occurred_at", "raw_text", "manual", "kind", "status", "excluded", "deleted_at",
            "original_transaction_id", "review_reason", "revision"};

    public TransactionDb(Context context) { this(context, DB_NAME); }

    TransactionDb(Context context, String databaseName) { super(context, databaseName, null, DB_VERSION); }

    @Override public void onCreate(SQLiteDatabase db) {
        createSchema(db);
        addLedgerSchema(db);
        SsmGameEngine.ensureSchema(db);
    }

    private static void createSchema(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS transactions (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "transaction_id TEXT NOT NULL UNIQUE," +
                "source_key TEXT NOT NULL," +
                "source_package TEXT NOT NULL," +
                "merchant TEXT NOT NULL," +
                "amount INTEGER NOT NULL," +
                "type TEXT NOT NULL," +
                "category TEXT NOT NULL," +
                "payment_method TEXT NOT NULL," +
                "occurred_at INTEGER NOT NULL," +
                "raw_text TEXT NOT NULL," +
                "manual INTEGER NOT NULL DEFAULT 0," +
                "created_at INTEGER NOT NULL," +
                "updated_at INTEGER NOT NULL)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_tx_time ON transactions(occurred_at DESC)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_tx_type_time ON transactions(type, occurred_at DESC)");

        db.execSQL("CREATE TABLE IF NOT EXISTS sync_targets (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "transaction_id TEXT NOT NULL," +
                "target TEXT NOT NULL," +
                "status TEXT NOT NULL DEFAULT 'pending'," +
                "remote_id TEXT," +
                "attempts INTEGER NOT NULL DEFAULT 0," +
                "last_error TEXT," +
                "next_retry_at INTEGER NOT NULL DEFAULT 0," +
                "updated_at INTEGER NOT NULL," +
                "UNIQUE(transaction_id, target))");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_sync_pending ON sync_targets(status, next_retry_at)");

        db.execSQL("CREATE TABLE IF NOT EXISTS delete_queue (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "transaction_id TEXT NOT NULL," +
                "target TEXT NOT NULL," +
                "remote_id TEXT NOT NULL," +
                "attempts INTEGER NOT NULL DEFAULT 0," +
                "last_error TEXT," +
                "next_retry_at INTEGER NOT NULL DEFAULT 0," +
                "updated_at INTEGER NOT NULL," +
                "UNIQUE(transaction_id, target))");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_delete_pending ON delete_queue(next_retry_at)");

        db.execSQL("CREATE TABLE IF NOT EXISTS merchant_rules (" +
                "merchant_key TEXT PRIMARY KEY," +
                "category TEXT NOT NULL," +
                "updated_at INTEGER NOT NULL)");
    }

    private static void addLedgerSchema(SQLiteDatabase db) {
        db.execSQL("ALTER TABLE transactions ADD COLUMN kind TEXT NOT NULL DEFAULT 'expense'");
        db.execSQL("ALTER TABLE transactions ADD COLUMN status TEXT NOT NULL DEFAULT 'confirmed'");
        db.execSQL("ALTER TABLE transactions ADD COLUMN excluded INTEGER NOT NULL DEFAULT 0");
        db.execSQL("ALTER TABLE transactions ADD COLUMN deleted_at INTEGER NOT NULL DEFAULT 0");
        db.execSQL("ALTER TABLE transactions ADD COLUMN original_transaction_id TEXT");
        db.execSQL("ALTER TABLE transactions ADD COLUMN review_reason TEXT NOT NULL DEFAULT ''");
        db.execSQL("ALTER TABLE transactions ADD COLUMN revision INTEGER NOT NULL DEFAULT 1");
        db.execSQL("UPDATE transactions SET kind=type WHERE kind!=type");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_tx_active_kind_time ON transactions(deleted_at,kind,occurred_at DESC)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_tx_review ON transactions(status,deleted_at,excluded,occurred_at DESC)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_tx_original ON transactions(original_transaction_id)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_tx_candidate ON transactions(kind,amount,occurred_at)");
        db.execSQL("CREATE TABLE notification_events (event_id TEXT PRIMARY KEY NOT NULL,"
                + "transaction_id TEXT NOT NULL,owner_transaction_id TEXT NOT NULL,source_package TEXT NOT NULL,"
                + "source_key TEXT NOT NULL,received_at INTEGER NOT NULL,occurred_at INTEGER NOT NULL,"
                + "raw_text TEXT NOT NULL,parser_version INTEGER NOT NULL)");
        db.execSQL("CREATE INDEX idx_notification_owner ON notification_events(transaction_id,received_at)");
        db.execSQL("CREATE INDEX idx_notification_post ON notification_events(source_package,source_key,occurred_at)");
        db.execSQL("CREATE TABLE edit_history (id INTEGER PRIMARY KEY AUTOINCREMENT,transaction_id TEXT NOT NULL,"
                + "changed_at INTEGER NOT NULL,action TEXT NOT NULL,previous_snapshot TEXT NOT NULL)");
        db.execSQL("CREATE INDEX idx_edit_history_tx ON edit_history(transaction_id,changed_at DESC,id DESC)");
        LedgerPreferences.ensureSchema(db);
        // Existing mappings stay available for audit or verified reconnection. Upgrading never resumes a service.
        db.execSQL("UPDATE sync_targets SET status='paused'");
        db.execSQL("UPDATE delete_queue SET next_retry_at=" + Long.MAX_VALUE);
    }

    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.beginTransaction();
            try {
                db.execSQL("ALTER TABLE transactions RENAME TO transactions_v1");
                createSchema(db);
                db.execSQL("INSERT OR IGNORE INTO transactions(" +
                        "transaction_id,source_key,source_package,merchant,amount,type,category,payment_method,occurred_at,raw_text,manual,created_at,updated_at) " +
                        "SELECT 'legacy_' || id,source_key,source_package,merchant,amount,type,'기타','기타',occurred_at,raw_text,0,created_at,created_at FROM transactions_v1");
                db.execSQL("DROP TABLE transactions_v1");
                db.setTransactionSuccessful();
            } finally { db.endTransaction(); }
        }
        if (oldVersion < 3) {
            db.execSQL("CREATE TABLE IF NOT EXISTS delete_queue (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "transaction_id TEXT NOT NULL," +
                    "target TEXT NOT NULL," +
                    "remote_id TEXT NOT NULL," +
                    "attempts INTEGER NOT NULL DEFAULT 0," +
                    "last_error TEXT," +
                    "next_retry_at INTEGER NOT NULL DEFAULT 0," +
                    "updated_at INTEGER NOT NULL," +
                    "UNIQUE(transaction_id, target))");
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_delete_pending ON delete_queue(next_retry_at)");
        }
        if (oldVersion < 4) {
            addLedgerSchema(db);
            // The old schema stored one original snapshot per automatic transaction.
            try (Cursor c = db.rawQuery("SELECT transaction_id,source_package,source_key,created_at,occurred_at,raw_text"
                    + " FROM transactions WHERE manual=0", null)) {
                while (c.moveToNext()) {
                    NotificationEvent event = new NotificationEvent("legacy_event_" + c.getString(0),
                            c.getString(0), c.getString(1), c.getString(2), c.getLong(3), c.getLong(4),
                            NotificationParser.minimizeRawText(c.getString(5)), 0);
                    db.insertOrThrow("notification_events", null, eventValues(event));
                }
            }
        }
        if (oldVersion < 5) {
            SsmGameEngine.ensureSchema(db);
        }
    }

    public long insertOrIgnore(Transaction tx) {
        long now = System.currentTimeMillis();
        ContentValues v = values(tx);
        v.put("created_at", now);
        v.put("updated_at", now);
        return getWritableDatabase().insertWithOnConflict("transactions", null, v, SQLiteDatabase.CONFLICT_IGNORE);
    }

    public boolean update(Transaction tx) {
        ContentValues v = values(tx);
        v.put("revision", tx.revision + 1);
        v.put("updated_at", System.currentTimeMillis());
        return getWritableDatabase().update("transactions", v, "transaction_id=? AND revision=?",
                new String[]{tx.transactionId, Long.toString(tx.revision)}) > 0;
    }

    public boolean delete(String transactionId) {
        Transaction tx = find(transactionId);
        if (tx == null) return false;
        return changeState(tx, tx.status, tx.excluded, System.currentTimeMillis(),
                tx.originalTransactionId, tx.reviewReason, "trash");
    }

    void enqueueRemoteDelete(String transactionId, List<String> targets) {
        for (String target : targets) {
            getWritableDatabase().execSQL("INSERT OR REPLACE INTO delete_queue"
                            + " (transaction_id,target,remote_id,attempts,next_retry_at,updated_at)"
                            + " SELECT transaction_id,target,COALESCE(remote_id,''),0,0,? FROM sync_targets"
                            + " WHERE transaction_id=? AND target=? AND status!='paused'",
                    new Object[]{System.currentTimeMillis(), transactionId, target});
        }
    }

    void cancelRemoteDelete(String transactionId) {
        getWritableDatabase().delete("delete_queue", "transaction_id=?", new String[]{transactionId});
    }

    public void ensureSyncTarget(String transactionId, String target) {
        ContentValues v = new ContentValues();
        v.put("transaction_id", transactionId);
        v.put("target", target);
        v.put("status", "pending");
        v.put("attempts", 0);
        v.put("next_retry_at", 0);
        v.put("updated_at", System.currentTimeMillis());
        getWritableDatabase().insertWithOnConflict("sync_targets", null, v, SQLiteDatabase.CONFLICT_IGNORE);
    }

    public void resetSyncTargets(String transactionId) {
        resetSyncTargets(transactionId, null);
    }

    void resetSyncTargets(String transactionId, List<String> connectedTargets) {
        String selection = "transaction_id=? AND status!='paused'";
        if (connectedTargets == null) {
            getWritableDatabase().update("sync_targets", pendingValues(), selection, new String[]{transactionId});
            return;
        }
        for (String target : connectedTargets) {
            getWritableDatabase().update("sync_targets", pendingValues(), selection + " AND target=?",
                    new String[]{transactionId, target});
        }
    }

    private static ContentValues pendingValues() {
        ContentValues v = new ContentValues();
        v.put("status", "pending");
        v.put("attempts", 0);
        v.put("next_retry_at", 0);
        v.putNull("last_error");
        v.put("updated_at", System.currentTimeMillis());
        return v;
    }

    public void reconfigureSyncTarget(String target, boolean includeHistory, boolean keepRemoteIds) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            if (keepRemoteIds) {
                db.execSQL("UPDATE sync_targets SET status='paused' WHERE target=? AND NOT EXISTS"
                                + " (SELECT 1 FROM delete_queue q WHERE q.transaction_id=sync_targets.transaction_id"
                                + " AND q.target=sync_targets.target)", new Object[]{target});
            } else {
                db.delete("delete_queue", "target=?", new String[]{target});
                db.delete("sync_targets", "target=?", new String[]{target});
            }
            if (includeHistory) {
                db.execSQL("INSERT OR IGNORE INTO sync_targets (transaction_id,target,status,updated_at)"
                                + " SELECT transaction_id,?,'pending',? FROM transactions WHERE " + ELIGIBLE,
                        new Object[]{target, System.currentTimeMillis()});
                db.update("sync_targets", pendingValues(), "target=? AND transaction_id IN"
                        + "(SELECT transaction_id FROM transactions WHERE " + ELIGIBLE + ")", new String[]{target});
            }
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
    }

    public void retrySyncTarget(String target) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.update("sync_targets", pendingValues(), "target=? AND status IN ('pending','failed')",
                    new String[]{target});
            ContentValues deletionValues = pendingValues();
            deletionValues.remove("status");
            db.update("delete_queue", deletionValues, "target=?", new String[]{target});
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
    }

    public void markSyncSuccess(String transactionId, String target, String remoteId) {
        Transaction current = find(transactionId);
        if (current != null) markSyncSuccess(transactionId, target, remoteId, current.revision);
    }

    public boolean markSyncSuccess(String transactionId, String target, String remoteId, long revision) {
        ContentValues v = new ContentValues();
        v.put("status", "synced");
        v.put("remote_id", remoteId);
        v.putNull("last_error");
        v.put("updated_at", System.currentTimeMillis());
        return getWritableDatabase().update("sync_targets", v,
                "transaction_id=? AND target=? AND status!='paused' AND EXISTS (SELECT 1 FROM transactions t"
                        + " WHERE t.transaction_id=sync_targets.transaction_id AND revision=? AND " + ELIGIBLE_TX + ")",
                new String[]{transactionId, target, Long.toString(revision)}) > 0;
    }

    public void markSyncFailure(String transactionId, String target, String error) {
        markSyncFailure(transactionId, target, error, false);
    }

    public void markSyncFailure(String transactionId, String target, String error, boolean terminal) {
        int attempts = getAttempts("sync_targets", transactionId, target) + 1;
        ContentValues v = failureValues(attempts, error);
        v.put("status", terminal ? "failed" : "pending");
        getWritableDatabase().update("sync_targets", v, "transaction_id=? AND target=? AND status!='paused'",
                new String[]{transactionId, target});
    }

    public void markDeleteSuccess(String transactionId, String target) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            if (db.delete("delete_queue", "transaction_id=? AND target=?", new String[]{transactionId, target}) > 0) {
                ContentValues reset = pendingValues();
                reset.putNull("remote_id");
                db.update("sync_targets", reset, "transaction_id=? AND target=? AND status!='paused'",
                        new String[]{transactionId, target});
            }
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
    }

    public void markDeleteFailure(String transactionId, String target, String error) {
        markDeleteFailure(transactionId, target, error, false);
    }

    public void markDeleteFailure(String transactionId, String target, String error, boolean terminal) {
        int attempts = getAttempts("delete_queue", transactionId, target) + 1;
        ContentValues v = failureValues(attempts, error);
        if (terminal) v.put("next_retry_at", Long.MAX_VALUE);
        getWritableDatabase().update("delete_queue", v, "transaction_id=? AND target=?", new String[]{transactionId, target});
    }

    private static final String PENDING_UPSERTS = " FROM sync_targets s JOIN transactions t"
            + " ON t.transaction_id=s.transaction_id WHERE s.status='pending' AND " + ELIGIBLE_TX;
    private static final String PENDING_DELETIONS = " FROM delete_queue s WHERE s.next_retry_at < " + Long.MAX_VALUE;

    public int pendingSyncCount() { return pendingTargetCount(null); }

    public int pendingTargetCount(String target) {
        String scope = target == null ? "" : " AND s.target=?";
        String[] args = target == null ? null : new String[]{target};
        return (int) scalar("SELECT COUNT(*)" + PENDING_UPSERTS + scope, args)
                + (int) scalar("SELECT COUNT(*)" + PENDING_DELETIONS + scope, args);
    }

    public int pendingCalendarCount() {
        return pendingTargetCount(CalendarSync.TARGET_GOOGLE) + pendingTargetCount(CalendarSync.TARGET_SAMSUNG);
    }

    public long nextRetryAt() { return nextRetryAt(null); }

    public long nextRetryAt(String target) {
        String scope = target == null ? "" : " AND s.target=?";
        String[] args = target == null ? null : new String[]{target, target};
        return scalar("SELECT COALESCE(MIN(retry),0) FROM (SELECT s.next_retry_at AS retry"
                + PENDING_UPSERTS + scope + " UNION ALL SELECT s.next_retry_at" + PENDING_DELETIONS + scope + ")", args);
    }

    public List<SyncItem> getDueSyncItems(int limit) { return getDueSyncItems(null, limit); }

    public List<SyncItem> getDueSyncItems(String target, int limit) {
        List<SyncItem> out = new ArrayList<>();
        String sql = "SELECT t." + String.join(",t.", TRANSACTION_COLUMNS) + ",s.target,s.attempts,s.remote_id"
                + PENDING_UPSERTS + " AND s.next_retry_at<=?" + (target == null ? "" : " AND s.target=?")
                + " ORDER BY s.updated_at ASC,s.id ASC LIMIT ?";
        try (Cursor c = getReadableDatabase().rawQuery(sql, dueArgs(target, limit))) {
            int offset = TRANSACTION_COLUMNS.length;
            while (c.moveToNext()) {
                out.add(new SyncItem(fromCursor(c), c.getString(offset), c.getInt(offset + 1), c.getString(offset + 2)));
            }
        }
        return out;
    }

    public List<DeleteItem> getDueDeleteItems(int limit) { return getDueDeleteItems(null, limit); }

    public List<DeleteItem> getDueDeleteItems(String target, int limit) {
        List<DeleteItem> out = new ArrayList<>();
        String sql = "SELECT s.transaction_id,s.target,s.remote_id,s.attempts" + PENDING_DELETIONS
                + " AND s.next_retry_at<=?" + (target == null ? "" : " AND s.target=?")
                + " ORDER BY s.updated_at ASC,s.id ASC LIMIT ?";
        try (Cursor c = getReadableDatabase().rawQuery(sql, dueArgs(target, limit))) {
            while (c.moveToNext()) out.add(new DeleteItem(c.getString(0), c.getString(1), c.getString(2), c.getInt(3)));
        }
        return out;
    }

    private static String[] dueArgs(String target, int limit) {
        String now = Long.toString(System.currentTimeMillis());
        String batch = Integer.toString(Math.max(1, Math.min(limit, 100)));
        return target == null ? new String[]{now, batch} : new String[]{now, target, batch};
    }

    public Transaction find(String transactionId) {
        Transaction tx = findIncludingTrash(transactionId);
        return tx != null && !tx.isDeleted() ? tx : null;
    }

    public Transaction findIncludingTrash(String transactionId) {
        if (transactionId == null) return null;
        try (Cursor c = getReadableDatabase().query("transactions", TRANSACTION_COLUMNS,
                "transaction_id=?", new String[]{transactionId}, null, null, null, "1")) {
            return c.moveToFirst() ? fromCursor(c) : null;
        }
    }

    public List<Transaction> getRecent(int limit) {
        return transactions("deleted_at=0", null, "occurred_at DESC,id DESC", limit);
    }

    public List<Transaction> getReview(int limit) {
        return transactions("deleted_at=0 AND status='review' AND excluded=0", null,
                "occurred_at DESC,id DESC", limit);
    }

    public int reviewCount() {
        return (int) scalar("SELECT COUNT(*) FROM transactions WHERE deleted_at=0 AND status='review' AND excluded=0", null);
    }

    public List<Transaction> getTrash(int limit) {
        return transactions("deleted_at>0", null, "deleted_at DESC,id DESC", limit);
    }

    public List<Transaction> getTransactions(long start, long end, String type, String query, int limit) {
        return getTransactions(start, end, type, query, null, limit);
    }

    public List<Transaction> getTransactions(long start, long end, String type, String query,
                                             String category, int limit) {
        return getTransactions(start, end, type, query, category, limit, 0);
    }

    public List<Transaction> getTransactions(long start, long end, String type, String query,
                                             String category, int limit, int offset) {
        String selection = "deleted_at=0 AND occurred_at>=? AND occurred_at<?";
        List<String> args = new ArrayList<>(List.of(String.valueOf(start), String.valueOf(end)));
        if (type != null) {
            selection += " AND kind=?";
            args.add(type);
        }
        if (category != null) {
            selection += " AND category=?";
            args.add(category);
        }
        if (query != null && !query.isBlank()) {
            selection += " AND (instr(lower(merchant),lower(?))>0"
                    + " OR instr(lower(category),lower(?))>0"
                    + " OR instr(lower(payment_method),lower(?))>0)";
            args.addAll(List.of(query, query, query));
        }
        return transactions(selection, args.toArray(new String[0]), "occurred_at DESC,id DESC", limit, offset);
    }

    private List<Transaction> transactions(String selection, String[] args, String order, int limit) {
        return transactions(selection, args, order, limit, 0);
    }

    private List<Transaction> transactions(String selection, String[] args, String order, int limit, int offset) {
        List<Transaction> out = new ArrayList<>();
        String page = Math.max(0, offset) + "," + Math.max(0, limit);
        try (Cursor c = getReadableDatabase().query("transactions", TRANSACTION_COLUMNS, selection,
                args, null, null, order, page)) {
            while (c.moveToNext()) out.add(fromCursor(c));
        }
        return out;
    }

    public List<Transaction> getDuplicateCandidates(String transactionId, int limit) {
        Transaction tx = find(transactionId);
        return tx == null ? List.of() : duplicateCandidates(tx, limit);
    }

    List<Transaction> duplicateCandidates(Transaction tx, int limit) {
        if (tx.manual || limit <= 0) return List.of();
        List<Transaction> candidates = new ArrayList<>();
        String[] args = { tx.transactionId, tx.sourcePackage, tx.kind, Long.toString(tx.amount),
                Long.toString(tx.occurredAt - DUPLICATE_WINDOW_MS), Long.toString(tx.occurredAt + DUPLICATE_WINDOW_MS) };
        try (Cursor c = getReadableDatabase().query("transactions", TRANSACTION_COLUMNS,
                "deleted_at=0 AND excluded=0 AND manual=0 AND transaction_id!=? AND source_package!=?"
                        + " AND kind=? AND amount=? AND occurred_at BETWEEN ? AND ?", args,
                null, null, "occurred_at DESC,id DESC")) {
            while (c.moveToNext() && candidates.size() < limit) {
                Transaction candidate = fromCursor(c);
                if (isDuplicateCandidate(tx, candidate)) candidates.add(candidate);
            }
        }
        return candidates;
    }

    boolean isDuplicateCandidate(Transaction first, Transaction second) {
        return !first.manual && !second.manual && !first.transactionId.equals(second.transactionId)
                && !first.sourcePackage.equals(second.sourcePackage) && first.kind.equals(second.kind)
                && first.amount == second.amount && second.occurredAt >= first.occurredAt - DUPLICATE_WINDOW_MS
                && second.occurredAt <= first.occurredAt + DUPLICATE_WINDOW_MS
                && similarMerchants(first.merchant, second.merchant);
    }

    private static boolean similarMerchants(String first, String second) {
        String normalizedFirst = merchantIdentity(first);
        String normalizedSecond = merchantIdentity(second);
        if (normalizedFirst.length() < 2 || normalizedSecond.length() < 2
                || "거래".equals(normalizedFirst) || "거래".equals(normalizedSecond)) return false;
        if (normalizedFirst.equals(normalizedSecond)) return true;
        String shorter = normalizedFirst.length() <= normalizedSecond.length() ? normalizedFirst : normalizedSecond;
        String longer = normalizedFirst.length() <= normalizedSecond.length() ? normalizedSecond : normalizedFirst;
        return shorter.length() >= 4 && longer.length() - shorter.length() <= 5 && longer.startsWith(shorter);
    }

    private static String merchantIdentity(String merchant) {
        return Normalizer.normalize(merchant, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{Nd}]+", "");
    }

    public List<CategoryTotal> getExpenseCategories(long start, long end) {
        List<CategoryTotal> totals = new ArrayList<>();
        String sql = "SELECT " + EFFECTIVE_CATEGORY + " AS bucket,"
                + " SUM(CASE WHEN t.kind='refund' THEN -t.amount ELSE t.amount END) AS total,COUNT(*)"
                + CONSUMPTION_ROWS + " GROUP BY bucket ORDER BY total DESC,bucket ASC";
        try (Cursor c = getReadableDatabase().rawQuery(sql, periodArgs(start, end))) {
            while (c.moveToNext()) totals.add(new CategoryTotal(c.getString(0), c.getLong(1), c.getInt(2)));
        }
        return totals;
    }

    public List<Transaction> getConsumptionTransactions(long start, long end, String query, String category, int limit) {
        String sql = "SELECT t." + String.join(",t.", TRANSACTION_COLUMNS) + "," + EFFECTIVE_CATEGORY + CONSUMPTION_ROWS;
        List<String> args = new ArrayList<>(List.of(Long.toString(start), Long.toString(end)));
        if (category != null) {
            sql += " AND (" + EFFECTIVE_CATEGORY + ")=?";
            args.add(category);
        }
        if (query != null && !query.isBlank()) {
            sql += " AND (instr(lower(t.merchant),lower(?))>0 OR instr(lower(" + EFFECTIVE_CATEGORY
                    + "),lower(?))>0 OR instr(lower(t.payment_method),lower(?))>0)";
            args.addAll(List.of(query, query, query));
        }
        sql += " ORDER BY t.occurred_at DESC,t.id DESC LIMIT ?";
        args.add(Integer.toString(Math.max(0, limit)));
        List<Transaction> rows = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(sql, args.toArray(new String[0]))) {
            while (c.moveToNext()) rows.add(fromCursor(c, c.getString(TRANSACTION_COLUMNS.length)));
        }
        return rows;
    }

    public record CategoryTotal(String name, long amount, int count) {}
    public record LedgerTotals(long spending, long refunds, long income, long rewards, int reviewCount) {
        public long netConsumption() { return spending - refunds; }
    }

    public LedgerTotals getLedgerTotals(long start, long end) {
        String sql = "SELECT COALESCE(SUM(CASE WHEN " + ELIGIBLE_TX
                + " AND t.kind='expense' THEN t.amount ELSE 0 END),0),"
                + " COALESCE(SUM(CASE WHEN " + ELIGIBLE_TX + " AND t.kind='refund' AND "
                + ELIGIBLE_ORIGINAL + " THEN t.amount ELSE 0 END),0),"
                + " COALESCE(SUM(CASE WHEN " + ELIGIBLE_TX + " AND t.kind='income' THEN t.amount ELSE 0 END),0),"
                + " COALESCE(SUM(CASE WHEN " + ELIGIBLE_TX + " AND t.kind='reward' THEN t.amount ELSE 0 END),0),"
                + " COALESCE(SUM(CASE WHEN t.status='review' AND t.excluded=0 THEN 1 ELSE 0 END),0)"
                + " FROM transactions t LEFT JOIN transactions o ON o.transaction_id=t.original_transaction_id"
                + " WHERE t.deleted_at=0 AND t.occurred_at>=? AND t.occurred_at<?";
        try (Cursor c = getReadableDatabase().rawQuery(sql, periodArgs(start, end))) {
            if (!c.moveToFirst()) return new LedgerTotals(0, 0, 0, 0, 0);
            return new LedgerTotals(c.getLong(0), c.getLong(1), c.getLong(2), c.getLong(3), c.getInt(4));
        }
    }

    public long sumByTypeBetween(String type, long start, long end) {
        if (!Transaction.isValidKind(type)) return 0L;
        if (Transaction.TYPE_EXPENSE.equals(type)) return getLedgerTotals(start, end).netConsumption();
        if (Transaction.TYPE_REFUND.equals(type)) return getLedgerTotals(start, end).refunds();
        return scalar("SELECT COALESCE(SUM(amount),0) FROM transactions WHERE " + ELIGIBLE
                + " AND kind=? AND occurred_at>=? AND occurred_at<?",
                new String[]{type, Long.toString(start), Long.toString(end)});
    }

    public int countBetween(long start, long end) {
        return (int) scalar("SELECT COUNT(*) FROM transactions WHERE deleted_at=0 AND occurred_at>=? AND occurred_at<?",
                periodArgs(start, end));
    }

    private static String[] periodArgs(long start, long end) {
        return new String[]{Long.toString(start), Long.toString(end)};
    }

    private long scalar(String sql, String[] args) {
        try (Cursor c = getReadableDatabase().rawQuery(sql, args)) {
            return c.moveToFirst() ? c.getLong(0) : 0L;
        }
    }

    public List<Transaction> getRefundCandidates(String transactionId, int limit) {
        Transaction refund = find(transactionId);
        if (refund == null || !Transaction.TYPE_REFUND.equals(refund.kind)) return List.of();
        return transactions(ELIGIBLE + " AND kind='expense' AND amount>=? AND occurred_at<=?",
                new String[]{Long.toString(refund.amount), Long.toString(refund.occurredAt)}, "occurred_at DESC,id DESC", limit);
    }

    public long getRefundedAmount(String originalTransactionId) {
        return linkedRefundAmount(originalTransactionId, "");
    }

    long linkedRefundAmount(String originalTransactionId, String omitTransactionId) {
        return scalar("SELECT COALESCE(SUM(amount),0) FROM transactions"
                + " WHERE original_transaction_id=? AND transaction_id!=? AND kind='refund'"
                + " AND deleted_at=0 AND status='confirmed'",
                new String[]{originalTransactionId, omitTransactionId});
    }

    boolean hasRefundBefore(String originalTransactionId, long occurredAt) {
        return scalar("SELECT COUNT(*) FROM transactions WHERE original_transaction_id=? AND kind='refund'"
                        + " AND deleted_at=0 AND status='confirmed' AND occurred_at<?",
                new String[]{originalTransactionId, Long.toString(occurredAt)}) > 0;
    }

    public record NotificationEvent(String eventId, String transactionId, String sourcePackage,
                                    String sourceKey, long receivedAt, long occurredAt, String rawText, int parserVersion) {}

    public List<NotificationEvent> getNotificationEvents(String transactionId) {
        List<NotificationEvent> out = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT event_id,transaction_id,source_package,source_key,received_at,occurred_at,raw_text,parser_version"
                        + " FROM notification_events WHERE transaction_id=? ORDER BY received_at,event_id",
                new String[]{transactionId})) {
            while (c.moveToNext()) {
                out.add(new NotificationEvent(c.getString(0), c.getString(1), c.getString(2),
                        c.getString(3), c.getLong(4), c.getLong(5), c.getString(6), c.getInt(7)));
            }
        }
        return out;
    }

    boolean hasNotificationEvent(String eventId, Transaction tx) {
        return scalar("SELECT COUNT(*) FROM notification_events WHERE event_id=? OR"
                        + " (parser_version=0 AND source_package=? AND source_key=? AND occurred_at=?)",
                new String[]{eventId, tx.sourcePackage, tx.sourceKey, Long.toString(tx.occurredAt)}) > 0;
    }

    void saveNotificationEvent(NotificationEvent event) {
        getWritableDatabase().insertOrThrow("notification_events", null, eventValues(event));
    }

    private static ContentValues eventValues(NotificationEvent event) {
        ContentValues values = new ContentValues();
        values.put("event_id", event.eventId());
        values.put("transaction_id", event.transactionId());
        values.put("owner_transaction_id", event.transactionId());
        values.put("source_package", event.sourcePackage());
        values.put("source_key", event.sourceKey());
        values.put("received_at", event.receivedAt());
        values.put("occurred_at", event.occurredAt());
        values.put("raw_text", event.rawText());
        values.put("parser_version", event.parserVersion());
        return values;
    }

    void moveNotificationEvents(String from, String to) {
        ContentValues values = new ContentValues();
        values.put("transaction_id", to);
        getWritableDatabase().update("notification_events", values, "transaction_id=?", new String[]{from});
    }

    void restoreNotificationEvents(String owner) {
        ContentValues values = new ContentValues();
        values.put("transaction_id", owner);
        getWritableDatabase().update("notification_events", values, "owner_transaction_id=?", new String[]{owner});
    }

    public record EditHistory(long changedAt, String action, String previousSnapshot) {}

    public List<EditHistory> getEditHistory(String transactionId) {
        List<EditHistory> out = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT changed_at,action,previous_snapshot"
                + " FROM edit_history WHERE transaction_id=? ORDER BY changed_at DESC,id DESC", new String[]{transactionId})) {
            while (c.moveToNext()) out.add(new EditHistory(c.getLong(0), c.getString(1), c.getString(2)));
        }
        return out;
    }

    boolean changeState(Transaction tx, String status, boolean excluded, long deletedAt,
                        String originalTransactionId, String reviewReason, String action) {
        Transaction changed = new Transaction(tx.id, tx.transactionId, tx.sourceKey, tx.sourcePackage, tx.merchant,
                tx.amount, tx.kind, tx.category, tx.paymentMethod, tx.occurredAt, tx.rawText, tx.manual,
                status, excluded, deletedAt, originalTransactionId, reviewReason, tx.revision);
        return updateWithHistory(tx, changed, action);
    }

    boolean updateWithHistory(Transaction previous, Transaction changed, String action) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            if (!update(changed)) return false;
            recordHistory(previous, action);
            db.setTransactionSuccessful();
            return true;
        } finally { db.endTransaction(); }
    }

    void recordHistory(Transaction previous, String action) {
        ContentValues history = new ContentValues();
        history.put("transaction_id", previous.transactionId);
        history.put("changed_at", System.currentTimeMillis());
        history.put("action", action);
        history.put("previous_snapshot", snapshot(previous));
        getWritableDatabase().insertOrThrow("edit_history", null, history);
    }

    private static String snapshot(Transaction tx) {
        try {
            return new JSONObject().put("merchant", tx.merchant).put("amount", tx.amount)
                    .put("category", tx.category).put("kind", tx.kind).put("status", tx.status)
                    .put("payment_method", tx.paymentMethod).put("occurred_at", tx.occurredAt)
                    .put("excluded", tx.excluded).put("deleted_at", tx.deletedAt)
                    .put("original_transaction_id", tx.originalTransactionId)
                    .put("review_reason", tx.reviewReason).put("revision", tx.revision).toString();
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    public void saveMerchantRule(String merchant, String category) {
        String key = merchant == null ? "" : merchant.trim().toLowerCase(Locale.KOREA);
        if (key.isEmpty()) return;
        ContentValues v = new ContentValues();
        v.put("merchant_key", key);
        v.put("category", category);
        v.put("updated_at", System.currentTimeMillis());
        getWritableDatabase().insertWithOnConflict("merchant_rules", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public String findMerchantRule(String merchant) {
        String key = merchant == null ? "" : merchant.trim().toLowerCase(Locale.KOREA);
        try (Cursor c = getReadableDatabase().query("merchant_rules", new String[]{"category"},
                "merchant_key=?", new String[]{key}, null, null, null, "1")) {
            return c.moveToFirst() ? c.getString(0) : null;
        }
    }

    private int getAttempts(String table, String tx, String target) {
        try (Cursor c = getReadableDatabase().query(table, new String[]{"attempts"},
                "transaction_id=? AND target=?", new String[]{tx,target}, null, null, null, "1")) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    private static ContentValues failureValues(int attempts, String error) {
        ContentValues v = new ContentValues();
        v.put("attempts", attempts);
        v.put("last_error", trim(error, 300));
        v.put("next_retry_at", System.currentTimeMillis() + RetryPolicy.delayMillis(attempts));
        v.put("updated_at", System.currentTimeMillis());
        return v;
    }

    private static ContentValues values(Transaction tx) {
        ContentValues v = new ContentValues();
        v.put("transaction_id", tx.transactionId); v.put("source_key", tx.sourceKey); v.put("source_package", tx.sourcePackage);
        v.put("merchant", tx.merchant); v.put("amount", tx.amount); v.put("type", tx.type); v.put("category", tx.category);
        v.put("payment_method", tx.paymentMethod); v.put("occurred_at", tx.occurredAt); v.put("raw_text", tx.rawText); v.put("manual", tx.manual ? 1 : 0);
        v.put("kind", tx.kind);
        v.put("status", tx.status);
        v.put("excluded", tx.excluded ? 1 : 0);
        v.put("deleted_at", tx.deletedAt);
        v.put("original_transaction_id", tx.originalTransactionId);
        v.put("review_reason", tx.reviewReason);
        v.put("revision", tx.revision);
        return v;
    }

    private static Transaction fromCursor(Cursor c) {
        return fromCursor(c, c.getString(7));
    }

    private static Transaction fromCursor(Cursor c, String category) {
        return new Transaction(c.getLong(0),c.getString(1),c.getString(2),c.getString(3),c.getString(4),c.getLong(5),
                c.getString(12),category,c.getString(8),c.getLong(9),c.getString(10),c.getInt(11)==1,
                c.getString(13),c.getInt(14)==1,c.getLong(15),c.getString(16),c.getString(17),c.getLong(18));
    }

    private static String trim(String s, int max) { if (s == null) return null; return s.length() <= max ? s : s.substring(0,max); }

    /** 현재 '기타'로 저장된 활성 거래를 스마트 분류 규칙으로 일괄 재분류하고 변경 건수를 반환. */
    public int reclassifyOtherTransactions() {
        SQLiteDatabase db = getWritableDatabase();
        int updated = 0;
        long now = System.currentTimeMillis();
        db.beginTransaction();
        try (Cursor c = db.query("transactions",
                new String[]{"transaction_id", "merchant", "raw_text"},
                "deleted_at=0 AND category=?", new String[]{"기타"}, null, null, null)) {
            while (c.moveToNext()) {
                String txId = c.getString(0);
                String merchant = c.getString(1);
                String raw = c.getString(2);
                String suggested = CategoryClassifier.classify(merchant, raw);
                if (!"기타".equals(suggested)) {
                    ContentValues cv = new ContentValues();
                    cv.put("category", suggested);
                    cv.put("updated_at", now);
                    updated += db.update("transactions", cv, "transaction_id=?", new String[]{txId});
                }
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return updated;
    }

    /** 동일한 가맹점의 모든 활성 거래 분류를 한꺼번에 변경하고 변경 건수를 반환. */
    public int updateCategoryForMerchant(String merchant, String newCategory) {
        if (merchant == null || merchant.isBlank() || newCategory == null || newCategory.isBlank()) return 0;
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("category", newCategory.trim());
        cv.put("updated_at", System.currentTimeMillis());
        return db.update("transactions", cv, "deleted_at=0 AND merchant=?", new String[]{merchant.trim()});
    }

    public static final class SyncItem {
        public final Transaction transaction; public final String target; public final int attempts; public final String remoteId;
        public final long revision;
        SyncItem(Transaction transaction, String target, int attempts, String remoteId) {
            this.transaction = transaction; this.target = target; this.attempts = attempts; this.remoteId = remoteId;
            this.revision = transaction.revision;
        }
    }

    public static final class DeleteItem {
        public final String transactionId; public final String target; public final String remoteId; public final int attempts;
        DeleteItem(String transactionId, String target, String remoteId, int attempts) {
            this.transactionId = transactionId; this.target = target; this.remoteId = remoteId; this.attempts = attempts;
        }
    }
}
