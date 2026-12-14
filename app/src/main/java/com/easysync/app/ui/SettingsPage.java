package com.easysync.app.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.easysync.app.QueueLimits;
import com.easysync.app.SyncStore;

/** Permissions, queue state and on-device data. */
public final class SettingsPage extends LinearLayout {
    private final PageHost host;
    private final ConnectionRow listenerRow;
    private final ConnectionRow endpointRow;
    private final ConnectionRow queueRow;
    private final TextView queueSummary;
    private final LinearLayout warningBox;
    private final TextView warningTitle;
    private final TextView warningDetail;
    private final TextView device;

    public SettingsPage(Context context, PageHost host) {
        super(context);
        this.host = host;
        setOrientation(VERTICAL);

        addView(pageHeader(context), UiKit.matchWidth());
        addView(UiKit.spacer(context, 24));

        listenerRow = new ConnectionRow(context, "Notification Access");
        endpointRow = new ConnectionRow(context, "API endpoint");
        queueRow = new ConnectionRow(context, "คิวรอส่ง");

        addView(UiKit.hairline(context));
        addView(listenerRow.root, UiKit.matchWidth());
        addView(UiKit.hairline(context));
        addView(endpointRow.root, UiKit.matchWidth());
        addView(UiKit.hairline(context));
        addView(queueRow.root, UiKit.matchWidth());
        addView(UiKit.hairline(context));

        queueSummary = UiKit.text(context, "", 13, Theme.INK_SOFT, Typeface.DEFAULT);
        queueSummary.setPadding(0, Theme.dp(context, 14), 0, 0);
        queueSummary.setLineSpacing(Theme.dp(context, 2), 1f);
        addView(queueSummary, UiKit.matchWidth());

        warningBox = new LinearLayout(context);
        warningBox.setOrientation(VERTICAL);
        warningBox.setPadding(Theme.dp(context, 14), Theme.dp(context, 12),
                Theme.dp(context, 14), Theme.dp(context, 12));
        warningTitle = UiKit.text(context, "", 13, Theme.WARNING, Theme.MEDIUM);
        warningBox.addView(warningTitle, UiKit.matchWidth());
        warningDetail = UiKit.text(context, "", 12, Theme.INK_SOFT, Typeface.DEFAULT);
        warningDetail.setPadding(0, Theme.dp(context, 4), 0, 0);
        warningDetail.setLineSpacing(Theme.dp(context, 2), 1f);
        warningBox.addView(warningDetail, UiKit.matchWidth());
        LinearLayout.LayoutParams warningParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        warningParams.setMargins(0, Theme.dp(context, 14), 0, 0);
        warningBox.setVisibility(GONE);
        addView(warningBox, warningParams);

        TextView access = UiKit.button(context, "เปิดการตั้งค่าการเข้าถึง", true,
                view -> host.openNotificationAccess());
        LinearLayout.LayoutParams accessParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(context, 52));
        accessParams.setMargins(0, Theme.dp(context, 24), 0, 0);
        addView(access, accessParams);

        TextView battery = UiKit.button(context, "ตั้งค่า Battery เป็น Unrestricted", false,
                view -> host.openBatterySettings());
        LinearLayout.LayoutParams batteryParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(context, 52));
        batteryParams.setMargins(0, Theme.dp(context, 10), 0, 0);
        addView(battery, batteryParams);

        TextView dataTitle = UiKit.text(context, "ข้อมูลในเครื่อง", 18, Theme.INK, Typeface.DEFAULT_BOLD);
        dataTitle.setPadding(0, Theme.dp(context, 40), 0, 0);
        addView(dataTitle, UiKit.matchWidth());

        device = UiKit.text(context, "Device ID " + SyncStore.deviceId(context), 12, Theme.MUTED, Typeface.DEFAULT);
        device.setPadding(0, Theme.dp(context, 6), 0, 0);
        device.setTextIsSelectable(true);
        addView(device, UiKit.matchWidth());

        TextView retry = UiKit.button(context, "ลองส่งคิวอีกครั้ง", false, view -> host.retryQueue());
        LinearLayout.LayoutParams retryParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(context, 52));
        retryParams.setMargins(0, Theme.dp(context, 20), 0, 0);
        addView(retry, retryParams);

        TextView clear = UiKit.dangerButton(context, "ล้างรายการทั้งหมด", view -> host.clearAllData());
        LinearLayout.LayoutParams clearParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(context, 52));
        clearParams.setMargins(0, Theme.dp(context, 10), 0, 0);
        addView(clear, clearParams);
        addView(UiKit.spacer(context, 32));
    }

    private View pageHeader(Context context) {
        LinearLayout box = new LinearLayout(context);
        box.setOrientation(VERTICAL);
        TextView title = UiKit.text(context, "ตั้งค่า", 32, Theme.INK, Typeface.DEFAULT_BOLD);
        title.setLetterSpacing(-0.01f);
        box.addView(title, UiKit.wrap());
        TextView desc = UiKit.text(context,
                "สิทธิ์การเข้าถึง สถานะคิว และข้อมูลที่เก็บในเครื่อง",
                14, Theme.MUTED, Typeface.DEFAULT);
        desc.setPadding(0, Theme.dp(context, 8), 0, 0);
        desc.setLineSpacing(Theme.dp(context, 2), 1f);
        box.addView(desc, UiKit.matchWidth());
        return box;
    }

    public void bind(SyncStore.Snapshot snapshot, boolean listenerEnabled) {
        if (snapshot == null) {
            return;
        }
        Context context = getContext();
        boolean endpointReady = !snapshot.endpoint.isEmpty();

        listenerRow.set(listenerEnabled, listenerEnabled ? "เปิดแล้ว" : "ยังไม่เปิด");
        endpointRow.set(endpointReady, endpointReady ? "ตั้งค่าแล้ว" : "ยังไม่ตั้งค่า");
        boolean emptyQueue = snapshot.queue.queued() == 0;
        queueRow.set(emptyQueue, emptyQueue ? "ว่าง" : snapshot.queue.queued() + " รายการ");

        queueSummary.setText("รอส่ง " + snapshot.queue.pending
                + " • กำลังส่ง " + snapshot.queue.sending
                + " • ส่งไม่สำเร็จ " + snapshot.queue.failed
                + " • ส่งแล้ว " + snapshot.queue.sent
                + "\nใช้พื้นที่คิว " + snapshot.queue.queued() + " / " + QueueLimits.SOFT_LIMIT
                + " (" + snapshot.queue.percent + "%)");

        QueueLimits.Level level = snapshot.queue.level;
        if (level == QueueLimits.Level.OK) {
            warningBox.setVisibility(GONE);
        } else {
            boolean full = level == QueueLimits.Level.FULL;
            warningBox.setVisibility(VISIBLE);
            warningBox.setBackground(Theme.stroked(context,
                    full ? Theme.DANGER_WASH : android.graphics.Color.rgb(253, 246, 231),
                    full ? android.graphics.Color.argb(110, 196, 52, 44)
                            : android.graphics.Color.argb(110, 190, 120, 0), 12));
            warningTitle.setTextColor(full ? Theme.NEGATIVE : Theme.WARNING);
            warningTitle.setText(full
                    ? "คิวเต็มแล้ว"
                    : level == QueueLimits.Level.CRITICAL ? "คิวใกล้เต็ม" : "คิวเริ่มเยอะ");
            warningDetail.setText("Easy Sync ไม่ลบรายการเก่าให้เอง "
                    + "ถ้า endpoint ใช้งานไม่ได้ รายการจะรออยู่ในคิวจนกว่าจะส่งได้");
        }

        device.setText("Device ID " + snapshot.deviceId);
    }

    private static final class ConnectionRow {
        final LinearLayout root;
        final TextView value;

        ConnectionRow(Context context, String label) {
            root = new LinearLayout(context);
            root.setOrientation(HORIZONTAL);
            root.setGravity(Gravity.CENTER_VERTICAL);
            root.setPadding(0, Theme.dp(context, 16), 0, Theme.dp(context, 16));
            root.addView(UiKit.text(context, label, 16, Theme.INK, Typeface.DEFAULT),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            value = UiKit.text(context, "", 14, Theme.MUTED, Theme.MEDIUM);
            root.addView(value, UiKit.wrap());
        }

        void set(boolean ok, String label) {
            value.setText(label);
            value.setTextColor(ok ? Theme.POSITIVE : Theme.WARNING);
        }
    }
}
