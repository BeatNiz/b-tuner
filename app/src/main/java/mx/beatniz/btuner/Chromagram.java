package mx.beatniz.btuner;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/** A rolling amplitude history per pitch class. The newest sample is on the right. */
final class Chromagram extends View {
    private final Appearance palette;
    private final String[] names;
    private final int[] colors=new int[12];
    private static final int SAMPLES=64;
    private final float[][] history=new float[12][SAMPLES];
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path area=new Path();
    private int next;
    private final float[] target=new float[12],level=new float[12];
    private long lastFrame,lastInput;
    private double phase;

    Chromagram(Context context,Appearance palette,boolean latin){
        super(context);this.palette=palette;names=latin?Catalog.SOLFEGE:Catalog.NAMES;
        float[] base=new float[3];Color.colorToHSV(OpticalReadout.emitter(palette),base);
        for(int i=0;i<12;i++){
            float[] hsv={(base[0]+(i-9)*29+360)%360,palette.day?.70f:.52f,palette.day?.56f:.98f};
            colors[i]=Appearance.mix(Color.HSVToColor(hsv),palette.accent,.24);
        }
        setContentDescription(I18n.t("Vista cromática, doce líneas de ")+names[11]+I18n.t(" a ")+names[0]);
    }
    void push(float[] energy){
        for(int i=0;i<12;i++)history[i][next]=energy[i];
        System.arraycopy(energy,0,target,0,12);
        lastInput=android.os.SystemClock.uptimeMillis();
        next=(next+1)%SAMPLES;postInvalidateOnAnimation();
    }
    void clear(){
        for(float[] row:history)java.util.Arrays.fill(row,0);
        java.util.Arrays.fill(target,0);java.util.Arrays.fill(level,0);
        lastFrame=0;lastInput=0;invalidate();
    }
    @Override protected void onDetachedFromWindow(){clear();super.onDetachedFromWindow();}
    @Override protected void onDraw(Canvas c){
        long now=android.os.SystemClock.uptimeMillis();
        double elapsed=lastFrame==0?16:Math.min(80,now-lastFrame);
        lastFrame=now;
        boolean motion=android.provider.Settings.Global.getFloat(getContext().getContentResolver(),
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,1f)>0;
        if(motion)phase=(phase+elapsed*.018)%(2*Math.PI*100);
        boolean alive=false;
        for(int i=0;i<12;i++){
            float goal=now-lastInput>220?0:target[i];
            level[i]=(float)(goal+(level[i]-goal)*Math.exp(-elapsed/(goal>level[i]?38:190)));
            if(level[i]<.003f && goal==0)level[i]=0;
            alive|=level[i]>.003f;
        }
        float d=getResources().getDisplayMetrics().density;
        float row=getHeight()/12f,font=Math.min(19*d,row*.58f);
        paint.setTextSize(font);
        float start=paint.measureText(names==Catalog.SOLFEGE?"Sol♯":"G♯")+16*d;
        float right=getWidth()-7*d,dx=(right-start)/(SAMPLES-1);
        float strongest=0;
        for(float value:level)strongest=Math.max(strongest,value);
        for(int i=11;i>=0;i--){
            float y=(11-i+.5f)*row,brightness=level[i];
            boolean prominent=brightness>.08f && brightness>=strongest*.94f;
            paint.setStyle(Paint.Style.FILL);
            paint.setFakeBoldText(prominent);
            paint.setColor(Appearance.mix(palette.muted,colors[i],Math.min(1,brightness*1.7)));
            c.drawText(names[i],4*d,y-(paint.ascent()+paint.descent())/2,paint);
            paint.setFakeBoldText(false);
            paint.setColor(palette.border);paint.setStrokeWidth(d);
            c.drawLine(start,y,right,y,paint);
            if(brightness<.003f)continue;
            area.rewind();
            // The audio envelope drives amplitude. Carrier motion is deliberately slowed for readability.
            for(int j=0;j<SAMPLES;j++){
                float x=start+j*dx,u=j/(float)(SAMPLES-1);
                double envelope=Math.sin(Math.PI*u);
                double carrier=motion?Math.sin(j*2.13-phase*(1+i*.025))*.58+
                    Math.sin(j*.91+phase*1.7)*.27+Math.sin(j*2.87-phase*.63)*.15:
                    Math.sin(j*2.13)*.7+Math.sin(j*.91)*.3;
                float remembered=history[i][(next+j)%SAMPLES];
                float height=brightness*(.60f+.40f*remembered)*row*.40f;
                float offset=(float)(carrier*envelope*height);
                if(j==0)area.moveTo(x,y+offset);else area.lineTo(x,y+offset);
            }
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setColor(colors[i]);
            float power=brightness*palette.lampPower;
            paint.setAlpha((int)(50*power));paint.setStrokeWidth(9*d);c.drawPath(area,paint);
            paint.setAlpha((int)(110*power));paint.setStrokeWidth(4*d);c.drawPath(area,paint);
            paint.setAlpha(Math.min(255,(int)(260*brightness)));paint.setStrokeWidth((prominent?1.6f:1)*d);
            c.drawPath(area,paint);
            if(prominent && !palette.day){
                paint.setColor(Appearance.mix(colors[i],Color.WHITE,.65));
                paint.setAlpha((int)(180*brightness));paint.setStrokeWidth(.7f*d);c.drawPath(area,paint);
            }
        }
        if(alive && getWindowVisibility()==VISIBLE)postInvalidateOnAnimation();
        else lastFrame=0;
    }
}
