package com.ssm.app;

import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.net.ConnectivityManager;
import android.os.PersistableBundle;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class SyncCoordinator {
    private static final int CALENDAR_JOB_ID = 22002;
    private static final int NOTION_JOB_ID = 22003;
    private static final String RUN_AT = "run_at";
    private static final int MAX_ATTEMPTS = 6;
    private static final Set<Integer> RUNNING_JOBS = Collections.newSetFromMap(new ConcurrentHashMap<>());
    private SyncCoordinator() {}

    public static int runDue(Context context, int limit) {
        int processed = 0;
        for (String target : IntegrationSettings.targets(context)) {
            processed += runDue(context, target, limit - processed);
        }
        return processed;
    }

    static int runDue(Context context, String target, int limit) {
        int processed = 0;
        while (processed < limit && !Thread.currentThread().isInterrupted()) {
            synchronized (TransactionRepository.SYNC_LOCK) {
                if (Thread.currentThread().isInterrupted() || !readyToRun(context, target)) break;
                try (TransactionDb db = new TransactionDb(context)) {
                    List<TransactionDb.DeleteItem> deletions = db.getDueDeleteItems(target, 1);
                    if (!deletions.isEmpty()) {
                        if (!delete(context, db, deletions.get(0))) break;
                    } else {
                        List<TransactionDb.SyncItem> upserts = db.getDueSyncItems(target, 1);
                        if (upserts.isEmpty() || !upsert(context, db, upserts.get(0))) break;
                    }
                    processed++;
                }
            }
        }
        return processed;
    }

    private static boolean upsert(Context context, TransactionDb db, TransactionDb.SyncItem item) {
        String transactionId = item.transaction.transactionId;
        Transaction current = db.find(transactionId);
        if (current == null || !current.isSyncable() || current.revision != item.revision) return false;
        try {
            String remoteId = NotionSync.TARGET.equals(item.target)
                    ? NotionSync.upsert(context, current, item.remoteId)
                    : CalendarSync.upsertTransactionEvent(context, current, item.remoteId);
            db.markSyncSuccess(transactionId, item.target, remoteId, item.revision);
            IntegrationSettings.recordSuccess(context, item.target);
        } catch (Exception error) {
            if (cancelled(error)) return false;
            Failure failure = failure(item.target, error, item.attempts);
            db.markSyncFailure(transactionId, item.target, failure.message, failure.terminal);
            IntegrationSettings.recordError(context, item.target, failure.message, failure.targetRetryAt);
        }
        return true;
    }

    private static boolean delete(Context context, TransactionDb db, TransactionDb.DeleteItem item) {
        Transaction current = db.findIncludingTrash(item.transactionId);
        if (current != null && !current.isDeleted()) {
            db.markDeleteSuccess(item.transactionId, item.target);
            return true;
        }
        try {
            if (NotionSync.TARGET.equals(item.target)) {
                NotionSync.trash(context, item.transactionId, item.remoteId);
            } else {
                CalendarSync.deleteTransactionEvent(context, item.transactionId, item.remoteId);
            }
            db.markDeleteSuccess(item.transactionId, item.target);
            IntegrationSettings.recordSuccess(context, item.target);
        } catch (Exception error) {
            if (cancelled(error)) return false;
            Failure failure = failure(item.target, error, item.attempts);
            db.markDeleteFailure(item.transactionId, item.target, failure.message, failure.terminal);
            IntegrationSettings.recordError(context, item.target, failure.message, failure.targetRetryAt);
        }
        return true;
    }

    private static boolean cancelled(Exception error) {
        return Thread.currentThread().isInterrupted() || error instanceof InterruptedException;
    }

    public static int pendingCount(Context context) {
        int pending = 0;
        try (TransactionDb db = new TransactionDb(context)) {
            for (String target : IntegrationSettings.targets(context)) pending += db.pendingTargetCount(target);
        }
        return pending;
    }

    public static void retry(Context context) {
        synchronized (TransactionRepository.SYNC_LOCK) {
            try (TransactionDb db = new TransactionDb(context)) {
                for (String target : IntegrationSettings.targets(context)) {
                    db.retrySyncTarget(target);
                    IntegrationSettings.clearBackoff(context, target);
                }
            }
        }
        schedule(context);
    }

    public static void schedule(Context context) {
        scheduleTarget(context, CalendarSync.TARGET_GOOGLE, false);
        scheduleTarget(context, NotionSync.TARGET, false);
    }

    static void jobStarted(int jobId) { RUNNING_JOBS.add(jobId); }

    static void jobStopped(int jobId) { RUNNING_JOBS.remove(jobId); }

    static void scheduleAfterJob(Context context, int jobId) {
        scheduleTarget(context, targetForJob(jobId), true);
    }

    static String targetForJob(int jobId) {
        return jobId == NOTION_JOB_ID ? NotionSync.TARGET : CalendarSync.TARGET_GOOGLE;
    }

    private static void scheduleTarget(Context context, String target, boolean replaceFinishedJob) {
        JobScheduler scheduler = (JobScheduler) context.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        if (scheduler == null) return;

        boolean notion = NotionSync.TARGET.equals(target);
        int jobId = notion ? NOTION_JOB_ID : CALENDAR_JOB_ID;
        if (!readyToSchedule(context, target)) {
            scheduler.cancel(jobId);
            return;
        }
        if (RUNNING_JOBS.contains(jobId)) return;

        long nextRetry;
        try (TransactionDb db = new TransactionDb(context)) {
            if (db.pendingTargetCount(target) <= 0) {
                if (!replaceFinishedJob) scheduler.cancel(jobId);
                return;
            }
            nextRetry = Math.max(db.nextRetryAt(target), IntegrationSettings.nextAttemptAt(context, target));
        }
        long now = System.currentTimeMillis();
        long runAt = Math.max(now + 1_000L, nextRetry);
        JobInfo existing = scheduler.getPendingJob(jobId);
        if (!replaceFinishedJob && existing != null && existing.getExtras().getLong(RUN_AT, Long.MAX_VALUE) <= runAt) {
            return;
        }

        PersistableBundle extras = new PersistableBundle();
        extras.putLong(RUN_AT, runAt);
        JobInfo info = new JobInfo.Builder(jobId, new ComponentName(context, SyncJobService.class))
                .setRequiredNetworkType(notion ? JobInfo.NETWORK_TYPE_ANY : JobInfo.NETWORK_TYPE_NONE)
                .setPersisted(true)
                .setMinimumLatency(runAt - now)
                .setExtras(extras)
                .build();
        if (!RUNNING_JOBS.contains(jobId)) scheduler.schedule(info);
    }

    private static boolean readyToSchedule(Context context, String target) {
        if (!IntegrationSettings.targets(context).contains(target)) return false;
        if (IntegrationSettings.nextAttemptAt(context, target) == Long.MAX_VALUE) return false;
        return NotionSync.TARGET.equals(target) ? SecretStore.hasNotionToken(context) : CalendarSync.hasPermission(context);
    }

    private static boolean readyToRun(Context context, String target) {
        return readyToSchedule(context, target)
                && IntegrationSettings.nextAttemptAt(context, target) <= System.currentTimeMillis()
                && (!NotionSync.TARGET.equals(target) || hasNetwork(context));
    }

    static boolean hasNetwork(Context context) {
        ConnectivityManager manager = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        return manager != null && manager.getActiveNetwork() != null;
    }

    static String normalizedField(String value, int maxLength) {
        if (value == null) return "";
        String cleaned = value.replaceAll("[\\p{Cntrl}\\p{Z}]+", " ").trim();
        int count = cleaned.codePointCount(0, cleaned.length());
        return count <= maxLength ? cleaned : cleaned.substring(0, cleaned.offsetByCodePoints(0, maxLength));
    }

    private static Failure failure(String target, Exception error, int previousAttempts) {
        if (error instanceof NotionSync.HttpFailure) {
            NotionSync.HttpFailure response = (NotionSync.HttpFailure) error;
            boolean temporary = NotionSync.isTemporaryHttpFailure(response.status);
            boolean connection = response.status == 401 || response.status == 403 || response.status == 404;
            return Failure.of(response.getMessage(), temporary, connection, previousAttempts);
        }
        if (error instanceof NotionSync.AmbiguousPage) {
            return Failure.of(error.getMessage(), false, false, previousAttempts);
        }
        if (error instanceof IllegalStateException || error instanceof SecurityException) {
            String message = CalendarSync.TARGET_GOOGLE.equals(target)
                    ? "선택한 캘린더와 쓰기 권한을 확인해 주세요."
                    : "Notion 데이터 소스의 속성과 연동 설정을 확인해 주세요.";
            return Failure.of(message, false, true, previousAttempts);
        }
        String message = CalendarSync.TARGET_GOOGLE.equals(target)
                ? "캘린더에 거래를 반영할 수 없습니다." : "Notion에 거래를 반영할 수 없습니다.";
        return Failure.of(message, error instanceof IOException, false, previousAttempts);
    }

    private static final class Failure {
        final String message;
        final boolean terminal;
        final long targetRetryAt;

        Failure(String message, boolean terminal, long targetRetryAt) {
            this.message = message;
            this.terminal = terminal;
            this.targetRetryAt = targetRetryAt;
        }

        static Failure of(String message, boolean temporary, boolean invalidConnection, int previousAttempts) {
            boolean terminal = !temporary || previousAttempts + 1 >= MAX_ATTEMPTS;
            long retryAt = 0L;
            if (invalidConnection) retryAt = Long.MAX_VALUE;
            else if (temporary) retryAt = System.currentTimeMillis() + RetryPolicy.delayMillis(previousAttempts + 1);
            return new Failure(message, terminal, retryAt);
        }
    }
}
