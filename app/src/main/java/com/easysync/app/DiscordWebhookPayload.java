package com.easysync.app;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public final class DiscordWebhookPayload {
    private static final int COLOR_IN = 0x16A085;
    private static final int COLOR_OUT = 0xE74C3C;
    private static final int COLOR_UNKNOWN = 0x3462DB;

    private DiscordWebhookPayload() {
    }

    public static boolean isDiscordWebhook(String endpoint) {
        if (endpoint == null) {
            return false;
        }
        String value = endpoint.toLowerCase(Locale.ROOT);
        return value.contains("discord.com/api/webhooks/")
                || value.contains("discordapp.com/api/webhooks/");
    }

    public static JSONObject fromEvent(SyncEvent event, String deviceId, String appVersion) throws JSONException {
        JSONObject root = new JSONObject();
        root.put("username", "Easy Sync");
        root.put("allowed_mentions", new JSONObject().put("parse", new JSONArray()));

        JSONObject embed = new JSONObject();
        embed.put("title", title(event));
        embed.put("description", truncate(description(event), 3500));
        embed.put("color", color(event));
        embed.put("timestamp", isoTime(event.receivedAt));

        JSONArray fields = new JSONArray();
        fields.put(field("ยอดเงิน", amount(event), true));
        fields.put(field("ประเภท", direction(event), true));
        fields.put(field("แอปต้นทาง", fallback(event.appName, event.packageName), true));
        fields.put(field("Package", fallback(event.packageName, "-"), true));
        fields.put(field("Device ID", deviceId, true));
        fields.put(field("Event ID", truncate(event.id, 900), false));
        fields.put(field("ข้อความแจ้งเตือน", truncate(fallback(event.rawText, event.text), 900), false));
        embed.put("fields", fields);

        embed.put("footer", new JSONObject().put("text", "Easy Sync " + appVersion + " • Mobile Banking Notification"));
        root.put("embeds", new JSONArray().put(embed));
        return root;
    }

    private static JSONObject field(String name, String value, boolean inline) throws JSONException {
        return new JSONObject()
                .put("name", name)
                .put("value", value == null || value.trim().isEmpty() ? "-" : value)
                .put("inline", inline);
    }

    private static String title(SyncEvent event) {
        if (SyncEvent.DIRECTION_IN.equals(event.direction)) {
            return "Easy Sync • เงินเข้า";
        }
        if (SyncEvent.DIRECTION_OUT.equals(event.direction)) {
            return "Easy Sync • เงินออก";
        }
        return "Easy Sync • พบธุรกรรม";
    }

    private static String description(SyncEvent event) {
        String title = fallback(event.title, "แจ้งเตือนใหม่");
        String text = fallback(event.text, event.rawText);
        if (text.isEmpty() || title.equalsIgnoreCase(text) || text.toLowerCase(Locale.ROOT).contains(title.toLowerCase(Locale.ROOT))) {
            return text.isEmpty() ? title : text;
        }
        return title + "\n" + text;
    }

    private static String amount(SyncEvent event) {
        String sign = "";
        if (SyncEvent.DIRECTION_IN.equals(event.direction)) {
            sign = "+";
        } else if (SyncEvent.DIRECTION_OUT.equals(event.direction)) {
            sign = "-";
        }
        return sign + String.format(Locale.US, "฿%,.2f", event.amountCents / 100.0);
    }

    private static String direction(SyncEvent event) {
        if (SyncEvent.DIRECTION_IN.equals(event.direction)) {
            return "เงินเข้า";
        }
        if (SyncEvent.DIRECTION_OUT.equals(event.direction)) {
            return "เงินออก";
        }
        return "ไม่ทราบประเภท";
    }

    private static int color(SyncEvent event) {
        if (SyncEvent.DIRECTION_IN.equals(event.direction)) {
            return COLOR_IN;
        }
        if (SyncEvent.DIRECTION_OUT.equals(event.direction)) {
            return COLOR_OUT;
        }
        return COLOR_UNKNOWN;
    }

    private static String isoTime(long millis) {
        SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US);
        formatter.setTimeZone(TimeZone.getTimeZone("UTC"));
        return formatter.format(new Date(millis <= 0 ? System.currentTimeMillis() : millis));
    }

    private static String fallback(String first, String second) {
        if (first != null && !first.trim().isEmpty()) {
            return first.trim();
        }
        return second == null ? "" : second.trim();
    }

    private static String truncate(String value, int limit) {
        if (value == null) {
            return "";
        }
        if (value.length() <= limit) {
            return value;
        }
        return value.substring(0, Math.max(0, limit - 1)) + "…";
    }
}
