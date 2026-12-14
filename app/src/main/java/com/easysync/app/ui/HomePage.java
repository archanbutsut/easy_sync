package com.easysync.app.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.easysync.app.QueueLimits;
import com.easysync.app.SyncEvent;
import com.easysync.app.SyncStore;

import java.util.List;

/** Net balance for today, one status line, sync numbers and recent activity. */
public final class HomePage extends LinearLayout {
    private final PageHost host;

    private final TextView netValue;
    private final TextView inValue;
    private final TextView inNote;
    private final TextView outValue;
    private final TextView outNote;
    private final TextView ledgerCaption;
    private final LinearLayout splitBar;
    private final View statusDot;
    private final TextView statusTitle;
    private final TextView statusDetail;
    private final TextView statusCta;
    private final TextView sentValue;
    private final TextView latencyValue;
    private final TextView queueValue;
    private final LinearLayout queueBanner;
    private final TextView queueBannerTitle;
    private final TextView queueBannerDetail;
    private final LinearLayout recentList;

    private int statusAction;

    public HomePage(Context context, PageHost host) {
        super(context);
        this.host = host;
        setOrientation(VERTICAL);

        addView(header(), UiKit.matchWidth());
        addView(UiKit.spacer(context, 32));

        // Net balance as plain type on the page, no card around it.
        LinearLayout ledger = new LinearLayout(context);
        ledger.setOrientation(VERTICAL);
        ledger.addView(UiKit.text(context, "ยอดสุทธิวันนี้", 13, Theme.MUTED, Theme.MEDIUM), UiKit.wrap());

        netValue = UiKit.amount(context, Format.money(0), 48, Theme.INK, Theme.MEDIUM);
        netValue.setLetterSpacing(-0.02f);
        netValue.setPadding(0, Theme.dp(context, 2), 0, 0);
        autoFit(netValue, 28, 48);
        ledger.addView(netValue, UiKit.matchWidth());

        splitBar = new LinearLayout(context);
        splitBar.setOrientation(HORIZONTAL);
        splitBar.setBackground(Theme.round(context, Theme.TRACK, 2));
        splitBar.setClipToOutline(true);
        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(context, 6));
        barParams.setMargins(0, Theme.dp(context, 18), 0, 0);
        ledger.addView(splitBar, barParams);

        LinearLayout flows = new LinearLayout(context);
        flows.setOrientation(HORIZONTAL);
        flows.setPadding(0, Theme.dp(context, 20), 0, 0);
        FlowColumn income = new FlowColumn(context, "เข้า", true);
        FlowColumn outcome = new FlowColumn(context, "ออก", false);
        flows.addView(income.root, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        flows.addView(UiKit.verticalDivider(context, ViewGroup.LayoutParams.MATCH_PARENT));
        flows.addView(outcome.root, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        ledger.addView(flows, UiKit.matchWidth());

        inValue = income.value;
        inNote = income.note;
        outValue = outcome.value;
        outNote = outcome.note;

        ledgerCaption = UiKit.text(context, "ยังไม่มีรายการวันนี้", 12, Theme.MUTED, Typeface.DEFAULT);
        ledgerCaption.setPadding(0, Theme.dp(context, 16), 0, 0);
        ledger.addView(ledgerCaption, UiKit.wrap());
        addView(ledger, UiKit.matchWidth());

        addView(UiKit.spacer(context, 28));
        addView(UiKit.hairline(context));
        addView(UiKit.spacer(context, 22));

        // One status line, plus a fix-it action when something is wrong.
        LinearLayout status = new LinearLayout(context);
        status.setOrientation(VERTICAL);
        LinearLayout statusRow = new LinearLayout(context);
        statusRow.setOrientation(HORIZONTAL);
        statusRow.setGravity(Gravity.TOP);
        statusRow.setClickable(true);
        statusRow.setFocusable(true);
        statusRow.setMinimumHeight(Theme.dp(context, Theme.TOUCH_TARGET_DP));
        statusRow.setOnClickListener(view -> onStatusAction());

        statusDot = new View(context);
        statusDot.setBackground(Theme.round(context, Theme.WARNING, 99));
        LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(
                Theme.dp(context, 8), Theme.dp(context, 8));
        dotParams.setMargins(0, Theme.dp(context, 9), Theme.dp(context, 12), 0);
        statusRow.addView(statusDot, dotParams);

        LinearLayout statusCopy = new LinearLayout(context);
        statusCopy.setOrientation(VERTICAL);
        statusTitle = UiKit.text(context, "กำลังตรวจสอบสถานะ", 16, Theme.INK, Theme.MEDIUM);
        statusCopy.addView(statusTitle, UiKit.wrap());
        statusDetail = UiKit.text(context, "ตรวจสอบสิทธิ์และ API endpoint", 13, Theme.MUTED, Typeface.DEFAULT);
        statusDetail.setPadding(0, Theme.dp(context, 3), 0, 0);
        statusDetail.setLineSpacing(Theme.dp(context, 2), 1f);
        statusCopy.addView(statusDetail, UiKit.matchWidth());
        statusRow.addView(statusCopy, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        statusCta = UiKit.text(context, "", 13, Theme.INK, Theme.MEDIUM);
        statusCta.setPadding(Theme.dp(context, 14), Theme.dp(context, 8), 0, Theme.dp(context, 8));
        statusCta.setVisibility(GONE);
        statusRow.addView(statusCta, UiKit.wrap());
        status.addView(statusRow, UiKit.matchWidth());

        LinearLayout strip = new LinearLayout(context);
        strip.setOrientation(HORIZONTAL);
        strip.setGravity(Gravity.CENTER_VERTICAL);
        strip.setPadding(0, Theme.dp(context, 22), 0, 0);
        sentValue = statCell(context, strip, "ส่งสำเร็จ", false);
        strip.addView(UiKit.verticalDivider(context, Theme.dp(context, 36)));
        latencyValue = statCell(context, strip, "ดีเลย์เฉลี่ย", true);
        strip.addView(UiKit.verticalDivider(context, Theme.dp(context, 36)));
        queueValue = statCell(context, strip, "คิวรอส่ง", true);
        status.addView(strip, UiKit.matchWidth());
        addView(status, UiKit.matchWidth());

        // Queue warning banner, hidden until the queue needs attention.
        queueBanner = new LinearLayout(context);
        queueBanner.setOrientation(VERTICAL);
        queueBanner.setPadding(Theme.dp(context, 14), Theme.dp(context, 12),
                Theme.dp(context, 14), Theme.dp(context, 12));
        LinearLayout.LayoutParams bannerParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bannerParams.setMargins(0, Theme.dp(context, 20), 0, 0);
        queueBannerTitle = UiKit.text(context, "", 13, Theme.INK, Theme.MEDIUM);
        queueBanner.addView(queueBannerTitle, UiKit.matchWidth());
        queueBannerDetail = UiKit.text(context, "", 12, Theme.INK_SOFT, Typeface.DEFAULT);
        queueBannerDetail.setPadding(0, Theme.dp(context, 4), 0, 0);
        queueBannerDetail.setLineSpacing(Theme.dp(context, 2), 1f);
        queueBanner.addView(queueBannerDetail, UiKit.matchWidth());
        queueBanner.setVisibility(GONE);
        addView(queueBanner, bannerParams);

        addView(UiKit.spacer(context, 28));
        addView(UiKit.hairline(context));
        addView(UiKit.spacer(context, 24));

        LinearLayout recentHeader = new LinearLayout(context);
        recentHeader.setOrientation(HORIZONTAL);
        recentHeader.setGravity(Gravity.CENTER_VERTICAL);
        recentHeader.addView(UiKit.text(context, "กิจกรรมล่าสุด", 18, Theme.INK, Typeface.DEFAULT_BOLD),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        recentHeader.addView(UiKit.link(context, "ดูทั้งหมด →", view -> host.openRecords()), UiKit.wrap());
        addView(recentHeader, UiKit.matchWidth());
        addView(UiKit.spacer(context, 4));

        recentList = new LinearLayout(context);
        recentList.setOrientation(VERTICAL);
        addView(recentList, UiKit.matchWidth());
        addView(UiKit.spacer(context, 24));
    }

    private View header() {
        LinearLayout box = new LinearLayout(getContext());
        box.setOrientation(VERTICAL);
        TextView title = UiKit.text(getContext(), "Easy Sync", 26, Theme.INK, Typeface.DEFAULT_BOLD);
        title.setLetterSpacing(-0.01f);
        box.addView(title, UiKit.wrap());
        TextView subtitle = UiKit.text(getContext(), "ตัวช่วยซิงค์รายการธนาคาร", 13, Theme.MUTED, Typeface.DEFAULT);
        subtitle.setPadding(0, Theme.dp(getContext(), 2), 0, 0);
        box.addView(subtitle, UiKit.wrap());
        return box;
    }

    private TextView statCell(Context context, LinearLayout parent, String label, boolean inset) {
        LinearLayout cell = new LinearLayout(context);
        cell.setOrientation(VERTICAL);
        cell.setPadding(inset ? Theme.dp(context, 16) : 0, 0, 0, 0);
        TextView value = UiKit.amount(context, "-", 22, Theme.INK, Theme.MEDIUM);
        cell.addView(value, UiKit.wrap());
        TextView caption = UiKit.text(context, label, 12, Theme.MUTED, Typeface.DEFAULT);
        caption.setPadding(0, Theme.dp(context, 2), 0, 0);
        cell.addView(caption, UiKit.wrap());
        parent.addView(cell, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return value;
    }

    private void onStatusAction() {
        if (statusAction == 1) {
            host.openSettings();
        } else if (statusAction == 2) {
            host.openApi();
        } else if (statusAction == 3) {
            host.retryQueue();
        }
    }

    public void bind(SyncStore.Snapshot snapshot, boolean listenerEnabled) {
        Context context = getContext();
        if (snapshot == null) {
            return;
        }
        boolean endpointReady = !snapshot.endpoint.isEmpty();
        long net = snapshot.inCents - snapshot.outCents;

        netValue.setText(Format.signedMoney(net));
        netValue.setTextColor(net < 0 ? Theme.NEGATIVE : Theme.INK);
        inValue.setText("+" + Format.money(snapshot.inCents));
        inNote.setText(snapshot.inCount + " รายการ");
        outValue.setText("-" + Format.money(snapshot.outCents));
        outNote.setText(snapshot.outCount + " รายการ");
        renderSplitBar(snapshot.inCents, snapshot.outCents);
        ledgerCaption.setText(snapshot.lastEventAt == 0
                ? "ยังไม่มีรายการวันนี้"
                : "รายการล่าสุด " + Format.timeOfDay(snapshot.lastEventAt));

        boolean ok = false;
        String cta = "";
        String detail;
        if (!listenerEnabled) {
            statusTitle.setText("ยังไม่ได้เปิด Notification Access");
            detail = "เปิดสิทธิ์ให้ Easy Sync เพื่อเริ่มอ่านแจ้งเตือนธนาคาร";
            statusAction = 1;
            cta = "เปิดสิทธิ์ →";
        } else if (!endpointReady) {
            statusTitle.setText("ยังไม่ได้ตั้งค่า API endpoint");
            detail = "เปิดสิทธิ์แล้ว เหลือใส่ URL สำหรับรับข้อมูล";
            statusAction = 2;
            cta = "ใส่ URL →";
        } else if (snapshot.queue.queued() > 0) {
            statusTitle.setText("มีคิวรอส่ง " + snapshot.queue.queued() + " รายการ");
            detail = "แอปจะลองส่งซ้ำอัตโนมัติเมื่อมีอินเทอร์เน็ต";
            statusAction = 3;
            cta = "ส่งอีกครั้ง →";
        } else {
            ok = true;
            statusTitle.setText("พร้อมซิงค์");
            detail = TextUtils.isEmpty(snapshot.lastStatus)
                    ? "Notification Access เปิดแล้ว และ API พร้อมรับข้อมูล"
                    : snapshot.lastStatus;
            statusAction = 0;
        }
        statusDetail.setText(detail);
        statusDot.setBackground(Theme.round(context, ok ? Theme.POSITIVE : Theme.WARNING, 99));
        statusCta.setText(cta);
        statusCta.setVisibility(ok ? GONE : VISIBLE);

        sentValue.setText(String.valueOf(snapshot.sentOk));
        latencyValue.setText(snapshot.avgLatencyMs == 0 ? "-" : snapshot.avgLatencyMs + " ms");
        queueValue.setText(String.valueOf(snapshot.queue.queued()));

        bindQueueBanner(context, snapshot.queue);

        recentList.removeAllViews();
        List<SyncEvent> events = snapshot.events;
        if (events == null || events.isEmpty()) {
            recentList.addView(emptyState("ยังไม่มีรายการวันนี้"), UiKit.matchWidth());
            return;
        }
        int count = Math.min(3, events.size());
        for (int i = 0; i < count; i++) {
            recentList.addView(TransactionRow.create(context, events.get(i)), UiKit.matchWidth());
            if (i < count - 1) {
                recentList.addView(UiKit.hairline(context));
            }
        }
    }

    private void bindQueueBanner(Context context, SyncStore.QueueStats stats) {
        QueueLimits.Level level = stats.level;
        if (level == QueueLimits.Level.OK) {
            queueBanner.setVisibility(GONE);
            return;
        }
        queueBanner.setVisibility(VISIBLE);
        boolean full = level == QueueLimits.Level.FULL;
        int wash = full ? Theme.DANGER_WASH : android.graphics.Color.rgb(253, 246, 231);
        int stroke = full ? android.graphics.Color.argb(110, 196, 52, 44) : android.graphics.Color.argb(110, 190, 120, 0);
        queueBanner.setBackground(Theme.stroked(context, wash, stroke, 12));
        queueBannerTitle.setTextColor(full ? Theme.NEGATIVE : Theme.WARNING);

        String head;
        if (full) {
            head = "คิวเต็ม " + stats.queued() + " / " + QueueLimits.SOFT_LIMIT + " รายการ";
        } else if (level == QueueLimits.Level.CRITICAL) {
            head = "คิวใกล้เต็ม " + stats.queued() + " / " + QueueLimits.SOFT_LIMIT
                    + " (" + stats.percent + "%)";
        } else {
            head = "คิวเริ่มเยอะ " + stats.queued() + " / " + QueueLimits.SOFT_LIMIT
                    + " (" + stats.percent + "%)";
        }
        queueBannerTitle.setText(head);
        queueBannerDetail.setText("รอส่ง " + stats.pending + " • กำลังส่ง " + stats.sending
                + " • ส่งไม่สำเร็จ " + stats.failed
                + "\nEasy Sync จะไม่ลบรายการเก่าให้เอง ตรวจ endpoint หรือกดส่งอีกครั้ง");
        queueBanner.setOnClickListener(view -> host.retryQueue());
    }

    private void renderSplitBar(long inCents, long outCents) {
        splitBar.removeAllViews();
        long total = inCents + outCents;
        if (total <= 0) {
            return;
        }
        if (inCents <= 0) {
            splitBar.addView(segment(Theme.NEGATIVE), weight(1f));
            return;
        }
        if (outCents <= 0) {
            splitBar.addView(segment(Theme.POSITIVE), weight(1f));
            return;
        }
        float inWeight = (float) inCents / total;
        splitBar.addView(segment(Theme.POSITIVE), weight(inWeight));
        LinearLayout.LayoutParams outParams = weight(1f - inWeight);
        outParams.setMargins(Math.max(1, Theme.dp(getContext(), 2)), 0, 0, 0);
        splitBar.addView(segment(Theme.NEGATIVE), outParams);
    }

    private View segment(int color) {
        View view = new View(getContext());
        view.setBackgroundColor(color);
        return view;
    }

    private LinearLayout.LayoutParams weight(float value) {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, value);
    }

    private View emptyState(String copy) {
        TextView view = UiKit.text(getContext(), copy, 14, Theme.MUTED, Typeface.DEFAULT);
        view.setGravity(Gravity.CENTER);
        view.setLineSpacing(Theme.dp(getContext(), 3), 1f);
        view.setPadding(Theme.dp(getContext(), 8), Theme.dp(getContext(), 40),
                Theme.dp(getContext(), 8), Theme.dp(getContext(), 40));
        return view;
    }

    private void autoFit(TextView view, int minSp, int maxSp) {
        view.setMaxLines(1);
        view.setAutoSizeTextTypeUniformWithConfiguration(
                minSp, maxSp, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
    }

    private static final class FlowColumn {
        final LinearLayout root;
        final TextView value;
        final TextView note;

        FlowColumn(Context context, String label, boolean income) {
            root = new LinearLayout(context);
            root.setOrientation(VERTICAL);
            root.setPadding(income ? 0 : Theme.dp(context, 20), 0,
                    income ? Theme.dp(context, 16) : 0, 0);
            root.addView(UiKit.text(context, label, 12, Theme.MUTED, Theme.MEDIUM), UiKit.wrap());

            value = UiKit.amount(context, Format.money(0), 20,
                    income ? Theme.POSITIVE : Theme.NEGATIVE, Theme.MEDIUM);
            value.setPadding(0, Theme.dp(context, 4), 0, 0);
            value.setMaxLines(1);
            value.setAutoSizeTextTypeUniformWithConfiguration(
                    13, 20, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
            root.addView(value, UiKit.matchWidth());

            note = UiKit.text(context, "0 รายการ", 12, Theme.MUTED, Typeface.DEFAULT);
            note.setPadding(0, Theme.dp(context, 2), 0, 0);
            root.addView(note, UiKit.wrap());
        }
    }
}
