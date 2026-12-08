package com.ssm.app;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/**
 * Pure 8-bit 2D pixel art sprite sheet (24x20 logical grid) for "씀냥이":
 * continuous round chubby loaf silhouette + wide-spaced :3 dot-eye face + pink blush cheeks
 * + warm cheese-tabby orange/honey/cinnamon fur + 4 dainty paws + slim striped upward tail.
 * Strictly nearest-neighbor rendered at integer pixel scales.
 */
final class PixelCatSprites {
    static final int WIDTH = 24;
    static final int HEIGHT = 20;
    static final int FOOT_BASELINE_Y = 20;

    // Warm cheese-tabby 8-bit palette blended from reference silhouettes and colors
    private static final int K = 0xff2b1d16; // Warm dark espresso 1px outline
    private static final int E = 0xff1e1410; // Crisp dot eyes & :3 mouth
    private static final int O = 0xffe8883a; // Vibrant warm cheese-tangerine fur
    private static final int L = 0xfff8b24c; // Soft honey-gold chest tuft
    private static final int S = 0xffb85d24; // Rich cinnamon-caramel tabby stripes
    private static final int D = 0xffd2722d; // Soft lower-belly shading
    private static final int P = 0xfff79ab0; // Soft rosy pink blush cheeks
    private static final int G = 0xff457557; // Forest green optional pack / leaf
    private static final int Y = 0xfff6d365; // Golden clasp / sparkle / note
    private static final int B = 0xff9ed8eb; // Sky blue sweat drop / Zzz
    private static final int R = 0xffe86068; // Berry red heart / beanie / scarf
    private static final int W = 0xffffffff; // Pure white highlight
    private static final int M = 0xff78945c; // Moss green scarf / hat brim

    enum Pose {
        IDLE_0, IDLE_1, BLINK,
        WALK_0, WALK_1,
        CLIMB_0, CLIMB_1,
        TIRED_0, TIRED_1,
        HAPPY_0, HAPPY_1,
        SLEEP_0, SLEEP_1,
        PET, CELEBRATE
    }

    private static final EnumMap<Pose, String[]> CAT_GRIDS = new EnumMap<>(Pose.class);
    private static final Map<String, Bitmap> CACHE = new HashMap<>();

    static {
        // Facing LEFT by default (matching both reference images); flipped horizontally when walking right.
        // 24 columns x 20 rows, continuous chubby loaf body, wide-spaced :3 face, grounded at y=19 (FOOT_BASELINE_Y=20).
        CAT_GRIDS.put(Pose.IDLE_0, new String[]{
                "........................",
                "........................",
                "....K......K............",
                "...KOK....KOK...........",
                "...KOSKKKKOSK........KK.",
                "..KOOOSOSOOOSK......KOOK",
                "..KOOOOOOOOOOK......KSSK",
                ".KOOEOOEOOEOOOKKKK...KOK",
                ".KOPOOEOEOOPOOSOSOK..KSK",
                ".KOOOOOOOOOOOOSOSOKK.KOK",
                ".KOOOOLOLOOOOOOOOOKKSK..",
                ".KOOLLLLLOOOOOOOOOOKOK..",
                ".KDOOLLLLOOOOOOOOOOOK...",
                ".KDOOOLLOOOOOOOOOOOOK...",
                ".KDOOOOOOOOOOOOOOOOOK...",
                ".KSDDOOOOOOOOOOOOOOSK...",
                "..KSDDOOOOOOOOOOOOSK....",
                "...KSDOODDDODDDODSK.....",
                "....KOKKKOKKKKOKKOK.....",
                "....KK..KK...KK..KK....."
        });
        CAT_GRIDS.put(Pose.IDLE_1, new String[]{
                "........................",
                "........................",
                "........................",
                "....K......K............",
                "...KOK....KOK.......KK..",
                "...KOSKKKKOSK......KOOK.",
                "..KOOOSOSOOOSK.....KSSK.",
                "..KOOOOOOOOOOK......KOK.",
                ".KOOEOOEOOEOOOKKKK..KSK.",
                ".KOPOOEOEOOPOOSOSOK.KOK.",
                ".KOOOOOOOOOOOOSOSOKKSK..",
                ".KOOOOLOLOOOOOOOOOKOK...",
                ".KOOLLLLLOOOOOOOOOOOK...",
                ".KDOOLLLLOOOOOOOOOOOK...",
                ".KDOOOLLOOOOOOOOOOOOK...",
                ".KSDDOOOOOOOOOOOOOOSK...",
                "..KSDDOOOOOOOOOOOOSK....",
                "...KSDOODDDODDDODSK.....",
                "....KOKKKOKKKKOKKOK.....",
                "....KK..KK...KK..KK....."
        });
        CAT_GRIDS.put(Pose.BLINK, new String[]{
                "........................",
                "........................",
                "....K......K............",
                "...KOK....KOK...........",
                "...KOSKKKKOSK........KK.",
                "..KOOOSOSOOOSK......KOOK",
                "..KOOOOOOOOOOK......KSSK",
                ".KOOSOOEOOSOOOKKKK...KOK",
                ".KOPOOEOEOOPOOSOSOK..KSK",
                ".KOOOOOOOOOOOOSOSOKK.KOK",
                ".KOOOOLOLOOOOOOOOOKKSK..",
                ".KOOLLLLLOOOOOOOOOOKOK..",
                ".KDOOLLLLOOOOOOOOOOOK...",
                ".KDOOOLLOOOOOOOOOOOOK...",
                ".KDOOOOOOOOOOOOOOOOOK...",
                ".KSDDOOOOOOOOOOOOOOSK...",
                "..KSDDOOOOOOOOOOOOSK....",
                "...KSDOODDDODDDODSK.....",
                "....KOKKKOKKKKOKKOK.....",
                "....KK..KK...KK..KK....."
        });
        CAT_GRIDS.put(Pose.WALK_0, new String[]{
                "........................",
                "....K......K............",
                "...KOK....KOK...........",
                "...KOSKKKKOSK........KK.",
                "..KOOOSOSOOOSK......KOOK",
                "..KOOOOOOOOOOK......KSSK",
                ".KOOEOOEOOEOOOKKKK...KOK",
                ".KOPOOEOEOOPOOSOSOK..KSK",
                ".KOOOOOOOOOOOOSOSOKK.KOK",
                ".KOOOOLOLOOOOOOOOOKKSK..",
                ".KOOLLLLLOOOOOOOOOOKOK..",
                ".KDOOLLLLOOOOOOOOOOOK...",
                ".KDOOOLLOOOOOOOOOOOOK...",
                ".KDOOOOOOOOOOOOOOOOOK...",
                ".KSDDOOOOOOOOOOOOOOSK...",
                "..KSDDOOOOOOOOOOOOSK....",
                "...KSDOODDDODDDODSK.....",
                "...KOK..KOKKKOK..KOK....",
                "...KK....KK..KK...KK....",
                "........................"
        });
        CAT_GRIDS.put(Pose.WALK_1, new String[]{
                "........................",
                "........................",
                "....K......K............",
                "...KOK....KOK.......KK..",
                "...KOSKKKKOSK......KOOK.",
                "..KOOOSOSOOOSK.....KSSK.",
                "..KOOOOOOOOOOK......KOK.",
                ".KOOEOOEOOEOOOKKKK..KSK.",
                ".KOPOOEOEOOPOOSOSOK.KOK.",
                ".KOOOOOOOOOOOOSOSOKKSK..",
                ".KOOOOLOLOOOOOOOOOKOK...",
                ".KOOLLLLLOOOOOOOOOOOK...",
                ".KDOOLLLLOOOOOOOOOOOK...",
                ".KDOOOLLOOOOOOOOOOOOK...",
                ".KDOOOOOOOOOOOOOOOOOK...",
                ".KSDDOOOOOOOOOOOOOOSK...",
                "..KSDDOOOOOOOOOOOOSK....",
                "...KSDOODDDODDDODSK.....",
                ".....KOKKOKKKKOKKOK.....",
                ".....KK..KK..KK..KK....."
        });
        CAT_GRIDS.put(Pose.CLIMB_0, new String[]{
                "...K......K.............",
                "..KOK....KOK............",
                "..KOSKKKKOSK............",
                ".KOOOSOSOOOSK........KK.",
                ".KOOOOOOOOOOK.......KOOK",
                "KOOEOOEOOEOOOKKKK...KSSK",
                "KOPOOEOEOOPOOSOSOK...KOK",
                "KOOOOOOOOOOOOSOSOKK..KSK",
                "KOOOOLOLOOOOOOOOOKK.KOK.",
                "KOOLLLLLOOOOOOOOOOKKSK..",
                ".KDOOLLLLOOOOOOOOOOKOK..",
                ".KDOOOLLOOOOOOOOOOOOK...",
                ".KDOOOOOOOOOOOOOOOOOK...",
                "..KSDDOOOOOOOOOOOOOSK...",
                "...KSDDOOOOOOOOOOOSK....",
                "....KSDOODDDODDDOSK.....",
                "...KOK..KOKKKOK..KOK....",
                "...KK....KK..KK...KK....",
                "........................",
                "........................"
        });
        CAT_GRIDS.put(Pose.CLIMB_1, new String[]{
                "........................",
                "...K......K.............",
                "..KOK....KOK............",
                "..KOSKKKKOSK.......KK...",
                ".KOOOSOSOOOSK.....KOOK..",
                ".KOOOOOOOOOOK.....KSSK..",
                "KOOEOOEOOEOOOKKKK..KOK..",
                "KOPOOEOEOOPOOSOSOK.KSK..",
                "KOOOOOOOOOOOOSOSOKKKOK..",
                "KOOOOLOLOOOOOOOOOOKSK...",
                "KOOLLLLLOOOOOOOOOOKOK...",
                ".KDOOLLLLOOOOOOOOOOOK...",
                ".KDOOOLLOOOOOOOOOOOOK...",
                "..KSDDOOOOOOOOOOOOOSK...",
                "...KSDDOOOOOOOOOOOSK....",
                "....KSDOODDDODDDOSK.....",
                ".....KOKKOKKKKOKKOK.....",
                ".....KK..KK..KK..KK.....",
                "........................",
                "........................"
        });
        CAT_GRIDS.put(Pose.TIRED_0, new String[]{
                ".B......................",
                "BBB.....................",
                "BBB.....................",
                "....K......K............",
                "...KOK....KOK...........",
                "...KOSKKKKOSK...........",
                "..KOOOSOSOOOSK..........",
                "..KOOOOOOOOOOK.......KK.",
                ".KOOSOOEOOSOOOKKKK..KOOK",
                ".KOPOOEOEOOPOOSOSOK.KSSK",
                ".KOOOOOOOOOOOOSOSOKKKOK.",
                ".KOOOOLOLOOOOOOOOOOKKSK.",
                ".KOOLLLLLOOOOOOOOOOKOK..",
                ".KDOOLLLLOOOOOOOOOOOK...",
                ".KDOOOOOOOOOOOOOOOOOK...",
                ".KSDDOOOOOOOOOOOOOOSK...",
                "..KSDDOOOOOOOOOOOOSK....",
                "...KSDOODDDODDDODSK.....",
                "....KKKKKKKKKKKKKKK.....",
                "........................"
        });
        CAT_GRIDS.put(Pose.TIRED_1, new String[]{
                "........................",
                ".B......................",
                "BBB.....................",
                "BBB.....................",
                "....K......K............",
                "...KOK....KOK...........",
                "...KOSKKKKOSK...........",
                "..KOOOSOSOOOSK..........",
                "..KOOOOOOOOOOK......KK..",
                ".KOOSOOEOOSOOOKKKK.KOOK.",
                ".KOPOOEOEOOPOOSOSOKKSSK.",
                ".KOOOOOOOOOOOOSOSOKKOK..",
                ".KOOOOLOLOOOOOOOOOKKSK..",
                ".KOOLLLLLOOOOOOOOOOKOK..",
                ".KDOOOOOOOOOOOOOOOOOK...",
                ".KSDDOOOOOOOOOOOOOOSK...",
                "..KSDDOOOOOOOOOOOOSK....",
                "...KSDOODDDODDDODSK.....",
                "....KKKKKKKKKKKKKKK.....",
                "........................"
        });
        CAT_GRIDS.put(Pose.HAPPY_0, new String[]{
                "..YY....................",
                "..Y.....................",
                ".YY.K......K............",
                ".YYOK....KOK.......KK...",
                "...KOSKKKKOSK.....KOOK..",
                "..KOOOSOSOOOSK....KSSK..",
                "..KOOOOOOOOOOK.....KOK..",
                ".KOOEOOEOOEOOOKKKK.KSK..",
                ".KOPOOEOEOOPOOSOSOKKOK..",
                ".KOOOOOOOOOOOOSOSOKSK...",
                ".KOOOOLOLOOOOOOOOOKOK...",
                ".KOOLLLLLOOOOOOOOOOOK...",
                ".KDOOLLLLOOOOOOOOOOOK...",
                ".KDOOOLLOOOOOOOOOOOOK...",
                ".KDOOOOOOOOOOOOOOOOOK...",
                ".KSDDOOOOOOOOOOOOOOSK...",
                "..KSDDOOOOOOOOOOOOSK....",
                "...KSDOODDDODDDODSK.....",
                "...KOK..KOKKKOK..KOK....",
                "...KK....KK..KK...KK...."
        });
        CAT_GRIDS.put(Pose.HAPPY_1, new String[]{
                "........................",
                "..YY....................",
                "..Y.K......K............",
                ".YYOK....KOK........KK..",
                ".YYKOSKKKKOSK......KOOK.",
                "..KOOOSOSOOOSK.....KSSK.",
                "..KOOOOOOOOOOK......KOK.",
                ".KOOEOOEOOEOOOKKKK..KSK.",
                ".KOPOOEOEOOPOOSOSOK.KOK.",
                ".KOOOOOOOOOOOOSOSOKKSK..",
                ".KOOOOLOLOOOOOOOOOKOK...",
                ".KOOLLLLLOOOOOOOOOOOK...",
                ".KDOOLLLLOOOOOOOOOOOK...",
                ".KDOOOLLOOOOOOOOOOOOK...",
                ".KDOOOOOOOOOOOOOOOOOK...",
                ".KSDDOOOOOOOOOOOOOOSK...",
                "..KSDDOOOOOOOOOOOOSK....",
                "...KSDOODDDODDDODSK.....",
                "....KOKKKOKKKKOKKOK.....",
                "....KK..KK...KK..KK....."
        });
        CAT_GRIDS.put(Pose.SLEEP_0, new String[]{
                "........................",
                ".................BBB....",
                "...................B....",
                "..................B.....",
                ".................BBB....",
                "........................",
                "........................",
                "........................",
                "....K......K............",
                "...KOK....KOK...........",
                "...KOSKKKKOSKKKK........",
                "..KOOOSOSOOOSOSOKKK.....",
                "..KOOOOOOOOOSOSOOOOK....",
                ".KOOSOOEOOSOOOOOOOOOK...",
                ".KOPOOEOEOOPOOOOOOOOOK..",
                ".KOOLLLLOOOOOOOOOOOOOK..",
                ".KSDDOOOOOOOOOOOOOOOSK..",
                "..KSDDOOOOOOOOOOOOOSK...",
                "...KKKKKKKKKKKKKKKKK....",
                "........................"
        });
        CAT_GRIDS.put(Pose.SLEEP_1, new String[]{
                ".................BBB....",
                "...................B....",
                "..................B.....",
                ".................BBB....",
                "........................",
                "........................",
                "........................",
                "........................",
                "........................",
                "....K......K............",
                "...KOK....KOKKKK........",
                "...KOSKKKKOSOSOKKK......",
                "..KOOOSOSOOOSOSOOOOK....",
                ".KOOSOOEOOSOOOOOOOOOK...",
                ".KOPOOEOEOOPOOOOOOOOOK..",
                ".KOOLLLLOOOOOOOOOOOOOK..",
                ".KSDDOOOOOOOOOOOOOOOSK..",
                "..KSDDOOOOOOOOOOOOOSK...",
                "...KKKKKKKKKKKKKKKKK....",
                "........................"
        });
        CAT_GRIDS.put(Pose.PET, new String[]{
                ".....RR.RR..............",
                "....RRRRRRR.............",
                ".....RRRRR..............",
                "......RRR...............",
                "....K..R...K............",
                "...KOK....KOK.......KK..",
                "...KOSKKKKOSK......KOOK.",
                "..KOOOSOSOOOSK.....KSSK.",
                "..KOOOOOOOOOOK......KOK.",
                ".KOOSOOEOOSOOOKKKK..KSK.",
                ".KOPOOEOEOOPOOSOSOK.KOK.",
                ".KOOOOOOOOOOOOSOSOKKSK..",
                ".KOOOOLOLOOOOOOOOOKOK...",
                ".KOOLLLLLOOOOOOOOOOOK...",
                ".KDOOLLLLOOOOOOOOOOOK...",
                ".KSDDOOOOOOOOOOOOOOSK...",
                "..KSDDOOOOOOOOOOOOSK....",
                "...KSDOODDDODDDODSK.....",
                "....KOKKKOKKKKOKKOK.....",
                "....KK..KK...KK..KK....."
        });
        CAT_GRIDS.put(Pose.CELEBRATE, new String[]{
                ".Y...........Y..........",
                "YYY.........YYY.........",
                ".Y..K......K.Y..........",
                "...KOK....KOK.......KK..",
                "...KOSKKKKOSK......KOOK.",
                "..KOOOSOSOOOSK.....KSSK.",
                "..KOOOOOOOOOOK......KOK.",
                ".KOOEOOEOOEOOOKKKK..KSK.",
                ".KOPOOEOEOOPOOSOSOK.KOK.",
                ".KOOOOOOOOOOOOSOSOKKSK..",
                ".KOOOOLOLOOOOOOOOOKOK...",
                ".KOOLLLLLOOOOOOOOOOOK...",
                ".KDOOLLLLOOOOOOOOOOOK...",
                ".KDOOOLLOOOOOOOOOOOOK...",
                ".KDOOOOOOOOOOOOOOOOOK...",
                ".KSDDOOOOOOOOOOOOOOSK...",
                "..KSDDOOOOOOOOOOOOSK....",
                "...KSDOODDDODDDODSK.....",
                "...KOK..KOKKKOK..KOK....",
                "...KK....KK..KK...KK...."
        });
    }

    private PixelCatSprites() {}

    static Paint pixelPaint() {
        Paint paint = new Paint();
        paint.setAntiAlias(false);
        paint.setFilterBitmap(false);
        paint.setDither(false);
        return paint;
    }

    static Bitmap cat(Pose pose, String hatId, String scarfId, String packId) {
        String key = pose.name() + "|" + safe(hatId) + "|" + safe(scarfId) + "|" + safe(packId);
        Bitmap cached = CACHE.get(key);
        if (cached != null) return cached;

        Bitmap bmp = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888);
        String[] grid = CAT_GRIDS.get(pose);
        if (grid == null) grid = CAT_GRIDS.get(Pose.IDLE_0);

        for (int y = 0; y < HEIGHT; y++) {
            String row = grid[y];
            for (int x = 0; x < WIDTH; x++) {
                int color = colorFor(row.charAt(x));
                if (color != 0) bmp.setPixel(x, y, color);
            }
        }

        if (pose != Pose.SLEEP_0 && pose != Pose.SLEEP_1) {
            int headY = (pose == Pose.WALK_0 || pose == Pose.CLIMB_0) ? 2
                    : (pose == Pose.TIRED_0 || pose == Pose.TIRED_1 ? 4 : 3);
            applyHat(bmp, safe(hatId), headY);
            applyScarf(bmp, safe(scarfId), headY + 7);
            applyPack(bmp, safe(packId), headY + 4);
        }

        CACHE.put(key, bmp);
        return bmp;
    }

    static Bitmap coin() {
        return cachedGrid("prop_coin", new String[]{
                "...KKKK..",
                "..KYYYYK.",
                ".KYWYYYYK",
                ".KYWYKYYK",
                ".KYYYKYYK",
                ".KYYYKYYK",
                ".KYYYYYYK",
                "..KYYYYK.",
                "...KKKK.."
        });
    }

    static Bitmap chest(boolean open) {
        return open ? cachedGrid("prop_chest_open", new String[]{
                "...KKKKKKKKKK...",
                "..KYYYYYYYYYYK..",
                ".KYWWWWWWWWWWYK.",
                ".KKKKKKKKKKKKKK.",
                "..KSSSSSSSSSSK..",
                ".KYYYYKKKKYYYYK.",
                ".KSSSSKYYKSSSSK.",
                ".KSSSSKKKKSSSSK.",
                ".KSSSSSSSSSSSSK.",
                ".KSSSSSSSSSSSSK.",
                "..KKKKKKKKKKKK.."
        }) : cachedGrid("prop_chest_closed", new String[]{
                "................",
                "................",
                "..KKKKKKKKKKKK..",
                ".KSSSSSSSSSSSSK.",
                ".KYYYYKKKKYYYYK.",
                ".KSSSSKYYKSSSSK.",
                ".KSSSSKKKKSSSSK.",
                ".KSSSSSSSSSSSSK.",
                ".KSSSSSSSSSSSSK.",
                ".KYYYYYYYYYYYYK.",
                "..KKKKKKKKKKKK.."
        });
    }

    static Bitmap campfire(int frame) {
        return frame % 2 == 0 ? cachedGrid("prop_fire_0", new String[]{
                "......Y.....",
                ".....YYY....",
                "....YOOOY...",
                "...YOOROOY..",
                "...YORRROY..",
                "....ORRRO...",
                "..KKSSSSSKK.",
                ".KSSSSSSSSSK",
                "..KKKKKKKKK."
        }) : cachedGrid("prop_fire_1", new String[]{
                ".....Y......",
                "....YYY.....",
                "....YOOY....",
                "...YOROOY...",
                "...YORRROY..",
                "....ORRRO...",
                "..KKSSSSSKK.",
                ".KSSSSSSSSSK",
                "..KKKKKKKKK."
        });
    }

    static Bitmap tent() {
        return cachedGrid("prop_tent", new String[]{
                "........KK........",
                ".......KGGK.......",
                "......KGGGGK......",
                ".....KGGYYGGK.....",
                "....KGGYYYYGGK....",
                "...KGGGGKKGGGGK...",
                "..KGGGGKKKKGGGGK..",
                ".KGGGGKKKKKKGGGGK.",
                "KGGGGKKKKKKKKGGGGK",
                "KKKKKKKKKKKKKKKKKK"
        });
    }

    static Bitmap butterfly(int frame) {
        return frame % 2 == 0 ? cachedGrid("prop_bf_0", new String[]{
                ".YY..YY.",
                "YYYYYYYY",
                ".YYKKYY.",
                "..YKKY.."
        }) : cachedGrid("prop_bf_1", new String[]{
                "..Y..Y..",
                ".YYKKYY.",
                "..YKKY..",
                "........"
        });
    }

    static void drawPixelBitmap(Canvas canvas, Bitmap bmp, float left, float top, int scale, Paint paint) {
        drawPixelBitmap(canvas, bmp, left, top, scale, false, paint);
    }

    static void drawPixelBitmap(Canvas canvas, Bitmap bmp, float left, float top, int scale, boolean flipX, Paint paint) {
        if (bmp == null || scale <= 0) return;
        int l = Math.round(left);
        int t = Math.round(top);
        int w = bmp.getWidth() * scale;
        int h = bmp.getHeight() * scale;
        if (flipX) {
            canvas.save();
            canvas.scale(-1f, 1f, l + w / 2f, t + h / 2f);
            canvas.drawBitmap(bmp, null, new Rect(l, t, l + w, t + h), paint);
            canvas.restore();
        } else {
            canvas.drawBitmap(bmp, null, new Rect(l, t, l + w, t + h), paint);
        }
    }

    private static Bitmap cachedGrid(String key, String[] grid) {
        Bitmap cached = CACHE.get(key);
        if (cached != null) return cached;
        int h = grid.length;
        int w = grid[0].length();
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        for (int y = 0; y < h; y++) {
            String row = grid[y];
            for (int x = 0; x < w; x++) {
                int c = colorFor(row.charAt(x));
                if (c != 0) bmp.setPixel(x, y, c);
            }
        }
        CACHE.put(key, bmp);
        return bmp;
    }

    private static void applyHat(Bitmap bmp, String hatId, int topY) {
        switch (hatId) {
            case "hat_leaf" -> {
                px(bmp, 7, topY - 1, G); px(bmp, 8, topY - 1, G); px(bmp, 9, topY - 2, M);
                px(bmp, 8, topY, M);
            }
            case "hat_beanie" -> {
                fillRect(bmp, 5, topY - 1, 10, topY, R);
                fillRect(bmp, 4, topY + 1, 11, topY + 1, K);
                px(bmp, 7, topY - 2, Y); px(bmp, 8, topY - 2, Y);
            }
            case "hat_straw" -> {
                fillRect(bmp, 5, topY - 1, 10, topY - 1, Y);
                fillRect(bmp, 3, topY, 12, topY, Y);
                fillRect(bmp, 5, topY, 10, topY, R);
            }
            case "hat_crown" -> {
                px(bmp, 5, topY - 2, Y); px(bmp, 7, topY - 2, Y); px(bmp, 10, topY - 2, Y);
                fillRect(bmp, 5, topY - 1, 10, topY, Y);
                px(bmp, 7, topY - 1, R); px(bmp, 8, topY - 1, R);
            }
            default -> { }
        }
    }

    private static void applyScarf(Bitmap bmp, String scarfId, int y) {
        if (scarfId.isEmpty()) return;
        int c = "scarf_crimson".equals(scarfId) ? R : M;
        fillRect(bmp, 3, y, 11, y + 1, c);
        px(bmp, 10, y + 2, c);
        px(bmp, 9, y + 2, Y);
    }

    /** Optional cute mini hiker satchel resting cleanly on top of the round back ONLY when explicitly equipped. */
    private static void applyPack(Bitmap bmp, String packId, int y) {
        if (packId.isEmpty() || "pack_forest".equals(packId)) return;
        int c = "pack_berry".equals(packId) ? R : ("pack_sky".equals(packId) ? B : G);
        fillRect(bmp, 14, y - 1, 18, y + 2, K);
        fillRect(bmp, 15, y, 17, y + 1, c);
        px(bmp, 16, y, Y);
    }

    private static void fillRect(Bitmap bmp, int x0, int y0, int x1, int y1, int color) {
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) px(bmp, x, y, color);
        }
    }

    private static void px(Bitmap bmp, int x, int y, int color) {
        if (x >= 0 && x < bmp.getWidth() && y >= 0 && y < bmp.getHeight()) bmp.setPixel(x, y, color);
    }

    private static int colorFor(char ch) {
        return switch (ch) {
            case 'K' -> K;
            case 'E' -> E;
            case 'O' -> O;
            case 'L' -> L;
            case 'S' -> S;
            case 'D' -> D;
            case 'P' -> P;
            case 'G' -> G;
            case 'Y' -> Y;
            case 'B' -> B;
            case 'R' -> R;
            case 'W' -> W;
            case 'M' -> M;
            default -> 0;
        };
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }
}
