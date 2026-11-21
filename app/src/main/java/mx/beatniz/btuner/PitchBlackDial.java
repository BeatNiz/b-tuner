package mx.beatniz.btuner;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;

/** Floating optical meter with its own black glass and typography. */
final class PitchBlackDial {
    private final OpticalReadout optics;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int tolerance;
    private String note="—",frequency="— Hz";
    private final Typeface digits=Typeface.create("sans-serif-thin",Typeface.NORMAL);
    private final Typeface scaleFont=Typeface.create("sans-serif-light",Typeface.NORMAL);
    private static final String[] LABELS={"−50","−40","−30","−20","−10","0","+10","+20","+30","+40","+50"};

    PitchBlackDial(Appearance palette,int tolerance){
        optics=new OpticalReadout(palette,true);
        this.tolerance=tolerance;
        paint.setTextAlign(Paint.Align.CENTER);
    }
    void reading(String note,String frequency){this.note=note;this.frequency=frequency;}
    private int signal(double cents){
        if(Double.isNaN(cents))return 0xff65bbf7;
        double error=Math.abs(cents);
        if(error<=tolerance)return 0xff78efad;
        if(error<=tolerance+6)return Appearance.mix(0xff78efad,0xff65bbf7,(error-tolerance)/6);
        if(error<=25)return Appearance.mix(0xff65bbf7,0xffffc56b,(error-tolerance-6)/(25-tolerance-6));
        return Appearance.mix(0xffffc56b,0xffff6b70,Math.min(1,(error-25)/15));
    }
    void draw(Canvas canvas,int width,int height,double cents,float phase,boolean effects){
        canvas.drawColor(Color.BLACK);
        int save=canvas.save();
        float scale=Math.min(width/320f,height/300f);
        canvas.translate((width-320*scale)/2,(height-300*scale)/2);
        canvas.scale(scale,scale);
        canvas.translate(0,24);
        boolean live=!Double.isNaN(cents);
        // The two stationary apertures reveal a moving, feathered white light.
        optics.lamps(canvas,phase,live?1:.28f);
        paint.setTypeface(scaleFont);
        for(int tick=-50;tick<=50;tick+=5){
            canvas.save();canvas.rotate(tick*1.39f,160,131);
            paint.setColor(Color.WHITE);paint.setStrokeWidth(tick==0?3:2);
            paint.setAlpha(36);paint.setStrokeWidth(5);
            canvas.drawLine(160,27,160,tick==0?40:34,paint);
            paint.setAlpha(225);paint.setStrokeWidth(tick==0?2.4f:1.5f);
            canvas.drawLine(160,27,160,tick==0?40:34,paint);
            canvas.restore();
        }
        paint.setTextSize(12);paint.setColor(0xffdce0e4);
        for(int i=-5;i<=5;i++){
            double angle=Math.toRadians(i*13.9);
            canvas.drawText(LABELS[i+5],160+(float)Math.sin(angle)*123,
                    131-(float)Math.cos(angle)*123+3,paint);
        }
        optics.pointer(canvas,live?(float)cents*1.39f:0,live,effects,signal(cents));
        paint.setTypeface(digits);paint.setColor(0xfff2f5f7);paint.setTextSize(43);
        // Reduce only long solfege names, retaining the same baseline.
        float textWidth=paint.measureText(note);
        if(textWidth>270)paint.setTextSize(43*270/textWidth);
        canvas.drawText(note,160,179,paint);
        paint.setTextSize(20);paint.setColor(0xffc4ccd3);canvas.drawText(frequency,160,207,paint);
        paint.setTypeface(scaleFont);paint.setTextSize(13);paint.setColor(live?signal(cents):0xff929aa1);
        String status=!live?"Toca una nota":Math.abs(cents)<=tolerance?"Afinado":
                cents<0?"Sube el tono":"Baja el tono";
        canvas.drawText(status,160,234,paint);
        canvas.restoreToCount(save);
    }
}
