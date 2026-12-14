package com.easysync.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class QueueLimitsTest {

    @Test
    public void smallQueueIsFine() {
        assertEquals(QueueLimits.Level.OK, QueueLimits.level(0));
        assertEquals(QueueLimits.Level.OK, QueueLimits.level(349));
    }

    @Test
    public void warnsAtSeventyPercent() {
        assertEquals(QueueLimits.Level.WARNING, QueueLimits.level(350));
        assertEquals(QueueLimits.Level.WARNING, QueueLimits.level(449));
    }

    @Test
    public void warnsHardAtNinetyPercent() {
        assertEquals(QueueLimits.Level.CRITICAL, QueueLimits.level(450));
        assertEquals(QueueLimits.Level.CRITICAL, QueueLimits.level(499));
    }

    @Test
    public void fullAtLimit() {
        assertEquals(QueueLimits.Level.FULL, QueueLimits.level(500));
        assertEquals(QueueLimits.Level.FULL, QueueLimits.level(900));
    }

    @Test
    public void percentIsBounded() {
        assertEquals(0, QueueLimits.percent(0));
        assertEquals(50, QueueLimits.percent(250));
        assertEquals(100, QueueLimits.percent(2000));
    }

    @Test
    public void attentionFlag() {
        assertFalse(QueueLimits.needsAttention(100));
        assertTrue(QueueLimits.needsAttention(400));
    }
}
