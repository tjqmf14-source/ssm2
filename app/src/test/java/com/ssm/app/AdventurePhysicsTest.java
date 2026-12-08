package com.ssm.app;

import org.junit.Test;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

public class AdventurePhysicsTest {
    @Test public void uphillAndDownhillSlopeAnglesAndSpeedBehaveNaturally() {
        // 화면 y는 아래로 증가: 앞쪽(yFront)이 더 작으면 오르막
        float uphillGrade = AdventurePhysics.computeSlopeGrade(120f, 100f, 40f);
        float uphillDeg = AdventurePhysics.computeClampedTiltDeg(120f, 100f, 40f);
        assertTrue(uphillGrade > 0.4f);
        assertTrue(uphillDeg < -10f);
        assertTrue(uphillDeg >= AdventurePhysics.MAX_UPHILL_DEG);
        assertTrue(AdventurePhysics.slopeSpeedMultiplier(uphillGrade) < 1.0f);

        // 앞쪽(yFront)이 더 크면 내리막
        float downhillGrade = AdventurePhysics.computeSlopeGrade(100f, 120f, 40f);
        float downhillDeg = AdventurePhysics.computeClampedTiltDeg(100f, 120f, 40f);
        assertTrue(downhillGrade < -0.4f);
        assertTrue(downhillDeg > 10f);
        assertTrue(downhillDeg <= AdventurePhysics.MAX_DOWNHILL_DEG);
        assertTrue(AdventurePhysics.slopeSpeedMultiplier(downhillGrade) > 1.0f);
    }

    @Test public void slopeClassificationUsesHysteresisToPreventJitter() {
        AdventurePhysics.SlopeMotion state = AdventurePhysics.classifySlope(0.02f, AdventurePhysics.SlopeMotion.FLAT);
        assertEquals(AdventurePhysics.SlopeMotion.FLAT, state);

        state = AdventurePhysics.classifySlope(0.11f, state);
        assertEquals(AdventurePhysics.SlopeMotion.UPHILL, state);

        // 히스테리시스 구간(0.06f)에서는 오르막 상태를 안정적으로 유지
        state = AdventurePhysics.classifySlope(0.06f, state);
        assertEquals(AdventurePhysics.SlopeMotion.UPHILL, state);

        state = AdventurePhysics.classifySlope(0.03f, state);
        assertEquals(AdventurePhysics.SlopeMotion.FLAT, state);

        state = AdventurePhysics.classifySlope(-0.12f, state);
        assertEquals(AdventurePhysics.SlopeMotion.DOWNHILL, state);

        state = AdventurePhysics.classifySlope(-0.06f, state);
        assertEquals(AdventurePhysics.SlopeMotion.DOWNHILL, state);
    }

    @Test public void encounterSpacingIsSignificantlyLessFrequentAndVaried() {
        Random rng = new Random(42L);
        Set<Integer> buckets = new HashSet<>();
        for (int i = 0; i < 60; i++) {
            float gap = AdventurePhysics.nextEncounterGapDp(false, rng);
            assertTrue("등장 간격은 최소 760dp 이상이어야 함: " + gap, gap >= AdventurePhysics.NEXT_ENCOUNTER_MIN_DP);
            buckets.add((int) (gap / 100f));
        }
        assertTrue("등장 간격이 불규칙하게 분포해야 함", buckets.size() >= 5);
    }

    @Test public void animalSelectionPreventsRecentRepetitionAndVariesBehavior() {
        Random rng = new Random(123L);
        int[] recent = new int[]{0, 1, 2};
        for (int i = 0; i < 50; i++) {
            int idx = AdventurePhysics.pickNextAnimalIndex(8, recent, "cheese_village", rng);
            assertNotEquals(0, idx);
            assertNotEquals(1, idx);
            assertNotEquals(2, idx);
            assertTrue(idx >= 0 && idx < 8);
        }

        // 새는 항상 비행 패턴, 지상 동물은 직전 행동 반복 회피
        assertEquals(AdventurePhysics.AnimalBehavior.FLY_SWOOP,
                AdventurePhysics.pickBehavior("BIRD", AdventurePhysics.AnimalBehavior.FLY_SWOOP, rng));
        AdventurePhysics.AnimalBehavior b = AdventurePhysics.pickBehavior(
                "FOX", AdventurePhysics.AnimalBehavior.STROLL_PASS, rng);
        assertNotEquals(AdventurePhysics.AnimalBehavior.STROLL_PASS, b);
    }

    @Test public void jumpTakeoffClearsPitsBouldersAndCrates() {
        float pitVy = AdventurePhysics.computeJumpTakeoffVelocityDp(
                AdventurePhysics.TrailObstacleKind.PIT, 50f, 0f);
        float boulderVy = AdventurePhysics.computeJumpTakeoffVelocityDp(
                AdventurePhysics.TrailObstacleKind.BOULDER, 36f, 40f);
        float crateVy = AdventurePhysics.computeJumpTakeoffVelocityDp(
                AdventurePhysics.TrailObstacleKind.CRATE, 34f, 35f);

        float boulderApex = (boulderVy * boulderVy) / (2f * AdventurePhysics.CAT_JUMP_GRAVITY_DP);
        float crateApex = (crateVy * crateVy) / (2f * AdventurePhysics.CAT_JUMP_GRAVITY_DP);
        assertTrue("바위 높이(40dp) 이상으로 충분히 도약해야 함", boulderApex >= 65f);
        assertTrue("나무상자 높이(35dp) 이상으로 충분히 도약해야 함", crateApex >= 58f);

        float boulderVx = AdventurePhysics.computeJumpHorizontalSpeedDp(
                AdventurePhysics.TrailObstacleKind.BOULDER, 36f, boulderVy, 33f);
        float boulderFlightSec = (2f * boulderVy) / AdventurePhysics.CAT_JUMP_GRAVITY_DP;
        float boulderRangeDp = boulderVx * boulderFlightSec;
        assertTrue("바위 점프 수평 비거리가 125dp 이상이어야 함: " + boulderRangeDp, boulderRangeDp >= 125f);

        float pitVx = AdventurePhysics.computeJumpHorizontalSpeedDp(
                AdventurePhysics.TrailObstacleKind.PIT, 50f, pitVy, 33f);
        float pitRangeDp = pitVx * ((2f * pitVy) / AdventurePhysics.CAT_JUMP_GRAVITY_DP);
        assertTrue("구덩이 점프 수평 비거리가 110dp 이상이어야 함: " + pitRangeDp, pitRangeDp >= 110f);

        int[] landmarks31 = AdventurePhysics.chartLandmarkDays(31);
        assertEquals(1, landmarks31[0]);
        assertEquals(31, landmarks31[landmarks31.length - 1]);
        int[] landmarks28 = AdventurePhysics.chartLandmarkDays(28);
        assertEquals(28, landmarks28[landmarks28.length - 1]);
    }

    @Test public void shallowDipAndDynamicZonesAndWeatherBehaveSmoothly() {
        // 옴폭한 구덩이 곡선: 양 끝은 0, 중앙은 maxDepth, 바깥쪽은 0
        assertEquals(0f, AdventurePhysics.shallowDipDepthPx(-1.0f, 16f), 0.01f);
        assertEquals(16f, AdventurePhysics.shallowDipDepthPx(0.0f, 16f), 0.01f);
        assertEquals(12f, AdventurePhysics.shallowDipDepthPx(0.5f, 16f), 0.01f);
        assertEquals(0f, AdventurePhysics.shallowDipDepthPx(1.2f, 16f), 0.01f);

        Random rng = new Random(99L);
        AdventurePhysics.MapZone cur = AdventurePhysics.MapZone.FLOWER_MEADOW;
        for (int i = 0; i < 20; i++) {
            AdventurePhysics.MapZone next = AdventurePhysics.pickNextZone(cur, rng);
            assertNotEquals("연속으로 같은 맵 구역이 반복되면 안 됨", cur, next);
            cur = next;
        }

        // 낮 날씨에는 별똥별(STARFALL)이 나오지 않음
        for (int i = 0; i < 30; i++) {
            AdventurePhysics.WeatherKind dayW = AdventurePhysics.pickNextWeather(
                    AdventurePhysics.WeatherKind.CLEAR, false, rng);
            assertNotEquals(AdventurePhysics.WeatherKind.STARFALL, dayW);
        }

        // 유니크 강아지 이벤트: 10~20분(600~1200초) 간격, 3분(180초) 동행, 10초 수면
        for (int i = 0; i < 30; i++) {
            float delay = AdventurePhysics.nextUniquePuppyDelaySec(rng);
            assertTrue(delay >= 600f && delay <= 1200f);
        }
        assertEquals(180f, AdventurePhysics.UNIQUE_PUPPY_DURATION_SEC, 0.01f);
        assertEquals(10_000L, AdventurePhysics.REST_SLEEP_DURATION_MS);

        // 물웅덩이(PIT)는 연속 등장하지 않고 빈도가 낮아야 함
        int pitCount = 0;
        AdventurePhysics.TrailObstacleKind prevObs = null;
        for (int i = 0; i < 200; i++) {
            AdventurePhysics.TrailObstacleKind k = AdventurePhysics.pickObstacleKind(prevObs, rng);
            if (k == AdventurePhysics.TrailObstacleKind.PIT) {
                assertNotEquals("물웅덩이가 연속 등장하면 안 됨", AdventurePhysics.TrailObstacleKind.PIT, prevObs);
                pitCount++;
            }
            prevObs = k;
        }
        assertTrue("물웅덩이 비중이 30% 미만으로 억제되어야 함: " + pitCount, pitCount < 60);
    }

    @Test public void highHillBlocksObjectPlacement() {
        // 평지·낮은 언덕에서는 큰 나무와 일반 오브젝트 모두 배치 허용
        assertTrue(AdventurePhysics.isObjectPlacementAllowed(0.22f, true));
        assertTrue(AdventurePhysics.isObjectPlacementAllowed(0.38f, true));
        assertTrue(AdventurePhysics.isObjectPlacementAllowed(0.44f, false));
        // 중상 이상 언덕에서는 큰 나무 배치 금지
        assertFalse(AdventurePhysics.isObjectPlacementAllowed(0.42f, true));
        // 높은 언덕(봉우리) 구간에서는 모든 오브젝트 배치 금지
        assertFalse(AdventurePhysics.isObjectPlacementAllowed(0.49f, false));
        assertFalse(AdventurePhysics.isObjectPlacementAllowed(0.75f, false));
        assertFalse(AdventurePhysics.isObjectPlacementAllowed(0.75f, true));
    }
}
