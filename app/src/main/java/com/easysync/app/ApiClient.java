package com.easysync.app;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

public final class ApiClient {
    private static final int CONNECT_TIMEOUT_MS = 12_000;
    private static final int READ_TIMEOUT_MS = 12_000;
    private static final int MAX_BODY_CHARS = 600;

    private ApiClient() {
    }

    public static Result postJson(String endpoint, JSONObject payload) {
        return postJson(endpoint, payload, null);
    }

    /**
     * Sends one JSON body. Never logs the endpoint or the payload: the Discord
     * webhook URL and the transaction text are both private.
     */
    public static Result postJson(String endpoint, JSONObject payload, String idempotencyKey) {
        long started = System.currentTimeMillis();
        EndpointPolicy.Validation validation = EndpointPolicy.validate(endpoint);
        if (!validation.ok) {
            return Result.failure(FailureKind.BLOCKED_INSECURE, -1, validation.error, "", started);
        }
        if (validation.endpoint.isEmpty()) {
            return Result.failure(FailureKind.INVALID_URL, -1, "ยังไม่ได้ตั้งค่า endpoint", "", started);
        }

        HttpURLConnection connection = null;
        try {
            URL url = new URL(validation.endpoint);
            byte[] body = payload.toString().getBytes(StandardCharsets.UTF_8);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setDoOutput(true);
            connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
            connection.setReadTimeout(READ_TIMEOUT_MS);
            connection.setInstanceFollowRedirects(false);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            connection.setRequestProperty("Accept", "application/json, text/plain, */*");
            connection.setRequestProperty("User-Agent", "EasySync-Android/" + BuildConfig.VERSION_NAME);
            if (idempotencyKey != null && !idempotencyKey.isEmpty()) {
                connection.setRequestProperty("Idempotency-Key", idempotencyKey);
            }
            connection.setFixedLengthStreamingMode(body.length);

            try (OutputStream outputStream = connection.getOutputStream()) {
                outputStream.write(body);
            }

            int code = connection.getResponseCode();
            String response = readResponse(connection, code);
            if (code >= 200 && code <= 299) {
                return successOrRejected(code, response, started);
            }
            return Result.failure(
                    FailureKind.HTTP_ERROR,
                    code,
                    httpMessage(code, response),
                    response,
                    started);
        } catch (SocketTimeoutException exception) {
            return Result.failure(FailureKind.TIMEOUT, -1,
                    "หมดเวลารอคำตอบจากเซิร์ฟเวอร์ (" + (CONNECT_TIMEOUT_MS / 1000) + " วินาที)", "", started);
        } catch (IOException exception) {
            return Result.failure(FailureKind.CONNECTION, -1,
                    "เชื่อมต่อเซิร์ฟเวอร์ไม่ได้: " + describe(exception), "", started);
        } catch (Exception exception) {
            return Result.failure(FailureKind.CONNECTION, -1,
                    "ส่งข้อมูลไม่สำเร็จ: " + describe(exception), "", started);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    /**
     * A 2xx answer is not always success: some APIs answer 200 with
     * {"ok": false} and the event was not stored.
     */
    static Result successOrRejected(int code, String response, long started) {
        String body = response == null ? "" : response;
        ApiResponseEvaluator.Verdict verdict = ApiResponseEvaluator.evaluate(code, body);
        if (verdict == ApiResponseEvaluator.Verdict.INVALID_JSON) {
            return Result.failure(FailureKind.INVALID_RESPONSE, code,
                    "API ตอบกลับ 2xx แต่ข้อมูลไม่ใช่ JSON ที่อ่านได้", body.trim(), started);
        }
        if (verdict == ApiResponseEvaluator.Verdict.REJECTED) {
            String message = ApiResponseEvaluator.extractMessage(body);
            if (message.isEmpty()) {
                message = "API ตอบ ok=false";
            }
            return Result.failure(FailureKind.REJECTED, code,
                    "เชื่อมต่อได้ แต่ API ไม่รับข้อมูล: " + message, body.trim(), started);
        }
        return Result.success(code, body.trim(), started);
    }

    private static String httpMessage(int code, String response) {
        String hint;
        if (code == 400) {
            hint = "ข้อมูลไม่ถูกต้อง";
        } else if (code == 401 || code == 403) {
            hint = "ไม่มีสิทธิ์ส่งข้อมูล (ตรวจ token หรือสิทธิ์ของ webhook)";
        } else if (code == 404) {
            hint = "ไม่พบ endpoint นี้";
        } else if (code == 408) {
            hint = "เซิร์ฟเวอร์หมดเวลารอ";
        } else if (code == 413) {
            hint = "ข้อมูลใหญ่เกินที่เซิร์ฟเวอร์รับ";
        } else if (code == 429) {
            hint = "ส่งถี่เกินกำหนด ให้ลองใหม่ภายหลัง";
        } else if (code >= 500) {
            hint = "เซิร์ฟเวอร์มีปัญหา";
        } else {
            hint = "เซิร์ฟเวอร์ตอบกลับผิดพลาด";
        }
        String trimmed = response == null ? "" : response.trim();
        return "HTTP " + code + " (" + hint + ")" + (trimmed.isEmpty() ? "" : ": " + trimmed);
    }

    private static String readResponse(HttpURLConnection connection, int code) {
        InputStream stream = null;
        try {
            stream = code >= 200 && code <= 299 ? connection.getInputStream() : connection.getErrorStream();
            if (stream == null) {
                return "";
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                StringBuilder builder = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    if (builder.length() > 0) {
                        builder.append('\n');
                    }
                    builder.append(line);
                    if (builder.length() > MAX_BODY_CHARS) {
                        break;
                    }
                }
                return trim(builder.toString(), MAX_BODY_CHARS);
            }
        } catch (Exception ignored) {
            return "";
        } finally {
            if (stream != null) {
                try {
                    stream.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    private static String trim(String value, int limit) {
        if (value == null) {
            return "";
        }
        if (value.length() <= limit) {
            return value;
        }
        return value.substring(0, limit) + "…";
    }

    private static String describe(Exception exception) {
        String message = exception.getMessage();
        return message == null || message.trim().isEmpty()
                ? exception.getClass().getSimpleName()
                : message;
    }

    public static final class Result {
        public final boolean success;
        public final int code;
        public final String errorMessage;
        public final String responseBody;
        public final long latencyMs;
        public final FailureKind kind;

        private Result(boolean success, int code, String errorMessage, String responseBody, long latencyMs, FailureKind kind) {
            this.success = success;
            this.code = code;
            this.errorMessage = errorMessage == null ? "" : errorMessage;
            this.responseBody = responseBody == null ? "" : responseBody;
            this.latencyMs = latencyMs;
            this.kind = kind;
        }

        static Result success(int code, String body, long started) {
            return new Result(true, code, "", body, System.currentTimeMillis() - started, FailureKind.NONE);
        }

        static Result failure(FailureKind kind, int code, String message, String body, long started) {
            return new Result(false, code, message, body, System.currentTimeMillis() - started, kind);
        }

        /** Used when building the payload itself fails. */
        public static Result failureForEngine(Exception exception) {
            return new Result(false, -1,
                    "เตรียมข้อมูลส่งไม่สำเร็จ: " + describe(exception), "", 0, FailureKind.CONNECTION);
        }

        public boolean retryable() {
            return RetryPolicy.isRetryable(kind, code);
        }

        public String describeStatus() {
            if (success) {
                return "สำเร็จ (HTTP " + code + ")";
            }
            if (code > 0) {
                return "ไม่สำเร็จ (HTTP " + code + ")";
            }
            return "ไม่สำเร็จ (" + kindLabel() + ")";
        }

        public String kindLabel() {
            switch (kind) {
                case TIMEOUT:
                    return "Timeout";
                case CONNECTION:
                    return "Connection error";
                case HTTP_ERROR:
                    return "HTTP error";
                case REJECTED:
                    return "API rejected";
                case INVALID_RESPONSE:
                    return "Invalid response";
                case BLOCKED_INSECURE:
                    return "URL ไม่ปลอดภัย";
                case INVALID_URL:
                    return "URL ไม่ถูกต้อง";
                case NONE:
                default:
                    return "Success";
            }
        }
    }
}
