/*
 * GameAudio：游戏声音管理
 * ├─ 构造函数：按开关加载背景音乐和短音效
 * ├─ resume()/pause()/setBoss()：切换和控制背景音乐
 * ├─ hit()/supply()/gameOver()：播放游戏事件音效
 * └─ release()：释放 MediaPlayer 与 SoundPool 资源
 */
package com.example.aircraftwar2026;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.SoundPool;
import java.util.HashSet;
import java.util.Set;

/**
 * 音频模块：MediaPlayer 负责普通/Boss 背景音乐，SoundPool 负责短音效。
 * GameActivity 按生命周期暂停和释放，GameView 通过主线程 Handler 触发事件；
 * 该类的方法仅由主线程调用，关闭声音时不加载音频组件。
 */
final class GameAudio {
    private final boolean enabled;
    private MediaPlayer background, boss;
    private SoundPool sounds;
    private int hit, supply, explosion, gameOver;
    private final Set<Integer> loaded = new HashSet<>();
    private boolean resumed, bossPlaying;

    GameAudio(Context context, boolean enabled) {
        this.enabled = enabled;
        if (!enabled) return;
        background = MediaPlayer.create(context, R.raw.bgm);
        boss = MediaPlayer.create(context, R.raw.bgm_boss);
        if (background != null) background.setLooping(true);
        if (boss != null) boss.setLooping(true);
        sounds = new SoundPool.Builder().setMaxStreams(4).setAudioAttributes(
                new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
        sounds.setOnLoadCompleteListener((pool, id, status) -> { if (status == 0) loaded.add(id); });
        hit = sounds.load(context, R.raw.bullet_hit, 1);
        supply = sounds.load(context, R.raw.get_supply, 1);
        explosion = sounds.load(context, R.raw.bomb_explosion, 1);
        gameOver = sounds.load(context, R.raw.game_over, 1);
    }
    void resume() { resumed = true; playCurrent(); }
    void pause() {
        resumed = false;
        if (background != null && background.isPlaying()) background.pause();
        if (boss != null && boss.isPlaying()) boss.pause();
    }
    void setBoss(boolean active) { boolean wasResumed = resumed; pause(); bossPlaying = active; resumed = wasResumed; playCurrent(); }
    private void playCurrent() {
        if (!enabled || !resumed) return;
        MediaPlayer player = bossPlaying ? boss : background;
        if (player != null && !player.isPlaying()) player.start();
    }
    void hit() { play(hit); }
    void supply() { play(supply); }
    void explosion() { play(explosion); }
    void gameOver() { pause(); play(gameOver); }
    private void play(int id) { if (sounds != null && loaded.contains(id)) sounds.play(id, 1, 1, 1, 0, 1); }
    void release() {
        pause();
        if (background != null) { background.release(); background = null; }
        if (boss != null) { boss.release(); boss = null; }
        if (sounds != null) { sounds.release(); sounds = null; }
        loaded.clear();
    }
}
