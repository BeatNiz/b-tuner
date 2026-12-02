package mx.beatniz.btuner;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

/** Accessible touch targets with percussion shells or wind tubing, shared by home, PB and ear mode. */
final class InstrumentBoard extends ViewGroup {
    private final Appearance palette;
    private final String instrument;
    private final boolean percussion,leftHanded;
    private final Paint paint=new Paint(3);
    private InstrumentPortrait portrait;
    void attachPortrait(InstrumentPortrait view){portrait=view;}
    private final float d;
    InstrumentBoard(Context context,Appearance palette,String instrument,boolean leftHanded){
        super(context);this.palette=palette;this.instrument=instrument;this.leftHanded=leftHanded;
        percussion=InstrumentModel.kind(instrument)==InstrumentModel.Kind.PERCUSSION;
        d=getResources().getDisplayMetrics().density;setWillNotDraw(false);
        setContentDescription(I18n.t(instrument));
    }
    @Override protected void onMeasure(int widthSpec,int heightSpec){
        int n=Math.max(1,getChildCount()),w=Math.max(MeasureSpec.getSize(widthSpec),Math.round(n*(percussion?92:82)*d));
        int h=Math.round((percussion?160:74)*d);
        for(int i=0;i<getChildCount();i++)getChildAt(i).measure(MeasureSpec.makeMeasureSpec(w/n-Math.round(8*d),MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(Math.round(64*d),MeasureSpec.EXACTLY));
        setMeasuredDimension(w,h);
    }
    @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
        float cell=getWidth()/(float)Math.max(1,getChildCount());
        for(int i=0;i<getChildCount();i++){
            View v=getChildAt(i);int slot=leftHanded?getChildCount()-1-i:i;
            int x=Math.round(cell*(slot+.5f)-v.getMeasuredWidth()/2f),y=Math.round((percussion?35:5)*d);
            v.layout(x,y,x+v.getMeasuredWidth(),y+v.getMeasuredHeight());
        }
    }
    void style(TextView key,boolean selected,boolean lit){
        key.setSelected(selected);key.setActivated(lit);
        key.setTextColor(lit?palette.accent:palette.ink);key.setBackground(null);
        invalidate();
    }
    @Override protected void onDraw(Canvas c){
        float cell=getWidth()/(float)Math.max(1,getChildCount());
        if(portrait!=null){
            boolean active=false;
            for(int i=0;i<getChildCount();i++)active|=getChildAt(i).isSelected();
            portrait.windActive(active);
        }
        for(int i=0;i<getChildCount();i++){
            View key=getChildAt(i);float x=(key.getLeft()+key.getRight())*.5f;
            int rim=key.isActivated()?palette.accent:palette.border;
            if(percussion){
                float radius=cell*(.43f-.035f*i),y=64*d,bottom=instrument.equals("Congas")?145*d:118*d;
                paint.setStyle(Paint.Style.FILL);
                paint.setShader(new LinearGradient(x-radius,0,x+radius,0,new int[]{palette.border,palette.tile,palette.border},null,Shader.TileMode.CLAMP));
                c.drawRoundRect(x-radius,y,x+radius,bottom,16*d,16*d,paint);paint.setShader(null);
                if(instrument.equals("Timbales orquestales"))c.drawOval(x-radius,y,x+radius,bottom+8*d,paint);
                if(instrument.equals("Tabla")){
                    paint.setColor(palette.border);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(d);
                    for(int strap=-2;strap<=2;strap++)c.drawLine(x+strap*radius*.32f,y,x+strap*radius*.27f,bottom,paint);
                    paint.setStyle(Paint.Style.FILL);
                }
                paint.setColor(palette.tile);c.drawOval(x-radius,y-radius*.62f,x+radius,y+radius*.62f,paint);
                paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(3*d);paint.setColor(rim);
                c.drawOval(x-radius,y-radius*.62f,x+radius,y+radius*.62f,paint);
                paint.setStrokeWidth(d);paint.setAlpha(100);
                c.drawOval(x-radius+5*d,y-radius*.62f+4*d,x+radius-5*d,y+radius*.62f-4*d,paint);
                for(int lug=-1;lug<=1;lug+=2)c.drawLine(x+lug*radius*.83f,y+radius*.48f,x+lug*radius*.83f,bottom-8*d,paint);
                paint.setAlpha(255);
            }else{
                paint.setStyle(Paint.Style.FILL);paint.setColor(palette.tile);
                c.drawRoundRect(key.getLeft(),key.getTop(),key.getRight(),key.getBottom(),10*d,10*d,paint);
                paint.setStyle(Paint.Style.STROKE);paint.setColor(rim);paint.setStrokeWidth(key.isSelected()?2*d:d);
                c.drawRoundRect(key.getLeft(),key.getTop(),key.getRight(),key.getBottom(),10*d,10*d,paint);
            }
        }
        paint.setStyle(Paint.Style.FILL);
    }
}
