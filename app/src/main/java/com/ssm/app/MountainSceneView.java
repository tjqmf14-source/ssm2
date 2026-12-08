package com.ssm.app;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.view.Choreographer;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import java.text.NumberFormat;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;

/**
 * 10-layer 2.5D pixel-art spending mountain adventure scene (PRD Sections 06, 07, 10).
 * Real daily expenses form the walkable pixel mountain trail; "씀냥이" walks/climbs/hops on the exact curve.
 */
@SuppressLint("ViewConstructor")
final class MountainSceneView extends View implements SensorEventListener {
    interface Listener {
        void onExploreDay(int dayIndex); // -1 means returned to live current day
        void onCatPetted();
    }

    private static final NumberFormat WON = NumberFormat.getIntegerInstance(Locale.KOREA);

    private final Paint pixelPaint = PixelCatSprites.pixelPaint();
    private final Paint fillPaint = new Paint();
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint subTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF tooltipRect = new RectF();
    private final int touchSlop;

    private TerrainEngine.TerrainProfile terrain;
    private SsmGameEngine.WorldDef world;
    private SsmGameEngine.PlayerProfile profile;
    private boolean hideAmounts;
    private boolean gyroEnabled = true;
    private boolean minimalMode;
    private Listener listener;

    private int exploredDayIndex = -1;
    private float catDrawX;
    private float catDrawY;
    private float catDrawSize;
    private long petUntilMs;
    private float timeSec;
    private long lastFrameNanos;
    private boolean animating;
    private Choreographer.FrameCallback frameCallback;

    // Smoothed gyroscope/tilt parallax in [-1..+1]
    private SensorManager sensorManager;
    private Sensor tiltSensor;
    private float targetTiltX;
    private float targetTiltY;
    private float tiltX;
    private float tiltY;

    // Trail scrubbing touch state
    private float downX;
    private float downY;
    private boolean scrubbing;

    MountainSceneView(Context context) {
        super(context);
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        fillPaint.setAntiAlias(false);
        textPaint.setColor(0xff29372f);
        textPaint.setTextSize(dp(12));
        textPaint.setFakeBoldText(true);
        subTextPaint.setColor(0xff526358);
        subTextPaint.setTextSize(dp(11));
        sensorManager = context.getSystemService(SensorManager.class);
        if (sensorManager != null) {
            tiltSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        }
    }

    void bind(TerrainEngine.TerrainProfile terrain, SsmGameEngine.WorldDef world,
              SsmGameEngine.PlayerProfile profile, boolean hideAmounts,
              boolean gyroEnabled, boolean minimalMode, Listener listener) {
        this.terrain = terrain;
        this.world = world;
        this.profile = profile;
        this.hideAmounts = hideAmounts;
        this.gyroEnabled = gyroEnabled;
        this.minimalMode = minimalMode;
        this.listener = listener;
        if (exploredDayIndex >= 0 && (terrain == null || exploredDayIndex >= terrain.points().size())) {
            exploredDayIndex = -1;
        }
        updateSensorRegistration();
        updateAnimationLoop();
        invalidate();
    }

    void returnToToday() {
        exploredDayIndex = -1;
        if (listener != null) listener.onExploreDay(-1);
        invalidate();
    }

    int exploredDayIndex() { return exploredDayIndex; }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        updateSensorRegistration();
        updateAnimationLoop();
    }

    @Override protected void onDetachedFromWindow() {
        stopAnimationLoop();
        unregisterSensor();
        super.onDetachedFromWindow();
    }

    private void updateSensorRegistration() {
        if (!isAttachedToWindow() || !gyroEnabled || minimalMode || !ValueAnimator.areAnimatorsEnabled()) {
            unregisterSensor();
            targetTiltX = 0f;
            targetTiltY = 0f;
            return;
        }
        if (sensorManager != null && tiltSensor != null) {
            sensorManager.unregisterListener(this);
            sensorManager.registerListener(this, tiltSensor, SensorManager.SENSOR_DELAY_GAME);
        }
    }

    private void unregisterSensor() {
        if (sensorManager != null) sensorManager.unregisterListener(this);
    }

    @Override public void onSensorChanged(SensorEvent event) {
        if (event == null || event.values == null || event.values.length < 2) return;
        float gx = Math.max(-5.5f, Math.min(5.5f, -event.values[0]));
        float gy = Math.max(-4.0f, Math.min(4.0f, event.values[1] - 6.0f));
        targetTiltX = gx / 5.5f;
        targetTiltY = gy / 4.0f;
    }

    @Override public void onAccuracyChanged(Sensor sensor, int accuracy) {}

    private void updateAnimationLoop() {
        boolean shouldAnimate = isAttachedToWindow() && !minimalMode && ValueAnimator.areAnimatorsEnabled();
        if (shouldAnimate && !animating) {
            animating = true;
            lastFrameNanos = 0L;
            frameCallback = nanos -> {
                if (!animating) return;
                float dt = lastFrameNanos == 0L ? (1f / 60f) : Math.min(0.05f, (nanos - lastFrameNanos) / 1_000_000_000f);
                lastFrameNanos = nanos;
                timeSec += dt;
                // Smooth low-pass spring return for gyroscope parallax
                float alpha = Math.min(1f, dt * 8f);
                tiltX += (targetTiltX - tiltX) * alpha;
                tiltY += (targetTiltY - tiltY) * alpha;
                invalidate();
                Choreographer.getInstance().postFrameCallback(frameCallback);
            };
            Choreographer.getInstance().postFrameCallback(frameCallback);
        } else if (!shouldAnimate && animating) {
            stopAnimationLoop();
        }
    }

    private void stopAnimationLoop() {
        animating = false;
        if (frameCallback != null) {
            Choreographer.getInstance().removeFrameCallback(frameCallback);
            frameCallback = null;
        }
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0 || terrain == null || world == null) return;

        int px = Math.max(2, Math.round(getResources().getDisplayMetrics().density * 2.2f));
        int hour = LocalTime.now().getHour();
        boolean isNight = hour >= 20 || hour < 6
                || "moonlight_lake".equals(world.id()) || "aurora_range".equals(world.id());
        boolean isEvening = !isNight && hour >= 17;
        boolean isMorning = !isNight && hour < 9;

        float maxShiftX = dp(18);
        float maxShiftY = dp(8);
        float pxTiltX = tiltX * maxShiftX;
        float pxTiltY = tiltY * maxShiftY;

        // Layer 1: Pixel-banded Sky (time of day + world theme)
        drawPixelSky(canvas, w, h, px, isNight, isEvening, isMorning);

        // Layer 2: Pixel Sun or Crescent Moon + Twinkling Stars (depth 0.1)
        drawCelestial(canvas, w, h, px, isNight, isEvening, pxTiltX * 0.10f, pxTiltY * 0.10f);

        // Layer 3: Drifting Pixel Clouds (depth 0.15)
        drawClouds(canvas, w, h, px, isNight, pxTiltX * 0.15f, pxTiltY * 0.12f);

        // Layer 4: Far Mountain Silhouette (depth 0.2)
        drawBackgroundRange(canvas, w, h, px * 2, h * 0.56f, h * 0.14f,
                tintForTime(world.farMountain(), isNight, isEvening), 1.3f, pxTiltX * 0.20f, pxTiltY * 0.15f);

        // Layer 5: Mid Mountain Ridge (depth 0.4)
        drawBackgroundRange(canvas, w, h, px * 2, h * 0.66f, h * 0.13f,
                tintForTime(world.midMountain(), isNight, isEvening), 2.1f, pxTiltX * 0.40f, pxTiltY * 0.25f);

        // Layer 6: Pixel Forest Silhouettes (depth 0.6)
        drawForestBand(canvas, w, h, px, tintForTime(world.forestColor(), isNight, isEvening),
                pxTiltX * 0.60f, pxTiltY * 0.35f);

        // Layer 7 & 8: Data-driven Pixel Spending Mountain Trail + "씀냥이" (locked depth 0.8)
        float terrainShiftX = pxTiltX * 0.80f;
        float terrainShiftY = pxTiltY * 0.45f;
        drawSpendingTerrainAndCat(canvas, w, h, px, isNight, terrainShiftX, terrainShiftY);

        // Layer 9: Foreground Grass Tufts & Pixel Flowers (depth 1.0)
        drawForegroundFoliage(canvas, w, h, px, isNight, pxTiltX, pxTiltY * 0.55f);

        // Layer 10: Environmental Pixel Particles (butterflies / petals / snow / fireflies)
        if (!minimalMode) {
            drawParticles(canvas, w, h, px, isNight);
        }

        // Exploration Tooltip Pill when inspecting a specific day
        if (exploredDayIndex >= 0 && exploredDayIndex < terrain.points().size()) {
            drawDayTooltip(canvas, w, terrain.points().get(exploredDayIndex));
        }
    }

    private void drawPixelSky(Canvas canvas, int w, int h, int px, boolean night, boolean evening, boolean morning) {
        int top;
        int bottom;
        if (night) {
            top = 0xff1b2538;
            bottom = 0xff2f425c;
        } else if (evening) {
            top = 0xff495778;
            bottom = 0xffe9a56b;
        } else if (morning) {
            top = 0xff8bbcd4;
            bottom = 0xfff7e6c4;
        } else {
            top = world.skyDayTop();
            bottom = world.skyDayBottom();
        }
        int bands = 7;
        int bandH = Math.max(px, (h + bands - 1) / bands);
        for (int i = 0; i < bands; i++) {
            float t = i / (float) (bands - 1);
            fillPaint.setColor(lerpColor(top, bottom, t));
            canvas.drawRect(0, i * bandH, w, Math.min(h, (i + 1) * bandH), fillPaint);
        }
        if ("aurora_range".equals(world.id())) {
            int bandY = Math.round(h * 0.18f);
            fillPaint.setColor(0x445eead4);
            for (int x = 0; x < w; x += px * 4) {
                int wave = Math.round((float) Math.sin(x * 0.015f + timeSec * 1.4f) * px * 3);
                canvas.drawRect(x, bandY + wave, x + px * 4, bandY + wave + px * 5, fillPaint);
            }
        }
    }

    private void drawCelestial(Canvas canvas, int w, int h, int px, boolean night, boolean evening, float sx, float sy) {
        int cx = Math.round(w * 0.80f + sx);
        int cy = Math.round(h * 0.18f + sy);
        if (night) {
            // Pixel stars
            fillPaint.setColor(0xfff5f0df);
            for (int i = 0; i < 16; i++) {
                int x = Math.round(((i * 73 + 29) % 100) / 100f * w + sx * 0.6f);
                int y = Math.round(((i * 37 + 11) % 42) / 100f * h + sy * 0.6f);
                boolean bright = ((int) (timeSec * 2.5f + i)) % 3 != 0;
                if (bright) canvas.drawRect(x, y, x + px, y + px, fillPaint);
            }
            // Crescent moon
            fillPaint.setColor(0xffe9c46a);
            canvas.drawRect(cx - px * 4, cy - px * 4, cx + px * 4, cy + px * 4, fillPaint);
            fillPaint.setColor(0xff202d42);
            canvas.drawRect(cx - px, cy - px * 4, cx + px * 5, cy + px * 2, fillPaint);
        } else {
            // Warm pixel sun
            fillPaint.setColor(evening ? 0xffe97e4e : 0xfff6dc8d);
            canvas.drawRect(cx - px * 5, cy - px * 5, cx + px * 5, cy + px * 5, fillPaint);
            fillPaint.setColor(0x55fff7d6);
            canvas.drawRect(cx - px * 7, cy - px * 3, cx + px * 7, cy + px * 3, fillPaint);
            canvas.drawRect(cx - px * 3, cy - px * 7, cx + px * 3, cy + px * 7, fillPaint);
        }
    }

    private void drawClouds(Canvas canvas, int w, int h, int px, boolean night, float sx, float sy) {
        fillPaint.setColor(night ? 0x33475c78 : 0xccffffff);
        float drift = minimalMode ? 0f : (timeSec * dp(6));
        for (int i = 0; i < 3; i++) {
            float baseX = ((i * w * 0.42f + drift * (0.7f + i * 0.25f)) % (w + dp(90))) - dp(45) + sx;
            float baseY = h * (0.14f + i * 0.085f) + sy;
            int x = Math.round(baseX);
            int y = Math.round(baseY);
            canvas.drawRect(x, y, x + px * 11, y + px * 3, fillPaint);
            canvas.drawRect(x + px * 2, y - px * 2, x + px * 8, y, fillPaint);
        }
    }

    private void drawBackgroundRange(Canvas canvas, int w, int h, int step, float baseY, float amp,
                                     int color, float freq, float sx, float sy) {
        fillPaint.setColor(color);
        for (int x = -step * 4; x < w + step * 4; x += step) {
            float nx = (x - sx) / Math.max(1f, w);
            float ridge = (float) (Math.sin(nx * Math.PI * freq + 0.6) * 0.55
                    + Math.cos(nx * Math.PI * freq * 2.1) * 0.35);
            int y = Math.round((baseY - ridge * amp + sy) / step) * step;
            canvas.drawRect(x, y, x + step, h, fillPaint);
        }
    }

    private void drawForestBand(Canvas canvas, int w, int h, int px, int treeColor, float sx, float sy) {
        fillPaint.setColor(treeColor);
        int spacing = px * 9;
        int baseY = Math.round(h * 0.78f + sy);
        for (int x = -spacing * 2; x < w + spacing * 2; x += spacing) {
            int tx = Math.round(x + sx);
            int treeH = px * (6 + (Math.abs(x * 13) % 5));
            // Pixel pine / sakura canopy triangles
            canvas.drawRect(tx + px * 2, baseY - treeH, tx + px * 4, baseY - treeH + px * 2, fillPaint);
            canvas.drawRect(tx + px, baseY - treeH + px * 2, tx + px * 5, baseY - treeH + px * 5, fillPaint);
            canvas.drawRect(tx, baseY - treeH + px * 5, tx + px * 6, baseY, fillPaint);
        }
    }

    private void drawSpendingTerrainAndCat(Canvas canvas, int w, int h, int px, boolean isNight, float sx, float sy) {
        List<TerrainEngine.DayPoint> points = terrain.points();
        if (points.isEmpty()) return;

        float padX = dp(18);
        float usableW = Math.max(dp(120), w - padX * 2f);
        float topY = h * 0.35f + sy;
        float bottomY = h * 0.87f + sy;
        float spanY = Math.max(dp(50), bottomY - topY);

        int grassColor = tintForTime(world.grassColor(), isNight, false);
        int grassTop = lighten(grassColor, 0.16f);
        int earthColor = tintForTime(world.earthColor(), isNight, false);
        int rockColor = darken(earthColor, 0.22f);

        int colStep = Math.max(px * 2, 4);
        int startCol = Math.round(padX + sx - dp(24));
        int endCol = Math.round(w - padX + sx + dp(24));

        // Draw stepped pixel mountain columns strictly matching real spending heights
        for (int x = startCol; x < endCol; x += colStep) {
            float normX = (x - (padX + sx)) / usableW;
            float clampedNormX = Math.max(0f, Math.min(1f, normX));
            float normH = TerrainEngine.sampleHeight(points, clampedNormX);
            int surfaceY = Math.round((bottomY - normH * spanY) / px) * px;

            // Grass highlight cap (top 2 pixel rows)
            fillPaint.setColor(grassTop);
            canvas.drawRect(x, surfaceY, x + colStep, surfaceY + px * 2, fillPaint);
            // Moss/grass band
            fillPaint.setColor(grassColor);
            canvas.drawRect(x, surfaceY + px * 2, x + colStep, surfaceY + px * 5, fillPaint);
            // Earth fill below
            fillPaint.setColor(earthColor);
            canvas.drawRect(x, surfaceY + px * 5, x + colStep, h, fillPaint);
            // Subtle pixel rock accents inside earth
            if ((Math.abs(x / colStep) % 5) == 0 && surfaceY + px * 11 < h) {
                fillPaint.setColor(rockColor);
                canvas.drawRect(x + px, surfaceY + px * 9, x + colStep, surfaceY + px * 11, fillPaint);
            }
        }

        // Draw day milestone dots & Peak Flag on highest spending day
        int activeIdx = exploredDayIndex >= 0 ? exploredDayIndex : terrain.currentDayIndex();
        for (int i = 0; i < points.size(); i++) {
            TerrainEngine.DayPoint pt = points.get(i);
            if (pt.future()) continue;
            float cx = padX + sx + pt.normalizedX() * usableW;
            int cy = Math.round((bottomY - pt.normalizedHeight() * spanY) / px) * px;
            boolean isSelected = i == activeIdx;
            if (isSelected || pt.refundValley() || i == terrain.peakDayIndex()) {
                fillPaint.setColor(isSelected ? 0xffe9c46a : (pt.refundValley() ? 0xffa9cfdf : 0xffe9a54e));
                int r = isSelected ? px * 2 : px;
                canvas.drawRect(cx - r, cy - r, cx + r, cy + r, fillPaint);
            }
            if (i == terrain.peakDayIndex() && terrain.maxExpense() > 0 && i != activeIdx) {
                Bitmap flag = PixelCatSprites.flag();
                int fScale = Math.max(2, px - 1);
                PixelCatSprites.drawPixelBitmap(canvas, flag, cx - fScale, cy - flag.getHeight() * fScale, fScale, pixelPaint);
            }
        }

        // Draw "씀냥이" right on top of the active day trail coordinate (locked 1:1 to terrain!)
        TerrainEngine.DayPoint activePoint = points.get(Math.max(0, Math.min(points.size() - 1, activeIdx)));
        float catCenterX = padX + sx + activePoint.normalizedX() * usableW;
        float trailY = Math.round((bottomY - activePoint.normalizedHeight() * spanY) / px) * px;

        int catScale = Math.max(3, Math.round(dp(3.1f))); // ~74dp prominent pixel cat!
        PixelCatSprites.Pose pose = resolveCatPose(isNight);
        String hat = profile != null ? profile.equippedHat() : "";
        String scarf = profile != null ? profile.equippedScarf() : "";
        String pack = profile != null ? profile.equippedPack() : "";
        Bitmap sprite = PixelCatSprites.cat(pose, hat, scarf, pack);

        // Gentle rhythmic bounce in pixel increments (Squash & Stretch rhythm)
        int hopOffset = 0;
        if (!minimalMode && ValueAnimator.areAnimatorsEnabled()
                && pose != PixelCatSprites.Pose.SLEEP_0 && pose != PixelCatSprites.Pose.SLEEP_1
                && pose != PixelCatSprites.Pose.TIRED_0 && pose != PixelCatSprites.Pose.TIRED_1) {
            float wave = (float) Math.abs(Math.sin(timeSec * (pose == PixelCatSprites.Pose.HAPPY_0 ? 7.5 : 4.2)));
            hopOffset = Math.round(wave * (pose == PixelCatSprites.Pose.HAPPY_0 ? px * 2.5f : px));
        }

        // Subtle dark pixel shadow grounded on trail
        fillPaint.setColor(0x401d2621);
        canvas.drawRect(catCenterX - catScale * 5, trailY - px, catCenterX + catScale * 5, trailY + px, fillPaint);

        // Foot contact baseline in 24x24 sprite is y = 21
        float left = catCenterX - (PixelCatSprites.SIZE * catScale) / 2f;
        float top = trailY - (21 * catScale) - hopOffset;
        PixelCatSprites.drawPixelBitmap(canvas, sprite, left, top, catScale, pixelPaint);

        catDrawX = left;
        catDrawY = top;
        catDrawSize = PixelCatSprites.SIZE * catScale;
    }

    private PixelCatSprites.Pose resolveCatPose(boolean isNight) {
        if (System.currentTimeMillis() < petUntilMs) return PixelCatSprites.Pose.PET;
        int frame = ((int) (timeSec * 3.5f)) % 2;
        if (isNight && terrain.metrics().mood() != TerrainEngine.Mood.STRUGGLING) {
            return frame == 0 ? PixelCatSprites.Pose.SLEEP_0 : PixelCatSprites.Pose.SLEEP_1;
        }
        TerrainEngine.Mood mood = terrain.metrics().mood();
        TerrainEngine.Slope slope = terrain.metrics().slope();

        if (mood == TerrainEngine.Mood.STRUGGLING) {
            return frame == 0 ? PixelCatSprites.Pose.TIRED_0 : PixelCatSprites.Pose.TIRED_1;
        }
        if (mood == TerrainEngine.Mood.TIRED || slope == TerrainEngine.Slope.STEEP_UPHILL || slope == TerrainEngine.Slope.UPHILL) {
            return frame == 0 ? PixelCatSprites.Pose.CLIMB_0 : PixelCatSprites.Pose.CLIMB_1;
        }
        if (mood == TerrainEngine.Mood.VERY_RELAXED || (mood == TerrainEngine.Mood.COMFORTABLE && slope == TerrainEngine.Slope.DOWNHILL)) {
            return frame == 0 ? PixelCatSprites.Pose.HAPPY_0 : PixelCatSprites.Pose.HAPPY_1;
        }
        if (((int) timeSec) % 7 == 0) return PixelCatSprites.Pose.BLINK;
        if (mood == TerrainEngine.Mood.COMFORTABLE || mood == TerrainEngine.Mood.NORMAL) {
            return frame == 0 ? PixelCatSprites.Pose.WALK_0 : PixelCatSprites.Pose.WALK_1;
        }
        return frame == 0 ? PixelCatSprites.Pose.IDLE_0 : PixelCatSprites.Pose.IDLE_1;
    }

    private void drawForegroundFoliage(Canvas canvas, int w, int h, int px, boolean isNight, float sx, float sy) {
        int fgGreen = tintForTime(0xff2c4b39, isNight, false);
        int flowerColor = "sakura_hill".equals(world.id()) ? 0xfff5b5c8 : 0xffe9c46a;
        int baseY = h - px * 2 + Math.round(sy * 0.4f);
        for (int i = 0; i < 8; i++) {
            int x = Math.round(((i * 0.14f + 0.04f) * w) + sx);
            int sway = minimalMode ? 0 : Math.round((float) Math.sin(timeSec * 2.2f + i) * px * 0.6f);
            fillPaint.setColor(fgGreen);
            canvas.drawRect(x, baseY - px * 3, x + px * 2, h, fillPaint);
            canvas.drawRect(x + px * 2 + sway, baseY - px * 4, x + px * 4 + sway, h, fillPaint);
            if (i % 2 == 0) {
                fillPaint.setColor(flowerColor);
                canvas.drawRect(x + px + sway, baseY - px * 5, x + px * 3 + sway, baseY - px * 3, fillPaint);
            }
        }
    }

    private void drawParticles(Canvas canvas, int w, int h, int px, boolean isNight) {
        String kind = isNight ? "firefly" : world.particleType();
        if ("butterfly".equals(kind)) {
            int bfFrame = ((int) (timeSec * 8f)) % 2;
            Bitmap bf = PixelCatSprites.butterfly(bfFrame);
            float bx = (w * 0.24f) + (float) Math.sin(timeSec * 0.9f) * dp(32);
            float by = (h * 0.36f) + (float) Math.cos(timeSec * 1.8f) * dp(12);
            PixelCatSprites.drawPixelBitmap(canvas, bf, bx, by, Math.max(2, px / 2), pixelPaint);
        } else {
            int color = switch (kind) {
                case "petal" -> 0xfff7c6d4;
                case "snow" -> 0xffffffff;
                case "autumn" -> 0xffd9703c;
                case "firefly" -> 0xffe9e57d;
                default -> 0xffb8d49c;
            };
            fillPaint.setColor(color);
            for (int i = 0; i < 9; i++) {
                float speed = "firefly".equals(kind) ? 14f : 28f;
                float x = ((i * 97f + timeSec * (12f + i * 3f)) % w);
                float y = "firefly".equals(kind)
                        ? h * 0.45f + (float) Math.sin(timeSec * 2f + i) * dp(26)
                        : ((i * 53f + timeSec * speed) % (h * 0.85f));
                canvas.drawRect(x, y, x + px * 1.4f, y + px * 1.4f, fillPaint);
            }
        }
    }

    private void drawDayTooltip(Canvas canvas, int w, TerrainEngine.DayPoint point) {
        String dateLabel = terrain.month().getMonthValue() + "월 " + point.dayOfMonth() + "일";
        String amountLabel = hideAmounts ? "•••• 원"
                : (point.future() ? "예정" : WON.format(point.expense()) + "원");
        String text = dateLabel + " · " + amountLabel;
        float tw = textPaint.measureText(text);
        float padH = dp(12);
        float pillW = tw + padH * 2;
        float pillH = dp(30);
        float left = Math.max(dp(12), Math.min(w - dp(12) - pillW, dp(14)));
        float top = dp(12);
        tooltipRect.set(left, top, left + pillW, top + pillH);
        fillPaint.setColor(0xf2f5f0df);
        canvas.drawRoundRect(tooltipRect, dp(10), dp(10), fillPaint);
        fillPaint.setStyle(Paint.Style.STROKE);
        fillPaint.setStrokeWidth(dp(1.5f));
        fillPaint.setColor(0xff29372f);
        canvas.drawRoundRect(tooltipRect, dp(10), dp(10), fillPaint);
        fillPaint.setStyle(Paint.Style.FILL);
        canvas.drawText(text, left + padH, top + dp(19), textPaint);
    }

    @Override @SuppressLint("ClickableViewAccessibility")
    public boolean onTouchEvent(MotionEvent event) {
        if (terrain == null || terrain.points().isEmpty()) return false;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN -> {
                downX = event.getX();
                downY = event.getY();
                scrubbing = false;
                return true;
            }
            case MotionEvent.ACTION_MOVE -> {
                float dx = event.getX() - downX;
                float dy = event.getY() - downY;
                if (!scrubbing && Math.abs(dx) > touchSlop && Math.abs(dx) > Math.abs(dy)) {
                    scrubbing = true;
                    if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                }
                if (scrubbing) {
                    selectDayForX(event.getX());
                    return true;
                }
                return false;
            }
            case MotionEvent.ACTION_UP -> {
                if (scrubbing) {
                    scrubbing = false;
                    return true;
                }
                float x = event.getX();
                float y = event.getY();
                // Direct tap on 씀냥이 -> cute pet interaction (no infinite XP/coin farming!)
                if (x >= catDrawX - dp(12) && x <= catDrawX + catDrawSize + dp(12)
                        && y >= catDrawY - dp(12) && y <= catDrawY + catDrawSize + dp(12)) {
                    petUntilMs = System.currentTimeMillis() + 1400L;
                    SsmHaptics.tick(this);
                    if (listener != null) listener.onCatPetted();
                    invalidate();
                    return true;
                }
                // Tap on mountain trail -> inspect that day's exact expense
                selectDayForX(x);
                return true;
            }
            case MotionEvent.ACTION_CANCEL -> {
                scrubbing = false;
                return false;
            }
            default -> {
                return false;
            }
        }
    }

    private void selectDayForX(float x) {
        List<TerrainEngine.DayPoint> points = terrain.points();
        float padX = dp(18);
        float usableW = Math.max(1f, getWidth() - padX * 2f);
        float norm = Math.max(0f, Math.min(1f, (x - padX) / usableW));
        int idx = Math.round(norm * (points.size() - 1));
        if (idx >= 0 && idx < points.size() && !points.get(idx).future() && idx != exploredDayIndex) {
            exploredDayIndex = idx;
            SsmHaptics.tick(this);
            if (listener != null) listener.onExploreDay(idx);
            invalidate();
        }
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    private static int lerpColor(int a, int b, float t) {
        int ar = (a >> 16) & 0xff, ag = (a >> 8) & 0xff, ab = a & 0xff;
        int br = (b >> 16) & 0xff, bg = (b >> 8) & 0xff, bb = b & 0xff;
        int r = Math.round(ar + (br - ar) * t);
        int g = Math.round(ag + (bg - ag) * t);
        int bl = Math.round(ab + (bb - ab) * t);
        return 0xff000000 | (r << 16) | (g << 8) | bl;
    }

    private static int tintForTime(int color, boolean night, boolean evening) {
        if (night) return lerpColor(color, 0xff1d283a, 0.45f);
        if (evening) return lerpColor(color, 0xff7a4d3b, 0.25f);
        return color;
    }

    private static int lighten(int color, float amount) {
        return lerpColor(color, 0xfff5f0df, amount);
    }

    private static int darken(int color, float amount) {
        return lerpColor(color, 0xff1d2621, amount);
    }
}
