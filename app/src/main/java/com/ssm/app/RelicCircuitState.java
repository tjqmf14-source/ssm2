package com.ssm.app;

import android.content.Context;
import java.util.ArrayList;
import java.util.List;

final class RelicCircuitState {
    static final String PREFS = "relic_circuit_state";
    private static final List<String> DEFAULT = List.of("acorn_core", "storm_coil", "echo_bell");
    private RelicCircuitState() {}

    static List<String> slots(Context context) {
        var prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        List<String> out = new ArrayList<>();
        try (AdventureMomentsStore store = new AdventureMomentsStore(context)) {
            for (int i = 0; i < 3; i++) {
                String id = prefs.getString("slot_" + i, DEFAULT.get(i));
                out.add(store.unlocked(id) && !out.contains(id) ? id : "");
            }
        }
        return out;
    }

    static boolean equip(Context context, int slot, String id) {
        if (slot < 0 || slot > 2 || id == null) return false;
        try (AdventureMomentsStore store = new AdventureMomentsStore(context)) {
            if (!id.isEmpty() && !store.unlocked(id)) return false;
        }
        List<String> out = slots(context);
        int previous = id.isEmpty() ? -1 : out.indexOf(id);
        if (previous >= 0 && previous != slot) out.set(previous, out.get(slot));
        out.set(slot, id);
        var editor = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit();
        for (int i = 0; i < 3; i++) editor.putString("slot_" + i, out.get(i));
        editor.apply();
        return true;
    }
}
