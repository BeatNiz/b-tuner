package mx.beatniz.btuner;

import android.content.Context;
import android.graphics.Canvas;
import android.view.View;

final class Meter extends View {
    private final AnalogDial face;
    private final ConfirmationEffect confirmation;
    private double cents=Double.NaN,targetCents=Double.NaN;
    private long lastFrame;
    Meter(Context context,Appearance palette,int tolerance,DialDesign design){
        super(context);
        confirmation=new ConfirmationEffect(context,palette,this::invalidate);
        face=new AnalogDial(context,palette,tolerance,design);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    void celebrate(){confirmation.start();}
    @Override protected void onDetachedFromWindow(){confirmation.stop();super.onDetachedFromWindow();}
    void setCents(double value) {
        targetCents = Math.max(-50, Math.min(50, value));
        // Acquire a new signal at its actual position, and clear silence immediately.
        if (Double.isNaN(cents) || Double.isNaN(value)) {
            cents = targetCents;
            lastFrame = android.os.SystemClock.uptimeMillis();
        } else if (cents == targetCents) {
            return;
        } else if (lastFrame == 0) {
            lastFrame = android.os.SystemClock.uptimeMillis();
        }
        postInvalidateOnAnimation();
    }

    @Override protected void onDraw(Canvas canvas) {
        if (!Double.isNaN(cents) && cents != targetCents) {
            long now = android.os.SystemClock.uptimeMillis();
            // Time-based easing follows a moving target without restarting an animator per sample.
            double elapsed = Math.max(0, now - lastFrame);
            cents = targetCents + (cents - targetCents) * Math.exp(-elapsed / 58.0);
            lastFrame = now;
            if (Math.abs(targetCents - cents) < .08) cents = targetCents;
            else postInvalidateOnAnimation();
        }
        if (cents == targetCents) lastFrame = 0;
        face.draw(canvas,getWidth(),getHeight(),cents,getWidth()<210*getResources().getDisplayMetrics().density);
        confirmation.draw(canvas,getWidth(),getHeight(),getResources().getDisplayMetrics().density);
    }
}
