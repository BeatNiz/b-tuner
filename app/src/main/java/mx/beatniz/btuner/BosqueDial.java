package mx.beatniz.btuner;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;

/** Moving-coil meter. All positions, including the live pointer, share one pivot and scale. */
final class BosqueDial {
    private static final int[] MARKS={-50,-25,-10,0,10,25,50};
    private static final String[] LABELS={"−50","−25","−10","0","+10","+25","+50"};
    private static final float CX=160,CY=131,R=104,DEGREES_PER_CENT=1.39f;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path needle=new Path(),glass=new Path();
    private final Appearance colors;
    private final int tolerance,ink,brass;
    private final Shader enamel,metal,paper,glassLight,cap,lamp;

    BosqueDial(Appearance colors,int tolerance){
        this.colors=colors;this.tolerance=tolerance;
        boolean day=colors.day;
        ink=day?0xff30382e:0xffe6e5c8;
        brass=day?0xff80602e:0xffc8ad75;
        metal=wash(0,144,0xffa5a698,0xff555c54,0xff303c34,0xff878c7c);
        enamel=wash(0,144,0xff39463d,0xff23322a,0xff152019);
        paper=day?wash(6,137,0xffb9b69e,0xffede7ce,0xffe4dfc6,0xffd1cbb0)
            :wash(6,137,0xff283a31,0xff44574b,0xff394b40,0xff293c32);
        glassLight=wash(8,88,day?0x20ffffff:0x15ffffff,0x00ffffff);
        lamp=new RadialGradient(CX,27,158,day?0x46fff5cb:0x308fa782,0,Shader.TileMode.CLAMP);
        cap=wash(123,138,0xffe5d6ac,0xff9b8c6d,0xff5a5546,0xffc8bea1);
        needle.moveTo(-.85f,-113);needle.lineTo(.85f,-113);needle.lineTo(2.1f,6);needle.lineTo(-2.1f,6);needle.close();
        glass.moveTo(11,11);glass.lineTo(307,11);glass.lineTo(307,24);
        glass.cubicTo(211,16,147,60,11,78);glass.close();
        p.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));p.setTextAlign(Paint.Align.CENTER);
    }
    private static Shader wash(float top,float bottom,int... colors){
        return new LinearGradient(0,top,0,bottom,colors,null,Shader.TileMode.CLAMP);
    }
    private void solid(int color){p.setShader(null);p.setColor(color);p.setStyle(Paint.Style.FILL);}
    private void material(Shader shader){solid(Color.WHITE);p.setShader(shader);}
    private void bolt(Canvas c,float x,float y){
        solid(0xff121b16);c.drawCircle(x,y+.6f,3.5f,p);
        solid(0xffa3a294);c.drawCircle(x,y,2.65f,p);
        solid(0xff474b40);p.setStrokeWidth(.95f);c.drawLine(x-1.55f,y+.9f,x+1.55f,y-.9f,p);
    }
    void draw(Canvas c,int width,int height,double cents,boolean small){
        int save=c.save();
        float scale=Math.min(width/320f,height/144f);
        c.translate((width-320*scale)/2,(height-144*scale)/2);c.scale(scale,scale);
        material(metal);c.drawRoundRect(0,0,320,144,11,11,p);
        material(enamel);c.drawRoundRect(1.4f,1.4f,318.6f,142.6f,10,10,p);
        solid(0xff121b16);c.drawRoundRect(7,5,313,139,8,8,p);
        material(paper);c.drawRoundRect(9,7,311,136.5f,6.5f,6.5f,p);
        material(lamp);c.drawRoundRect(9,7,311,136.5f,6.5f,6.5f,p);
        material(glassLight);c.drawPath(glass,p);
        solid(0x60515746);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.4f);
        c.drawRoundRect(9.7f,7.7f,310.3f,136,6,6,p);
        solid(0x65f4f2d8);p.setStrokeWidth(.75f);c.drawLine(17,7.5f,302,7.5f,p);
        bolt(c,4.6f,9);bolt(c,315.4f,9);bolt(c,4.6f,134);bolt(c,315.4f,134);

        solid(ink);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.85f);
        c.drawArc(CX-R,CY-R,CX+R,CY+R,270-50*DEGREES_PER_CENT,100*DEGREES_PER_CENT,false,p);
        solid(brass);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2.6f);
        c.drawArc(CX-R+5,CY-R+5,CX+R-5,CY+R-5,270-tolerance*DEGREES_PER_CENT,2*tolerance*DEGREES_PER_CENT,false,p);
        for(int t=-50;t<=50;t++){
            if(t%2!=0 && t%5!=0)continue;
            c.save();c.rotate(t*DEGREES_PER_CENT,CX,CY);
            boolean major=t%5==0;
            solid(ink);p.setStrokeWidth(t==0?2.3f:major?1.25f:.7f);
            c.drawLine(CX,CY-R,CX,CY-R+(t==0?15:major?9:4),p);c.restore();
        }
        p.setTextSize(small?16:11);solid(ink);
        for(int i=0;i<MARKS.length;i++){
            if(small && Math.abs(MARKS[i])==10)continue;
            double angle=Math.toRadians(MARKS[i]*DEGREES_PER_CENT);
            c.drawText(LABELS[i],CX+(float)Math.sin(angle)*(R+13),CY-(float)Math.cos(angle)*(R+13)+3,p);
        }
        p.setTextSize(small?13:9);c.drawText("CENTS",59,121,p);
        // The mechanical stop is outside the printed range during silence.
        float angle=Double.isNaN(cents)?-76:(float)cents*DEGREES_PER_CENT;
        int signal=Double.isNaN(cents)?brass:colors.needleColor(cents,tolerance);
        c.save();c.translate(CX+1.6f,CY+2);c.rotate(angle);
        solid(0x560d130e);c.drawPath(needle,p);c.restore();
        c.save();c.translate(CX,CY);c.rotate(angle);
        solid(0xff19241c);p.setStrokeWidth(1.25f);p.setStyle(Paint.Style.FILL_AND_STROKE);c.drawPath(needle,p);
        solid(signal);c.drawPath(needle,p);c.restore();
        solid(0xff15221a);c.drawCircle(CX,CY,8.2f,p);
        material(cap);c.drawCircle(CX,CY-.5f,6.7f,p);
        solid(0xffd0c29b);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.65f);
        c.drawArc(CX-6.2f,CY-6.7f,CX+6.2f,CY+5.7f,194,105,false,p);
        solid(0xff515344);p.setStrokeWidth(1.1f);c.drawLine(CX-2.7f,CY+.8f,CX+2.7f,CY-1.8f,p);
        c.restoreToCount(save);
    }
}
