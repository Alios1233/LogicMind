package com.example.logicmind;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** Persists local game scores in the SQLite database. */
final class ScoreRepository {
    static final String GAME_SLIDING_PUZZLE = "sliding_puzzle";
    static final String GAME_DAILY_CHALLENGE = "daily_challenge";
    private static final String LEGACY_PREFS = "logicmind_scores";
    private static final String LEGACY_SCORES = "scores";
    private static final String MIGRATED_KEY = "migrated_to_sqlite";

    private final LogicMindDatabaseHelper dbHelper;

    ScoreRepository(Context context) {
        this.dbHelper = LogicMindDatabaseHelper.getInstance(context);
        migrateLegacyPreferencesIfNeeded(context.getApplicationContext());
    }

    void save(String playerName, int score, int difficulty, String gameId) {
        String date = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(new Date());
        ContentValues values = new ContentValues();
        values.put(LogicMindDatabaseHelper.COL_SCORE_ID, UUID.randomUUID().toString());
        values.put(LogicMindDatabaseHelper.COL_SCORE_PLAYER_NAME, playerName);
        values.put(LogicMindDatabaseHelper.COL_SCORE_VALUE, score);
        values.put(LogicMindDatabaseHelper.COL_SCORE_DIFFICULTY, difficulty);
        values.put(LogicMindDatabaseHelper.COL_SCORE_DATE, date);
        values.put(LogicMindDatabaseHelper.COL_SCORE_GAME_ID, gameId);
        values.put(LogicMindDatabaseHelper.COL_SCORE_CREATED_AT, System.currentTimeMillis());
        dbHelper.getWritableDatabase().insert(LogicMindDatabaseHelper.TABLE_SCORES, null, values);
    }

    List<Entry> getEntries() {
        return getEntries(null, -1, false, 0);
    }

    List<Entry> getEntries(String gameId, int difficulty, boolean sortByDate, int limit) {
        List<Entry> entries = new ArrayList<>();
        StringBuilder selection = new StringBuilder();
        List<String> args = new ArrayList<>();

        if (gameId != null) {
            selection.append(LogicMindDatabaseHelper.COL_SCORE_GAME_ID).append(" = ?");
            args.add(gameId);
        }
        if (difficulty >= 0) {
            if (selection.length() > 0) selection.append(" AND ");
            selection.append(LogicMindDatabaseHelper.COL_SCORE_DIFFICULTY).append(" = ?");
            args.add(String.valueOf(difficulty));
        }

        String orderBy = sortByDate
                ? LogicMindDatabaseHelper.COL_SCORE_DATE + " DESC, " + LogicMindDatabaseHelper.COL_SCORE_CREATED_AT + " DESC"
                : LogicMindDatabaseHelper.COL_SCORE_VALUE + " DESC, " + LogicMindDatabaseHelper.COL_SCORE_CREATED_AT + " DESC";
        String limitClause = limit > 0 ? String.valueOf(limit) : null;

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor cursor = db.query(
                LogicMindDatabaseHelper.TABLE_SCORES,
                new String[]{
                        LogicMindDatabaseHelper.COL_SCORE_ID,
                        LogicMindDatabaseHelper.COL_SCORE_PLAYER_NAME,
                        LogicMindDatabaseHelper.COL_SCORE_VALUE,
                        LogicMindDatabaseHelper.COL_SCORE_DIFFICULTY,
                        LogicMindDatabaseHelper.COL_SCORE_DATE,
                        LogicMindDatabaseHelper.COL_SCORE_GAME_ID
                },
                selection.length() > 0 ? selection.toString() : null,
                args.isEmpty() ? null : args.toArray(new String[0]),
                null,
                null,
                orderBy,
                limitClause)) {
            while (cursor.moveToNext()) {
                entries.add(new Entry(
                        cursor.getString(0),
                        cursor.getString(1),
                        cursor.getInt(2),
                        cursor.getInt(3),
                        cursor.getString(4),
                        cursor.getString(5)));
            }
        }
        return entries;
    }

    void delete(String id) {
        dbHelper.getWritableDatabase().delete(
                LogicMindDatabaseHelper.TABLE_SCORES,
                LogicMindDatabaseHelper.COL_SCORE_ID + " = ?",
                new String[]{id});
    }

    private void migrateLegacyPreferencesIfNeeded(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(LEGACY_PREFS, Context.MODE_PRIVATE);
        if (prefs.getBoolean(MIGRATED_KEY, false)) return;

        String raw = prefs.getString(LEGACY_SCORES, null);
        if (raw != null && !raw.isEmpty()) {
            SQLiteDatabase db = dbHelper.getWritableDatabase();
            db.beginTransaction();
            try {
                JSONArray array = new JSONArray(raw);
                long now = System.currentTimeMillis();
                for (int i = 0; i < array.length(); i++) {
                    JSONObject item = array.getJSONObject(i);
                    ContentValues values = new ContentValues();
                    values.put(LogicMindDatabaseHelper.COL_SCORE_ID,
                            item.optString("id", UUID.randomUUID().toString()));
                    values.put(LogicMindDatabaseHelper.COL_SCORE_PLAYER_NAME,
                            item.optString("name", "Joueur"));
                    values.put(LogicMindDatabaseHelper.COL_SCORE_VALUE, item.optInt("score"));
                    values.put(LogicMindDatabaseHelper.COL_SCORE_DIFFICULTY, item.optInt("difficulty"));
                    values.put(LogicMindDatabaseHelper.COL_SCORE_DATE, item.optString("date", ""));
                    values.put(LogicMindDatabaseHelper.COL_SCORE_GAME_ID,
                            item.optString("game_id", GAME_SLIDING_PUZZLE));
                    values.put(LogicMindDatabaseHelper.COL_SCORE_CREATED_AT, now - i);
                    db.insertWithOnConflict(LogicMindDatabaseHelper.TABLE_SCORES, null, values,
                            SQLiteDatabase.CONFLICT_IGNORE);
                }
                db.setTransactionSuccessful();
            } catch (JSONException ignored) {
                // Ignore malformed legacy data during one-time migration.
            } finally {
                db.endTransaction();
            }
        }
        prefs.edit().remove(LEGACY_SCORES).putBoolean(MIGRATED_KEY, true).apply();
    }

    static final class Entry {
        final String id;
        final String name;
        final int score;
        final int difficulty;
        final String date;
        final String gameId;

        Entry(String id, String name, int score, int difficulty, String date, String gameId) {
            this.id = id;
            this.name = name;
            this.score = score;
            this.difficulty = difficulty;
            this.date = date;
            this.gameId = gameId;
        }
    }
}
