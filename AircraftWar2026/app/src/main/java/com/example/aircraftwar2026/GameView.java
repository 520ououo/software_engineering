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

/** 在独立绘制线程中显示游戏画面。 */
public class GameView extends SurfaceView implements SurfaceHolder.Callback, Runnable {
    private final Bitmap background;
    private final Bitmap hero;
    private final Bitmap mob, elite, boss, supply, heroBullet, enemyBullet;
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
        background = BitmapFactory.decodeResource(getResources(), R.drawable.bg, options);
        hero = BitmapFactory.decodeResource(getResources(), R.drawable.hero, options);
        mob = BitmapFactory.decodeResource(getResources(), R.drawable.mob, options);
        elite = BitmapFactory.decodeResource(getResources(), R.drawable.elite, options);
        boss = BitmapFactory.decodeResource(getResources(), R.drawable.boss, options);
        supply = BitmapFactory.decodeResource(getResources(), R.drawable.prop_blood, options);
        heroBullet = BitmapFactory.decodeResource(getResources(), R.drawable.bullet_hero, options);
        enemyBullet = BitmapFactory.decodeResource(getResources(), R.drawable.bullet_enemy, options);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(25);
        textPaint.setShadowLayer(3, 1, 1, Color.BLACK);
        getHolder().addCallback(this);
    }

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
            if (game.bossChanged) { game.bossChanged = false; boolean active = game.bossActive; handler.post(() -> audio.setBoss(active)); }
            if (game.gameOverEvent) { game.gameOverEvent = false; int score = game.score; handler.post(() -> listener.onGameOver(score)); }
            for (GameState.Enemy e : game.enemies) drawSprite(canvas, e.boss ? boss : e.elite ? elite : mob, e.x, e.y, GameState.ENEMY_W, GameState.ENEMY_H);
            for (GameState.Bullet b : game.bullets) drawSprite(canvas, b.friendly ? heroBullet : enemyBullet, b.x, b.y, GameState.BULLET_W, GameState.BULLET_H);
            for (GameState.Supply s : game.supplies) drawSprite(canvas, supply, s.x, s.y, 32, 32);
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
