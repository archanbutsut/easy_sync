package com.easysync.app;

import android.content.Context;
import android.content.Intent;

import org.json.JSONObject;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Delivery logic. Every event is stored in SQLite first and then sent. A failed
 * send stays in the queue for the background worker.
 */
public final class SyncEngine {
    public static final String ACTION_SYNC_UPDATED = "com.easysync.app.SYNC_UPDATED";
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final int BATCH_LIMIT = 50;

    private SyncEngine() {
    }

    public static void handleNotification(Context context, SyncEvent event) {
        Context appContext = context.getApplicationContext();
        boolean isNew = SyncStore.recordEvent(appContext, event);
        broadcast(appContext);
        if (isNew) {
            trySendNow(appContext);
            SyncWorker.scheduleRetry(appContext);
        }
    }

    /** Sends the queue on a background thread. */
    public static void flushPending(Context context) {
        Context appContext = context.getApplicationContext();
        EXECUTOR.execute(() -> {
            sendPending(appContext);
            SyncWorker.scheduleRetry(appContext);
        });
    }

    /**
     * User pressed retry: failed items become due again. Only an explicit user
     * action resets the retry counter, so a broken endpoint cannot loop forever.
     */
    public static void retryAll(Context context) {
        Context appContext = context.getApplicationContext();
        EXECUTOR.execute(() -> {
            SyncStore.resetFailedForRetry(appContext);
            sendPending(appContext);
            SyncWorker.scheduleRetry(appContext);
        });
    }

    private static void trySendNow(Context context) {
        EXECUTOR.execute(() -> {
            sendPending(context);
            SyncWorker.scheduleRetry(context);
        });
    }

    /**
     * Sends due items and returns how many items still need a try.
     */
    public static int sendPending(Context context) {
        Context app = context.getApplicationContext();
        SyncStore.recoverStuckSending(app);
        String endpoint = SyncStore.getEndpoint(app);
        if (endpoint.isEmpty()) {
            SyncStore.setLastStatus(app, "รอตั้งค่า API endpoint");
            return SyncStore.countSendable(app);
        }

        List<QueueItem> queue = SyncStore.queue(app);
        int handled = 0;
        String lastStatus = "";
        long now = System.currentTimeMillis();
        for (QueueItem item : queue) {
            if (handled >= BATCH_LIMIT) {
                break;
            }
            if (!RetryPolicy.hasAttemptsLeft(item.retryCount)) {
                continue;
            }
            if (!RetryPolicy.isDue(item.retryCount, item.lastAttemptAt, now)) {
                continue;
            }
            if (!SyncStore.claim(app, item.event.id)) {
                continue;
            }
            handled++;

            ApiClient.Result result = post(app, endpoint, item.event);
            if (result.success) {
                SyncStore.markSent(app, item.event.id, result.latencyMs,
                        successLabel(endpoint, result.code));
                lastStatus = successLabel(endpoint, result.code);
                continue;
            }

            String error = "ส่งไม่สำเร็จ (" + result.kindLabel() + "): " + result.errorMessage;
            if (result.retryable()) {
                SyncStore.markFailed(app, item.event.id, error);
            } else {
                // A permanent error will not get better by retrying. Park the item
                // and stop the batch so one broken endpoint does not fail all.
                SyncStore.markPermanentFailure(app, item.event.id, error);
            }
            lastStatus = error;
            if (!result.retryable()) {
                break;
            }
        }

        if (!lastStatus.isEmpty()) {
            SyncStore.setLastStatus(app, lastStatus);
        }
        broadcast(app);
        return SyncStore.countSendable(app);
    }

    private static String successLabel(String endpoint, int code) {
        String channel = DiscordWebhookPayload.isDiscordWebhook(endpoint) ? "ส่ง Discord embed สำเร็จ" : "ส่ง API สำเร็จ";
        return channel + " HTTP " + code;
    }

    private static ApiClient.Result post(Context context, String endpoint, SyncEvent event) {
        try {
            String deviceId = SyncStore.deviceId(context);
            String version = BuildConfig.VERSION_NAME;
            boolean discord = DiscordWebhookPayload.isDiscordWebhook(endpoint);
            JSONObject payload;
            if (discord) {
                payload = DiscordWebhookPayload.fromEvent(event, deviceId, version);
            } else {
                payload = event.toJson();
                payload.put("device_id", deviceId);
                payload.put("app_version", version);
                payload.put("idempotency_key", event.id);
            }
            return ApiClient.postJson(endpoint, payload, event.id);
        } catch (Exception exception) {
            return ApiClient.Result.failureForEngine(exception);
        }
    }

    /**
     * Validates the URL, sends one test event and stores the full result.
     */
    public static void testConnection(Context context, String rawEndpoint, TestCallback callback) {
        Context app = context.getApplicationContext();
        EndpointPolicy.Validation validation = EndpointPolicy.validate(rawEndpoint);
        long now = System.currentTimeMillis();
        if (!validation.ok) {
            TestResult result = new TestResult(false, -1, 0,
                    validation.error, "", now, FailureKind.BLOCKED_INSECURE);
            SyncStore.saveTestResult(app, result);
            broadcast(app);
            if (callback != null) {
                callback.onResult(result);
            }
            return;
        }

        EXECUTOR.execute(() -> {
            ApiClient.Result apiResult;
            SyncEvent event = SyncEvent.testEvent(app);
            if (validation.endpoint.isEmpty()) {
                apiResult = ApiClient.Result.failureForEngine(
                        new IllegalArgumentException("ยังไม่ได้ตั้งค่า endpoint"));
            } else {
                apiResult = post(app, validation.endpoint, event);
                if (apiResult.success) {
                    SyncStore.recordArchived(app, event);
                }
            }
            TestResult result = TestResult.from(apiResult, System.currentTimeMillis());
            SyncStore.saveTestResult(app, result);
            SyncStore.setLastStatus(app, result.success
                    ? "ทดสอบ API สำเร็จ HTTP " + result.code
                    : "ทดสอบ API ไม่สำเร็จ: " + result.message);
            broadcast(app);
            if (callback != null) {
                callback.onResult(result);
            }
        });
    }

    public interface TestCallback {
        void onResult(TestResult result);
    }

    static void broadcast(Context context) {
        context.sendBroadcast(new Intent(ACTION_SYNC_UPDATED).setPackage(context.getPackageName()));
    }
}
