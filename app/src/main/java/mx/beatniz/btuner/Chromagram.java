package mx.beatniz.btuner;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.view.accessibility.AccessibilityNodeInfo;
import android.os.Bundle;

/** Octave-resolved spectrum, with the original twelve pitch classes available on tap. */
final class Chromagram extends View {
    private final Appearance palette;
    private final String[] names;
    private final int[] colors=new int[12];
    private static final int SAMPLES=64;
    private final float[][] history=new float[ChromaAnalyzer.BANDS][SAMPLES];
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path area=new Path();
    private int next;
    private final float[] target=new float[ChromaAnalyzer.BANDS],level=new float[ChromaAnalyzer.BANDS];
    private long lastFrame,lastInput;
    private double phase;
    private boolean folded,userScrolled,dragging;
    private int first=48,dragFirst;
    private float downX,downY;
    private float density(){return getResources().getDisplayMetrics().density;}
    private float headerHeight(){return 52*density();}
    private int visibleRows(){return folded?12:Math.min(24,Math.max(8,(int)((getHeight()-headerHeight())/(26*density()))));}
    private float rowHeight(){return Math.max(1,(getHeight()-headerHeight())/visibleRows());}
    private int clampFirst(int value){return Math.max(ChromaAnalyzer.FIRST_NOTE,Math.min(ChromaAnalyzer.LAST_NOTE-visibleRows()+1,value));}
    private String note(int midi){return names[midi%12]+(midi/12-1);}
    private void describe(){
        setContentDescription(folded?I18n.t("12 notas · Toca para ver octavas"):
            I18n.t("Por octavas · Desliza arriba o abajo")+" · "+note(first)+"–"+note(first+visibleRows()-1));
    }

    Chromagram(Context context,Appearance palette,boolean latin){
        super(context);this.palette=palette;names=latin?Catalog.SOLFEGE:Catalog.NAMES;
        float[] base=new float[3];Color.colorToHSV(OpticalReadout.emitter(palette),base);
        for(int i=0;i<12;i++){
            float[] hsv={(base[0]+(i-9)*29+360)%360,palette.day?.70f:.52f,palette.day?.56f:.98f};
            colors[i]=Appearance.mix(Color.HSVToColor(hsv),palette.accent,.24);
        }
        setFocusable(true);setClickable(true);describe();
    }
    void push(float[] energy){
        int bands=Math.min(energy.length,target.length);
        for(int i=0;i<bands;i++)history[i][next]=energy[i];
        System.arraycopy(energy,0,target,0,bands);
        if(!folded && !userScrolled){
            int peak=12;
            for(int i=13;i<bands;i++)if(energy[i]>energy[peak])peak=i;
            int midi=peak-12+ChromaAnalyzer.FIRST_NOTE;
            if(energy[peak]>.14f && (midi<first || midi>=first+visibleRows())){
                first=clampFirst(midi-visibleRows()/2);describe();
            }
        }
        lastInput=android.os.SystemClock.uptimeMillis();
        next=(next+1)%SAMPLES;postInvalidateOnAnimation();
    }
    void clear(){
        for(float[] row:history)java.util.Arrays.fill(row,0);
        java.util.Arrays.fill(target,0);java.util.Arrays.fill(level,0);
        lastFrame=0;lastInput=0;userScrolled=false;invalidate();
    }
    @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){first=clampFirst(first);describe();}
    @Override public boolean performClick(){
        super.performClick();folded=!folded;userScrolled=false;first=clampFirst(first);describe();invalidate();return true;
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:downX=e.getX();downY=e.getY();dragFirst=first;dragging=false;return true;
            case MotionEvent.ACTION_MOVE:
                float dy=e.getY()-downY,dx=e.getX()-downX;
                if(!folded && !dragging && Math.abs(dy)>ViewConfiguration.get(getContext()).getScaledTouchSlop() && Math.abs(dy)>Math.abs(dx)){
                    dragging=true;userScrolled=true;getParent().requestDisallowInterceptTouchEvent(true);
                }
                if(dragging){first=clampFirst(dragFirst+Math.round(dy/rowHeight()));describe();invalidate();}
                return true;
            case MotionEvent.ACTION_UP:
                if(!dragging && downY<headerHeight() && Math.hypot(e.getX()-downX,e.getY()-downY)<ViewConfiguration.get(getContext()).getScaledTouchSlop())performClick();
                getParent().requestDisallowInterceptTouchEvent(false);return true;
            case MotionEvent.ACTION_CANCEL:getParent().requestDisallowInterceptTouchEvent(false);return true;
            default:return true;
        }
    }
    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info){
        super.onInitializeAccessibilityNodeInfo(info);info.setScrollable(!folded);
        if(!folded){info.addAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD);info.addAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD);}
    }
    @Override public boolean performAccessibilityAction(int action,Bundle args){
        if(!folded && (action==AccessibilityNodeInfo.ACTION_SCROLL_FORWARD || action==AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)){
            first=clampFirst(first+(action==AccessibilityNodeInfo.ACTION_SCROLL_FORWARD?-12:12));
            userScrolled=true;describe();invalidate();return true;
        }
        return super.performAccessibilityAction(action,args);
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
        for(int i=0;i<level.length;i++){
            float goal=now-lastInput>220?0:target[i];
            level[i]=(float)(goal+(level[i]-goal)*Math.exp(-elapsed/(goal>level[i]?38:190)));
            if(level[i]<.003f && goal==0)level[i]=0;
            alive|=level[i]>.003f;
        }
        float d=getResources().getDisplayMetrics().density;
        int rows=visibleRows();
        float row=rowHeight(),font=Math.min(19*d,row*.58f);
        paint.setStyle(Paint.Style.FILL);paint.setColor(palette.muted);paint.setTextSize(12*d);
        String header=I18n.t(folded?"12 notas · Toca para ver octavas":"Por octavas · Desliza arriba o abajo");
        paint.setTextSize(Math.min(12*d,12*d*(getWidth()-16*d)/Math.max(1,paint.measureText(header))));
        c.drawText(header,8*d,20*d,paint);
        paint.setTextSize(11*d);paint.setColor(palette.accent);
        c.drawText(folded?names[0]+"–"+names[11]:note(first)+"–"+note(first+rows-1)+" · "+I18n.t("Toca para ver 12 notas"),8*d,40*d,paint);
        paint.setTextSize(font);
        float start=paint.measureText(names==Catalog.SOLFEGE?"Sol♯8":"G♯8")+16*d;
        float right=getWidth()-7*d,dx=(right-start)/(SAMPLES-1);
        float strongest=0;
        for(int visible=0;visible<rows;visible++){
            int band=folded?visible:12+first+visible-ChromaAnalyzer.FIRST_NOTE;
            strongest=Math.max(strongest,level[band]);
        }
        for(int visible=rows-1;visible>=0;visible--){
            int midi=folded?visible:first+visible;
            int i=folded?visible:12+midi-ChromaAnalyzer.FIRST_NOTE,pc=midi%12;
            float y=headerHeight()+(rows-1-visible+.5f)*row,brightness=level[i];
            boolean prominent=brightness>.08f && brightness>=strongest*.94f;
            paint.setStyle(Paint.Style.FILL);
            paint.setFakeBoldText(prominent);
            paint.setColor(Appearance.mix(palette.muted,colors[pc],Math.min(1,brightness*1.7)));
            c.drawText(folded?names[pc]:note(midi),4*d,y-(paint.ascent()+paint.descent())/2,paint);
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
            paint.setColor(colors[pc]);
            float power=brightness*palette.lampPower;
            paint.setAlpha((int)(50*power));paint.setStrokeWidth(9*d);c.drawPath(area,paint);
            paint.setAlpha((int)(110*power));paint.setStrokeWidth(4*d);c.drawPath(area,paint);
            paint.setAlpha(Math.min(255,(int)(260*brightness)));paint.setStrokeWidth((prominent?1.6f:1)*d);
            c.drawPath(area,paint);
            if(prominent && !palette.day){
                paint.setColor(Appearance.mix(colors[pc],Color.WHITE,.65));
                paint.setAlpha((int)(180*brightness));paint.setStrokeWidth(.7f*d);c.drawPath(area,paint);
            }
        }
        if(alive && getWindowVisibility()==VISIBLE)postInvalidateOnAnimation();
        else lastFrame=0;
    }
}
