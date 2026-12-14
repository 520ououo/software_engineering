/*
 * ScoreDao：本地成绩操作接口
 * ├─ save()：保存玩家、难度、分数、时间与时长
 * ├─ list()：获取成绩列表
 * └─ delete()：按记录 ID 删除；由 ScoreDatabase 实现
 */
package com.example.aircraftwar2026;

import java.util.List;

/** 本地成绩存取契约；ScoreDatabase 提供 SQLite 实现，供游戏和排行榜调用。 */
interface ScoreDao {
    long save(String name, String difficulty, int score, long playedAt, long durationSeconds);
    List<ScoreRecord> list();
    boolean delete(long id);
}
