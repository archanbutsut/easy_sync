package com.easysync.app.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;

/**
 * Easy Sync look: ink on paper. Green = money in, red = money out, amber = needs
 * attention. Nothing else is colored.
 */
public final class Theme {
    public static final int INK = Color.rgb(17, 19, 21);
    public static final int INK_SOFT = Color.rgb(62, 67, 72);
    public static final int MUTED = Color.rgb(118, 124, 130);
    public static final int HAIRLINE = Color.argb(28, 17, 19, 21);
    public static final int HAIRLINE_STRONG = Color.argb(56, 17, 19, 21);
    public static final int CANVAS = Color.rgb(247, 247, 245);
    public static final int SURFACE = Color.WHITE;
    public static final int TRACK = Color.rgb(230, 231, 228);
    public static final int POSITIVE = Color.rgb(14, 128, 84);
    public static final int NEGATIVE = Color.rgb(196, 52, 44);
    public static final int WARNING = Color.rgb(190, 120, 0);
    public static final int DANGER_WASH = Color.rgb(250, 235, 233);
    public static final int PRESSED_INK = Color.rgb(52, 56, 60);

    public static final Typeface MEDIUM = Typeface.create("sans-serif-medium", Typeface.NORMAL);

    /** Minimum touch target from the Android accessibility guidance. */
    public static final int TOUCH_TARGET_DP = 48;

    private Theme() {
    }

    public static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    public static GradientDrawable round(Context context, int color, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(context, radiusDp));
        return drawable;
    }

    public static GradientDrawable stroked(Context context, int fill, int stroke, int radiusDp) {
        GradientDrawable drawable = round(context, fill, radiusDp);
        drawable.setStroke(Math.max(1, dp(context, 1)), stroke);
        return drawable;
    }

    public static StateListDrawable pressable(Context context, int normal, int pressed, int radiusDp) {
        StateListDrawable drawable = new StateListDrawable();
        drawable.addState(new int[]{android.R.attr.state_pressed}, round(context, pressed, radiusDp));
        drawable.addState(new int[]{}, round(context, normal, radiusDp));
        return drawable;
    }

    public static StateListDrawable pressableStroke(Context context, int normal, int pressed, int stroke, int radiusDp) {
        StateListDrawable drawable = new StateListDrawable();
        drawable.addState(new int[]{android.R.attr.state_pressed}, stroked(context, pressed, stroke, radiusDp));
        drawable.addState(new int[]{}, stroked(context, normal, stroke, radiusDp));
        return drawable;
    }
}
