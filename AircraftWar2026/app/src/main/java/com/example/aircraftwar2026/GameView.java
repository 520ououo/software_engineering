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

/** 在独立绘制线程中显示游戏画面。 */
public class GameView extends SurfaceView implements SurfaceHolder.Callback, Runnable {
    private final Bitmap background;
    private final Bitmap hero;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private volatile boolean running;
    private Thread thread;
    private float scroll;

    public GameView(Context context) {
        super(context);
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inScaled = false;
        background = BitmapFactory.decodeResource(getResources(), R.drawable.bg, options);
        hero = BitmapFactory.decodeResource(getResources(), R.drawable.hero, options);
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
        scroll = (scroll + height * 0.04f * dt) % height;
        canvas.drawColor(Color.BLACK);
        canvas.drawBitmap(background, null, new RectF(0, scroll - height, width, scroll), paint);
        canvas.drawBitmap(background, null, new RectF(0, scroll, width, scroll + height), paint);
        float heroWidth = width * 0.18f;
        float heroHeight = heroWidth * hero.getHeight() / hero.getWidth();
        float left = (width - heroWidth) / 2f, top = height * 0.92f - heroHeight;
        canvas.drawBitmap(hero, null, new RectF(left, top, left + heroWidth, top + heroHeight), paint);
    }
}
