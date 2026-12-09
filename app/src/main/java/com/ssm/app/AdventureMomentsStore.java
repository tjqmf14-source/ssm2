package com.ssm.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Separate game-only store. Stable reward IDs make collection retry-safe across both databases. */
final class AdventureMomentsStore extends SQLiteOpenHelper {
    static final String DATABASE = "ssm_adventure.db";
    private final Context context;

    AdventureMomentsStore(Context context) {
        super(context.getApplicationContext(), DATABASE, null, 1);
        this.context = context.getApplicationContext();
    }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE moments (id TEXT PRIMARY KEY, story TEXT NOT NULL, claimed INTEGER NOT NULL DEFAULT 0, created_at INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE relics (id TEXT PRIMARY KEY)");
        db.execSQL("CREATE TABLE meta (key TEXT PRIMARY KEY, value INTEGER NOT NULL)");
    }

    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {}

    void markAway(long nowMs) {
        synchronized (TransactionRepository.SYNC_LOCK) {
            SQLiteDatabase db = getWritableDatabase();
            ContentValues v = new ContentValues();
            v.put("key", "away"); v.put("value", nowMs);
            db.insertWithOnConflict("meta", null, v, SQLiteDatabase.CONFLICT_REPLACE);
        }
    }

    OfflineStoryEngine.Story onReturn(long nowMs, int capMinutes, String actor, String world) {
        synchronized (TransactionRepository.SYNC_LOCK) {
            SQLiteDatabase db = getWritableDatabase();
            db.beginTransaction();
            try {
                OfflineStoryEngine.Story pending = pending();
                long away = 0;
                try (Cursor c = db.rawQuery("SELECT value FROM meta WHERE key='away'", null)) {
                    if (c.moveToFirst()) away = c.getLong(0);
                }
                if (pending == null) {
                    int collected = 0;
                    try (Cursor c = db.rawQuery("SELECT COUNT(*) FROM moments WHERE claimed=1", null)) {
                        if (c.moveToFirst()) collected = c.getInt(0);
                    }
                    pending = OfflineStoryEngine.generate(away, nowMs, capMinutes, actor, world, collected);
                    if (pending != null) {
                        ContentValues v = new ContentValues();
                        v.put("id", pending.id()); v.put("story", encode(pending)); v.put("created_at", nowMs);
                        db.insertOrThrow("moments", null, v);
                    }
                }
                db.delete("meta", "key='away'", null);
                db.setTransactionSuccessful();
                return pending;
            } finally { db.endTransaction(); }
        }
    }

    OfflineStoryEngine.Story pending() {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT story FROM moments WHERE claimed=0 ORDER BY created_at LIMIT 1", null)) {
            return c.moveToFirst() ? decode(c.getString(0)) : null;
        }
    }

    List<OfflineStoryEngine.Story> history() {
        List<OfflineStoryEngine.Story> out = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT story FROM moments WHERE claimed=1 ORDER BY created_at DESC LIMIT 20", null)) {
            while (c.moveToNext()) out.add(decode(c.getString(0)));
        }
        return out;
    }

    boolean unlocked(String id) {
        RelicCircuitEngine.Relic relic = RelicCircuitEngine.find(id);
        if (relic == null) return false;
        if (relic.starter()) return true;
        try (Cursor c = getReadableDatabase().rawQuery("SELECT id FROM relics WHERE id=?", new String[]{id})) {
            return c.moveToFirst();
        }
    }

    boolean collect(String id) {
        synchronized (TransactionRepository.SYNC_LOCK) {
            SQLiteDatabase db = getWritableDatabase();
            OfflineStoryEngine.Story story;
            try (Cursor c = db.rawQuery("SELECT story FROM moments WHERE id=? AND claimed=0", new String[]{id})) {
                if (!c.moveToFirst()) return false;
                story = decode(c.getString(0));
            }
            // No transaction in this DB while granting against the existing game reward ledger.
            SsmGameEngine.GrantResult result = SsmGameEngine.grantReward(context, story.id(), "offline_story",
                    story.xp(), story.coins(), java.time.LocalDate.now().toString());
            if (!result.granted() && !SsmGameEngine.isRewardClaimed(context, story.id())) return false;
            db.beginTransaction();
            try {
                ContentValues v = new ContentValues(); v.put("claimed", 1);
                db.update("moments", v, "id=? AND claimed=0", new String[]{id});
                if (!story.relicId().isEmpty()) {
                    ContentValues relic = new ContentValues(); relic.put("id", story.relicId());
                    db.insertWithOnConflict("relics", null, relic, SQLiteDatabase.CONFLICT_IGNORE);
                }
                db.setTransactionSuccessful();
            } finally { db.endTransaction(); }
            return true;
        }
    }

    private static String encode(OfflineStoryEngine.Story s) {
        try {
            JSONArray scenes = new JSONArray();
            for (var scene : s.scenes()) scenes.put(new JSONObject().put("title", scene.title()).put("body", scene.body()).put("item", scene.item()));
            return new JSONObject().put("id", s.id()).put("start", s.startMs()).put("end", s.endMs())
                    .put("minutes", s.minutes()).put("actor", s.actor()).put("world", s.world()).put("scenes", scenes)
                    .put("coins", s.coins()).put("xp", s.xp()).put("relic", s.relicId()).toString();
        } catch (JSONException e) { throw new IllegalStateException(e); }
    }

    private static OfflineStoryEngine.Story decode(String json) {
        try {
            JSONObject o = new JSONObject(json);
            List<OfflineStoryEngine.Scene> scenes = new ArrayList<>();
            JSONArray a = o.getJSONArray("scenes");
            for (int i = 0; i < a.length(); i++) {
                JSONObject s = a.getJSONObject(i);
                scenes.add(new OfflineStoryEngine.Scene(s.getString("title"), s.getString("body"), s.getString("item")));
            }
            return new OfflineStoryEngine.Story(o.getString("id"), o.getLong("start"), o.getLong("end"), o.getInt("minutes"),
                    o.getString("actor"), o.getString("world"), List.copyOf(scenes), o.getInt("coins"), o.getInt("xp"), o.getString("relic"));
        } catch (JSONException e) { throw new IllegalStateException(e); }
    }
}
