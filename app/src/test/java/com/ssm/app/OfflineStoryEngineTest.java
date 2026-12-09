package com.ssm.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class OfflineStoryEngineTest {
    private static final long START = 1_800_000_000_000L;

    @Test public void firstLaunchShortAbsenceAndClockRollbackDoNotCreateLoot() {
        assertNull(OfflineStoryEngine.generate(0, START, 480, "냥이", "숲", 0));
        assertNull(OfflineStoryEngine.generate(START, START + 299_999, 480, "냥이", "숲", 0));
        assertNull(OfflineStoryEngine.generate(START, START - 1, 480, "냥이", "숲", 0));
    }

    @Test public void storyIsDeterministicAndHasACompleteRewardEnding() {
        var a = OfflineStoryEngine.generate(START, START + 3_600_000, 480, "다람쥐", "초록 숲", 0);
        var b = OfflineStoryEngine.generate(START, START + 3_600_000, 480, "다람쥐", "초록 숲", 0);
        assertNotNull(a);
        assertEquals(a, b);
        assertEquals(5, a.scenes().size());
        assertTrue(a.coins() > 0 && a.xp() > 0);
        assertEquals("ember_charm", a.relicId());
        assertTrue(a.scenes().get(0).body().contains("다람쥐"));
    }

    @Test public void longAbsenceIsCappedAndCannotRerollAfterStorageIsFull() {
        var a = OfflineStoryEngine.generate(START, START + 24L * 3_600_000, 480, "냥이", "숲", 3);
        var b = OfflineStoryEngine.generate(START, START + 48L * 3_600_000, 480, "냥이", "숲", 3);
        assertNotNull(a);
        assertEquals(a, b);
        assertEquals(480, a.minutes());
        assertTrue(a.coins() <= 60);
        assertEquals("", a.relicId());
    }
}
