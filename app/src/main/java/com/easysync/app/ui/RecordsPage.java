package com.easysync.app.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.easysync.app.SyncEvent;
import com.easysync.app.SyncStore;

import java.util.ArrayList;
import java.util.List;

/** Filterable list of the events read from bank notifications. */
public final class RecordsPage extends LinearLayout {
    public static final int ALL = 0;
    public static final int IN = 1;
    public static final int OUT = 2;

    private final PageHost host;
    private final TextView allChip;
    private final TextView inChip;
    private final TextView outChip;
    private final LinearLayout list;
    private final TextView clearLink;

    public RecordsPage(Context context, PageHost host) {
        super(context);
        this.host = host;
        setOrientation(VERTICAL);

        addView(pageHeader(context), UiKit.matchWidth());
        addView(UiKit.spacer(context, 20));

        LinearLayout filters = new LinearLayout(context);
        filters.setOrientation(HORIZONTAL);
        filters.setGravity(Gravity.CENTER_VERTICAL);
        allChip = UiKit.chip(context, "ทั้งหมด");
        inChip = UiKit.chip(context, "เงินเข้า");
        outChip = UiKit.chip(context, "เงินออก");
        allChip.setOnClickListener(view -> host.setRecordsFilter(ALL));
        inChip.setOnClickListener(view -> host.setRecordsFilter(IN));
        outChip.setOnClickListener(view -> host.setRecordsFilter(OUT));
        filters.addView(allChip, UiKit.wrap());
        filters.addView(UiKit.spacer(context, 8, 1));
        filters.addView(inChip, UiKit.wrap());
        filters.addView(UiKit.spacer(context, 8, 1));
        filters.addView(outChip, UiKit.wrap());
        addView(filters, UiKit.matchWidth());
        addView(UiKit.spacer(context, 8));

        list = new LinearLayout(context);
        list.setOrientation(VERTICAL);
        addView(list, UiKit.matchWidth());

        clearLink = UiKit.link(context, "ล้างรายการทั้งหมด", view -> host.clearAllData());
        clearLink.setTextColor(Theme.MUTED);
        LinearLayout.LayoutParams clearParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Theme.dp(context, Theme.TOUCH_TARGET_DP));
        clearParams.setMargins(0, Theme.dp(context, 20), 0, 0);
        addView(clearLink, clearParams);
        addView(UiKit.spacer(context, 24));
    }

    private View pageHeader(Context context) {
        LinearLayout box = new LinearLayout(context);
        box.setOrientation(VERTICAL);
        TextView title = UiKit.text(context, "รายการ", 32, Theme.INK, Typeface.DEFAULT_BOLD);
        title.setLetterSpacing(-0.01f);
        box.addView(title, UiKit.wrap());
        TextView desc = UiKit.text(context,
                "รายการจาก notification ย้อนหลังสูงสุด " + SyncStore.HISTORY_LIMIT + " รายการ",
                14, Theme.MUTED, Typeface.DEFAULT);
        desc.setPadding(0, Theme.dp(context, 8), 0, 0);
        desc.setLineSpacing(Theme.dp(context, 2), 1f);
        box.addView(desc, UiKit.matchWidth());
        return box;
    }

    public void bind(List<SyncEvent> events, int filter) {
        Context context = getContext();
        styleChip(allChip, filter == ALL);
        styleChip(inChip, filter == IN);
        styleChip(outChip, filter == OUT);

        list.removeAllViews();
        List<SyncEvent> filtered = new ArrayList<>();
        if (events != null) {
            for (SyncEvent event : events) {
                if (filter == IN && !SyncEvent.DIRECTION_IN.equals(event.direction)) {
                    continue;
                }
                if (filter == OUT && !SyncEvent.DIRECTION_OUT.equals(event.direction)) {
                    continue;
                }
                filtered.add(event);
            }
        }

        boolean hasAny = events != null && !events.isEmpty();
        clearLink.setVisibility(hasAny ? VISIBLE : GONE);
        if (filtered.isEmpty()) {
            list.addView(emptyState(context, hasAny
                            ? "ไม่มีรายการในหมวดนี้"
                            : "ยังไม่มีรายการ\nเมื่อมี notification จากแอปธนาคาร รายการจะขึ้นที่นี่"),
                    UiKit.matchWidth());
            return;
        }

        String lastDay = "";
        for (int i = 0; i < filtered.size(); i++) {
            SyncEvent event = filtered.get(i);
            String day = Format.dayLabel(event.receivedAt);
            if (!day.equals(lastDay)) {
                list.addView(dayHeader(context, day), UiKit.matchWidth());
                list.addView(UiKit.hairline(context));
                lastDay = day;
            }
            list.addView(TransactionRow.create(context, event), UiKit.matchWidth());
            boolean nextIsSameDay = i < filtered.size() - 1
                    && Format.dayLabel(filtered.get(i + 1).receivedAt).equals(day);
            if (nextIsSameDay) {
                list.addView(UiKit.hairline(context));
            }
        }
    }

    private void styleChip(TextView chip, boolean selected) {
        chip.setTextColor(selected ? android.graphics.Color.WHITE : Theme.INK_SOFT);
        chip.setBackground(Theme.round(getContext(), selected ? Theme.INK : android.graphics.Color.TRANSPARENT, 10));
    }

    private TextView dayHeader(Context context, String label) {
        TextView view = UiKit.text(context, label, 12, Theme.MUTED, Theme.MEDIUM);
        view.setLetterSpacing(0.04f);
        view.setPadding(0, Theme.dp(context, 20), 0, Theme.dp(context, 8));
        return view;
    }

    private View emptyState(Context context, String copy) {
        TextView view = UiKit.text(context, copy, 14, Theme.MUTED, Typeface.DEFAULT);
        view.setGravity(Gravity.CENTER);
        view.setLineSpacing(Theme.dp(context, 3), 1f);
        view.setPadding(Theme.dp(context, 8), Theme.dp(context, 40),
                Theme.dp(context, 8), Theme.dp(context, 40));
        return view;
    }
}
