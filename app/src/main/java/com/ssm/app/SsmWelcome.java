package com.ssm.app;

import android.animation.Animator;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.view.Choreographer;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import static com.ssm.app.LedgerUi.*;

/** SSM 3.0 pixel-art welcome screen starring animated 24x24 "씀냥이" on a mountain trail. */
final class SsmWelcome {
    private SsmWelcome() {}

    static ScrollView create(Context context, LedgerUi ui, Runnable onContinue) {
        ScrollView screen = new ScrollView(context);
        screen.setFillViewport(true);
        screen.setVerticalScrollBarEnabled(false);
        screen.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xff203028, 0xff2b4738, 0xff365b46}));

        LinearLayout content = ui.column();
        content.setPadding(ui.dp(26), ui.dp(18), ui.dp(26), ui.dp(28));
        screen.addView(content, new ScrollView.LayoutParams(-1, -2));

        WelcomeStage stage = new WelcomeStage(context);
        stage.setMinimumHeight(ui.dp(270));
        content.addView(stage, new LinearLayout.LayoutParams(-1, ui.dp(270), 1f));

        LinearLayout tagRow = ui.row();
        TextView wordmark = ui.pixelLabel("씀 3.0 · 치즈냥이의 소비 산행", 11, BRAND_DARK);
        wordmark.setPadding(ui.dp(12), ui.dp(6), ui.dp(12), ui.dp(6));
        wordmark.setBackground(ui.shape(GOLD, 99, 0));
        tagRow.addView(wordmark);
        ui.add(content, tagRow, 8);

        TextView heading = ui.text("아낄수록 가벼워지는\n발걸음.", 36, PAPER, true);
        heading.setLetterSpacing(-0.045f);
        heading.setLineSpacing(0, 1.04f);
        heading.setAccessibilityHeading(true);
        ui.add(content, heading, 14);

        TextView description = ui.text("실제 지출이 산맥이 되고, 치즈냥이 씀냥이가 함께 여행해요.", 15, HERO_MUTED, false);
        description.setLineSpacing(0, 1.24f);
        ui.add(content, description, 10);

        Button enter = ui.button("가계부 열기", false, v -> {
            SsmHaptics.confirm(v);
            onContinue.run();
        });
        enter.setId(R.id.welcome_continue);
        enter.setTextColor(BRAND_DARK);
        enter.setTextSize(15);
        enter.setBackground(ui.ripple(LIME, 18, 0));
        enter.setMinHeight(ui.dp(58));
        enter.setMinimumHeight(ui.dp(58));
        SsmHaptics.attachSpringPress(enter, 0.965f);
        ui.add(content, enter, 24);

        FrameLayout progressTrack = new FrameLayout(context);
        progressTrack.setBackground(ui.shape(0x28ffffff, 99, 0));
        View progressBar = new View(context);
        progressBar.setBackground(ui.shape(GOLD, 99, 0));
        progressTrack.addView(progressBar, new FrameLayout.LayoutParams(-1, ui.dp(3)));
        LinearLayout.LayoutParams trackParams = new LinearLayout.LayoutParams(ui.dp(120), ui.dp(3));
        trackParams.gravity = Gravity.CENTER_HORIZONTAL;
        trackParams.topMargin = ui.dp(16);
        content.addView(progressTrack, trackParams);

        TextView countdown = ui.text("3초 후 산행 홈으로 이동합니다", 12, HERO_MUTED, false);
        countdown.setGravity(Gravity.CENTER);
        ui.add(content, countdown, 8);

        if (ValueAnimator.areAnimatorsEnabled()) {
            DecelerateInterpolator easeOut = new DecelerateInterpolator(1.8f);
            staggerIn(tagRow, ui.dp(10), 60L, easeOut);
            staggerIn(heading, ui.dp(16), 120L, easeOut);
            staggerIn(description, ui.dp(14), 190L, easeOut);

            progressBar.setPivotX(0f);
            progressBar.setScaleX(0.05f);
            ObjectAnimator barFill = ObjectAnimator.ofFloat(progressBar, View.SCALE_X, 0.05f, 1f);
            barFill.setDuration(2900L);
            barFill.setInterpolator(new LinearInterpolator());

            screen.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                @Override public void onViewAttachedToWindow(View v) { barFill.start(); }
                @Override public void onViewDetachedFromWindow(View v) { cancelQuietly(barFill); }
            });
        }
        attachSwipeUpPhysics(screen, content, onContinue);
        return screen;
    }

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
                default -> { return false; }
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

    /** Crisp 8-bit pixel diorama of 씀냥이 hiking across a stepped mountain ridge with floating clouds & stars. */
    private static final class WelcomeStage extends View {
        private final Paint pixelPaint = PixelCatSprites.pixelPaint();
        private final Paint fillPaint = new Paint();
        private float timeSec;
        private long lastNanos;
        private boolean running;
        private Choreographer.FrameCallback callback;

        WelcomeStage(Context context) {
            super(context);
            fillPaint.setAntiAlias(false);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            if (ValueAnimator.areAnimatorsEnabled() && !running) {
                running = true;
                lastNanos = 0L;
                callback = nanos -> {
                    if (!running) return;
                    float dt = lastNanos == 0L ? (1f / 60f) : Math.min(0.05f, (nanos - lastNanos) / 1_000_000_000f);
                    lastNanos = nanos;
                    timeSec += dt;
                    invalidate();
                    Choreographer.getInstance().postFrameCallback(callback);
                };
                Choreographer.getInstance().postFrameCallback(callback);
            }
        }

        @Override protected void onDetachedFromWindow() {
            running = false;
            if (callback != null) {
                Choreographer.getInstance().removeFrameCallback(callback);
                callback = null;
            }
            super.onDetachedFromWindow();
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;

            int px = Math.max(3, Math.round(getResources().getDisplayMetrics().density * 2.5f));
            // Twinkling stars
            fillPaint.setColor(0x99f5f0df);
            for (int i = 0; i < 10; i++) {
                int x = Math.round(((i * 71 + 17) % 92 + 4) / 100f * w);
                int y = Math.round(((i * 39 + 13) % 45 + 6) / 100f * h);
                if (((int) (timeSec * 3f + i)) % 3 != 0) canvas.drawRect(x, y, x + px, y + px, fillPaint);
            }

            // Warm pixel moon/sun
            int sunX = Math.round(w * 0.78f);
            int sunY = Math.round(h * 0.24f);
            fillPaint.setColor(GOLD);
            canvas.drawRect(sunX - px * 4, sunY - px * 4, sunX + px * 4, sunY + px * 4, fillPaint);

            // Pixel stepped mountain platform under 씀냥이
            int hillTop = Math.round(h * 0.68f);
            int step = px * 2;
            for (int x = 0; x < w; x += step) {
                float nx = (float) x / w;
                float curve = (float) Math.sin(nx * Math.PI) * h * 0.16f;
                int y = Math.round((hillTop - curve + h * 0.08f) / px) * px;
                fillPaint.setColor(0xffa9c29a);
                canvas.drawRect(x, y, x + step, y + px * 2, fillPaint);
                fillPaint.setColor(0xff78945c);
                canvas.drawRect(x, y + px * 2, x + step, y + px * 5, fillPaint);
                fillPaint.setColor(0xff524234);
                canvas.drawRect(x, y + px * 5, x + step, h, fillPaint);
            }

            // Large prominent chubby loaf pixel 씀냥이 bouncing joyfully!
            int catScale = Math.max(4, Math.round(getResources().getDisplayMetrics().density * 4.8f));
            int frame = ((int) (timeSec * 4.2f)) % 2;
            PixelCatSprites.Pose pose = frame == 0 ? PixelCatSprites.Pose.HAPPY_0 : PixelCatSprites.Pose.HAPPY_1;
            Bitmap cat = PixelCatSprites.cat(pose, "", "", "");
            int hop = ValueAnimator.areAnimatorsEnabled()
                    ? Math.round((float) Math.abs(Math.sin(timeSec * 5.2f)) * px * 2.2f) : 0;

            float groundY = Math.round((hillTop - h * 0.08f) / px) * px;
            float left = (w - cat.getWidth() * catScale) / 2f;
            float top = groundY - (PixelCatSprites.FOOT_BASELINE_Y * catScale) - hop;
            PixelCatSprites.drawPixelBitmap(canvas, cat, left, top, catScale, false, pixelPaint);

            // Tiny butterfly fluttering nearby
            Bitmap bf = PixelCatSprites.butterfly(((int) (timeSec * 8f)) % 2);
            float bx = left + cat.getWidth() * catScale + px * 2 + (float) Math.sin(timeSec * 2f) * px * 2;
            float by = top + px * 4 + (float) Math.cos(timeSec * 3.5f) * px * 2;
            PixelCatSprites.drawPixelBitmap(canvas, bf, bx, by, Math.max(2, px / 2), pixelPaint);
        }
    }
}
