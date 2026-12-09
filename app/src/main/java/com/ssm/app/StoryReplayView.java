package com.ssm.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.View;

/** Small pixel theatre. Animation stops with the dialog and respects reduced motion. */
@android.annotation.SuppressLint("ViewConstructor") // Programmatic theatre requires an explicit story; never inflated from XML.
final class StoryReplayView extends View {
    private final Paint paint = new Paint();
    private final Paint pixels = new Paint();
    private final OfflineStoryEngine.Story story;
    private final boolean animate;
    private AnimalCatalog.Species companion;
    private int scene;
    private long sceneStarted;

    StoryReplayView(Context context, OfflineStoryEngine.Story story) {
        super(context);
        this.story = story;
        for (var species : AnimalCatalog.allWithLegends()) {
            if (species.name().equals(story.actor())) { companion = species; break; }
        }
        animate = android.animation.ValueAnimator.areAnimatorsEnabled()
                && !context.getSharedPreferences("visual_preferences", Context.MODE_PRIVATE).getBoolean("game_minimal", false);
        pixels.setFilterBitmap(false);
        pixels.setAntiAlias(false);
        setScene(0);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    void setScene(int index) {
        scene = Math.max(0, Math.min(story.scenes().size() - 1, index));
        sceneStarted = SystemClock.uptimeMillis();
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        float density = getResources().getDisplayMetrics().density;
        float t = animate ? Math.min(1f, (SystemClock.uptimeMillis() - sceneStarted) / 1400f) : 0.6f;
        int w = getWidth(), h = getHeight();
        canvas.drawColor(scene < 2 ? 0xff263e51 : (scene == 4 ? 0xffe8b26b : 0xff34304e));
        for (int i = 0; i < 17; i++) {
            paint.setColor(i % 3 == scene % 3 ? 0xffffd970 : 0xffa2c8d7);
            float x = (i * 47 + 19) % Math.max(1, w);
            float y = (i * 23 + 9) % Math.max(1, h / 2);
            canvas.drawRect(x, y, x + density * 2, y + density * 2, paint);
        }
        paint.setColor(0xff45664b);
        canvas.drawRect(0, h * .73f, w, h, paint);
        paint.setColor(0xff87a25e);
        canvas.drawRect(0, h * .73f, w, h * .73f + 4 * density, paint);
        Bitmap item = switch (scene) {
            case 0 -> WorldAdventureEngine.campItemPreview("camp_tent");
            case 1 -> PixelCatSprites.categoryPixelIcon("생활", "");
            case 2 -> PixelCatSprites.relicPixelIcon("acorn_core");
            case 3 -> story.relicId().isEmpty() ? PixelCatSprites.categoryPixelIcon("기타", "")
                    : PixelCatSprites.relicPixelIcon(story.relicId());
            default -> PixelCatSprites.categoryPixelIcon("기타", "");
        };
        int itemScale = Math.max(1, (int) Math.min(w * .4f / item.getWidth(), h * .42f / item.getHeight()));
        float bob = animate ? (float) Math.sin(t * Math.PI * 2) * density * 3 : 0;
        PixelCatSprites.drawPixelBitmap(canvas, item, w * .57f - item.getWidth() * itemScale / 2,
                h * .26f + bob, itemScale, pixels);
        var pose = animate && t < .85f ? (((int) (t * 6) & 1) == 0 ? PixelCatSprites.Pose.WALK_0 : PixelCatSprites.Pose.WALK_1)
                : PixelCatSprites.Pose.HAPPY_0;
        Bitmap cat = PixelCatSprites.cat(pose, "", "", "");
        int scale = Math.max(2, (int) (density * 2));
        PixelCatSprites.drawPixelBitmap(canvas, cat, w * (.08f + .25f * t), h * .76f - cat.getHeight() * scale,
                scale, true, pixels);
        if (companion != null) {
            Bitmap animal = AnimalCatalog.sprite(companion, animate ? ((int) (t * 6) & 1) : 0, false);
            int animalScale = Math.max(1, Math.round(density));
            PixelCatSprites.drawPixelBitmap(canvas, animal, w * (.28f + .25f * t),
                    h * .76f - animal.getHeight() * animalScale, animalScale, pixels);
        }
        if (animate && t < 1f && isAttachedToWindow()) postInvalidateOnAnimation();
    }
}
