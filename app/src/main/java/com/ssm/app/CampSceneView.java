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

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 지출냥이의 아늑한 픽셀 캠핑 쉼터 뷰:
 * - 보유 소품 수에 따라 4단계(야영지 → 통나무 오두막 → 별빛 글램핑 → 구름 위 캐슬) 배경 자동 진화
 * - 개별 ON/OFF 배치 가능한 13종 캠핑 꾸미기 소품 + 소품별 터치 인터랙션(마시멜로·별똥별·캣타워 점프·기타 등)
 * - 간식 그릇 배치 시 밥그릇 & 향기 연출 + 실제 동물 크기 비율(초소형~초대형) + 반짝이(✨) 방문 친구 렌더링
 */
@SuppressLint("ViewConstructor")
final class CampSceneView extends View {
    interface InteractionListener {
        void onCampInteraction(String message, boolean rewardUpdated);
    }

    private static final int[] GARLAND_COLORS = {0xffffdf73, 0xffffa6c1, 0xff9ef0d8, 0xffffc46b};

    private final Paint pixelPaint = PixelCatSprites.pixelPaint();
    private final Paint fillPaint = new Paint();
    private final Paint bubbleTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Map<String, RectF> propHitboxes = new HashMap<>();
    private final RectF[] visitorHitboxes = {new RectF(), new RectF(), new RectF()};
    private final RectF bubbleRect = new RectF();
    private final float[] motionOut = new float[4];

    private SsmGameEngine.PlayerProfile profile;
    private List<AnimalCatalog.Species> visitors = List.of();
    private Set<String> placedCamp = Collections.emptySet();
    private AddictiveGameEngine.ActiveTreat activeTreat;
    private DopamineEngine.EggState eggState;
    private int campTierLevel = 1;
    private float campBonusMult = 1.0f;
    private InteractionListener listener;
    private boolean minimalMode;
    private float timeSec;
    private long lastNanos;
    private long petUntilMs;
    private long catOnTowerUntilMs;
    private long starWishUntilMs;
    private long fireRoastUntilMs;
    private long guitarNoteUntilMs;
    private long pondSplashUntilMs;
    private long speechUntilMs;
    private String speechText = "";
    private boolean running;
    private Choreographer.FrameCallback callback;

    CampSceneView(Context context) {
        super(context);
        fillPaint.setAntiAlias(false);
        bubbleTextPaint.setTextAlign(Paint.Align.CENTER);
        bubbleTextPaint.setTypeface(LedgerUi.pixelTypeface(context, true));
        bubbleTextPaint.setFakeBoldText(false);
    }

    void setInteractionListener(InteractionListener listener) {
        this.listener = listener;
    }

    void bind(SsmGameEngine.PlayerProfile profile, boolean minimalMode) {
        bind(profile, List.of(), Collections.emptySet(), minimalMode);
    }

    void bind(SsmGameEngine.PlayerProfile profile, List<AnimalCatalog.Species> visitors,
              Set<String> placedCamp, boolean minimalMode) {
        this.profile = profile;
        this.visitors = visitors == null ? List.of() : visitors;
        this.placedCamp = placedCamp == null ? Collections.emptySet() : placedCamp;
        this.minimalMode = minimalMode;
        PixelCatSprites.setActiveSkin(DopamineEngine.selectedSkinId(getContext()));
        this.activeTreat = AddictiveGameEngine.currentTreat(getContext(), System.currentTimeMillis());
        this.eggState = DopamineEngine.loadEggState(getContext());
        int ownedCamp = AddictiveGameEngine.ownedCampItemCount(profile != null ? profile.ownedItems() : null);
        this.campTierLevel = AddictiveGameEngine.campTierForOwnedCount(ownedCamp).level();
        this.campBonusMult = AddictiveGameEngine.totalCampRewardMultiplier(profile, this.placedCamp);
        updateLoop();
        invalidate();
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        updateLoop();
    }

    @Override protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        updateLoop();
    }

    @Override protected void onDetachedFromWindow() {
        stopLoop();
        super.onDetachedFromWindow();
    }

    private void updateLoop() {
        boolean should = isAttachedToWindow() && getWindowVisibility() == VISIBLE
                && !minimalMode && ValueAnimator.areAnimatorsEnabled();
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

    private void recordHitbox(String id, float left, float top, float w, float h) {
        RectF r = propHitboxes.get(id);
        if (r == null) {
            r = new RectF();
            propHitboxes.put(id, r);
        }
        r.set(left, top, left + w, top + h);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        propHitboxes.clear();
        for (RectF vr : visitorHitboxes) vr.setEmpty();

        float density = getResources().getDisplayMetrics().density;
        int px = Math.max(2, Math.round(density * 2.2f));
        int propScale = Math.max(2, Math.round(density * 2.8f));
        long nowMs = System.currentTimeMillis();

        // 1. 쉼터 단계별 진화하는 밤하늘 (3단 그라데이션 + 원경 숲 실루엣)
        int skyTop = campTierLevel >= 4 ? 0xff192040 : (campTierLevel >= 3 ? 0xff14223d : 0xff1c273b);
        int skyMid = campTierLevel >= 4 ? 0xff2b335c : (campTierLevel >= 3 ? 0xff213859 : 0xff263850);
        int skyBot = campTierLevel >= 4 ? 0xff464d7c : (campTierLevel >= 3 ? 0xff345378 : 0xff374d68);
        fillPaint.setColor(skyTop);
        canvas.drawRect(0, 0, w, h * 0.30f, fillPaint);
        fillPaint.setColor(skyMid);
        canvas.drawRect(0, h * 0.30f, w, h * 0.56f, fillPaint);
        fillPaint.setColor(skyBot);
        canvas.drawRect(0, h * 0.56f, w, h * 0.74f, fillPaint);

        // Lv.3+ 은하수 별빛 띠
        if (campTierLevel >= 3) {
            fillPaint.setColor(0x249ef0d8);
            for (int x = 0; x < w; x += px * 5) {
                int wy = Math.round(h * 0.22f + (float) Math.sin(x * 0.018f + timeSec * 0.8f) * px * 5);
                canvas.drawRect(x, wy, x + px * 5, wy + px * 3, fillPaint);
            }
        }

        // 반짝 별
        fillPaint.setColor(0xfff5f0df);
        int starCount = campTierLevel >= 3 ? 28 : 20;
        for (int i = 0; i < starCount; i++) {
            int sx = Math.round(((i * 67 + 19) % 100) / 100f * w);
            int sy = Math.round(((i * 29 + 7) % 48) / 100f * h);
            if (((int) (timeSec * 2f + i)) % 3 != 0) canvas.drawRect(sx, sy, sx + px, sy + px, fillPaint);
        }

        // 망원경 터치 시 별똥별 소원 연출!
        if (nowMs < starWishUntilMs) {
            float prog = 1f - (starWishUntilMs - nowMs) / 1600f;
            float sx = w * (0.88f - prog * 0.72f);
            float sy = h * (0.09f + prog * 0.32f);
            fillPaint.setColor(0xfffff2a6);
            canvas.drawRect(sx, sy, sx + px * 3, sy + px * 2, fillPaint);
            fillPaint.setColor(0x88f8d55c);
            canvas.drawRect(sx + px * 3, sy - px, sx + px * 11, sy + px, fillPaint);
        }

        Bitmap moon = PixelCatSprites.moon(0);
        PixelCatSprites.drawPixelBitmap(canvas, moon, w * 0.80f, h * 0.07f, Math.max(2, propScale - 1), pixelPaint);

        int groundY = Math.round(h * 0.74f);

        // 원경 산맥 & 소나무 숲 실루엣 (세로 공간에 아늑한 깊이감 부여)
        fillPaint.setColor(campTierLevel >= 4 ? 0xff2c385a : 0xff243b42);
        for (int x = 0; x < w; x += px * 4) {
            float ridge = (float) Math.sin(x * 0.014f) * px * 6f + (float) Math.cos(x * 0.031f) * px * 3.5f;
            int ry = Math.round(groundY - h * 0.14f - ridge);
            canvas.drawRect(x, ry, x + px * 4, groundY, fillPaint);
        }
        fillPaint.setColor(campTierLevel >= 4 ? 0xff223347 : 0xff1e3733);
        int treeStep = Math.max(px * 10, w / 11);
        for (int tx = px * 2; tx < w; tx += treeStep) {
            int th = px * (9 + ((tx * 7) % 6));
            canvas.drawRect(tx + px * 2, groundY - th, tx + px * 4, groundY - th + px * 3, fillPaint);
            canvas.drawRect(tx + px, groundY - th + px * 3, tx + px * 5, groundY - th + px * 7, fillPaint);
            canvas.drawRect(tx, groundY - th + px * 7, tx + px * 6, groundY, fillPaint);
        }

        // Lv.2+ 통나무 오두막 실루엣 & 따뜻한 창문 불빛
        if (campTierLevel >= 2 && campTierLevel < 4) {
            float cx = w * 0.43f;
            float cw = w * 0.16f;
            float ch = h * 0.22f;
            fillPaint.setColor(0xff4a3426);
            canvas.drawRect(cx, groundY - ch, cx + cw, groundY, fillPaint);
            fillPaint.setColor(0xff2e2019);
            canvas.drawRect(cx - px * 2, groundY - ch - px * 3, cx + cw + px * 2, groundY - ch, fillPaint);
            fillPaint.setColor(0xffffd86b);
            canvas.drawRect(cx + cw * 0.35f, groundY - ch * 0.62f, cx + cw * 0.65f, groundY - ch * 0.32f, fillPaint);
        } else if (campTierLevel >= 4) {
            // Lv.4 구름 위 황금 캐슬 첨탑 실루엣!
            fillPaint.setColor(0xff464c78);
            canvas.drawRect(w * 0.41f, groundY - h * 0.34f, w * 0.59f, groundY, fillPaint);
            canvas.drawRect(w * 0.37f, groundY - h * 0.42f, w * 0.43f, groundY, fillPaint);
            canvas.drawRect(w * 0.57f, groundY - h * 0.42f, w * 0.63f, groundY, fillPaint);
            fillPaint.setColor(0xfff8d55c);
            canvas.drawRect(w * 0.39f, groundY - h * 0.46f, w * 0.41f, groundY - h * 0.42f, fillPaint);
            canvas.drawRect(w * 0.59f, groundY - h * 0.46f, w * 0.61f, groundY - h * 0.42f, fillPaint);
            canvas.drawRect(w * 0.48f, groundY - h * 0.24f, w * 0.52f, groundY - h * 0.14f, fillPaint);
        }

        // 2. 반짝 전구 가랜드
        if (placedCamp.contains("camp_garland")) {
            int segments = 18;
            fillPaint.setColor(0xff2b1d16);
            for (int i = 0; i < segments; i++) {
                float t = i / (float) segments;
                float gx = w * (0.04f + 0.92f * t);
                float sag = (float) Math.sin(t * Math.PI) * h * 0.14f;
                float gy = h * 0.16f + sag;
                canvas.drawRect(gx, gy, gx + w * 0.06f, gy + px * 0.8f, fillPaint);
                if (i % 2 == 1) {
                    int bulbColor = GARLAND_COLORS[(i / 2) % GARLAND_COLORS.length];
                    float pulse = 0.75f + 0.25f * (float) Math.sin(timeSec * 3.5f + i);
                    fillPaint.setColor((Math.round(52f * pulse) << 24) | (bulbColor & 0xffffff));
                    canvas.drawCircle(gx + px, gy + px * 2, px * 4.2f, fillPaint);
                    fillPaint.setColor(bulbColor);
                    canvas.drawRect(gx, gy + px, gx + px * 2, gy + px * 3, fillPaint);
                    fillPaint.setColor(0xff2b1d16);
                }
            }
        }

        // 3. 풀밭 지면 (3단 잔디 + 전경 들꽃·돌길·풀잎 디테일)
        fillPaint.setColor(campTierLevel >= 4 ? 0xff628571 : 0xff527556);
        canvas.drawRect(0, groundY, w, groundY + px * 3, fillPaint);
        fillPaint.setColor(campTierLevel >= 4 ? 0xff496857 : 0xff3c614a);
        canvas.drawRect(0, groundY + px * 3, w, groundY + px * 11, fillPaint);
        fillPaint.setColor(campTierLevel >= 4 ? 0xff364f44 : 0xff2c4b3a);
        canvas.drawRect(0, groundY + px * 11, w, h, fillPaint);

        // 잔디 결 + 작은 들꽃 + 돌 디딤돌
        int tuftStep = Math.max(px * 11, w / 12);
        for (int gx = px * 3; gx < w - px * 4; gx += tuftStep) {
            int gy = groundY + px * (6 + ((gx * 3) % 8));
            fillPaint.setColor(campTierLevel >= 4 ? 0xff759c86 : 0xff618a62);
            canvas.drawRect(gx, gy, gx + px, gy + px * 2, fillPaint);
            canvas.drawRect(gx + px * 2, gy + px, gx + px * 3, gy + px * 2, fillPaint);
            if ((gx / tuftStep) % 3 == 1) {
                fillPaint.setColor(((gx / tuftStep) % 2 == 0) ? 0xffffdf73 : 0xffffb8cc);
                canvas.drawRect(gx + px, gy - px, gx + px * 2, gy, fillPaint);
            }
        }
        // 중앙 앞쪽 아기자기 디딤돌 3개
        fillPaint.setColor(0xff7d7a72);
        canvas.drawRect(w * 0.45f, groundY + px * 10, w * 0.45f + px * 5, groundY + px * 12, fillPaint);
        canvas.drawRect(w * 0.51f, groundY + px * 13, w * 0.51f + px * 6, groundY + px * 15, fillPaint);
        fillPaint.setColor(0xffa19c92);
        canvas.drawRect(w * 0.46f, groundY + px * 10, w * 0.46f + px * 3, groundY + px * 11, fillPaint);
        canvas.drawRect(w * 0.52f, groundY + px * 13, w * 0.52f + px * 4, groundY + px * 14, fillPaint);

        int animFrame = ((int) (timeSec * 4.2f)) & 1;

        // 4. 배경 소품 레이어 (+ 가챠 전설 랜드마크: 미니 열기구 · 별빛 분수대 · 노천 온천)
        if (placedCamp.contains("camp_balloon")) {
            Bitmap bal = PixelCatSprites.campBalloon(animFrame);
            float bx = w * 0.10f;
            float by = h * 0.14f + (minimalMode ? 0f : (float) Math.sin(timeSec * 1.6f) * px * 3f);
            PixelCatSprites.drawPixelBitmap(canvas, bal, bx, by, propScale, pixelPaint);
            recordHitbox("camp_balloon", bx, by, bal.getWidth() * propScale, bal.getHeight() * propScale);
        }
        if (placedCamp.contains("camp_caravan")) {
            Bitmap van = PixelCatSprites.campCaravan();
            float vx = w * 0.02f;
            float vy = groundY - van.getHeight() * propScale + px * 3;
            PixelCatSprites.drawPixelBitmap(canvas, van, vx, vy, propScale, pixelPaint);
            recordHitbox("camp_caravan", vx, vy, van.getWidth() * propScale, van.getHeight() * propScale);
        }
        if (placedCamp.contains("camp_tent")) {
            Bitmap tent = PixelCatSprites.tent();
            float tx = placedCamp.contains("camp_caravan") ? w * 0.20f : w * 0.06f;
            float ty = groundY - tent.getHeight() * propScale + px * 3;
            PixelCatSprites.drawPixelBitmap(canvas, tent, tx, ty, propScale, pixelPaint);
        }
        if (placedCamp.contains("camp_hammock")) {
            Bitmap ham = PixelCatSprites.campHammock();
            float sway = minimalMode ? 0f : (float) Math.sin(timeSec * 1.8f) * px * 0.7f;
            PixelCatSprites.drawPixelBitmap(canvas, ham, w * 0.30f, groundY - ham.getHeight() * propScale + px * 2 + sway, propScale, pixelPaint);
        }
        if (placedCamp.contains("camp_telescope")) {
            Bitmap scope = PixelCatSprites.campTelescope();
            float sx = w * 0.60f;
            float sy = groundY - scope.getHeight() * propScale + px * 2;
            PixelCatSprites.drawPixelBitmap(canvas, scope, sx, sy, propScale, pixelPaint);
            recordHitbox("camp_telescope", sx, sy, scope.getWidth() * propScale, scope.getHeight() * propScale);
        }
        float towerTopX = w * 0.88f;
        float towerTopY = groundY;
        if (placedCamp.contains("camp_tower")) {
            Bitmap tower = PixelCatSprites.campCatTower();
            float twx = w * 0.85f;
            float twy = groundY - tower.getHeight() * propScale + px * 3;
            PixelCatSprites.drawPixelBitmap(canvas, tower, twx, twy, propScale, pixelPaint);
            recordHitbox("camp_tower", twx, twy, tower.getWidth() * propScale, tower.getHeight() * propScale);
            towerTopX = twx + (tower.getWidth() * propScale) * 0.5f;
            towerTopY = twy + px * 3;
        }

        // 5. 중경 소품 레이어
        if (placedCamp.contains("camp_guitar")) {
            Bitmap guitar = PixelCatSprites.campGuitar();
            float gx = w * 0.14f;
            float gy = groundY - guitar.getHeight() * propScale + px * 4;
            PixelCatSprites.drawPixelBitmap(canvas, guitar, gx, gy, propScale, pixelPaint);
            recordHitbox("camp_guitar", gx, gy, guitar.getWidth() * propScale, guitar.getHeight() * propScale);
            if (nowMs < guitarNoteUntilMs) {
                float rise = (1f - (guitarNoteUntilMs - nowMs) / 1400f) * px * 10f;
                fillPaint.setColor(0xffffe27a);
                canvas.drawRect(gx + px * 3, gy - rise, gx + px * 5, gy - rise + px * 2, fillPaint);
                canvas.drawRect(gx + px * 7, gy - rise - px * 3, gx + px * 9, gy - rise - px, fillPaint);
            }
        }
        if (placedCamp.contains("camp_coffee")) {
            Bitmap coffee = PixelCatSprites.campCoffeeTable(animFrame);
            float cx = w * 0.26f;
            float cy = groundY - coffee.getHeight() * propScale + px * 5;
            PixelCatSprites.drawPixelBitmap(canvas, coffee, cx, cy, propScale, pixelPaint);
            recordHitbox("camp_coffee", cx, cy, coffee.getWidth() * propScale, coffee.getHeight() * propScale);
        }
        if (placedCamp.contains("camp_chair")) {
            Bitmap chair = PixelCatSprites.campChair();
            PixelCatSprites.drawPixelBitmap(canvas, chair, w * 0.57f, groundY - chair.getHeight() * propScale + px * 4, propScale, pixelPaint);
        }
        if (placedCamp.contains("camp_lantern")) {
            Bitmap lan = PixelCatSprites.campLantern(animFrame);
            float lx = w * 0.39f;
            float ly = groundY - lan.getHeight() * propScale + px * 4;
            fillPaint.setColor(0x38ffe078);
            canvas.drawCircle(lx + (lan.getWidth() * propScale) / 2f, ly + (lan.getHeight() * propScale) * 0.45f, px * 9, fillPaint);
            PixelCatSprites.drawPixelBitmap(canvas, lan, lx, ly, propScale, pixelPaint);
        }
        if (placedCamp.contains("camp_fire")) {
            Bitmap fire = PixelCatSprites.campfire(((int) (timeSec * 5f)) & 1);
            float fx = w * 0.69f;
            float fy = groundY - fire.getHeight() * propScale + px * 3;
            boolean roasting = nowMs < fireRoastUntilMs;
            fillPaint.setColor(roasting ? 0x58ffcf66 : 0x3ce9a54e);
            canvas.drawCircle(w * 0.74f, groundY - px * 2, px * (roasting ? 15 : 12), fillPaint);
            PixelCatSprites.drawPixelBitmap(canvas, fire, fx, fy, propScale, pixelPaint);
            recordHitbox("camp_fire", fx, fy, fire.getWidth() * propScale, fire.getHeight() * propScale);
            if (roasting) {
                // 꼬치 마시멜로 픽셀 연출!
                fillPaint.setColor(0xff8c5a32);
                canvas.drawRect(fx - px * 2, fy + px * 3, fx + px * 4, fy + px * 4, fillPaint);
                fillPaint.setColor(0xfffffdf7);
                canvas.drawRect(fx + px * 3, fy + px * 2, fx + px * 6, fy + px * 5, fillPaint);
            }
        } else {
            fillPaint.setColor(0xffe9e57d);
            for (int i = 0; i < 4; i++) {
                float fx = w * (0.68f + i * 0.055f) + (float) Math.sin(timeSec * 2f + i) * px * 2;
                float fy = groundY - px * (5 + i * 2) + (float) Math.cos(timeSec * 2.5f + i) * px;
                canvas.drawRect(fx, fy, fx + px * 1.4f, fy + px * 1.4f, fillPaint);
            }
        }

        // 6. 전경 바닥 소품 (미니 연못 & 피크닉 매트 & 활성 간식 그릇!)
        if (placedCamp.contains("camp_pond")) {
            Bitmap pond = PixelCatSprites.campPond(animFrame);
            float pox = w * 0.06f;
            float poy = groundY + px * 2;
            PixelCatSprites.drawPixelBitmap(canvas, pond, pox, poy, propScale, pixelPaint);
            recordHitbox("camp_pond", pox, poy, pond.getWidth() * propScale, pond.getHeight() * propScale);
            if (nowMs < pondSplashUntilMs) {
                float t = 1f - (pondSplashUntilMs - nowMs) / 1100f;
                float jumpY = (float) Math.sin(t * Math.PI) * px * 10f;
                Bitmap fish = PixelCatSprites.brookFish(animFrame);
                PixelCatSprites.drawPixelBitmap(canvas, fish, pox + px * 5, poy - jumpY, propScale, pixelPaint);
            }
        }
        if (placedCamp.contains("camp_picnic")) {
            Bitmap mat = PixelCatSprites.campPicnicMat();
            PixelCatSprites.drawPixelBitmap(canvas, mat, w * 0.41f, groundY - mat.getHeight() * propScale + px * 8, propScale, pixelPaint);
        }
        if (placedCamp.contains("camp_fountain")) {
            Bitmap fnt = PixelCatSprites.campFountain(animFrame);
            float fx = w * 0.24f;
            float fy = groundY - fnt.getHeight() * propScale + px * 9;
            PixelCatSprites.drawPixelBitmap(canvas, fnt, fx, fy, propScale, pixelPaint);
            recordHitbox("camp_fountain", fx, fy, fnt.getWidth() * propScale, fnt.getHeight() * propScale);
        }
        if (placedCamp.contains("camp_onsen")) {
            Bitmap ons = PixelCatSprites.campOnsen(animFrame);
            float ox = w * 0.68f;
            float oy = groundY - ons.getHeight() * propScale + px * 10;
            PixelCatSprites.drawPixelBitmap(canvas, ons, ox, oy, propScale, pixelPaint);
            recordHitbox("camp_onsen", ox, oy, ons.getWidth() * propScale, ons.getHeight() * propScale);
        }
        // ① 신비의 절약 알 부화기 렌더링 (70% 이상 흔들흔들 · 100% 금빛 발광!)
        if (eggState != null) {
            Bitmap eggBmp = PixelCatSprites.eggIncubator(eggState.tier().color, eggState.progress() >= 70);
            float ex = w * 0.87f;
            float ey = groundY + px * 1;
            float wobble = (!minimalMode && eggState.progress() >= 70)
                    ? (float) Math.sin(timeSec * (eggState.readyToHatch() ? 11f : 5.5f)) * 7f : 0f;
            if (eggState.readyToHatch()) {
                fillPaint.setColor(0x50f8d55c);
                canvas.drawCircle(ex + (eggBmp.getWidth() * propScale) / 2f,
                        ey + (eggBmp.getHeight() * propScale) / 2f, px * 8f, fillPaint);
            }
            canvas.save();
            canvas.rotate(wobble, ex + (eggBmp.getWidth() * propScale) / 2f, ey + eggBmp.getHeight() * propScale);
            PixelCatSprites.drawPixelBitmap(canvas, eggBmp, ex, ey, propScale, pixelPaint);
            canvas.restore();
        }
        if (activeTreat != null && activeTreat.isActive(nowMs)) {
            float bx = w * 0.48f;
            float by = groundY + px * 5;
            boolean goldTreat = "treat_gold_churu".equals(activeTreat.treat().id());
            fillPaint.setColor(0xff2b1d16);
            canvas.drawRect(bx - px * 4, by - px, bx + px * 4, by + px * 3, fillPaint);
            fillPaint.setColor(goldTreat ? 0xfff8d55c : 0xffe8883a);
            canvas.drawRect(bx - px * 3, by, bx + px * 3, by + px * 2, fillPaint);
            fillPaint.setColor(goldTreat ? 0xfffff7c2 : 0xfff596ae);
            float scentY = by - px * 3 - ((timeSec * px * 4f) % (px * 6));
            canvas.drawRect(bx - px, scentY, bx + px, scentY + px * 1.5f, fillPaint);
        }

        // 7. 놀러 온 숲속 동물 친구 최대 3마리 (실제 크기 비율 + 12종 고유 모션 + 이로치 ✨ 렌더링!)
        boolean petActive = nowMs < petUntilMs;
        float[] slotX = {0.20f, 0.78f, 0.34f};
        for (int i = 0; i < Math.min(3, visitors.size()); i++) {
            AnimalCatalog.Species sp = visitors.get(i);
            AnimalCatalog.MotionKind mk = sp.motionKind();
            float animRate = "HUMMINGBIRD".equals(sp.id()) ? 22f : mk.animRate;
            int vf = ((int) (timeSec * animRate + i)) & 1;
            boolean shiny = AddictiveGameEngine.isShinyFound(getContext(), sp.id());
            Bitmap bmp = AnimalCatalog.sprite(sp, vf, shiny);
            int aniScale = AnimalCatalog.renderScale(sp, density);

            float roamAmp = (mk == AnimalCatalog.MotionKind.CREEP_SLITHER || mk == AnimalCatalog.MotionKind.HEAVY_STOMP)
                    ? px * 1.6f : (mk == AnimalCatalog.MotionKind.SCURRY_DART ? px * 4.2f : px * 2.8f);
            float vx = w * slotX[i] + (minimalMode ? 0f : (float) Math.sin(timeSec * (0.7f * mk.speedMult) + i * 2.1f) * roamAmp);
            float baseAir = sp.isFlyer() ? px * 11f : 0f;
            if (!minimalMode && !sp.isFlyer()) {
                if (mk == AnimalCatalog.MotionKind.FROG_BOING) {
                    float cyc = (timeSec * 1.1f + i * 0.37f) % 1f;
                    if (cyc > 0.55f) baseAir = (float) Math.sin(((cyc - 0.55f) / 0.45f) * Math.PI) * px * 7.5f;
                } else if (mk == AnimalCatalog.MotionKind.SPRING_HOP) {
                    baseAir = Math.abs((float) Math.sin(timeSec * 3.4f + i)) * px * 4.5f;
                }
            }
            if (petActive) baseAir += Math.abs((float) Math.sin(timeSec * 10f + i)) * px * 4f;
            AnimalCatalog.computeMotionTransform(sp, timeSec + i * 1.3f, baseAir,
                    baseAir > px ? px * 80f : 0f, !minimalMode, px, motionOut);
            float totalLift = baseAir + (minimalMode ? 0f : motionOut[3]);

            boolean faceRight = i != 1;
            float drawW = bmp.getWidth() * aniScale;
            float drawH = bmp.getHeight() * aniScale;
            float left = vx - drawW / 2f;
            float top = groundY - drawH - totalLift + px * 4;
            float pivotY = groundY - totalLift + px * 4;

            if (mk == AnimalCatalog.MotionKind.MYSTIC_FLOAT && !minimalMode) {
                fillPaint.setColor(0x44f8e26b);
                canvas.drawCircle(vx, top + drawH * 0.5f, Math.max(drawW, drawH) * 0.52f, fillPaint);
            }
            canvas.save();
            if (!minimalMode) {
                canvas.rotate(motionOut[2], vx, pivotY);
                canvas.scale(motionOut[0], motionOut[1], vx, pivotY);
            }
            PixelCatSprites.drawPixelBitmap(canvas, bmp, left, top, aniScale, !faceRight, pixelPaint);
            canvas.restore();
            visitorHitboxes[i].set(left - px * 2, top - px * 2, left + drawW + px * 2, top + drawH + px * 2);
        }

        // 8. 중앙(또는 캣타워 위!)에서 쉬고 있는 지출냥이 + 진화 스킨 임팩트 오라!
        int catScale = Math.max(2, Math.round(density * 2.8f));
        int frame = ((int) (timeSec * 2.2f)) & 1;
        boolean onTower = nowMs < catOnTowerUntilMs && placedCamp.contains("camp_tower");
        PixelCatSprites.Pose pose = (petActive || onTower)
                ? PixelCatSprites.Pose.PET
                : (frame == 0 ? PixelCatSprites.Pose.SLEEP_0 : PixelCatSprites.Pose.SLEEP_1);
        String activeSkin = DopamineEngine.selectedSkinId(getContext());
        Bitmap cat = PixelCatSprites.cat(pose,
                profile != null ? profile.equippedHat() : "",
                profile != null ? profile.equippedScarf() : "",
                profile != null ? profile.equippedPack() : "",
                activeSkin);
        float catDrawW = cat.getWidth() * catScale;
        float catDrawH = cat.getHeight() * catScale;
        float left = (onTower ? towerTopX : w * 0.50f) - catDrawW / 2f;
        float top = (onTower ? towerTopY : groundY) - (PixelCatSprites.FOOT_BASELINE_Y * catScale) + px * 4;
        if (!minimalMode) {
            PixelCatSprites.drawSkinAura(canvas, activeSkin, left + catDrawW * 0.5f, top + catDrawH * 0.52f,
                    catDrawW * 0.58f, timeSec, fillPaint);
        }
        PixelCatSprites.drawPixelBitmap(canvas, cat, left, top, catScale, pixelPaint);

        // 9. 소품/동물 터치 감성 말풍선
        if (nowMs < speechUntilMs && speechText != null && !speechText.isEmpty()) {
            bubbleTextPaint.setTextSize(density * 11f);
            float tw = bubbleTextPaint.measureText(speechText);
            float bw = Math.min(w - density * 16f, tw + density * 20f);
            float bh = density * 24f;
            float bx = w * 0.5f;
            float by = density * 20f;
            bubbleRect.set(bx - bw / 2f, by - bh / 2f, bx + bw / 2f, by + bh / 2f);
            fillPaint.setColor(0xe6fffbf0);
            canvas.drawRoundRect(bubbleRect, density * 12f, density * 12f, fillPaint);
            bubbleTextPaint.setColor(0xff2b1d16);
            canvas.drawText(speechText, bx, by + density * 4f, bubbleTextPaint);
        }
    }

    @Override @SuppressLint("ClickableViewAccessibility")
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_UP) {
            float x = event.getX();
            float y = event.getY();
            long now = System.currentTimeMillis();

            // 1. 놀러 온 동물 친구 터치 -> 쓰다듬기 & 친밀도 +1!
            for (int i = 0; i < Math.min(3, visitors.size()); i++) {
                if (visitorHitboxes[i].contains(x, y)) {
                    AnimalCatalog.Species sp = visitors.get(i);
                    AddictiveGameEngine.recordAnimalEncounter(getContext(), sp.id(), false, 1);
                    int lv = AddictiveGameEngine.affinityLevel(getContext(), sp.id());
                    petUntilMs = now + 1400L;
                    speechText = sp.name() + " 쓰다듬기 완료! (친밀도 ♥" + lv + ")";
                    speechUntilMs = now + 2600L;
                    SsmHaptics.confirm(this);
                    AdventureDex.playSfx(getContext(), "pet");
                    if (listener != null) listener.onCampInteraction(speechText, false);
                    invalidate();
                    return true;
                }
            }

            // 2. 캠핑 소품 개별 터치 인터랙션!
            for (Map.Entry<String, RectF> entry : propHitboxes.entrySet()) {
                if (entry.getValue().contains(x, y)) {
                    String id = entry.getKey();
                    if ("camp_fire".equals(id)) fireRoastUntilMs = now + 2200L;
                    else if ("camp_telescope".equals(id)) starWishUntilMs = now + 1600L;
                    else if ("camp_tower".equals(id)) catOnTowerUntilMs = now + 2600L;
                    else if ("camp_guitar".equals(id)) guitarNoteUntilMs = now + 1400L;
                    else if ("camp_pond".equals(id)) pondSplashUntilMs = now + 1100L;

                    String msg = AddictiveGameEngine.interactCampProp(getContext(), id, campBonusMult);
                    boolean rewarded = msg.contains("●)");
                    speechText = msg;
                    speechUntilMs = now + 2800L;
                    SsmHaptics.confirm(this);
                    AdventureDex.playSfx(getContext(), rewarded ? "treasure" : "pet");
                    if (listener != null) listener.onCampInteraction(msg, rewarded);
                    invalidate();
                    return true;
                }
            }

            // 3. 기본 터치: 지출냥이 쓰다듬기
            petUntilMs = now + 1400L;
            speechText = "골골골~ 쉼터에서 같이 쉬니까 좋다냥!";
            speechUntilMs = now + 2000L;
            SsmHaptics.tick(this);
            AdventureDex.playSfx(getContext(), "pet");
            invalidate();
            return true;
        }
        return event.getActionMasked() == MotionEvent.ACTION_DOWN;
    }
}
