package com.ssm.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * 16비트 도트풍 RPG 인벤토리 팝업 프레임 스타일러.
 * - 기본 안드로이드 하얀 AlertDialog를 참나무 외곽선 + 황금 테두리 + 양피지 배경 +
 *   다크우드 픽셀 타이틀바 + 3D 픽셀 베벨 버튼 + Neo둥근모 도트 한글 폰트로 자동 변환!
 */
final class PixelDialogStyler {
    private PixelDialogStyler() {}

    static AlertDialog.Builder builder(Activity activity) {
        return new PixelAlertBuilder(activity, null);
    }

    static AlertDialog.Builder builder(Activity activity, PrivateDialogs tracker) {
        return new PixelAlertBuilder(activity, tracker);
    }

    private static Drawable buildPixelWindowFrame(LedgerUi ui) {
        // 1층: 짙은 픽셀 외곽선 + 참나무 베젤
        GradientDrawable outer = new GradientDrawable();
        outer.setColor(0xff7a4a26);
        outer.setCornerRadius(ui.dp(6));
        outer.setStroke(Math.max(3, ui.dp(2.5f)), LedgerUi.PIXEL_OUTLINE);

        // 2층: 황금 내곽 테두리
        GradientDrawable goldTrim = new GradientDrawable();
        goldTrim.setColor(0xffd49b3a);
        goldTrim.setCornerRadius(ui.dp(4));

        // 3층: 따뜻한 양피지 인벤토리 내부 배경
        GradientDrawable inner = new GradientDrawable();
        inner.setColor(0xfff5ead2);
        inner.setCornerRadius(ui.dp(3));
        inner.setStroke(Math.max(2, ui.dp(1.5f)), 0xff5a351c);

        LayerDrawable layer = new LayerDrawable(new Drawable[]{outer, goldTrim, inner});
        layer.setLayerInset(1, ui.dp(5), ui.dp(5), ui.dp(5), ui.dp(5));
        layer.setLayerInset(2, ui.dp(7), ui.dp(7), ui.dp(7), ui.dp(7));
        return layer;
    }

    private static View buildPixelTitleBar(Activity activity, LedgerUi ui, CharSequence title, AlertDialog[] dialogRef) {
        LinearLayout bar = ui.row();
        bar.setPadding(ui.dp(14), ui.dp(11), ui.dp(10), ui.dp(11));

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xff382115);
        bg.setCornerRadii(new float[]{
                ui.dp(4), ui.dp(4), ui.dp(4), ui.dp(4),
                0, 0, 0, 0
        });
        bg.setStroke(Math.max(2, ui.dp(1.8f)), LedgerUi.PIXEL_OUTLINE);
        bar.setBackground(bg);

        // 좌측 황금 픽셀 장식 다이아몬드 점
        View stud = new View(activity);
        stud.setBackground(ui.shape(LedgerUi.GOLD, 2, LedgerUi.PIXEL_OUTLINE));
        bar.addView(stud, new LinearLayout.LayoutParams(ui.dp(9), ui.dp(9)));

        TextView tv = ui.text(title != null ? title.toString() : "", 16f, LedgerUi.GOLD, true);
        tv.setMaxLines(2);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, -2, 1f);
        tlp.setMarginStart(ui.dp(9));
        bar.addView(tv, tlp);

        // 우측 레트로 픽셀 [X] 닫기 버튼
        TextView closeBtn = ui.pixelLabel("X", 13f, LedgerUi.SURFACE);
        closeBtn.setGravity(Gravity.CENTER);
        closeBtn.setBackground(ui.bevelRipple(LedgerUi.DANGER, 4, LedgerUi.PIXEL_OUTLINE, 0xff851c1c));
        closeBtn.setOnClickListener(v -> {
            SsmHaptics.tick(v);
            if (dialogRef[0] != null) dialogRef[0].dismiss();
        });
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ui.dp(28), ui.dp(28));
        clp.setMarginStart(ui.dp(8));
        bar.addView(closeBtn, clp);

        LinearLayout wrapper = ui.column();
        wrapper.setPadding(ui.dp(7), ui.dp(7), ui.dp(7), 0);
        wrapper.addView(bar);
        return wrapper;
    }

    private static void applyOnShow(Activity activity, AlertDialog dialog) {
        LedgerUi ui = new LedgerUi(activity);
        Window win = dialog.getWindow();
        if (win != null) {
            win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            View decor = win.getDecorView();
            if (decor != null) {
                decor.setPadding(ui.dp(12), ui.dp(12), ui.dp(12), ui.dp(12));
                View contentPanel = decor.findViewById(android.R.id.content);
                if (contentPanel instanceof ViewGroup vg && vg.getChildCount() > 0) {
                    View rootFrame = vg.getChildAt(0);
                    rootFrame.setBackground(buildPixelWindowFrame(ui));
                }
            }
        }

        // 본문 기본 메시지 텍스트가 있으면 도트 폰트 & 큰 글씨 적용
        TextView msg = dialog.findViewById(android.R.id.message);
        if (msg != null) {
            msg.setTypeface(LedgerUi.pixelTypeface(activity, false), Typeface.NORMAL);
            msg.setTextColor(LedgerUi.INK);
            msg.setTextSize(15.5f);
            msg.setPadding(ui.dp(18), ui.dp(12), ui.dp(18), ui.dp(10));
        }

        // 리스트 선택 팝업(setItems) 항목에도 도트 폰트 적용!
        android.widget.ListView lv = dialog.getListView();
        if (lv != null) {
            lv.setDivider(new ColorDrawable(0x445a351c));
            lv.setDividerHeight(ui.dp(1));
            lv.setOnHierarchyChangeListener(new ViewGroup.OnHierarchyChangeListener() {
                @Override public void onChildViewAdded(View parent, View child) {
                    if (child instanceof TextView tv) {
                        tv.setTypeface(LedgerUi.pixelTypeface(activity, true), Typeface.NORMAL);
                        tv.setTextColor(LedgerUi.BRAND_DARK);
                        tv.setTextSize(15.5f);
                    }
                }
                @Override public void onChildViewRemoved(View parent, View child) {}
            });
        }

        // 하단 액션 버튼 3종을 3D 픽셀 RPG 버튼으로 교체!
        styleActionButton(ui, dialog.getButton(DialogInterface.BUTTON_POSITIVE), true, false);
        styleActionButton(ui, dialog.getButton(DialogInterface.BUTTON_NEGATIVE), false, false);
        styleActionButton(ui, dialog.getButton(DialogInterface.BUTTON_NEUTRAL), false, true);
    }

    private static void styleActionButton(LedgerUi ui, Button btn, boolean primary, boolean neutral) {
        if (btn == null || btn.getVisibility() != View.VISIBLE) return;
        btn.setAllCaps(false);
        btn.setTypeface(LedgerUi.pixelTypeface(btn.getContext(), true), Typeface.NORMAL);
        btn.setTextSize(14.5f);
        btn.setTextColor(primary ? LedgerUi.BRAND_DARK : LedgerUi.INK);
        btn.setMinHeight(ui.dp(40));
        btn.setMinimumHeight(ui.dp(40));
        btn.setPadding(ui.dp(14), ui.dp(6), ui.dp(14), ui.dp(9));
        btn.setBackground(primary
                ? ui.bevelRipple(LedgerUi.GOLD, 6, LedgerUi.PIXEL_OUTLINE, 0xffb36c1e)
                : ui.bevelRipple(neutral ? LedgerUi.LIME_SOFT : LedgerUi.SURFACE, 6, LedgerUi.PIXEL_OUTLINE, 0xffbba07c));
        ViewGroup.LayoutParams lp = btn.getLayoutParams();
        if (lp instanceof LinearLayout.LayoutParams llp) {
            llp.setMargins(ui.dp(5), ui.dp(4), ui.dp(5), ui.dp(8));
            btn.setLayoutParams(llp);
        }
    }

    private static final class PixelAlertBuilder extends AlertDialog.Builder {
        private final Activity activity;
        private final PrivateDialogs tracker;
        private CharSequence pendingTitle;
        private boolean customTitleProvided;

        PixelAlertBuilder(Activity activity, PrivateDialogs tracker) {
            super(activity);
            this.activity = activity;
            this.tracker = tracker;
        }

        @Override public AlertDialog.Builder setTitle(CharSequence title) {
            this.pendingTitle = title;
            return this;
        }

        @Override public AlertDialog.Builder setTitle(int titleId) {
            this.pendingTitle = activity.getText(titleId);
            return this;
        }

        @Override public AlertDialog.Builder setCustomTitle(View customTitleView) {
            this.customTitleProvided = customTitleView != null;
            return super.setCustomTitle(customTitleView);
        }

        @Override public AlertDialog create() {
            AlertDialog[] ref = new AlertDialog[1];
            if (!customTitleProvided && pendingTitle != null && pendingTitle.length() > 0) {
                super.setCustomTitle(buildPixelTitleBar(activity, new LedgerUi(activity), pendingTitle, ref));
            }
            AlertDialog dialog = super.create();
            ref[0] = dialog;
            dialog.setOnShowListener(d -> applyOnShow(activity, dialog));
            return tracker != null ? tracker.track(dialog) : dialog;
        }
    }
}
