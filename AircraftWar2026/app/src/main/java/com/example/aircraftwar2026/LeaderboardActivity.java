package com.example.aircraftwar2026;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class LeaderboardActivity extends AppCompatActivity {
    private ScoreDatabase database;
    private final List<ScoreRecord> records = new ArrayList<>();
    private ScoreAdapter adapter;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_leaderboard);
        database = new ScoreDatabase(this);
        adapter = new ScoreAdapter();
        ListView list = findViewById(R.id.rank_list);
        list.setEmptyView(findViewById(R.id.empty_text));
        list.setAdapter(adapter);
        findViewById(R.id.back_button).setOnClickListener(v -> finish());
        refresh();
    }
    private void refresh() { records.clear(); records.addAll(database.list()); adapter.notifyDataSetChanged(); }
    @Override protected void onDestroy() { database.close(); super.onDestroy(); }

    private final class ScoreAdapter extends BaseAdapter {
        @Override public int getCount() { return records.size(); }
        @Override public ScoreRecord getItem(int position) { return records.get(position); }
        @Override public long getItemId(int position) { return getItem(position).id; }
        @Override public boolean hasStableIds() { return true; }
        @Override public View getView(int position, View convertView, ViewGroup parent) {
            Holder holder;
            if (convertView == null) {
                convertView = LayoutInflater.from(LeaderboardActivity.this).inflate(R.layout.row_score, parent, false);
                holder = new Holder();
                holder.details = convertView.findViewById(R.id.score_details);
                holder.delete = convertView.findViewById(R.id.delete_score);
                convertView.setTag(holder);
            } else holder = (Holder) convertView.getTag();
            ScoreRecord record = getItem(position);
            String difficulty = "easy".equals(record.difficulty) ? "简单" : "hard".equals(record.difficulty) ? "困难" : "普通";
            String time = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(new Date(record.playedAt));
            holder.details.setText((position + 1) + ".  " + record.name + "    " + record.score + " 分\n" + difficulty + "   " + record.durationSeconds + " 秒   " + time);
            holder.details.setTextColor(position == 0 ? 0xffffd86b : 0xffffffff);
            holder.delete.setOnClickListener(v -> new AlertDialog.Builder(LeaderboardActivity.this)
                    .setMessage("删除 " + record.name + " 的 " + record.score + " 分记录？")
                    .setNegativeButton("取消", null)
                    .setPositiveButton("删除", (dialog, which) -> { database.delete(record.id); refresh(); })
                    .show());
            return convertView;
        }
    }
    private static final class Holder { TextView details; Button delete; }
}
