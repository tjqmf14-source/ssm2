package com.ssm.app;

import android.graphics.Bitmap;

import java.util.EnumMap;
import java.util.Map;

/**
 * 지출냥이 16비트 픽셀 RPG 전용 16×16 커스텀 메뉴·오브젝트 픽셀 아이콘 아틀라스.
 * - 시스템 이모지를 100% 대체하여 치즈냥이(PixelCatSprites) · 몬스터(MonsterArt)와
 *   동일한 1px 따뜻한 에스프레소 외곽선(K = 0xff2b1d16) & 코지 팔레트로 완벽 통일!
 */
final class PixelMenuIcons {
    enum Id {
        CAMP, SWORD, ARCADE, WARDROBE, BOOK,
        HARVEST, POTION, TREAT, EGG, COOK, DIARY, SQUAD, MAP,
        FEVER, RELIC, TARGET, CHEST, CHEST_OPEN, CHEST_LOCK, TROPHY,
        GACHA, FISHING, ISLAND, STOCK,
        OWNED, HAT, SCARF, PACK, SKIN, CAMP_PROP, SHIELD,
        ANVIL, TOWER, AWAKEN, RUSH
    }

    private static final int K = 0xff2b1d16;   // Warm espresso 1px outline
    private static final int W = 0xfffffdf7;   // Pixel white
    private static final int C = 0xfff5ead6;   // Cream
    private static final int Y = 0xfff8d85c;   // Gold yellow
    private static final int L = 0xfff8b84e;   // Honey gold
    private static final int O = 0xffe8883a;   // Warm orange
    private static final int S = 0xffa65728;   // Cinnamon wood
    private static final int D = 0xff6e4028;   // Deep oak
    private static final int R = 0xffe04e58;   // Berry crimson
    private static final int RD = 0xff9e2f3d;  // Deep red
    private static final int P = 0xfff79ab0;   // Soft pink
    private static final int G = 0xff5ca364;   // Forest green
    private static final int GL = 0xff92cc78;  // Bright leaf
    private static final int GD = 0xff356847;  // Pine dark
    private static final int B = 0xff66b6de;   // Sky blue
    private static final int BL = 0xffa8e0f7;  // Highlight ice
    private static final int BD = 0xff3b6e94;  // Deep ocean
    private static final int V = 0xff8d6ec4;   // Mystic violet
    private static final int VL = 0xffc4a8f0;  // Lilac
    private static final int GR = 0xff9aa4ad;  // Steel grey
    private static final int GRL = 0xffcdd5db; // Silver shine
    private static final int GRD = 0xff5a646e; // Dark iron

    private static final Map<Id, Bitmap> CACHE = new EnumMap<>(Id.class);

    private PixelMenuIcons() {}

    static Bitmap get(Id id) {
        Bitmap cached = CACHE.get(id);
        if (cached != null && !cached.isRecycled()) return cached;
        int[][] g = new int[16][16];
        drawIcon(id, g);
        Bitmap bmp = bakeWithOutline(g);
        CACHE.put(id, bmp);
        return bmp;
    }

    private static void px(int[][] g, int x, int y, int c) {
        if (x >= 1 && y >= 1 && x < 15 && y < 15) g[y][x] = c;
    }

    private static void rect(int[][] g, int x, int y, int w, int h, int c) {
        for (int j = y; j < y + h; j++) {
            for (int i = x; i < x + w; i++) px(g, i, j, c);
        }
    }

    private static void drawIcon(Id id, int[][] g) {
        switch (id) {
            case CAMP -> { // 코지 삼각 캠핑 텐트 + 따뜻한 불빛 입구
                for (int row = 0; row < 9; row++) {
                    int x0 = 7 - row / 2 - (row > 2 ? 1 : 0);
                    int x1 = 8 + row / 2 + (row > 2 ? 1 : 0);
                    for (int x = x0; x <= x1; x++) px(g, x, 4 + row, (row < 3) ? Y : (x < 8 ? O : L));
                }
                rect(g, 6, 9, 4, 4, D);
                rect(g, 7, 10, 2, 3, Y); // 따뜻한 등불 입구
                rect(g, 2, 13, 12, 1, G); // 풀밭
                px(g, 7, 3, R); px(g, 8, 3, R); // 깃발 꼭대기
            }
            case SWORD -> { // 황금 손잡이 픽셀 RPG 대검
                for (int i = 0; i < 8; i++) {
                    px(g, 12 - i, 3 + i, GRL);
                    px(g, 11 - i, 3 + i, W);
                    px(g, 12 - i, 4 + i, GR);
                }
                px(g, 13, 2, W);
                rect(g, 3, 9, 5, 2, Y); // 가드
                px(g, 4, 11, S); px(g, 3, 12, S); // 자루
                px(g, 2, 13, R); // 루비 폼멜
            }
            case ARCADE -> { // 레트로 픽셀 게임 패드
                rect(g, 2, 5, 12, 7, GRD);
                rect(g, 3, 6, 10, 5, GR);
                rect(g, 4, 7, 3, 1, K); rect(g, 5, 6, 1, 3, K); // 십자키
                px(g, 10, 8, R); px(g, 11, 7, Y); // A/B 버튼
                px(g, 7, 4, GRD); px(g, 8, 3, GRD); // 케이블
            }
            case WARDROBE -> { // 탐험가 배낭 & 별 장식
                rect(g, 4, 4, 8, 9, O);
                rect(g, 5, 5, 6, 3, L);
                rect(g, 6, 3, 4, 1, S); // 손잡이
                rect(g, 5, 9, 6, 3, S); // 앞주머니
                rect(g, 7, 8, 2, 2, Y); // 황금 버클
            }
            case BOOK -> { // 가죽 장정 RPG 도감 책
                rect(g, 3, 3, 10, 10, S);
                rect(g, 4, 4, 8, 8, O);
                rect(g, 3, 3, 2, 10, D); // 책등
                rect(g, 6, 5, 4, 3, Y); // 황금 문장
                rect(g, 4, 12, 8, 1, C); // 종이 페이지
            }
            case HARVEST -> { // 황금 코인이 넘치는 수확 바구니
                rect(g, 4, 5, 8, 3, Y);
                px(g, 5, 4, W); px(g, 8, 4, Y); px(g, 10, 4, L); // 반짝 코인 더미
                rect(g, 3, 7, 10, 6, S);
                rect(g, 4, 8, 8, 4, O);
                rect(g, 4, 10, 8, 1, D); // 바구니 결
            }
            case POTION -> { // 빨간 RPG 회복 포션 플라스크
                rect(g, 6, 2, 4, 2, S); // 코르크
                rect(g, 6, 4, 4, 2, BL); // 병목
                rect(g, 4, 6, 8, 7, R);
                rect(g, 5, 7, 6, 5, R);
                rect(g, 5, 7, 2, 2, P); px(g, 5, 7, W); // 유리 광택
                rect(g, 5, 11, 6, 2, RD); // 음영
            }
            case TREAT -> { // 노릇노릇 고기 간식
                rect(g, 3, 5, 7, 6, O);
                rect(g, 4, 6, 5, 4, S);
                rect(g, 4, 6, 2, 2, L); // 윤기
                rect(g, 10, 7, 3, 2, W); // 뼈다귀
                px(g, 13, 6, C); px(g, 13, 9, C);
            }
            case EGG -> { // 황금 점박이 신비의 알
                rect(g, 6, 3, 4, 2, W);
                rect(g, 5, 5, 6, 3, C);
                rect(g, 4, 8, 8, 4, C);
                rect(g, 5, 12, 6, 1, L);
                rect(g, 6, 6, 2, 2, Y); rect(g, 9, 9, 2, 2, GL); // 무늬
                px(g, 5, 5, W);
            }
            case COOK -> { // 보글보글 모닥불 냄비
                px(g, 6, 2, W); px(g, 9, 2, C); px(g, 7, 3, W); // 김
                rect(g, 4, 5, 8, 5, GRD);
                rect(g, 5, 6, 6, 3, GR);
                rect(g, 5, 5, 6, 1, O); // 수프
                rect(g, 5, 11, 6, 2, R); rect(g, 6, 10, 4, 2, Y); // 모닥불
            }
            case DIARY -> { // 양피지 두루마리 + 깃털펜
                rect(g, 3, 3, 9, 10, C);
                rect(g, 4, 4, 7, 8, W);
                rect(g, 5, 6, 5, 1, S); rect(g, 5, 8, 4, 1, S); rect(g, 5, 10, 3, 1, S);
                rect(g, 11, 4, 2, 6, B); px(g, 12, 3, BL); px(g, 10, 10, Y); // 깃털펜
            }
            case SQUAD -> { // 고양이 발바닥 방패
                rect(g, 3, 3, 10, 7, S);
                rect(g, 4, 4, 8, 6, L);
                rect(g, 5, 10, 6, 2, S); rect(g, 6, 12, 4, 1, S);
                rect(g, 6, 7, 4, 2, O); px(g, 6, 5, O); px(g, 8, 5, O); px(g, 10, 6, O); // 발바닥
            }
            case MAP -> { // 보물 지도 (빨간 X표시)
                rect(g, 2, 4, 12, 9, C);
                rect(g, 6, 4, 1, 9, L); rect(g, 10, 4, 1, 9, L); // 접힌 선
                rect(g, 4, 6, 2, 2, G); rect(g, 11, 6, 2, 2, B);
                px(g, 8, 7, R); px(g, 10, 7, R); px(g, 9, 8, R); px(g, 8, 9, R); px(g, 10, 9, R); // X
            }
            case FEVER -> { // 메가 피버 로켓
                rect(g, 6, 2, 4, 3, R);
                rect(g, 5, 5, 6, 5, W);
                rect(g, 7, 6, 2, 2, B); // 창문
                rect(g, 3, 8, 2, 3, R); rect(g, 11, 8, 2, 3, R); // 날개
                rect(g, 6, 10, 4, 2, O); rect(g, 7, 12, 2, 2, Y); // 불꽃
            }
            case RELIC -> { // 빛나는 에메랄드·황금 유물 아뮬렛
                rect(g, 6, 2, 4, 2, Y);
                rect(g, 4, 4, 8, 8, Y);
                rect(g, 5, 5, 6, 6, G);
                rect(g, 6, 6, 4, 4, GL);
                px(g, 6, 6, W); px(g, 7, 12, Y);
            }
            case TARGET -> { // 절약 베팅 과녁 + 화살
                rect(g, 3, 3, 10, 10, R);
                rect(g, 5, 5, 6, 6, W);
                rect(g, 7, 7, 2, 2, R);
                px(g, 10, 6, S); px(g, 11, 5, S); px(g, 12, 4, Y); // 화살
            }
            case CHEST -> { // 황금 보물 상자 (빛남!)
                rect(g, 2, 5, 12, 8, S);
                rect(g, 3, 6, 10, 3, O);
                rect(g, 2, 8, 12, 1, Y); // 황금 띠
                rect(g, 7, 7, 2, 3, Y); px(g, 7, 8, W); // 자물쇠
                px(g, 4, 3, Y); px(g, 11, 3, Y); // 반짝임
            }
            case CHEST_OPEN -> { // 열림 완료 민트 체크 상자
                rect(g, 3, 6, 10, 7, G);
                rect(g, 4, 7, 8, 5, GL);
                px(g, 5, 9, W); px(g, 6, 10, W); px(g, 7, 10, W); px(g, 8, 9, W); px(g, 9, 8, W); px(g, 10, 7, W);
            }
            case CHEST_LOCK -> { // 잠긴 석조 상자
                rect(g, 3, 5, 10, 8, GRD);
                rect(g, 4, 6, 8, 6, GR);
                rect(g, 7, 7, 2, 3, GRL);
            }
            case TROPHY -> { // 황금 트로피 컵
                rect(g, 4, 3, 8, 6, Y);
                rect(g, 5, 4, 6, 4, L); px(g, 5, 4, W);
                rect(g, 2, 4, 2, 3, Y); rect(g, 12, 4, 2, 3, Y); // 손잡이
                rect(g, 7, 9, 2, 2, Y);
                rect(g, 5, 11, 6, 2, S); // 받침대
            }
            case GACHA -> { // 레트로 빨간 황금 캡슐 뽑기 머신
                rect(g, 4, 2, 8, 6, BL); // 유리 돔
                rect(g, 5, 3, 6, 4, W);
                px(g, 6, 5, R); px(g, 8, 4, Y); px(g, 9, 6, V); px(g, 6, 6, G); // 알록달록 캡슐!
                rect(g, 3, 8, 10, 6, R);
                rect(g, 4, 9, 8, 4, R);
                rect(g, 6, 10, 4, 2, Y); // 레버
            }
            case FISHING -> { // 달빛 호수 낚싯대 & 찌
                for (int i = 0; i < 8; i++) px(g, 3 + i, 10 - i, S); // 낚싯대
                for (int y = 3; y <= 9; y++) px(g, 11, y, W); // 낚싯줄
                rect(g, 10, 9, 3, 2, R); rect(g, 10, 11, 3, 1, W); // 찌
                rect(g, 3, 12, 11, 2, B); rect(g, 5, 12, 4, 1, BL); // 물결
            }
            case ISLAND -> { // 야자수 비밀 보물섬
                rect(g, 7, 6, 2, 5, S); // 야자 줄기
                rect(g, 4, 4, 4, 2, G); rect(g, 8, 4, 4, 2, GL); px(g, 7, 3, GL); // 야자 잎
                rect(g, 4, 10, 8, 2, Y); // 모래섬
                rect(g, 2, 12, 12, 2, B); rect(g, 4, 12, 4, 1, BL); // 바다
            }
            case STOCK -> { // 상승 주식 캔들 차트
                rect(g, 2, 3, 12, 10, D);
                rect(g, 3, 4, 10, 8, K);
                rect(g, 4, 9, 2, 2, B);
                rect(g, 7, 7, 2, 4, R);
                rect(g, 10, 5, 2, 6, R);
                px(g, 11, 4, Y); // 최고점 스파크
            }
            case OWNED -> { // 보유함 별 주머니
                rect(g, 4, 4, 8, 9, L);
                rect(g, 5, 5, 6, 7, Y);
                px(g, 8, 6, W); rect(g, 7, 7, 3, 2, O); px(g, 8, 9, W);
            }
            case HAT -> { // 모험가 챙모자
                rect(g, 5, 4, 6, 5, S);
                rect(g, 5, 7, 6, 2, R); // 빨간 띠
                rect(g, 2, 9, 12, 2, O); // 챙
            }
            case SCARF -> { // 붉은 목도리
                rect(g, 3, 4, 10, 4, R);
                rect(g, 4, 5, 8, 2, P);
                rect(g, 8, 8, 3, 5, R);
                rect(g, 8, 12, 3, 1, Y); // 술 장식
            }
            case PACK -> { // 갈색 탐험 배낭
                rect(g, 4, 4, 8, 9, S);
                rect(g, 5, 5, 6, 4, O);
                rect(g, 6, 3, 4, 1, D);
                rect(g, 7, 8, 2, 2, Y);
            }
            case SKIN -> { // 귀여운 치즈냥이 얼굴
                rect(g, 3, 3, 3, 3, O); rect(g, 10, 3, 3, 3, O); // 귀
                rect(g, 3, 5, 10, 7, O);
                rect(g, 4, 6, 8, 5, L);
                px(g, 5, 8, K); px(g, 10, 8, K); // 눈
                px(g, 4, 9, P); px(g, 11, 9, P); // 볼터치
                px(g, 7, 9, K); px(g, 8, 9, K); // 입
            }
            case CAMP_PROP -> { // 타닥타닥 캠프파이어
                rect(g, 6, 3, 4, 3, Y);
                rect(g, 5, 5, 6, 4, O);
                rect(g, 6, 6, 4, 3, R);
                px(g, 7, 6, W);
                rect(g, 3, 10, 10, 3, S); rect(g, 4, 11, 8, 1, D);
            }
            case SHIELD -> { // 철제·황금 RPG 방패
                rect(g, 3, 2, 10, 7, B);
                rect(g, 4, 3, 8, 5, BL);
                rect(g, 4, 9, 8, 2, B);
                rect(g, 5, 11, 6, 2, BD);
                rect(g, 7, 13, 2, 1, BD);
                rect(g, 7, 3, 2, 9, Y); // 황금 십자 문장
                rect(g, 4, 6, 8, 2, Y);
            }
            case ANVIL -> { // 냥이 대장간 모루 + 불꽃 스파크
                rect(g, 2, 6, 12, 3, GR);
                rect(g, 3, 6, 10, 1, GRL);
                rect(g, 5, 9, 6, 2, GRD);
                rect(g, 3, 11, 10, 2, GRD);
                px(g, 7, 3, Y); px(g, 9, 4, O); px(g, 5, 4, W); // 제련 불꽃
            }
            case TOWER -> { // 무한의 심연 탑 (보라 성탑)
                rect(g, 5, 2, 6, 2, V);
                px(g, 5, 1, VL); px(g, 8, 1, VL); px(g, 10, 1, VL);
                rect(g, 4, 4, 8, 9, GRD);
                rect(g, 5, 5, 6, 7, V);
                rect(g, 7, 6, 2, 2, Y); // 빛나는 창문
                rect(g, 7, 10, 2, 3, K); // 탑 문
            }
            case AWAKEN -> { // ★6 신화 각성 황금 왕관 + 날개
                rect(g, 4, 7, 8, 4, Y);
                px(g, 4, 5, Y); px(g, 8, 4, W); px(g, 11, 5, Y);
                px(g, 7, 8, R);
                rect(g, 1, 7, 2, 4, W); rect(g, 13, 7, 2, 4, W); // 천사 날개
            }
            case RUSH -> { // 60초 보스 러시 불타는 스톱워치
                rect(g, 6, 2, 4, 2, Y);
                rect(g, 4, 4, 8, 9, R);
                rect(g, 5, 5, 6, 7, W);
                rect(g, 7, 6, 1, 3, K); rect(g, 7, 8, 3, 1, R); // 시계 바늘
                px(g, 3, 4, Y); px(g, 12, 4, Y); // 스피드 스파크
            }
        }
    }

    private static Bitmap bakeWithOutline(int[][] g) {
        Bitmap bmp = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int c = g[y][x];
                if (c != 0) {
                    bmp.setPixel(x, y, c);
                } else {
                    boolean adj = (x > 0 && g[y][x - 1] != 0)
                            || (x + 1 < 16 && g[y][x + 1] != 0)
                            || (y > 0 && g[y - 1][x] != 0)
                            || (y + 1 < 16 && g[y + 1][x] != 0);
                    if (adj) bmp.setPixel(x, y, K);
                }
            }
        }
        return bmp;
    }
}
