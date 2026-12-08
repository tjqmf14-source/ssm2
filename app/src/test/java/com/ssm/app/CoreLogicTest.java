package com.ssm.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class CoreLogicTest {
    @Test public void transactionIdIsDeterministicWithinMinute() {
        String a=TransactionId.create("p","k",1200,"expense",120001,"상점");
        String b=TransactionId.create("p","k",1200,"expense",120059,"상점");
        assertEquals(a,b); assertTrue(a.startsWith("tx_"));
    }
    @Test public void transactionIdChangesOnAmount() {
        assertNotEquals(TransactionId.create("p","k",1200,"expense",120001,"상점"), TransactionId.create("p","k",1300,"expense",120001,"상점"));
    }
    @Test public void distinctNotificationKeysDoNotCollapse() {
        assertNotEquals(TransactionId.create("p","k1",1200,"expense",120001,"상점"), TransactionId.create("p","k2",1200,"expense",120020,"상점"));
    }
    @Test public void reusingGenericSourceKeyOnAnotherDateCreatesAnotherIdentity() {
        long postedAt = 1_700_000_000_000L;
        assertNotEquals(TransactionId.create("p", "key", 1200, "expense", postedAt, "상점"),
                TransactionId.create("p", "key", 1200, "expense", postedAt + 86_400_000L, "상점"));
    }
    @Test public void missingNotificationKeyFallsBackToMinuteBucket() {
        assertEquals(TransactionId.create("p","",1200,"expense",120001,"상점"), TransactionId.create("p",null,1200,"expense",120059,"상점"));
    }
    @Test public void classifiesKnownCategories() {
        assertEquals("교통",CategoryClassifier.classify("부산 지하철","승인"));
        assertEquals("의료",CategoryClassifier.classify("행복약국","결제"));
        assertEquals("생활",CategoryClassifier.classify("CU 부산대점","승인"));
        assertEquals("기타",CategoryClassifier.classify("SECURE PAY","승인"));
        assertEquals("기타",CategoryClassifier.classify("알수없음","결제"));
    }
    @Test public void retryBackoffIsBounded() {
        assertEquals(30_000L,RetryPolicy.delayMillis(0));
        assertTrue(RetryPolicy.delayMillis(20)<=6L*60L*60L*1000L);
    }
    @Test public void widgetCompactWonFormatsSmallLargeAndNegativeAmounts() {
        assertEquals("0원", SsmWidgetHelper.formatCompactWon(0L));
        assertEquals("9,500원", SsmWidgetHelper.formatCompactWon(9_500L));
        assertEquals("17.4만", SsmWidgetHelper.formatCompactWon(174_200L));
        assertEquals("20만", SsmWidgetHelper.formatCompactWon(200_000L));
        assertEquals("125만", SsmWidgetHelper.formatCompactWon(1_250_000L));
        assertEquals("1.2억", SsmWidgetHelper.formatCompactWon(120_000_000L));
        assertEquals("−3.2만", SsmWidgetHelper.formatCompactWon(-32_000L));
    }
    @Test public void tonalChartPaletteStaysWithinRestrainedSteps() {
        assertEquals(5, LedgerCharts.COLORS.length);
        assertEquals(LedgerCharts.COLORS[4], LedgerCharts.color(12));
    }
}
