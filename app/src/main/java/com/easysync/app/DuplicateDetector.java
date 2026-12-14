package com.easysync.app;

import java.util.List;

/**
 * Duplicate rules for incoming notifications. Pure logic, no storage.
 */
public final class DuplicateDetector {
    /** The same notification posted again by the same app. */
    public static final long SAME_EVENT_WINDOW_MS = 3 * 60 * 1000L;
    /** Two bank apps on the same phone often announce the same transfer. */
    public static final long CROSS_APP_WINDOW_MS = 2 * 60 * 1000L;

    private DuplicateDetector() {
    }

    public static boolean isDuplicate(SyncEvent event, List<SyncEvent> history, long now) {
        if (event == null || history == null) {
            return false;
        }
        for (SyncEvent candidate : history) {
            if (candidate == null) {
                continue;
            }
            if (event.id != null && event.id.equals(candidate.id)) {
                return true;
            }
        }

        if (event.fingerprint != null && !event.fingerprint.isEmpty()) {
            for (SyncEvent candidate : history) {
                if (candidate == null) {
                    continue;
                }
                if (event.fingerprint.equals(candidate.fingerprint)
                        && now - candidate.receivedAt <= SAME_EVENT_WINDOW_MS) {
                    return true;
                }
            }
        }

        if (event.amountCents <= 0) {
            return false;
        }
        for (SyncEvent candidate : history) {
            if (candidate == null) {
                continue;
            }
            if (!event.direction.equals(candidate.direction)) {
                continue;
            }
            if (candidate.amountCents != event.amountCents) {
                continue;
            }
            if (event.packageName.equals(candidate.packageName)) {
                continue;
            }
            long delta = event.receivedAt - candidate.receivedAt;
            if (delta >= 0 && delta <= CROSS_APP_WINDOW_MS) {
                return true;
            }
        }
        return false;
    }
}
