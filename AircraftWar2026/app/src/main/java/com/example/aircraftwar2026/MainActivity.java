/*
 * MainActivity：开始页面
 * ├─ onCreate()：加载布局、恢复姓名和服务器地址
 * │  ├─ 难度按钮：进入单机游戏
 * │  ├─ 本地排行榜按钮：打开 LeaderboardActivity
 * │  └─ 联机/云榜按钮：使用服务器地址发起操作
 * └─ startGame()：整理姓名、难度、声音和地址，启动 GameActivity
 */
package com.example.aircraftwar2026;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Switch;
import android.widget.EditText;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;
/**
 * 开始页面：收集玩家姓名、难度、声音开关和服务器地址。
 * 单机与联机都通过 Intent 进入 GameActivity；本地榜交给
 * LeaderboardActivity，云榜由 CloudRanks 请求独立服务端。
 */
public class MainActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        Switch music = findViewById(R.id.music_switch);
        EditText player = findViewById(R.id.player_name);
        player.setText(getPreferences(MODE_PRIVATE).getString("player_name", ""));
        findViewById(R.id.easy_button).setOnClickListener(v -> startGame("easy", music.isChecked()));
        findViewById(R.id.normal_button).setOnClickListener(v -> startGame("normal", music.isChecked()));
        findViewById(R.id.hard_button).setOnClickListener(v -> startGame("hard", music.isChecked()));
        findViewById(R.id.rank_button).setOnClickListener(v -> startActivity(new Intent(this, LeaderboardActivity.class)));
        EditText host = findViewById(R.id.server_host);
        host.setText(getPreferences(MODE_PRIVATE).getString("server_host", ""));
        findViewById(R.id.online_button).setOnClickListener(v -> {
            String address = host.getText().toString().trim();
            if (address.isEmpty()) { host.setError("请输入服务器地址"); return; }
            getPreferences(MODE_PRIVATE).edit().putString("server_host", address).apply();
            startGame("normal", music.isChecked(), address);
        });
        findViewById(R.id.cloud_button).setOnClickListener(v -> {
            String address = host.getText().toString().trim();
            if (address.isEmpty()) { host.setError("请输入服务器地址"); return; }
            getPreferences(MODE_PRIVATE).edit().putString("server_host", address).apply();
            CloudRanks.fetch(address, (result, ok) -> { if (!isFinishing() && !isDestroyed()) new AlertDialog.Builder(this).setTitle("云排行榜").setMessage(result).setPositiveButton("关闭", null).show(); });
        });
    }
    private void startGame(String difficulty, boolean music) {
        startGame(difficulty, music, null);
    }
    private void startGame(String difficulty, boolean music, String host) {
        Intent intent = new Intent(this, GameActivity.class);
        String name = ((EditText) findViewById(R.id.player_name)).getText().toString().trim();
        getPreferences(MODE_PRIVATE).edit().putString("player_name", name).apply();
        intent.putExtra("player_name", name.isEmpty() ? "玩家" : name);
        intent.putExtra("difficulty", difficulty);
        intent.putExtra("music", music);
        if (host != null) intent.putExtra("server_host", host);
        startActivity(intent);
    }
}
