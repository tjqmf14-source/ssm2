package com.ssm.app;

import org.junit.Test;

import java.time.LocalDate;
import java.time.YearMonth;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class TerrainAndGameEngineTest {
    @Test public void scenarioASavingProducesVeryRelaxedState() {
        YearMonth ym = YearMonth.of(2026, 12);
        long[] days = new long[31];
        days[0] = 3_000L;
        days[1] = 3_000L;
        TerrainEngine.TerrainProfile profile = TerrainEngine.build(ym, days, 930_000L, 0L, LocalDate.of(2026, 12, 2));
        assertEquals(30_000L, profile.metrics().dailyBaseline());
        assertEquals(TerrainEngine.Mood.VERY_RELAXED, profile.metrics().mood());
        assertFalse(profile.metrics().monthlyOverBudget());
        assertTrue(profile.points().get(2).future());
        assertEquals(0L, profile.points().get(2).expense());
    }

    @Test public void scenarioCOverspendingAndDownhillStillStaysStrugglingWhenOverBudget() {
        YearMonth ym = YearMonth.of(2026, 12);
        long[] days = new long[31];
        days[0] = 700_000L;
        days[1] = 200_000L;
        days[2] = 100_000L; // Lower than yesterday -> DOWNHILL slope, but total 1,000,000 > 930,000 budget!
        TerrainEngine.TerrainProfile profile = TerrainEngine.build(ym, days, 930_000L, 0L, LocalDate.of(2026, 12, 3));
        assertEquals(TerrainEngine.Slope.DOWNHILL, profile.metrics().slope());
        assertTrue(profile.metrics().monthlyOverBudget());
        assertEquals(TerrainEngine.Mood.STRUGGLING, profile.metrics().mood());
    }

    @Test public void scenarioDRefundValleyPreservesExactNegativeAmount() {
        YearMonth ym = YearMonth.of(2026, 12);
        long[] days = new long[31];
        days[0] = 20_000L;
        days[1] = -15_000L;
        TerrainEngine.TerrainProfile profile = TerrainEngine.build(ym, days, 930_000L, 0L, LocalDate.of(2026, 12, 2));
        assertTrue(profile.points().get(1).refundValley());
        assertEquals(-15_000L, profile.points().get(1).expense());
        assertEquals(5_000L, profile.metrics().monthExpense());
    }

    @Test public void scenarioEFixedBudgetSeparatesVariableDailyBaseline() {
        YearMonth ym = YearMonth.of(2026, 12);
        long[] days = new long[31];
        days[0] = 500_000L; // Rent (planned fixed cost)
        TerrainEngine.TerrainProfile profile = TerrainEngine.build(ym, days, 1_430_000L, 500_000L, LocalDate.of(2026, 12, 1));
        assertEquals(930_000L, profile.metrics().variableBudget());
        assertEquals(30_000L, profile.metrics().dailyBaseline());
        assertEquals(500_000L, profile.metrics().monthExpense());
    }

    @Test public void unsetBudgetHandlesZeroSafely() {
        YearMonth ym = YearMonth.of(2026, 12);
        long[] days = new long[31];
        days[0] = 12_000L;
        TerrainEngine.TerrainProfile profile = TerrainEngine.build(ym, days, 0L, 0L, LocalDate.of(2026, 12, 1));
        assertEquals(TerrainEngine.Mood.NO_BUDGET, profile.metrics().mood());
        assertEquals(0L, profile.metrics().dailyBaseline());
    }

    @Test public void levelUpFormulaHandlesMultiLevelUpsExactly() {
        assertEquals(100, SsmGameEngine.xpForNextLevel(1));
        assertEquals(150, SsmGameEngine.xpForNextLevel(2));
        assertEquals(200, SsmGameEngine.xpForNextLevel(3));
        assertEquals(250, SsmGameEngine.xpForNextLevel(4));

        // 100 + 150 + 200 = 450 XP -> Level 4 with 50/250 remaining
        int[] p = SsmGameEngine.computeLevelProgress(500);
        assertEquals(4, p[0]);
        assertEquals(50, p[1]);
        assertEquals(250, p[2]);
        assertEquals(10, SsmGameEngine.WORLDS.size());
        assertEquals(19, SsmGameEngine.SHOP.size());
    }

    @Test public void adventureDexCatalogHas24UniqueEntries() {
        assertEquals(24, AdventureDex.CATALOG.size());
        long uniqueIds = AdventureDex.CATALOG.stream().map(AdventureDex.Entry::id).distinct().count();
        assertEquals(24L, uniqueIds);
    }
}
