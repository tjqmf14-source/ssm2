package com.ssm.app;

import java.util.Locale;

public final class CategoryClassifier {
    private CategoryClassifier() {}

    public static String classify(String merchant, String rawText) {
        String t = ((merchant == null ? "" : merchant) + " " + (rawText == null ? "" : rawText)).toLowerCase(Locale.KOREA);
        if (contains(t, "스타벅스", "투썸", "커피", "카페", "메가커피", "컴포즈", "이디야", "빽다방", "할리스", "폴바셋", "공차", "엔제리너스", "파스쿠찌", "베이커리", "파리바게뜨", "뚜레쥬르")) return "카페";
        if (contains(t, "버스", "지하철", "택시", "코레일", "srt", "주차", "티머니", "카카오t", "주유", "하이패스", "철도", "항공")) return "교통";
        if (contains(t, "쿠팡", "11번가", "g마켓", "옥션", "무신사", "쇼핑", "올리브영", "백화점", "아울렛", "유니클로", "자라", "에이블리", "지그재그", "오늘의집", "네이버쇼핑", "스마트스토어")) return "쇼핑";
        if (contains(t, "넷플릭스", "유튜브", "spotify", "구독", "google one", "icloud", "구글페이먼트", "애플", "멜론", "디즈니", "티빙", "웨이브", "쿠팡와우", "통신")) return "구독";
        if (contains(t, "병원", "의원", "약국", "치과", "한의원", "피부과", "안과", "내과", "정형외과", "클리닉", "보건소")) return "의료";
        if (contains(t, "마트", "편의점", "다이소", "이마트", "홈플러스", "세븐일레븐", "gs25", "지에스", "gs(25)", "이마트24", "미니스톱", "노브랜드", "롯데마트", "코스트코", "세탁", "미용실")
                || containsAsciiToken(t, "cu")) return "생활";
        if (contains(t, "식당", "김밥", "치킨", "피자", "버거", "배달", "요기요", "배민", "맥도날드", "롯데리아", "밥상", "국밥", "분식", "국수", "라멘", "초밥", "스시", "돈까스", "고기", "삼겹", "갈비", "한식", "중식", "일식", "양식", "포차", "호프", "대가", "회관", "면옥", "반점", "주점", "족발", "보쌈", "떡볶이", "찜닭", "국시", "식육", "한우", "설렁탕", "순대", "칼국수", "짬뽕", "짜장", "만두")) return "식비";
        return "기타";
    }

    public static String paymentMethod(String sourcePackage, String rawText) {
        String t = rawText == null ? "" : rawText.toLowerCase(Locale.ROOT);
        if ("com.samsung.android.spay".equals(sourcePackage) || contains(t, "삼성월렛", "삼성페이")) return "삼성페이";
        if ("net.ib.android.smcard".equals(sourcePackage)) return "페이북";
        if ("com.nhnent.payapp".equals(sourcePackage) || contains(t, "페이코", "payco")) return "페이코";
        if ("com.naverfin.payapp".equals(sourcePackage) || contains(t, "네이버페이", "네이버 페이", "naver pay", "npay", "n페이")) return "네이버페이";
        if ("com.navercorp.navershopping".equals(sourcePackage)) return "네이버쇼핑";
        if ("com.kakaopay.app".equals(sourcePackage) || contains(t, "카카오페이", "kakaopay")) return "카카오페이";
        if (contains(t, "토스페이", "토스 페이", "toss pay")) return "토스페이";
        if ("viva.republica.toss".equals(sourcePackage)) {
            if (contains(t, "카드", "체크", "신용")) return "카드";
            if (contains(t, "입금", "출금", "송금", "이체")) return "계좌이체";
            if (contains(t, "결제", "승인", "환불", "취소")) return "토스페이";
        }
        if (contains(t, "현금")) return "현금";
        if (contains(t, "카드", "승인", "체크", "신용")) return "카드";
        return "기타";
    }

    private static boolean contains(String text, String... words) {
        for (String word : words) if (text.contains(word.toLowerCase(Locale.ROOT))) return true;
        return false;
    }

    private static boolean containsAsciiToken(String text, String word) {
        String needle = word.toLowerCase(Locale.ROOT);
        int from = 0;
        while (from <= text.length() - needle.length()) {
            int at = text.indexOf(needle, from);
            if (at < 0) return false;
            int end = at + needle.length();
            boolean leftOk = at == 0 || !isAsciiLetterOrDigit(text.charAt(at - 1));
            boolean rightOk = end == text.length() || !isAsciiLetterOrDigit(text.charAt(end));
            if (leftOk && rightOk) return true;
            from = at + 1;
        }
        return false;
    }

    private static boolean isAsciiLetterOrDigit(char c) {
        return (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9');
    }
}
