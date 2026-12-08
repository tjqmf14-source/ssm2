package com.ssm.app;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/**
 * Pure 8-bit 2D pixel art sprite sheet (24x24 logical grid) for "씀냥이" (chubby cheese-tabby cat)
 * plus pixel equipment overlays and world props. Rendered strictly with nearest-neighbor scaling.
 */
final class PixelCatSprites {
    static final int SIZE = 24;

    // Restrained 8-bit warm pixel palette (PRD 4.4 & 5.3)
    private static final int K = 0xff29372f; // Deep Charcoal outline
    private static final int O = 0xffe9a54e; // Cheese Orange primary fur
    private static final int S = 0xffc97a2e; // Tabby Stripe / shade
    private static final int C = 0xfff5f0df; // Warm Cream belly & muzzle
    private static final int P = 0xffe8927c; // Soft Peach nose / blush
    private static final int E = 0xff1d2621; // Crisp dot eye
    private static final int G = 0xff365b46; // Forest Green backpack
    private static final int Y = 0xffe9c46a; // Golden Coin / clasp
    private static final int B = 0xffa9cfdf; // Sky Blue sweat drop / pack accent
    private static final int R = 0xffd65d52; // Warm Berry / scarf / roof accent
    private static final int W = 0xffffffff; // Bright highlight
    private static final int M = 0xff78945c; // Moss Green leaf / scarf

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
        // Consistent 24x24 chubby 4-legged cheese-tabby cat facing right, foot baseline y = 21.
        // Columns 0..23, Rows 0..23.
        CAT_GRIDS.put(Pose.IDLE_0, new String[]{
                "........................",
                "........................",
                "........................",
                "........................",
                "........................",
                ".............KK...KK....",
                "............KOKK.KKOK...",
                "............KOOSOSOK....",
                "...........KOOOOOOOOOK..",
                ".......KK..KOOEOOEOOOK..",
                "......KGGKKOOPCCCCPOOK..",
                "....KKKGYGKOOCCCCCCOK...",
                "...KOTKGKKOOOOOOOOOOK...",
                "..KOT.KKOOSOOSOOOOOOK...",
                "..KO..KOOOOOOOOOOOOOK...",
                "..KK..KOOOSOOOSCCCCK....",
                "......KOOOOOOOCCCCK.....",
                "......KOOOOOOOCCCK......",
                ".......KOOOOOOOOOK......",
                ".......KOOOK.KOOOK......",
                ".......KCKKK.KCKKK......",
                ".......KKK...KKK........",
                "........................",
                "........................"
        });
        CAT_GRIDS.put(Pose.IDLE_1, new String[]{
                "........................",
                "........................",
                "........................",
                "........................",
                "........................",
                "........................",
                ".............KK...KK....",
                "............KOKK.KKOK...",
                "............KOOSOSOK....",
                "...........KOOOOOOOOOK..",
                ".......KK..KOOEOOEOOOK..",
                "......KGGKKOOPCCCCPOOK..",
                "....KKKGYGKOOCCCCCCOK...",
                "...KOTKGKKOOOOOOOOOOK...",
                "..KOT.KKOOSOOSOOOOOOK...",
                "..KO..KOOOOOOOOOOOOOK...",
                "..KK..KOOOSOOOSCCCCK....",
                "......KOOOOOOOCCCCK.....",
                ".......KOOOOOOOOOK......",
                ".......KOOOK.KOOOK......",
                ".......KCKKK.KCKKK......",
                ".......KKK...KKK........",
                "........................",
                "........................"
        });
        CAT_GRIDS.put(Pose.BLINK, new String[]{
                "........................",
                "........................",
                "........................",
                "........................",
                "........................",
                ".............KK...KK....",
                "............KOKK.KKOK...",
                "............KOOSOSOK....",
                "...........KOOOOOOOOOK..",
                ".......KK..KOOSSOOSSOK..",
                "......KGGKKOOPCCCCPOOK..",
                "....KKKGYGKOOCCCCCCOK...",
                "...KOTKGKKOOOOOOOOOOK...",
                "..KOT.KKOOSOOSOOOOOOK...",
                "..KO..KOOOOOOOOOOOOOK...",
                "..KK..KOOOSOOOSCCCCK....",
                "......KOOOOOOOCCCCK.....",
                "......KOOOOOOOCCCK......",
                ".......KOOOOOOOOOK......",
                ".......KOOOK.KOOOK......",
                ".......KCKKK.KCKKK......",
                ".......KKK...KKK........",
                "........................",
                "........................"
        });
        CAT_GRIDS.put(Pose.WALK_0, new String[]{
                "........................",
                "........................",
                "........................",
                "........................",
                ".............KK...KK....",
                "............KOKK.KKOK...",
                "............KOOSOSOK....",
                "...........KOOOOOOOOOK..",
                ".......KK..KOOEOOEOOOK..",
                "..KK..KGGKKOOPCCCCPOOK..",
                ".KOTKKKGYGKOOCCCCCCOK...",
                "..KOT.KGKKOOOOOOOOOOK...",
                "...KK.KKOOSOOSOOOOOOK...",
                "......KOOOOOOOOOOOOOK...",
                "......KOOOSOOOSCCCCK....",
                "......KOOOOOOOCCCCK.....",
                ".......KOOOOOOOOOK......",
                "......KOOOK...KOOOK.....",
                ".....KCKKK.....KCKKK....",
                ".....KKK.......KKK......",
                "........................",
                "........................",
                "........................",
                "........................"
        });
        CAT_GRIDS.put(Pose.WALK_1, new String[]{
                "........................",
                "........................",
                "........................",
                "........................",
                "........................",
                ".............KK...KK....",
                "............KOKK.KKOK...",
                "............KOOSOSOK....",
                "...........KOOOOOOOOOK..",
                ".......KK..KOOEOOEOOOK..",
                "......KGGKKOOPCCCCPOOK..",
                "...KK.KGYGKOOCCCCCCOK...",
                "..KOTKKGKKOOOOOOOOOOK...",
                "..KO..KKOOSOOSOOOOOOK...",
                "..KK..KOOOOOOOOOOOOOK...",
                "......KOOOSOOOSCCCCK....",
                "......KOOOOOOOCCCCK.....",
                ".......KOOOOOOOOOK......",
                "........KOOOKKOOOK......",
                "........KCKKKKCKKK......",
                "........KKK..KKK........",
                "........................",
                "........................",
                "........................"
        });
        CAT_GRIDS.put(Pose.CLIMB_0, new String[]{
                "........................",
                "........................",
                "........................",
                "..............KK...KK...",
                ".............KOKK.KKOK..",
                ".............KOOSOSOK...",
                "............KOOOOOOOOOK.",
                ".......KK...KOOEOOEOOOK.",
                "......KGGKK.KOOPCCCCPOK.",
                ".....KKGYGK.KOOCCCCCCK..",
                "....KOTKGKKOOOOOOOOOOK..",
                "...KO..KKOOSOOSOOOOOOK..",
                "...KK..KOOOOOOOOOOOKK...",
                ".......KOOOSOOOSCCCKOK..",
                ".......KOOOOOOOCCCKKCK..",
                ".......KOOOOOOOOOK..KK..",
                "......KOOOK..KOOOK......",
                ".....KCKKK....KKK.......",
                ".....KKK................",
                "........................",
                "........................",
                "........................",
                "........................",
                "........................"
        });
        CAT_GRIDS.put(Pose.CLIMB_1, new String[]{
                "........................",
                "........................",
                "........................",
                "........................",
                "..............KK...KK...",
                ".............KOKK.KKOK..",
                ".............KOOSOSOK...",
                "............KOOOOOOOOOK.",
                ".......KK...KOOEOOEOOOK.",
                "......KGGKK.KOOPCCCCPOK.",
                ".....KKGYGK.KOOCCCCCCK..",
                "....KOTKGKKOOOOOOOOOOK..",
                "...KO..KKOOSOOSOOOOOOK..",
                "...KK..KOOOOOOOOOOOOOK..",
                ".......KOOOSOOOSCCCCK...",
                ".......KOOOOOOOCCCK.....",
                ".......KOOOOOOOOOK......",
                ".......KOOOK.KOOOK......",
                ".......KCKKK..KCKKK.....",
                ".......KKK....KKK.......",
                "........................",
                "........................",
                "........................",
                "........................"
        });
        CAT_GRIDS.put(Pose.TIRED_0, new String[]{
                "........................",
                "........................",
                "........................",
                "........................",
                "...................B....",
                "..................BBB...",
                "..................BBB...",
                ".............KK...KK....",
                "............KOKK.KKOK...",
                "............KOOSOSOK....",
                "...........KOOOOOOOOOK..",
                ".......KK..KOOSKOOSKOK..",
                "......KGGKKOOPCCCCPOOK..",
                ".....KKGYGKOOCCCCCCOK...",
                "....KOTKGKKOOOOOOOOOK...",
                "...KO..KKOOSOOSOOOOOK...",
                "...KK.KOOOOOOOOOOOOOK...",
                "......KOOOSOOOSCCCCK....",
                ".....KOOOOOOOOCCCCK.....",
                ".....KCKOOOOOOOOCCK.....",
                ".....KKKOOOOOOOOOKK.....",
                ".......KKKKKKKKKK.......",
                "........................",
                "........................"
        });
        CAT_GRIDS.put(Pose.TIRED_1, new String[]{
                "........................",
                "........................",
                "........................",
                "........................",
                "........................",
                "...................B....",
                "..................BBB...",
                "........................",
                ".............KK...KK....",
                "............KOKK.KKOK...",
                "............KOOSOSOK....",
                "...........KOOOOOOOOOK..",
                ".......KK..KOOSSOOSSOK..",
                "......KGGKKOOPCCCCPOOK..",
                ".....KKGYGKOOCCCCCCOK...",
                "....KOTKGKKOOOOOOOOOK...",
                "...KO..KKOOSOOSOOOOOK...",
                "...KK.KOOOOOOOOOOOOOK...",
                "......KOOOSOOOSCCCCK....",
                ".....KCKOOOOOOOOCCK.....",
                ".....KKKOOOOOOOOOKK.....",
                ".......KKKKKKKKKK.......",
                "........................",
                "........................"
        });
        CAT_GRIDS.put(Pose.HAPPY_0, new String[]{
                "....................YY..",
                "....................Y...",
                "..................YYY...",
                ".............KK...KK....",
                "............KOKK.KKOK...",
                "....KK......KOOSOSOK....",
                "...KOT.....KOOOOOOOOOK..",
                "...KO..KK..KOKEOOKEOOK..",
                "...KO.KGGKKOOPCCCCPOOK..",
                "....KKKGYGKOOCCCCCCOK...",
                "......KGKKOOOOOOOOOOK...",
                "......KKOOSOOSOOOOOOK...",
                "......KOOOOOOOOOOOOOK...",
                "......KOOOSOOOSCCCCK....",
                "......KOOOOOOOCCCCK.....",
                ".......KOOOOOOOOOK......",
                "......KOOOK...KOOOK.....",
                ".....KCKKK.....KCKKK....",
                ".....KKK.......KKK......",
                "........................",
                "........................",
                "........................",
                "........................",
                "........................"
        });
        CAT_GRIDS.put(Pose.HAPPY_1, new String[]{
                "...................YY...",
                "...................Y....",
                ".................YYY....",
                "........................",
                ".............KK...KK....",
                "...KK.......KOKK.KKOK...",
                "..KOT.......KOOSOSOK....",
                "..KO.......KOOOOOOOOOK..",
                "...KO..KK..KOKEOOKEOOK..",
                "....KKKGGKKOOPCCCCPOOK..",
                "......KGYGKOOCCCCCCOK...",
                "......KGKKOOOOOOOOOOK...",
                "......KKOOSOOSOOOOOOK...",
                "......KOOOOOOOOOOOOOK...",
                "......KOOOSOOOSCCCCK....",
                "......KOOOOOOOCCCCK.....",
                ".......KOOOOOOOOOK......",
                ".......KOOOK.KOOOK......",
                ".......KCKKK.KCKKK......",
                ".......KKK...KKK........",
                "........................",
                "........................",
                "........................",
                "........................"
        });
        CAT_GRIDS.put(Pose.SLEEP_0, new String[]{
                "........................",
                "........................",
                "........................",
                "........................",
                "..................BBB...",
                "...................B....",
                "..................BBB...",
                "........................",
                "........................",
                "........................",
                "........................",
                ".........KK...KK........",
                "........KOKK.KKOK.......",
                "......KKKOOSOSOKKK......",
                ".....KOOOOOOOOOOOOK.....",
                "....KOOOSOOSSOOSOOOK....",
                "...KOOOOOOKOOOKOOOOOK...",
                "...KOOOOPCCCCCCPOOOOK...",
                "...KOOOOCCCCCCCCOOOOK...",
                "....KOOOOOOOOOOOOOOK....",
                ".....KKKKKKKKKKKKKK.....",
                "........................",
                "........................",
                "........................"
        });
        CAT_GRIDS.put(Pose.SLEEP_1, new String[]{
                "........................",
                "........................",
                "........................",
                "..................BBB...",
                "...................B....",
                "..................BBB...",
                "........................",
                "........................",
                "........................",
                "........................",
                "........................",
                "........................",
                ".........KK...KK........",
                "........KOKK.KKOK.......",
                "......KKKOOSOSOKKK......",
                ".....KOOOOOOOOOOOOK.....",
                "....KOOOSOOSSOOSOOOK....",
                "...KOOOOOOKOOOKOOOOOK...",
                "...KOOOOPCCCCCCPOOOOK...",
                "....KOOOOCCCCCCOOOOK....",
                ".....KKKKKKKKKKKKKK.....",
                "........................",
                "........................",
                "........................"
        });
        CAT_GRIDS.put(Pose.PET, new String[]{
                "...............RR.RR....",
                "..............RRRRRRR...",
                "...............RRRRR....",
                "................RRR.....",
                ".................R......",
                ".............KK...KK....",
                "............KOKK.KKOK...",
                "............KOOSOSOK....",
                "...........KOOOOOOOOOK..",
                ".......KK..KOKEOOKEOOK..",
                "......KGGKKOOPPCCPPOOK..",
                "....KKKGYGKOOCCCCCCOK...",
                "...KOTKGKKOOOOOOOOOOK...",
                "..KOT.KKOOSOOSOOOOOOK...",
                "..KO..KOOOOOOOOOOOOOK...",
                "..KK..KOOOSOOOSCCCCK....",
                "......KOOOOOOOCCCCK.....",
                "......KOOOOOOOCCCK......",
                ".......KOOOOOOOOOK......",
                ".......KOOOK.KOOOK......",
                ".......KCKKK.KCKKK......",
                ".......KKK...KKK........",
                "........................",
                "........................"
        });
        CAT_GRIDS.put(Pose.CELEBRATE, new String[]{
                ".........Y..........Y...",
                "........YYY........YYY..",
                ".........Y..........Y...",
                ".............KK...KK....",
                "............KOKK.KKOK...",
                "............KOOSOSOK....",
                "...........KOOOOOOOOOK..",
                ".......KK..KOKEOOKEOOK..",
                "......KGGKKOOPCCCCPOOK..",
                "....KKKGYGKOOCCCCCCOK...",
                "...KOTKGKKOOOOOOOOOOKK..",
                "..KOT.KKOOSOOSOOOOOOKCK.",
                "..KO..KOOOOOOOOOOOOOKKK.",
                "..KK..KOOOSOOOSCCCCK....",
                "......KOOOOOOOCCCCK.....",
                ".......KOOOOOOOOOK......",
                "......KOOOK...KOOOK.....",
                ".....KCKKK.....KCKKK....",
                ".....KKK.......KKK......",
                "........................",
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

        Bitmap bmp = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888);
        String[] grid = CAT_GRIDS.get(pose);
        if (grid == null) grid = CAT_GRIDS.get(Pose.IDLE_0);

        int packColor = switch (safe(packId)) {
            case "pack_berry" -> R;
            case "pack_sky" -> B;
            default -> G;
        };

        for (int y = 0; y < SIZE; y++) {
            String row = grid[y];
            for (int x = 0; x < SIZE; x++) {
                char ch = row.charAt(x);
                int color = colorFor(ch, packColor);
                if (color != 0) bmp.setPixel(x, y, color);
            }
        }

        // Apply pixel-accurate equipment overlays without breaking the 24x24 silhouette
        if (pose != Pose.SLEEP_0 && pose != Pose.SLEEP_1) {
            int headShiftY = (pose == Pose.WALK_0 || pose == Pose.HAPPY_0 || pose == Pose.CELEBRATE) ? -1
                    : (pose == Pose.TIRED_0 || pose == Pose.TIRED_1 ? 2 : (pose == Pose.CLIMB_0 ? -2 : 0));
            applyHat(bmp, safe(hatId), headShiftY);
            applyScarf(bmp, safe(scarfId), headShiftY);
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

    static Bitmap flag() {
        return cachedGrid("prop_flag", new String[]{
                ".KK........",
                ".KRRRRR....",
                ".KRYYYYR...",
                ".KRRRRR....",
                ".K.........",
                ".K.........",
                ".K.........",
                ".K.........",
                ".K.........",
                "KKK........"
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
        Rect dst = new Rect(Math.round(left), Math.round(top),
                Math.round(left) + bmp.getWidth() * scale, Math.round(top) + bmp.getHeight() * scale);
        canvas.drawBitmap(bmp, null, dst, paint);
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

    private static void applyHat(Bitmap bmp, String hatId, int dy) {
        if (hatId.isEmpty()) return;
        int baseY = 4 + dy;
        switch (hatId) {
            case "hat_beanie" -> {
                px(bmp, 15, baseY - 1, Y); px(bmp, 16, baseY - 1, Y);
                fillRect(bmp, 13, baseY, 18, baseY + 1, R);
                fillRect(bmp, 12, baseY + 1, 19, baseY + 1, K);
            }
            case "hat_explorer" -> {
                fillRect(bmp, 13, baseY, 18, baseY + 1, G);
                fillRect(bmp, 11, baseY + 1, 20, baseY + 1, M);
                px(bmp, 15, baseY, Y); px(bmp, 16, baseY, Y);
            }
            case "hat_straw" -> {
                fillRect(bmp, 13, baseY, 18, baseY, Y);
                fillRect(bmp, 11, baseY + 1, 20, baseY + 1, Y);
                fillRect(bmp, 13, baseY + 1, 18, baseY + 1, R);
            }
            case "hat_crown" -> {
                px(bmp, 13, baseY - 1, Y); px(bmp, 15, baseY - 1, Y); px(bmp, 18, baseY - 1, Y);
                fillRect(bmp, 13, baseY, 18, baseY + 1, Y);
                px(bmp, 15, baseY, R); px(bmp, 16, baseY, R);
            }
            case "hat_flower" -> {
                px(bmp, 18, baseY, W); px(bmp, 19, baseY - 1, W); px(bmp, 20, baseY, W);
                px(bmp, 19, baseY + 1, W); px(bmp, 19, baseY, Y);
            }
            default -> { }
        }
    }

    private static void applyScarf(Bitmap bmp, String scarfId, int dy) {
        if (scarfId.isEmpty()) return;
        int y = 12 + dy;
        int c = "scarf_crimson".equals(scarfId) ? R : M;
        fillRect(bmp, 12, y, 18, y + 1, c);
        px(bmp, 12, y + 2, c);
        px(bmp, 13, y + 2, Y);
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
            case 'S', 'T' -> S;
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
