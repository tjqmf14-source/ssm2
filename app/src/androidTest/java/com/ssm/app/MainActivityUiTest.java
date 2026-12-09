package com.ssm.app;

import android.app.UiAutomation;
import android.content.Context;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityNodeInfo;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.function.Predicate;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class MainActivityUiTest {
    private UiAutomation automation;

    @Before public void prepareTransaction() {
        Context context = ApplicationProvider.getApplicationContext();
        context.deleteDatabase("ssm.db");
        context.getSharedPreferences("visual_preferences", Context.MODE_PRIVATE)
                .edit().putBoolean("welcome_seen", true).putBoolean("app_lock", false).putBoolean("hide_amounts", false).commit();
        new TransactionRepository(context).createManual(
                12_000L, Transaction.TYPE_EXPENSE, "UI 테스트 상점", "식비", "페이코",
                LocalDate.now().withDayOfMonth(1).atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli());
        automation = InstrumentationRegistry.getInstrumentation().getUiAutomation();
    }

    @Test public void welcomeAutomaticallyOpensLedgerAfterThreeSeconds() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> assertNotNull(activity.findViewById(R.id.welcome_continue)));
            SystemClock.sleep(800L);
            scenario.onActivity(activity -> assertNotNull(activity.findViewById(R.id.welcome_continue)));
            SystemClock.sleep(2_400L);
            scenario.onActivity(activity -> assertTrue(activity.findViewById(R.id.welcome_continue) == null));
            visible("이번 달 순소비");
            scenario.recreate();
            visible("이번 달 순소비");
        }
    }

    @Test public void welcomeTimerPausesWhileAppIsInBackground() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            visible("가계부 열기");
            scenario.moveToState(androidx.lifecycle.Lifecycle.State.CREATED);
            SystemClock.sleep(3_300L);
            scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED);
            visible("가계부 열기");
            SystemClock.sleep(3_200L);
            visible("이번 달 순소비");
        }
    }

    @Test public void selectingAWeekUpdatesAnalysisAndDrillsIntoMatchingTransactions() {
        try (ActivityScenario<MainActivity> ignored = ActivityScenario.launch(MainActivity.class)) {
            visible("홈");
            tap("분석");
            tap("1일부터 7일까지 지출 12,000원");
            visible("1–7일 지출");
            tap("식비 · 1건");
            visible("식비 · 1–7일");
            visible("UI 테스트 상점");
        }
    }

    @Test public void detailLeadsToEditAndPreservesPaymentMethod() {
        try (ActivityScenario<MainActivity> ignored = ActivityScenario.launch(MainActivity.class)) {
            visible("홈");
            tap("거래");
            tap("UI 테스트 상점");
            visible("거래 상세");
            visible("페이코");
            tap("수정");

            visible("거래 수정");
            assertEquals("12000", byHint("금액").getText().toString());
            assertEquals("UI 테스트 상점", byHint("사용처 / 보낸 사람").getText().toString());
            Predicate<AccessibilityNodeInfo> time = node -> string(node.getText()).startsWith("거래 시간 · ");
            if (find(automation.getRootInActiveWindow(), time) == null) {
                AccessibilityNodeInfo scroll = await(AccessibilityNodeInfo::isScrollable, "편집 화면 스크롤");
                scroll.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD);
            }
            await(time, "거래 시간");
            tap("저장");
            visible("거래");
            tap("UI 테스트 상점");
            visible("페이코");
        }
    }

    @Test public void filtersTransactionsAndKeepsAnalysisAndSettingsReachable() {
        try (ActivityScenario<MainActivity> ignored = ActivityScenario.launch(MainActivity.class)) {
            visible("홈");
            tap("거래");
            replaceText("가맹점, 분류, 결제수단 검색", "찾을 수 없는 가맹점");
            visible("검색 조건에 맞는 거래가 없어요");
            replaceText("가맹점, 분류, 결제수단 검색", "UI 테스트");
            visible("UI 테스트 상점");
            tap("입금");
            visible("검색 조건에 맞는 거래가 없어요");

            tap("분석");
            visible("주간 지출");
            tap("설정");
            visible("알림 접근 설정");
        }
    }

    @Test public void backgroundingProtectedLedgerClosesSensitiveDialogs() {
        Context context = ApplicationProvider.getApplicationContext();
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            visible("홈");
            tap("거래");
            tap("UI 테스트 상점");
            visible("거래 상세");
            context.getSharedPreferences("visual_preferences", Context.MODE_PRIVATE)
                    .edit().putBoolean("app_lock", true).commit();
            scenario.moveToState(androidx.lifecycle.Lifecycle.State.CREATED);
            context.getSharedPreferences("visual_preferences", Context.MODE_PRIVATE)
                    .edit().putBoolean("app_lock", false).commit();
            scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED);
            assertTrue(find(automation.getRootInActiveWindow(),
                    item -> "거래 상세".equals(string(item.getText()))) == null);
            visible("거래");
        }
    }

    @Test public void savingWhileSyncLockIsBusyKeepsTheScreenResponsive() throws Exception {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            visible("홈");
            tap("거래");
            tap("UI 테스트 상점");
            tap("수정");
            java.util.concurrent.CountDownLatch locked = new java.util.concurrent.CountDownLatch(1);
            Thread sync = new Thread(() -> {
                synchronized (TransactionRepository.SYNC_LOCK) {
                    locked.countDown();
                    SystemClock.sleep(2_500L);
                }
            });
            sync.start();
            assertTrue(locked.await(2, java.util.concurrent.TimeUnit.SECONDS));
            long began = SystemClock.uptimeMillis();
            tap("저장");
            scenario.onActivity(activity -> assertTrue(!activity.isFinishing()));
            assertTrue("Saving must not wait on the UI thread for sync", SystemClock.uptimeMillis() - began < 1_500L);
            sync.join();
        }
    }

    private AccessibilityNodeInfo byHint(String hint) {
        return await(node -> hint.equals(string(node.getHintText())), hint);
    }

    private void replaceText(String hint, String value) {
        Bundle args = new Bundle();
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, value);
        assertTrue(byHint(hint).performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args));
    }

    private void tap(String label) {
        AccessibilityNodeInfo node = find(automation.getRootInActiveWindow(),
                item -> label.equals(string(item.getText())) || label.equals(string(item.getContentDescription())));
        for (int i = 0; node == null && i < 8; i++) {
            AccessibilityNodeInfo scroll = find(automation.getRootInActiveWindow(), AccessibilityNodeInfo::isScrollable);
            if (scroll == null || !scroll.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)) break;
            SystemClock.sleep(180);
            node = find(automation.getRootInActiveWindow(),
                    item -> label.equals(string(item.getText())) || label.equals(string(item.getContentDescription())));
        }
        if (node == null) node = visible(label);
        while (node != null && !node.isClickable()) node = node.getParent();
        assertNotNull("Clickable control: " + label, node);
        assertTrue(node.performAction(AccessibilityNodeInfo.ACTION_CLICK));
    }

    private AccessibilityNodeInfo visible(String label) {
        return await(node -> label.equals(string(node.getText())) || label.equals(string(node.getContentDescription())), label);
    }

    private AccessibilityNodeInfo await(Predicate<AccessibilityNodeInfo> matches, String label) {
        long deadline = SystemClock.uptimeMillis() + 4_000L;
        AccessibilityNodeInfo result;
        do {
            result = find(automation.getRootInActiveWindow(), matches);
            if (result != null) return result;
            SystemClock.sleep(100L);
        } while (SystemClock.uptimeMillis() < deadline);
        throw new AssertionError("Screen element not visible: " + label);
    }

    private static AccessibilityNodeInfo find(AccessibilityNodeInfo root, Predicate<AccessibilityNodeInfo> matches) {
        if (root == null) return null;
        if (root.isVisibleToUser() && matches.test(root)) return root;
        for (int i = 0; i < root.getChildCount(); i++) {
            AccessibilityNodeInfo found = find(root.getChild(i), matches);
            if (found != null) return found;
        }
        return null;
    }

    private static String string(CharSequence value) {
        return value == null ? "" : value.toString();
    }
}
