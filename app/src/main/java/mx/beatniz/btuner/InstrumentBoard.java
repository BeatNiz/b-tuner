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
    private final Path path=new Path();
    private final float d;
    InstrumentBoard(Context context,Appearance palette,String instrument,boolean leftHanded){
        super(context);this.palette=palette;this.instrument=instrument;this.leftHanded=leftHanded;
        percussion=InstrumentModel.kind(instrument)==InstrumentModel.Kind.PERCUSSION;
        d=getResources().getDisplayMetrics().density;setWillNotDraw(false);
        setContentDescription(I18n.t(instrument));
    }
    @Override protected void onMeasure(int widthSpec,int heightSpec){
        int n=Math.max(1,getChildCount()),w=Math.max(MeasureSpec.getSize(widthSpec),Math.round(n*(percussion?92:82)*d));
        int h=Math.round((percussion?160:145)*d);
        for(int i=0;i<getChildCount();i++)getChildAt(i).measure(MeasureSpec.makeMeasureSpec(w/n-Math.round(8*d),MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(Math.round(64*d),MeasureSpec.EXACTLY));
        setMeasuredDimension(w,h);
    }
    @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
        float cell=getWidth()/(float)Math.max(1,getChildCount());
        for(int i=0;i<getChildCount();i++){
            View v=getChildAt(i);int slot=leftHanded?getChildCount()-1-i:i;
            int x=Math.round(cell*(slot+.5f)-v.getMeasuredWidth()/2f),y=Math.round((percussion?35:76)*d);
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
        if(!percussion){drawWind(c,Math.min(getWidth(),440*d));}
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
    private void drawWind(Canvas c,float width){
        float x=getScrollX()+width*.5f;
        c.save();c.translate(x-100*d,5*d);c.scale(d,d);
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeWidth(7);
        paint.setShader(new LinearGradient(0,10,0,60,new int[]{palette.border,palette.ink,palette.border},null,Shader.TileMode.CLAMP));
        path.reset();
        switch(instrument){
            case "Flauta traversa":case "Clarinete":path.moveTo(20,30);path.lineTo(174,30);break;
            case "Saxofón":path.moveTo(65,10);path.cubicTo(98,2,98,22,96,38);path.cubicTo(90,65,127,68,135,37);break;
            case "Corno":c.drawOval(62,12,122,65,paint);path.moveTo(95,14);path.lineTo(144,14);path.lineTo(156,50);break;
            case "Trombón":path.moveTo(35,16);path.lineTo(165,16);path.quadTo(190,16,175,42);path.lineTo(30,42);break;
            default:path.moveTo(38,22);path.lineTo(153,22);path.lineTo(153,50);path.lineTo(70,50);path.quadTo(55,50,55,35);path.lineTo(175,35);break;
        }
        c.drawPath(path,paint);paint.setShader(null);paint.setColor(palette.accent);paint.setStrokeWidth(2);
        if(instrument.equals("Saxofón")){
            for(int i=0;i<3;i++)c.drawCircle(99,22+i*8,2.7f,paint);
            path.reset();path.moveTo(128,41);path.lineTo(124,23);path.lineTo(154,28);path.lineTo(141,45);path.close();
            paint.setColor(palette.border);paint.setStyle(Paint.Style.FILL);c.drawPath(path,paint);
            paint.setColor(palette.ink);paint.setStyle(Paint.Style.STROKE);c.drawOval(121,20,157,30,paint);
        }else{
            for(int i=0;i<5;i++)c.drawCircle(60+i*18,30,2.7f,paint);
            if(!instrument.equals("Flauta traversa")){
                paint.setColor(palette.ink);path.reset();path.moveTo(170,27);path.lineTo(188,15);path.lineTo(188,51);path.lineTo(170,38);c.drawPath(path,paint);
                c.drawOval(184,15,192,51,paint);
            }
        }
        c.restore();paint.setStyle(Paint.Style.FILL);
    }
}
