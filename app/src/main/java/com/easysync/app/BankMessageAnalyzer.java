package com.easysync.app;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pure text analysis for bank notifications: amount, direction, promotion and
 * duplicate fingerprint. Kept free of Android classes so it can be unit tested.
 */
public final class BankMessageAnalyzer {
    private static final Pattern[] AMOUNT_PATTERNS = {
            Pattern.compile("(?i)(?:฿|THB|บาท)\\s*([+-]?[0-9][0-9,]*(?:\\.[0-9]{1,2})?)"),
            Pattern.compile("(?i)([+-]?[0-9][0-9,]*(?:\\.[0-9]{1,2})?)\\s*(?:บาท|THB|฿)"),
            Pattern.compile("(?<![A-Za-z0-9])([+-][0-9][0-9,]*(?:\\.[0-9]{1,2})?)(?![A-Za-z0-9])")
    };

    private static final Pattern ACCOUNT_MASK = Pattern.compile("(?i)(?:[x*]{2,}[-\\s]?){1,}[x0-9*]{2,}");

    private static final String[] IN_KEYWORDS = {
            "เงินเข้า", "รับเงิน", "รับโอน", "โอนเข้า", "ยอดเข้า", "ฝากเงิน", "เครดิต",
            "received", "receive", "deposit", "credited", "incoming", "inward", "promptpay received"
    };

    private static final String[] OUT_KEYWORDS = {
            "เงินออก", "จ่าย", "ชำระ", "โอนออก", "ถอน", "เดบิต", "หักบัญชี", "ซื้อ", "จ่ายบิล",
            "paid", "payment", "purchase", "debit", "withdraw", "transfer out", "outgoing"
    };

    /** Words the amount usually sits next to in a real bank message. */
    private static final String[] AMOUNT_ANCHORS = {
            "เงินเข้า", "รับโอน", "รับเงิน", "เงินออก", "โอนออก", "ชำระ", "จ่าย", "ถอน",
            "paid", "received", "payment", "debit", "withdraw"
    };

    /**
     * Phrases a real bank notification almost always carries. Used only when the
     * package itself is not recognised as a bank app.
     */
    private static final String[] STRONG_BANK_SIGNALS = {
            "เลขที่บัญชี", "ยอดคงเหลือ", "ยอดเงินคงเหลือ", "พร้อมเพย์", "promptpay",
            "รายการโอน", "รายการเงินเข้า", "รายการเงินออก", "เงินเข้าบัญชี", "เงินออกจากบัญชี",
            "โอนเงิน", "บัตรเดบิต", "บัตรเครดิต", "ผู้รับเงิน", "ผู้โอน", "atm",
            "mobile banking", "internet banking", "บัญชี xxx", "จำนวนเงิน"
    };

    private static final String[] EXCLUDE_KEYWORDS = {
            "otp", "รหัส otp", "รหัสยืนยัน", "รหัสผ่าน", "verification code", "ยืนยันตัวตน",
            "เข้าสู่ระบบ", "login",
            // transactions that never moved money
            "ไม่สำเร็จ", "ไม่ผ่าน", "ถูกปฏิเสธ", "failed", "declined", "unsuccessful", "insufficient"
    };

    /** A single hit is enough to treat the notification as marketing. */
    private static final String[] HARD_PROMO_KEYWORDS = {
            "ลดทันที", "ใช้กับสินค้า", "flash sale", "เฉพาะวันนี้", "แจกฟรี", "เครดิตฟรี",
            "รับโค้ด", "shop now", "limited time", "แคชแบ็กสูงสุด", "ของรางวัล"
    };

    private static final String[] SOFT_PROMO_KEYWORDS = {
            "ส่วนลด", "คูปอง", "โปรโมชั่น", "โปรแรง", "โปรเด็ด", "ช้อป", "แต้ม", "cashback",
            "แคชแบ็ก", "ส่งฟรี", "ฟรีค่าส่ง", "สิทธิพิเศษ", "รับสิทธิ์", "ชวนเพื่อน", "แนะนำเพื่อน",
            "ดาวน์โหลด", "voucher", "coupon", "discount", "promotion", "ลุ้น", "โค้ด", "สมัคร",
            "สุดคุ้ม", "ราคาพิเศษ"
    };

    private BankMessageAnalyzer() {
    }

    public static final class Analysis {
        public final String direction;
        public final long amountCents;
        public final String amountText;
        public final String fingerprint;
        public final String normalizedText;

        Analysis(String direction, long amountCents, String amountText, String fingerprint, String normalizedText) {
            this.direction = direction;
            this.amountCents = amountCents;
            this.amountText = amountText;
            this.fingerprint = fingerprint;
            this.normalizedText = normalizedText;
        }
    }

    /**
     * Returns null when the text has no usable amount or no clear direction.
     */
    public static Analysis analyze(String combined, String packageName) {
        String copy = TextNormalizer.clean(combined);
        if (copy.isEmpty()) {
            return null;
        }
        String lower = copy.toLowerCase(Locale.ROOT);
        Amount amount = findAmount(copy);
        if (amount == null) {
            return null;
        }
        String direction = direction(lower, amount.raw);
        if (SyncEvent.DIRECTION_UNKNOWN.equals(direction)) {
            return null;
        }
        return new Analysis(
                direction,
                amount.cents,
                amount.raw,
                fingerprint(packageName, direction, amount.cents, copy),
                copy);
    }

    public static boolean isPromotional(String lower) {
        if (containsAny(lower, HARD_PROMO_KEYWORDS)) {
            return true;
        }
        int score = 0;
        for (String keyword : SOFT_PROMO_KEYWORDS) {
            if (lower.contains(keyword)) {
                score++;
            }
        }
        return score >= 3;
    }

    public static boolean containsExcluded(String lower) {
        return containsAny(lower, EXCLUDE_KEYWORDS);
    }

    public static boolean isEasySyncLoop(String lower) {
        return lower.contains("easy sync")
                && (lower.contains("event id")
                || lower.contains("device id")
                || lower.contains("mobile banking notification")
                || lower.contains("com.discord")
                || lower.contains("discord"));
    }

    public static boolean hasStrongBankEvidence(String original) {
        if (ACCOUNT_MASK.matcher(original).find()) {
            return true;
        }
        return containsAny(original.toLowerCase(Locale.ROOT), STRONG_BANK_SIGNALS);
    }

    static String fingerprint(String packageName, String direction, long amountCents, String combined) {
        String normalized = combined.toLowerCase(Locale.ROOT)
                .replaceAll("\\d{1,2}:\\d{2}(:\\d{2})?", "")
                .replaceAll("\\d[\\d,]*(?:\\.\\d{1,2})?", "#")
                .replaceAll("\\s+", " ")
                .trim();
        if (normalized.length() > 180) {
            normalized = normalized.substring(0, 180);
        }
        String safePackage = packageName == null ? "" : packageName.toLowerCase(Locale.ROOT);
        return safePackage + "|" + direction + "|" + amountCents + "|" + normalized;
    }

    static String direction(String lower, String rawAmount) {
        int inScore = score(lower, IN_KEYWORDS);
        int outScore = score(lower, OUT_KEYWORDS);
        if (rawAmount.startsWith("+")) {
            inScore += 2;
        } else if (rawAmount.startsWith("-")) {
            outScore += 2;
        }
        if (inScore > outScore) {
            return SyncEvent.DIRECTION_IN;
        }
        if (outScore > inScore) {
            return SyncEvent.DIRECTION_OUT;
        }
        return SyncEvent.DIRECTION_UNKNOWN;
    }

    private static Amount findAmount(String copy) {
        Amount best = null;
        int bestScore = Integer.MIN_VALUE;
        for (Pattern pattern : AMOUNT_PATTERNS) {
            Matcher matcher = pattern.matcher(copy);
            while (matcher.find()) {
                String raw = matcher.group(1);
                long cents = cents(raw);
                if (cents <= 0) {
                    continue;
                }
                int value = amountScore(copy, matcher.start(), matcher.end(), raw);
                if (value > bestScore) {
                    bestScore = value;
                    best = new Amount(raw, cents);
                }
            }
        }
        return best;
    }

    static long cents(String raw) {
        try {
            BigDecimal value = new BigDecimal(raw.replace(",", "").replace("+", ""));
            return value.abs().multiply(new BigDecimal("100")).setScale(0, RoundingMode.HALF_UP).longValue();
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    /**
     * Picks the figure the bank means by the transaction, not the first price in
     * the message. Discounts and point balances score below transfer amounts.
     */
    private static int amountScore(String copy, int start, int end, String raw) {
        int score = 0;
        if (raw.startsWith("+") || raw.startsWith("-")) {
            score += 3;
        }
        String window = copy.substring(Math.max(0, start - 30), Math.min(copy.length(), end + 14))
                .toLowerCase(Locale.ROOT);
        if (window.contains("จำนวนเงิน") || window.contains("amount")) {
            score += 5;
        }
        if (window.contains("ยอด")) {
            score += 2;
        }
        if (window.contains("รับ") || window.contains("โอน") || window.contains("ชำระ")
                || window.contains("ถอน") || window.contains("จ่าย")
                || window.contains("paid") || window.contains("received")) {
            score += 2;
        }
        if (window.contains("ลด") || window.contains("ส่วนลด") || window.contains("ฟรี")
                || window.contains("แต้ม") || window.contains("points")) {
            score -= 4;
        }
        // The transaction figure sits next to the transaction word; a price in the
        // ad copy usually does not.
        score += anchorBonus(copy, start, end);
        return score;
    }

    private static int anchorBonus(String copy, int start, int end) {
        String lower = copy.toLowerCase(Locale.ROOT);
        int nearest = Integer.MAX_VALUE;
        for (String anchor : AMOUNT_ANCHORS) {
            int from = 0;
            while (true) {
                int index = lower.indexOf(anchor, from);
                if (index < 0) {
                    break;
                }
                int distance;
                if (index + anchor.length() <= start) {
                    distance = start - (index + anchor.length());
                } else if (index >= end) {
                    distance = index - end;
                } else {
                    distance = 0;
                }
                nearest = Math.min(nearest, distance);
                from = index + anchor.length();
            }
        }
        if (nearest == Integer.MAX_VALUE) {
            return 0;
        }
        return Math.max(0, 12 - nearest / 3);
    }

    private static int score(String copy, String[] keywords) {
        int score = 0;
        for (String keyword : keywords) {
            if (copy.contains(keyword)) {
                score++;
            }
        }
        return score;
    }

    private static boolean containsAny(String copy, String[] keywords) {
        for (String keyword : keywords) {
            if (copy.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    private static final class Amount {
        final String raw;
        final long cents;

        Amount(String raw, long cents) {
            this.raw = raw;
            this.cents = cents;
        }
    }
}
