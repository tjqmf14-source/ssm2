package com.ssm.app;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class NotificationParser {
    public static final int VERSION = 2;
    private static final String DIGITS = "(\\d{1,3}(?:,\\d{3})+|\\d+)(?![\\d,]|\\.\\d)";
    private static final String WON = "(?:(?:₩|￦|KRW)\\s*" + DIGITS
            + "|(?<![\\d,.])" + DIGITS + "\\s*(?:원|KRW))";
    private static final Pattern AMOUNT = Pattern.compile(WON, Pattern.CASE_INSENSITIVE);
    private static final Pattern PAYMENT_AMOUNT = labeledAmount(
            "(?:총|실제|최종)?\\s*(?:결제|승인|출금|구매)\\s*금액");
    private static final Pattern CREDIT_AMOUNT = labeledAmount(
            "(?:환불|취소|입금|지급|페이백|캐시백)\\s*금액");
    private static final Pattern MERCHANT_AMOUNT_DETAILS = labeledAmount(
            "(?:(?:총|실제|최종|원)\\s*)?(?:결제|승인|출금|구매|환불|취소|입금|지급|페이백|캐시백|할인|누적)\\s*금액"
                    + "|(?:할인|잔액|한도|누적\\s*이용액|쿠폰|포인트)");
    private static final Pattern OTHER_AMOUNT = Pattern.compile(
            "(?:할인(?:\\s*금액)?|잔액|누적(?:\\s*(?:금액|이용액))?|한도|포인트|쿠폰)\\s*[:：=]?\\s*$");
    private static final String[] EXPENSE = {"승인", "결제", "이용", "사용", "출금", "구매", "체크카드", "신용카드", "결제 완료"};
    private static final String[] INCOME = {"입금", "급여", "송금 받", "송금받", "이체 받", "이체받"};
    private static final String[] CANCEL = {"승인취소", "결제취소", "취소완료", "승인 취소", "결제 취소",
            "부분 취소", "부분취소", "취소 승인", "취소 완료", "환불 완료", "환불완료", "환불 금액", "환불금액", "매출취소"};
    private static final String[] NON_TRANSACTION = {"쿠폰", "포인트 적립 예정", "혜택", "이벤트", "광고"};
    private static final String[] STRONG_TRANSACTION = {"승인", "출금", "입금", "구매", "급여"};
    private static final String[] HARD_IGNORE = {"쿠폰 사용 가능", "쿠폰 사용가능", "결제 시 할인", "결제시 할인", "혜택 안내", "이벤트 안내"};
    private static final Pattern TRANSACTION_STATUS = Pattern.compile(
            "(?:결제|승인)\\s*(?:예정|요청|대기|실패|거절|필요|오류|불가)"
            + "|미\\s*(?:결제|승인)|(?:환불|취소|지급|입금)\\s*(?:예정|요청|접수|대기|실패|처리\\s*중)"
            + "|(?:주문\\s*(?:접수|확인|상태)|배송\\s*(?:시작|출발|중|완료)|구매\\s*확정|상품\\s*준비\\s*중)"
            + "|이용\\s*대금\\s*명세서|결제일\\s*안내");
    private static final String[] CASH_REWARD = {"페이백", "캐시백", "payback", "cashback"};
    private static final Pattern PAID_REWARD = Pattern.compile(
            "(?:지급|입금)\\s*이?\\s*(?:정상적으로\\s*)?(?:완료|됐|되었)");
    private static final Pattern TRANSFER = Pattern.compile("내\\s*계좌|본인\\s*계좌|자기\\s*계좌"
            + "|(?:카드|이용)\\s*대금|(?:머니|잔액|선불|자동)\\s*충전|충전\\s*완료|이체|송금");
    private static final Pattern SENSITIVE_IDENTIFIER = Pattern.compile(
            "(?<![\\d,])(?:\\d{8,}|\\d{2,}(?:[-· ]\\d{2,}){2,})(?!\\d|\\s*(?:원|KRW))");
    private static final Map<String, String> SOURCES = sources();

    private NotificationParser() {}

    public static Transaction parse(String sourceKey, String packageName, String title,
                                    String text, String bigText, long postTime) {
        if (!isSupportedSource(packageName)) return null;
        String normalized = join(title, text, bigText).replace('\u00a0', ' ').replace('\u202f', ' ')
                .replaceAll("\\s+", " ").trim();
        if (normalized.isBlank() || TRANSACTION_STATUS.matcher(normalized).find()) return null;

        boolean reward = containsAny(normalized, CASH_REWARD);
        boolean paidReward = reward && PAID_REWARD.matcher(normalized).find()
                && !containsAny(normalized, "포인트", "쿠폰", "상당", "예정", "혜택", "이벤트", "광고");
        boolean cancelled = containsAny(normalized, CANCEL);
        boolean income = paidReward || containsAny(normalized, INCOME);
        boolean expense = containsAny(normalized, EXPENSE);
        boolean transfer = TRANSFER.matcher(normalized).find()
                && (!containsAny(normalized, "이체 받", "이체받", "송금 받", "송금받")
                    || containsAny(normalized, "내 계좌", "본인 계좌", "자기 계좌"));
        if (!income && !expense && !cancelled && !transfer) return null;
        if (reward && !paidReward && !cancelled
                && !containsAny(normalized, "결제 완료", "결제완료", "결제 성공", "승인 완료", "승인완료")) return null;
        if (containsAny(normalized, HARD_IGNORE) && !containsAny(normalized, STRONG_TRANSACTION)) return null;
        if (containsAny(normalized, NON_TRANSACTION) && !containsAny(normalized, STRONG_TRANSACTION)) return null;

        boolean credit = cancelled || income;
        Amount amount = findAmount((credit ? CREDIT_AMOUNT : PAYMENT_AMOUNT).matcher(normalized), normalized);
        if (amount == null) amount = findAmount(AMOUNT.matcher(normalized), normalized);
        if (amount == null) return null;

        String type = cancelled ? Transaction.TYPE_REFUND : paidReward ? Transaction.TYPE_REWARD
                : transfer ? Transaction.TYPE_TRANSFER : income ? Transaction.TYPE_INCOME : Transaction.TYPE_EXPENSE;
        String merchant = extractMerchant(title, text, bigText, amount.token);
        String category = CategoryClassifier.classify(merchant, normalized);
        if ("com.navercorp.navershopping".equals(packageName) && "기타".equals(category)) {
            category = "쇼핑";
        }
        String paymentMethod = paidReward ? "페이백" : transfer ? "계좌이체"
                : CategoryClassifier.paymentMethod(packageName, normalized);
        String stableSourceKey = safe(sourceKey);
        String snapshot = minimizeRawText(normalized);
        String eventId = TransactionId.notificationEvent(packageName, stableSourceKey, postTime, normalized);
        String transactionId = TransactionId.fromNotificationEvent(eventId);
        String reviewReason = cancelled ? "원거래 확인"
                : transfer ? "이체·충전 또는 카드대금 확인"
                : "거래".equals(merchant) && Transaction.TYPE_EXPENSE.equals(type) ? "가맹점 확인" : "";

        return new Transaction(0L, transactionId, stableSourceKey, packageName, merchant,
                amount.value, type, category, paymentMethod, postTime, snapshot, false,
                reviewReason.isEmpty() ? Transaction.STATUS_CONFIRMED : Transaction.STATUS_REVIEW,
                false, 0, null, reviewReason, 1, eventId);
    }

    public static boolean isSupportedSource(String packageName) { return SOURCES.containsKey(packageName); }

    public static Map<String, String> supportedSources() { return SOURCES; }

    private static Map<String, String> sources() {
        Map<String, String> sources = new LinkedHashMap<>();
        sources.put("com.samsung.android.spay", "삼성월렛");
        sources.put("viva.republica.toss", "토스");
        sources.put("com.nhnent.payapp", "페이코");
        sources.put("com.naverfin.payapp", "네이버페이");
        sources.put("com.navercorp.navershopping", "네이버플러스 스토어");
        sources.put("com.kakaopay.app", "카카오페이");
        sources.put("com.kakaobank.channel", "카카오뱅크");
        sources.put("com.kbankwith.smartbank", "케이뱅크");
        sources.put("com.hyundaicard.appcard", "현대카드");
        sources.put("net.ib.android.smcard", "페이북 · BC카드");
        sources.put("com.nonghyup.nhallonebank", "NH올원뱅크");
        sources.put("nh.smart.banking", "NH스마트뱅킹");
        sources.put("kr.co.busanbank.mbp", "BNK부산은행");
        sources.put("kr.co.busanbank.dongbaek", "동백전");
        sources.put("com.mysmilepay.app", "스마일페이");
        sources.put("com.komsco.kpay", "지역상품권 chak");
        sources.put("com.kt.onnurigiftcard", "온누리상품권");
        sources.put("com.paytalab.mkseo.passorder", "패스오더");
        sources.put("com.shcard.smartpay", "신한 SOL페이");
        sources.put("com.kbcard.cxh.appcard", "KB Pay");
        sources.put("com.kbstar.kbbank", "KB스타뱅킹");
        sources.put("com.hanaskcard.paycla", "하나Pay");
        sources.put("com.wooricard.smartapp", "우리WON카드");
        sources.put("com.lcacApp", "디지로카");
        sources.put("nh.smart.nhallonepay", "NH Pay");
        sources.put("com.shinhan.sbanking", "신한 슈퍼SOL");
        sources.put("kr.co.samsungcard.mpocket", "삼성카드");
        sources.put("com.kebhana.hanapush", "하나원큐 알림");
        sources.put("com.hanaskcard.rocomo.potal", "하나카드");
        sources.put("com.wooribank.smart.npib", "우리WON뱅킹");
        sources.put("com.ibk.android.ionebank", "IBK i-ONE뱅크");
        sources.put("com.lottemembers.android", "엘페이 · L.POINT");
        sources.put("com.coupang.mobile", "쿠팡");
        return Collections.unmodifiableMap(sources);
    }

    private static Pattern labeledAmount(String label) {
        return Pattern.compile("(?:" + label + ")\\s*[:：=]?\\s*" + WON, Pattern.CASE_INSENSITIVE);
    }

    private static Amount findAmount(Matcher m, String text) {
        while (m.find()) {
            int group = m.group(1) != null ? 1 : 2;
            if (OTHER_AMOUNT.matcher(text).region(0, m.start()).find()) continue;
            try {
                long n = Long.parseLong(m.group(group).replace(",", ""));
                if (n > 0) return new Amount(n, m.group());
            } catch (NumberFormatException ignored) {}
        }
        return null;
    }

    private record Amount(long value, String token) {}

    private static String extractMerchant(String title, String text, String bigText, String amountToken) {
        for (String value : new String[]{text, bigText, title}) {
            String candidate = MERCHANT_AMOUNT_DETAILS.matcher(safe(value)).replaceAll(" ");
            candidate = candidate.replace(amountToken, " ");
            candidate = AMOUNT.matcher(candidate).replaceAll(" ");
            candidate = candidate.replaceAll("(?i)(?:카드번호|승인번호|계좌번호)\\s*[:：]?\\s*[\\d* -]+", " ")
                    .replaceAll("\\d+년\\s*\\d+월\\s*\\d+일|\\d{1,2}[:：]\\d{2}", " ")
                    .replaceAll("\\b\\d{2}[/-]\\d{2}\\b|[*•]{2,}\\s*\\d{2,4}", " ")
                    .replaceAll("(?i)승인취소|결제취소|취소완료|승인|결제|이용|사용|출금|구매|입금|급여|체크카드|신용카드|완료|일시불|\\d+개월\\s*할부|할부|환불|취소|지급|실제|금액", " ")
                    .replaceAll("(?i)삼성월렛|삼성페이|payco|페이코|토스페이|네이버페이|카카오페이|캐시백|페이백|가맹점\\s*[:：]", " ")
                    .replaceAll("[\\[\\](){}·|:\\p{Pd}]+", " ").replaceAll("\\s+", " ").trim();
            candidate = SENSITIVE_IDENTIFIER.matcher(candidate).replaceAll("").trim();
            if (!candidate.isBlank()) return candidate.length() > 48 ? candidate.substring(0, 48).trim() : candidate;
        }
        return "거래";
    }

    static String minimizeRawText(String raw) {
        String redacted = SENSITIVE_IDENTIFIER.matcher(safe(raw))
                .replaceAll("[가림]").replaceAll("(?i)((?:승인|계좌|카드)\\s*번호\\s*[:：]?\\s*)[\\d* -]+", "$1[가림] ");
        if (redacted.length() > 1024) return redacted.substring(0, 1024);
        return redacted;
    }

    private static boolean containsAny(String text, String... words) {
        String lower = text.toLowerCase(Locale.KOREA);
        for (String word : words) if (lower.contains(word.toLowerCase(Locale.KOREA))) return true;
        return false;
    }

    private static String join(String... values) {
        LinkedHashSet<String> parts = new LinkedHashSet<>();
        for (String value : values) if (value != null && !value.isBlank()) parts.add(value.trim());
        return String.join(" ", parts);
    }

    private static String safe(String value) { return value == null ? "" : value; }
}
