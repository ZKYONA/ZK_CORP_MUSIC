package org.schabi.newpipe.views;

import android.graphics.*;
import android.graphics.drawable.Drawable;

public final class ZkMagicDrawable extends Drawable {
    private final int mode;
    private final int base;
    private final int accent;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    public ZkMagicDrawable(int mode, int base, int accent) {
        this.mode = mode;
        this.base = base;
        this.accent = accent;
    }
    @Override public void draw(Canvas canvas) {
        final Rect b = getBounds();
        if (b.isEmpty()) return;
        canvas.save();
        canvas.translate(b.left, b.top);
        float w = b.width(), h = b.height();
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new LinearGradient(0, 0, w, h,
                new int[]{base, 0xff100d18, base}, null, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(0, 0, w, h, h*.16f, h*.16f, paint);
        paint.setShader(new RadialGradient(w*.8f,h*.45f,h*.9f,
                new int[]{(accent & 0xffffff)|0x66000000, accent & 0xffffff},
                null, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(0,0,w,h,h*.16f,h*.16f,paint);
        paint.setShader(null);
        paint.setColor((accent & 0xffffff)|0xaa000000);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(1,h*.012f));
        float x=w*.82f,y=h*.5f,r=h*.36f;
        for(int i=0;i<3;i++){
            float rr=r*(1-i*.23f);
            Path p=new Path();
            if(mode==0){
                for(int k=0;k<5;k++){
                    canvas.save();canvas.rotate(k*72,x,y);
                    canvas.drawOval(x-rr*.27f,y-rr,x+rr*.27f,y,paint);
                    canvas.restore();
                }
            }else if(mode==2){
                canvas.drawArc(x-rr,y-rr,x+rr,y+rr, i*35f, 255f,false,paint);
                canvas.drawArc(x-rr*.65f,y-rr*.65f,x+rr*.65f,y+rr*.65f,
                        180+i*35f, 150f,false,paint);
            }else if(mode==3){
                for(int k=0;k<3;k++){
                    float yy=y+(k-1)*rr*.4f;
                    p.moveTo(x-rr,yy);
                    p.cubicTo(x-rr*.4f,yy-rr,x+rr*.4f,yy+rr,x+rr,yy);
                }
                canvas.drawPath(p,paint);
            }else{
                int count=mode==4?8:mode==5?4:6;
                for(int k=0;k<count;k++){
                    double angle=-Math.PI/2+k*2*Math.PI/count;
                    float rad=mode==4 && k%2==1?rr*.35f:rr;
                    float px=x+(float)Math.cos(angle)*rad,py=y+(float)Math.sin(angle)*rad;
                    if(k==0)p.moveTo(px,py);else p.lineTo(px,py);
                }
                p.close();canvas.drawPath(p,paint);
                if(mode==5){
                    canvas.drawLine(x,y-rr,x,y+rr,paint);
                    canvas.drawLine(x-rr,y,x+rr,y,paint);
                }
            }
        }
        paint.setColor(0x44ffffff);
        canvas.drawRoundRect(2,2,w-2,h-2,h*.16f,h*.16f,paint);
        canvas.restore();
    }
    @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); invalidateSelf(); }
    @Override public void setColorFilter(ColorFilter filter) { paint.setColorFilter(filter); invalidateSelf(); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
