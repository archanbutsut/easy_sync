package com.easysync.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class RetryPolicyTest {

    @Test
    public void retriesTemporaryProblems() {
        assertTrue(RetryPolicy.isRetryable(FailureKind.TIMEOUT, -1));
        assertTrue(RetryPolicy.isRetryable(FailureKind.CONNECTION, -1));
        assertTrue(RetryPolicy.isRetryable(FailureKind.HTTP_ERROR, 500));
        assertTrue(RetryPolicy.isRetryable(FailureKind.HTTP_ERROR, 503));
        assertTrue(RetryPolicy.isRetryable(FailureKind.HTTP_ERROR, 429));
        assertTrue(RetryPolicy.isRetryable(FailureKind.HTTP_ERROR, 408));
    }

    @Test
    public void doesNotRetryPermanentProblems() {
        assertFalse(RetryPolicy.isRetryable(FailureKind.HTTP_ERROR, 400));
        assertFalse(RetryPolicy.isRetryable(FailureKind.HTTP_ERROR, 401));
        assertFalse(RetryPolicy.isRetryable(FailureKind.HTTP_ERROR, 404));
        assertFalse(RetryPolicy.isRetryable(FailureKind.REJECTED, 200));
        assertFalse(RetryPolicy.isRetryable(FailureKind.BLOCKED_INSECURE, -1));
        assertFalse(RetryPolicy.isRetryable(FailureKind.INVALID_URL, -1));
        assertFalse(RetryPolicy.isRetryable(FailureKind.INVALID_RESPONSE, 200));
        assertFalse(RetryPolicy.isRetryable(FailureKind.NONE, 200));
        assertFalse(RetryPolicy.isRetryable(null, 200));
    }

    @Test
    public void backoffGrowsExponentially() {
        assertEquals(15_000L, RetryPolicy.backoffMillis(1));
        assertEquals(30_000L, RetryPolicy.backoffMillis(2));
        assertEquals(60_000L, RetryPolicy.backoffMillis(3));
        assertEquals(120_000L, RetryPolicy.backoffMillis(4));
    }

    @Test
    public void backoffIsCapped() {
        assertEquals(RetryPolicy.MAX_BACKOFF_MS, RetryPolicy.backoffMillis(40));
    }

    @Test
    public void attemptsAreBounded() {
        assertTrue(RetryPolicy.hasAttemptsLeft(0));
        assertTrue(RetryPolicy.hasAttemptsLeft(RetryPolicy.MAX_ATTEMPTS - 1));
        assertFalse(RetryPolicy.hasAttemptsLeft(RetryPolicy.MAX_ATTEMPTS));
        assertFalse(RetryPolicy.hasAttemptsLeft(RetryPolicy.MAX_ATTEMPTS + 5));
    }

    @Test
    public void itemsWaitForTheirBackoff() {
        long now = 1_000_000L;
        assertTrue(RetryPolicy.isDue(0, 0, now));
        assertTrue(RetryPolicy.isDue(1, 0, now));
        assertFalse(RetryPolicy.isDue(1, now - 1_000, now));
        assertTrue(RetryPolicy.isDue(1, now - 15_000, now));
    }
}
