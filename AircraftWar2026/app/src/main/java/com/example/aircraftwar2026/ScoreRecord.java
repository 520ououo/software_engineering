/*
 * ScoreRecord：一条本地成绩
 * ├─ 字段：ID、姓名、难度、分数、时间和时长
 * └─ 构造函数：由 ScoreDatabase 查询后创建，供排行榜显示
 */
package com.example.aircraftwar2026;

/** 一条本地成绩的数据对象，由 ScoreDatabase 创建并交给排行榜页面显示。 */
final class ScoreRecord {
    final long id, playedAt, durationSeconds;
    final String name, difficulty;
    final int score;
    ScoreRecord(long id, String name, String difficulty, int score, long playedAt, long durationSeconds) {
        this.id = id; this.name = name; this.difficulty = difficulty;
        this.score = score; this.playedAt = playedAt; this.durationSeconds = durationSeconds;
    }
}
