package com.easysync.app;

/**
 * Why a request to the endpoint did not succeed. The kind decides whether the
 * app should try again and which message the user sees.
 */
public enum FailureKind {
    /** The event was accepted. */
    NONE,
    /** The URL is not allowed by the security policy. */
    BLOCKED_INSECURE,
    /** The URL is empty or cannot be parsed. */
    INVALID_URL,
    /** The host could not be reached. */
    CONNECTION,
    /** The request took longer than the timeout. */
    TIMEOUT,
    /** The server answered with an error status code. */
    HTTP_ERROR,
    /** The server answered 2xx but said the data was not accepted. */
    REJECTED,
    /** The server answered 2xx but the body is not valid JSON. */
    INVALID_RESPONSE
}
