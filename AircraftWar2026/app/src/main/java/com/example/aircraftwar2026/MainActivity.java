package com.example.aircraftwar2026;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Switch;
import android.widget.EditText;
import androidx.appcompat.app.AppCompatActivity;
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
    }
    private void startGame(String difficulty, boolean music) {
        Intent intent = new Intent(this, GameActivity.class);
        String name = ((EditText) findViewById(R.id.player_name)).getText().toString().trim();
        getPreferences(MODE_PRIVATE).edit().putString("player_name", name).apply();
        intent.putExtra("player_name", name.isEmpty() ? "玩家" : name);
        intent.putExtra("difficulty", difficulty);
        intent.putExtra("music", music);
        startActivity(intent);
    }
}
