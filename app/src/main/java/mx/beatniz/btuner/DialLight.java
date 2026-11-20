package mx.beatniz.btuner;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;

/** Recessed light guide under the graduations, lit locally where the pointer crosses it. */
final class DialLight {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float radius,limit,power;
    private final int channel,filament;
    private final Shader spill;

    DialLight(Appearance colors,float radius,float limit){
        this.radius=radius;
        this.limit=limit;
        power=colors.lampPower;
        channel=Appearance.mix(colors.panel,colors.border,.5);
        filament=Appearance.mix(colors.lampColor,Color.WHITE,.48);
        int hue=colors.lampColor & 0x00ffffff;
        spill=new RadialGradient(0,-radius,36,new int[]{0xff000000|hue,0xc8000000|hue,0x36000000|hue,hue},
            new float[]{0,.34f,.77f,1},Shader.TileMode.CLAMP);
        paint.setStrokeCap(Paint.Cap.ROUND);
    }

    void draw(Canvas canvas,float x,float y,float angle,double cents,int tolerance){
        canvas.save();
        canvas.translate(x,y);
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(channel);
        paint.setAlpha(125);
        strokeArc(canvas,270-limit,2.2f);
        if(!Double.isNaN(cents)){
            float proximity=(float)Math.max(0,1-Math.abs(cents)/(tolerance+14.0));
            float level=power*(.45f+.55f*proximity*proximity*(3-2*proximity));
            canvas.rotate(angle);
            float start=270-limit-angle;
            // The shader follows the reading while both ends of the light guide stay fixed.
            paint.setColor(Color.WHITE);
            paint.setShader(spill);
            // A soft reflection in the glass is wider along the tube than across the scale.
            canvas.save();
            canvas.scale(1,.28f,0,-radius);
            paint.setStyle(Paint.Style.FILL);
            paint.setAlpha(Math.round(78*level));
            canvas.drawCircle(0,-radius,36,paint);
            canvas.restore();
            paint.setStyle(Paint.Style.STROKE);
            paint.setAlpha(Math.round(26*level));strokeArc(canvas,start,10);
            paint.setAlpha(Math.round(62*level));strokeArc(canvas,start,5);
            paint.setAlpha(Math.round(230*level));strokeArc(canvas,start,2.2f);
            paint.setAlpha(Math.round(74*level));
            paint.setStrokeWidth(6);canvas.drawLine(0,-radius-13,0,-radius+29,paint);
            paint.setShader(null);
            paint.setColor(filament);
            paint.setAlpha(Math.round(245*level));
            float hotDegrees=2+3*proximity;
            float left=Math.max(-hotDegrees,-limit-angle),right=Math.min(hotDegrees,limit-angle);
            paint.setStrokeWidth(.95f);
            canvas.drawArc(-radius,-radius,radius,radius,270+left,right-left,false,paint);
        }
        canvas.restore();
    }

    private void strokeArc(Canvas canvas,float start,float width){
        paint.setStrokeWidth(width);
        canvas.drawArc(-radius,-radius,radius,radius,start,2*limit,false,paint);
    }
}
