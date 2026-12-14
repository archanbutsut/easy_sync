package com.easysync.app;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Text helpers shared by the notification parser and the analyzer.
 */
public final class TextNormalizer {
    private TextNormalizer() {
    }

    public static String clean(String value) {
        if (value == null) {
            return "";
        }
        return value.replace('\n', ' ').replace('\r', ' ').trim().replaceAll("\\s+", " ");
    }

    /**
     * Adds each part once. A part already contained in a kept part is skipped,
     * and a longer part replaces the shorter one it contains.
     */
    public static String mergeSegments(String... values) {
        List<String> kept = new ArrayList<>();
        for (String raw : values) {
            String value = collapse(raw);
            if (value.isEmpty()) {
                continue;
            }
            String lowered = value.toLowerCase(Locale.ROOT);
            boolean covered = false;
            List<String> next = new ArrayList<>();
            for (String existing : kept) {
                String existingLower = existing.toLowerCase(Locale.ROOT);
                if (existingLower.equals(lowered) || existingLower.contains(lowered)) {
                    // The new part is already inside a kept part.
                    covered = true;
                    break;
                }
                if (lowered.contains(existingLower)) {
                    // The new part is longer: drop the shorter kept part.
                    continue;
                }
                next.add(existing);
            }
            if (covered) {
                continue;
            }
            kept = next;
            kept.add(value);
        }
        StringBuilder builder = new StringBuilder();
        for (String value : kept) {
            if (builder.length() > 0) {
                builder.append(' ');
            }
            builder.append(value);
        }
        return builder.toString();
    }

    /**
     * Drops an adjacent repeated tail, e.g. "โอนสำเร็จ! โอนสำเร็จ!" or a message
     * that the bank app duplicated inside BIG_TEXT.
     */
    public static String collapse(String value) {
        String result = clean(value);
        for (int guard = 0; guard < 4; guard++) {
            int length = result.length();
            boolean changed = false;
            for (int size = length / 2; size >= 10; size--) {
                String tail = result.substring(length - size);
                if (result.startsWith(tail)) {
                    result = result.substring(0, length - size).trim();
                    changed = true;
                    break;
                }
            }
            if (!changed || result.isEmpty()) {
                break;
            }
        }
        return result;
    }
}
