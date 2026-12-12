package org.schabi.newpipe.views;

import android.graphics.*;
import android.graphics.drawable.Drawable;

public final class ZkSceneDrawable extends Drawable {
    private final int mode, base, accent;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    public ZkSceneDrawable(int mode, int base, int accent) {
        this.mode = mode; this.base = base; this.accent = accent;
    }
    @Override public void draw(Canvas c) {
        Rect b = getBounds();
        if (b.isEmpty()) return;
        c.save(); c.translate(b.left,b.top); c.scale(b.width()/400f,b.height()/240f);
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0,0,400,240,new int[]{0xff080711,base,0xff080711},null,Shader.TileMode.CLAMP));
        c.drawRect(0,0,400,240,p);
        p.setShader(new RadialGradient(305,75,95,new int[]{accent,accent & 0xffffff},null,Shader.TileMode.CLAMP));
        c.drawCircle(305,75,95,p); p.setShader(null);
        p.setColor(accent); c.drawCircle(305,75,32,p);
        for(int layer=0;layer<3;layer++){
            p.setColor(new int[]{0xff272033,0xff171522,0xff0b0b15}[layer]);
            Path mountain=new Path(); mountain.moveTo(0,240);
            for(int x=0;x<=400;x+=40) mountain.lineTo(x,145+layer*28+(float)Math.sin(x*.035+layer*2)*28);
            mountain.lineTo(400,240); mountain.close(); c.drawPath(mountain,p);
        }
        p.setColor(0xff100d19);
        if(mode==0 || mode==1){
            for(int i=0;i<3;i++){
                float y=104+i*33, w=42+i*18;
                c.drawRect(300-w*.55f,y,300+w*.55f,y+32,p);
                Path roof=new Path(); roof.moveTo(300-w,y+4); roof.lineTo(300-w*.5f,y-10);
                roof.lineTo(300+w*.5f,y-10); roof.lineTo(300+w,y+4); roof.close(); c.drawPath(roof,p);
            }
        }
        p.setColor((accent & 0xffffff)|0x99000000);
        for(int i=0;i<24;i++){
            float x=(i*73+19)%400, y=(i*47+11)%220;
            if(mode==0) c.drawOval(x,y,x+7,y+3,p);
            else if(mode==4) { c.drawRect(x-1,y-4,x+1,y+4,p); c.drawRect(x-4,y-1,x+4,y+1,p); }
            else if(mode==5 || mode==1){ Path gem=new Path();gem.moveTo(x,y-7);gem.lineTo(x+4,y);gem.lineTo(x,y+7);gem.lineTo(x-4,y);gem.close();c.drawPath(gem,p); }
            else { p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.5f);c.drawArc(x,y,x+36,y+12,mode==2?30:0,180,false,p);p.setStyle(Paint.Style.FILL); }
        }
        // Deterministic fine grain and luminous magical ribbons.
        p.setShader(null);
        for (int i = 0; i < 700; i++) {
            final float x = ((i * 137 + 31) % 997) * 400f / 997f;
            final float y = ((i * 271 + 17) % 991) * 240f / 991f;
            p.setColor((i % 3 == 0 ? 0x16ffffff : (accent & 0xffffff) | 0x10000000));
            c.drawCircle(x, y, i % 7 == 0 ? 1.2f : .45f, p);
        }
        p.setStyle(Paint.Style.STROKE);
        for (int j = 0; j < 5; j++) {
            final Path ribbon = new Path();
            ribbon.moveTo(-20, 180 + j * 7);
            ribbon.cubicTo(90, 70 + j * 9, 240, 290 - j * 13, 430, 30 + j * 12);
            p.setStrokeWidth(8 - j);
            p.setShader(new LinearGradient(0, 180, 400, 30,
                    new int[]{0x00ffffff, (accent & 0xffffff) | 0x55000000,
                            0x66ffffff, 0x00ffffff}, null, Shader.TileMode.CLAMP));
            c.drawPath(ribbon, p);
        }
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0,0,260,0,new int[]{0xe6080711,0x00080711},null,Shader.TileMode.CLAMP));
        c.drawRect(0,0,400,240,p);p.setShader(null);c.restore();
    }
    @Override public void setAlpha(int a){p.setAlpha(a);invalidateSelf();}
    @Override public void setColorFilter(ColorFilter f){p.setColorFilter(f);invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
