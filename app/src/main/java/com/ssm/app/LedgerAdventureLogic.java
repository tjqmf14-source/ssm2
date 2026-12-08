package com.ssm.app;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * 지출냥이 가계부 정체성을 모험 화면과 직접 연결하는 순수 Java 로직.
 * - 실제 거래 기반 1인칭 코멘트 생성
 * - 예산/무지출 상태별 돼지저금통 동행 · 영수증 바람 모드 판정
 * - 충동구매 유혹 상인(야식 너구리 · 세일 여우) 대사 생성
 * - 소비 TOP 카테고리별 월드 소품 테마 & 지출 습격 오브젝트 매핑
 */
final class LedgerAdventureLogic {
    private static final NumberFormat WON = NumberFormat.getIntegerInstance(Locale.KOREA);

    enum SpendAuraMode {
        /** 무지출일이거나 예산 여유 -> 황금 돼지저금통이 뒤따라 동행 */
        PIGGY_BUDDY,
        /** 예산 75% 이상 또는 초과 -> 지출냥이 뒤로 영수증 조각 펄럭임 */
        RECEIPT_WIND,
        /** 일반 산행 상태 */
        NEUTRAL
    }

    enum TopCategoryProp { FOOD, CAFE, SHOPPING, MEDICAL, NONE }

    enum SpendEncounterKind { FOOD_BOWL, COFFEE_CUP, PARCEL_STACK }

    record TemptationOffer(int merchantVariant, String headline, String rejectReply) {}

    private LedgerAdventureLogic() {}

    static SpendAuraMode resolveSpendAura(TerrainEngine.BudgetMetrics metrics) {
        if (metrics == null) return SpendAuraMode.NEUTRAL;
        if (metrics.monthlyOverBudget()
                || metrics.mood() == TerrainEngine.Mood.STRUGGLING
                || metrics.mood() == TerrainEngine.Mood.TIRED) {
            return SpendAuraMode.NEUTRAL;
        }
        if (metrics.todayExpense() <= 0L
                || metrics.mood() == TerrainEngine.Mood.VERY_RELAXED
                || metrics.mood() == TerrainEngine.Mood.COMFORTABLE) {
            return SpendAuraMode.PIGGY_BUDDY;
        }
        return SpendAuraMode.NEUTRAL;
    }

    static TopCategoryProp resolveTopCategoryProp(String topCategory) {
        if (topCategory == null) return TopCategoryProp.NONE;
        return switch (topCategory) {
            case "식비" -> TopCategoryProp.FOOD;
            case "카페" -> TopCategoryProp.CAFE;
            case "쇼핑" -> TopCategoryProp.SHOPPING;
            case "의료", "생활" -> TopCategoryProp.MEDICAL;
            default -> TopCategoryProp.NONE;
        };
    }

    static SpendEncounterKind pickSpendEncounterKind(List<Transaction> recent, Random rng) {
        if (recent != null && !recent.isEmpty()) {
            Transaction sample = recent.get(rng.nextInt(Math.min(recent.size(), 10)));
            String cat = sample.category == null ? "" : sample.category;
            if ("카페".equals(cat)) return SpendEncounterKind.COFFEE_CUP;
            if ("쇼핑".equals(cat)) return SpendEncounterKind.PARCEL_STACK;
            if ("식비".equals(cat)) return SpendEncounterKind.FOOD_BOWL;
        }
        int r = rng.nextInt(3);
        return r == 0 ? SpendEncounterKind.FOOD_BOWL
                : (r == 1 ? SpendEncounterKind.COFFEE_CUP : SpendEncounterKind.PARCEL_STACK);
    }

    static String commentForTransaction(Transaction tx, boolean hidden) {
        if (tx == null) return "오늘 아직 0원! 무지출 가즈아냥!";
        if (hidden) return "최근 소비 기록을 꼼꼼히 챙겼다냥!";
        String merchant = tx.merchant == null || tx.merchant.isBlank() ? "거래" : tx.merchant.trim();
        if (merchant.length() > 12) merchant = merchant.substring(0, 12) + "…";
        if (Transaction.TYPE_INCOME.equals(tx.type) || Transaction.TYPE_REFUND.equals(tx.type)) {
            return merchant + " 입금·환불 반갑다냥!";
        }
        String cat = tx.category == null ? "기타" : tx.category;
        return switch (cat) {
            case "식비" -> merchant + " 맛있게 먹었다냥!";
            case "카페" -> merchant + " 카페인 충전했다냥!";
            case "쇼핑" -> merchant + " 택배 상자 설렌다냥!";
            case "의료" -> merchant + " 아프지 말고 건강 챙기라냥!";
            case "교통" -> merchant + " 부릉부릉 이동했다냥!";
            case "구독" -> merchant + " 월간 구독 챙겼다냥!";
            default -> merchant + " 지출 기록 완료다냥!";
        };
    }

    static TemptationOffer pickTemptationOffer(boolean isNight, String topCategory, Random rng) {
        if (isNight) {
            int pick = rng.nextInt(3);
            if (pick == 0) {
                return new TemptationOffer(0, "야식 치킨 어때? 22,000원!", "야식 유혹 격퇴! +3 코인 아꼈다냥!");
            }
            if (pick == 1) {
                return new TemptationOffer(0, "편의점 맥주·안주 12,000원!", "밤참 참았다! +3 코인 저금했다냥!");
            }
            return new TemptationOffer(1, "새벽 타임세일 39,000원!", "새벽 충동구매 방어! +3 코인 획득!");
        }
        if ("카페".equals(topCategory) && rng.nextBoolean()) {
            return new TemptationOffer(0, "아이스 라떼 한 잔 더? 5,500원!", "두 번째 커피 패스! +3 코인 절약!");
        }
        int pick = rng.nextInt(3);
        if (pick == 0) {
            return new TemptationOffer(1, "반짝 특가 세일! 29,000원!", "충동구매 철벽 방어! +3 코인 획득!");
        }
        if (pick == 1) {
            return new TemptationOffer(0, "달달한 디저트 세트 9,800원!", "간식 유혹 승리! +3 코인 저금했다냥!");
        }
        return new TemptationOffer(1, "오늘만 무료배송 19,900원!", "장바구니 닫았다! +3 코인 절약했다냥!");
    }

    static String formatBadgeAmount(long amount, boolean hidden) {
        if (hidden) return "••••";
        long abs = Math.abs(amount);
        if (abs < 100_000L) return WON.format(abs) + "원";
        long tenths = Math.round(abs / 1_000.0);
        long whole = tenths / 10L;
        long frac = tenths % 10L;
        return whole + (frac == 0 ? "" : "." + frac) + "만";
    }
}
