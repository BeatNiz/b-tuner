package mx.beatniz.btuner;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;
import android.view.ViewGroup;

/** Selectable peg buttons. Geometry is mirrored; note identities and text never are. */
final class Headstock extends ViewGroup {
    private final Appearance palette;
    private final boolean inline, leftHanded;
    private final PegLayout layout;
    private final int left, count;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    private final int pitch, inset;
    private int selected=-1;

    Headstock(Context context,Appearance palette,PegLayout layout,int left,boolean leftHanded){
        super(context);
        this.palette=palette;this.layout=layout;this.count=layout.strings;this.left=left;this.inline=left==count;this.leftHanded=leftHanded;
        float density=getResources().getDisplayMetrics().density;
        pitch=Math.round(54*density*Math.max(1,getResources().getConfiguration().fontScale));
        inset=Math.round(14*density);
        setWillNotDraw(false);
    }
    void select(int index){selected=index;invalidate();}
    private boolean banjo(){return layout.form==PegLayout.Form.SHORT_FIFTH;}
    boolean harp(){return layout.form==PegLayout.Form.HARP;}
    private int rows(){return banjo()?3:Math.max(left,count-left);}
    private boolean bassSide(int i){return i<left+(banjo()?1:0);}
    private int rowOf(int i){
        if(banjo())return i==0?2:i<=2?2-i:i-3;
        return bassSide(i)?left-1-i:i-left;
    }
    private float postY(int i){
        float stagger=layout.form==PegLayout.Form.SCROLL?(bassSide(i)?-.08f:.08f):0;
        return inset+(rowOf(i)+.5f+stagger)*pitch;
    }
    private float reflected(float x){return leftHanded?getWidth()-x:x;}
    private float postX(int i){
        if(banjo() && i==0)return getWidth()*.405f;
        if(inline)return getWidth()*(.42f+.16f*i/(count-1));
        return getWidth()*(bassSide(i)?.37f:.63f);
    }
    @Override protected void onMeasure(int widthSpec,int heightSpec){
        int width=harp()?count*pitch:MeasureSpec.getSize(widthSpec);
        int w=MeasureSpec.makeMeasureSpec(harp()?pitch-2:Math.round(width*.25f),MeasureSpec.EXACTLY);
        int h=MeasureSpec.makeMeasureSpec(pitch-inset/3,MeasureSpec.EXACTLY);
        for(int i=0;i<getChildCount();i++)getChildAt(i).measure(w,h);
        setMeasuredDimension(width,harp()?3*pitch:rows()*pitch+2*inset);
    }
    @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
        for(int i=0;i<getChildCount();i++){
            View v=getChildAt(i);
            int x=Math.round(reflected(harp()?(i+.5f)*pitch:getWidth()*(bassSide(i)?.14f:.86f))-v.getMeasuredWidth()/2f);
            int y=harp()?0:Math.round(postY(i)-v.getMeasuredHeight()/2f);
            v.layout(x,y,x+v.getMeasuredWidth(),y+v.getMeasuredHeight());
        }
    }
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);
        float w=getWidth(),h=getHeight(),d=getResources().getDisplayMetrics().density;
        c.save();
        if(leftHanded){c.translate(w,0);c.scale(-1,1);}
        if(harp()){
            for(int i=0;i<count;i++){
                float x=(i+.5f)*pitch;
                float y=pitch*(1.25f+.32f*(float)Math.sin(Math.PI*i/(count-1)));
                paint.setColor(palette.border);paint.setStrokeWidth(inset*.42f);
                if(i<count-1)c.drawLine(x,y,x+pitch,pitch*(1.25f+.32f*(float)Math.sin(Math.PI*(i+1)/(count-1))),paint);
                paint.setColor(i==selected?palette.accent:palette.muted);paint.setStrokeWidth(d*1.5f);
                c.drawLine(x,pitch,x,h-inset-i*pitch*.027f,paint);c.drawCircle(x,y,4*d,paint);
            }
            paint.setColor(palette.border);paint.setStrokeWidth(inset*.42f);
            c.drawLine(pitch*.5f,h-inset,w-pitch*.5f,h-inset-(count-1)*pitch*.027f,paint);
            c.restore();return;
        }
        float nutY=h-inset-(banjo()?pitch:0);
        float neckHeight=nutY+inset;
        // Draw in right-handed coordinates; Android draws the accessible buttons separately.
        path.reset();path.moveTo(.40f*w,h);path.lineTo(.40f*w,nutY);
        path.cubicTo(.40f*w,neckHeight-2*inset,.30f*w,neckHeight-2*inset,.30f*w,neckHeight-3*inset);
        if(inline){
            path.lineTo(.52f*w,2*inset);path.cubicTo(.55f*w,-inset,.73f*w,0,.71f*w,2*inset);
            path.lineTo(.63f*w,neckHeight-3*inset);
        }else{
            path.lineTo(.30f*w,inset);path.quadTo(.30f*w,0,.37f*w,inset*.4f);
            path.quadTo(.50f*w,1.3f*inset,.63f*w,inset*.4f);path.quadTo(.70f*w,0,.70f*w,inset);
            path.lineTo(.70f*w,neckHeight-3*inset);
        }
        path.quadTo(.60f*w,neckHeight-2*inset,.60f*w,nutY);path.lineTo(.60f*w,h);path.close();
        paint.setStyle(Paint.Style.FILL);paint.setColor(palette.tile);c.drawPath(path,paint);
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.5f*d);paint.setColor(palette.border);c.drawPath(path,paint);
        paint.setStyle(Paint.Style.FILL);
        if(layout.form==PegLayout.Form.SCROLL){
            paint.setColor(palette.border);c.drawOval(.435f*w,0,.565f*w,1.7f*inset,paint);
            paint.setColor(palette.tile);c.drawCircle(.5f*w,.8f*inset,.33f*inset,paint);
        }
        for(int i=0;i<count;i++){
            float x=postX(i), y=postY(i);
            paint.setColor(i==selected?palette.accent:palette.muted);paint.setStrokeWidth((i==selected?3:1.5f)*d);
            c.drawLine((bassSide(i)?.24f:.76f)*w,y,x,y,paint);
            float nut=(.42f+.16f*i/(count-1))*w;
            paint.setStrokeWidth((i==selected?2.8f:1.65f-.75f*i/(count-1))*d);
            float start=banjo() && i==0?y:nutY;
            c.drawLine(nut,h,nut,start,paint);c.drawLine(nut,start,x,y,paint);
            c.drawCircle(x,y,(i==selected?6:4.6f)*d,paint);paint.setColor(palette.panel);c.drawCircle(x,y,2*d,paint);
        }
        paint.setStrokeWidth(3*d);paint.setColor(palette.muted);
        c.drawLine(.403f*w,nutY,.597f*w,nutY,paint);
        c.restore();
    }
}
