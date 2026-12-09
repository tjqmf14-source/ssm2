package com.ssm.app;

import android.graphics.Canvas;
import android.graphics.Paint;

import java.util.Random;

/**
 * 16비트 도트 액션 RPG 전용 고품질 VFX 엔진 (pixelfx · pixel-vfx-codex 기법 적용):
 * - 3~5프레임 크레센트 스미어 슬래시 (일반 베기 · 어퍼컷 · 내려찍기 · 360도 회오리)
 * - 휴시프트(Hue-Shift) 스파크/불꽃 파티클 (중력 · 마찰 · 크기 감쇠)
 * - 도트 충격파 링 · 크리티컬 8방향 스타버스트 · 번개 볼트 · 착지/질주 흙먼지 구름
 * - 히트스톱(Hitstop) 프레임 정지 + 방향성 카메라 마이크로 쉐이크
 */
final class PixelVfxEngine {
    enum SlashStyle { SWIPE, UPPERCUT, SLAM, WHIRLWIND }

    private static final class Slash {
        boolean active;
        float x, y, radius, age, life;
        SlashStyle style;
        int coreColor, trailColor;
        boolean crit;
    }

    private static final class Spark {
        boolean active;
        float x, y, vx, vy, age, life, sizePx;
        int c0, c1, c2; // Hue-shifted 3-step color ramp!
        boolean gravity, dust;
    }

    private static final class Ring {
        boolean active;
        float x, y, startR, endR, age, life;
        int color;
    }

    private static final class Bolt {
        boolean active;
        float x0, y0, x1, y1, age, life;
        int seed, color;
    }

    private final Slash[] slashes = new Slash[12];
    private final Spark[] sparks = new Spark[96];
    private final Ring[] rings = new Ring[12];
    private final Bolt[] bolts = new Bolt[6];
    private final Random rng = new Random();
    private final Paint paint = new Paint();

    // 게임필 핵심: 히트스톱 & 카메라 쉐이크 상태
    float hitstopSec = 0f;
    private float shakeSec = 0f;
    private float shakeMag = 0f;
    private float flashAlpha = 0f;
    private int flashColor = 0xffffffff;

    PixelVfxEngine() {
        paint.setAntiAlias(false);
        paint.setStyle(Paint.Style.FILL);
        for (int i = 0; i < slashes.length; i++) slashes[i] = new Slash();
        for (int i = 0; i < sparks.length; i++) sparks[i] = new Spark();
        for (int i = 0; i < rings.length; i++) rings[i] = new Ring();
        for (int i = 0; i < bolts.length; i++) bolts[i] = new Bolt();
    }

    /** 히트스톱 중이면 true 반환 (전투 물리만 찰나 정지해 묵직한 손맛 연출!). */
    boolean update(float dt) {
        if (shakeSec > 0f) shakeSec = Math.max(0f, shakeSec - dt);
        if (flashAlpha > 0f) flashAlpha = Math.max(0f, flashAlpha - dt * 4.5f);
        if (hitstopSec > 0f) {
            hitstopSec = Math.max(0f, hitstopSec - dt);
            return true;
        }
        for (Slash s : slashes) {
            if (!s.active) continue;
            s.age += dt;
            if (s.age >= s.life) s.active = false;
        }
        for (Spark p : sparks) {
            if (!p.active) continue;
            p.age += dt;
            if (p.age >= p.life) { p.active = false; continue; }
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            if (p.gravity) p.vy += 680f * dt;
            if (p.dust) {
                p.vx *= (1f - Math.min(0.9f, dt * 4.5f));
                p.vy -= 45f * dt; // 먼지 구름은 부드럽게 상승
            } else {
                p.vx *= (1f - Math.min(0.8f, dt * 2.2f));
            }
        }
        for (Ring r : rings) {
            if (!r.active) continue;
            r.age += dt;
            if (r.age >= r.life) r.active = false;
        }
        for (Bolt b : bolts) {
            if (!b.active) continue;
            b.age += dt;
            if (b.age >= b.life) b.active = false;
        }
        return false;
    }

    float shakeOffsetX() {
        if (shakeSec <= 0f) return 0f;
        return (rng.nextFloat() * 2f - 1f) * shakeMag;
    }

    float shakeOffsetY() {
        if (shakeSec <= 0f) return 0f;
        return (rng.nextFloat() * 2f - 1f) * shakeMag * 0.7f;
    }

    void triggerJuice(float hitstop, float shakeTime, float shakePx, int flashCol, float flashA) {
        hitstopSec = Math.max(hitstopSec, hitstop);
        shakeSec = Math.max(shakeSec, shakeTime);
        shakeMag = Math.max(shakeMag, shakePx);
        if (flashA > flashAlpha) {
            flashColor = flashCol;
            flashAlpha = flashA;
        }
    }

    void spawnSlash(float x, float y, float radius, SlashStyle style, int trailColor, boolean crit) {
        for (Slash s : slashes) {
            if (!s.active) {
                s.active = true;
                s.x = x;
                s.y = y;
                s.radius = radius;
                s.age = 0f;
                s.life = (style == SlashStyle.WHIRLWIND) ? 0.30f : (crit ? 0.24f : 0.19f);
                s.style = style;
                s.coreColor = 0xfffffdf7;
                s.trailColor = trailColor;
                s.crit = crit;
                return;
            }
        }
    }

    void spawnHitSparks(float x, float y, int count, float px, boolean crit) {
        int spawned = 0;
        for (Spark p : sparks) {
            if (p.active) continue;
            p.active = true;
            p.x = x;
            p.y = y;
            double ang = rng.nextDouble() * Math.PI * 2.0;
            float spd = (crit ? 150f : 95f) + rng.nextFloat() * (crit ? 220f : 140f);
            p.vx = (float) Math.cos(ang) * spd;
            p.vy = (float) Math.sin(ang) * spd - (crit ? 95f : 55f);
            p.age = 0f;
            p.life = (crit ? 0.36f : 0.26f) + rng.nextFloat() * 0.16f;
            p.sizePx = Math.max(2f, px * (crit ? 1.8f : 1.3f));
            p.c0 = 0xfffffdf7;
            p.c1 = crit ? 0xfff8d85c : 0xffffcf70;
            p.c2 = crit ? 0xffe04e58 : 0xffe8883a;
            p.gravity = true;
            p.dust = false;
            if (++spawned >= count) break;
        }
    }

    void spawnDustPuff(float x, float y, int count, float px) {
        int spawned = 0;
        for (Spark p : sparks) {
            if (p.active) continue;
            p.active = true;
            p.x = x + (rng.nextFloat() - 0.5f) * px * 5f;
            p.y = y;
            p.vx = (rng.nextFloat() - 0.5f) * 75f;
            p.vy = -18f - rng.nextFloat() * 28f;
            p.age = 0f;
            p.life = 0.28f + rng.nextFloat() * 0.16f;
            p.sizePx = Math.max(2f, px * 1.7f);
            p.c0 = 0xfffff7e6;
            p.c1 = 0xffe6d4b8;
            p.c2 = 0xffbfa482;
            p.gravity = false;
            p.dust = true;
            if (++spawned >= count) break;
        }
    }

    void spawnShockwave(float x, float y, float startR, float endR, int color, float life) {
        for (Ring r : rings) {
            if (!r.active) {
                r.active = true;
                r.x = x;
                r.y = y;
                r.startR = startR;
                r.endR = endR;
                r.age = 0f;
                r.life = life;
                r.color = color;
                return;
            }
        }
    }

    void spawnLightning(float x0, float y0, float x1, float y1, int color) {
        for (Bolt b : bolts) {
            if (!b.active) {
                b.active = true;
                b.x0 = x0; b.y0 = y0;
                b.x1 = x1; b.y1 = y1;
                b.age = 0f;
                b.life = 0.22f;
                b.seed = rng.nextInt(10000);
                b.color = color;
                return;
            }
        }
    }

    /** 크리티컬 대타격 콤보 VFX (스타버스트 + 충격파 + 스파크 + 히트스톱 + 미세 진동). */
    void spawnCritImpact(float x, float y, float px) {
        spawnHitSparks(x, y, 14, px, true);
        spawnShockwave(x, y, px * 3f, px * 17f, 0xfff8d85c, 0.24f);
        spawnLightning(x + (rng.nextFloat() - 0.5f) * px * 10f, y - px * 32f, x, y, 0xfff8e26b);
        triggerJuice(0.038f, 0.16f, px * 2.2f, 0xfffff2a6, 0.22f);
    }

    /** 보스 패링 대반격 VFX (황금 충격파 2중 링 + 18스파크 + 묵직한 히트스톱!). */
    void spawnParryCounter(float x, float y, float px) {
        spawnSlash(x, y, px * 18f, SlashStyle.WHIRLWIND, 0xfff8d85c, true);
        spawnShockwave(x, y, px * 4f, px * 28f, 0xfff8d85c, 0.34f);
        spawnShockwave(x, y, px * 2f, px * 20f, 0xfffffdf7, 0.24f);
        spawnHitSparks(x, y, 20, px, true);
        triggerJuice(0.065f, 0.24f, px * 3.5f, 0xfffff8d4, 0.36f);
    }

    void draw(Canvas canvas, int w, int h, float px) {
        float dot = Math.max(2f, px * 1.15f);

        // 1. 도트 충격파 링 (픽셀 그리드에 스냅된 계단 원)
        for (Ring r : rings) {
            if (!r.active) continue;
            float t = r.age / r.life;
            float curR = r.startR + (r.endR - r.startR) * (1f - (1f - t) * (1f - t));
            int alpha = Math.max(0, Math.min(255, Math.round((1f - t) * 235f)));
            paint.setColor((alpha << 24) | (r.color & 0x00ffffff));
            int steps = Math.max(12, Math.round(curR * 0.9f));
            for (int i = 0; i < steps; i++) {
                double a = (i / (double) steps) * Math.PI * 2.0;
                float rx = snap(r.x + (float) Math.cos(a) * curR, dot);
                float ry = snap(r.y + (float) Math.sin(a) * curR, dot);
                canvas.drawRect(rx, ry, rx + dot, ry + dot, paint);
            }
        }

        // 2. 크레센트 스미어 픽셀 슬래시 아크 (외곽 컬러 트레일 + 중앙 순백 코어!)
        for (Slash s : slashes) {
            if (!s.active) continue;
            float t = s.age / s.life;
            float startDeg, sweepDeg;
            switch (s.style) {
                case UPPERCUT -> { startDeg = 75f; sweepDeg = -160f; }
                case SLAM -> { startDeg = -135f; sweepDeg = 165f; }
                case WHIRLWIND -> { startDeg = t * 240f; sweepDeg = 270f; }
                default -> { startDeg = -80f; sweepDeg = 155f; }
            }
            float progressHead = Math.min(1f, t * 1.65f);
            float progressTail = Math.max(0f, (t - 0.25f) * 1.35f);
            int segs = 18;
            for (int i = 0; i <= segs; i++) {
                float u = i / (float) segs;
                if (u < progressTail || u > progressHead) continue;
                float ang = (float) Math.toRadians(startDeg + sweepDeg * u);
                // 크레센트 스미어 핵심: 가운데가 두껍고 양 끝이 날카롭게 좁아짐!
                float bell = (float) Math.sin(Math.max(0f, Math.min(1f, (u - progressTail) / Math.max(0.08f, progressHead - progressTail))) * Math.PI);
                float thick = Math.max(dot, dot * (s.crit ? 3.2f : 2.3f) * bell * (1f - t * 0.45f));
                float bx = snap(s.x + (float) Math.cos(ang) * s.radius, dot);
                float by = snap(s.y + (float) Math.sin(ang) * s.radius, dot);
                int trailA = Math.max(0, Math.min(255, Math.round((1f - t * 0.7f) * 245f)));
                paint.setColor((trailA << 24) | (s.trailColor & 0x00ffffff));
                canvas.drawRect(bx - thick * 0.5f, by - thick * 0.5f, bx + thick * 0.5f, by + thick * 0.5f, paint);
                if (bell > 0.35f && t < 0.75f) {
                    float core = thick * 0.52f;
                    paint.setColor((trailA << 24) | (s.coreColor & 0x00ffffff));
                    canvas.drawRect(bx - core * 0.5f, by - core * 0.5f, bx + core * 0.5f, by + core * 0.5f, paint);
                }
            }
            // 크리티컬 시 슬래시 중심에 8방향 픽셀 스타버스트!
            if (s.crit && t < 0.55f) {
                float ray = s.radius * 0.85f * (1f - t);
                int a = Math.round((1f - t / 0.55f) * 255f);
                paint.setColor((a << 24) | 0xfffffdf7);
                canvas.drawRect(s.x - ray, s.y - dot * 0.5f, s.x + ray, s.y + dot * 0.5f, paint);
                canvas.drawRect(s.x - dot * 0.5f, s.y - ray, s.x + dot * 0.5f, s.y + ray, paint);
            }
        }

        // 3. 세그먼트 픽셀 번개 볼트
        for (Bolt b : bolts) {
            if (!b.active) continue;
            float t = b.age / b.life;
            int a = Math.max(0, Math.min(255, Math.round((1f - t) * 255f)));
            int steps = 7;
            float prevX = b.x0, prevY = b.y0;
            for (int i = 1; i <= steps; i++) {
                float u = i / (float) steps;
                float jitter = (i < steps) ? (((((b.seed + i * 73) % 11) - 5) / 5f) * dot * 5f) : 0f;
                float nx = b.x0 + (b.x1 - b.x0) * u + jitter;
                float ny = b.y0 + (b.y1 - b.y0) * u;
                drawPixelLine(canvas, prevX, prevY, nx, ny, dot * 1.4f, (a << 24) | (b.color & 0x00ffffff));
                drawPixelLine(canvas, prevX, prevY, nx, ny, dot * 0.7f, (a << 24) | 0x00fffdf7);
                prevX = nx; prevY = ny;
            }
        }

        // 4. 휴시프트 픽셀 스파크 & 흙먼지 구름 파티클
        for (Spark p : sparks) {
            if (!p.active) continue;
            float t = p.age / p.life;
            int col = t < 0.30f ? p.c0 : (t < 0.68f ? p.c1 : p.c2);
            int a = Math.max(0, Math.min(255, Math.round((1f - t) * 255f)));
            paint.setColor((a << 24) | (col & 0x00ffffff));
            float sz = Math.max(dot * 0.8f, p.sizePx * (p.dust ? (1f + t * 0.6f) : (1f - t * 0.55f)));
            float sx = snap(p.x - sz * 0.5f, dot * 0.5f);
            float sy = snap(p.y - sz * 0.5f, dot * 0.5f);
            canvas.drawRect(sx, sy, sx + sz, sy + sz, paint);
        }

        // 5. 크리티컬 / 패링 화면 섬광 플래시
        if (flashAlpha > 0.01f) {
            int fa = Math.min(180, Math.round(flashAlpha * 255f));
            paint.setColor((fa << 24) | (flashColor & 0x00ffffff));
            canvas.drawRect(0, 0, w, h, paint);
        }
    }

    private void drawPixelLine(Canvas canvas, float x0, float y0, float x1, float y1, float sz, int color) {
        paint.setColor(color);
        float dist = (float) Math.hypot(x1 - x0, y1 - y0);
        int n = Math.max(2, Math.round(dist / Math.max(2f, sz * 0.8f)));
        for (int i = 0; i <= n; i++) {
            float u = i / (float) n;
            float x = snap(x0 + (x1 - x0) * u, sz * 0.5f);
            float y = snap(y0 + (y1 - y0) * u, sz * 0.5f);
            canvas.drawRect(x - sz * 0.5f, y - sz * 0.5f, x + sz * 0.5f, y + sz * 0.5f, paint);
        }
    }

    private static float snap(float v, float grid) {
        return Math.round(v / grid) * grid;
    }
}
