package com.ssm.app;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.util.LruCache;

import java.util.EnumMap;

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
        DESCEND_0, DESCEND_1,
        JUMP_UP, JUMP_DOWN,
        TIRED_0, TIRED_1,
        HAPPY_0, HAPPY_1,
        SLEEP_0, SLEEP_1,
        PET, CELEBRATE
    }

    enum AnimalKind { BUNNY, BIRD, SQUIRREL, CHICK, FOX, HEDGEHOG, FROG, DUCK }

    enum EmoteKind { HEART, MUSIC, EXCL, STAR, BARK, ZZZ }

    private static final EnumMap<Pose, String[]> CAT_GRIDS = new EnumMap<>(Pose.class);
    private static final LruCache<String, Bitmap> CACHE = new LruCache<>(200);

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
                "........................",
                "...K......K.............",
                "..KOK....KOK............",
                "..KOSKKKKOSK............",
                ".KOOOSOSOOOSK...........",
                ".KOOOOOOOOOOK...........",
                "KOOEOOEOOEOOOKKKK.......",
                "KOPOOEOEOOPOOSOSOKK.....",
                "KOOOOOOOOOOOOSOSOOOK....",
                "KOOOOLOLOOOOOOOOOOOKKK..",
                "KOOLLLLLOOOOOOOOOOOOKOK.",
                ".KDOOLLLLOOOOOOOOOOOKSSK",
                ".KDOOOLLOOOOOOOOOOOOKOK.",
                "..KDOOOOOOOOOOOOOOOOKSK.",
                ".KKSDOOOOOOOOOOOOOOSKK..",
                "KOK.KSDDOOOOOOOOOOOSK...",
                "KK...KSDOODDDODDDODSK...",
                ".....KOK..KKKKKKOKKOK...",
                ".....KK.......KOK..KOK..",
                "..............KK....KK.."
        });
        CAT_GRIDS.put(Pose.CLIMB_1, new String[]{
                "........................",
                "........................",
                "...K......K.............",
                "..KOK....KOK............",
                "..KOSKKKKOSK............",
                ".KOOOSOSOOOSK......KK...",
                ".KOOOOOOOOOOK.....KOOK..",
                "KOOEOOEOOEOOOKKKK..KSSK.",
                "KOPOOEOEOOPOOSOSOK.KOOK.",
                "KOOOOOOOOOOOOSOSOKKKSSK.",
                "KOOOOLOLOOOOOOOOOOOKOK..",
                "KOOLLLLLOOOOOOOOOOOOK...",
                ".KDOOLLLLOOOOOOOOOOOK...",
                ".KDOOOLLOOOOOOOOOOOOK...",
                ".KDOOOOOOOOOOOOOOOOOK...",
                "..KSDDOOOOOOOOOOOOOSK...",
                "...KSDDOOOOOOOOOOOSK....",
                "...KSDOODDDODDDODSK.....",
                "...KOK..KOK..KOK.KOK....",
                "...KK....KK..KK...KK...."
        });
        CAT_GRIDS.put(Pose.DESCEND_0, new String[]{
                "...................KK...",
                "..................KOOK..",
                "..................KSSK..",
                "...K......K.......KOOK..",
                "..KOK....KOK......KSSK..",
                "..KOSKKKKOSK......KOOK..",
                ".KOOOSOSOOOSK.....KSSK..",
                ".KOOOOOOOOOOK....KOOK...",
                "KOOEOOEOOEOOOKKKKKSK....",
                "KOPOOEOEOOPOOSOSOKOK....",
                "KOOOOOOOOOOOOSOSOOOK....",
                "KOOOOLOLOOOOOOOOOOOK....",
                "KOOLLLLLOOOOOOOOOOOK....",
                ".KDOOLLLLOOOOOOOOOOK....",
                ".KDOOOLLOOOOOOOOOOOK....",
                "..KDOOOOOOOOOOOOOOSK....",
                "..KSDDOOOOOOOOOOOSK.....",
                "..KSDOODDDODDDODSK.KOK..",
                ".KOK..KOKKKKKKKKK...KK..",
                ".KK....KK..............."
        });
        CAT_GRIDS.put(Pose.DESCEND_1, new String[]{
                "..................KK....",
                ".................KOOK...",
                "..................KSSK..",
                "....K......K......KOOK..",
                "...KOK....KOK.....KSSK..",
                "...KOSKKKKOSK.....KOOK..",
                "..KOOOSOSOOOSK....KSSK..",
                "..KOOOOOOOOOOK...KOOK...",
                ".KOOEOOEOOEOOOKKKKSK....",
                ".KOPOOEOEOOPOOSOSOKOK...",
                ".KOOOOOOOOOOOOSOSOOOK...",
                ".KOOOOLOLOOOOOOOOOOOK...",
                ".KOOLLLLLOOOOOOOOOOOK...",
                "..KDOOLLLLOOOOOOOOOOK...",
                "..KDOOOLLOOOOOOOOOOOK...",
                "..KDOOOOOOOOOOOOOOOSK...",
                "...KSDDOOOOOOOOOOOSK....",
                "...KSDOODDDODDDODSK.....",
                "....KOK.KOK..KOK.KOK....",
                "....KK...KK..KK...KK...."
        });
        CAT_GRIDS.put(Pose.JUMP_UP, new String[]{
                "...K......K.............",
                "..KOK....KOK............",
                "..KOSKKKKOSK............",
                ".KOOOSOSOOOSK...........",
                ".KOOOOOOOOOOK...........",
                "KOOEOOEOOEOOOKKK........",
                "KOPOOEOEOOPOOSOSKK......",
                "KOOOOOOOOOOOOSOSOKKK....",
                "KOOOOLOLOOOOOOOOOOOKK...",
                "KOOLLLLLOOOOOOOOOOOOKK..",
                ".KDOOLLLLOOOOOOOOOOOKOK.",
                "KKKDOOOLLOOOOOOOOOOOKSSK",
                "KOK.KDOOOOOOOOOOOOOOKOK.",
                ".KK.KSDDOOOOOOOOOOOOKSK.",
                "....KKSDDOOOOOOOOOOSKK..",
                ".....KOKSDOODDDODDDOSK..",
                ".....KK..KKKKKKKKK.KOK..",
                "..................KOKKK.",
                "..................KK....",
                "........................"
        });
        CAT_GRIDS.put(Pose.JUMP_DOWN, new String[]{
                "..................KK....",
                ".................KOOK...",
                "..................KSSK..",
                "....K......K......KOOK..",
                "...KOK....KOK.....KSSK..",
                "...KOSKKKKOSK.....KOOK..",
                "..KOOOSOSOOOSK....KSSK..",
                "..KOOOOOOOOOOK...KOOK...",
                ".KOOEOOEOOEOOOKKKKSK....",
                ".KOPOOEOEOOPOOSOSOKOK...",
                ".KOOOOOOOOOOOOSOSOOOK...",
                ".KOOOOLOLOOOOOOOOOOOK...",
                ".KOOLLLLLOOOOOOOOOOOK...",
                ".KDOOLLLLOOOOOOOOOOOK...",
                "..KDOOOLLOOOOOOOOOOSK...",
                "..KSDDOOOOOOOOOOOOSK....",
                "..KSDOODDDODDDODSK......",
                ".KOK..KOKKKKKKKKOK......",
                ".KK....KK.......KK......",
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

    private static volatile String activeSkinId = "cheese";

    static void setActiveSkin(String skinId) {
        activeSkinId = (skinId == null || skinId.isEmpty()) ? "cheese" : skinId;
    }

    static Bitmap cat(Pose pose, String hatId, String scarfId, String packId) {
        return cat(pose, hatId, scarfId, packId, activeSkinId);
    }

    static Bitmap cat(Pose pose, String hatId, String scarfId, String packId, String skinId) {
        String skin = (skinId == null || skinId.isEmpty()) ? "cheese" : skinId;
        String key = pose.name() + "|" + safe(hatId) + "|" + safe(scarfId) + "|" + safe(packId) + "|" + skin;
        Bitmap cached = CACHE.get(key);
        if (cached != null) return cached;

        Bitmap bmp = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888);
        String[] grid = CAT_GRIDS.get(pose);
        if (grid == null) grid = CAT_GRIDS.get(Pose.IDLE_0);

        for (int y = 0; y < HEIGHT; y++) {
            String row = grid[y];
            for (int x = 0; x < WIDTH; x++) {
                int color = catSkinColor(row.charAt(x), skin);
                if (color != 0) bmp.setPixel(x, y, color);
            }
        }

        if (pose != Pose.SLEEP_0 && pose != Pose.SLEEP_1) {
            int headY = switch (pose) {
                case WALK_0, CLIMB_0, JUMP_UP -> 2;
                case CLIMB_1, JUMP_DOWN -> 3;
                case DESCEND_0, DESCEND_1, TIRED_0, TIRED_1 -> 4;
                default -> 3;
            };
            applyHat(bmp, safe(hatId), headY);
            applyScarf(bmp, safe(scarfId), headY + 7);
            applyPack(bmp, safe(packId), headY + 4);
        }

        CACHE.put(key, bmp);
        return bmp;
    }

    /** ⑧ 6종 전설 털색·진화 스킨 팔레트 매핑 (모든 포즈 자동 적용). */
    private static int catSkinColor(char ch, String skin) {
        if ("cheese".equals(skin)) return colorFor(ch);
        return switch (skin) {
            case "tuxedo" -> switch (ch) {
                case 'O' -> 0xff343a46; // 턱시도 다크 네이비/블랙
                case 'S' -> 0xff22262e;
                case 'D' -> 0xff1b1e26;
                case 'L' -> 0xfffffdf7; // 하얀 셔츠 가슴털
                default -> colorFor(ch);
            };
            case "calico" -> switch (ch) {
                case 'O' -> 0xfffff8eb; // 삼색냥 크림 흰털
                case 'S' -> 0xffe8853a; // 주황 점박이
                case 'D' -> 0xff4a382c; // 흑갈색 포인트
                case 'L' -> 0xfffffdf7;
                default -> colorFor(ch);
            };
            case "russian_blue" -> switch (ch) {
                case 'O' -> 0xff7b8fa6; // 은빛 청회색
                case 'S' -> 0xff5a6d82;
                case 'D' -> 0xff465669;
                case 'L' -> 0xffc6d6e6;
                default -> colorFor(ch);
            };
            case "white_tiger" -> switch (ch) {
                case 'O' -> 0xfff2f7fa; // 순백 백호 털
                case 'S' -> 0xff3d4754; // 선명한 흑은 줄무늬
                case 'D' -> 0xffcad6e0;
                case 'L' -> 0xffffffff;
                default -> colorFor(ch);
            };
            case "golden_king" -> switch (ch) {
                case 'O' -> 0xfff8d55c; // 전설 황금 털
                case 'S' -> 0xffe09e24;
                case 'D' -> 0xffb87616;
                case 'L' -> 0xfffffae0;
                default -> colorFor(ch);
            };
            default -> colorFor(ch);
        };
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
            case FOX -> f == 0 ? cachedGrid("ani_fox_0", new String[]{
                    ".KK....KK.....",
                    ".KSK..KSK...WW",
                    ".KOKKKKOK..KWW",
                    "KOOOOOOOOKKWOK",
                    "KOEOOEOOOKKOOK",
                    "KOPOOKOPOOKSSK",
                    ".KOOOWWOOOKOK.",
                    "..KOWWWOOOOK..",
                    "..KOOOOOOOOK..",
                    "..KSOOKKKOSK..",
                    ".KSK..KK..KSK.",
                    ".KK........KK."
            }) : cachedGrid("ani_fox_1", new String[]{
                    "............WW",
                    ".KK....KK..KWW",
                    ".KSK..KSK.KWOK",
                    ".KOKKKKOK.KOOK",
                    "KOOOOOOOOKKSSK",
                    "KOEOOEOOOKKOK.",
                    "KOPOOKOPOOOK..",
                    ".KOOOWWOOOOK..",
                    "..KOWWWOOOOK..",
                    "..KOOOOOOOOK..",
                    "...KSKK..KSK..",
                    "...KK.....KK.."
            });
            case HEDGEHOG -> f == 0 ? cachedGrid("ani_hedge_0", new String[]{
                    "....K.K.K...",
                    "...KNKNNNK..",
                    "..KNNNNNNNK.",
                    ".KCCNNNSNNNK",
                    "KECCNNNNNNNK",
                    "KCPCNNSNNNNK",
                    ".KCCNNNNNNK.",
                    "..KKNKKNKK..",
                    "..KK....KK.."
            }) : cachedGrid("ani_hedge_1", new String[]{
                    "...K.K.K....",
                    "..KNKNNNK...",
                    "..KNNNNNNNK.",
                    ".KCCNNNSNNNK",
                    "KECCNNNNNNNK",
                    "KCPCNNSNNNNK",
                    ".KCCNNNNNNK.",
                    "...KKNKKNK..",
                    "...KK...KK.."
            });
            case FROG -> f == 0 ? cachedGrid("ani_frog_0", new String[]{
                    "............",
                    "..KK....KK..",
                    ".KWEK..KWEK.",
                    ".KMMKKKKMMK.",
                    "KMMMMMMMMMMK",
                    "KMPMMMMMMPMK",
                    "KMMWWWWWWMMK",
                    ".KGWWWWWWGK.",
                    "KGGKGGGGKGGK",
                    "KK..KKKK..KK"
            }) : cachedGrid("ani_frog_1", new String[]{
                    "..KK....KK..",
                    ".KWEK..KWEK.",
                    ".KMMKKKKMMK.",
                    "KMMMMMMMMMMK",
                    "KMPMMMMMMPMK",
                    ".KMWWWWWWMK.",
                    "..KGGGGGGK..",
                    ".KGGK..KGGK.",
                    "KGGK....KGGK",
                    "KK........KK"
            });
            case DUCK -> f == 0 ? cachedGrid("ani_duck_0", new String[]{
                    "...KKKK.....",
                    "..KWWWWK....",
                    ".KWEWWWWK...",
                    "KLKWWWWWK...",
                    "KLLWWWWWK..K",
                    ".KKWWWWWWKKW",
                    "..KWWCCWWWWK",
                    "..KWWCCCWWK.",
                    "...KWWWWWK..",
                    "...KLKKLK...",
                    "..LL....LL.."
            }) : cachedGrid("ani_duck_1", new String[]{
                    "............",
                    "...KKKK.....",
                    "..KWWWWK....",
                    ".KWEWWWWK..K",
                    "KLKWWWWWWKKW",
                    "KLLWWWWWWWWK",
                    ".KKWWCCWWWWK",
                    "..KWWCCCWWK.",
                    "...KWWWWWK..",
                    "....KLKLK...",
                    "....LL.LL..."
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
            case BARK -> cachedGrid("emote_bark", new String[]{
                    "..KKKKKKKKK..",
                    ".KWWWWWWWWWK.",
                    "KWWOOOWRWWWWK",
                    "KWOWWWOWRWWWK",
                    "KWWOOOWRWWWWK",
                    "KWWWWWWWRWWWK",
                    ".KWWWWWWWWWK.",
                    "..KKKKWKKKK..",
                    ".....KWK.....",
                    "......K......"
            });
            case ZZZ -> cachedGrid("emote_zzz", new String[]{
                    "..KKKKKKKKK..",
                    ".KWWWWWWWWWK.",
                    "KWWBBBWBBWWWK",
                    "KWWWWBWWBWWWK",
                    "KWWWBWWBWWWWK",
                    "KWWBBBWWBBWWK",
                    ".KWWWWWWWWWK.",
                    "..KKKKWKKKK..",
                    ".....KWK.....",
                    "......K......"
            });
        };
    }

    /** 고해상도 4단 전나무 픽셀아트 (30x40, 1px 균일 외곽선). */
    static Bitmap pineTree(String worldId) {
        String key = "prop_pine_" + safe(worldId);
        Bitmap cached = CACHE.get(key);
        if (cached != null) return cached;
        String[] grid = new String[]{
                "..............................",
                "..............KK..............",
                ".............KMTK.............",
                ".............KMTK.............",
                "............KMMGTK............",
                "...........KMMGGTTK...........",
                "..........KMMMGGTTTK..........",
                "..........KMMMGGTTTK..........",
                ".........KGGGGGGGTTTK.........",
                "........KTTTTMMGTTTTTK........",
                "........KTTTMMGGTTTTTK........",
                ".........KKMMMGGTTTKK.........",
                ".........KMMMMGGGTTTK.........",
                "........KMMMMMGGGTTTTK........",
                "........KMMMMMGGGTTTTK........",
                ".......KMMMMMGGGGTTTTTK.......",
                "......KGGGGMMMGGTTTTTTTK......",
                "......KTTTMMMMGGGTTTTTTK......",
                ".....KTTTMMMMMGGGTTTTTTTK.....",
                "......KKKMMMMMGGGTTTTKKK......",
                ".......KMMMMMGGGGGTTTTK.......",
                "......KMMMMMMGGGGGTTTTTK......",
                ".....KMMMMMMMGGGGGTTTTTTK.....",
                "....KMMMMMMMMMGGGTTTTTTTTK....",
                "....KGGGGMMMMMGGGTTTTTTTTK....",
                "...KTTTTMMMMMGGGGGTTTTTTTTK...",
                "..KTTTTMMMMMMGGGGGTTTTTTTTTK..",
                "...KKKMMMMMMMGGGGGTTTTTTKKK...",
                "....KMMMMMMMMGGGGGTTTTTTTK....",
                "...KMMMMMMMMMGGGGGGTTTTTTTK...",
                "..KGGGGGGGGGGGGGGGGTTTTTTTTK..",
                ".KTTTTTTTTTTTTTTTTTTTTTTTTTTK.",
                ".KTTTTTTTTTTTUNNNTTTTTTTTTTTK.",
                "..KKKKKKKKKKKUNNNKKKKKKKKKKK..",
                "............KUNNNK............",
                "............KUNNNK............",
                "............KUNNNK............",
                "...........KUUNNNNK...........",
                "...........KUUNNNNK...........",
                "............KKKKKK............"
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

    /** 고해상도 둥근 활엽수/벚나무/단풍나무 픽셀아트 (34x38, 1px 균일 외곽선). */
    static Bitmap oakTree(String worldId) {
        String key = "prop_oak_" + safe(worldId);
        Bitmap cached = CACHE.get(key);
        if (cached != null) return cached;
        String[] grid = new String[]{
                "..................................",
                "..................................",
                "............KKKKKKKKKK............",
                "..........KKMMMMMMMMMMKK..........",
                "........KKMMMMMMMMMMMMMMKK........",
                ".......KMMMMMMMMMMMMMMMGGMK.......",
                "......KMMMMMMMMMMMMMMMGGMGGK......",
                "......KMMMMMMMMMMMMGMGGMGGGK......",
                ".....KMMMMMMMMMMMMGMGGMGGGGGK.....",
                "....KMMMMMMMMMMMGGMGGMGGGGGGGK....",
                "...KMMMMMMMMMMMGGMGGMGGGGGGTGTK...",
                "..KMMMMMMMMMMMGGMGGGGGGGGGGGGTTK..",
                "..KMMMMMMMMMMGGMGGGGGGGGTGTGTTTK..",
                ".KMMMMMMMMGMGGMGGGGGGGGGGGTTTTTTK.",
                ".KMMMMMMMGMGGMGGGGGGGTGTGTTTTTTTK.",
                ".KMMMMMGGMGGMGGGGGGGGGGTTTTTTTTTK.",
                ".KMMMMGGMGGGGGGGGGTGTGTTTTTTTTTTK.",
                "..KMMGGMGGGGGGGGGGGGTTTTTTTTTTTK..",
                "..KMGGMGGGGGGGGTGTTTTTTTTTTTTTTK..",
                "...KGMGGGGGGGGGGGTTTTTTTTTTTTTK...",
                "....KGGGGGGGTGTTTTTTTTTTTTTTTK....",
                "....KGGGGGGGGGTTTTTTTTTTTTTTTK....",
                ".....KGGGTGTTTTTTTTTTTTTTTTTK.....",
                "......KGGGGTTTTTTTTTTTTTTTTK......",
                ".......KKTTTTTUUNNNNTTTTTKK.......",
                ".........KKKKKUUNNNNKKKKK.........",
                ".............KUUNNNNK.............",
                "..............KUNNNK..............",
                "..............KUNNNK..............",
                "..............KUNNNK..............",
                "..............KUNNNK..............",
                "..............KUNNNK..............",
                "..............KUNNNK..............",
                "..............KUNNNK..............",
                ".............KUUNNNNK.............",
                "............KUUUNNNNNK............",
                "...........KUUUUNNNNNNK...........",
                "............KKKKKKKKKK............"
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

    /** 높은 바위 장애물 (14x16) - 월드 테마에 맞춰 이끼/눈/단풍 색상 반영. */
    static Bitmap tallBoulder(String worldId) {
        String key = "prop_boulder_" + safe(worldId);
        Bitmap cached = CACHE.get(key);
        if (cached != null) return cached;
        String[] grid = new String[]{
                "....KKKKKK....",
                "...KMMMMMMK...",
                "..KMLLLLLGGK..",
                ".KMLHLLLLLGGK.",
                ".KLLLLLLLLDDK.",
                "KLLHLLLLLLDDDK",
                "KLLLLKLLLLDDDK",
                "KLLLLLKLLLDDDK",
                "KLLLLLLLLDDDDK",
                "KLLKLLLLLDDDDK",
                "KLLLKLLLLDDDDK",
                "KLLLLLLLDDDDDK",
                "KLLLLLLDDDDDDK",
                "KLLLLLDDDDDDDK",
                "KDDDDDDDDDDDDK",
                "KKKKKKKKKKKKKK"
        };
        int moss = M;
        int mossDark = G;
        int rockLight = 0xff9aa4a8;
        int rockMid = 0xff758086;
        int rockDark = 0xff4e5960;
        if ("snow_peak".equals(worldId) || "aurora_range".equals(worldId)) {
            moss = 0xfff7fcff; mossDark = 0xffcde0ec;
            rockLight = 0xffa7b8c4; rockMid = 0xff7c8f9e; rockDark = 0xff4f6170;
        } else if ("autumn_mountain".equals(worldId)) {
            moss = 0xffe08b43; mossDark = 0xffb3552e;
            rockLight = 0xffa69688; rockMid = 0xff827164; rockDark = 0xff594b42;
        } else if ("sakura_hill".equals(worldId)) {
            moss = 0xfff5c0d1; mossDark = 0xff8bbd73;
        }
        int h = grid.length;
        int w = grid[0].length();
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        for (int y = 0; y < h; y++) {
            String row = grid[y];
            for (int x = 0; x < w; x++) {
                int c = switch (row.charAt(x)) {
                    case 'K' -> K;
                    case 'M' -> moss;
                    case 'G' -> mossDark;
                    case 'H' -> rockLight;
                    case 'L' -> rockMid;
                    case 'D' -> rockDark;
                    default -> 0;
                };
                if (c != 0) bmp.setPixel(x, y, c);
            }
        }
        CACHE.put(key, bmp);
        return bmp;
    }

    /** 폴짝 뛰어넘는 8비트 나무상자 장애물 (14x14). */
    static Bitmap woodCrate() {
        return cachedGrid("prop_crate", new String[]{
                "KKKKKKKKKKKKKK",
                "KUUUUUUUUUUUUK",
                "KUKNNNNNNNNKUK",
                "KUNKKKKKKKKNUK",
                "KUNKUUNNNUNNUK",
                "KUNKNUUNNUNNUK",
                "KUNKNNUUNNNNUK",
                "KUNKNNNUUNNNUK",
                "KUNKNNNNUUNNUK",
                "KUNKNNNNNUUNUK",
                "KUNKKKKKKKKNUK",
                "KUKNNNNNNNNKUK",
                "KNNNNNNNNNNNNK",
                "KKKKKKKKKKKKKK"
        });
    }

    /** 디테일한 8비트 해 오브젝트 (18x18, 2프레임 미세 빛살 반짝임). */
    static Bitmap sun(boolean warmEvening, int frame) {
        int f = frame & 1;
        String key = "prop_sun_" + (warmEvening ? "eve_" : "day_") + f;
        Bitmap cached = CACHE.get(key);
        if (cached != null) return cached;
        String[] grid = f == 0 ? new String[]{
                "........RR........",
                "........RR........",
                "..R.....LL.....R..",
                "...R..LLLLLL..R...",
                ".....LLYYYYLL.....",
                "....LYYWWWWYYL....",
                "...LYYWWWWWWYYL...",
                "...LYWWWWWWWWYL...",
                "RR.LYYWWWWWWYYL.RR",
                "RR.LYYYWWWWYYYL.RR",
                "...LYYYYYYYYYYL...",
                "...LYYYYYYYYYYL...",
                "....LYYYYYYYYL....",
                ".....LLYYYYLL.....",
                "...R..LLLLLL..R...",
                "..R.....LL.....R..",
                "........RR........",
                "........RR........"
        } : new String[]{
                ".........R........",
                "..R.....RR.....R..",
                "...R....LL....R...",
                "....R.LLLLLL.R....",
                ".....LLYYYYLL.....",
                "....LYYWWWWYYL....",
                "...LYYWWWWWWYYL...",
                "...LYWWWWWWWWYL...",
                ".R.LYYWWWWWWYYL.R.",
                ".R.LYYYWWWWYYYL.R.",
                "...LYYYYYYYYYYL...",
                "...LYYYYYYYYYYL...",
                "....LYYYYYYYYL....",
                ".....LLYYYYLL.....",
                "....R.LLLLLL.R....",
                "...R....LL....R...",
                "..R.....RR.....R..",
                "........R........."
        };
        int core = warmEvening ? 0xfffff1d6 : 0xfffffde8;
        int mid = warmEvening ? 0xfffbb362 : 0xfffde178;
        int rim = warmEvening ? 0xffe86e42 : 0xfff2b144;
        int ray = warmEvening ? 0xccf48c55 : 0xdcfbe38d;
        int h = grid.length;
        int w = grid[0].length();
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        for (int y = 0; y < h; y++) {
            String row = grid[y];
            for (int x = 0; x < w; x++) {
                int c = switch (row.charAt(x)) {
                    case 'W' -> core;
                    case 'Y' -> mid;
                    case 'L' -> rim;
                    case 'R' -> ray;
                    default -> 0;
                };
                if (c != 0) bmp.setPixel(x, y, c);
            }
        }
        CACHE.put(key, bmp);
        return bmp;
    }

    /** 디테일한 8비트 초승달 오브젝트 (18x18, 분화구 음영 + 옆 반짝별 2프레임). */
    static Bitmap moon(int frame) {
        int f = frame & 1;
        String key = "prop_moon_" + f;
        Bitmap cached = CACHE.get(key);
        if (cached != null) return cached;
        String[] grid = f == 0 ? new String[]{
                "..................",
                "......WWWWWW......",
                "....WWYYYYYYCC....",
                "...WYYYYYCC.......",
                "..WYYYCCYY........",
                "..WYYCCYY....S....",
                ".WYYYYYY....SSS...",
                ".WYYYYY......S....",
                ".WYYYYC...........",
                ".WYYYYY...........",
                ".WYYCYYY..........",
                ".WYYYYYY..........",
                "..WYYYYYY.........",
                "..WYYYYYYCC...S...",
                "...WYYYYYYYYC.....",
                "....WWYYYYYYCC....",
                "......CCCCCC......",
                ".................."
        } : new String[]{
                "..................",
                "......WWWWWW......",
                "....WWYYYYYYCC....",
                "...WYYYYYCC.......",
                "..WYYYCCYY........",
                "..WYYCCYY.........",
                ".WYYYYYY.....S....",
                ".WYYYYY...........",
                ".WYYYYC...........",
                ".WYYYYY...........",
                ".WYYCYYY..........",
                ".WYYYYYY..........",
                "..WYYYYYY....S....",
                "..WYYYYYYCC.SSS...",
                "...WYYYYYYYYCS....",
                "....WWYYYYYYCC....",
                "......CCCCCC......",
                ".................."
        };
        int hi = 0xfffffae5;
        int body = 0xfff5dc8c;
        int crater = 0xffcfb163;
        int star = 0xfffff6cc;
        int h = grid.length;
        int w = 18;
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        for (int y = 0; y < h; y++) {
            String row = grid[y];
            for (int x = 0; x < w; x++) {
                int c = switch (row.charAt(x)) {
                    case 'W' -> hi;
                    case 'Y' -> body;
                    case 'C' -> crater;
                    case 'S' -> star;
                    default -> 0;
                };
                if (c != 0) bmp.setPixel(x, y, c);
            }
        }
        CACHE.put(key, bmp);
        return bmp;
    }

    static Bitmap butterfly(int frame) {
        return butterfly(0, frame);
    }

    /** 낮에 날아다니는 다채로운 8비트 나비 (노랑·분홍·하늘색 3종, 9x6). */
    static Bitmap butterfly(int variant, int frame) {
        int v = Math.abs(variant) % 3;
        int f = frame & 1;
        String key = "prop_bf_" + v + "_" + f;
        Bitmap cached = CACHE.get(key);
        if (cached != null) return cached;
        String[] grid = f == 0 ? new String[]{
                ".WW...WW.",
                "WLLW.WLLW",
                "WLLWKWLLW",
                ".WWKKKWW.",
                "..WWKWW..",
                "...W.W..."
        } : new String[]{
                "..W...W..",
                "..WW.WW..",
                ".WLLKLLW.",
                "..WWKWW..",
                "...WKWW..",
                "........."
        };
        int wingOuter = v == 0 ? Y : (v == 1 ? P : B);
        int wingInner = v == 0 ? L : (v == 1 ? R : A);
        int h = grid.length;
        int w = grid[0].length();
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        for (int y = 0; y < h; y++) {
            String row = grid[y];
            for (int x = 0; x < w; x++) {
                int c = switch (row.charAt(x)) {
                    case 'W' -> wingOuter;
                    case 'L' -> wingInner;
                    case 'K' -> K;
                    default -> 0;
                };
                if (c != 0) bmp.setPixel(x, y, c);
            }
        }
        CACHE.put(key, bmp);
        return bmp;
    }

    /** 밤에 반딧불이와 함께 날아다니는 작은 달빛 나방·밤곤충 (8x6). */
    static Bitmap nightMoth(int frame) {
        return (frame & 1) == 0 ? cachedGrid("prop_moth_0", new String[]{
                ".CC..CC.",
                "CWWCCWWC",
                "CWCKKCWC",
                ".CCKKCC.",
                "..CKKC..",
                "........"
        }) : cachedGrid("prop_moth_1", new String[]{
                "..C..C..",
                ".CWC.CWC",
                ".CCKKCC.",
                "..CKKC..",
                "........",
                "........"
        });
    }

    /** 아늑한 시골 오두막 (20x16) - 밤에는 창문에 따뜻한 불빛 점등. */
    static Bitmap cottage(boolean nightLit) {
        String key = "prop_cottage_" + (nightLit ? "night" : "day");
        Bitmap cached = CACHE.get(key);
        if (cached != null) return cached;
        String[] grid = new String[]{
                "............KK......",
                ".........KKKKNK.....",
                ".......KKRRRRNK.....",
                ".....KKRRRRRRRK.....",
                "...KKRRRRRRRRRRKK...",
                "..KRRRRRRRRRRRRRRK..",
                ".KRRRRRRRRRRRRRRRRK.",
                "KKKKKKKKKKKKKKKKKKKK",
                "..KWWWWWWWWWWWWWWK..",
                "..KWKKKKWWKKWWKKWK..",
                "..KWKYYKWWKNKKYYWK..",
                "..KWKYYKWWKNNKYYWK..",
                "..KWKKKKWWKNNKKKWK..",
                "..KWWWWWWWKNNKWWWK..",
                "..KCCCCCCCKNNKCCCK..",
                "..KKKKKKKKKKKKKKKK.."
        };
        int win = nightLit ? 0xffffe27a : 0xff7fb6d9;
        int h = grid.length;
        int w = grid[0].length();
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        for (int y = 0; y < h; y++) {
            String row = grid[y];
            for (int x = 0; x < w; x++) {
                char ch = row.charAt(x);
                int c = (ch == 'Y') ? win : colorFor(ch);
                if (c != 0) bmp.setPixel(x, y, c);
            }
        }
        CACHE.put(key, bmp);
        return bmp;
    }

    /** 이끼 낀 고대 돌 아치 유적 (18x16). */
    static Bitmap stoneArch(String worldId) {
        String key = "prop_arch_" + safe(worldId);
        Bitmap cached = CACHE.get(key);
        if (cached != null) return cached;
        String[] grid = new String[]{
                "...KKKKKKKKKKKK...",
                "..KMMLLLLLLLLGGK..",
                ".KMLHLLLLLLLLDDGK.",
                ".KLLLLLLLLLLDDDDK.",
                "KLLLLKKKKKKKKDDDDK",
                "KLLLK........KDDDK",
                "KLLK..........KDDK",
                "KLLK..........KDDK",
                "KLLK..........KDDK",
                "KLLK..........KDDK",
                "KMLK..........KGDK",
                "KLLK..........KDDK",
                "KLLK..........KDDK",
                "KDDK..........KDDK",
                "KDDK..........KDDK",
                "KKKK..........KKKK"
        };
        int moss = "snow_peak".equals(worldId) || "aurora_range".equals(worldId) ? 0xfff4fbff : M;
        int mossDark = "snow_peak".equals(worldId) || "aurora_range".equals(worldId) ? 0xffc6dce8 : G;
        int h = grid.length;
        int w = grid[0].length();
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        for (int y = 0; y < h; y++) {
            String row = grid[y];
            for (int x = 0; x < w; x++) {
                int c = switch (row.charAt(x)) {
                    case 'K' -> K;
                    case 'M' -> moss;
                    case 'G' -> mossDark;
                    case 'H' -> 0xffbcc6ca;
                    case 'L' -> 0xff8d999e;
                    case 'D' -> 0xff5f6b72;
                    default -> 0;
                };
                if (c != 0) bmp.setPixel(x, y, c);
            }
        }
        CACHE.put(key, bmp);
        return bmp;
    }

    /** 숲길·마을 가로등 (8x15) - 밤에는 따뜻한 호박빛 발광. */
    static Bitmap trailLantern(boolean nightLit) {
        String key = "prop_lantern_" + (nightLit ? "night" : "day");
        Bitmap cached = CACHE.get(key);
        if (cached != null) return cached;
        String[] grid = new String[]{
                "..KKKK..",
                ".KTTTTK.",
                "KKKKKKKK",
                ".KYYYYK.",
                ".KYWWYK.",
                ".KYYYYK.",
                "..KKKK..",
                "...KK...",
                "...KN...",
                "...KN...",
                "...KN...",
                "...KN...",
                "...KN...",
                "..KNNK..",
                "..KKKK.."
        };
        int lampOuter = nightLit ? 0xfff8cf5b : 0xffb8ccd4;
        int lampCore = nightLit ? 0xfffffce0 : 0xffeef6f8;
        int h = grid.length;
        int w = grid[0].length();
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        for (int y = 0; y < h; y++) {
            String row = grid[y];
            for (int x = 0; x < w; x++) {
                int c = switch (row.charAt(x)) {
                    case 'Y' -> lampOuter;
                    case 'W' -> lampCore;
                    default -> colorFor(row.charAt(x));
                };
                if (c != 0) bmp.setPixel(x, y, c);
            }
        }
        CACHE.put(key, bmp);
        return bmp;
    }

    /** 낮 하늘을 유유히 떠다니는 8비트 열기구 (14x18, 3가지 색상). */
    static Bitmap hotAirBalloon(int variant) {
        int v = Math.abs(variant) % 3;
        String key = "prop_balloon_" + v;
        Bitmap cached = CACHE.get(key);
        if (cached != null) return cached;
        String[] grid = new String[]{
                "....KKKKKK....",
                "..KKAAWWAAKK..",
                ".KAAAWWWWAAAK.",
                "KAAAWWWWWWAAAK",
                "KAAAWWWWWWAAAK",
                "KAAAWWWWWWAAAK",
                "KBBBWWWWWWBBBK",
                ".KBBWWWWWWBBK.",
                ".KBBWWWWWWBBK.",
                "..KBBWWWWBBK..",
                "...KBBWWBBK...",
                "....KKKKKK....",
                "....K....K....",
                ".....K..K.....",
                "....KKKKKK....",
                "....KUUUUK....",
                "....KNNNNK....",
                "....KKKKKK...."
        };
        int primary = v == 0 ? R : (v == 1 ? B : O);
        int stripe = v == 0 ? Y : (v == 1 ? W : L);
        int accent = v == 0 ? 0xffc7424d : (v == 1 ? 0xff3f8eb5 : S);
        int h = grid.length;
        int w = grid[0].length();
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        for (int y = 0; y < h; y++) {
            String row = grid[y];
            for (int x = 0; x < w; x++) {
                int c = switch (row.charAt(x)) {
                    case 'A' -> primary;
                    case 'W' -> stripe;
                    case 'B' -> accent;
                    default -> colorFor(row.charAt(x));
                };
                if (c != 0) bmp.setPixel(x, y, c);
            }
        }
        CACHE.put(key, bmp);
        return bmp;
    }

    /** 먼 하늘을 나는 작은 철새 실루엣 (7x4, 2프레임). */
    static Bitmap flockBird(int frame) {
        return (frame & 1) == 0 ? cachedGrid("prop_flock_0", new String[]{
                "K.....K",
                ".KK.KK.",
                "..KKK..",
                "......."
        }) : cachedGrid("prop_flock_1", new String[]{
                ".......",
                ".KK.KK.",
                "K..K..K",
                "......."
        });
    }

    /** 길 위에서 반짝이는 보물/열매 수집 오브젝트 (9x9, 2종: 황금 도토리 / 베리 보석). */
    static Bitmap trailTreasure(int variant, int frame) {
        int v = Math.abs(variant) % 2;
        int f = frame & 1;
        String key = "prop_tr_" + v + "_" + f;
        Bitmap cached = CACHE.get(key);
        if (cached != null) return cached;
        String[] grid = v == 0 ? (f == 0 ? new String[]{
                "....W....",
                "..KKKKK..",
                ".KYYYYYK.",
                "KYWWYYYYK",
                "KYWYYYYYK",
                "KYYYYLLYK",
                ".KYYYYYK.",
                "..KKKKK..",
                "........."
        } : new String[]{
                ".W.....W.",
                "..KKKKK..",
                ".KYYYYYK.",
                "KYYWWYYYK",
                "KYYYYYYYK",
                "KYYYYLLYK",
                ".KYYYYYK.",
                "..KKKKK..",
                "....W...."
        }) : (f == 0 ? new String[]{
                "....W....",
                "...KMK...",
                "..KRRRK..",
                ".KRWWRRK.",
                ".KRRRRRK.",
                ".KRRPRRK.",
                "..KRRRK..",
                "...KKK...",
                "........."
        } : new String[]{
                ".W.....W.",
                "...KMK...",
                "..KRRRK..",
                ".KRRWRRK.",
                ".KRRRRRK.",
                ".KRRPRRK.",
                "..KRRRK..",
                "...KKK...",
                "....W...."
        });
        return cachedGrid(key, grid);
    }

    /** 유니크 이벤트: 짖으며 3분간 고양이를 따라다니는 작은 새끼 강아지 (13x11, 왼쪽 방향 기본). */
    static Bitmap puppy(int frame, boolean barking) {
        int f = frame & 1;
        String key = "ani_puppy_" + (barking ? "b_" : "w_") + f;
        if (barking) {
            return cachedGrid(key, f == 0 ? new String[]{
                    "...KK........",
                    "..KCCKK....KK",
                    ".KNCCCK...KCK",
                    "KNECCCKKK.KCK",
                    "KRCCCCCCCWK..",
                    "KPPCCCCCCCCK.",
                    ".KCCCCCCCCCK.",
                    "..KCCWWWWCCK.",
                    "..KCCKKKKCCK.",
                    ".KCK......KCK",
                    ".KK........KK"
            } : new String[]{
                    "...KK.....KK.",
                    "..KCCKK..KCK.",
                    ".KNCCCK..KCK.",
                    "KNECCCKKKCK..",
                    "KRCCCCCCCWK..",
                    "KPPCCCCCCCCK.",
                    ".KCCCCCCCCCK.",
                    "..KCCWWWWCCK.",
                    "...KCKKKKCK..",
                    "...KK....KK..",
                    "............."
            });
        }
        return cachedGrid(key, f == 0 ? new String[]{
                "...KK........",
                "..KCCKK....KK",
                ".KNCCCK...KCK",
                "KNECCCKKK.KCK",
                "KECCCCCCCWK..",
                ".KCCCCCCCCCK.",
                ".KCCCCCCCCCK.",
                "..KCCWWWWCCK.",
                "..KCCKKKKCCK.",
                ".KCK......KCK",
                ".KK........KK"
        } : new String[]{
                "..........KK.",
                "...KK....KCK.",
                "..KCCKK..KCK.",
                ".KNCCCKKKCK..",
                "KNECCCCCCWK..",
                "KECCCCCCCCCK.",
                ".KCCCCCCCCCK.",
                "..KCCWWWWCCK.",
                "...KCKKKKCK..",
                "...KK....KK..",
                "............."
        });
    }

    /** 밤 전용 부엉이 (12x10, 노란 눈 + 조용한 날갯짓 2프레임). */
    static Bitmap owl(int frame) {
        return (frame & 1) == 0 ? cachedGrid("ani_owl_0", new String[]{
                "..KK....KK..",
                ".KNNKKKKNNK.",
                "KNNWYWKWYNNK",
                "KNNWWLWWNNNK",
                "KKNCCCCCCNNK",
                "KNKCCCCCCKNK",
                "KK.KCCCCK.KK",
                "...KNNNNK...",
                "....KLLK....",
                "............"
        }) : cachedGrid("ani_owl_1", new String[]{
                "K.KK....KK.K",
                "KKNNKKKKNNKK",
                "KNNWYWKWYNNK",
                ".KNWWLWWNNK.",
                "..KCCCCCCK..",
                "..KCCCCCCK..",
                "...KCCCCK...",
                "...KNNNNK...",
                "....KLLK....",
                "............"
        });
    }

    /** 고양이가 올라가 10초간 웅크려 잠자는 아늑한 휴식 오브젝트 (18x8, 방석 둥지 / 나무 벤치). */
    static Bitmap restSpot(int variant) {
        return (Math.abs(variant) % 2 == 0) ? cachedGrid("prop_rest_bed", new String[]{
                "...KKKKKKKKKKKK...",
                "..KWWWWWWWWWWWWK..",
                ".KWCCCCCCCCCCCCWK.",
                "KKULLLLLLLLLLLLUKK",
                "KUNNNNNNNNNNNNNNUK",
                "KNUNUNUNUNUNUNUNUK",
                ".KNNNNNNNNNNNNNNK.",
                "..KKKKKKKKKKKKKK.."
        }) : cachedGrid("prop_rest_bench", new String[]{
                ".KKKKKKKKKKKKKKKK.",
                "KUUUUUUUUUUUUUUUUK",
                "KNNNNWWWWWWWWNNNNK",
                "KKKKKKKKKKKKKKKKKK",
                "..KNNK......KNNK..",
                "..KUNK......KUNK..",
                "..KNNK......KNNK..",
                "..KKKK......KKKK.."
        });
    }

    /** 들판·숲길 지면에 촘촘히 배치되는 3종 풀·클로버 오브젝트 (10x6, 월드 색감 반영). */
    static Bitmap grassTuft(int variant, String worldId) {
        int v = Math.abs(variant) % 3;
        String key = "prop_grass_" + v + "_" + safe(worldId);
        Bitmap cached = CACHE.get(key);
        if (cached != null) return cached;
        String[] grid = switch (v) {
            case 0 -> new String[]{
                    ".M....M...",
                    ".MG..GM.M.",
                    "..MG.GMGM.",
                    ".MGGGGGGM.",
                    "TGGGGGGGGT",
                    ".TTTTTTTT."
            };
            case 1 -> new String[]{
                    "....M.....",
                    "..M.MG..M.",
                    ".MG.GG.GM.",
                    ".GGGGGGGG.",
                    "TGGGGGGGGT",
                    ".TTTTTTTT."
            };
            default -> new String[]{
                    "..M...M...",
                    ".MFM.MFM..",
                    "..M...M...",
                    ".MG.M.GM..",
                    "TGGGGGGGGT",
                    ".TTTTTTTT."
            };
        };
        int light = M, mid = G, dark = T, flower = Y;
        if ("sakura_hill".equals(worldId)) {
            flower = P;
        } else if ("autumn_mountain".equals(worldId)) {
            light = 0xffe0a14b; mid = 0xffbd6b33; dark = 0xff7a4224; flower = 0xfff5d469;
        } else if ("snow_peak".equals(worldId) || "aurora_range".equals(worldId)) {
            light = 0xffeef7fc; mid = 0xffa6c4d4; dark = 0xff5a7a8c; flower = W;
        }
        int h = grid.length;
        int w = grid[0].length();
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        for (int y = 0; y < h; y++) {
            String row = grid[y];
            for (int x = 0; x < w; x++) {
                int c = switch (row.charAt(x)) {
                    case 'M' -> light;
                    case 'G' -> mid;
                    case 'T' -> dark;
                    case 'F' -> flower;
                    default -> 0;
                };
                if (c != 0) bmp.setPixel(x, y, c);
            }
        }
        CACHE.put(key, bmp);
        return bmp;
    }

    /** 낮 꽃밭 주변을 날아다니는 작은 8비트 꿀벌 (6x5). */
    static Bitmap bee(int frame) {
        return (frame & 1) == 0 ? cachedGrid("prop_bee_0", new String[]{
                ".W..W.",
                ".KWWK.",
                "KYKYKK",
                "KYKYKK",
                ".KKKK."
        }) : cachedGrid("prop_bee_1", new String[]{
                "......",
                "..WW..",
                "KYKYKK",
                "KYKYKK",
                ".KKKK."
        });
    }

    /** 시냇가 나무다리 아래에서 폴짝 튀어 오르는 은빛 물고기 (9x6). */
    static Bitmap brookFish(int frame) {
        return (frame & 1) == 0 ? cachedGrid("prop_fish_0", new String[]{
                "...KKK...",
                ".KKAAAK.K",
                "KEAWAAKKB",
                "KAAAAAKKB",
                ".KKBBBK.K",
                "...KKK..."
        }) : cachedGrid("prop_fish_1", new String[]{
                "...KKK..K",
                ".KKAAAKKB",
                "KEAWAAKK.",
                "KAAAAAKKB",
                ".KKBBBK.K",
                "...KKK..."
        });
    }

    /** 밤 마을 위로 천천히 떠오르는 따뜻한 소원 풍등 (9x12). */
    static Bitmap skyLantern(int frame) {
        return (frame & 1) == 0 ? cachedGrid("prop_wish_0", new String[]{
                "..KKKKK..",
                ".KOOOOOK.",
                "KOOYYYOO.",
                "KOYWWWYOK",
                "KOYWWWYOK",
                "KOOYYYOO.",
                ".KOLLOK..",
                "..KKKK...",
                "...YY....",
                "....W....",
                ".........",
                "........."
        }) : cachedGrid("prop_wish_1", new String[]{
                "..KKKKK..",
                ".KOOOOOK.",
                "KOOYYYOOK",
                "KOYWWWYOK",
                "KOYWWWYOK",
                "KOOYYYOOK",
                ".KOOOOOK.",
                "..KKKKK..",
                "...YY....",
                "...WW....",
                "....Y....",
                "........."
        });
    }

    /** 낮 하늘 레어 이벤트: 귀여운 고양이 귀 모양 뭉게구름 (24x12). */
    static Bitmap catCloud(int topColor, int midColor, int shadowColor) {
        String key = "prop_catcloud_" + topColor + "_" + midColor + "_" + shadowColor;
        Bitmap cached = CACHE.get(key);
        if (cached != null) return cached;
        String[] grid = new String[]{
                ".....WW..........WW.....",
                "....WWWW........WWWW....",
                "...WWWWWW......WWWWWW...",
                "...WWWWWWWWWWWWWWWWWW...",
                "..WWWWWWWWWWWWWWWWWWWW..",
                ".WWWWWWCCCCCCCCCCWWWWWW.",
                "WWWWCCCCCCCCCCCCCCCCWWWW",
                "WWCCCCCCCCCCCCCCCCCCCCWW",
                "WWCCCCCCCCCCCCCCCCCCCCWW",
                ".CCCCCCCCCCCCCCCCCCCCCC.",
                "..SSSSSSSSSSSSSSSSSSSS..",
                "....SSSSSSSSSSSSSSSS...."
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

    /** ① 가계부 지출 오브젝트: 통통 튀는 아이스커피 컵 요정 (12x16, 2프레임). */
    static Bitmap coffeeCup(int frame) {
        int f = frame & 1;
        String[] grid = f == 0 ? new String[]{
                ".......KK...",
                "......KGGK..",
                ".....KGGK...",
                "..KKKKKKKK..",
                ".KWWWWWWWWK.",
                "KKKKKKKKKKKK",
                ".KAWAAAAWAK.",
                ".KNNNNNNNNK.",
                ".KNENNNNENK.",
                ".KNNUPPUNNK.",
                "..KNNNNNNK..",
                "..KNUNNUNK..",
                "..KNNNNNNK..",
                "...KKKKKK...",
                "...K....K...",
                "............"
        } : new String[]{
                "......KK....",
                ".....KGGK...",
                ".....KGGK...",
                "..KKKKKKKK..",
                ".KWWWWWWWWK.",
                "KKKKKKKKKKKK",
                ".KAAWAAWAAK.",
                ".KNNNNNNNNK.",
                ".KNENNNNENK.",
                ".KNNUPPUNNK.",
                "..KNNNNNNK..",
                "..KNNUUNNK..",
                "..KNNNNNNK..",
                "...KKKKKK...",
                "....K..K....",
                "............"
        };
        return cachedGrid("ledger_coffee_" + f, grid);
    }

    /** ① 가계부 지출 오브젝트: 김이 모락모락 나는 식비 밥그릇/치킨 그릇 (14x14, 2프레임). */
    static Bitmap foodBowl(int frame) {
        int f = frame & 1;
        String[] grid = f == 0 ? new String[]{
                "....W....W....",
                "...W....W.....",
                "....W....W....",
                "..............",
                "...KKKKKKKK...",
                "..KWWWWWWWWK..",
                ".KWWWYWWYWWWK.",
                "KKKKKKKKKKKKKK",
                "KRRRRRRRRRRRRK",
                ".KRRYYYYYYRRK.",
                ".KRRRRRRRRRRK.",
                "..KRRRRRRRRK..",
                "...KKKKKKKK...",
                ".............."
        } : new String[]{
                "...W....W.....",
                "....W....W....",
                "...W....W.....",
                "..............",
                "...KKKKKKKK...",
                "..KWWWWWWWWK..",
                ".KWWYWWWWYWWK.",
                "KKKKKKKKKKKKKK",
                "KRRRRRRRRRRRRK",
                ".KRRYYYYYYRRK.",
                ".KRRRRRRRRRRK.",
                "..KRRRRRRRRK..",
                "...KKKKKKKK...",
                ".............."
        };
        return cachedGrid("ledger_food_" + f, grid);
    }

    /** ① 가계부 지출 오브젝트: 높게 쌓인 쇼핑 리본 택배 상자 탑 (14x16). */
    static Bitmap parcelStack() {
        String[] grid = new String[]{
                "....KK..KK....",
                "...KRRKKRRK...",
                "..KKKKKKKKKK..",
                "..KUURRRRUUK..",
                "..KUNNRRNNUK..",
                "..KKKKKKKKKK..",
                ".KUUUURRUUUUK.",
                ".KUUUURRUUUUK.",
                ".KUNNNRRNNNUK.",
                ".KKKKKKKKKKKK.",
                "KUUUUURRUUUUUK",
                "KUUUUURRUUUUUK",
                "KUNNNNRRNNNNUK",
                "KUNNNNRRNNNNUK",
                "KKKKKKKKKKKKKK",
                ".............."
        };
        return cachedGrid("ledger_parcel", grid);
    }

    /** ② 절약·무지출 동행 친구: 황금 코인 슬롯이 빛나는 핑크 돼지저금통 (14x12, 2프레임 걷기). */
    static Bitmap piggyBank(int frame) {
        int f = frame & 1;
        String[] grid = f == 0 ? new String[]{
                ".....KYYK.....",
                "...KKPPPPKK...",
                "..KPPKYYKPPK..",
                ".KPPPPPPPPPPK.",
                "KPPPEPPPPPPPK.",
                "KPPWPPPPPPPPKK",
                "KPPPPPPPPPPPK.",
                ".KPPPPPPPPPPK.",
                "..KPPKKKKPPK..",
                "..KPK....KPK..",
                "..KK......KK..",
                ".............."
        } : new String[]{
                ".....KYYK.....",
                "...KKPPPPKK...",
                "..KPPKYYKPPK..",
                ".KPPPPPPPPPPK.",
                "KPPPEPPPPPPPK.",
                "KPPWPPPPPPPPKK",
                "KPPPPPPPPPPPK.",
                ".KPPPPPPPPPPK.",
                "...KPKKKKPK...",
                "...KPK..KPK...",
                "...KK....KK...",
                ".............."
        };
        return cachedGrid("ledger_piggy_" + f, grid);
    }

    /** ② 지출 과다 시 뒤로 펄럭이며 날리는 미니 영수증 조각 (8x10). */
    static Bitmap receiptPaper() {
        String[] grid = new String[]{
                ".KKKKKK.",
                "KWWWWWWK",
                "KWCCCCWK",
                "KWWWWWWK",
                "KWCCWCWK",
                "KWWWWWWK",
                "KWCCCCWK",
                "KWWWWWWK",
                "KWKWKWKK",
                ".K.K.K.."
        };
        return cachedGrid("ledger_receipt_paper", grid);
    }

    /** ① 이번 달 최고 지출 봉우리 번개 경고 깃발 (12x18). */
    static Bitmap peakWarningFlag() {
        String[] grid = new String[]{
                "..KKKKKKKK..",
                "..KRRRRRRK..",
                "..KRRYYRRK..",
                "..KRYRYRRK..",
                "..KRRYYRRK..",
                "..KRRRYRRK..",
                "..KRRRRRRK..",
                "..KKKKKKKK..",
                "..KNK.......",
                "..KNK.......",
                "..KNK.......",
                "..KNK.......",
                "..KNK.......",
                "..KNK.......",
                "..KNK.......",
                "..KNK.......",
                ".KKKKK......",
                "............"
        };
        return cachedGrid("ledger_peak_flag", grid);
    }

    /** ③ 충동구매 유혹 상인: 0=야식 포장마차 너구리, 1=반짝 세일 여우 상인 (16x18, 2프레임). */
    static Bitmap temptationMerchant(int variant, int frame) {
        int v = variant & 1;
        int f = frame & 1;
        String[] grid;
        if (v == 0) {
            // 야식 포장마차 너구리 (붉은 앞치마 + 손짓)
            grid = f == 0 ? new String[]{
                    "....KK....KK....",
                    "...KNNKKKKNNK...",
                    "..KNNNNNNNNNNK..",
                    "..KNKKWNNWKKNK..",
                    "..KNKEWNNWEKNK..",
                    "..KNNNNWWNNNNK..",
                    "...KNNWWWWNNK...",
                    "....KKKKKKKK....",
                    "...KRRRRRRRRK...",
                    "..KWRRRRRRRRWK..",
                    "..KWRRYYYYRRWK..",
                    "..KKRRRRRRRRKK..",
                    "...KRRRRRRRRK...",
                    "...KRRNNNNRRK...",
                    "....KNNKKNNK....",
                    "....KNN..NNK....",
                    "....KKK..KKK....",
                    "................"
            } : new String[]{
                    "....KK....KK....",
                    "...KNNKKKKNNK...",
                    "..KNNNNNNNNNNK..",
                    "..KNKKWNNWKKNK..",
                    "..KNKEWNNWEKNK..",
                    "..KNNNNWWNNNNK..",
                    "...KNNWWWWNNK...",
                    "..KKKKKKKKKK....",
                    ".KWWKRRRRRRRK...",
                    "..KKWRRRRRRRWK..",
                    "...KRRYYYYRRWK..",
                    "...KRRRRRRRRKK..",
                    "...KRRRRRRRRK...",
                    "...KRRNNNNRRK...",
                    "....KNNKKNNK....",
                    "....KNN..NNK....",
                    "....KKK..KKK....",
                    "................"
            };
        } else {
            // 반짝 세일 여우 상인 (황금 뱃지 + 초록 보따리)
            grid = f == 0 ? new String[]{
                    "...KK......KK...",
                    "..KOOK....KOOK..",
                    "..KOOOKKKKOOOK..",
                    "..KOOOOOOOOOOK..",
                    "..KOEOOOOOOEOK..",
                    "..KOWWWOOOWWOK..",
                    "...KWWWWWWWWK...",
                    "....KKKKKKKK....",
                    "...KGGGGGGGGK...",
                    "..KOGGYYYYGGOK..",
                    "..KOGGGGGGGGOK..",
                    "..KKGGGGGGGGKK..",
                    "...KGGGGGGGGK...",
                    "...KGGGOOGGGK...",
                    "....KOOKKOOK....",
                    "....KOO..OOK....",
                    "....KKK..KKK....",
                    "................"
            } : new String[]{
                    "...KK......KK...",
                    "..KOOK....KOOK..",
                    "..KOOOKKKKOOOK..",
                    "..KOOOOOOOOOOK..",
                    "..KOEOOOOOOEOK..",
                    "..KOWWWOOOWWOK..",
                    "...KWWWWWWWWK...",
                    "....KKKKKKKKKK..",
                    "...KGGGGGGGKWWK.",
                    "..KOGGYYYYGKKK..",
                    "..KOGGGGGGGGK...",
                    "..KKGGGGGGGGK...",
                    "...KGGGGGGGGK...",
                    "...KGGGOOGGGK...",
                    "....KOOKKOOK....",
                    "....KOO..OOK....",
                    "....KKK..KKK....",
                    "................"
            };
        }
        return cachedGrid("ledger_merchant_" + v + "_" + f, grid);
    }

    /** ⑤ 소비 TOP 카테고리 소품 (식비): 김 나는 작은 픽셀 포장마차/식당 (20x18). */
    static Bitmap foodStall() {
        String[] grid = new String[]{
                ".....W.......W......",
                "....W.......W.......",
                "..KKKKKKKKKKKKKKKK..",
                ".KRRWWRRWWRRWWRRWWK.",
                "KRRWWRRWWRRWWRRWWRWK",
                "KKKKKKKKKKKKKKKKKKKK",
                ".KNK...KYYK...KYYKNK",
                ".KNK...KYYK...KYYKNK",
                ".KNK....KK.....KKNK.",
                ".KNK..............NK",
                ".KNK..KWWK..KRRK..NK",
                ".KKKKKKKKKKKKKKKKKK.",
                ".KUUUUUUUUUUUUUUUUK.",
                ".KNNNNNNNNNNNNNNNNK.",
                ".KNUKKKKKKKKKKKKUNK.",
                ".KNK............KNK.",
                ".KKK............KKK.",
                "...................."
        };
        return cachedGrid("ledger_top_food", grid);
    }

    /** ⑤ 소비 TOP 카테고리 소품 (카페): 줄무늬 카페 파라솔 & 테이블 (18x18). */
    static Bitmap cafeParasol() {
        String[] grid = new String[]{
                "......KKKKKK......",
                "....KKRRWWRRKK....",
                "..KKRRWWRRWWRRKK..",
                ".KRRWWRRWWRRWWRRK.",
                "KRRWWRRWWRRWWRRWWK",
                "KKKKKKKKKKKKKKKKKK",
                "........KK........",
                "........NK........",
                "........NK........",
                "....KK..NK..KK....",
                "....WW..NK..WW....",
                "...KKKKKKKKKKKK...",
                "...KUUUUUUUUUUK...",
                "....KKKKNKKKKK....",
                "........NK........",
                "........NK........",
                "......KKKKKK......",
                ".................."
        };
        return cachedGrid("ledger_top_cafe", grid);
    }

    /** ⑤ 소비 TOP 카테고리 소품 (쇼핑): 리본 선물 상자 쇼윈도 (16x16). */
    static Bitmap giftDisplay() {
        String[] grid = new String[]{
                "....KK....KK....",
                "...KPPKKKKPPK...",
                "..KKKKKKKKKKKK..",
                ".KWWWWWPPWWWWWK.",
                ".KWWWWPPPPWWWWK.",
                ".KKKKKKKKKKKKKK.",
                ".KAAAWWPPWWAAAK.",
                ".KAAAWWPPWWAAAK.",
                ".KAAAWWPPWWAAAK.",
                ".KYYYYYPPYYYYYK.",
                ".KYYYYYPPYYYYYK.",
                ".KKKKKKKKKKKKKK.",
                ".KNNNNNNNNNNNNK.",
                ".KNNNNNNNNNNNNK.",
                ".KKKKKKKKKKKKKK.",
                "................"
        };
        return cachedGrid("ledger_top_shop", grid);
    }

    /** ⑤ 소비 TOP 카테고리 소품 (의료/생활): 반짝이는 약초 화단 (14x12). */
    static Bitmap herbGarden() {
        String[] grid = new String[]{
                "...Y......Y...",
                "..KMK....KMK..",
                ".KMMMK..KMMMK.",
                "..KGMK..KMGK..",
                "...KGK..KGK...",
                ".KKKKKKKKKKKK.",
                "KUUUUUUUUUUUUK",
                "KNNNNNNNNNNNNK",
                "KUNNNNNNNNNNUK",
                "KNNNNNNNNNNNNK",
                ".KKKKKKKKKKKK.",
                ".............."
        };
        return cachedGrid("ledger_top_med", grid);
    }

    /** ⑥ 실시간 결제/거래 추가 연출: 하늘에서 내려오는 영수증 낙하산 (14x18). */
    static Bitmap receiptParachute() {
        String[] grid = new String[]{
                "....KKKKKK....",
                "..KKRRWWRRKK..",
                ".KRRWWWRRWWWK.",
                "KRRWWWWRRWWWWK",
                "KRRWWWWRRWWWWK",
                "KKKKKKKKKKKKKK",
                ".K....KK....K.",
                "..K...KK...K..",
                "...K..KK..K...",
                "....KKKKKK....",
                "...KWWWWWWK...",
                "...KWCCCCWK...",
                "...KWWWWWWK...",
                "...KWCCWCWK...",
                "...KWWWWWWK...",
                "...KWCCCCWK...",
                "...KWKWKWKK...",
                "....K.K.K....."
        };
        return cachedGrid("ledger_parachute", grid);
    }

    /** ④ 캠핑 가구: 숲속 해먹 (20x12). */
    static Bitmap campHammock() {
        String[] grid = new String[]{
                ".KK..............KK.",
                ".KNK............KNK.",
                ".KNKK..........KKNK.",
                ".KNKCK........KCKNK.",
                ".KNK.KCCKKKKCCK.KNK.",
                ".KNK..KMMMMMMK..KNK.",
                ".KNK...KGGGGK...KNK.",
                ".KNK....KKKK....KNK.",
                ".KNK............KNK.",
                ".KNK............KNK.",
                "KKKKK..........KKKKK",
                "...................."
        };
        return cachedGrid("camp_hammock", grid);
    }

    /** ④ 캠핑 가구: 피크닉 매트 & 바구니 (18x10). */
    static Bitmap campPicnicMat() {
        String[] grid = new String[]{
                "......KKKKKK......",
                ".....KUUUUUUK.....",
                "....KUUUNNNUUK....",
                "...KKKKKKKKKKKK...",
                "..KRRWWRRWWRRWWK..",
                ".KWWRRWWRRWWRRWWK.",
                "KRRWWRRWWRRWWRRWWK",
                "KWWRRWWRRWWRRWWRWK",
                "KKKKKKKKKKKKKKKKKK",
                ".................."
        };
        return cachedGrid("camp_picnic", grid);
    }

    /** ④ 캠핑 가구: 2단 원목 캣타워 (14x20). */
    static Bitmap campCatTower() {
        String[] grid = new String[]{
                "...KKKKKKKK...",
                "..KCCCCCCCCK..",
                "..KKKKKKKKKK..",
                ".....KUNK.....",
                ".....KNNK.....",
                ".....KUNK.....",
                ".KKKKKKKKKKKK.",
                "KCCCCCCCCCCCCK",
                "KKKKKKKKKKKKKK",
                ".....KUNK.....",
                "..KKKKNNK.....",
                ".KUUUUKNK.....",
                ".KUKKKKNK.....",
                ".KUK..KNK.....",
                ".KUUUUUNK.....",
                "KKKKKKKKKKKKKK",
                "KUUUUUUUUUUUUK",
                "KNNNNNNNNNNNNK",
                "KKKKKKKKKKKKKK",
                ".............."
        };
        return cachedGrid("camp_tower", grid);
    }

    /** ① W1 지출냥이 마을 기믹: 편지 우체통 (12x18). */
    static Bitmap mailbox() {
        String[] grid = new String[]{
                "..KKKKKKKK..",
                ".KRRRRRRRRK.",
                "KRRRRRRRRRRK",
                "KRRWWWWWRRRK",
                "KRRWRRWRRRRK",
                "KRRRRRRRRRRK",
                "KRRRRRRYYRRK",
                "KKKKKKKKKKKK",
                ".....KNK....",
                ".....KNK....",
                ".....KNK....",
                ".....KNK....",
                ".....KNK....",
                ".....KNK....",
                ".....KNK....",
                "....KKKKK...",
                "............",
                "............"
        };
        return cachedGrid("gimmick_mailbox", grid);
    }

    /** ① W4 버섯 계곡 기믹: 2배 슈퍼 점프 대형 통통 버섯 (16x14). */
    static Bitmap bounceMushroom() {
        String[] grid = new String[]{
                "....KKKKKKKK....",
                "..KKRRRRRRRRKK..",
                ".KRRWWRRRRWWRRK.",
                "KRRWWWRRRRWWWRRK",
                "KRRRRRRRRRRRRRRK",
                "KRRWWRRRRRRWWRRK",
                "KKKKKKKKKKKKKKKK",
                "....KCCCCCCK....",
                "....KWWWWWWK....",
                "....KWWWWWWK....",
                "....KCCCCCCK....",
                "....KCCCCCCK....",
                "...KKKKKKKKKK...",
                "................"
        };
        return cachedGrid("gimmick_bounce_shroom", grid);
    }

    /** ① W6 단풍산 기믹: 바스락 낙엽 더미 (16x10). */
    static Bitmap leafPile() {
        String[] grid = new String[]{
                ".....KKKKKK.....",
                "...KKOORROOKK...",
                "..KOORROOYYOOK..",
                ".KROOYYOORROORK.",
                "KOOYYRROOYYRROOK",
                "KRROOYYRROOYYRRK",
                "KSSOOSSRRSSOOSSK",
                "KKKKKKKKKKKKKKKK",
                "................",
                "................"
        };
        return cachedGrid("gimmick_leaf_pile", grid);
    }

    /** ① W8 눈꽃 설산 기믹: 내리막 나무 눈썰매 (18x8). */
    static Bitmap woodSled() {
        String[] grid = new String[]{
                "...............KK.",
                ".KKKKKKKKKKKKKKUK.",
                "KUUUUUUUUUUUUUUUK.",
                "KKKKKKKKKKKKKKK...",
                "...KNK....KNK.....",
                ".KKKKKKKKKKKKKKK..",
                "KCCCCCCCCCCCCCCCK.",
                ".KKKKKKKKKKKKKKK.."
        };
        return cachedGrid("gimmick_sled", grid);
    }

    /** ① W5 푸른 능선 기믹: 나뭇잎 패러글라이더 (18x12). */
    static Bitmap leafGlider() {
        String[] grid = new String[]{
                "....KKKKKKKKKK....",
                "..KKMMMMMMMMMMKK..",
                ".KMMMMGGGGGGMMMMK.",
                "KMMMGGGGGGGGGGMMMK",
                "KGGGGTTTTTTTTGGGGK",
                "KKKKKKKKKKKKKKKKKK",
                "..K.....KK.....K..",
                "...K....KK....K...",
                "....K...KK...K....",
                ".....K..KK..K.....",
                "......KKKKKK......",
                ".................."
        };
        return cachedGrid("gimmick_glider", grid);
    }

    /** ⑤ 보물지도 유리병 조각 (10x12). */
    static Bitmap mapBottle() {
        String[] grid = new String[]{
                "...KKKK...",
                "...KNNK...",
                "..KAAAAK..",
                ".KAWWWWAK.",
                ".KAWORKAK.",
                ".KAWWWWAK.",
                ".KAWWWYAK.",
                ".KAWWWWAK.",
                ".KAAAAAAK.",
                "..KKKKKK..",
                "..........",
                ".........."
        };
        return cachedGrid("gimmick_map_bottle", grid);
    }

    /** 캠핑 꾸미기: 빈티지 캠핑 랜턴 (10x14, 2프레임 불빛). */
    static Bitmap campLantern(int frame) {
        int f = frame & 1;
        String[] grid = f == 0 ? new String[]{
                "...KKKK...",
                "..K....K..",
                "..KKKKKK..",
                ".KNNNNNNK.",
                ".KYYYYYYK.",
                ".KYWWWWYK.",
                ".KYWWWWYK.",
                ".KYYYYYYK.",
                ".KNNNNNNK.",
                "KKKKKKKKKK",
                "KNNNNNNNNK",
                ".KKKKKKKK.",
                "..........",
                ".........."
        } : new String[]{
                "...KKKK...",
                "..K....K..",
                "..KKKKKK..",
                ".KNNNNNNK.",
                ".KYWWWWYK.",
                ".KWWWWWWK.",
                ".KYWWWWYK.",
                ".KYYYYYYK.",
                ".KNNNNNNK.",
                "KKKKKKKKKK",
                "KNNNNNNNNK",
                ".KKKKKKKK.",
                "..........",
                ".........."
        };
        return cachedGrid("camp_lantern_" + f, grid);
    }

    /** 캠핑 꾸미기: 접이식 캠핑 의자 (14x14). */
    static Bitmap campChair() {
        String[] grid = new String[]{
                "..KKKKKKKKKK..",
                "..KGGGGGGGGK..",
                "..KGGMMMMGGK..",
                "..KGGGGGGGGK..",
                "..KGGGGGGGGK..",
                "..KKKKKKKKKK..",
                ".KUUUUKKUUUUK.",
                ".KKKKKKKKKKKK.",
                "..KGGGGGGGGK..",
                "..KKKKKKKKKK..",
                "..KNK....KNK..",
                "..KNK....KNK..",
                "..KKK....KKK..",
                ".............."
        };
        return cachedGrid("camp_chair", grid);
    }

    /** 캠핑 꾸미기: 드립 커피 테이블 (16x14, 2프레임 김). */
    static Bitmap campCoffeeTable(int frame) {
        int f = frame & 1;
        String[] grid = f == 0 ? new String[]{
                "....W.....W.....",
                "...W.....W......",
                "...KKKK.........",
                "..KCCCCK..KKKK..",
                ".KKCCCCK.KWWWWKK",
                ".K.KCCCK.KWWWW.K",
                "..KKKKKK..KKKK..",
                ".KKKKKKKKKKKKKK.",
                "KUUUUUUUUUUUUUUK",
                "KNNNNNNNNNNNNNNK",
                "KKKKKKKKKKKKKKKK",
                "..KNK......KNK..",
                "..KNK......KNK..",
                "..KKK......KKK.."
        } : new String[]{
                "...W.....W......",
                "....W.....W.....",
                "...KKKK.........",
                "..KCCCCK..KKKK..",
                ".KKCCCCK.KWWWWKK",
                ".K.KCCCK.KWWWW.K",
                "..KKKKKK..KKKK..",
                ".KKKKKKKKKKKKKK.",
                "KUUUUUUUUUUUUUUK",
                "KNNNNNNNNNNNNNNK",
                "KKKKKKKKKKKKKKKK",
                "..KNK......KNK..",
                "..KNK......KNK..",
                "..KKK......KKK.."
        };
        return cachedGrid("camp_coffee_" + f, grid);
    }

    /** 캠핑 꾸미기: 감성 통기타 & 통나무 (16x16). */
    static Bitmap campGuitar() {
        String[] grid = new String[]{
                "..........KKK...",
                ".........KNNNK..",
                ".........KNNK...",
                "........KNNK....",
                ".......KNNK.....",
                "......KNNK......",
                ".....KUUUK......",
                "....KUUUUUK.....",
                "...KUUOKUUUK....",
                "...KUUUOUUUK....",
                "..KUUUUUUUUUK...",
                "..KUUNNNNNUUK...",
                "..KUUUUUUUUUK...",
                "...KKKKKKKKK....",
                ".KKKKKKKKKKKKKK.",
                ".KNNNNNNNNNNNNK."
        };
        return cachedGrid("camp_guitar", grid);
    }

    /** 캠핑 꾸미기: 미니 연못 & 연꽃 (20x10, 2프레임 물결). */
    static Bitmap campPond(int frame) {
        int f = frame & 1;
        String[] grid = f == 0 ? new String[]{
                "......KK............",
                ".....KPPK...........",
                "....KPPPPK....KKK...",
                "..KKKKKKKKKKKKKKKK..",
                ".KBBBAABBBBBMMMBBBK.",
                "KBBBBBBBBAAAMMMBBBBK",
                "KBBAAABBBBBBBBBBBABK",
                ".KBBBBBBBBBBAAABBBK.",
                "..KKKKKKKKKKKKKKKK..",
                "...................."
        } : new String[]{
                "......KK............",
                ".....KPPK...........",
                "....KPPPPK....KKK...",
                "..KKKKKKKKKKKKKKKK..",
                ".KBBBBAAABBBMMMBBBK.",
                "KBBAAABBBBBAMMMBBBBK",
                "KBBBBBBBBBBBBAAABBBK",
                ".KBBBAAABBBBBBBABBK.",
                "..KKKKKKKKKKKKKKKK..",
                "...................."
        };
        return cachedGrid("camp_pond_" + f, grid);
    }

    /** 캠핑 꾸미기: 별빛 천체 망원경 (16x16). */
    static Bitmap campTelescope() {
        String[] grid = new String[]{
                "..........KKKK..",
                "........KKYYYYK.",
                "......KKYYYYAAK.",
                "....KKYYYYYYAAK.",
                "...KYYYYYYYYKK..",
                "..KYYYYYYYKK....",
                "..KYYYYYKK......",
                "...KKKKKK.......",
                "......KNK.......",
                ".....KNNNK......",
                "....KNKNKNK.....",
                "...KNK.K.KNK....",
                "..KNK..K..KNK...",
                ".KNK...K...KNK..",
                ".KK...KKK...KK..",
                "................"
        };
        return cachedGrid("camp_telescope", grid);
    }

    /** 캠핑 꾸미기: 빈티지 미니 캠핑카 (26x16). */
    static Bitmap campCaravan() {
        String[] grid = new String[]{
                ".....KKKKKKKKKKKKKKKK.....",
                "...KKWWWWWWWWWWWWWWWWKK...",
                "..KWWWWWWWWWWWWWWWWWWWWK..",
                ".KWWWWWWWWWWWWWWWWWWWWWWK.",
                ".KWWKKKKKKWWKKKKKKWWKKKKK.",
                ".KWWKAAAAKWWKAAAAKWWKAAAK.",
                ".KWWKAAAAKWWKAAAAKWWKAAAK.",
                ".KWWKKKKKKWWKKKKKKWWKKKKK.",
                ".KMMMMMMMMMMMMMMMMMMMMMMK.",
                "KGGGGGGGGGGGGGGGGGGGGGGGGK",
                "KGGYGGGGGGGGGGGGGGGGGGYGGK",
                "KKKKKKKKKKKKKKKKKKKKKKKKKK",
                "....KKKKK........KKKKK....",
                "...KKCCCKK......KKCCCKK...",
                "....KKKKK........KKKKK....",
                ".........................."
        };
        return cachedGrid("camp_caravan", grid);
    }

    /** 캠핑 꾸미기: 반짝 전구 가랜드 아이콘 (18x8). */
    static Bitmap campGarlandIcon() {
        String[] grid = new String[]{
                "KK..............KK",
                "..KK..........KK..",
                "....KKKKKKKKKK....",
                "..KYYK..KPPK..KYYK",
                "..KYYK..KPPK..KYYK",
                "...KK....KK....KK.",
                "..................",
                ".................."
        };
        return cachedGrid("camp_garland_icon", grid);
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
            case "hat_astro" -> {
                // 전설 우주 헬멧 (둥근 하늘빛 바이저 테두리 + 반짝 하이라이트)
                fillRect(bmp, 3, topY - 2, 12, topY - 2, B);
                fillRect(bmp, 2, topY - 1, 2, topY + 5, B);
                fillRect(bmp, 13, topY - 1, 13, topY + 5, B);
                px(bmp, 4, topY - 1, W); px(bmp, 5, topY - 1, W);
                fillRect(bmp, 3, topY + 6, 12, topY + 6, W);
            }
            case "hat_shades" -> {
                // 전설 황금 선글라스
                fillRect(bmp, 3, topY + 3, 12, topY + 3, Y);
                fillRect(bmp, 4, topY + 3, 6, topY + 4, K);
                fillRect(bmp, 9, topY + 3, 11, topY + 4, K);
                px(bmp, 4, topY + 3, W); px(bmp, 9, topY + 3, W);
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
        if ("scarf_cape".equals(scarfId)) {
            // 전설 마법사 보랏빛 망토 + 황금 별 브로치
            int purple = 0xff7b4fd4;
            int darkPurple = 0xff4b2b8c;
            fillRect(bmp, 3, y, 14, y + 1, purple);
            fillRect(bmp, 12, y + 1, 18, y + 4, purple);
            fillRect(bmp, 13, y + 4, 19, y + 5, darkPurple);
            px(bmp, 7, y, Y); px(bmp, 15, y + 2, Y);
            return;
        }
        int c = "scarf_crimson".equals(scarfId) ? R : M;
        fillRect(bmp, 3, y, 11, y + 1, c);
        px(bmp, 10, y + 2, c);
        px(bmp, 9, y + 2, Y);
    }

    /** Cute mini hiker satchel or legendary angel wings on the back ONLY when explicitly equipped. */
    private static void applyPack(Bitmap bmp, String packId, int y) {
        if (packId.isEmpty() || "pack_forest".equals(packId)) return;
        if ("pack_wings".equals(packId)) {
            // 전설 순백 천사 날개
            fillRect(bmp, 13, y - 3, 18, y - 2, W);
            fillRect(bmp, 14, y - 1, 19, y, W);
            fillRect(bmp, 14, y + 1, 17, y + 1, B);
            px(bmp, 13, y - 4, K); px(bmp, 18, y - 3, K); px(bmp, 19, y - 1, K);
            return;
        }
        int c = "pack_berry".equals(packId) ? R : ("pack_sky".equals(packId) ? B : G);
        fillRect(bmp, 13, y - 1, 17, y + 2, K);
        fillRect(bmp, 14, y, 16, y + 1, c);
        px(bmp, 15, y, Y);
    }

    /** ③ 가챠 전설 랜드마크: 김이 모락모락 피어오르는 노천 온천 (16x12, 1px 외곽선). */
    static Bitmap campOnsen(int frame) {
        int f = frame & 1;
        return cachedGrid("camp_onsen_" + f, f == 0 ? new String[]{
                "....W......W....",
                "...W........W...",
                "....W......W....",
                "..KKKKKKKKKKKK..",
                ".KTTTTTTTTTTTTK.",
                "KTBBBBBBBBBBBBTK",
                "KTBBWBBBBBBWBBTK",
                "KTBBBBBBBBBBBBTK",
                ".KTTTTTTTTTTTTK.",
                ".KDDDDDDDDDDDDK.",
                "..KKKKKKKKKKKK..",
                "................"
        } : new String[]{
                "...W........W...",
                "....W......W....",
                "...W........W...",
                "..KKKKKKKKKKKK..",
                ".KTTTTTTTTTTTTK.",
                "KTBBBBBBBBBBBBTK",
                "KTBBBBWBBBBWBBTK",
                "KTBBBBBBBBBBBBTK",
                ".KTTTTTTTTTTTTK.",
                ".KDDDDDDDDDDDDK.",
                "..KKKKKKKKKKKK..",
                "................"
        });
    }

    /** ③ 가챠 전설 랜드마크: 하늘로 두둥실 미니 열기구 (14x16, 1px 외곽선). */
    static Bitmap campBalloon(int frame) {
        int f = frame & 1;
        return cachedGrid("camp_balloon_" + f, f == 0 ? new String[]{
                "....KKKKKK....",
                "..KKRRYYBBKK..",
                ".KRRRYYYYBBBK.",
                "KRRRRYYYYBBBBK",
                "KRRRRYYYYBBBBK",
                "KRRRRYYYYBBBBK",
                ".KRRRYYYYBBBK.",
                "..KRRYYYYBBK..",
                "...KRRYYBBK...",
                "....KKKKKK....",
                ".....K..K.....",
                "....KYYK......",
                "....KTTTTK....",
                "....KDDDDK....",
                ".....KKKK.....",
                ".............."
        } : new String[]{
                "....KKKKKK....",
                "..KKRRYYBBKK..",
                ".KRRRYYYYBBBK.",
                "KRRRRYYYYBBBBK",
                "KRRRRYYYYBBBBK",
                "KRRRRYYYYBBBBK",
                ".KRRRYYYYBBBK.",
                "..KRRYYYYBBK..",
                "...KRRYYBBK...",
                "....KKKKKK....",
                ".....K..K.....",
                "....KOOK......",
                "....KTTTTK....",
                "....KDDDDK....",
                ".....KKKK.....",
                ".............."
        });
    }

    /** ③ 가챠 전설 랜드마크: 반짝이는 별빛 분수대 (14x14, 1px 외곽선). */
    static Bitmap campFountain(int frame) {
        int f = frame & 1;
        return cachedGrid("camp_fountain_" + f, f == 0 ? new String[]{
                ".....B..B.....",
                "....B.WW.B....",
                "...B..BB..B...",
                ".....KKKK.....",
                "....KCCCCK....",
                ".....KCCK.....",
                "..KKKKKKKKKK..",
                ".KBBBBBBBBBBK.",
                "KCCBBBBBBBBCCK",
                ".KCCCCCCCCCCK.",
                "..KKKKKKKKKK..",
                "...KCCCCCCK...",
                "..KKKKKKKKKK..",
                ".............."
        } : new String[]{
                "....B....B....",
                "...B..WW..B...",
                "....B.BB.B....",
                ".....KKKK.....",
                "....KCCCCK....",
                ".....KCCK.....",
                "..KKKKKKKKKK..",
                ".KBBWBBBBWBBK.",
                "KCCBBBBBBBBCCK",
                ".KCCCCCCCCCCK.",
                "..KKKKKKKKKK..",
                "...KCCCCCCK...",
                "..KKKKKKKKKK..",
                ".............."
        });
    }

    /** ① 캠핑 쉼터 신비의 알 부화기 (12x12, 1px 외곽선). */
    static Bitmap eggIncubator(int eggColor, boolean cracked) {
        String key = "egg_inc_" + eggColor + "_" + (cracked ? 1 : 0);
        Bitmap cached = CACHE.get(key);
        if (cached != null) return cached;
        String[] grid = cracked ? new String[]{
                "....KKKK....",
                "...KOOOOO...",
                "..KOOOOOOK..",
                "..KOOOWOOK..",
                ".KOOOOOOOOK.",
                ".KOOKOOOOOK.",
                ".KOOOKKOOOK.",
                "..KOOOOOOK..",
                ".KKTTTTTTKK.",
                "KTTTTTTTTTTK",
                ".KKKKKKKKKK.",
                "............"
        } : new String[]{
                "....KKKK....",
                "...KOOOOO...",
                "..KOOOOOOK..",
                "..KOOOWOOK..",
                ".KOOOOOOOOK.",
                ".KOOOOOOOOK.",
                ".KOOOOOOOOK.",
                "..KOOOOOOK..",
                ".KKTTTTTTKK.",
                "KTTTTTTTTTTK",
                ".KKKKKKKKKK.",
                "............"
        };
        Bitmap bmp = Bitmap.createBitmap(12, 12, Bitmap.Config.ARGB_8888);
        for (int y = 0; y < 12; y++) {
            String row = grid[y];
            for (int x = 0; x < Math.min(12, row.length()); x++) {
                char c = row.charAt(x);
                int col = (c == 'O') ? eggColor : colorFor(c);
                if (col != 0) bmp.setPixel(x, y, col);
            }
        }
        CACHE.put(key, bmp);
        return bmp;
    }

    /** ⑨ 메가 로켓 피버용 8비트 빨강·황금 로켓 마운트 (20x10, 1px 외곽선). */
    static Bitmap catRocket(int frame) {
        int f = frame & 1;
        return cachedGrid("cat_rocket_" + f, f == 0 ? new String[]{
                "......KKKKKKKKK.....",
                "....KKRRRRRRRRRKK...",
                "..YYKRRWWBBRRRRRRK..",
                "OOYYKRRRRRRRRRRRRRK.",
                "OOYYKYYYYYYYYYYYYYRK",
                "..YYKRRRRRRRRRRRRRK.",
                "....KKRRRRRRRRRKK...",
                ".....KRRK...KRRK....",
                ".....KKK.....KKK....",
                "...................."
        } : new String[]{
                "......KKKKKKKKK.....",
                "....KKRRRRRRRRRKK...",
                ".OOYKRRWWBBRRRRRRK..",
                "YYYYKRRRRRRRRRRRRRK.",
                "YYYYKYYYYYYYYYYYYYRK",
                ".OOYKRRRRRRRRRRRRRK.",
                "....KKRRRRRRRRRKK...",
                ".....KRRK...KRRK....",
                ".....KKK.....KKK....",
                "...................."
        });
    }

    /** ② 돌발 10초 레이드 보스: 거대 충동소비 드래곤 (20x16, 1px 외곽선). */
    static Bitmap raidBossDragon(int frame) {
        int f = frame & 1;
        return cachedGrid("raid_dragon_" + f, f == 0 ? new String[]{
                "..K....K......KKK...",
                ".KYK..KYK....KRRRK..",
                ".KRRKKRRK...KRRRRRK.",
                "KRRRRRRRRK.KRRRRRRRK",
                "KRYKRRKYRRKRRRRRRRRK",
                "KRRRRRRRRRRRRRRRRRK.",
                ".KRRRRRYYYYYRRRRRK..",
                "..KKKKRYYYYYRRRRK...",
                "....KRRYYYYYRRRK....",
                "...KRRRRYYYYRRRRK...",
                "..KRRRRRYYYYRRRRRK..",
                "..KRRRRRRRRRRRRRRK..",
                "...KRRK..KRRK..KK...",
                "...KRRK..KRRK.......",
                "..KKKK...KKKK.......",
                "...................."
        } : new String[]{
                ".K....K.......KKKK..",
                "KYK..KYK.....KRRRRK.",
                "KRRKKRRK....KRRRRRRK",
                "KRRRRRRRRK.KRRRRRRRK",
                "KRYKRRKYRRKRRRRRRRRK",
                "KRRRRRRRRRRRRRRRRRK.",
                ".KRRRRRYYYYYRRRRRK..",
                "..KKKKRYYYYYRRRRK...",
                "....KRRYYYYYRRRK....",
                "...KRRRRYYYYRRRRK...",
                "..KRRRRRYYYYRRRRRK..",
                "..KRRRRRRRRRRRRRRK..",
                "....KRRK..KRRK..KK..",
                "...KRRK....KRRK.....",
                "..KKKK.....KKKK.....",
                "...................."
        });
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
