package com.easysync.app;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DuplicateDetectorTest {
    private static final long NOW = 1_700_000_000_000L;

    private SyncEvent event(String id, String pkg, String direction, long cents, String fingerprint, long receivedAt) {
        SyncEvent event = new SyncEvent(id);
        event.packageName = pkg;
        event.direction = direction;
        event.amountCents = cents;
        event.fingerprint = fingerprint;
        event.receivedAt = receivedAt;
        return event;
    }

    @Test
    public void duplicateIdIsRejected() {
        SyncEvent incoming = event("same", "com.scb.phone", SyncEvent.DIRECTION_IN, 100, "f1", NOW);
        List<SyncEvent> history = Collections.singletonList(
                event("same", "com.scb.phone", SyncEvent.DIRECTION_IN, 100, "f1", NOW - 10));
        assertTrue(DuplicateDetector.isDuplicate(incoming, history, NOW));
    }

    @Test
    public void sameFingerprintInsideWindowIsRejected() {
        SyncEvent incoming = event("b", "com.scb.phone", SyncEvent.DIRECTION_IN, 100, "fp", NOW);
        List<SyncEvent> history = Collections.singletonList(
                event("a", "com.scb.phone", SyncEvent.DIRECTION_IN, 100, "fp", NOW - 60_000));
        assertTrue(DuplicateDetector.isDuplicate(incoming, history, NOW));
    }

    @Test
    public void sameFingerprintOutsideWindowIsNew() {
        SyncEvent incoming = event("b", "com.scb.phone", SyncEvent.DIRECTION_IN, 100, "fp", NOW);
        List<SyncEvent> history = Collections.singletonList(
                event("a", "com.scb.phone", SyncEvent.DIRECTION_IN, 100, "fp",
                        NOW - DuplicateDetector.SAME_EVENT_WINDOW_MS - 1_000));
        assertFalse(DuplicateDetector.isDuplicate(incoming, history, NOW));
    }

    @Test
    public void crossAppCopyIsRejected() {
        SyncEvent incoming = event("b", "com.kbank", SyncEvent.DIRECTION_IN, 50000, "fp2", NOW);
        List<SyncEvent> history = Collections.singletonList(
                event("a", "com.scb.phone", SyncEvent.DIRECTION_IN, 50000, "fp1", NOW - 30_000));
        assertTrue(DuplicateDetector.isDuplicate(incoming, history, NOW));
    }

    @Test
    public void samePackageSameAmountIsNotCrossAppDuplicate() {
        SyncEvent incoming = event("b", "com.scb.phone", SyncEvent.DIRECTION_IN, 50000, "fp2", NOW);
        List<SyncEvent> history = Collections.singletonList(
                event("a", "com.scb.phone", SyncEvent.DIRECTION_IN, 50000, "fp1", NOW - 30_000));
        assertFalse(DuplicateDetector.isDuplicate(incoming, history, NOW));
    }

    @Test
    public void differentAmountOrDirectionIsNew() {
        List<SyncEvent> history = Collections.singletonList(
                event("a", "com.kbank", SyncEvent.DIRECTION_IN, 100, "fp", NOW - 1_000));
        assertFalse(DuplicateDetector.isDuplicate(
                event("b", "com.scb.phone", SyncEvent.DIRECTION_IN, 200, "fp2", NOW), history, NOW));
        assertFalse(DuplicateDetector.isDuplicate(
                event("c", "com.scb.phone", SyncEvent.DIRECTION_OUT, 100, "fp3", NOW), history, NOW));
    }

    @Test
    public void emptyHistoryIsNeverDuplicate() {
        assertFalse(DuplicateDetector.isDuplicate(
                event("a", "com.scb.phone", SyncEvent.DIRECTION_IN, 100, "fp", NOW),
                new ArrayList<>(), NOW));
    }
}
