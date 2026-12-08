package com.ssm.app;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.Choreographer;
import android.view.MotionEvent;
import android.view.View;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Random;

/**
 * ③ 영수증 티켓 '8비트 픽셀 낚시터' 타이밍 미니게임 뷰:
 * - 탭하여 낚싯줄 투척 -> 찌 출렁임 -> '!! 입질 !!' 타이밍에 맞춰 탭하면 대어·보물상자 낚시!
 */
@SuppressLint("ViewConstructor")
final class FishingMiniGameView extends View {
    interface Listener {
        void onFishCaught(AddictiveGameEngine.FishingCatch caught, boolean perfect, int remainingTickets);
    }

    private enum Phase { IDLE, WAITING, BITE, RESULT }

    private final Paint pixelPaint = PixelCatSprites.pixelPaint();
    private final Paint fillPaint = new Paint();
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF pillRect = new RectF();
    private final Random rng = new Random();

    private final SsmGameEngine.PlayerProfile profile;
    private final float coinMult;
    private final Listener listener;

    private Phase phase = Phase.IDLE;
    private int tickets;
    private float timeSec;
    private float phaseTimer;
    private float waitTargetSec;
    private long lastNanos;
    private boolean running;
    private Choreographer.FrameCallback callback;
    private AddictiveGameEngine.FishingCatch lastCatch;
    private boolean lastPerfect;

    FishingMiniGameView(Context context, SsmGameEngine.PlayerProfile profile, float coinMult, Listener listener) {
        super(context);
        this.profile = profile;
        this.coinMult = coinMult;
        this.listener = listener;
        this.tickets = AddictiveGameEngine.availableFishingTickets(context, LocalDate.now());
        fillPaint.setAntiAlias(false);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setFakeBoldText(true);
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        startLoop();
    }

    @Override protected void onDetachedFromWindow() {
        stopLoop();
        super.onDetachedFromWindow();
    }

    private void startLoop() {
        if (running || !ValueAnimator.areAnimatorsEnabled()) return;
        running = true;
        lastNanos = 0L;
        callback = nanos -> {
            if (!running) return;
            float dt = lastNanos == 0L ? (1f / 60f) : Math.min(0.05f, (nanos - lastNanos) / 1_000_000_000f);
            lastNanos = nanos;
            timeSec += dt;
            step(dt);
            invalidate();
            Choreographer.getInstance().postFrameCallback(callback);
        };
        Choreographer.getInstance().postFrameCallback(callback);
    }

    private void stopLoop() {
        running = false;
        if (callback != null) {
            Choreographer.getInstance().removeFrameCallback(callback);
            callback = null;
        }
    }

    private void step(float dt) {
        if (phase == Phase.WAITING) {
            phaseTimer += dt;
            if (phaseTimer >= waitTargetSec) {
                phase = Phase.BITE;
                phaseTimer = 0f;
                SsmHaptics.confirm(this);
                AdventureDex.playSfx(getContext(), "jump");
            }
        } else if (phase == Phase.BITE) {
            phaseTimer += dt;
            if (phaseTimer >= 1.05f) {
                // 입질 타이밍 놓쳐도 일반 보상으로 안전하게 낚아올림 (짜증 방지)
                resolveCatch(false);
            }
        } else if (phase == Phase.RESULT) {
            phaseTimer += dt;
        }
    }

    private void resolveCatch(boolean perfect) {
        AddictiveGameEngine.FishingCatch caught = AddictiveGameEngine.rollFishingCatch(perfect, rng);
        AddictiveGameEngine.grantFishingCatch(getContext(), caught, coinMult);
        lastCatch = caught;
        lastPerfect = perfect;
        phase = Phase.RESULT;
        phaseTimer = 0f;
        tickets = AddictiveGameEngine.availableFishingTickets(getContext(), LocalDate.now());
        SsmHaptics.confirm(this);
        AdventureDex.playSfx(getContext(), caught.rare() ? "treasure" : "pet");
        if (listener != null) {
            listener.onFishCaught(caught, perfect, tickets);
        }
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;
        int px = Math.max(2, Math.round(dp(2.4f)));

        // 1. 노을/달빛 호수 하늘
        fillPaint.setColor(0xff23364f);
        canvas.drawRect(0, 0, w, h * 0.34f, fillPaint);
        fillPaint.setColor(0xff395573);
        canvas.drawRect(0, h * 0.34f, w, h * 0.56f, fillPaint);
        fillPaint.setColor(0xfff5e4b8);
        for (int i = 0; i < 12; i++) {
            float sx = ((i * 83 + 17) % 94 + 3) / 100f * w;
            float sy = ((i * 29 + 7) % 40 + 4) / 100f * h;
            if (((int) (timeSec * 2.5f + i)) % 3 != 0) canvas.drawRect(sx, sy, sx + px, sy + px, fillPaint);
        }

        // 2. 픽셀 호수 수면 & 반짝임
        float waterY = h * 0.56f;
        fillPaint.setColor(0xff2a6f8f);
        canvas.drawRect(0, waterY, w, h, fillPaint);
        fillPaint.setColor(0xff3a88a8);
        canvas.drawRect(0, waterY, w, waterY + px * 3, fillPaint);
        fillPaint.setColor(0x55dff6ff);
        for (int i = 0; i < 9; i++) {
            float rx = ((i * 71f + timeSec * 14f) % (w - dp(20))) + dp(10);
            float ry = waterY + px * (4 + (i % 5) * 4);
            canvas.drawRect(rx, ry, rx + px * 5, ry + px, fillPaint);
        }

        // 3. 나무 부두 & 지출냥이
        float pierRight = w * 0.36f;
        float pierY = waterY - px * 2;
        fillPaint.setColor(0xff7a5338);
        canvas.drawRect(0, pierY, pierRight, pierY + px * 4, fillPaint);
        fillPaint.setColor(0xff4d3221);
        canvas.drawRect(pierRight - px * 4, pierY + px * 4, pierRight - px * 2, h, fillPaint);
        canvas.drawRect(pierRight * 0.35f, pierY + px * 4, pierRight * 0.35f + px * 2, h, fillPaint);

        int catScale = Math.max(2, Math.round(dp(2.8f)));
        PixelCatSprites.Pose pose = (phase == Phase.BITE || phase == Phase.RESULT)
                ? PixelCatSprites.Pose.HAPPY_0 : PixelCatSprites.Pose.IDLE_0;
        Bitmap cat = PixelCatSprites.cat(pose,
                profile != null ? profile.equippedHat() : "",
                profile != null ? profile.equippedScarf() : "",
                profile != null ? profile.equippedPack() : "");
        float catX = pierRight - cat.getWidth() * catScale - dp(4);
        float catY = pierY - PixelCatSprites.FOOT_BASELINE_Y * catScale + px;
        PixelCatSprites.drawPixelBitmap(canvas, cat, catX, catY, catScale, true, pixelPaint);

        // 4. 낚싯대 + 낚싯줄 + 찌
        float rodBaseX = pierRight - dp(12);
        float rodBaseY = pierY - dp(16);
        float rodTipX = w * 0.56f;
        float rodTipY = h * 0.30f + (phase == Phase.BITE ? dp(8) : 0f);
        fillPaint.setColor(0xff593722);
        linePaint.setStrokeWidth(dp(2.4f));
        linePaint.setColor(0xff6b4428);
        canvas.drawLine(rodBaseX, rodBaseY, rodTipX, rodTipY, linePaint);

        float bobX = w * 0.68f;
        float bobBaseY = waterY + dp(16);
        if (phase == Phase.WAITING || phase == Phase.BITE) {
            float bobDip = phase == Phase.BITE
                    ? dp(8) + (float) Math.sin(timeSec * 28f) * dp(4)
                    : (float) Math.sin(timeSec * 3.8f) * dp(2.5f);
            float bobY = bobBaseY + bobDip;
            linePaint.setStrokeWidth(dp(1.2f));
            linePaint.setColor(0xddeef8ff);
            canvas.drawLine(rodTipX, rodTipY, bobX, bobY, linePaint);

            // 물결 링
            float rippleR = dp(phase == Phase.BITE ? 18 : 10) + ((timeSec * (phase == Phase.BITE ? 28f : 12f)) % dp(14));
            fillPaint.setColor(phase == Phase.BITE ? 0x99fff29c : 0x55dff6ff);
            canvas.drawRect(bobX - rippleR, bobY + px, bobX + rippleR, bobY + px * 2, fillPaint);

            // 빨강/하양 픽셀 찌
            fillPaint.setColor(0xffe45662);
            canvas.drawRect(bobX - px * 1.5f, bobY - px * 3, bobX + px * 1.5f, bobY, fillPaint);
            fillPaint.setColor(0xfffffdf7);
            canvas.drawRect(bobX - px * 1.5f, bobY, bobX + px * 1.5f, bobY + px * 2, fillPaint);

            if (phase == Phase.BITE) {
                drawBanner(canvas, w * 0.68f, h * 0.22f, "!! 입질 !! 지금 탭!", 0xfff8d55c, 0xff2b1d16);
            } else {
                drawBanner(canvas, w * 0.50f, h * 0.14f, "찌가 잠길 때까지 기다려요...", 0xcc16231d, 0xfffffdf7);
            }
        } else if (phase == Phase.RESULT && lastCatch != null) {
            // 낚아올린 대어/보물 연출!
            float popY = waterY - dp(18) - Math.min(dp(22), phaseTimer * dp(44));
            fillPaint.setColor(0x55ffe878);
            canvas.drawCircle(bobX, popY, dp(24), fillPaint);
            Bitmap fish = PixelCatSprites.brookFish(((int) (timeSec * 10f)) & 1);
            int fScale = Math.max(3, Math.round(dp(3.4f)));
            PixelCatSprites.drawPixelBitmap(canvas, fish,
                    bobX - (fish.getWidth() * fScale) / 2f, popY - (fish.getHeight() * fScale) / 2f,
                    fScale, pixelPaint);
            String title = (lastPerfect ? "★ PERFECT! " : "") + lastCatch.name()
                    + String.format(Locale.KOREA, " (+%d● · +%d XP)",
                    Math.max(1, Math.round(lastCatch.coins() * Math.max(1f, coinMult))), lastCatch.xp());
            drawBanner(canvas, w * 0.50f, h * 0.14f, title, lastCatch.rare() ? 0xfff8d55c : 0xff3b261b,
                    lastCatch.rare() ? 0xff2b1d16 : 0xfffffdf7);
            drawBanner(canvas, w * 0.50f, h * 0.88f,
                    tickets > 0 ? ("탭해서 한 번 더 낚시! (남은 티켓 " + tickets + "장)") : "오늘 티켓을 모두 사용했어요!",
                    0xcc16231d, 0xfff5e4b8);
        } else {
            String msg = tickets > 0
                    ? ("화면을 탭해 낚싯줄 던지기! (티켓 " + tickets + "장)")
                    : "오늘 티켓을 모두 썼어요 · 거래 기록 시 +1장!";
            drawBanner(canvas, w * 0.50f, h * 0.16f, msg, 0xcc16231d, 0xfff8d55c);
        }
    }

    private void drawBanner(Canvas canvas, float cx, float cy, String text, int bg, int fg) {
        textPaint.setTextSize(dp(12f));
        float tw = textPaint.measureText(text);
        float pw = tw + dp(20);
        float ph = dp(26);
        pillRect.set(cx - pw / 2f, cy - ph / 2f, cx + pw / 2f, cy + ph / 2f);
        fillPaint.setColor(bg);
        canvas.drawRoundRect(pillRect, dp(13), dp(13), fillPaint);
        textPaint.setColor(fg);
        canvas.drawText(text, cx, cy + dp(4.2f), textPaint);
    }

    @Override @SuppressLint("ClickableViewAccessibility")
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_UP) {
            if (phase == Phase.IDLE || phase == Phase.RESULT) {
                if (tickets <= 0) {
                    SsmHaptics.tick(this);
                    return true;
                }
                if (AddictiveGameEngine.consumeFishingTicket(getContext(), LocalDate.now())) {
                    tickets = AddictiveGameEngine.availableFishingTickets(getContext(), LocalDate.now());
                    phase = Phase.WAITING;
                    phaseTimer = 0f;
                    waitTargetSec = 1.4f + rng.nextFloat() * 2.1f;
                    SsmHaptics.tick(this);
                    AdventureDex.playSfx(getContext(), "jump");
                    invalidate();
                }
            } else if (phase == Phase.WAITING) {
                // 너무 성급하게 당겨도 최소 보상은 챙겨주되 일반 판정
                resolveCatch(false);
            } else if (phase == Phase.BITE) {
                resolveCatch(true);
            }
            return true;
        }
        return event.getActionMasked() == MotionEvent.ACTION_DOWN;
    }
}
