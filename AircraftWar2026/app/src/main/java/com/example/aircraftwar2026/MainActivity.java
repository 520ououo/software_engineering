package com.example.aircraftwar2026;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Switch;
import android.widget.EditText;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;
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
