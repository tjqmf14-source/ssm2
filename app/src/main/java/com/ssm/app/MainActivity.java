package com.ssm.app;

import android.Manifest;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.ColorStateList;
import android.graphics.Insets;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.FrameLayout;
import android.widget.Switch;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.window.OnBackInvokedCallback;

import java.text.NumberFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import static com.ssm.app.LedgerUi.*;

public final class MainActivity extends Activity {
    static final String ACTION_WIDGET_OPEN = "com.ssm.app.WIDGET_OPEN";
    static final String ACTION_WIDGET_QUICK_ADD = "com.ssm.app.WIDGET_QUICK_ADD";
    static final String EXTRA_QUICK_ADD = "com.ssm.app.QUICK_ADD";
    static final String EXTRA_OPEN_PAGE = "com.ssm.app.OPEN_PAGE";
    private static final int REQ_CALENDAR = 1001;
    private static final int REQ_NOTIFICATIONS = 1002;
    private static final int PAGE_SIZE = 40;
    private static final String[] CATEGORIES = {
            "식비", "카페", "쇼핑", "교통", "생활", "구독", "의료", "문화", "기타"};
    private static final String[] METHODS = {
            "삼성페이", "네이버페이", "네이버쇼핑", "페이코", "토스페이", "카카오페이",
            "페이백", "페이북", "카드", "계좌이체", "현금", "기타"};
    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("yyyy년 M월", Locale.KOREA);
    private static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("M월 d일 · EEEE", Locale.KOREA);
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy. M. d. HH:mm", Locale.KOREA);
    private static final DateTimeFormatter ROW_TIME = DateTimeFormatter.ofPattern("HH:mm", Locale.KOREA);

    private enum Page {
        HOME("홈", Icon.HOME), TRANSACTIONS("거래", Icon.TRANSACTIONS),
        ANALYSIS("분석", Icon.ANALYSIS), ADVENTURE("모험", Icon.ADVENTURE),
        SETTINGS("설정", Icon.SETTINGS);

        final String label;
        final Icon icon;

        Page(String label, Icon icon) {
            this.label = label;
            this.icon = icon;
        }
    }

    private enum AdventureTab {
        CAMP("캠프"), DEX("도감"), ITEMS("아이템");

        final String label;

        AdventureTab(String label) {
            this.label = label;
        }
    }

    private enum Filter {
        ALL("전체", null), EXPENSE("지출", Transaction.TYPE_EXPENSE), INCOME("입금", Transaction.TYPE_INCOME);

        final String label;
        final String type;

        Filter(String label, String type) {
            this.label = label;
            this.type = type;
        }
    }

    private final NumberFormat won = NumberFormat.getIntegerInstance(Locale.KOREA);
    private final int[] scrollPositions = new int[Page.values().length];
    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) { refresh(); }
    };
    private LedgerUi ui;
    private SwipePagerLayout pager;
    private PhysicsScrollView scroll;
    private LinearLayout content;
    private LinearLayout navDock;
    private LinearLayout navigation;
    private LinearLayout results;
    private boolean pendingQuickAdd;
    private boolean pendingStartRaid;
    private boolean pendingStartMegaFever;
    private final java.util.List<SpringAnimator> pageSprings = new java.util.ArrayList<>();
    private Page page = Page.HOME;
    private Filter filter = Filter.ALL;
    private YearMonth month = YearMonth.now();
    private String query = "";
    private int visibleRows = PAGE_SIZE;
    private int analysisWeek = -1;
    private int transactionWeek = -1;
    private String transactionCategory;
    private boolean consumptionOnly;
    private boolean ledgerVisible;
    private boolean welcomeVisible;
    private LinearLayout ledgerShell;
    private final Handler timer = new Handler(Looper.getMainLooper());
    private long welcomeRemaining = 3_000L;
    private long welcomeStarted;
    private final Runnable enterLedger = () -> showLedger(ledgerShell);
    private boolean showingReview;
    private LedgerTools fileTools;
    private PrivateDialogs privateDialogs;
    private LedgerSnapshot snapshot;
    private int renderGeneration;
    private int searchGeneration;
    private boolean sessionUnlocked;
    private boolean authenticating;
    private android.os.CancellationSignal unlockSignal;
    private final java.util.concurrent.ExecutorService io = java.util.concurrent.Executors.newSingleThreadExecutor();
    private OnBackInvokedCallback backToHome;
    private MountainSceneView persistentScene;
    private LinearLayout homeHud;
    private int topBarInsetPx;
    private int shellLeftInsetPx;
    private int shellRightInsetPx;
    private int shellBottomInsetPx;
    private int selectedDexWorld = -1;
    private AdventureTab adventureTab = AdventureTab.CAMP;
    private boolean calendarViewMode;
    private int selectedCalendarDay = -1;
    private boolean checkedInThisSession;

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        if (saved != null) {
            page = Page.valueOf(saved.getString("page", Page.HOME.name()));
            adventureTab = AdventureTab.valueOf(saved.getString("adventureTab", AdventureTab.CAMP.name()));
            filter = Filter.valueOf(saved.getString("filter", Filter.ALL.name()));
            month = YearMonth.parse(saved.getString("month", YearMonth.now().toString()));
            query = saved.getString("query", "");
            visibleRows = saved.getInt("visibleRows", PAGE_SIZE);
            analysisWeek = saved.getInt("analysisWeek", -1);
            transactionWeek = saved.getInt("transactionWeek", -1);
            transactionCategory = saved.getString("transactionCategory");
            consumptionOnly = saved.getBoolean("consumptionOnly", false);
            int[] positions = saved.getIntArray("scroll");
            if (positions != null) System.arraycopy(positions, 0, scrollPositions, 0, scrollPositions.length);
        }
        ui = new LedgerUi(this);
        PixelCatSprites.setActiveSkin(DopamineEngine.selectedSkinId(this));
        privateDialogs = new PrivateDialogs(this);
        fileTools = new LedgerTools(this, ui, this::refresh, privateDialogs, this::canShowSensitive);
        LinearLayout shell = ui.column();
        ledgerShell = shell;
        shell.setBackgroundColor(PAPER);
        shell.setOnApplyWindowInsetsListener(this::applyInsets);

        pager = new SwipePagerLayout(this);
        scroll = new PhysicsScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipToPadding(false);

        content = ui.column();
        content.setPadding(ui.dp(18), ui.dp(8), ui.dp(18), ui.dp(18));
        content.setFocusableInTouchMode(true);
        scroll.addView(content, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        pager.addView(scroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        pager.setListener(new SwipePagerLayout.Listener() {
            @Override public boolean isSwipeEnabled() { return ledgerVisible && !showingReview; }
            @Override public boolean canSwipePrevious() { return page.ordinal() > 0; }
            @Override public boolean canSwipeNext() { return page.ordinal() < Page.values().length - 1; }
            @Override public void onSwipeProgress(float progress) { applyDockSwipeFeedback(progress); }
            @Override public void onCommitSwipe(int direction, float velocityPxPerSec) {
                Page[] pages = Page.values();
                int targetIndex = page.ordinal() + direction;
                if (targetIndex >= 0 && targetIndex < pages.length) {
                    open(pages[targetIndex], direction, velocityPxPerSec, false);
                }
            }
        });
        shell.addView(pager, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        navDock = ui.column();
        navDock.setPadding(ui.dp(16), ui.dp(6), ui.dp(16), ui.dp(10));
        navDock.setBackgroundColor(PAPER);
        navigation = ui.row();
        navigation.setPadding(ui.dp(6), ui.dp(6), ui.dp(6), ui.dp(6));
        navigation.setBackground(ui.shape(BRAND_DARK, 28, 0));
        navigation.setElevation(ui.dp(6));
        navDock.addView(navigation, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        shell.addView(navDock, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        if (Build.VERSION.SDK_INT >= 33) backToHome = () -> open(Page.HOME);
        pendingQuickAdd = getIntent() != null && getIntent().getBooleanExtra(EXTRA_QUICK_ADD, false);
        String requestedPage = getIntent() != null ? getIntent().getStringExtra(EXTRA_OPEN_PAGE) : null;
        if ("ADVENTURE".equals(requestedPage)) page = Page.ADVENTURE;
        if (Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);
        if ((saved != null && saved.getBoolean("ledger_visible", false)) || pendingQuickAdd || requestedPage != null) {
            showLedger(shell);
        } else {
            welcomeVisible = true;
            welcomeRemaining = saved == null ? 3_000L : saved.getLong("welcome_remaining", 3_000L);
            FrameLayout welcome = SsmWelcome.create(this, ui, () -> showLedger(shell));
            setContentView(welcome);
            setLightSystemBars(false);
            welcome.requestApplyInsets();
        }
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent == null) return;
        String requestedPage = intent.getStringExtra(EXTRA_OPEN_PAGE);
        if ("ADVENTURE".equals(requestedPage)) {
            if (ledgerVisible) open(Page.ADVENTURE);
            else {
                page = Page.ADVENTURE;
                showLedger(ledgerShell);
            }
            return;
        }
        if (intent.getBooleanExtra(EXTRA_QUICK_ADD, false)) {
            pendingQuickAdd = true;
            if (ledgerVisible && canShowSensitive()) {
                pendingQuickAdd = false;
                showTransactionForm(null);
            } else {
                showLedger(ledgerShell);
            }
        }
    }

    private void showLedger(LinearLayout shell) {
        if (!sessionUnlocked && getSharedPreferences("visual_preferences", MODE_PRIVATE).getBoolean("app_lock", false)) {
            timer.removeCallbacks(enterLedger);
            showLockScreen(shell);
            return;
        }
        if (ledgerVisible) return;
        timer.removeCallbacks(enterLedger);
        welcomeVisible = false;
        ledgerVisible = true;
        setContentView(shell);
        setLightSystemBars(true);
        shell.requestApplyInsets();
        renderPage();
        updateBackCallback();
        fileTools.onUnlocked();
        if (pendingQuickAdd) {
            pendingQuickAdd = false;
            shell.post(() -> {
                if (!isDestroyed() && canShowSensitive()) showTransactionForm(null);
            });
        }
    }

    private AlertDialog.Builder dialogBuilder() { return privateDialogs.builder(); }

    private boolean canShowSensitive() {
        return !getSharedPreferences("visual_preferences", MODE_PRIVATE).getBoolean("app_lock", false) || sessionUnlocked;
    }

    @SuppressWarnings("deprecation")
    private void setLightSystemBars(boolean light) {
        setSystemBarAppearance(light, light);
    }

    @SuppressWarnings("deprecation")
    private void setSystemBarAppearance(boolean lightStatus, boolean lightNav) {
        if (Build.VERSION.SDK_INT < 35) {
            getWindow().setStatusBarColor(android.graphics.Color.TRANSPARENT);
            getWindow().setNavigationBarColor(lightNav ? PAPER : android.graphics.Color.TRANSPARENT);
        }
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController controller = getWindow().getInsetsController();
            int mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                    | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            int value = (lightStatus ? WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS : 0)
                    | (lightNav ? WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS : 0);
            if (controller != null) controller.setSystemBarsAppearance(value, mask);
        } else {
            int flags = (lightStatus ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR : 0)
                    | (lightNav ? View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR : 0);
            getWindow().getDecorView().setSystemUiVisibility(flags);
        }
    }

    @SuppressWarnings("deprecation")
    private WindowInsets applyInsets(View view, WindowInsets insets) {
        if (Build.VERSION.SDK_INT >= 30) {
            Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            Insets keyboard = insets.getInsets(WindowInsets.Type.ime());
            topBarInsetPx = bars.top;
            shellLeftInsetPx = bars.left;
            shellRightInsetPx = bars.right;
            shellBottomInsetPx = Math.max(bars.bottom, keyboard.bottom);
            applyShellInsets();
            navDock.setVisibility(insets.isVisible(WindowInsets.Type.ime()) ? View.GONE : View.VISIBLE);
            return WindowInsets.CONSUMED;
        }
        topBarInsetPx = insets.getSystemWindowInsetTop();
        shellLeftInsetPx = insets.getSystemWindowInsetLeft();
        shellRightInsetPx = insets.getSystemWindowInsetRight();
        shellBottomInsetPx = insets.getSystemWindowInsetBottom();
        applyShellInsets();
        return insets.consumeSystemWindowInsets();
    }

    private void applyShellInsets() {
        if (ledgerShell != null) {
            ledgerShell.setPadding(
                    shellLeftInsetPx,
                    page == Page.HOME ? 0 : topBarInsetPx,
                    shellRightInsetPx,
                    shellBottomInsetPx);
        }
        if (homeHud != null && page == Page.HOME) {
            homeHud.setPadding(ui.dp(16), topBarInsetPx + ui.dp(12), ui.dp(16), ui.dp(10));
        }
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        out.putBoolean("ledger_visible", ledgerVisible);
        out.putLong("welcome_remaining", ledgerVisible ? 0 : Math.max(0,
                welcomeRemaining - (welcomeStarted == 0 ? 0 : SystemClock.elapsedRealtime() - welcomeStarted)));
        scrollPositions[page.ordinal()] = scroll.getScrollY();
        out.putString("page", page.name());
        out.putString("adventureTab", adventureTab.name());
        out.putString("filter", filter.name());
        out.putString("month", month.toString());
        out.putString("query", query);
        out.putInt("visibleRows", visibleRows);
        out.putInt("analysisWeek", analysisWeek);
        out.putInt("transactionWeek", transactionWeek);
        out.putString("transactionCategory", transactionCategory);
        out.putBoolean("consumptionOnly", consumptionOnly);
        out.putIntArray("scroll", scrollPositions);
        super.onSaveInstanceState(out);
    }

    @Override @SuppressLint("UnspecifiedRegisterReceiverFlag") protected void onStart() {
        super.onStart();
        IntentFilter intentFilter = new IntentFilter(PaymentNotificationListener.ACTION_TRANSACTION_CHANGED);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, intentFilter, Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(receiver, intentFilter);
    }

    @Override protected void onStop() {
        super.onStop();
        unregisterReceiver(receiver);
        if (!isChangingConfigurations()) {
            sessionUnlocked = false;
            if (ledgerVisible && getSharedPreferences("visual_preferences", MODE_PRIVATE).getBoolean("app_lock", false)) {
                ledgerShell.setVisibility(View.INVISIBLE);
                privateDialogs.dismissAll();
            }
        }
    }

    @Override protected void onResume() {
        super.onResume();
        if (!ledgerVisible && welcomeVisible) {
            welcomeStarted = SystemClock.elapsedRealtime();
            timer.postDelayed(enterLedger, welcomeRemaining);
        }
        if (ledgerVisible && !sessionUnlocked
                && getSharedPreferences("visual_preferences", MODE_PRIVATE).getBoolean("app_lock", false)) {
            showLockScreen(ledgerShell);
        }
        if (ledgerVisible && !getSharedPreferences("visual_preferences", MODE_PRIVATE).getBoolean("app_lock", false)) {
            ledgerShell.setVisibility(View.VISIBLE);
            applySecureWindow(false);
            fileTools.onUnlocked();
        }
        SyncCoordinator.schedule(this);
        if (persistentScene != null && page == Page.HOME && ledgerVisible) {
            persistentScene.resumeScene();
        }
        refresh();
    }

    @Override protected void onPause() {
        if (!ledgerVisible && welcomeVisible && welcomeStarted != 0) {
            welcomeRemaining = Math.max(0, welcomeRemaining - (SystemClock.elapsedRealtime() - welcomeStarted));
            welcomeStarted = 0;
        }
        timer.removeCallbacks(enterLedger);
        if (persistentScene != null) persistentScene.pauseScene();
        super.onPause();
    }

    @Override protected void onDestroy() {
        timer.removeCallbacks(enterLedger);
        cancelPageSprings();
        if (pager != null) pager.cancelMotion();
        if (unlockSignal != null) unlockSignal.cancel();
        if (persistentScene != null) {
            persistentScene.pauseScene();
            persistentScene = null;
        }
        privateDialogs.dismissAll();
        fileTools.close();
        io.shutdown();
        super.onDestroy();
    }

    @Override @SuppressWarnings("deprecation")
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (fileTools != null) fileTools.onActivityResult(request, result, data);
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQ_CALENDAR) {
            SyncCoordinator.schedule(this);
            refresh();
        } else if (requestCode == REQ_NOTIFICATIONS) {
            if (BudgetAlertHelper.hasNotificationPermission(this)) {
                BudgetAlertHelper.scheduleDailyDigest(this, BudgetAlertHelper.isDailyDigestEnabled(this));
                Toast.makeText(this, "절약 알림 권한이 허용됐어요!", Toast.LENGTH_SHORT).show();
            }
            refresh();
        }
    }

    // Android 13 and later use the registered predictive-back callback.
    @Override @SuppressLint("GestureBackNavigation") @SuppressWarnings("deprecation") public void onBackPressed() {
        if (page == Page.HOME) super.onBackPressed();
        else open(Page.HOME);
    }

    private void updateBackCallback() {
        if (Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(backToHome);
            if (page != Page.HOME) {
                getOnBackInvokedDispatcher().registerOnBackInvokedCallback(0, backToHome);
            }
        }
    }

    private void open(Page next) {
        int direction = Integer.compare(next.ordinal(), page.ordinal());
        open(next, direction, 0f, true);
    }

    private void open(Page next, int direction, float velocityPxPerSec, boolean hapticTick) {
        if (page == next) {
            scroll.smoothScrollTo(0, 0);
            return;
        }
        if (hapticTick) SsmHaptics.tick(navigation);
        scrollPositions[page.ordinal()] = scroll.getScrollY();
        InputMethodManager keyboard = getSystemService(InputMethodManager.class);
        if (keyboard != null) keyboard.hideSoftInputFromWindow(content.getWindowToken(), 0);
        scroll.resetOverscroll();
        page = next;
        showingReview = false;
        renderPage();
        if (pager != null && direction != 0) pager.animatePageEntrance(direction, velocityPxPerSec);
        updateBackCallback();
    }

    private void applyDockSwipeFeedback(float progress) {
        if (navigation == null || navigation.getChildCount() != Page.values().length) return;
        View active = navigation.getChildAt(page.ordinal());
        if (active == null) return;
        if (!ValueAnimator.areAnimatorsEnabled()) {
            active.setTranslationX(0f);
            return;
        }
        float step = active.getWidth() * 0.24f;
        active.setTranslationX(-progress * step);
    }

    private void cancelPageSprings() {
        for (SpringAnimator animator : pageSprings) animator.cancel();
        pageSprings.clear();
    }

    private void refresh() {
        snapshot = null;
        if (!ledgerVisible) return;
        if (page == Page.TRANSACTIONS && results != null && !showingReview) {
            renderResults();
        } else {
            scrollPositions[page.ordinal()] = scroll.getScrollY();
            renderPage();
        }
    }

    private void renderPage() {
        cancelPageSprings();
        homeHud = null;
        if (persistentScene != null && page != Page.HOME) {
            persistentScene.pauseScene();
        }
        content.removeAllViews();
        results = null;
        applyShellInsets();
        if (page == Page.HOME) {
            content.setPadding(0, 0, 0, ui.dp(18));
        } else {
            setLightSystemBars(true);
            content.setPadding(ui.dp(18), ui.dp(8), ui.dp(18), ui.dp(18));
            content.addView(header());
        }
        int generation = ++renderGeneration;
        if ((page == Page.HOME || page == Page.ANALYSIS || page == Page.ADVENTURE)
                && (snapshot == null || !snapshot.month.equals(month))) {
            renderNavigation();
            TextView loading = ui.text("소비 기록을 불러오고 있어요", 14, MUTED, false);
            loading.setGravity(Gravity.CENTER);
            ui.add(content, loading, 48);
            YearMonth selectedMonth = month;
            io.execute(() -> {
                try {
                    RecurringExpenses.applyDueForCurrentMonth(this, LocalDate.now());
                    WorldAdventureEngine.CheckInResult checkIn = !checkedInThisSession
                            ? WorldAdventureEngine.performDailyCheckIn(this, LocalDate.now())
                            : null;
                    checkedInThisSession = true;
                    LedgerSnapshot loaded = LedgerSnapshot.load(this, selectedMonth);
                    runOnUiThread(() -> {
                        if (checkIn != null && checkIn.checkedInNow() && !isDestroyed()) {
                            String msg = checkIn.weeklyBonus()
                                    ? String.format(Locale.KOREA, "7일 연속 출석 달성! +%d XP · +%d 코인 보너스!",
                                    checkIn.xpAwarded(), checkIn.coinsAwarded())
                                    : String.format(Locale.KOREA, "출석 완료! 연속 %d일 · +%d XP · +%d 코인",
                                    checkIn.streakDays(), checkIn.xpAwarded(), checkIn.coinsAwarded());
                            Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
                        }
                        if (!isDestroyed() && generation == renderGeneration && selectedMonth.equals(month)) {
                            snapshot = loaded;
                            renderPage();
                        }
                    });
                } catch (Exception error) {
                    runOnUiThread(() -> {
                        if (!isDestroyed() && generation == renderGeneration) {
                            ui.add(content, ui.button("기록 다시 불러오기", false, v -> renderPage()), 15);
                        }
                    });
                }
            });
            return;
        }
        switch (page) {
            case HOME -> renderHome();
            case TRANSACTIONS -> { if (showingReview) renderReview(); else renderTransactions(); }
            case ANALYSIS -> renderAnalysis();
            case ADVENTURE -> renderAdventure();
            case SETTINGS -> renderSettings();
        }
        renderNavigation();
        int savedPosition = scrollPositions[page.ordinal()];
        scroll.post(() -> scroll.scrollTo(0, savedPosition));
    }

    private LinearLayout header() {
        LinearLayout row = ui.row();
        row.setMinimumHeight(ui.dp(60));
        LinearLayout title = ui.row();
        if (page == Page.HOME) {
            ImageView mark = new ImageView(this);
            mark.setImageResource(R.drawable.ic_ssm_app);
            mark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            title.addView(mark, new LinearLayout.LayoutParams(ui.dp(38), ui.dp(38)));
            TextView brand = ui.heading("지출냥이", 25);
            LinearLayout.LayoutParams brandParams = new LinearLayout.LayoutParams(-2, -2);
            brandParams.setMarginStart(ui.dp(10));
            title.addView(brand, brandParams);
        } else {
            String label = switch (page) {
                case TRANSACTIONS -> showingReview ? "확인함" : "거래 내역";
                case ANALYSIS -> "산행 리포트";
                case ADVENTURE -> "모험 · " + adventureTab.label;
                case SETTINGS -> "가계부 설정";
                default -> page.label;
            };
            title.addView(ui.heading(label, 29));
        }
        ui.weight(row, title, 0);
        if (page == Page.HOME) {
            if (snapshot != null && snapshot.profile != null) {
                TextView lv = ui.pixelLabel("Lv." + snapshot.profile.level(), 11, SURFACE);
                lv.setPadding(ui.dp(8), ui.dp(4), ui.dp(8), ui.dp(4));
                lv.setBackground(ui.shape(BRAND, 99, 0));
                row.addView(lv);

                TextView coins = ui.pixelLabel("● " + snapshot.profile.coinBalance(), 11, BRAND_DARK);
                coins.setPadding(ui.dp(8), ui.dp(4), ui.dp(8), ui.dp(4));
                coins.setBackground(ui.shape(GOLD, 99, 0));
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-2, -2);
                clp.setMarginStart(ui.dp(6));
                row.addView(coins, clp);
            }
            Button visibility = ui.button(isAmountHidden() ? "금액 보기" : "금액 숨김", false, v -> {
                getSharedPreferences("visual_preferences", MODE_PRIVATE).edit()
                        .putBoolean("hide_amounts", !isAmountHidden()).apply();
                SsmWidgetHelper.updateAll(this);
                renderPage();
            });
            visibility.setTextSize(11);
            visibility.setMinHeight(ui.dp(38));
            visibility.setMinimumHeight(ui.dp(38));
            LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(-2, -2);
            vlp.setMarginStart(ui.dp(6));
            row.addView(visibility, vlp);
        }
        if (page == Page.TRANSACTIONS && !showingReview) {
            int reviews = snapshot != null ? snapshot.reviewCount : 0;
            if (reviews > 0) {
                Button revBtn = ui.button("확인함 · " + reviews, false, v -> showReview());
                revBtn.setTextSize(12);
                revBtn.setMinHeight(ui.dp(40));
                revBtn.setMinimumHeight(ui.dp(40));
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-2, -2);
                rlp.setMarginEnd(ui.dp(6));
                row.addView(revBtn, rlp);
            }
            row.addView(ui.button("+ 거래 추가", true, v -> showTransactionForm(null)));
        }
        return row;
    }

    private void renderNavigation() {
        navigation.removeAllViews();
        for (Page entry : Page.values()) {
            boolean selected = page == entry;
            LinearLayout item = ui.column();
            item.setGravity(Gravity.CENTER);
            item.setMinimumHeight(ui.dp(52));
            item.setPadding(ui.dp(4), ui.dp(6), ui.dp(4), ui.dp(6));
            item.setBackground(ui.ripple(selected ? LIME : BRAND_DARK, 22, 0));
            item.setSelected(selected);
            item.setFocusable(true);
            item.setContentDescription(entry.label);
            item.setOnClickListener(v -> open(entry));
            SsmHaptics.attachSpringPress(item, 0.94f);

            item.addView(ui.icon(entry.icon, selected ? BRAND_DARK : 0xffccb8a8),
                    new LinearLayout.LayoutParams(ui.dp(21), ui.dp(21)));
            TextView label = ui.text(entry.label, 11, selected ? BRAND_DARK : 0xffccb8a8, selected);
            label.setGravity(Gravity.CENTER);
            label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.topMargin = ui.dp(2);
            item.addView(label, lp);
            ui.weight(navigation, item, 0);
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private LinearLayout monthPicker() {
        LinearLayout picker = ui.row();
        picker.setBackground(ui.shape(SURFACE, 16, LINE));
        Button previous = ui.button("‹", false, v -> selectMonth(month.minusMonths(1), -1));
        Button next = ui.button("›", false, v -> selectMonth(month.plusMonths(1), 1));
        previous.setTextSize(22);
        next.setTextSize(22);
        previous.setContentDescription("이전 달");
        next.setContentDescription("다음 달");
        previous.setBackground(ui.ripple(SURFACE, 16, 0));
        next.setBackground(ui.ripple(SURFACE, 16, 0));
        picker.addView(previous, new LinearLayout.LayoutParams(ui.dp(52), -2));
        TextView label = ui.text(month.format(MONTH_FORMAT), 15, INK, true);
        label.setGravity(Gravity.CENTER);
        ui.weight(picker, label, 0);
        picker.addView(next, new LinearLayout.LayoutParams(ui.dp(52), -2));

        // Direct horizontal gesture on month bar switches months with iOS spring snap.
        int slop = android.view.ViewConfiguration.get(this).getScaledTouchSlop();
        SpringAnimator labelSpring = new SpringAnimator(SpringPhysics.SNAPPY_SNAP, label::setTranslationX);
        pageSprings.add(labelSpring);
        final float[] startX = new float[1];
        final boolean[] dragging = new boolean[1];
        final android.view.VelocityTracker[] tracker = new android.view.VelocityTracker[1];
        label.setOnTouchListener((v, event) -> {
            if (tracker[0] == null) tracker[0] = android.view.VelocityTracker.obtain();
            tracker[0].addMovement(event);
            switch (event.getActionMasked()) {
                case android.view.MotionEvent.ACTION_DOWN -> {
                    startX[0] = event.getRawX();
                    dragging[0] = false;
                    labelSpring.interrupt();
                    return true;
                }
                case android.view.MotionEvent.ACTION_MOVE -> {
                    float dx = event.getRawX() - startX[0];
                    if (!dragging[0] && Math.abs(dx) > slop) {
                        dragging[0] = true;
                        if (picker.getParent() != null) picker.getParent().requestDisallowInterceptTouchEvent(true);
                    }
                    if (dragging[0]) {
                        labelSpring.setImmediate(SpringPhysics.rubberBand(dx, ui.dp(72)));
                        return true;
                    }
                    return false;
                }
                case android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                    float vx = 0f;
                    if (tracker[0] != null) {
                        tracker[0].computeCurrentVelocity(1000, 4000f);
                        vx = tracker[0].getXVelocity();
                        tracker[0].recycle();
                        tracker[0] = null;
                    }
                    if (dragging[0]) {
                        dragging[0] = false;
                        float dx = event.getRawX() - startX[0];
                        boolean goPrev = event.getActionMasked() == android.view.MotionEvent.ACTION_UP
                                && (dx > ui.dp(38) || vx > 650f);
                        boolean goNext = event.getActionMasked() == android.view.MotionEvent.ACTION_UP
                                && (dx < -ui.dp(38) || vx < -650f);
                        if (goPrev) selectMonth(month.minusMonths(1), -1);
                        else if (goNext) selectMonth(month.plusMonths(1), 1);
                        else labelSpring.animateTo(0f, vx * 0.25f);
                        return true;
                    }
                    return false;
                }
                default -> { return false; }
            }
        });
        return picker;
    }

    private void selectMonth(YearMonth value, int direction) {
        SsmHaptics.tick(pager);
        month = value;
        visibleRows = PAGE_SIZE;
        analysisWeek = -1;
        transactionWeek = -1;
        Arrays.fill(scrollPositions, 0);
        renderPage();
        if (pager != null && direction != 0) pager.animatePageEntrance(direction, 0f);
    }

    private void renderHome() {
        long expense = snapshot.expense;
        List<Transaction> recent = snapshot.recent;
        long budget = LedgerPreferences.readBudget(this, month.toString());
        long fixedBudget = readFixedBudget();
        TerrainEngine.TerrainProfile terrain = TerrainEngine.build(month, snapshot.days, budget, fixedBudget, LocalDate.now());
        SsmGameEngine.PlayerProfile profile = snapshot.profile != null ? snapshot.profile : SsmGameEngine.loadProfile(this);
        SsmGameEngine.WorldDef world = SsmGameEngine.worldById(profile.selectedWorld());

        // 1. Full-Bleed Immersive 2.5D Pixel Game World Stage (zero boxy borders!)
        FrameLayout stage = new FrameLayout(this);
        int stageHeight = Math.max(ui.dp(500), Math.round(getResources().getDisplayMetrics().heightPixels * 0.68f))
                + topBarInsetPx;

        if (persistentScene == null) persistentScene = new MountainSceneView(this);
        if (persistentScene.getParent() instanceof ViewGroup oldParent) {
            oldParent.removeView(persistentScene);
        }
        MountainSceneView scene = persistentScene;
        boolean gyro = getSharedPreferences("visual_preferences", MODE_PRIVATE).getBoolean("gyro_enabled", true);
        boolean minimal = getSharedPreferences("visual_preferences", MODE_PRIVATE).getBoolean("game_minimal", false);
        stage.addView(scene, new FrameLayout.LayoutParams(-1, -1));

        boolean darkSky = MountainSceneView.isDarkSkyNow(world);
        setSystemBarAppearance(!darkSky, true);
        int skyPrimaryText = darkSky ? PAPER : INK;
        int skySubText = darkSky ? HERO_MUTED : 0xff3b5246;

        // Airy floating HUD directly over open sky
        LinearLayout hud = ui.column();
        hud.setPadding(ui.dp(16), topBarInsetPx + ui.dp(12), ui.dp(16), ui.dp(10));
        homeHud = hud;

        // Top floating glass pill bar: Level/Coins/World + inline Month + Hide + Quick-Add '+'
        LinearLayout topBar = ui.row();

        LinearLayout worldPill = ui.row();
        worldPill.setPadding(ui.dp(10), ui.dp(6), ui.dp(10), ui.dp(6));
        worldPill.setBackground(ui.ripple(0xdcf5f0df, 99, 0));
        worldPill.setOnClickListener(v -> open(Page.ADVENTURE));
        TextView lvText = ui.pixelLabel("Lv." + profile.level(), 11, BRAND);
        worldPill.addView(lvText);
        TextView coinText = ui.pixelLabel(" · ● " + profile.coinBalance(), 11, 0xffb36c1e);
        worldPill.addView(coinText);
        SsmHaptics.attachSpringPress(worldPill, 0.95f);
        topBar.addView(worldPill);

        topBar.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));

        // Compact inline month switcher pill (‹ 12월 ›)
        LinearLayout monthPill = ui.row();
        monthPill.setPadding(ui.dp(4), ui.dp(2), ui.dp(4), ui.dp(2));
        monthPill.setBackground(ui.shape(0xdcf5f0df, 99, 0));
        TextView prevM = ui.text("‹", 17, INK, true);
        prevM.setPadding(ui.dp(8), ui.dp(2), ui.dp(8), ui.dp(2));
        prevM.setContentDescription("이전 달");
        prevM.setOnClickListener(v -> selectMonth(month.minusMonths(1), -1));
        TextView curM = ui.text(month.getMonthValue() + "월", 12, INK, true);
        TextView nextM = ui.text("›", 17, INK, true);
        nextM.setPadding(ui.dp(8), ui.dp(2), ui.dp(8), ui.dp(2));
        nextM.setContentDescription("다음 달");
        nextM.setOnClickListener(v -> selectMonth(month.plusMonths(1), 1));
        monthPill.addView(prevM);
        monthPill.addView(curM);
        monthPill.addView(nextM);
        topBar.addView(monthPill);

        TextView hideBtn = ui.text(isAmountHidden() ? "보기" : "숨김", 11, INK, true);
        hideBtn.setPadding(ui.dp(10), ui.dp(7), ui.dp(10), ui.dp(7));
        hideBtn.setBackground(ui.ripple(0xdcf5f0df, 99, 0));
        hideBtn.setOnClickListener(v -> {
            getSharedPreferences("visual_preferences", MODE_PRIVATE).edit()
                    .putBoolean("hide_amounts", !isAmountHidden()).apply();
            SsmWidgetHelper.updateAll(this);
            renderPage();
        });
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(-2, -2);
        hlp.setMarginStart(ui.dp(6));
        topBar.addView(hideBtn, hlp);

        TextView quickAdd = ui.text("+", 20, BRAND_DARK, true);
        quickAdd.setGravity(Gravity.CENTER);
        quickAdd.setContentDescription("거래 추가");
        quickAdd.setBackground(ui.ripple(LIME, 99, 0));
        quickAdd.setOnClickListener(v -> showTransactionForm(null));
        SsmHaptics.attachSpringPress(quickAdd, 0.92f);
        LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams(ui.dp(34), ui.dp(34));
        qlp.setMarginStart(ui.dp(6));
        topBar.addView(quickAdd, qlp);
        hud.addView(topBar);

        // Open-Sky Hero Spend Typography (clean, airy, zero boxed borders!)
        LinearLayout centerReadout = ui.column();
        centerReadout.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView monthSpendLabel = ui.text("이번 달 순소비", 13, skySubText, true);
        monthSpendLabel.setGravity(Gravity.CENTER);
        centerReadout.addView(monthSpendLabel);

        TextView bigAmount = ui.text(money(expense), 42, skyPrimaryText, true);
        bigAmount.setLetterSpacing(-0.045f);
        bigAmount.setGravity(Gravity.CENTER);
        ui.add(centerReadout, bigAmount, 2);

        int foundAnimalsHome = 0;
        java.util.Set<String> discHome = AdventureDex.discoveredIds(this);
        for (AnimalCatalog.Species sp : AnimalCatalog.ALL) {
            if (discHome.contains(sp.dexId())) foundAnimalsHome++;
        }
        String monthlyTitle = WorldAdventureEngine.computeMonthlyTitle(
                snapshot.categories, expense, budget, snapshot.count, foundAnimalsHome);
        String subLine = budget > 0
                ? String.format(Locale.KOREA, "%s · 오늘 %s · 남은 %s",
                        monthlyTitle,
                        money(terrain.metrics().todayExpense()),
                        money(Math.max(0L, terrain.metrics().remainingBudget())))
                : String.format(Locale.KOREA, "%s · 오늘 %s · %s",
                        monthlyTitle,
                        money(terrain.metrics().todayExpense()), world.name());
        TextView subPill = ui.text(subLine, 12, BRAND_DARK, true);
        subPill.setPadding(ui.dp(14), ui.dp(6), ui.dp(14), ui.dp(6));
        subPill.setBackground(ui.shape(0xccf5f0df, 99, 0));
        LinearLayout.LayoutParams splp = new LinearLayout.LayoutParams(-2, -2);
        splp.topMargin = ui.dp(8);
        centerReadout.addView(subPill, splp);

        // Floating cute 씀냥이 speech bubble + optional Return-to-Today pill
        LinearLayout speechRow = ui.row();
        speechRow.setGravity(Gravity.CENTER);
        TextView quote = ui.text(String.format(Locale.KOREA, "“%s”", terrain.metrics().statusMessage()), 12, BRAND_DARK, true);
        quote.setPadding(ui.dp(12), ui.dp(5), ui.dp(12), ui.dp(5));
        quote.setBackground(ui.shape(0xeefbf4e2, 14, 0xffd7c8a1));
        speechRow.addView(quote);

        TextView returnToday = ui.text("오늘로", 11, SURFACE, true);
        returnToday.setPadding(ui.dp(10), ui.dp(5), ui.dp(10), ui.dp(5));
        returnToday.setBackground(ui.ripple(BRAND, 99, 0));
        returnToday.setVisibility(View.GONE);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-2, -2);
        rlp.setMarginStart(ui.dp(6));
        speechRow.addView(returnToday, rlp);

        LinearLayout.LayoutParams srlp = new LinearLayout.LayoutParams(-2, -2);
        srlp.topMargin = ui.dp(8);
        centerReadout.addView(speechRow, srlp);
        ui.add(hud, centerReadout, 18);

        String topCategory = (snapshot.categories != null && !snapshot.categories.isEmpty())
                ? snapshot.categories.get(0).name() : "";
        scene.bind(terrain, world, profile, recent, topCategory, isAmountHidden(), gyro, minimal, new MountainSceneView.Listener() {
            @Override public void onExploreDay(int dayIndex) {
                returnToday.setVisibility(dayIndex >= 0 ? View.VISIBLE : View.GONE);
            }

            @Override public void onCatPetted() {
                quote.setText("“골골골… 쓰다듬어 줘서 고맙다냥!”");
            }

            @Override public void onCatSpeech(String message) {
                if (isDestroyed() || message == null || message.isBlank()) return;
                quote.setText(String.format(Locale.KOREA, "“%s”", message));
            }

            @Override public void onInspectTransaction(Transaction tx) {
                if (isDestroyed() || tx == null || !canShowSensitive()) return;
                showTransactionForm(tx);
            }

            @Override public void onRewardUpdated() {
                if (isDestroyed()) return;
                SsmGameEngine.PlayerProfile fresh = SsmGameEngine.loadProfile(MainActivity.this);
                lvText.setText(String.format(Locale.KOREA, "Lv.%d", fresh.level()));
                coinText.setText(String.format(Locale.KOREA, " · ● %d", fresh.coinBalance()));
            }
        });
        scene.resumeScene();
        if (pendingStartRaid) {
            pendingStartRaid = false;
            scene.post(scene::startRaidBossNow);
        }
        if (pendingStartMegaFever) {
            pendingStartMegaFever = false;
            scene.post(scene::startMegaRocketFever);
        }
        returnToday.setOnClickListener(v -> {
            SsmHaptics.tick(v);
            scene.returnToToday();
            String msg = String.format(Locale.KOREA, "“%s”", terrain.metrics().statusMessage());
            quote.setText(msg);
        });

        stage.addView(hud, new FrameLayout.LayoutParams(-1, -2, Gravity.TOP));
        content.addView(stage, new LinearLayout.LayoutParams(-1, stageHeight));

        // 2. Seamless Minimal Lower Area (budget quick-setup if unset + claimable reward chest + compact Recent Transactions)
        LinearLayout lower = ui.column();
        lower.setPadding(ui.dp(18), ui.dp(14), ui.dp(18), ui.dp(4));

        if (budget <= 0L) {
            LinearLayout budgetCard = ui.row();
            budgetCard.setPadding(ui.dp(16), ui.dp(12), ui.dp(14), ui.dp(12));
            budgetCard.setBackground(ui.shape(SURFACE, 20, LINE));
            LinearLayout bCopy = ui.column();
            bCopy.addView(ui.pixelLabel("예산 미설정", 11, BRAND));
            ui.add(bCopy, ui.text("월 예산 10초 만에 정하기", 14, INK, true), 2);
            ui.add(bCopy, ui.text("예산을 정하면 지출냥이 산행 높이가 딱 맞게 조절돼요", 11, MUTED, false), 2);
            ui.weight(budgetCard, bCopy, 0);
            Button setBudget = ui.button("설정", true, v -> showBudgetDialog());
            setBudget.setTextSize(12);
            setBudget.setMinHeight(ui.dp(38));
            setBudget.setMinimumHeight(ui.dp(38));
            budgetCard.addView(setBudget);
            ui.add(lower, budgetCard, 0);
        }

        List<SsmGameEngine.MissionStatus> missions = SsmGameEngine.evaluateMissions(this, snapshot, terrain, LocalDate.now());
        for (SsmGameEngine.MissionStatus m : missions) {
            if (m.completed() && !m.claimed()) {
                LinearLayout rewardPill = ui.row();
                rewardPill.setPadding(ui.dp(16), ui.dp(12), ui.dp(14), ui.dp(12));
                rewardPill.setBackground(ui.shape(LIME_SOFT, 20, LIME_LINE));
                LinearLayout rCopy = ui.column();
                rCopy.addView(ui.pixelLabel("보상 상자 도착!", 11, BRAND));
                ui.add(rCopy, ui.text(m.title(), 14, INK, true), 2);
                ui.weight(rewardPill, rCopy, 0);
                Button openBox = ui.button("상자 열기", true, v -> RewardChestDialog.show(
                        this, ui, privateDialogs, m, this::refresh));
                openBox.setBackground(ui.ripple(LIME, 14, 0));
                openBox.setTextColor(BRAND_DARK);
                openBox.setTextSize(12);
                openBox.setMinHeight(ui.dp(38));
                openBox.setMinimumHeight(ui.dp(38));
                SsmHaptics.attachSpringPress(openBox, 0.94f);
                rewardPill.addView(openBox);
                ui.add(lower, rewardPill, budget <= 0L ? 10 : 0);
                break;
            }
        }

        LinearLayout section = ui.row();
        ui.weight(section, ui.heading("최근 거래", 19), 0);
        if (!recent.isEmpty()) {
            Button all = ui.button("전체 보기", false, v -> {
                query = "";
                filter = Filter.ALL;
                visibleRows = PAGE_SIZE;
                transactionCategory = null;
                consumptionOnly = false;
                transactionWeek = -1;
                scrollPositions[Page.TRANSACTIONS.ordinal()] = 0;
                open(Page.TRANSACTIONS);
            });
            all.setTextSize(12);
            all.setMinHeight(ui.dp(38));
            all.setMinimumHeight(ui.dp(38));
            section.addView(all);
        }
        ui.add(lower, section, 12);
        addGroupedRows(lower, recent, recent.size(), "이 달에 기록된 거래가 없어요");

        if (!isNotificationAccessEnabled()) {
            LinearLayout hint = ui.card(16);
            hint.addView(ui.heading("결제 알림으로 자동 기록", 15));
            ui.add(hint, ui.text("알림 접근을 연결하면 결제와 입금이 자동으로 산맥이 돼요.", 12, MUTED, false), 3);
            ui.add(hint, ui.button("알림 접근 설정", false, v -> showNotificationAccessDisclosure()), 10);
            ui.add(lower, hint, 14);
        }
        content.addView(lower, new LinearLayout.LayoutParams(-1, -2));
    }

    private LinearLayout leaderboard(List<TransactionDb.CategoryTotal> categories, long expense) {
        LinearLayout panel = ui.card(20);
        LinearLayout title = ui.row();
        LinearLayout titleGroup = ui.row();
        titleGroup.addView(new SsmGraphics.BentoCharm(this, SsmGraphics.Charm.SPARK_CROWN, false),
                new LinearLayout.LayoutParams(ui.dp(22), ui.dp(22)));
        TextView heading = ui.heading("소비 리더보드", 19);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(-2, -2);
        hlp.setMarginStart(ui.dp(6));
        titleGroup.addView(heading, hlp);
        ui.weight(title, titleGroup, 0);
        Button more = ui.button("전체 분석", false, v -> {
            analysisWeek = -1;
            scrollPositions[Page.ANALYSIS.ordinal()] = 0;
            open(Page.ANALYSIS);
        });
        more.setTextSize(12);
        more.setBackground(ui.ripple(MIST, 14, 0));
        more.setMinHeight(ui.dp(38));
        more.setMinimumHeight(ui.dp(38));
        title.addView(more);
        panel.addView(title);
        if (categories.isEmpty()) {
            LinearLayout emptyRow = ui.row();
            emptyRow.addView(new SsmGraphics.SsmBuddy(this, SsmGraphics.Mood.SLEEP),
                    new LinearLayout.LayoutParams(ui.dp(46), ui.dp(46)));
            ui.weight(emptyRow, ui.text("기록한 지출의 분류가 이곳에 보여요", 14, MUTED, false), 10);
            ui.add(panel, emptyRow, 14);
            return panel;
        }
        long positive = categories.stream().mapToLong(c -> Math.max(0L, c.amount())).sum();
        LinearLayout visualization = ui.row();
        FrameLayout ring = new FrameLayout(this);
        LedgerCharts.Ring graphic = new LedgerCharts.Ring(this, categories,
                i -> openCategory(categories.get(i).name(), -1));
        ring.addView(graphic, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout center = ui.column();
        center.setGravity(Gravity.CENTER);
        TextView ringLabel = ui.text("지출 분류", 11, MUTED, false);
        ringLabel.setGravity(Gravity.CENTER);
        TextView ringCount = ui.text(categories.size() + "개", 22, INK, true);
        ringCount.setGravity(Gravity.CENTER);
        center.addView(ringLabel);
        center.addView(ringCount);
        ring.addView(center, new FrameLayout.LayoutParams(-1, -1));
        visualization.addView(ring, new LinearLayout.LayoutParams(ui.dp(122), ui.dp(122)));

        LinearLayout legend = ui.column();
        for (int i = 0; i < Math.min(3, categories.size()); i++) {
            var item = categories.get(i);
            LinearLayout line = ui.row();
            View dot = new View(this);
            dot.setBackground(ui.shape(LedgerCharts.color(i), 99, 0));
            line.addView(dot, new LinearLayout.LayoutParams(ui.dp(8), ui.dp(8)));
            TextView name = ui.text(item.name(), 13, INK, true);
            ui.weight(line, name, 8);
            int percent = positive > 0 ? (int) Math.round(Math.max(0L, item.amount()) * 100d / positive) : 0;
            String share = item.amount() < 0 ? "환불 초과" : percent + "%";
            TextView badge = ui.text(isAmountHidden() ? "••" : share, 11, i == 0 ? BRAND_DARK : MUTED, true);
            badge.setPadding(ui.dp(8), ui.dp(3), ui.dp(8), ui.dp(3));
            badge.setBackground(ui.shape(i == 0 ? LIME : MIST, 99, 0));
            line.addView(badge);
            ui.add(legend, line, i == 0 ? 0 : 10);
        }
        if (categories.size() > 3) {
            ui.add(legend, ui.text("그 외 " + (categories.size() - 3) + "개 분류", 11, MUTED, false), 10);
        }
        ui.weight(visualization, legend, 18);
        ui.add(panel, visualization, 16);
        ui.add(panel, ui.text("환불 차감 후 · 상위 분류 순위", 11, MUTED, false), 10);

        View sep = ui.divider();
        ui.add(panel, sep, 12);

        for (int i = 0; i < Math.min(3, categories.size()); i++) {
            var category = categories.get(i);
            LinearLayout row = ui.row();
            row.setMinimumHeight(ui.dp(58));
            row.setPadding(ui.dp(4), ui.dp(8), ui.dp(4), ui.dp(8));
            row.setBackground(ui.ripple(SURFACE, 14, 0));
            row.setOnClickListener(v -> openCategory(category.name(), -1));
            row.setFocusable(true);

            int rankBg = i == 0 ? BRAND_DARK : (i == 1 ? BRAND : SOFT);
            int rankFg = i == 0 ? LIME : (i == 1 ? SURFACE : BRAND_DARK);
            TextView rank = ui.text(String.valueOf(i + 1), 12, rankFg, true);
            rank.setGravity(Gravity.CENTER);
            rank.setBackground(ui.shape(rankBg, 10, 0));
            row.addView(rank, new LinearLayout.LayoutParams(ui.dp(28), ui.dp(28)));

            LinearLayout mid = ui.column();
            LinearLayout topLine = ui.row();
            ui.weight(topLine, ui.text(category.name(), 14, INK, true), 0);
            topLine.addView(ui.text(money(category.amount()), 14, INK, true));
            mid.addView(topLine);

            LinearLayout barTrack = ui.row();
            barTrack.setBackground(ui.shape(MIST, 99, 0));
            double ratio = positive > 0 ? Math.max(0.04d, Math.min(1d, category.amount() / (double) positive)) : 0.04d;
            View barFill = new View(this);
            barFill.setBackground(ui.shape(LedgerCharts.color(i), 99, 0));
            barTrack.addView(barFill, new LinearLayout.LayoutParams(0, ui.dp(5), (float) ratio));
            barTrack.addView(new View(this), new LinearLayout.LayoutParams(0, ui.dp(5), (float) (1d - ratio)));
            ui.add(mid, barTrack, 6);

            ui.weight(row, mid, 12);
            ui.add(panel, row, i == 0 ? 6 : 2);
        }
        return panel;
    }

    private void openCategory(String category, int week) {
        consumptionOnly = true;
        transactionCategory = category;
        transactionWeek = week;
        filter = Filter.EXPENSE;
        query = "";
        visibleRows = PAGE_SIZE;
        scrollPositions[Page.TRANSACTIONS.ordinal()] = 0;
        open(Page.TRANSACTIONS);
    }

    private void showReview() {
        if (page != Page.TRANSACTIONS) open(Page.TRANSACTIONS);
        showingReview = true;
        scrollPositions[Page.TRANSACTIONS.ordinal()] = 0;
        renderPage();
    }

    private void renderBudget(LinearLayout parent, long expense) {
        long budget = LedgerPreferences.readBudget(this, month.toString());
        LinearLayout card = ui.bentoCard(LIME_SOFT, LIME_LINE, 18);
        LinearLayout row = ui.row();
        LinearLayout leftTitle = ui.row();
        leftTitle.addView(new SsmGraphics.BentoCharm(this, SsmGraphics.Charm.PIGGY_JAR, false),
                new LinearLayout.LayoutParams(ui.dp(34), ui.dp(34)));
        TextView title = ui.heading("이번 달 예산", 17);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-2, -2);
        tlp.setMarginStart(ui.dp(8));
        leftTitle.addView(title, tlp);
        ui.weight(row, leftTitle, 0);
        Button action = ui.button(budget > 0 ? "예산 변경" : "예산 설정", false, v -> showBudgetDialog());
        action.setTextSize(12);
        action.setMinHeight(ui.dp(40));
        action.setMinimumHeight(ui.dp(40));
        action.setBackground(ui.ripple(SURFACE, 14, LIME_LINE));
        row.addView(action);
        card.addView(row);
        if (budget == 0) {
            ui.add(card, ui.text("예산을 정하면 남은 금액과 하루 사용 가능액을 볼 수 있어요.", 13, MUTED, false), 8);
        } else {
            long left = budget - expense;
            LinearLayout values = ui.row();
            ui.weight(values, ui.text(left >= 0 ? "남은 예산" : "초과 금액", 13, MUTED, true), 0);
            values.addView(ui.text(money(Math.abs(left)), 21, left >= 0 ? BRAND_DARK : DANGER, true));
            ui.add(card, values, 10);
            LinearLayout track = ui.row();
            track.setBackground(ui.shape(0xfff4e3cc, 99, 0));
            float used = (float) Math.max(0.02, Math.min(.999, (double) expense / budget));
            View bar = new View(this);
            bar.setBackground(ui.shape(left >= 0 ? BRAND_DARK : DANGER, 99, 0));
            track.addView(bar, new LinearLayout.LayoutParams(0, ui.dp(8), used));
            track.addView(new View(this), new LinearLayout.LayoutParams(0, ui.dp(8), 1f - used));
            ui.add(card, track, 10);
            int remainingDays = month.equals(YearMonth.now())
                    ? month.lengthOfMonth() - LocalDate.now().getDayOfMonth() + 1 : month.lengthOfMonth();
            ui.add(card, ui.text("하루 사용 가능 " + money(Math.max(0, left) / remainingDays), 12, BRAND_DARK, true), 9);
        }
        ui.add(parent, card, 12);
    }

    private void showBudgetDialog() {
        LinearLayout form = ui.column();
        form.setPadding(ui.dp(22), 0, ui.dp(22), ui.dp(12));
        EditText amount = input("월 예산 (원)", InputType.TYPE_CLASS_NUMBER);
        long previous = LedgerPreferences.readBudget(this, month.toString());
        if (previous > 0) amount.setText(String.valueOf(previous));
        form.addView(amount);
        AlertDialog dialog = dialogBuilder().setTitle(month.format(MONTH_FORMAT) + " 예산")
                .setView(form).setPositiveButton("저장", null)
                .setNeutralButton("예산 해제", (d, w) -> {
                    LedgerPreferences.saveBudget(this, month.toString(), 0L);
                    SsmWidgetHelper.updateAll(this);
                    refresh();
                }).setNegativeButton("취소", null).create();
        dialog.setOnShowListener(d -> dialog.getButton(-1).setOnClickListener(v -> {
            long value = parseAmount(amount.getText().toString());
            if (value <= 0) { amount.setError("0원보다 큰 예산을 입력해 주세요"); return; }
            LedgerPreferences.saveBudget(this, month.toString(), value);
            SsmWidgetHelper.updateAll(this);
            dialog.dismiss();
            refresh();
        }));
        dialog.show();
    }

    private void renderTransactions() {
        ui.add(content, monthPicker(), 12);

        // ② 거래 탭 상단 [ 리스트 | 달력 ] 전환 바
        LinearLayout viewSwitch = ui.row();
        viewSwitch.setPadding(ui.dp(4), ui.dp(4), ui.dp(4), ui.dp(4));
        viewSwitch.setBackground(ui.shape(SURFACE, 16, LINE));
        TextView listTab = ui.text("리스트", 13, !calendarViewMode ? SURFACE : INK, true);
        listTab.setGravity(Gravity.CENTER);
        listTab.setPadding(ui.dp(8), ui.dp(8), ui.dp(8), ui.dp(8));
        listTab.setBackground(ui.ripple(!calendarViewMode ? BRAND : SURFACE, 12, 0));
        listTab.setOnClickListener(v -> {
            if (!calendarViewMode) return;
            SsmHaptics.tick(v);
            calendarViewMode = false;
            renderPage();
        });
        TextView calTab = ui.text("월간 달력", 13, calendarViewMode ? SURFACE : INK, true);
        calTab.setGravity(Gravity.CENTER);
        calTab.setPadding(ui.dp(8), ui.dp(8), ui.dp(8), ui.dp(8));
        calTab.setBackground(ui.ripple(calendarViewMode ? BRAND : SURFACE, 12, 0));
        calTab.setOnClickListener(v -> {
            if (calendarViewMode) return;
            SsmHaptics.tick(v);
            calendarViewMode = true;
            LocalDate today = LocalDate.now();
            if (selectedCalendarDay < 1 || selectedCalendarDay > month.lengthOfMonth()) {
                selectedCalendarDay = month.equals(YearMonth.from(today)) ? today.getDayOfMonth() : 1;
            }
            renderPage();
        });
        ui.weight(viewSwitch, listTab, 0);
        ui.weight(viewSwitch, calTab, 4);
        ui.add(content, viewSwitch, 10);

        if (calendarViewMode) {
            renderCalendarTransactions();
            return;
        }

        EditText search = input("가맹점, 분류, 결제수단 검색", InputType.TYPE_CLASS_TEXT);
        search.setText(query);
        search.setSingleLine(true);
        search.setSelectAllOnFocus(false);
        search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        ui.add(content, search, 12);
        if (transactionCategory != null) {
            LinearLayout selected = ui.row();
            String label = transactionCategory + (transactionWeek >= 0 ? " · " + weekLabel(transactionWeek) : "");
            ui.weight(selected, ui.text(label, 14, BRAND_DARK, true), 0);
            selected.addView(ui.button("필터 지우기", false, v -> {
                transactionCategory = null;
                consumptionOnly = false;
                transactionWeek = -1;
                renderPage();
            }));
            ui.add(content, selected, 8);
        }

        LinearLayout filters = ui.row();
        addFilters(filters);
        ui.add(content, filters, 8);
        int reviewCount;
        try (TransactionDb db = new TransactionDb(this)) { reviewCount = db.reviewCount(); }
        if (reviewCount > 0) ui.add(content, ui.button("확인할 거래 " + reviewCount + "건", false,
                v -> showReview()), 9);
        results = ui.column();
        ui.add(content, results, 12);
        renderResults();
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence text, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence text, int start, int before, int count) {
                query = text.toString();
                visibleRows = PAGE_SIZE;
                renderResults();
            }
            @Override public void afterTextChanged(Editable editable) {}
        });
    }

    /** ② 월간 달력 지출 뷰 + 무지출일 고양이 발바닥 도장 + 선택한 날짜 거래 내역. */
    private void renderCalendarTransactions() {
        int daysInMonth = month.lengthOfMonth();
        if (selectedCalendarDay < 1 || selectedCalendarDay > daysInMonth) {
            LocalDate today = LocalDate.now();
            selectedCalendarDay = month.equals(YearMonth.from(today)) ? today.getDayOfMonth() : 1;
        }
        long[] dailyExpense = new long[daysInMonth];
        List<Transaction> monthTxs;
        try (TransactionDb db = new TransactionDb(this)) {
            monthTxs = db.getTransactions(monthStart(), monthEnd(), null, null, null, 2000);
        }
        int noSpendCount = 0;
        LocalDate today = LocalDate.now();
        for (Transaction tx : monthTxs) {
            if (tx.excluded || tx.deletedAt != 0L || !Transaction.STATUS_CONFIRMED.equals(tx.status)) continue;
            int dayIdx = Instant.ofEpochMilli(tx.occurredAt).atZone(ZoneId.systemDefault()).getDayOfMonth() - 1;
            if (dayIdx >= 0 && dayIdx < daysInMonth) {
                if (Transaction.TYPE_EXPENSE.equals(tx.kind)) dailyExpense[dayIdx] += tx.amount;
                else if (Transaction.TYPE_REFUND.equals(tx.kind)) dailyExpense[dayIdx] -= tx.amount;
            }
        }

        LinearLayout calCard = ui.card(14);
        LinearLayout dowRow = ui.row();
        String[] dows = {"일", "월", "화", "수", "목", "금", "토"};
        for (int i = 0; i < 7; i++) {
            TextView d = ui.text(dows[i], 11, i == 0 ? DANGER : (i == 6 ? BRAND : MUTED), true);
            d.setGravity(Gravity.CENTER);
            ui.weight(dowRow, d, 0);
        }
        calCard.addView(dowRow);

        int firstDow = month.atDay(1).getDayOfWeek().getValue() % 7; // Sunday = 0
        int totalCells = ((firstDow + daysInMonth + 6) / 7) * 7;
        LinearLayout weekRow = null;
        for (int cellIdx = 0; cellIdx < totalCells; cellIdx++) {
            if (cellIdx % 7 == 0) {
                weekRow = ui.row();
                ui.add(calCard, weekRow, 5);
            }
            int day = cellIdx - firstDow + 1;
            if (day < 1 || day > daysInMonth) {
                ui.weight(weekRow, new View(this), cellIdx % 7 == 0 ? 0 : 2);
                continue;
            }
            LocalDate date = month.atDay(day);
            boolean isFuture = date.isAfter(today);
            boolean isSelected = (day == selectedCalendarDay);
            long dayAmt = dailyExpense[day - 1];
            boolean isNoSpend = !isFuture && dayAmt <= 0L;
            if (isNoSpend) noSpendCount++;

            LinearLayout cell = ui.column();
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            cell.setPadding(ui.dp(2), ui.dp(5), ui.dp(2), ui.dp(5));
            cell.setMinimumHeight(ui.dp(50));
            int bg = isSelected ? BRAND : (isNoSpend ? LIME_SOFT : SURFACE);
            int stroke = isSelected ? 0 : (isNoSpend ? LIME_LINE : LINE);
            cell.setBackground(ui.ripple(bg, 10, stroke));
            final int targetDay = day;
            cell.setOnClickListener(v -> {
                SsmHaptics.tick(v);
                selectedCalendarDay = targetDay;
                renderPage();
            });

            TextView num = ui.text(String.valueOf(day), 12,
                    isSelected ? SURFACE : (isFuture ? MUTED : INK), isSelected || date.equals(today));
            num.setGravity(Gravity.CENTER);
            cell.addView(num);

            String sub;
            int subColor;
            if (isFuture) {
                sub = "";
                subColor = MUTED;
            } else if (isNoSpend) {
                sub = "🐾";
                subColor = isSelected ? GOLD : BRAND;
            } else {
                sub = isAmountHidden() ? "••" : SsmWidgetHelper.formatCompactWon(dayAmt).replace("원", "");
                subColor = isSelected ? GOLD : (dayAmt >= 50_000L ? DANGER : INK);
            }
            TextView amtView = ui.text(sub, 10, subColor, true);
            amtView.setGravity(Gravity.CENTER);
            amtView.setMaxLines(1);
            ui.add(cell, amtView, 2);

            ui.weight(weekRow, cell, cellIdx % 7 == 0 ? 0 : 2);
        }

        ui.add(calCard, ui.text(String.format(Locale.KOREA, "🐾 무지출 발바닥 도장 %d일 · 날짜를 탭하면 그날 거래가 보여요",
                noSpendCount), 11, MUTED, false), 10);
        ui.add(content, calCard, 12);

        // 선택한 날짜의 거래 내역 리스트
        LocalDate pickedDate = month.atDay(selectedCalendarDay);
        List<Transaction> dayRows = new java.util.ArrayList<>();
        for (Transaction tx : monthTxs) {
            LocalDate txDate = Instant.ofEpochMilli(tx.occurredAt).atZone(ZoneId.systemDefault()).toLocalDate();
            if (txDate.equals(pickedDate)) dayRows.add(tx);
        }
        LinearLayout dayHead = ui.row();
        ui.weight(dayHead, ui.heading(pickedDate.format(DAY_FORMAT), 16), 0);
        long pickedExpense = dailyExpense[selectedCalendarDay - 1];
        dayHead.addView(ui.text(pickedExpense <= 0L ? "무지출 🐾" : money(pickedExpense), 13,
                pickedExpense <= 0L ? BRAND : INK, true));
        ui.add(content, dayHead, 14);
        // ⑥ 지출냥이 한 줄 픽셀 일기 카드
        AnimalCatalog.Species calPartner = WorldAdventureEngine.selectedPartner(this);
        String diaryLine = AddictiveGameEngine.generateDailyDiary(pickedDate, dayRows,
                calPartner != null ? calPartner.name() : "", isAmountHidden());
        LinearLayout diaryCard = ui.bentoCard(LIME_SOFT, LIME_LINE, 12);
        diaryCard.addView(ui.text("📜 지출냥이 한 줄 일기", 11, BRAND, true));
        ui.add(diaryCard, ui.text(diaryLine, 12, BRAND_DARK, false), 4);
        ui.add(content, diaryCard, 8);

        LinearLayout dayBox = ui.column();
        addGroupedRows(dayBox, dayRows, dayRows.size(), "이 날은 지출 기록이 없어요 🐾");
        ui.add(content, dayBox, 8);
    }

    private void addFilters(LinearLayout bar) {
        bar.removeAllViews();
        boolean first = true;
        for (Filter choice : Filter.values()) {
            Button button = ui.button(choice.label, filter == choice, v -> {
                filter = choice;
                consumptionOnly = false;
                visibleRows = PAGE_SIZE;
                addFilters(bar);
                renderResults();
            });
            button.setSelected(filter == choice);
            ui.weight(bar, button, first ? 0 : 7);
            first = false;
        }
    }

    private void renderResults() {
        int generation = ++searchGeneration;
        LinearLayout destination = results;
        long start = transactionWeek < 0 ? monthStart() : weekStart(transactionWeek);
        long end = transactionWeek < 0 ? monthEnd() : weekEnd(transactionWeek);
        String selectedType = filter.type;
        String search = query.strip();
        String category = transactionCategory;
        boolean consumption = consumptionOnly;
        int limit = visibleRows;
        io.execute(() -> {
            List<Transaction> transactions;
            try (TransactionDb db = new TransactionDb(this)) {
                transactions = consumption
                        ? db.getConsumptionTransactions(start, end, search, category, limit + 1)
                        : db.getTransactions(start, end, selectedType, search, category, limit + 1);
            } catch (Exception error) {
                runOnUiThread(() -> {
                    if (!isDestroyed() && generation == searchGeneration && results == destination) {
                        destination.removeAllViews();
                        ui.add(destination, ui.button("거래 다시 불러오기", false, v -> renderResults()), 10);
                    }
                });
                return;
            }
            runOnUiThread(() -> {
                if (isDestroyed() || generation != searchGeneration || results != destination || showingReview) return;
                destination.removeAllViews();
                addGroupedRows(destination, transactions, Math.min(limit, transactions.size()),
                        search.isBlank() && selectedType == null && category == null
                                ? "이 달에 기록된 거래가 없어요" : "검색 조건에 맞는 거래가 없어요");
                if (transactions.size() > limit) {
                    ui.add(destination, ui.button("거래 더 보기", false, v -> {
                        visibleRows += PAGE_SIZE;
                        renderResults();
                    }), 12);
                }
            });
        });
    }

    private void addGroupedRows(LinearLayout parent, List<Transaction> rows, int limit, String emptyMessage) {
        if (rows.isEmpty()) {
            LinearLayout empty = ui.card(18);
            LinearLayout emptyRow = ui.row();
            emptyRow.addView(new SsmGraphics.SsmBuddy(this, SsmGraphics.Mood.SLEEP),
                    new LinearLayout.LayoutParams(ui.dp(44), ui.dp(44)));
            ui.weight(emptyRow, ui.text(emptyMessage, 14, MUTED, true), 12);
            empty.addView(emptyRow);
            ui.add(parent, empty, 6);
            return;
        }
        LocalDate shown = null;
        LinearLayout group = null;
        for (int i = 0; i < limit; i++) {
            Transaction tx = rows.get(i);
            LocalDate date = Instant.ofEpochMilli(tx.occurredAt).atZone(ZoneId.systemDefault()).toLocalDate();
            if (!date.equals(shown)) {
                shown = date;
                TextView heading = ui.text(date.format(DAY_FORMAT), 12, MUTED, true);
                heading.setAccessibilityHeading(true);
                ui.add(parent, heading, i == 0 ? 7 : 14);
                group = ui.card(0);
                group.setClipToOutline(true);
                ui.add(parent, group, 6);
            } else {
                group.addView(ui.divider(), new LinearLayout.LayoutParams(-1, ui.dp(1)));
            }
            group.addView(transactionRow(tx));
        }
    }

    private LinearLayout transactionRow(Transaction tx) {
        LinearLayout row = ui.row();
        row.setPadding(ui.dp(12), ui.dp(10), ui.dp(14), ui.dp(10));
        row.setMinimumHeight(ui.dp(66));
        row.setBackground(ui.ripple(SURFACE, 0, 0));
        row.setFocusable(true);
        row.setOnClickListener(v -> showTransactionDetails(tx));
        String category = tx.category.isBlank() ? "기타" : tx.category;
        String merchant = tx.merchant.isBlank() ? "거래" : tx.merchant;
        row.addView(ui.categoryIcon(category), new LinearLayout.LayoutParams(ui.dp(43), ui.dp(43)));

        LinearLayout names = ui.column();
        TextView name = ui.text(merchant, 15, INK, true);
        name.setMaxLines(2);
        name.setEllipsize(TextUtils.TruncateAt.END);
        names.addView(name);
        TextView tag = ui.text(category + " · " + tx.paymentMethod, 12, MUTED, false);
        tag.setMaxLines(2);
        tag.setEllipsize(TextUtils.TruncateAt.END);
        ui.add(names, tag, 1);
        ui.weight(row, names, 10);

        LinearLayout amounts = ui.column();
        amounts.setGravity(Gravity.END);
        TextView amount = ui.text(signedAmount(tx), 15, tx.isExpense() ? INK : BRAND_DARK, true);
        amount.setGravity(Gravity.END);
        amount.setMaxWidth(ui.dp(152));
        amounts.addView(amount);
        String time = ROW_TIME.format(Instant.ofEpochMilli(tx.occurredAt).atZone(ZoneId.systemDefault()));
        TextView timestamp = ui.text(time, 11, MUTED, false);
        timestamp.setGravity(Gravity.END);
        ui.add(amounts, timestamp, 1);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-2, -2);
        params.setMarginStart(ui.dp(8));
        row.addView(amounts, params);
        return row;
    }

    private void renderAnalysis() {
        ui.add(content, monthPicker(), 12);
        long[] amounts = snapshot.weeks;
        if (analysisWeek >= amounts.length) analysisWeek = -1;
        LinearLayout chart = ui.card(16);
        LinearLayout breakdown = ui.card(16);
        ui.add(content, chart, 12);
        renderBudget(content, snapshot.expense);
        ui.add(content, leaderboard(snapshot.categories, snapshot.expense), 12);
        ui.add(content, breakdown, 12);
        updateAnalysis(chart, breakdown, amounts, true);
    }

    private void updateAnalysis(LinearLayout chart, LinearLayout breakdown, long[] amounts, boolean animate) {
        chart.removeAllViews();
        breakdown.removeAllViews();

        LinearLayout heading = ui.row();
        ui.weight(heading, ui.heading("주간 지출", 20), 0);
        Button reset = ui.button("월 전체", false, view -> {
            analysisWeek = -1;
            updateAnalysis(chart, breakdown, amounts, false);
        });
        reset.setSelected(analysisWeek < 0);
        if (analysisWeek < 0) reset.setBackground(ui.ripple(BRAND_TINT, 14, 0));
        heading.addView(reset);
        chart.addView(heading);

        long total = analysisWeek < 0 ? Arrays.stream(amounts).sum() : amounts[analysisWeek];
        String label = analysisWeek < 0 ? "월간 지출" : weekLabel(analysisWeek) + " 지출";
        ui.add(chart, ui.text(label, 14, MUTED, true), 7);
        TextView spend = ui.text(money(total), 34, BRAND_DARK, true);
        spend.setLetterSpacing(-0.035f);
        spend.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        ui.add(chart, spend, 1);
        addInteractiveChart(chart, amounts, animate, week -> {
            analysisWeek = week;
            updateAnalysis(chart, breakdown, amounts, false);
        });

        breakdown.addView(ui.heading("분류별 지출", 19));
        ui.add(breakdown, ui.text("환불을 차감한 기록 기준", 12, MUTED, false), 4);
        List<TransactionDb.CategoryTotal> categories = analysisWeek < 0
                ? snapshot.categories : snapshot.weekCategories.get(analysisWeek);
        if (categories.isEmpty()) {
            ui.add(breakdown, ui.text("선택한 기간의 지출이 없어요", 14, MUTED, false), 8);
        } else {
            long positiveSum = categories.stream().mapToLong(c -> Math.max(0L, c.amount())).sum();
            for (int i = 0; i < categories.size(); i++) {
                addCategory(breakdown, categories.get(i), positiveSum, analysisWeek, i);
            }
        }
    }

    private void addInteractiveChart(LinearLayout panel, long[] amounts, boolean animate,
                                     java.util.function.IntConsumer onSelect) {
        long max = Math.max(1L, Arrays.stream(amounts).max().orElse(0L));
        LinearLayout bars = ui.row();
        bars.setGravity(Gravity.BOTTOM);
        for (int i = 0; i < amounts.length; i++) {
            int week = i;
            int day = 1 + i * 7;
            boolean selected = analysisWeek == i;
            LinearLayout column = ui.column();
            column.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            column.setMinimumHeight(ui.dp(132));
            column.setPadding(0, ui.dp(5), 0, ui.dp(7));
            column.setBackground(ui.ripple(selected ? SOFT : SURFACE, 12, 0));
            column.setContentDescription(day + "일부터 " + lastDay(i) + "일까지 지출 " + money(amounts[i]));
            column.setFocusable(true);
            column.setSelected(selected);
            column.setOnClickListener(view -> {
                SsmHaptics.tick(view);
                onSelect.accept(week);
            });
            SsmHaptics.attachSpringPress(column, 0.95f);
            TextView value = ui.text(isAmountHidden() ? "••" : won.format(amounts[i]), 11, selected ? BRAND_DARK : MUTED, selected);
            value.setGravity(Gravity.CENTER);
            value.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            column.addView(value);

            View bar = new View(this);
            int color = selected ? BRAND
                    : (analysisWeek < 0 && amounts[i] == max && max > 0) ? BRAND_DARK
                    : amounts[i] == 0 ? LINE : 0xffebd0b5;
            bar.setBackground(ui.shape(color, 11, 0));
            int height = 6 + (int) Math.round(72d * Math.max(0L, amounts[i]) / max);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ui.dp(28), ui.dp(height));
            params.topMargin = ui.dp(4);
            column.addView(bar, params);
            if (animate && amounts[i] > 0 && ValueAnimator.areAnimatorsEnabled()) {
                bar.setScaleY(0f);
                bar.post(() -> {
                    bar.setPivotY(bar.getHeight());
                    SpringAnimator.runOnce(0f, 1f, 2.2f, SpringPhysics.BAR_SCALE,
                            bar::setScaleY, pageSprings::add);
                });
            }

            TextView dayLabel = ui.text(day + "일", 11, selected ? BRAND_DARK : MUTED, selected);
            dayLabel.setGravity(Gravity.CENTER);
            dayLabel.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            ui.add(column, dayLabel, 4);
            ui.weight(bars, column, 0);
        }
        ui.add(panel, bars, 9);
    }

    private void addCategory(LinearLayout parent, TransactionDb.CategoryTotal category, long total, int week, int rank) {
        LinearLayout item = ui.column();
        item.setMinimumHeight(ui.dp(48));
        item.setPadding(ui.dp(2), ui.dp(7), ui.dp(2), ui.dp(7));
        item.setBackground(ui.ripple(SURFACE, 12, 0));
        item.setFocusable(true);
        item.setOnClickListener(v -> openCategory(category.name(), week));
        LinearLayout line = ui.row();
        ui.weight(line, ui.text(category.name() + " · " + category.count() + "건", 13, INK, true), 0);
        line.addView(ui.text(money(category.amount()), 13, INK, true));
        item.addView(line);

        LinearLayout track = ui.row();
        track.setBackground(ui.shape(MIST, 99, 0));
        double denominator = total;
        double fraction = denominator > 0 ? Math.max(0d, Math.min(1d, category.amount() / denominator)) : 0d;
        View filled = new View(this);
        filled.setBackground(ui.shape(LedgerCharts.color(rank), 99, 0));
        track.addView(filled, new LinearLayout.LayoutParams(0, ui.dp(6), (float) fraction));
        track.addView(new View(this), new LinearLayout.LayoutParams(0, ui.dp(6), (float) (1d - fraction)));
        int share = (int) Math.round(100d * fraction);
        track.setContentDescription("기간 지출의 " + share + "%");
        ui.add(item, track, 6);
        ui.add(parent, item, 4);
    }

    private int lastDay(int week) { return Math.min((week + 1) * 7, month.lengthOfMonth()); }

    private String weekLabel(int week) { return (week * 7 + 1) + "–" + lastDay(week) + "일"; }

    private long weekStart(int week) { return millis(month.atDay(week * 7 + 1)); }

    private long weekEnd(int week) { return millis(month.atDay(lastDay(week)).plusDays(1)); }

    private void renderAdventure() {
        SsmGameEngine.PlayerProfile profile = snapshot.profile != null ? snapshot.profile : SsmGameEngine.loadProfile(this);
        long budget = LedgerPreferences.readBudget(this, month.toString());
        TerrainEngine.TerrainProfile terrain = TerrainEngine.build(month, snapshot.days, budget, readFixedBudget(), LocalDate.now());
        SsmGameEngine.WorldDef currentWorld = SsmGameEngine.worldById(profile.selectedWorld());

        // 모험 내부 3개 서브 탭 바: [ 캠프 | 도감 | 아이템 ]
        LinearLayout subTabBar = ui.row();
        subTabBar.setPadding(ui.dp(4), ui.dp(4), ui.dp(4), ui.dp(4));
        subTabBar.setBackground(ui.shape(SURFACE, 18, LINE));
        for (AdventureTab tab : AdventureTab.values()) {
            boolean selected = adventureTab == tab;
            TextView tabBtn = ui.text(tab.label, 13, selected ? SURFACE : INK, true);
            tabBtn.setGravity(Gravity.CENTER);
            tabBtn.setPadding(ui.dp(8), ui.dp(10), ui.dp(8), ui.dp(10));
            tabBtn.setBackground(ui.ripple(selected ? BRAND : SURFACE, 14, 0));
            tabBtn.setOnClickListener(v -> {
                if (adventureTab == tab) return;
                SsmHaptics.tick(v);
                adventureTab = tab;
                scrollPositions[Page.ADVENTURE.ordinal()] = 0;
                renderPage();
            });
            ui.weight(subTabBar, tabBtn, tab == AdventureTab.CAMP ? 0 : 4);
        }
        ui.add(content, subTabBar, 10);

        switch (adventureTab) {
            case CAMP -> renderAdventureCamp(profile, budget, terrain, currentWorld);
            case DEX -> renderAdventureDex(profile);
            case ITEMS -> renderAdventureItems(profile);
        }
    }

    /** 모험 > 캠프 탭: 프로필 · 캠핑 쉼터 · 주간 소비 보스전 · 미션 · 월드 지도 */
    private void renderAdventureCamp(SsmGameEngine.PlayerProfile profile, long budget,
                                     TerrainEngine.TerrainProfile terrain, SsmGameEngine.WorldDef currentWorld) {
        // 1. Player Profile & XP Progress Card
        LinearLayout profileCard = ui.column();
        profileCard.setPadding(ui.dp(18), ui.dp(18), ui.dp(18), ui.dp(18));
        profileCard.setBackground(ui.shape(BRAND_DARK, 26, 0));

        LinearLayout topRow = ui.row();
        ImageView catAvatar = new ImageView(this);
        android.graphics.Bitmap catBmp = PixelCatSprites.cat(
                PixelCatSprites.Pose.IDLE_0, profile.equippedHat(), profile.equippedScarf(), profile.equippedPack());
        catAvatar.setImageBitmap(android.graphics.Bitmap.createScaledBitmap(catBmp, ui.dp(72), ui.dp(60), false));
        catAvatar.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        catAvatar.setBackground(ui.shape(0x22f5f0df, 18, 0));
        catAvatar.setPadding(ui.dp(4), ui.dp(4), ui.dp(4), ui.dp(4));
        catAvatar.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        topRow.addView(catAvatar, new LinearLayout.LayoutParams(ui.dp(76), ui.dp(66)));

        LinearLayout infoCol = ui.column();
        LinearLayout badgeRow = ui.row();
        TextView lvBadge = ui.pixelLabel("Lv." + profile.level() + " 지출냥이", 14, GOLD);
        badgeRow.addView(lvBadge);
        TextView coinBadge = ui.pixelLabel("● " + profile.coinBalance() + " 코인", 12, BRAND_DARK);
        coinBadge.setPadding(ui.dp(10), ui.dp(3), ui.dp(10), ui.dp(3));
        coinBadge.setBackground(ui.shape(LIME, 99, 0));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-2, -2);
        clp.setMarginStart(ui.dp(8));
        badgeRow.addView(coinBadge, clp);
        infoCol.addView(badgeRow);
        ui.add(infoCol, ui.text("현재 지역 · " + currentWorld.name(), 12, HERO_MUTED, false), 4);
        ui.add(infoCol, ui.pixelLabel("XP " + profile.currentLevelXp() + " / " + profile.nextLevelXp(), 11, SURFACE), 6);

        LinearLayout xpTrack = ui.row();
        xpTrack.setBackground(ui.shape(0x30ffffff, 99, 0));
        float xpFrac = Math.max(0.03f, Math.min(1f, profile.currentLevelXp() / (float) Math.max(1, profile.nextLevelXp())));
        View xpFill = new View(this);
        xpFill.setBackground(ui.shape(GOLD, 99, 0));
        xpTrack.addView(xpFill, new LinearLayout.LayoutParams(0, ui.dp(7), xpFrac));
        xpTrack.addView(new View(this), new LinearLayout.LayoutParams(0, ui.dp(7), 1f - xpFrac));
        ui.add(infoCol, xpTrack, 4);
        ui.weight(topRow, infoCol, 14);
        profileCard.addView(topRow);

        int advFoundAnimals = 0;
        java.util.Set<String> advDisc = AdventureDex.discoveredIds(this);
        for (AnimalCatalog.Species sp : AnimalCatalog.ALL) {
            if (advDisc.contains(sp.dexId())) advFoundAnimals++;
        }
        String advTitle = WorldAdventureEngine.computeMonthlyTitle(
                snapshot.categories, snapshot.expense, budget, snapshot.count, advFoundAnimals);
        int mapPieces = WorldAdventureEngine.mapPieces(this);
        int streakDays = WorldAdventureEngine.checkInStreak(this);
        ui.add(profileCard, ui.text(String.format(Locale.KOREA, "칭호 · %s  |  출석 %d일  |  지도 %d/%d",
                advTitle, streakDays, mapPieces, WorldAdventureEngine.MAP_PIECES_TARGET), 11, GOLD, true), 10);

        List<String> badges = SsmGameEngine.unlockedAchievements(profile, snapshot, terrain);
        if (!badges.isEmpty()) {
            ui.add(profileCard, ui.text("업적 · " + String.join("  ·  ", badges), 11, HERO_MUTED, false), 6);
        }
        ui.add(content, profileCard, 12);

        // 2. Cozy Camping Shelter (PRD Section 16 + 13종 캠핑 소품 + 발견한 숲속 동물 놀러오기!)
        List<AnimalCatalog.Species> campVisitors = WorldAdventureEngine.pickCampVisitors(this);
        java.util.Set<String> placedCamp = WorldAdventureEngine.placedCampItems(this, profile.ownedItems());
        int ownedCampCount = AddictiveGameEngine.ownedCampItemCount(profile.ownedItems());
        AddictiveGameEngine.CampTier campTier = AddictiveGameEngine.campTierForOwnedCount(ownedCampCount);
        float campBonusMult = AddictiveGameEngine.totalCampRewardMultiplier(profile, placedCamp);
        float coinMult = AddictiveGameEngine.totalCoinMultiplier(profile, placedCamp);

        LinearLayout campCard = ui.card(0);
        campCard.setClipToOutline(true);
        LinearLayout campHead = ui.row();
        campHead.setPadding(ui.dp(18), ui.dp(14), ui.dp(18), ui.dp(8));
        LinearLayout campTitleCol = ui.column();
        campTitleCol.addView(ui.heading("지출냥이의 캠핑 쉼터", 17));
        ui.add(campTitleCol, ui.text(String.format(Locale.KOREA, "Lv.%d %s · 소품/동물을 탭해 보세요!",
                campTier.level(), campTier.name()), 11, MUTED, false), 2);
        ui.weight(campHead, campTitleCol, 0);
        TextView decorLink = ui.text("꾸미기 ›", 12, BRAND, true);
        decorLink.setPadding(ui.dp(10), ui.dp(4), ui.dp(10), ui.dp(4));
        decorLink.setBackground(ui.ripple(LIME_SOFT, 99, LIME_LINE));
        decorLink.setOnClickListener(v -> {
            SsmHaptics.tick(v);
            adventureTab = AdventureTab.ITEMS;
            scrollPositions[Page.ADVENTURE.ordinal()] = 0;
            renderPage();
        });
        campHead.addView(decorLink);
        campCard.addView(campHead);

        CampSceneView camp = new CampSceneView(this);
        boolean minimal = getSharedPreferences("visual_preferences", MODE_PRIVATE).getBoolean("game_minimal", false);
        camp.bind(profile, campVisitors, placedCamp, minimal);
        camp.setInteractionListener((msg, rewarded) -> {
            if (rewarded) refresh();
        });
        campCard.addView(camp, new LinearLayout.LayoutParams(-1, ui.dp(202)));
        ui.add(content, campCard, 14);

        // 2.05. ① 신비의 절약 알 부화장 & ② 돌발 레이드 / ⑨ 메가 로켓 피버 카드
        int unlockedWorldMaxTop = 0;
        for (int wi = 0; wi < SsmGameEngine.WORLDS.size(); wi++) {
            if (profile.level() >= SsmGameEngine.WORLDS.get(wi).requiredLevel()) unlockedWorldMaxTop = wi;
        }
        final int maxWorldForEgg = unlockedWorldMaxTop;
        DopamineEngine.EggState egg = DopamineEngine.loadEggState(this);
        int feverCharge = DopamineEngine.megaFeverCharge(this);
        LinearLayout eggCard = ui.card(18);
        LinearLayout eggHead = ui.row();
        ui.weight(eggHead, ui.heading("🥚 절약 알 부화장 · 피버 액션", 17), 0);
        TextView eggBadge = ui.pixelLabel(egg.tier().name + " " + egg.progress() + "%", 11, BRAND_DARK);
        eggBadge.setPadding(ui.dp(9), ui.dp(4), ui.dp(9), ui.dp(4));
        eggBadge.setBackground(ui.shape(egg.readyToHatch() ? GOLD : LIME_SOFT, 99, egg.readyToHatch() ? 0 : LIME_LINE));
        eggHead.addView(eggBadge);
        eggCard.addView(eggHead);
        ui.add(eggCard, ui.text(egg.tier().desc + " · 누적 " + egg.hatchedCount() + "마리 부화", 11, MUTED, false), 4);

        LinearLayout eggTrack = ui.row();
        eggTrack.setBackground(ui.shape(SOFT, 99, LINE));
        float eggFrac = Math.max(0.03f, Math.min(1f, egg.progress() / 100f));
        View eggFill = new View(this);
        eggFill.setBackground(ui.shape(egg.tier().color, 99, 0));
        eggTrack.addView(eggFill, new LinearLayout.LayoutParams(0, ui.dp(8), eggFrac));
        eggTrack.addView(new View(this), new LinearLayout.LayoutParams(0, ui.dp(8), Math.max(0f, 1f - eggFrac)));
        ui.add(eggCard, eggTrack, 8);

        LinearLayout eggBtns = ui.row();
        if (egg.readyToHatch()) {
            Button hatchBtn = ui.button("🥚 빠직! 알 부화하기!", true, v -> {
                SsmHaptics.confirm(v);
                DopamineEngine.HatchResult hr = DopamineEngine.hatchEgg(this, maxWorldForEgg);
                if (hr != null) DopamineDialogs.showEggHatch(this, ui, hr, this::refresh);
            });
            hatchBtn.setBackground(ui.ripple(GOLD, 12, 0));
            hatchBtn.setTextColor(BRAND_DARK);
            hatchBtn.setTextSize(12);
            ui.weight(eggBtns, hatchBtn, 0);
        } else {
            boolean canBoost = profile.coinBalance() >= 15;
            Button boostBtn = ui.button("알 쓰다듬기 +25% (15●)", canBoost, v -> {
                if (!canBoost || !SsmGameEngine.spendCoins(this, 15)) {
                    Toast.makeText(this, "코인이 부족해요", Toast.LENGTH_SHORT).show();
                    return;
                }
                SsmHaptics.confirm(v);
                DopamineEngine.addEggProgress(this, 25, null);
                refresh();
            });
            if (canBoost) {
                boostBtn.setBackground(ui.ripple(LIME_SOFT, 12, LIME_LINE));
                boostBtn.setTextColor(BRAND_DARK);
            }
            boostBtn.setTextSize(11);
            ui.weight(eggBtns, boostBtn, 0);
        }
        Button raidGo = ui.button("⚠️ 10초 레이드 출격", false, v -> {
            SsmHaptics.confirm(v);
            pendingStartRaid = true;
            open(Page.HOME);
        });
        raidGo.setBackground(ui.ripple(SOFT, 12, DANGER));
        raidGo.setTextColor(DANGER);
        raidGo.setTextSize(11);
        ui.weight(eggBtns, raidGo, 8);
        ui.add(eggCard, eggBtns, 8);

        Button feverBtn = ui.button(feverCharge >= 100
                ? "🚀 메가 로켓 피버 발동! (30초 무지개 동전 폭포)"
                : ("🚀 메가 로켓 피버 충전 중 (" + feverCharge + "%)"), feverCharge >= 100, v -> {
            if (!DopamineEngine.consumeMegaFever(this)) {
                Toast.makeText(this, "낚시·레이드·무지출로 피버를 100% 채워보세요!", Toast.LENGTH_SHORT).show();
                return;
            }
            SsmHaptics.confirm(v);
            pendingStartMegaFever = true;
            open(Page.HOME);
        });
        if (feverCharge >= 100) {
            feverBtn.setBackground(ui.ripple(GOLD, 14, 0));
            feverBtn.setTextColor(BRAND_DARK);
        }
        ui.add(eggCard, feverBtn, 8);
        ui.add(content, eggCard, 14);

        // 2.1. ③ 가챠 · ⑤ 도토리 주식 · ⑦ 캠프파이어 요리 · ⑥ 비밀섬 원정대 4종 아케이드 허브
        LinearLayout arcadeCard = ui.card(18);
        arcadeCard.addView(ui.heading("🔥 지출냥이 도파민 아케이드", 18));
        ui.add(arcadeCard, ui.text("전설 뽑기·무 주식·요리 버프·비밀섬 원정까지 절약 코인으로 즐겨보세요!", 12, MUTED, false), 4);

        LinearLayout arcRow1 = ui.row();
        Button gachaTile = ui.button("🎰 황금 캡슐 뽑기\n천장 " + DopamineEngine.gachaPityCount(this) + "/10", true,
                v -> DopamineDialogs.showGacha(this, ui, this::refresh));
        gachaTile.setBackground(ui.ripple(GOLD, 14, 0));
        gachaTile.setTextColor(BRAND_DARK);
        gachaTile.setTextSize(12);
        ui.weight(arcRow1, gachaTile, 0);

        Button stockTile = ui.button("📈 도토리 주식시장\n오전·오후 시세", false,
                v -> DopamineDialogs.showStockMarket(this, ui, this::refresh));
        stockTile.setBackground(ui.ripple(LIME_SOFT, 14, LIME_LINE));
        stockTile.setTextColor(BRAND_DARK);
        stockTile.setTextSize(12);
        ui.weight(arcRow1, stockTile, 8);
        ui.add(arcadeCard, arcRow1, 10);

        LinearLayout arcRow2 = ui.row();
        int cookCnt = DopamineEngine.discoveredRecipes(this).size();
        Button cookTile = ui.button("🍳 캠프파이어 요리\n도감 " + cookCnt + "/20", false,
                v -> DopamineDialogs.showCooking(this, ui, this::refresh));
        cookTile.setBackground(ui.ripple(SOFT, 14, LINE));
        cookTile.setTextColor(INK);
        cookTile.setTextSize(12);
        ui.weight(arcRow2, cookTile, 0);

        DopamineEngine.ActiveExpedition curExp = DopamineEngine.loadExpedition(this);
        String expSub = curExp.active()
                ? (curExp.ready(System.currentTimeMillis()) ? "🎁 보상 도착!" : ("⏳ " + curExp.remainMinutes(System.currentTimeMillis()) + "분"))
                : "3마리 파견";
        Button expTile = ui.button("🏝️ 비밀섬 원정대\n" + expSub, curExp.ready(System.currentTimeMillis()),
                v -> DopamineDialogs.showExpedition(this, ui, profile, placedCamp, this::refresh));
        expTile.setBackground(ui.ripple(curExp.ready(System.currentTimeMillis()) ? LIME : SOFT, 14,
                curExp.ready(System.currentTimeMillis()) ? 0 : LINE));
        expTile.setTextColor(BRAND_DARK);
        expTile.setTextSize(12);
        ui.weight(arcRow2, expTile, 8);
        ui.add(arcadeCard, arcRow2, 8);
        ui.add(content, arcadeCard, 14);

        // 2.2. ① 캠핑 쉼터 간식 놓기 & 희귀 동물 초대 + 답례품
        long nowMs = System.currentTimeMillis();
        AddictiveGameEngine.ActiveTreat activeTreat = AddictiveGameEngine.currentTreat(this, nowMs);
        LinearLayout treatCard = ui.card(18);
        LinearLayout treatHead = ui.row();
        ui.weight(treatHead, ui.heading("쉼터 간식 놓기", 18), 0);
        String treatBadgeStr = activeTreat.isActive(nowMs)
                ? String.format(Locale.KOREA, "%s · %d분 남음", activeTreat.treat().name(), activeTreat.remainingMinutes(nowMs))
                : "간식 비어있음";
        TextView treatBadge = ui.pixelLabel(treatBadgeStr, 11, activeTreat.isActive(nowMs) ? BRAND_DARK : MUTED);
        treatBadge.setPadding(ui.dp(9), ui.dp(4), ui.dp(9), ui.dp(4));
        treatBadge.setBackground(ui.shape(activeTreat.isActive(nowMs) ? GOLD : SOFT, 99, activeTreat.isActive(nowMs) ? 0 : LINE));
        treatHead.addView(treatBadge);
        treatCard.addView(treatHead);
        ui.add(treatCard, ui.text("간식을 놓아두면 희귀·반짝이(✨) 동물 친구들이 쉼터에 놀러 오고 답례 코인을 남겨요!", 12, MUTED, false), 4);
        if (activeTreat.treat() != null && activeTreat.giftReady() && !activeTreat.giftClaimed()) {
            Button claimGift = ui.button("동물 친구 답례품 상자 받기!", true, v -> {
                SsmHaptics.confirm(v);
                runOperation(() -> AddictiveGameEngine.claimTreatGift(this, campTier.level(), campBonusMult),
                        "쉼터 손님들의 답례 코인을 받았어요!");
            });
            claimGift.setBackground(ui.ripple(LIME, 14, 0));
            claimGift.setTextColor(BRAND_DARK);
            ui.add(treatCard, claimGift, 8);
        }
        int unlockedWorldMax = 0;
        for (int wi = 0; wi < SsmGameEngine.WORLDS.size(); wi++) {
            if (profile.level() >= SsmGameEngine.WORLDS.get(wi).requiredLevel()) unlockedWorldMax = wi;
        }
        final int maxWorldSnap = unlockedWorldMax;
        final boolean hasFireSet = AddictiveGameEngine.hasFireSet(profile, placedCamp);
        LinearLayout treatRow = null;
        for (int ti = 0; ti < AddictiveGameEngine.TREATS.size(); ti++) {
            if (ti % 2 == 0) {
                treatRow = ui.row();
                ui.add(treatCard, treatRow, 8);
            }
            AddictiveGameEngine.TreatDef td = AddictiveGameEngine.TREATS.get(ti);
            boolean canBuy = profile.coinBalance() >= td.price();
            LinearLayout tile = ui.column();
            tile.setPadding(ui.dp(10), ui.dp(8), ui.dp(10), ui.dp(8));
            tile.setBackground(ui.shape(SOFT, 14, LINE));
            tile.addView(ui.text(td.name(), 13, INK, true));
            ui.add(tile, ui.text(td.desc(), 10, MUTED, false), 2);
            Button buyTreat = ui.button(td.price() + "● 놓기", canBuy, v -> {
                if (!canBuy) {
                    Toast.makeText(this, "절약 코인이 부족해요", Toast.LENGTH_SHORT).show();
                    return;
                }
                SsmHaptics.confirm(v);
                runOperation(() -> {
                    if (AddictiveGameEngine.placeTreat(this, td.id(), maxWorldSnap, hasFireSet) == null) {
                        throw new IllegalStateException("코인이 부족해요");
                    }
                }, td.name() + "을(를) 놓았어요! 숲속 친구들이 놀러 왔어요!");
            });
            if (canBuy) {
                buyTreat.setBackground(ui.ripple(LIME, 10, 0));
                buyTreat.setTextColor(BRAND_DARK);
            }
            buyTreat.setTextSize(11);
            buyTreat.setMinHeight(ui.dp(34));
            buyTreat.setMinimumHeight(ui.dp(34));
            ui.add(tile, buyTreat, 6);
            ui.weight(treatRow, tile, ti % 2 == 0 ? 0 : 8);
        }
        ui.add(content, treatCard, 14);

        // 2.4. ③ 영수증 티켓 8비트 낚시터 & ④ 산행 점프 콤보 기록
        int fishTickets = AddictiveGameEngine.availableFishingTickets(this, LocalDate.now());
        int bestCombo = AddictiveGameEngine.bestJumpCombo(this);
        LinearLayout miniGameCard = ui.card(18);
        LinearLayout mgHead = ui.row();
        ui.weight(mgHead, ui.heading("달빛 호수 낚시터 · 점프 러시", 17), 0);
        TextView tkBadge = ui.pixelLabel("티켓 " + fishTickets + "장", 11, fishTickets > 0 ? BRAND_DARK : MUTED);
        tkBadge.setPadding(ui.dp(9), ui.dp(4), ui.dp(9), ui.dp(4));
        tkBadge.setBackground(ui.shape(fishTickets > 0 ? LIME : SOFT, 99, fishTickets > 0 ? 0 : LINE));
        mgHead.addView(tkBadge);
        miniGameCard.addView(mgHead);
        ui.add(miniGameCard, ui.text(String.format(Locale.KOREA,
                "매일 무료 2장 + 거래 1건당 1장! 누적 %d마리 낚음 · 점프 최고 콤보 x%d",
                AddictiveGameEngine.totalFishingCatches(this), bestCombo), 12, MUTED, false), 4);
        ui.add(miniGameCard, ui.text("팁: 홈 산행 화면의 지면을 탭하면 지출냥이가 점프해 공중 별사탕 콤보를 쌓아요!", 11, BRAND, true), 4);
        Button openFish = ui.button(fishTickets > 0 ? "🎣 8비트 낚시터 입장 (" + fishTickets + "회 가능)" : "🎣 낚시터 구경하기",
                fishTickets > 0, v -> showFishingDialog(profile, coinMult));
        if (fishTickets > 0) {
            openFish.setBackground(ui.ripple(LIME, 14, 0));
            openFish.setTextColor(BRAND_DARK);
        }
        ui.add(miniGameCard, openFish, 10);
        ui.add(content, miniGameCard, 14);

        // 2.6. ⑤ 오늘의 절약 베팅 도전장 (3배 잭팟)
        LocalDate today = LocalDate.now();
        AddictiveGameEngine.WagerStatus wagerStatus = AddictiveGameEngine.currentWagerStatus(this, today);
        LinearLayout wagerCard = ui.card(18);
        wagerCard.addView(ui.heading("오늘의 절약 베팅 도전장", 18));
        ui.add(wagerCard, ui.text("코인을 걸고 오늘 소비 목표를 지키면 다음 날 3배 잭팟(+35 XP)을 받아요!", 12, MUTED, false), 4);
        if (wagerStatus != null && wagerStatus.state() == AddictiveGameEngine.WagerState.CLAIMABLE_WIN) {
            ui.add(wagerCard, ui.text(String.format(Locale.KOREA, "🎉 %s [%s] 성공!!",
                    wagerStatus.wagerDate(), wagerStatus.def().title()), 14, BRAND, true), 8);
            Button jackpot = ui.button("3배 잭팟 +" + wagerStatus.def().rewardCoins() + "● 수령!", true, v -> {
                SsmHaptics.confirm(v);
                runOperation(() -> AddictiveGameEngine.claimWagerJackpot(this, today),
                        "절약 베팅 성공! 3배 잭팟 +" + wagerStatus.def().rewardCoins() + " 코인을 받았어요!");
            });
            jackpot.setBackground(ui.ripple(GOLD, 14, 0));
            jackpot.setTextColor(BRAND_DARK);
            ui.add(wagerCard, jackpot, 8);
        } else if (wagerStatus != null && wagerStatus.state() == AddictiveGameEngine.WagerState.ACTIVE_ON_TRACK) {
            ui.add(wagerCard, ui.text(String.format(Locale.KOREA, "⚔️ 진행 중: %s (성공 시 +%d●)",
                    wagerStatus.def().title(), wagerStatus.def().rewardCoins()), 13, BRAND_DARK, true), 8);
            ui.add(wagerCard, ui.text(String.format(Locale.KOREA, "현재 오늘 지출 %s · 자정까지 유지하면 내일 잭팟 수령!",
                    money(wagerStatus.todaySpend())), 11, BRAND, false), 3);
        } else {
            if (wagerStatus != null && (wagerStatus.state() == AddictiveGameEngine.WagerState.ACTIVE_FAILED
                    || wagerStatus.state() == AddictiveGameEngine.WagerState.SETTLED_LOST)) {
                ui.add(wagerCard, ui.text("이전 도전(" + wagerStatus.def().title() + ")은 아쉽게 실패했어요. 다시 도전해 볼까요?",
                        11, DANGER, true), 6);
                AddictiveGameEngine.clearSettledWager(this);
            }
            for (AddictiveGameEngine.WagerDef wd : AddictiveGameEngine.WAGERS) {
                boolean canStake = profile.coinBalance() >= wd.stakeCoins();
                LinearLayout wRow = ui.row();
                wRow.setPadding(0, ui.dp(6), 0, ui.dp(6));
                LinearLayout wCol = ui.column();
                wCol.addView(ui.text(wd.title(), 13, INK, true));
                ui.add(wCol, ui.text(String.format(Locale.KOREA, "%s · %d● → %d●",
                        wd.ruleDesc(), wd.stakeCoins(), wd.rewardCoins()), 11, MUTED, false), 2);
                ui.weight(wRow, wCol, 0);
                Button betBtn = ui.button(wd.stakeCoins() + "● 도전", canStake, v -> {
                    if (!canStake) {
                        Toast.makeText(this, "베팅할 코인이 부족해요", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    SsmHaptics.confirm(v);
                    runOperation(() -> {
                        if (!AddictiveGameEngine.placeWager(this, wd.id(), today)) {
                            throw new IllegalStateException("베팅을 등록할 수 없어요");
                        }
                    }, wd.title() + " 시작! 자정까지 지켜내면 +" + wd.rewardCoins() + "●!");
                });
                if (canStake) {
                    betBtn.setBackground(ui.ripple(LIME, 12, 0));
                    betBtn.setTextColor(BRAND_DARK);
                }
                betBtn.setTextSize(11);
                betBtn.setMinHeight(ui.dp(36));
                betBtn.setMinimumHeight(ui.dp(36));
                wRow.addView(betBtn);
                ui.add(wagerCard, wRow, 2);
            }
        }
        ui.add(content, wagerCard, 14);

        // 2.8. ⑥ 오늘의 지출냥이 한 줄 일기
        List<Transaction> todayTxs = List.of();
        try (TransactionDb db = new TransactionDb(this)) {
            long tStart = today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
            long tEnd = today.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
            todayTxs = db.getTransactions(tStart, tEnd, null, null, null, 50);
        } catch (RuntimeException ignored) { }
        AnimalCatalog.Species campPartner = WorldAdventureEngine.selectedPartner(this);
        LinearLayout todayDiaryCard = ui.bentoCard(LIME_SOFT, LIME_LINE, 16);
        todayDiaryCard.addView(ui.text("📜 오늘의 지출냥이 한 줄 일기", 12, BRAND, true));
        ui.add(todayDiaryCard, ui.text(AddictiveGameEngine.generateDailyDiary(
                today, todayTxs, campPartner != null ? campPartner.name() : "", isAmountHidden()), 13, BRAND_DARK, false), 4);
        ui.add(content, todayDiaryCard, 14);

        // 3. ③ 주간 소비 보스전 미니 챌린지
        String topCat = (snapshot.categories != null && !snapshot.categories.isEmpty())
                ? snapshot.categories.get(0).name() : "기타";
        WorldAdventureEngine.WeeklyBoss boss = WorldAdventureEngine.loadWeeklyBoss(this, topCat, LocalDate.now());
        LinearLayout bossCard = ui.card(18);
        LinearLayout bossHead = ui.row();
        ui.weight(bossHead, ui.heading("주간 소비 보스전", 18), 0);
        TextView bossTag = ui.pixelLabel(boss.defeated() ? "토벌 완료!" : "HP " + boss.currentHp() + "/" + boss.maxHp(),
                11, boss.defeated() ? BRAND_DARK : SURFACE);
        bossTag.setPadding(ui.dp(10), ui.dp(4), ui.dp(10), ui.dp(4));
        bossTag.setBackground(ui.shape(boss.defeated() ? LIME : DANGER, 99, 0));
        bossHead.addView(bossTag);
        bossCard.addView(bossHead);
        ui.add(bossCard, ui.text(String.format(Locale.KOREA, "이번 주 보스 · %s (%s 1위)", boss.name(), boss.category()),
                14, INK, true), 6);
        ui.add(bossCard, ui.text("모험 중 유혹 상인 격퇴·보물지도 수집·월드 기믹으로 보스 HP를 깎아 토벌하세요!", 12, MUTED, false), 3);

        LinearLayout hpTrack = ui.row();
        hpTrack.setBackground(ui.shape(SOFT, 99, LINE));
        float hpFrac = Math.max(0.02f, Math.min(1f, boss.currentHp() / (float) boss.maxHp()));
        View hpFill = new View(this);
        hpFill.setBackground(ui.shape(boss.defeated() ? LIME : DANGER, 99, 0));
        hpTrack.addView(hpFill, new LinearLayout.LayoutParams(0, ui.dp(9), hpFrac));
        hpTrack.addView(new View(this), new LinearLayout.LayoutParams(0, ui.dp(9), Math.max(0f, 1f - hpFrac)));
        ui.add(bossCard, hpTrack, 8);

        if (boss.defeated() && !boss.claimed()) {
            Button claimBoss = ui.button("💥 보스 토벌 배수 잭팟 수령! (기본 +50●)", true, v -> {
                SsmHaptics.confirm(v);
                DopamineEngine.JackpotBreakdown bd = DopamineEngine.computeJackpotBreakdown(
                        this, 50, profile, placedCamp, new java.util.Random());
                WorldAdventureEngine.claimWeeklyBossReward(this, LocalDate.now());
                int extra = Math.max(0, bd.finalCoins() - 50);
                if (extra > 0) {
                    SsmGameEngine.grantReward(this, "boss_jkp:" + System.currentTimeMillis(),
                            "boss_jackpot", 15, extra, LocalDate.now().toString());
                }
                DopamineDialogs.showBalatroJackpot(this, ui, boss.name() + " 토벌 잭팟!", bd, this::refresh);
            });
            claimBoss.setBackground(ui.ripple(LIME, 14, 0));
            claimBoss.setTextColor(BRAND_DARK);
            ui.add(bossCard, claimBoss, 10);
        } else if (boss.claimed()) {
            ui.add(bossCard, ui.text("이번 주 보스 토벌 보상을 수령했어요! 다음 주 월요일에 새 보스가 등장해요.", 11, BRAND, true), 8);
        }
        ui.add(content, bossCard, 14);

        // 4. Missions & Reward Chests (PRD Sections 12 & 17)
        LinearLayout missionCard = ui.card(18);
        missionCard.addView(ui.heading("미션과 보상 상자", 18));
        List<SsmGameEngine.MissionStatus> missions = SsmGameEngine.evaluateMissions(this, snapshot, terrain, LocalDate.now());
        for (SsmGameEngine.MissionStatus m : missions) {
            LinearLayout row = ui.row();
            row.setPadding(0, ui.dp(10), 0, ui.dp(10));
            LinearLayout copy = ui.column();
            copy.addView(ui.text(m.title(), 14, INK, true));
            ui.add(copy, ui.text(m.detail() + " · +" + m.xpReward() + " XP · +" + m.coinReward() + " 코인", 11, MUTED, false), 2);
            ui.weight(row, copy, 0);

            if (m.claimed()) {
                TextView done = ui.pixelLabel("수령 완료", 11, MUTED);
                done.setPadding(ui.dp(9), ui.dp(5), ui.dp(9), ui.dp(5));
                done.setBackground(ui.shape(MIST, 99, 0));
                row.addView(done);
            } else if (m.completed()) {
                Button claim = ui.button("상자 열기", true, v -> RewardChestDialog.show(
                        this, ui, privateDialogs, m, this::refresh));
                claim.setBackground(ui.ripple(LIME, 12, 0));
                claim.setTextColor(BRAND_DARK);
                claim.setTextSize(12);
                claim.setMinHeight(ui.dp(38));
                claim.setMinimumHeight(ui.dp(38));
                SsmHaptics.attachSpringPress(claim, 0.94f);
                row.addView(claim);
            } else {
                TextView status = ui.text(m.estimated() ? "진행 중" : "미달성", 11, MUTED, true);
                status.setPadding(ui.dp(9), ui.dp(5), ui.dp(9), ui.dp(5));
                status.setBackground(ui.shape(SOFT, 99, 0));
                row.addView(status);
            }
            ui.add(missionCard, row, 4);
        }
        ui.add(content, missionCard, 14);

        // 5. 10 Adventure Worlds Map (PRD Section 14)
        LinearLayout worldCard = ui.card(18);
        worldCard.addView(ui.heading("산행 월드 지도 (10개 지역)", 18));
        ui.add(worldCard, ui.text("레벨이 오르면 새로운 산행 지역과 고유 동물 10종이 해금돼요.", 12, MUTED, false), 4);
        for (SsmGameEngine.WorldDef w : SsmGameEngine.WORLDS) {
            boolean unlocked = profile.level() >= w.requiredLevel();
            boolean active = w.id().equals(profile.selectedWorld());
            LinearLayout row = ui.row();
            row.setPadding(ui.dp(10), ui.dp(10), ui.dp(10), ui.dp(10));
            row.setBackground(ui.shape(active ? LIME_SOFT : (unlocked ? SURFACE : MIST), 16, active ? LIME_LINE : LINE));

            View swatch = new View(this);
            swatch.setBackground(ui.shape(w.grassColor(), 8, BRAND_DARK));
            row.addView(swatch, new LinearLayout.LayoutParams(ui.dp(24), ui.dp(24)));

            LinearLayout copy = ui.column();
            copy.addView(ui.text(w.name(), 14, unlocked ? INK : MUTED, true));
            ui.add(copy, ui.text(w.subtitle(), 11, MUTED, false), 2);
            ui.weight(row, copy, 10);

            if (active) {
                TextView tag = ui.pixelLabel("탐험 중", 11, SURFACE);
                tag.setPadding(ui.dp(9), ui.dp(5), ui.dp(9), ui.dp(5));
                tag.setBackground(ui.shape(BRAND, 99, 0));
                row.addView(tag);
            } else if (unlocked) {
                Button select = ui.button("이동", false, v -> {
                    SsmHaptics.confirm(v);
                    runOperation(() -> SsmGameEngine.selectWorld(this, w.id()), w.name() + "으로 출발합니다!");
                });
                select.setTextSize(12);
                select.setMinHeight(ui.dp(36));
                select.setMinimumHeight(ui.dp(36));
                row.addView(select);
            } else {
                TextView lock = ui.pixelLabel("Lv." + w.requiredLevel(), 11, MUTED);
                lock.setPadding(ui.dp(8), ui.dp(4), ui.dp(8), ui.dp(4));
                lock.setBackground(ui.shape(SURFACE, 99, LINE));
                row.addView(lock);
            }
            ui.add(worldCard, row, 8);
        }
        ui.add(content, worldCard, 14);
    }

    /** 모험 > 도감 탭: 100종 숲속 동물 도감(동행 파트너 지정) + 탐험 구역 · 희귀 현상 도감 */
    private void renderAdventureDex(SsmGameEngine.PlayerProfile profile) {
        java.util.Set<String> discovered = AdventureDex.discoveredIds(this);
        int animalFoundTotal = 0;
        for (AnimalCatalog.Species sp : AnimalCatalog.ALL) {
            if (discovered.contains(sp.dexId())) animalFoundTotal++;
        }
        int foundCount = 0;
        int worldFeatureTotal = 0;
        for (AdventureDex.Entry e : AdventureDex.CATALOG) {
            if ("동물".equals(e.group())) continue;
            worldFeatureTotal++;
            if (discovered.contains(e.id())) foundCount++;
        }

        // 상단 도감 전체 요약 바
        int shinyTotal = AddictiveGameEngine.shinyCount(this);
        LinearLayout dexSummary = ui.row();
        dexSummary.setPadding(ui.dp(16), ui.dp(12), ui.dp(16), ui.dp(12));
        dexSummary.setBackground(ui.shape(BRAND_DARK, 20, 0));
        LinearLayout sumCol = ui.column();
        sumCol.addView(ui.pixelLabel("전체 도감 수집 현황", 11, GOLD));
        ui.add(sumCol, ui.text(String.format(Locale.KOREA, "동물 %d/100 · 반짝이 ✨%d · 구역 %d/%d",
                animalFoundTotal, shinyTotal, foundCount, worldFeatureTotal), 13, SURFACE, true), 2);
        ui.weight(dexSummary, sumCol, 0);
        TextView totalPill = ui.pixelLabel((animalFoundTotal + foundCount) + " / " + (AnimalCatalog.ALL.size() + worldFeatureTotal),
                12, BRAND_DARK);
        totalPill.setPadding(ui.dp(10), ui.dp(5), ui.dp(10), ui.dp(5));
        totalPill.setBackground(ui.shape(LIME, 99, 0));
        dexSummary.addView(totalPill);
        ui.add(content, dexSummary, 12);

        // 0.5. ⑩ 히든 업적(???) & 황금 트로피 진열장 15종 카드
        DopamineEngine.evaluateAutoTrophies(this, profile, animalFoundTotal);
        java.util.Set<String> uTrophies = DopamineEngine.unlockedTrophies(this);
        java.util.Set<String> cTrophies = DopamineEngine.claimedTrophies(this);
        int unclaimedTrophies = Math.max(0, uTrophies.size() - cTrophies.size());
        LinearLayout trophyCard = ui.bentoCard(LIME_SOFT, GOLD, 16);
        LinearLayout trRow = ui.row();
        LinearLayout trCol = ui.column();
        trCol.addView(ui.heading("🏆 히든 업적 & 황금 트로피 진열장", 16));
        ui.add(trCol, ui.text(String.format(Locale.KOREA, "달성 %d / %d개 · 요리 도감 %d/20",
                uTrophies.size(), DopamineEngine.TROPHIES.size(), DopamineEngine.discoveredRecipes(this).size()),
                12, MUTED, false), 2);
        ui.weight(trRow, trCol, 0);
        final int trophyAniCount = animalFoundTotal;
        Button openTrophy = ui.button(unclaimedTrophies > 0 ? ("보상 " + unclaimedTrophies + "건!") : "진열장 ›",
                unclaimedTrophies > 0,
                v -> DopamineDialogs.showTrophies(this, ui, profile, trophyAniCount, this::refresh));
        if (unclaimedTrophies > 0) {
            openTrophy.setBackground(ui.ripple(GOLD, 12, 0));
            openTrophy.setTextColor(BRAND_DARK);
        }
        openTrophy.setTextSize(11);
        openTrophy.setMinHeight(ui.dp(36));
        openTrophy.setMinimumHeight(ui.dp(36));
        trRow.addView(openTrophy);
        trophyCard.addView(trRow);
        ui.add(content, trophyCard, 12);

        // 1. 월드별 100종 숲속 동물 친구 도감 (월드 1~10 각 10종, 실제 8비트 픽셀 썸네일!)
        int activeWorldIdx = selectedDexWorld >= 0 && selectedDexWorld < SsmGameEngine.WORLDS.size()
                ? selectedDexWorld : AnimalCatalog.worldIndexOf(profile.selectedWorld());

        LinearLayout animalDexCard = ui.card(18);
        LinearLayout aniDexHead = ui.row();
        ui.weight(aniDexHead, ui.heading("숲속 동물 도감", 18), 0);
        TextView aniDexBadge = ui.pixelLabel(animalFoundTotal + " / " + AnimalCatalog.ALL.size(), 11, BRAND_DARK);
        aniDexBadge.setPadding(ui.dp(10), ui.dp(4), ui.dp(10), ui.dp(4));
        aniDexBadge.setBackground(ui.shape(GOLD, 99, 0));
        aniDexHead.addView(aniDexBadge);
        animalDexCard.addView(aniDexHead);
        ui.add(animalDexCard, ui.text("발견한 동물을 탭하면 동행 파트너로 함께 산행해요! 친밀도 ♥3 이상이면 버프가 2배 강화돼요.", 12, MUTED, false), 4);
        AnimalCatalog.Species activePartner = WorldAdventureEngine.selectedPartner(this);
        if (activePartner != null) {
            TextView partnerLine = ui.text(String.format(Locale.KOREA, "★ 동행 파트너: %s (%s)",
                    activePartner.name(), WorldAdventureEngine.partnerBuffLabel(this, activePartner)), 12, BRAND, true);
            partnerLine.setPadding(ui.dp(10), ui.dp(6), ui.dp(10), ui.dp(6));
            partnerLine.setBackground(ui.shape(LIME_SOFT, 12, LIME_LINE));
            ui.add(animalDexCard, partnerLine, 8);
        }

        // W1~W10 전체를 한눈에 보고 바로 이동하는 2줄 x 5열 월드 선택 그리드 (스크롤 초기화 버그 해결)
        LinearLayout worldGridRow = null;
        for (int wi = 0; wi < SsmGameEngine.WORLDS.size(); wi++) {
            if (wi % 5 == 0) {
                worldGridRow = ui.row();
                ui.add(animalDexCard, worldGridRow, wi == 0 ? 10 : 6);
            }
            SsmGameEngine.WorldDef wd = SsmGameEngine.WORLDS.get(wi);
            boolean sel = (wi == activeWorldIdx);
            boolean locked = profile.level() < wd.requiredLevel();
            int wFound = 0;
            for (AnimalCatalog.Species sp : AnimalCatalog.byWorld(wi)) {
                if (discovered.contains(sp.dexId())) wFound++;
            }
            final int targetIdx = wi;
            LinearLayout wCell = ui.column();
            wCell.setGravity(Gravity.CENTER);
            wCell.setPadding(ui.dp(4), ui.dp(6), ui.dp(4), ui.dp(6));
            wCell.setBackground(ui.ripple(sel ? BRAND : (locked ? SOFT : LIME_SOFT), 12,
                    sel ? 0 : (locked ? LINE : LIME_LINE)));
            wCell.addView(ui.text("W" + (wi + 1), 12, sel ? SURFACE : (locked ? MUTED : BRAND_DARK), true));
            wCell.addView(ui.text(String.format(Locale.KOREA, "%d/10", wFound), 10,
                    sel ? HERO_MUTED : (locked ? MUTED : BRAND), false));
            wCell.setOnClickListener(v -> {
                selectedDexWorld = targetIdx;
                renderPage();
            });
            ui.weight(worldGridRow, wCell, wi % 5 == 0 ? 0 : 5);
        }

        SsmGameEngine.WorldDef inspectedWorld = SsmGameEngine.WORLDS.get(activeWorldIdx);
        boolean worldLocked = profile.level() < inspectedWorld.requiredLevel();
        LinearLayout worldNavRow = ui.row();
        Button prevW = ui.button("◀", activeWorldIdx > 0, v -> {
            selectedDexWorld = Math.max(0, activeWorldIdx - 1);
            renderPage();
        });
        prevW.setTextSize(12);
        prevW.setMinHeight(ui.dp(34));
        prevW.setMinimumHeight(ui.dp(34));
        prevW.setPadding(ui.dp(10), ui.dp(2), ui.dp(10), ui.dp(2));
        prevW.setEnabled(activeWorldIdx > 0);
        worldNavRow.addView(prevW);

        LinearLayout worldTitleCol = ui.column();
        worldTitleCol.setGravity(Gravity.CENTER);
        worldTitleCol.addView(ui.text(String.format(Locale.KOREA, "W%d · %s", activeWorldIdx + 1, inspectedWorld.name()),
                13, INK, true));
        String worldHint = worldLocked
                ? String.format(Locale.KOREA, "Lv.%d 해금 · 고유 동물 10종", inspectedWorld.requiredLevel())
                : "서식 동물 10종 · 첫 만남 +10 XP · +5●";
        worldTitleCol.addView(ui.text(worldHint, 11, worldLocked ? BRAND : MUTED, false));
        ui.weight(worldNavRow, worldTitleCol, 6);

        Button nextW = ui.button("▶", activeWorldIdx < SsmGameEngine.WORLDS.size() - 1, v -> {
            selectedDexWorld = Math.min(SsmGameEngine.WORLDS.size() - 1, activeWorldIdx + 1);
            renderPage();
        });
        nextW.setTextSize(12);
        nextW.setMinHeight(ui.dp(34));
        nextW.setMinimumHeight(ui.dp(34));
        nextW.setPadding(ui.dp(10), ui.dp(2), ui.dp(10), ui.dp(2));
        nextW.setEnabled(activeWorldIdx < SsmGameEngine.WORLDS.size() - 1);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(-2, -2);
        nlp.setMarginStart(ui.dp(6));
        worldNavRow.addView(nextW, nlp);
        ui.add(animalDexCard, worldNavRow, 10);

        List<AnimalCatalog.Species> worldAnimals = AnimalCatalog.byWorld(activeWorldIdx);
        LinearLayout aniGridRow = null;
        for (int idx = 0; idx < worldAnimals.size(); idx++) {
            if (idx % 2 == 0) {
                aniGridRow = ui.row();
                ui.add(animalDexCard, aniGridRow, 7);
            }
            AnimalCatalog.Species sp = worldAnimals.get(idx);
            boolean found = discovered.contains(sp.dexId());
            boolean shinyFound = AddictiveGameEngine.isShinyFound(this, sp.id());
            int affLv = AddictiveGameEngine.affinityLevel(this, sp.id());
            boolean isPartner = activePartner != null && activePartner.id().equals(sp.id());
            int dexNo = activeWorldIdx * 10 + idx + 1;

            LinearLayout cell = ui.row();
            cell.setPadding(ui.dp(8), ui.dp(7), ui.dp(8), ui.dp(7));
            cell.setBackground(ui.ripple(isPartner ? GOLD : (found ? LIME_SOFT : SOFT), 14,
                    isPartner ? BRAND : (shinyFound ? GOLD : (found ? LIME_LINE : LINE))));
            if (found) {
                cell.setOnClickListener(v -> {
                    SsmHaptics.confirm(v);
                    if (isPartner) {
                        WorldAdventureEngine.setSelectedPartner(this, "");
                        Toast.makeText(this, sp.name() + " 동행을 해제했어요", Toast.LENGTH_SHORT).show();
                    } else {
                        WorldAdventureEngine.setSelectedPartner(this, sp.id());
                        Toast.makeText(this, sp.name() + "(" + sp.motionKind().label + ")을(를) 동행 파트너로 지정했어요! ("
                                + WorldAdventureEngine.partnerBuffLabel(this, sp) + ")", Toast.LENGTH_SHORT).show();
                    }
                    renderPage();
                });
            }

            ImageView icon = new ImageView(this);
            android.graphics.Bitmap rawBmp = found ? AnimalCatalog.sprite(sp, 0, shinyFound) : AnimalCatalog.silhouette(sp);
            icon.setImageBitmap(android.graphics.Bitmap.createScaledBitmap(rawBmp, ui.dp(36), ui.dp(32), false));
            icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            cell.addView(icon, new LinearLayout.LayoutParams(ui.dp(36), ui.dp(32)));

            LinearLayout meta = ui.column();
            String subTop = isPartner ? "★ 동행" : String.format(Locale.KOREA, "#%03d · %s", dexNo, sp.sizeTier().label);
            if (found && affLv > 0) subTop += " ♥" + affLv;
            meta.addView(ui.text(subTop, 10, isPartner ? BRAND_DARK : MUTED, isPartner));
            meta.addView(ui.text(found ? ((shinyFound ? "✨ " : "") + sp.name()) : "???",
                    12, found ? BRAND_DARK : MUTED, found));
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, -2, 1f);
            mlp.setMarginStart(ui.dp(8));
            cell.addView(meta, mlp);

            ui.weight(aniGridRow, cell, idx % 2 == 0 ? 0 : 8);
        }
        ui.add(content, animalDexCard, 14);

        // 1.5. ⑤ 동물 도감 마일스톤 보상 (10 / 25 / 50 / 75 / 100종 달성 시 대량 XP · 코인!)
        LinearLayout milestoneCard = ui.card(18);
        milestoneCard.addView(ui.heading("동물 도감 마일스톤 보상", 18));
        ui.add(milestoneCard, ui.text("동물 친구를 많이 발견할수록 대량 XP와 코인을 받아 새 월드를 빠르게 열 수 있어요!", 12, MUTED, false), 4);
        for (WorldAdventureEngine.DexMilestone ms : WorldAdventureEngine.DEX_MILESTONES) {
            boolean reached = animalFoundTotal >= ms.requiredAnimals();
            boolean claimed = WorldAdventureEngine.isMilestoneClaimed(this, ms.requiredAnimals());
            LinearLayout row = ui.row();
            row.setPadding(0, ui.dp(8), 0, ui.dp(8));
            LinearLayout copy = ui.column();
            copy.addView(ui.text(ms.label(), 13, INK, true));
            ui.add(copy, ui.text(String.format(Locale.KOREA, "+%d XP · +%d 코인", ms.xpReward(), ms.coinReward()),
                    11, MUTED, false), 2);
            ui.weight(row, copy, 0);
            if (claimed) {
                TextView done = ui.pixelLabel("수령 완료", 11, MUTED);
                done.setPadding(ui.dp(9), ui.dp(5), ui.dp(9), ui.dp(5));
                done.setBackground(ui.shape(MIST, 99, 0));
                row.addView(done);
            } else if (reached) {
                final int foundSnapshot = animalFoundTotal;
                Button claim = ui.button("보상 받기", true, v -> {
                    SsmHaptics.confirm(v);
                    runOperation(() -> WorldAdventureEngine.claimDexMilestone(this, ms, foundSnapshot),
                            ms.label() + " 마일스톤 보상을 받았어요!");
                });
                claim.setBackground(ui.ripple(LIME, 12, 0));
                claim.setTextColor(BRAND_DARK);
                claim.setTextSize(12);
                claim.setMinHeight(ui.dp(36));
                claim.setMinimumHeight(ui.dp(36));
                row.addView(claim);
            } else {
                TextView prog = ui.pixelLabel(animalFoundTotal + "/" + ms.requiredAnimals(), 11, MUTED);
                prog.setPadding(ui.dp(9), ui.dp(5), ui.dp(9), ui.dp(5));
                prog.setBackground(ui.shape(SOFT, 99, 0));
                row.addView(prog);
            }
            ui.add(milestoneCard, row, 4);
        }
        ui.add(content, milestoneCard, 14);

        // 2. 탐험 구역 & 희귀 현상 도감
        LinearLayout dexCard = ui.card(18);
        LinearLayout dexHead = ui.row();
        ui.weight(dexHead, ui.heading("탐험 구역 · 희귀 현상 도감", 18), 0);
        TextView dexBadge = ui.pixelLabel(foundCount + " / " + worldFeatureTotal, 11, BRAND_DARK);
        dexBadge.setPadding(ui.dp(10), ui.dp(4), ui.dp(10), ui.dp(4));
        dexBadge.setBackground(ui.shape(LIME, 99, 0));
        dexHead.addView(dexBadge);
        dexCard.addView(dexHead);
        ui.add(dexCard, ui.text("모험 중 새로운 구역과 희귀 현상을 발견하면 보너스(+10 XP · +5 코인)를 받아요.", 12, MUTED, false), 4);
        for (String group : new String[]{"구역", "현상"}) {
            String groupTitle = "구역".equals(group) ? "탐험 구역" : "희귀 현상 · 가계부 이벤트";
            ui.add(dexCard, ui.text(groupTitle, 12, BRAND_DARK, true), 10);
            LinearLayout gridRow = null;
            int col = 0;
            for (AdventureDex.Entry entry : AdventureDex.CATALOG) {
                if (!group.equals(entry.group())) continue;
                if (col % 3 == 0) {
                    gridRow = ui.row();
                    ui.add(dexCard, gridRow, 6);
                }
                boolean found = discovered.contains(entry.id());
                TextView chip = ui.text(found ? "✓ " + entry.label() : "??? ", 11, found ? BRAND_DARK : MUTED, found);
                chip.setGravity(Gravity.CENTER);
                chip.setPadding(ui.dp(6), ui.dp(7), ui.dp(6), ui.dp(7));
                chip.setBackground(ui.shape(found ? LIME_SOFT : SOFT, 12, found ? LIME_LINE : LINE));
                ui.weight(gridRow, chip, col % 3 == 0 ? 0 : 6);
                col++;
            }
            while (gridRow != null && col % 3 != 0) {
                ui.weight(gridRow, new View(this), 6);
                col++;
            }
        }
        ui.add(content, dexCard, 14);
    }

    /** 모험 > 아이템 탭: 실시간 캠핑 쉼터 미리보기 · 캠핑 쉼터 꾸미기(13종) · 리워드 옷장 · 착용 장비 상점 */
    private void renderAdventureItems(SsmGameEngine.PlayerProfile profile) {
        List<AnimalCatalog.Species> campVisitors = WorldAdventureEngine.pickCampVisitors(this);
        java.util.Set<String> placedCamp = WorldAdventureEngine.placedCampItems(this, profile.ownedItems());

        // 1. 보유 코인 & 실시간 캠핑 쉼터 미리보기
        LinearLayout previewCard = ui.card(0);
        previewCard.setClipToOutline(true);
        LinearLayout previewHead = ui.row();
        previewHead.setPadding(ui.dp(16), ui.dp(12), ui.dp(16), ui.dp(10));
        ui.weight(previewHead, ui.heading("쉼터 미리보기", 16), 0);
        TextView coinPill = ui.pixelLabel("보유 ● " + profile.coinBalance() + " 코인", 12, BRAND_DARK);
        coinPill.setPadding(ui.dp(10), ui.dp(4), ui.dp(10), ui.dp(4));
        coinPill.setBackground(ui.shape(GOLD, 99, 0));
        previewHead.addView(coinPill);
        previewCard.addView(previewHead);

        CampSceneView previewCamp = new CampSceneView(this);
        boolean minimal = getSharedPreferences("visual_preferences", MODE_PRIVATE).getBoolean("game_minimal", false);
        previewCamp.bind(profile, campVisitors, placedCamp, minimal);
        previewCard.addView(previewCamp, new LinearLayout.LayoutParams(-1, ui.dp(160)));
        ui.add(content, previewCard, 12);

        // 1.5. ⑧ 장비 & 캠핑 쉼터 세트 시너지 효과 카드
        List<AddictiveGameEngine.SetSynergy> activeSyns = AddictiveGameEngine.activeSynergies(profile, placedCamp);
        java.util.Set<String> activeSynIds = new java.util.LinkedHashSet<>();
        for (AddictiveGameEngine.SetSynergy s : activeSyns) activeSynIds.add(s.id());
        java.util.Set<String> equippedGear = new java.util.LinkedHashSet<>();
        if (profile.equippedHat() != null) equippedGear.add(profile.equippedHat());
        if (profile.equippedScarf() != null) equippedGear.add(profile.equippedScarf());
        if (profile.equippedPack() != null) equippedGear.add(profile.equippedPack());

        LinearLayout synCard = ui.card(18);
        LinearLayout synHead = ui.row();
        ui.weight(synHead, ui.heading("장비 · 쉼터 세트 시너지", 17), 0);
        TextView synBadge = ui.pixelLabel(activeSyns.size() + " / " + AddictiveGameEngine.SYNERGIES.size() + " 발동",
                11, activeSyns.isEmpty() ? MUTED : BRAND_DARK);
        synBadge.setPadding(ui.dp(9), ui.dp(4), ui.dp(9), ui.dp(4));
        synBadge.setBackground(ui.shape(activeSyns.isEmpty() ? SOFT : LIME, 99, activeSyns.isEmpty() ? LINE : 0));
        synHead.addView(synBadge);
        synCard.addView(synHead);
        ui.add(synCard, ui.text("같은 테마의 장비 3종을 착용하거나 캠핑 소품 3종을 함께 배치하면 강력한 세트 버프가 발동해요!", 11, MUTED, false), 4);
        for (AddictiveGameEngine.SetSynergy syn : AddictiveGameEngine.SYNERGIES) {
            boolean on = activeSynIds.contains(syn.id());
            java.util.Set<String> src = syn.isCampSet() ? placedCamp : equippedGear;
            int have = 0;
            for (String req : syn.requiredItemIds()) if (src.contains(req)) have++;
            LinearLayout sRow = ui.row();
            sRow.setPadding(ui.dp(10), ui.dp(8), ui.dp(10), ui.dp(8));
            sRow.setBackground(ui.shape(on ? LIME_SOFT : SOFT, 12, on ? LIME_LINE : LINE));
            LinearLayout sCol = ui.column();
            sCol.addView(ui.text((on ? "✨ " : "") + syn.name(), 13, on ? BRAND_DARK : INK, true));
            ui.add(sCol, ui.text(syn.effectLabel(), 11, on ? BRAND : MUTED, false), 2);
            ui.weight(sRow, sCol, 0);
            TextView st = ui.pixelLabel(on ? "발동 중" : (have + "/" + syn.requiredItemIds().size()),
                    11, on ? SURFACE : MUTED);
            st.setPadding(ui.dp(8), ui.dp(4), ui.dp(8), ui.dp(4));
            st.setBackground(ui.shape(on ? BRAND : SURFACE, 99, on ? 0 : LINE));
            sRow.addView(st);
            ui.add(synCard, sRow, 6);
        }
        ui.add(content, synCard, 12);

        // 1.7. ⑧ 지출냥이 6종 전설 털색·진화 스킨 변신 카드
        java.util.Set<String> dexIdsForSkin = AdventureDex.discoveredIds(this);
        int foundAniCount = 0;
        for (AnimalCatalog.Species sp : AnimalCatalog.ALL) if (dexIdsForSkin.contains(sp.dexId())) foundAniCount++;
        String activeSkin = DopamineEngine.selectedSkinId(this);
        LinearLayout skinCard = ui.card(18);
        skinCard.addView(ui.heading("🐱 지출냥이 털색 · 진화 스킨 (6종)", 17));
        ui.add(skinCard, ui.text("업적을 달성하면 특별한 털색과 오라로 지출냥이가 변신해요!", 11, MUTED, false), 4);
        LinearLayout skinGridRow = null;
        for (int si = 0; si < DopamineEngine.CAT_SKINS.size(); si++) {
            if (si % 2 == 0) {
                skinGridRow = ui.row();
                ui.add(skinCard, skinGridRow, 8);
            }
            DopamineEngine.CatSkinDef sk = DopamineEngine.CAT_SKINS.get(si);
            boolean unlocked = DopamineEngine.isSkinUnlocked(this, sk.id(), profile, foundAniCount);
            boolean chosen = sk.id().equals(activeSkin);
            LinearLayout st = ui.row();
            st.setPadding(ui.dp(8), ui.dp(8), ui.dp(8), ui.dp(8));
            st.setBackground(ui.ripple(chosen ? GOLD : (unlocked ? LIME_SOFT : SOFT), 14,
                    chosen ? BRAND : (unlocked ? LIME_LINE : LINE)));
            ImageView catPrev = new ImageView(this);
            android.graphics.Bitmap skBmp = PixelCatSprites.cat(PixelCatSprites.Pose.IDLE_0, "", "", "", sk.id());
            catPrev.setImageBitmap(android.graphics.Bitmap.createScaledBitmap(skBmp, ui.dp(42), ui.dp(36), false));
            catPrev.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            catPrev.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            st.addView(catPrev, new LinearLayout.LayoutParams(ui.dp(42), ui.dp(36)));
            LinearLayout sc = ui.column();
            sc.addView(ui.text((chosen ? "★ " : "") + sk.name(), 12, unlocked ? BRAND_DARK : MUTED, true));
            ui.add(sc, ui.text(chosen ? "적용 중" : (unlocked ? "탭해서 변신!" : sk.unlockHint()),
                    10, chosen ? BRAND : MUTED, false), 2);
            ui.weight(st, sc, 6);
            st.setOnClickListener(v -> {
                if (!unlocked) {
                    Toast.makeText(this, "해금 조건: " + sk.unlockHint(), Toast.LENGTH_SHORT).show();
                    return;
                }
                SsmHaptics.confirm(v);
                DopamineEngine.selectSkin(this, sk.id());
                PixelCatSprites.setActiveSkin(sk.id());
                Toast.makeText(this, sk.name() + " 스킨으로 변신했어요!", Toast.LENGTH_SHORT).show();
                renderPage();
            });
            ui.weight(skinGridRow, st, si % 2 == 0 ? 0 : 8);
        }
        ui.add(content, skinCard, 12);

        // 2. 캠핑 쉼터 꾸미기 (상점 13종 + 보유 중인 가챠 전설 랜드마크 3종)
        java.util.List<SsmGameEngine.ShopItem> campItems = new java.util.ArrayList<>();
        for (SsmGameEngine.ShopItem item : SsmGameEngine.SHOP) {
            if (SsmGameEngine.SLOT_CAMP.equals(item.slot())) campItems.add(item);
        }
        for (SsmGameEngine.ShopItem gItem : SsmGameEngine.GACHA_DROPS) {
            if (SsmGameEngine.SLOT_CAMP.equals(gItem.slot()) && profile.ownedItems().contains(gItem.id())) {
                campItems.add(gItem);
            }
        }
        LinearLayout campShopCard = ui.card(18);
        LinearLayout campShopHead = ui.row();
        ui.weight(campShopHead, ui.heading("캠핑 쉼터 꾸미기", 18), 0);
        TextView campCountBadge = ui.pixelLabel(placedCamp.size() + " / " + campItems.size(), 11, BRAND_DARK);
        campCountBadge.setPadding(ui.dp(10), ui.dp(4), ui.dp(10), ui.dp(4));
        campCountBadge.setBackground(ui.shape(GOLD, 99, 0));
        campShopHead.addView(campCountBadge);
        campShopCard.addView(campShopHead);
        ui.add(campShopCard, ui.text("소품을 구매하거나 배치 버튼을 눌러 위 미리보기에서 바로 확인해 보세요.", 12, MUTED, false), 4);

        LinearLayout campGridRow = null;
        for (int ci = 0; ci < campItems.size(); ci++) {
            if (ci % 2 == 0) {
                campGridRow = ui.row();
                ui.add(campShopCard, campGridRow, 8);
            }
            SsmGameEngine.ShopItem item = campItems.get(ci);
            boolean owned = profile.ownedItems().contains(item.id());
            boolean placed = WorldAdventureEngine.isCampItemPlaced(this, profile.ownedItems(), item.id());
            boolean canAfford = profile.coinBalance() >= item.price();

            LinearLayout tile = ui.column();
            tile.setPadding(ui.dp(10), ui.dp(10), ui.dp(10), ui.dp(10));
            tile.setBackground(ui.shape(placed ? LIME_SOFT : SOFT, 16, placed ? LIME_LINE : LINE));

            LinearLayout tileTop = ui.row();
            ImageView thumb = new ImageView(this);
            android.graphics.Bitmap rawPreview = WorldAdventureEngine.campItemPreview(item.id());
            thumb.setImageBitmap(android.graphics.Bitmap.createScaledBitmap(rawPreview, ui.dp(40), ui.dp(32), false));
            thumb.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            thumb.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            tileTop.addView(thumb, new LinearLayout.LayoutParams(ui.dp(40), ui.dp(32)));

            LinearLayout metaCol = ui.column();
            metaCol.addView(ui.text(item.name(), 12, INK, true));
            metaCol.addView(ui.text(owned ? (placed ? "쉼터 배치 중" : "보관 중") : (item.price() + " 코인"),
                    11, placed ? BRAND : MUTED, placed));
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, -2, 1f);
            mlp.setMarginStart(ui.dp(8));
            tileTop.addView(metaCol, mlp);
            tile.addView(tileTop);

            Button actBtn;
            if (owned) {
                actBtn = ui.button(placed ? "배치 해제" : "쉼터에 배치", !placed, v -> {
                    SsmHaptics.tick(v);
                    boolean nowPlaced = WorldAdventureEngine.toggleCampItemPlaced(this, item.id());
                    Toast.makeText(this, item.name() + (nowPlaced ? "을(를) 캠핑 쉼터에 배치했어요!" : "을(를) 보관함에 넣었어요"),
                            Toast.LENGTH_SHORT).show();
                    renderPage();
                });
                if (placed) actBtn.setBackground(ui.ripple(SURFACE, 10, LINE));
            } else {
                actBtn = ui.button(item.price() + "● 구매", canAfford, v -> {
                    if (!canAfford) {
                        Toast.makeText(this, "절약 코인이 부족해요", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    SsmHaptics.confirm(v);
                    runOperation(() -> {
                        if (!SsmGameEngine.purchaseItem(this, item.id())) {
                            throw new IllegalStateException("구매할 수 없거나 이미 보유 중입니다.");
                        }
                        WorldAdventureEngine.setCampItemPlaced(this, item.id(), true);
                    }, item.name() + "을(를) 구매하고 캠핑 쉼터에 배치했어요!");
                });
                if (canAfford) {
                    actBtn.setBackground(ui.ripple(LIME, 10, 0));
                    actBtn.setTextColor(BRAND_DARK);
                }
            }
            actBtn.setTextSize(11);
            actBtn.setMinHeight(ui.dp(34));
            actBtn.setMinimumHeight(ui.dp(34));
            ui.add(tile, actBtn, 8);

            ui.weight(campGridRow, tile, ci % 2 == 0 ? 0 : 8);
        }
        if (campGridRow != null && campItems.size() % 2 != 0) {
            ui.weight(campGridRow, new View(this), 8);
        }
        ui.add(content, campShopCard, 14);

        // 3. 리워드 & 가챠 전설 꾸미기 옷장
        LinearLayout wardrobeCard = ui.card(18);
        wardrobeCard.addView(ui.heading("리워드 · 전설 꾸미기 옷장", 18));
        ui.add(wardrobeCard, ui.text("보상 상자와 황금 캡슐 뽑기에서 획득한 코스튬을 자유롭게 갈아입어요!", 12, MUTED, false), 4);
        java.util.List<SsmGameEngine.ShopItem> wardrobeItems = new java.util.ArrayList<>(SsmGameEngine.REWARD_DROPS);
        for (SsmGameEngine.ShopItem gItem : SsmGameEngine.GACHA_DROPS) {
            if (!SsmGameEngine.SLOT_CAMP.equals(gItem.slot())) wardrobeItems.add(gItem);
        }
        for (SsmGameEngine.ShopItem item : wardrobeItems) {
            boolean owned = profile.ownedItems().contains(item.id());
            boolean equipped = item.id().equals(profile.equippedHat())
                    || item.id().equals(profile.equippedScarf())
                    || item.id().equals(profile.equippedPack());
            LinearLayout row = ui.row();
            row.setPadding(0, ui.dp(10), 0, ui.dp(10));
            ImageView preview = new ImageView(this);
            android.graphics.Bitmap preBmp = PixelCatSprites.cat(
                    PixelCatSprites.Pose.IDLE_0,
                    SsmGameEngine.SLOT_HAT.equals(item.slot()) ? item.id() : "",
                    SsmGameEngine.SLOT_SCARF.equals(item.slot()) ? item.id() : "",
                    SsmGameEngine.SLOT_PACK.equals(item.slot()) ? item.id() : "");
            preview.setImageBitmap(android.graphics.Bitmap.createScaledBitmap(preBmp, ui.dp(44), ui.dp(38), false));
            preview.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            preview.setBackground(ui.shape(SOFT, 12, LINE));
            preview.setPadding(ui.dp(2), ui.dp(2), ui.dp(2), ui.dp(2));
            preview.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            row.addView(preview, new LinearLayout.LayoutParams(ui.dp(46), ui.dp(40)));
            LinearLayout copy = ui.column();
            copy.addView(ui.text(item.name(), 14, INK, true));
            ui.add(copy, ui.text(item.description(), 11, MUTED, false), 2);
            ui.weight(row, copy, 10);

            if (equipped) {
                Button unequip = ui.button("착용 중", false, v -> {
                    SsmHaptics.tick(v);
                    runOperation(() -> SsmGameEngine.unequipSlot(this, item.slot()), item.name() + " 착용을 해제했어요");
                });
                unequip.setBackground(ui.ripple(SOFT, 12, BRAND_TINT));
                unequip.setTextSize(12);
                unequip.setMinHeight(ui.dp(38));
                unequip.setMinimumHeight(ui.dp(38));
                row.addView(unequip);
            } else if (owned) {
                Button equip = ui.button("착용", true, v -> {
                    SsmHaptics.confirm(v);
                    runOperation(() -> SsmGameEngine.equipItem(this, item.id()), item.name() + "을 착용했어요!");
                });
                equip.setTextSize(12);
                equip.setMinHeight(ui.dp(38));
                equip.setMinimumHeight(ui.dp(38));
                row.addView(equip);
            } else {
                TextView lock = ui.pixelLabel("상자 보상", 11, BRAND);
                lock.setPadding(ui.dp(10), ui.dp(6), ui.dp(10), ui.dp(6));
                lock.setBackground(ui.shape(LIME_SOFT, 99, LIME_LINE));
                row.addView(lock);
            }
            ui.add(wardrobeCard, row, 4);
        }
        ui.add(content, wardrobeCard, 14);

        // 4. 지출냥이 착용 장비 상점 (모자 · 스카프 · 배낭)
        LinearLayout shopCard = ui.card(18);
        shopCard.addView(ui.heading("지출냥이 착용 장비 상점", 18));
        ui.add(shopCard, ui.text("절약 코인으로 지출냥이 모자·스카프·배낭을 모아보세요.", 12, MUTED, false), 4);
        for (SsmGameEngine.ShopItem item : SsmGameEngine.SHOP) {
            if (SsmGameEngine.SLOT_CAMP.equals(item.slot())) continue;
            boolean owned = profile.ownedItems().contains(item.id());
            boolean equipped = item.id().equals(profile.equippedHat())
                    || item.id().equals(profile.equippedScarf())
                    || item.id().equals(profile.equippedPack())
                    || item.id().equals(profile.equippedCamp());
            LinearLayout row = ui.row();
            row.setPadding(0, ui.dp(10), 0, ui.dp(10));
            ImageView preview = new ImageView(this);
            android.graphics.Bitmap preBmp = PixelCatSprites.cat(
                    PixelCatSprites.Pose.IDLE_0,
                    SsmGameEngine.SLOT_HAT.equals(item.slot()) ? item.id() : "",
                    SsmGameEngine.SLOT_SCARF.equals(item.slot()) ? item.id() : "",
                    SsmGameEngine.SLOT_PACK.equals(item.slot()) ? item.id() : "");
            preview.setImageBitmap(android.graphics.Bitmap.createScaledBitmap(preBmp, ui.dp(44), ui.dp(38), false));
            preview.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            preview.setBackground(ui.shape(SOFT, 12, LINE));
            preview.setPadding(ui.dp(2), ui.dp(2), ui.dp(2), ui.dp(2));
            preview.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            row.addView(preview, new LinearLayout.LayoutParams(ui.dp(46), ui.dp(40)));
            LinearLayout copy = ui.column();
            copy.addView(ui.text(item.name(), 14, INK, true));
            ui.add(copy, ui.text(item.description(), 11, MUTED, false), 2);
            ui.weight(row, copy, 10);

            if (equipped) {
                Button unequip = ui.button("착용 중", false, v -> {
                    SsmHaptics.tick(v);
                    runOperation(() -> SsmGameEngine.unequipSlot(this, item.slot()), item.name() + " 착용을 해제했어요");
                });
                unequip.setBackground(ui.ripple(SOFT, 12, BRAND_TINT));
                unequip.setTextSize(12);
                unequip.setMinHeight(ui.dp(38));
                unequip.setMinimumHeight(ui.dp(38));
                row.addView(unequip);
            } else if (owned) {
                Button equip = ui.button("착용", true, v -> {
                    SsmHaptics.confirm(v);
                    runOperation(() -> SsmGameEngine.equipItem(this, item.id()), item.name() + "을 착용했어요!");
                });
                equip.setTextSize(12);
                equip.setMinHeight(ui.dp(38));
                equip.setMinimumHeight(ui.dp(38));
                row.addView(equip);
            } else {
                boolean canAfford = profile.coinBalance() >= item.price();
                Button buy = ui.button(item.price() + " 코인", canAfford, v -> {
                    if (!canAfford) {
                        Toast.makeText(this, "산행 코인이 부족해요", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    SsmHaptics.confirm(v);
                    runOperation(() -> {
                        if (!SsmGameEngine.purchaseItem(this, item.id())) {
                            throw new IllegalStateException("구매할 수 없거나 이미 보유 중입니다.");
                        }
                    }, item.name() + "을 구매하고 착용했어요!");
                });
                if (canAfford) {
                    buy.setBackground(ui.ripple(LIME, 12, 0));
                    buy.setTextColor(BRAND_DARK);
                }
                buy.setTextSize(12);
                buy.setMinHeight(ui.dp(38));
                buy.setMinimumHeight(ui.dp(38));
                row.addView(buy);
            }
            ui.add(shopCard, row, 4);
        }
        ui.add(content, shopCard, 14);
    }

    private void showFishingDialog(SsmGameEngine.PlayerProfile profile, float coinMult) {
        LinearLayout box = ui.column();
        box.setPadding(ui.dp(16), ui.dp(8), ui.dp(16), ui.dp(10));
        TextView statusLine = ui.text("찌가 잠기고 '!! 입질 !!'이 뜨면 바로 화면을 탭하세요!", 12, MUTED, false);
        box.addView(statusLine);
        FishingMiniGameView fishView = new FishingMiniGameView(this, profile, coinMult, (caught, perfect, remain) -> {
            statusLine.setText(String.format(Locale.KOREA, "%s · 남은 티켓 %d장", caught.line(), remain));
            statusLine.setTextColor(caught.rare() ? BRAND : INK);
            refresh();
        });
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(-1, ui.dp(220));
        flp.topMargin = ui.dp(10);
        box.addView(fishView, flp);
        dialogBuilder().setTitle("🎣 달빛 호수 8비트 낚시터")
                .setView(box)
                .setNegativeButton("닫기", null)
                .show();
    }

    private long readFixedBudget() {
        return getSharedPreferences("visual_preferences", MODE_PRIVATE).getLong("fixed_budget_" + month, 0L);
    }

    private void showFixedBudgetDialog() {
        LinearLayout form = ui.column();
        form.setPadding(ui.dp(22), 0, ui.dp(22), ui.dp(12));
        EditText amount = input("월 계획 고정비 (원)", InputType.TYPE_CLASS_NUMBER);
        long prev = readFixedBudget();
        if (prev > 0) amount.setText(String.valueOf(prev));
        form.addView(amount);
        dialogBuilder().setTitle("월 고정비 설정")
                .setMessage("월세·통신비·보험 등 계획된 고정비를 입력하면 변동비 기준으로 지출냥이 산행 난이도를 계산해요.")
                .setView(form).setPositiveButton("저장", (d, w) -> {
                    long value = Math.max(0L, parseAmount(amount.getText().toString()));
                    getSharedPreferences("visual_preferences", MODE_PRIVATE).edit()
                            .putLong("fixed_budget_" + month, value).apply();
                    refresh();
                }).setNeutralButton("초기화", (d, w) -> {
                    getSharedPreferences("visual_preferences", MODE_PRIVATE).edit()
                            .remove("fixed_budget_" + month).apply();
                    refresh();
                }).setNegativeButton("취소", null).show();
    }

    private void showRecurringExpensesDialog() {
        List<RecurringExpenses.Item> items = RecurringExpenses.loadAll(this);
        long totalRecurring = RecurringExpenses.totalMonthlyAmount(this);
        LinearLayout list = ui.column();
        list.setPadding(ui.dp(20), ui.dp(8), ui.dp(20), ui.dp(12));
        if (items.isEmpty()) {
            list.addView(ui.text("등록된 반복 고정지출이 없어요.\n월세·통신비·넷플릭스 등을 등록하면 매월 지정일에 자동 기입돼요.", 13, MUTED, false));
        } else {
            ui.add(list, ui.text("월 반복 고정지출 합계 · " + money(totalRecurring), 13, BRAND, true), 4);
            for (RecurringExpenses.Item item : items) {
                LinearLayout row = ui.row();
                row.setPadding(0, ui.dp(8), 0, ui.dp(8));
                LinearLayout infoCol = ui.column();
                infoCol.addView(ui.text(item.title(), 14, INK, true));
                ui.add(infoCol, ui.text(String.format(Locale.KOREA, "매월 %d일 · %s · %s",
                        item.dayOfMonth(), item.category(), money(item.amount())), 12, MUTED, false), 2);
                ui.weight(row, infoCol, 0);
                Button del = ui.button("삭제", false, v -> {
                    RecurringExpenses.remove(this, item.id());
                    Toast.makeText(this, item.title() + " 반복 지출을 삭제했어요", Toast.LENGTH_SHORT).show();
                    refresh();
                });
                del.setTextSize(12);
                del.setMinHeight(ui.dp(36));
                del.setMinimumHeight(ui.dp(36));
                row.addView(del);
                list.addView(row);
            }
        }
        AlertDialog.Builder builder = dialogBuilder().setTitle("반복 고정지출 관리")
                .setView(dialogScroll(list))
                .setPositiveButton("+ 추가", (d, w) -> showAddRecurringDialog())
                .setNegativeButton("닫기", null);
        if (totalRecurring > 0L) {
            builder.setNeutralButton("월 고정비에 반영", (d, w) -> {
                getSharedPreferences("visual_preferences", MODE_PRIVATE).edit()
                        .putLong("fixed_budget_" + month, totalRecurring).apply();
                Toast.makeText(this, month.format(MONTH_FORMAT) + " 고정비를 " + money(totalRecurring) + "으로 반영했어요",
                        Toast.LENGTH_SHORT).show();
                refresh();
            });
        }
        builder.show();
    }

    private void showAddRecurringDialog() {
        LinearLayout form = ui.column();
        form.setPadding(ui.dp(22), ui.dp(6), ui.dp(22), ui.dp(12));
        EditText title = input("항목 이름 (예: 월세, 넷플릭스)", InputType.TYPE_CLASS_TEXT);
        EditText amount = input("금액 (원)", InputType.TYPE_CLASS_NUMBER);
        EditText day = input("매월 결제일 (1~28)", InputType.TYPE_CLASS_NUMBER);
        day.setText(String.format(Locale.KOREA, "%d", 25));
        Spinner category = spinner(CATEGORIES, "구독");
        addField(form, "항목 이름", title);
        addField(form, "금액", amount);
        addField(form, "결제일 (1~28일)", day);
        addField(form, "분류", category);
        dialogBuilder().setTitle("반복 고정지출 추가")
                .setView(dialogScroll(form))
                .setPositiveButton("저장", (d, w) -> {
                    String name = title.getText().toString().trim();
                    long value = parseAmount(amount.getText().toString());
                    int dueDay = 1;
                    try { dueDay = Integer.parseInt(day.getText().toString().trim()); } catch (NumberFormatException ignored) { }
                    if (name.isEmpty() || value <= 0L) {
                        Toast.makeText(this, "이름과 금액을 정확히 입력해 주세요", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String selectedCat = String.valueOf(category.getSelectedItem());
                    int clampedDay = Math.max(1, Math.min(28, dueDay));
                    runOperation(() -> {
                        RecurringExpenses.add(this, name, value, selectedCat, clampedDay);
                        RecurringExpenses.applyDueForCurrentMonth(this, LocalDate.now());
                    }, name + " 반복 고정지출을 등록했어요");
                })
                .setNegativeButton("취소", null)
                .show();
    }

    private void renderSettings() {
        LinearLayout identity = ui.row();
        identity.setPadding(ui.dp(18), ui.dp(18), ui.dp(18), ui.dp(18));
        GradientDrawable idGrad = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xff2c1e17, 0xff432b1f, 0xff5a3927});
        idGrad.setCornerRadius(ui.dp(26));
        identity.setBackground(idGrad);
        ImageView catMark = new ImageView(this);
        android.graphics.Bitmap catBmp = PixelCatSprites.cat(PixelCatSprites.Pose.HAPPY_0, "", "", "");
        catMark.setImageBitmap(android.graphics.Bitmap.createScaledBitmap(catBmp, ui.dp(60), ui.dp(50), false));
        catMark.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        catMark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        identity.addView(catMark, new LinearLayout.LayoutParams(ui.dp(60), ui.dp(54)));
        LinearLayout copy = ui.column();
        LinearLayout titleLine = ui.row();
        titleLine.addView(ui.text("지출냥이", 22, SURFACE, true));
        TextView ver = ui.pixelLabel("3.1", 11, BRAND_DARK);
        ver.setPadding(ui.dp(8), ui.dp(2), ui.dp(8), ui.dp(2));
        ver.setBackground(ui.shape(GOLD, 99, 0));
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(-2, -2);
        vlp.setMarginStart(ui.dp(8));
        titleLine.addView(ver, vlp);
        copy.addView(titleLine);
        ui.add(copy, ui.text("지출냥이의 소비 산행 · 아낄수록 가벼워지는 발걸음", 12, HERO_MUTED, false), 4);
        ui.weight(identity, copy, 14);
        ui.add(content, identity, 14);

        LinearLayout capture = settingsGroup("자동 기록 및 절약 알림");
        var state = PaymentNotificationListener.diagnostics(this);
        boolean access = isNotificationAccessEnabled();
        addSetting(capture, "알림 접근 설정", access ? state.connected() ? "수신 연결됨" : "연결 확인 필요" : "권한 필요",
                this::showNotificationAccessDisclosure);
        addSetting(capture, "기록할 앱 선택", "지원 출처 관리", this::showSourcePreferences);
        addSetting(capture, "연결 진단", "최근 수신과 저장 상태", this::showDiagnostics);
        addSetting(capture, "확인함", reviewLabel(), this::showReview);
        boolean budgetAlertOn = BudgetAlertHelper.isBudgetAlertEnabled(this);
        boolean notifPermOk = BudgetAlertHelper.hasNotificationPermission(this);
        addSetting(capture, "월 예산 80%·100% 경고 알림",
                budgetAlertOn ? (notifPermOk ? "켜짐 (당월 각 1회 알림)" : "켜짐 · 알림 권한 필요") : "꺼짐", () -> {
            boolean next = !budgetAlertOn;
            getSharedPreferences("visual_preferences", MODE_PRIVATE).edit()
                    .putBoolean(BudgetAlertHelper.KEY_BUDGET_ALERT, next).apply();
            if (next && Build.VERSION.SDK_INT >= 33 && !BudgetAlertHelper.hasNotificationPermission(this)) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIFICATIONS);
            }
            refresh();
        });
        boolean digestOn = BudgetAlertHelper.isDailyDigestEnabled(this);
        addSetting(capture, "밤 9시 하루 정산 리마인더",
                digestOn ? (notifPermOk ? "켜짐 (매일 21:00 로컬 알림)" : "켜짐 · 알림 권한 필요") : "꺼짐", () -> {
            boolean next = !digestOn;
            getSharedPreferences("visual_preferences", MODE_PRIVATE).edit()
                    .putBoolean(BudgetAlertHelper.KEY_DAILY_DIGEST, next).apply();
            BudgetAlertHelper.scheduleDailyDigest(this, next);
            if (next && Build.VERSION.SDK_INT >= 33 && !BudgetAlertHelper.hasNotificationPermission(this)) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIFICATIONS);
            }
            Toast.makeText(this, next ? "매일 밤 9시 정산 리마인더를 켰어요" : "밤 9시 정산 리마인더를 껐어요",
                    Toast.LENGTH_SHORT).show();
            refresh();
        });
        ui.add(content, capture, 18);

        LinearLayout data = settingsGroup("기록 관리");
        addSetting(data, "월 예산 설정", month.format(MONTH_FORMAT), this::showBudgetDialog);
        addSetting(data, "월 고정비 설정", readFixedBudget() > 0 ? money(readFixedBudget()) : "미설정 (변동비 산행 기준)", this::showFixedBudgetDialog);
        int recurringCount = RecurringExpenses.loadAll(this).size();
        addSetting(data, "반복 고정지출 자동 기입", recurringCount > 0 ? recurringCount + "건 등록됨 · 매월 자동 기록" : "월세·구독·통신비 자동 등록",
                this::showRecurringExpensesDialog);
        addSetting(data, "기타 거래 스마트 자동 재분류", "밥상·편의점·약국·쇼핑 등 '기타' 거래 일괄 정리", () -> {
            io.execute(() -> {
                int updated;
                try (TransactionDb db = new TransactionDb(this)) {
                    updated = db.reclassifyOtherTransactions();
                }
                SsmWidgetHelper.updateAll(this);
                runOnUiThread(() -> {
                    if (isDestroyed()) return;
                    Toast.makeText(this, updated > 0
                            ? updated + "건의 '기타' 거래를 자동으로 분류했어요!"
                            : "자동 재분류할 '기타' 거래가 없어요", Toast.LENGTH_LONG).show();
                    refresh();
                });
            });
        });
        addSetting(data, "분류 관리", "내 분류 추가", this::showCategoryManager);
        addSetting(data, "암호화 백업", "비밀번호로 보호한 복구 파일 (도감·게임·고정지출 포함)", fileTools::exportBackup);
        addSetting(data, "백업 복원", "파일 검증 후 가져오기", fileTools::importBackup);
        addSetting(data, "CSV 내보내기", "선택한 파일에 거래 저장", fileTools::exportCsv);
        addSetting(data, "휴지통", "삭제한 거래 복원", this::showTrash);
        ui.add(content, data, 18);

        LinearLayout gamePrefs = settingsGroup("게임 및 모션");
        var prefs = getSharedPreferences("visual_preferences", MODE_PRIVATE);
        boolean gyro = prefs.getBoolean("gyro_enabled", true);
        boolean haptic = prefs.getBoolean("haptic_enabled", true);
        boolean minimal = prefs.getBoolean("game_minimal", false);
        boolean sound = prefs.getBoolean("sound_enabled", false);
        addSetting(gamePrefs, "2.5D 자이로스코프 패럴랙스", gyro ? "사용 중" : "꺼짐", () -> {
            prefs.edit().putBoolean("gyro_enabled", !gyro).apply();
            refresh();
        });
        addSetting(gamePrefs, "햅틱 피드백", haptic ? "사용 중" : "꺼짐", () -> {
            prefs.edit().putBoolean("haptic_enabled", !haptic).apply();
            refresh();
        });
        addSetting(gamePrefs, "8비트 힐링 효과음", sound ? "켜짐 (점프·보물·짖음)" : "꺼짐", () -> {
            prefs.edit().putBoolean("sound_enabled", !sound).apply();
            refresh();
        });
        addSetting(gamePrefs, "게임 효과 최소화 모드", minimal ? "사용 중 (정적 장면)" : "꺼짐", () -> {
            prefs.edit().putBoolean("game_minimal", !minimal).apply();
            refresh();
        });
        ui.add(content, gamePrefs, 18);

        LinearLayout privacy = settingsGroup("개인정보와 보안");
        addSetting(privacy, "금액 숨김", isAmountHidden() ? "사용 중" : "꺼짐", () -> {
            getSharedPreferences("visual_preferences", MODE_PRIVATE).edit().putBoolean("hide_amounts", !isAmountHidden()).apply();
            refresh();
        });
        addSetting(privacy, "앱 잠금", getSharedPreferences("visual_preferences", MODE_PRIVATE)
                .getBoolean("app_lock", false) ? "사용 중" : "꺼짐", this::toggleAppLock);
        addSetting(privacy, "데이터 처리 안내", "저장·공유·삭제", () -> info("데이터 처리 안내",
                "거래와 인식 원본은 이 기기의 앱 저장소에 저장됩니다. 알림은 선택한 출처에서만 처리합니다.\n\n"
                + "외부 연동을 켠 경우 정리된 거래 정보가 선택한 Calendar 또는 Notion으로 전송됩니다. "
                + "연동을 해제하면 이후 전송이 중지됩니다. 백업과 CSV는 직접 선택한 파일에 저장됩니다.\n\n"
                + "알림 원본은 다른 사람의 정보가 포함될 수 있으므로 공유 전에 확인해 주세요. "
                + "검수 보고·문의 자료를 자동으로 외부에 보내지 않습니다."));
        ui.add(content, privacy, 18);

        LinearLayout links = settingsGroup("외부 연동");
        long calendar = IntegrationSettings.calendarId(this);
        addSetting(links, "캘린더 연결", calendar < 0 ? "연결 안 됨" : "선택한 캘린더", this::configureCalendar);
        String notion = IntegrationSettings.notionDataSource(this);
        addSetting(links, "Notion 연결", notion == null ? "연결 안 됨" : "연결 설정됨", this::showNotionTokenDialog);
        addSetting(links, "동기화 상태", "성공·실패·대기 확인", this::showSyncStatus);
        ui.add(content, links, 18);
        ui.add(content, ui.text("상점·결제 앱의 알림 형식에 따라 확인이 필요할 수 있습니다.", 12, MUTED, false), 17);
        Button licenses = ui.button("오픈소스 라이선스", false, v -> showLicenses());
        ui.add(content, licenses, 10);
    }

    private LinearLayout settingsGroup(String title) {
        LinearLayout group = ui.card(16);
        group.addView(ui.heading(title, 17));
        return group;
    }

    private void addSetting(LinearLayout group, String title, String subtitle, Runnable action) {
        LinearLayout row = ui.row();
        row.setPadding(ui.dp(1), ui.dp(10), ui.dp(1), ui.dp(10));
        row.setMinimumHeight(ui.dp(60));
        row.setFocusable(true);
        row.setBackground(ui.ripple(SURFACE, 12, 0));
        row.setOnClickListener(v -> action.run());
        LinearLayout copy = ui.column();
        copy.addView(ui.text(title, 14, INK, true));
        ui.add(copy, ui.text(subtitle, 11, MUTED, false), 3);
        ui.weight(row, copy, 0);
        TextView arrow = ui.text("›", 22, MUTED, false);
        arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(arrow);
        ui.add(group, row, 5);
    }

    private String reviewLabel() {
        try (TransactionDb db = new TransactionDb(this)) { return db.reviewCount() + "건 확인 필요"; }
    }

    private void info(String title, String message) {
        dialogBuilder().setTitle(title).setMessage(message).setPositiveButton("확인", null).show();
    }

    private void showDiagnostics() {
        var state = PaymentNotificationListener.diagnostics(this);
        info("알림 연결 진단", "알림 접근 · " + (isNotificationAccessEnabled() ? "허용" : "권한 필요")
                + "\n수신 서비스 · " + (state.connected() ? "연결됨" : "연결되지 않음")
                + "\n최근 수신 · " + diagnosticTime(state.lastReceivedAt())
                + "\n최근 저장 · " + diagnosticTime(state.lastSavedAt())
                + "\n처리 결과 · " + state.lastResult()
                + "\n\n수신이 오래됐다는 사실만으로 연결 장애를 뜻하지 않습니다. "
                + "결제 앱 자체의 알림 설정과 절전 설정도 확인해 주세요.");
    }

    private String diagnosticTime(long value) { return value == 0 ? "아직 없음" : formatTime(value); }

    private void showSourcePreferences() {
        LinearLayout sources = ui.column();
        sources.setPadding(ui.dp(20), 0, ui.dp(20), ui.dp(16));
        for (var entry : PaymentNotificationListener.supportedSources().entrySet()) {
            Switch toggle = new Switch(this);
            toggle.setText(entry.getValue());
            toggle.setTextColor(INK);
            toggle.setMinimumHeight(ui.dp(52));
            toggle.setChecked(PaymentNotificationListener.isSourceEnabled(this, entry.getKey()));
            toggle.setOnCheckedChangeListener((v, checked) ->
                    PaymentNotificationListener.setSourceEnabled(this, entry.getKey(), checked));
            sources.addView(toggle);
        }
        dialogBuilder().setTitle("기록할 앱 선택")
                .setMessage("활성화한 출처의 결제 알림만 처리합니다. 출처별 실제 지원 형식은 검증을 계속하고 있습니다.")
                .setView(dialogScroll(sources)).setPositiveButton("완료", null).show();
    }

    private void configureCalendar() {
        if (!CalendarSync.hasPermission(this)) {
            ensureCalendarPermission();
            return;
        }
        List<CalendarSync.CalendarItem> calendars = CalendarSync.listWritableCalendars(this);
        if (calendars.isEmpty()) { info("캘린더 연결", "쓰기 가능한 캘린더가 없습니다. 기기에 계정을 추가한 뒤 다시 시도해 주세요."); return; }
        String[] names = calendars.stream().map(c -> c.displayName + " · " + c.accountName).toArray(String[]::new);
        dialogBuilder().setTitle("동기화할 캘린더").setItems(names, (d, index) -> {
            var selected = calendars.get(index);
            dialogBuilder().setTitle("동기화 범위")
                    .setMessage(selected.displayName + "에 저장할 거래 범위를 선택해 주세요.")
                    .setPositiveButton("새 거래부터", (a, b) -> {
                        runOperation(() -> IntegrationSettings.setCalendar(this, selected.id, false), "캘린더를 연결했습니다");
                    }).setNeutralButton("기존 거래 포함", (a, b) -> {
                        runOperation(() -> IntegrationSettings.setCalendar(this, selected.id, true), "기존 거래의 동기화를 예약했습니다");
                    }).setNegativeButton("취소", null).show();
        }).setNeutralButton("연결 해제", (d, w) -> {
            runOperation(() -> IntegrationSettings.disconnectCalendar(this), "캘린더 연결을 해제했습니다");
        }).setNegativeButton("취소", null).show();
    }

    private void showSyncStatus() {
        int pending;
        pending = SyncCoordinator.pendingCount(this);
        StringBuilder report = new StringBuilder("대기 항목 " + pending + "건");
        for (String target : IntegrationSettings.targets(this)) {
            var diagnostic = IntegrationSettings.diagnostics(this, target);
            report.append("\n\n").append(target.equals(NotionSync.TARGET) ? "Notion" : "Calendar")
                    .append("\n마지막 성공 · ").append(diagnosticTime(diagnostic.lastSuccessAt))
                    .append("\n마지막 오류 · ").append(diagnostic.lastError == null ? "없음" : diagnostic.lastError);
        }
        dialogBuilder().setTitle("동기화 상태").setMessage(report.toString())
                .setPositiveButton("다시 시도", (d, w) -> runOperation(() -> SyncCoordinator.retry(this), "동기화를 예약했습니다"))
                .setNegativeButton("닫기", null).show();
    }

    private void showCategoryManager() {
        LinearLayout fields = ui.column();
        fields.setPadding(ui.dp(22), 0, ui.dp(22), ui.dp(12));
        EditText category = input("새 분류 이름", InputType.TYPE_CLASS_TEXT);
        fields.addView(category);
        java.util.Set<String> custom = new java.util.HashSet<>(LedgerPreferences.customCategories(this));
        ui.add(fields, ui.text(custom.isEmpty() ? "추가한 분류가 없습니다" : String.join(" · ", custom), 13, MUTED, false), 12);
        AlertDialog dialog = dialogBuilder().setTitle("분류 관리").setView(fields)
                .setPositiveButton("추가", null).setNegativeButton("취소", null).create();
        dialog.setOnShowListener(d -> dialog.getButton(-1).setOnClickListener(v -> {
            String name = category.getText().toString().strip();
            if (name.isEmpty() || name.length() > 24) { category.setError("1–24자 이름을 입력해 주세요"); return; }
            custom.add(name);
            LedgerPreferences.saveCustomCategory(this, name);
            dialog.dismiss();
        }));
        dialog.show();
    }

    private String[] categories() {
        java.util.LinkedHashSet<String> names = new java.util.LinkedHashSet<>(Arrays.asList(CATEGORIES));
        names.addAll(LedgerPreferences.customCategories(this));
        return names.toArray(new String[0]);
    }

    private void showTrash() {
        LinearLayout rows = ui.column();
        rows.setPadding(ui.dp(20), 0, ui.dp(20), ui.dp(12));
        List<Transaction> trash;
        try (TransactionDb db = new TransactionDb(this)) { trash = db.getTrash(200); }
        if (trash.isEmpty()) rows.addView(ui.text("휴지통이 비어 있습니다", 15, MUTED, false));
        for (Transaction tx : trash) {
            addSetting(rows, tx.merchant, money(tx.amount) + " · " + formatTime(tx.occurredAt), () ->
                    dialogBuilder().setTitle("거래 복원").setMessage(tx.merchant + " 거래를 복원할까요?")
                            .setPositiveButton("복원", (d, w) -> {
                                runChange(() -> new TransactionRepository(this).restore(tx.transactionId), "거래를 복원했습니다");
                            }).setNegativeButton("취소", null).show());
        }
        dialogBuilder().setTitle("휴지통 · 최근 200건").setView(dialogScroll(rows)).setPositiveButton("닫기", null).show();
    }

    private void toggleAppLock() {
        boolean enabled = getSharedPreferences("visual_preferences", MODE_PRIVATE).getBoolean("app_lock", false);
        if (!AppUnlock.available(this)) {
            info("앱 잠금", "먼저 기기 설정에서 화면 잠금과 생체인증을 설정해 주세요.");
            return;
        }
        authenticating = true;
        unlockSignal = AppUnlock.request(this, () -> {
            authenticating = false;
            sessionUnlocked = true;
            getSharedPreferences("visual_preferences", MODE_PRIVATE).edit().putBoolean("app_lock", !enabled).apply();
            SsmWidgetHelper.updateAll(this);
            applySecureWindow(!enabled);
            ledgerShell.setVisibility(View.VISIBLE);
            ledgerVisible = false;
            showLedger(ledgerShell);
        }, () -> authenticating = false);
    }

    private void showLockScreen(LinearLayout shell) {
        timer.removeCallbacks(enterLedger);
        welcomeVisible = false;
        if (authenticating) return;
        LinearLayout locked = ui.column();
        locked.setGravity(Gravity.CENTER);
        locked.setPadding(ui.dp(28), ui.dp(28), ui.dp(28), ui.dp(28));
        locked.setBackgroundColor(PAPER);
        TextView lockHeading = ui.heading("지출냥이를 잠금 해제해 주세요", 23);
        lockHeading.setGravity(Gravity.CENTER);
        locked.addView(lockHeading);
        ui.add(locked, ui.button("잠금 해제", true, v -> showLockScreen(shell)), 20);
        locked.setOnApplyWindowInsetsListener(this::applyInsets);
        setContentView(locked);
        locked.requestApplyInsets();
        applySecureWindow(true);
        authenticating = true;
        unlockSignal = AppUnlock.request(this, () -> {
            authenticating = false;
            sessionUnlocked = true;
            ledgerVisible = false;
            shell.setVisibility(View.VISIBLE);
            showLedger(shell);
        }, () -> authenticating = false);
    }

    private void applySecureWindow(boolean enabled) {
        if (enabled) getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        else getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
    }

    private void showLicenses() {
        try (var stream = getAssets().open("material-icons-license.txt")) {
            info("Material Icons · Apache 2.0", new java.io.BufferedReader(new java.io.InputStreamReader(stream, java.nio.charset.StandardCharsets.UTF_8))
                    .lines().collect(java.util.stream.Collectors.joining("\n")));
        } catch (java.io.IOException error) { info("Material Icons", "Google Material Design Icons · Apache License 2.0"); }
    }

    private LinearLayout statusRow(String label, String state, boolean okay) {
        LinearLayout row = ui.row();
        row.setMinimumHeight(ui.dp(42));
        ui.weight(row, ui.text(label, 13, INK, true), 0);
        TextView badge = ui.text(state, 12, okay ? BRAND_DARK : MUTED, true);
        badge.setPadding(ui.dp(9), ui.dp(4), ui.dp(9), ui.dp(4));
        badge.setBackground(ui.shape(okay ? SOFT : PAPER, 10, 0));
        row.addView(badge);
        return row;
    }

    private void renderReview() {
        LinearLayout intro = ui.card(18);
        intro.addView(ui.heading("기록을 한 번 더 확인해 주세요", 18));
        ui.add(intro, ui.text("중복 의심·이체·환불 등 확인이 필요한 거래입니다. 확정하기 전에는 소비 합계에 포함되지 않습니다.",
                13, MUTED, false), 6);
        ui.add(content, intro, 14);
        List<Transaction> pending;
        try (TransactionDb db = new TransactionDb(this)) { pending = db.getReview(visibleRows + 1); }
        if (pending.isEmpty()) {
            LinearLayout empty = ui.card(22);
            empty.addView(ui.heading("모두 확인했어요", 20));
            ui.add(empty, ui.text("새로운 확인 요청이 생기면 이곳에 표시됩니다.", 14, MUTED, false), 6);
            ui.add(content, empty, 14);
        }
        for (Transaction tx : pending.subList(0, Math.min(visibleRows, pending.size()))) {
            LinearLayout entry = ui.card(15);
            entry.addView(transactionRow(tx));
            ui.add(entry, ui.text(tx.reviewReason, 12, MUTED, false), 4);
            LinearLayout actions = ui.row();
            ui.weight(actions, ui.button("상세 확인", true, v -> showTransactionDetails(tx)), 0);
            ui.weight(actions, ui.button("확정", false, v -> {
                confirmTransaction(tx);
            }), 8);
            ui.add(entry, actions, 10);
            ui.add(content, entry, 12);
        }
        if (pending.size() > visibleRows) ui.add(content, ui.button("더 보기", false, v -> {
            visibleRows += PAGE_SIZE; renderPage();
        }), 12);
    }

    private void showTransactionDetails(Transaction tx) {
        LinearLayout detail = ui.column();
        detail.setPadding(ui.dp(22), ui.dp(6), ui.dp(22), ui.dp(12));
        detail.addView(ui.text(signedAmount(tx), 32, BRAND_DARK, true));
        ui.add(detail, ui.heading(tx.merchant, 20), 5);
        ui.add(detail, statusRow("거래 유형", kindLabel(tx.kind), true), 12);
        ui.add(detail, statusRow("분류", tx.category, true), 0);
        ui.add(detail, statusRow("결제수단", tx.paymentMethod, true), 0);
        ui.add(detail, statusRow("거래 시간", formatTime(tx.occurredAt), true), 0);
        ui.add(detail, statusRow("기록 상태", tx.status.equals(Transaction.STATUS_REVIEW) ? "확인 필요" : "확정", true), 0);
        ui.add(detail, statusRow("통계", tx.excluded ? "제외" : "유형·상태 기준 반영", !tx.excluded), 0);
        String source = PaymentNotificationListener.supportedSources().getOrDefault(tx.sourcePackage,
                tx.manual ? "직접 입력" : tx.sourcePackage);
        ui.add(detail, statusRow("알림 출처", source, true), 0);
        if (!tx.reviewReason.isBlank() && tx.status.equals(Transaction.STATUS_REVIEW)) {
            ui.add(detail, ui.text(tx.reviewReason, 13, MUTED, false), 8);
            ui.add(detail, ui.button("이 거래 확정", true, v -> {
                confirmTransaction(tx);
            }), 10);
        }
        if (tx.kind.equals(Transaction.TYPE_REFUND)) {
            ui.add(detail, ui.button(tx.originalTransactionId == null || tx.originalTransactionId.isBlank()
                    ? "원결제 연결" : "원결제 다시 선택", false, v -> chooseOriginal(tx)), 8);
        }
        List<Transaction> duplicates;
        int originals;
        int history;
        try (TransactionDb db = new TransactionDb(this)) {
            duplicates = db.getDuplicateCandidates(tx.transactionId, 8);
            originals = db.getNotificationEvents(tx.transactionId).size();
            history = db.getEditHistory(tx.transactionId).size();
        }
        if (!duplicates.isEmpty()) ui.add(detail, ui.button("중복 후보 " + duplicates.size() + "건 확인", false,
                v -> chooseDuplicate(tx, duplicates)), 8);
        ui.add(detail, ui.button("통계에서 " + (tx.excluded ? "다시 포함" : "제외"), false, v -> {
            runChange(() -> new TransactionRepository(this).setExcluded(tx.transactionId, !tx.excluded),
                    "통계 설정을 변경했습니다");
        }), 8);
        ui.add(detail, ui.button("인식 원본 확인 · " + originals + "개 알림", false,
                v -> showOriginalText(tx)), 8);
        ui.add(detail, ui.button("변경 이력 · " + history + "건", false, v -> showHistory(tx)), 8);
        dialogBuilder().setTitle("거래 상세").setView(dialogScroll(detail))
                .setPositiveButton("수정", (dialog, which) -> showTransactionForm(tx))
                .setNegativeButton("닫기", null)
                .setNeutralButton("삭제", (dialog, which) -> confirmDelete(tx)).show();
    }

    private void chooseDuplicate(Transaction duplicate, List<Transaction> candidates) {
        String[] names = candidates.stream().map(tx -> tx.merchant + " · " + money(tx.amount)
                + " · " + formatTime(tx.occurredAt)).toArray(String[]::new);
        dialogBuilder().setTitle("같은 결제를 선택해 주세요").setItems(names, (d, index) ->
                dialogBuilder().setTitle("중복 거래 합치기")
                        .setMessage("선택한 거래를 유지하고 이 거래의 알림 원본을 연결합니다. 합쳐진 거래는 휴지통에서 복원할 수 있습니다.")
                        .setPositiveButton("합치기", (dialog, w) -> {
                            runChange(() -> new TransactionRepository(this).mergeDuplicate(
                                    duplicate.transactionId, candidates.get(index).transactionId), "하나의 거래로 합쳤습니다");
                        }).setNegativeButton("취소", null).show()).setNegativeButton("취소", null).show();
    }

    private void chooseOriginal(Transaction refund) {
        List<Transaction> candidates;
        try (TransactionDb db = new TransactionDb(this)) {
            candidates = db.getTransactions(Math.max(0, refund.occurredAt - 180L * 86_400_000L),
                    refund.occurredAt + 1, Transaction.TYPE_EXPENSE, "", 200);
        }
        if (candidates.isEmpty()) { info("원결제 연결", "앞선 180일에 기록된 지출이 없습니다."); return; }
        String[] names = candidates.stream().map(tx -> tx.merchant + " · " + money(tx.amount)
                + " · " + formatTime(tx.occurredAt)).toArray(String[]::new);
        dialogBuilder().setTitle("환불의 원결제 선택").setItems(names, (d, index) -> {
            runChange(() -> new TransactionRepository(this).linkRefund(refund.transactionId, candidates.get(index).transactionId),
                    "원결제를 연결했습니다");
        }).setNegativeButton("취소", null).show();
    }

    private void showOriginalText(Transaction tx) {
        StringBuilder message = new StringBuilder();
        try (TransactionDb db = new TransactionDb(this)) {
            for (var event : db.getNotificationEvents(tx.transactionId)) {
                message.append(event.sourcePackage()).append(" · ").append(formatTime(event.receivedAt()))
                        .append("\n").append(maskSensitive(event.rawText())).append("\n\n");
            }
        }
        if (message.length() == 0) message.append(maskSensitive(tx.rawText));
        info("인식 원본 · 민감정보 가림", message.toString());
    }

    private String maskSensitive(String value) {
        return value.replaceAll("(?<![0-9])[0-9]{6,}(?![0-9])", "••••")
                .replaceAll("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+", "•••@•••");
    }

    private void showHistory(Transaction tx) {
        StringBuilder message = new StringBuilder();
        try (TransactionDb db = new TransactionDb(this)) {
            for (var item : db.getEditHistory(tx.transactionId)) {
                message.append(formatTime(item.changedAt())).append(" · ").append(item.action()).append("\n");
            }
        }
        info("변경 이력", message.length() == 0 ? "아직 변경된 내용이 없습니다." : message.toString());
    }

    private static String kindLabel(String kind) {
        return switch (kind) {
            case Transaction.TYPE_EXPENSE -> "지출";
            case Transaction.TYPE_INCOME -> "입금";
            case Transaction.TYPE_REFUND -> "환불";
            case Transaction.TYPE_TRANSFER -> "이체·충전";
            case Transaction.TYPE_REWARD -> "페이백·환급";
            default -> "거래";
        };
    }

    private void showTransactionForm(Transaction original) {
        boolean editing = original != null;
        LinearLayout form = ui.column();
        form.setPadding(ui.dp(22), ui.dp(6), ui.dp(22), ui.dp(12));
        Spinner type = spinner(new String[]{"지출", "입금", "환불", "이체·충전", "페이백·환급"},
                editing ? kindLabel(original.kind) : "지출");
        EditText amount = input("금액", InputType.TYPE_CLASS_NUMBER);
        EditText merchant = input("사용처 / 보낸 사람", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        Spinner category = spinner(categories(), editing ? original.category : "기타");
        Spinner method = spinner(METHODS, editing ? original.paymentMethod : "기타");
        long[] occurredAt = {editing ? original.occurredAt : System.currentTimeMillis()};
        if (editing) {
            amount.setText(String.valueOf(original.amount));
            merchant.setText(original.merchant);
        }
        addField(form, "거래 유형", type);
        addField(form, "금액 (원)", amount);
        addField(form, "사용처 또는 보낸 사람", merchant);
        addField(form, "분류", category);
        addField(form, "결제수단", method);
        Button time = ui.button(getString(R.string.transaction_time, formatTime(occurredAt[0])), false,
                v -> pickTransactionTime(occurredAt, (Button) v));
        ui.add(form, time, 13);
        android.widget.CheckBox applySameMerchant = editing ? new android.widget.CheckBox(this) : null;
        if (applySameMerchant != null) {
            applySameMerchant.setText("같은 가맹점 기존 거래도 모두 이 분류로 변경");
            applySameMerchant.setTextColor(INK);
            applySameMerchant.setTextSize(13);
            ui.add(form, applySameMerchant, 8);
        }

        AlertDialog dialog = dialogBuilder()
                .setTitle(editing ? "거래 수정" : "거래 추가")
                .setView(dialogScroll(form))
                .setPositiveButton("저장", null)
                .setNegativeButton("취소", null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            long value = parseAmount(amount.getText().toString());
            String name = merchant.getText().toString().strip();
            if (value <= 0) {
                amount.setError("0원보다 큰 금액을 입력해 주세요");
                amount.requestFocus();
                return;
            }
            if (name.isEmpty()) {
                merchant.setError("사용처 또는 보낸 사람을 입력해 주세요");
                merchant.requestFocus();
                return;
            }
            String direction = new String[]{Transaction.TYPE_EXPENSE, Transaction.TYPE_INCOME, Transaction.TYPE_REFUND,
                    Transaction.TYPE_TRANSFER, Transaction.TYPE_REWARD}[type.getSelectedItemPosition()];
            String selectedCategory = category.getSelectedItem().toString();
            String selectedMethod = method.getSelectedItem().toString();
            long pickedTime = occurredAt[0];
            boolean bulkApplyMerchant = applySameMerchant != null && applySameMerchant.isChecked();
            dialog.setCancelable(false);
            dialog.getButton(-2).setEnabled(false);
            dialog.getButton(-1).setEnabled(false);
            io.execute(() -> {
                try {
                    TransactionRepository repository = new TransactionRepository(this);
                    int bulkCount = 0;
                    if (editing) {
                        if (!repository.correct(original.transactionId, value, direction, name,
                                selectedCategory, selectedMethod, pickedTime)) {
                            throw new IllegalStateException("금액과 연결된 환불을 다시 확인해 주세요.");
                        }
                        if (bulkApplyMerchant) {
                            try (TransactionDb db = new TransactionDb(this)) {
                                bulkCount = db.updateCategoryForMerchant(name, selectedCategory);
                            }
                        }
                    } else {
                        repository.createManual(value, direction, name, selectedCategory, selectedMethod, pickedTime);
                    }
                    BudgetAlertHelper.checkAndNotifyBudgetThreshold(this);
                    final int finalBulkCount = bulkCount;
                    runOnUiThread(() -> {
                        if (isDestroyed()) return;
                        if (!editing) {
                            month = YearMonth.from(Instant.ofEpochMilli(pickedTime).atZone(ZoneId.systemDefault()));
                            analysisWeek = -1;
                            transactionWeek = -1;
                            query = "";
                            filter = Filter.ALL;
                            transactionCategory = null;
                            consumptionOnly = false;
                            visibleRows = PAGE_SIZE;
                            results = null;
                        }
                        dialog.dismiss();
                        refresh();
                        if (canShowSensitive()) {
                            String msg = editing
                                    ? (finalBulkCount > 0 ? "수정 완료 · 같은 가맹점 " + finalBulkCount + "건도 함께 분류했어요" : "수정했습니다")
                                    : "거래를 저장했습니다";
                            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                        }
                    });
                } catch (Exception error) {
                    runOnUiThread(() -> {
                        if (isDestroyed() || !canShowSensitive()) return;
                        dialog.setCancelable(true);
                        dialog.getButton(-2).setEnabled(true);
                        dialog.getButton(-1).setEnabled(true);
                        amount.setError(error.getMessage() == null ? "거래를 저장하지 못했습니다" : error.getMessage());
                    });
                }
            });
        }));
        dialog.show();
    }

    private void addField(LinearLayout parent, String label, View input) {
        TextView name = ui.text(label, 12, MUTED, true);
        input.setId(View.generateViewId());
        name.setLabelFor(input.getId());
        ui.add(parent, name, 8);
        ui.add(parent, input, 3);
    }

    private ScrollView dialogScroll(LinearLayout inner) {
        ScrollView formScroll = new ScrollView(this);
        formScroll.addView(inner);
        formScroll.setVerticalScrollBarEnabled(false);
        return formScroll;
    }

    private EditText input(String hint, int type) {
        EditText field = new EditText(this);
        field.setHint(hint);
        field.setHintTextColor(MUTED);
        field.setTextColor(INK);
        field.setTextSize(16);
        field.setInputType(type);
        field.setSingleLine(true);
        field.setMinimumHeight(ui.dp(50));
        field.setPadding(ui.dp(13), ui.dp(8), ui.dp(13), ui.dp(8));
        field.setBackground(ui.shape(SURFACE, 12, LINE));
        field.setOnFocusChangeListener((v, focused) ->
                v.setBackground(ui.shape(SURFACE, 12, focused ? BRAND_DARK : LINE)));
        return field;
    }

    private Spinner spinner(String[] options, String selected) {
        List<String> existing = Arrays.asList(options);
        if (!existing.contains(selected)) {
            options = Arrays.copyOf(options, options.length + 1);
            options[options.length - 1] = selected;
        }
        Spinner spinner = new Spinner(this, Spinner.MODE_DROPDOWN);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, options);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        spinner.setSelection(Arrays.asList(options).indexOf(selected));
        spinner.setMinimumHeight(ui.dp(48));
        spinner.setPadding(ui.dp(12), 0, ui.dp(12), 0);
        spinner.setBackgroundTintList(ColorStateList.valueOf(BRAND_DARK));
        return spinner;
    }

    private void pickTransactionTime(long[] time, Button target) {
        var selected = Instant.ofEpochMilli(time[0]).atZone(ZoneId.systemDefault());
        privateDialogs.track(new DatePickerDialog(this, (dateView, year, monthOfYear, day) -> {
            LocalDate date = LocalDate.of(year, monthOfYear + 1, day);
            privateDialogs.track(new TimePickerDialog(this, (timeView, hour, minute) -> {
                time[0] = date.atTime(hour, minute).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
                target.setText(getString(R.string.transaction_time, formatTime(time[0])));
            }, selected.getHour(), selected.getMinute(), true)).show();
        }, selected.getYear(), selected.getMonthValue() - 1, selected.getDayOfMonth())).show();
    }

    private void confirmDelete(Transaction tx) {
        LinearLayout fields = ui.column();
        fields.setPadding(ui.dp(22), 0, ui.dp(22), ui.dp(10));
        android.widget.CheckBox remote = new android.widget.CheckBox(this);
        remote.setText("연결된 외부 항목도 삭제");
        remote.setTextColor(INK);
        fields.addView(remote);
        dialogBuilder().setTitle("거래를 휴지통으로 이동")
                .setMessage(tx.merchant + " 거래를 이동할까요? 휴지통에서 복원할 수 있습니다.")
                .setView(fields).setPositiveButton("이동", (dialog, which) -> {
                    boolean deleteRemotely = remote.isChecked();
                    runChange(() -> new TransactionRepository(this).delete(tx.transactionId, deleteRemotely), "휴지통으로 이동했습니다");
                }).setNegativeButton("취소", null).show();
    }

    private void showNotificationAccessDisclosure() {
        dialogBuilder()
                .setTitle("알림 접근")
                .setMessage("지출냥이는 결제·입금 알림에서 금액과 가맹점 등을 읽어 이 기기의 가계부에 저장합니다. 외부 연동을 직접 설정한 경우에는 연결한 서비스에 거래가 동기화됩니다.")
                .setPositiveButton("설정으로 이동", (dialog, which) ->
                        startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)))
                .setNegativeButton("취소", null)
                .show();
    }

    private void showNotionTokenDialog() {
        LinearLayout fields = ui.column();
        fields.setPadding(ui.dp(22), 0, ui.dp(22), ui.dp(10));
        EditText token = input("Integration token", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        EditText dataSource = input("데이터소스 ID", InputType.TYPE_CLASS_TEXT);
        String existing = IntegrationSettings.notionDataSource(this);
        if (existing != null) dataSource.setText(existing);
        addField(fields, "인증 토큰", token);
        addField(fields, "내 데이터소스", dataSource);
        android.widget.CheckBox history = new android.widget.CheckBox(this);
        history.setText("기존 확정 거래도 동기화");
        fields.addView(history);
        AlertDialog dialog = dialogBuilder().setTitle("Notion 연결")
                .setMessage("데이터소스를 Integration에 공유한 뒤 연결해 주세요. 제목·금액·결제일·카테고리·결제수단·transaction_id 속성을 검사합니다.")
                .setView(dialogScroll(fields)).setPositiveButton("연결 확인", null)
                .setNeutralButton("연결 해제", (d, w) -> runOperation(() -> IntegrationSettings.disconnectNotion(this), "Notion 연결을 해제했습니다"))
                .setNegativeButton("취소", null).create();
        dialog.setOnShowListener(d -> dialog.getButton(-1).setOnClickListener(v -> {
            String secret = token.getText().toString().strip();
            String id = dataSource.getText().toString().strip();
            if (secret.isBlank() || id.isBlank()) { dataSource.setError("토큰과 데이터소스 ID를 입력해 주세요"); return; }
            boolean includeHistory = history.isChecked();
            dialog.getButton(-1).setEnabled(false);
            io.execute(() -> {
                try {
                    NotionSync.validateConnection(secret, id);
                    IntegrationSettings.setNotion(this, secret, id, includeHistory);
                    runOnUiThread(() -> {
                        if (isDestroyed()) return;
                        token.getText().clear();
                        dialog.dismiss();
                        refresh();
                        Toast.makeText(this, "Notion 연결을 확인했습니다", Toast.LENGTH_SHORT).show();
                    });
                } catch (Exception error) {
                    runOnUiThread(() -> {
                        if (isDestroyed()) return;
                        dialog.getButton(-1).setEnabled(true);
                        dataSource.setError(error.getMessage() == null ? "연결할 수 없습니다" : error.getMessage());
                    });
                }
            });
        }));
        dialog.show();
    }

    private interface Operation { void run() throws Exception; }

    private void runOperation(Operation operation, String success) {
        io.execute(() -> {
            try {
                operation.run();
                runOnUiThread(() -> {
                    if (isDestroyed()) return;
                    refresh();
                    if (canShowSensitive()) Toast.makeText(this, success, Toast.LENGTH_SHORT).show();
                });
            } catch (Exception error) {
                runOnUiThread(() -> {
                    if (!isDestroyed() && canShowSensitive()) info("처리할 수 없습니다", error.getMessage() == null ? "잠시 후 다시 시도해 주세요." : error.getMessage());
                });
            }
        });
    }

    private void runChange(java.util.function.BooleanSupplier mutation, String success) {
        runOperation(() -> {
            if (!mutation.getAsBoolean()) throw new IllegalStateException("거래 상태가 바뀌었거나 조건을 충족하지 않습니다. 다시 확인해 주세요.");
        }, success);
    }

    private void confirmTransaction(Transaction tx) {
        if (tx.kind.equals(Transaction.TYPE_REFUND) && (tx.originalTransactionId == null || tx.originalTransactionId.isBlank())) {
            chooseOriginal(tx);
        } else {
            runChange(() -> new TransactionRepository(this).confirm(tx.transactionId), "거래를 확정했습니다");
        }
    }

    private void ensureCalendarPermission() {
        if (CalendarSync.hasPermission(this)) {
            SyncCoordinator.schedule(this);
            Toast.makeText(this, "캘린더 접근이 허용되어 있습니다.", Toast.LENGTH_SHORT).show();
        } else {
            requestPermissions(new String[]{Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR}, REQ_CALENDAR);
        }
    }

    private boolean isNotificationAccessEnabled() {
        String enabled = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        if (enabled == null) return false;
        ComponentName component = new ComponentName(this, PaymentNotificationListener.class);
        return Arrays.stream(enabled.split(":")).map(ComponentName::unflattenFromString).anyMatch(component::equals);
    }

    private long monthStart() { return millis(month.atDay(1)); }
    private long monthEnd() { return millis(month.plusMonths(1).atDay(1)); }
    private static long millis(LocalDate date) { return date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(); }
    private boolean isAmountHidden() { return getSharedPreferences("visual_preferences", MODE_PRIVATE).getBoolean("hide_amounts", false); }
    private String money(long amount) { return isAmountHidden() ? "•••• 원" : won.format(amount) + "원"; }
    private String signedAmount(Transaction tx) {
        if (tx.kind.equals(Transaction.TYPE_TRANSFER)) return money(tx.amount);
        return (tx.isExpense() ? "−" : "+") + money(tx.amount);
    }
    private static String formatTime(long value) { return TIME_FORMAT.format(Instant.ofEpochMilli(value).atZone(ZoneId.systemDefault())); }

    private long parseAmount(String value) {
        try {
            return Long.parseLong(value.replace(",", "").strip());
        } catch (NumberFormatException e) {
            return -1L;
        }
    }
}
