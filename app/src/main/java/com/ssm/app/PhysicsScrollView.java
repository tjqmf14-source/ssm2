package com.ssm.app;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.ScrollView;

/**
 * ScrollView with iOS-style rubber-band overscroll physics, Choreographer spring rebound,
 * mid-flight touch interruption, and boundary haptic cues.
 */
final class PhysicsScrollView extends ScrollView {
    private final int touchSlop;
    private final SpringAnimator rebound;
    private VelocityTracker velocityTracker;
    private float lastY;
    private float rawOverscroll;
    private boolean overscrolling;
    private boolean boundaryHapticFired;

    PhysicsScrollView(Context context) {
        super(context);
        setOverScrollMode(OVER_SCROLL_NEVER);
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        rebound = new SpringAnimator(SpringPhysics.RUBBER_REBOUND, this::applyTranslation);
    }

    void resetOverscroll() {
        rawOverscroll = 0f;
        overscrolling = false;
        boundaryHapticFired = false;
        rebound.setImmediate(0f);
    }

    private void applyTranslation(float translationY) {
        View child = getChildCount() > 0 ? getChildAt(0) : null;
        if (child != null) child.setTranslationY(translationY);
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            lastY = event.getRawY();
            boundaryHapticFired = false;
            if (rebound.isRunning()) {
                rebound.interrupt();
                rawOverscroll = rebound.value() / SpringPhysics.RUBBER_BAND_COEFFICIENT;
            }
        }
        return super.onInterceptTouchEvent(event);
    }

    @Override @SuppressLint("ClickableViewAccessibility")
    public boolean onTouchEvent(MotionEvent event) {
        if (!ValueAnimator.areAnimatorsEnabled() || getChildCount() == 0) {
            return super.onTouchEvent(event);
        }
        if (velocityTracker == null) velocityTracker = VelocityTracker.obtain();
        velocityTracker.addMovement(event);

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN -> {
                lastY = event.getRawY();
                boundaryHapticFired = false;
                if (rebound.isRunning()) {
                    rebound.interrupt();
                    rawOverscroll = rebound.value() / SpringPhysics.RUBBER_BAND_COEFFICIENT;
                    overscrolling = Math.abs(rebound.value()) > 1f;
                }
                return super.onTouchEvent(event);
            }
            case MotionEvent.ACTION_MOVE -> {
                float currentY = event.getRawY();
                float dy = currentY - lastY;
                lastY = currentY;

                boolean atTop = !canScrollVertically(-1);
                boolean atBottom = !canScrollVertically(1);

                if (overscrolling) {
                    rawOverscroll += dy;
                    if ((rawOverscroll > 0f && !atTop) || (rawOverscroll < 0f && !atBottom)
                            || (Math.signum(rawOverscroll) != Math.signum(rebound.value()) && Math.abs(rebound.value()) > 1f)) {
                        overscrolling = false;
                        rawOverscroll = 0f;
                        rebound.setImmediate(0f);
                        return super.onTouchEvent(event);
                    }
                    float maxDim = Math.max(240f, getHeight() * 0.55f);
                    rebound.setImmediate(SpringPhysics.rubberBand(rawOverscroll, maxDim));
                    return true;
                }

                if ((atTop && dy > 0f) || (atBottom && dy < 0f)) {
                    rawOverscroll += dy;
                    if (Math.abs(rawOverscroll) > touchSlop * 0.25f) {
                        overscrolling = true;
                        if (!boundaryHapticFired) {
                            boundaryHapticFired = true;
                            SsmHaptics.boundary(this);
                        }
                        float maxDim = Math.max(240f, getHeight() * 0.55f);
                        rebound.setImmediate(SpringPhysics.rubberBand(rawOverscroll, maxDim));
                        return true;
                    }
                } else {
                    rawOverscroll = 0f;
                }
                return super.onTouchEvent(event);
            }
            case MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                float vy = 0f;
                if (velocityTracker != null) {
                    velocityTracker.computeCurrentVelocity(1000, 4500f);
                    vy = velocityTracker.getYVelocity();
                    velocityTracker.recycle();
                    velocityTracker = null;
                }
                if (overscrolling || Math.abs(rebound.value()) > 0.5f) {
                    overscrolling = false;
                    rawOverscroll = 0f;
                    rebound.animateTo(0f, vy * 0.22f);
                    super.onTouchEvent(MotionEvent.obtain(event.getDownTime(), event.getEventTime(),
                            MotionEvent.ACTION_CANCEL, event.getX(), event.getY(), 0));
                    return true;
                }
                return super.onTouchEvent(event);
            }
            default -> {
                return super.onTouchEvent(event);
            }
        }
    }

    @Override protected void onDetachedFromWindow() {
        rebound.cancel();
        if (velocityTracker != null) {
            velocityTracker.recycle();
            velocityTracker = null;
        }
        super.onDetachedFromWindow();
    }
}
