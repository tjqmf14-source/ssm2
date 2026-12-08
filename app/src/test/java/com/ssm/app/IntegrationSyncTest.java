package com.ssm.app;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class IntegrationSyncTest {
    @Test public void calendarMarkerRequiresCompleteAppOwnedTransactionLine() {
        String legacyDescription = "씀 가계부 2.0\ntransaction_id=abc\n카테고리=교통";
        assertTrue(CalendarSync.hasTransactionMarker("abc", legacyDescription));
        assertFalse(CalendarSync.hasTransactionMarker("ab", legacyDescription));
        assertFalse(CalendarSync.hasTransactionMarker("abc", "내 일정\ntransaction_id=abc"));
        assertFalse(CalendarSync.hasTransactionMarker("abc", "다른 일정\n" + legacyDescription));
    }

    @Test public void calendarDescriptionExcludesRawNotificationFields() {
        Transaction transaction = new Transaction(0L, "abc", "raw-key", "private.package", "가맹점",
                5000, Transaction.TYPE_EXPENSE, "교통\n광고", "카드", 10L, "비밀 알림 내용", false);
        assertEquals("씀 가계부 2.0\ntransaction_id=abc\n카테고리=교통 광고\n결제수단=카드",
                CalendarSync.transactionDescription(transaction));
    }

    @Test public void notionHttpFailuresClassifyOnlyRecoverableStatusCodesAsTemporary() {
        assertTrue(NotionSync.isTemporaryHttpFailure(408));
        assertTrue(NotionSync.isTemporaryHttpFailure(409));
        assertTrue(NotionSync.isTemporaryHttpFailure(429));
        assertTrue(NotionSync.isTemporaryHttpFailure(503));
        assertFalse(NotionSync.isTemporaryHttpFailure(400));
        assertFalse(NotionSync.isTemporaryHttpFailure(401));
        assertFalse(NotionSync.isTemporaryHttpFailure(403));
        assertFalse(NotionSync.isTemporaryHttpFailure(404));
    }

    @Test public void notionDataSourceIdAcceptsCanonicalAndUnhyphenatedUuid() {
        assertEquals("fa20f07d-359d-47b6-9c6d-f8a958581e33",
                NotionSync.normalizeId(" FA20F07D359D47B69C6DF8A958581E33 "));
    }

    @Test(expected = IllegalArgumentException.class)
    public void notionDataSourceCannotInjectAnotherApiPath() {
        NotionSync.normalizeId("fa20f07d-359d-47b6-9c6d-f8a958581e33/../users");
    }
}
