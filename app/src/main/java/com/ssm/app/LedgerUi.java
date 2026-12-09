package com.ssm.app;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * 지출냥이 16비트 레트로 픽셀 RPG UI 디자인 시스템:
 * - 양피지 스크롤 & 참나무/흑요석 2중 외곽선 + 4dp 아케이드 입체 베벨 + 픽셀 코너
 * - 16×16 / 14×14 도트 전용 내비게이션 & 카테고리 아이템 아이콘 (안티앨리어싱 OFF)
 */
final class LedgerUi {
    static final int PAPER = 0xfff2e6cf;       // Antique RPG Parchment
    static final int SURFACE = 0xfffff9eb;     // Warm Scroll Cream
    static final int INK = 0xff21150e;         // Deep Pixel Espresso
    static final int MUTED = 0xff6e5846;       // Warm Wood Taupe
    static final int BRAND = 0xffe05d22;       // Arcade Flame Terracotta
    static final int BRAND_DARK = 0xff261914;  // Obsidian Oak Frame
    static final int BRAND_TINT = 0xffffe7c7;  // Golden Apricot Tint
    static final int SOFT = 0xffefe1c6;        // Recessed Parchment Slot
    static final int LIME = 0xfff6a728;        // Burnished RPG Amber
    static final int GOLD = 0xfff8cc46;        // Pixel Coin Gold
    static final int LIME_SOFT = 0xfffff3d4;   // Bright Quest Cream
    static final int LIME_LINE = 0xffd19d47;   // Gold-Trim Border
    static final int MIST = 0xffe8d8bc;        // Aged Scroll Border
    static final int LINE = 0xffb89870;        // Crisp Oak Outline
    static final int DANGER = 0xffd93d3d;      // Arcade Crimson HP
    static final int HERO_MUTED = 0xfff5dfc6;  // Parchment Text on Dark Wood
    static final int PIXEL_OUTLINE = 0xff1e120b;

    private final Context context;

    LedgerUi(Context context) {
        this.context = context;
    }

    TextView text(String label, float size, int color, boolean bold) {
        TextView view = new TextView(context);
        view.setText(label);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(Typeface.create(bold ? "sans-serif-black" : "sans-serif-medium", Typeface.NORMAL));
        return view;
    }

    /** Retro pixel-flavored monospace label for RPG levels, coins, damage, badges, and menus. */
    TextView pixelLabel(String label, float size, int color) {
        TextView view = new TextView(context);
        view.setText(label);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        return view;
    }

    TextView heading(String label, float size) {
        TextView view = text(label, size, INK, true);
        view.setLetterSpacing(-0.02f);
        view.setAccessibilityHeading(true);
        return view;
    }

    LinearLayout column() {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    LinearLayout row() {
        LinearLayout layout = new LinearLayout(context);
        layout.setGravity(Gravity.CENTER_VERTICAL);
        layout.setBaselineAligned(false);
        return layout;
    }

    LinearLayout card(int padding) {
        return gamePanel(SURFACE, PIXEL_OUTLINE, 0xffc4a57c, 8, padding);
    }

    LinearLayout bentoCard(int fill, int stroke, int padding) {
        int border = stroke != 0 ? stroke : PIXEL_OUTLINE;
        int shadow = (fill == BRAND_DARK) ? 0xff120a07 : 0xffbca07a;
        return gamePanel(fill, border, shadow, 8, padding);
    }

    /** 16비트 픽셀 RPG 3단 프레임 패널 (검정 픽셀 외곽 + 입체 하단 4dp 베벨 + 상단 광택). */
    LinearLayout gamePanel(int fill, int stroke, int shadowColor, int radius, int padding) {
        LinearLayout layout = column();
        int p = dp(padding);
        layout.setPadding(p, p, p, p + (padding > 0 ? dp(4) : 0));
        int pixelRad = Math.min(radius, 8);
        layout.setBackground(bevelShape(fill, pixelRad, stroke != 0 ? stroke : PIXEL_OUTLINE, shadowColor));
        return layout;
    }

    /** 아케이드 RPG 타일 버튼 (3D 눌림 베벨 + 픽셀 코너 + 햅틱 스프링). */
    LinearLayout gameTile(int fill, int stroke, int shadowColor, int padding) {
        LinearLayout tile = column();
        int p = dp(padding);
        tile.setPadding(p, p, p, p + dp(4));
        tile.setBackground(bevelRipple(fill, 7, stroke != 0 ? stroke : PIXEL_OUTLINE, shadowColor));
        SsmHaptics.attachSpringPress(tile, 0.95f);
        return tile;
    }

    /** 각진 픽셀 RPG 스탯/칭호 배지. */
    TextView gameBadge(String label, int fill, int textColor, int stroke) {
        TextView badge = pixelLabel(label, 11, textColor);
        badge.setPadding(dp(8), dp(4), dp(8), dp(4));
        badge.setBackground(shape(fill, 5, stroke != 0 ? stroke : PIXEL_OUTLINE));
        return badge;
    }

    Button button(String label, boolean emphasized, View.OnClickListener action) {
        Button button = new Button(context);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextSize(13.5f);
        button.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        button.setMinHeight(dp(46));
        button.setMinimumHeight(dp(46));
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setPadding(dp(12), dp(6), dp(12), dp(9));
        button.setTextColor(emphasized ? SURFACE : INK);
        button.setBackground(emphasized
                ? bevelRipple(BRAND, 6, PIXEL_OUTLINE, 0xff8a300d)
                : bevelRipple(SURFACE, 6, PIXEL_OUTLINE, 0xffbba07c));
        button.setStateListAnimator(null);
        button.setOnClickListener(action);
        SsmHaptics.attachSpringPress(button, 0.95f);
        return button;
    }

    GradientDrawable shape(int fill, int radius, int stroke) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(fill);
        int crispR = radius >= 90 ? 10 : Math.min(radius, 7);
        background.setCornerRadius(dp(crispR));
        if (stroke != 0) background.setStroke(Math.max(2, dp(1.6f)), stroke);
        return background;
    }

    /** 레트로 16비트 아케이드 3단 입체 드로어블 (짙은 픽셀 외곽선 + 4dp 하단 입체 턱 + 내부 광택). */
    Drawable bevelShape(int fill, int radius, int stroke, int shadowColor) {
        int crispR = radius >= 90 ? 10 : Math.min(radius, 8);
        int outerBorder = stroke != 0 ? stroke : PIXEL_OUTLINE;

        GradientDrawable base = new GradientDrawable();
        base.setColor(shadowColor != 0 ? shadowColor : 0xff75583c);
        base.setCornerRadius(dp(crispR));
        base.setStroke(Math.max(2, dp(1.8f)), PIXEL_OUTLINE);

        GradientDrawable top = new GradientDrawable();
        top.setColor(fill);
        top.setCornerRadius(dp(crispR));
        top.setStroke(Math.max(2, dp(1.6f)), outerBorder);

        GradientDrawable shine = new GradientDrawable();
        shine.setColor(0x00000000);
        shine.setCornerRadius(dp(Math.max(2, crispR - 1)));
        shine.setStroke(Math.max(1, dp(1f)), 0x38ffffff);

        LayerDrawable layer = new LayerDrawable(new Drawable[]{base, top, shine});
        layer.setLayerInset(1, 0, 0, 0, dp(4));
        layer.setLayerInset(2, dp(2), dp(2), dp(2), dp(6));
        return layer;
    }

    RippleDrawable bevelRipple(int fill, int radius, int stroke, int shadowColor) {
        return new RippleDrawable(ColorStateList.valueOf(0x33ffd452),
                bevelShape(fill, radius, stroke, shadowColor), shape(SURFACE, radius, 0));
    }

    RippleDrawable ripple(int fill, int radius, int stroke) {
        return new RippleDrawable(ColorStateList.valueOf(0x28ffd452),
                shape(fill, radius, stroke), shape(SURFACE, radius, 0));
    }

    void add(LinearLayout parent, View view, int topGap) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(topGap);
        parent.addView(view, lp);
    }

    void weight(LinearLayout parent, View view, int startGap) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        lp.setMarginStart(dp(startGap));
        parent.addView(view, lp);
    }

    View divider() {
        View divider = new View(context);
        divider.setMinimumHeight(dp(2));
        divider.setBackgroundColor(LINE);
        return divider;
    }

    int dp(float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    enum Icon { HOME, TRANSACTIONS, ANALYSIS, ADVENTURE, SETTINGS }

    /** 16×16 레트로 픽셀아트 하단 메뉴 아이콘 (안티앨리어싱 OFF, 도트 선명도 100%). */
    View icon(Icon icon, int color) {
        boolean active = (color == BRAND_DARK || color == INK || color == GOLD);
        android.graphics.Bitmap bmp = PixelCatSprites.navPixelIcon(icon, active);
        ImageView image = new ImageView(context);
        int sz = dp(24);
        image.setImageBitmap(android.graphics.Bitmap.createScaledBitmap(bmp, sz, sz, false));
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return image;
    }

    /** 14×14 픽셀 RPG 아이템 슬롯형 카테고리 아이콘. */
    View categoryIcon(String category, String merchant) {
        android.graphics.Bitmap bmp = PixelCatSprites.categoryPixelIcon(category, merchant);
        return pixelItemIcon(bmp, category);
    }

    View relicIcon(String id) {
        return pixelItemIcon(PixelCatSprites.relicPixelIcon(id), id);
    }

    private View pixelItemIcon(android.graphics.Bitmap bmp, String category) {
        ImageView image = new ImageView(context);
        // Whole-pixel scaling and CENTER prevent ImageView from smoothing the dots again.
        int sz = bmp.getWidth() * Math.max(1, dp(29) / bmp.getWidth());
        image.setImageBitmap(android.graphics.Bitmap.createScaledBitmap(bmp, sz, sz, false));
        image.setScaleType(ImageView.ScaleType.CENTER);
        image.setPadding(dp(5), dp(5), dp(5), dp(5));
        int[] backgrounds = {SOFT, LIME_SOFT, MIST, BRAND_TINT};
        String safeCategory = category == null ? "기타" : category;
        image.setBackground(bevelShape(backgrounds[Math.floorMod(safeCategory.hashCode(), backgrounds.length)],
                6, PIXEL_OUTLINE, 0xffbba07c));
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return image;
    }
}
