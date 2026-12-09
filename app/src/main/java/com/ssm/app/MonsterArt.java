package com.ssm.app;

/**
 * 지출냥이(PixelCatSprites) 100% 동일 화풍의 16비트 픽셀 몬스터 아틀라스 (v3.5 리마스터):
 * - 따뜻한 에스프레소 1px 외곽선(K = 0xff2b1d16), 선명한 실루엣, 또렷한 눈과 코지 팔레트
 * - 치즈냥이(24×20)와 픽셀 블록 크기가 정확히 일치하도록 네이티브 도트(16×16 / 24×24 / 32×32)를
 *   2배 정수 스케일로 출력(32×32 / 48×48 / 64×64)해 '믹셀(잡탕)' 현상을 원천 제거!
 * - 10종 최종 보스 전체를 IdleDefenseEngine.STAGE_BOSSES 이름/설정에 100% 맞춰 전면 리마스터링!
 */
public final class MonsterArt {
    private MonsterArt() {}

    // PixelCatSprites.java와 100% 동일한 치즈냥이 코지 픽셀 팔레트!
    private static final int K = 0xff2b1d16;   // Warm dark espresso 1px outline (same as Cheese Cat!)
    private static final int E = 0xff1e1410;   // Crisp dot eyes / deep void
    private static final int W = 0xfffffdf7;   // Warm pixel white
    private static final int C = 0xfff5ead6;   // Cream highlight / bone / ivory
    private static final int P = 0xfff79ab0;   // Rosy pink blush / sakura / tongue
    private static final int PR = 0xffe86b8a;  // Deeper sakura pink
    private static final int O = 0xffe8883a;   // Warm cheese orange / brass
    private static final int L = 0xfff8b84e;   // Honey gold
    private static final int Y = 0xfff8d85c;   // Sunny yellow / crown / lightning
    private static final int S = 0xffa65728;   // Cinnamon brown / bark / wood
    private static final int D = 0xff6e4028;   // Deep warm brown / dark bark
    private static final int R = 0xffe04e58;   // Berry red / mushroom cap / cape
    private static final int RD = 0xff9e2f3d;  // Deep berry shadow
    private static final int G = 0xff5ca364;   // Cozy forest green
    private static final int GL = 0xff92cc78;  // Sunlit leaf highlight / emerald glow
    private static final int GD = 0xff356847;  // Deep pine shadow
    private static final int B = 0xff66b6de;   // Sky / ice / abyss blue
    private static final int BL = 0xffa8e0f7;  // Ice / starlight cyan highlight
    private static final int BD = 0xff3b6e94;  // Deep ocean / storm / armor blue
    private static final int V = 0xff8d6ec4;   // Cozy lavender / cosmic violet
    private static final int VL = 0xffc4a8f0;  // Soft lilac highlight
    private static final int VD = 0xff4c3875;  // Deep twilight / void violet
    private static final int GR = 0xff9aa4ad;  // Soft warm grey / stone / steel
    private static final int GRL = 0xffcdd5db; // Light silver / snow / highlight metal
    private static final int GRD = 0xff5a646e; // Slate stone / dark iron

    /** 16×16 / 24×24 / 32×32 코지 도트 그리드 빌더 (자동 1px K 외곽선 + 2배 정수 스케일 출력). */
    private static final class CozyGrid {
        final int w, h;
        final int[][] g;
        final int frame;

        CozyGrid(int w, int h, int frame) {
            this.w = w;
            this.h = h;
            this.g = new int[h][w];
            this.frame = frame & 3;
        }

        void px(int x, int y, int col) {
            if (x >= 0 && y >= 0 && x < w && y < h) g[y][x] = col;
        }

        void rect(int x, int y, int ww, int hh, int col) {
            for (int j = y; j < y + hh; j++) {
                for (int i = x; i < x + ww; i++) px(i, j, col);
            }
        }

        void line(int x0, int y0, int x1, int y1, int col) {
            int dx = Math.abs(x1 - x0), sx = x0 < x1 ? 1 : -1;
            int dy = -Math.abs(y1 - y0), sy = y0 < y1 ? 1 : -1;
            int err = dx + dy;
            int x = x0, y = y0;
            while (true) {
                px(x, y, col);
                if (x == x1 && y == y1) break;
                int e2 = 2 * err;
                if (e2 >= dy) { err += dy; x += sx; }
                if (e2 <= dx) { err += dx; y += sy; }
            }
        }

        void thickLine(int x0, int y0, int x1, int y1, int col) {
            line(x0, y0, x1, y1, col);
            line(x0 + 1, y0, x1 + 1, y1, col);
            line(x0, y0 + 1, x1, y1 + 1, col);
        }

        /** 통통하고 매끈한 치즈냥이풍 라운드 바디 (모서리 1px 자동 깎기 + 상단 광택/하단 음영). */
        void plumpBody(int x, int y, int ww, int hh, int main, int light, int shade) {
            for (int j = y; j < y + hh; j++) {
                for (int i = x; i < x + ww; i++) {
                    boolean corner = (i == x || i == x + ww - 1) && (j == y || j == y + hh - 1);
                    if (corner && ww >= 5 && hh >= 5) continue;
                    int col = main;
                    if (j <= y + Math.max(0, hh / 4)) col = light;
                    else if (j >= y + hh - Math.max(1, hh / 4)) col = shade;
                    px(i, j, col);
                }
            }
        }

        void oval(int cx, int cy, float rx, float ry, int col) {
            int x0 = (int) Math.floor(cx - rx), x1 = (int) Math.ceil(cx + rx);
            int y0 = (int) Math.floor(cy - ry), y1 = (int) Math.ceil(cy + ry);
            for (int j = y0; j <= y1; j++) {
                for (int i = x0; i <= x1; i++) {
                    double dx = (i - cx) / Math.max(0.5, rx);
                    double dy = (j - cy) / Math.max(0.5, ry);
                    if (dx * dx + dy * dy <= 1.0) px(i, j, col);
                }
            }
        }

        void shadedOval(int cx, int cy, float rx, float ry, int main, int light, int shade) {
            int x0 = (int) Math.floor(cx - rx), x1 = (int) Math.ceil(cx + rx);
            int y0 = (int) Math.floor(cy - ry), y1 = (int) Math.ceil(cy + ry);
            for (int j = y0; j <= y1; j++) {
                for (int i = x0; i <= x1; i++) {
                    double dx = (i - cx) / Math.max(0.5, rx);
                    double dy = (j - cy) / Math.max(0.5, ry);
                    if (dx * dx + dy * dy <= 1.0) {
                        int col = main;
                        if (dy < -0.35) col = light;
                        else if (dy > 0.40) col = shade;
                        px(i, j, col);
                    }
                }
            }
        }

        /** 치즈냥이 화풍 얼굴: 또렷한 눈 + 깜빡임 + 분홍 볼터치 + 귀여운/위엄있는 입. */
        void cozyFace(int lx, int rx, int ey, int blushCol, boolean angry, boolean bigEyes) {
            boolean blink = frame == 2;
            if (blink) {
                px(lx, ey, E); px(lx + (bigEyes ? 1 : 0), ey, E);
                px(rx, ey, E); px(rx + (bigEyes ? 1 : 0), ey, E);
            } else if (bigEyes) {
                rect(lx, ey - 1, 2, 2, E); px(lx, ey - 1, W);
                rect(rx, ey - 1, 2, 2, E); px(rx, ey - 1, W);
            } else {
                px(lx, ey, E);
                px(rx, ey, E);
            }
            if (angry) {
                px(lx + 1, ey - 1, K);
                px(rx - 1, ey - 1, K);
            }
            if (blushCol != 0) {
                px(lx - 1, ey + 1, blushCol);
                px(rx + (bigEyes ? 2 : 1), ey + 1, blushCol);
            }
            int mx = (lx + rx + (bigEyes ? 1 : 0)) / 2;
            px(mx, ey + 1, E);
        }

        /** 위엄있는 보스 발광 눈빛 (깜빡임 포함). */
        void bossGlowEyes(int lx, int rx, int ey, int glowCol, boolean angry) {
            if (frame == 2) {
                rect(lx, ey, 2, 1, K);
                rect(rx, ey, 2, 1, K);
            } else {
                rect(lx, ey - 1, 2, 2, K);
                rect(rx, ey - 1, 2, 2, K);
                px(lx, ey, glowCol); px(lx + 1, ey, glowCol);
                px(rx, ey, glowCol); px(rx + 1, ey, glowCol);
                px(lx, ey - 1, W);
                px(rx, ey - 1, W);
            }
            if (angry) {
                px(lx + 1, ey - 2, K); px(lx + 2, ey - 1, K);
                px(rx, ey - 2, K); px(rx - 1, ey - 1, K);
            }
        }

        void crown(int cx, int topY) {
            rect(cx - 3, topY + 2, 7, 2, Y);
            px(cx - 3, topY + 1, Y); px(cx, topY, Y); px(cx + 3, topY + 1, Y);
            px(cx - 2, topY + 2, L); px(cx, topY + 2, R); px(cx + 2, topY + 2, L);
        }

        void wings(int lx, int rx, int wy, int wSpan, int main, int light) {
            int flap = (frame == 1) ? -2 : (frame == 3 ? 1 : 0);
            for (int i = 1; i <= wSpan; i++) {
                int yOff = (i * flap) / Math.max(1, wSpan);
                int hBar = Math.max(2, 4 - i / 2);
                rect(lx - i, wy + yOff, 1, hBar, i <= 2 ? light : main);
                rect(rx + i, wy + yOff, 1, hBar, i <= 2 ? light : main);
            }
        }

        void feet(int lx, int rx, int fy, int col) {
            int step = (frame == 1) ? -1 : (frame == 3 ? 1 : 0);
            rect(lx, fy + (step < 0 ? -1 : 0), 2, 2, col);
            rect(rx, fy + (step > 0 ? -1 : 0), 2, 2, col);
        }

        /** 자동 1px 따뜻한 에스프레소 외곽선(K)을 두르고 2배 정수 업스케일(믹셀 0%!). */
        int[][] build2x() {
            int[][] outlined = new int[h][w];
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    if (g[y][x] != 0) {
                        outlined[y][x] = g[y][x];
                    } else {
                        boolean adj = (x > 0 && g[y][x - 1] != 0)
                                || (x + 1 < w && g[y][x + 1] != 0)
                                || (y > 0 && g[y - 1][x] != 0)
                                || (y + 1 < h && g[y + 1][x] != 0);
                        if (adj) outlined[y][x] = K;
                    }
                }
            }
            int[][] out = new int[h * 2][w * 2];
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int col = outlined[y][x];
                    if (col == 0) continue;
                    out[y * 2][x * 2] = col;
                    out[y * 2][x * 2 + 1] = col;
                    out[y * 2 + 1][x * 2] = col;
                    out[y * 2 + 1][x * 2 + 1] = col;
                }
            }
            return out;
        }
    }

    /** 30종 스테이지 잡몹 (치즈냥이 화풍 16×16 → 32×32 정수 2배). */
    public static int[][] mob(int stage, int variant, int frame) {
        int f = frame & 3;
        int b = (f == 1) ? -1 : (f == 3 ? 1 : 0);
        int id = Math.floorMod(stage, 10) * 3 + Math.floorMod(variant, 3);
        CozyGrid p = new CozyGrid(16, 16, f);

        switch (id) {
            case 0 -> { // 꿀떡 미믹: 통통한 분홍·크림 꿀떡 슬라임!
                p.shadedOval(8, 10 + b, 5.2f, 4.0f, P, W, PR);
                p.px(7, 5 + b, G); p.px(8, 4 + b, GL); p.px(9, 5 + b, G); // 잎사귀
                p.cozyFace(5, 10, 10 + b, PR, false, false);
                p.px(8, 12 + b, R); // 낼름 혀
            }
            case 1 -> { // 뼈다귀 도둑쥐: 둥근 생쥐 + 등 위 하얀 뼈다귀!
                p.line(12, 11 + b, 14, 9 + b, P); // 꼬리
                p.rect(6, 4 + b, 5, 2, W); p.px(5, 4 + b, C); p.px(11, 5 + b, C); // 뼈다귀
                p.shadedOval(7, 10 + b, 4.5f, 3.2f, GR, GRL, GRD);
                p.oval(4, 6 + b, 1.5f, 1.5f, GR); p.px(4, 6 + b, P); // 동그란 귀
                p.px(4, 9 + b, E); p.px(2, 10 + b, P); // 눈 & 분홍 코
                p.feet(4, 9, 13, GRD);
            }
            case 2 -> { // 가마솥 임프: 둥근 무쇠 가마솥 + 머리 위 활활 불꽃!
                p.oval(8, 3 + b, 2.0f, 1.8f, Y); p.px(8, 1 + b, O); p.px(8, 4 + b, R);
                p.shadedOval(8, 9 + b, 4.8f, 4.0f, GRD, GR, K);
                p.rect(2, 8 + b, 1, 2, GR); p.rect(13, 8 + b, 1, 2, GR); // 솥 손잡이
                p.px(5, 9 + b, Y); p.px(10, 9 + b, Y); p.px(7, 11 + b, O); p.px(8, 11 + b, O);
                p.feet(5, 9, 13, D);
            }
            case 3 -> { // 뿌리 기어벌레: 통통한 2마디 초록 애벌레 + 새싹!
                p.px(5, 3 + b, GL); p.px(6, 2 + b, G); p.px(6, 4 + b, G);
                p.shadedOval(5, 9 + b, 3.2f, 3.2f, G, GL, GD);
                p.shadedOval(10, 10 + b, 3.0f, 2.6f, G, GL, GD);
                p.cozyFace(3, 6, 9 + b, P, false, false);
                p.feet(3, 10, 13, GD);
            }
            case 4 -> { // 가시멧돼지: 갈기 돋은 갈색 아기 멧돼지 + 엄니!
                p.px(6, 4 + b, D); p.px(9, 4 + b, D); p.px(11, 5 + b, D); // 등 가시
                p.shadedOval(8, 9 + b, 5.2f, 3.6f, S, O, D);
                p.rect(2, 9 + b, 3, 3, P); p.px(3, 11 + b, W); // 돼지코 + 엄니
                p.px(5, 8 + b, E); p.px(6, 7 + b, K);
                p.feet(4, 10, 13, D);
            }
            case 5 -> { // 등불 나방 (공중): 숲속 나방 + 노란 등불!
                p.wings(6, 9, 5 + b, 4, G, GL);
                p.px(3, 6 + b, Y); p.px(12, 6 + b, Y);
                p.shadedOval(8, 8 + b, 2.2f, 3.8f, S, L, D);
                p.px(6, 3 + b, Y); p.px(9, 3 + b, Y); // 더듬이
                p.cozyFace(7, 8, 6 + b, 0, false, false);
                p.rect(7, 12 + b, 2, 2, Y); // 등불
            }
            case 6 -> { // 종이 낭인: 넓은 삿갓 쓴 귀요미 사무라이!
                p.rect(2, 4 + b, 12, 2, L); p.rect(5, 3 + b, 6, 1, Y); // 삿갓
                p.plumpBody(4, 6 + b, 8, 7, W, W, C);
                p.rect(4, 9 + b, 8, 2, R); // 붉은 띠
                p.line(12, 9 + b, 14, 4 + b, BL); // 파란 종이검
                p.cozyFace(6, 9, 7 + b, P, true, false);
                p.feet(5, 9, 13, S);
            }
            case 7 -> { // 꽃잎 여우: 복슬복슬 분홍 벚꽃 여우!
                p.shadedOval(12, 9 + b, 2.5f, 3.2f, P, W, PR); // 복슬 꼬리
                p.shadedOval(6, 9 + b, 3.8f, 3.5f, PR, P, RD);
                p.rect(3, 4 + b, 2, 2, PR); p.rect(8, 4 + b, 2, 2, PR); // 뾰족 귀
                p.rect(5, 10 + b, 3, 2, W);
                p.cozyFace(4, 8, 8 + b, P, false, false);
                p.feet(4, 9, 13, RD);
            }
            case 8 -> { // 도깨비 가면불 (공중): 벚꽃 축제 가면 + 도깨비불!
                p.rect(4, 2 + b, 2, 3, P); p.rect(10, 2 + b, 2, 3, P); // 가면 귀
                p.shadedOval(8, 7 + b, 4.2f, 4.2f, W, W, C);
                p.px(5, 5 + b, R); p.px(10, 5 + b, R); // 축제 무늬
                p.cozyFace(6, 9, 7 + b, P, true, false);
                p.rect(6, 12 + b, 4, 2, PR); p.px(7, 14 + b, Y); // 불꽃 꼬리
            }
            case 9 -> { // 포자 꼬마: 둥근 빨간 점박이 버섯 친구!
                p.shadedOval(8, 6 + b, 6.0f, 3.2f, R, PR, RD);
                p.px(5, 5 + b, W); p.px(10, 6 + b, W); p.px(8, 4 + b, W);
                p.plumpBody(5, 9 + b, 6, 4, C, W, L);
                p.cozyFace(6, 9, 10 + b, P, false, false);
                p.feet(5, 9, 13, S);
            }
            case 10 -> { // 버섯 갑각게: 버섯 모자 쓴 꽃게!
                p.shadedOval(8, 6 + b, 4.5f, 2.6f, V, VL, VD); p.px(6, 5 + b, W); p.px(9, 6 + b, W);
                p.shadedOval(8, 10 + b, 4.8f, 2.6f, R, O, RD);
                p.rect(1, 6 + b, 2, 4, R); p.rect(13, 6 + b, 2, 4, R); // 큰 집게발
                p.cozyFace(6, 10, 10 + b, P, true, false);
                p.feet(4, 10, 13, RD);
            }
            case 11 -> { // 독안개 외눈 (공중): 보라 포자 솜뭉치!
                p.wings(4, 11, 6 + b, 3, VL, W);
                p.shadedOval(8, 8 + b, 4.0f, 4.0f, V, VL, VD);
                p.oval(8, 8 + b, 2.2f, 2.2f, W); p.rect(7, 7 + b, 2, 2, E); p.px(7, 7 + b, Y);
                p.px(5, 13 + b, VL); p.px(8, 14 + b, V); p.px(10, 13 + b, VL);
            }
            case 12 -> { // 절벽 뿔염소: 복슬 하얀 산양 + 굽은 노란 뿔!
                p.line(4, 3 + b, 6, 5 + b, Y); p.line(11, 3 + b, 9, 5 + b, Y);
                p.shadedOval(8, 9 + b, 4.8f, 3.8f, W, W, GRL);
                p.cozyFace(4, 8, 8 + b, P, false, false);
                p.px(6, 12 + b, C);
                p.feet(4, 10, 13, GRD);
            }
            case 13 -> { // 현무암 기사: 돌갑옷 꼬마 기사 + 둥근 방패 & 검!
                p.plumpBody(4, 4 + b, 8, 9, BD, B, GRD);
                p.rect(5, 6 + b, 6, 2, K); p.px(6, 6 + b, Y); p.px(9, 6 + b, Y);
                p.shadedOval(2, 9 + b, 2.0f, 2.6f, GR, GRL, GRD); // 둥근 방패
                p.rect(13, 3 + b, 1, 7, GRL); p.rect(12, 8 + b, 3, 1, Y); // 검
                p.feet(5, 9, 13, GRD);
            }
            case 14 -> { // 폭풍 하피 (공중): 하늘색 바람새!
                p.wings(5, 10, 5 + b, 4, B, BL);
                p.shadedOval(8, 8 + b, 3.2f, 4.0f, B, BL, BD);
                p.rect(7, 8 + b, 2, 2, Y); // 부리
                p.cozyFace(6, 9, 6 + b, P, true, false);
                p.feet(6, 8, 12 + b, Y);
            }
            case 15 -> { // 녹슨 전갈: 말린 꼬리 구리빛 아기 전갈!
                p.line(11, 8 + b, 13, 4 + b, S); p.rect(11, 2 + b, 3, 2, Y); // 독침 꼬리
                p.shadedOval(7, 10 + b, 4.2f, 3.0f, S, O, D);
                p.rect(1, 7 + b, 3, 3, O); p.rect(2, 6 + b, 2, 1, L);
                p.cozyFace(5, 8, 9 + b, P, true, false);
                p.feet(4, 9, 13, D);
            }
            case 16 -> { // 태엽 사냥개: 황금 태엽 달린 동글 강아지!
                p.rect(8, 2 + b, 4, 2, Y); p.px(9, 4 + b, L); // 황금 태엽
                p.shadedOval(8, 9 + b, 4.8f, 3.8f, O, L, S);
                p.rect(3, 4 + b, 2, 3, S); p.rect(8, 4 + b, 2, 3, S); // 귀
                p.cozyFace(4, 8, 8 + b, P, true, false);
                p.feet(4, 10, 13, D);
            }
            case 17 -> { // 단풍 가고일 (공중): 단풍잎 + 날개 석상 임프!
                p.wings(5, 10, 5 + b, 4, S, O);
                p.px(7, 3 + b, R); p.px(8, 2 + b, O); p.px(9, 3 + b, R); // 단풍잎
                p.shadedOval(8, 8 + b, 3.2f, 3.8f, GR, GRL, GRD);
                p.cozyFace(6, 9, 7 + b, P, true, false);
                p.feet(6, 8, 12 + b, GRD);
            }
            case 18 -> { // 산호 아귀: 빛나는 초롱 달린 통통 아귀!
                p.line(7, 4 + b, 4, 2 + b, BL); p.rect(2, 2 + b, 2, 2, Y); // 초롱
                p.shadedOval(8, 9 + b, 4.6f, 4.0f, BD, B, VD);
                p.rect(13, 7 + b, 2, 4, B); // 꼬리 지느러미
                p.cozyFace(5, 9, 8 + b, 0, true, false);
                p.px(5, 11 + b, W); p.px(8, 11 + b, W);
            }
            case 19 -> { // 심연 문어: 둥근 보라 문어 친구!
                p.shadedOval(8, 7 + b, 4.8f, 4.2f, V, VL, VD);
                p.cozyFace(5, 10, 7 + b, P, false, true);
                p.rect(3, 11 + b, 2, 3, V); p.rect(7, 11 + b, 2, 3, VD); p.rect(11, 11 + b, 2, 3, V);
            }
            case 20 -> { // 유령 등불해파리 (공중): 반짝 파스텔 해파리!
                p.shadedOval(8, 6 + b, 5.2f, 3.6f, BL, W, B);
                p.cozyFace(5, 10, 6 + b, P, false, false);
                int sway = (f == 1) ? 1 : (f == 3 ? -1 : 0);
                p.rect(4 + sway, 10 + b, 1, 4, B); p.rect(7, 10 + b, 2, 4, BL); p.rect(11 - sway, 10 + b, 1, 4, B);
            }
            case 21 -> { // 얼음 천산갑: 눈꽃 얼음 등껍질!
                p.shadedOval(8, 9 + b, 5.0f, 3.8f, B, BL, BD);
                p.rect(5, 5 + b, 6, 2, W); p.px(8, 4 + b, BL);
                p.cozyFace(4, 8, 9 + b, P, false, false);
                p.feet(4, 10, 13, BD);
            }
            case 22 -> { // 서리 송곳니: 복슬 하얀 설산 늑대!
                p.shadedOval(8, 9 + b, 4.8f, 3.8f, W, W, BL);
                p.rect(3, 3 + b, 2, 3, BL); p.rect(8, 3 + b, 2, 3, BL); // 늑대 귀
                p.rect(4, 10 + b, 6, 2, B);
                p.cozyFace(4, 8, 7 + b, P, true, false);
                p.feet(4, 10, 13, BD);
            }
            case 23 -> { // 눈보라 올빼미 (공중): 동글 하얀 눈올빼미!
                p.wings(4, 11, 5 + b, 3, W, BL);
                p.shadedOval(8, 8 + b, 4.0f, 4.6f, W, W, GRL);
                p.px(7, 8 + b, Y); p.px(8, 8 + b, O);
                p.cozyFace(5, 9, 6 + b, P, false, true);
            }
            case 24 -> { // 구름 거신병: 몽글 흰구름 솜사탕 친구!
                p.oval(5, 6 + b, 3.0f, 2.5f, W); p.oval(10, 6 + b, 3.0f, 2.5f, W);
                p.shadedOval(8, 9 + b, 5.5f, 3.6f, W, W, BL);
                p.cozyFace(5, 10, 8 + b, P, false, false);
                p.feet(5, 9, 13, B);
            }
            case 25 -> { // 광륜 파수병: 황금 광륜 꼬마 천사 기사!
                p.rect(5, 2 + b, 6, 1, Y);
                p.wings(4, 11, 6 + b, 3, W, Y);
                p.shadedOval(8, 9 + b, 4.0f, 4.0f, L, Y, O);
                p.cozyFace(6, 9, 8 + b, P, false, false);
                p.feet(5, 9, 13, S);
            }
            case 26 -> { // 별비늘 와이번 (공중): 아기 하늘 용!
                p.wings(5, 10, 4 + b, 4, B, VL);
                p.px(6, 3 + b, Y); p.px(9, 3 + b, Y);
                p.shadedOval(8, 8 + b, 3.2f, 3.8f, B, BL, BD);
                p.rect(6, 9 + b, 4, 3, Y);
                p.cozyFace(6, 9, 6 + b, P, true, false);
            }
            case 27 -> { // 공허의 아귀: 별빛 우주 슬라임!
                p.shadedOval(8, 9 + b, 5.0f, 4.0f, VD, V, K);
                p.px(5, 6 + b, Y); p.px(11, 7 + b, BL);
                p.px(5, 8 + b, Y); p.px(10, 8 + b, Y);
                p.rect(6, 10 + b, 4, 2, W);
                p.feet(5, 9, 13, V);
            }
            case 28 -> { // 흑요석 켄타우로스: 보라별빛 꼬마 기사마!
                p.shadedOval(7, 6 + b, 3.2f, 2.6f, V, VL, VD);
                p.shadedOval(8, 10 + b, 4.8f, 2.6f, VD, V, K);
                p.rect(13, 2 + b, 1, 10, Y); // 황금 창
                p.cozyFace(5, 8, 6 + b, P, true, false);
                p.feet(4, 10, 13, Y);
            }
            default -> { // 일식의 사신 (공중): 초승달 지팡이 꼬마 밤유령!
                p.shadedOval(8, 8 + b, 4.0f, 4.6f, VD, V, K);
                p.rect(5, 6 + b, 6, 3, K); p.px(6, 7 + b, Y); p.px(9, 7 + b, Y);
                p.rect(13, 4 + b, 1, 9, L); p.rect(12, 2 + b, 3, 2, Y);
            }
        }
        return p.build2x();
    }

    /** 10종 5웨이브 중간보스 (치즈냥이 화풍 24×24 → 48×48 정수 2배, 비사각 조형 실루엣!). */
    public static int[][] midBoss(int stage, int frame) {
        int f = frame & 3;
        int b = (f == 1) ? -1 : (f == 3 ? 1 : 0);
        int st = Math.floorMod(stage, 10);
        CozyGrid p = new CozyGrid(24, 24, f);

        switch (st) {
            case 0 -> { // 도살자 붉은엄니: 붉은엄니 멧돼지 + 도살자 큰 칼!
                p.oval(11, 4 + b, 4.0f, 2.2f, W); // 요리사 모자
                p.shadedOval(11, 13 + b, 6.8f, 6.2f, S, O, D);
                p.rect(6, 6 + b, 3, 3, S); p.rect(14, 6 + b, 3, 3, S); // 멧돼지 귀
                p.oval(11, 14 + b, 3.0f, 2.0f, P); // 코
                p.line(7, 15 + b, 5, 11 + b, W); p.line(15, 15 + b, 17, 11 + b, W); // 붉은/하얀 엄니
                p.rect(19, 6 + b, 3, 7, GRL); p.rect(19, 13 + b, 2, 4, D); // 식칼
                p.cozyFace(8, 13, 10 + b, P, true, true);
                p.feet(7, 14, 19, D);
            }
            case 1 -> { // 뿌리뿔 수호자: 가지 뿔 돋은 숲 사슴 정령!
                p.line(8, 7 + b, 4, 2 + b, S); p.line(5, 4 + b, 3, 5 + b, S); p.oval(4, 2 + b, 2.0f, 1.5f, GL);
                p.line(15, 7 + b, 19, 2 + b, S); p.line(18, 4 + b, 20, 5 + b, S); p.oval(19, 2 + b, 2.0f, 1.5f, GL);
                p.shadedOval(12, 13 + b, 6.2f, 6.0f, G, GL, GD);
                p.oval(12, 16 + b, 3.5f, 2.5f, C);
                p.cozyFace(8, 14, 11 + b, P, false, true);
                p.feet(8, 14, 19, S);
            }
            case 2 -> { // 청동 방울도깨비: 쌍뿔 붉은 도깨비 + 거대 황금 방울!
                p.line(8, 6 + b, 6, 2 + b, Y); p.line(15, 6 + b, 17, 2 + b, Y); // 뿔
                p.shadedOval(11, 13 + b, 6.4f, 6.2f, R, PR, RD);
                p.oval(20, 12 + b, 2.8f, 3.0f, Y); p.px(20, 13 + b, D); p.rect(19, 8 + b, 2, 2, L); // 황금 방울
                p.cozyFace(7, 13, 10 + b, P, true, true);
                p.feet(7, 14, 19, RD);
            }
            case 3 -> { // 기생 사마귀: 버섯 갓 + 뾰족한 쌍낫 사마귀!
                p.shadedOval(12, 6 + b, 8.2f, 3.5f, R, PR, RD);
                p.px(8, 5 + b, W); p.px(15, 5 + b, W); p.px(12, 4 + b, Y);
                p.shadedOval(12, 14 + b, 4.6f, 5.2f, G, GL, GD);
                p.thickLine(7, 13 + b, 2, 10 + b, GL); p.line(2, 10 + b, 3, 15 + b, W); // 왼 낫
                p.thickLine(16, 13 + b, 21, 10 + b, GL); p.line(21, 10 + b, 20, 15 + b, W); // 오른 낫
                p.cozyFace(9, 14, 11 + b, P, true, true);
                p.feet(8, 14, 19, GD);
            }
            case 4 -> { // 외눈 암석대장: 울퉁불퉁 바위 어깨 + 빛나는 노란 외눈!
                p.oval(6, 10 + b, 3.8f, 3.5f, GR); p.oval(18, 10 + b, 3.8f, 3.5f, GR); // 바위 어깨
                p.shadedOval(12, 13 + b, 6.5f, 6.5f, GR, GRL, GRD);
                p.oval(12, 11 + b, 3.0f, 2.5f, W); p.oval(12, 11 + b, 1.5f, 1.5f, E); p.px(11, 10 + b, Y);
                p.oval(3, 16 + b, 2.2f, 2.5f, GRD); p.oval(21, 16 + b, 2.2f, 2.5f, GRD); // 거대 주먹
                p.feet(7, 15, 19, GRD);
            }
            case 5 -> { // 황동 시계전갈: 머리 위 굽은 전갈 꼬리 + 시계 배 + 쌍집게!
                p.thickLine(17, 11 + b, 20, 5 + b, S); p.thickLine(20, 5 + b, 13, 2 + b, O); p.rect(10, 2 + b, 3, 2, Y); // 전갈 독침
                p.shadedOval(12, 13 + b, 6.5f, 5.2f, O, L, S);
                p.oval(12, 14 + b, 3.5f, 3.5f, W); p.line(12, 14 + b, 12, 11 + b, E); p.line(12, 14 + b, 14, 14 + b, R); // 시계판
                p.oval(3, 10 + b, 2.4f, 2.4f, Y); p.oval(21, 10 + b, 2.4f, 2.4f, Y); // 황금 집게
                p.cozyFace(8, 14, 10 + b, 0, true, false);
                p.feet(7, 15, 18, D);
            }
            case 6 -> { // 심해 등불기사: 산호 투구 초롱 + 삼지창!
                p.line(12, 5 + b, 12, 2 + b, BL); p.oval(12, 2 + b, 1.8f, 1.5f, Y); // 등불
                p.shadedOval(11, 13 + b, 6.0f, 6.5f, BD, B, VD);
                p.rect(20, 4 + b, 2, 15, Y); p.rect(18, 3 + b, 1, 4, BL); p.rect(20, 2 + b, 2, 4, BL); p.rect(23, 3 + b, 1, 4, BL); // 삼지창
                p.bossGlowEyes(8, 13, 10 + b, Y, true);
                p.feet(7, 14, 19, VD);
            }
            case 7 -> { // 빙하 바다코끼리: 눈 덮인 등 + 둥근 바다코끼리 + 긴 상아!
                p.shadedOval(12, 13 + b, 7.5f, 6.0f, B, BL, BD);
                p.oval(12, 7 + b, 4.5f, 2.0f, W); // 눈 모자
                p.rect(8, 13 + b, 2, 5, W); p.rect(14, 13 + b, 2, 5, W); // 긴 상아
                p.cozyFace(8, 14, 10 + b, P, false, true);
                p.feet(6, 16, 19, BD);
            }
            case 8 -> { // 태양날개 그리핀 (공중): 활짝 편 황금 독수리 날개 + 사자 몸!
                p.wings(6, 17, 6 + b, 5, Y, W);
                p.shadedOval(12, 12 + b, 5.2f, 5.8f, O, L, S);
                p.rect(10, 11 + b, 4, 3, Y); // 날카로운 부리
                p.cozyFace(8, 14, 9 + b, P, true, true);
                p.feet(8, 14, 18 + b, Y);
            }
            default -> { // 공허 키메라: 쌍뿔 + 보라 날개 + 오로라 갈기 야수!
                p.wings(6, 17, 7 + b, 4, V, BL);
                p.line(8, 6 + b, 6, 2 + b, Y); p.line(15, 6 + b, 17, 2 + b, Y);
                p.shadedOval(12, 13 + b, 6.0f, 6.0f, VD, V, K);
                p.oval(12, 16 + b, 4.2f, 2.2f, VL);
                p.bossGlowEyes(8, 14, 10 + b, BL, true);
                p.feet(7, 15, 19, V);
            }
        }
        return p.build2x();
    }

    /**
     * 👑 10종 최종 스테이지 거대 보스 전면 리마스터 (32×32 네이티브 → 64×64 정수 2배).
     * IdleDefenseEngine.STAGE_BOSSES 의 정확한 이름과 설정을 100% 반영한 비사각(유기적) 픽셀 조형!
     */
    public static int[][] boss(int stage, int frame) {
        int f = frame & 3;
        int b = (f == 1) ? -1 : (f == 3 ? 1 : 0);
        int st = Math.floorMod(stage, 10);
        CozyGrid p = new CozyGrid(32, 32, f);

        switch (st) {
            case 0 -> {
                // 0: 굶주린 사슬 오우거 — 지상 보스 · 가마솥 철퇴와 사슬 갑주!
                int swing = (f == 1) ? -2 : (f == 3 ? 2 : 0);
                // 왼손 거대 가시 가마솥 철퇴!
                p.line(7, 15 + b, 4, 10 + b + swing, GR);
                p.shadedOval(5, 8 + b + swing, 4.0f, 3.8f, GRD, GR, K);
                p.px(2, 6 + b + swing, GRL); p.px(5, 4 + b + swing, GRL); p.px(8, 6 + b + swing, GRL); // 철퇴 가시
                p.px(4, 6 + b + swing, Y); p.px(6, 6 + b + swing, O); // 가마솥 불씨
                // 넓은 오우거 어깨 + 근육질 상체 (역삼각형 조형)
                p.shadedOval(16, 15 + b, 9.5f, 7.8f, O, L, S);
                p.shadedOval(16, 22 + b, 7.2f, 4.5f, S, O, D);
                // 오우거 머리 + 쌍뿔
                p.shadedOval(16, 8 + b, 5.8f, 4.5f, O, L, S);
                p.thickLine(11, 5 + b, 9, 2 + b, C); p.px(9, 1 + b, W);
                p.thickLine(20, 5 + b, 22, 2 + b, C); p.px(23, 1 + b, W);
                // 가슴을 가로지르는 사슬 갑주 + 황금 버클
                p.line(9, 12 + b, 23, 20 + b, GRL); p.line(10, 13 + b, 22, 21 + b, GRD);
                p.line(23, 12 + b, 9, 20 + b, GRL); p.line(22, 13 + b, 10, 21 + b, GRD);
                p.rect(14, 15 + b, 4, 3, Y); p.rect(15, 16 + b, 2, 1, R);
                // 오른팔 큰 주먹
                p.shadedOval(26, 17 + b, 3.2f, 3.6f, O, L, S);
                p.rect(24, 15 + b, 4, 2, GRD); // 사슬 완갑
                // 오우거 얼굴 (빛나는 눈 + 송곳니)
                p.bossGlowEyes(12, 18, 8 + b, Y, true);
                p.rect(13, 11 + b, 6, 2, RD);
                p.px(13, 10 + b, W); p.px(18, 10 + b, W); // 아래 송곳니
                // 육중한 다리
                int step = (f == 1) ? -1 : (f == 3 ? 1 : 0);
                p.rect(10, 25 + (step < 0 ? -1 : 0), 4, 5, D);
                p.rect(18, 25 + (step > 0 ? -1 : 0), 4, 5, D);
            }
            case 1 -> {
                // 1: 천년수 고목왕 — 지상 보스 · 뿌리 왕관과 숲의 심장! (100% 웅장한 고목 나무왕!)
                // 울창하고 둥글게 펼쳐진 천년 고목 잎사귀 수관(Canopy)!
                p.shadedOval(16, 7 + b, 11.5f, 5.2f, G, GL, GD);
                p.shadedOval(8, 10 + b, 6.2f, 4.2f, G, GL, GD);
                p.shadedOval(24, 10 + b, 6.2f, 4.2f, G, GL, GD);
                p.oval(12, 5 + b, 4.0f, 2.5f, GL); p.oval(20, 5 + b, 4.0f, 2.5f, GL);
                // 수관 꼭대기 황금 이끼 뿌리 왕관!
                p.line(12, 4 + b, 11, 1 + b, Y); p.line(16, 4 + b, 16, 1 + b, Y); p.line(20, 4 + b, 21, 1 + b, Y);
                p.rect(11, 3 + b, 10, 2, L); p.px(16, 3 + b, GL);
                // 양쪽으로 뻗은 나뭇가지 팔 + 잎사귀 주먹!
                p.thickLine(9, 17 + b, 3, 15 + b, S); p.thickLine(3, 15 + b, 2, 19 + b, D);
                p.oval(3, 14 + b, 2.4f, 2.0f, GL);
                p.thickLine(22, 17 + b, 28, 15 + b, S); p.thickLine(28, 15 + b, 29, 19 + b, D);
                p.oval(28, 14 + b, 2.4f, 2.0f, GL);
                // 굵직하고 옹이진 고목 나무 줄기 몸통!
                p.plumpBody(10, 12 + b, 12, 14, S, O, D);
                p.line(12, 13 + b, 12, 24 + b, D); p.line(19, 14 + b, 19, 24 + b, D); // 나무껍질 결
                // 가슴 속 찬란하게 빛나는 '숲의 심장' 에메랄드 수정!
                p.oval(16, 21 + b, 2.6f, 2.8f, GD);
                p.oval(16, 21 + b, 1.8f, 2.0f, GL);
                p.px(16, 20 + b, W); p.px(15, 21 + b, Y);
                // 고목 나무 얼굴 (지혜롭고 위엄있는 빛나는 눈 + 나무 수염/입)
                p.bossGlowEyes(12, 18, 15 + b, Y, true);
                p.rect(14, 17 + b, 4, 2, K); p.px(15, 17 + b, GL);
                // 걷는 4갈래 천년 뿌리 다리!
                int rShift = (f == 1) ? -1 : (f == 3 ? 1 : 0);
                p.thickLine(11, 25, 6, 29 + rShift, D);
                p.thickLine(14, 25, 12, 30 - rShift, S);
                p.thickLine(18, 25, 20, 30 + rShift, S);
                p.thickLine(21, 25, 26, 29 - rShift, D);
                // 흩날리는 숲 잎사귀 포인트
                p.px(5, 6 + b, P); p.px(26, 7 + b, Y); p.px(9, 11 + b, P);
            }
            case 2 -> {
                // 2: 구미호 월영 — 공중 보스 · 아홉 꼬리의 벚꽃 요괴!
                int sway = (f == 1) ? -1 : (f == 3 ? 1 : 0);
                // 뒤로 부채꼴처럼 찬란하게 펼쳐진 분홍·하양 9미 꼬리 후광!
                int[][] tailTips = {
                        {3, 18 + sway}, {3, 11 - sway}, {7, 5 + sway},
                        {16, 3 - sway},
                        {25, 5 + sway}, {28, 11 - sway}, {28, 18 + sway}
                };
                for (int[] tip : tailTips) {
                    p.thickLine(16, 17 + b, tip[0], tip[1] + b, W);
                    p.oval(tip[0], tip[1] + b, 2.2f, 2.2f, P);
                    p.px(tip[0], tip[1] + b, PR);
                }
                // 우아한 벚꽃 무녀 도포 몸통 (공중 부유)
                p.shadedOval(16, 20 + b, 5.2f, 6.0f, W, W, C);
                p.rect(12, 20 + b, 8, 3, PR); // 붉은 벚꽃 오비
                p.line(13, 25 + b, 11, 28 + b, P); p.line(18, 25 + b, 20, 28 + b, P); // 흩날리는 옷자락
                // 날렵하고 예쁜 하얀 여우 얼굴 + 뾰족한 큰 여우 귀!
                p.thickLine(11, 10 + b, 9, 4 + b, W); p.px(10, 6 + b, PR);
                p.thickLine(20, 10 + b, 22, 4 + b, W); p.px(21, 6 + b, PR);
                p.shadedOval(16, 12 + b, 5.5f, 4.5f, W, W, C);
                p.px(16, 9 + b, Y); p.px(15, 10 + b, Y); // 이마 황금 초승달 문양!
                p.cozyFace(13, 18, 12 + b, PR, false, true);
                p.px(16, 14 + b, PR); // 여우 코
                // 주변 벚꽃 도깨비불
                p.oval(6, 24 + b, 1.5f, 1.5f, PR); p.px(6, 24 + b, Y);
                p.oval(26, 23 + b, 1.5f, 1.5f, PR); p.px(26, 23 + b, Y);
            }
            case 3 -> {
                // 3: 포자 여왕 아라크네 — 지상 보스 · 독버섯 거미의 모후!
                int legStep = (f == 1) ? -1 : (f == 3 ? 1 : 0);
                // 6개의 절지 관절 거미 다리 (좌 3개, 우 3개 — 확연히 드러나는 거미 실루엣!)
                int[] ly = {16, 19, 22};
                for (int i = 0; i < 3; i++) {
                    int s = (i % 2 == 0) ? legStep : -legStep;
                    // 왼쪽 관절 다리
                    p.line(10, ly[i] + b, 5 - i, ly[i] - 3 + b + s, VD);
                    p.line(5 - i, ly[i] - 3 + b + s, 2 + i, 28 + s, K);
                    // 오른쪽 관절 다리
                    p.line(21, ly[i] + b, 26 + i, ly[i] - 3 + b - s, VD);
                    p.line(26 + i, ly[i] - 3 + b - s, 29 - i, 28 - s, K);
                }
                // 뒤쪽에 솟은 거대 점박이 독버섯 여왕 복부!
                p.shadedOval(16, 10 + b, 9.5f, 5.5f, R, PR, RD);
                p.oval(10, 9 + b, 2.0f, 1.5f, W); p.oval(22, 9 + b, 2.0f, 1.5f, W);
                p.oval(16, 7 + b, 1.8f, 1.4f, Y); p.px(13, 12 + b, VL); p.px(19, 12 + b, VL);
                // 독버섯 위 황금 여왕 왕관!
                p.crown(16, 1 + b);
                // 앞쪽 보라 거미 여왕 흉부 + 4개의 빛나는 거미 눈 + 독니!
                p.shadedOval(16, 19 + b, 6.2f, 5.0f, VD, V, K);
                p.oval(16, 22 + b, 3.2f, 2.0f, VL);
                p.px(12, 18 + b, Y); p.px(14, 17 + b, R); p.px(17, 17 + b, R); p.px(19, 18 + b, Y); // 4개 거미 눈!
                p.px(14, 22 + b, W); p.px(17, 22 + b, W); // 독니
                p.px(6, 5 + b, VL); p.px(26, 6 + b, GL); // 떠다니는 독포자
            }
            case 4 -> {
                // 4: 뇌조 카라스 — 공중 보스 · 번개 날개의 절벽 지배자!
                int flap = (f == 1) ? -3 : (f == 3 ? 2 : 0);
                // 양쪽으로 거대하게 펼친 폭풍 번개 깃털 날개!
                for (int i = 0; i < 11; i++) {
                    int yw = 10 + b + (i * flap) / 8 + (i / 3);
                    int hh = Math.max(3, 8 - i / 2);
                    int col = (i % 3 == 0) ? Y : (i < 5 ? BD : B);
                    p.rect(11 - i, yw, 1, hh, col);
                    p.rect(20 + i, yw, 1, hh, col);
                    if (i == 9 || i == 6) { // 날개 끝 번개 깃털 스파크
                        p.px(11 - i, yw - 1, Y);
                        p.px(20 + i, yw - 1, Y);
                    }
                }
                // 번개 꼬리깃
                p.line(14, 22 + b, 11, 29 + b, BD); p.line(16, 23 + b, 16, 30 + b, Y); p.line(18, 22 + b, 21, 29 + b, BD);
                // 날렵한 맹금류 몸통 + 황금 가슴 깃털
                p.shadedOval(16, 15 + b, 5.5f, 7.2f, BD, B, VD);
                p.shadedOval(16, 18 + b, 3.2f, 4.0f, Y, W, L);
                // 뾰족한 번개 볏 + 날카로운 황금 독수리 부리!
                p.line(14, 7 + b, 12, 3 + b, Y); p.line(16, 6 + b, 16, 2 + b, W); p.line(18, 7 + b, 20, 3 + b, Y);
                p.bossGlowEyes(12, 18, 10 + b, Y, true);
                p.rect(14, 12 + b, 4, 3, Y); p.rect(15, 15 + b, 2, 1, O); // 갈고리 부리
                // 날카로운 황금 발톱
                p.line(12, 23 + b, 11, 26 + b, Y); p.line(19, 23 + b, 20, 26 + b, Y);
            }
            case 5 -> {
                // 5: 움직이는 철의 성채 — 지상 보스 · 태엽 심장과 황동 포대!
                // 좌우 망루 탑 + 펄럭이는 붉은 성채 깃발!
                p.rect(4, 5 + b, 6, 17, GRD); p.rect(5, 6 + b, 4, 15, GR);
                p.rect(22, 5 + b, 6, 17, GRD); p.rect(23, 6 + b, 4, 15, GR);
                // 망루 톱니 성가퀴(Battlements)
                p.rect(3, 3 + b, 2, 3, GRL); p.rect(6, 3 + b, 2, 3, GRL); p.rect(9, 3 + b, 2, 3, GRL);
                p.rect(21, 3 + b, 2, 3, GRL); p.rect(24, 3 + b, 2, 3, GRL); p.rect(27, 3 + b, 2, 3, GRL);
                // 붉은 깃발
                p.rect(6, 1 + b, 1, 3, Y); p.rect(7, 1 + b, 3, 2, R);
                p.rect(25, 1 + b, 1, 3, Y); p.rect(22, 1 + b, 3, 2, R);
                // 중앙 성채 본관 + 성가퀴
                p.rect(9, 7 + b, 14, 17, GR); p.rect(10, 8 + b, 12, 3, GRL);
                p.rect(11, 5 + b, 3, 2, GRL); p.rect(15, 5 + b, 2, 2, GRL); p.rect(18, 5 + b, 3, 2, GRL);
                // 양쪽에서 툭 튀어나온 황동 대포 포대!
                p.rect(1, 13 + b, 5, 3, O); p.rect(1, 13 + b, 1, 3, K); p.px(2, 14 + b, Y);
                p.rect(26, 13 + b, 5, 3, O); p.rect(30, 13 + b, 1, 3, K); p.px(29, 14 + b, Y);
                // 성채 눈 슬릿 (붉은 감시등)
                p.rect(11, 10 + b, 10, 2, K); p.px(13, 10 + b, R); p.px(18, 10 + b, R);
                // 중앙 회전하는 황금 태엽 심장 + 화로 성문!
                p.oval(16, 16 + b, 3.6f, 3.6f, Y); p.oval(16, 16 + b, 1.8f, 1.8f, R); p.px(16, 16 + b, W);
                if (f % 2 == 0) {
                    p.px(16, 12 + b, L); p.px(16, 20 + b, L); p.px(12, 16 + b, L); p.px(20, 16 + b, L);
                } else {
                    p.px(13, 13 + b, L); p.px(19, 13 + b, L); p.px(13, 19 + b, L); p.px(19, 19 + b, L);
                }
                // 철제 보행 기계 다리!
                int step = (f == 1) ? -1 : (f == 3 ? 1 : 0);
                p.rect(6, 23 + (step < 0 ? -1 : 0), 5, 6, GRD); p.rect(7, 24, 3, 2, O);
                p.rect(21, 23 + (step > 0 ? -1 : 0), 5, 6, GRD); p.rect(22, 24, 3, 2, O);
            }
            case 6 -> {
                // 6: 심해룡 레비아탄 — 지상 보스 · 심연의 송곳니와 촉수!
                int sw = (f == 1) ? 1 : (f == 3 ? -1 : 0);
                // S자로 웅장하게 똬리를 튼 심해룡 몸통 (하단까지 끊김 없이 연결!)
                p.shadedOval(16, 22 + b, 10.5f, 4.0f, BD, B, VD);
                p.shadedOval(21, 18 + b, 6.2f, 4.4f, BD, B, VD);
                p.shadedOval(16, 15 + b, 5.5f, 4.2f, BD, B, VD);
                p.shadedOval(21, 11 + b, 4.2f, 3.2f, B, BL, BD); // 뒷등 지느러미 곡선
                // 등 지느러미 볏 (빛나는 청록)
                p.line(23, 8 + b, 27, 5 + b, BL); p.line(25, 12 + b, 29, 10 + b, BL); p.line(26, 17 + b, 30, 16 + b, Y);
                // 사나운 심해룡 머리 (왼쪽 위 돌출) + 초롱 뿔 + 날카로운 송곳니!
                p.shadedOval(11, 9 + b, 6.2f, 4.8f, BD, B, VD);
                p.line(12, 4 + b, 7, 2 + b, BL); p.oval(5, 2 + b, 1.8f, 1.5f, Y); // 심연 등불 촉수
                p.line(15, 5 + b, 18, 2 + b, BL); // 용 뿔
                p.bossGlowEyes(7, 13, 8 + b, Y, true);
                // 벌린 용 아가리와 하얀 송곳니!
                p.rect(5, 11 + b, 7, 3, RD);
                p.px(6, 11 + b, W); p.px(8, 11 + b, W); p.px(10, 11 + b, W);
                p.px(7, 13 + b, W); p.px(9, 13 + b, W);
                // 하단 몸통에서 자연스럽게 뻗어 나오는 심연의 촉수 5가닥!
                for (int i = 0; i < 5; i++) {
                    int tx = 7 + i * 4;
                    int dx = (i % 2 == 0) ? sw : -sw;
                    p.thickLine(tx, 24 + b, tx + dx, 29, i % 2 == 0 ? V : BD);
                    p.px(tx + dx, 29, BL);
                }
            }
            case 7 -> {
                // 7: 빙하 거수 베헤모스 — 지상 보스 · 상아와 수정 빙갑!
                // 등 위로 솟아오른 삼각 수정 빙갑 크리스탈 3봉우리!
                p.oval(12, 9 + b, 2.5f, 3.0f, BL); p.line(12, 4 + b, 12, 8 + b, W);
                p.oval(18, 7 + b, 3.0f, 4.5f, B); p.rect(17, 3 + b, 2, 5, BL); p.px(18, 2 + b, W);
                p.oval(24, 10 + b, 2.5f, 3.2f, BL); p.line(24, 5 + b, 24, 9 + b, W);
                // 육중한 설백·빙하 거수(매머드/베헤모스) 몸체!
                p.shadedOval(18, 17 + b, 9.5f, 7.5f, W, W, BL);
                p.shadedOval(18, 13 + b, 8.2f, 4.5f, BL, W, B); // 빙갑 등판
                // 머리 + 눈보라 갈기
                p.shadedOval(10, 14 + b, 5.8f, 5.2f, W, W, BL);
                p.bossGlowEyes(6, 11, 13 + b, B, true);
                // 앞쪽으로 우아하고 웅장하게 휘어진 초대형 상아 2개!
                p.thickLine(7, 17 + b, 2, 15 + b, C); p.thickLine(2, 15 + b, 1, 10 + b, W);
                p.thickLine(12, 18 + b, 7, 20 + b, C); p.thickLine(7, 20 + b, 4, 16 + b, W);
                // 코끼리/베헤모스 코
                p.thickLine(8, 16 + b, 8, 22 + b, BL);
                // 기둥처럼 육중한 4개의 빙하 다리!
                int step = (f == 1) ? -1 : (f == 3 ? 1 : 0);
                p.rect(8, 23 + (step < 0 ? -1 : 0), 4, 7, BD); p.rect(8, 28, 4, 2, BL);
                p.rect(15, 24 + (step > 0 ? -1 : 0), 4, 6, B);
                p.rect(22, 23 + (step < 0 ? -1 : 0), 4, 7, BD); p.rect(22, 28, 4, 2, BL);
            }
            case 8 -> {
                // 8: 성운룡 아스트라 — 공중 보스 · 별빛 날개와 우주 비늘!
                int flap = (f == 1) ? -2 : (f == 3 ? 2 : 0);
                // 양쪽으로 펼쳐진 아치형 별빛 성운 드래곤 날개!
                for (int i = 0; i < 10; i++) {
                    int arch = Math.abs(i - 4) / 2;
                    int yw = 9 + b + arch + (i * flap) / 7;
                    int hh = Math.max(4, 10 - i / 2);
                    int col = (i < 4) ? V : (i < 7 ? B : VD);
                    p.rect(11 - i, yw, 1, hh, col);
                    p.rect(20 + i, yw, 1, hh, col);
                }
                // 날개 위 반짝이는 별빛 점들!
                p.px(4, 12 + b + flap, Y); p.px(7, 13 + b, W); p.px(5, 16 + b + flap, BL);
                p.px(27, 12 + b + flap, Y); p.px(24, 13 + b, W); p.px(26, 16 + b + flap, BL);
                // S자로 뻗은 우아한 드래곤 꼬리 + 별끝 장식
                p.thickLine(16, 22 + b, 20, 27 + b, V); p.thickLine(20, 27 + b, 14, 29 + b, B);
                p.oval(13, 29 + b, 1.6f, 1.6f, Y);
                // 용 몸통 + 가슴 속 찬란한 황금 성운 코어!
                p.shadedOval(16, 17 + b, 5.2f, 6.2f, VD, V, K);
                p.oval(16, 17 + b, 2.8f, 2.8f, Y); p.oval(16, 17 + b, 1.5f, 1.5f, W);
                // 뿔 달린 위엄있는 우주 드래곤 머리!
                p.line(12, 6 + b, 9, 2 + b, Y); p.line(20, 6 + b, 23, 2 + b, Y);
                p.shadedOval(16, 8 + b, 5.0f, 3.8f, B, BL, VD);
                p.bossGlowEyes(12, 18, 8 + b, Y, true);
                p.px(15, 10 + b, W); p.px(17, 10 + b, W);
            }
            default -> {
                // 9: 일식의 군주 에레보스 — 최종 보스 · 공허 왕관과 여섯 개의 팔!
                int sway = (f == 1) ? -1 : (f == 3 ? 1 : 0);
                // 머리 위 장엄한 '개기일식(검은 태양 + 황금 코로나)' 공허 왕관 후광!
                p.oval(16, 6 + b, 5.5f, 4.5f, Y);
                p.oval(16, 6 + b, 3.6f, 2.8f, E); // 검은 일식 핵
                p.px(10, 5 + b, W); p.px(22, 5 + b, W); p.px(16, 1 + b, W); // 코로나 섬광
                // 좌우 3개씩, 총 '여섯 개의 팔' (독보적인 최종 보스 실루엣!)
                // 상단 쌍팔 (별빛 오브)
                p.thickLine(11, 14 + b, 4, 9 + b + sway, VD); p.oval(3, 8 + b + sway, 1.6f, 1.6f, Y);
                p.thickLine(20, 14 + b, 27, 9 + b - sway, VD); p.oval(28, 8 + b - sway, 1.6f, 1.6f, Y);
                // 중단 쌍팔 (공허 초승달 검)
                p.thickLine(10, 18 + b, 3, 17 + b - sway, V); p.rect(1, 15 + b - sway, 2, 4, BL);
                p.thickLine(21, 18 + b, 28, 17 + b + sway, V); p.rect(29, 15 + b + sway, 2, 4, BL);
                // 하단 쌍팔 (암흑 에너지 손톱)
                p.thickLine(11, 22 + b, 5, 25 + b + sway, VD); p.px(4, 26 + b + sway, PR);
                p.thickLine(20, 22 + b, 26, 25 + b - sway, VD); p.px(27, 26 + b - sway, PR);
                // 군주의 왕포와 공허 육체 (아래로 스며드는 우주 망토)
                p.shadedOval(16, 17 + b, 6.2f, 7.2f, VD, V, K);
                p.line(13, 24 + b, 11, 29 + b, VD); p.line(16, 24 + b, 16, 30 + b, V); p.line(19, 24 + b, 21, 29 + b, VD);
                // 황금 어깨 갑주 & 흉부 일식 코어
                p.rect(10, 12 + b, 3, 2, Y); p.rect(19, 12 + b, 3, 2, Y);
                p.oval(16, 20 + b, 2.2f, 2.2f, PR); p.px(16, 20 + b, Y);
                // 후드 속 신비로운 군주 얼굴 + 빛나는 황금 눈
                p.shadedOval(16, 12 + b, 4.5f, 3.6f, K, VD, E);
                p.bossGlowEyes(13, 17, 12 + b, Y, true);
            }
        }
        return p.build2x();
    }

    /** ② 돌발 추격전 전용: 황금 코인 보따리를 메고 전력질주하는 도트 영수증 고블린 (16×16 → 32×32)! */
    public static int[][] goldGoblin(int frame) {
        int f = frame & 3;
        int b = (f == 1) ? -1 : (f == 3 ? 1 : 0);
        CozyGrid p = new CozyGrid(16, 16, f);
        // 등 뒤 초대형 반짝 황금 코인 보따리!
        p.shadedOval(11, 7 + b, 3.8f, 4.0f, Y, W, L);
        p.px(10, 5 + b, W); p.px(12, 8 + b, O);
        // 뾰족 귀 초록 도둑 고블린 몸통
        p.shadedOval(6, 9 + b, 3.6f, 3.8f, G, GL, GD);
        p.line(3, 7 + b, 1, 5 + b, GL); p.line(8, 6 + b, 10, 4 + b, GL); // 뾰족 귀
        p.rect(4, 10 + b, 5, 2, S); // 도둑 조끼
        p.cozyFace(4, 7, 8 + b, P, true, false);
        // 전력질주 다리
        int run = (f % 2 == 0) ? 1 : -1;
        p.rect(4 + run, 13, 2, 2, GD);
        p.rect(8 - run, 13, 2, 2, GD);
        return p.build2x();
    }

    /** 테스트 호환용 더미 (탭드래곤 게임 내 완전 삭제). */
    public static int[][] raidDragon(int frame) {
        return boss(8, frame);
    }
}
