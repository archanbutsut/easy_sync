package com.easysync.app;

/**
 * Result of the last manual connection test, kept so the UI can show it again.
 */
public final class TestResult {
    public final boolean success;
    public final int code;
    public final long latencyMs;
    public final String message;
    public final String detail;
    public final long testedAt;
    public final FailureKind kind;

    public TestResult(boolean success, int code, long latencyMs, String message, String detail, long testedAt, FailureKind kind) {
        this.success = success;
        this.code = code;
        this.latencyMs = latencyMs;
        this.message = message == null ? "" : message;
        this.detail = detail == null ? "" : detail;
        this.testedAt = testedAt;
        this.kind = kind == null ? FailureKind.NONE : kind;
    }

    static TestResult from(ApiClient.Result result, long testedAt) {
        String message = result.success
                ? "เชื่อมต่อ API สำเร็จ"
                : result.errorMessage;
        return new TestResult(result.success, result.code, result.latencyMs, message,
                result.responseBody, testedAt, result.kind);
    }
}
