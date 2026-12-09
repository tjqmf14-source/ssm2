package com.ssm.app;

import org.junit.Test;

import static org.junit.Assert.*;

public class LegendaryHealerTest {
    @Test public void healingIsCappedAndCannotRevive() {
        assertEquals(22, LegendaryHealer.healAmount(100, 50, 1));
        assertEquals(10, LegendaryHealer.healAmount(100, 90, 5));
        assertEquals(0, LegendaryHealer.healAmount(100, 100, 3));
        assertEquals(0, LegendaryHealer.healAmount(100, 120, 3));
        assertEquals(0, LegendaryHealer.healAmount(100, 0, 5));
        assertEquals(0, LegendaryHealer.healAmount(100, -1, 5));
        assertEquals(0, LegendaryHealer.healAmount(0, 1, 5));
        assertEquals(0, LegendaryHealer.healAmount(-100, 1, 5));
    }

    @Test public void castThresholdIncludesExactlyThreeQuartersOfLivingHp() {
        assertTrue(LegendaryHealer.shouldCast(75, 100));
        assertTrue(LegendaryHealer.shouldCast(1, 100));
        assertFalse(LegendaryHealer.shouldCast(76, 100));
        assertFalse(LegendaryHealer.shouldCast(0, 100));
        assertFalse(LegendaryHealer.shouldCast(-1, 100));
        assertFalse(LegendaryHealer.shouldCast(1, 0));
        assertFalse(LegendaryHealer.shouldCast(1, -1));
        assertTrue(LegendaryHealer.shouldCast(1_500_000_000, 2_000_000_000));
    }

    @Test public void starsAreBoundedAndFractionalHealingRounds() {
        assertEquals(22, LegendaryHealer.healAmount(100, 1, Integer.MIN_VALUE));
        assertEquals(26, LegendaryHealer.healAmount(100, 1, 3));
        assertEquals(30, LegendaryHealer.healAmount(100, 1, Integer.MAX_VALUE));
        assertEquals(2, LegendaryHealer.healAmount(7, 1, 1));
    }

    @Test public void healerIsDiscoverableWithoutJoiningTheOriginalFour() {
        AnimalCatalog.Species healer = AnimalCatalog.findById("LUNAR_KIRIN");
        assertTrue(LegendaryHealer.isHealer(healer));
        assertFalse(LegendaryHealer.isHealer(null));
        assertFalse(LegendaryHealer.isHealer(AnimalCatalog.findById("DEER")));
        assertEquals(4, AnimalCatalog.LEGENDARY_FOUR.size());
        assertEquals(1, AnimalCatalog.LEGENDARY_HEALERS.size());
        assertEquals(5, AnimalCatalog.legends().size());
        assertEquals(205, AnimalCatalog.allWithLegends().size());
        assertTrue(AnimalCatalog.allWithLegends().contains(healer));
        assertFalse(AnimalCatalog.LEGENDARY_FOUR.contains(healer));
        assertEquals(AnimalCatalog.Rarity.MYTHIC, healer.rarity());
        assertEquals(AnimalCatalog.Shape.DEER_ANTLER, healer.shape());
        assertTrue(healer.isHopper());
        assertFalse(healer.isFlyer());
    }
}
