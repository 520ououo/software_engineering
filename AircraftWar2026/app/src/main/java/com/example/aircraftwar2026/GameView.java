/*
 * GameView：游戏画面和输入
 * ├─ 构造函数：加载位图、创建 GameState、注册 Surface 回调
 * ├─ configureMatch()/startMatch()/stopMatch()：控制联机状态
 * ├─ surfaceCreated()/surfaceDestroyed()：启动并停止绘制线程
 * ├─ run() → drawFrame()：更新状态、分发事件、绘制背景和实体
 * └─ onTouchEvent()：换算屏幕坐标并移动英雄机
 */
package com.example.aircraftwar2026;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.MotionEvent;
import android.os.Handler;
import android.os.Looper;
import java.util.Random;

/**
 * 游戏画面与输入模块：在 SurfaceView 绘制线程中推进 GameState 并绘制资源。
 * 触屏坐标换算到逻辑坐标；状态事件经主线程 Handler 交给 GameActivity、
 * GameAudio 和分数回调。联机等待期间不推进游戏，对手分数由 Activity 更新。
 */
public class GameView extends SurfaceView implements SurfaceHolder.Callback, Runnable {
    private final Bitmap background;
    private final Bitmap hero;
    private final Bitmap mob, elite, elitePlus, elitePro, boss, heroBullet, enemyBullet;
    private final Bitmap[] supplyImages = new Bitmap[5];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Object stateLock = new Object();
    interface GameOverListener { void onGameOver(int score); }
    interface ScoreListener { void onScore(int score); }
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final GameAudio audio;
    private final GameOverListener listener;
    private final GameState game;
    private volatile boolean running;
    private Thread thread;
    private float scroll;
    private volatile boolean matchStarted = true;
    private volatile int opponentScore;
    private boolean online;
    private int lastScore;
    private ScoreListener scoreListener;

    void configureMatch(ScoreListener listener) { online = true; matchStarted = false; scoreListener = listener; }
    void startMatch() { matchStarted = true; }
    void stopMatch() { matchStarted = false; }
    void setOpponentScore(int score) { opponentScore = score; }

    public GameView(Context context, String difficulty, GameAudio audio, GameOverListener listener) {
        super(context);
        this.audio = audio;
        this.listener = listener;
        game = new GameState(new Random(), difficulty);
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inScaled = false;
        int backgroundId = "easy".equals(difficulty) ? R.drawable.bg2 : "hard".equals(difficulty) ? R.drawable.bg3 : R.drawable.bg;
        background = BitmapFactory.decodeResource(getResources(), backgroundId, options);
        hero = BitmapFactory.decodeResource(getResources(), R.drawable.hero, options);
        mob = BitmapFactory.decodeResource(getResources(), R.drawable.mob, options);
        elite = BitmapFactory.decodeResource(getResources(), R.drawable.elite, options);
        elitePlus = BitmapFactory.decodeResource(getResources(), R.drawable.eliteplus, options);
        elitePro = BitmapFactory.decodeResource(getResources(), R.drawable.elitepro, options);
        boss = BitmapFactory.decodeResource(getResources(), R.drawable.boss, options);
        int[] supplyIds = {R.drawable.prop_blood, R.drawable.prop_bullet, R.drawable.prop_bulletplus, R.drawable.prop_bomb, R.drawable.prop_freeze};
        for (int i = 0; i < supplyIds.length; i++) supplyImages[i] = BitmapFactory.decodeResource(getResources(), supplyIds[i], options);
        heroBullet = BitmapFactory.decodeResource(getResources(), R.drawable.bullet_hero, options);
        enemyBullet = BitmapFactory.decodeResource(getResources(), R.drawable.bullet_enemy, options);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(25);
        textPaint.setShadowLayer(3, 1, 1, Color.BLACK);
        getHolder().addCallback(this);
    }

    // Surface 生命周期控制线程，销毁时等待绘制线程真正退出。
    @Override public void surfaceCreated(SurfaceHolder holder) {
        running = true;
        thread = new Thread(this, "game-loop");
        thread.start();
    }

    @Override public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) { }

    @Override public void surfaceDestroyed(SurfaceHolder holder) {
        running = false;
        if (thread != null) {
            boolean interrupted = false;
            while (thread.isAlive()) {
                try { thread.join(); } catch (InterruptedException e) { interrupted = true; }
            }
            if (interrupted) Thread.currentThread().interrupt();
            thread = null;
        }
        handler.removeCallbacksAndMessages(null);
    }

    // 循环线程只更新和绘制；UI 操作通过 Handler 返回主线程。
    @Override public void run() {
        long previous = System.nanoTime();
        while (running) {
            long now = System.nanoTime();
            float dt = Math.min((now - previous) / 1_000_000_000f, 0.05f);
            previous = now;
            Canvas canvas = null;
            try {
                canvas = getHolder().lockCanvas();
                if (canvas != null) drawFrame(canvas, dt);
            } finally {
                if (canvas != null) getHolder().unlockCanvasAndPost(canvas);
            }
            try { Thread.sleep(16); } catch (InterruptedException e) { Thread.currentThread().interrupt(); break; }
        }
    }

    // 先映射逻辑坐标和背景，再更新状态、分发事件并绘制实体。
    private void drawFrame(Canvas canvas, float dt) {
        float width = canvas.getWidth(), height = canvas.getHeight();
        if (width <= 0 || height <= 0) return;
        canvas.save();
        canvas.scale(width / GameState.WIDTH, height / GameState.HEIGHT);
        width = GameState.WIDTH; height = GameState.HEIGHT;
        scroll = (scroll + height * 0.04f * dt) % height;
        canvas.drawColor(Color.BLACK);
        canvas.drawBitmap(background, null, new RectF(0, scroll - height, width, scroll), paint);
        canvas.drawBitmap(background, null, new RectF(0, scroll, width, scroll + height), paint);
        synchronized (stateLock) {
            if (matchStarted) game.update(dt);
            if (online && lastScore != game.score) { lastScore = game.score; int score = game.score; handler.post(() -> scoreListener.onScore(score)); }
            if (game.hitEvent) { game.hitEvent = false; handler.post(audio::hit); }
            if (game.supplyEvent) { game.supplyEvent = false; handler.post(audio::supply); }
            if (game.explosionEvent) { game.explosionEvent = false; handler.post(audio::explosion); }
            if (game.bossChanged) { game.bossChanged = false; boolean active = game.bossActive; handler.post(() -> audio.setBoss(active)); }
            if (game.gameOverEvent) { game.gameOverEvent = false; int score = game.score; handler.post(() -> listener.onGameOver(score)); }
            for (GameState.Enemy e : game.enemies) {
                Bitmap image = e.type == GameState.BOSS ? boss : e.type == GameState.PRO ? elitePro : e.type == GameState.PLUS ? elitePlus : e.type == GameState.ELITE ? elite : mob;
                drawSprite(canvas, image, e.x, e.y, e.boss ? GameState.ENEMY_W * 2 : GameState.ENEMY_W, e.boss ? GameState.ENEMY_H * 2 : GameState.ENEMY_H);
            }
            for (GameState.Bullet b : game.bullets) drawSprite(canvas, b.friendly ? heroBullet : enemyBullet, b.x, b.y, GameState.BULLET_W, GameState.BULLET_H);
            for (GameState.Supply s : game.supplies) drawSprite(canvas, supplyImages[s.type], s.x, s.y, 32, 32);
            if (!game.gameOver) drawSprite(canvas, hero, game.heroX, game.heroY, GameState.HERO_W, GameState.HERO_H);
            canvas.drawText("SCORE: " + game.score, 12, 32, textPaint);
            canvas.drawText("LIFE: " + game.hp, 12, 62, textPaint);
            if (online) canvas.drawText("RIVAL: " + opponentScore, 12, 92, textPaint);
            if (online && !matchStarted) canvas.drawText("Waiting for opponent...", 60, height / 2, textPaint);
            if (game.gameOver) {
                textPaint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText("GAME OVER", width / 2, height / 2, textPaint);
                textPaint.setTextAlign(Paint.Align.LEFT);
            }
        }
        canvas.restore();
    }

    private void drawSprite(Canvas canvas, Bitmap bitmap, float x, float y, float width, float height) {
        canvas.drawBitmap(bitmap, null, new RectF(x - width / 2, y - height / 2, x + width / 2, y + height / 2), paint);
    }

    // 将屏幕触摸映射回 GameState 的逻辑坐标，锁保护共享状态。
    @Override public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
            synchronized (stateLock) {
                if (!game.gameOver && getWidth() > 0 && getHeight() > 0)
                    game.moveHero(event.getX() * GameState.WIDTH / getWidth(), event.getY() * GameState.HEIGHT / getHeight());
            }
            if (action == MotionEvent.ACTION_DOWN) performClick();
            return true;
        }
        return action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL;
    }

    @Override public boolean performClick() { super.performClick(); return true; }
}
