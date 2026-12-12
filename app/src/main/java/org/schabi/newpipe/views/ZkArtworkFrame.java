package org.schabi.newpipe.views;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.SweepGradient;
import android.graphics.drawable.Drawable;

public final class ZkArtworkFrame extends Drawable {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int mode;
    private final int accent;

    public ZkArtworkFrame(final int mode, final int accent) {
        this.mode = mode;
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
        paint.setShader(null);
        paint.setStrokeWidth(stroke * .45f);
        paint.setColor(accent);
        if (mode != 1 && mode != 5) {
            bounds.inset(stroke * 1.5f, stroke * 1.5f);
            canvas.drawArc(bounds, 205, 85, false, paint);
            canvas.drawArc(bounds, 25, 85, false, paint);
        }
    }

    @Override public void setAlpha(final int alpha) { paint.setAlpha(alpha); }
    @Override public void setColorFilter(final ColorFilter filter) { paint.setColorFilter(filter); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
