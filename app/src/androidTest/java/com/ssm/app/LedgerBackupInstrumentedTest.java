package com.ssm.app;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import android.database.DatabaseErrorHandler;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class LedgerBackupInstrumentedTest {
    private static final String PREFIX = "ledger_backup_fixture_";
    private Context context;
    private final char[] password = "안전한 백업 암호 123".toCharArray();

    @Before public void setUp() {
        context = new ContextWrapper(ApplicationProvider.getApplicationContext()) {
            @Override public File getDatabasePath(String name) {
                return super.getDatabasePath(PREFIX + name);
            }

            @Override public SQLiteDatabase openOrCreateDatabase(String name, int mode,
                                                                 SQLiteDatabase.CursorFactory factory) {
                return super.openOrCreateDatabase(PREFIX + name, mode, factory);
            }

            @Override public SQLiteDatabase openOrCreateDatabase(String name, int mode,
                    SQLiteDatabase.CursorFactory factory, DatabaseErrorHandler errorHandler) {
                return super.openOrCreateDatabase(PREFIX + name, mode, factory, errorHandler);
            }

            @Override public boolean deleteDatabase(String name) { return super.deleteDatabase(PREFIX + name); }

            @Override public SharedPreferences getSharedPreferences(String name, int mode) {
                return super.getSharedPreferences(PREFIX + name, mode);
            }
        };
        context.deleteDatabase("ssm.db");
    }

    @After public void cleanUp() {
        context.deleteDatabase("ssm.db");
        Arrays.fill(password, '\0');
    }

    @Test public void exportRestoresLedgerRulesAndTotalsOnEmptyDatabase() throws Exception {
        record("tx_expense", "카페", 8700L, Transaction.TYPE_EXPENSE);
        record("tx_income", "월급", 12000L, Transaction.TYPE_INCOME);
        try (TransactionDb db = new TransactionDb(context)) {
            db.saveMerchantRule("카페", "식비");
        }
        byte[] file = export();
        context.deleteDatabase("ssm.db");

        LedgerBackup.RestorePreview preview = inspect(file);
        assertEquals(2, preview.transactionCount);
        assertEquals(8700L, preview.expenseTotal);
        assertEquals(12000L, preview.incomeTotal);
        assertEquals(3, preview.insertCount);
        assertEquals(0, preview.conflictCount);
        assertEquals(2, LedgerBackup.restore(context, preview).insertedTransactionCount);
        try (TransactionDb db = new TransactionDb(context)) {
            assertEquals("카페", db.find("tx_expense").merchant);
            assertEquals("식비", db.findMerchantRule("카페"));
            assertEquals(12000L, db.find("tx_income").amount);
            assertEquals(0, db.pendingSyncCount());
        }
    }

    @Test public void existingRowsRetainTheirContentsAndRepeatedImportsAreIdempotent() throws Exception {
        record("tx_local", "백업 값", 1700L, Transaction.TYPE_EXPENSE);
        record("tx_new", "새 거래", 2200L, Transaction.TYPE_EXPENSE);
        byte[] file = export();
        context.deleteDatabase("ssm.db");
        record("tx_local", "현재 값", 4200L, Transaction.TYPE_EXPENSE);
        record("tx_other", "현재 거래", 3300L, Transaction.TYPE_EXPENSE);

        LedgerBackup.RestorePreview preview = inspect(file);
        assertEquals(1, preview.insertCount);
        assertEquals(1, preview.conflictCount);
        assertEquals(1, LedgerBackup.restore(context, preview).insertedCount);
        LedgerBackup.RestorePreview repeated = inspect(file);
        assertEquals(0, repeated.insertCount);
        assertEquals(1, repeated.duplicateCount);
        assertEquals(1, repeated.conflictCount);
        assertEquals(0, LedgerBackup.restore(context, repeated).insertedCount);
        try (TransactionDb db = new TransactionDb(context)) {
            assertEquals(4200L, db.find("tx_local").amount);
            assertEquals("현재 거래", db.find("tx_other").merchant);
            assertEquals(3, db.getRecent(20).size());
        }
    }

    @Test public void restoresTombstoneEvidenceAndRemoteIdentityWithoutSchedulingSync() throws Exception {
        record("tx_deleted", "삭제된 거래", 8900L, Transaction.TYPE_EXPENSE);
        record("tx_survivor", "연결된 거래", 8900L, Transaction.TYPE_EXPENSE);
        try (TransactionDb helper = new TransactionDb(context)) {
            SQLiteDatabase db = helper.getWritableDatabase();
            db.execSQL("UPDATE transactions SET deleted_at = ?, original_transaction_id = ? "
                    + "WHERE transaction_id = ?", new Object[]{1700000011000L, "tx_survivor", "tx_deleted"});
            db.execSQL("INSERT INTO notification_events (event_id, transaction_id, owner_transaction_id, "
                    + "source_package, source_key, received_at, occurred_at, raw_text, parser_version) "
                    + "VALUES (?,?,?,?,?,?,?,?,?)", new Object[]{"event_1", "tx_survivor", "tx_deleted",
                    "com.example.card", "n1", 1700000000000L, 1700000000000L, "알림 원본", 1});
            db.execSQL("INSERT INTO edit_history (transaction_id, changed_at, action, previous_snapshot) "
                    + "VALUES (?,?,?,?)", new Object[]{"tx_deleted", 1700000011000L, "merge", "{}"});
            db.execSQL("INSERT INTO sync_targets (transaction_id, target, status, remote_id, updated_at) "
                    + "VALUES (?,?,?,?,?)", new Object[]{"tx_survivor", "notion", "synced", "remote-1", 1700000011000L});
        }
        byte[] file = export();
        context.deleteDatabase("ssm.db");
        LedgerBackup.RestorePreview preview = inspect(file);
        assertEquals(1, preview.remoteIdentityCount);
        assertEquals(8900L, preview.expenseTotal);
        assertEquals(5, LedgerBackup.restore(context, preview).insertedCount);
        try (TransactionDb helper = new TransactionDb(context)) {
            SQLiteDatabase db = helper.getReadableDatabase();
            assertEquals("tx_survivor", singleValue(db, "SELECT original_transaction_id FROM transactions "
                    + "WHERE transaction_id='tx_deleted'"));
            assertEquals("tx_deleted", singleValue(db, "SELECT owner_transaction_id FROM notification_events"));
            assertEquals("merge", singleValue(db, "SELECT action FROM edit_history"));
            assertEquals("remote-1", singleValue(db, "SELECT remote_id FROM sync_targets"));
            assertEquals("paused", singleValue(db, "SELECT status FROM sync_targets"));
            assertEquals(0, helper.pendingSyncCount());
            assertTrue(helper.getDueSyncItems(20).isEmpty());
        }
        assertEquals(5, inspect(file).duplicateCount);
    }

    @Test public void ledgerSettingsRestoreWithTheSameConflictPolicy() throws Exception {
        LedgerPreferences.saveBudget(context, "2026-12", 50000L);
        LedgerPreferences.saveBudget(context, "2027-01", 99000L);
        LedgerPreferences.saveCustomCategory(context, "이사");
        byte[] file = export();
        context.deleteDatabase("ssm.db");
        LedgerPreferences.saveBudget(context, "2026-12", 80000L);
        LedgerPreferences.saveCustomCategory(context, "정기");
        LedgerBackup.RestorePreview preview = inspect(file);
        assertEquals(2, preview.insertCount);
        assertEquals(1, preview.conflictCount);
        LedgerBackup.restore(context, preview);
        assertEquals(80000L, LedgerPreferences.readBudget(context, "2026-12"));
        assertEquals(99000L, LedgerPreferences.readBudget(context, "2027-01"));
        assertEquals(java.util.Set.of("이사", "정기"), LedgerPreferences.customCategories(context));
        assertEquals(2, inspect(file).duplicateCount);
    }

    @Test public void restoreDoesNotExceedTheOriginalTransactionsRefundableAmount() throws Exception {
        record("tx_purchase", "주문", 10000L, Transaction.TYPE_EXPENSE);
        record("tx_backup_refund", "부분 환불", 6000L, Transaction.TYPE_REFUND);
        link("tx_backup_refund", "tx_purchase");
        byte[] file = export();
        context.deleteDatabase("ssm.db");
        record("tx_purchase", "주문", 10000L, Transaction.TYPE_EXPENSE);
        record("tx_current_refund", "부분 환불", 5000L, Transaction.TYPE_REFUND);
        link("tx_current_refund", "tx_purchase");

        LedgerBackup.RestorePreview preview = inspect(file);
        assertEquals(6000L, preview.refundTotal);
        assertEquals(1, preview.conflictCount);
        assertEquals(0, LedgerBackup.restore(context, preview).insertedCount);
        try (TransactionDb db = new TransactionDb(context)) {
            assertNull(db.find("tx_backup_refund"));
            assertEquals(5000L, db.getRefundedAmount("tx_purchase"));
        }
    }

    @Test public void wrongPasswordsAndDamagedOrMalformedFilesLeaveLiveDataIntact() throws Exception {
        record("tx_keep", "보존", 5500L, Transaction.TYPE_EXPENSE);
        byte[] file = export();
        char[] incorrect = "다른 백업 암호 123".toCharArray();
        try {
            assertThrows(IOException.class, () -> LedgerBackup.inspect(context,
                    new ByteArrayInputStream(file), incorrect));
        } finally {
            Arrays.fill(incorrect, '\0');
        }
        byte[] tampered = file.clone();
        tampered[tampered.length - 5] ^= 1;
        assertThrows(IOException.class, () -> inspect(tampered));
        assertThrows(IOException.class, () -> inspect(Arrays.copyOf(file, file.length - 1)));
        byte[] payload = decrypt(file);
        assertThrows(IOException.class, () -> inspect(
                reencrypt(file, Arrays.copyOf(payload, payload.length - 1))));
        try (TransactionDb db = new TransactionDb(context)) {
            assertEquals(5500L, db.find("tx_keep").amount);
            assertEquals(1, db.getRecent(20).size());
        }
    }

    @Test public void aWriteFailureRollsBackEarlierInserts() throws Exception {
        record("tx_01", "먼저", 5500L, Transaction.TYPE_EXPENSE);
        record("tx_02", "나중", 5500L, Transaction.TYPE_EXPENSE);
        byte[] file = export();
        context.deleteDatabase("ssm.db");
        record("tx_keep", "보존", 5500L, Transaction.TYPE_EXPENSE);
        try (TransactionDb db = new TransactionDb(context)) {
            db.getWritableDatabase().execSQL("CREATE TRIGGER block_backup BEFORE INSERT ON transactions "
                    + "WHEN NEW.transaction_id = 'tx_02' BEGIN SELECT RAISE(ABORT, 'test'); END");
        }
        LedgerBackup.RestorePreview preview = inspect(file);
        assertEquals(2, preview.insertCount);
        assertThrows(IOException.class, () -> LedgerBackup.restore(context, preview));
        try (TransactionDb db = new TransactionDb(context)) {
            assertNull(db.find("tx_01"));
            assertNull(db.find("tx_02"));
            assertEquals(1, db.getRecent(20).size());
        }
    }

    @Test public void backupCiphertextVariesAndPayloadExcludesStoredCredential() throws Exception {
        record("tx_keep", "보존", 5500L, Transaction.TYPE_EXPENSE);
        String secret = "backup_fixture_stored_token";
        var prefs = context.getSharedPreferences("ssm_secure", Context.MODE_PRIVATE);
        prefs.edit().putString("notion", secret).commit();
        try {
            byte[] first = export();
            byte[] second = export();
            assertFalse(Arrays.equals(first, second));
            assertFalse(new String(decrypt(first), StandardCharsets.UTF_8).contains(secret));
        } finally {
            prefs.edit().remove("notion").commit();
        }
    }

    @Test public void csvPreservesKoreanAndEscapesFormulasAndQuotes() throws Exception {
        record("tx_csv", "=1+1, \"상점\"", 2000L, Transaction.TYPE_EXPENSE);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        assertEquals(1, LedgerBackup.exportCsv(context, output));
        String csv = new String(output.toByteArray(), StandardCharsets.UTF_8);
        assertTrue(csv.startsWith("\uFEFF"));
        assertTrue(csv.contains("\"'=1+1, \"\"상점\"\"\""));
        assertTrue(csv.contains(",2000,"));
        assertFalse(csv.contains("fixture raw alert"));
    }

    private void record(String id, String name, long amount, String type) {
        try (TransactionDb db = new TransactionDb(context)) {
            assertTrue(db.insertOrIgnore(new Transaction(0, id, "fixture", "manual",
                    name, amount, type, "식비", "카드", 1700000000000L,
                    "fixture raw alert", true)) > 0);
        }
    }

    private byte[] export() throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        LedgerBackup.exportEncrypted(context, output, password);
        return output.toByteArray();
    }

    private void link(String refund, String purchase) {
        try (TransactionDb db = new TransactionDb(context)) {
            db.getWritableDatabase().execSQL("UPDATE transactions SET original_transaction_id=? "
                    + "WHERE transaction_id=?", new Object[]{purchase, refund});
        }
    }

    private String singleValue(SQLiteDatabase db, String sql) {
        try (var cursor = db.rawQuery(sql, null)) {
            assertTrue(cursor.moveToFirst());
            return cursor.getString(0);
        }
    }

    private LedgerBackup.RestorePreview inspect(byte[] file) throws IOException {
        return LedgerBackup.inspect(context, new ByteArrayInputStream(file), password);
    }

    private byte[] decrypt(byte[] file) throws Exception {
        return cipher(Cipher.DECRYPT_MODE, file).doFinal(file, 40, file.length - 40);
    }

    private byte[] reencrypt(byte[] file, byte[] payload) throws Exception {
        byte[] header = Arrays.copyOf(file, 40);
        header[39] ^= 1;
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        output.write(header);
        output.write(cipher(Cipher.ENCRYPT_MODE, header).doFinal(payload));
        return output.toByteArray();
    }

    private Cipher cipher(int mode, byte[] file) throws Exception {
        // Version 1 wire format: 8-byte magic, iteration count, salt, IV, then tagged AES-GCM data.
        PBEKeySpec spec = new PBEKeySpec(password, Arrays.copyOfRange(file, 12, 28),
                ByteBuffer.wrap(file).getInt(8), 256);
        byte[] key = null;
        try {
            key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(mode, new SecretKeySpec(key, "AES"),
                    new GCMParameterSpec(128, Arrays.copyOfRange(file, 28, 40)));
            cipher.updateAAD(Arrays.copyOf(file, 40));
            return cipher;
        } finally {
            spec.clearPassword();
            if (key != null) Arrays.fill(key, (byte) 0);
        }
    }
}
