package com.easysync.app.ui;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public final class Format {
    private Format() {
    }

    public static String money(long cents) {
        return String.format(Locale.US, "฿%,.2f", Math.abs(cents) / 100.0);
    }

    public static String signedMoney(long cents) {
        if (cents == 0) {
            return money(0);
        }
        return (cents > 0 ? "+" : "-") + money(cents);
    }

    public static String timeOfDay(long millis) {
        if (millis <= 0) {
            return "-";
        }
        return new SimpleDateFormat("HH:mm", Locale.US).format(new Date(millis));
    }

    public static String dateTime(long millis) {
        if (millis <= 0) {
            return "-";
        }
        return new SimpleDateFormat("d MMM HH:mm:ss", Locale.forLanguageTag("th-TH")).format(new Date(millis));
    }

    public static String dayLabel(long millis) {
        Calendar today = Calendar.getInstance();
        Calendar then = Calendar.getInstance();
        then.setTimeInMillis(millis <= 0 ? System.currentTimeMillis() : millis);
        if (sameDay(today, then)) {
            return "วันนี้";
        }
        today.add(Calendar.DAY_OF_YEAR, -1);
        if (sameDay(today, then)) {
            return "เมื่อวาน";
        }
        return new SimpleDateFormat("d MMM", Locale.forLanguageTag("th-TH")).format(new Date(millis));
    }

    private static boolean sameDay(Calendar first, Calendar second) {
        return first.get(Calendar.YEAR) == second.get(Calendar.YEAR)
                && first.get(Calendar.DAY_OF_YEAR) == second.get(Calendar.DAY_OF_YEAR);
    }
}
