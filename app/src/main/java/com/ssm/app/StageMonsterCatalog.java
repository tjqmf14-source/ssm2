package com.ssm.app;

import java.util.List;
import java.util.ArrayList;

/** Enemy identities and wave rules, independent of sprite rendering. */
final class StageMonsterCatalog {
    record Mob(String id, String name, int variant, boolean aerial,
               float hpMultiplier, float damageMultiplier, float speedMultiplier) {}
    record MidBoss(String name, boolean aerial) {}
    private static final String[][] NAMES = {
            {"꿀떡 미믹", "뼈다귀 도둑쥐", "가마솥 임프"},
            {"뿌리 기어벌레", "가시멧돼지", "등불 나방"},
            {"종이 낭인", "꽃잎 여우", "도깨비 가면불"},
            {"포자 꼬마", "버섯 갑각게", "독안개 외눈"},
            {"절벽 뿔염소", "현무암 기사", "폭풍 하피"},
            {"녹슨 전갈", "태엽 사냥개", "단풍 가고일"},
            {"산호 아귀", "심연 문어", "유령 등불해파리"},
            {"얼음 천산갑", "서리 송곳니", "눈보라 올빼미"},
            {"구름 거신병", "광륜 파수병", "별비늘 와이번"},
            {"공허의 아귀", "흑요석 켄타우로스", "일식의 사신"}
    };
    private static final String[] MID_NAMES = {"도살자 붉은엄니", "뿌리뿔 수호자", "청동 방울도깨비", "기생 사마귀",
            "외눈 암석대장", "황동 시계전갈", "심해 등불기사", "빙하 바다코끼리", "태양날개 그리핀", "공허 키메라"};
    private static final List<List<Mob>> ROSTERS = buildRosters();

    private static List<List<Mob>> buildRosters() {
        List<List<Mob>> stages = new ArrayList<>();
        for (int stage = 0; stage < NAMES.length; stage++) {
            stages.add(List.of(
                    new Mob("stage_" + stage + "_0", NAMES[stage][0], 0, false, 1f, 1f, 1f),
                    new Mob("stage_" + stage + "_1", NAMES[stage][1], 1, false, 1.40f, 1.18f, .82f),
                    new Mob("stage_" + stage + "_2", NAMES[stage][2], 2, stage > 0, .86f, 1.12f, 1.24f)));
        }
        return List.copyOf(stages);
    }
    private StageMonsterCatalog() {}
    static List<Mob> mobs(int stage) { return ROSTERS.get(Math.max(0, Math.min(9, stage))); }
    static Mob choose(int stage, int wave, int roll) {
        int variety = wave <= 2 ? 1 : (wave < 6 ? 2 : 3);
        return mobs(stage).get(Math.floorMod(roll, variety));
    }
    static MidBoss midBoss(int stage) {
        int clamped = Math.max(0, Math.min(9, stage));
        return new MidBoss(MID_NAMES[clamped], clamped == 8);
    }
    static int waveTarget(int wave) { return wave == 5 || wave >= 10 ? 1 : 4; }
}
