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
    private static final int REQ_CALENDAR = 1001;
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

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        if (saved != null) {
            page = Page.valueOf(saved.getString("page", Page.HOME.name()));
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
        if ((saved != null && saved.getBoolean("ledger_visible", false)) || pendingQuickAdd) {
            showLedger(shell);
        } else {
            welcomeVisible = true;
            welcomeRemaining = saved == null ? 3_000L : saved.getLong("welcome_remaining", 3_000L);
            ScrollView welcome = SsmWelcome.create(this, ui, () -> showLedger(shell));
            welcome.setOnApplyWindowInsetsListener(this::applyInsets);
            setContentView(welcome);
            setLightSystemBars(false);
            welcome.requestApplyInsets();
        }
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent != null && intent.getBooleanExtra(EXTRA_QUICK_ADD, false)) {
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
        if (Build.VERSION.SDK_INT < 35) getWindow().setNavigationBarColor(light ? SURFACE : 0xff30206e);
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController controller = getWindow().getInsetsController();
            int mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                    | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            if (controller != null) controller.setSystemBarsAppearance(light ? mask : 0, mask);
        } else {
            getWindow().getDecorView().setSystemUiVisibility(light
                    ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR : 0);
        }
    }

    @SuppressWarnings("deprecation")
    private WindowInsets applyInsets(View view, WindowInsets insets) {
        if (Build.VERSION.SDK_INT >= 30) {
            Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            Insets keyboard = insets.getInsets(WindowInsets.Type.ime());
            view.setPadding(bars.left, bars.top, bars.right, Math.max(bars.bottom, keyboard.bottom));
            navDock.setVisibility(insets.isVisible(WindowInsets.Type.ime()) ? View.GONE : View.VISIBLE);
            return WindowInsets.CONSUMED;
        }
        view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
        return insets.consumeSystemWindowInsets();
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        out.putBoolean("ledger_visible", ledgerVisible);
        out.putLong("welcome_remaining", ledgerVisible ? 0 : Math.max(0,
                welcomeRemaining - (welcomeStarted == 0 ? 0 : SystemClock.elapsedRealtime() - welcomeStarted)));
        scrollPositions[page.ordinal()] = scroll.getScrollY();
        out.putString("page", page.name());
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
        refresh();
    }

    @Override protected void onPause() {
        if (!ledgerVisible && welcomeVisible && welcomeStarted != 0) {
            welcomeRemaining = Math.max(0, welcomeRemaining - (SystemClock.elapsedRealtime() - welcomeStarted));
            welcomeStarted = 0;
        }
        timer.removeCallbacks(enterLedger);
        super.onPause();
    }

    @Override protected void onDestroy() {
        timer.removeCallbacks(enterLedger);
        cancelPageSprings();
        if (pager != null) pager.cancelMotion();
        if (unlockSignal != null) unlockSignal.cancel();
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
        content.removeAllViews();
        results = null;
        if (page == Page.HOME) {
            content.setPadding(0, 0, 0, ui.dp(18));
        } else {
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
                    LedgerSnapshot loaded = LedgerSnapshot.load(this, selectedMonth);
                    runOnUiThread(() -> {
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
            TextView brand = ui.heading("씀", 27);
            LinearLayout.LayoutParams brandParams = new LinearLayout.LayoutParams(-2, -2);
            brandParams.setMarginStart(ui.dp(10));
            title.addView(brand, brandParams);
        } else {
            String label = switch (page) {
                case TRANSACTIONS -> showingReview ? "확인함" : "거래 내역";
                case ANALYSIS -> "산행 리포트";
                case ADVENTURE -> "치즈냥이 월드";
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

            item.addView(ui.icon(entry.icon, selected ? BRAND_DARK : 0xffa7a1bc),
                    new LinearLayout.LayoutParams(ui.dp(21), ui.dp(21)));
            TextView label = ui.text(entry.label, 11, selected ? BRAND_DARK : 0xffa7a1bc, selected);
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
        int stageHeight = Math.max(ui.dp(500), Math.round(getResources().getDisplayMetrics().heightPixels * 0.68f));

        MountainSceneView scene = new MountainSceneView(this);
        boolean gyro = getSharedPreferences("visual_preferences", MODE_PRIVATE).getBoolean("gyro_enabled", true);
        boolean minimal = getSharedPreferences("visual_preferences", MODE_PRIVATE).getBoolean("game_minimal", false);
        stage.addView(scene, new FrameLayout.LayoutParams(-1, -1));

        boolean darkSky = MountainSceneView.isDarkSkyNow(world);
        int skyPrimaryText = darkSky ? PAPER : INK;
        int skySubText = darkSky ? HERO_MUTED : 0xff3b5246;

        // Airy floating HUD directly over open sky
        LinearLayout hud = ui.column();
        hud.setPadding(ui.dp(16), ui.dp(12), ui.dp(16), ui.dp(10));

        // Top floating glass pill bar: Level/Coins/World + inline Month + Hide + Quick-Add '+'
        LinearLayout topBar = ui.row();

        LinearLayout worldPill = ui.row();
        worldPill.setPadding(ui.dp(10), ui.dp(6), ui.dp(10), ui.dp(6));
        worldPill.setBackground(ui.ripple(0xdcf5f0df, 99, 0));
        worldPill.setOnClickListener(v -> open(Page.ADVENTURE));
        worldPill.addView(ui.pixelLabel("Lv." + profile.level(), 11, BRAND));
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

        String subLine = budget > 0
                ? String.format(Locale.KOREA, "오늘 %s · 남은 예산 %s",
                        money(terrain.metrics().todayExpense()),
                        money(Math.max(0L, terrain.metrics().remainingBudget())))
                : String.format(Locale.KOREA, "오늘 %s · %s",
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

        scene.bind(terrain, world, profile, isAmountHidden(), gyro, minimal, new MountainSceneView.Listener() {
            @Override public void onExploreDay(int dayIndex) {
                returnToday.setVisibility(dayIndex >= 0 ? View.VISIBLE : View.GONE);
            }

            @Override public void onCatPetted() {
                quote.setText("“골골골… 쓰다듬어 줘서 고맙다냥!”");
            }
        });
        returnToday.setOnClickListener(v -> {
            SsmHaptics.tick(v);
            scene.returnToToday();
            String msg = String.format(Locale.KOREA, "“%s”", terrain.metrics().statusMessage());
            quote.setText(msg);
        });

        stage.addView(hud, new FrameLayout.LayoutParams(-1, -2, Gravity.TOP));
        content.addView(stage, new LinearLayout.LayoutParams(-1, stageHeight));

        // 2. Seamless Minimal Lower Area (only claimable reward chest if ready + compact Recent Transactions)
        LinearLayout lower = ui.column();
        lower.setPadding(ui.dp(18), ui.dp(14), ui.dp(18), ui.dp(4));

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
                ui.add(lower, rewardPill, 0);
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
            track.setBackground(ui.shape(0xffe2ebc4, 99, 0));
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
                    : amounts[i] == 0 ? LINE : 0xffcfc7f2;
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
        TextView lvBadge = ui.pixelLabel("Lv." + profile.level() + " 씀냥이", 14, GOLD);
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

        List<String> badges = SsmGameEngine.unlockedAchievements(profile, snapshot, terrain);
        if (!badges.isEmpty()) {
            ui.add(profileCard, ui.text("칭호 · " + String.join("  ·  ", badges), 11, HERO_MUTED, false), 12);
        }
        ui.add(content, profileCard, 12);

        // 2. Cozy Camping Shelter (PRD Section 16)
        LinearLayout campCard = ui.card(0);
        campCard.setClipToOutline(true);
        LinearLayout campHead = ui.row();
        campHead.setPadding(ui.dp(18), ui.dp(14), ui.dp(18), ui.dp(10));
        ui.weight(campHead, ui.heading("치즈냥이의 캠핑 쉼터", 17), 0);
        campHead.addView(ui.text("터치해서 쓰다듬기", 11, MUTED, false));
        campCard.addView(campHead);

        CampSceneView camp = new CampSceneView(this);
        boolean minimal = getSharedPreferences("visual_preferences", MODE_PRIVATE).getBoolean("game_minimal", false);
        camp.bind(profile, minimal);
        campCard.addView(camp, new LinearLayout.LayoutParams(-1, ui.dp(165)));
        ui.add(content, campCard, 14);

        // 3. Missions & Reward Chests (PRD Sections 12 & 17)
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

        // 4. 10 Adventure Worlds Map (PRD Section 14)
        LinearLayout worldCard = ui.card(18);
        worldCard.addView(ui.heading("산행 월드 지도 (10개 지역)", 18));
        ui.add(worldCard, ui.text("레벨이 오르면 새로운 산행 지역이 해금돼요.", 12, MUTED, false), 4);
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

        // 5. Reward-Chest Exclusive Dress-Up Wardrobe
        LinearLayout wardrobeCard = ui.card(18);
        wardrobeCard.addView(ui.heading("리워드 꾸미기 옷장", 18));
        ui.add(wardrobeCard, ui.text("보상 상자를 열면 치즈냥이 꾸미기 아이템을 무료로 획득해요!", 12, MUTED, false), 4);
        for (SsmGameEngine.ShopItem item : SsmGameEngine.REWARD_DROPS) {
            boolean owned = profile.ownedItems().contains(item.id());
            boolean equipped = item.id().equals(profile.equippedHat())
                    || item.id().equals(profile.equippedScarf())
                    || item.id().equals(profile.equippedPack());
            LinearLayout row = ui.row();
            row.setPadding(0, ui.dp(10), 0, ui.dp(10));
            LinearLayout copy = ui.column();
            copy.addView(ui.text(item.name(), 14, INK, true));
            ui.add(copy, ui.text(item.description(), 11, MUTED, false), 2);
            ui.weight(row, copy, 0);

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

        // 6. Cosmetic & Camp Shop (PRD Section 15)
        LinearLayout shopCard = ui.card(18);
        shopCard.addView(ui.heading("치즈냥이 꾸미기 상점", 18));
        ui.add(shopCard, ui.text("절약 코인으로 씀냥이 장비와 캠핑 소품을 모아보세요.", 12, MUTED, false), 4);
        for (SsmGameEngine.ShopItem item : SsmGameEngine.SHOP) {
            boolean owned = profile.ownedItems().contains(item.id());
            boolean equipped = item.id().equals(profile.equippedHat())
                    || item.id().equals(profile.equippedScarf())
                    || item.id().equals(profile.equippedPack())
                    || item.id().equals(profile.equippedCamp());
            LinearLayout row = ui.row();
            row.setPadding(0, ui.dp(10), 0, ui.dp(10));
            LinearLayout copy = ui.column();
            copy.addView(ui.text(item.name(), 14, INK, true));
            ui.add(copy, ui.text(item.description(), 11, MUTED, false), 2);
            ui.weight(row, copy, 0);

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
                .setMessage("월세·통신비·보험 등 계획된 고정비를 입력하면 변동비 기준으로 씀냥이 산행 난이도를 계산해요.")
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

    private void renderSettings() {
        LinearLayout identity = ui.row();
        identity.setPadding(ui.dp(18), ui.dp(18), ui.dp(18), ui.dp(18));
        GradientDrawable idGrad = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xff203028, 0xff2b4738, 0xff365b46});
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
        titleLine.addView(ui.text("씀", 22, SURFACE, true));
        TextView ver = ui.pixelLabel("3.0", 11, BRAND_DARK);
        ver.setPadding(ui.dp(8), ui.dp(2), ui.dp(8), ui.dp(2));
        ver.setBackground(ui.shape(GOLD, 99, 0));
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(-2, -2);
        vlp.setMarginStart(ui.dp(8));
        titleLine.addView(ver, vlp);
        copy.addView(titleLine);
        ui.add(copy, ui.text("치즈냥이의 소비 산행 · 아낄수록 가벼워지는 발걸음", 12, HERO_MUTED, false), 4);
        ui.weight(identity, copy, 14);
        ui.add(content, identity, 14);

        LinearLayout capture = settingsGroup("자동 기록");
        var state = PaymentNotificationListener.diagnostics(this);
        boolean access = isNotificationAccessEnabled();
        addSetting(capture, "알림 접근 설정", access ? state.connected() ? "수신 연결됨" : "연결 확인 필요" : "권한 필요",
                this::showNotificationAccessDisclosure);
        addSetting(capture, "기록할 앱 선택", "지원 출처 관리", this::showSourcePreferences);
        addSetting(capture, "연결 진단", "최근 수신과 저장 상태", this::showDiagnostics);
        addSetting(capture, "확인함", reviewLabel(), this::showReview);
        ui.add(content, capture, 18);

        LinearLayout data = settingsGroup("기록 관리");
        addSetting(data, "월 예산 설정", month.format(MONTH_FORMAT), this::showBudgetDialog);
        addSetting(data, "월 고정비 설정", readFixedBudget() > 0 ? money(readFixedBudget()) : "미설정 (변동비 산행 기준)", this::showFixedBudgetDialog);
        addSetting(data, "분류 관리", "내 분류 추가", this::showCategoryManager);
        addSetting(data, "암호화 백업", "비밀번호로 보호한 복구 파일", fileTools::exportBackup);
        addSetting(data, "백업 복원", "파일 검증 후 가져오기", fileTools::importBackup);
        addSetting(data, "CSV 내보내기", "선택한 파일에 거래 저장", fileTools::exportCsv);
        addSetting(data, "휴지통", "삭제한 거래 복원", this::showTrash);
        ui.add(content, data, 18);

        LinearLayout gamePrefs = settingsGroup("게임 및 모션");
        var prefs = getSharedPreferences("visual_preferences", MODE_PRIVATE);
        boolean gyro = prefs.getBoolean("gyro_enabled", true);
        boolean haptic = prefs.getBoolean("haptic_enabled", true);
        boolean minimal = prefs.getBoolean("game_minimal", false);
        addSetting(gamePrefs, "2.5D 자이로스코프 패럴랙스", gyro ? "사용 중" : "꺼짐", () -> {
            prefs.edit().putBoolean("gyro_enabled", !gyro).apply();
            refresh();
        });
        addSetting(gamePrefs, "햅틱 피드백", haptic ? "사용 중" : "꺼짐", () -> {
            prefs.edit().putBoolean("haptic_enabled", !haptic).apply();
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
        TextView lockHeading = ui.heading("씀을 잠금 해제해 주세요", 23);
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
            dialog.setCancelable(false);
            dialog.getButton(-2).setEnabled(false);
            dialog.getButton(-1).setEnabled(false);
            io.execute(() -> {
                try {
                    TransactionRepository repository = new TransactionRepository(this);
                    if (editing) {
                        if (!repository.correct(original.transactionId, value, direction, name,
                                selectedCategory, selectedMethod, pickedTime)) {
                            throw new IllegalStateException("금액과 연결된 환불을 다시 확인해 주세요.");
                        }
                    } else {
                        repository.createManual(value, direction, name, selectedCategory, selectedMethod, pickedTime);
                    }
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
                        if (canShowSensitive()) Toast.makeText(this, editing ? "수정했습니다" : "거래를 저장했습니다", Toast.LENGTH_SHORT).show();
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
                .setMessage("씀은 결제·입금 알림에서 금액과 가맹점 등을 읽어 이 기기의 가계부에 저장합니다. 외부 연동을 직접 설정한 경우에는 연결한 서비스에 거래가 동기화됩니다.")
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
