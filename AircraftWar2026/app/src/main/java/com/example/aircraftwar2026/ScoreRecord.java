package com.example.aircraftwar2026;

final class ScoreRecord {
    final long id, playedAt, durationSeconds;
    final String name, difficulty;
    final int score;
    ScoreRecord(long id, String name, String difficulty, int score, long playedAt, long durationSeconds) {
        this.id = id; this.name = name; this.difficulty = difficulty;
        this.score = score; this.playedAt = playedAt; this.durationSeconds = durationSeconds;
    }
}
