package com.ssm.app;

import android.animation.Animator;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import static com.ssm.app.LedgerUi.*;

final class SsmWelcome {
    private SsmWelcome() {}

    static ScrollView create(Context context, LedgerUi ui, Runnable onContinue) {
        ScrollView screen = new ScrollView(context);
        screen.setFillViewport(true);
        screen.setVerticalScrollBarEnabled(false);
        screen.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xff14111c, 0xff221a35, 0xff442f78}));

        LinearLayout content = ui.column();
        content.setPadding(ui.dp(26), ui.dp(18), ui.dp(26), ui.dp(28));
        screen.addView(content, new ScrollView.LayoutParams(-1, -2));

        FrameLayout illustration = new FrameLayout(context);
        illustration.setMinimumHeight(ui.dp(280));
        OrbitalRings rings = new OrbitalRings(context);
        illustration.addView(rings, new FrameLayout.LayoutParams(-1, -1));

        // Floating center emblem + cute peeking SsmBuddy companion
        FrameLayout emblemGroup = new FrameLayout(context);
        ImageView icon = new ImageView(context);
        icon.setImageResource(R.drawable.ic_ssm_app);
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        emblemGroup.addView(icon, new FrameLayout.LayoutParams(ui.dp(132), ui.dp(132), Gravity.CENTER));

        SsmGraphics.SsmBuddy buddy = new SsmGraphics.SsmBuddy(context, SsmGraphics.Mood.HERO);
        FrameLayout.LayoutParams buddyParams = new FrameLayout.LayoutParams(ui.dp(56), ui.dp(56), Gravity.BOTTOM | Gravity.END);
        buddyParams.bottomMargin = ui.dp(10);
        buddyParams.setMarginEnd(ui.dp(6));
        emblemGroup.addView(buddy, buddyParams);

        illustration.addView(emblemGroup, new FrameLayout.LayoutParams(ui.dp(188), ui.dp(188), Gravity.CENTER));
        content.addView(illustration, new LinearLayout.LayoutParams(-1, ui.dp(280), 1f));

        // Editorial badge pill
        LinearLayout tagRow = ui.row();
        TextView wordmark = ui.text("씀 · SSEUM", 12, BRAND_DARK, true);
        wordmark.setLetterSpacing(0.06f);
        wordmark.setPadding(ui.dp(12), ui.dp(5), ui.dp(12), ui.dp(5));
        wordmark.setBackground(ui.shape(LIME, 99, 0));
        tagRow.addView(wordmark);
        ui.add(content, tagRow, 8);

        TextView heading = ui.text("한눈에 보이는\n나의 소비", 42, SURFACE, true);
        heading.setLetterSpacing(-0.05f);
        heading.setLineSpacing(0, 0.98f);
        heading.setAccessibilityHeading(true);
        ui.add(content, heading, 14);

        TextView description = ui.text("결제 알림부터 월간 소비까지 가볍고 또렷하게 정리해요.", 15, HERO_MUTED, false);
        description.setLineSpacing(0, 1.22f);
        ui.add(content, description, 10);

        Button enter = ui.button("가계부 열기", false, v -> {
            SsmHaptics.confirm(v);
            onContinue.run();
        });
        enter.setId(R.id.welcome_continue);
        enter.setTextColor(BRAND_DARK);
        enter.setTextSize(15);
        enter.setBackground(ui.ripple(LIME, 20, 0));
        enter.setMinHeight(ui.dp(58));
        enter.setMinimumHeight(ui.dp(58));
        SsmHaptics.attachSpringPress(enter, 0.965f);
        ui.add(content, enter, 24);

        // Sleek 3-second countdown progress track
        FrameLayout progressTrack = new FrameLayout(context);
        progressTrack.setBackground(ui.shape(0x28ffffff, 99, 0));
        View progressBar = new View(context);
        progressBar.setBackground(ui.shape(LIME, 99, 0));
        progressTrack.addView(progressBar, new FrameLayout.LayoutParams(-1, ui.dp(3)));
        LinearLayout.LayoutParams trackParams = new LinearLayout.LayoutParams(ui.dp(116), ui.dp(3));
        trackParams.gravity = Gravity.CENTER_HORIZONTAL;
        trackParams.topMargin = ui.dp(16);
        content.addView(progressTrack, trackParams);

        TextView countdown = ui.text("3초 후 리더보드로 이동합니다", 12, HERO_MUTED, false);
        countdown.setGravity(Gravity.CENTER);
        ui.add(content, countdown, 8);

        if (ValueAnimator.areAnimatorsEnabled()) {
            DecelerateInterpolator easeOut = new DecelerateInterpolator(1.8f);

            // Subtle elastic reveal + gentle floating motion for the emblem group
            emblemGroup.setScaleX(0.86f);
            emblemGroup.setScaleY(0.86f);
            emblemGroup.setAlpha(0f);
            emblemGroup.animate().scaleX(1f).scaleY(1f).alpha(1f)
                    .setDuration(480L).setInterpolator(easeOut).start();

            ObjectAnimator floatBob = ObjectAnimator.ofFloat(emblemGroup, View.TRANSLATION_Y, 0f, -ui.dp(7), 0f);
            floatBob.setDuration(2400L);
            floatBob.setRepeatCount(ValueAnimator.INFINITE);
            floatBob.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());

            // Staggered text entrance (keeps CTA clickable immediately)
            staggerIn(tagRow, ui.dp(10), 60L, easeOut);
            staggerIn(heading, ui.dp(16), 120L, easeOut);
            staggerIn(description, ui.dp(14), 190L, easeOut);

            // Smooth 3-second progress fill
            progressBar.setPivotX(0f);
            progressBar.setScaleX(0.05f);
            ObjectAnimator barFill = ObjectAnimator.ofFloat(progressBar, View.SCALE_X, 0.05f, 1f);
            barFill.setDuration(2900L);
            barFill.setInterpolator(new LinearInterpolator());

            screen.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                @Override public void onViewAttachedToWindow(View v) {
                    floatBob.start();
                    barFill.start();
                }

                @Override public void onViewDetachedFromWindow(View v) {
                    cancelQuietly(floatBob);
                    cancelQuietly(barFill);
                }
            });
        }
        attachSwipeUpPhysics(screen, content, onContinue);
        return screen;
    }

    /** Interactive iOS-style swipe-up-to-enter with downward rubber-band and mid-flight spring interruption. */
    @SuppressLint("ClickableViewAccessibility")
    private static void attachSwipeUpPhysics(ScrollView screen, LinearLayout content, Runnable onContinue) {
        int touchSlop = ViewConfiguration.get(screen.getContext()).getScaledTouchSlop();
        SpringAnimator spring = new SpringAnimator(SpringPhysics.RUBBER_REBOUND, ty -> {
            content.setTranslationY(ty);
            if (ValueAnimator.areAnimatorsEnabled()) {
                float h = Math.max(400f, screen.getHeight());
                float upProgress = Math.max(0f, Math.min(1f, -ty / (h * 0.45f)));
                content.setAlpha(1f - 0.25f * upProgress);
                float scale = 1f - 0.03f * upProgress;
                content.setScaleX(scale);
                content.setScaleY(scale);
            }
        });
        final float[] downY = new float[1];
        final float[] startOffset = new float[1];
        final boolean[] dragging = new boolean[1];
        final boolean[] crossed = new boolean[1];
        final VelocityTracker[] tracker = new VelocityTracker[1];

        screen.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) {}
            @Override public void onViewDetachedFromWindow(View v) {
                spring.cancel();
                if (tracker[0] != null) {
                    tracker[0].recycle();
                    tracker[0] = null;
                }
            }
        });

        screen.setOnTouchListener((v, event) -> {
            if (tracker[0] == null) tracker[0] = VelocityTracker.obtain();
            tracker[0].addMovement(event);
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN -> {
                    downY[0] = event.getRawY();
                    dragging[0] = false;
                    crossed[0] = false;
                    if (spring.isRunning()) {
                        spring.interrupt();
                        startOffset[0] = spring.value();
                    } else {
                        startOffset[0] = 0f;
                    }
                    return false;
                }
                case MotionEvent.ACTION_MOVE -> {
                    float rawDy = startOffset[0] + (event.getRawY() - downY[0]);
                    if (!dragging[0] && Math.abs(rawDy) > touchSlop) dragging[0] = true;
                    if (!dragging[0]) return false;
                    float h = Math.max(400f, screen.getHeight());
                    float mapped = rawDy > 0f
                            ? (ValueAnimator.areAnimatorsEnabled() ? SpringPhysics.rubberBand(rawDy, h * 0.30f) : 0f)
                            : rawDy;
                    boolean nowCrossed = mapped < -h * 0.16f;
                    if (nowCrossed != crossed[0]) {
                        crossed[0] = nowCrossed;
                        SsmHaptics.tick(screen);
                    }
                    spring.setImmediate(mapped);
                    return true;
                }
                case MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    float vy = 0f;
                    if (tracker[0] != null) {
                        tracker[0].computeCurrentVelocity(1000, 5000f);
                        vy = tracker[0].getYVelocity();
                        tracker[0].recycle();
                        tracker[0] = null;
                    }
                    if (dragging[0]) {
                        dragging[0] = false;
                        float h = Math.max(400f, screen.getHeight());
                        boolean commit = event.getActionMasked() == MotionEvent.ACTION_UP
                                && (spring.value() < -h * 0.16f || (vy < -900f && spring.value() < -touchSlop));
                        if (commit) {
                            SsmHaptics.confirm(screen);
                            spring.cancel();
                            onContinue.run();
                        } else {
                            spring.animateTo(0f, vy * 0.3f);
                        }
                        return true;
                    }
                    return false;
                }
                default -> {
                    return false;
                }
            }
        });
    }

    private static void staggerIn(View view, float offsetY, long delay, DecelerateInterpolator interpolator) {
        view.setAlpha(0f);
        view.setTranslationY(offsetY);
        view.animate().alpha(1f).translationY(0f).setStartDelay(delay)
                .setDuration(400L).setInterpolator(interpolator).start();
    }

    private static void cancelQuietly(Animator animator) {
        if (animator != null && animator.isRunning()) animator.cancel();
    }

    private static final class OrbitalRings extends View {
        private static final float[] RING_RADII = {0.54f, 0.74f, 0.94f};
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float phase;
        private ValueAnimator orbit;

        OrbitalRings(Context context) {
            super(context);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            if (ValueAnimator.areAnimatorsEnabled()) {
                orbit = ValueAnimator.ofFloat(0f, (float) (Math.PI * 2.0));
                orbit.setDuration(9000L);
                orbit.setRepeatCount(ValueAnimator.INFINITE);
                orbit.setInterpolator(new LinearInterpolator());
                orbit.addUpdateListener(anim -> {
                    phase = (float) anim.getAnimatedValue();
                    invalidate();
                });
                orbit.start();
            }
        }

        @Override protected void onDetachedFromWindow() {
            if (orbit != null) {
                orbit.cancel();
                orbit = null;
            }
            super.onDetachedFromWindow();
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float unit = Math.min(getWidth(), getHeight()) / 2f;
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float pulse = 1f + 0.022f * (float) Math.sin(phase * 2f);

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.4f);
            for (int i = 0; i < RING_RADII.length; i++) {
                paint.setColor(i == 0 ? 0x55d8ccff : (i == 1 ? 0x38d8ccff : 0x22c9e84b));
                canvas.drawCircle(cx, cy, unit * RING_RADII[i] * (i == 1 ? pulse : 1f), paint);
            }

            // Orbiting lime accent star dot
            double a1 = -0.32 + phase;
            float x1 = cx + (float) Math.cos(a1) * unit * RING_RADII[1];
            float y1 = cy + (float) Math.sin(a1) * unit * RING_RADII[1];
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0x40c9e84b);
            canvas.drawCircle(x1, y1, unit * 0.068f, paint);
            paint.setColor(LIME);
            canvas.drawCircle(x1, y1, unit * 0.034f, paint);

            // Counter-orbiting soft lavender dot
            double a2 = 2.25 - phase * 0.7;
            float x2 = cx + (float) Math.cos(a2) * unit * RING_RADII[2];
            float y2 = cy + (float) Math.sin(a2) * unit * RING_RADII[2];
            paint.setColor(0xffd9c9ff);
            canvas.drawCircle(x2, y2, unit * 0.026f, paint);

            // Inner faint pearl dot
            double a3 = 4.1 + phase * 1.25;
            float x3 = cx + (float) Math.cos(a3) * unit * RING_RADII[0];
            float y3 = cy + (float) Math.sin(a3) * unit * RING_RADII[0];
            paint.setColor(0x99ffffff);
            canvas.drawCircle(x3, y3, unit * 0.018f, paint);
        }
    }
}
