package com.ssm.app;

import android.app.job.JobParameters;
import android.app.job.JobService;

import java.util.HashMap;
import java.util.Map;

public final class SyncJobService extends JobService {
    private final Map<Integer, Thread> workers = new HashMap<>();

    @Override public boolean onStartJob(JobParameters params) {
        int jobId = params.getJobId();
        Thread worker = new Thread(() -> {
            try {
                SyncCoordinator.runDue(getApplicationContext(), SyncCoordinator.targetForJob(jobId), 10);
            } finally {
                boolean completed;
                synchronized (workers) {
                    completed = workers.remove(jobId, Thread.currentThread());
                    if (completed) SyncCoordinator.jobStopped(jobId);
                }
                if (completed) {
                    jobFinished(params, false);
                    SyncCoordinator.scheduleAfterJob(getApplicationContext(), jobId);
                }
            }
        }, "ssm-sync-" + jobId);
        synchronized (workers) {
            stopWorker(jobId);
            workers.put(jobId, worker);
            SyncCoordinator.jobStarted(jobId);
            worker.start();
        }
        return true;
    }

    @Override public boolean onStopJob(JobParameters params) {
        synchronized (workers) {
            stopWorker(params.getJobId());
        }
        return true;
    }

    private void stopWorker(int jobId) {
        Thread worker = workers.remove(jobId);
        if (worker != null) {
            SyncCoordinator.jobStopped(jobId);
            worker.interrupt();
            NotionSync.cancelRequest(worker);
        }
    }
}
