package mx.beatniz.btuner;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Shader;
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
    private final LinearGradient metal, grip;
    private final Path washer=new Path(),wing=new Path();
    private final boolean friction;
    private int selected=-1;

    Headstock(Context context,Appearance palette,PegLayout layout,int left,boolean leftHanded){
        super(context);
        this.palette=palette;this.layout=layout;this.count=layout.strings;this.left=left;this.inline=left==count;this.leftHanded=leftHanded;
        friction=layout.form==PegLayout.Form.SCROLL;
        metal=new LinearGradient(0,-1,0,1,new int[]{palette.border,palette.muted,palette.tile,palette.border},
            new float[]{0,.28f,.72f,1},Shader.TileMode.CLAMP);
        grip=new LinearGradient(0,-1,.38f,1,new int[]{palette.muted,palette.border,palette.tile},
            new float[]{0,.38f,1},Shader.TileMode.CLAMP);
        for(int k=0;k<6;k++){
            double angle=k*Math.PI/3;
            float x=(float)Math.cos(angle),y=(float)Math.sin(angle);
            if(k==0)washer.moveTo(x,y);else washer.lineTo(x,y);
        }
        washer.close();
        // Front view of the tuner key, with a narrow waist at the shaft.
        wing.moveTo(-.86f,-.96f);
        wing.cubicTo(-.25f,-1.12f,.88f,-.68f,.94f,-.35f);
        wing.quadTo(1.07f,0,.94f,.35f);
        wing.cubicTo(.88f,.68f,-.25f,1.12f,-.86f,.96f);
        wing.quadTo(-1.14f,0,-.86f,-.96f);wing.close();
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
    private void drawKey(Canvas c,int i,float x,float y,float d){
        float sign=bassSide(i)?1:-1;
        float edge=(bassSide(i)?.265f:.735f)*getWidth();
        float center=edge+sign*3*d;
        paint.setColor(palette.border);
        paint.setStrokeWidth(4*d);
        c.drawLine(center,y,x,y,paint);
        paint.setColor(palette.muted);
        paint.setStrokeWidth(d);
        c.drawLine(center,y-d,x,y-d,paint);
        c.save();
        c.translate(center,y);
        c.scale(sign*(friction?6.5f:5.4f)*d,(friction?11:9)*d);
        paint.setColor(0xffffffff);
        paint.setShader(friction?grip:metal);
        if(friction)c.drawOval(-1,-1,1,1,paint);else c.drawPath(wing,paint);
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(.15f);
        paint.setColor(i==selected?palette.accent:palette.border);
        if(friction)c.drawOval(-1,-1,1,1,paint);else c.drawPath(wing,paint);
        paint.setStyle(Paint.Style.FILL);
        c.restore();
    }

    private void drawPost(Canvas c,float x,float y,float radius,boolean active){
        c.save();
        c.translate(x,y);c.scale(radius,radius);
        paint.setColor(palette.panel);
        c.drawCircle(.05f,.14f,1.04f,paint);
        paint.setColor(active?palette.accent:palette.border);
        if(friction || harp())c.drawCircle(0,0,1,paint);else c.drawPath(washer,paint);
        paint.setColor(0xffffffff);
        paint.setShader(friction?grip:metal);
        c.drawCircle(0,0,.78f,paint);
        paint.setShader(null);
        if(harp()){
            c.rotate(30);
            paint.setColor(palette.tile);c.drawRect(-.4f,-.4f,.4f,.4f,paint);
            paint.setColor(palette.muted);c.drawRect(-.4f,-.4f,.4f,-.18f,paint);
        }else{
            paint.setColor(palette.panel);c.drawCircle(0,0,.38f,paint);
            paint.setColor(active?palette.accent:palette.muted);paint.setStrokeWidth(.15f);
            c.drawLine(-.50f,.33f,.19f,-.12f,paint);
        }
        c.restore();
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
                c.drawLine(x,pitch,x,h-inset-i*pitch*.027f,paint);
                drawPost(c,x,y,(i==selected?6:5)*d,i==selected);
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
            drawKey(c,i,x,y,d);
            paint.setColor(i==selected?palette.accent:palette.muted);
            float nut=(.42f+.16f*i/(count-1))*w;
            paint.setStrokeWidth((i==selected?2.8f:1.65f-.75f*i/(count-1))*d);
            float start=banjo() && i==0?y:nutY;
            c.drawLine(nut,h,nut,start,paint);c.drawLine(nut,start,x,y,paint);
            drawPost(c,x,y,(i==selected?7.4f:6.4f)*d,i==selected);
        }
        paint.setStrokeWidth(3*d);paint.setColor(palette.muted);
        c.drawLine(.403f*w,nutY,.597f*w,nutY,paint);
        c.restore();
    }
}
