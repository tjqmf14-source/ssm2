package com.ssm.app;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/**
 * Pure 8-bit 2D pixel art sprite sheet for "씀 3.0 — 치즈냥이의 소비 산행":
 * - 24x20 chubby cheese-tabby loaf cat with smooth curved striped tail & 15 poses
 * - Wearable reward/shop dress-up overlays (hats, ribbons, scarves, flower lei, mini packs)
 * - 4 animated little animal friends (bunny, bluebird, squirrel, baby chick)
 * - 4 pixel speech-bubble emotes (heart, music, exclamation, star)
 * - Rich pixel world props (layered pine & leafy trees, bushes, mushrooms, signposts, flowers, clouds)
 */
final class PixelCatSprites {
    static final int WIDTH = 24;
    static final int HEIGHT = 20;
    static final int FOOT_BASELINE_Y = 20;

    // Warm 8-bit indie-game palette
    private static final int K = 0xff2b1d16; // Warm dark espresso 1px outline
    private static final int E = 0xff1e1410; // Crisp dot eyes & :3 mouth
    private static final int O = 0xffe8883a; // Vibrant warm cheese-tangerine fur
    private static final int L = 0xfff8b24c; // Soft honey-gold chest tuft / beak / gold
    private static final int S = 0xffb85d24; // Rich cinnamon-caramel tabby stripes / squirrel
    private static final int D = 0xffd2722d; // Soft lower-belly shading
    private static final int P = 0xfff79ab0; // Soft rosy pink blush / ribbon / sakura
    private static final int G = 0xff467554; // Forest green tree mid / leaf / pack
    private static final int M = 0xff75a167; // Sunlit leaf highlight / moss scarf
    private static final int T = 0xff2a4d38; // Deep pine shadow
    private static final int Y = 0xfff8d55c; // Sunny yellow chick / star / note / flower
    private static final int B = 0xff62b6dc; // Sky bluebird / sky pack / Zzz
    private static final int A = 0xff9bd8f0; // Light sky highlight / sweat drop
    private static final int R = 0xffe85d68; // Berry red heart / mushroom cap / beanie
    private static final int W = 0xfffffdf7; // Warm pixel white (bunny / bubble / spots)
    private static final int C = 0xfff0e6d2; // Soft cream shadow
    private static final int N = 0xff7a5236; // Tree trunk / signpost wood
    private static final int U = 0xffa8774e; // Light wood highlight

    enum Pose {
        IDLE_0, IDLE_1, BLINK,
        WALK_0, WALK_1,
        CLIMB_0, CLIMB_1,
        TIRED_0, TIRED_1,
        HAPPY_0, HAPPY_1,
        SLEEP_0, SLEEP_1,
        PET, CELEBRATE
    }

    enum AnimalKind { BUNNY, BIRD, SQUIRREL, CHICK }

    enum EmoteKind { HEART, MUSIC, EXCL, STAR }

    private static final EnumMap<Pose, String[]> CAT_GRIDS = new EnumMap<>(Pose.class);
    private static final Map<String, Bitmap> CACHE = new HashMap<>();

    static {
        // Facing LEFT by default; flipped horizontally when marching RIGHT in side-scrolling adventure.
        // Smooth, plump S-curved striped tail flowing seamlessly from upper-right rump (zero gaps!).
        CAT_GRIDS.put(Pose.IDLE_0, new String[]{
                "........................",
                "........................",
                "....K......K............",
                "...KOK....KOK...........",
                "...KOSKKKKOSK......KK...",
                "..KOOOSOSOOOSK....KOOK..",
                "..KOOOOOOOOOOK.....KSSK.",
                ".KOOEOOEOOEOOOKKKK.KOOK.",
                ".KOPOOEOEOOPOOSOSOKKSSK.",
                ".KOOOOOOOOOOOOSOSOKKOOK.",
                ".KOOOOLOLOOOOOOOOOOOK...",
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
        CAT_GRIDS.put(Pose.IDLE_1, new String[]{
                "........................",
                "........................",
                "........................",
                "....K......K............",
                "...KOK....KOK.......KK..",
                "...KOSKKKKOSK......KOOK.",
                "..KOOOSOSOOOSK.....KSSK.",
                "..KOOOOOOOOOOK.....KOOK.",
                ".KOOEOOEOOEOOOKKKK.KSSK.",
                ".KOPOOEOEOOPOOSOSOKKOOK.",
                ".KOOOOOOOOOOOOSOSOOOK...",
                ".KOOOOLOLOOOOOOOOOOOK...",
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
                "...KOSKKKKOSK......KK...",
                "..KOOOSOSOOOSK....KOOK..",
                "..KOOOOOOOOOOK.....KSSK.",
                ".KOOSOOEOOSOOOKKKK.KOOK.",
                ".KOPOOEOEOOPOOSOSOKKSSK.",
                ".KOOOOOOOOOOOOSOSOKKOOK.",
                ".KOOOOLOLOOOOOOOOOOOK...",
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
        CAT_GRIDS.put(Pose.WALK_0, new String[]{
                "........................",
                "....K......K............",
                "...KOK....KOK...........",
                "...KOSKKKKOSK......KK...",
                "..KOOOSOSOOOSK....KOOK..",
                "..KOOOOOOOOOOK.....KSSK.",
                ".KOOEOOEOOEOOOKKKK.KOOK.",
                ".KOPOOEOEOOPOOSOSOKKSSK.",
                ".KOOOOOOOOOOOOSOSOKKOOK.",
                ".KOOOOLOLOOOOOOOOOOOK...",
                ".KOOLLLLLOOOOOOOOOOOK...",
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
                "..KOOOOOOOOOOK.....KOOK.",
                ".KOOEOOEOOEOOOKKKK.KSSK.",
                ".KOPOOEOEOOPOOSOSOKKOOK.",
                ".KOOOOOOOOOOOOSOSOOOK...",
                ".KOOOOLOLOOOOOOOOOOOK...",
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
                "..KOSKKKKOSK......KK....",
                ".KOOOSOSOOOSK....KOOK...",
                ".KOOOOOOOOOOK.....KSSK..",
                "KOOEOOEOOEOOOKKKK.KOOK..",
                "KOPOOEOEOOPOOSOSOKKSSK..",
                "KOOOOOOOOOOOOSOSOKKOOK..",
                "KOOOOLOLOOOOOOOOOOOK....",
                "KOOLLLLLOOOOOOOOOOOK....",
                ".KDOOLLLLOOOOOOOOOOK....",
                ".KDOOOLLOOOOOOOOOOOK....",
                ".KDOOOOOOOOOOOOOOOOK....",
                "..KSDDOOOOOOOOOOOOSK....",
                "...KSDDOOOOOOOOOOSK.....",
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
                "KOOEOOEOOEOOOKKKK.KOOK..",
                "KOPOOEOEOOPOOSOSOKKSSK..",
                "KOOOOOOOOOOOOSOSOKKOOK..",
                "KOOOOLOLOOOOOOOOOOOK....",
                "KOOLLLLLOOOOOOOOOOOK....",
                ".KDOOLLLLOOOOOOOOOOK....",
                ".KDOOOLLOOOOOOOOOOOK....",
                "..KSDDOOOOOOOOOOOOSK....",
                "...KSDDOOOOOOOOOOSK.....",
                "....KSDOODDDODDDOSK.....",
                ".....KOKKOKKKKOKKOK.....",
                ".....KK..KK..KK..KK.....",
                "........................",
                "........................"
        });
        CAT_GRIDS.put(Pose.TIRED_0, new String[]{
                ".A......................",
                "AAA.....................",
                "AAA.....................",
                "....K......K............",
                "...KOK....KOK...........",
                "...KOSKKKKOSK...........",
                "..KOOOSOSOOOSK..........",
                "..KOOOOOOOOOOK.....KK...",
                ".KOOSOOEOOSOOOKKKK.KOOK.",
                ".KOPOOEOEOOPOOSOSOKKSSK.",
                ".KOOOOOOOOOOOOSOSOKKOOK.",
                ".KOOOOLOLOOOOOOOOOOOK...",
                ".KOOLLLLLOOOOOOOOOOOK...",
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
                ".A......................",
                "AAA.....................",
                "AAA.....................",
                "....K......K............",
                "...KOK....KOK...........",
                "...KOSKKKKOSK...........",
                "..KOOOSOSOOOSK..........",
                "..KOOOOOOOOOOK......KK..",
                ".KOOSOOEOOSOOOKKKK.KOOK.",
                ".KOPOOEOEOOPOOSOSOKKSSK.",
                ".KOOOOOOOOOOOOSOSOKKOOK.",
                ".KOOOOLOLOOOOOOOOOOOK...",
                ".KOOLLLLLOOOOOOOOOOOK...",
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
                "..KOOOSOSOOOSK.....KSSK.",
                "..KOOOOOOOOOOK.....KOOK.",
                ".KOOEOOEOOEOOOKKKK.KSSK.",
                ".KOPOOEOEOOPOOSOSOKKOOK.",
                ".KOOOOOOOOOOOOSOSOOOK...",
                ".KOOOOLOLOOOOOOOOOOOK...",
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
                ".YYOK....KOK......KK....",
                ".YYKOSKKKKOSK....KOOK...",
                "..KOOOSOSOOOSK.....KSSK.",
                "..KOOOOOOOOOOK.....KOOK.",
                ".KOOEOOEOOEOOOKKKK.KSSK.",
                ".KOPOOEOEOOPOOSOSOKKOOK.",
                ".KOOOOOOOOOOOOSOSOOOK...",
                ".KOOOOLOLOOOOOOOOOOOK...",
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
                ".................AAA....",
                "...................A....",
                "..................A.....",
                ".................AAA....",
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
                ".................AAA....",
                "...................A....",
                "..................A.....",
                ".................AAA....",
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
                "....K..R...K......KK....",
                "...KOK....KOK....KOOK...",
                "...KOSKKKKOSK.....KSSK..",
                "..KOOOSOSOOOSK....KOOK..",
                "..KOOOOOOOOOOK.....KSSK.",
                ".KOOSOOEOOSOOOKKKK.KOOK.",
                ".KOPOOEOEOOPOOSOSOKKSSK.",
                ".KOOOOOOOOOOOOSOSOKKOOK.",
                ".KOOOOLOLOOOOOOOOOOOK...",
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
                ".Y..K......K.Y....KK....",
                "...KOK....KOK....KOOK...",
                "...KOSKKKKOSK.....KSSK..",
                "..KOOOSOSOOOSK....KOOK..",
                "..KOOOOOOOOOOK.....KSSK.",
                ".KOOEOOEOOEOOOKKKK.KOOK.",
                ".KOPOOEOEOOPOOSOSOKKSSK.",
                ".KOOOOOOOOOOOOSOSOKKOOK.",
                ".KOOOOLOLOOOOOOOOOOOK...",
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

    /** 4 adorable 8-bit animal friends encountered during the side-scrolling adventure. */
    static Bitmap animal(AnimalKind kind, int frame) {
        int f = frame % 2;
        return switch (kind) {
            case BUNNY -> f == 0 ? cachedGrid("ani_bunny_0", new String[]{
                    "...KK..KK...",
                    "..KWK..KWK..",
                    "..KPK..KPK..",
                    "..KWKKKKWK..",
                    ".KWWWWWWWWK.",
                    ".KWEWPPWEWK.",
                    ".KWWWWWWWWK.",
                    "KKWWWWWWWWK.",
                    "KWCWWWWWWCK.",
                    ".KKWWCCWWK..",
                    "..KWWKKWWK..",
                    "..KK....KK.."
            }) : cachedGrid("ani_bunny_1", new String[]{
                    "..KK....KK..",
                    ".KWK....KWK.",
                    "..KPK..KPK..",
                    "..KWKKKKWK..",
                    ".KWWWWWWWWK.",
                    ".KWEWPPWEWK.",
                    ".KWWWWWWWWK.",
                    "KKWWWWWWWWK.",
                    "KWCWWWWWWCK.",
                    ".KKWWCCWWK..",
                    ".KWWK..KWWK.",
                    ".KK......KK."
            });
            case BIRD -> f == 0 ? cachedGrid("ani_bird_0", new String[]{
                    "....KKKK....",
                    "...KBBBBK...",
                    "..KBBABBBK..",
                    ".KBEBBBBBBK.",
                    "KLKBBBBBBBK.",
                    ".KKBBWWBBKK.",
                    "..KBBWWBKK..",
                    "...KBBBBK...",
                    "....KLLK....",
                    "...LL..LL..."
            }) : cachedGrid("ani_bird_1", new String[]{
                    "....KKKK....",
                    "...KBBBBK..K",
                    "..KBBABBBKKB",
                    ".KBEBBBBBBBK",
                    "KLKBBBBBBBK.",
                    ".KKBBWWBBKK.",
                    "..KBBWWBKK..",
                    "...KBBBBK...",
                    "....KLLK....",
                    "...LL..LL..."
            });
            case SQUIRREL -> f == 0 ? cachedGrid("ani_sq_0", new String[]{
                    ".......KKKK..",
                    "..KK..KSSSSK.",
                    ".KSK.KSLLSSK.",
                    ".KSSKKSSLLSK.",
                    "KSESSSSSSSK..",
                    "KSPSSSSSSSK..",
                    ".KSOOSSSSSK..",
                    ".KSOOSSSSK...",
                    "..KSSSSSSK...",
                    "..KSSKKSSK...",
                    "..KK....KK...",
                    "............."
            }) : cachedGrid("ani_sq_1", new String[]{
                    "........KKKK.",
                    "..KK...KSSSSK",
                    ".KSK..KSLLSSK",
                    ".KSSKKSSLLSK.",
                    "KSESSSSSSSK..",
                    "KSPSSSSSSSK..",
                    ".KSOOSSSSSK..",
                    ".KSOOSSSSK...",
                    "..KSSSSSSK...",
                    ".KSSK..KSSK..",
                    ".KK......KK..",
                    "............."
            });
            case CHICK -> f == 0 ? cachedGrid("ani_chick_0", new String[]{
                    "....KKK....",
                    "...KYYYK...",
                    "..KYYYYYK..",
                    ".KYEYYYEYK.",
                    ".KYPOLOPYK.",
                    ".KYYYYYYYK.",
                    ".KYYLLLYYK.",
                    "..KYYYYYK..",
                    "...KL.LK...",
                    "..LL...LL.."
            }) : cachedGrid("ani_chick_1", new String[]{
                    "....KKK....",
                    "...KYYYK...",
                    "..KYYYYYK..",
                    ".KYEYYYEYK.",
                    "KKYPOLOPYKK",
                    "KYYYYYYYYYK",
                    ".KYYLLLYYK.",
                    "..KYYYYYK..",
                    "...KL.LK...",
                    "..LL...LL.."
            });
        };
    }

    /** Crisp 8-bit pixel speech-bubble emotes popped when meeting animal friends or petting. */
    static Bitmap emoteBubble(EmoteKind kind) {
        return switch (kind) {
            case HEART -> cachedGrid("emote_heart", new String[]{
                    "..KKKKKKKKK..",
                    ".KWWWWWWWWWK.",
                    "KWWWRRWRRWWWK",
                    "KWWWRRRRRWWWK",
                    "KWWWWRRRWWWWK",
                    "KWWWWWRWWWWWK",
                    ".KWWWWWWWWWK.",
                    "..KKKKWKKKK..",
                    ".....KWK.....",
                    "......K......"
            });
            case MUSIC -> cachedGrid("emote_music", new String[]{
                    "..KKKKKKKKK..",
                    ".KWWWWWWWWWK.",
                    "KWWWWWWLLWWWK",
                    "KWWWWWWLWWWWK",
                    "KWWWWWWLWWWWK",
                    "KWWWWLLLWWWWK",
                    ".KWWWWWWWWWK.",
                    "..KKKKWKKKK..",
                    ".....KWK.....",
                    "......K......"
            });
            case EXCL -> cachedGrid("emote_excl", new String[]{
                    "..KKKKKKKKK..",
                    ".KWWWWWWWWWK.",
                    "KWWWWWRWWWWWK",
                    "KWWWWWRWWWWWK",
                    "KWWWWWRWWWWWK",
                    "KWWWWWWWWWWWK",
                    ".KWWWWRWWWWK.",
                    "..KKKKWKKKK..",
                    ".....KWK.....",
                    "......K......"
            });
            case STAR -> cachedGrid("emote_star", new String[]{
                    "..KKKKKKKKK..",
                    ".KWWWWWWWWWK.",
                    "KWWWWWYWWWWWK",
                    "KWWYYYYYYYWWK",
                    "KWWWWYYYWWWWK",
                    "KWWWYWWWYWWWK",
                    ".KWWWWWWWWWK.",
                    "..KKKKWKKKK..",
                    ".....KWK.....",
                    "......K......"
            });
        };
    }

    /** Layered 8-bit evergreen pine tree (14x18). */
    static Bitmap pineTree(String worldId) {
        String key = "prop_pine_" + safe(worldId);
        Bitmap cached = CACHE.get(key);
        if (cached != null) return cached;
        String[] grid = new String[]{
                "......KK......",
                ".....KMMK.....",
                "....KMMGGK....",
                "...KMMGGTTK...",
                "....KGGGGK....",
                "...KMMGGGGK...",
                "..KMMGGGGTTK..",
                ".KMMGGGGTTTTK.",
                "...KGGGGTTK...",
                "..KMMGGGGTTK..",
                ".KMMGGGGTTTTK.",
                "KMMGGGGTTTTTTK",
                "KKKKKKKKKKKKKK",
                ".....KNNK.....",
                ".....KUNK.....",
                ".....KNNK.....",
                ".....KNNK.....",
                "....KKKKKK...."
        };
        int light = M, mid = G, dark = T;
        if ("sakura_hill".equals(worldId)) {
            light = 0xfffcd6e2; mid = 0xffe89ab3; dark = 0xffbd6b87;
        } else if ("autumn_mountain".equals(worldId)) {
            light = 0xfff5b95b; mid = 0xffd9703c; dark = 0xff9e4425;
        } else if ("snow_peak".equals(worldId) || "aurora_range".equals(worldId)) {
            light = 0xfff5fbff; mid = 0xffbfd6e4; dark = 0xff5a7a8c;
        }
        Bitmap bmp = renderTintedTree(grid, light, mid, dark);
        CACHE.put(key, bmp);
        return bmp;
    }

    /** Cozy round leafy tree (16x18) with biome tinting (oak / sakura / maple / snow). */
    static Bitmap oakTree(String worldId) {
        String key = "prop_oak_" + safe(worldId);
        Bitmap cached = CACHE.get(key);
        if (cached != null) return cached;
        String[] grid = new String[]{
                "....KKKKKKKK....",
                "..KKMMMMMMMMKK..",
                ".KMMMMMMGGGGGGK.",
                "KMMMMGGGGGGGGGGK",
                "KMMMGGGGGGGGGGTK",
                "KMMGGGGGGGGGGTTK",
                "KGGGGGGGGGGGTTTK",
                "KGGGGGGGGGGTTTTK",
                ".KGGGGGGGGTTTTK.",
                "..KKGGGGTTTTKK..",
                "....KKKKKKKK....",
                "......KUNK......",
                "......KNNK......",
                "......KUNK......",
                "......KNNK......",
                ".....KUNNK......",
                ".....KNNNK......",
                "....KKKKKKK....."
        };
        int light = 0xff8bbd73, mid = 0xff548559, dark = 0xff2f573d;
        if ("sakura_hill".equals(worldId)) {
            light = 0xffffe0ea; mid = 0xfff2a2bd; dark = 0xffc76d8d;
        } else if ("autumn_mountain".equals(worldId)) {
            light = 0xfff7c55c; mid = 0xffe07b39; dark = 0xffa64724;
        } else if ("snow_peak".equals(worldId) || "aurora_range".equals(worldId)) {
            light = 0xfff7fcff; mid = 0xffc9dfec; dark = 0xff6e8fa3;
        }
        Bitmap bmp = renderTintedTree(grid, light, mid, dark);
        CACHE.put(key, bmp);
        return bmp;
    }

    private static Bitmap renderTintedTree(String[] grid, int light, int mid, int dark) {
        int h = grid.length;
        int w = grid[0].length();
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        for (int y = 0; y < h; y++) {
            String row = grid[y];
            for (int x = 0; x < w; x++) {
                char ch = row.charAt(x);
                int c = switch (ch) {
                    case 'M' -> light;
                    case 'G' -> mid;
                    case 'T' -> dark;
                    default -> colorFor(ch);
                };
                if (c != 0) bmp.setPixel(x, y, c);
            }
        }
        return bmp;
    }

    /** Fluffy pixel meadow bush (12x7) with optional berry blossoms. */
    static Bitmap bush(boolean berries) {
        return berries ? cachedGrid("prop_bush_berry", new String[]{
                "...KKKKKK...",
                ".KKMMGRMMKK.",
                "KMMMGGGGGGGK",
                "KMGRGGGGGGTK",
                "KGGGGGGGRTTK",
                ".KGGTTTTTTK.",
                "..KKKKKKKK.."
        }) : cachedGrid("prop_bush_plain", new String[]{
                "...KKKKKK...",
                ".KKMMMMMMKK.",
                "KMMMGGGGGGGK",
                "KMMGGGGGGGTK",
                "KGGGGGGGGTTK",
                ".KGGTTTTTTK.",
                "..KKKKKKKK.."
        });
    }

    /** Cute red-spotted pixel mushroom (9x9). */
    static Bitmap mushroom() {
        return cachedGrid("prop_mushroom", new String[]{
                "..KKKKK..",
                ".KRRWRRK.",
                "KRWRRRWRK",
                "KRRRRRRRK",
                "KKKKKKKKK",
                "..KWCCK..",
                "..KWWCK..",
                "..KWCCK..",
                "..KKKKK.."
        });
    }

    /** Wooden hiking trail arrow signpost (11x13). */
    static Bitmap signpost() {
        return cachedGrid("prop_signpost", new String[]{
                "...KK......",
                ".KKKKKKKK..",
                "KUUUUUUUUK.",
                "KUUUUSUUUUK",
                "KUUUUUUUUK.",
                ".KKKKKKKK..",
                "...KUK.....",
                "...KNK.....",
                "...KUK.....",
                "...KNK.....",
                "...KNK.....",
                "..KGNK.....",
                "..KKKK....."
        });
    }

    /** Tiny pixel wildflower cluster (8x6). */
    static Bitmap wildflower(int variant) {
        return variant % 2 == 0 ? cachedGrid("prop_flower_y", new String[]{
                ".Y....W.",
                "YLY..WYW",
                ".Y....W.",
                ".G....G.",
                "MG....GM",
                ".G....G."
        }) : cachedGrid("prop_flower_p", new String[]{
                "..P..Y..",
                ".PWP.YL.",
                "..P..Y..",
                "..G..G..",
                ".MG..GM.",
                "..G..G.."
        });
    }

    /** Multi-tone puffy 8-bit pixel cloud (22x9) tinted dynamically for Dawn/Morning/Day/Evening/Night! */
    static Bitmap cloud(int topColor, int midColor, int shadowColor) {
        String key = "prop_cloud_" + topColor + "_" + midColor + "_" + shadowColor;
        Bitmap cached = CACHE.get(key);
        if (cached != null) return cached;
        String[] grid = new String[]{
                "........WWWWWW........",
                "......WWWWWWWWWW......",
                "....WWWWWWWWWWWWWW....",
                "...WWWWWWWWWWWWWWWW...",
                ".WWWWWWCCCCCCCCWWWWWW.",
                "WWWWCCCCCCCCCCCCCCWWWW",
                "WWCCCCCCCCCCCCCCCCCCWW",
                ".CCCCCCCCCCCCCCCCCCCC.",
                "..SSSSSSSSSSSSSSSSSS.."
        };
        int h = grid.length;
        int w = grid[0].length();
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        for (int y = 0; y < h; y++) {
            String row = grid[y];
            for (int x = 0; x < w; x++) {
                int c = switch (row.charAt(x)) {
                    case 'W' -> topColor;
                    case 'C' -> midColor;
                    case 'S' -> shadowColor;
                    default -> 0;
                };
                if (c != 0) bmp.setPixel(x, y, c);
            }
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
                px(bmp, 7, topY - 1, G); px(bmp, 8, topY - 1, M); px(bmp, 9, topY - 2, M);
                px(bmp, 7, topY, T);
            }
            case "hat_ribbon" -> {
                // Cute rosy pink bow resting on left ear
                px(bmp, 3, topY - 1, P); px(bmp, 4, topY, R); px(bmp, 5, topY - 1, P);
                px(bmp, 3, topY + 1, P); px(bmp, 5, topY + 1, P);
            }
            case "hat_beret" -> {
                fillRect(bmp, 5, topY - 1, 10, topY, N);
                fillRect(bmp, 4, topY, 11, topY, S);
                px(bmp, 7, topY - 2, K);
            }
            case "hat_beanie" -> {
                fillRect(bmp, 5, topY - 1, 10, topY, R);
                fillRect(bmp, 4, topY + 1, 11, topY + 1, K);
                px(bmp, 7, topY - 2, Y); px(bmp, 8, topY - 2, Y);
            }
            case "hat_explorer" -> {
                fillRect(bmp, 5, topY - 1, 10, topY, G);
                fillRect(bmp, 3, topY + 1, 12, topY + 1, T);
                fillRect(bmp, 5, topY, 10, topY, Y);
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
        if ("scarf_flower".equals(scarfId)) {
            // Daisy flower lei across chest
            fillRect(bmp, 3, y, 11, y, G);
            px(bmp, 4, y, Y); px(bmp, 7, y + 1, W); px(bmp, 7, y, Y); px(bmp, 10, y, P);
            return;
        }
        int c = "scarf_crimson".equals(scarfId) ? R : M;
        fillRect(bmp, 3, y, 11, y + 1, c);
        px(bmp, 10, y + 2, c);
        px(bmp, 9, y + 2, Y);
    }

    /** Cute mini hiker satchel resting cleanly on top of the round back ONLY when explicitly equipped. */
    private static void applyPack(Bitmap bmp, String packId, int y) {
        if (packId.isEmpty() || "pack_forest".equals(packId)) return;
        int c = "pack_berry".equals(packId) ? R : ("pack_sky".equals(packId) ? B : G);
        fillRect(bmp, 13, y - 1, 17, y + 2, K);
        fillRect(bmp, 14, y, 16, y + 1, c);
        px(bmp, 15, y, Y);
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
            case 'M' -> M;
            case 'T' -> T;
            case 'Y' -> Y;
            case 'B' -> B;
            case 'A' -> A;
            case 'R' -> R;
            case 'W' -> W;
            case 'C' -> C;
            case 'N' -> N;
            case 'U' -> U;
            default -> 0;
        };
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }
}
