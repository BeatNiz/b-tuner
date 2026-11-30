package mx.beatniz.btuner;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.view.animation.LinearInterpolator;

/** The right half of the glass is the stage. The pivot and note readout remain visible. */
final class ConfirmationEffect {
    private static final int[] SPECTRUM={0xfff07473,0xfff6ad67,0xfff8d67c,0xff7cd9b0,0xff7daeee,0xffb395dd};
    private final Appearance palette;
    private final Drawable icon;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final ValueAnimator clock=ValueAnimator.ofFloat(0,1);
    private float progress=1;

    ConfirmationEffect(Context context,Appearance palette,Runnable repaint){
        this.palette=palette;
        icon=AnalogAsset.artwork(context,TuningBadge.resource(palette.theme),palette);
        icon.setBounds(-36,-36,36,36);
        clock.setDuration(1500);
        clock.setInterpolator(new LinearInterpolator());
        clock.addUpdateListener(animation->{progress=(float)animation.getAnimatedValue();repaint.run();});
        paint.setStrokeCap(Paint.Cap.ROUND);
    }
    void start(){
        if(android.os.Build.VERSION.SDK_INT>=26 && !ValueAnimator.areAnimatorsEnabled())return;
        clock.start();
    }
    void stop(){clock.cancel();progress=1;}
    void draw(Canvas c,int width,int height,float density){
        float t=progress;
        if(t>=1 || width==0 || height==0)return;
        float opacity=Math.min(1,Math.min(t*12,(1-t)*6));
        int alpha=Math.round(255*opacity);
        float arc=(float)Math.sin(Math.PI*t);
        float unit=Math.min(1.4f*density,Math.min(width/232f,height/118f));
        float entry=1-Math.min(1,t/.32f);
        float size=1-.38f*entry*entry;
        c.save();
        c.translate(width-53*unit,height-49*unit);c.scale(unit,unit);
        // Dark glass gives the light a contrasting edge on both pale and dark dials.
        paint.setStyle(Paint.Style.FILL);paint.setColor(0xff101827);paint.setAlpha((int)(alpha*.75f));
        c.drawCircle(0,0,34*size,paint);
        burst(c,t,alpha);
        switch(palette.theme){
            case ALBEDO:
                c.translate(-10*(1-t),-22*arc);c.rotate(-25+50*t);
                stroke(palette.lampColor,(int)(alpha*.6f),1.5f);
                for(int side=-1;side<=1;side+=2)c.drawArc(side*17-12,-16,side*17+12,18,side<0?110:-110,150,false,paint);
                break;
            case CRUZ_AZUL:
                c.translate(-12*entry,-16*arc);size*=1+.10f*arc;
                stroke(0xffe7f2ff,(int)(alpha*arc),2);
                c.drawArc(-28,-28,28,28,-90+t*180,110,false,paint);
                stroke(0xffd34c5b,(int)(alpha*arc),1.4f);
                c.drawArc(-31,-31,31,31,90+t*180,70,false,paint);break;
            case PUEBLA:
                float bounce=Math.abs((float)Math.sin(2*Math.PI*t));
                c.translate(-14*(1-t),6-27*bounce*(1-.45f*t));
                float squash=1-bounce;
                c.scale(1+.14f*squash,1-.11f*squash);
                c.rotate(320*t);break;
            case ASTRO_SKULL:
                c.translate(-15*entry,-23*entry);
                for(int i=0;i<3;i++){
                    stroke(i==1?0xffd2ddff:palette.lampColor,alpha,3-i*.5f);
                    c.drawLine(-37-i*2,-28+i*6,-7,-7+i*3,paint);
                }
                break;
            case PINK_FLOYD:
                float reveal=Math.min(1,t*5);
                stroke(0xffedf6fa,alpha,3);
                c.drawLine(-46,6,-46+38*reveal,1,paint);
                float fan=Math.min(1,Math.max(0,(t-.16f)*3.5f));
                for(int i=0;i<SPECTRUM.length;i++){
                    stroke(SPECTRUM[i],(int)(alpha*fan),2.5f);
                    c.drawLine(9,1,9+38*fan,1+(i-2.5f)*7*fan,paint);
                }
                break;
            case BOSQUE:c.translate(-12*(1-t),-14*arc);c.rotate(38*(float)Math.sin(t*8));break;
            case GRAFITO:
                stroke(palette.accent,(int)(alpha*arc),2);
                for(int side=-1;side<=1;side+=2){
                    float x=side*(24+6*arc);
                    c.drawArc(x-5,-19,x+5,6,side==1?-65:115,130,false,paint);
                }
                c.rotate((float)Math.sin(t*40)*14*(1-t),0,20);break;
            case EL_CENTAURO:c.translate(0,18*entry-7*arc);c.rotate(-23*entry);size*=1+.10f*arc;break;
            case EL_BOHEMIO:size*=1+.25f*(float)Math.pow(Math.sin(2*Math.PI*t),2);break;
            case CENTAUROS_Y_CAUDILLOS:
                paint.setStyle(Paint.Style.FILL);paint.setColor(0xffffc76e);paint.setAlpha(alpha);
                c.drawCircle(4,4-27*Math.min(1,t*2),8,paint);
                c.translate(0,12*entry);break;
            case LOCOMOTION_LADTH:c.translate(-18*entry,9*(float)Math.sin(t*9));c.rotate(18*(float)Math.cos(t*9));break;
            case DALLAS:
                c.rotate(-66*(1-t));
                stroke(0xfff4faff,(int)(alpha*arc),2.5f);
                c.drawLine(23,-16,23,-33,paint);c.drawLine(16,-25,30,-25,paint);break;
        }
        c.scale(size,size);icon.setAlpha(alpha);icon.draw(c);c.restore();
    }
    private void burst(Canvas c,float t,int alpha){
        float spread=1-(1-t)*(1-t);
        float radius=17+27*spread;
        stroke(palette.accent,(int)(alpha*(1-t)),2.4f);
        c.drawCircle(0,0,radius,paint);
        for(int i=0;i<8;i++){
            double angle=i*Math.PI/4+.2;
            float x=(float)Math.cos(angle),y=(float)Math.sin(angle);
            float tip=radius+6*(1-t);
            c.drawLine(radius*x,radius*y,tip*x,tip*y,paint);
        }
    }
    private void stroke(int color,int alpha,float width){
        paint.setStyle(Paint.Style.STROKE);paint.setColor(color);paint.setAlpha(alpha);paint.setStrokeWidth(width);
    }
}
