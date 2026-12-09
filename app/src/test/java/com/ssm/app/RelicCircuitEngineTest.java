package com.ssm.app;

import org.junit.Test;
import java.util.List;
import static org.junit.Assert.*;

public class RelicCircuitEngineTest {
    @Test public void starterCircuitRequiresCriticalAndLightningKillForShade() {
        var r = new RelicCircuitEngine.Run(List.of("acorn_core", "storm_coil", "echo_bell"), true);
        assertEquals(RelicCircuitEngine.Event.ACORN, r.next(false).event());
        assertEquals(RelicCircuitEngine.Event.LIGHTNING, r.next(false).event());
        assertNull(r.next(false));
        var kill = new RelicCircuitEngine.Run(List.of("acorn_core", "storm_coil", "echo_bell"), true);
        kill.next(false); kill.next(false);
        assertEquals(RelicCircuitEngine.Event.SHADE, kill.next(true).event());
        assertNull(kill.next(true));
        assertNull(new RelicCircuitEngine.Run(List.of("acorn_core"), false).next(false));
    }

    @Test public void slotOrderChangesTheChainAndInvalidInputsCannotLoop() {
        var reversed = new RelicCircuitEngine.Run(List.of("storm_coil", "acorn_core", "echo_bell"), true);
        assertEquals(RelicCircuitEngine.Event.ACORN, reversed.next(false).event());
        assertNull(reversed.next(true));
        var malformed = new RelicCircuitEngine.Run(java.util.Arrays.asList(null, "unknown", "acorn_core", "acorn_core", "storm_coil"), true);
        int effects = 0;
        while (malformed.next(true) != null && effects < 20) effects++;
        assertTrue(effects <= 3);
        assertNull(new RelicCircuitEngine.Run(null, true).next(true));
    }

    @Test public void alternativeCircuitCanConvertAcornsIntoFlameAndHealing() {
        var r = new RelicCircuitEngine.Run(List.of("acorn_core", "ember_charm", "life_leaf"), true);
        assertEquals(RelicCircuitEngine.Event.ACORN, r.next(false).event());
        assertEquals(RelicCircuitEngine.Event.FLAME, r.next(false).event());
        assertEquals(RelicCircuitEngine.Event.HEAL, r.next(false).event());
        assertNull(r.next(true));
    }
}
