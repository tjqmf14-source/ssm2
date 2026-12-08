package com.ssm.app;

import android.annotation.SuppressLint;
import android.os.Build;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

/** Precision haptic cues and zero-delay tactile spring press feedback. */
final class SsmHaptics {
    private SsmHaptics() {}

    private static boolean enabled(View view) {
        if (view == null || view.getContext() == null) return false;
        return view.getContext().getSharedPreferences("visual_preferences", android.content.Context.MODE_PRIVATE)
                .getBoolean("haptic_enabled", true);
    }

    static void tick(View view) {
        if (!enabled(view)) return;
        int constant = Build.VERSION.SDK_INT >= 34
                ? HapticFeedbackConstants.SEGMENT_TICK
                : HapticFeedbackConstants.CLOCK_TICK;
        view.performHapticFeedback(constant);
    }

    static void confirm(View view) {
        if (!enabled(view)) return;
        int constant = Build.VERSION.SDK_INT >= 30
                ? HapticFeedbackConstants.CONFIRM
                : HapticFeedbackConstants.KEYBOARD_TAP;
        view.performHapticFeedback(constant);
    }

    static void boundary(View view) {
        if (!enabled(view)) return;
        int constant = Build.VERSION.SDK_INT >= 34
                ? HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
                : HapticFeedbackConstants.TEXT_HANDLE_MOVE;
        view.performHapticFeedback(constant);
    }

    /**
     * Adds crisp spring scale feedback on touch without delaying click dispatch or blocking scroll.
     */
    @SuppressLint("ClickableViewAccessibility") // Intentionally returns false to preserve clicks & accessibility.
    static void attachSpringPress(View view, float pressedScale) {
        if (view == null) return;
        SpringAnimator scaleSpring = new SpringAnimator(SpringPhysics.TACTILE_PRESS, value -> {
            view.setScaleX(value);
            view.setScaleY(value);
        });
        scaleSpring.setImmediate(1f);

        view.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) {}
            @Override public void onViewDetachedFromWindow(View v) { scaleSpring.cancel(); }
        });

        view.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN -> scaleSpring.animateTo(pressedScale, -0.4f);
                case MotionEvent.ACTION_UP -> scaleSpring.animateTo(1f, 0.55f);
                case MotionEvent.ACTION_CANCEL -> scaleSpring.animateTo(1f, 0.25f);
                default -> { }
            }
            return false; // Never consume: preserves click, ripple, scroll, and accessibility.
        });
    }
}
