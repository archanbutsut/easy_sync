package com.easysync.app;

import android.app.Application;

/**
 * Runs once per process start: imports old data, clears stale SENDING rows and
 * asks WorkManager to deliver anything still queued.
 */
public class SyncApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        SyncStore.migrateLegacyQueue(this);
        SyncStore.recoverStuckSending(this);
        if (!SyncStore.getEndpoint(this).isEmpty()) {
            SyncWorker.scheduleRetry(this);
        }
    }
}
