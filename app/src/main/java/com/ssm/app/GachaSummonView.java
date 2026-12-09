package com.ssm.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;

import java.util.List;
import java.util.Random;

/**
 * 🌈 풀스크린 전용 60fps 픽셀 가챠 연출 뷰:
 * - IDLE: 밤하늘 별빛 제단 + 회전 픽셀 소환진 + 치즈냥이 대기
 * - CHARGE_AND_TELL: 미묘한 전설 전조 3종 (냥이 황금 눈빛 + 먼 하늘 금빛 유성 / 구슬 금빛 실금 정적 / 이중 유성 역전)
 * - FAKEOUT_SPLIT: 파랑/보라에서 화면 세로 번개 가르며 보라/황금 신화로 역전 승급!
 * - REVEAL_CARDS: 1연차 초대형 신전 카드 / 10연차 2×5 풀스크린 순차 뒤집기 (유니크·전설 전용 슬로우+번개 기둥+폭죽)
 */
final class GachaSummonView extends View {

    interface Listener {
        void onAnimationFinished(GachaEngine.SummonBatch batch);
    }

    private enum Phase { IDLE, CHARGE_AND_TELL, FAKEOUT_SPLIT, BURST_FLASH, REVEAL_CARDS }

    private static final class Spark {
        boolean active;
        float x, y, vx, vy, life, maxLife, size;
        int color;
    }

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pixelPaint = new Paint();
    private final RectF tmpRect = new RectF();
    private final Random rng = new Random();
    private final Spark[] sparks = new Spark[72];

    private final float[] starX = new float[42];
    private final float[] starY = new float[42];
    private final float[] starPhase = new float[42];

    private Phase phase = Phase.IDLE;
    private float timeSec = 0f;
    private float phaseTime = 0f;
    private long lastFrameNs = 0L;
    private float shakeTimer = 0f;
    private float shakeMagPx = 0f;
    private float flashAlpha = 0f;
    private int flashColor = 0xffffffff;

    private GachaEngine.SummonBatch batch;
    private int revealedCount = 0;
    private float nextRevealTimer = 0f;
    private float mythicBeamTimer = 0f;
    private float mythicBeamX = 0f;
    private float mythicBeamY = 0f;
    private boolean notifiedFinish = false;
    private Listener listener;

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            stepFrame();
            invalidate();
            if (isAttachedToWindow()) {
                postOnAnimation(this);
            }
        }
    };

    GachaSummonView(Context context) {
        super(context);
        pixelPaint.setFilterBitmap(false);
        pixelPaint.setDither(false);
        strokePaint.setStyle(Paint.Style.STROKE);
        Typeface tf = LedgerUi.pixelTypeface(context, true);
        if (tf != null) textPaint.setTypeface(tf);
        textPaint.setTextAlign(Paint.Align.CENTER);

        for (int i = 0; i < sparks.length; i++) sparks[i] = new Spark();
        for (int i = 0; i < starX.length; i++) {
            starX[i] = rng.nextFloat();
            starY[i] = rng.nextFloat() * 0.78f;
            starPhase[i] = rng.nextFloat() * 6.28f;
        }
    }

    void setListener(Listener l) {
        this.listener = l;
    }

    boolean isAnimating() {
        return phase == Phase.CHARGE_AND_TELL || phase == Phase.FAKEOUT_SPLIT
                || phase == Phase.BURST_FLASH
                || (phase == Phase.REVEAL_CARDS && batch != null && revealedCount < batch.items().size());
    }

    void startSummon(GachaEngine.SummonBatch newBatch) {
        this.batch = newBatch;
        this.phase = Phase.CHARGE_AND_TELL;
        this.phaseTime = 0f;
        this.revealedCount = 0;
        this.nextRevealTimer = 0f;
        this.mythicBeamTimer = 0f;
        this.notifiedFinish = false;
        this.flashAlpha = 0f;
        for (Spark s : sparks) s.active = false;
        SsmHaptics.tick(this);
        AdventureDex.playSfx(getContext(), "jump");
        invalidate();
    }

    void skipToAllRevealed() {
        if (batch == null) return;
        phase = Phase.REVEAL_CARDS;
        revealedCount = batch.items().size();
        nextRevealTimer = 0f;
        flashAlpha = 0.35f;
        flashColor = GachaEngine.colorForRarity(batch.highestRarity());
        finishIfNeeded();
        invalidate();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        lastFrameNs = System.nanoTime();
        removeCallbacks(ticker);
        postOnAnimation(ticker);
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(ticker);
        super.onDetachedFromWindow();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN && isAnimating()) {
            // 연출 중 화면 탭 -> 즉시 스킵(전체 공개)
            skipToAllRevealed();
            SsmHaptics.tick(this);
            return true;
        }
        return super.onTouchEvent(event);
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    private void stepFrame() {
        long now = System.nanoTime();
        float dt = lastFrameNs == 0L ? 0.016f : Math.min(0.05f, (now - lastFrameNs) / 1_000_000_000f);
        lastFrameNs = now;
        timeSec += dt;
        phaseTime += dt;

        if (shakeTimer > 0f) shakeTimer = Math.max(0f, shakeTimer - dt);
        if (flashAlpha > 0f) flashAlpha = Math.max(0f, flashAlpha - dt * 2.2f);
        if (mythicBeamTimer > 0f) mythicBeamTimer = Math.max(0f, mythicBeamTimer - dt);

        // 파티클 업데이트
        for (Spark s : sparks) {
            if (!s.active) continue;
            s.life -= dt;
            if (s.life <= 0f) {
                s.active = false;
                continue;
            }
            s.x += s.vx * dt;
            s.y += s.vy * dt;
            s.vy += dp(190f) * dt;
        }

        if (batch == null) return;
        int w = getWidth();
        int h = getHeight();

        switch (phase) {
            case IDLE -> { /* 대기 */ }
            case CHARGE_AND_TELL -> {
                // 전설 실금 정적(0.98~1.20s)에서는 미세 떨림!
                if (batch.tell() == GachaEngine.ForeshadowTell.GOLD_CRACK_FREEZE
                        && phaseTime >= 0.96f && phaseTime <= 1.22f) {
                    shakeTimer = 0.08f;
                    shakeMagPx = dp(2.2f);
                }
                if (phaseTime >= 1.38f) {
                    if (batch.fakeOutUpgrade()) {
                        phase = Phase.FAKEOUT_SPLIT;
                        phaseTime = 0f;
                        shakeTimer = 0.42f;
                        shakeMagPx = dp(batch.highestRarity() == AnimalCatalog.Rarity.MYTHIC ? 10f : 6f);
                        flashAlpha = 0.85f;
                        flashColor = GachaEngine.colorForRarity(batch.highestRarity());
                        spawnBurst(w * 0.5f, h * 0.44f, 44, flashColor,
                                batch.highestRarity() == AnimalCatalog.Rarity.MYTHIC ? 0xfffff7ad : 0xffe4b8ff);
                        SsmHaptics.confirm(this);
                        AdventureDex.playSfx(getContext(), "treasure");
                    } else {
                        enterBurstFlash(w, h);
                    }
                }
            }
            case FAKEOUT_SPLIT -> {
                if (phaseTime >= 0.62f) {
                    enterBurstFlash(w, h);
                }
            }
            case BURST_FLASH -> {
                if (phaseTime >= 0.34f) {
                    phase = Phase.REVEAL_CARDS;
                    phaseTime = 0f;
                    revealedCount = 0;
                    nextRevealTimer = 0.04f;
                }
            }
            case REVEAL_CARDS -> {
                List<GachaEngine.PullItem> items = batch.items();
                if (revealedCount < items.size()) {
                    nextRevealTimer -= dt;
                    if (nextRevealTimer <= 0f) {
                        GachaEngine.PullItem item = items.get(revealedCount);
                        revealedCount++;
                        AnimalCatalog.Rarity r = item.species().rarity();
                        float[] pos = cardCenter(revealedCount - 1, items.size(), w, h);
                        if (r == AnimalCatalog.Rarity.MYTHIC) {
                            // 전설 카드 공개 시 극적 슬로우 + 황금 번개 기둥 + 폭죽!
                            mythicBeamTimer = 0.55f;
                            mythicBeamX = pos[0];
                            mythicBeamY = pos[1];
                            shakeTimer = 0.38f;
                            shakeMagPx = dp(9f);
                            flashAlpha = 0.72f;
                            flashColor = 0xffffe55c;
                            spawnBurst(pos[0], pos[1], 48, 0xffffdf3b, 0xfffff6b8);
                            SsmHaptics.confirm(this);
                            AdventureDex.playSfx(getContext(), "treasure");
                            nextRevealTimer = 0.48f;
                        } else if (r == AnimalCatalog.Rarity.UNIQUE) {
                            shakeTimer = 0.16f;
                            shakeMagPx = dp(4.5f);
                            flashAlpha = 0.35f;
                            flashColor = 0xffc27aff;
                            spawnBurst(pos[0], pos[1], 24, 0xffb96bff, 0xffebd0ff);
                            SsmHaptics.confirm(this);
                            nextRevealTimer = 0.24f;
                        } else {
                            spawnBurst(pos[0], pos[1], 8, GachaEngine.colorForRarity(r), 0xffffffff);
                            SsmHaptics.tick(this);
                            nextRevealTimer = items.size() == 1 ? 0.1f : 0.095f;
                        }
                        if (revealedCount >= items.size()) {
                            finishIfNeeded();
                        }
                    }
                } else {
                    finishIfNeeded();
                }
            }
        }
    }

    private void enterBurstFlash(int w, int h) {
        phase = Phase.BURST_FLASH;
        phaseTime = 0f;
        int col = GachaEngine.colorForRarity(batch.highestRarity());
        flashAlpha = batch.highestRarity() == AnimalCatalog.Rarity.MYTHIC ? 0.95f : 0.65f;
        flashColor = col;
        shakeTimer = batch.highestRarity() == AnimalCatalog.Rarity.MYTHIC ? 0.35f : 0.18f;
        shakeMagPx = dp(batch.highestRarity() == AnimalCatalog.Rarity.MYTHIC ? 8f : 4f);
        spawnBurst(w * 0.5f, h * 0.44f, 56, col, 0xffffffff);
        SsmHaptics.confirm(this);
        AdventureDex.playSfx(getContext(), "treasure");
    }

    private void finishIfNeeded() {
        if (!notifiedFinish && batch != null) {
            notifiedFinish = true;
            if (listener != null) listener.onAnimationFinished(batch);
        }
    }

    private void spawnBurst(float cx, float cy, int count, int c1, int c2) {
        int spawned = 0;
        for (Spark s : sparks) {
            if (s.active) continue;
            s.active = true;
            s.x = cx;
            s.y = cy;
            float ang = rng.nextFloat() * 6.28318f;
            float spd = dp(70f + rng.nextFloat() * 210f);
            s.vx = (float) Math.cos(ang) * spd;
            s.vy = (float) Math.sin(ang) * spd - dp(45f);
            s.maxLife = 0.45f + rng.nextFloat() * 0.55f;
            s.life = s.maxLife;
            s.size = dp(2.8f + rng.nextFloat() * 3.2f);
            s.color = (spawned & 1) == 0 ? c1 : c2;
            spawned++;
            if (spawned >= count) break;
        }
    }

    private float[] cardCenter(int idx, int total, int w, int h) {
        if (total == 1) {
            return new float[]{w * 0.5f, h * 0.46f};
        }
        int col = idx % 2;
        int row = idx / 2;
        float topY = dp(86f);
        float bottomY = h - dp(124f);
        float cellH = Math.max(dp(64f), (bottomY - topY) / 5f);
        float padX = dp(18f);
        float colW = (w - padX * 2f - dp(12f)) * 0.5f;
        float cx = padX + col * (colW + dp(12f)) + colW * 0.5f;
        float cy = topY + row * cellH + cellH * 0.5f;
        return new float[]{cx, cy};
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        canvas.save();
        if (shakeTimer > 0f) {
            float sx = (rng.nextFloat() - 0.5f) * 2f * shakeMagPx;
            float sy = (rng.nextFloat() - 0.5f) * 2f * shakeMagPx;
            canvas.translate(sx, sy);
        }

        drawNightShrineBackground(canvas, w, h);

        switch (phase) {
            case IDLE -> drawIdleAltar(canvas, w, h);
            case CHARGE_AND_TELL -> drawChargeAndTell(canvas, w, h);
            case FAKEOUT_SPLIT -> drawFakeOutSplit(canvas, w, h);
            case BURST_FLASH -> drawBurstRing(canvas, w, h);
            case REVEAL_CARDS -> drawRevealCards(canvas, w, h);
        }

        // 전설 카드 공개 시 하늘에서 내려꽂히는 황금 번개 기둥!
        if (mythicBeamTimer > 0f) {
            float bt = mythicBeamTimer / 0.55f;
            int a = Math.min(230, Math.round(bt * 230f));
            fillPaint.setColor((a << 24) | 0xffe44d);
            float bw = dp(28f) * bt;
            canvas.drawRect(mythicBeamX - bw * 0.5f, 0, mythicBeamX + bw * 0.5f, mythicBeamY + dp(20f), fillPaint);
            fillPaint.setColor((a << 24) | 0xffffff);
            canvas.drawRect(mythicBeamX - bw * 0.22f, 0, mythicBeamX + bw * 0.22f, mythicBeamY + dp(20f), fillPaint);
        }

        // 픽셀 스파크 파티클
        for (Spark s : sparks) {
            if (!s.active) continue;
            int a = Math.max(0, Math.min(255, Math.round((s.life / s.maxLife) * 255f)));
            fillPaint.setColor((a << 24) | (s.color & 0x00ffffff));
            float hs = s.size * 0.5f;
            canvas.drawRect(s.x - hs, s.y - hs, s.x + hs, s.y + hs, fillPaint);
        }

        // 전체 화면 플래시
        if (flashAlpha > 0f) {
            int a = Math.min(240, Math.round(flashAlpha * 240f));
            fillPaint.setColor((a << 24) | (flashColor & 0x00ffffff));
            canvas.drawRect(0, 0, w, h, fillPaint);
        }

        canvas.restore();
    }

    private void drawNightShrineBackground(Canvas canvas, int w, int h) {
        // 깊은 픽셀 우주 밤하늘 3단 밴드
        fillPaint.setColor(0xff0b0d1f);
        canvas.drawRect(0, 0, w, h, fillPaint);
        fillPaint.setColor(0xff141633);
        canvas.drawRect(0, h * 0.35f, w, h, fillPaint);
        fillPaint.setColor(0xff1e1a3a);
        canvas.drawRect(0, h * 0.72f, w, h, fillPaint);

        // 반짝이는 도트 별빛
        float pSz = dp(2.4f);
        for (int i = 0; i < starX.length; i++) {
            float tw = 0.35f + 0.65f * (float) Math.abs(Math.sin(timeSec * 2.1f + starPhase[i]));
            int a = Math.round(tw * 210f);
            boolean goldenTint = (batch != null && batch.highestRarity() == AnimalCatalog.Rarity.MYTHIC
                    && phase != Phase.IDLE && (i % 7 == 0));
            fillPaint.setColor((a << 24) | (goldenTint ? 0xffe46b : 0xdde8ff));
            float sx = starX[i] * w;
            float sy = starY[i] * h;
            canvas.drawRect(sx, sy, sx + pSz, sy + pSz, fillPaint);
        }
    }

    private void drawSummoningCircle(Canvas canvas, float cx, float cy, float radius, int ringColor, float spinSpeed) {
        strokePaint.setStrokeWidth(dp(2.4f));
        strokePaint.setColor((0xcc << 24) | (ringColor & 0x00ffffff));
        canvas.drawCircle(cx, cy, radius, strokePaint);
        strokePaint.setStrokeWidth(dp(1.4f));
        strokePaint.setColor((0x88 << 24) | (ringColor & 0x00ffffff));
        canvas.drawCircle(cx, cy, radius * 0.76f, strokePaint);

        // 회전하는 픽셀 룬 마커 8개
        float dot = dp(4f);
        fillPaint.setColor((0xee << 24) | (ringColor & 0x00ffffff));
        for (int i = 0; i < 8; i++) {
            float a = timeSec * spinSpeed + i * (float) (Math.PI * 0.25);
            float rx = cx + (float) Math.cos(a) * radius * 0.88f;
            float ry = cy + (float) Math.sin(a) * radius * 0.88f;
            canvas.drawRect(rx - dot * 0.5f, ry - dot * 0.5f, rx + dot * 0.5f, ry + dot * 0.5f, fillPaint);
        }
    }

    private void drawIdleAltar(Canvas canvas, int w, int h) {
        float cx = w * 0.5f;
        float cy = h * 0.47f;
        drawSummoningCircle(canvas, cx, cy, dp(96f), 0x8872b8ff, 0.7f);

        // 부유하는 소환 구슬
        float bob = (float) Math.sin(timeSec * 3.0f) * dp(6f);
        fillPaint.setColor(0x3a72c8ff);
        canvas.drawCircle(cx, cy - dp(26f) + bob, dp(42f), fillPaint);
        fillPaint.setColor(0xff5ecbff);
        canvas.drawCircle(cx, cy - dp(26f) + bob, dp(22f), fillPaint);
        fillPaint.setColor(0xffe6f8ff);
        canvas.drawRect(cx - dp(8f), cy - dp(35f) + bob, cx - dp(2f), cy - dp(29f) + bob, fillPaint);

        // 제단 앞 치즈냥이
        Bitmap cat = PixelCatSprites.cat(PixelCatSprites.Pose.IDLE_0, null, null, null);
        int cs = Math.max(3, Math.round(dp(3.4f)));
        float cw = cat.getWidth() * cs;
        float ch = cat.getHeight() * cs;
        PixelCatSprites.drawPixelBitmap(canvas, cat, cx - cw * 0.5f, cy + dp(26f), cs, false, pixelPaint);

        textPaint.setColor(0xffdce8ff);
        textPaint.setTextSize(dp(13.5f));
        canvas.drawText("별빛 제단에서 운명의 동료를 소환하세요!", cx, cy + ch + dp(46f), textPaint);
    }

    private void drawChargeAndTell(Canvas canvas, int w, int h) {
        float cx = w * 0.5f;
        float cy = h * 0.45f;
        float t = Math.min(1f, phaseTime / 1.38f);
        GachaEngine.ForeshadowTell tell = batch.tell();

        // 기본은 차분한 푸른빛 -> 미묘한 전조만 순간적으로 드러남!
        int ringCol = 0x66b8ff;
        if (tell == GachaEngine.ForeshadowTell.VIOLET_SPARK && (phaseTime > 0.52f && phaseTime < 0.78f || phaseTime > 0.92f)) {
            ringCol = 0xc27aff;
        }
        drawSummoningCircle(canvas, cx, cy, dp(92f + t * 18f), ringCol, 1.8f + t * 4.5f);

        // [전설 미묘 전조 1] 먼 밤하늘 구석을 스쳐가는 작은 황금 별똥별! (0.35s~0.85s)
        if (tell == GachaEngine.ForeshadowTell.GOLDEN_EYE_FLASH && phaseTime >= 0.35f && phaseTime <= 0.88f) {
            float mt = (phaseTime - 0.35f) / 0.53f;
            float mx = w * (0.14f + mt * 0.74f);
            float my = h * (0.12f + mt * 0.16f);
            strokePaint.setStrokeWidth(dp(2.5f));
            strokePaint.setColor(0xddffe65c);
            canvas.drawLine(mx - dp(26f), my - dp(6f), mx, my, strokePaint);
            fillPaint.setColor(0xfffff8b8);
            canvas.drawRect(mx - dp(3f), my - dp(3f), mx + dp(3f), my + dp(3f), fillPaint);
        }

        // [전설 미묘 전조 3] 평범해 보이다가 두 번째 미세 황금 유성이 우측에서 합류! (0.62s~1.34s)
        if (tell == GachaEngine.ForeshadowTell.DOUBLE_METEOR_FAKEOUT && phaseTime >= 0.62f) {
            float mt = Math.min(1f, (phaseTime - 0.62f) / 0.72f);
            float mx = w * 0.92f + (cx - w * 0.92f) * mt;
            float my = h * 0.14f + (cy - h * 0.14f) * mt;
            fillPaint.setColor(0x66ffe04d);
            canvas.drawCircle(mx, my, dp(12f), fillPaint);
            fillPaint.setColor(0xfffff299);
            canvas.drawRect(mx - dp(3.5f), my - dp(3.5f), mx + dp(3.5f), my + dp(3.5f), fillPaint);
        }

        // 낙하하는 소환 구슬 (실금 정적 구간 0.98~1.22s에서는 잠깐 멈칫!)
        float fallT = t;
        if (tell == GachaEngine.ForeshadowTell.GOLD_CRACK_FREEZE && phaseTime >= 0.96f && phaseTime <= 1.22f) {
            fallT = 0.72f; // 0.26초 슬로우 정적!
        }
        float orbY = h * 0.10f + (cy - h * 0.10f) * fallT;
        float orbR = dp(18f + fallT * 18f);
        int orbColor = (tell == GachaEngine.ForeshadowTell.VIOLET_SPARK && phaseTime > 0.85f) ? 0xffa85cff : 0xff5ecbff;
        fillPaint.setColor((0x44 << 24) | (orbColor & 0x00ffffff));
        canvas.drawCircle(cx, orbY, orbR * 1.6f, fillPaint);
        fillPaint.setColor(orbColor);
        canvas.drawCircle(cx, orbY, orbR, fillPaint);
        fillPaint.setColor(0xffeefaff);
        canvas.drawRect(cx - orbR * 0.35f, orbY - orbR * 0.35f, cx - orbR * 0.1f, orbY - orbR * 0.1f, fillPaint);

        // [전설 미묘 전조 2] 구슬 표면에 쩍! 하고 생기는 황금빛 실금(Crack)!
        if (tell == GachaEngine.ForeshadowTell.GOLD_CRACK_FREEZE && phaseTime >= 0.96f) {
            strokePaint.setStrokeWidth(dp(2.6f));
            strokePaint.setColor(0xfffff066);
            canvas.drawLine(cx - orbR * 0.55f, orbY - orbR * 0.35f, cx + dp(2f), orbY, strokePaint);
            canvas.drawLine(cx + dp(2f), orbY, cx + orbR * 0.62f, orbY + orbR * 0.42f, strokePaint);
            canvas.drawLine(cx + dp(2f), orbY, cx - orbR * 0.25f, orbY + orbR * 0.65f, strokePaint);
        }

        // 제단 아래 치즈냥이 + [전설 미묘 전조 1] 0.48s~0.78s 동안 냥이 눈이 황금빛으로 미세하게 번쩍!
        Bitmap cat = PixelCatSprites.cat(PixelCatSprites.Pose.JUMP_APEX, null, null, null);
        int cs = Math.max(3, Math.round(dp(3.4f)));
        float cw = cat.getWidth() * cs;
        float catLeft = cx - cw * 0.5f;
        float catTop = cy + dp(46f);
        PixelCatSprites.drawPixelBitmap(canvas, cat, catLeft, catTop, cs, false, pixelPaint);
        if (tell == GachaEngine.ForeshadowTell.GOLDEN_EYE_FLASH && phaseTime >= 0.48f && phaseTime <= 0.80f) {
            fillPaint.setColor(0xffffe64d);
            float eyeY = catTop + cat.getHeight() * cs * 0.42f;
            canvas.drawRect(cx - dp(9f), eyeY, cx - dp(4f), eyeY + dp(4.5f), fillPaint);
            canvas.drawRect(cx + dp(4f), eyeY, cx + dp(9f), eyeY + dp(4.5f), fillPaint);
            // 미세한 십자 반짝임
            fillPaint.setColor(0xeefff9b8);
            canvas.drawRect(cx + dp(5.5f), eyeY - dp(5f), cx + dp(7.5f), eyeY + dp(9.5f), fillPaint);
            canvas.drawRect(cx - dp(1f), eyeY + dp(1.2f), cx + dp(14f), eyeY + dp(3.2f), fillPaint);
        }

        textPaint.setColor(0x99ffffff);
        textPaint.setTextSize(dp(11.5f));
        canvas.drawText("화면을 탭하면 스킵", cx, h - dp(116f), textPaint);
    }

    private void drawFakeOutSplit(Canvas canvas, int w, int h) {
        float cx = w * 0.5f;
        float cy = h * 0.45f;
        boolean mythic = batch.highestRarity() == AnimalCatalog.Rarity.MYTHIC;
        int boltCol = mythic ? 0xffffdf3b : 0xffc27aff;
        drawSummoningCircle(canvas, cx, cy, dp(126f), boltCol, 9.5f);

        // 화면 전체를 세로로 가르는 픽셀 역전 승급 번개!
        strokePaint.setStrokeWidth(dp(mythic ? 7.5f : 5.0f));
        strokePaint.setColor(boltCol);
        float px = cx;
        for (int seg = 0; seg < 8; seg++) {
            float y1 = (h / 8f) * seg;
            float y2 = (h / 8f) * (seg + 1);
            float nx = cx + (rng.nextFloat() - 0.5f) * dp(36f);
            canvas.drawLine(px, y1, nx, y2, strokePaint);
            px = nx;
        }
        strokePaint.setStrokeWidth(dp(2.5f));
        strokePaint.setColor(0xffffffff);
        canvas.drawLine(cx, 0, cx, h, strokePaint);

        textPaint.setColor(mythic ? 0xfffff28a : 0xffe8c2ff);
        textPaint.setTextSize(dp(mythic ? 24f : 20f));
        canvas.drawText(mythic ? "⚡ 전설 강림 · 역전 승급!! ⚡" : "✨ 유니크 승급 각성!! ✨", cx, cy - dp(58f), textPaint);
    }

    private void drawBurstRing(Canvas canvas, int w, int h) {
        float cx = w * 0.5f;
        float cy = h * 0.45f;
        float t = Math.min(1f, phaseTime / 0.34f);
        int col = GachaEngine.colorForRarity(batch.highestRarity());
        strokePaint.setStrokeWidth(dp(8f * (1f - t) + 2f));
        strokePaint.setColor((Math.round((1f - t) * 255f) << 24) | (col & 0x00ffffff));
        canvas.drawCircle(cx, cy, dp(24f) + t * Math.max(w, h) * 0.55f, strokePaint);
    }

    private void drawRevealCards(Canvas canvas, int w, int h) {
        List<GachaEngine.PullItem> items = batch.items();
        if (items.isEmpty()) return;

        // 상단 헤더 배너
        boolean hasMythic = batch.highestRarity() == AnimalCatalog.Rarity.MYTHIC;
        boolean hasUnique = batch.highestRarity() == AnimalCatalog.Rarity.UNIQUE;
        textPaint.setColor(hasMythic ? 0xffffe65c : (hasUnique ? 0xffd89eff : 0xffe8f0ff));
        textPaint.setTextSize(dp(18f));
        String title = hasMythic ? "👑 전설 소환 대성공!!"
                : (hasUnique ? "✨ 유니크 동료 소환!" : "소환 결과 (" + items.size() + "회)");
        canvas.drawText(title, w * 0.5f, dp(48f), textPaint);

        if (items.size() == 1) {
            if (revealedCount >= 1) {
                drawSingleHeroCard(canvas, items.get(0), w * 0.5f, h * 0.46f);
            }
            return;
        }

        // 10연차: 2열 × 5행 풀스크린 도트 카드 그리드
        float topY = dp(86f);
        float bottomY = h - dp(124f);
        float cellH = Math.max(dp(64f), (bottomY - topY) / 5f);
        float padX = dp(18f);
        float colW = (w - padX * 2f - dp(12f)) * 0.5f;

        for (int i = 0; i < items.size(); i++) {
            int col = i % 2;
            int row = i / 2;
            float left = padX + col * (colW + dp(12f));
            float top = topY + row * cellH + dp(4f);
            float cardH = cellH - dp(8f);
            tmpRect.set(left, top, left + colW, top + cardH);

            if (i >= revealedCount) {
                // 아직 뒤집히지 않은 신비 카드 뒷면
                fillPaint.setColor(0xff1d2042);
                canvas.drawRoundRect(tmpRect, dp(10f), dp(10f), fillPaint);
                strokePaint.setStrokeWidth(dp(1.8f));
                strokePaint.setColor(0xff4a548a);
                canvas.drawRoundRect(tmpRect, dp(10f), dp(10f), strokePaint);
                textPaint.setColor(0xff7d8ac4);
                textPaint.setTextSize(dp(16f));
                canvas.drawText("?", tmpRect.centerX(), tmpRect.centerY() + dp(5f), textPaint);
                continue;
            }

            GachaEngine.PullItem item = items.get(i);
            AnimalCatalog.Rarity r = item.species().rarity();
            int rCol = GachaEngine.colorForRarity(r);
            boolean isMythic = r == AnimalCatalog.Rarity.MYTHIC;
            boolean isUnique = r == AnimalCatalog.Rarity.UNIQUE;

            // 카드 배경 + 등급 글로우
            fillPaint.setColor(isMythic ? 0xff3b2d0c : (isUnique ? 0xff2b1644 : 0xff1b213d));
            canvas.drawRoundRect(tmpRect, dp(10f), dp(10f), fillPaint);
            strokePaint.setStrokeWidth(dp(isMythic ? 2.8f : (isUnique ? 2.2f : 1.5f)));
            strokePaint.setColor(rCol);
            canvas.drawRoundRect(tmpRect, dp(10f), dp(10f), strokePaint);

            // 좌측 오라 + 픽셀 동물 스프라이트
            float spCx = left + dp(30f);
            float spCy = top + cardH * 0.52f;
            if (isMythic || isUnique) {
                float pulse = 0.9f + 0.14f * (float) Math.sin(timeSec * 6f + i);
                fillPaint.setColor(((isMythic ? 0x55 : 0x48) << 24) | (rCol & 0x00ffffff));
                canvas.drawCircle(spCx, spCy, dp(22f) * pulse, fillPaint);
            }
            Bitmap bmp = AnimalCatalog.sprite(item.species(), ((int) (timeSec * 3.5f + i)) & 1, item.shiny());
            int sc = Math.max(2, Math.round(Math.min(dp(2.5f), (cardH * 0.72f) / Math.max(1, bmp.getHeight()))));
            PixelCatSprites.drawPixelBitmap(canvas, bmp,
                    spCx - bmp.getWidth() * sc * 0.5f, spCy - bmp.getHeight() * sc * 0.5f, sc, false, pixelPaint);

            // 우측 텍스트 (등급 + 이름 + NEW/조각)
            textPaint.setTextAlign(Paint.Align.LEFT);
            float tx = left + dp(58f);
            textPaint.setColor(rCol);
            textPaint.setTextSize(dp(10.5f));
            String tag = GachaEngine.labelForRarity(r)
                    + (item.isNew() ? " · NEW!" : (" · +" + item.bonusShards() + "조각"))
                    + (item.shiny() ? " ✨" : "");
            canvas.drawText(tag, tx, top + cardH * 0.40f, textPaint);

            textPaint.setColor(0xffffffff);
            textPaint.setTextSize(dp(13f));
            canvas.drawText(item.species().name(), tx, top + cardH * 0.74f, textPaint);
            textPaint.setTextAlign(Paint.Align.CENTER);
        }
    }

    private void drawSingleHeroCard(Canvas canvas, GachaEngine.PullItem item, float cx, float cy) {
        AnimalCatalog.Rarity r = item.species().rarity();
        int rCol = GachaEngine.colorForRarity(r);
        boolean isMythic = r == AnimalCatalog.Rarity.MYTHIC;
        boolean isUnique = r == AnimalCatalog.Rarity.UNIQUE;

        float cw = dp(248f);
        float ch = dp(286f);
        tmpRect.set(cx - cw * 0.5f, cy - ch * 0.5f, cx + cw * 0.5f, cy + ch * 0.5f);

        if (isMythic || isUnique) {
            float pulse = 0.92f + 0.12f * (float) Math.sin(timeSec * 5f);
            fillPaint.setColor((0x44 << 24) | (rCol & 0x00ffffff));
            canvas.drawCircle(cx, cy - dp(12f), dp(138f) * pulse, fillPaint);
        }

        fillPaint.setColor(isMythic ? 0xff3b2d0c : (isUnique ? 0xff2b1644 : 0xff1b213d));
        canvas.drawRoundRect(tmpRect, dp(16f), dp(16f), fillPaint);
        strokePaint.setStrokeWidth(dp(isMythic ? 3.5f : 2.5f));
        strokePaint.setColor(rCol);
        canvas.drawRoundRect(tmpRect, dp(16f), dp(16f), strokePaint);

        // 등급 뱃지
        textPaint.setColor(rCol);
        textPaint.setTextSize(dp(15f));
        String topTag = "★ " + GachaEngine.labelForRarity(r)
                + (item.wasPity() ? " (천장 확정!)" : "")
                + (item.shiny() ? " · 이로치 ✨" : "");
        canvas.drawText(topTag, cx, tmpRect.top + dp(32f), textPaint);

        // 초대형 픽셀 동물 스프라이트
        Bitmap bmp = AnimalCatalog.sprite(item.species(), ((int) (timeSec * 4f)) & 1, item.shiny());
        int sc = Math.max(4, Math.round(dp(5.2f)));
        float sw = bmp.getWidth() * sc;
        float sh = bmp.getHeight() * sc;
        PixelCatSprites.drawPixelBitmap(canvas, bmp, cx - sw * 0.5f, cy - sh * 0.5f - dp(12f), sc, false, pixelPaint);

        textPaint.setColor(0xffffffff);
        textPaint.setTextSize(dp(20f));
        canvas.drawText(item.species().name(), cx, tmpRect.bottom - dp(56f), textPaint);

        textPaint.setColor(item.isNew() ? 0xff7dffb3 : 0xfff8d55c);
        textPaint.setTextSize(dp(13f));
        String sub = item.isNew()
                ? "NEW! 도감 신규 등록 + 조각 +" + item.bonusShards()
                : ("중복 변환 · 조각 +" + item.bonusShards() + " · 환급 +●" + item.bonusCoins());
        canvas.drawText(sub, cx, tmpRect.bottom - dp(28f), textPaint);
    }
}
