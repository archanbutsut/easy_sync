package com.easysync.app;

/**
 * One queued event plus its delivery state.
 */
public final class QueueItem {
    public final SyncEvent event;
    public final int status;
    public final int retryCount;
    public final String lastError;
    public final long lastAttemptAt;

    public QueueItem(SyncEvent event, int status, int retryCount, String lastError, long lastAttemptAt) {
        this.event = event;
        this.status = status;
        this.retryCount = retryCount;
        this.lastError = lastError == null ? "" : lastError;
        this.lastAttemptAt = lastAttemptAt;
    }

    public boolean isSending() {
        return status == EventDatabase.STATUS_SENDING;
    }
}
