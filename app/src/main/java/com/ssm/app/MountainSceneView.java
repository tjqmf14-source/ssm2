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
 * Full-bleed 10-layer 2.5D pixel-art spending mountain world.
 * Smooth, scenic stepped pixel ridges derived from real daily expenses + an autonomously
 * hiking, climbing, hopping, and resting chubby cheese-tabby "씀냥이".
 */
@SuppressLint("ViewConstructor")
final class MountainSceneView extends View implements SensorEventListener {
    interface Listener {
        void onExploreDay(int dayIndex);
        void onCatPetted();
    }

    private static final NumberFormat WON = NumberFormat.getIntegerInstance(Locale.KOREA);

    private final Paint pixelPaint = PixelCatSprites.pixelPaint();
    private final Paint fillPaint = new Paint();
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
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
    private float catNormX = 0.48f;
    private float catTargetX = 0.65f;
    private float catDirection = 1f; // +1 = walking right, -1 = walking left
    private float catPauseTimer = 0f;
    private boolean catInitialized;

    private float catDrawX;
    private float catDrawY;
    private float catDrawW;
    private float catDrawH;
    private long petUntilMs;
    private float timeSec;
    private long lastFrameNanos;
    private boolean animating;
    private Choreographer.FrameCallback frameCallback;

    private SensorManager sensorManager;
    private Sensor tiltSensor;
    private float targetTiltX;
    private float targetTiltY;
    private float tiltX;
    private float tiltY;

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
        if (!catInitialized && terrain != null && !terrain.points().isEmpty()) {
            catInitialized = true;
            // Start 씀냥이 comfortably near center-left of the scenic trail
            catNormX = 0.42f;
            catTargetX = 0.72f;
            catDirection = 1f;
        }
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
                float alpha = Math.min(1f, dt * 8f);
                tiltX += (targetTiltX - tiltX) * alpha;
                tiltY += (targetTiltY - tiltY) * alpha;
                stepAutonomousHiking(dt);
                invalidate();
                Choreographer.getInstance().postFrameCallback(frameCallback);
            };
            Choreographer.getInstance().postFrameCallback(frameCallback);
        } else if (!shouldAnimate && animating) {
            stopAnimationLoop();
        }
    }

    private void stepAutonomousHiking(float dt) {
        if (terrain == null || terrain.points().isEmpty()) return;
        if (System.currentTimeMillis() < petUntilMs) return; // Pause happily while being petted!

        // When user explores a specific day, trot smoothly to that day's slope
        if (exploredDayIndex >= 0 && exploredDayIndex < terrain.points().size()) {
            float dest = terrain.points().get(exploredDayIndex).normalizedX();
            float diff = dest - catNormX;
            if (Math.abs(diff) > 0.008f) {
                catDirection = Math.signum(diff);
                catNormX += Math.signum(diff) * Math.min(Math.abs(diff), dt * 0.55f);
            }
            return;
        }

        // Autonomous patrol across the scenic spending mountain trail!
        int hour = LocalTime.now().getHour();
        boolean isNight = hour >= 22 || hour < 6;
        if (isNight && terrain.metrics().mood() != TerrainEngine.Mood.STRUGGLING) return; // Cozy night nap

        if (catPauseTimer > 0f) {
            catPauseTimer = Math.max(0f, catPauseTimer - dt);
            return;
        }

        float diff = catTargetX - catNormX;
        if (Math.abs(diff) < 0.012f) {
            // Pause briefly to blink/wag tail/look around, then pick a new trail spot
            catPauseTimer = 1.6f + ((int) (timeSec * 10) % 3) * 0.6f;
            catTargetX = catNormX > 0.50f ? 0.22f : 0.78f;
            return;
        }

        catDirection = Math.signum(diff);
        float baseSpeed = switch (terrain.metrics().mood()) {
            case VERY_RELAXED -> 0.095f;
            case COMFORTABLE -> 0.080f;
            case STRUGGLING -> 0.036f;
            case TIRED -> 0.050f;
            default -> 0.068f;
        };
        catNormX = Math.max(0.10f, Math.min(0.90f, catNormX + catDirection * baseSpeed * dt));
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

        int px = Math.max(2, Math.round(getResources().getDisplayMetrics().density * 2.4f));
        int hour = LocalTime.now().getHour();
        boolean isNight = hour >= 20 || hour < 6
                || "moonlight_lake".equals(world.id()) || "aurora_range".equals(world.id());
        boolean isEvening = !isNight && hour >= 17;
        boolean isMorning = !isNight && hour < 9;

        float pxTiltX = tiltX * dp(18);
        float pxTiltY = tiltY * dp(8);

        // Layer 1: Full-bleed pixel sky
        drawPixelSky(canvas, w, h, px, isNight, isEvening, isMorning);

        // Layer 2: Sun/Moon + Stars (depth 0.1)
        drawCelestial(canvas, w, h, px, isNight, isEvening, pxTiltX * 0.10f, pxTiltY * 0.10f);

        // Layer 3: Drifting 8-bit Clouds (depth 0.15)
        drawClouds(canvas, w, h, px, isNight, pxTiltX * 0.15f, pxTiltY * 0.12f);

        // Layer 4: Far Mountain Silhouette (depth 0.2)
        drawBackgroundRange(canvas, w, h, px * 2, h * 0.62f, h * 0.11f,
                tintForTime(world.farMountain(), isNight, isEvening), 1.3f, pxTiltX * 0.20f, pxTiltY * 0.15f);

        // Layer 5: Mid Mountain Ridge (depth 0.4)
        drawBackgroundRange(canvas, w, h, px * 2, h * 0.70f, h * 0.10f,
                tintForTime(world.midMountain(), isNight, isEvening), 2.1f, pxTiltX * 0.40f, pxTiltY * 0.25f);

        // Layer 6: Pixel Pine/Sakura Forest (depth 0.6)
        drawForestBand(canvas, w, h, px, tintForTime(world.forestColor(), isNight, isEvening),
                pxTiltX * 0.60f, pxTiltY * 0.35f);

        // Layer 7 & 8: Scenic Smooth Real-Data Spending Mountain + Autonomous Hiking "씀냥이" (depth 0.8)
        drawSpendingTerrainAndCat(canvas, w, h, px, isNight, pxTiltX * 0.80f, pxTiltY * 0.45f);

        // Layer 9: Foreground Grass & Flowers (depth 1.0)
        drawForegroundFoliage(canvas, w, h, px, isNight, pxTiltX, pxTiltY * 0.55f);

        // Layer 10: Environmental Pixel Particles (butterflies / petals / snow / fireflies)
        if (!minimalMode) drawParticles(canvas, w, h, px, isNight);

        // Exploration Tooltip Pill when inspecting a specific day
        if (exploredDayIndex >= 0 && exploredDayIndex < terrain.points().size()) {
            drawDayTooltip(canvas, w, h, terrain.points().get(exploredDayIndex));
        }
    }

    /**
     * Smoothly shapes real daily spending into scenic, hikeable pixel rolling mountains
     * (never sharp 1px spikes) while keeping high-spend dates as broad prominent peaks.
     */
    private float sampleScenicHeight(List<TerrainEngine.DayPoint> points, float normX) {
        if (points == null || points.isEmpty()) return 0.18f;
        float sum = 0f;
        float weightSum = 0f;
        // Gentle Gaussian kernel (sigma = 0.085) turns daily spikes into natural rolling hills
        float sigma2 = 0.085f * 0.085f * 2f;
        for (TerrainEngine.DayPoint pt : points) {
            float d = normX - pt.normalizedX();
            float w = (float) Math.exp(-(d * d) / sigma2);
            float hVal = pt.future() ? 0.16f : pt.normalizedHeight();
            sum += hVal * w;
            weightSum += w;
        }
        float dataH = weightSum > 0.0001f ? (sum / weightSum) : 0.16f;
        // Add subtle organic rolling meadow undulation (max ±0.03) so empty regions still look natural
        float gentleRoll = 0.035f * (float) Math.sin(normX * Math.PI * 2.2 + 0.5);
        return Math.max(0.10f, Math.min(0.88f, dataH + gentleRoll));
    }

    private void drawSpendingTerrainAndCat(Canvas canvas, int w, int h, int px, boolean isNight, float sx, float sy) {
        List<TerrainEngine.DayPoint> points = terrain.points();
        if (points.isEmpty()) return;

        float padX = dp(12);
        float usableW = Math.max(dp(120), w - padX * 2f);
        float topY = h * 0.48f + sy;
        float bottomY = h * 0.90f + sy;
        float spanY = Math.max(dp(60), bottomY - topY);

        int grassColor = tintForTime(world.grassColor(), isNight, false);
        int grassTop = lighten(grassColor, 0.16f);
        int earthColor = tintForTime(world.earthColor(), isNight, false);
        int rockColor = darken(earthColor, 0.22f);

        int colStep = Math.max(px * 2, 4);
        int startCol = Math.round(-dp(28));
        int endCol = Math.round(w + dp(28));

        for (int x = startCol; x < endCol; x += colStep) {
            float normX = Math.max(0f, Math.min(1f, (x - (padX + sx)) / usableW));
            float normH = sampleScenicHeight(points, normX);
            int surfaceY = Math.round((bottomY - normH * spanY) / px) * px;

            fillPaint.setColor(grassTop);
            canvas.drawRect(x, surfaceY, x + colStep, surfaceY + px * 2, fillPaint);
            fillPaint.setColor(grassColor);
            canvas.drawRect(x, surfaceY + px * 2, x + colStep, surfaceY + px * 6, fillPaint);
            fillPaint.setColor(earthColor);
            canvas.drawRect(x, surfaceY + px * 6, x + colStep, h, fillPaint);
            if ((Math.abs(x / colStep) % 6) == 0 && surfaceY + px * 12 < h) {
                fillPaint.setColor(rockColor);
                canvas.drawRect(x + px, surfaceY + px * 10, x + colStep, surfaceY + px * 12, fillPaint);
            }
        }

        // Subtle golden trail dot only when user is actively inspecting a specific day
        if (exploredDayIndex >= 0 && exploredDayIndex < points.size()) {
            TerrainEngine.DayPoint pt = points.get(exploredDayIndex);
            float cx = padX + sx + pt.normalizedX() * usableW;
            int cy = Math.round((bottomY - sampleScenicHeight(points, pt.normalizedX()) * spanY) / px) * px;
            fillPaint.setColor(0xffe9c46a);
            canvas.drawRect(cx - px * 2, cy - px * 2, cx + px * 2, cy + px * 2, fillPaint);
        }

        // Compute exact surface Y and local slope right under our hiking 씀냥이!
        float catCenterX = padX + sx + catNormX * usableW;
        float hHere = sampleScenicHeight(points, catNormX);
        float hAhead = sampleScenicHeight(points, Math.max(0f, Math.min(1f, catNormX + catDirection * 0.04f)));
        float localSlope = hAhead - hHere;
        float trailY = Math.round((bottomY - hHere * spanY) / px) * px;

        int catScale = Math.max(3, Math.round(dp(3.8f))); // Bold, super-cute prominent chubby loaf cat (~91dp wide!)
        boolean isMoving = catPauseTimer <= 0f && System.currentTimeMillis() >= petUntilMs
                && !(isNight && terrain.metrics().mood() != TerrainEngine.Mood.STRUGGLING);
        PixelCatSprites.Pose pose = resolveCatPose(isNight, isMoving, localSlope);
        String hat = profile != null ? profile.equippedHat() : "";
        String scarf = profile != null ? profile.equippedScarf() : "";
        String pack = profile != null ? profile.equippedPack() : "";
        Bitmap sprite = PixelCatSprites.cat(pose, hat, scarf, pack);

        int hopOffset = 0;
        if (!minimalMode && ValueAnimator.areAnimatorsEnabled() && isMoving
                && pose != PixelCatSprites.Pose.TIRED_0 && pose != PixelCatSprites.Pose.TIRED_1) {
            float speed = pose == PixelCatSprites.Pose.HAPPY_0 || pose == PixelCatSprites.Pose.HAPPY_1 ? 8.5f : 6.0f;
            hopOffset = Math.round((float) Math.abs(Math.sin(timeSec * speed)) * px * 1.8f);
        }

        // Soft pixel shadow anchored directly to grass trail
        fillPaint.setColor(0x3a1e1613);
        canvas.drawRect(catCenterX - catScale * 7, trailY - px, catCenterX + catScale * 7, trailY + px, fillPaint);

        float left = catCenterX - (PixelCatSprites.WIDTH * catScale) / 2f;
        float top = trailY - (PixelCatSprites.FOOT_BASELINE_Y * catScale) - hopOffset;
        boolean flipRight = catDirection > 0f; // Sprite faces LEFT by default -> flip when walking RIGHT
        PixelCatSprites.drawPixelBitmap(canvas, sprite, left, top, catScale, flipRight, pixelPaint);

        catDrawX = left;
        catDrawY = top;
        catDrawW = PixelCatSprites.WIDTH * catScale;
        catDrawH = PixelCatSprites.HEIGHT * catScale;
    }

    private PixelCatSprites.Pose resolveCatPose(boolean isNight, boolean isMoving, float localSlope) {
        if (System.currentTimeMillis() < petUntilMs) return PixelCatSprites.Pose.PET;
        int frame = ((int) (timeSec * 4.5f)) % 2;
        if (isNight && terrain.metrics().mood() != TerrainEngine.Mood.STRUGGLING) {
            return frame == 0 ? PixelCatSprites.Pose.SLEEP_0 : PixelCatSprites.Pose.SLEEP_1;
        }
        TerrainEngine.Mood mood = terrain.metrics().mood();
        if (mood == TerrainEngine.Mood.STRUGGLING) {
            return frame == 0 ? PixelCatSprites.Pose.TIRED_0 : PixelCatSprites.Pose.TIRED_1;
        }
        if (!isMoving) {
            if (((int) timeSec) % 4 == 0) return PixelCatSprites.Pose.BLINK;
            return frame == 0 ? PixelCatSprites.Pose.IDLE_0 : PixelCatSprites.Pose.IDLE_1;
        }
        if (localSlope > 0.035f || mood == TerrainEngine.Mood.TIRED) {
            return frame == 0 ? PixelCatSprites.Pose.CLIMB_0 : PixelCatSprites.Pose.CLIMB_1;
        }
        if (mood == TerrainEngine.Mood.VERY_RELAXED || localSlope < -0.035f) {
            return frame == 0 ? PixelCatSprites.Pose.HAPPY_0 : PixelCatSprites.Pose.HAPPY_1;
        }
        return frame == 0 ? PixelCatSprites.Pose.WALK_0 : PixelCatSprites.Pose.WALK_1;
    }

    private void drawPixelSky(Canvas canvas, int w, int h, int px, boolean night, boolean evening, boolean morning) {
        int top = night ? 0xff1d273b : (evening ? 0xff5a688c : (morning ? 0xff8dc0d8 : world.skyDayTop()));
        int bottom = night ? 0xff324866 : (evening ? 0xffe9a56b : (morning ? 0xfff8e8c8 : world.skyDayBottom()));
        int bands = 8;
        int bandH = Math.max(px, (h + bands - 1) / bands);
        for (int i = 0; i < bands; i++) {
            float t = i / (float) (bands - 1);
            fillPaint.setColor(lerpColor(top, bottom, t));
            canvas.drawRect(0, i * bandH, w, Math.min(h, (i + 1) * bandH), fillPaint);
        }
        if ("aurora_range".equals(world.id())) {
            int bandY = Math.round(h * 0.24f);
            fillPaint.setColor(0x445eead4);
            for (int x = 0; x < w; x += px * 4) {
                int wave = Math.round((float) Math.sin(x * 0.015f + timeSec * 1.4f) * px * 3);
                canvas.drawRect(x, bandY + wave, x + px * 4, bandY + wave + px * 5, fillPaint);
            }
        }
    }

    private void drawCelestial(Canvas canvas, int w, int h, int px, boolean night, boolean evening, float sx, float sy) {
        int cx = Math.round(w * 0.82f + sx);
        int cy = Math.round(h * 0.34f + sy);
        if (night) {
            fillPaint.setColor(0xfff5f0df);
            for (int i = 0; i < 18; i++) {
                int x = Math.round(((i * 73 + 29) % 100) / 100f * w + sx * 0.6f);
                int y = Math.round(((i * 37 + 11) % 48) / 100f * h + sy * 0.6f);
                if (((int) (timeSec * 2.5f + i)) % 3 != 0) canvas.drawRect(x, y, x + px, y + px, fillPaint);
            }
            fillPaint.setColor(0xffe9c46a);
            canvas.drawRect(cx - px * 4, cy - px * 4, cx + px * 4, cy + px * 4, fillPaint);
            fillPaint.setColor(0xff233148);
            canvas.drawRect(cx - px, cy - px * 4, cx + px * 5, cy + px * 2, fillPaint);
        } else {
            fillPaint.setColor(evening ? 0xffe97e4e : 0xfff8e29c);
            canvas.drawRect(cx - px * 5, cy - px * 5, cx + px * 5, cy + px * 5, fillPaint);
            fillPaint.setColor(0x48fff7d6);
            canvas.drawRect(cx - px * 7, cy - px * 3, cx + px * 7, cy + px * 3, fillPaint);
            canvas.drawRect(cx - px * 3, cy - px * 7, cx + px * 3, cy + px * 7, fillPaint);
        }
    }

    private void drawClouds(Canvas canvas, int w, int h, int px, boolean night, float sx, float sy) {
        fillPaint.setColor(night ? 0x2e475c78 : 0xb8ffffff);
        float drift = minimalMode ? 0f : (timeSec * dp(5));
        for (int i = 0; i < 3; i++) {
            float baseX = ((i * w * 0.42f + drift * (0.65f + i * 0.25f)) % (w + dp(100))) - dp(50) + sx;
            float baseY = h * (0.31f + i * 0.08f) + sy;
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
        int spacing = px * 10;
        int baseY = Math.round(h * 0.82f + sy);
        for (int x = -spacing * 2; x < w + spacing * 2; x += spacing) {
            int tx = Math.round(x + sx);
            int treeH = px * (6 + (Math.abs(x * 13) % 5));
            canvas.drawRect(tx + px * 2, baseY - treeH, tx + px * 4, baseY - treeH + px * 2, fillPaint);
            canvas.drawRect(tx + px, baseY - treeH + px * 2, tx + px * 5, baseY - treeH + px * 5, fillPaint);
            canvas.drawRect(tx, baseY - treeH + px * 5, tx + px * 6, baseY, fillPaint);
        }
    }

    private void drawForegroundFoliage(Canvas canvas, int w, int h, int px, boolean isNight, float sx, float sy) {
        int fgGreen = tintForTime(0xff3e6447, isNight, false);
        int fgLight = tintForTime(0xff6b8f5e, isNight, false);
        int flowerColor = "sakura_hill".equals(world.id()) ? 0xfff5b5c8 : 0xfff7e28b;
        int baseY = h + Math.round(sy * 0.25f);
        for (int i = 0; i < 7; i++) {
            int x = Math.round(((i * 0.16f + 0.03f) * w) + sx);
            int sway = minimalMode ? 0 : Math.round((float) Math.sin(timeSec * 2.0f + i) * px * 0.5f);
            fillPaint.setColor(fgGreen);
            canvas.drawRect(x - px * 2, baseY - px * 2, x + px * 4, h, fillPaint);
            fillPaint.setColor(fgLight);
            canvas.drawRect(x - px + sway, baseY - px * 3, x + px * 2 + sway, baseY - px, fillPaint);
            if (i % 2 == 0) {
                fillPaint.setColor(flowerColor);
                canvas.drawRect(x + sway, baseY - px * 4, x + px * 2 + sway, baseY - px * 2, fillPaint);
            }
        }
    }

    private void drawParticles(Canvas canvas, int w, int h, int px, boolean isNight) {
        String kind = isNight ? "firefly" : world.particleType();
        if ("butterfly".equals(kind)) {
            int bfFrame = ((int) (timeSec * 8f)) % 2;
            Bitmap bf = PixelCatSprites.butterfly(bfFrame);
            float bx = (w * 0.25f) + (float) Math.sin(timeSec * 0.85f) * dp(44);
            float by = (h * 0.50f) + (float) Math.cos(timeSec * 1.7f) * dp(16);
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
                float speed = "firefly".equals(kind) ? 14f : 26f;
                float x = ((i * 97f + timeSec * (11f + i * 3f)) % w);
                float y = "firefly".equals(kind)
                        ? h * 0.56f + (float) Math.sin(timeSec * 2f + i) * dp(26)
                        : ((i * 53f + timeSec * speed) % (h * 0.86f));
                canvas.drawRect(x, y, x + px * 1.4f, y + px * 1.4f, fillPaint);
            }
        }
    }

    private void drawDayTooltip(Canvas canvas, int w, int h, TerrainEngine.DayPoint point) {
        String dateLabel = terrain.month().getMonthValue() + "월 " + point.dayOfMonth() + "일";
        String amountLabel = hideAmounts ? "•••• 원"
                : (point.future() ? "예정" : WON.format(point.expense()) + "원");
        String text = dateLabel + " · " + amountLabel;
        float tw = textPaint.measureText(text);
        float padH = dp(12);
        float pillW = tw + padH * 2;
        float pillH = dp(30);
        float left = Math.max(dp(16), Math.min(w - dp(16) - pillW, (w - pillW) / 2f));
        float top = h * 0.44f;
        tooltipRect.set(left, top, left + pillW, top + pillH);
        fillPaint.setColor(0xf5f5f0df);
        canvas.drawRoundRect(tooltipRect, dp(15), dp(15), fillPaint);
        fillPaint.setStyle(Paint.Style.STROKE);
        fillPaint.setStrokeWidth(dp(1.5f));
        fillPaint.setColor(0xff29372f);
        canvas.drawRoundRect(tooltipRect, dp(15), dp(15), fillPaint);
        fillPaint.setStyle(Paint.Style.FILL);
        canvas.drawText(text, left + padH, top + dp(19), textPaint);
    }

    @Override @SuppressLint("ClickableViewAccessibility")
    public boolean onTouchEvent(MotionEvent event) {
        if (terrain == null || terrain.points().isEmpty()) return false;
        // Only handle touches in the lower interactive mountain area so top sky gestures stay free
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN -> {
                downX = event.getX();
                downY = event.getY();
                scrubbing = false;
                return downY >= getHeight() * 0.44f;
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
                if (x >= catDrawX - dp(14) && x <= catDrawX + catDrawW + dp(14)
                        && y >= catDrawY - dp(14) && y <= catDrawY + catDrawH + dp(14)) {
                    petUntilMs = System.currentTimeMillis() + 1500L;
                    SsmHaptics.tick(this);
                    if (listener != null) listener.onCatPetted();
                    invalidate();
                    return true;
                }
                if (y >= getHeight() * 0.48f) {
                    selectDayForX(x);
                    return true;
                }
                return false;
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
        float padX = dp(12);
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
