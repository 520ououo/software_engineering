package com.example.aircraftwar2026;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.util.ArrayList;
import java.util.List;

final class ScoreDatabase extends SQLiteOpenHelper implements ScoreDao {
    ScoreDatabase(Context context) { this(context, "scores.db"); }
    ScoreDatabase(Context context, String databaseName) { super(context.getApplicationContext(), databaseName, null, 1); }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE scores (_id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, difficulty TEXT NOT NULL, score INTEGER NOT NULL, played_at INTEGER NOT NULL, duration_seconds INTEGER NOT NULL)");
    }
    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) { }

    @Override public long save(String name, String difficulty, int score, long playedAt, long durationSeconds) {
        ContentValues values = new ContentValues();
        values.put("name", name); values.put("difficulty", difficulty);
        values.put("score", score); values.put("played_at", playedAt); values.put("duration_seconds", durationSeconds);
        return getWritableDatabase().insertOrThrow("scores", null, values);
    }
    @Override public List<ScoreRecord> list() {
        List<ScoreRecord> records = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query("scores", new String[]{"_id", "name", "difficulty", "score", "played_at", "duration_seconds"}, null, null, null, null, "score DESC, played_at ASC, _id ASC")) {
            while (cursor.moveToNext()) records.add(new ScoreRecord(cursor.getLong(0), cursor.getString(1), cursor.getString(2), cursor.getInt(3), cursor.getLong(4), cursor.getLong(5)));
        }
        return records;
    }
    @Override public boolean delete(long id) {
        return getWritableDatabase().delete("scores", "_id = ?", new String[]{Long.toString(id)}) > 0;
    }
}
