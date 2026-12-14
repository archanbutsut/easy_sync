package com.easysync.app;

import android.content.Context;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.UUID;

public final class SyncEvent {
    public static final String DIRECTION_IN = "IN";
    public static final String DIRECTION_OUT = "OUT";
    public static final String DIRECTION_UNKNOWN = "UNKNOWN";

    public final String id;
    public String fingerprint = "";
    public String packageName = "";
    public String appName = "";
    public String title = "";
    public String text = "";
    public String rawText = "";
    public String direction = DIRECTION_UNKNOWN;
    public String amountText = "";
    public long amountCents = 0;
    public String currency = "THB";
    public long occurredAt = System.currentTimeMillis();
    public long receivedAt = System.currentTimeMillis();
    public String source = "notification";

    public SyncEvent(String id) {
        this.id = id;
    }

    public JSONObject toJson() throws JSONException {
        JSONObject object = new JSONObject();
        object.put("event_id", id);
        object.put("fingerprint", fingerprint);
        object.put("source", source);
        object.put("package_name", packageName);
        object.put("app_name", appName);
        object.put("title", title);
        object.put("text", text);
        object.put("raw_text", rawText);
        object.put("direction", direction);
        object.put("amount", amountCents / 100.0);
        object.put("amount_cents", amountCents);
        object.put("amount_text", amountText);
        object.put("currency", currency);
        object.put("occurred_at", occurredAt);
        object.put("received_at", receivedAt);
        return object;
    }

    public static SyncEvent fromJson(JSONObject object) throws JSONException {
        SyncEvent event = new SyncEvent(object.optString("event_id"));
        event.fingerprint = object.optString("fingerprint");
        event.source = object.optString("source", "notification");
        event.packageName = object.optString("package_name");
        event.appName = object.optString("app_name");
        event.title = object.optString("title");
        event.text = object.optString("text");
        event.rawText = object.optString("raw_text");
        event.direction = object.optString("direction", DIRECTION_UNKNOWN);
        event.amountCents = object.optLong("amount_cents");
        event.amountText = object.optString("amount_text");
        event.currency = object.optString("currency", "THB");
        event.occurredAt = object.optLong("occurred_at", System.currentTimeMillis());
        event.receivedAt = object.optLong("received_at", System.currentTimeMillis());
        return event;
    }

    public static SyncEvent testEvent(Context context) {
        long now = System.currentTimeMillis();
        SyncEvent event = new SyncEvent("manual-test:" + UUID.randomUUID());
        event.fingerprint = event.id;
        event.packageName = context.getPackageName();
        event.appName = "Easy Sync";
        event.title = "Easy Sync ทดสอบ API";
        event.text = "เงินเข้า 12.34 บาท";
        event.rawText = "Easy Sync test notification เงินเข้า 12.34 บาท";
        event.direction = DIRECTION_IN;
        event.amountText = "12.34";
        event.amountCents = 1234;
        event.currency = "THB";
        event.occurredAt = now;
        event.receivedAt = now;
        event.source = "manual_test";
        return event;
    }
}
