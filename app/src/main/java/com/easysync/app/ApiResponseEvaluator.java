package com.easysync.app;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the body of a 2xx answer without Android JSON classes, so the rule can
 * be tested on the JVM. A 2xx answer can still mean "not accepted".
 */
public final class ApiResponseEvaluator {
    public enum Verdict {
        ACCEPTED,
        REJECTED,
        INVALID_JSON
    }

    private static final Pattern FALSE_OK = Pattern.compile("\"ok\"\\s*:\\s*false", Pattern.CASE_INSENSITIVE);
    private static final Pattern FALSE_SUCCESS = Pattern.compile("\"success\"\\s*:\\s*false", Pattern.CASE_INSENSITIVE);
    private static final Pattern MESSAGE = Pattern.compile("\"message\"\\s*:\\s*\"([^\"]*)\"", Pattern.CASE_INSENSITIVE);

    private ApiResponseEvaluator() {
    }

    public static Verdict evaluate(int code, String body) {
        if (code < 200 || code > 299) {
            return Verdict.ACCEPTED;
        }
        String trimmed = body == null ? "" : body.trim();
        if (trimmed.isEmpty() || !trimmed.startsWith("{")) {
            return Verdict.ACCEPTED;
        }
        if (!trimmed.endsWith("}")) {
            return Verdict.INVALID_JSON;
        }
        if (FALSE_OK.matcher(trimmed).find() || FALSE_SUCCESS.matcher(trimmed).find()) {
            return Verdict.REJECTED;
        }
        return Verdict.ACCEPTED;
    }

    public static String extractMessage(String body) {
        if (body == null) {
            return "";
        }
        Matcher matcher = MESSAGE.matcher(body);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }
        return "";
    }
}
