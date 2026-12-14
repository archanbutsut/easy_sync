package com.easysync.app.ui;

import android.content.Context;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Small widget factory shared by all pages. Replaces the duplicated view code
 * that used to live in MainActivity.
 */
public final class UiKit {
    private UiKit() {
    }

    public static TextView text(Context context, String copy, int sp, int color, Typeface typeface) {
        TextView view = new TextView(context);
        view.setText(copy);
        view.setTextSize(sp);
        view.setTextColor(color);
        view.setTypeface(typeface);
        // Thai stacks vowels and tone marks above/below the line; trimming font padding clips them.
        view.setIncludeFontPadding(true);
        return view;
    }

    /** Numbers use tabular figures so amounts and times line up down a list. */
    public static TextView amount(Context context, String copy, int sp, int color, Typeface typeface) {
        TextView view = text(context, copy, sp, color, typeface);
        view.setFontFeatureSettings("tnum");
        return view;
    }

    public static TextView button(Context context, String label, boolean filled, View.OnClickListener listener) {
        TextView view = text(context, label, 15, filled ? android.graphics.Color.WHITE : Theme.INK, Theme.MEDIUM);
        view.setGravity(Gravity.CENTER);
        view.setClickable(true);
        view.setFocusable(true);
        view.setMinHeight(Theme.dp(context, Theme.TOUCH_TARGET_DP));
        view.setBackground(filled
                ? Theme.pressable(context, Theme.INK, Theme.PRESSED_INK, 14)
                : Theme.pressableStroke(context, Theme.SURFACE, Theme.TRACK, Theme.HAIRLINE_STRONG, 14));
        view.setOnClickListener(listener);
        pressScale(view);
        return view;
    }

    public static TextView dangerButton(Context context, String label, View.OnClickListener listener) {
        TextView view = text(context, label, 15, Theme.NEGATIVE, Theme.MEDIUM);
        view.setGravity(Gravity.CENTER);
        view.setClickable(true);
        view.setFocusable(true);
        view.setMinHeight(Theme.dp(context, Theme.TOUCH_TARGET_DP));
        view.setBackground(Theme.pressableStroke(
                context, Theme.SURFACE, Theme.DANGER_WASH, android.graphics.Color.argb(90, 196, 52, 44), 14));
        view.setOnClickListener(listener);
        pressScale(view);
        return view;
    }

    /** Filter chip. Always at least 48dp tall so it is easy to tap. */
    public static TextView chip(Context context, String label) {
        TextView view = text(context, label, 13, Theme.INK_SOFT, Theme.MEDIUM);
        view.setGravity(Gravity.CENTER);
        view.setClickable(true);
        view.setFocusable(true);
        view.setMinHeight(Theme.dp(context, Theme.TOUCH_TARGET_DP));
        view.setPadding(Theme.dp(context, 16), 0, Theme.dp(context, 16), 0);
        return view;
    }

    /** Text link with a full 48dp touch target. */
    public static TextView link(Context context, String label, View.OnClickListener listener) {
        TextView view = text(context, label, 13, Theme.INK_SOFT, Theme.MEDIUM);
        view.setGravity(Gravity.CENTER);
        view.setClickable(true);
        view.setFocusable(true);
        view.setMinHeight(Theme.dp(context, Theme.TOUCH_TARGET_DP));
        view.setPadding(Theme.dp(context, 12), 0, Theme.dp(context, 12), 0);
        view.setOnClickListener(listener);
        return view;
    }

    public static TextView underlined(Context context, String label, View.OnClickListener listener) {
        TextView view = text(context, label, 13, Theme.MUTED, Theme.MEDIUM);
        view.setPaintFlags(view.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
        view.setGravity(Gravity.CENTER);
        view.setClickable(true);
        view.setFocusable(true);
        view.setMinHeight(Theme.dp(context, Theme.TOUCH_TARGET_DP));
        view.setPadding(Theme.dp(context, 8), 0, Theme.dp(context, 8), 0);
        view.setOnClickListener(listener);
        return view;
    }

    public static View hairline(Context context) {
        View line = new View(context);
        line.setBackgroundColor(Theme.HAIRLINE);
        line.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Theme.dp(context, 1))));
        return line;
    }

    public static View verticalDivider(Context context, int height) {
        View divider = new View(context);
        divider.setBackgroundColor(Theme.HAIRLINE);
        divider.setLayoutParams(new LinearLayout.LayoutParams(Math.max(1, Theme.dp(context, 1)), height));
        return divider;
    }

    public static View spacer(Context context, int heightDp) {
        return spacer(context, 1, heightDp);
    }

    public static View spacer(Context context, int widthDp, int heightDp) {
        View view = new View(context);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                Theme.dp(context, widthDp), Theme.dp(context, heightDp));
        view.setLayoutParams(params);
        return view;
    }

    public static LinearLayout.LayoutParams wrap() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    public static LinearLayout.LayoutParams matchWidth() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private static void pressScale(View view) {
        view.setOnTouchListener((v, event) -> {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                v.animate().scaleX(0.98f).scaleY(0.98f).setDuration(90).start();
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                v.animate().scaleX(1f).scaleY(1f).setDuration(140).start();
            }
            return false;
        });
    }
}
