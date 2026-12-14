package com.easysync.app;

/**
 * Queue warning thresholds. The queue is never trimmed automatically.
 */
public final class QueueLimits {
    /** The queue warns from this size and treats it as the expected ceiling. */
    public static final int SOFT_LIMIT = 500;

    public enum Level {
        OK,
        WARNING,
        CRITICAL,
        FULL
    }

    private QueueLimits() {
    }

    public static Level level(int queued) {
        if (queued <= 0) {
            return Level.OK;
        }
        double ratio = queued / (double) SOFT_LIMIT;
        if (ratio >= 1.0) {
            return Level.FULL;
        }
        if (ratio >= 0.9) {
            return Level.CRITICAL;
        }
        if (ratio >= 0.7) {
            return Level.WARNING;
        }
        return Level.OK;
    }

    public static int percent(int queued) {
        if (queued <= 0) {
            return 0;
        }
        return (int) Math.min(100, Math.round(queued * 100.0 / SOFT_LIMIT));
    }

    public static boolean needsAttention(int queued) {
        return level(queued) != Level.OK;
    }
}
