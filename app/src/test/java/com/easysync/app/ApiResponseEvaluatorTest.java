package com.easysync.app;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ApiResponseEvaluatorTest {

    @Test
    public void emptyBodyIsAccepted() {
        assertEquals(ApiResponseEvaluator.Verdict.ACCEPTED, ApiResponseEvaluator.evaluate(204, ""));
        assertEquals(ApiResponseEvaluator.Verdict.ACCEPTED, ApiResponseEvaluator.evaluate(204, null));
    }

    @Test
    public void plainTextBodyIsAccepted() {
        assertEquals(ApiResponseEvaluator.Verdict.ACCEPTED, ApiResponseEvaluator.evaluate(200, "OK"));
    }

    @Test
    public void jsonOkTrueIsAccepted() {
        assertEquals(ApiResponseEvaluator.Verdict.ACCEPTED,
                ApiResponseEvaluator.evaluate(200, "{\"ok\": true}"));
    }

    @Test
    public void jsonOkFalseIsRejectedEvenWithTwoHundred() {
        assertEquals(ApiResponseEvaluator.Verdict.REJECTED,
                ApiResponseEvaluator.evaluate(200, "{\"ok\":false,\"message\":\"duplicate\"}"));
    }

    @Test
    public void jsonSuccessFalseIsRejected() {
        assertEquals(ApiResponseEvaluator.Verdict.REJECTED,
                ApiResponseEvaluator.evaluate(200, "{\"success\": false}"));
    }

    @Test
    public void brokenJsonIsInvalid() {
        assertEquals(ApiResponseEvaluator.Verdict.INVALID_JSON,
                ApiResponseEvaluator.evaluate(200, "{\"ok\": true"));
    }

    @Test
    public void readsServerMessage() {
        assertEquals("duplicate event",
                ApiResponseEvaluator.extractMessage("{\"ok\":false,\"message\":\"duplicate event\"}"));
    }

    @Test
    public void missingMessageIsEmpty() {
        assertEquals("", ApiResponseEvaluator.extractMessage("{\"ok\":false}"));
    }
}
