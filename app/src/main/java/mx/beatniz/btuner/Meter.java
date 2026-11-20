package mx.beatniz.btuner;
import android.content.Context;
import android.graphics.*;
import android.view.View;

final class Meter extends View {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int light;
    private double cents=Double.NaN;
    Meter(Context context,int light) { super(context); this.light=light; }
    void setCents(double value) { cents=value; invalidate(); }
    @Override protected void onDraw(Canvas c) {
        float scale=Math.min(getWidth()/360f,getHeight()/150f);
        c.translate(getWidth()/2f,getHeight()); c.scale(scale,scale);
        c.translate(0,38);
        p.setShader(new RadialGradient(0,-90,100,new int[]{(light&0xffffff)|0x26000000,0x00000000},null,Shader.TileMode.CLAMP));
        c.drawCircle(0,-90,100,p); p.setShader(null);
        for(int t=-50;t<=50;t+=2) {
            c.save(); c.rotate(t*1.48f);
            p.setColor(Math.abs(t)>40?0xffdf8784:Math.abs(t)>32?0xffd6bd8e:light);
            p.setAlpha(100); p.setStrokeWidth(6); c.drawLine(0,-158,0,-148,p);
            p.setAlpha(255); p.setStrokeWidth(1); c.drawLine(0,-158,0,t%10==0?-143:-152,p);
            c.restore();
        }
        p.setTextSize(10); p.setTextAlign(Paint.Align.CENTER); p.setColor(0xffd9e7dd);
        for(int t:new int[]{-50,-25,-10,0,10,25,50}) {
            double angle=Math.toRadians(t*1.48);
            c.drawText((t>0?"+":"")+t,(float)(169*Math.sin(angle)),(float)(-169*Math.cos(angle)),p);
        }
        if(!Double.isNaN(cents)) {
            c.rotate((float)Math.max(-50,Math.min(50,cents))*1.48f);
            p.setColor(light); p.setStrokeWidth(4); p.setStrokeCap(Paint.Cap.ROUND);
            c.drawLine(0,-164,0,-132,p);
        }
    }
}
