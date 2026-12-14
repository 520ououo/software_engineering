/*
 * LeaderboardActivity：本地排行榜页面
 * ├─ onCreate()/refresh()：读取 ScoreDatabase 并更新列表
 * ├─ ScoreAdapter.getView()：绑定成绩、名次及删除按钮
 * ├─ Holder：缓存列表行控件，供行视图复用
 * └─ onDestroy()：关闭数据库
 */
package com.example.aircraftwar2026;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.AdapterView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 本地排行榜页面：通过 ScoreDatabase 读取和删除成绩，ScoreAdapter 将
 * ScoreRecord 绑定到可复用的 ListView 行；游戏结束或开始页面均可进入。
 */
public class LeaderboardActivity extends AppCompatActivity {
    private ScoreDatabase database;
    private final List<ScoreRecord> records = new ArrayList<>();
    private ScoreAdapter adapter;
    private String filter = "all";

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_leaderboard);
        database = new ScoreDatabase(this);
        adapter = new ScoreAdapter();
        ListView list = findViewById(R.id.rank_list);
        list.setEmptyView(findViewById(R.id.empty_text));
        list.setAdapter(adapter);
        Spinner spinner = findViewById(R.id.difficulty_filter);
        ArrayAdapter<String> filters = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, new String[]{"全部难度", "简单", "普通", "困难"});
        filters.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(filters);
        String initial = getIntent().getStringExtra("difficulty");
        spinner.setSelection("easy".equals(initial) ? 1 : "normal".equals(initial) ? 2 : "hard".equals(initial) ? 3 : 0);
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                filter = new String[]{"all", "easy", "normal", "hard"}[position]; refresh();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        });
        findViewById(R.id.clear_scores).setOnClickListener(v -> {
            if ("all".equals(filter)) { Toast.makeText(this, "请先选择要清空的难度", Toast.LENGTH_SHORT).show(); return; }
            String selected = filter;
            new AlertDialog.Builder(this).setMessage("确定清空所选难度的所有本地成绩？")
                    .setNegativeButton("取消", null).setPositiveButton("清空", (dialog, which) -> { database.clearDifficulty(selected); refresh(); }).show();
        });
        findViewById(R.id.back_button).setOnClickListener(v -> finish());
        refresh();
    }
    private void refresh() { records.clear(); for (ScoreRecord record : database.list()) if ("all".equals(filter) || filter.equals(record.difficulty)) records.add(record); adapter.notifyDataSetChanged(); }
    @Override protected void onDestroy() { database.close(); super.onDestroy(); }

    // 适配器将数据库记录映射为列表行；删除后重新查询并刷新。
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
