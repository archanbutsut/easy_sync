package com.easysync.app;

import android.app.Notification;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.service.notification.StatusBarNotification;
import android.text.TextUtils;

import java.util.Locale;

/**
 * Reads a bank notification and turns it into a transaction event.
 *
 * Text rules live in {@link BankMessageAnalyzer}, so parsing stays the same
 * while the rules can be tested without Android.
 */
public final class BankNotificationParser {
    /**
     * Package prefixes of apps that do produce transaction notifications.
     */
    private static final String[] BANK_PACKAGE_HINTS = {
            "com.kasikorn.retail.mbanking", "com.kasikornbank", "com.kasikorn",
            "com.scb.phone", "com.scb",
            "com.bbl.mobilebanking", "com.bbl",
            "com.ktb3.community", "com.krungthai", "com.ktb",
            "com.ttbbank", "com.ttb",
            "com.krungsri", "com.bay",
            "com.uob.mightymobile", "com.uob",
            "com.cimbthai", "com.cimb",
            "com.gsb", "com.baac", "com.ayudhya", "com.thanachart",
            "com.truemoney", "com.truewallet", "com.ascendmoney", "th.co.truemoney",
            "com.kkpfg", "com.lhbank", "com.landandhouses", "com.ibanking.kbank", "com.kbank"
    };

    /**
     * Shops, social apps and chat apps that never move money through a bank
     * notification, even when their ad copy mentions เงินเข้า or a price.
     */
    private static final String[] BLOCKED_PACKAGE_HINTS = {
            "com.shopee", "com.lazada", "com.temu", "com.shein", "com.aliexpress",
            "com.ss.android.ugc.trill", "com.zhiliaoapp.musically",
            "com.facebook", "com.instagram.android", "com.twitter.android", "com.x.android",
            "com.discord", "com.discordapp", "com.slack", "com.microsoft.teams",
            "org.telegram.messenger", "com.whatsapp", "jp.naver.line.android",
            "com.google.android.gm", "com.android.chrome", "com.android.mms",
            "com.grab", "com.lineman", "com.netflix", "com.google.android.youtube",
            "com.spotify.music", "com.agoda", "com.booking", "com.trueid"
    };

    private BankNotificationParser() {
    }

    public static SyncEvent parse(Context context, StatusBarNotification statusBarNotification) {
        Notification notification = statusBarNotification.getNotification();
        if (notification == null || notification.extras == null) {
            return null;
        }

        Bundle extras = notification.extras;
        String title = TextNormalizer.clean(charSequence(extras.getCharSequence(Notification.EXTRA_TITLE)));
        String text = TextNormalizer.clean(charSequence(extras.getCharSequence(Notification.EXTRA_TEXT)));
        String bigText = TextNormalizer.clean(charSequence(extras.getCharSequence(Notification.EXTRA_BIG_TEXT)));
        String subText = TextNormalizer.clean(charSequence(extras.getCharSequence(Notification.EXTRA_SUB_TEXT)));
        String lines = TextNormalizer.clean(lines(extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)));

        // Notifications repeat the same sentence in several extras. Merge them once
        // so fingerprints, amounts and forwarded messages stop showing duplicates.
        String combined = TextNormalizer.mergeSegments(title, text, bigText, subText, lines);
        if (combined.isEmpty()) {
            return null;
        }

        String packageName = statusBarNotification.getPackageName();
        String lower = combined.toLowerCase(Locale.ROOT);
        if (context.getPackageName().equals(packageName)
                || isBlockedPackage(packageName)
                || BankMessageAnalyzer.isEasySyncLoop(lower)
                || BankMessageAnalyzer.containsExcluded(lower)
                || BankMessageAnalyzer.isPromotional(lower)) {
            return null;
        }

        boolean knownBank = isBankPackage(packageName);
        if (!knownBank && !BankMessageAnalyzer.hasStrongBankEvidence(combined)) {
            return null;
        }

        BankMessageAnalyzer.Analysis analysis = BankMessageAnalyzer.analyze(combined, packageName);
        if (analysis == null) {
            return null;
        }

        String message = TextNormalizer.collapse(bigText.length() >= text.length() ? bigText : text);
        if (message.isEmpty()) {
            message = combined;
        }

        String appName = appName(context, packageName);
        String id = packageName + ":" + Integer.toHexString(analysis.fingerprint.hashCode())
                + ":" + statusBarNotification.getPostTime();
        SyncEvent event = new SyncEvent(id);
        event.fingerprint = analysis.fingerprint;
        event.packageName = packageName;
        event.appName = appName;
        event.title = title;
        event.text = message;
        event.rawText = combined;
        event.direction = analysis.direction;
        event.amountCents = analysis.amountCents;
        event.amountText = analysis.amountText;
        event.currency = "THB";
        event.occurredAt = statusBarNotification.getPostTime();
        event.receivedAt = System.currentTimeMillis();
        event.source = "notification";
        return event;
    }

    private static boolean isBlockedPackage(String packageName) {
        String value = packageName.toLowerCase(Locale.ROOT);
        for (String blocked : BLOCKED_PACKAGE_HINTS) {
            if (value.equals(blocked) || value.startsWith(blocked + ".")) {
                return true;
            }
        }
        return false;
    }

    private static boolean isBankPackage(String packageName) {
        String value = packageName.toLowerCase(Locale.ROOT);
        for (String hint : BANK_PACKAGE_HINTS) {
            if (value.equals(hint) || value.startsWith(hint)) {
                return true;
            }
        }
        return value.contains("bank")
                || value.contains("mbanking")
                || value.contains("mobilebanking")
                || value.contains("wallet");
    }

    private static String appName(Context context, String packageName) {
        try {
            PackageManager packageManager = context.getPackageManager();
            ApplicationInfo applicationInfo = packageManager.getApplicationInfo(packageName, 0);
            return packageManager.getApplicationLabel(applicationInfo).toString();
        } catch (Exception ignored) {
            return packageName;
        }
    }

    private static String lines(CharSequence[] values) {
        if (values == null || values.length == 0) {
            return "";
        }
        return TextUtils.join(" ", values);
    }

    private static String charSequence(CharSequence value) {
        return value == null ? "" : value.toString();
    }
}
