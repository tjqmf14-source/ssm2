package com.ssm.app;

import org.junit.Test;
import java.util.HashSet;
import static org.junit.Assert.*;

public class StageMonsterCatalogTest {
    @Test public void tenStagesHaveThirtyDistinctEnemiesAndTenDistinctMidbosses() {
        var ids = new HashSet<String>(); var names = new HashSet<String>(); var mids = new HashSet<String>();
        for (int stage = 0; stage < 10; stage++) {
            assertEquals(3, StageMonsterCatalog.mobs(stage).size());
            for (var mob : StageMonsterCatalog.mobs(stage)) {
                assertTrue(ids.add(mob.id())); assertTrue(names.add(mob.name()));
                assertTrue(mob.hpMultiplier() > 0 && mob.damageMultiplier() > 0 && mob.speedMultiplier() > 0);
            }
            assertTrue(mids.add(StageMonsterCatalog.midBoss(stage).name()));
        }
        assertEquals(30, ids.size()); assertEquals(10, mids.size());
    }

    @Test public void firstStageAndEarlyWavesAreAccessibleWithoutFlyingCompanion() {
        for (int roll = 0; roll < 50; roll++) {
            assertFalse(StageMonsterCatalog.choose(0, 9, roll).aerial());
            for (int stage = 1; stage < 10; stage++) {
                assertFalse(StageMonsterCatalog.choose(stage, 3, roll).aerial());
            }
        }
        for (int stage = 1; stage < 10; stage++) assertTrue(StageMonsterCatalog.choose(stage, 6, 2).aerial());
    }

    @Test public void minibossWaveHasOneTargetAndReturnsToNormalWavesAfterward() {
        assertEquals(4, StageMonsterCatalog.waveTarget(4));
        assertEquals(1, StageMonsterCatalog.waveTarget(5));
        assertEquals(4, StageMonsterCatalog.waveTarget(6));
        assertEquals(1, StageMonsterCatalog.waveTarget(10));
    }
}
