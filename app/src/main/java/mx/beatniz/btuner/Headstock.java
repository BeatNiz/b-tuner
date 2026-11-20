package mx.beatniz.btuner;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;
import android.view.ViewGroup;

/** Six selectable peg buttons. Geometry is mirrored; note identities and text never are. */
final class Headstock extends ViewGroup {
    private final Appearance palette;
    private final boolean inline, leftHanded;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    private final int pitch, inset;
    private int selected=-1;

    Headstock(Context context,Appearance palette,boolean inline,boolean leftHanded){
        super(context);
        this.palette=palette;this.inline=inline;this.leftHanded=leftHanded;
        float density=getResources().getDisplayMetrics().density;
        pitch=Math.round(54*density*Math.max(1,getResources().getConfiguration().fontScale));
        inset=Math.round(14*density);
        setWillNotDraw(false);
    }
    void select(int index){selected=index;invalidate();}
    private int rows(){return inline?6:3;}
    private int rowOf(int i){return inline?5-i:i<3?2-i:i-3;}
    private boolean bassSide(int i){return inline || i<3;}
    private float reflected(float x){return leftHanded?getWidth()-x:x;}
    private float postX(int i){
        if(inline)return getWidth()*(.42f+.032f*i);
        return getWidth()*(bassSide(i)?.37f:.63f);
    }
    @Override protected void onMeasure(int widthSpec,int heightSpec){
        int width=MeasureSpec.getSize(widthSpec);
        int w=MeasureSpec.makeMeasureSpec(Math.round(width*.25f),MeasureSpec.EXACTLY);
        int h=MeasureSpec.makeMeasureSpec(pitch-inset/3,MeasureSpec.EXACTLY);
        for(int i=0;i<getChildCount();i++)getChildAt(i).measure(w,h);
        setMeasuredDimension(width,rows()*pitch+2*inset);
    }
    @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
        for(int i=0;i<getChildCount();i++){
            View v=getChildAt(i);
            int x=Math.round(reflected(getWidth()*(bassSide(i)?.14f:.86f))-v.getMeasuredWidth()/2f);
            int y=inset+rowOf(i)*pitch+(pitch-v.getMeasuredHeight())/2;
            v.layout(x,y,x+v.getMeasuredWidth(),y+v.getMeasuredHeight());
        }
    }
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);
        float w=getWidth(),h=getHeight(),d=getResources().getDisplayMetrics().density;
        c.save();
        if(leftHanded){c.translate(w,0);c.scale(-1,1);}
        // Draw in right-handed coordinates; Android draws the accessible buttons separately.
        path.reset();path.moveTo(.40f*w,h);path.lineTo(.40f*w,h-inset);
        path.cubicTo(.40f*w,h-2*inset,.30f*w,h-2*inset,.30f*w,h-3*inset);
        if(inline){
            path.lineTo(.52f*w,2*inset);path.cubicTo(.55f*w,-inset,.73f*w,0,.71f*w,2*inset);
            path.lineTo(.63f*w,h-3*inset);
        }else{
            path.lineTo(.30f*w,inset);path.quadTo(.30f*w,0,.37f*w,inset*.4f);
            path.quadTo(.50f*w,1.3f*inset,.63f*w,inset*.4f);path.quadTo(.70f*w,0,.70f*w,inset);
            path.lineTo(.70f*w,h-3*inset);
        }
        path.quadTo(.60f*w,h-2*inset,.60f*w,h-inset);path.lineTo(.60f*w,h);path.close();
        paint.setStyle(Paint.Style.FILL);paint.setColor(palette.tile);c.drawPath(path,paint);
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.5f*d);paint.setColor(palette.border);c.drawPath(path,paint);
        paint.setStyle(Paint.Style.FILL);
        for(int i=0;i<6;i++){
            float x=postX(i), y=inset+(rowOf(i)+.5f)*pitch;
            paint.setColor(i==selected?palette.accent:palette.muted);paint.setStrokeWidth(2*d);
            c.drawLine((bassSide(i)?.24f:.76f)*w,y,x,y,paint);
            float nut=(.42f+.032f*i)*w;
            paint.setStrokeWidth((1.65f-.15f*i)*d);
            c.drawLine(nut,h,nut,h-inset,paint);c.drawLine(nut,h-inset,x,y,paint);
            c.drawCircle(x,y,4.6f*d,paint);paint.setColor(palette.panel);c.drawCircle(x,y,2*d,paint);
        }
        paint.setStrokeWidth(3*d);paint.setColor(palette.muted);
        c.drawLine(.403f*w,h-inset,.597f*w,h-inset,paint);
        c.restore();
    }
}
