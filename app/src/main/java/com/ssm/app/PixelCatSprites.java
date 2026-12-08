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
 * wide chubby loaf silhouette + 4 stubby legs + :3 dot-eye face + pink blush cheeks
 * + warm cheese-tabby stripes + tiny hiking backpack. Strictly nearest-neighbor rendered.
 */
final class PixelCatSprites {
    static final int WIDTH = 24;
    static final int HEIGHT = 20;
    static final int FOOT_BASELINE_Y = 18;

    // Restrained warm cheese-tabby 8-bit palette
    private static final int K = 0xff2b211d; // Warm espresso 1px outline
    private static final int O = 0xffee9a3e; // Vibrant cheese orange fur
    private static final int L = 0xfffac26a; // Sunny cream-orange highlight
    private static final int S = 0xffbd6724; // Caramel tabby stripes & under-shade
    private static final int C = 0xffffefc9; // Warm cream chest bib
    private static final int P = 0xfff598aa; // Soft pink blush cheeks
    private static final int E = 0xff1e1613; // Crisp dot eyes & :3 mouth
    private static final int G = 0xff3b684e; // Forest green hiking backpack
    private static final int Y = 0xfff2ca66; // Golden clasp / sparkle / note
    private static final int B = 0xff9ed4e6; // Sky blue sweat drop / Zzz
    private static final int R = 0xffe65c65; // Berry red heart / beanie / scarf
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
        // Facing LEFT by default (matching reference images); flipped horizontally when walking right.
        // 24 columns x 20 rows, symmetric face centered at x=7, grounded feet at y=17 (FOOT_BASELINE_Y=18).
        CAT_GRIDS.put(Pose.IDLE_0, new String[]{
                "........................",
                "........................",
                "....K.....K.............",
                "...KOK...KOK............",
                "...KOKKKKKOK.......KK...",
                "..KOOOSOSOOOK.....KOSK..",
                "..KOOOOOOOOOOK....KOOK..",
                "..KOOEOEOEOOOOK...KOSK..",
                "..KOPOEOEOPOKKKK..KOOK..",
                "..KOOOCCCOOOKGGGK.KOSK..",
                "..KOOOCCCOOOKGYGKKOOOK..",
                "..KOOOOOOOOOKGGGKOOOOK..",
                "..KOOOOOOOOOOKKKOOOOOK..",
                "..KOOSSOOOOOOOOOOOSSK...",
                "...KSSOOOOOOOOOOOSSK....",
                "....KKKKKKKKKKKKKKKK....",
                ".....KOK.KOK..KOK.KOK...",
                ".....KKK.KKK..KKK.KKK...",
                "........................",
                "........................"
        });
        CAT_GRIDS.put(Pose.IDLE_1, new String[]{
                "........................",
                "........................",
                "........................",
                "....K.....K.............",
                "...KOK...KOK........KK..",
                "...KOKKKKKOK.......KOSK.",
                "..KOOOSOSOOOK......KOOK.",
                "..KOOOOOOOOOOK.....KOSK.",
                "..KOOEOEOEOOOOK....KOOK.",
                "..KOPOEOEOPOKKKK..KKOSK.",
                "..KOOOCCCOOOKGGGK.KOOOK.",
                "..KOOOCCCOOOKGYGKSOOOK..",
                "..KOOOOOOOOOKGGGKOOOOK..",
                "..KOOSSOOOOOOKKKOOOSSK..",
                "...KSSOOOOOOOOOOOSSK....",
                "....KKKKKKKKKKKKKKKK....",
                ".....KOK.KOK..KOK.KOK...",
                ".....KKK.KKK..KKK.KKK...",
                "........................",
                "........................"
        });
        CAT_GRIDS.put(Pose.BLINK, new String[]{
                "........................",
                "........................",
                "....K.....K.............",
                "...KOK...KOK............",
                "...KOKKKKKOK.......KK...",
                "..KOOOSOSOOOK.....KOSK..",
                "..KOOOOOOOOOOK....KOOK..",
                "..KOOSOEOOSOOOK...KOSK..",
                "..KOPOEOEOPOKKKK..KOOK..",
                "..KOOOCCCOOOKGGGK.KOSK..",
                "..KOOOCCCOOOKGYGKKOOOK..",
                "..KOOOOOOOOOKGGGKOOOOK..",
                "..KOOOOOOOOOOKKKOOOOOK..",
                "..KOOSSOOOOOOOOOOOSSK...",
                "...KSSOOOOOOOOOOOSSK....",
                "....KKKKKKKKKKKKKKKK....",
                ".....KOK.KOK..KOK.KOK...",
                ".....KKK.KKK..KKK.KKK...",
                "........................",
                "........................"
        });
        CAT_GRIDS.put(Pose.WALK_0, new String[]{
                "........................",
                "....K.....K.............",
                "...KOK...KOK............",
                "...KOKKKKKOK........KK..",
                "..KOOOSOSOOOK......KOSK.",
                "..KOOOOOOOOOOK.....KOOK.",
                "..KOOEOEOEOOOOK....KOSK.",
                "..KOPOEOEOPOKKKK...KOOK.",
                "..KOOOCCCOOOKGGGK.KKOSK.",
                "..KOOOCCCOOOKGYGK.KOOOK.",
                "..KOOOOOOOOOKGGGKSOOOK..",
                "..KOOOOOOOOOOKKKOOOOOK..",
                "..KOOSSOOOOOOOOOOOSSK...",
                "...KSSOOOOOOOOOOOSSK....",
                "....KKKKKKKKKKKKKKKK....",
                "....KOK...KOKKOK...KOK..",
                "....KKK...KKKKKK...KKK..",
                "........................",
                "........................",
                "........................"
        });
        CAT_GRIDS.put(Pose.WALK_1, new String[]{
                "........................",
                "........................",
                "....K.....K.............",
                "...KOK...KOK.......KK...",
                "...KOKKKKKOK......KOSK..",
                "..KOOOSOSOOOK.....KOOK..",
                "..KOOOOOOOOOOK....KOSK..",
                "..KOOEOEOEOOOOK...KOOK..",
                "..KOPOEOEOPOKKKK.KKOSK..",
                "..KOOOCCCOOOKGGGKKOOOK..",
                "..KOOOCCCOOOKGYGKSOOOK..",
                "..KOOOOOOOOOKGGGKOOOOK..",
                "..KOOOOOOOOOOKKKOOOOOK..",
                "..KOOSSOOOOOOOOOOOSSK...",
                "...KSSOOOOOOOOOOOSSK....",
                "....KKKKKKKKKKKKKKKK....",
                "......KOKKOK...KOKKOK...",
                "......KKKKKK...KKKKKK...",
                "........................",
                "........................"
        });
        CAT_GRIDS.put(Pose.CLIMB_0, new String[]{
                "...K.....K..............",
                "..KOK...KOK.............",
                "..KOKKKKKOK.............",
                ".KOOOSOSOOOK........KK..",
                ".KOOOOOOOOOOK......KOSK.",
                ".KOOEOEOEOOOOK.....KOOK.",
                ".KOPOEOEOPOKKKK....KOSK.",
                ".KOOOCCCOOOKGGGK..KKOOK.",
                ".KOOOCCCOOOKGYGK.KOOOSK.",
                "..KOOOOOOOOKGGGK.KOOOOK.",
                "..KOOOOOOOOOOKKKOOOOOK..",
                "...KOOSSOOOOOOOOOOSSK...",
                "....KSSOOOOOOOOOOSSK....",
                ".....KKKKKKKKKKKKKK.....",
                "....KOK...KOK...KOK.....",
                "....KKK...KKK...KKK.....",
                "........................",
                "........................",
                "........................",
                "........................"
        });
        CAT_GRIDS.put(Pose.CLIMB_1, new String[]{
                "........................",
                "...K.....K..............",
                "..KOK...KOK.............",
                "..KOKKKKKOK.......KK....",
                ".KOOOSOSOOOK.....KOSK...",
                ".KOOOOOOOOOOK....KOOK...",
                ".KOOEOEOEOOOOK...KOSK...",
                ".KOPOEOEOPOKKKK.KKOOK...",
                ".KOOOCCCOOOKGGGKKOOOSK..",
                ".KOOOCCCOOOKGYGKSOOOOK..",
                "..KOOOOOOOOKGGGKOOOOOK..",
                "..KOOOOOOOOOOKKKOOOOOK..",
                "...KOOSSOOOOOOOOOOSSK...",
                "....KSSOOOOOOOOOOSSK....",
                ".....KKKKKKKKKKKKKK.....",
                "......KOK..KOK..KOK.....",
                "......KKK..KKK..KKK.....",
                "........................",
                "........................",
                "........................"
        });
        CAT_GRIDS.put(Pose.TIRED_0, new String[]{
                "........................",
                ".B......................",
                "BBB.....................",
                "BBB.....................",
                "....K.....K.............",
                "...KOK...KOK............",
                "...KOKKKKKOK............",
                "..KOOOSOSOOOK...........",
                "..KOOOOOOOOOOK..........",
                "..KOOSOEOOSOOOK.....KK..",
                "..KOPOEOEOPOKKKK...KOSK.",
                "..KOOOCCCOOOKGGGK.KKOOK.",
                "..KOOOCCCOOOKGYGKKOOOSK.",
                "..KOOOOOOOOOKGGGKSOOOOK.",
                "..KOOSSOOOOOOKKKOOOOSSK.",
                "..KSSOOOOOOOOOOOOOOSSK..",
                "...KKKKKKKKKKKKKKKKKK...",
                "........................",
                "........................",
                "........................"
        });
        CAT_GRIDS.put(Pose.TIRED_1, new String[]{
                "........................",
                "........................",
                ".B......................",
                "BBB.....................",
                "....K.....K.............",
                "...KOK...KOK............",
                "...KOKKKKKOK............",
                "..KOOOSOSOOOK...........",
                "..KOOOOOOOOOOK..........",
                "..KOOSOEOOSOOOK.........",
                "..KOPOEOEOPOKKKK...KK...",
                "..KOOOCCCOOOKGGGK.KOSK..",
                "..KOOOCCCOOOKGYGKKKOOK..",
                "..KOOOOOOOOOKGGGKSOOSK..",
                "..KOOSSOOOOOOKKKOOOOSSK.",
                "..KSSOOOOOOOOOOOOOOSSK..",
                "...KKKKKKKKKKKKKKKKKK...",
                "........................",
                "........................",
                "........................"
        });
        CAT_GRIDS.put(Pose.HAPPY_0, new String[]{
                ".YY.....................",
                ".Y......................",
                "YYY.K.....K.............",
                "...KOK...KOK.......KK...",
                "...KOKKKKKOK......KOSK..",
                "..KOOOSOSOOOK.....KOOK..",
                "..KOOOOOOOOOOK....KOSK..",
                "..KOOEOEOEOOOOK...KOOK..",
                "..KOPOEOEOPOKKKK.KKOSK..",
                "..KOOOCCCOOOKGGGKKOOOK..",
                "..KOOOCCCOOOKGYGKSOOOK..",
                "..KOOOOOOOOOKGGGKOOOOK..",
                "..KOOSSOOOOOOKKKOOOSSK..",
                "...KSSOOOOOOOOOOOSSK....",
                "....KKKKKKKKKKKKKKKK....",
                "....KOK...KOK...KOK.....",
                "....KKK...KKK...KKK.....",
                "........................",
                "........................",
                "........................"
        });
        CAT_GRIDS.put(Pose.HAPPY_1, new String[]{
                "YY......................",
                "Y.......................",
                "YYY.....................",
                "....K.....K........KK...",
                "...KOK...KOK......KOSK..",
                "...KOKKKKKOK......KOOK..",
                "..KOOOSOSOOOK.....KOSK..",
                "..KOOOOOOOOOOK...KKOOK..",
                "..KOOEOEOEOOOOK.KOOOSK..",
                "..KOPOEOEOPOKKKK.KOOOK..",
                "..KOOOCCCOOOKGGGKSOOOK..",
                "..KOOOCCCOOOKGYGKOOOOK..",
                "..KOOOOOOOOOKGGGKOOOOK..",
                "..KOOSSOOOOOOKKKOOOSSK..",
                "...KSSOOOOOOOOOOOSSK....",
                "....KKKKKKKKKKKKKKKK....",
                ".....KOK.KOK..KOK.KOK...",
                ".....KKK.KKK..KKK.KKK...",
                "........................",
                "........................"
        });
        CAT_GRIDS.put(Pose.SLEEP_0, new String[]{
                "........................",
                "..................BBB...",
                "....................B...",
                "...................B....",
                "..................BBB...",
                "........................",
                "........................",
                "....K.....K.............",
                "...KOK...KOK............",
                "...KOKKKKKOK............",
                "..KOOOSOSOOOKKKK........",
                "..KOOOOOOOOOOOOOOKKK....",
                "..KOOSOEOOSOOOOOOOOOK...",
                "..KOPOEOEOPOOSSOOOOOK...",
                "..KOOOCCCOOOOOOOOOOOK...",
                "..KSSOOOOOOOOOOOOOSSK...",
                "...KKKKKKKKKKKKKKKKK....",
                "........................",
                "........................",
                "........................"
        });
        CAT_GRIDS.put(Pose.SLEEP_1, new String[]{
                "..................BBB...",
                "....................B...",
                "...................B....",
                "..................BBB...",
                "........................",
                "........................",
                "........................",
                "........................",
                "....K.....K.............",
                "...KOK...KOK............",
                "...KOKKKKKOKKKK.........",
                "..KOOOSOSOOOOOOOOKKK....",
                "..KOOOOOOOOOOOOOOSSOK...",
                "..KOOSOEOOSOOOOOOOOOK...",
                "..KOPOEOEOPOOOOOOOOOK...",
                "..KSSOOOOOOOOOOOOOSSK...",
                "...KKKKKKKKKKKKKKKKK....",
                "........................",
                "........................",
                "........................"
        });
        CAT_GRIDS.put(Pose.PET, new String[]{
                "....RR.RR...............",
                "...RRRRRRR..............",
                "....RRRRR...............",
                ".....RRR................",
                "....K.R...K.............",
                "...KOK...KOK.......KK...",
                "...KOKKKKKOK......KOSK..",
                "..KOOOSOSOOOK.....KOOK..",
                "..KOOSOEOOSOOOK...KOSK..",
                "..KOPOEOEOPOKKKK.KKOOK..",
                "..KOOOCCCOOOKGGGKKOOSK..",
                "..KOOOCCCOOOKGYGKSOOOK..",
                "..KOOOOOOOOOKGGGKOOOOK..",
                "..KOOSSOOOOOOKKKOOOSSK..",
                "...KSSOOOOOOOOOOOSSK....",
                "....KKKKKKKKKKKKKKKK....",
                ".....KOK.KOK..KOK.KOK...",
                ".....KKK.KKK..KKK.KKK...",
                "........................",
                "........................"
        });
        CAT_GRIDS.put(Pose.CELEBRATE, new String[]{
                ".Y..........Y...........",
                "YYY........YYY..........",
                ".Y..K.....K.Y...........",
                "...KOK...KOK.......KK...",
                "...KOKKKKKOK......KOSK..",
                "..KOOOSOSOOOK.....KOOK..",
                "..KOOEOEOEOOOOK...KOSK..",
                "..KOPOEOEOPOKKKK.KKOOK..",
                "..KOOOCCCOOOKGGGKKOOSK..",
                "..KOOOCCCOOOKGYGKSOOOK..",
                "..KOOOOOOOOOKGGGKOOOOK..",
                "..KOOSSOOOOOOKKKOOOSSK..",
                "...KSSOOOOOOOOOOOSSK....",
                "....KKKKKKKKKKKKKKKK....",
                "....KOK...KOK...KOK.....",
                "....KKK...KKK...KKK.....",
                "........................",
                "........................",
                "........................",
                "........................"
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

        int packColor = switch (safe(packId)) {
            case "pack_berry" -> R;
            case "pack_sky" -> B;
            default -> G;
        };

        for (int y = 0; y < HEIGHT; y++) {
            String row = grid[y];
            for (int x = 0; x < WIDTH; x++) {
                int color = colorFor(row.charAt(x), packColor);
                if (color != 0) bmp.setPixel(x, y, color);
            }
        }

        if (pose != Pose.SLEEP_0 && pose != Pose.SLEEP_1) {
            int headY = (pose == Pose.WALK_0 || pose == Pose.CLIMB_0) ? 2
                    : (pose == Pose.TIRED_0 || pose == Pose.TIRED_1 ? 5 : 3);
            applyHat(bmp, safe(hatId), headY);
            applyScarf(bmp, safe(scarfId), headY + 7);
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
                "...YOYYOY...",
                "...YOOOOY...",
                "..KROOOORK..",
                "..KSSSSSSK..",
                ".KSSSSSSSSK.",
                "..KKKKKKKK.."
        }) : cachedGrid("prop_fire_1", new String[]{
                ".....Y......",
                "....YYY.....",
                "....YOOY....",
                "...YOOYOY...",
                "...YOOOOY...",
                "..KROOOORK..",
                "..KSSSSSSK..",
                ".KSSSSSSSSK.",
                "..KKKKKKKK.."
        });
    }

    static Bitmap tent() {
        return cachedGrid("prop_tent", new String[]{
                ".......KK.......",
                "......KGGK......",
                ".....KGGGGK.....",
                "....KGGYYGGK....",
                "...KGGGGGGGGK...",
                "..KGGGGKKGGGGK..",
                ".KGGGGKCCKGGGGK.",
                ".KGGGKCCCCKGGGK.",
                "KKKKKKCCCCKKKKKK"
        });
    }

    static Bitmap butterfly(int frame) {
        return frame % 2 == 0 ? cachedGrid("prop_bf_0", new String[]{
                "YY..YY",
                "YYKKYY",
                ".YKKY.",
                "YY..YY"
        }) : cachedGrid("prop_bf_1", new String[]{
                ".Y..Y.",
                ".YKKY.",
                "..KK..",
                ".Y..Y."
        });
    }

    static void drawPixelBitmap(Canvas canvas, Bitmap bmp, float left, float top, int scale, Paint paint) {
        drawPixelBitmap(canvas, bmp, left, top, scale, false, paint);
    }

    static void drawPixelBitmap(Canvas canvas, Bitmap bmp, float left, float top, int scale,
                                boolean flipHorizontal, Paint paint) {
        int dstW = bmp.getWidth() * scale;
        int dstH = bmp.getHeight() * scale;
        int l = Math.round(left);
        int t = Math.round(top);
        if (!flipHorizontal) {
            canvas.drawBitmap(bmp, null, new Rect(l, t, l + dstW, t + dstH), paint);
        } else {
            canvas.save();
            canvas.scale(-1f, 1f, l + dstW / 2f, t + dstH / 2f);
            canvas.drawBitmap(bmp, null, new Rect(l, t, l + dstW, t + dstH), paint);
            canvas.restore();
        }
    }

    private static Bitmap cachedGrid(String key, String[] grid) {
        Bitmap cached = CACHE.get(key);
        if (cached != null) return cached;
        int h = grid.length;
        int w = grid[0].length();
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int color = colorFor(grid[y].charAt(x), G);
                if (color != 0) bmp.setPixel(x, y, color);
            }
        }
        CACHE.put(key, bmp);
        return bmp;
    }

    private static void applyHat(Bitmap bmp, String hatId, int topY) {
        if (hatId.isEmpty()) return;
        switch (hatId) {
            case "hat_beanie" -> {
                px(bmp, 7, topY - 1, Y); px(bmp, 8, topY - 1, Y);
                fillRect(bmp, 5, topY, 10, topY + 1, R);
                fillRect(bmp, 4, topY + 1, 11, topY + 1, K);
            }
            case "hat_explorer" -> {
                fillRect(bmp, 5, topY, 10, topY + 1, G);
                fillRect(bmp, 3, topY + 1, 12, topY + 1, M);
                px(bmp, 7, topY, Y); px(bmp, 8, topY, Y);
            }
            case "hat_straw" -> {
                fillRect(bmp, 5, topY, 10, topY, Y);
                fillRect(bmp, 3, topY + 1, 12, topY + 1, Y);
                fillRect(bmp, 5, topY + 1, 10, topY + 1, R);
            }
            case "hat_crown" -> {
                px(bmp, 5, topY - 1, Y); px(bmp, 8, topY - 1, Y); px(bmp, 10, topY - 1, Y);
                fillRect(bmp, 5, topY, 10, topY + 1, Y);
                px(bmp, 7, topY, R); px(bmp, 8, topY, R);
            }
            default -> { }
        }
    }

    private static void applyScarf(Bitmap bmp, String scarfId, int y) {
        if (scarfId.isEmpty()) return;
        int c = "scarf_crimson".equals(scarfId) ? R : M;
        fillRect(bmp, 4, y, 10, y + 1, c);
        px(bmp, 10, y + 2, c);
        px(bmp, 9, y + 2, Y);
    }

    private static void fillRect(Bitmap bmp, int x0, int y0, int x1, int y1, int color) {
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) px(bmp, x, y, color);
        }
    }

    private static void px(Bitmap bmp, int x, int y, int color) {
        if (x >= 0 && x < bmp.getWidth() && y >= 0 && y < bmp.getHeight()) bmp.setPixel(x, y, color);
    }

    private static int colorFor(char ch, int packColor) {
        return switch (ch) {
            case 'K' -> K;
            case 'O' -> O;
            case 'L' -> L;
            case 'S' -> S;
            case 'C' -> C;
            case 'P' -> P;
            case 'E' -> E;
            case 'G' -> packColor;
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
