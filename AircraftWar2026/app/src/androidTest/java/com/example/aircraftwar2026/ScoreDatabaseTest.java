/*
 * ScoreDatabaseTest：设备上的 SQLite 测试
 * └─ savesSortsDeletesAndPersists()：独立测试库中验证保存、排序、删除和重开读取
 */
package com.example.aircraftwar2026;

import static org.junit.Assert.*;
import android.content.Context;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class ScoreDatabaseTest {
    @Test public void savesSortsDeletesAndPersists() {
        Context context = ApplicationProvider.getApplicationContext();
        String testName = "score_instrumentation_test.db";
        context.deleteDatabase(testName);
        try {
            long lowId;
            try (ScoreDatabase db = new ScoreDatabase(context, testName)) {
                lowId = db.save("测试甲", "easy", 10, 1000, 12);
                db.save("测试乙", "hard", 30, 2000, 20);
            }
            try (ScoreDatabase db = new ScoreDatabase(context, testName)) {
                List<ScoreRecord> sorted = db.list();
                assertEquals(2, sorted.size());
                assertEquals("测试乙", sorted.get(0).name);
                assertEquals(20, sorted.get(0).durationSeconds);
                assertTrue(db.delete(lowId));
            }
            try (ScoreDatabase db = new ScoreDatabase(context, testName)) {
                assertEquals(1, db.list().size());
                assertEquals(30, db.list().get(0).score);
            }
        } finally { context.deleteDatabase(testName); }
    }
}
