package com.ssm.app;

import org.junit.Test;

import java.util.Random;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class GachaEngineTest {

    @Test
    public void summonLevelScalesRatesAndPityGuaranteesMythic() {
        assertEquals(1, GachaEngine.summonLevelForPulls(0));
        assertEquals(2, GachaEngine.summonLevelForPulls(10));
        assertEquals(10, GachaEngine.summonLevelForPulls(320));

        GachaEngine.RateTable lv1 = GachaEngine.ratesForLevel(1);
        GachaEngine.RateTable lv10 = GachaEngine.ratesForLevel(10);
        assertTrue(lv10.mythic() > lv1.mythic());
        assertTrue(lv10.unique() > lv1.unique());

        // 50th pull (pitySoFar == 49) MUST guarantee MYTHIC!
        assertEquals(AnimalCatalog.Rarity.MYTHIC,
                GachaEngine.rollRarity(1, GachaEngine.PITY_LIMIT - 1, false, new Random(7)));
    }

    @Test
    public void mythicForeshadowingProducesSubtleTellsAndFakeOut() {
        Random rng = new Random(42);
        boolean sawEyeFlash = false;
        boolean sawCrackFreeze = false;
        boolean sawDoubleMeteor = false;
        for (int i = 0; i < 60; i++) {
            GachaEngine.ForeshadowTell t = GachaEngine.selectTell(AnimalCatalog.Rarity.MYTHIC, rng);
            if (t == GachaEngine.ForeshadowTell.GOLDEN_EYE_FLASH) sawEyeFlash = true;
            if (t == GachaEngine.ForeshadowTell.GOLD_CRACK_FREEZE) {
                sawCrackFreeze = true;
                assertTrue(GachaEngine.isFakeOutFor(AnimalCatalog.Rarity.MYTHIC, t));
            }
            if (t == GachaEngine.ForeshadowTell.DOUBLE_METEOR_FAKEOUT) {
                sawDoubleMeteor = true;
                assertTrue(GachaEngine.isFakeOutFor(AnimalCatalog.Rarity.MYTHIC, t));
            }
        }
        assertTrue(sawEyeFlash && sawCrackFreeze && sawDoubleMeteor);
        assertFalse(GachaEngine.isFakeOutFor(AnimalCatalog.Rarity.COMMON, GachaEngine.ForeshadowTell.CALM_BLUE));
        assertNotNull(GachaEngine.pickSpeciesForRarity(AnimalCatalog.Rarity.MYTHIC, rng));
    }
}
