package com.easysync.app.ui;

import android.content.Context;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.easysync.app.SyncEvent;

/** Flat row: who and what on the left, signed amount and time on the right. */
public final class TransactionRow {
    private TransactionRow() {
    }

    public static View create(Context context, SyncEvent event) {
        boolean income = SyncEvent.DIRECTION_IN.equals(event.direction);
        boolean outcome = SyncEvent.DIRECTION_OUT.equals(event.direction);
        int color = income ? Theme.POSITIVE : outcome ? Theme.NEGATIVE : Theme.INK_SOFT;

        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, Theme.dp(context, 16), 0, Theme.dp(context, 16));

        LinearLayout copy = new LinearLayout(context);
        copy.setOrientation(LinearLayout.VERTICAL);

        TextView app = UiKit.text(context, label(event), 16, Theme.INK, Theme.MEDIUM);
        app.setSingleLine(true);
        app.setEllipsize(TextUtils.TruncateAt.END);
        copy.addView(app, UiKit.matchWidth());

        String message = event.text.isEmpty() ? event.rawText : event.text;
        TextView detail = UiKit.text(context, message, 13, Theme.MUTED, android.graphics.Typeface.DEFAULT);
        detail.setSingleLine(true);
        detail.setEllipsize(TextUtils.TruncateAt.END);
        detail.setPadding(0, Theme.dp(context, 3), 0, 0);
        copy.addView(detail, UiKit.matchWidth());

        row.addView(copy, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout right = new LinearLayout(context);
        right.setOrientation(LinearLayout.VERTICAL);
        right.setGravity(Gravity.END);

        right.addView(UiKit.amount(context,
                (income ? "+" : outcome ? "-" : "") + Format.money(event.amountCents),
                16, color, Theme.MEDIUM), UiKit.wrap());
        TextView time = UiKit.amount(context, Format.timeOfDay(event.receivedAt), 12, Theme.MUTED,
                android.graphics.Typeface.DEFAULT);
        time.setPadding(0, Theme.dp(context, 3), 0, 0);
        right.addView(time, UiKit.wrap());

        LinearLayout.LayoutParams rightParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rightParams.setMargins(Theme.dp(context, 16), 0, 0, 0);
        row.addView(right, rightParams);
        return row;
    }

    public static String label(SyncEvent event) {
        if (event.appName != null && !event.appName.isEmpty()) {
            return event.appName;
        }
        return event.packageName;
    }
}
