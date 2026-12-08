package com.ssm.app;

import android.animation.ValueAnimator;
import android.view.Choreographer;

import java.util.function.Consumer;

/**
 * Display-refresh-synchronized (60Hz/90Hz/120Hz) spring driver backed by Choreographer.
 * Supports immediate mid-flight interruption, velocity handoff, and reduced-motion accessibility.
 */
final class SpringAnimator {
    interface FloatConsumer {
        void accept(float value);
    }

    private final SpringPhysics.State state = new SpringPhysics.State(0f, 0f);
    private final FloatConsumer onUpdate;
    private Runnable onSettled;
    private SpringPhysics.Profile profile;
    private float target;
    private boolean running;
    private long lastFrameNanos;
    private Choreographer.FrameCallback frameCallback;

    SpringAnimator(SpringPhysics.Profile profile, FloatConsumer onUpdate) {
        this.profile = profile;
        this.onUpdate = onUpdate;
    }

    float value() { return state.value; }
    float velocity() { return state.velocity; }
    boolean isRunning() { return running; }

    void setProfile(SpringPhysics.Profile profile) {
        this.profile = profile;
    }

    void setImmediate(float value) {
        cancel();
        state.value = value;
        state.velocity = 0f;
        target = value;
        onUpdate.accept(value);
    }

    /** Stops the active spring in-place while retaining its current position and velocity. */
    void interrupt() {
        if (!running) return;
        running = false;
        onSettled = null;
        if (frameCallback != null) {
            Choreographer.getInstance().removeFrameCallback(frameCallback);
            frameCallback = null;
        }
    }

    void cancel() {
        interrupt();
        state.velocity = 0f;
    }

    void animateTo(float targetValue, float initialVelocity) {
        animateTo(targetValue, initialVelocity, null);
    }

    void animateTo(float targetValue, float initialVelocity, Runnable settledCallback) {
        interrupt();
        this.target = targetValue;
        this.state.velocity = initialVelocity;
        this.onSettled = settledCallback;

        if (!ValueAnimator.areAnimatorsEnabled() || SpringPhysics.isSettled(state, targetValue, profile)) {
            state.value = targetValue;
            state.velocity = 0f;
            onUpdate.accept(targetValue);
            Runnable done = onSettled;
            onSettled = null;
            if (done != null) done.run();
            return;
        }

        running = true;
        lastFrameNanos = 0L;
        frameCallback = frameTimeNanos -> {
            if (!running) return;
            float dt = lastFrameNanos == 0L ? (1f / 120f) : (frameTimeNanos - lastFrameNanos) / 1_000_000_000f;
            lastFrameNanos = frameTimeNanos;
            boolean settled = SpringPhysics.step(state, target, profile, dt);
            onUpdate.accept(state.value);
            if (settled) {
                running = false;
                frameCallback = null;
                Runnable done = onSettled;
                onSettled = null;
                if (done != null) done.run();
            } else {
                Choreographer.getInstance().postFrameCallback(frameCallback);
            }
        };
        Choreographer.getInstance().postFrameCallback(frameCallback);
    }

    /** Convenience helper for one-shot spring transitions from a start offset to 0. */
    static SpringAnimator runOnce(float startValue, float targetValue, float velocity,
                                  SpringPhysics.Profile profile, FloatConsumer onUpdate,
                                  Consumer<SpringAnimator> register) {
        SpringAnimator animator = new SpringAnimator(profile, onUpdate);
        animator.setImmediate(startValue);
        if (register != null) register.accept(animator);
        animator.animateTo(targetValue, velocity);
        return animator;
    }
}
