package com.ssm.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class NotificationParserTest {
    @Test public void parsesSamsungWalletWonPrefix() {
        Transaction t = NotificationParser.parse("k1","com.samsung.android.spay","삼성월렛","₩990 결제 완료 스타벅스","",1_700_000_000_000L);
        assertNotNull(t); assertEquals(990L,t.amount); assertTrue(t.isExpense()); assertEquals("삼성페이",t.paymentMethod); assertEquals("스타벅스",t.merchant);
    }
    @Test public void parsesCardExpenseAndMerchant() {
        Transaction t = NotificationParser.parse("k2","com.hyundaicard.appcard","현대카드","12,300원 일시불 스타벅스 승인","",1_700_000_000_000L);
        assertNotNull(t); assertEquals(12_300L,t.amount); assertEquals("카페",t.category); assertEquals("스타벅스",t.merchant);
    }
    @Test public void parsesIncome() {
        Transaction t = NotificationParser.parse("k3","com.kakaobank.channel","카카오뱅크","홍길동 입금 250,000원","",1_700_000_000_000L);
        assertNotNull(t); assertEquals(Transaction.TYPE_INCOME,t.type); assertEquals(250_000L,t.amount); assertEquals("홍길동",t.merchant);
    }
    @Test public void cancellationWaitsForOriginalExpenseLink() {
        Transaction t = NotificationParser.parse("k4","com.hyundaicard.appcard","승인취소","5,000원 결제 취소 완료","",1_700_000_000_000L);
        assertNotNull(t); assertEquals(Transaction.TYPE_REFUND,t.type); assertTrue(t.needsReview());
    }
    @Test public void ignoresCouponFalsePositive() {
        assertNull(NotificationParser.parse("k5","com.navercorp.navershopping","쿠폰","10,000원 쿠폰 사용 가능","",1_700_000_000_000L));
        assertNull(NotificationParser.parse("k5b","com.navercorp.navershopping","쿠폰","10,000원 쿠폰 결제 시 사용 가능","",1_700_000_000_000L));
    }
    @Test public void ignoresDateNumbersWhenFindingAmount() {
        Transaction t = NotificationParser.parse("k6","com.hyundaicard.appcard","현대카드","2026년 9월 24일 승인 12,300원 스타벅스","",1_700_000_000_000L);
        assertNotNull(t); assertEquals(12_300L,t.amount);
    }

    @Test public void recognizesPaycoAndPrefersChargedAmountOverDiscount() {
        Transaction t = parseApp("com.nhnent.payapp", "PAYCO 결제 완료",
                "할인 1,000원 · 실제 결제 금액: 12,000원");
        assertNotNull(t);
        assertEquals(12_000L, t.amount);
        assertEquals("페이코", t.paymentMethod);
        assertTrue(t.isExpense());
    }

    @Test public void recognizesTossCheckoutAndSpacedWonSign() {
        Transaction t = parseApp("viva.republica.toss", "토스페이 결제 완료", "스타벅스 ₩ 5,500");
        assertNotNull(t);
        assertEquals(5_500L, t.amount);
        assertEquals("토스페이", t.paymentMethod);
    }

    @Test public void keepsTossTransferSeparateFromTossPay() {
        Transaction t = parseApp("viva.republica.toss", "입금 알림", "보낸사람 입금 20,000원");
        assertNotNull(t);
        assertEquals(Transaction.TYPE_INCOME, t.type);
        assertEquals("계좌이체", t.paymentMethod);
    }

    @Test public void recognizesPaidNaverShoppingOrderAndNaverPayRefund() {
        Transaction order = parseApp("com.navercorp.navershopping", "주문 완료",
                "스토어 · 총 결제금액 36,000원");
        assertNotNull(order);
        assertTrue(order.isExpense());
        assertEquals("네이버쇼핑", order.paymentMethod);
        assertEquals("쇼핑", order.category);

        Transaction refund = parseApp("com.naverfin.payapp", "환불 완료", "환불 금액 36,000원");
        assertNotNull(refund);
        assertEquals(Transaction.TYPE_REFUND, refund.type);
        assertTrue(refund.needsReview());
        assertEquals("네이버페이", refund.paymentMethod);
    }

    @Test public void recognizesCashPaybackAndIgnoresPointPromotions() {
        Transaction t = parseApp("com.navercorp.navershopping", "페이백 지급 완료", "지급 금액 2,000원");
        assertNotNull(t);
        assertEquals("페이백", t.paymentMethod);
        assertEquals(Transaction.TYPE_REWARD, t.type);
        assertEquals(2_000L, t.amount);

        Transaction deposit = parseApp("com.navercorp.navershopping", "캐시백 지급이 완료됐어요", "2,000원");
        assertNotNull(deposit);
        assertEquals(Transaction.TYPE_REWARD, deposit.type);
        assertNull(parseApp("com.navercorp.navershopping", "캐시백 적립", "2,000원 상당 포인트가 적립됐어요"));
        assertNull(parseApp("com.navercorp.navershopping", "페이백 혜택", "지금 결제하면 2,000원 캐시백"));
        assertNull(parseApp("com.navercorp.navershopping", "페이백 안내", "지급 금액 2,000원 · 신청하세요"));
    }

    @Test public void ignoresIncompletePaymentsAndUpdatesAboutExistingOrders() {
        assertNull(parseApp("com.nhnent.payapp", "결제 실패", "5,000원 승인 거절"));
        assertNull(parseApp("viva.republica.toss", "결제 요청", "5,000원을 결제해 주세요"));
        assertNull(parseApp("com.navercorp.navershopping", "배송 완료", "지난 주문 결제금액 36,000원"));
        assertNull(parseApp("com.navercorp.navershopping", "주문 접수", "결제금액 36,000원"));
        assertNull(parseApp("com.hyundaicard.appcard", "이용대금명세서", "결제 예정금액 36,000원"));
    }

    @Test public void recognizesApprovalsFromSupportedCardApps() {
        Transaction t = parseApp("com.kbcard.cxh.appcard", "카드 승인", "편의점 5,000원");
        assertNotNull(t);
        assertEquals(5_000L, t.amount);
        assertTrue(t.isExpense());
    }

    @Test public void ignoresGenericMessageFromUnknownApp() {
        assertNull(parseApp("com.kakao.talk", "친구", "오늘 카페에서 5,000원 사용"));
    }

    @Test public void separatesSelfTransferFromConsumption() {
        Transaction transfer = parseApp("viva.republica.toss", "내 계좌 이체", "출금 100,000원");
        assertNotNull(transfer);
        assertEquals(Transaction.TYPE_TRANSFER, transfer.type);
        assertTrue(transfer.needsReview());
    }

    @Test public void stripsDiscountAndCardMetadataFromMerchant() {
        Transaction payment = parseApp("com.nhnent.payapp", "PAYCO 결제 완료",
                "스타벅스 · 할인 1,000원 · 실제 결제금액 12,000원 · 잔액 24,000원");
        assertNotNull(payment);
        assertEquals("스타벅스", payment.merchant);
    }

    @Test public void reusedNotificationKeyKeepsSeparateDatedAndConsecutivePayments() {
        long time = 1_700_000_000_000L;
        Transaction first = NotificationParser.parse("scheduled-key", "com.samsung.android.spay", "삼성월렛",
                "스타벅스 5,500원 승인", "", time);
        Transaction replay = NotificationParser.parse("scheduled-key", "com.samsung.android.spay", "삼성월렛",
                "스타벅스 5,500원 승인", "", time);
        Transaction next = NotificationParser.parse("scheduled-key", "com.samsung.android.spay", "삼성월렛",
                "스타벅스 5,500원 승인", "", time + 24 * 60 * 60 * 1000L);
        Transaction consecutive = NotificationParser.parse("scheduled-key", "com.samsung.android.spay", "삼성월렛",
                "스타벅스 5,500원 승인", "", time + 1000);
        assertEquals(first.transactionId, replay.transactionId);
        assertNotEquals(first.transactionId, next.transactionId);
        assertNotEquals(first.transactionId, consecutive.transactionId);
    }

    @Test public void maskedApprovalNumbersStillDistinguishSeparateDeliveries() {
        Transaction first = parseApp("com.hyundaicard.appcard", "카드 승인", "마트 5,000원 · 승인번호 12345678");
        Transaction second = parseApp("com.hyundaicard.appcard", "카드 승인", "마트 5,000원 · 승인번호 19283746");
        assertNotNull(first);
        assertNotNull(second);
        assertFalse(first.rawText.contains("12345678"));
        assertFalse(second.rawText.contains("19283746"));
        assertNotEquals(first.transactionId, second.transactionId);
    }

    @Test public void parsesNewlyAddedKoreanBankAndCardPackages() {
        Transaction samsung = parseApp("kr.co.samsungcard.mpocket", "삼성카드 승인", "스타벅스 6,500원 일시불 승인");
        assertNotNull(samsung);
        assertEquals(6_500L, samsung.amount);
        assertTrue(samsung.isExpense());

        Transaction hanaPush = parseApp("com.kebhana.hanapush", "하나원큐 알림", "김철수 입금 50,000원");
        assertNotNull(hanaPush);
        assertEquals(Transaction.TYPE_INCOME, hanaPush.type);
        assertEquals(50_000L, hanaPush.amount);

        Transaction lpay = parseApp("com.lottemembers.android", "엘페이 결제", "세븐일레븐 3,200원 결제 완료");
        assertNotNull(lpay);
        assertEquals(3_200L, lpay.amount);
        assertTrue(lpay.isExpense());

        assertTrue(NotificationParser.isSupportedSource("com.hanaskcard.rocomo.potal"));
        assertTrue(NotificationParser.isSupportedSource("com.wooribank.smart.npib"));
        assertTrue(NotificationParser.isSupportedSource("com.ibk.android.ionebank"));
    }

    private static Transaction parseApp(String packageName, String title, String text) {
        return NotificationParser.parse("test", packageName, title, text, "", 1_700_000_000_000L);
    }
}
