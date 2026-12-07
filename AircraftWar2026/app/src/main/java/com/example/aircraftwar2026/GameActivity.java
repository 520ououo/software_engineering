package com.example.aircraftwar2026;

import android.graphics.Color;
import android.content.Intent;
import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.widget.FrameLayout;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class GameActivity extends AppCompatActivity {
    private GameAudio audio;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String difficulty = getIntent().getStringExtra("difficulty");
        String playerName = getIntent().getStringExtra("player_name");
        if (playerName == null || playerName.trim().isEmpty()) playerName = "玩家";
        final String resultName = playerName;
        final String resultDifficulty = "easy".equals(difficulty) || "hard".equals(difficulty) ? difficulty : "normal";
        final long startedAt = SystemClock.elapsedRealtime();
        audio = new GameAudio(getApplicationContext(), getIntent().getBooleanExtra("music", true));
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        root.addView(new GameView(this, difficulty, audio, score -> {
            if (!isFinishing() && !isDestroyed()) {
                try (ScoreDatabase database = new ScoreDatabase(this)) {
                    database.save(resultName, resultDifficulty, score, System.currentTimeMillis(), (SystemClock.elapsedRealtime() - startedAt) / 1000);
                    Toast.makeText(this, "游戏结束，得分：" + score, Toast.LENGTH_LONG).show();
                } catch (SQLiteException e) {
                    Toast.makeText(this, "成绩保存失败，得分：" + score, Toast.LENGTH_LONG).show();
                }
                audio.gameOver();
                handler.postDelayed(() -> {
                    startActivity(new Intent(this, LeaderboardActivity.class));
                    finish();
                }, 1200);
            }
        }));
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return windowInsets;
        });
        setContentView(root);
    }
    @Override protected void onResume() { super.onResume(); audio.resume(); }
    @Override protected void onPause() { audio.pause(); super.onPause(); }
    @Override protected void onDestroy() { handler.removeCallbacksAndMessages(null); audio.release(); super.onDestroy(); }
}
