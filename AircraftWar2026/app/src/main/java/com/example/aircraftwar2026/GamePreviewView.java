package com.example.aircraftwar2026;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** 静态资源预览，后续替换为 SurfaceView 游戏循环。 */
public class GamePreviewView extends View {
    private final Bitmap background;
    private final Bitmap hero;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

    public GamePreviewView(Context context) {
        super(context);
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inScaled = false;
        background = BitmapFactory.decodeResource(getResources(), R.drawable.bg, options);
        hero = BitmapFactory.decodeResource(getResources(), R.drawable.hero, options);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float width = getWidth();
        float height = getHeight();
        canvas.drawBitmap(background, null, new RectF(0, 0, width, height), paint);
        float heroWidth = width * 0.18f;
        float heroHeight = heroWidth * hero.getHeight() / hero.getWidth();
        float left = (width - heroWidth) / 2f;
        float top = height - heroHeight - height * 0.08f;
        canvas.drawBitmap(hero, null, new RectF(left, top, left + heroWidth, top + heroHeight), paint);
    }
}
