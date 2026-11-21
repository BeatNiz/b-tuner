package mx.beatniz.btuner;

import android.content.Context;
import android.graphics.Canvas;
import android.view.View;

final class Meter extends View {
    private final AnalogDial face;
    private final ConfirmationEffect confirmation;
    private double cents=Double.NaN,targetCents=Double.NaN;
    private long lastFrame;
    private final int tolerance;
    private boolean effects;
    private boolean pitchBlack;
    private final Appearance palette;
    private PitchBlackDial opticalFace;
    void setPitchBlack(){pitchBlack=true;opticalFace=new PitchBlackDial(palette,tolerance);}
    void setReading(String note,String frequency){
        if(opticalFace!=null){opticalFace.reading(note,frequency);invalidate();}
    }
    private double trail=Double.NaN;
    private float bandPhase;
    Meter(Context context,Appearance palette,int tolerance,DialDesign design){
        super(context);
        this.tolerance=tolerance;this.palette=palette;
        confirmation=new ConfirmationEffect(context,palette,this::invalidate);
        face=new AnalogDial(context,palette,tolerance,design);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    double target(){return targetCents;}
    void setEffects(boolean enabled){
        effects=enabled;
        trail=cents;bandPhase=0;
        invalidate();
    }
    private boolean motionEnabled(){
        return android.provider.Settings.Global.getFloat(getContext().getContentResolver(),
            android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,1f)>0;
    }
    void celebrate(){confirmation.start();}
    @Override protected void onDetachedFromWindow(){confirmation.stop();super.onDetachedFromWindow();}
    void setCents(double value) {
        double next=Math.max(-50,Math.min(50,value));
        if(Double.compare(next,targetCents)==0)return;
        targetCents=next;
        if(Double.isNaN(value) && opticalFace!=null)opticalFace.reading("—","— Hz");
        if(Double.isNaN(cents) || Double.isNaN(next)){
            cents=next;trail=next;bandPhase=0;
        }
        if(lastFrame==0)lastFrame=android.os.SystemClock.uptimeMillis();
        postInvalidateOnAnimation();
    }

    @Override protected void onDraw(Canvas canvas){
        long now=android.os.SystemClock.uptimeMillis();
        double elapsed=lastFrame==0?0:Math.min(80,Math.max(0,now-lastFrame));
        boolean live=!Double.isNaN(targetCents);
        boolean animated=live && motionEnabled();
        boolean lit=animated && effects;
        cents=animated?approach(cents,targetCents,elapsed,58):targetCents;
        trail=lit?approach(trail,cents,elapsed,135):cents;
        boolean drifting=lit && (pitchBlack || !face.astro()) && Math.abs(targetCents)>tolerance;
        if(drifting){
            double speed=Math.copySign(Math.min(24,2+.5*(Math.abs(targetCents)-tolerance)),targetCents);
            bandPhase=(float)((bandPhase+speed*elapsed/1000+12)%12);
        }
        if(pitchBlack)opticalFace.draw(canvas,getWidth(),getHeight(),cents,bandPhase,effects);
        else face.draw(canvas,getWidth(),getHeight(),cents,getWidth()<210*getResources().getDisplayMetrics().density,
                live && effects,bandPhase,trail,pitchBlack);
        confirmation.draw(canvas,getWidth(),getHeight(),getResources().getDisplayMetrics().density);
        if(animated && (cents!=targetCents || trail!=cents || drifting)){
            lastFrame=now;
            postInvalidateOnAnimation();
        }else lastFrame=0;
    }
    private static double approach(double from,double to,double elapsed,double timeConstant){
        double next=to+(from-to)*Math.exp(-elapsed/timeConstant);
        return Math.abs(next-to)<.08?to:next;
    }
}
