package com.easysync.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * Persistent store for every event and its delivery state.
 *
 * The queue lives here, not in SharedPreferences, so events survive process
 * death, a reboot and a queue larger than the old 80 item limit. Rows are never
 * deleted to make room: the UI warns instead.
 */
public final class EventDatabase extends SQLiteOpenHelper {
    public static final int STATUS_PENDING = 0;
    public static final int STATUS_SENDING = 1;
    public static final int STATUS_SUCCESS = 2;
    public static final int STATUS_FAILED = 3;
    /** Kept for history only, e.g. data migrated from the old version. */
    public static final int STATUS_ARCHIVED = 4;

    private static final String DB_NAME = "easy_sync_events.db";
    private static final int DB_VERSION = 1;
    private static final String TABLE = "events";

    private static final String COL_ID = "id";
    private static final String COL_FINGERPRINT = "fingerprint";
    private static final String COL_PACKAGE = "package_name";
    private static final String COL_APP = "app_name";
    private static final String COL_TITLE = "title";
    private static final String COL_BODY = "body_text";
    private static final String COL_RAW = "raw_text";
    private static final String COL_DIRECTION = "direction";
    private static final String COL_AMOUNT_CENTS = "amount_cents";
    private static final String COL_AMOUNT_TEXT = "amount_text";
    private static final String COL_CURRENCY = "currency";
    private static final String COL_OCCURRED = "occurred_at";
    private static final String COL_RECEIVED = "received_at";
    private static final String COL_SOURCE = "source";
    private static final String COL_STATUS = "status";
    private static final String COL_RETRY = "retry_count";
    private static final String COL_ERROR = "last_error";
    private static final String COL_ATTEMPT = "last_attempt_at";

    private static volatile EventDatabase instance;

    private EventDatabase(Context context) {
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
    }

    public static EventDatabase get(Context context) {
        EventDatabase local = instance;
        if (local == null) {
            synchronized (EventDatabase.class) {
                local = instance;
                if (local == null) {
                    local = new EventDatabase(context.getApplicationContext());
                    instance = local;
                }
            }
        }
        return local;
    }

    @Override
    public void onCreate(SQLiteDatabase database) {
        database.execSQL("CREATE TABLE " + TABLE + " ("
                + COL_ID + " TEXT PRIMARY KEY NOT NULL,"
                + COL_FINGERPRINT + " TEXT NOT NULL DEFAULT '',"
                + COL_PACKAGE + " TEXT NOT NULL DEFAULT '',"
                + COL_APP + " TEXT NOT NULL DEFAULT '',"
                + COL_TITLE + " TEXT NOT NULL DEFAULT '',"
                + COL_BODY + " TEXT NOT NULL DEFAULT '',"
                + COL_RAW + " TEXT NOT NULL DEFAULT '',"
                + COL_DIRECTION + " TEXT NOT NULL DEFAULT 'UNKNOWN',"
                + COL_AMOUNT_CENTS + " INTEGER NOT NULL DEFAULT 0,"
                + COL_AMOUNT_TEXT + " TEXT NOT NULL DEFAULT '',"
                + COL_CURRENCY + " TEXT NOT NULL DEFAULT 'THB',"
                + COL_OCCURRED + " INTEGER NOT NULL DEFAULT 0,"
                + COL_RECEIVED + " INTEGER NOT NULL DEFAULT 0,"
                + COL_SOURCE + " TEXT NOT NULL DEFAULT 'notification',"
                + COL_STATUS + " INTEGER NOT NULL DEFAULT 0,"
                + COL_RETRY + " INTEGER NOT NULL DEFAULT 0,"
                + COL_ERROR + " TEXT NOT NULL DEFAULT '',"
                + COL_ATTEMPT + " INTEGER NOT NULL DEFAULT 0)");
        database.execSQL("CREATE INDEX idx_events_status ON " + TABLE + " (" + COL_STATUS + ", " + COL_RECEIVED + ")");
        database.execSQL("CREATE INDEX idx_events_received ON " + TABLE + " (" + COL_RECEIVED + ")");
    }

    /**
     * Version 1 is the first schema. Future versions must migrate, never drop
     * user events.
     */
    @Override
    public void onUpgrade(SQLiteDatabase database, int oldVersion, int newVersion) {
        if (oldVersion < 1) {
            onCreate(database);
        }
    }

    public synchronized boolean insertEvent(SyncEvent event, int status) {
        ContentValues values = new ContentValues();
        values.put(COL_ID, event.id);
        values.put(COL_FINGERPRINT, event.fingerprint);
        values.put(COL_PACKAGE, event.packageName);
        values.put(COL_APP, event.appName);
        values.put(COL_TITLE, event.title);
        values.put(COL_BODY, event.text);
        values.put(COL_RAW, event.rawText);
        values.put(COL_DIRECTION, event.direction);
        values.put(COL_AMOUNT_CENTS, event.amountCents);
        values.put(COL_AMOUNT_TEXT, event.amountText);
        values.put(COL_CURRENCY, event.currency);
        values.put(COL_OCCURRED, event.occurredAt);
        values.put(COL_RECEIVED, event.receivedAt);
        values.put(COL_SOURCE, event.source);
        values.put(COL_STATUS, status);
        values.put(COL_RETRY, 0);
        values.put(COL_ERROR, "");
        values.put(COL_ATTEMPT, 0);
        long row = getWritableDatabase().insertWithOnConflict(
                TABLE, null, values, SQLiteDatabase.CONFLICT_IGNORE);
        return row != -1;
    }

    public synchronized boolean containsId(String eventId) {
        if (eventId == null || eventId.isEmpty()) {
            return false;
        }
        try (Cursor cursor = getReadableDatabase().query(
                TABLE, new String[]{COL_ID}, COL_ID + " = ?",
                new String[]{eventId}, null, null, null, "1")) {
            return cursor.moveToFirst();
        }
    }

    /** Recent rows for duplicate checks. */
    public synchronized List<SyncEvent> recentSince(long sinceMillis) {
        return queryEvents(COL_RECEIVED + " >= ?", new String[]{String.valueOf(sinceMillis)}, "200");
    }

    public synchronized List<SyncEvent> recentEvents(int limit) {
        return queryEvents(null, null, String.valueOf(Math.max(1, limit)));
    }

    public synchronized List<QueueItem> queue(int limit) {
        List<QueueItem> items = new ArrayList<>();
        String where = COL_STATUS + " IN (" + STATUS_PENDING + "," + STATUS_SENDING + "," + STATUS_FAILED + ")";
        try (Cursor cursor = getReadableDatabase().query(
                TABLE, null, where, null, null, null,
                COL_RECEIVED + " ASC", String.valueOf(Math.max(1, limit)))) {
            while (cursor.moveToNext()) {
                items.add(readQueueItem(cursor));
            }
        }
        return items;
    }

    public synchronized int countByStatus(int status) {
        return count(COL_STATUS + " = ?", new String[]{String.valueOf(status)});
    }

    public synchronized int countQueue() {
        return count(COL_STATUS + " IN (" + STATUS_PENDING + "," + STATUS_SENDING + "," + STATUS_FAILED + ")", null);
    }

    public synchronized int countSendable(int maxAttempts) {
        return count(COL_STATUS + " IN (" + STATUS_PENDING + ","
                        + STATUS_FAILED + ") AND " + COL_RETRY + " < ?",
                new String[]{String.valueOf(maxAttempts)});
    }

    public synchronized int countAll() {
        return count(null, null);
    }

    /** Atomically takes one item for sending so two senders cannot post it twice. */
    public synchronized boolean claim(String eventId, long now) {
        ContentValues values = new ContentValues();
        values.put(COL_STATUS, STATUS_SENDING);
        values.put(COL_ATTEMPT, now);
        int rows = getWritableDatabase().update(
                TABLE, values,
                COL_ID + " = ? AND " + COL_STATUS + " IN (" + STATUS_PENDING + "," + STATUS_FAILED + ")",
                new String[]{eventId});
        return rows > 0;
    }

    public synchronized void markSent(String eventId, long now) {
        ContentValues values = new ContentValues();
        values.put(COL_STATUS, STATUS_SUCCESS);
        values.put(COL_ERROR, "");
        values.put(COL_ATTEMPT, now);
        getWritableDatabase().update(TABLE, values, COL_ID + " = ?", new String[]{eventId});
    }

    public synchronized void markFailed(String eventId, String error, long now) {
        getWritableDatabase().execSQL(
                "UPDATE " + TABLE + " SET " + COL_STATUS + " = " + STATUS_FAILED + ", "
                        + COL_RETRY + " = " + COL_RETRY + " + 1, "
                        + COL_ERROR + " = ?, " + COL_ATTEMPT + " = ? WHERE " + COL_ID + " = ?",
                new Object[]{error == null ? "" : error, now, eventId});
    }

    /**
     * Marks an item that will not get better by retrying (for example HTTP 400).
     * The retry count is pushed to the limit so automatic retry stops.
     */
    public synchronized void markPermanentFailure(String eventId, String error, int attemptLimit, long now) {
        ContentValues values = new ContentValues();
        values.put(COL_STATUS, STATUS_FAILED);
        values.put(COL_RETRY, attemptLimit);
        values.put(COL_ERROR, error == null ? "" : error);
        values.put(COL_ATTEMPT, now);
        getWritableDatabase().update(TABLE, values, COL_ID + " = ?", new String[]{eventId});
    }

    /**
     * A user action, for example after a wrong endpoint was fixed. Failed items
     * become sendable again from the first attempt.
     */
    public synchronized int resetRetries() {
        ContentValues values = new ContentValues();
        values.put(COL_RETRY, 0);
        values.put(COL_ATTEMPT, 0);
        return getWritableDatabase().update(
                TABLE, values, COL_STATUS + " = ?", new String[]{String.valueOf(STATUS_FAILED)});
    }

    /**
     * After a crash or process kill an item can stay in SENDING. Put stale ones
     * back in the queue so they are retried instead of being lost.
     */
    public synchronized int recoverStuckSending(long now, long staleMillis) {
        ContentValues values = new ContentValues();
        values.put(COL_STATUS, STATUS_PENDING);
        return getWritableDatabase().update(
                TABLE, values,
                COL_STATUS + " = ? AND " + COL_ATTEMPT + " < ?",
                new String[]{String.valueOf(STATUS_SENDING), String.valueOf(now - staleMillis)});
    }

    public synchronized void clearAll() {
        getWritableDatabase().delete(TABLE, null, null);
    }

    private int count(String where, String[] args) {
        try (Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM " + TABLE + (where == null ? "" : " WHERE " + where), args)) {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        }
    }

    private List<SyncEvent> queryEvents(String where, String[] args, String limit) {
        List<SyncEvent> events = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query(
                TABLE, null, where, args, null, null,
                COL_RECEIVED + " DESC", limit)) {
            while (cursor.moveToNext()) {
                events.add(readEvent(cursor));
            }
        }
        return events;
    }

    private QueueItem readQueueItem(Cursor cursor) {
        SyncEvent event = readEvent(cursor);
        int status = cursor.getInt(cursor.getColumnIndexOrThrow(COL_STATUS));
        int retry = cursor.getInt(cursor.getColumnIndexOrThrow(COL_RETRY));
        String error = cursor.getString(cursor.getColumnIndexOrThrow(COL_ERROR));
        long attempt = cursor.getLong(cursor.getColumnIndexOrThrow(COL_ATTEMPT));
        return new QueueItem(event, status, retry, error, attempt);
    }

    private SyncEvent readEvent(Cursor cursor) {
        SyncEvent event = new SyncEvent(cursor.getString(cursor.getColumnIndexOrThrow(COL_ID)));
        event.fingerprint = string(cursor, COL_FINGERPRINT);
        event.packageName = string(cursor, COL_PACKAGE);
        event.appName = string(cursor, COL_APP);
        event.title = string(cursor, COL_TITLE);
        event.text = string(cursor, COL_BODY);
        event.rawText = string(cursor, COL_RAW);
        event.direction = string(cursor, COL_DIRECTION);
        event.amountCents = cursor.getLong(cursor.getColumnIndexOrThrow(COL_AMOUNT_CENTS));
        event.amountText = string(cursor, COL_AMOUNT_TEXT);
        event.currency = string(cursor, COL_CURRENCY);
        event.occurredAt = cursor.getLong(cursor.getColumnIndexOrThrow(COL_OCCURRED));
        event.receivedAt = cursor.getLong(cursor.getColumnIndexOrThrow(COL_RECEIVED));
        event.source = string(cursor, COL_SOURCE);
        return event;
    }

    private String string(Cursor cursor, String column) {
        String value = cursor.getString(cursor.getColumnIndexOrThrow(column));
        return value == null ? "" : value;
    }
}
