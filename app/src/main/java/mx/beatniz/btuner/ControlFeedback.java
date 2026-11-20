package mx.beatniz.btuner;

import android.R;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/** The rim and recessed pilot light painted over the existing key material. */
final class ControlFeedback extends Drawable {
    private final Appearance palette;
    private final int base;
    private final float radius,density;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rim=new RectF();
    private boolean enabled=true,selected,hovered,focused,pressed;
    private int opacity=255;

    ControlFeedback(Appearance palette,int base,float radius,float density){
        this.palette=palette;this.base=base;this.density=density;this.radius=radius*density;
    }

    @Override public boolean isStateful(){return true;}
    @Override public boolean hasFocusStateSpecified(){return true;}

    @Override protected boolean onStateChange(int[] states){
        boolean e=false,s=false,h=false,f=false,p=false;
        for(int state:states){
            switch(state){
                case R.attr.state_enabled: e=true;break;
                case R.attr.state_selected: case R.attr.state_checked: case R.attr.state_activated: s=true;break;
                case R.attr.state_hovered: h=true;break;
                case R.attr.state_focused: f=true;break;
                case R.attr.state_pressed: p=true;break;
            }
        }
        if(enabled==e && selected==s && hovered==h && focused==f && pressed==p)return false;
        enabled=e;selected=s;hovered=h;focused=f;pressed=p;invalidateSelf();return true;
    }

    private void coat(Canvas c,int color,int alpha,float inset,float stroke){
        paint.setColor(color);paint.setAlpha(alpha*opacity/255);
        paint.setStyle(stroke==0?Paint.Style.FILL:Paint.Style.STROKE);
        paint.setStrokeWidth(stroke*density);
        rim.set(getBounds());float offset=(inset+stroke/2)*density;rim.inset(offset,offset);
        float corner=Math.max(0,radius-offset);c.drawRoundRect(rim,corner,corner,paint);
    }

    @Override public void draw(Canvas c){
        if(!enabled){
            coat(c,palette.tile,255,0,0);
            coat(c,palette.muted,100,0,1);return;
        }
        if(!focused && !hovered && !pressed && !selected)return;
        int edge=Appearance.contrast(palette.accent,base)>=3?palette.accent:palette.onFill;
        if(pressed){
            coat(c,0xff000000,38,1,0);coat(c,edge,185,1.8f,1);
        }else if(hovered){
            coat(c,palette.lampColor,(int)(26*palette.lampPower),1,0);
            coat(c,edge,190,1,1.25f);
        }
        if(selected){
            // A short light pipe remains visible under the label in both latched states.
            float y=getBounds().bottom-4*density,x=getBounds().exactCenterX();
            float half=Math.min(7*density,getBounds().width()*.16f);
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setColor(0xff202427);paint.setAlpha(185*opacity/255);paint.setStrokeWidth(3.2f*density);
            c.drawLine(x-half,y,x+half,y,paint);
            paint.setColor(palette.lampColor);paint.setAlpha(opacity);paint.setStrokeWidth(1.6f*density);
            c.drawLine(x-half,y,x+half,y,paint);
        }
        if(focused){
            coat(c,palette.panel,245,0,3.5f);
            coat(c,edge,255,1,2);
        }
    }

    @Override public void setAlpha(int alpha){opacity=alpha;invalidateSelf();}
    @Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
