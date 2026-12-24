package com.example.logicmind;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

/** Shared local player identity stored in the SQLite database. */
final class PlayerProfile {
    private static final String LEGACY_PREFERENCES = "logicmind_profile";
    private static final String LEGACY_PLAYER_NAME = "player_name";
    private static final String MIGRATED_KEY = "migrated_to_sqlite";

    private PlayerProfile() { }

    static String getName(Context context) {
        migrateLegacyIfNeeded(context);
        SQLiteDatabase db = LogicMindDatabaseHelper.getInstance(context).getReadableDatabase();
        try (Cursor cursor = db.query(
                LogicMindDatabaseHelper.TABLE_PLAYER_PROFILE,
                new String[]{LogicMindDatabaseHelper.COL_PROFILE_NAME},
                LogicMindDatabaseHelper.COL_PROFILE_ID + " = 1",
                null, null, null, null, "1")) {
            if (cursor.moveToFirst()) {
                return cursor.getString(0).trim();
            }
        }
        return "";
    }

    static void saveName(Context context, String name) {
        ContentValues values = new ContentValues();
        values.put(LogicMindDatabaseHelper.COL_PROFILE_ID, 1);
        values.put(LogicMindDatabaseHelper.COL_PROFILE_NAME, name.trim());
        values.put(LogicMindDatabaseHelper.COL_PROFILE_UPDATED_AT, System.currentTimeMillis());
        LogicMindDatabaseHelper.getInstance(context).getWritableDatabase().insertWithOnConflict(
                LogicMindDatabaseHelper.TABLE_PLAYER_PROFILE,
                null,
                values,
                SQLiteDatabase.CONFLICT_REPLACE);
    }

    private static void migrateLegacyIfNeeded(Context context) {
        SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences(LEGACY_PREFERENCES, Context.MODE_PRIVATE);
        if (prefs.getBoolean(MIGRATED_KEY, false)) return;

        String legacyName = prefs.getString(LEGACY_PLAYER_NAME, "").trim();
        if (!legacyName.isEmpty()) {
            saveName(context, legacyName);
        }
        prefs.edit().remove(LEGACY_PLAYER_NAME).putBoolean(MIGRATED_KEY, true).apply();
    }
}
