package com.ssm.app;

/** Target-independent healing rules for the lunar guardian; healing never revives a cat. */
final class LegendaryHealer {
    static final String HEALER_ID = "LUNAR_KIRIN";
    static final float COOLDOWN_SEC = 8f;

    private LegendaryHealer() {}

    static boolean isHealer(AnimalCatalog.Species species) {
        return species != null && HEALER_ID.equals(species.id());
    }

    static boolean shouldCast(int currentHp, int maxHp) {
        return maxHp > 0 && currentHp > 0 && (long) currentHp * 4 <= (long) maxHp * 3;
    }

    static int healAmount(int maxHp, int currentHp, int starRank) {
        if (maxHp <= 0 || currentHp <= 0 || currentHp >= maxHp) return 0;
        int stars = Math.max(1, Math.min(5, starRank));
        int amount = (int) Math.round(maxHp * (0.20d + 0.02d * stars));
        return Math.min(maxHp - currentHp, amount);
    }
}
