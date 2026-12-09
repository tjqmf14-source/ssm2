package com.ssm.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.media.ToneGenerator;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 24시간 어드벤처 발견 도감(동물 10종 · 구역 5종 · 희귀 현상 6종),
 * 길 위 보물 일일 코인 적립(일 최대 +10코인), 그리고 선택형 8비트 효과음(기본 OFF) 관리.
 */
final class AdventureDex {
    private static final String PREFS = "adventure_dex";
    private static final String KEY_DISCOVERED = "discovered_ids";
    private static final String KEY_TREASURE_DATE = "treasure_date";
    private static final String KEY_TREASURE_COUNT = "treasure_count";
    private static final String KEY_DEFENSE_DATE = "defense_date";
    private static final String KEY_DEFENSE_COUNT = "defense_count";
    private static final String KEY_PIGGY_DATE = "piggy_date";
    private static final String KEY_PIGGY_COUNT = "piggy_count";
    static final int DAILY_TREASURE_COIN_CAP = 6;
    static final int DAILY_DEFENSE_CAP = 6;
    static final int DAILY_PIGGY_CAP = 4;

    record Entry(String id, String label, String group) {}

    static final List<Entry> CATALOG = List.of(
            // 동물 친구 (기본 레거시 키 보존)
            new Entry("ani_BUNNY", "하얀 토끼", "동물"),
            new Entry("ani_BIRD", "파랑새", "동물"),
            new Entry("ani_SQUIRREL", "다람쥐", "동물"),
            new Entry("ani_CHICK", "아기 병아리", "동물"),
            new Entry("ani_FOX", "아기 여우", "동물"),
            new Entry("ani_HEDGEHOG", "고슴도치", "동물"),
            new Entry("ani_FROG", "청개구리", "동물"),
            new Entry("ani_DUCK", "들판 오리", "동물"),
            new Entry("ani_OWL", "밤 부엉이", "동물"),
            new Entry("ani_PUPPY", "유니크 강아지", "동물"),
            // 탐험 구역 (16종으로 대폭 확장!)
            new Entry("zone_FLOWER_MEADOW", "초원 꽃밭", "구역"),
            new Entry("zone_DEEP_WOODLAND", "울창한 숲길", "구역"),
            new Entry("zone_STREAM_CROSSING", "시냇가 나무다리", "구역"),
            new Entry("zone_COZY_VILLAGE", "아늑한 마을", "구역"),
            new Entry("zone_ANCIENT_RUINS", "고대 이끼 유적", "구역"),
            new Entry("zone_GOLDEN_MUSHROOM", "황금 버섯 군락", "구역"),
            new Entry("zone_SAKURA_TUNNEL", "벚꽃 바람 터널", "구역"),
            new Entry("zone_ACORN_VAULT", "안개 도토리 창고", "구역"),
            new Entry("zone_STAR_WATERFALL", "별똥별 폭포", "구역"),
            new Entry("zone_CAT_SHRINE", "고양이 석상 신전", "구역"),
            new Entry("zone_MOON_ONSEN", "달빛 노천 온천", "구역"),
            new Entry("zone_CRYSTAL_CAVE", "빙하 수정 동굴", "구역"),
            new Entry("zone_CLOUD_DECK", "구름 위 전망대", "구역"),
            new Entry("zone_PIGGY_RUINS", "고대 저금통 유적", "구역"),
            new Entry("zone_RAINBOW_BRIDGE", "무지개 아치 다리", "구역"),
            new Entry("zone_AURORA_ALTAR", "오로라 정상 제단", "구역"),
            // 희귀 현상 & 가계부 이벤트 (24종으로 대폭 확장!)
            new Entry("wonder_DOUBLE_RAINBOW", "쌍무지개", "현상"),
            new Entry("wonder_WISH_LANTERN", "소원 풍등", "현상"),
            new Entry("wonder_FIREFLY_SWARM", "반딧불이 군무", "현상"),
            new Entry("wonder_MINI_AURORA", "미니 오로라", "현상"),
            new Entry("wonder_CAT_CLOUD", "고양이 구름", "현상"),
            new Entry("wonder_REST_NAP", "10초 꿀잠", "현상"),
            new Entry("wonder_TEMPTATION_DEFEND", "유혹 상인 격퇴", "현상"),
            new Entry("wonder_PIGGY_BUDDY", "황금 돼지저금통", "현상"),
            new Entry("wonder_RECEIPT_DROP", "영수증 낙하산", "현상"),
            new Entry("wonder_METEOR_SHOWER", "유성우 밤하늘", "현상"),
            new Entry("wonder_GOLD_BUTTERFLIES", "황금 나비 떼", "현상"),
            new Entry("wonder_CHEESE_FULLMOON", "치즈 보름달", "현상"),
            new Entry("wonder_ZERO_SPEND_MIRACLE", "무지출 기적의 날", "현상"),
            new Entry("wonder_MYTHIC_APPEAR", "4대 전설 성수 강림", "현상"),
            new Entry("wonder_MEGA_ROCKET", "메가 로켓 피버", "현상"),
            new Entry("wonder_RAID_VICTORY", "10초 레이드 격퇴", "현상"),
            new Entry("wonder_EGG_HATCH", "신비의 알 부화", "현상"),
            new Entry("wonder_GACHA_LEGEND", "황금 캡슐 대박", "현상"),
            new Entry("wonder_ACORN_BOOM", "도토리 주식 익절", "현상"),
            new Entry("wonder_GOURMET_BUFF", "캠프파이어 미식 버프", "현상"),
            new Entry("wonder_ISLAND_RETURN", "비밀섬 보물 귀환", "현상"),
            new Entry("wonder_BIG_CATCH", "달빛 호수 월척", "현상"),
            new Entry("wonder_IDLE_HARVEST", "방치 마을 대풍년", "현상"),
            new Entry("wonder_JUMP_COMBO_5", "점프 5콤보 신기록", "현상")
    );

    private static ToneGenerator toneGenerator;

    private AdventureDex() {}

    static Set<String> discoveredIds(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        Set<String> saved = prefs.getStringSet(KEY_DISCOVERED, null);
        return saved == null ? new LinkedHashSet<>() : new LinkedHashSet<>(saved);
    }

    /** 최초 발견 시 도감에 기록하고 보너스 보상(+6 XP · +3 코인)을 1회 멱등 지급. */
    static boolean recordDiscovery(Context context, String id) {
        if (context == null || id == null || id.isBlank()) return false;
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        Set<String> set = discoveredIds(context);
        if (!set.add(id)) return false;
        prefs.edit().putStringSet(KEY_DISCOVERED, set).apply();
        SsmGameEngine.grantReward(context, "dex_first:" + id, "dex_discovery", 6, 3, LocalDate.now().toString());
        return true;
    }

    /** 길 위 보물 획득 시 하루 최대 6코인까지 실제 코인 적립 (+1 코인, +1 XP). */
    static boolean claimTrailTreasureCoin(Context context) {
        if (context == null) return false;
        String today = LocalDate.now().toString();
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String savedDate = prefs.getString(KEY_TREASURE_DATE, "");
        int count = today.equals(savedDate) ? prefs.getInt(KEY_TREASURE_COUNT, 0) : 0;
        if (count >= DAILY_TREASURE_COIN_CAP) return false;
        int next = count + 1;
        prefs.edit().putString(KEY_TREASURE_DATE, today).putInt(KEY_TREASURE_COUNT, next).apply();
        SsmGameEngine.GrantResult res = SsmGameEngine.grantReward(
                context, "trail_treasure:" + today + ":" + next, "trail_treasure", 1, 1, today);
        return res.granted();
    }

    /** ③ 충동구매 유혹 상인 격퇴 시 절약 보상 지급 (일 최대 6회, +2 코인 · +3 XP). */
    static boolean claimTemptationDefense(Context context) {
        if (context == null) return false;
        String today = LocalDate.now().toString();
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String savedDate = prefs.getString(KEY_DEFENSE_DATE, "");
        int count = today.equals(savedDate) ? prefs.getInt(KEY_DEFENSE_COUNT, 0) : 0;
        if (count >= DAILY_DEFENSE_CAP) return false;
        int next = count + 1;
        prefs.edit().putString(KEY_DEFENSE_DATE, today).putInt(KEY_DEFENSE_COUNT, next).apply();
        SsmGameEngine.GrantResult res = SsmGameEngine.grantReward(
                context, "temptation_defend:" + today + ":" + next, "temptation_defend", 3, 2, today);
        return res.granted();
    }

    /** ② 황금 돼지저금통 동행 절약 코인 적립 (일 최대 4회, +1 코인 · +1 XP). */
    static boolean claimPiggyBonusCoin(Context context) {
        if (context == null) return false;
        String today = LocalDate.now().toString();
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String savedDate = prefs.getString(KEY_PIGGY_DATE, "");
        int count = today.equals(savedDate) ? prefs.getInt(KEY_PIGGY_COUNT, 0) : 0;
        if (count >= DAILY_PIGGY_CAP) return false;
        int next = count + 1;
        prefs.edit().putString(KEY_PIGGY_DATE, today).putInt(KEY_PIGGY_COUNT, next).apply();
        SsmGameEngine.GrantResult res = SsmGameEngine.grantReward(
                context, "piggy_bonus:" + today + ":" + next, "piggy_bonus", 1, 1, today);
        return res.granted();
    }

    static boolean isSoundEnabled(Context context) {
        return context != null && context.getSharedPreferences("visual_preferences", Context.MODE_PRIVATE)
                .getBoolean("sound_enabled", false);
    }

    static void playSfx(Context context, String kind) {
        if (!isSoundEnabled(context)) return;
        try {
            if (toneGenerator == null) {
                toneGenerator = new ToneGenerator(AudioManager.STREAM_MUSIC, 32);
            }
            int tone = switch (kind) {
                case "jump" -> ToneGenerator.TONE_PROP_BEEP;
                case "treasure" -> ToneGenerator.TONE_PROP_ACK;
                case "bark" -> ToneGenerator.TONE_PROP_BEEP2;
                default -> ToneGenerator.TONE_PROP_PROMPT;
            };
            toneGenerator.startTone(tone, 65);
        } catch (RuntimeException ignored) {
            // 오디오 장치 불가 환경에서는 조용히 무시
        }
    }
}
