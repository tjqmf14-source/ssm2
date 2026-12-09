package com.ssm.app;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

/**
 * 🌈 풀스크린 전용 픽셀 가챠 팝업:
 * 화면 전체를 독립적으로 가득 채워 소환 전조 연출 -> 역전 승급 -> 10연차 순차 공개 -> 즉시 재소환까지 몰입감 있게 제공.
 */
final class GachaDialog {

    private GachaDialog() {}

    static void show(Activity activity, LedgerUi ui, Runnable onChanged) {
        if (activity == null || activity.isFinishing()) return;

        Dialog dlg = new Dialog(activity, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);

        FrameLayout root = new FrameLayout(activity);
        root.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.setBackgroundColor(0xff0b0d1f);

        GachaSummonView stageView = new GachaSummonView(activity);
        root.addView(stageView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // ─── 상단 HUD 바 (소환 레벨 / 50회 천장 / 코인 / 확률 / 닫기) ───
        LinearLayout topHud = new LinearLayout(activity);
        topHud.setOrientation(LinearLayout.HORIZONTAL);
        topHud.setGravity(Gravity.CENTER_VERTICAL);
        topHud.setPadding(ui.dp(14), ui.dp(16), ui.dp(14), ui.dp(8));

        TextView levelPill = makeDarkPill(activity, ui, "", 0xff1e2447, 0xff7ec8ff);
        TextView pityPill = makeDarkPill(activity, ui, "", 0xff2b1f42, 0xffffdf5c);
        TextView coinPill = makeDarkPill(activity, ui, "", 0xff3b2d12, 0xffffe56b);
        TextView rateBtn = makeDarkPill(activity, ui, "확률", 0xff232a4f, 0xffd5e2ff);
        TextView closeBtn = makeDarkPill(activity, ui, "✕", 0xff3d1e2a, 0xffffb4c2);

        topHud.addView(levelPill);
        addSpacer(topHud, ui.dp(6));
        topHud.addView(pityPill);
        View flex = new View(activity);
        topHud.addView(flex, new LinearLayout.LayoutParams(0, 1, 1f));
        topHud.addView(coinPill);
        addSpacer(topHud, ui.dp(6));
        topHud.addView(rateBtn);
        addSpacer(topHud, ui.dp(6));
        topHud.addView(closeBtn);

        FrameLayout.LayoutParams topLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP);
        root.addView(topHud, topLp);

        // ─── 하단 소환 컨트롤 바 (1회 / 10연차) ───
        LinearLayout bottomBar = new LinearLayout(activity);
        bottomBar.setOrientation(LinearLayout.VERTICAL);
        bottomBar.setGravity(Gravity.CENTER_HORIZONTAL);
        bottomBar.setPadding(ui.dp(16), ui.dp(10), ui.dp(16), ui.dp(22));
        bottomBar.setBackgroundColor(0xcc0b0d1f);

        TextView statusLine = new TextView(activity);
        statusLine.setTextColor(0xffc9d6ff);
        statusLine.setTextSize(12f);
        statusLine.setGravity(Gravity.CENTER);
        statusLine.setTypeface(LedgerUi.pixelTypeface(activity, false));
        bottomBar.addView(statusLine);

        LinearLayout btnRow = new LinearLayout(activity);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowLp.topMargin = ui.dp(8);

        TextView singleBtn = makeActionButton(activity, ui, "1회 소환 · ●" + GachaEngine.SINGLE_COST,
                0xff2a386b, 0xff78c2ff, 0xffffffff);
        TextView tenBtn = makeActionButton(activity, ui, "★ 10연차 소환 · ●" + GachaEngine.TEN_COST,
                0xffd9971a, 0xfffff08a, 0xff231508);

        LinearLayout.LayoutParams b1Lp = new LinearLayout.LayoutParams(0, ui.dp(50), 1f);
        b1Lp.rightMargin = ui.dp(8);
        LinearLayout.LayoutParams b2Lp = new LinearLayout.LayoutParams(0, ui.dp(50), 1.35f);
        btnRow.addView(singleBtn, b1Lp);
        btnRow.addView(tenBtn, b2Lp);
        bottomBar.addView(btnRow, rowLp);

        FrameLayout.LayoutParams botLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        root.addView(bottomBar, botLp);

        Runnable refreshHud = () -> {
            SsmGameEngine.PlayerProfile prof = SsmGameEngine.loadProfile(activity);
            int lv = GachaEngine.summonLevel(activity);
            int pity = GachaEngine.pityCounter(activity);
            int total = GachaEngine.totalPulls(activity);
            int nextTh = GachaEngine.nextLevelThreshold(lv);
            levelPill.setText("Lv." + lv);
            pityPill.setText("천장 " + pity + "/" + GachaEngine.PITY_LIMIT);
            coinPill.setText("● " + prof.coinBalance());
            if (lv >= GachaEngine.MAX_SUMMON_LEVEL) {
                statusLine.setText("소환 Lv.MAX · 전설 확률 최대치! · 10연차 시 에픽 이상 확정");
            } else {
                statusLine.setText("누적 " + total + "회 (다음 Lv까지 " + Math.max(0, nextTh - total) + "회) · 10연차 에픽+ 확정");
            }
            boolean busy = stageView.isAnimating();
            singleBtn.setAlpha(busy ? 0.45f : 1f);
            tenBtn.setAlpha(busy ? 0.45f : 1f);
        };
        refreshHud.run();

        stageView.setListener(doneBatch -> {
            refreshHud.run();
            if (doneBatch.totalBonusCoins() > 0) {
                statusLine.setText("중복 조각 변환 완료 · 환급 +●" + doneBatch.totalBonusCoins()
                        + " · 천장 " + doneBatch.pityAfter() + "/" + GachaEngine.PITY_LIMIT);
            }
            if (onChanged != null) onChanged.run();
        });

        View.OnClickListener triggerPull1 = v -> {
            if (stageView.isAnimating()) {
                stageView.skipToAllRevealed();
                refreshHud.run();
                return;
            }
            GachaEngine.SummonBatch res = GachaEngine.performSummon(activity, 1);
            if (res == null) {
                Toast.makeText(activity, "코인이 부족해요! (●" + GachaEngine.SINGLE_COST + " 필요)", Toast.LENGTH_SHORT).show();
                return;
            }
            stageView.startSummon(res);
            refreshHud.run();
        };

        View.OnClickListener triggerPull10 = v -> {
            if (stageView.isAnimating()) {
                stageView.skipToAllRevealed();
                refreshHud.run();
                return;
            }
            GachaEngine.SummonBatch res = GachaEngine.performSummon(activity, 10);
            if (res == null) {
                Toast.makeText(activity, "코인이 부족해요! (●" + GachaEngine.TEN_COST + " 필요)", Toast.LENGTH_SHORT).show();
                return;
            }
            stageView.startSummon(res);
            refreshHud.run();
        };

        singleBtn.setOnClickListener(triggerPull1);
        tenBtn.setOnClickListener(triggerPull10);

        rateBtn.setOnClickListener(v -> {
            int lv = GachaEngine.summonLevel(activity);
            GachaEngine.RateTable rt = GachaEngine.ratesForLevel(lv);
            String msg = String.format(Locale.KOREA,
                    "[소환 Lv.%d 확률표]\n전설 %.1f%% · 유니크 %.1f%% · 에픽 %.1f%%\n희귀 %.1f%% · 일반 %.1f%% (50회 전설 천장)",
                    lv, rt.mythic() * 100f, rt.unique() * 100f, rt.epic() * 100f,
                    rt.rare() * 100f, rt.common() * 100f);
            Toast.makeText(activity, msg, Toast.LENGTH_LONG).show();
        });

        closeBtn.setOnClickListener(v -> dlg.dismiss());

        dlg.setContentView(root);
        Window win = dlg.getWindow();
        if (win != null) {
            win.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
            win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        dlg.show();
    }

    private static TextView makeDarkPill(Activity activity, LedgerUi ui, String text, int bg, int fg) {
        TextView tv = new TextView(activity);
        tv.setText(text);
        tv.setTextColor(fg);
        tv.setTextSize(12f);
        tv.setPadding(ui.dp(10), ui.dp(6), ui.dp(10), ui.dp(6));
        tv.setTypeface(LedgerUi.pixelTypeface(activity, true));
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(bg);
        gd.setCornerRadius(ui.dp(10));
        gd.setStroke(ui.dp(1), (0x66 << 24) | (fg & 0x00ffffff));
        tv.setBackground(gd);
        return tv;
    }

    private static TextView makeActionButton(Activity activity, LedgerUi ui, String text, int bg, int stroke, int fg) {
        TextView tv = new TextView(activity);
        tv.setText(text);
        tv.setTextColor(fg);
        tv.setTextSize(14f);
        tv.setGravity(Gravity.CENTER);
        tv.setTypeface(LedgerUi.pixelTypeface(activity, true));
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(bg);
        gd.setCornerRadius(ui.dp(12));
        gd.setStroke(ui.dp(2), stroke);
        tv.setBackground(gd);
        return tv;
    }

    private static void addSpacer(LinearLayout parent, int widthPx) {
        View s = new View(parent.getContext());
        parent.addView(s, new LinearLayout.LayoutParams(widthPx, 1));
    }
}
