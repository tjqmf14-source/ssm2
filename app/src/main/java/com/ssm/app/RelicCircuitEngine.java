package com.ssm.app;

import java.util.List;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

/** A finite circuit: derived hits cannot create another root run. */
final class RelicCircuitEngine {
    enum Event { HIT, CRITICAL, ACORN, LIGHTNING, FLAME, SHADE, HEAL }
    record Relic(String id, String name, String description, String item, boolean starter) {}
    record Proc(String relicId, Event event, float power, int color, String label) {}
    static final List<Relic> CATALOG = List.of(
            new Relic("acorn_core", "도토리 심장", "치명타 → 도토리 타격 (공격력 35%)", "식비", true),
            new Relic("storm_coil", "폭풍 코일", "도토리 → 번개 타격 (공격력 55%)", "구독", true),
            new Relic("echo_bell", "메아리 종", "번개로 처치 → 냥이 분신 소환 (공격력 65%)", "문화", true),
            new Relic("ember_charm", "불씨 부적", "도토리 → 불꽃 타격 (공격력 50%)", "주거", false),
            new Relic("life_leaf", "생명의 잎", "번개·불꽃 → 최대 HP의 6% 회복", "의료", false),
            new Relic("mirror_prism", "거울 프리즘", "도토리·불꽃 → 냥이 분신 소환 (공격력 65%)", "쇼핑", false));
    static final float COOLDOWN_SEC = 1.5f;

    private RelicCircuitEngine() {}
    static Relic find(String id) {
        for (Relic relic : CATALOG) if (relic.id().equals(id)) return relic;
        return null;
    }

    static final class Run {
        private final List<String> slots = new ArrayList<>();
        private int cursor;
        private Event current;

        Run(List<String> equipped, boolean critical) {
            Set<String> seen = new HashSet<>();
            if (equipped != null) {
                for (int i = 0; i < Math.min(3, equipped.size()); i++) {
                    String id = equipped.get(i);
                    if (find(id) != null && seen.add(id)) slots.add(id);
                }
            }
            current = critical ? Event.CRITICAL : Event.HIT;
        }

        Proc next(boolean previousKilled) {
            while (cursor < slots.size()) {
                String id = slots.get(cursor++);
                Proc effect = switch (id) {
                    case "acorn_core" -> current == Event.CRITICAL
                            ? new Proc(id, Event.ACORN, 0.35f, 0xffe6a84e, "도토리!") : null;
                    case "storm_coil" -> current == Event.ACORN
                            ? new Proc(id, Event.LIGHTNING, 0.55f, 0xff8fe3ff, "연쇄 번개!") : null;
                    case "echo_bell" -> current == Event.LIGHTNING && previousKilled
                            ? new Proc(id, Event.SHADE, 0.65f, 0xffc9a1ff, "분신 소환!") : null;
                    case "ember_charm" -> current == Event.ACORN
                            ? new Proc(id, Event.FLAME, 0.50f, 0xffff9a51, "불꽃 전환!") : null;
                    case "life_leaf" -> current == Event.LIGHTNING || current == Event.FLAME
                            ? new Proc(id, Event.HEAL, 0.06f, 0xff8cf0a4, "생명 회복!") : null;
                    case "mirror_prism" -> current == Event.ACORN || current == Event.FLAME
                            ? new Proc(id, Event.SHADE, 0.65f, 0xffc9a1ff, "거울 분신!") : null;
                    default -> null;
                };
                if (effect != null) {
                    current = effect.event();
                    return effect;
                }
            }
            return null;
        }
    }
}
