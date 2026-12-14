package com.easysync.app;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class TextNormalizerTest {

    @Test
    public void collapsesWhitespace() {
        assertEquals("เงินเข้า 100 บาท", TextNormalizer.clean("  เงินเข้า\n100   บาท  "));
    }

    @Test
    public void mergesRepeatedSegmentsOnce() {
        String merged = TextNormalizer.mergeSegments(
                "เงินเข้า", "รับโอน 100 บาท", "เงินเข้า รับโอน 100 บาท");
        assertEquals("เงินเข้า รับโอน 100 บาท", merged);
    }

    @Test
    public void dropsDuplicatedTail() {
        assertEquals("โอนสำเร็จ!", TextNormalizer.collapse("โอนสำเร็จ! โอนสำเร็จ!"));
    }

    @Test
    public void keepsShortText() {
        assertEquals("เงินออก", TextNormalizer.collapse("เงินออก"));
    }
}
