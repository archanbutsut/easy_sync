package com.easysync.app;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.BackoffPolicy;
import androidx.work.Constraints;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.OutOfQuotaPolicy;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.util.concurrent.TimeUnit;

/**
 * Sends queued events in the background. WorkManager keeps the work across app
 * restarts and reboots, waits for a network and applies exponential backoff.
 */
public class SyncWorker extends Worker {
    private static final String WORK_RETRY = "easy_sync_retry";
    private static final String WORK_NOW = "easy_sync_send_now";
    private static final long BACKOFF_SECONDS = 30L;

    public SyncWorker(@NonNull Context context, @NonNull WorkerParameters parameters) {
        super(context, parameters);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        SyncStore.migrateLegacyQueue(context);
        SyncStore.recoverStuckSending(context);
        if (!NetworkState.isOnline(context)) {
            return Result.retry();
        }
        int remaining = SyncEngine.sendPending(context);
        if (remaining > 0) {
            return Result.retry();
        }
        return Result.success();
    }

    /**
     * Schedules one deliverable. Retry work keeps its backoff; "send now" work
     * is appended so it never cancels a send that is already running.
     */
    public static void scheduleRetry(Context context) {
        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(SyncWorker.class)
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_SECONDS, TimeUnit.SECONDS)
                .build();
        try {
            WorkManager.getInstance(context.getApplicationContext())
                    .enqueueUniqueWork(WORK_RETRY, ExistingWorkPolicy.KEEP, request);
        } catch (Exception ignored) {
            // WorkManager is not available in some restricted builds; the next app
            // start still flushes the queue.
        }
    }

    /** Sends as soon as possible without waiting for the retry backoff. */
    public static void scheduleSendNow(Context context) {
        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(SyncWorker.class)
                .setConstraints(constraints)
                .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                .build();
        try {
            WorkManager.getInstance(context.getApplicationContext())
                    .enqueueUniqueWork(WORK_NOW, ExistingWorkPolicy.APPEND_OR_REPLACE, request);
        } catch (Exception ignored) {
        }
    }
}
