package com.ssm.app;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.MotionEvent;
import android.view.View;

import java.util.List;
import java.util.function.IntConsumer;

/** Charts use a restrained monochrome-violet tonal ramp paired with accessible text breakdowns. */
final class LedgerCharts {
    static final int[] COLORS = {
            0xff1b1726, // 1st: Deep Obsidian
            0xff6246ea, // 2nd: Signature Violet
            0xff9b87f5, // 3rd: Soft Iris
            0xffd4cbfc, // 4th: Mist Lavender
            0xffe4e2ec  // 5th+: Neutral Cool Stone
    };

    private LedgerCharts() {}

    static int color(int index) {
        return COLORS[Math.min(Math.max(0, index), COLORS.length - 1)];
    }

    @SuppressLint("ViewConstructor") // Data-bearing views are created only from code.
    static final class Ring extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF arc = new RectF();
        private final long[] values;
        private final IntConsumer select;
        private final long total;
        private int active = -1;

        Ring(Context context, List<TransactionDb.CategoryTotal> items, IntConsumer select) {
            super(context);
            this.select = select;
            values = items.stream().mapToLong(x -> Math.max(0, x.amount())).toArray();
            long sum = 0;
            for (long value : values) sum += value;
            total = sum;
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float size = Math.min(getWidth(), getHeight());
            float stroke = size * .108f;
            float inset = stroke * .72f;
            arc.set((getWidth() - size) / 2f + inset, (getHeight() - size) / 2f + inset,
                    (getWidth() + size) / 2f - inset, (getHeight() + size) / 2f - inset);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(stroke);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setColor(0xffefedf4);
            canvas.drawArc(arc, -90, 360, false, paint);
            if (total <= 0) return;

            int visibleCount = 0;
            for (long value : values) if (value > 0) visibleCount++;
            float angle = -90;
            for (int i = 0; i < values.length; i++) {
                if (values[i] <= 0) continue;
                float sweep = 360f * values[i] / total;
                float gap = visibleCount > 1 ? Math.min(4.5f, sweep * 0.24f) : 0f;
                paint.setColor(color(i));
                paint.setStrokeWidth(i == active ? stroke * 1.2f : stroke);
                canvas.drawArc(arc, angle + gap / 2f, Math.max(.8f, sweep - gap), false, paint);
                angle += sweep;
            }
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            if (total <= 0 || select == null) return false;
            if (event.getAction() == MotionEvent.ACTION_UP) {
                float x = event.getX() - getWidth() / 2f;
                float y = event.getY() - getHeight() / 2f;
                float distance = (float) Math.hypot(x, y);
                float radius = Math.min(getWidth(), getHeight()) / 2f;
                if (distance < radius * .58f || distance > radius) return true;
                double angle = (Math.toDegrees(Math.atan2(y, x)) + 450d) % 360d;
                double start = 0;
                for (int i = 0; i < values.length; i++) {
                    start += 360d * values[i] / total;
                    if (angle < start) {
                        active = i;
                        invalidate();
                        performClick();
                        select.accept(i);
                        break;
                    }
                }
                return true;
            }
            return event.getAction() == MotionEvent.ACTION_DOWN;
        }

        @Override public boolean performClick() { super.performClick(); return true; }
    }

    @SuppressLint("ViewConstructor") // Data-bearing views are created only from code.
    static final class Trend extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path line = new Path();
        private final Path fill = new Path();
        private final long[] values;
        private final int color;
        private float[] pointsX;
        private float[] pointsY;
        private Shader shader;

        Trend(Context context, long[] values, int color) {
            super(context);
            this.values = values.clone();
            this.color = color;
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        @Override protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
            super.onSizeChanged(width, height, oldWidth, oldHeight);
            long max = 1;
            for (long value : values) max = Math.max(max, value);
            pointsX = new float[values.length];
            pointsY = new float[values.length];
            float pad = getResources().getDisplayMetrics().density * 5f;
            float top = height * .14f;
            float bottom = height * .88f;
            for (int i = 0; i < values.length; i++) {
                pointsX[i] = pad + (width - pad * 2f) * i / Math.max(1, values.length - 1);
                pointsY[i] = bottom - (bottom - top) * Math.max(0, values[i]) / max;
            }
            shader = new LinearGradient(0, 0, 0, height, (color & 0xffffff) | 0x44000000,
                    color & 0xffffff, Shader.TileMode.CLAMP);
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (values.length < 2 || pointsX == null) return;
            line.reset();
            line.moveTo(pointsX[0], pointsY[0]);
            for (int i = 1; i < values.length; i++) {
                float mid = (pointsX[i - 1] + pointsX[i]) / 2f;
                line.cubicTo(mid, pointsY[i - 1], mid, pointsY[i], pointsX[i], pointsY[i]);
            }
            fill.set(line);
            fill.lineTo(pointsX[values.length - 1], getHeight());
            fill.lineTo(pointsX[0], getHeight());
            fill.close();
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(shader);
            canvas.drawPath(fill, paint);
            paint.setShader(null);
            paint.setColor(color);
            paint.setStrokeWidth(getResources().getDisplayMetrics().density * 2.1f);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            canvas.drawPath(line, paint);

            // Luminous endpoint halo
            float ex = pointsX[values.length - 1];
            float ey = pointsY[values.length - 1];
            float d = getResources().getDisplayMetrics().density;
            paint.setStyle(Paint.Style.FILL);
            paint.setColor((color & 0xffffff) | 0x44000000);
            canvas.drawCircle(ex, ey, d * 5.8f, paint);
            paint.setColor(color);
            canvas.drawCircle(ex, ey, d * 3.1f, paint);
        }
    }
}
