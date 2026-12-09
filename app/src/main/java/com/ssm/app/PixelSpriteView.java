package com.ssm.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.view.View;

/**
 * 200종 도감·아이콘·몬스터를 추가 비트맵 할당(RAM 낭비) 없이
 * nearest-neighbor(filterBitmap=false) 100% 칼같은 도트로 렌더링하는 전용 픽셀 뷰.
 */
final class PixelSpriteView extends View {
    private Bitmap bitmap;
    private final Paint paint = new Paint();
    private final Rect dst = new Rect();

    PixelSpriteView(Context context, Bitmap bitmap) {
        super(context);
        this.bitmap = bitmap;
        paint.setFilterBitmap(false);
        paint.setAntiAlias(false);
        paint.setDither(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    void setBitmap(Bitmap bmp) {
        this.bitmap = bmp;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (bitmap == null || bitmap.isRecycled()) return;
        int vw = getWidth() - getPaddingLeft() - getPaddingRight();
        int vh = getHeight() - getPaddingTop() - getPaddingBottom();
        if (vw <= 0 || vh <= 0) return;
        int bw = bitmap.getWidth();
        int bh = bitmap.getHeight();
        if (bw <= 0 || bh <= 0) return;

        float scale = Math.min(vw / (float) bw, vh / (float) bh);
        int dw = Math.max(1, Math.round(bw * scale));
        int dh = Math.max(1, Math.round(bh * scale));
        int left = getPaddingLeft() + (vw - dw) / 2;
        int top = getPaddingTop() + (vh - dh) / 2;
        dst.set(left, top, left + dw, top + dh);
        canvas.drawBitmap(bitmap, null, dst, paint);
    }
}
