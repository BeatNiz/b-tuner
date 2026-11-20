package mx.beatniz.btuner;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.SystemClock;
import android.view.GestureDetector;
import android.view.MotionEvent;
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
    private enum Shape { SOLID, SLOTTED, PADDLE, COMPACT, CROWN, LEAF, SCROLL }
    private final Shape shape;
    private final boolean friction, paired;
    private static final float MIN_GAUGE=.8f, MAX_GAUGE=2.6f;
    private static final float THIN_PERIOD_MS=106f, THICK_PERIOD_MS=184f;
    private final float[] gauges;
    private final android.graphics.Matrix geometry=new android.graphics.Matrix();
    private final Path body=new Path();
    private int selected=-1;
    private long pluckStart;
    private int pluckDuration;
    // Audio normally arrives every ~93 ms. Let a late frame arrive before fading out.
    private static final int LEVEL_HOLD_MS=140, LEVEL_FADE_MS=130;
    private long levelAt=-1;
    private float fromLevel, targetLevel;
    private final GestureDetector stringTaps;

    Headstock(Context context,Appearance palette,PegLayout layout,int left,boolean leftHanded,String instrument,String variant,int[] notes){
        super(context);
        this.palette=palette;this.layout=layout;this.count=layout.strings;this.left=left;this.inline=left==count;this.leftHanded=leftHanded;
        friction=layout.form==PegLayout.Form.SCROLL;
        shape=shapeFor(instrument,variant);
        paired=instrument.equals("Bajo sexto") || instrument.equals("Bajo quinto") || instrument.equals("Charango") ||
            instrument.equals("Mandolina") || (instrument.equals("Guitarra") && count==12);
        gauges=new float[count];
        for(int i=0;i<count;i++)gauges[i]=Math.max(MIN_GAUGE,Math.min(MAX_GAUGE,1.45f*(float)Math.pow(2,(50-notes[i])/36.0)));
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
        stringTaps=new GestureDetector(context,new GestureDetector.SimpleOnGestureListener(){
            private int pressed;
            @Override public boolean onDown(MotionEvent e){
                pressed=stringAt(e);
                return pressed>=0;
            }
            @Override public boolean onSingleTapUp(MotionEvent e){
                return pressed>=0 && pressed==stringAt(e) && getChildAt(pressed).performClick();
            }
        });
        stringTaps.setIsLongpressEnabled(false);
        setWillNotDraw(false);
    }
    private Shape shapeFor(String instrument,String variant){
        if(friction)return Shape.SCROLL;
        if(inline)return Shape.PADDLE;
        switch(instrument){
            case "Banjo":return Shape.CROWN;
            case "Mandolina":case "Charango":return Shape.LEAF;
            case "Ukelele (ukulele)":case "Cuatro venezolano":return Shape.COMPACT;
            case "Guitarra":return count==6 && variant.equals("Acústica")?Shape.SLOTTED:Shape.SOLID;
            case "Guitalele":case "Requinto":case "Bajo sexto":case "Bajo quinto":return Shape.SLOTTED;
            default:return Shape.SOLID;
        }
    }
    void select(int index){
        if(index!=selected)damp();
        selected=index;
        invalidate();
    }
    void pluck(int index,int durationMs){
        select(index);
        damp();
        if(!motionEnabled())return;
        pluckStart=SystemClock.uptimeMillis();
        pluckDuration=durationMs;
    }
    private boolean motionEnabled(){
        if(android.os.Build.VERSION.SDK_INT>=26)return android.animation.ValueAnimator.areAnimatorsEnabled();
        return android.provider.Settings.Global.getFloat(getContext().getContentResolver(),
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,1f)!=0;
    }
    void followStringLevel(double rms){
        if(selected<0 || !motionEnabled()){damp();return;}
        long now=SystemClock.uptimeMillis();
        if(levelAt<0 || now-levelAt>=LEVEL_HOLD_MS+LEVEL_FADE_MS){
            fromLevel=0;
            pluckStart=now;
        }else fromLevel=microphoneEnvelope(now);
        // Compress 16-bit PCM levels so a quiet string is visible and loud attacks stay subtle.
        targetLevel=(float)Math.sqrt(rms/(rms+2000.0));
        levelAt=now;
        pluckDuration=0;
        invalidate();
    }
    private float microphoneEnvelope(long now){
        long age=now-levelAt;
        float ramp=Math.min(1f,age/(targetLevel>fromLevel?36f:84f));
        float level=fromLevel+(targetLevel-fromLevel)*ramp;
        float fade=Math.max(0f,1f-Math.max(0L,age-LEVEL_HOLD_MS)/(float)LEVEL_FADE_MS);
        return level*fade;
    }
    void damp(){
        if(pluckDuration==0 && levelAt<0)return;
        pluckDuration=0;
        levelAt=-1;
        invalidate();
    }
    private float displacement(float density){
        long now=SystemClock.uptimeMillis();
        long elapsed=now-pluckStart;
        float amplitude;
        if(levelAt>=0){
            if(now-levelAt>=LEVEL_HOLD_MS+LEVEL_FADE_MS){levelAt=-1;return 0;}
            amplitude=microphoneEnvelope(now);
        }else{
            if(elapsed>=pluckDuration){pluckDuration=0;return 0;}
            float remaining=1f-(float)elapsed/pluckDuration;
            amplitude=remaining*remaining;
        }
        postInvalidateOnAnimation();
        float thickness=(gauges[selected]-MIN_GAUGE)/(MAX_GAUGE-MIN_GAUGE);
        float periodMs=THIN_PERIOD_MS+thickness*(THICK_PERIOD_MS-THIN_PERIOD_MS);
        return (float)Math.sin(elapsed*2*Math.PI/periodMs)*amplitude*(paired?1.4f:2.3f)*density;
    }
    @Override protected void onDetachedFromWindow(){
        damp();
        super.onDetachedFromWindow();
    }
    @Override public boolean onTouchEvent(MotionEvent event){return stringTaps.onTouchEvent(event);}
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
        float spread=friction?.068f:shape==Shape.COMPACT?.095f:.13f;
        return getWidth()*(.5f+(bassSide(i)?-spread:spread));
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
    private void drawBody(Canvas c,float w,float h,float nutY,float d){
        // Design coordinates use a 100-wide face with the nut at y=100.
        body.rewind();body.moveTo(40,100);
        body.quadTo(40,96,35,91);
        switch(shape){
            case PADDLE:
                body.cubicTo(30,85,34,69,38,57);body.lineTo(51,13);
                body.cubicTo(54,-2,72,-3,72,12);body.cubicTo(74,25,60,28,61,40);
                body.cubicTo(61,62,69,80,60,94);break;
            case SCROLL:
                body.cubicTo(39,78,38,48,40,28);body.quadTo(37,17,44,12);
                body.cubicTo(40,-3,60,-3,56,12);body.quadTo(63,17,60,28);
                body.cubicTo(62,48,61,78,65,91);break;
            case CROWN:
                body.cubicTo(27,85,39,72,33,61);body.quadTo(27,53,33,43);
                body.quadTo(40,32,32,19);body.lineTo(39,8);body.quadTo(44,14,50,1);
                body.quadTo(56,14,61,8);body.lineTo(68,19);body.quadTo(60,32,67,43);
                body.quadTo(73,53,67,61);body.cubicTo(61,72,73,85,65,91);break;
            case LEAF:
                body.cubicTo(29,71,29,35,37,17);body.quadTo(43,14,50,1);
                body.quadTo(57,14,63,17);body.cubicTo(71,35,71,71,65,91);break;
            case COMPACT:
                body.cubicTo(36,75,34,42,36,15);body.quadTo(37,5,50,5);
                body.quadTo(63,5,64,15);body.cubicTo(66,42,64,75,65,91);break;
            case SLOTTED:
                body.lineTo(30,15);body.quadTo(30,8,36,8);body.quadTo(40,10,43,5);
                body.quadTo(50,-1,57,5);body.quadTo(60,10,64,8);body.quadTo(70,8,70,15);
                body.lineTo(65,91);break;
            default:
                body.lineTo(30,12);body.lineTo(35,4);body.quadTo(50,13,65,4);
                body.lineTo(70,12);body.lineTo(65,91);
        }
        body.quadTo(60,96,60,100);body.lineTo(60,h*100/nutY);
        body.lineTo(40,h*100/nutY);body.close();
        geometry.setScale(w/100,nutY/100);body.transform(geometry);
        paint.setStyle(Paint.Style.FILL);paint.setColor(palette.tile);c.drawPath(body,paint);
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.4f*d);paint.setColor(palette.border);c.drawPath(body,paint);
        paint.setStyle(Paint.Style.FILL);
        if(shape==Shape.SLOTTED){
            for(float x=.38f;x<.64f;x+=.24f){
                paint.setColor(palette.border);c.drawRoundRect((x-.024f)*w,nutY*.16f,(x+.024f)*w,nutY*.86f,5*d,5*d,paint);
                paint.setColor(palette.background);c.drawRoundRect((x-.019f)*w,nutY*.17f,(x+.019f)*w,nutY*.85f,4*d,4*d,paint);
            }
        }else if(friction){
            paint.setColor(palette.background);
            c.drawRoundRect(.455f*w,nutY*.26f,.545f*w,nutY*.83f,4*d,4*d,paint);
            paint.setColor(palette.border);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.6f*d);
            c.drawArc(.453f*w,nutY*.025f,.547f*w,nutY*.14f,-40,325,false,paint);
            c.drawArc(.477f*w,nutY*.05f,.528f*w,nutY*.115f,140,250,false,paint);
            paint.setStyle(Paint.Style.FILL);
        }
    }

    private float harpPinY(int i){
        return pitch*(1.25f+.32f*(float)Math.sin(Math.PI*i/(count-1)));
    }

    private float nutX(int i,float width){
        float index=paired?i/2+(i%2-.5f)*.27f:i;
        float fraction=paired?(index+.135f)/(count/2-1+.27f):index/(count-1);
        return width*(.412f+.176f*fraction);
    }
    private float nutY(){return getHeight()-1.7f*inset-(banjo()?pitch:0);}
    private float bendY(int i){return banjo() && i==0?postY(i):nutY();}
    private float harpFootY(int i){return getHeight()-inset-i*pitch*.027f;}
    private int stringAt(MotionEvent event){
        float x=reflected(event.getX()),y=event.getY();
        float nearest=8*getResources().getDisplayMetrics().density;
        int hit=-1;
        for(int i=0;i<count;i++){
            float lineX;
            if(harp()){
                if(y<harpPinY(i) || y>harpFootY(i))continue;
                lineX=(i+.5f)*pitch;
            }else{
                float top=postY(i),bend=bendY(i);
                if(y<top)continue;
                lineX=nutX(i,getWidth());
                if(y<bend)lineX+=(postX(i)-lineX)*(bend-y)/(bend-top);
            }
            float distance=Math.abs(x-lineX);
            if(distance<nearest){nearest=distance;hit=i;}
        }
        return hit;
    }
    // Both ends stay fixed. The midpoint of a quadratic moves half its control offset.
    private void stringSpan(float x1,float y1,float x2,float y2,float offset){
        if(offset==0){path.lineTo(x2,y2);return;}
        path.quadTo((x1+x2)*.5f+2*offset,(y1+y2)*.5f,x2,y2);
    }
    private void drawString(Canvas c,int i,float x,float y,float nut,float nutY,float h,float d,float offset){
        float thickness=gauges[i]*d;
        paint.setColor(i==selected?palette.accent:palette.muted);
        paint.setStrokeWidth(thickness+(i==selected?.95f*d:0));
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStyle(Paint.Style.STROKE);
        path.rewind();path.moveTo(nut,h);
        float bend=bendY(i);
        stringSpan(nut,h,nut,bend,offset*.65f);
        stringSpan(nut,bend,x,y,offset);
        c.drawPath(path,paint);
        paint.setStyle(Paint.Style.FILL);
        if(gauges[i]>1.5f && i!=selected){
            paint.setStrokeWidth(.45f*d);paint.setColor(palette.border);
            for(float at=nutY+2*d;at<h;at+=3.4f*d)
                c.drawLine(nut-thickness*.36f,at+d*.5f,nut+thickness*.36f,at-d*.5f,paint);
        }
        paint.setStrokeCap(Paint.Cap.BUTT);
    }
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);
        float w=getWidth(),h=getHeight(),d=getResources().getDisplayMetrics().density;
        float offset=displacement(d);
        c.save();
        if(leftHanded){c.translate(w,0);c.scale(-1,1);}
        if(harp()){
            float first=pitch*.5f,last=w-first,pillar=first-pitch*.3f;
            float foot=h-inset,tip=foot-(count-1)*pitch*.027f;
            // The curved neck carries the pins above the sloping soundboard.
            path.rewind();path.moveTo(pillar,foot);path.lineTo(pillar,1.25f*pitch);path.lineTo(first,harpPinY(0));
            for(int i=1;i<count;i++)path.lineTo(first+i*pitch,harpPinY(i));
            paint.setColor(palette.border);paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setStrokeWidth(inset*.75f);paint.setStyle(Paint.Style.STROKE);c.drawPath(path,paint);
            paint.setColor(palette.tile);paint.setStrokeWidth(inset*.5f);c.drawPath(path,paint);
            paint.setStyle(Paint.Style.FILL);
            path.rewind();path.moveTo(pillar,foot);path.lineTo(last,tip);
            path.lineTo(last,tip+3*d);path.lineTo(pillar,foot+inset*.8f);path.close();
            paint.setColor(palette.border);c.drawPath(path,paint);
            for(int i=0;i<count;i++){
                float x=first+i*pitch,y=harpPinY(i);
                paint.setColor(i==selected?palette.accent:palette.muted);
                paint.setStrokeWidth((gauges[i]+(i==selected?.95f:0))*d);
                paint.setStyle(Paint.Style.STROKE);
                path.rewind();path.moveTo(x,y);
                stringSpan(x,y,x,harpFootY(i),i==selected?offset:0);
                c.drawPath(path,paint);paint.setStyle(Paint.Style.FILL);
                drawPost(c,x,y,(i==selected?6:5)*d,i==selected);
            }
            c.restore();return;
        }
        float nutY=nutY();
        drawBody(c,w,h,nutY,d);
        paint.setColor(palette.border);
        c.drawRoundRect(.40f*w,nutY-2*d,.60f*w,nutY+2*d,d,d,paint);
        for(int i=0;i<count;i++)drawKey(c,i,postX(i),postY(i),d);
        for(int i=0;i<count;i++)if(i!=selected)drawString(c,i,postX(i),postY(i),nutX(i,w),nutY,h,d,0);
        if(selected>=0 && selected<count)
            drawString(c,selected,postX(selected),postY(selected),nutX(selected,w),nutY,h,d,offset);
        for(int i=0;i<count;i++)drawPost(c,postX(i),postY(i),(i==selected?7.4f:6.4f)*d,i==selected);
        c.restore();
    }
}
