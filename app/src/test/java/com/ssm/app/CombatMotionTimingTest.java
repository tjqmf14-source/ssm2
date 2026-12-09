package com.ssm.app;

import org.junit.Test;

import static org.junit.Assert.*;

public class CombatMotionTimingTest {
    @Test public void attackRemainsVisibleAfterQuarterSecondAndFinishesWithinOneSecond() {
        for (int fps : new int[]{30, 60, 120}) {
            float remaining = 1f;
            for (int frame = 0; frame < fps / 4; frame++) {
                remaining = CombatMotionTiming.advance(remaining, 1f / fps, false);
            }
            assertTrue("준비와 돌진을 읽을 시간이 필요함", remaining > 0.4f);
            for (int frame = 0; frame < fps; frame++) {
                remaining = CombatMotionTiming.advance(remaining, 1f / fps, false);
            }
            assertEquals(0f, remaining, 0f);
        }
    }

    @Test public void rapidDamageTicksDoNotRestartUnfinishedAnimation() {
        float remaining = 0f;
        int starts = 0;
        int finishes = 0;
        for (int frame = 0; frame < 120; frame++) {
            float before = remaining;
            remaining = CombatMotionTiming.advance(remaining, 1f / 60f, false);
            if (before > 0f && remaining == 0f) finishes++;
            // 공격 판정은 초당 약 4회 발생해도 모션은 끝까지 재생한다.
            if (frame % 15 == 0 && CombatMotionTiming.canStart(remaining)) {
                remaining = 1f;
                starts++;
            }
        }
        assertTrue(starts >= 2 && starts <= 3);
        assertTrue(finishes >= 2);
    }

    @Test public void companionMotionAlsoHasReadableDuration() {
        float remaining = CombatMotionTiming.advance(1f, 0.25f, true);
        assertTrue(remaining > 0.5f);
        assertFalse(CombatMotionTiming.canStart(remaining));
        assertEquals(0f, CombatMotionTiming.advance(remaining, 1f, true), 0f);
    }
}
