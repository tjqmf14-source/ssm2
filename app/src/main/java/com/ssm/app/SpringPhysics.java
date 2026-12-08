package com.ssm.app;

/**
 * Pure iOS-style spring dynamics, velocity projection, and rubber-band resistance math.
 * Independent of Android UI classes so every physical invariant is directly unit-tested.
 */
final class SpringPhysics {
    static final float RUBBER_BAND_COEFFICIENT = 0.55f;
    static final float DECELERATION_RATE = 0.998f;
    private static final float MAX_SUBSTEP_SECONDS = 0.002f;
    private static final float MAX_FRAME_SECONDS = 0.033f;

    // Pixel-space spring profiles (stiffness, dampingRatio, positionEpsilonPx, velocityEpsilonPxPerSec)
    static final Profile SNAPPY_SNAP = new Profile(420f, 0.88f, 0.25f, 4.0f);
    static final Profile RUBBER_REBOUND = new Profile(340f, 0.84f, 0.25f, 4.0f);
    static final Profile PAGE_TRANSITION = new Profile(390f, 0.90f, 0.25f, 4.0f);

    // Normalized unit-space spring profiles (for scale 0..1 animations)
    static final Profile TACTILE_PRESS = new Profile(520f, 0.86f, 0.001f, 0.02f);
    static final Profile BAR_SCALE = new Profile(360f, 0.86f, 0.002f, 0.02f);

    private SpringPhysics() {}

    record Profile(float stiffness, float dampingRatio, float positionEpsilon, float velocityEpsilon) {
        float dampingCoefficient() {
            return (float) (2.0 * dampingRatio * Math.sqrt(stiffness));
        }
    }

    static final class State {
        float value;
        float velocity;

        State(float value, float velocity) {
            this.value = value;
            this.velocity = velocity;
        }
    }

    /**
     * Advances a damped harmonic oscillator (F = -k(x - target) - c*v) using stable sub-stepping
     * so 60Hz, 90Hz, and 120Hz displays produce identical physical trajectories.
     *
     * @return true when the spring has settled within profile epsilon at target.
     */
    static boolean step(State state, float target, Profile profile, float deltaSeconds) {
        float clampedDt = Math.max(0f, Math.min(deltaSeconds, MAX_FRAME_SECONDS));
        if (clampedDt == 0f) return isSettled(state, target, profile);

        float k = profile.stiffness();
        float c = profile.dampingCoefficient();
        float remaining = clampedDt;
        while (remaining > 0f) {
            float dt = Math.min(remaining, MAX_SUBSTEP_SECONDS);
            float displacement = state.value - target;
            float acceleration = -k * displacement - c * state.velocity;
            state.velocity += acceleration * dt;
            state.value += state.velocity * dt;
            remaining -= dt;
        }
        if (isSettled(state, target, profile)) {
            state.value = target;
            state.velocity = 0f;
            return true;
        }
        return false;
    }

    static boolean isSettled(State state, float target, Profile profile) {
        return Math.abs(state.value - target) <= profile.positionEpsilon()
                && Math.abs(state.velocity) <= profile.velocityEpsilon();
    }

    /**
     * Classic Apple UIScrollView rubber-band resistance:
     * f(d, D) = (1 - 1 / ((|d| * c / D) + 1)) * D * sign(d)
     */
    static float rubberBand(float offset, float dimension) {
        return rubberBand(offset, dimension, RUBBER_BAND_COEFFICIENT);
    }

    static float rubberBand(float offset, float dimension, float coefficient) {
        if (offset == 0f || dimension <= 0f || coefficient <= 0f) return 0f;
        float abs = Math.abs(offset);
        float damped = (1f - (1f / ((abs * coefficient / dimension) + 1f))) * dimension;
        return Math.copySign(damped, offset);
    }

    /**
     * Projects where an inertial drag would naturally come to rest given current position and velocity.
     */
    static float project(float position, float velocityPxPerSec) {
        float velocityPerMs = velocityPxPerSec / 1000f;
        float projectedDelta = (velocityPerMs * DECELERATION_RATE) / (1f - DECELERATION_RATE);
        return position + projectedDelta * 0.40f;
    }

    /**
     * Decides swipe commit direction (-1 = previous, 0 = snap back, +1 = next) using
     * both real-time drag distance and velocity-projected momentum.
     */
    static int resolveSwipeDirection(float translationX, float velocityPxPerSec, float pageWidth,
                                     boolean canGoPrevious, boolean canGoNext) {
        if (pageWidth <= 0f) return 0;
        float projected = project(translationX, velocityPxPerSec);
        float commitDistance = pageWidth * 0.34f;
        float flickVelocity = 620f;

        boolean wantPrev = (translationX > commitDistance && velocityPxPerSec >= -220f)
                || (projected > pageWidth * 0.36f && velocityPxPerSec > flickVelocity);
        boolean wantNext = (translationX < -commitDistance && velocityPxPerSec <= 220f)
                || (projected < -pageWidth * 0.36f && velocityPxPerSec < -flickVelocity);

        if (wantPrev && canGoPrevious) return -1;
        if (wantNext && canGoNext) return 1;
        return 0;
    }
}
