package com.ssm.app;

import java.util.List;
import java.util.Random;

/** Deterministic offline adventure, independent of UI and clocks. */
final class OfflineStoryEngine {
    record Scene(String title, String body, String item) {}
    record Story(String id, long startMs, long endMs, int minutes, String actor,
                 String world, List<Scene> scenes, int coins, int xp, String relicId) {}

    private OfflineStoryEngine() {}

    static Story generate(long startMs, long nowMs, int capMinutes, String actor,
                          String world, int collected) {
        if (startMs <= 0 || nowMs <= startMs) return null;
        int cap = Math.max(5, Math.min(28 * 60, capMinutes));
        int minutes = (int) Math.min(cap, (nowMs - startMs) / 60_000L);
        if (minutes < 5) return null;
        long end = startMs + minutes * 60_000L;
        Random rng = new Random(startMs ^ Long.rotateLeft(end, 17));
        int route = rng.nextInt(3);
        String friend = actor == null || actor.isBlank() ? "치즈냥이" : actor;
        String place = world == null || world.isBlank() ? "초록 숲" : world;
        String relic = collected < 0 || collected >= 3 ? ""
                : new String[]{"ember_charm", "life_leaf", "mirror_prism"}[collected];
        int coins = Math.min(60, Math.max(2, minutes / 8));
        int xp = Math.max(1, coins / 2);
        String[] discoveries = {"방앗간 뒤의 비밀 문", "강 건너의 작은 구조 요청", "캠프에 떨어진 별똥별"};
        String[] actions = {"도토리로 벽을 두드리자 숨겨진 문이 열렸어요!", "친구들이 나뭇가지를 엮어 다리를 완성했어요!", "잠든 숲에 빛이 내려앉고 땅속 보물함이 반짝였어요!"};
        List<Scene> scenes = List.of(
                new Scene("집사가 없는 사이에…", friend + "와 친구들이 " + place + "에서 작은 모험을 시작했어요.", "교통"),
                new Scene(discoveries[route], "평소에는 보이지 않던 흔적을 발견했어요. 친구들이 발자국을 따라갑니다.", "교육"),
                new Scene("친구들의 기발한 작전", actions[route], "생활"),
                new Scene(relic.isEmpty() ? "보물 상자 발견!" : "새로운 유물이 반짝!",
                        relic.isEmpty() ? "작은 상자 안에 모험 코인과 경험치가 담겨 있어요."
                                : RelicCircuitEngine.find(relic).name() + " 획득! 유물 회로에 장착해 새로운 연쇄를 만들어 보세요.", "문화"),
                new Scene("무사히 캠프 도착", minutes + "분의 모험 · 보물 +" + coins + "● · +" + xp + " XP", "기타"));
        return new Story("offline:" + startMs + ":" + end, startMs, end, minutes, friend,
                place, scenes, coins, xp, relic);
    }
}
