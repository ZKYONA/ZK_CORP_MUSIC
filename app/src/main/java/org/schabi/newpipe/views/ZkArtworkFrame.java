package org.schabi.newpipe.views;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.SweepGradient;
import android.graphics.drawable.Drawable;

public final class ZkArtworkFrame extends Drawable {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int mode;
    private final int accent;

    public ZkArtworkFrame(final int mode, final int accent) {
        this.mode = Math.max(0, Math.min(5, mode));
        this.accent = accent;
    }

    @Override
    public void draw(final Canvas canvas) {
        final RectF bounds = new RectF(getBounds());
        final float stroke = Math.max(2f, bounds.width() * .018f);
        bounds.inset(stroke, stroke);
        if (bounds.isEmpty()) {
            return;
        }
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(stroke);
        paint.setShader(new SweepGradient(bounds.centerX(), bounds.centerY(),
                new int[]{accent, 0xfffaf0ff, accent, 0xff332040, accent}, null));
        if (mode == 1 || mode == 5) {
            canvas.drawRoundRect(bounds, bounds.width() * .08f,
                    bounds.width() * .08f, paint);
        } else {
            canvas.drawOval(bounds, paint);
        }
        paint.setShader(new LinearGradient(bounds.left, bounds.top, bounds.right, bounds.bottom,
                new int[]{0xccffffff, 0x00ffffff, 0x00ffffff, 0x88ffffff},
                new float[]{0f, .28f, .72f, 1f}, Shader.TileMode.CLAMP));
        paint.setStrokeWidth(stroke * .65f);
        final RectF inner = new RectF(bounds);
        inner.inset(stroke * 1.4f, stroke * 1.4f);
        if (mode == 1 || mode == 5) {
            canvas.drawRoundRect(inner, inner.width() * .08f, inner.width() * .08f, paint);
        } else {
            canvas.drawOval(inner, paint);
        }
        paint.setShader(null);
        paint.setStrokeWidth(stroke * .45f);
        paint.setColor(accent);
        if (mode != 1 && mode != 5) {
            bounds.inset(stroke * 1.5f, stroke * 1.5f);
            final int[] segments = {5, 4, 3, 2, 8, 6};
            final int count = segments[mode];
            final float interval = 360f / count;
            for (int i = 0; i < count; i++) {
                canvas.drawArc(bounds, i * interval + 12f, interval * .48f, false, paint);
            }
        }
    }

    @Override public void setAlpha(final int alpha) { paint.setAlpha(alpha); }
    @Override public void setColorFilter(final ColorFilter filter) { paint.setColorFilter(filter); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
