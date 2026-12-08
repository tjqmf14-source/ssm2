package com.ssm.app;

import android.graphics.Bitmap;
import android.util.LruCache;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 월드 10단계 × 각 10종 = 총 100종의 서로 다른 실제 동물 친구 카탈로그 및
 * 30가지 고유 해부학적 체형 + 종별 파츠 + 1px 균일 외곽선 8비트 픽셀 생성기.
 * (단순 색깔놀이 없이 귀·꼬리·뿔·부리·날개·등껍질·갈기·목 길이·무늬를 종별로 개별 표현)
 */
final class AnimalCatalog {
    private static final int OUTLINE = 0xff2b1d16;
    private static final int EYE = 0xff1e1410;
    private static final int BLUSH = 0xfff596ae;
    private static final int GOLD = 0xfff8d55c;
    private static final int WHITE = 0xfffffdf7;
    private static final int RED = 0xffe45662;

    enum Shape {
        RABBIT, TINY_BIRD, WATERFOWL, LONG_DOG, FLUFFY_SHEEP,
        HORNED_GOAT, PIG_BODY, RODENT_ROUND, CALF_BOVINE, BUSHY_SQUIRREL,
        FOX_CANID, SPINY_HEDGEHOG, DEER_ANTLER, LONG_WEASEL, SWOOP_BIRD,
        TALL_WADER, PEACOCK_PHEASANT, HORSE_EQUINE, FROG_AMPHIB, SHELL_CREATURE,
        LIZARD_TAIL, RAPTOR_WING, UPRIGHT_HOP, BEAR_HEAVY, MONKEY_CLIMB,
        SEAL_AQUATIC, GIRAFFE_TALL, ELEPHANT_BIG, BIG_CAT, BEETLE_GLOW
    }

    // 종별 고유 해부학적 파츠 비트 플래그
    static final int F_NONE = 0;
    static final int F_HORN_BRANCH = 1;       // 갈라진 사슴뿔
    static final int F_HORN_PALM = 1 << 1;    // 말코손바닥사슴 넓은 뿔
    static final int F_HORN_SPIRAL = 1 << 2;  // 큰뿔양 나선뿔
    static final int F_HORN_SINGLE = 1 << 3;  // 유니콘·일각고래 외뿔
    static final int F_ANTENNA = 1 << 4;      // 달팽이 더듬이 / 아홀로틀 아가미
    static final int F_MASK = 1 << 5;         // 너구리·판다·오소리·나무늘보 얼굴 마스크
    static final int F_CREST = 1 << 6;        // 딱따구리·공작·메추라기·불사조 머리 깃/벼슬
    static final int F_STRIPES = 1 << 7;      // 호랑이·얼룩말·줄다람쥐 줄무늬
    static final int F_SPOTS = 1 << 8;        // 꽃사슴·기린·설표범·젖소·도롱뇽 점박이
    static final int F_MANE = 1 << 9;         // 사자·말·와피티·멧돼지 갈기
    static final int F_TUSKS = 1 << 10;       // 멧돼지 엄니 / 바다코끼리 긴 상아
    static final int F_RING_TAIL = 1 << 11;   // 너구리·레서판다 줄무늬 꼬리
    static final int F_FAN_TAIL = 1 << 12;    // 공작 부채꼬리 / 비버·오리너구리 납작꼬리
    static final int F_LONG_BEAK = 1 << 13;   // 벌새·물총새·큰부리새·펠리컨·왜가리 특화 부리
    static final int F_GLOW = 1 << 14;        // 반딧불·별빛용 발광 포인트
    static final int F_EAR_TUFT = 1 << 15;    // 스라소니 귀 붓털 / 수리부엉이 귀깃
    static final int F_CRESCENT = 1 << 16;    // 반달가슴곰 V무늬
    static final int F_RED_NOSE = 1 << 17;    // 순록 빨간코 / 원숭이 붉은 얼굴
    static final int F_FLOP_EARS = 1 << 18;   // 웰시코기·코알라·코끼리 큰 귀 강조

    enum MoveStyle { STROLL, HOP, FLY, WANDER }

    /** 100종 동물마다 실제 생태에 맞춘 12가지 고유 움직임 모션 프로필. */
    enum MotionKind {
        SPRING_HOP("깡충 점프", 7.5f, 1.08f),
        FROG_BOING("개구리 대도약", 6.0f, 0.95f),
        WADDLE_SWAY("뒤뚱뒤뚱", 5.8f, 0.85f),
        GALLOP_BOUND("경쾌한 질주", 8.2f, 1.35f),
        SCURRY_DART("총총 다다닥", 11.5f, 1.42f),
        HEAVY_STOMP("묵직 쿵쿵", 3.6f, 0.68f),
        CREEP_SLITHER("엉금엉금", 3.2f, 0.52f),
        DIGNIFIED_STRIDE("우아한 걸음", 4.6f, 0.92f),
        TROTTING_BOUNCE("통통 발랄", 6.8f, 1.06f),
        FLUTTER_DART("파닥파닥 비행", 14.0f, 1.18f),
        GLIDE_SOAR("웅장한 활강", 5.5f, 1.05f),
        MYSTIC_FLOAT("신비 부유", 6.2f, 1.00f);

        final String label;
        final float animRate;
        final float speedMult;

        MotionKind(String label, float animRate, float speedMult) {
            this.label = label;
            this.animRate = animRate;
            this.speedMult = speedMult;
        }
    }

    /** 실제 동물 크기를 지출냥이(catScale=3.0dp) 기준으로 5단계 현실 비율로 반영. */
    enum SizeTier {
        TINY(1.00f, 2.00f, "초소형"),
        SMALL(1.00f, 2.40f, "소형"),
        MEDIUM(1.16f, 2.85f, "중형"),
        LARGE(1.38f, 2.95f, "대형"),
        GIANT(1.64f, 3.00f, "초대형");

        final float bodyRatio;
        final float renderDp;
        final String label;

        SizeTier(float bodyRatio, float renderDp, String label) {
            this.bodyRatio = bodyRatio;
            this.renderDp = renderDp;
            this.label = label;
        }
    }

    record Species(
            String id,
            String name,
            int worldIndex,     // 0..9 (SsmGameEngine.WORLDS 인덱스)
            Shape shape,
            int features,
            int primary,        // 주 털/몸 색
            int secondary,      // 배/얼굴/하이라이트 색
            int accent,         // 귀/부리/무늬/꼬리 포인트 색
            MoveStyle moveStyle
    ) {
        String dexId() { return "ani_" + id; }
        boolean isFlyer() { return moveStyle == MoveStyle.FLY; }
        boolean isHopper() { return moveStyle == MoveStyle.HOP; }
        SizeTier sizeTier() { return resolveSizeTier(this); }
        MotionKind motionKind() { return resolveMotionKind(this); }
    }

    static MotionKind resolveMotionKind(Species s) {
        if (s == null) return MotionKind.TROTTING_BOUNCE;
        return switch (s.id()) {
            // 1. 깡충 탄력 점프
            case "BUNNY", "SNOW_HARE", "WALLABY", "QUOKKA", "FAWN" -> MotionKind.SPRING_HOP;
            // 2. 개구리 꾹→퍽 대도약
            case "FROG", "TOAD" -> MotionKind.FROG_BOING;
            // 3. 뒤뚱뒤뚱 펭귄·오리·돼지·물범 걸음
            case "PENGUIN", "DUCK", "PLATYPUS", "PIGLET", "BEAVER", "WALRUS", "SEAL" -> MotionKind.WADDLE_SWAY;
            // 4. 경쾌한 질주·구보 (말·사슴·늑대·맹수)
            case "PONY", "ZEBRA", "UNICORN", "DEER", "REINDEER", "ELK", "MOOSE",
                 "WOLF", "LION_CUB", "TIGER_CUB", "SNOW_LEOPARD", "LYNX" -> MotionKind.GALLOP_BOUND;
            // 5. 총총 다다닥 질주 & 경계 멈춤
            case "SQUIRREL", "CHIPMUNK", "HAMSTER", "GUINEA_PIG", "WEASEL", "FERRET",
                 "MARTEN", "MEERKAT", "MOLE", "CHICK", "QUAIL", "PTARMIGAN", "MARMOT" -> MotionKind.SCURRY_DART;
            // 6. 묵직 쿵쿵 거인 걸음
            case "BEAR", "POLAR_BEAR", "PANDA", "ELEPHANT", "GIRAFFE", "BOAR",
                 "CAPYBARA", "CALF" -> MotionKind.HEAVY_STOMP;
            // 7. 엉금엉금 파동 기어감
            case "TURTLE", "SNAIL", "SALAMANDER", "CHAMELEON", "GECKO", "AXOLOTL",
                 "SLOTH", "ARMADILLO", "HEDGEHOG", "FIREFLY_BUG" -> MotionKind.CREEP_SLITHER;
            // 8. 우아한 장다리·공작·알파카 걸음
            case "FLAMINGO", "CRANE", "SWAN", "HERON", "PELICAN", "PEACOCK",
                 "PHEASANT", "ALPACA", "LLAMA" -> MotionKind.DIGNIFIED_STRIDE;
            // 9. 파닥파닥 작은 새 급선회 비행
            case "SPARROW", "BIRD", "SWALLOW", "PARROT", "HUMMINGBIRD",
                 "WOODPECKER", "KINGFISHER", "PUFFIN" -> MotionKind.FLUTTER_DART;
            // 10. 웅장한 활강 비행 (맹금류·부엉이·박쥐·그리핀)
            case "EAGLE", "FALCON", "OWL", "SNOW_OWL", "BAT", "TOUCAN", "GRIFFIN" -> MotionKind.GLIDE_SOAR;
            // 11. 신비로운 부유 유영 + 별빛 잔상
            case "PHOENIX", "STAR_DRAGON", "NARWHAL" -> MotionKind.MYSTIC_FLOAT;
            // 12. 발랄한 통통 트롯 (시바견·코기·여우·너구리·양·염소·원숭이 등)
            default -> MotionKind.TROTTING_BOUNCE;
        };
    }

    /**
     * GC 할당 없이 종별 모션 변형(out[0]=scaleX, out[1]=scaleY, out[2]=rollDeg, out[3]=bobPx)을 계산.
     */
    static void computeMotionTransform(Species s, float phase, float airOffsetY, float vy,
                                       boolean moving, float px, float[] out) {
        MotionKind kind = resolveMotionKind(s);
        float sx = 1f, sy = 1f, roll = 0f, bob = 0f;
        boolean airborne = airOffsetY > px * 0.8f;

        switch (kind) {
            case SPRING_HOP -> {
                if (airborne) {
                    float stretch = Math.max(-0.10f, Math.min(0.16f, vy / Math.max(1f, px * 260f)));
                    sx = 1f - stretch * 0.55f;
                    sy = 1f + stretch;
                    roll = Math.max(-12f, Math.min(10f, -vy / Math.max(1f, px * 20f)));
                } else if (moving) {
                    float b = Math.abs((float) Math.sin(phase * 6.5f));
                    sx = 1f + (1f - b) * 0.07f;
                    sy = 1f - (1f - b) * 0.07f;
                    bob = b * px * 2.4f;
                }
            }
            case FROG_BOING -> {
                if (airborne) {
                    sx = 0.86f;
                    sy = 1.20f;
                    roll = Math.max(-16f, Math.min(14f, -vy / Math.max(1f, px * 16f)));
                } else {
                    // 도약 전 납작하게 웅크려 힘 모으는 개구리 특유 탄력
                    float crouch = 0.5f + 0.5f * (float) Math.sin(phase * 4.2f);
                    sx = 1f + crouch * 0.14f;
                    sy = 1f - crouch * 0.16f;
                }
            }
            case WADDLE_SWAY -> {
                float w = (float) Math.sin(phase * (moving ? 6.6f : 3.2f));
                roll = w * (moving ? 11.5f : 5.5f);
                bob = Math.abs(w) * px * (moving ? 1.3f : 0.4f);
                sx = 1f + Math.abs(w) * 0.04f;
                sy = 1f - Math.abs(w) * 0.03f;
            }
            case GALLOP_BOUND -> {
                float g = (float) Math.sin(phase * (moving ? 7.8f : 3.0f));
                float gc = (float) Math.cos(phase * (moving ? 7.8f : 3.0f));
                if (moving) {
                    roll = gc * 8.5f;
                    bob = Math.max(0f, g) * px * 3.0f;
                    sx = 1f + g * 0.08f;
                    sy = 1f - g * 0.05f;
                } else {
                    sy = 1f + g * 0.03f;
                }
            }
            case SCURRY_DART -> {
                float cycle = phase % 2.4f;
                boolean darting = moving && cycle < 1.65f;
                if (darting) {
                    float f = (float) Math.sin(phase * 15.5f);
                    bob = Math.abs(f) * px * 1.6f;
                    roll = f * 4.8f;
                    sx = 1.06f;
                    sy = 0.94f;
                } else {
                    // 쫑긋 서서 두리번거리는 경계 포즈!
                    sx = 0.93f;
                    sy = 1.09f;
                    roll = (float) Math.sin(phase * 3.5f) * 3.0f;
                }
            }
            case HEAVY_STOMP -> {
                float sWave = (float) Math.sin(phase * (moving ? 3.3f : 1.8f));
                float impact = 1f - Math.abs(sWave);
                roll = sWave * (moving ? 5.2f : 2.2f);
                bob = Math.abs(sWave) * px * (moving ? 1.1f : 0.25f);
                sx = 1f + impact * (moving ? 0.08f : 0.03f);
                sy = 1f - impact * (moving ? 0.08f : 0.03f);
            }
            case CREEP_SLITHER -> {
                // 달팽이·거북·도마뱀 특유의 아코디언 신축 기어가기
                float inch = (float) Math.sin(phase * (moving ? 4.0f : 2.2f));
                sx = 1f + inch * (moving ? 0.12f : 0.05f);
                sy = 1f - inch * (moving ? 0.08f : 0.03f);
            }
            case DIGNIFIED_STRIDE -> {
                float d = (float) Math.sin(phase * (moving ? 4.2f : 2.2f));
                roll = d * (moving ? 4.2f : 2.0f);
                sy = 1f + Math.abs(d) * 0.06f;
                bob = Math.abs(d) * px * (moving ? 1.5f : 0.4f);
            }
            case FLUTTER_DART -> {
                boolean isHum = s != null && "HUMMINGBIRD".equals(s.id());
                float freq = isHum ? 18f : 10f;
                bob = (float) Math.sin(phase * freq) * px * (isHum ? 1.5f : 2.6f);
                roll = (float) Math.cos(phase * 5.2f) * (isHum ? 5f : 11f);
                sy = 1f + (float) Math.sin(phase * freq) * 0.06f;
            }
            case GLIDE_SOAR -> {
                float gl = (float) Math.sin(phase * 2.6f);
                bob = gl * px * 4.5f;
                roll = (float) Math.cos(phase * 2.6f) * 13.5f;
                sx = 1.05f;
            }
            case MYSTIC_FLOAT -> {
                float mf = (float) Math.sin(phase * 3.4f);
                bob = mf * px * 5.2f;
                roll = (float) Math.sin(phase * 2.1f) * 7.5f;
                float pulse = 1f + (float) Math.sin(phase * 4.5f) * 0.045f;
                sx = pulse;
                sy = pulse;
            }
            case TROTTING_BOUNCE -> {
                float t = (float) Math.sin(phase * (moving ? 6.8f : 3.2f));
                bob = Math.abs(t) * px * (moving ? 2.1f : 0.6f);
                roll = t * (moving ? 5.6f : 2.4f);
                sx = 1f - Math.abs(t) * 0.03f;
                sy = 1f + Math.abs(t) * 0.04f;
            }
        }
        out[0] = sx;
        out[1] = sy;
        out[2] = roll;
        out[3] = bob;
    }

    static SizeTier resolveSizeTier(Species s) {
        if (s == null) return SizeTier.SMALL;
        // 종별 실제 크기에 맞춘 정밀 분류 (고양이 = MEDIUM 기준)
        return switch (s.id()) {
            // 초소형 (고양이보다 훨씬 작음)
            case "CHICK", "SPARROW", "HAMSTER", "SQUIRREL", "BIRD", "SWALLOW", "PARROT",
                 "GUINEA_PIG", "HUMMINGBIRD", "FROG", "SNAIL", "SALAMANDER", "MOLE", "GECKO",
                 "TOAD", "CHIPMUNK", "QUAIL", "KINGFISHER", "BAT", "FIREFLY_BUG", "AXOLOTL",
                 "PTARMIGAN" -> SizeTier.TINY;
            // 소형 (고양이보다 살짝 작음)
            case "BUNNY", "DUCK", "HEDGEHOG", "WOODPECKER", "WEASEL", "TURTLE", "CHAMELEON",
                 "FERRET", "ARMADILLO", "MARMOT", "MEERKAT", "MARTEN", "BEAVER", "PLATYPUS",
                 "SNOW_HARE", "TOUCAN", "QUOKKA", "PUFFIN" -> SizeTier.SMALL;
            // 중형 (고양이급 체격: 시바견·웰시코기·공작새·여우·너구리·펭귄·양 등)
            case "CORGI", "SHEEP", "GOAT", "PIGLET", "FOX", "RACCOON", "BADGER", "SHIBA",
                 "PEACOCK", "FALCON", "WALLABY", "PHEASANT", "RED_PANDA", "TANUKI", "MACAQUE",
                 "OTTER", "OWL", "PENGUIN", "ARCTIC_FOX", "SNOW_OWL", "HUSKY", "KOALA",
                 "SLOTH", "LION_CUB", "TIGER_CUB", "LYNX" -> SizeTier.MEDIUM;
            // 대형 (고양이보다 확연히 큼: 꼬마 조랑말·사슴·알파카·늑대·홍학·순록·불사조 등)
            case "CALF", "DEER", "BOAR", "FLAMINGO", "FAWN", "ALPACA", "PONY", "EAGLE",
                 "MTN_GOAT", "LLAMA", "BIGHORN", "CRANE", "CAPYBARA", "SWAN", "PELICAN",
                 "HERON", "SEAL", "REINDEER", "WOLF", "SNOW_LEOPARD", "NARWHAL",
                 "GRIFFIN", "PHOENIX" -> SizeTier.LARGE;
            // 초대형 (압도적 대형 동물: 곰·판다·기린·코끼리·말코손바닥사슴·유니콘·별빛용 등)
            case "BEAR", "ELK", "POLAR_BEAR", "WALRUS", "PANDA", "GIRAFFE", "ELEPHANT",
                 "ZEBRA", "MOOSE", "UNICORN", "STAR_DRAGON" -> SizeTier.GIANT;
            default -> switch (s.shape()) {
                case TINY_BIRD, FROG_AMPHIB, BEETLE_GLOW -> SizeTier.TINY;
                case RABBIT, RODENT_ROUND, SHELL_CREATURE, LIZARD_TAIL, SPINY_HEDGEHOG,
                     BUSHY_SQUIRREL, LONG_WEASEL, SWOOP_BIRD, WATERFOWL -> SizeTier.SMALL;
                case BEAR_HEAVY, GIRAFFE_TALL, ELEPHANT_BIG -> SizeTier.GIANT;
                case HORSE_EQUINE, DEER_ANTLER, CALF_BOVINE, TALL_WADER, SEAL_AQUATIC -> SizeTier.LARGE;
                default -> SizeTier.MEDIUM;
            };
        };
    }

    /** 지출냥이(dp*3.0f)와 균형 맞는 동물별 픽셀 렌더 스케일 반환. */
    static int renderScale(Species s, float density) {
        SizeTier tier = resolveSizeTier(s);
        return Math.max(2, Math.round(density * tier.renderDp));
    }

    private static final LruCache<String, Bitmap> CACHE = new LruCache<>(240);

    static final List<Species> ALL = List.of(
            // ===== 월드 1: 지출냥이 마을 (0) =====
            sp("BUNNY", "하얀 토끼", 0, Shape.RABBIT, F_NONE, 0xfffffdf7, 0xfff0e6d2, 0xfff79ab0, MoveStyle.HOP),
            sp("CHICK", "아기 병아리", 0, Shape.TINY_BIRD, F_NONE, 0xfff8d55c, 0xfffff1a8, 0xffe8883a, MoveStyle.HOP),
            sp("DUCK", "들판 오리", 0, Shape.WATERFOWL, F_NONE, 0xfffffdf7, 0xffe6e2d5, 0xfff29a38, MoveStyle.STROLL),
            sp("CORGI", "웰시코기", 0, Shape.LONG_DOG, F_FLOP_EARS, 0xffe89643, 0xfffffdf7, 0xffb86228, MoveStyle.STROLL),
            sp("SHEEP", "몽글 양", 0, Shape.FLUFFY_SHEEP, F_NONE, 0xfffffcf5, 0xff5a463b, 0xffd9cfc0, MoveStyle.STROLL),
            sp("GOAT", "아기 염소", 0, Shape.HORNED_GOAT, F_NONE, 0xfff2ece1, 0xffd9cbb8, 0xff8c7561, MoveStyle.HOP),
            sp("PIGLET", "꽃돼지", 0, Shape.PIG_BODY, F_NONE, 0xfff7b5c4, 0xffffdce4, 0xffe07b94, MoveStyle.STROLL),
            sp("SPARROW", "참새", 0, Shape.TINY_BIRD, F_MASK, 0xffa6764c, 0xfff2e6d5, 0xff5c3e29, MoveStyle.FLY),
            sp("HAMSTER", "볼빵빵 햄스터", 0, Shape.RODENT_ROUND, F_NONE, 0xffe8b068, 0xfffff7e6, 0xffb87838, MoveStyle.WANDER),
            sp("CALF", "얼룩 송아지", 0, Shape.CALF_BOVINE, F_SPOTS, 0xfffffdf7, 0xfff7b8c4, 0xff3b322e, MoveStyle.STROLL),

            // ===== 월드 2: 초록숲 (1) =====
            sp("SQUIRREL", "다람쥐", 1, Shape.BUSHY_SQUIRREL, F_NONE, 0xffb8622a, 0xfff5d7ad, 0xff7a3b18, MoveStyle.HOP),
            sp("BIRD", "파랑새", 1, Shape.SWOOP_BIRD, F_NONE, 0xff5eb3db, 0xffc7ebfa, 0xfff4c24e, MoveStyle.FLY),
            sp("FOX", "아기 여우", 1, Shape.FOX_CANID, F_NONE, 0xffe57835, 0xfffffdf7, 0xff8a3b19, MoveStyle.STROLL),
            sp("HEDGEHOG", "고슴도치", 1, Shape.SPINY_HEDGEHOG, F_NONE, 0xff75533c, 0xfff0dec7, 0xff4a3324, MoveStyle.WANDER),
            sp("DEER", "꽃사슴", 1, Shape.DEER_ANTLER, F_HORN_BRANCH | F_SPOTS, 0xffc98549, 0xfff5e3c6, 0xff754a29, MoveStyle.STROLL),
            sp("WOODPECKER", "딱따구리", 1, Shape.SWOOP_BIRD, F_CREST | F_LONG_BEAK, 0xff383a42, 0xfffffdf7, 0xffe34646, MoveStyle.FLY),
            sp("RACCOON", "너구리", 1, Shape.FOX_CANID, F_MASK | F_RING_TAIL, 0xff8c8882, 0xffe6e1d8, 0xff383533, MoveStyle.WANDER),
            sp("BOAR", "아기 멧돼지", 1, Shape.PIG_BODY, F_TUSKS | F_MANE, 0xff6b503e, 0xff9c7c63, 0xff3d2c22, MoveStyle.STROLL),
            sp("BADGER", "오소리", 1, Shape.LONG_WEASEL, F_MASK | F_STRIPES, 0xff54565c, 0xfff5f3ee, 0xff2b2c30, MoveStyle.WANDER),
            sp("WEASEL", "족제비", 1, Shape.LONG_WEASEL, F_NONE, 0xffd18c45, 0xfffaf0d7, 0xff7d4b22, MoveStyle.HOP),

            // ===== 월드 3: 벚꽃 언덕 (2) =====
            sp("SHIBA", "시바견", 2, Shape.LONG_DOG, F_NONE, 0xffde8f43, 0xfffff7e6, 0xffa85e25, MoveStyle.STROLL),
            sp("SWALLOW", "제비", 2, Shape.SWOOP_BIRD, F_FAN_TAIL, 0xff2f3b59, 0xfffffdf7, 0xffd65645, MoveStyle.FLY),
            sp("FLAMINGO", "홍학", 2, Shape.TALL_WADER, F_LONG_BEAK, 0xfff58ca8, 0xffffcad8, 0xff382c2e, MoveStyle.STROLL),
            sp("FAWN", "아기 노루", 2, Shape.DEER_ANTLER, F_SPOTS, 0xffd99b62, 0xfffff5e3, 0xff8c5a32, MoveStyle.HOP),
            sp("PARROT", "사랑앵무", 2, Shape.SWOOP_BIRD, F_CREST, 0xff62c472, 0xfff8e15c, 0xff499be3, MoveStyle.FLY),
            sp("ALPACA", "알파카", 2, Shape.FLUFFY_SHEEP, F_MANE, 0xfff7efe1, 0xffd9c3a5, 0xff9e7e5c, MoveStyle.STROLL),
            sp("PEACOCK", "공작새", 2, Shape.PEACOCK_PHEASANT, F_CREST | F_FAN_TAIL, 0xff2e8a8a, 0xff48b878, 0xfff7c948, MoveStyle.STROLL),
            sp("GUINEA_PIG", "기니피그", 2, Shape.RODENT_ROUND, F_SPOTS, 0xfffff7eb, 0xffe38b46, 0xff593d2b, MoveStyle.WANDER),
            sp("HUMMINGBIRD", "벌새", 2, Shape.TINY_BIRD, F_LONG_BEAK, 0xff3ab58b, 0xff7ce3b4, 0xffe85684, MoveStyle.FLY),
            sp("PONY", "꼬마 조랑말", 2, Shape.HORSE_EQUINE, F_MANE, 0xffc77b4a, 0xfff5dec2, 0xff633720, MoveStyle.STROLL),

            // ===== 월드 4: 버섯 계곡 (3) =====
            sp("FROG", "청개구리", 3, Shape.FROG_AMPHIB, F_NONE, 0xff62b858, 0xffb8e68c, 0xff347536, MoveStyle.HOP),
            sp("TURTLE", "숲거북", 3, Shape.SHELL_CREATURE, F_SPOTS, 0xff5a8c52, 0xff85b869, 0xff4c3d2e, MoveStyle.WANDER),
            sp("SNAIL", "달팽이", 3, Shape.SHELL_CREATURE, F_ANTENNA, 0xffc98955, 0xffe6cfa8, 0xff85512b, MoveStyle.WANDER),
            sp("SALAMANDER", "도롱뇽", 3, Shape.LIZARD_TAIL, F_SPOTS, 0xff3a3c42, 0xff5a5c63, 0xfff7c948, MoveStyle.WANDER),
            sp("MOLE", "두더지", 3, Shape.RODENT_ROUND, F_RED_NOSE, 0xff544844, 0xff85746e, 0xfff596ae, MoveStyle.WANDER),
            sp("CHAMELEON", "카멜레온", 3, Shape.LIZARD_TAIL, F_CREST | F_STRIPES, 0xff55b86b, 0xff9be07b, 0xff348258, MoveStyle.WANDER),
            sp("GECKO", "도마뱀붙이", 3, Shape.LIZARD_TAIL, F_NONE, 0xffe8b054, 0xfffce3a6, 0xffb36b2c, MoveStyle.STROLL),
            sp("TOAD", "두꺼비", 3, Shape.FROG_AMPHIB, F_SPOTS, 0xff8c7254, 0xffc4ad8d, 0xff574430, MoveStyle.HOP),
            sp("FERRET", "페럿", 3, Shape.LONG_WEASEL, F_MASK, 0xffede3d1, 0xff594336, 0xff382921, MoveStyle.HOP),
            sp("ARMADILLO", "아르마딜로", 3, Shape.SPINY_HEDGEHOG, F_STRIPES, 0xffa68a73, 0xffd9c3ad, 0xff6e5847, MoveStyle.WANDER),

            // ===== 월드 5: 푸른 능선 (4) =====
            sp("EAGLE", "검독수리", 4, Shape.RAPTOR_WING, F_LONG_BEAK, 0xff593f2e, 0xfffffdf7, 0xfff2ba42, MoveStyle.FLY),
            sp("MTN_GOAT", "산양", 4, Shape.HORNED_GOAT, F_MANE, 0xffe8eef2, 0xffc2cdd4, 0xff4f575e, MoveStyle.HOP),
            sp("MARMOT", "마멋", 4, Shape.RODENT_ROUND, F_NONE, 0xffa67c52, 0xffe3c8a1, 0xff593e28, MoveStyle.WANDER),
            sp("LLAMA", "라마", 4, Shape.HORSE_EQUINE, F_FLOP_EARS, 0xffe8d5b7, 0xfffff7eb, 0xff8f6845, MoveStyle.STROLL),
            sp("FALCON", "송골매", 4, Shape.RAPTOR_WING, F_MASK, 0xff5a6e82, 0xffe8edf2, 0xfff2c24e, MoveStyle.FLY),
            sp("MEERKAT", "미어캣", 4, Shape.UPRIGHT_HOP, F_MASK | F_STRIPES, 0xffd9b07c, 0xfff5e3c2, 0xff5c412b, MoveStyle.WANDER),
            sp("WALLABY", "왈라비", 4, Shape.UPRIGHT_HOP, F_NONE, 0xffb88358, 0xffe8cfb0, 0xff6e482c, MoveStyle.HOP),
            sp("PHEASANT", "꿩", 4, Shape.PEACOCK_PHEASANT, F_RED_NOSE, 0xffa85232, 0xff3d7a58, 0xfff2ba49, MoveStyle.STROLL),
            sp("BIGHORN", "큰뿔양", 4, Shape.HORNED_GOAT, F_HORN_SPIRAL, 0xff9e8368, 0xffe8dcc8, 0xffc7a675, MoveStyle.STROLL),
            sp("CRANE", "두루미", 4, Shape.TALL_WADER, F_CREST | F_LONG_BEAK, 0xfffffdf7, 0xff32363d, 0xffe34646, MoveStyle.STROLL),

            // ===== 월드 6: 단풍산 (5) =====
            sp("RED_PANDA", "레서판다", 5, Shape.BUSHY_SQUIRREL, F_MASK | F_RING_TAIL, 0xffd45e2e, 0xfffff2e0, 0xff4a271c, MoveStyle.STROLL),
            sp("CHIPMUNK", "줄다람쥐", 5, Shape.BUSHY_SQUIRREL, F_STRIPES, 0xffc97d42, 0xfff7e3c2, 0xff4f2c18, MoveStyle.HOP),
            sp("BEAR", "반달가슴곰", 5, Shape.BEAR_HEAVY, F_CRESCENT, 0xff3a3538, 0xff61585c, 0xfffff7e6, MoveStyle.STROLL),
            sp("TANUKI", "너구리개", 5, Shape.FOX_CANID, F_MASK, 0xff997656, 0xffd9c0a3, 0xff3b2d24, MoveStyle.WANDER),
            sp("MACAQUE", "산원숭이", 5, Shape.MONKEY_CLIMB, F_RED_NOSE, 0xff9c7c63, 0xffe8c2a6, 0xffe06e6e, MoveStyle.HOP),
            sp("MARTEN", "담비", 5, Shape.LONG_WEASEL, F_NONE, 0xff754a2b, 0xfff5cf56, 0xff3d2415, MoveStyle.HOP),
            sp("QUAIL", "메추라기", 5, Shape.TINY_BIRD, F_CREST | F_SPOTS, 0xff8f6e52, 0xffd9bfa3, 0xff4a3626, MoveStyle.WANDER),
            sp("ELK", "와피티 사슴", 5, Shape.DEER_ANTLER, F_HORN_BRANCH | F_MANE, 0xffb37d4c, 0xff5c3b24, 0xffd9c39e, MoveStyle.STROLL),
            sp("BEAVER", "비버", 5, Shape.LONG_WEASEL, F_FAN_TAIL, 0xff7a4d30, 0xffb5835a, 0xff472d1e, MoveStyle.WANDER),
            sp("CAPYBARA", "카피바라", 5, Shape.PIG_BODY, F_NONE, 0xff9e7049, 0xffc4986c, 0xff593c26, MoveStyle.STROLL),

            // ===== 월드 7: 달빛 호수 (6) =====
            sp("OTTER", "수달", 6, Shape.LONG_WEASEL, F_NONE, 0xff73543d, 0xffccb095, 0xff422f22, MoveStyle.STROLL),
            sp("SWAN", "백조", 6, Shape.TALL_WADER, F_NONE, 0xfffffdf7, 0xffe1eaf0, 0xfff28e38, MoveStyle.STROLL),
            sp("KINGFISHER", "물총새", 6, Shape.SWOOP_BIRD, F_LONG_BEAK, 0xff2899b8, 0xffe87a38, 0xff1c5e78, MoveStyle.FLY),
            sp("OWL", "수리부엉이", 6, Shape.RAPTOR_WING, F_EAR_TUFT, 0xff8c6647, 0xffe6d0b3, 0xfff7c948, MoveStyle.FLY),
            sp("BAT", "과일박쥐", 6, Shape.RAPTOR_WING, F_FLOP_EARS, 0xff4b445e, 0xff7a6f91, 0xfff2a2b8, MoveStyle.FLY),
            sp("FIREFLY_BUG", "반딧불 풍뎅이", 6, Shape.BEETLE_GLOW, F_GLOW, 0xff3b475e, 0xff627394, 0xffffeb75, MoveStyle.WANDER),
            sp("AXOLOTL", "아홀로틀", 6, Shape.FROG_AMPHIB, F_ANTENNA, 0xffffc2d4, 0xffffe6ee, 0xffe86b94, MoveStyle.WANDER),
            sp("PLATYPUS", "오리너구리", 6, Shape.WATERFOWL, F_FAN_TAIL | F_LONG_BEAK, 0xff6e503b, 0xff9e7c62, 0xff4d5259, MoveStyle.WANDER),
            sp("PELICAN", "펠리컨", 6, Shape.TALL_WADER, F_LONG_BEAK, 0xfff7f4ed, 0xffd9d4c7, 0xfff2b84b, MoveStyle.STROLL),
            sp("HERON", "왜가리", 6, Shape.TALL_WADER, F_CREST | F_LONG_BEAK, 0xff8ea2b5, 0xfffffdf7, 0xff3d4a59, MoveStyle.STROLL),

            // ===== 월드 8: 눈꽃 설산 (7) =====
            sp("PENGUIN", "황제펭귄", 7, Shape.UPRIGHT_HOP, F_NONE, 0xff2e3440, 0xfffffdf7, 0xfff7ba42, MoveStyle.STROLL),
            sp("POLAR_BEAR", "북극곰", 7, Shape.BEAR_HEAVY, F_NONE, 0xfff2f7fa, 0xffd5e3ed, 0xff5a6975, MoveStyle.STROLL),
            sp("ARCTIC_FOX", "북극여우", 7, Shape.FOX_CANID, F_NONE, 0xfff5f9fc, 0xffd9e8f2, 0xff8ca2b5, MoveStyle.HOP),
            sp("SEAL", "하프물범", 7, Shape.SEAL_AQUATIC, F_NONE, 0xffe8f0f5, 0xfffffdf7, 0xff708291, MoveStyle.WANDER),
            sp("REINDEER", "순록", 7, Shape.DEER_ANTLER, F_HORN_BRANCH | F_RED_NOSE, 0xff9c7656, 0xffe8dcc8, 0xffe34646, MoveStyle.STROLL),
            sp("SNOW_OWL", "흰올빼미", 7, Shape.RAPTOR_WING, F_SPOTS, 0xfff7fafc, 0xffd9e4ed, 0xfff7c948, MoveStyle.FLY),
            sp("WALRUS", "바다코끼리", 7, Shape.SEAL_AQUATIC, F_TUSKS, 0xff8f7463, 0xffbfa38f, 0xfffffdf7, MoveStyle.WANDER),
            sp("HUSKY", "시베리안 허스키", 7, Shape.LONG_DOG, F_MASK, 0xff6e7b8a, 0xfffffdf7, 0xff3d4854, MoveStyle.STROLL),
            sp("PTARMIGAN", "뇌조", 7, Shape.TINY_BIRD, F_RED_NOSE, 0xfff7fafc, 0xffdce6ed, 0xffe34646, MoveStyle.HOP),
            sp("SNOW_HARE", "북극토끼", 7, Shape.RABBIT, F_EAR_TUFT, 0xfff2f7fa, 0xffdce8f0, 0xff3b424a, MoveStyle.HOP),

            // ===== 월드 9: 구름 위 정상 (8) =====
            sp("PANDA", "자이언트 판다", 8, Shape.BEAR_HEAVY, F_MASK | F_STRIPES, 0xfffffdf7, 0xffe8e8e6, 0xff2b2c30, MoveStyle.STROLL),
            sp("KOALA", "코알라", 8, Shape.BEAR_HEAVY, F_FLOP_EARS, 0xff99a1a8, 0xffe8edf0, 0xff464c52, MoveStyle.WANDER),
            sp("SLOTH", "나무늘보", 8, Shape.BEAR_HEAVY, F_MASK, 0xff9e876e, 0xffe8dbc5, 0xff594838, MoveStyle.WANDER),
            sp("TOUCAN", "큰부리새", 8, Shape.SWOOP_BIRD, F_LONG_BEAK, 0xff2b2e38, 0xfff7d448, 0xffe86b35, MoveStyle.FLY),
            sp("QUOKKA", "쿼카", 8, Shape.RODENT_ROUND, F_NONE, 0xffb3845b, 0xffe3c39f, 0xff6b472b, MoveStyle.HOP),
            sp("GIRAFFE", "아기 기린", 8, Shape.GIRAFFE_TALL, F_SPOTS, 0xfff2c55c, 0xfffff0c2, 0xff9e5b28, MoveStyle.STROLL),
            sp("ELEPHANT", "아기 코끼리", 8, Shape.ELEPHANT_BIG, F_FLOP_EARS, 0xff8ea1b3, 0xffc2d1de, 0xfff5b5c4, MoveStyle.STROLL),
            sp("ZEBRA", "얼룩말", 8, Shape.HORSE_EQUINE, F_STRIPES | F_MANE, 0xfffffdf7, 0xffe6e6e6, 0xff2e3038, MoveStyle.STROLL),
            sp("LION_CUB", "아기 사자", 8, Shape.BIG_CAT, F_MANE, 0xffe8aa4d, 0xfffce0a6, 0xffa65e26, MoveStyle.STROLL),
            sp("TIGER_CUB", "아기 호랑이", 8, Shape.BIG_CAT, F_STRIPES, 0xffe88235, 0xfffff0d4, 0xff2e2522, MoveStyle.HOP),

            // ===== 월드 10: 오로라 산맥 (9) =====
            sp("WOLF", "은빛 늑대", 9, Shape.FOX_CANID, F_MANE, 0xff94a3b5, 0xffe3ecf5, 0xff4c5b6e, MoveStyle.STROLL),
            sp("LYNX", "스라소니", 9, Shape.BIG_CAT, F_EAR_TUFT | F_SPOTS, 0xffbfa386, 0xfff2e6d5, 0xff5e4938, MoveStyle.HOP),
            sp("SNOW_LEOPARD", "설표범", 9, Shape.BIG_CAT, F_SPOTS, 0xffdce3eb, 0xfff7fafc, 0xff5a6470, MoveStyle.HOP),
            sp("MOOSE", "말코손바닥사슴", 9, Shape.DEER_ANTLER, F_HORN_PALM, 0xff634736, 0xff8f6e58, 0xffc7ab88, MoveStyle.STROLL),
            sp("PUFFIN", "코뿔바다오리", 9, Shape.SWOOP_BIRD, F_LONG_BEAK, 0xff2c3240, 0xfffffdf7, 0xffe86535, MoveStyle.FLY),
            sp("NARWHAL", "일각고래 요정", 9, Shape.SEAL_AQUATIC, F_HORN_SINGLE | F_GLOW, 0xff7db8db, 0xffd9f2ff, 0xfff8d55c, MoveStyle.FLY),
            sp("UNICORN", "꼬마 유니콘", 9, Shape.HORSE_EQUINE, F_HORN_SINGLE | F_MANE | F_GLOW, 0xfffffdf7, 0xffebd9ff, 0xfff8d55c, MoveStyle.HOP),
            sp("GRIFFIN", "아기 그리핀", 9, Shape.RAPTOR_WING, F_MANE | F_LONG_BEAK, 0xffd99e4e, 0xfffff2d4, 0xff8c5522, MoveStyle.FLY),
            sp("PHOENIX", "불사조", 9, Shape.RAPTOR_WING, F_CREST | F_GLOW, 0xffe85638, 0xfff8c846, 0xfffff2a6, MoveStyle.FLY),
            sp("STAR_DRAGON", "별빛 아기 용", 9, Shape.RAPTOR_WING, F_HORN_SINGLE | F_GLOW, 0xff5c7ee0, 0xffa6d8ff, 0xfff8e26b, MoveStyle.FLY)
    );

    private AnimalCatalog() {}

    private static Species sp(String id, String name, int worldIndex, Shape shape, int features,
                              int primary, int secondary, int accent, MoveStyle moveStyle) {
        return new Species(id, name, worldIndex, shape, features, primary, secondary, accent, moveStyle);
    }

    static int worldIndexOf(String worldId) {
        if (worldId == null) return 0;
        for (int i = 0; i < SsmGameEngine.WORLDS.size(); i++) {
            if (SsmGameEngine.WORLDS.get(i).id().equals(worldId)) return i;
        }
        return 0;
    }

    static List<Species> byWorld(int worldIndex) {
        List<Species> out = new ArrayList<>(10);
        for (Species s : ALL) {
            if (s.worldIndex() == worldIndex) out.add(s);
        }
        return out;
    }

    static Species findById(String id) {
        if (id == null) return ALL.get(0);
        for (Species s : ALL) {
            if (s.id().equals(id)) return s;
        }
        return ALL.get(0);
    }

    /**
     * 현재 월드 단계에 따라 출현할 동물 종 선택:
     * - 76% 확률로 현재 월드 전용 10종 중 선택
     * - 24% 확률로 이전 해금 월드(0..currentWorldIndex-1) 동물 중 선택
     * - 최근 만난 4종과는 중복 방지!
     */
    static Species pickForWorld(int currentWorldIndex, String[] recentIds, Random rng) {
        int clamped = Math.max(0, Math.min(SsmGameEngine.WORLDS.size() - 1, currentWorldIndex));
        boolean useCurrentWorld = (clamped == 0) || (rng.nextFloat() < 0.76f);
        List<Species> pool = new ArrayList<>();
        for (Species s : ALL) {
            if (useCurrentWorld ? (s.worldIndex() == clamped) : (s.worldIndex() < clamped)) {
                if (!containsRecent(recentIds, s.id())) {
                    pool.add(s);
                }
            }
        }
        if (pool.isEmpty()) {
            pool = byWorld(clamped);
        }
        return pool.get(rng.nextInt(pool.size()));
    }

    private static boolean containsRecent(String[] recentIds, String id) {
        if (recentIds == null) return false;
        for (String r : recentIds) {
            if (id.equals(r)) return true;
        }
        return false;
    }

    /** 100종 각 동물의 고유 실루엣·파츠 + 실제 크기 비율 + 자동 1px 검은 외곽선 8비트 픽셀 스프라이트 생성. */
    static Bitmap sprite(Species s, int frame) {
        return sprite(s, frame, false);
    }

    /** 반짝이(이로치 ✨) 변종까지 지원하는 8비트 픽셀 스프라이트 생성 (2프레임, LruCache 캐싱). */
    static Bitmap sprite(Species s, int frame, boolean shiny) {
        int f = frame & 1;
        String key = "ani100_" + s.id() + "_" + f + (shiny ? "_sh" : "");
        Bitmap cached = CACHE.get(key);
        if (cached != null) return cached;

        int w = 18;
        int h = 16;
        int[][] px = new int[h][w];
        int p = shiny ? toShinyColor(s.primary(), true) : s.primary();
        int sec = shiny ? toShinyColor(s.secondary(), false) : s.secondary();
        int acc = shiny ? GOLD : s.accent();
        int ft = s.features();

        drawShape(px, s.shape(), f, p, sec, acc, ft);
        applyFeatures(px, s.shape(), f, p, sec, acc, ft);

        // 중형·대형·초대형은 본체 그리드를 먼저 비율 확장한 뒤 1px 외곽선을 둘러 선 굵기를 지출냥이와 통일!
        float ratio = s.sizeTier().bodyRatio;
        int[][] finalGrid = ratio > 1.02f ? upscaleBodyGrid(px, w, h, ratio) : px;
        int fw = finalGrid[0].length;
        int fh = finalGrid.length;
        Bitmap bmp = bakeWith1pxOutline(finalGrid, fw, fh);
        if (shiny) {
            // 반짝이 개체 전용 4각 금빛 스파클 픽셀 2개 오버레이
            int sx = Math.max(1, Math.min(fw - 2, f == 0 ? 2 : fw - 3));
            int sy = Math.max(1, Math.min(fh - 2, f == 0 ? 2 : 3));
            bmp.setPixel(sx, sy, WHITE);
            bmp.setPixel(Math.max(0, sx - 1), sy, GOLD);
            bmp.setPixel(Math.min(fw - 1, sx + 1), sy, GOLD);
            bmp.setPixel(sx, Math.max(0, sy - 1), GOLD);
            bmp.setPixel(sx, Math.min(fh - 1, sy + 1), GOLD);
        }
        CACHE.put(key, bmp);
        return bmp;
    }

    private static int toShinyColor(int argb, boolean primary) {
        int r = (argb >> 16) & 0xff;
        int g = (argb >> 8) & 0xff;
        int b = argb & 0xff;
        // 황금빛 샴페인·진주 톤으로 품격 있게 블렌딩 (단순 노랑 칠 방지)
        int targetR = primary ? 0xfa : 0xff;
        int targetG = primary ? 0xd8 : 0xf4;
        int targetB = primary ? 0x6b : 0xcc;
        float t = primary ? 0.56f : 0.45f;
        int nr = Math.min(255, Math.round(r + (targetR - r) * t));
        int ng = Math.min(255, Math.round(g + (targetG - g) * t));
        int nb = Math.min(255, Math.round(b + (targetB - b) * t));
        return 0xff000000 | (nr << 16) | (ng << 8) | nb;
    }

    private static int[][] upscaleBodyGrid(int[][] src, int sw, int sh, float ratio) {
        int innerW = Math.max(sw, Math.round((sw - 2) * ratio));
        int innerH = Math.max(sh, Math.round((sh - 2) * ratio));
        int dw = innerW + 2;
        int dh = innerH + 2;
        int[][] dst = new int[dh][dw];
        for (int y = 0; y < innerH; y++) {
            int sy = Math.min(sh - 1, 1 + (int) Math.floor(y / ratio));
            for (int x = 0; x < innerW; x++) {
                int sx = Math.min(sw - 1, 1 + (int) Math.floor(x / ratio));
                dst[y + 1][x + 1] = src[sy][sx];
            }
        }
        return dst;
    }

    /** 미발견 도감용 실루엣 아이콘 생성. */
    static Bitmap silhouette(Species s) {
        String key = "ani100_sil_" + s.id();
        Bitmap cached = CACHE.get(key);
        if (cached != null) return cached;
        Bitmap src = sprite(s, 0);
        Bitmap out = Bitmap.createBitmap(src.getWidth(), src.getHeight(), Bitmap.Config.ARGB_8888);
        for (int y = 0; y < src.getHeight(); y++) {
            for (int x = 0; x < src.getWidth(); x++) {
                int c = src.getPixel(x, y);
                if ((c >>> 24) > 0) {
                    out.setPixel(x, y, 0x5542332a);
                }
            }
        }
        CACHE.put(key, out);
        return out;
    }

    private static void drawShape(int[][] g, Shape shape, int f, int p, int s, int a, int ft) {
        int step = f == 0 ? 0 : 1;
        switch (shape) {
            case RABBIT -> {
                // 긴 귀 2개 + 통통 몸 + 꼬리방울 (오른쪽 보기 기준)
                rect(g, 8, 2, 9, 5, p); set(g, 9, 3, a); set(g, 9, 4, a);
                rect(g, 11, 1 + step, 12, 5, p); set(g, 12, 2 + step, a); set(g, 12, 3 + step, a);
                rect(g, 8, 6, 13, 9, p);
                rect(g, 4, 8, 11, 12, p);
                rect(g, 6, 10, 10, 12, s);
                rect(g, 2, 9, 3, 10, WHITE); // 방울 꼬리
                set(g, 12, 7, EYE); set(g, 11, 8, BLUSH);
                rect(g, 5 + step, 13, 6 + step, 14, p);
                rect(g, 10 - step, 13, 11 - step, 14, p);
            }
            case TINY_BIRD -> {
                // 아기자기 둥글 몸 + 날개 파닥임 + 부리
                rect(g, 6, 6 - step, 12, 11 - step, p);
                rect(g, 7, 8 - step, 11, 11 - step, s);
                rect(g, 5, 7 - step, 9, 9 - step, a); // 날개
                if (f == 1) rect(g, 6, 4, 9, 6, a);
                set(g, 11, 7 - step, EYE);
                rect(g, 13, 8 - step, 14, 8 - step, a); // 부리
                rect(g, 4, 8 - step, 5, 9 - step, p); // 꼬리
                set(g, 8, 12, a); set(g, 10, 12, a);
                set(g, 8 + step, 13, a); set(g, 10 - step, 13, a);
            }
            case WATERFOWL -> {
                // 오리·오리너구리: 둥근 머리 + 넓은 부리 + 수면/들판 체형
                rect(g, 9, 4, 13, 7, p);
                rect(g, 4, 8, 12, 12, p);
                rect(g, 6, 9, 10, 11, s);
                rect(g, 2, 7, 4, 9, p); // 뾰족 꼬리
                rect(g, 14, 6, 16, 7, a); // 넓적 부리
                set(g, 12, 5, EYE);
                rect(g, 6 + step, 13, 7 + step, 14, a);
                rect(g, 10 - step, 13, 11 - step, 14, a);
            }
            case LONG_DOG -> {
                // 웰시코기·시바·허스키: 큰 귀 + 긴 몸통 + 말린 꼬리
                rect(g, 10, 3, 11, 5, p); rect(g, 13, 3, 14, 5, p);
                rect(g, 10, 5, 15, 9, p); rect(g, 12, 7, 15, 9, s);
                rect(g, 4, 8, 12, 12, p); rect(g, 6, 11, 11, 12, s);
                rect(g, 2, 6, 4, 8, p); set(g, 3, 6, s); // 말린 꼬리
                set(g, 14, 6, EYE); set(g, 15, 7, EYE);
                rect(g, 5 + step, 13, 6 + step, 14, s);
                rect(g, 11 - step, 13, 12 - step, 14, s);
            }
            case FLUFFY_SHEEP -> {
                // 폭신 구름 양털 몸체 + 얼굴 + 짧은 다리
                rect(g, 4, 5, 12, 11, p);
                rect(g, 3, 6, 13, 10, p);
                rect(g, 6, 4, 10, 5, p);
                rect(g, 12, 6, 15, 10, s); // 얼굴
                set(g, 14, 7, EYE);
                set(g, 12, 5, a); set(g, 13, 5, a); // 귀/뿔
                rect(g, 5 + step, 12, 6 + step, 14, s);
                rect(g, 10 - step, 12, 11 - step, 14, s);
            }
            case HORNED_GOAT -> {
                // 염소·산양·큰뿔양: 뿔 + 턱수염 + 날렵한 다리
                rect(g, 11, 5, 15, 8, p);
                rect(g, 13, 9, 14, 10, s); // 턱수염
                rect(g, 10, 2, 11, 4, a); rect(g, 12, 2, 13, 4, a); // 뿔
                rect(g, 4, 7, 12, 11, p); rect(g, 6, 10, 11, 11, s);
                rect(g, 3, 6, 4, 7, s); // 꼬리
                set(g, 14, 6, EYE);
                rect(g, 5 + step, 12, 6 + step, 14, a);
                rect(g, 10 - step, 12, 11 - step, 14, a);
            }
            case PIG_BODY -> {
                // 돼지·멧돼지·카피바라: 묵직하고 통통한 몸 + 넓은 코
                rect(g, 3, 6, 13, 12, p);
                rect(g, 12, 7, 15, 11, p);
                rect(g, 15, 8, 16, 10, s); // 코
                rect(g, 11, 4, 12, 5, a); // 귀
                set(g, 2, 8, a); set(g, 2, 9, a); // 꼬리
                set(g, 13, 8, EYE);
                rect(g, 4 + step, 13, 5 + step, 14, a);
                rect(g, 11 - step, 13, 12 - step, 14, a);
            }
            case RODENT_ROUND -> {
                // 햄스터·기니피그·마멋·두더지·쿼카: 동글 통통 체형
                rect(g, 5, 6, 13, 12, p);
                rect(g, 7, 8, 13, 12, s);
                set(g, 9, 5, a); set(g, 12, 5, a); // 동글 귀
                set(g, 12, 8, EYE); set(g, 11, 9, BLUSH);
                rect(g, 6 + step, 13, 7 + step, 13, a);
                rect(g, 10 - step, 13, 11 - step, 13, a);
            }
            case CALF_BOVINE -> {
                // 송아지: 큰 머리 + 분홍 주둥이 + 긴 꼬리
                rect(g, 11, 4, 15, 8, p);
                rect(g, 14, 7, 16, 9, s); // 분홍 주둥이
                set(g, 11, 3, a); set(g, 14, 3, a); // 작은 뿔
                rect(g, 4, 7, 12, 11, p);
                rect(g, 2, 8, 3, 11, p); set(g, 2, 12, a); // 꼬리술
                set(g, 14, 5, EYE);
                rect(g, 5 + step, 12, 6 + step, 14, a);
                rect(g, 10 - step, 12, 11 - step, 14, a);
            }
            case BUSHY_SQUIRREL -> {
                // 다람쥐·줄다람쥐·레서판다: 거대한 말린 꼬리가 시그니처!
                rect(g, 2, 4, 6, 11, p); rect(g, 3, 3, 5, 6, s); // 큰 복슬 꼬리
                rect(g, 6, 8, 12, 12, p); rect(g, 8, 10, 11, 12, s);
                rect(g, 10, 5, 14, 8, p);
                set(g, 10, 4, a); set(g, 13, 4, a);
                set(g, 13, 6, EYE);
                rect(g, 7 + step, 13, 8 + step, 14, a);
                rect(g, 11 - step, 13, 12 - step, 14, a);
            }
            case FOX_CANID -> {
                // 여우·늑대·너구리: 뾰족 귀 + 날렵 주둥이 + 풍성 꼬리
                rect(g, 10, 3, 11, 4, a); rect(g, 13, 3, 14, 4, a);
                rect(g, 10, 5, 15, 8, p); rect(g, 14, 7, 16, 8, s);
                rect(g, 5, 8, 12, 11, p); rect(g, 7, 10, 11, 11, s);
                rect(g, 1, 7, 5, 10, p); rect(g, 1, 7, 2, 8, s); // 끝이 밝은 꼬리
                set(g, 14, 6, EYE);
                rect(g, 6 + step, 12, 7 + step, 14, a);
                rect(g, 10 - step, 12, 11 - step, 14, a);
            }
            case SPINY_HEDGEHOG -> {
                // 고슴도치·아르마딜로: 둥근 가시/갑옷 등 + 뾰족 코
                rect(g, 3, 6, 12, 11, p);
                for (int x = 3; x <= 11; x += 2) set(g, x, 5, a); // 등 가시
                rect(g, 11, 8, 15, 11, s);
                set(g, 13, 9, EYE); set(g, 15, 10, EYE);
                set(g, 5 + step, 12, a); set(g, 10 - step, 12, a);
            }
            case DEER_ANTLER -> {
                // 사슴·노루·순록·와피티·말코: 우아한 긴 목 + 긴 다리
                rect(g, 11, 4, 15, 7, p);
                rect(g, 10, 6, 12, 9, p); // 목
                rect(g, 4, 8, 12, 11, p); rect(g, 6, 10, 11, 11, s);
                set(g, 3, 8, WHITE); // 꼬리
                set(g, 14, 5, EYE);
                rect(g, 5 + step, 12, 5 + step, 14, a);
                rect(g, 11 - step, 12, 11 - step, 14, a);
            }
            case LONG_WEASEL -> {
                // 족제비·수달·담비·페럿·오소리·비버: 길고 낮은 유선형 체형
                rect(g, 3, 9, 13, 12, p);
                rect(g, 5, 11, 12, 12, s);
                rect(g, 12, 7, 16, 10, p);
                rect(g, 1, 9, 3, 10, p); // 긴 꼬리
                set(g, 12, 6, a);
                set(g, 15, 8, EYE);
                set(g, 5 + step, 13, a); set(g, 11 - step, 13, a);
            }
            case SWOOP_BIRD -> {
                // 파랑새·딱따구리·제비·앵무·물총새·큰부리새·코뿔바다오리
                rect(g, 6, 6 - step, 12, 10 - step, p);
                rect(g, 7, 8 - step, 11, 10 - step, s);
                if (f == 0) {
                    rect(g, 5, 3, 10, 6, p);
                } else {
                    rect(g, 5, 9, 10, 12, p);
                }
                rect(g, 2, 7 - step, 5, 9 - step, a); // 꼬리깃
                rect(g, 13, 7 - step, 14, 8 - step, a); // 부리
                set(g, 11, 7 - step, EYE);
            }
            case TALL_WADER -> {
                // 홍학·두루미·백조·펠리컨·왜가리: S자 긴 목 + 긴 다리
                rect(g, 11, 2, 14, 4, p);
                rect(g, 11, 4, 12, 8, p); // 긴 목
                rect(g, 4, 7, 12, 11, p); rect(g, 6, 8, 10, 10, s);
                rect(g, 14, 3, 16, 4, a); // 부리
                set(g, 13, 3, EYE);
                rect(g, 7 + step, 12, 7 + step, 14, a);
                rect(g, 9 - step, 12, 9 - step, 14, a);
            }
            case PEACOCK_PHEASANT -> {
                // 공작새·꿩: 화려한 긴 꼬리 + 우아한 목
                rect(g, 11, 4, 14, 6, p);
                rect(g, 11, 6, 12, 8, p);
                rect(g, 6, 8, 12, 11, p);
                rect(g, 1, 5, 6, 11, s); // 화려한 긴 꼬리
                set(g, 2, 6, a); set(g, 4, 7, a); set(g, 2, 9, a);
                set(g, 13, 5, EYE); set(g, 15, 5, a);
                set(g, 8 + step, 12, a); set(g, 10 - step, 12, a);
                set(g, 8 + step, 13, a); set(g, 10 - step, 13, a);
            }
            case HORSE_EQUINE -> {
                // 조랑말·얼룩말·유니콘·라마: 늘씬한 말 체형 + 긴 꼬리
                rect(g, 12, 3, 16, 6, p);
                rect(g, 11, 5, 13, 8, p);
                rect(g, 4, 7, 12, 11, p);
                rect(g, 2, 7, 3, 11, a); // 말꼬리
                set(g, 12, 2, p);
                set(g, 14, 4, EYE);
                rect(g, 5 + step, 12, 5 + step, 14, a);
                rect(g, 11 - step, 12, 11 - step, 14, a);
            }
            case FROG_AMPHIB -> {
                // 청개구리·두꺼비·아홀로틀: 튀어나온 눈 + 웅크린 뒷다리
                rect(g, 6, 6, 13, 11, p);
                rect(g, 7, 9, 13, 11, s);
                rect(g, 9, 4, 10, 5, p); rect(g, 12, 4, 13, 5, p); // 눈 두덩이
                set(g, 10, 5, EYE); set(g, 13, 5, EYE);
                rect(g, 4, 9, 6, 12, a); // 뒷다리
                rect(g, 5 + step, 12, 7 + step, 13, a);
                rect(g, 11 - step, 12, 13 - step, 13, a);
            }
            case SHELL_CREATURE -> {
                // 숲거북·달팽이: 둥근 등껍질 + 머리
                rect(g, 4, 5, 11, 11, p);
                rect(g, 5, 4, 10, 10, p);
                rect(g, 6, 6, 9, 9, a); // 등껍질 문양
                rect(g, 11, 8, 15, 11, s); // 머리
                set(g, 14, 9, EYE);
                rect(g, 5 + step, 12, 6 + step, 13, s);
                rect(g, 10 - step, 12, 11 - step, 13, s);
            }
            case LIZARD_TAIL -> {
                // 도롱뇽·카멜레온·도마뱀붙이: 긴 곡선 꼬리 + 낮은 파충류 체형
                rect(g, 1, 9, 5, 11, p); set(g, 1, 8, p); // 긴 꼬리
                rect(g, 5, 8, 12, 11, p); rect(g, 7, 10, 11, 11, s);
                rect(g, 12, 7, 16, 10, p);
                set(g, 14, 8, EYE);
                set(g, 6 + step, 12, a); set(g, 11 - step, 12, a);
            }
            case RAPTOR_WING -> {
                // 독수리·송골매·부엉이·박쥐·그리핀·불사조·별빛용: 큰 날개 펼침!
                rect(g, 7, 6 - step, 12, 11 - step, p);
                rect(g, 8, 8 - step, 11, 11 - step, s);
                if (f == 0) {
                    rect(g, 2, 3, 7, 7, p); rect(g, 12, 3, 16, 7, p);
                } else {
                    rect(g, 2, 8, 7, 12, p); rect(g, 12, 8, 16, 12, p);
                }
                set(g, 10, 7 - step, EYE); set(g, 12, 8 - step, a);
            }
            case UPRIGHT_HOP -> {
                // 펭귄·미어캣·왈라비: 직립 체형
                rect(g, 7, 3, 11, 6, p);
                rect(g, 6, 7, 12, 12, p);
                rect(g, 8, 7, 11, 12, s); // 배
                rect(g, 3, 10, 6, 12, p); // 균형 꼬리/날개
                set(g, 10, 4, EYE); set(g, 12, 5, a);
                rect(g, 7 + step, 13, 8 + step, 14, a);
                rect(g, 10 - step, 13, 11 - step, 14, a);
            }
            case BEAR_HEAVY -> {
                // 반달곰·북극곰·판다·코알라·나무늘보: 듬직 둥근 곰 체형
                rect(g, 4, 5, 13, 12, p);
                rect(g, 11, 4, 15, 9, p);
                set(g, 11, 3, a); set(g, 14, 3, a); // 둥근 곰 귀
                rect(g, 14, 7, 16, 9, s); // 주둥이
                set(g, 14, 6, EYE);
                rect(g, 5 + step, 13, 6 + step, 14, a);
                rect(g, 11 - step, 13, 12 - step, 14, a);
            }
            case MONKEY_CLIMB -> {
                // 원숭이: 둥근 귀 + 긴 말린 꼬리 + 활발한 팔다리
                rect(g, 10, 4, 14, 8, p); rect(g, 11, 5, 14, 8, s);
                set(g, 9, 5, s); set(g, 15, 5, s); // 옆 둥근 귀
                rect(g, 6, 8, 11, 12, p);
                rect(g, 2, 5, 5, 10, p); // 높이 말린 꼬리
                set(g, 13, 6, EYE);
                rect(g, 6 + step, 13, 7 + step, 14, s);
                rect(g, 10 - step, 13, 11 - step, 14, s);
            }
            case SEAL_AQUATIC -> {
                // 물범·바다코끼리·일각고래: 유선형 + 지느러미 꼬리
                rect(g, 5, 7, 14, 12, p);
                rect(g, 7, 10, 13, 12, s);
                rect(g, 11, 5, 15, 9, p);
                rect(g, 2, 9, 4, 12, a); // 지느러미 꼬리
                set(g, 14, 6, EYE);
                rect(g, 8 + step, 12, 10 + step, 13, a);
            }
            case GIRAFFE_TALL -> {
                // 기린: 화면에서 단번에 알아보는 초장신 목!
                rect(g, 11, 1, 15, 4, p);
                set(g, 11, 0, a); set(g, 13, 0, a); // 기린 뿔
                rect(g, 11, 4, 12, 9, p); // 매우 긴 목
                rect(g, 5, 8, 12, 11, p);
                set(g, 4, 9, a); set(g, 4, 10, a);
                set(g, 14, 2, EYE);
                rect(g, 6 + step, 12, 6 + step, 14, a);
                rect(g, 11 - step, 12, 11 - step, 14, a);
            }
            case ELEPHANT_BIG -> {
                // 코끼리: 큰 부채 귀 + 아래로 말린 긴 코!
                rect(g, 4, 5, 13, 12, p);
                rect(g, 11, 4, 15, 9, p);
                rect(g, 9, 5, 12, 9, s); // 큰 부채 귀
                rect(g, 15, 7, 16, 12, p); set(g, 15, 12, s); // 긴 코
                set(g, 14, 6, EYE);
                rect(g, 5 + step, 13, 6 + step, 14, p);
                rect(g, 11 - step, 13, 12 - step, 14, p);
            }
            case BIG_CAT -> {
                // 사자·호랑이·스라소니·설표범: 날렵한 고양이과 + 긴 꼬리
                rect(g, 11, 4, 15, 8, p);
                set(g, 11, 3, p); set(g, 14, 3, p);
                rect(g, 5, 7, 12, 11, p); rect(g, 7, 10, 11, 11, s);
                rect(g, 1, 6, 4, 9, p); set(g, 1, 6, a);
                set(g, 14, 5, EYE);
                rect(g, 6 + step, 12, 7 + step, 14, p);
                rect(g, 11 - step, 12, 12 - step, 14, p);
            }
            case BEETLE_GLOW -> {
                // 반딧불 풍뎅이: 둥근 딱지날개 + 반짝 꽁무니
                rect(g, 5, 7, 13, 11, p);
                rect(g, 7, 6, 12, 9, s);
                rect(g, 4, 8, 5, 10, a); // 빛나는 꽁무니
                set(g, 13, 8, EYE); set(g, 14, 7, a);
                set(g, 7 + step, 12, p); set(g, 10 - step, 12, p);
            }
        }
    }

    private static void applyFeatures(int[][] g, Shape shape, int f, int p, int s, int a, int ft) {
        if ((ft & F_HORN_BRANCH) != 0) {
            set(g, 11, 1, a); set(g, 12, 2, a); set(g, 12, 3, a); set(g, 13, 1, a);
        }
        if ((ft & F_HORN_PALM) != 0) {
            rect(g, 10, 1, 14, 2, a); set(g, 12, 3, a);
        }
        if ((ft & F_HORN_SPIRAL) != 0) {
            rect(g, 9, 2, 12, 3, a); set(g, 9, 4, a); set(g, 10, 4, a);
        }
        if ((ft & F_HORN_SINGLE) != 0) {
            set(g, 15, 2, GOLD); set(g, 16, 1, GOLD);
        }
        if ((ft & F_ANTENNA) != 0) {
            set(g, 14, 5, a); set(g, 15, 6, a); set(g, 12, 5, a);
        }
        if ((ft & F_MASK) != 0) {
            rect(g, 11, 5, 13, 7, a); set(g, 13, 6, EYE);
        }
        if ((ft & F_CREST) != 0) {
            set(g, 11, 2, a); set(g, 12, 1, a); set(g, 13, 2, a);
        }
        if ((ft & F_STRIPES) != 0) {
            for (int x = 6; x <= 10; x += 2) {
                set(g, x, 8, a); set(g, x, 9, a);
            }
        }
        if ((ft & F_SPOTS) != 0) {
            set(g, 6, 8, a); set(g, 9, 9, a); set(g, 8, 7, a);
        }
        if ((ft & F_MANE) != 0) {
            rect(g, 10, 4, 12, 8, a);
        }
        if ((ft & F_TUSKS) != 0) {
            set(g, 15, 11, WHITE); set(g, 16, 11, WHITE);
        }
        if ((ft & F_RING_TAIL) != 0) {
            set(g, 2, 6, a); set(g, 4, 8, a); set(g, 3, 10, a);
        }
        if ((ft & F_FAN_TAIL) != 0) {
            rect(g, 1, 8, 3, 10, a);
        }
        if ((ft & F_LONG_BEAK) != 0) {
            set(g, 15, 6, a); set(g, 16, 6, a);
        }
        if ((ft & F_GLOW) != 0) {
            set(g, 3, 7, f == 0 ? GOLD : WHITE);
            set(g, 4, 6, f == 0 ? WHITE : GOLD);
        }
        if ((ft & F_EAR_TUFT) != 0) {
            set(g, 10, 2, a); set(g, 14, 2, a);
        }
        if ((ft & F_CRESCENT) != 0) {
            set(g, 11, 9, WHITE); set(g, 12, 10, WHITE); set(g, 13, 9, WHITE);
        }
        if ((ft & F_RED_NOSE) != 0) {
            set(g, 15, 6, RED);
        }
        if ((ft & F_FLOP_EARS) != 0) {
            set(g, 10, 4, a); set(g, 10, 5, a);
        }
    }

    /** 4방향 인접 빈 칸에 정확히 1px 균일 검은 외곽선(OUTLINE)을 자동 생성해 비트맵으로 베이크. */
    private static Bitmap bakeWith1pxOutline(int[][] grid, int w, int h) {
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int c = grid[y][x];
                if (c != 0) {
                    bmp.setPixel(x, y, c);
                } else if (hasNeighbor(grid, w, h, x, y)) {
                    bmp.setPixel(x, y, OUTLINE);
                }
            }
        }
        return bmp;
    }

    private static boolean hasNeighbor(int[][] g, int w, int h, int x, int y) {
        if (x > 0 && g[y][x - 1] != 0) return true;
        if (x + 1 < w && g[y][x + 1] != 0) return true;
        if (y > 0 && g[y - 1][x] != 0) return true;
        return y + 1 < h && g[y + 1][x] != 0;
    }

    private static void rect(int[][] g, int x0, int y0, int x1, int y1, int c) {
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) set(g, x, y, c);
        }
    }

    private static void set(int[][] g, int x, int y, int c) {
        if (y >= 0 && y < g.length && x >= 0 && x < g[0].length) {
            g[y][x] = c;
        }
    }
}
