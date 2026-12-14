package com.easysync.app;

/**
 * Pure retry rules. No Android or network code, so it is easy to test.
 */
public final class RetryPolicy {
    /** After this many failed tries the item stays in the queue and waits for the user. */
    public static final int MAX_ATTEMPTS = 10;
    public static final long BASE_BACKOFF_MS = 15_000L;
    public static final long MAX_BACKOFF_MS = 3 * 60 * 60 * 1000L;

    private RetryPolicy() {
    }

    public static boolean isRetryable(FailureKind kind, int httpCode) {
        if (kind == null) {
            return false;
        }
        switch (kind) {
            case CONNECTION:
            case TIMEOUT:
                return true;
            case HTTP_ERROR:
                return httpCode >= 500 || httpCode == 408 || httpCode == 429;
            case BLOCKED_INSECURE:
            case INVALID_URL:
            case REJECTED:
            case INVALID_RESPONSE:
            case NONE:
            default:
                return false;
        }
    }

    /** 15s, 30s, 1m, 2m ... up to three hours. */
    public static long backoffMillis(int attempt) {
        if (attempt <= 1) {
            return BASE_BACKOFF_MS;
        }
        int shift = Math.min(attempt - 1, 12);
        long value = BASE_BACKOFF_MS * (1L << shift);
        return Math.min(value, MAX_BACKOFF_MS);
    }

    public static boolean hasAttemptsLeft(int retryCount) {
        return retryCount < MAX_ATTEMPTS;
    }

    public static boolean isDue(int retryCount, long lastAttemptAt, long now) {
        if (retryCount <= 0 || lastAttemptAt <= 0) {
            return true;
        }
        return now - lastAttemptAt >= backoffMillis(retryCount);
    }
}
