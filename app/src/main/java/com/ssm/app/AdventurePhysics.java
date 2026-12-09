package com.ssm.app;

import java.util.Random;

/**
 * 씀 3.0 횡스크롤 산행의 경사 물리(기울기·속도·보폭·히스테리시스)와
 * 동물 친구 등장 간격·중복 방지·행동 패턴 선택을 담당하는 순수 Java 로직.
 */
final class AdventurePhysics {
    static final float UPHILL_ENTER_GRADE = 0.085f;
    static final float UPHILL_EXIT_GRADE = 0.050f;
    static final float DOWNHILL_ENTER_GRADE = -0.085f;
    static final float DOWNHILL_EXIT_GRADE = -0.050f;

    static final float MAX_UPHILL_DEG = -25f;
    static final float MAX_DOWNHILL_DEG = 23f;

    static final float FIRST_ENCOUNTER_MIN_DP = 440f;
    static final float FIRST_ENCOUNTER_SPAN_DP = 280f;
    static final float NEXT_ENCOUNTER_MIN_DP = 1420f;
    static final float NEXT_ENCOUNTER_SPAN_DP = 1180f;

    static final float FIRST_OBSTACLE_MIN_DP = 170f;
    static final float FIRST_OBSTACLE_SPAN_DP = 100f;
    static final float NEXT_OBSTACLE_MIN_DP = 380f;
    static final float NEXT_OBSTACLE_SPAN_DP = 320f;
    static final float CAT_JUMP_GRAVITY_DP = 360f;

    /** 유니크 이벤트: 10~20분 간격으로 등장해 3분간 짖으며 따라다니는 작은 새끼 강아지 */
    static final float UNIQUE_PUPPY_MIN_SEC = 600f;
    static final float UNIQUE_PUPPY_MAX_SEC = 1200f;
    static final float UNIQUE_PUPPY_DURATION_SEC = 180f;
    /** 휴식 오브젝트에서 웅크려 잠자는 시간 (10초) */
    static final long REST_SLEEP_DURATION_MS = 10_000L;

    /** 높은 언덕(지출 봉우리) 구간 오브젝트 배치 금지 임계 고도 (0.12~0.84 정규화 지형 기준) */
    static final float HIGH_HILL_TALL_PROP_CUTOFF = 0.40f;
    static final float HIGH_HILL_OBJECT_CUTOFF = 0.46f;

    enum SlopeMotion { UPHILL, FLAT, DOWNHILL }

    enum TrailObstacleKind {
        /** 지면 아래로 완만하게 옴폭 패인 구덩이·물웅덩이 (뛰어넘기) */
        PIT,
        /** 높고 묵직한 바위 오브젝트 (폴짝 뛰어넘기) */
        BOULDER,
        /** 길 위의 나무상자 오브젝트 (폴짝 뛰어넘기) */
        CRATE
    }

    /** 횡스크롤 산행 중 자연스럽게 순환하는 5가지 어드벤처 맵 환경 구역 */
    enum MapZone {
        /** 꽃밭·나비·평화로운 들판 */
        FLOWER_MEADOW,
        /** 울창한 숲·버섯·이정표·가로등 */
        DEEP_WOODLAND,
        /** 반짝이는 시냇가와 작은 나무다리 */
        STREAM_CROSSING,
        /** 굴뚝 연기 나는 오두막·가로등·모닥불 쉼터 마을 */
        COZY_VILLAGE,
        /** 이끼 낀 고대 돌 아치와 보석 바위 유적 */
        ANCIENT_RUINS
    }

    /** 시간에 따라 은은하게 변화하는 동적 날씨 이벤트 */
    enum WeatherKind {
        CLEAR,
        BREEZE,
        SUNSHOWER,
        STARFALL
    }

    enum AnimalBehavior {
        /** 마주 걸어오며 인사하고 지나가기 */
        STROLL_PASS,
        /** 고양이를 발견하고 잠시 나란히 함께 걷기 */
        COMPANION_WALK,
        /** 깡충깡충 뛰어다니며 앞서가거나 지나가기 */
        LEAP_SCAMPER,
        /** 하늘에서 날아와 맴돌며 인사하고 날아가기 (새 전용) */
        FLY_SWOOP,
        /** 풀숲을 왔다갔다 탐색하다 고양이를 보고 반응하며 이동하기 */
        WANDER_EXPLORE
    }

    private AdventurePhysics() {}

    /**
     * 화면 좌표(y는 아래로 증가) 기준 앞/뒤 발 높이 차이로 경사 기울기(grade)를 계산.
     * 양수 = 오르막, 음수 = 내리막.
     */
    static float computeSlopeGrade(float yBack, float yFront, float dx) {
        return -(yFront - yBack) / Math.max(1f, dx);
    }

    /**
     * 지형 경사에 맞춘 캔버스 회전 각도(도) 계산.
     * 오르막은 음수(머리 들림), 내리막은 양수(머리 숙임).
     */
    static float computeClampedTiltDeg(float yBack, float yFront, float dx) {
        float deg = (float) Math.toDegrees(Math.atan2(yFront - yBack, Math.max(1f, dx)));
        return Math.max(MAX_UPHILL_DEG, Math.min(MAX_DOWNHILL_DEG, deg));
    }

    /** 경사 급격함에 따른 이동 속도 배율: 오르막은 묵직하게 느려지고 내리막은 경쾌하게 빨라짐. */
    static float slopeSpeedMultiplier(float slopeGrade) {
        if (slopeGrade > 0f) {
            return 1.0f / (1.0f + Math.min(1.1f, slopeGrade) * 0.56f);
        }
        return 1.0f + Math.min(0.85f, -slopeGrade) * 0.34f;
    }

    /** 경사 상태에 따른 발걸음 애니메이션 주파수(초당 프레임 전환 계수). */
    static float strideFrequency(SlopeMotion motion, float slopeGrade, boolean excited) {
        return switch (motion) {
            case UPHILL -> 3.8f + Math.min(1.5f, Math.max(0f, slopeGrade) * 2.0f);
            case DOWNHILL -> 5.6f + Math.min(1.9f, Math.max(0f, -slopeGrade) * 2.3f);
            case FLAT -> excited ? 5.6f : 4.6f;
        };
    }

    /** 높은 언덕(봉우리) 구간에는 오브젝트 배치를 금지해 시야·HUD 겹침과 부자연스러움을 방지. */
    static boolean isObjectPlacementAllowed(float normHeight, boolean tallProp) {
        float limit = tallProp ? HIGH_HILL_TALL_PROP_CUTOFF : HIGH_HILL_OBJECT_CUTOFF;
        return normHeight <= limit;
    }

    /** 히스테리시스를 적용해 완만한 언덕에서 오르막/평지/내리막 모션이 떨리지 않게 분류. */
    static SlopeMotion classifySlope(float slopeGrade, SlopeMotion current) {
        SlopeMotion cur = current == null ? SlopeMotion.FLAT : current;
        return switch (cur) {
            case UPHILL -> {
                if (slopeGrade <= DOWNHILL_ENTER_GRADE) yield SlopeMotion.DOWNHILL;
                if (slopeGrade < UPHILL_EXIT_GRADE) yield SlopeMotion.FLAT;
                yield SlopeMotion.UPHILL;
            }
            case DOWNHILL -> {
                if (slopeGrade >= UPHILL_ENTER_GRADE) yield SlopeMotion.UPHILL;
                if (slopeGrade > DOWNHILL_EXIT_GRADE) yield SlopeMotion.FLAT;
                yield SlopeMotion.DOWNHILL;
            }
            case FLAT -> {
                if (slopeGrade >= UPHILL_ENTER_GRADE) yield SlopeMotion.UPHILL;
                if (slopeGrade <= DOWNHILL_ENTER_GRADE) yield SlopeMotion.DOWNHILL;
                yield SlopeMotion.FLAT;
            }
        };
    }

    /** 다음 동물 친구 등장까지의 불규칙한 월드 거리(dp) 계산. */
    static float nextEncounterGapDp(boolean firstSpawn, Random rng) {
        if (firstSpawn) {
            return FIRST_ENCOUNTER_MIN_DP + rng.nextFloat() * FIRST_ENCOUNTER_SPAN_DP;
        }
        float base = NEXT_ENCOUNTER_MIN_DP + rng.nextFloat() * NEXT_ENCOUNTER_SPAN_DP;
        // 약 18% 확률로 조용한 산책 구간을 조금 더 길게 부여해 예측 불가능한 재미 유지
        if (rng.nextFloat() < 0.18f) {
            base += 240f + rng.nextFloat() * 260f;
        }
        return base;
    }

    /**
     * 최근 등장한 종을 제외하고 현재 월드 테마에 어울리는 가중치로 다음 동물 인덱스를 선택.
     * 인덱스 매핑: 0=BUNNY, 1=BIRD, 2=SQUIRREL, 3=CHICK, 4=FOX, 5=HEDGEHOG, 6=FROG, 7=DUCK.
     */
    static int pickNextAnimalIndex(int totalSpecies, int[] recentHistory, String worldId, Random rng) {
        if (totalSpecies <= 1) return 0;
        int[] weights = new int[totalSpecies];
        int totalWeight = 0;

        for (int i = 0; i < totalSpecies; i++) {
            boolean recentlySeen = false;
            if (recentHistory != null) {
                for (int r : recentHistory) {
                    if (r == i) {
                        recentlySeen = true;
                        break;
                    }
                }
            }
            if (recentlySeen) {
                weights[i] = 0;
                continue;
            }
            int w = 10 + biomeBonus(i, worldId);
            weights[i] = w;
            totalWeight += w;
        }

        if (totalWeight <= 0) {
            return rng.nextInt(totalSpecies);
        }
        int roll = rng.nextInt(totalWeight);
        int acc = 0;
        for (int i = 0; i < totalSpecies; i++) {
            acc += weights[i];
            if (roll < acc) return i;
        }
        return totalSpecies - 1;
    }

    private static int biomeBonus(int speciesIdx, String worldId) {
        if (worldId == null) return 0;
        return switch (worldId) {
            case "cheese_village", "sakura_hill" ->
                    (speciesIdx == 0 || speciesIdx == 1 || speciesIdx == 3 || speciesIdx == 7) ? 9 : 0;
            case "green_forest", "mushroom_valley" ->
                    (speciesIdx == 2 || speciesIdx == 4 || speciesIdx == 5 || speciesIdx == 6) ? 9 : 0;
            case "autumn_mountain", "blue_ridge" ->
                    (speciesIdx == 1 || speciesIdx == 2 || speciesIdx == 4 || speciesIdx == 5) ? 9 : 0;
            case "moonlight_lake" ->
                    (speciesIdx == 4 || speciesIdx == 6 || speciesIdx == 7 || speciesIdx == 1) ? 9 : 0;
            case "snow_peak", "aurora_range", "cloud_summit" ->
                    (speciesIdx == 0 || speciesIdx == 1 || speciesIdx == 4) ? 10 : 0;
            default -> 0;
        };
    }

    /** 동물 종의 특성에 맞으면서 직전 행동과 겹치지 않는 동적 행동 패턴을 선택. */
    static AnimalBehavior pickBehavior(String animalName, AnimalBehavior lastBehavior, Random rng) {
        if ("BIRD".equals(animalName)) {
            return AnimalBehavior.FLY_SWOOP;
        }
        AnimalBehavior[] pool = switch (animalName == null ? "" : animalName) {
            case "FROG" -> new AnimalBehavior[]{
                    AnimalBehavior.LEAP_SCAMPER, AnimalBehavior.WANDER_EXPLORE
            };
            case "BUNNY" -> new AnimalBehavior[]{
                    AnimalBehavior.LEAP_SCAMPER, AnimalBehavior.COMPANION_WALK, AnimalBehavior.STROLL_PASS
            };
            case "SQUIRREL" -> new AnimalBehavior[]{
                    AnimalBehavior.LEAP_SCAMPER, AnimalBehavior.WANDER_EXPLORE, AnimalBehavior.STROLL_PASS
            };
            case "CHICK" -> new AnimalBehavior[]{
                    AnimalBehavior.COMPANION_WALK, AnimalBehavior.WANDER_EXPLORE, AnimalBehavior.STROLL_PASS
            };
            case "FOX" -> new AnimalBehavior[]{
                    AnimalBehavior.STROLL_PASS, AnimalBehavior.COMPANION_WALK, AnimalBehavior.LEAP_SCAMPER
            };
            case "HEDGEHOG" -> new AnimalBehavior[]{
                    AnimalBehavior.WANDER_EXPLORE, AnimalBehavior.STROLL_PASS
            };
            case "DUCK" -> new AnimalBehavior[]{
                    AnimalBehavior.COMPANION_WALK, AnimalBehavior.STROLL_PASS, AnimalBehavior.WANDER_EXPLORE
            };
            default -> new AnimalBehavior[]{
                    AnimalBehavior.STROLL_PASS, AnimalBehavior.COMPANION_WALK, AnimalBehavior.WANDER_EXPLORE
            };
        };

        if (pool.length == 1) return pool[0];
        // 직전 행동과 다른 패턴을 우선 선택해 반복감 해소
        int candidateCount = 0;
        for (AnimalBehavior b : pool) {
            if (b != lastBehavior) candidateCount++;
        }
        if (candidateCount == 0) {
            return pool[rng.nextInt(pool.length)];
        }
        int pick = rng.nextInt(candidateCount);
        for (AnimalBehavior b : pool) {
            if (b != lastBehavior) {
                if (pick == 0) return b;
                pick--;
            }
        }
        return pool[0];
    }

    /** 다음 장애물(구덩이·바위·나무상자)까지의 거리(dp) 계산. */
    static float nextObstacleGapDp(boolean firstSpawn, Random rng) {
        if (firstSpawn) {
            return FIRST_OBSTACLE_MIN_DP + rng.nextFloat() * FIRST_OBSTACLE_SPAN_DP;
        }
        return NEXT_OBSTACLE_MIN_DP + rng.nextFloat() * NEXT_OBSTACLE_SPAN_DP;
    }

    /** 구덩이(물웅덩이) 노출 빈도를 낮추고(약 18%, 연속 금지) 바위·나무상자를 주로 다양하게 선택. */
    static TrailObstacleKind pickObstacleKind(TrailObstacleKind lastKind, Random rng) {
        float roll = rng.nextFloat();
        if (lastKind != TrailObstacleKind.PIT && roll < 0.18f) {
            return TrailObstacleKind.PIT;
        }
        if (lastKind == TrailObstacleKind.BOULDER) {
            return rng.nextFloat() < 0.78f ? TrailObstacleKind.CRATE : TrailObstacleKind.BOULDER;
        }
        if (lastKind == TrailObstacleKind.CRATE) {
            return rng.nextFloat() < 0.78f ? TrailObstacleKind.BOULDER : TrailObstacleKind.CRATE;
        }
        return rng.nextBoolean() ? TrailObstacleKind.BOULDER : TrailObstacleKind.CRATE;
    }

    /** 유니크 새끼 강아지 이벤트 대기 시간(초): 10분(600초) ~ 20분(1200초). */
    static float nextUniquePuppyDelaySec(Random rng) {
        return UNIQUE_PUPPY_MIN_SEC + rng.nextFloat() * (UNIQUE_PUPPY_MAX_SEC - UNIQUE_PUPPY_MIN_SEC);
    }

    /** 장애물 중심으로부터 점프를 시작할 앞쪽 여유 거리(dp). 고양이 몸폭을 고려해 부딪히지 않게 충분히 앞에서 도약. */
    static float jumpTriggerDistanceDp(TrailObstacleKind kind, float widthDp) {
        float halfW = widthDp * 0.5f;
        return switch (kind) {
            case PIT -> halfW + 34f;
            case BOULDER -> halfW + 48f;
            case CRATE -> halfW + 46f;
        };
    }

    /**
     * 구덩이·바위·나무상자를 여유롭게 뛰어넘기 위한 도약 초기 수직 속도(dp/s) 계산.
     * 높은 바위/상자 위에서도 발끝과 충분한 공간이 남도록 정점 높이를 확보.
     */
    static float computeJumpTakeoffVelocityDp(TrailObstacleKind kind, float spanDp, float obstacleHeightDp) {
        float requiredApexDp = switch (kind) {
            case PIT -> Math.max(46f, spanDp * 0.85f);
            case BOULDER -> obstacleHeightDp + 28f;
            case CRATE -> obstacleHeightDp + 26f;
        };
        float vyForHeight = (float) Math.sqrt(2.0 * CAT_JUMP_GRAVITY_DP * requiredApexDp);
        return Math.max(185f, Math.min(245f, vyForHeight));
    }

    /**
     * 체공 시간(2 * vy / g) 동안 장애물 앞 도약 지점에서 반대편 착지 지점까지
     * 정확히 포물선을 그리며 가로지르는 점프 전용 수평 전진 속도(dp/s) 계산.
     */
    static float computeJumpHorizontalSpeedDp(TrailObstacleKind kind, float widthDp, float takeoffVyDp, float walkSpeedDp) {
        float flightTimeSec = Math.max(0.45f, (2.0f * takeoffVyDp) / CAT_JUMP_GRAVITY_DP);
        float totalJumpDistanceDp = jumpTriggerDistanceDp(kind, widthDp) * 2.0f;
        float requiredSpeedDp = totalJumpDistanceDp / flightTimeSec;
        return Math.max(walkSpeedDp * 2.1f, Math.min(155f, requiredSpeedDp));
    }

    /** 월별 차트 X축에 겹치지 않게 표시할 기준 날짜(1, 5, 10, 15, 20, 25, 말일) 배열 반환. */
    static int[] chartLandmarkDays(int daysInMonth) {
        int last = Math.max(1, daysInMonth);
        if (last <= 28) return new int[]{1, 5, 10, 15, 20, 25, last};
        return new int[]{1, 5, 10, 15, 20, 25, last};
    }

    /**
     * 구덩이 중심에서의 정규화 거리(d in [-1, 1])에 따른 완만한 옴폭 깊이(px) 계산.
     * 바닥까지 뚫리지 않고 부드러운 오목 곡선(parabolic bowl)을 형성.
     */
    static float shallowDipDepthPx(float normalizedDistFromCenter, float maxDepthPx) {
        float absD = Math.abs(normalizedDistFromCenter);
        if (absD >= 1f || maxDepthPx <= 0f) return 0f;
        float bowl = 1f - absD * absD;
        return maxDepthPx * bowl;
    }

    /** 현재 구역과 겹치지 않는 다음 맵 환경 구역 선택. */
    static MapZone pickNextZone(MapZone current, Random rng) {
        MapZone[] all = MapZone.values();
        if (current == null) return all[rng.nextInt(all.length)];
        int pick = rng.nextInt(all.length - 1);
        for (MapZone z : all) {
            if (z != current) {
                if (pick == 0) return z;
                pick--;
            }
        }
        return all[0];
    }

    /** 한 맵 구역이 이어지는 거리(dp): 약 16~25초마다 새로운 환경과 색감으로 자연스럽게 전환. */
    static float nextZoneLengthDp(Random rng) {
        return 540f + rng.nextFloat() * 300f;
    }

    /** 낮/밤 시간대에 어울리는 다음 날씨 이벤트 선택. */
    static WeatherKind pickNextWeather(WeatherKind current, boolean isNight, Random rng) {
        WeatherKind[] pool = isNight
                ? new WeatherKind[]{WeatherKind.CLEAR, WeatherKind.STARFALL, WeatherKind.BREEZE, WeatherKind.SUNSHOWER}
                : new WeatherKind[]{WeatherKind.CLEAR, WeatherKind.BREEZE, WeatherKind.SUNSHOWER};
        int count = 0;
        for (WeatherKind w : pool) {
            if (w != current) count++;
        }
        if (count == 0) return WeatherKind.CLEAR;
        int pick = rng.nextInt(count);
        for (WeatherKind w : pool) {
            if (w != current) {
                if (pick == 0) return w;
                pick--;
            }
        }
        return WeatherKind.CLEAR;
    }

    /**
     * 실시간 24시간(hour24) 기준 해·달 타원 궤도 좌표 계산 (GC 할당 0):
     * - 해: 06:00 왼쪽 산등성이(0.06w, 0.64h) 출몰 -> 12:00 정오 중앙(0.50w, 0.41h) -> 18:00 오른쪽 산등성이(0.94w, 0.64h) 몰입
     * - 달: 18:00 왼쪽 산등성이 출몰 -> 00:00 자정 중앙(0.50w, 0.41h) -> 06:00 오른쪽 산등성이 몰입
     * - 정점(0.41h)이 상단 HUD 글자 영역 아래에 위치하여 글자와 절대 겹치지 않음.
     * out[0..7] = {sunX, sunY, sunAlpha, moonX, moonY, moonAlpha, activeLightX, activeLightY}
     */
    static void computeCelestialOrbit(float hour24, boolean forceNightMoon, float width, float height, float[] out) {
        float hr = ((hour24 % 24f) + 24f) % 24f;
        float cx = width * 0.50f;
        float rx = width * 0.44f;
        float horizonY = height * 0.64f;
        float ry = height * 0.23f;

        // 해 진행도: 06:00(0.0) -> 12:00(0.5) -> 18:00(1.0)
        float sunP = (hr - 6.0f) / 12.0f;
        float sunAlpha = 0f;
        float sunX = cx - rx;
        float sunY = horizonY + ry * 0.4f;
        if (!forceNightMoon && sunP >= -0.08f && sunP <= 1.08f) {
            double theta = (1.0 - sunP) * Math.PI;
            sunX = cx + rx * (float) Math.cos(theta);
            sunY = horizonY - ry * (float) Math.sin(theta);
            float edge = Math.min(sunP + 0.08f, 1.08f - sunP);
            sunAlpha = Math.max(0f, Math.min(1f, edge / 0.14f));
        }

        // 달 진행도: 18:00(0.0) -> 00:00(0.5) -> 06:00(1.0)
        // 밤 테마 월드(달빛 호수·오로라 산맥)는 낮 시간에도 실시간으로 달이 타원 궤도를 이동하도록 12시간 주기 매핑!
        float moonHr = forceNightMoon ? (hr >= 18f ? (hr - 18f) : (hr < 6f ? (hr + 6f) : (hr - 6f)))
                : (hr >= 18f ? (hr - 18f) : (hr + 6f));
        float moonP = moonHr / 12.0f;
        float moonAlpha = 0f;
        float moonX = cx + rx;
        float moonY = horizonY + ry * 0.4f;
        if (forceNightMoon) {
            double theta = (1.0 - moonP) * Math.PI;
            moonX = cx + rx * (float) Math.cos(theta);
            moonY = horizonY - ry * (float) Math.sin(theta);
            moonAlpha = 1f;
        } else {
            // 17:00~18:00(출몰 직전) ~ 06:00~07:00(몰입 직후)까지 자연스럽게 해와 교차
            float signedMoonP = hr >= 17.0f ? (hr - 18.0f) / 12.0f
                    : (hr <= 7.0f ? (hr + 6.0f) / 12.0f : -1f);
            if (signedMoonP >= -0.08f && signedMoonP <= 1.08f) {
                double theta = (1.0 - signedMoonP) * Math.PI;
                moonX = cx + rx * (float) Math.cos(theta);
                moonY = horizonY - ry * (float) Math.sin(theta);
                float edge = Math.min(signedMoonP + 0.08f, 1.08f - signedMoonP);
                moonAlpha = Math.max(0f, Math.min(1f, edge / 0.14f));
            }
        }

        out[0] = sunX;
        out[1] = sunY;
        out[2] = sunAlpha;
        out[3] = moonX;
        out[4] = moonY;
        out[5] = moonAlpha;
        if (moonAlpha >= sunAlpha && moonAlpha > 0.05f) {
            out[6] = moonX;
            out[7] = moonY;
        } else {
            out[6] = sunX;
            out[7] = sunY;
        }
    }
}
