package com.easysync.app;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

/**
 * Decides which endpoint URLs are safe to use. Real APIs must use HTTPS.
 * Plain HTTP is allowed only for the mock API that runs on the same device.
 */
public final class EndpointPolicy {
    private EndpointPolicy() {
    }

    public static final class Validation {
        public final boolean ok;
        public final String endpoint;
        public final String error;

        private Validation(boolean ok, String endpoint, String error) {
            this.ok = ok;
            this.endpoint = endpoint;
            this.error = error;
        }

        static Validation valid(String endpoint) {
            return new Validation(true, endpoint, "");
        }

        static Validation invalid(String error) {
            return new Validation(false, "", error);
        }
    }

    /**
     * Accepts an empty string so the user can clear the endpoint.
     */
    public static Validation validate(String raw) {
        String value = raw == null ? "" : raw.trim();
        if (value.isEmpty()) {
            return Validation.valid("");
        }

        URI uri;
        try {
            uri = new URI(value);
        } catch (URISyntaxException exception) {
            return Validation.invalid("URL ไม่ถูกต้อง: " + describe(exception));
        }

        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        String host = uri.getHost();
        if (!scheme.isEmpty() && host == null) {
            return Validation.invalid("URL ต้องมีชื่อเซิร์ฟเวอร์ เช่น https://example.com/webhook");
        }

        if ("https".equals(scheme)) {
            return Validation.valid(value);
        }
        if ("http".equals(scheme)) {
            if (isLoopbackHost(host)) {
                return Validation.valid(value);
            }
            return Validation.invalid(
                    "API จริงต้องใช้ https:// เท่านั้น เพื่อให้ข้อมูลถูกเข้ารหัสระหว่างทาง "
                            + "(http:// อนุญาตเฉพาะ Mock API ในเครื่อง: 127.0.0.1 หรือ localhost)");
        }
        return Validation.invalid("รองรับเฉพาะ URL ที่ขึ้นต้นด้วย https:// หรือ http://localhost");
    }

    public static boolean isLoopbackHost(String host) {
        if (host == null) {
            return false;
        }
        String value = host.toLowerCase(Locale.ROOT);
        return "127.0.0.1".equals(value) || "localhost".equals(value);
    }

    private static String describe(Exception exception) {
        String message = exception.getMessage();
        return message == null || message.trim().isEmpty()
                ? exception.getClass().getSimpleName()
                : message;
    }
}
