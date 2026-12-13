package org.schabi.newpipe.views;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.view.View;

public final class ZkSpectrumView extends View {
    private final float[] bands = new float[32];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int accent = 0xfff28bae;

    public ZkSpectrumView(Context context) {
        super(context);
        setContentDescription("Espectro de frecuencias del audio");
    }

    public void setAccent(int color) {
        accent = color;
        invalidate();
    }

    public void updateSpectrum(float[] values) {
        for (int i = 0; i < bands.length && i < values.length; i++) {
            bands[i] = Math.max(values[i], bands[i] * .72f);
        }
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float h = getHeight();
        float step = getWidth() / (float) bands.length;
        if (h <= 0 || step <= 0) return;
        paint.setShader(new LinearGradient(0, 0, 0, h,
                new int[]{0xffffffff, accent, accent & 0x66ffffff},
                null, Shader.TileMode.CLAMP));
        for (int i = 0; i < bands.length; i++) {
            float size = Math.max(2f, Math.min(1f, bands[i]) * h);
            canvas.drawRoundRect(i * step + step * .18f, (h-size)/2,
                    i * step + step * .82f, (h+size)/2, step*.3f, step*.3f, paint);
        }
        paint.setShader(null);
    }
}
