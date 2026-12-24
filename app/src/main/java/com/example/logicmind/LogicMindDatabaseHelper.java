package com.example.logicmind;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/** Local SQLite database storing player profile, game scores, and daily challenge history. */
final class LogicMindDatabaseHelper extends SQLiteOpenHelper {
    static final String DATABASE_NAME = "logicmind.db";
    static final int DATABASE_VERSION = 1;

    static final String TABLE_SCORES = "scores";
    static final String COL_SCORE_ID = "id";
    static final String COL_SCORE_PLAYER_NAME = "player_name";
    static final String COL_SCORE_VALUE = "score";
    static final String COL_SCORE_DIFFICULTY = "difficulty";
    static final String COL_SCORE_DATE = "date";
    static final String COL_SCORE_GAME_ID = "game_id";
    static final String COL_SCORE_CREATED_AT = "created_at";

    static final String TABLE_CHALLENGE_HISTORY = "challenge_history";
    static final String COL_CHALLENGE_DATE = "date";
    static final String COL_CHALLENGE_QUESTION = "question";
    static final String COL_CHALLENGE_SOLVED = "solved";
    static final String COL_CHALLENGE_COMPLETED_AT = "completed_at";

    static final String TABLE_PLAYER_PROFILE = "player_profile";
    static final String COL_PROFILE_ID = "id";
    static final String COL_PROFILE_NAME = "name";
    static final String COL_PROFILE_UPDATED_AT = "updated_at";

    private static volatile LogicMindDatabaseHelper instance;

    private LogicMindDatabaseHelper(Context context) {
        super(context.getApplicationContext(), DATABASE_NAME, null, DATABASE_VERSION);
    }

    static LogicMindDatabaseHelper getInstance(Context context) {
        if (instance == null) {
            synchronized (LogicMindDatabaseHelper.class) {
                if (instance == null) {
                    instance = new LogicMindDatabaseHelper(context);
                }
            }
        }
        return instance;
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_SCORES + " ("
                + COL_SCORE_ID + " TEXT PRIMARY KEY, "
                + COL_SCORE_PLAYER_NAME + " TEXT NOT NULL, "
                + COL_SCORE_VALUE + " INTEGER NOT NULL, "
                + COL_SCORE_DIFFICULTY + " INTEGER NOT NULL, "
                + COL_SCORE_DATE + " TEXT NOT NULL, "
                + COL_SCORE_GAME_ID + " TEXT NOT NULL, "
                + COL_SCORE_CREATED_AT + " INTEGER NOT NULL"
                + ")");

        db.execSQL("CREATE INDEX idx_scores_game_diff ON " + TABLE_SCORES
                + " (" + COL_SCORE_GAME_ID + ", " + COL_SCORE_DIFFICULTY + ", " + COL_SCORE_VALUE + " DESC)");

        db.execSQL("CREATE TABLE " + TABLE_CHALLENGE_HISTORY + " ("
                + COL_CHALLENGE_DATE + " TEXT PRIMARY KEY, "
                + COL_CHALLENGE_QUESTION + " TEXT NOT NULL, "
                + COL_CHALLENGE_SOLVED + " INTEGER NOT NULL, "
                + COL_CHALLENGE_COMPLETED_AT + " INTEGER NOT NULL"
                + ")");

        db.execSQL("CREATE TABLE " + TABLE_PLAYER_PROFILE + " ("
                + COL_PROFILE_ID + " INTEGER PRIMARY KEY CHECK (" + COL_PROFILE_ID + " = 1), "
                + COL_PROFILE_NAME + " TEXT NOT NULL, "
                + COL_PROFILE_UPDATED_AT + " INTEGER NOT NULL"
                + ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_SCORES);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_CHALLENGE_HISTORY);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_PLAYER_PROFILE);
        onCreate(db);
    }
}
