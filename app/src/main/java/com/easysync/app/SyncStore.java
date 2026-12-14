package com.easysync.app;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Facade for everything Easy Sync keeps on the device.
 *
 * Settings and daily counters live in SharedPreferences. Events and the send
 * queue live in SQLite, so they survive process death and are not capped at 80.
 */
public final class SyncStore {
    private static final String PREFS = "easy_sync_store";
    private static final String KEY_ENDPOINT = "endpoint";
    private static final String KEY_DEVICE_ID = "device_id";
    private static final String KEY_DAY = "day";
    private static final String KEY_IN_CENTS = "in_cents";
    private static final String KEY_OUT_CENTS = "out_cents";
    private static final String KEY_IN_COUNT = "in_count";
    private static final String KEY_OUT_COUNT = "out_count";
    private static final String KEY_SENT_OK = "sent_ok";
    private static final String KEY_SENT_FAILED = "sent_failed";
    private static final String KEY_AVG_LATENCY = "avg_latency";
    private static final String KEY_LAST_STATUS = "last_status";
    private static final String KEY_LAST_EVENT_AT = "last_event_at";
    private static final String KEY_LISTENER_CONNECTED = "listener_connected";
    private static final String KEY_TEST_OK = "test_ok";
    private static final String KEY_TEST_CODE = "test_code";
    private static final String KEY_TEST_MS = "test_ms";
    private static final String KEY_TEST_MESSAGE = "test_message";
    private static final String KEY_TEST_DETAIL = "test_detail";
    private static final String KEY_TEST_AT = "test_at";
    private static final String KEY_TEST_KIND = "test_kind";
    private static final String KEY_LEGACY_MIGRATED = "legacy_migrated_v1";
    private static final String KEY_LEGACY_PENDING = "pending";
    private static final String KEY_LEGACY_RECENT = "recent";

    public static final int HISTORY_LIMIT = 200;
    private static final long SENDING_STALE_MS = 2 * 60 * 1000L;

    private SyncStore() {
    }

    public static synchronized String getEndpoint(Context context) {
        return prefs(context).getString(KEY_ENDPOINT, "").trim();
    }

    public static synchronized void saveEndpoint(Context context, String endpoint) {
        prefs(context).edit()
                .putString(KEY_ENDPOINT, endpoint == null ? "" : endpoint.trim())
                .putString(KEY_LAST_STATUS, "บันทึก API endpoint แล้ว")
                .apply();
    }

    public static synchronized String deviceId(Context context) {
        SharedPreferences preferences = prefs(context);
        String value = preferences.getString(KEY_DEVICE_ID, "");
        if (!value.isEmpty()) {
            return value;
        }
        value = UUID.randomUUID().toString();
        preferences.edit().putString(KEY_DEVICE_ID, value).apply();
        return value;
    }

    /**
     * Adds an event to the queue. Returns false when it is a duplicate.
     */
    public static synchronized boolean recordEvent(Context context, SyncEvent event) {
        migrateLegacyQueue(context);
        ensureToday(context);
        long lookBack = event.receivedAt - DuplicateDetector.SAME_EVENT_WINDOW_MS;
        List<SyncEvent> recent = EventDatabase.get(context).recentSince(lookBack);
        if (DuplicateDetector.isDuplicate(event, recent, System.currentTimeMillis())) {
            prefs(context).edit()
                    .putString(KEY_LAST_STATUS, "ข้ามรายการซ้ำจาก " + event.appName)
                    .apply();
            return false;
        }

        boolean inserted = EventDatabase.get(context).insertEvent(event, EventDatabase.STATUS_PENDING);
        if (!inserted) {
            return false;
        }
        SharedPreferences preferences = prefs(context);
        SharedPreferences.Editor editor = preferences.edit()
                .putString(KEY_LAST_STATUS, "รับรายการใหม่จาก " + event.appName)
                .putLong(KEY_LAST_EVENT_AT, event.receivedAt);
        if (SyncEvent.DIRECTION_IN.equals(event.direction)) {
            editor.putLong(KEY_IN_CENTS, preferences.getLong(KEY_IN_CENTS, 0) + event.amountCents);
            editor.putInt(KEY_IN_COUNT, preferences.getInt(KEY_IN_COUNT, 0) + 1);
        } else if (SyncEvent.DIRECTION_OUT.equals(event.direction)) {
            editor.putLong(KEY_OUT_CENTS, preferences.getLong(KEY_OUT_CENTS, 0) + event.amountCents);
            editor.putInt(KEY_OUT_COUNT, preferences.getInt(KEY_OUT_COUNT, 0) + 1);
        }
        editor.apply();
        return true;
    }

    /** Adds a history-only entry, used for a successful manual test. */
    public static synchronized void recordArchived(Context context, SyncEvent event) {
        EventDatabase.get(context).insertEvent(event, EventDatabase.STATUS_ARCHIVED);
        prefs(context).edit().putLong(KEY_LAST_EVENT_AT, event.receivedAt).apply();
    }

    public static synchronized List<QueueItem> queue(Context context) {
        return EventDatabase.get(context).queue(200);
    }

    public static synchronized boolean claim(Context context, String eventId) {
        return EventDatabase.get(context).claim(eventId, System.currentTimeMillis());
    }

    public static synchronized void markSent(Context context, String eventId, long latencyMs, String status) {
        ensureToday(context);
        EventDatabase.get(context).markSent(eventId, System.currentTimeMillis());
        SharedPreferences preferences = prefs(context);
        int ok = preferences.getInt(KEY_SENT_OK, 0) + 1;
        long avg = preferences.getLong(KEY_AVG_LATENCY, 0);
        long nextAvg = avg == 0 ? latencyMs : ((avg * (ok - 1)) + latencyMs) / ok;
        preferences.edit()
                .putInt(KEY_SENT_OK, ok)
                .putLong(KEY_AVG_LATENCY, nextAvg)
                .putString(KEY_LAST_STATUS, status)
                .apply();
    }

    public static synchronized void markFailed(Context context, String eventId, String status) {
        ensureToday(context);
        EventDatabase.get(context).markFailed(eventId, status, System.currentTimeMillis());
        SharedPreferences preferences = prefs(context);
        preferences.edit()
                .putInt(KEY_SENT_FAILED, preferences.getInt(KEY_SENT_FAILED, 0) + 1)
                .putString(KEY_LAST_STATUS, status)
                .apply();
    }

    /** A failure that will not get better by retrying. */
    public static synchronized void markPermanentFailure(Context context, String eventId, String status) {
        ensureToday(context);
        EventDatabase.get(context).markPermanentFailure(
                eventId, status, RetryPolicy.MAX_ATTEMPTS, System.currentTimeMillis());
        SharedPreferences preferences = prefs(context);
        preferences.edit()
                .putInt(KEY_SENT_FAILED, preferences.getInt(KEY_SENT_FAILED, 0) + 1)
                .putString(KEY_LAST_STATUS, status)
                .apply();
    }

    /** Manual retry after the user fixed the endpoint. */
    public static synchronized int resetFailedForRetry(Context context) {
        return EventDatabase.get(context).resetRetries();
    }

    public static synchronized void setLastStatus(Context context, String status) {
        prefs(context).edit().putString(KEY_LAST_STATUS, status).apply();
    }

    public static synchronized void setListenerConnected(Context context, boolean connected) {
        prefs(context).edit()
                .putBoolean(KEY_LISTENER_CONNECTED, connected)
                .putString(KEY_LAST_STATUS, connected ? "Notification Listener เชื่อมต่อแล้ว" : "Notification Listener ถูกตัดการเชื่อมต่อ")
                .apply();
    }

    public static synchronized void saveTestResult(Context context, TestResult result) {
        prefs(context).edit()
                .putBoolean(KEY_TEST_OK, result.success)
                .putInt(KEY_TEST_CODE, result.code)
                .putLong(KEY_TEST_MS, result.latencyMs)
                .putString(KEY_TEST_MESSAGE, result.message)
                .putString(KEY_TEST_DETAIL, result.detail)
                .putLong(KEY_TEST_AT, result.testedAt)
                .putString(KEY_TEST_KIND, result.kind.name())
                .apply();
    }

    public static synchronized TestResult lastTestResult(Context context) {
        SharedPreferences preferences = prefs(context);
        long at = preferences.getLong(KEY_TEST_AT, 0);
        if (at == 0) {
            return null;
        }
        FailureKind kind;
        try {
            kind = FailureKind.valueOf(preferences.getString(KEY_TEST_KIND, FailureKind.NONE.name()));
        } catch (Exception exception) {
            kind = FailureKind.NONE;
        }
        return new TestResult(
                preferences.getBoolean(KEY_TEST_OK, false),
                preferences.getInt(KEY_TEST_CODE, -1),
                preferences.getLong(KEY_TEST_MS, 0),
                preferences.getString(KEY_TEST_MESSAGE, ""),
                preferences.getString(KEY_TEST_DETAIL, ""),
                at,
                kind);
    }

    /** Clears history and queue together. Callers must ask the user first. */
    public static synchronized void clearEvents(Context context) {
        EventDatabase.get(context).clearAll();
        prefs(context).edit()
                .putLong(KEY_IN_CENTS, 0)
                .putLong(KEY_OUT_CENTS, 0)
                .putInt(KEY_IN_COUNT, 0)
                .putInt(KEY_OUT_COUNT, 0)
                .putInt(KEY_SENT_OK, 0)
                .putInt(KEY_SENT_FAILED, 0)
                .putLong(KEY_AVG_LATENCY, 0)
                .putLong(KEY_LAST_EVENT_AT, 0)
                .putString(KEY_LAST_STATUS, "ล้างรายการแล้ว")
                .apply();
    }

    public static synchronized int recoverStuckSending(Context context) {
        return EventDatabase.get(context).recoverStuckSending(
                System.currentTimeMillis(), SENDING_STALE_MS);
    }

    public static synchronized int countSendable(Context context) {
        return EventDatabase.get(context).countSendable(RetryPolicy.MAX_ATTEMPTS);
    }

    public static synchronized QueueStats queueStats(Context context) {
        EventDatabase database = EventDatabase.get(context);
        QueueStats stats = new QueueStats();
        stats.pending = database.countByStatus(EventDatabase.STATUS_PENDING);
        stats.sending = database.countByStatus(EventDatabase.STATUS_SENDING);
        stats.failed = database.countByStatus(EventDatabase.STATUS_FAILED);
        stats.sent = database.countByStatus(EventDatabase.STATUS_SUCCESS);
        stats.total = database.countAll();
        stats.level = QueueLimits.level(stats.queued());
        stats.percent = QueueLimits.percent(stats.queued());
        return stats;
    }

    public static synchronized Snapshot snapshot(Context context) {
        migrateLegacyQueue(context);
        ensureToday(context);
        SharedPreferences preferences = prefs(context);
        Snapshot snapshot = new Snapshot();
        snapshot.endpoint = getEndpoint(context);
        snapshot.deviceId = deviceId(context);
        snapshot.listenerConnected = preferences.getBoolean(KEY_LISTENER_CONNECTED, false);
        snapshot.inCents = preferences.getLong(KEY_IN_CENTS, 0);
        snapshot.outCents = preferences.getLong(KEY_OUT_CENTS, 0);
        snapshot.inCount = preferences.getInt(KEY_IN_COUNT, 0);
        snapshot.outCount = preferences.getInt(KEY_OUT_COUNT, 0);
        snapshot.sentOk = preferences.getInt(KEY_SENT_OK, 0);
        snapshot.sentFailed = preferences.getInt(KEY_SENT_FAILED, 0);
        snapshot.avgLatencyMs = preferences.getLong(KEY_AVG_LATENCY, 0);
        snapshot.lastStatus = preferences.getString(KEY_LAST_STATUS, "ยังไม่มีรายการ");
        snapshot.lastEventAt = preferences.getLong(KEY_LAST_EVENT_AT, 0);
        snapshot.queue = queueStats(context);
        snapshot.pendingCount = snapshot.queue.queued();
        snapshot.events = EventDatabase.get(context).recentEvents(HISTORY_LIMIT);
        snapshot.testResult = lastTestResult(context);
        return snapshot;
    }

    private static void ensureToday(Context context) {
        SharedPreferences preferences = prefs(context);
        String today = new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date());
        if (today.equals(preferences.getString(KEY_DAY, ""))) {
            return;
        }
        preferences.edit()
                .putString(KEY_DAY, today)
                .putLong(KEY_IN_CENTS, 0)
                .putLong(KEY_OUT_CENTS, 0)
                .putInt(KEY_IN_COUNT, 0)
                .putInt(KEY_OUT_COUNT, 0)
                .putInt(KEY_SENT_OK, 0)
                .putInt(KEY_SENT_FAILED, 0)
                .putLong(KEY_AVG_LATENCY, 0)
                .apply();
    }

    /**
     * Imports the old SharedPreferences queue once. Nothing is deleted.
     */
    static synchronized void migrateLegacyQueue(Context context) {
        SharedPreferences preferences = prefs(context);
        if (preferences.getBoolean(KEY_LEGACY_MIGRATED, false)) {
            return;
        }
        List<SyncEvent> pending = readLegacy(preferences, KEY_LEGACY_PENDING);
        List<SyncEvent> recent = readLegacy(preferences, KEY_LEGACY_RECENT);
        EventDatabase database = EventDatabase.get(context);
        for (SyncEvent event : pending) {
            database.insertEvent(event, EventDatabase.STATUS_PENDING);
        }
        for (SyncEvent event : recent) {
            if (!database.containsId(event.id)) {
                database.insertEvent(event, EventDatabase.STATUS_ARCHIVED);
            }
        }
        preferences.edit()
                .putBoolean(KEY_LEGACY_MIGRATED, true)
                .putString(KEY_LEGACY_PENDING, "[]")
                .putString(KEY_LEGACY_RECENT, "[]")
                .apply();
    }

    private static List<SyncEvent> readLegacy(SharedPreferences preferences, String key) {
        List<SyncEvent> events = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(preferences.getString(key, "[]"));
            for (int i = 0; i < array.length(); i++) {
                JSONObject object = array.optJSONObject(i);
                if (object != null) {
                    events.add(SyncEvent.fromJson(object));
                }
            }
        } catch (Exception ignored) {
        }
        return events;
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static final class QueueStats {
        public int total;
        public int pending;
        public int sending;
        public int failed;
        public int sent;
        public int percent;
        public QueueLimits.Level level = QueueLimits.Level.OK;

        public int queued() {
            return pending + sending + failed;
        }
    }

    public static final class Snapshot {
        public String endpoint = "";
        public String deviceId = "";
        public boolean listenerConnected;
        public long inCents;
        public long outCents;
        public int inCount;
        public int outCount;
        public int sentOk;
        public int sentFailed;
        public int pendingCount;
        public long avgLatencyMs;
        public String lastStatus = "";
        public long lastEventAt;
        public QueueStats queue = new QueueStats();
        public List<SyncEvent> events = new ArrayList<>();
        public TestResult testResult;
    }
}
