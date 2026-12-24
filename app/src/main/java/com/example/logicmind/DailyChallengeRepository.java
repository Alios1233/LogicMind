package com.example.logicmind;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.Normalizer;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/** Stores the daily puzzle, reminder preference, and SQLite-backed challenge history. */
final class DailyChallengeRepository {
    private static final String PREFS = "logicmind_daily_challenge";
    private static final String LEGACY_HISTORY = "history";
    private static final String REMINDER = "reminder_enabled";
    private static final String MIGRATED_KEY = "migrated_to_sqlite";
    private static final Challenge[] CHALLENGES = {
            new Challenge("Qu'est-ce qui a des touches mais n'ouvre aucune porte ?", "piano"),
            new Challenge("Plus on m'enl\u00e8ve, plus je deviens grand. Qui suis-je ?", "trou"),
            new Challenge("Je peux faire le tour du monde en restant dans un coin. Qui suis-je ?", "timbre"),
            new Challenge("Quel mois de l'ann\u00e9e a 28 jours ?", "tous"),
            new Challenge("Je suis plein de trous, mais je retiens l'eau. Qui suis-je ?", "eponge"),
            new Challenge("Qu'est-ce qui monte et descend sans bouger ?", "escalier"),
            new Challenge("J'ai des villes sans maisons et des rivi\u00e8res sans eau. Qui suis-je ?", "carte")
    };

    private final SharedPreferences preferences;
    private final LogicMindDatabaseHelper dbHelper;

    DailyChallengeRepository(Context context) {
        Context appContext = context.getApplicationContext();
        preferences = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        dbHelper = LogicMindDatabaseHelper.getInstance(appContext);
        migrateLegacyHistoryIfNeeded();
    }

    Challenge getTodayChallenge() {
        return getChallenge(getTodayKey());
    }

    Challenge getChallenge(String dateKey) {
        return CHALLENGES[Math.floorMod(dateKey.hashCode(), CHALLENGES.length)];
    }

    String getTodayKey() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Calendar.getInstance().getTime());
    }

    boolean isCorrectAnswer(String answer) {
        return isCorrectAnswer(answer, getTodayKey());
    }

    boolean isCorrectAnswer(String answer, String dateKey) {
        return normalize(answer).equals(normalize(getChallenge(dateKey).answer));
    }

    boolean isTodayCompleted() {
        return isDateCompleted(getTodayKey());
    }

    boolean isDateCompleted(String dateKey) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor cursor = db.query(
                LogicMindDatabaseHelper.TABLE_CHALLENGE_HISTORY,
                new String[]{LogicMindDatabaseHelper.COL_CHALLENGE_DATE},
                LogicMindDatabaseHelper.COL_CHALLENGE_DATE + " = ?",
                new String[]{dateKey},
                null, null, null, "1")) {
            return cursor.moveToFirst();
        }
    }

    boolean didSolveToday() {
        return didSolveDate(getTodayKey());
    }

    boolean didSolveDate(String dateKey) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor cursor = db.query(
                LogicMindDatabaseHelper.TABLE_CHALLENGE_HISTORY,
                new String[]{LogicMindDatabaseHelper.COL_CHALLENGE_SOLVED},
                LogicMindDatabaseHelper.COL_CHALLENGE_DATE + " = ?",
                new String[]{dateKey},
                null, null, null, "1")) {
            return cursor.moveToFirst() && cursor.getInt(0) == 1;
        }
    }

    void saveTodayCompletion(boolean solved) {
        saveCompletion(getTodayKey(), solved);
    }

    void saveCompletion(String date, boolean solved) {
        ContentValues values = new ContentValues();
        values.put(LogicMindDatabaseHelper.COL_CHALLENGE_DATE, date);
        values.put(LogicMindDatabaseHelper.COL_CHALLENGE_QUESTION, getChallenge(date).question);
        values.put(LogicMindDatabaseHelper.COL_CHALLENGE_SOLVED, solved ? 1 : 0);
        values.put(LogicMindDatabaseHelper.COL_CHALLENGE_COMPLETED_AT, System.currentTimeMillis());
        dbHelper.getWritableDatabase().insertWithOnConflict(
                LogicMindDatabaseHelper.TABLE_CHALLENGE_HISTORY,
                null,
                values,
                SQLiteDatabase.CONFLICT_REPLACE);
    }

    List<HistoryEntry> getHistory() {
        List<HistoryEntry> entries = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor cursor = db.query(
                LogicMindDatabaseHelper.TABLE_CHALLENGE_HISTORY,
                new String[]{
                        LogicMindDatabaseHelper.COL_CHALLENGE_DATE,
                        LogicMindDatabaseHelper.COL_CHALLENGE_QUESTION,
                        LogicMindDatabaseHelper.COL_CHALLENGE_SOLVED
                },
                null, null, null, null,
                LogicMindDatabaseHelper.COL_CHALLENGE_COMPLETED_AT + " DESC, "
                        + LogicMindDatabaseHelper.COL_CHALLENGE_DATE + " DESC")) {
            while (cursor.moveToNext()) {
                entries.add(new HistoryEntry(
                        cursor.getString(0),
                        cursor.getString(1),
                        cursor.getInt(2) == 1));
            }
        }
        return entries;
    }

    boolean isReminderEnabled() {
        return preferences.getBoolean(REMINDER, false);
    }

    void setReminderEnabled(Context context, boolean enabled) {
        preferences.edit().putBoolean(REMINDER, enabled).apply();
        Intent intent = new Intent(context, ReminderReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(context, 1001, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarms == null) return;
        if (!enabled) {
            alarms.cancel(pendingIntent);
            return;
        }
        Calendar nextReminder = Calendar.getInstance();
        nextReminder.set(Calendar.HOUR_OF_DAY, 20);
        nextReminder.set(Calendar.MINUTE, 0);
        nextReminder.set(Calendar.SECOND, 0);
        nextReminder.set(Calendar.MILLISECOND, 0);
        if (nextReminder.getTimeInMillis() <= System.currentTimeMillis()) {
            nextReminder.add(Calendar.DAY_OF_YEAR, 1);
        }
        alarms.setInexactRepeating(AlarmManager.RTC_WAKEUP, nextReminder.getTimeInMillis(),
                AlarmManager.INTERVAL_DAY, pendingIntent);
    }

    static String normalize(String text) {
        String plain = Normalizer.normalize(text.trim().toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return plain.replaceAll("[^a-z0-9]", "");
    }

    private void migrateLegacyHistoryIfNeeded() {
        if (preferences.getBoolean(MIGRATED_KEY, false)) return;

        String rawHistory = preferences.getString(LEGACY_HISTORY, null);
        if (rawHistory != null && !rawHistory.isEmpty()) {
            SQLiteDatabase db = dbHelper.getWritableDatabase();
            db.beginTransaction();
            try {
                JSONArray array = new JSONArray(rawHistory);
                long now = System.currentTimeMillis();
                for (int i = 0; i < array.length(); i++) {
                    JSONObject item = array.getJSONObject(i);
                    String date = item.optString("date", "");
                    if (date.isEmpty()) continue;
                    ContentValues values = new ContentValues();
                    values.put(LogicMindDatabaseHelper.COL_CHALLENGE_DATE, date);
                    values.put(LogicMindDatabaseHelper.COL_CHALLENGE_QUESTION,
                            item.optString("question", getChallenge(date).question));
                    values.put(LogicMindDatabaseHelper.COL_CHALLENGE_SOLVED,
                            item.optBoolean("solved", false) ? 1 : 0);
                    values.put(LogicMindDatabaseHelper.COL_CHALLENGE_COMPLETED_AT, now + i);
                    db.insertWithOnConflict(LogicMindDatabaseHelper.TABLE_CHALLENGE_HISTORY, null, values,
                            SQLiteDatabase.CONFLICT_REPLACE);
                }
                db.setTransactionSuccessful();
            } catch (JSONException ignored) {
                // Ignore malformed legacy data during one-time migration.
            } finally {
                db.endTransaction();
            }
        }
        preferences.edit().remove(LEGACY_HISTORY).putBoolean(MIGRATED_KEY, true).apply();
    }

    static final class Challenge {
        final String question;
        final String answer;

        Challenge(String question, String answer) {
            this.question = question;
            this.answer = answer;
        }
    }

    static final class HistoryEntry {
        final String date;
        final String question;
        final boolean solved;

        HistoryEntry(String date, String question, boolean solved) {
            this.date = date;
            this.question = question;
            this.solved = solved;
        }
    }
}
