package com.ssm.app;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;

/**
 * Full-screen gesture-driven horizontal swipe container with 1:1 finger tracking,
 * iOS rubber-band boundary resistance, velocity projection, mid-flight interruption,
 * and Choreographer-driven spring snapping across main ledger pages.
 */
final class SwipePagerLayout extends FrameLayout {
    interface Listener {
        boolean isSwipeEnabled();
        boolean canSwipePrevious();
        boolean canSwipeNext();
        void onSwipeProgress(float progress);
        void onCommitSwipe(int direction, float velocityPxPerSec);
    }

    private final int touchSlop;
    private final SpringAnimator spring;
    private Listener listener;
    private VelocityTracker velocityTracker;
    private float downX;
    private float downY;
    private float startOffset;
    private boolean dragging;
    private boolean commitThresholdCrossed;
    private boolean boundaryHapticFired;

    SwipePagerLayout(Context context) {
        super(context);
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        spring = new SpringAnimator(SpringPhysics.SNAPPY_SNAP, this::applyTranslation);
    }

    void setListener(Listener listener) {
        this.listener = listener;
    }

    /** Springs the newly rendered page into resting position carrying directional momentum. */
    void animatePageEntrance(int direction, float carryVelocityPxPerSec) {
        if (!ValueAnimator.areAnimatorsEnabled() || direction == 0) {
            spring.setImmediate(0f);
            return;
        }
        float width = Math.max(320f, getWidth());
        // direction > 0 means moving to next tab (incoming page arrives from right -> +offset to 0).
        float start = direction > 0 ? width * 0.22f : -width * 0.22f;
        float clampedVelocity = Math.max(-3200f, Math.min(3200f, carryVelocityPxPerSec * 0.35f));
        spring.setProfile(SpringPhysics.PAGE_TRANSITION);
        spring.setImmediate(start);
        spring.animateTo(0f, clampedVelocity);
    }

    void cancelMotion() {
        spring.cancel();
        applyTranslation(0f);
    }

    private View contentChild() {
        return getChildCount() > 0 ? getChildAt(0) : null;
    }

    private void applyTranslation(float tx) {
        View child = contentChild();
        float width = Math.max(1f, getWidth());
        float progress = Math.max(-1f, Math.min(1f, tx / width));
        if (child != null) {
            child.setTranslationX(tx);
            if (ValueAnimator.areAnimatorsEnabled()) {
                float abs = Math.abs(progress);
                float scale = 1f - 0.022f * abs;
                child.setScaleX(scale);
                child.setScaleY(scale);
                child.setAlpha(1f - 0.14f * abs);
            } else {
                child.setScaleX(1f);
                child.setScaleY(1f);
                child.setAlpha(1f);
            }
        }
        if (listener != null) listener.onSwipeProgress(progress);
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent event) {
        if (listener == null || !listener.isSwipeEnabled()) return false;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN -> {
                downX = event.getX();
                downY = event.getY();
                dragging = false;
                commitThresholdCrossed = false;
                boundaryHapticFired = false;
                if (spring.isRunning()) {
                    spring.interrupt();
                    startOffset = spring.value();
                } else {
                    startOffset = 0f;
                }
                resetVelocity();
                velocityTracker.addMovement(event);
                return false;
            }
            case MotionEvent.ACTION_MOVE -> {
                if (velocityTracker != null) velocityTracker.addMovement(event);
                float dx = event.getX() - downX;
                float dy = event.getY() - downY;
                if (Math.abs(dx) > touchSlop && Math.abs(dx) > Math.abs(dy) * 1.25f) {
                    dragging = true;
                    downX = event.getX();
                    if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                    return true;
                }
                return false;
            }
            case MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                recycleVelocity();
                if (!dragging && Math.abs(spring.value()) > 0.5f) {
                    spring.setProfile(SpringPhysics.SNAPPY_SNAP);
                    spring.animateTo(0f, 0f);
                }
                return false;
            }
            default -> {
                return false;
            }
        }
    }

    @Override @SuppressLint("ClickableViewAccessibility")
    public boolean onTouchEvent(MotionEvent event) {
        if (listener == null || !listener.isSwipeEnabled()) return false;
        if (velocityTracker == null) velocityTracker = VelocityTracker.obtain();
        velocityTracker.addMovement(event);

        float width = Math.max(320f, getWidth());
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_MOVE -> {
                float rawDx = startOffset + (event.getX() - downX);
                boolean canPrev = listener.canSwipePrevious();
                boolean canNext = listener.canSwipeNext();
                boolean atBlockedEdge = (rawDx > 0f && !canPrev) || (rawDx < 0f && !canNext);

                float mapped;
                if (atBlockedEdge) {
                    mapped = ValueAnimator.areAnimatorsEnabled()
                            ? SpringPhysics.rubberBand(rawDx, width * 0.42f) : 0f;
                    if (!boundaryHapticFired && Math.abs(rawDx) > touchSlop) {
                        boundaryHapticFired = true;
                        SsmHaptics.boundary(this);
                    }
                    commitThresholdCrossed = false;
                } else {
                    mapped = rawDx;
                    boundaryHapticFired = false;
                    boolean crossed = Math.abs(mapped) >= width * 0.34f;
                    if (crossed != commitThresholdCrossed) {
                        commitThresholdCrossed = crossed;
                        SsmHaptics.tick(this);
                    }
                }
                spring.setImmediate(mapped);
                return true;
            }
            case MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                dragging = false;
                float vx = 0f;
                if (velocityTracker != null) {
                    velocityTracker.computeCurrentVelocity(1000, 6000f);
                    vx = velocityTracker.getXVelocity();
                    recycleVelocity();
                }
                float current = spring.value();
                int direction = event.getActionMasked() == MotionEvent.ACTION_CANCEL
                        ? 0
                        : SpringPhysics.resolveSwipeDirection(
                                current, vx, width, listener.canSwipePrevious(), listener.canSwipeNext());

                if (direction != 0) {
                    SsmHaptics.confirm(this);
                    listener.onCommitSwipe(direction, vx);
                } else {
                    boolean wasEdge = (current > 0f && !listener.canSwipePrevious())
                            || (current < 0f && !listener.canSwipeNext());
                    spring.setProfile(wasEdge ? SpringPhysics.RUBBER_REBOUND : SpringPhysics.SNAPPY_SNAP);
                    spring.animateTo(0f, vx * 0.35f);
                }
                return true;
            }
            default -> {
                return true;
            }
        }
    }

    private void resetVelocity() {
        if (velocityTracker == null) velocityTracker = VelocityTracker.obtain();
        else velocityTracker.clear();
    }

    private void recycleVelocity() {
        if (velocityTracker != null) {
            velocityTracker.recycle();
            velocityTracker = null;
        }
    }

    @Override protected void onDetachedFromWindow() {
        spring.cancel();
        recycleVelocity();
        super.onDetachedFromWindow();
    }
}
