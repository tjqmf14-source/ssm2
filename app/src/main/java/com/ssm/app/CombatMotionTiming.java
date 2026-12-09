package com.ssm.app;

/** Visual attack timing, independent of damage tick frequency. */
final class CombatMotionTiming {
    private CombatMotionTiming() {}

    static float advance(float remaining, float dt, boolean companion) {
        float durationSec = companion ? 0.68f : 0.60f;
        return Math.max(0f, remaining - Math.max(0f, dt) / durationSec);
    }

    static boolean canStart(float remaining) {
        return remaining <= 0f;
    }
}
