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
import androidx.appcompat.app.AlertDialog;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class GameActivity extends AppCompatActivity {
    private GameAudio audio;
    private MatchClient match;
    private GameView gameView;
    private boolean matchFinished;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String difficulty = getIntent().getStringExtra("difficulty");
        String playerName = getIntent().getStringExtra("player_name");
        if (playerName == null || playerName.trim().isEmpty()) playerName = "玩家";
        final String resultName = playerName;
        final String resultDifficulty = "easy".equals(difficulty) || "hard".equals(difficulty) ? difficulty : "normal";
        final long startedAt = SystemClock.elapsedRealtime();
        final String serverHost = getIntent().getStringExtra("server_host");
        audio = new GameAudio(getApplicationContext(), getIntent().getBooleanExtra("music", true));
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        gameView = new GameView(this, difficulty, audio, score -> {
            if (!isFinishing() && !isDestroyed()) {
                try (ScoreDatabase database = new ScoreDatabase(this)) {
                    database.save(resultName, resultDifficulty, score, System.currentTimeMillis(), (SystemClock.elapsedRealtime() - startedAt) / 1000);
                    Toast.makeText(this, "游戏结束，得分：" + score, Toast.LENGTH_LONG).show();
                } catch (SQLiteException e) {
                    Toast.makeText(this, "成绩保存失败，得分：" + score, Toast.LENGTH_LONG).show();
                }
                audio.gameOver();
                if (match != null) {
                    match.send("DEAD " + score);
                    CloudRanks.upload(serverHost, resultName, score);
                    Toast.makeText(this, "等待对手结束", Toast.LENGTH_LONG).show();
                } else handler.postDelayed(() -> {
                    startActivity(new Intent(this, LeaderboardActivity.class)); finish();
                }, 1200);
            }
        });
        if (serverHost != null) {
            match = new MatchClient(this::onMatchMessage);
            gameView.configureMatch(score -> match.send("SCORE " + score));
            match.connect(serverHost);
        }
        root.addView(gameView);
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return windowInsets;
        });
        setContentView(root);
    }
    private void onMatchMessage(String message) {
        if (isFinishing() || isDestroyed()) return;
        String[] p = message.split(" ");
        if ("START".equals(p[0])) { gameView.startMatch(); Toast.makeText(this, "配对成功，开始对战", Toast.LENGTH_SHORT).show(); }
        else if (("OPPONENT".equals(p[0]) || "OPPONENT_DEAD".equals(p[0])) && p.length == 2) {
            try { gameView.setOpponentScore(Integer.parseInt(p[1])); } catch (NumberFormatException ignored) { }
            if ("OPPONENT_DEAD".equals(p[0])) Toast.makeText(this, "对手已结束，继续游戏", Toast.LENGTH_SHORT).show();
        } else if ("RESULT".equals(p[0]) && p.length == 3 && !matchFinished) {
            matchFinished = true;
            int mine, rival; try { mine = Integer.parseInt(p[1]); rival = Integer.parseInt(p[2]); } catch (NumberFormatException e) { return; }
            String outcome = mine > rival ? "你获胜" : mine < rival ? "对手获胜" : "平局";
            new AlertDialog.Builder(this).setTitle("对战结束 · " + outcome).setMessage("你的分数：" + mine + "\n对手分数：" + rival)
                    .setCancelable(false).setPositiveButton("返回", (d,w) -> finish()).show();
        } else if ("DISCONNECTED".equals(p[0]) && !matchFinished) {
            matchFinished = true;
            gameView.stopMatch();
            audio.pause();
            new AlertDialog.Builder(this).setTitle("连接已断开").setMessage("对手或服务端已断开，对战结束。")
                    .setCancelable(false).setPositiveButton("返回", (d,w) -> finish()).show();
        }
    }
    @Override protected void onResume() { super.onResume(); audio.resume(); }
    @Override protected void onPause() { audio.pause(); super.onPause(); }
    @Override protected void onDestroy() { if (match != null) match.close(); handler.removeCallbacksAndMessages(null); audio.release(); super.onDestroy(); }
}
