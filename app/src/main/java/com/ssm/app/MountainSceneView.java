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
 * Full-bleed 2.5D side-scrolling 8-bit pixel adventure world for "씀 3.0 — 치즈냥이의 소비 산행":
 * - Smooth 5-stage real-time sky & atmosphere (새벽 · 아침 · 낮 · 저녁 · 밤)
 * - Continuous side-scrolling multi-layer parallax terrain shaped by real daily spending
 * - Rich 8-bit pixel props: layered pine/oak/sakura trees, bushes, mushrooms, signposts, flowers, puffy clouds, butterflies
 * - Adorable animal friend encounters (bunny, bluebird, squirrel, chick) popping 8-bit emote speech bubbles (♥ ♪ ! ★)
 * - Preserves touch day-scrubbing, cat petting, gyroscope parallax, and reduced-motion accessibility.
 */
@SuppressLint("ViewConstructor")
final class MountainSceneView extends View implements SensorEventListener {
    interface Listener {
        void onExploreDay(int dayIndex);
        void onCatPetted();
    }

    private record TimeAtmosphere(
            int skyTop, int skyMid, int skyBottom,
            int cloudTop, int cloudMid, int cloudShadow,
            int tintColor, float tintStrength,
            float starAlpha, float sunProgress, boolean isNightMoon, boolean darkSky
    ) {}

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
    private float scrollWorldPx = 0f;
    private float catDrawX;
    private float catDrawY;
    private float catDrawW;
    private float catDrawH;
    private long petUntilMs;
    private int greetedAnimalChunk = -1;
    private long greetUntilMs;
    private PixelCatSprites.EmoteKind activeCatEmote = PixelCatSprites.EmoteKind.HEART;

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

    /** Shared 5-stage sky luminance helper so Home HUD typography always has crisp contrast. */
    static boolean isDarkSkyNow(SsmGameEngine.WorldDef world) {
        return computeAtmosphere(world, LocalTime.now()).darkSky();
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
                stepSideScrollAdventure(dt);
                invalidate();
                Choreographer.getInstance().postFrameCallback(frameCallback);
            };
            Choreographer.getInstance().postFrameCallback(frameCallback);
        } else if (!shouldAnimate && animating) {
            stopAnimationLoop();
        }
    }

    private void stepSideScrollAdventure(float dt) {
        if (terrain == null || terrain.points().isEmpty()) return;
        if (exploredDayIndex >= 0) return; // Hold steady while user inspects a specific date
        if (System.currentTimeMillis() < petUntilMs) return; // Enjoying pets!

        float speedDpPerSec = switch (terrain.metrics().mood()) {
            case VERY_RELAXED -> 44f;
            case COMFORTABLE -> 38f;
            case STRUGGLING -> 20f;
            case TIRED -> 26f;
            default -> 33f;
        };
        scrollWorldPx += dp(speedDpPerSec) * dt;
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
        TimeAtmosphere atmo = computeAtmosphere(world, LocalTime.now());

        float pxTiltX = tiltX * dp(16);
        float pxTiltY = tiltY * dp(7);

        // Layer 1: Smooth 5-stage real-time pixel sky (새벽 · 아침 · 낮 · 저녁 · 밤)
        drawPixelSky(canvas, w, h, px, atmo);

        // Layer 2: Twinkling stars + arced sun/moon
        drawCelestial(canvas, w, h, px, atmo, pxTiltX * 0.08f, pxTiltY * 0.08f);

        // Layer 3: Multi-tone puffy 8-bit pixel clouds drifting in parallax
        drawClouds(canvas, w, h, px, atmo, pxTiltX * 0.14f, pxTiltY * 0.10f);

        // Layer 4: Far pastel mountain range (0.22x scroll)
        drawBackgroundRange(canvas, w, h, px * 2, h * 0.62f, h * 0.11f,
                applyTint(world.farMountain(), atmo, 0.75f), 1.3f,
                -scrollWorldPx * 0.22f + pxTiltX * 0.20f, pxTiltY * 0.15f);

        // Layer 5: Mid rolling ridge (0.40x scroll)
        drawBackgroundRange(canvas, w, h, px * 2, h * 0.70f, h * 0.095f,
                applyTint(world.midMountain(), atmo, 0.65f), 2.1f,
                -scrollWorldPx * 0.40f + pxTiltX * 0.38f, pxTiltY * 0.24f);

        // Layer 6: Distant pixel forest ridge (0.60x scroll)
        drawDistantForest(canvas, w, h, px, applyTint(world.forestColor(), atmo, 0.60f),
                -scrollWorldPx * 0.60f + pxTiltX * 0.55f, pxTiltY * 0.34f);

        // Layer 7 & 8: Side-scrolling real-spending mountain + rich pixel props + animal friends + marching "씀냥이"
        drawAdventureTrailAndCharacters(canvas, w, h, px, atmo, pxTiltX * 0.75f, pxTiltY * 0.44f);

        // Layer 9: Foreground parallax grass & wildflowers (1.28x scroll)
        drawForegroundFoliage(canvas, w, h, px, atmo, -scrollWorldPx * 1.28f + pxTiltX, pxTiltY * 0.55f);

        // Layer 10: Atmospheric butterflies / fireflies / biome particles
        if (!minimalMode) drawParticles(canvas, w, h, px, atmo);

        // Day inspection tooltip when user scrubs horizontally
        if (exploredDayIndex >= 0 && exploredDayIndex < terrain.points().size()) {
            drawDayTooltip(canvas, w, h, terrain.points().get(exploredDayIndex));
        }
    }

    /**
     * Smoothly maps any endless worldX coordinate onto the user's real monthly spending curve
     * using cyclic Gaussian smoothing so high-spend days rise into hikeable scenic hills with zero seams!
     */
    private float sampleWorldHeight(List<TerrainEngine.DayPoint> points, float worldX, float cycleW) {
        if (points == null || points.isEmpty()) return 0.20f;
        float mod = ((worldX % cycleW) + cycleW) % cycleW;
        float normX = mod / cycleW;

        float sum = 0f;
        float weightSum = 0f;
        float sigma2 = 0.085f * 0.085f * 2f;
        for (TerrainEngine.DayPoint pt : points) {
            float rawD = Math.abs(normX - pt.normalizedX());
            float d = Math.min(rawD, 1f - rawD); // Seamless cyclic wrap!
            float w = (float) Math.exp(-(d * d) / sigma2);
            float hVal = pt.future() ? 0.16f : pt.normalizedHeight();
            sum += hVal * w;
            weightSum += w;
        }
        float dataH = weightSum > 0.0001f ? (sum / weightSum) : 0.18f;
        float organicRoll = 0.045f * (float) Math.sin(normX * Math.PI * 4.0 + 0.5)
                + 0.025f * (float) Math.cos(normX * Math.PI * 2.0);
        return Math.max(0.12f, Math.min(0.84f, dataH + organicRoll));
    }

    private void drawAdventureTrailAndCharacters(Canvas canvas, int w, int h, int px,
                                                 TimeAtmosphere atmo, float sx, float sy) {
        List<TerrainEngine.DayPoint> points = terrain.points();
        if (points.isEmpty()) return;

        float cycleW = Math.max(w * 1.45f, dp(520));
        float topY = h * 0.49f + sy;
        float bottomY = h * 0.89f + sy;
        float spanY = Math.max(dp(60), bottomY - topY);

        int grassColor = applyTint(world.grassColor(), atmo, 0.52f);
        int grassTop = lighten(grassColor, 0.16f);
        int earthColor = applyTint(world.earthColor(), atmo, 0.55f);
        int rockColor = darken(earthColor, 0.22f);

        float catScreenX = exploredDayIndex >= 0
                ? dp(16) + points.get(exploredDayIndex).normalizedX() * Math.max(dp(120), w - dp(32))
                : w * 0.34f;
        float baseWorldLeft = exploredDayIndex >= 0 ? 0f : (scrollWorldPx - catScreenX);

        // 1. Draw rich 8-bit pixel scenery props anchored on the hills BEHIND 씀냥이!
        float propStride = dp(76);
        int firstChunk = (int) Math.floor((baseWorldLeft - dp(90)) / propStride);
        int lastChunk = (int) Math.ceil((baseWorldLeft + w + dp(90)) / propStride);
        int propScale = Math.max(2, Math.round(dp(2.5f)));

        for (int chunk = firstChunk; chunk <= lastChunk; chunk++) {
            int hash = Math.abs(chunk * 73856093 ^ 19349663);
            float jitter = ((hash % 40) - 20) / 100f * propStride * 0.45f;
            float propWorldX = chunk * propStride + jitter;
            float propScreenX = exploredDayIndex >= 0
                    ? (propWorldX % Math.max(1f, w))
                    : (propWorldX - baseWorldLeft + sx);
            if (propScreenX < -dp(70) || propScreenX > w + dp(70)) continue;

            float normH = sampleWorldHeight(points, propWorldX, cycleW);
            float groundY = Math.round((bottomY - normH * spanY) / px) * px;

            int kind = hash % 6;
            if (kind == 0 || kind == 1) {
                Bitmap tree = kind == 0 ? PixelCatSprites.pineTree(world.id()) : PixelCatSprites.oakTree(world.id());
                int tScale = propScale + (hash % 2);
                PixelCatSprites.drawPixelBitmap(canvas, tree,
                        propScreenX - (tree.getWidth() * tScale) / 2f,
                        groundY - tree.getHeight() * tScale + px * 2, tScale, pixelPaint);
            } else if (kind == 2) {
                Bitmap bush = PixelCatSprites.bush((hash / 7) % 2 == 0);
                PixelCatSprites.drawPixelBitmap(canvas, bush,
                        propScreenX - (bush.getWidth() * propScale) / 2f,
                        groundY - bush.getHeight() * propScale + px * 2, propScale, pixelPaint);
            } else if (kind == 3) {
                Bitmap shroom = PixelCatSprites.mushroom();
                PixelCatSprites.drawPixelBitmap(canvas, shroom,
                        propScreenX - (shroom.getWidth() * propScale) / 2f,
                        groundY - shroom.getHeight() * propScale + px, propScale, pixelPaint);
            } else if (kind == 4) {
                Bitmap sign = PixelCatSprites.signpost();
                PixelCatSprites.drawPixelBitmap(canvas, sign,
                        propScreenX - (sign.getWidth() * propScale) / 2f,
                        groundY - sign.getHeight() * propScale + px, propScale, pixelPaint);
            } else {
                Bitmap flw = PixelCatSprites.wildflower(hash);
                PixelCatSprites.drawPixelBitmap(canvas, flw,
                        propScreenX - (flw.getWidth() * propScale) / 2f,
                        groundY - flw.getHeight() * propScale + px, propScale, pixelPaint);
            }
        }

        // 2. Draw crisp stepped 8-bit spending mountain terrain
        int colStep = Math.max(px * 2, 4);
        int startCol = Math.round(-dp(24));
        int endCol = Math.round(w + dp(24));
        for (int x = startCol; x < endCol; x += colStep) {
            float worldX = exploredDayIndex >= 0
                    ? ((x - dp(16)) / Math.max(dp(120), w - dp(32))) * cycleW
                    : (baseWorldLeft + x - sx);
            float normH = sampleWorldHeight(points, worldX, cycleW);
            int surfaceY = Math.round((bottomY - normH * spanY) / px) * px;

            fillPaint.setColor(grassTop);
            canvas.drawRect(x, surfaceY, x + colStep, surfaceY + px * 2, fillPaint);
            fillPaint.setColor(grassColor);
            canvas.drawRect(x, surfaceY + px * 2, x + colStep, surfaceY + px * 6, fillPaint);
            fillPaint.setColor(earthColor);
            canvas.drawRect(x, surfaceY + px * 6, x + colStep, h, fillPaint);
            int pebbleKey = Math.abs(Math.round(worldX / colStep));
            if (pebbleKey % 7 == 0 && surfaceY + px * 12 < h) {
                fillPaint.setColor(rockColor);
                canvas.drawRect(x + px, surfaceY + px * 10, x + colStep, surfaceY + px * 12, fillPaint);
            }
        }

        // 3. Draw cute Animal Friends along the scrolling trail + interactive emote bubbles!
        long nowMs = System.currentTimeMillis();
        boolean nearAnimalNow = false;
        if (exploredDayIndex < 0) {
            float animalStride = dp(290);
            int firstAni = (int) Math.floor((baseWorldLeft - dp(40)) / animalStride);
            int lastAni = (int) Math.ceil((baseWorldLeft + w + dp(60)) / animalStride);
            int aniScale = Math.max(2, Math.round(dp(3.0f)));
            int emoteScale = Math.max(2, Math.round(dp(2.3f)));
            PixelCatSprites.AnimalKind[] kinds = PixelCatSprites.AnimalKind.values();
            PixelCatSprites.EmoteKind[] emotes = PixelCatSprites.EmoteKind.values();

            for (int aChunk = firstAni; aChunk <= lastAni; aChunk++) {
                if (aChunk <= 0) continue; // Keep initial spawn area clean so first friend enters smoothly from right!
                float aniWorldX = aChunk * animalStride + dp(85);
                float aniScreenX = aniWorldX - baseWorldLeft + sx;
                if (aniScreenX < -dp(60) || aniScreenX > w + dp(60)) continue;

                float normH = sampleWorldHeight(points, aniWorldX, cycleW);
                float aniGroundY = Math.round((bottomY - normH * spanY) / px) * px;
                PixelCatSprites.AnimalKind kind = kinds[Math.abs(aChunk * 5 + 1) % kinds.length];

                float distToCat = Math.abs(aniScreenX - (catScreenX + sx));
                boolean meeting = distToCat < dp(96);
                if (meeting) {
                    nearAnimalNow = true;
                    if (greetedAnimalChunk != aChunk) {
                        greetedAnimalChunk = aChunk;
                        greetUntilMs = nowMs + 2200L;
                        activeCatEmote = emotes[Math.abs(aChunk) % emotes.length];
                    }
                }

                int aniFrame = ((int) (timeSec * (meeting ? 6.5f : 3.2f) + aChunk)) % 2;
                Bitmap aniBmp = PixelCatSprites.animal(kind, aniFrame);
                int aniHop = (!minimalMode && ValueAnimator.areAnimatorsEnabled() && (meeting || kind == PixelCatSprites.AnimalKind.BUNNY))
                        ? Math.round((float) Math.abs(Math.sin(timeSec * (meeting ? 9f : 4.5f) + aChunk)) * px * (meeting ? 2.4f : 1.1f))
                        : 0;

                float aLeft = aniScreenX - (aniBmp.getWidth() * aniScale) / 2f;
                float aTop = aniGroundY - aniBmp.getHeight() * aniScale - aniHop;
                // Ground shadow under animal friend
                fillPaint.setColor(0x321e1410);
                canvas.drawRect(aniScreenX - aniScale * 4, aniGroundY - px, aniScreenX + aniScale * 4, aniGroundY + px, fillPaint);
                PixelCatSprites.drawPixelBitmap(canvas, aniBmp, aLeft, aTop, aniScale, false, pixelPaint);

                // Pop crisp 8-bit speech bubble over animal friend when meeting 씀냥이!
                if (meeting || (greetedAnimalChunk == aChunk && nowMs < greetUntilMs)) {
                    PixelCatSprites.EmoteKind aniEmote = (aChunk % 2 == 0)
                            ? PixelCatSprites.EmoteKind.EXCL : PixelCatSprites.EmoteKind.MUSIC;
                    Bitmap bubble = PixelCatSprites.emoteBubble(aniEmote);
                    float floatY = (float) Math.sin(timeSec * 6f) * px;
                    PixelCatSprites.drawPixelBitmap(canvas, bubble,
                            aniScreenX - (bubble.getWidth() * emoteScale) / 2f,
                            aTop - bubble.getHeight() * emoteScale - px * 2 + floatY,
                            emoteScale, pixelPaint);
                }
            }
        }

        // 4. Draw marching / hiking "씀냥이" at catScreenX on the trail!
        float catWorldX = exploredDayIndex >= 0
                ? points.get(exploredDayIndex).normalizedX() * cycleW
                : scrollWorldPx;
        float hHere = sampleWorldHeight(points, catWorldX, cycleW);
        float hAhead = sampleWorldHeight(points, catWorldX + dp(26), cycleW);
        float localSlope = hAhead - hHere;
        float catGroundY = Math.round((bottomY - hHere * spanY) / px) * px;

        int catScale = Math.max(3, Math.round(dp(3.8f)));
        boolean isMoving = !minimalMode && ValueAnimator.areAnimatorsEnabled()
                && exploredDayIndex < 0 && nowMs >= petUntilMs;
        PixelCatSprites.Pose pose = resolveCatPose(isMoving, localSlope, nearAnimalNow || nowMs < greetUntilMs);
        String hat = profile != null ? profile.equippedHat() : "";
        String scarf = profile != null ? profile.equippedScarf() : "";
        String pack = profile != null ? profile.equippedPack() : "";
        Bitmap sprite = PixelCatSprites.cat(pose, hat, scarf, pack);

        int hopOffset = 0;
        if (isMoving && pose != PixelCatSprites.Pose.TIRED_0 && pose != PixelCatSprites.Pose.TIRED_1) {
            float speed = (nearAnimalNow || pose == PixelCatSprites.Pose.HAPPY_0 || pose == PixelCatSprites.Pose.HAPPY_1)
                    ? 8.8f : 6.2f;
            hopOffset = Math.round((float) Math.abs(Math.sin(timeSec * speed)) * px * 1.7f);
        }

        float drawCenterX = catScreenX + sx;
        // Soft pixel shadow anchored directly to grass trail
        fillPaint.setColor(0x3a1e1410);
        canvas.drawRect(drawCenterX - catScale * 7, catGroundY - px, drawCenterX + catScale * 7, catGroundY + px, fillPaint);

        float left = drawCenterX - (PixelCatSprites.WIDTH * catScale) / 2f;
        float top = catGroundY - (PixelCatSprites.FOOT_BASELINE_Y * catScale) - hopOffset;
        // Always face RIGHT (flipX = true) while marching forward on the side-scrolling adventure!
        PixelCatSprites.drawPixelBitmap(canvas, sprite, left, top, catScale, true, pixelPaint);

        // Pop crisp 8-bit emote bubble above 씀냥이 when greeting a friend or being petted!
        if (nowMs < petUntilMs || nowMs < greetUntilMs || nearAnimalNow) {
            PixelCatSprites.EmoteKind catEmote = nowMs < petUntilMs ? PixelCatSprites.EmoteKind.HEART : activeCatEmote;
            Bitmap bubble = PixelCatSprites.emoteBubble(catEmote);
            int bScale = Math.max(2, Math.round(dp(2.4f)));
            float bob = (float) Math.sin(timeSec * 6.5f) * px;
            PixelCatSprites.drawPixelBitmap(canvas, bubble,
                    drawCenterX - (bubble.getWidth() * bScale) / 2f,
                    top - bubble.getHeight() * bScale - px + bob,
                    bScale, pixelPaint);
        }

        catDrawX = left;
        catDrawY = top;
        catDrawW = PixelCatSprites.WIDTH * catScale;
        catDrawH = PixelCatSprites.HEIGHT * catScale;
    }

    private PixelCatSprites.Pose resolveCatPose(boolean isMoving, float localSlope, boolean excited) {
        if (System.currentTimeMillis() < petUntilMs) return PixelCatSprites.Pose.PET;
        int frame = ((int) (timeSec * 4.8f)) % 2;
        TerrainEngine.Mood mood = terrain.metrics().mood();
        if (mood == TerrainEngine.Mood.STRUGGLING) {
            return frame == 0 ? PixelCatSprites.Pose.TIRED_0 : PixelCatSprites.Pose.TIRED_1;
        }
        if (!isMoving) {
            if (((int) timeSec) % 4 == 0) return PixelCatSprites.Pose.BLINK;
            return frame == 0 ? PixelCatSprites.Pose.IDLE_0 : PixelCatSprites.Pose.IDLE_1;
        }
        if (excited || mood == TerrainEngine.Mood.VERY_RELAXED || localSlope < -0.03f) {
            return frame == 0 ? PixelCatSprites.Pose.HAPPY_0 : PixelCatSprites.Pose.HAPPY_1;
        }
        if (localSlope > 0.03f || mood == TerrainEngine.Mood.TIRED) {
            return frame == 0 ? PixelCatSprites.Pose.CLIMB_0 : PixelCatSprites.Pose.CLIMB_1;
        }
        return frame == 0 ? PixelCatSprites.Pose.WALK_0 : PixelCatSprites.Pose.WALK_1;
    }

    /** Smoothly interpolates across 5 real-time stages: 새벽(Dawn) → 아침(Morning) → 낮(Day) → 저녁(Evening) → 밤(Night). */
    private static TimeAtmosphere computeAtmosphere(SsmGameEngine.WorldDef world, LocalTime now) {
        boolean forceNightWorld = world != null
                && ("moonlight_lake".equals(world.id()) || "aurora_range".equals(world.id()));
        float hr = forceNightWorld ? 22.5f : (now.getHour() + now.getMinute() / 60f);

        int dayTop = world != null ? world.skyDayTop() : 0xff7fb9db;
        int dayBottom = world != null ? world.skyDayBottom() : 0xffeef4e6;
        int dayMid = lerpColor(dayTop, dayBottom, 0.45f);

        // 5 keyframe stages across 24 hours
        TimeAtmosphere night = new TimeAtmosphere(
                0xff141d33, 0xff223252, 0xff344e70,
                0xff465c7d, 0xff354866, 0xff25354c,
                0xff18253d, 0.56f, 1.0f, 0.78f, true, true);
        TimeAtmosphere dawn = new TimeAtmosphere(
                0xff29325c, 0xff6e5e87, 0xffed9f84,
                0xfffce1df, 0xffe8c5cc, 0xffb392ab,
                0xff69527a, 0.34f, 0.55f, 0.14f, false, true);
        TimeAtmosphere morning = new TimeAtmosphere(
                0xff6aa9d4, 0xffa7d6ec, 0xfffceac2,
                0xfffffdf7, 0xfff5efe2, 0xffcadbe6,
                0xfff5d49a, 0.10f, 0f, 0.30f, false, false);
        TimeAtmosphere day = new TimeAtmosphere(
                dayTop, dayMid, dayBottom,
                0xffffffff, 0xfff2f6f8, 0xffc6d6e2,
                0x00000000, 0f, 0f, 0.54f, false, false);
        TimeAtmosphere evening = new TimeAtmosphere(
                0xff3f4e7a, 0xff926780, 0xfff09a59,
                0xffffe7cf, 0xffedb994, 0xffa16c7d,
                0xffc46a45, 0.28f, 0.22f, 0.84f, false, true);

        if (hr < 4.5f) return night;
        if (hr < 6.5f) return lerpAtmo(night, dawn, (hr - 4.5f) / 2.0f);
        if (hr < 8.5f) return lerpAtmo(dawn, morning, (hr - 6.5f) / 2.0f);
        if (hr < 11.0f) return lerpAtmo(morning, day, (hr - 8.5f) / 2.5f);
        if (hr < 16.0f) return day;
        if (hr < 18.25f) return lerpAtmo(day, evening, (hr - 16.0f) / 2.25f);
        if (hr < 20.25f) return lerpAtmo(evening, night, (hr - 18.25f) / 2.0f);
        return night;
    }

    private static TimeAtmosphere lerpAtmo(TimeAtmosphere a, TimeAtmosphere b, float t) {
        float c = Math.max(0f, Math.min(1f, t));
        return new TimeAtmosphere(
                lerpColor(a.skyTop, b.skyTop, c),
                lerpColor(a.skyMid, b.skyMid, c),
                lerpColor(a.skyBottom, b.skyBottom, c),
                lerpColor(a.cloudTop, b.cloudTop, c),
                lerpColor(a.cloudMid, b.cloudMid, c),
                lerpColor(a.cloudShadow, b.cloudShadow, c),
                lerpColor(a.tintColor, b.tintColor, c),
                a.tintStrength + (b.tintStrength - a.tintStrength) * c,
                a.starAlpha + (b.starAlpha - a.starAlpha) * c,
                a.sunProgress + (b.sunProgress - a.sunProgress) * c,
                c > 0.5f ? b.isNightMoon : a.isNightMoon,
                c > 0.5f ? b.darkSky : a.darkSky
        );
    }

    private void drawPixelSky(Canvas canvas, int w, int h, int px, TimeAtmosphere atmo) {
        int bands = 10;
        int bandH = Math.max(px, (h + bands - 1) / bands);
        for (int i = 0; i < bands; i++) {
            float t = i / (float) (bands - 1);
            int c = t < 0.5f
                    ? lerpColor(atmo.skyTop, atmo.skyMid, t * 2f)
                    : lerpColor(atmo.skyMid, atmo.skyBottom, (t - 0.5f) * 2f);
            fillPaint.setColor(c);
            canvas.drawRect(0, i * bandH, w, Math.min(h, (i + 1) * bandH), fillPaint);
        }
        if ("aurora_range".equals(world.id())) {
            int bandY = Math.round(h * 0.28f);
            fillPaint.setColor(0x445eead4);
            for (int x = 0; x < w; x += px * 4) {
                int wave = Math.round((float) Math.sin(x * 0.015f + timeSec * 1.4f) * px * 3);
                canvas.drawRect(x, bandY + wave, x + px * 4, bandY + wave + px * 5, fillPaint);
            }
        }
    }

    private void drawCelestial(Canvas canvas, int w, int h, int px, TimeAtmosphere atmo, float sx, float sy) {
        if (atmo.starAlpha > 0.05f) {
            int alpha = Math.round(255 * Math.min(1f, atmo.starAlpha));
            fillPaint.setColor((alpha << 24) | 0xf5f0df);
            for (int i = 0; i < 20; i++) {
                int x = Math.round(((i * 73 + 29) % 94 + 3) / 100f * w + sx * 0.6f);
                int y = Math.round(((i * 37 + 11) % 44 + 6) / 100f * h + sy * 0.6f);
                if (((int) (timeSec * 2.5f + i)) % 3 != 0) {
                    int sz = (i % 4 == 0) ? (int) (px * 1.5f) : px;
                    canvas.drawRect(x, y, x + sz, y + sz, fillPaint);
                }
            }
        }
        int cx = Math.round(w * (0.14f + atmo.sunProgress * 0.72f) + sx);
        float arc = (float) Math.sin(atmo.sunProgress * Math.PI);
        int cy = Math.round(h * (0.42f - arc * 0.14f) + sy);
        if (atmo.isNightMoon) {
            fillPaint.setColor(0xfff5dc8c);
            canvas.drawRect(cx - px * 4, cy - px * 4, cx + px * 4, cy + px * 4, fillPaint);
            fillPaint.setColor(atmo.skyMid);
            canvas.drawRect(cx - px, cy - px * 4, cx + px * 5, cy + px * 2, fillPaint);
        } else {
            int core = atmo.darkSky ? 0xffef8551 : 0xfffce495;
            fillPaint.setColor(core);
            canvas.drawRect(cx - px * 5, cy - px * 5, cx + px * 5, cy + px * 5, fillPaint);
            fillPaint.setColor(0x48fff7d6);
            canvas.drawRect(cx - px * 7, cy - px * 3, cx + px * 7, cy + px * 3, fillPaint);
            canvas.drawRect(cx - px * 3, cy - px * 7, cx + px * 3, cy + px * 7, fillPaint);
        }
    }

    private void drawClouds(Canvas canvas, int w, int h, int px, TimeAtmosphere atmo, float sx, float sy) {
        Bitmap cloudBmp = PixelCatSprites.cloud(atmo.cloudTop, atmo.cloudMid, atmo.cloudShadow);
        int cScale = Math.max(2, Math.round(dp(2.6f)));
        float span = w + cloudBmp.getWidth() * cScale + dp(90);
        float drift = scrollWorldPx * 0.14f + (minimalMode ? 0f : timeSec * dp(4));
        for (int i = 0; i < 4; i++) {
            float rawX = (i * span * 0.27f) - drift;
            float x = ((rawX % span) + span) % span - dp(70) + sx;
            float y = h * (0.29f + (i % 3) * 0.065f) + sy;
            int sc = (i % 2 == 0) ? cScale : Math.max(2, cScale - 1);
            PixelCatSprites.drawPixelBitmap(canvas, cloudBmp, x, y, sc, pixelPaint);
        }
    }

    private void drawBackgroundRange(Canvas canvas, int w, int h, int step, float baseY, float amp,
                                     int color, float freq, float offsetX, float sy) {
        fillPaint.setColor(color);
        for (int x = -step * 4; x < w + step * 4; x += step) {
            float nx = (x - offsetX) / Math.max(1f, w);
            float ridge = (float) (Math.sin(nx * Math.PI * freq + 0.6) * 0.55
                    + Math.cos(nx * Math.PI * freq * 2.1) * 0.35);
            int y = Math.round((baseY - ridge * amp + sy) / step) * step;
            canvas.drawRect(x, y, x + step, h, fillPaint);
        }
    }

    private void drawDistantForest(Canvas canvas, int w, int h, int px, int treeColor, float offsetX, float sy) {
        fillPaint.setColor(treeColor);
        int spacing = px * 11;
        int baseY = Math.round(h * 0.80f + sy);
        int first = (int) Math.floor((-offsetX - spacing * 2) / spacing);
        int last = (int) Math.ceil((w - offsetX + spacing * 2) / spacing);
        for (int idx = first; idx <= last; idx++) {
            int tx = Math.round(idx * spacing + offsetX);
            int treeH = px * (6 + (Math.abs(idx * 17) % 5));
            canvas.drawRect(tx + px * 2, baseY - treeH, tx + px * 4, baseY - treeH + px * 2, fillPaint);
            canvas.drawRect(tx + px, baseY - treeH + px * 2, tx + px * 5, baseY - treeH + px * 5, fillPaint);
            canvas.drawRect(tx, baseY - treeH + px * 5, tx + px * 6, baseY, fillPaint);
        }
    }

    private void drawForegroundFoliage(Canvas canvas, int w, int h, int px,
                                       TimeAtmosphere atmo, float offsetX, float sy) {
        int fgGreen = applyTint(0xff3e6447, atmo, 0.50f);
        int fgLight = applyTint(0xff6b8f5e, atmo, 0.45f);
        int flowerColor = "sakura_hill".equals(world.id()) ? 0xfff5b5c8 : 0xfff7e28b;
        int spacing = Math.round(dp(64));
        int baseY = h + Math.round(sy * 0.25f);
        int first = (int) Math.floor((-offsetX - spacing) / spacing);
        int last = (int) Math.ceil((w - offsetX + spacing) / spacing);
        for (int idx = first; idx <= last; idx++) {
            int x = Math.round(idx * spacing + offsetX);
            int sway = minimalMode ? 0 : Math.round((float) Math.sin(timeSec * 2.2f + idx) * px * 0.5f);
            fillPaint.setColor(fgGreen);
            canvas.drawRect(x - px * 2, baseY - px * 2, x + px * 4, h, fillPaint);
            fillPaint.setColor(fgLight);
            canvas.drawRect(x - px + sway, baseY - px * 3, x + px * 2 + sway, baseY - px, fillPaint);
            if (Math.abs(idx) % 2 == 0) {
                fillPaint.setColor(flowerColor);
                canvas.drawRect(x + sway, baseY - px * 4, x + px * 2 + sway, baseY - px * 2, fillPaint);
            }
        }
    }

    private void drawParticles(Canvas canvas, int w, int h, int px, TimeAtmosphere atmo) {
        String kind = atmo.isNightMoon ? "firefly" : world.particleType();
        if ("butterfly".equals(kind)) {
            int bfScale = Math.max(2, px / 2);
            for (int i = 0; i < 2; i++) {
                int bfFrame = ((int) (timeSec * 8f + i * 3)) % 2;
                Bitmap bf = PixelCatSprites.butterfly(bfFrame);
                float bx = ((w * (0.28f + i * 0.44f) - scrollWorldPx * 0.35f) % (w + dp(40)) + (w + dp(40))) % (w + dp(40)) - dp(20);
                float by = h * (0.48f + i * 0.08f) + (float) Math.cos(timeSec * 2.1f + i * 2f) * dp(14);
                PixelCatSprites.drawPixelBitmap(canvas, bf, bx, by, bfScale, pixelPaint);
            }
        } else {
            int color = switch (kind) {
                case "petal" -> 0xfff7c6d4;
                case "snow" -> 0xffffffff;
                case "autumn" -> 0xffd9703c;
                case "firefly" -> 0xffe9e57d;
                default -> 0xffb8d49c;
            };
            fillPaint.setColor(color);
            for (int i = 0; i < 10; i++) {
                float speed = "firefly".equals(kind) ? 14f : 26f;
                float x = (((i * 97f - timeSec * (11f + i * 3f)) % w) + w) % w;
                float y = "firefly".equals(kind)
                        ? h * 0.56f + (float) Math.sin(timeSec * 2f + i) * dp(24)
                        : ((i * 53f + timeSec * speed) % (h * 0.86f));
                canvas.drawRect(x, y, x + px * 1.4f, y + px * 1.4f, fillPaint);
            }
        }
    }

    private void drawDayTooltip(Canvas canvas, int w, int h, TerrainEngine.DayPoint point) {
        String amount = hideAmounts ? "숨김" : (WON.format(point.expense()) + "원");
        String label = point.dayOfMonth() + "일 · " + amount;
        float textW = textPaint.measureText(label);
        float pillW = textW + dp(24);
        float pillH = dp(30);
        float cx = Math.max(pillW / 2f + dp(12), Math.min(w - pillW / 2f - dp(12),
                dp(16) + point.normalizedX() * Math.max(dp(120), w - dp(32))));
        float cy = h * 0.44f;
        tooltipRect.set(cx - pillW / 2f, cy - pillH / 2f, cx + pillW / 2f, cy + pillH / 2f);

        fillPaint.setColor(0xeefffbf0);
        canvas.drawRoundRect(tooltipRect, dp(15), dp(15), fillPaint);
        textPaint.setColor(0xff203028);
        canvas.drawText(label, tooltipRect.left + dp(12), tooltipRect.centerY() + dp(4.5f), textPaint);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override public boolean onTouchEvent(MotionEvent event) {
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
                    selectDayAtX(event.getX());
                    return true;
                }
                return true;
            }
            case MotionEvent.ACTION_UP -> {
                if (scrubbing) {
                    scrubbing = false;
                    return true;
                }
                // Check if user tapped 씀냥이 directly!
                float pad = dp(18);
                if (event.getX() >= catDrawX - pad && event.getX() <= catDrawX + catDrawW + pad
                        && event.getY() >= catDrawY - pad && event.getY() <= catDrawY + catDrawH + pad) {
                    petUntilMs = System.currentTimeMillis() + 1800L;
                    SsmHaptics.confirm(this);
                    if (listener != null) listener.onCatPetted();
                    invalidate();
                    return true;
                }
                // Tapping open sky or ground toggles greeting bounce / explores day
                if (event.getY() > getHeight() * 0.44f) {
                    selectDayAtX(event.getX());
                }
                return true;
            }
            case MotionEvent.ACTION_CANCEL -> {
                scrubbing = false;
                return true;
            }
            default -> {
                return super.onTouchEvent(event);
            }
        }
    }

    private void selectDayAtX(float x) {
        List<TerrainEngine.DayPoint> points = terrain.points();
        float padX = dp(16);
        float usableW = Math.max(dp(120), getWidth() - padX * 2f);
        float norm = Math.max(0f, Math.min(1f, (x - padX) / usableW));
        int best = 0;
        float bestDist = Float.MAX_VALUE;
        for (int i = 0; i < points.size(); i++) {
            float d = Math.abs(points.get(i).normalizedX() - norm);
            if (d < bestDist) {
                bestDist = d;
                best = i;
            }
        }
        if (best != exploredDayIndex) {
            exploredDayIndex = best;
            SsmHaptics.tick(this);
            if (listener != null) listener.onExploreDay(best);
            invalidate();
        }
    }

    private static int applyTint(int color, TimeAtmosphere atmo, float weight) {
        if (atmo.tintStrength <= 0.01f) return color;
        return lerpColor(color, atmo.tintColor, Math.min(0.75f, atmo.tintStrength * weight));
    }

    private static int lighten(int color, float amount) {
        return lerpColor(color, 0xffffffff, amount);
    }

    private static int darken(int color, float amount) {
        return lerpColor(color, 0xff000000, amount);
    }

    private static int lerpColor(int a, int b, float t) {
        float c = Math.max(0f, Math.min(1f, t));
        int aa = (a >>> 24) & 0xff, ar = (a >>> 16) & 0xff, ag = (a >>> 8) & 0xff, ab = a & 0xff;
        int ba = (b >>> 24) & 0xff, br = (b >>> 16) & 0xff, bg = (b >>> 8) & 0xff, bb = b & 0xff;
        return (Math.round(aa + (ba - aa) * c) << 24)
                | (Math.round(ar + (br - ar) * c) << 16)
                | (Math.round(ag + (bg - ag) * c) << 8)
                | Math.round(ab + (bb - ab) * c);
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }
}
