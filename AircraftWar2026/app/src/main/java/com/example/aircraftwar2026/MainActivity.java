package com.example.aircraftwar2026;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Switch;
import androidx.appcompat.app.AppCompatActivity;
public class MainActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        Switch music = findViewById(R.id.music_switch);
        findViewById(R.id.easy_button).setOnClickListener(v -> startGame("easy", music.isChecked()));
        findViewById(R.id.normal_button).setOnClickListener(v -> startGame("normal", music.isChecked()));
        findViewById(R.id.hard_button).setOnClickListener(v -> startGame("hard", music.isChecked()));
    }
    private void startGame(String difficulty, boolean music) {
        Intent intent = new Intent(this, GameActivity.class);
        intent.putExtra("difficulty", difficulty);
        intent.putExtra("music", music);
        startActivity(intent);
    }
}
