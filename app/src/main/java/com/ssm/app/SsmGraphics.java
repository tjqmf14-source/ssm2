package com.ssm.app;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** Original minimalist charms and mascot graphics drawn with crisp vector geometry. */
final class SsmGraphics {
    private SsmGraphics() {}

    enum Mood { HERO, CHEER, SLEEP }
    enum Charm { COIN_PLUS, RECEIPT_CHECK, PIGGY_JAR, SPARK_CROWN }

    /** "씀이": original round coin-purse buddy with crisp editorial ink line and lime sparkle. */
    @SuppressLint("ViewConstructor")
    static final class SsmBuddy extends View {
        private final Mood mood;
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF oval = new RectF();
        private final Path path = new Path();

        SsmBuddy(Context context, Mood mood) {
            super(context);
            this.mood = mood;
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth();
            float h = getHeight();
            float s = Math.min(w, h);
            if (s <= 0) return;
            float cx = w / 2f;
            float cy = h * 0.54f;
            float r = s * 0.34f;
            float line = Math.max(2f, s * 0.045f);

            // Soft aura behind mascot on hero/dark cards
            if (mood == Mood.HERO) {
                fill.setStyle(Paint.Style.FILL);
                fill.setColor(0x28c9e84b);
                canvas.drawCircle(cx, cy, r * 1.32f, fill);
            }

            // Little clasp ears on top (coin-purse silhouette)
            fill.setStyle(Paint.Style.FILL);
            fill.setColor(mood == Mood.HERO ? LedgerUi.LIME : LedgerUi.BRAND);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeWidth(line);
            stroke.setStrokeCap(Paint.Cap.ROUND);
            stroke.setStrokeJoin(Paint.Join.ROUND);
            stroke.setColor(LedgerUi.BRAND_DARK);

            float earR = r * 0.24f;
            canvas.drawCircle(cx - r * 0.36f, cy - r * 0.86f, earR, fill);
            canvas.drawCircle(cx - r * 0.36f, cy - r * 0.86f, earR, stroke);
            canvas.drawCircle(cx + r * 0.36f, cy - r * 0.86f, earR, fill);
            canvas.drawCircle(cx + r * 0.36f, cy - r * 0.86f, earR, stroke);

            // Chubby rounded body
            oval.set(cx - r * 1.04f, cy - r * 0.88f, cx + r * 1.04f, cy + r * 0.90f);
            fill.setColor(mood == Mood.HERO ? LedgerUi.LIME : (mood == Mood.SLEEP ? 0xffebe6ff : 0xffdfd7ff));
            canvas.drawRoundRect(oval, r * 0.86f, r * 0.86f, fill);
            canvas.drawRoundRect(oval, r * 0.86f, r * 0.86f, stroke);

            // Soft highlight shine on upper-left
            fill.setColor(0x55ffffff);
            canvas.drawCircle(cx - r * 0.42f, cy - r * 0.36f, r * 0.16f, fill);

            // Rosy/lavender cheeks
            fill.setColor(mood == Mood.HERO ? 0x556246ea : 0x456246ea);
            canvas.drawCircle(cx - r * 0.50f, cy + r * 0.14f, r * 0.13f, fill);
            canvas.drawCircle(cx + r * 0.50f, cy + r * 0.14f, r * 0.13f, fill);

            // Eyes & expression
            fill.setColor(LedgerUi.BRAND_DARK);
            if (mood == Mood.SLEEP) {
                stroke.setStrokeWidth(line * 0.9f);
                oval.set(cx - r * 0.44f, cy - r * 0.12f, cx - r * 0.16f, cy + r * 0.08f);
                canvas.drawArc(oval, 10, 160, false, stroke);
                oval.set(cx + r * 0.16f, cy - r * 0.12f, cx + r * 0.44f, cy + r * 0.08f);
                canvas.drawArc(oval, 10, 160, false, stroke);
                canvas.drawCircle(cx, cy + r * 0.24f, r * 0.07f, fill);
            } else {
                canvas.drawCircle(cx - r * 0.30f, cy - r * 0.05f, r * 0.105f, fill);
                canvas.drawCircle(cx + r * 0.30f, cy - r * 0.05f, r * 0.105f, fill);
                // Eye catchlight
                fill.setColor(0xffffffff);
                canvas.drawCircle(cx - r * 0.33f, cy - r * 0.09f, r * 0.035f, fill);
                canvas.drawCircle(cx + r * 0.27f, cy - r * 0.09f, r * 0.035f, fill);
                // Smile arc
                stroke.setStrokeWidth(line * 0.85f);
                oval.set(cx - r * 0.18f, cy + r * 0.02f, cx + r * 0.18f, cy + r * 0.28f);
                canvas.drawArc(oval, 20, 140, false, stroke);
            }

            // Tiny 4-point sparkle top-right
            drawSparkle(canvas, cx + r * 1.12f, cy - r * 0.88f, r * 0.24f,
                    mood == Mood.HERO ? 0xffffffff : LedgerUi.BRAND);
        }

        private void drawSparkle(Canvas canvas, float x, float y, float radius, int color) {
            fill.setColor(color);
            path.reset();
            path.moveTo(x, y - radius);
            path.quadTo(x, y, x + radius, y);
            path.quadTo(x, y, x, y + radius);
            path.quadTo(x, y, x - radius, y);
            path.quadTo(x, y, x, y - radius);
            path.close();
            canvas.drawPath(path, fill);
        }
    }

    /** Compact Pin-1 inspired bento tile corner illustrations. */
    @SuppressLint("ViewConstructor")
    static final class BentoCharm extends View {
        private final Charm charm;
        private final boolean darkSurface;
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final Path path = new Path();

        BentoCharm(Context context, Charm charm, boolean darkSurface) {
            super(context);
            this.charm = charm;
            this.darkSurface = darkSurface;
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth();
            float h = getHeight();
            float s = Math.min(w, h);
            if (s <= 0) return;
            float line = Math.max(1.8f, s * 0.045f);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeWidth(line);
            stroke.setStrokeCap(Paint.Cap.ROUND);
            stroke.setStrokeJoin(Paint.Join.ROUND);

            switch (charm) {
                case COIN_PLUS -> {
                    // Back translucent lavender coin
                    fill.setColor(darkSurface ? 0x389b87f5 : 0x336246ea);
                    canvas.drawCircle(w * 0.38f, h * 0.44f, s * 0.28f, fill);
                    // Front crisp lime coin
                    fill.setColor(LedgerUi.LIME);
                    canvas.drawCircle(w * 0.62f, h * 0.58f, s * 0.28f, fill);
                    stroke.setColor(LedgerUi.BRAND_DARK);
                    canvas.drawCircle(w * 0.62f, h * 0.58f, s * 0.28f, stroke);
                    // Crisp + mark inside front coin
                    float cx = w * 0.62f;
                    float cy = h * 0.58f;
                    float arm = s * 0.11f;
                    canvas.drawLine(cx - arm, cy, cx + arm, cy, stroke);
                    canvas.drawLine(cx, cy - arm, cx, cy + arm, stroke);
                    // Tiny floating sparkle
                    fill.setColor(darkSurface ? 0xffffffff : LedgerUi.BRAND);
                    canvas.drawCircle(w * 0.24f, h * 0.72f, s * 0.045f, fill);
                }
                case RECEIPT_CHECK -> {
                    // Soft tilted shadow slip
                    fill.setColor(0x286246ea);
                    rect.set(w * 0.26f, h * 0.16f, w * 0.80f, h * 0.82f);
                    canvas.drawRoundRect(rect, s * 0.14f, s * 0.14f, fill);
                    // White crisp slip
                    fill.setColor(0xffffffff);
                    rect.set(w * 0.18f, h * 0.22f, w * 0.72f, h * 0.86f);
                    canvas.drawRoundRect(rect, s * 0.14f, s * 0.14f, fill);
                    stroke.setColor(LedgerUi.BRAND_DARK);
                    canvas.drawRoundRect(rect, s * 0.14f, s * 0.14f, stroke);
                    // Mini lines
                    stroke.setColor(0xffcfc8e8);
                    canvas.drawLine(w * 0.30f, h * 0.44f, w * 0.58f, h * 0.44f, stroke);
                    canvas.drawLine(w * 0.30f, h * 0.60f, w * 0.50f, h * 0.60f, stroke);
                    // Floating violet check badge
                    fill.setColor(LedgerUi.BRAND);
                    canvas.drawCircle(w * 0.74f, h * 0.30f, s * 0.16f, fill);
                    stroke.setColor(0xffffffff);
                    path.reset();
                    path.moveTo(w * 0.67f, h * 0.30f);
                    path.lineTo(w * 0.72f, h * 0.35f);
                    path.lineTo(w * 0.81f, h * 0.25f);
                    canvas.drawPath(path, stroke);
                }
                case PIGGY_JAR -> {
                    // Jar body
                    fill.setColor(0xffffffff);
                    rect.set(w * 0.22f, h * 0.28f, w * 0.78f, h * 0.88f);
                    canvas.drawRoundRect(rect, s * 0.18f, s * 0.18f, fill);
                    // Stacked lime & violet coins inside jar
                    fill.setColor(LedgerUi.LIME);
                    canvas.drawCircle(w * 0.42f, h * 0.68f, s * 0.11f, fill);
                    fill.setColor(0xff9b87f5);
                    canvas.drawCircle(w * 0.58f, h * 0.72f, s * 0.11f, fill);
                    fill.setColor(LedgerUi.BRAND);
                    canvas.drawCircle(w * 0.50f, h * 0.54f, s * 0.10f, fill);
                    // Crisp jar outline + lid
                    stroke.setColor(LedgerUi.BRAND_DARK);
                    canvas.drawRoundRect(rect, s * 0.18f, s * 0.18f, stroke);
                    fill.setColor(LedgerUi.LIME);
                    rect.set(w * 0.32f, h * 0.16f, w * 0.68f, h * 0.28f);
                    canvas.drawRoundRect(rect, s * 0.06f, s * 0.06f, fill);
                    canvas.drawRoundRect(rect, s * 0.06f, s * 0.06f, stroke);
                }
                case SPARK_CROWN -> {
                    // Minimal geometric 4-point star + accent dot
                    float cx = w * 0.46f;
                    float cy = h * 0.52f;
                    float r = s * 0.34f;
                    fill.setColor(LedgerUi.BRAND);
                    path.reset();
                    path.moveTo(cx, cy - r);
                    path.quadTo(cx, cy, cx + r, cy);
                    path.quadTo(cx, cy, cx, cy + r);
                    path.quadTo(cx, cy, cx - r, cy);
                    path.quadTo(cx, cy, cx, cy - r);
                    path.close();
                    canvas.drawPath(path, fill);
                    fill.setColor(LedgerUi.LIME);
                    canvas.drawCircle(w * 0.80f, h * 0.28f, s * 0.13f, fill);
                    stroke.setColor(LedgerUi.BRAND_DARK);
                    stroke.setStrokeWidth(Math.max(1.5f, s * 0.05f));
                    canvas.drawCircle(w * 0.80f, h * 0.28f, s * 0.13f, stroke);
                }
            }
        }
    }
}
