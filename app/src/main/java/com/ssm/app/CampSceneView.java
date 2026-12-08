package com.ssm.app;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.Choreographer;
import android.view.MotionEvent;
import android.view.View;

/** Cozy pixel-art camping shelter view where equipped tent, campfire, and resting 씀냥이 live (PRD 16). */
@SuppressLint("ViewConstructor")
final class CampSceneView extends View {
    private final Paint pixelPaint = PixelCatSprites.pixelPaint();
    private final Paint fillPaint = new Paint();
    private SsmGameEngine.PlayerProfile profile;
    private boolean minimalMode;
    private float timeSec;
    private long lastNanos;
    private long petUntilMs;
    private boolean running;
    private Choreographer.FrameCallback callback;

    CampSceneView(Context context) {
        super(context);
        fillPaint.setAntiAlias(false);
    }

    void bind(SsmGameEngine.PlayerProfile profile, boolean minimalMode) {
        this.profile = profile;
        this.minimalMode = minimalMode;
        updateLoop();
        invalidate();
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        updateLoop();
    }

    @Override protected void onDetachedFromWindow() {
        stopLoop();
        super.onDetachedFromWindow();
    }

    private void updateLoop() {
        boolean should = isAttachedToWindow() && !minimalMode && ValueAnimator.areAnimatorsEnabled();
        if (should && !running) {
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
        } else if (!should && running) {
            stopLoop();
        }
    }

    private void stopLoop() {
        running = false;
        if (callback != null) {
            Choreographer.getInstance().removeFrameCallback(callback);
            callback = null;
        }
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        int px = Math.max(2, Math.round(getResources().getDisplayMetrics().density * 2.2f));
        // Cozy twilight camp sky
        fillPaint.setColor(0xff233146);
        canvas.drawRect(0, 0, w, h * 0.45f, fillPaint);
        fillPaint.setColor(0xff2f425b);
        canvas.drawRect(0, h * 0.45f, w, h * 0.72f, fillPaint);

        // Twinkling pixel stars
        fillPaint.setColor(0xfff5f0df);
        for (int i = 0; i < 12; i++) {
            int sx = Math.round(((i * 67 + 19) % 100) / 100f * w);
            int sy = Math.round(((i * 31 + 9) % 45) / 100f * h);
            if (((int) (timeSec * 2f + i)) % 3 != 0) canvas.drawRect(sx, sy, sx + px, sy + px, fillPaint);
        }

        // Ground meadow
        int groundY = Math.round(h * 0.70f);
        fillPaint.setColor(0xff49684e);
        canvas.drawRect(0, groundY, w, groundY + px * 3, fillPaint);
        fillPaint.setColor(0xff365b46);
        canvas.drawRect(0, groundY + px * 3, w, h, fillPaint);

        boolean hasTent = profile != null && profile.ownedItems().contains("camp_tent");
        boolean hasFire = profile != null && profile.ownedItems().contains("camp_fire");

        // Tent on left if owned (or cozy silhouette preview)
        int propScale = Math.max(3, Math.round(getResources().getDisplayMetrics().density * 2.8f));
        if (hasTent) {
            Bitmap tent = PixelCatSprites.tent();
            PixelCatSprites.drawPixelBitmap(canvas, tent, w * 0.10f, groundY - tent.getHeight() * propScale + px * 3, propScale, pixelPaint);
        }

        // Campfire on right (crackling 2-frame animation)
        Bitmap fire = PixelCatSprites.campfire(((int) (timeSec * 5f)) % 2);
        if (hasFire) {
            fillPaint.setColor(0x33e9a54e);
            canvas.drawCircle(w * 0.76f, groundY - px * 2, px * 10, fillPaint);
            PixelCatSprites.drawPixelBitmap(canvas, fire, w * 0.70f, groundY - fire.getHeight() * propScale + px * 2, propScale, pixelPaint);
        } else {
            // Cozy twilight fireflies floating over meadow
            fillPaint.setColor(0xffe9e57d);
            for (int i = 0; i < 4; i++) {
                float fx = w * (0.68f + i * 0.06f) + (float) Math.sin(timeSec * 2f + i) * px * 2;
                float fy = groundY - px * (5 + i * 2) + (float) Math.cos(timeSec * 2.5f + i) * px;
                canvas.drawRect(fx, fy, fx + px * 1.4f, fy + px * 1.4f, fillPaint);
            }
        }

        // Resting / sleeping chubby loaf 씀냥이 at center
        int catScale = Math.max(3, Math.round(getResources().getDisplayMetrics().density * 3.4f));
        int frame = ((int) (timeSec * 2.2f)) % 2;
        PixelCatSprites.Pose pose = System.currentTimeMillis() < petUntilMs
                ? PixelCatSprites.Pose.PET
                : (frame == 0 ? PixelCatSprites.Pose.SLEEP_0 : PixelCatSprites.Pose.SLEEP_1);
        Bitmap cat = PixelCatSprites.cat(pose,
                profile != null ? profile.equippedHat() : "",
                profile != null ? profile.equippedScarf() : "",
                profile != null ? profile.equippedPack() : "");
        float left = w * 0.48f - (cat.getWidth() * catScale) / 2f;
        float top = groundY - (PixelCatSprites.FOOT_BASELINE_Y * catScale) + px * 3;
        PixelCatSprites.drawPixelBitmap(canvas, cat, left, top, catScale, pixelPaint);
    }

    @Override @SuppressLint("ClickableViewAccessibility")
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_UP) {
            petUntilMs = System.currentTimeMillis() + 1400L;
            SsmHaptics.tick(this);
            invalidate();
            return true;
        }
        return event.getActionMasked() == MotionEvent.ACTION_DOWN;
    }
}
