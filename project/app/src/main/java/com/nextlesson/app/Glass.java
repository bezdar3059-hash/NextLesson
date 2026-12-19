package com.nextlesson.app;

import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;

// Translucent lenses over the soft, stationary backdrop. Only the summary reflects scrolling.
final class Glass extends Drawable {
    enum Kind { PANEL, SUMMARY, SELECTED }

    private final Kind kind;
    private final float radius;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gleam = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF area = new RectF();
    private final Matrix shift = new Matrix();

    Glass(int radiusPx, float density, Kind kind) {
        this.kind = kind;
        radius = radiusPx;
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeWidth(Math.max(1f, density * 0.85f));
    }

    Drawable button() {
        return new RippleDrawable(ColorStateList.valueOf(0x38DFFFFA), this, null);
    }

    @Override protected void onBoundsChange(Rect b) {
        if (b.isEmpty()) return;
        area.set(b);
        float inset = rim.getStrokeWidth() / 2f;
        area.inset(inset, inset);
        int[] colors;
        switch (kind) {
            case SUMMARY: colors = new int[]{0x5056DBD4, 0x73132947, 0x676D6DCF}; break;
            case SELECTED: colors = new int[]{0xFFF2FFFC, 0xFF99F4DD, 0xFF6ED5CB}; break;
            default: colors = new int[]{0x2CD6F9FF, 0x57273858, 0x253F5C96};
        }
        fill.setShader(new LinearGradient(b.left, b.top, b.right, b.bottom,
                colors, null, Shader.TileMode.CLAMP));
        rim.setShader(new LinearGradient(b.left, b.top, b.right, b.bottom,
                new int[]{0xBCF3FFFF, 0x2DE9FCFF, 0x11BCDBFF, 0x77F4EDFF},
                new float[]{0f, 0.28f, 0.68f, 1f}, Shader.TileMode.CLAMP));
        if (kind == Kind.SUMMARY) {
            gleam.setShader(new LinearGradient(b.left, b.top, b.width() * 0.73f, b.height() * 0.45f,
                    new int[]{0x00FFFFFF, 0x24FFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
        }
    }

    void reflect(int scrollY) {
        if (gleam.getShader() == null || scrollY > area.height()) return;
        shift.setTranslate(scrollY * 0.82f, 0);
        gleam.getShader().setLocalMatrix(shift);
        invalidateSelf();
    }

    @Override public void draw(Canvas canvas) {
        canvas.drawRoundRect(area, radius, radius, fill);
        if (kind == Kind.SUMMARY) canvas.drawRoundRect(area, radius, radius, gleam);
        canvas.drawRoundRect(area, radius, radius, rim);
    }

    @Override public void setAlpha(int alpha) {
        fill.setAlpha(alpha);
        rim.setAlpha(alpha);
        gleam.setAlpha(alpha);
        invalidateSelf();
    }

    @Override public int getAlpha() { return fill.getAlpha(); }
    @Override public void setColorFilter(ColorFilter filter) {
        fill.setColorFilter(filter);
        rim.setColorFilter(filter);
        gleam.setColorFilter(filter);
        invalidateSelf();
    }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
