package com.ssm.app;

import android.content.Context;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class AdventureMomentsInstrumentedTest {
    private Context context;
    private static final long START = 1_800_000_000_000L;

    @Before public void resetOnlyQaData() {
        context = ApplicationProvider.getApplicationContext();
        assertEquals("Destructive tests must never target the personal app", "com.ssm.app.momentsqa", context.getPackageName());
        context.deleteDatabase(AdventureMomentsStore.DATABASE);
        context.deleteDatabase("ssm.db");
        context.getSharedPreferences(RelicCircuitState.PREFS, Context.MODE_PRIVATE).edit().clear().commit();
    }

    @Test public void pendingStorySurvivesRestartAndCannotBeOverwrittenOrCollectedTwice() {
        OfflineStoryEngine.Story first;
        try (var store = new AdventureMomentsStore(context)) {
            assertNull(store.onReturn(START, 480, "다람쥐", "숲"));
            store.markAway(START);
            first = store.onReturn(START + 3_600_000, 480, "다람쥐", "숲");
            assertNotNull(first);
        }
        try (var store = new AdventureMomentsStore(context)) {
            assertEquals(first, store.pending());
            store.markAway(START + 4_000_000);
            assertEquals(first, store.onReturn(START + 9_000_000, 480, "새 친구", "새 월드"));
            int before = SsmGameEngine.loadProfile(context).coinBalance();
            assertTrue(store.collect(first.id()));
            assertEquals(before + first.coins(), SsmGameEngine.loadProfile(context).coinBalance());
            assertFalse(store.collect(first.id()));
            assertNull(store.pending());
            assertEquals(1, store.history().size());
            assertTrue(store.unlocked("ember_charm"));
        }
    }

    @Test public void interruptedClaimRecoversRelicWithoutGrantingCoinsAgain() {
        try (var store = new AdventureMomentsStore(context)) {
            store.markAway(START);
            var story = store.onReturn(START + 600_000, 480, "냥이", "숲");
            assertNotNull(story);
            assertTrue(SsmGameEngine.grantReward(context, story.id(), "offline_story", story.xp(), story.coins(), "test").granted());
            int coins = SsmGameEngine.loadProfile(context).coinBalance();
            assertTrue(store.collect(story.id()));
            assertEquals(coins, SsmGameEngine.loadProfile(context).coinBalance());
            assertTrue(store.unlocked(story.relicId()));
        }
    }

    @Test public void slotsRejectLockedRelicsAndSwapWithoutDuplicates() {
        assertEquals(List.of("acorn_core", "storm_coil", "echo_bell"), RelicCircuitState.slots(context));
        assertFalse(RelicCircuitState.equip(context, 0, "life_leaf"));
        assertFalse(RelicCircuitState.equip(context, -1, "acorn_core"));
        assertTrue(RelicCircuitState.equip(context, 0, "storm_coil"));
        assertEquals(List.of("storm_coil", "acorn_core", "echo_bell"), RelicCircuitState.slots(context));
        assertTrue(RelicCircuitState.equip(context, 1, ""));
        assertEquals("", RelicCircuitState.slots(context).get(1));
    }

    @Test public void canvasCircuitKeepsTargetDomainAndDoesNotRetriggerDuringCooldown() {
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            try {
                MountainSceneView view = battleView();
                Object[] enemies = (Object[]) field(view, "defEnemies");
                enemy(enemies[0], false, 10_000, 50f);
                enemy(enemies[1], true, 10_000, 60f);
                hit(view, enemies[0], 1, true);
                tick(view, .2f); tick(view, .25f);
                int hp = (int) field(enemies[0], "hp");
                assertTrue(hp < 9_999);
                assertEquals(10_000, field(enemies[1], "hp"));
                assertNull(field(view, "relicRun"));
                hit(view, enemies[0], 1, true);
                assertNull("Another root cannot start inside 1.5 seconds", field(view, "relicRun"));
                assertEquals(hp - 1, field(enemies[0], "hp"));
            } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
        });
    }

    @Test public void shadeWaitsForSameDomainHitsOnceAndStageChangeCancelsPendingEffects() {
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            try {
                MountainSceneView view = battleView();
                Object[] enemies = (Object[]) field(view, "defEnemies");
                var snapshot = (IdleDefenseEngine.CombatSnapshot) field(view, "combatSnap");
                int base = Math.max(1, Math.round(snapshot.catAttack()));
                int hp = 1 + Math.max(1, Math.round(base * .35f)) + Math.max(1, Math.round(base * .55f));
                enemy(enemies[0], false, hp, 50f);
                enemy(enemies[1], true, 10_000, 60f);
                hit(view, enemies[0], 1, true);
                tick(view, .2f); tick(view, .25f); tick(view, .25f); tick(view, .2f);
                assertTrue((float) field(view, "relicShadeTimer") > 0f);
                assertEquals(10_000, field(enemies[1], "hp"));
                enemy(enemies[2], false, 10_000, 70f);
                tick(view, .1f);
                int after = (int) field(enemies[2], "hp");
                assertTrue(after < 10_000);
                tick(view, .2f);
                assertEquals(after, field(enemies[2], "hp"));
                var changed = MountainSceneView.class.getDeclaredMethod("onStageWorldChanged", SsmGameEngine.WorldDef.class);
                changed.setAccessible(true); changed.invoke(view, SsmGameEngine.WORLDS.get(1));
                assertEquals(0f, (float) field(view, "relicShadeTimer"), 0f);
                assertNull(field(view, "relicRun"));
            } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
        });
    }

    private MountainSceneView battleView() throws ReflectiveOperationException {
        MountainSceneView view = new MountainSceneView(context);
        set(view, "world", SsmGameEngine.WORLDS.get(0));
        set(view, "profile", SsmGameEngine.loadProfile(context));
        view.refreshCombatState();
        return view;
    }

    private static Object field(Object object, String name) throws ReflectiveOperationException {
        var f = object.getClass().getDeclaredField(name); f.setAccessible(true); return f.get(object);
    }
    private static void set(Object object, String name, Object value) throws ReflectiveOperationException {
        var f = object.getClass().getDeclaredField(name); f.setAccessible(true); f.set(object, value);
    }
    private static void enemy(Object enemy, boolean aerial, int hp, float x) throws ReflectiveOperationException {
        set(enemy, "active", true); set(enemy, "aerial", aerial); set(enemy, "hp", hp);
        set(enemy, "maxHp", hp); set(enemy, "worldX", x);
    }
    private static void hit(MountainSceneView view, Object enemy, int damage, boolean critical) throws ReflectiveOperationException {
        var m = MountainSceneView.class.getDeclaredMethod("applyDamageToEnemy", enemy.getClass(), int.class, boolean.class, float.class, int.class);
        m.setAccessible(true); m.invoke(view, enemy, damage, critical, 0f, 0);
    }
    private static void tick(MountainSceneView view, float dt) throws ReflectiveOperationException {
        var m = MountainSceneView.class.getDeclaredMethod("stepRelicCircuit", float.class);
        m.setAccessible(true); m.invoke(view, dt);
    }

    @Test public void replayAndCircuitDialogsRenderOnDevice() throws Exception {
        try (var scenario = androidx.test.core.app.ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                try {
                    for (var relic : RelicCircuitEngine.CATALOG) {
                        var icon = PixelCatSprites.relicPixelIcon(relic.id());
                        assertEquals(14, icon.getWidth()); assertEquals(14, icon.getHeight());
                    }
                    var ui = (LedgerUi) field(activity, "ui");
                    var dialogs = (PrivateDialogs) field(activity, "privateDialogs");
                    var story = OfflineStoryEngine.generate(START, START + 3_600_000, 480, "치즈냥이", "초록 숲", 0);
                    AdventureMomentsDialogs.showReplay(activity, ui, dialogs, story, true, false, () -> {});
                } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
            });
            var instrumentation = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation();
            instrumentation.waitForIdleSync();
            capture("moments-replay.png");
            tapText("끝 장면");
            tapText("닫기");
            scenario.onActivity(activity -> {
                try {
                    AdventureMomentsDialogs.showCircuit(activity, (LedgerUi) field(activity, "ui"),
                            (PrivateDialogs) field(activity, "privateDialogs"), () -> {});
                } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
            });
            instrumentation.waitForIdleSync();
            capture("moments-circuit.png");
            tapText("전투 복귀");
        }
    }

    private void capture(String filename) throws java.io.IOException {
        // waitForIdleSync does not wait for the window compositor's dialog transition.
        android.os.SystemClock.sleep(450);
        var automation = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().getUiAutomation();
        var screenshot = automation.takeScreenshot();
        assertNotNull(screenshot);
        try (var out = new java.io.FileOutputStream(new java.io.File(context.getExternalFilesDir(null), filename))) {
            screenshot.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out);
        }
        screenshot.recycle();
    }

    private static void tapText(String text) {
        var automation = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().getUiAutomation();
        long limit = android.os.SystemClock.uptimeMillis() + 5_000;
        while (android.os.SystemClock.uptimeMillis() < limit) {
            var root = automation.getRootInActiveWindow();
            if (root != null) for (var node : root.findAccessibilityNodeInfosByText(text)) {
                if (text.contentEquals(node.getText() == null ? "" : node.getText()) && node.isVisibleToUser()) {
                    assertTrue(node.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK));
                    return;
                }
            }
            android.os.SystemClock.sleep(100);
        }
        fail("Missing dialog button: " + text);
    }
}
