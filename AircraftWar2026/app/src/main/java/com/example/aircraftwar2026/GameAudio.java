package com.example.aircraftwar2026;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.SoundPool;
import java.util.HashSet;
import java.util.Set;

/** 仅在主线程调用，集中管理音乐和音效。 */
final class GameAudio {
    private final boolean enabled;
    private MediaPlayer background, boss;
    private SoundPool sounds;
    private int hit, supply, gameOver;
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
