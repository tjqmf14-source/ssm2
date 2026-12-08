package com.ssm.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Persistent game progression, idempotent RewardLedger, 10 adventure worlds,
 * cosmetic shop, missions, and achievements (PRD Sections 11–17, 25).
 * Never mutates financial transaction tables.
 */
final class SsmGameEngine {
    static final String PLAYER_ID = "default";
    static final String SLOT_HAT = "hat";
    static final String SLOT_SCARF = "scarf";
    static final String SLOT_PACK = "pack";
    static final String SLOT_CAMP = "camp";

    record WorldDef(
            String id, String name, String subtitle, int requiredLevel,
            int skyDayTop, int skyDayBottom, int farMountain, int midMountain,
            int forestColor, int grassColor, int earthColor, String particleType
    ) {}

    record ShopItem(String id, String name, String slot, int price, String description) {}

    record PlayerProfile(
            int level, int totalXp, int currentLevelXp, int nextLevelXp,
            int coinBalance, String selectedWorld,
            String equippedHat, String equippedScarf, String equippedPack, String equippedCamp,
            Set<String> ownedItems
    ) {}

    record MissionStatus(
            String id, String title, String detail, String rewardEventId,
            int xpReward, int coinReward, boolean completed, boolean claimed, boolean estimated
    ) {}

    record GrantResult(boolean granted, int xpAdded, int coinsAdded, int previousLevel, int newLevel,
                       String unlockedItemId) {}

    static final List<WorldDef> WORLDS = List.of(
            new WorldDef("cheese_village", "지출냥이 마을", "평화로운 들판과 작은 집", 1,
                    0xff9bc8dc, 0xffeef4e6, 0xff8ea99a, 0xff62846c, 0xff365b46, 0xff78945c, 0xff8b6c50, "butterfly"),
            new WorldDef("green_forest", "초록숲", "푸른 나무와 나비", 2,
                    0xff8fc5d9, 0xffe4f0dd, 0xff779b83, 0xff4e765c, 0xff2c4e3b, 0xff668a4f, 0xff7c5e44, "leaf"),
            new WorldDef("sakura_hill", "벚꽃 언덕", "분홍빛 꽃잎이 날리는 언덕", 3,
                    0xffa8cbe0, 0xfff8e8ec, 0xffb398a8, 0xff8f7489, 0xffd78fa4, 0xff8fa875, 0xff8d6d58, "petal"),
            new WorldDef("mushroom_valley", "버섯 계곡", "아기자기한 버섯과 오솔길", 5,
                    0xff8fb7c8, 0xffebe6d5, 0xff7e8f82, 0xff5a6e60, 0xff44634e, 0xff78915d, 0xff84634b, "spore"),
            new WorldDef("blue_ridge", "푸른 능선", "넓고 시원한 산맥", 8,
                    0xff7fb2d4, 0xffddebf4, 0xff6a8eab, 0xff4a6c89, 0xff34556d, 0xff6d9172, 0xff776659, "butterfly"),
            new WorldDef("autumn_mountain", "단풍산", "붉은 가을 숲과 낙엽", 10,
                    0xff9ebad0, 0xfff5e3cc, 0xffa67963, 0xff875642, 0xffb8573b, 0xffc78a47, 0xff7b533e, "autumn"),
            new WorldDef("moonlight_lake", "달빛 호수", "별과 반딧불이가 빛나는 밤", 15,
                    0xff1f2b3f, 0xff3b4f6e, 0xff2b3c57, 0xff223249, 0xff1e3537, 0xff4a6a5e, 0xff4c464a, "firefly"),
            new WorldDef("snow_peak", "눈꽃 설산", "포근한 눈과 모닥불", 20,
                    0xff93b6cf, 0xffeaf2f7, 0xff8ea6ba, 0xff6b8499, 0xff496678, 0xffe7eef3, 0xff778491, "snow"),
            new WorldDef("cloud_summit", "구름 위 정상", "신비로운 구름과 햇살", 25,
                    0xff87b9db, 0xfff9f1dc, 0xffc6d4df, 0xff9fb6c9, 0xff6c8da3, 0xff95b592, 0xff8e7b66, "sparkle"),
            new WorldDef("aurora_range", "오로라 산맥", "오로라가 흐르는 겨울밤", 30,
                    0xff18263b, 0xff2f5b63, 0xff244052, 0xff1c3242, 0xff244c49, 0xffd2e8e2, 0xff546573, "aurora")
    );

    static final List<ShopItem> SHOP = List.of(
            new ShopItem("scarf_moss", "작은 스카프", SLOT_SCARF, 50, "포근한 모스 그린 스카프"),
            new ShopItem("hat_beanie", "기본 비니", SLOT_HAT, 100, "따뜻한 레드 픽셀 비니"),
            new ShopItem("hat_explorer", "등산모", SLOT_HAT, 150, "숲속 탐험가 전용 등산모"),
            new ShopItem("pack_berry", "컬러 배낭", SLOT_PACK, 200, "산뜻한 베리 레드 등산 배낭"),
            new ShopItem("hat_straw", "밀짚모자", SLOT_HAT, 300, "산들바람 어울리는 밀짚모자"),
            new ShopItem("camp_lantern", "캠핑 랜턴", SLOT_CAMP, 90, "따뜻한 노란 불빛의 빈티지 랜턴"),
            new ShopItem("camp_garland", "반짝 전구 가랜드", SLOT_CAMP, 120, "밤하늘 아래 은은하게 빛나는 알전구 줄"),
            new ShopItem("camp_chair", "접이식 캠핑 의자", SLOT_CAMP, 140, "모닥불 옆에서 불멍하는 초록 체어"),
            new ShopItem("camp_coffee", "드립 커피 테이블", SLOT_CAMP, 180, "김이 모락모락 나는 모닝 커피 테이블"),
            new ShopItem("camp_guitar", "통기타 & 통나무", SLOT_CAMP, 220, "통나무에 기대어 둔 감성 통기타"),
            new ShopItem("camp_hammock", "숲속 해먹", SLOT_CAMP, 250, "캠핑 쉼터에 흔들리는 포근한 해먹"),
            new ShopItem("camp_pond", "미니 연못 & 연꽃", SLOT_CAMP, 280, "물결이 반짝이는 분홍 연꽃 아기 연못"),
            new ShopItem("camp_picnic", "피크닉 매트", SLOT_CAMP, 320, "동물 친구와 간식을 나누는 체크 매트"),
            new ShopItem("camp_telescope", "별빛 천체 망원경", SLOT_CAMP, 360, "밤하늘 별과 달을 관찰하는 황동 망원경"),
            new ShopItem("camp_tent", "작은 텐트", SLOT_CAMP, 400, "캠핑 쉼터의 아늑한 픽셀 텐트"),
            new ShopItem("camp_tower", "원목 캣타워", SLOT_CAMP, 450, "지출냥이 전용 2단 원목 캣타워"),
            new ShopItem("camp_fire", "모닥불", SLOT_CAMP, 500, "타닥타닥 타오르는 따뜻한 캠프파이어"),
            new ShopItem("camp_caravan", "미니 캠핑카", SLOT_CAMP, 600, "쉼터 배경에 세워두는 빈티지 캠핑카"),
            new ShopItem("hat_crown", "정상의 왕관", SLOT_HAT, 800, "전설의 지출냥이 황금 왕관")
    );

    /** Special cat dress-up items awarded directly when opening Reward Chests. */
    static final List<ShopItem> REWARD_DROPS = List.of(
            new ShopItem("hat_leaf", "새싹 잎사귀", SLOT_HAT, 0, "리워드 보상 · 머리 위 귀여운 초록 새싹"),
            new ShopItem("hat_ribbon", "핑크 리본", SLOT_HAT, 0, "리워드 보상 · 귀 옆의 사랑스러운 핑크 리본"),
            new ShopItem("scarf_flower", "노란 꽃목걸이", SLOT_SCARF, 0, "리워드 보상 · 들판의 데이지 꽃목걸이"),
            new ShopItem("hat_beret", "화가 베레모", SLOT_HAT, 0, "리워드 보상 · 감성 가득한 밤색 베레모"),
            new ShopItem("pack_sky", "하늘 미니배낭", SLOT_PACK, 0, "리워드 보상 · 구름처럼 가벼운 하늘 미니배낭")
    );

    /** ③ 황금 캡슐 뽑기(갓챠) 전용 한정 전설 코스튬 & 캠핑 랜드마크 (7종). */
    static final List<ShopItem> GACHA_DROPS = List.of(
            new ShopItem("hat_astro", "우주 헬멧", SLOT_HAT, 0, "전설 한정 · 은하수를 걷는 투명 우주 헬멧"),
            new ShopItem("scarf_cape", "마법사 망토", SLOT_SCARF, 0, "전설 한정 · 별빛이 깃든 보랏빛 마법 망토"),
            new ShopItem("pack_wings", "천사 날개", SLOT_PACK, 0, "전설 한정 · 살랑이는 순백의 천사 날개"),
            new ShopItem("hat_shades", "황금 선글라스", SLOT_HAT, 0, "전설 한정 · 쿨한 플렉스 방어 골드 선글라스"),
            new ShopItem("camp_onsen", "노천 온천", SLOT_CAMP, 0, "전설 랜드마크 · 김이 모락모락 피어오르는 숲속 온천"),
            new ShopItem("camp_balloon", "미니 열기구", SLOT_CAMP, 0, "전설 랜드마크 · 하늘로 두둥실 떠오르는 무지개 열기구"),
            new ShopItem("camp_fountain", "별빛 분수대", SLOT_CAMP, 0, "전설 랜드마크 · 은빛 물방울이 반짝이는 석조 분수대")
    );

    private SsmGameEngine() {}

    static void ensureSchema(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS player_profile ("
                + "player_id TEXT PRIMARY KEY NOT NULL,"
                + "level INTEGER NOT NULL DEFAULT 1,"
                + "total_xp INTEGER NOT NULL DEFAULT 0,"
                + "coin_balance INTEGER NOT NULL DEFAULT 0,"
                + "selected_world TEXT NOT NULL DEFAULT 'cheese_village',"
                + "updated_at INTEGER NOT NULL DEFAULT 0)");
        db.execSQL("CREATE TABLE IF NOT EXISTS reward_ledger ("
                + "reward_event_id TEXT PRIMARY KEY NOT NULL,"
                + "reward_type TEXT NOT NULL,"
                + "xp_amount INTEGER NOT NULL,"
                + "coin_amount INTEGER NOT NULL,"
                + "reward_period TEXT NOT NULL,"
                + "status TEXT NOT NULL DEFAULT 'granted',"
                + "created_at INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS game_inventory ("
                + "item_id TEXT PRIMARY KEY NOT NULL,"
                + "acquired_at INTEGER NOT NULL,"
                + "source TEXT NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS game_equipped ("
                + "slot TEXT PRIMARY KEY NOT NULL,"
                + "item_id TEXT NOT NULL,"
                + "equipped_at INTEGER NOT NULL)");
        ContentValues seed = new ContentValues();
        seed.put("player_id", PLAYER_ID);
        seed.put("level", 1);
        seed.put("total_xp", 0);
        seed.put("coin_balance", 0);
        seed.put("selected_world", WORLDS.get(0).id());
        seed.put("updated_at", System.currentTimeMillis());
        db.insertWithOnConflict("player_profile", null, seed, SQLiteDatabase.CONFLICT_IGNORE);
    }

    /** PRD 13.1: nextLevelXp = 100 + 50 * (level - 1) */
    static int xpForNextLevel(int level) {
        int safe = Math.max(1, level);
        return 100 + 50 * (safe - 1);
    }

    /** Pure multi-level-up calculation from cumulative total XP. */
    static int[] computeLevelProgress(int totalXp) {
        int remaining = Math.max(0, totalXp);
        int level = 1;
        while (remaining >= xpForNextLevel(level)) {
            remaining -= xpForNextLevel(level);
            level++;
        }
        return new int[]{level, remaining, xpForNextLevel(level)};
    }

    static WorldDef worldById(String id) {
        for (WorldDef world : WORLDS) {
            if (world.id().equals(id)) return world;
        }
        return WORLDS.get(0);
    }

    static ShopItem itemById(String id) {
        for (ShopItem item : SHOP) {
            if (item.id().equals(id)) return item;
        }
        for (ShopItem item : REWARD_DROPS) {
            if (item.id().equals(id)) return item;
        }
        for (ShopItem item : GACHA_DROPS) {
            if (item.id().equals(id)) return item;
        }
        return null;
    }

    static PlayerProfile loadProfile(Context context) {
        try (TransactionDb helper = new TransactionDb(context)) {
            SQLiteDatabase db = helper.getReadableDatabase();
            int totalXp = 0;
            int coins = 0;
            String world = WORLDS.get(0).id();
            try (Cursor c = db.rawQuery(
                    "SELECT total_xp, coin_balance, selected_world FROM player_profile WHERE player_id=?",
                    new String[]{PLAYER_ID})) {
                if (c.moveToFirst()) {
                    totalXp = c.getInt(0);
                    coins = c.getInt(1);
                    world = c.getString(2);
                }
            }
            int[] prog = computeLevelProgress(totalXp);
            Set<String> owned = new LinkedHashSet<>();
            try (Cursor c = db.rawQuery("SELECT item_id FROM game_inventory ORDER BY acquired_at ASC", null)) {
                while (c.moveToNext()) owned.add(c.getString(0));
            }
            Map<String, String> equipped = new LinkedHashMap<>();
            try (Cursor c = db.rawQuery("SELECT slot, item_id FROM game_equipped", null)) {
                while (c.moveToNext()) equipped.put(c.getString(0), c.getString(1));
            }
            WorldDef selected = worldById(world);
            if (selected.requiredLevel() > prog[0]) world = WORLDS.get(0).id();
            return new PlayerProfile(
                    prog[0], totalXp, prog[1], prog[2], coins, world,
                    equipped.getOrDefault(SLOT_HAT, ""),
                    equipped.getOrDefault(SLOT_SCARF, ""),
                    equipped.getOrDefault(SLOT_PACK, ""),
                    equipped.getOrDefault(SLOT_CAMP, ""),
                    owned
            );
        }
    }

    /** Idempotent atomic reward grant via reward_ledger PRIMARY KEY (PRD 12.4). */
    static GrantResult grantReward(Context context, String eventId, String rewardType,
                                   int xpAmount, int coinAmount, String period) {
        if (eventId == null || eventId.isBlank() || (xpAmount <= 0 && coinAmount <= 0)) {
            return new GrantResult(false, 0, 0, 1, 1, "");
        }
        synchronized (TransactionRepository.SYNC_LOCK) {
            try (TransactionDb helper = new TransactionDb(context)) {
                SQLiteDatabase db = helper.getWritableDatabase();
                ensureSchema(db);
                db.beginTransaction();
                try {
                    ContentValues row = new ContentValues();
                    row.put("reward_event_id", eventId);
                    row.put("reward_type", rewardType);
                    row.put("xp_amount", Math.max(0, xpAmount));
                    row.put("coin_amount", Math.max(0, coinAmount));
                    row.put("reward_period", period == null ? "" : period);
                    row.put("status", "granted");
                    row.put("created_at", System.currentTimeMillis());
                    long inserted = db.insertWithOnConflict("reward_ledger", null, row, SQLiteDatabase.CONFLICT_IGNORE);
                    if (inserted == -1L) {
                        db.setTransactionSuccessful();
                        return new GrantResult(false, 0, 0, 1, 1, "");
                    }

                    int oldXp = 0;
                    int oldCoins = 0;
                    try (Cursor c = db.rawQuery(
                            "SELECT total_xp, coin_balance FROM player_profile WHERE player_id=?",
                            new String[]{PLAYER_ID})) {
                        if (c.moveToFirst()) {
                            oldXp = c.getInt(0);
                            oldCoins = c.getInt(1);
                        }
                    }
                    int oldLevel = computeLevelProgress(oldXp)[0];
                    int newXp = oldXp + Math.max(0, xpAmount);
                    int newCoins = oldCoins + Math.max(0, coinAmount);
                    int newLevel = computeLevelProgress(newXp)[0];

                    ContentValues update = new ContentValues();
                    update.put("total_xp", newXp);
                    update.put("level", newLevel);
                    update.put("coin_balance", newCoins);
                    update.put("updated_at", System.currentTimeMillis());
                    db.update("player_profile", update, "player_id=?", new String[]{PLAYER_ID});

                    // Award the next unowned cute cat dress-up item directly from the reward chest!
                    String unlockedId = "";
                    Set<String> alreadyOwned = new LinkedHashSet<>();
                    try (Cursor c = db.rawQuery("SELECT item_id FROM game_inventory", null)) {
                        while (c.moveToNext()) alreadyOwned.add(c.getString(0));
                    }
                    for (ShopItem drop : REWARD_DROPS) {
                        if (!alreadyOwned.contains(drop.id())) {
                            ContentValues inv = new ContentValues();
                            inv.put("item_id", drop.id());
                            inv.put("acquired_at", System.currentTimeMillis());
                            inv.put("source", "reward_chest");
                            db.insertWithOnConflict("game_inventory", null, inv, SQLiteDatabase.CONFLICT_IGNORE);
                            unlockedId = drop.id();
                            break;
                        }
                    }

                    db.setTransactionSuccessful();
                    return new GrantResult(true, xpAmount, coinAmount, oldLevel, newLevel, unlockedId);
                } finally {
                    db.endTransaction();
                }
            }
        }
    }

    static boolean isRewardClaimed(Context context, String eventId) {
        try (TransactionDb helper = new TransactionDb(context)) {
            SQLiteDatabase db = helper.getReadableDatabase();
            try (Cursor c = db.rawQuery("SELECT 1 FROM reward_ledger WHERE reward_event_id=? LIMIT 1",
                    new String[]{eventId})) {
                return c.moveToFirst();
            }
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    /** Atomic coin spend for camp treats & daily saving wagers (never goes negative). */
    static boolean spendCoins(Context context, int amount) {
        if (context == null || amount <= 0) return false;
        synchronized (TransactionRepository.SYNC_LOCK) {
            try (TransactionDb helper = new TransactionDb(context)) {
                SQLiteDatabase db = helper.getWritableDatabase();
                ensureSchema(db);
                db.beginTransaction();
                try {
                    int coins = 0;
                    try (Cursor c = db.rawQuery("SELECT coin_balance FROM player_profile WHERE player_id=?",
                            new String[]{PLAYER_ID})) {
                        if (c.moveToFirst()) coins = c.getInt(0);
                    }
                    if (coins < amount) return false;
                    ContentValues prof = new ContentValues();
                    prof.put("coin_balance", coins - amount);
                    prof.put("updated_at", System.currentTimeMillis());
                    db.update("player_profile", prof, "player_id=?", new String[]{PLAYER_ID});
                    db.setTransactionSuccessful();
                    return true;
                } finally {
                    db.endTransaction();
                }
            }
        }
    }

    /** Atomic duplicate-safe item purchase (PRD 15). */
    static boolean purchaseItem(Context context, String itemId) {
        ShopItem item = itemById(itemId);
        if (item == null) return false;
        synchronized (TransactionRepository.SYNC_LOCK) {
            try (TransactionDb helper = new TransactionDb(context)) {
                SQLiteDatabase db = helper.getWritableDatabase();
                ensureSchema(db);
                db.beginTransaction();
                try {
                    try (Cursor c = db.rawQuery("SELECT 1 FROM game_inventory WHERE item_id=?", new String[]{itemId})) {
                        if (c.moveToFirst()) return false; // Already owned
                    }
                    int coins = 0;
                    try (Cursor c = db.rawQuery("SELECT coin_balance FROM player_profile WHERE player_id=?",
                            new String[]{PLAYER_ID})) {
                        if (c.moveToFirst()) coins = c.getInt(0);
                    }
                    if (coins < item.price()) return false;

                    long now = System.currentTimeMillis();
                    ContentValues inv = new ContentValues();
                    inv.put("item_id", itemId);
                    inv.put("acquired_at", now);
                    inv.put("source", "shop");
                    db.insertOrThrow("game_inventory", null, inv);

                    ContentValues prof = new ContentValues();
                    prof.put("coin_balance", coins - item.price());
                    prof.put("updated_at", now);
                    db.update("player_profile", prof, "player_id=?", new String[]{PLAYER_ID});

                    ContentValues eq = new ContentValues();
                    eq.put("slot", item.slot());
                    eq.put("item_id", itemId);
                    eq.put("equipped_at", now);
                    db.insertWithOnConflict("game_equipped", null, eq, SQLiteDatabase.CONFLICT_REPLACE);

                    db.setTransactionSuccessful();
                    return true;
                } finally {
                    db.endTransaction();
                }
            }
        }
    }

    /** ③ 황금 캡슐 뽑기로 획득한 한정 아이템을 인벤토리에 지급하고 즉시 장착. */
    static void grantGachaItem(Context context, String itemId, String slot) {
        if (context == null || itemId == null || itemId.isEmpty()) return;
        synchronized (TransactionRepository.SYNC_LOCK) {
            try (TransactionDb helper = new TransactionDb(context)) {
                SQLiteDatabase db = helper.getWritableDatabase();
                ensureSchema(db);
                long now = System.currentTimeMillis();
                ContentValues inv = new ContentValues();
                inv.put("item_id", itemId);
                inv.put("acquired_at", now);
                inv.put("source", "gacha");
                db.insertWithOnConflict("game_inventory", null, inv, SQLiteDatabase.CONFLICT_IGNORE);
                if (slot != null && !SLOT_CAMP.equals(slot)) {
                    ContentValues eq = new ContentValues();
                    eq.put("slot", slot);
                    eq.put("item_id", itemId);
                    eq.put("equipped_at", now);
                    db.insertWithOnConflict("game_equipped", null, eq, SQLiteDatabase.CONFLICT_REPLACE);
                }
            }
        }
    }

    static boolean equipItem(Context context, String itemId) {
        ShopItem item = itemById(itemId);
        if (item == null) return false;
        synchronized (TransactionRepository.SYNC_LOCK) {
            try (TransactionDb helper = new TransactionDb(context)) {
                SQLiteDatabase db = helper.getWritableDatabase();
                ensureSchema(db);
                try (Cursor c = db.rawQuery("SELECT 1 FROM game_inventory WHERE item_id=?", new String[]{itemId})) {
                    if (!c.moveToFirst()) return false;
                }
                ContentValues eq = new ContentValues();
                eq.put("slot", item.slot());
                eq.put("item_id", itemId);
                eq.put("equipped_at", System.currentTimeMillis());
                db.insertWithOnConflict("game_equipped", null, eq, SQLiteDatabase.CONFLICT_REPLACE);
                return true;
            }
        }
    }

    static void unequipSlot(Context context, String slot) {
        synchronized (TransactionRepository.SYNC_LOCK) {
            try (TransactionDb helper = new TransactionDb(context)) {
                SQLiteDatabase db = helper.getWritableDatabase();
                ensureSchema(db);
                db.delete("game_equipped", "slot=?", new String[]{slot});
            }
        }
    }

    static boolean selectWorld(Context context, String worldId) {
        WorldDef world = worldById(worldId);
        PlayerProfile profile = loadProfile(context);
        if (profile.level() < world.requiredLevel()) return false;
        synchronized (TransactionRepository.SYNC_LOCK) {
            try (TransactionDb helper = new TransactionDb(context)) {
                SQLiteDatabase db = helper.getWritableDatabase();
                ensureSchema(db);
                ContentValues v = new ContentValues();
                v.put("selected_world", world.id());
                v.put("updated_at", System.currentTimeMillis());
                db.update("player_profile", v, "player_id=?", new String[]{PLAYER_ID});
                return true;
            }
        }
    }

    /** Evaluates real daily/monthly missions from verified financial state (PRD 12.2 & 17). */
    static List<MissionStatus> evaluateMissions(Context context, LedgerSnapshot snapshot,
                                                TerrainEngine.TerrainProfile terrain, LocalDate today) {
        List<MissionStatus> list = new ArrayList<>();
        String dayKey = today.toString();
        String yesterdayKey = today.minusDays(1).toString();
        YearMonth month = snapshot.month;
        TerrainEngine.BudgetMetrics metrics = terrain.metrics();

        // 1. Daily review mission (claimable once per day when 0 unreviewed items & at least 1 recorded tx)
        String reviewEvent = "daily_review:" + dayKey;
        boolean reviewReady = snapshot.reviewCount == 0 && snapshot.count > 0;
        list.add(new MissionStatus(
                "review", "거래내역 검토 완료",
                snapshot.reviewCount == 0 ? "확인함이 깨끗해요! 오늘 보상 수령 가능"
                        : "확인함에 " + snapshot.reviewCount + "건이 기다리고 있어요",
                reviewEvent, 10, 5, reviewReady, isRewardClaimed(context, reviewEvent), false));

        // 2. Yesterday confirmed daily budget mission (PRD 12.2: confirmed after day ends)
        if (metrics.monthlyBudget() > 0 && today.getDayOfMonth() > 1 && month.equals(YearMonth.from(today))) {
            int yIdx = today.getDayOfMonth() - 2;
            long ySpend = yIdx >= 0 && yIdx < snapshot.days.length ? snapshot.days[yIdx] : 0L;
            boolean yUnder = ySpend <= metrics.dailyBaseline();
            boolean yZero = ySpend == 0L;
            String yEvent = "daily_budget:" + yesterdayKey;
            int xp = yZero ? 30 : 20;
            int coins = yZero ? 15 : 10;
            list.add(new MissionStatus(
                    "yesterday_budget",
                    yZero ? "어제 무지출 산행 달성" : "어제 일일 예산 달성",
                    yUnder ? "어제 소비 목표를 지켰어요! 상자를 열어보세요" : "어제 지출이 일일 기준 예산을 넘었어요",
                    yEvent, xp, coins, yUnder, isRewardClaimed(context, yEvent), false));
        }

        // 3. Today's estimated budget progress (estimated only until day ends!)
        boolean hasBudget = metrics.monthlyBudget() > 0;
        boolean todayOnTrack = hasBudget && metrics.todayExpense() <= metrics.dailyBaseline() && !metrics.monthlyOverBudget();
        list.add(new MissionStatus(
                "today_budget", "오늘의 예산 지키기 (예상)",
                !hasBudget ? "월 예산을 설정하면 오늘의 산행 보상이 열려요"
                        : (todayOnTrack ? "오늘 종료 시 확정 보상 +20 XP · +10 코인 예정"
                        : "일일 기준 예산을 초과했어요"),
                "daily_budget:" + dayKey, 20, 10, false, false, true));

        // 4. Monthly completed budget mission (for past months)
        if (month.isBefore(YearMonth.from(today)) && metrics.monthlyBudget() > 0) {
            boolean monthMet = !metrics.monthlyOverBudget() && snapshot.count > 0;
            String mEvent = "monthly_budget:" + month;
            list.add(new MissionStatus(
                    "month_budget", month.getMonthValue() + "월 예산 산행 완주",
                    monthMet ? "정상 도착! 월간 완주 보상을 받을 수 있어요" : "예산을 초과해 산행을 마쳤어요",
                    mEvent, 500, 250, monthMet, isRewardClaimed(context, mEvent), false));
        }
        return list;
    }

    static List<String> unlockedAchievements(PlayerProfile profile, LedgerSnapshot snapshot,
                                             TerrainEngine.TerrainProfile terrain) {
        List<String> badges = new ArrayList<>();
        if (snapshot.count > 0) badges.add("첫 발자국");
        if (profile.level() >= 2) badges.add("숲속 탐험가");
        if (!profile.ownedItems().isEmpty()) badges.add("멋쟁이 치즈냥");
        if (profile.ownedItems().contains("camp_tent") || profile.ownedItems().contains("camp_fire")) {
            badges.add("캠핑 마스터");
        }
        if (terrain.metrics().monthlyBudget() > 0 && !terrain.metrics().monthlyOverBudget()) {
            badges.add("절약하는 고양이");
        }
        if (profile.level() >= 10) badges.add("정상 정복냥");
        if (profile.level() >= 30) badges.add("전설의 치즈냥");
        return badges;
    }
}
