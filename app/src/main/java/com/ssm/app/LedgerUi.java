package com.ssm.app;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

final class LedgerUi {
    static final int PAPER = 0xfff6f5f0;
    static final int SURFACE = 0xffffffff;
    static final int INK = 0xff15141c;
    static final int MUTED = 0xff72707e;
    static final int BRAND = 0xff6246ea;
    static final int BRAND_DARK = 0xff1b1726;
    static final int BRAND_TINT = 0xffece7ff;
    static final int SOFT = 0xfff3f0ff;
    static final int LIME = 0xffc9e84b;
    static final int LIME_SOFT = 0xfff4f8e4;
    static final int LIME_LINE = 0xffe0e8c2;
    static final int MIST = 0xfff1f2f6;
    static final int LINE = 0xffeae7df;
    static final int DANGER = 0xffd13b4c;
    static final int HERO_MUTED = 0xffcfc6e8;

    private final Context context;

    LedgerUi(Context context) {
        this.context = context;
    }

    TextView text(String label, float size, int color, boolean bold) {
        TextView view = new TextView(context);
        view.setText(label);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(Typeface.create(bold ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        return view;
    }

    TextView heading(String label, float size) {
        TextView view = text(label, size, INK, true);
        view.setLetterSpacing(-0.025f);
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
        return bentoCard(SURFACE, LINE, padding);
    }

    LinearLayout bentoCard(int fill, int stroke, int padding) {
        LinearLayout layout = column();
        layout.setPadding(dp(padding), dp(padding), dp(padding), dp(padding));
        layout.setBackground(shape(fill, 26, stroke));
        return layout;
    }

    Button button(String label, boolean emphasized, View.OnClickListener action) {
        Button button = new Button(context);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextSize(14);
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        button.setMinHeight(dp(48));
        button.setMinimumHeight(dp(48));
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setPadding(dp(14), dp(6), dp(14), dp(6));
        button.setTextColor(emphasized ? SURFACE : BRAND_DARK);
        button.setBackground(ripple(emphasized ? BRAND : SURFACE, 16, emphasized ? 0 : LINE));
        button.setStateListAnimator(null);
        button.setOnClickListener(action);
        return button;
    }

    GradientDrawable shape(int fill, int radius, int stroke) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(fill);
        background.setCornerRadius(dp(radius));
        if (stroke != 0) background.setStroke(dp(1), stroke);
        return background;
    }

    RippleDrawable ripple(int fill, int radius, int stroke) {
        return new RippleDrawable(ColorStateList.valueOf(0x226246ea),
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
        divider.setMinimumHeight(dp(1));
        divider.setBackgroundColor(LINE);
        return divider;
    }

    int dp(float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    enum Icon { HOME, TRANSACTIONS, ANALYSIS, SETTINGS }

    View icon(Icon icon, int color) {
        int drawable = switch (icon) {
            case HOME -> R.drawable.ic_nav_home;
            case TRANSACTIONS -> R.drawable.ic_nav_transactions;
            case ANALYSIS -> R.drawable.ic_nav_analysis;
            case SETTINGS -> R.drawable.ic_nav_settings;
        };
        ImageView image = new ImageView(context);
        image.setImageResource(drawable);
        image.setImageTintList(ColorStateList.valueOf(color));
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return image;
    }

    View categoryIcon(String category) {
        int drawable = switch (category) {
            case "식비" -> R.drawable.ic_category_food;
            case "카페" -> R.drawable.ic_category_cafe;
            case "쇼핑" -> R.drawable.ic_category_shopping;
            case "교통" -> R.drawable.ic_category_transport;
            case "의료" -> R.drawable.ic_category_medical;
            case "문화", "구독" -> R.drawable.ic_category_culture;
            default -> R.drawable.ic_category_other;
        };
        ImageView image = new ImageView(context);
        image.setImageResource(drawable);
        image.setImageTintList(ColorStateList.valueOf(BRAND_DARK));
        image.setPadding(dp(10), dp(10), dp(10), dp(10));
        // Cohesive tonal icon tiles (obsidian/lavender/cream-lime/mist) without clashing rainbow pastels.
        int[] backgrounds = {SOFT, MIST, LIME_SOFT, BRAND_TINT};
        image.setBackground(shape(backgrounds[Math.floorMod(category.hashCode(), backgrounds.length)], 15, 0));
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return image;
    }
}
