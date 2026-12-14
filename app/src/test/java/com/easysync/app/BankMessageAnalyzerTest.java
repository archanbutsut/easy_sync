package com.easysync.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class BankMessageAnalyzerTest {

    @Test
    public void readsMoneyIn() {
        BankMessageAnalyzer.Analysis analysis =
                BankMessageAnalyzer.analyze("เงินเข้า รับโอน 1,234.56 บาท", "com.scb.phone");
        assertNotNull(analysis);
        assertEquals(SyncEvent.DIRECTION_IN, analysis.direction);
        assertEquals(123456L, analysis.amountCents);
    }

    @Test
    public void readsMoneyOut() {
        BankMessageAnalyzer.Analysis analysis =
                BankMessageAnalyzer.analyze("เงินออก ชำระค่าสินค้า 250.00 บาท", "com.kasikorn.retail.mbanking");
        assertNotNull(analysis);
        assertEquals(SyncEvent.DIRECTION_OUT, analysis.direction);
        assertEquals(25000L, analysis.amountCents);
    }

    @Test
    public void readsAmountWithCurrencyPrefix() {
        BankMessageAnalyzer.Analysis analysis =
                BankMessageAnalyzer.analyze("฿99.50 เงินเข้า", "com.scb.phone");
        assertNotNull(analysis);
        assertEquals(9950L, analysis.amountCents);
    }

    @Test
    public void signedAmountBreaksTheTie() {
        BankMessageAnalyzer.Analysis analysis =
                BankMessageAnalyzer.analyze("+500.00 บาท", "com.kbank");
        assertNotNull(analysis);
        assertEquals(SyncEvent.DIRECTION_IN, analysis.direction);
    }

    @Test
    public void prefersTransactionAmountOverDiscount() {
        BankMessageAnalyzer.Analysis analysis = BankMessageAnalyzer.analyze(
                "ส่วนลด 50 บาท จำนวนเงิน 1,000 บาท เงินออก", "com.scb.phone");
        assertNotNull(analysis);
        assertEquals(100000L, analysis.amountCents);
        assertEquals(SyncEvent.DIRECTION_OUT, analysis.direction);
    }

    @Test
    public void rejectsMarketingText() {
        String lower = "เงินเข้า ลดทันที 500 บาท".toLowerCase();
        assertTrue(BankMessageAnalyzer.isPromotional(lower));
    }

    @Test
    public void rejectsFailedTransaction() {
        String lower = "โอนเงิน 100 บาท ไม่สำเร็จ".toLowerCase();
        assertTrue(BankMessageAnalyzer.containsExcluded(lower));
    }

    @Test
    public void ignoresTextWithoutAmount() {
        assertNull(BankMessageAnalyzer.analyze("เงินเข้า บัญชีของคุณ", "com.scb.phone"));
    }

    @Test
    public void ignoresAmbiguousDirection() {
        assertNull(BankMessageAnalyzer.analyze("100.00 บาท", "com.scb.phone"));
    }

    @Test
    public void fingerprintIgnoresNumbersAndTime() {
        SyncEvent first = new SyncEvent("a");
        first.fingerprint = BankMessageAnalyzer.fingerprint(
                "com.scb.phone", SyncEvent.DIRECTION_IN, 100000,
                "เงินเข้า รับโอน 1,000 บาท 10:45");
        SyncEvent second = new SyncEvent("b");
        second.fingerprint = BankMessageAnalyzer.fingerprint(
                "com.scb.phone", SyncEvent.DIRECTION_IN, 100000,
                "เงินเข้า รับโอน 1,000 บาท 11:02");
        assertEquals(first.fingerprint, second.fingerprint);
    }

    @Test
    public void detectsEasySyncLoop() {
        assertTrue(BankMessageAnalyzer.isEasySyncLoop(
                "easy sync event id abc device id xyz mobile banking notification"));
        assertFalse(BankMessageAnalyzer.isEasySyncLoop("easy sync ยอดเงินเข้า 20 บาท"));
    }
}
