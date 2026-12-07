package com.example.aircraftwar2026;

import java.util.List;

interface ScoreDao {
    long save(String name, String difficulty, int score, long playedAt, long durationSeconds);
    List<ScoreRecord> list();
    boolean delete(long id);
}
