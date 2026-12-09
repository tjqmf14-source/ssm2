package com.ssm.app;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 3슬롯 RPG 유물 장착 · Lv.1~10 강화 · 제작 해금 · 추천 프리셋 저장소. */
final class RelicCircuitState {
    static final String PREFS = "relic_circuit_state";
    private static final List<String> DEFAULT = List.of("claw_sigil", "storm_coil", "echo_bell");

    private RelicCircuitState() {}

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static boolean isUnlocked(Context context, String id) {
        if (context == null || id == null || id.isEmpty()) return false;
        RelicCircuitEngine.Relic r = RelicCircuitEngine.find(id);
        if (r == null) return false;
        if (r.starter()) return true;
        if (prefs(context).getBoolean("forged_" + id, false)) return true;
        try (AdventureMomentsStore store = new AdventureMomentsStore(context)) {
            return store.unlocked(id);
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    static boolean forgeUnlock(Context context, String id) {
        if (context == null || id == null || isUnlocked(context, id)) return false;
        RelicCircuitEngine.Relic r = RelicCircuitEngine.find(id);
        if (r == null || r.forgeCost() <= 0) return false;
        if (!SsmGameEngine.spendCoins(context, r.forgeCost())) return false;
        prefs(context).edit().putBoolean("forged_" + id, true).apply();
        return true;
    }

    static int level(Context context, String id) {
        if (context == null || id == null || id.isEmpty()) return 1;
        return Math.max(1, Math.min(RelicCircuitEngine.MAX_RELIC_LEVEL, prefs(context).getInt("lv_" + id, 1)));
    }

    static Map<String, Integer> allLevels(Context context) {
        Map<String, Integer> map = new LinkedHashMap<>();
        if (context == null) return map;
        SharedPreferences p = prefs(context);
        for (RelicCircuitEngine.Relic r : RelicCircuitEngine.CATALOG) {
            map.put(r.id(), Math.max(1, Math.min(RelicCircuitEngine.MAX_RELIC_LEVEL, p.getInt("lv_" + r.id(), 1))));
        }
        return map;
    }

    static boolean upgradeRelic(Context context, String id) {
        if (context == null || !isUnlocked(context, id)) return false;
        RelicCircuitEngine.Relic r = RelicCircuitEngine.find(id);
        if (r == null) return false;
        int cur = level(context, id);
        if (cur >= RelicCircuitEngine.MAX_RELIC_LEVEL) return false;
        int cost = RelicCircuitEngine.upgradeCost(r, cur);
        if (cost <= 0 || !SsmGameEngine.spendCoins(context, cost)) return false;
        prefs(context).edit().putInt("lv_" + id, cur + 1).apply();
        return true;
    }

    static List<String> slots(Context context) {
        List<String> out = new ArrayList<>();
        if (context == null) {
            out.add(""); out.add(""); out.add("");
            return out;
        }
        SharedPreferences p = prefs(context);
        for (int i = 0; i < 3; i++) {
            String id = p.getString("slot_" + i, DEFAULT.get(i));
            out.add(isUnlocked(context, id) && !out.contains(id) ? id : "");
        }
        return out;
    }

    static boolean equip(Context context, int slot, String id) {
        if (context == null || slot < 0 || slot > 2 || id == null) return false;
        if (!id.isEmpty() && !isUnlocked(context, id)) return false;
        List<String> out = slots(context);
        int previous = id.isEmpty() ? -1 : out.indexOf(id);
        if (previous >= 0 && previous != slot) out.set(previous, out.get(slot));
        out.set(slot, id);
        SharedPreferences.Editor editor = prefs(context).edit();
        for (int i = 0; i < 3; i++) editor.putString("slot_" + i, out.get(i));
        editor.apply();
        return true;
    }

    /** 원탭 추천 회로 프리셋 적용 (0: 발톱·번개·분신, 1: 도토리·불꽃/서리·회복/별빛). */
    static boolean applyRecommendedPreset(Context context, int mode) {
        if (context == null) return false;
        List<String> chosen;
        if (mode == 0) {
            chosen = List.of("claw_sigil", "storm_coil", "echo_bell");
        } else if (mode == 1) {
            String mid = isUnlocked(context, "ember_charm") ? "ember_charm"
                    : (isUnlocked(context, "frost_amulet") ? "frost_amulet" : "storm_coil");
            String fin = isUnlocked(context, "life_leaf") ? "life_leaf"
                    : (isUnlocked(context, "star_compass") ? "star_compass" : "echo_bell");
            chosen = List.of("acorn_core", mid, fin);
        } else {
            String mid = isUnlocked(context, "frost_amulet") ? "frost_amulet" : "storm_coil";
            String fin = isUnlocked(context, "star_compass") ? "star_compass"
                    : (isUnlocked(context, "mirror_prism") ? "mirror_prism" : "echo_bell");
            chosen = List.of("claw_sigil", mid, fin);
        }
        SharedPreferences.Editor ed = prefs(context).edit();
        for (int i = 0; i < 3; i++) {
            String id = chosen.get(i);
            ed.putString("slot_" + i, isUnlocked(context, id) ? id : "");
        }
        ed.apply();
        return true;
    }

    static RelicCircuitEngine.ResonanceSummary evaluate(Context context) {
        if (context == null) return RelicCircuitEngine.evaluateCircuit(List.of(), Map.of());
        return RelicCircuitEngine.evaluateCircuit(slots(context), allLevels(context));
    }
}
