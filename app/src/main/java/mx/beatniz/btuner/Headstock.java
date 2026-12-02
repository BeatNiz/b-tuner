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
    final boolean stringsView;
    private final int[] stringLights;
    private final PegLayout layout;
    private final StringScopeLayout scope;
    private final int left, count;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    private final int pitch, inset;
    private float scopeRowPitch;
    private final LinearGradient metal, grip;
    private final PegMaterials materials;
    private final Paint pinLight=new Paint(Paint.ANTI_ALIAS_FLAG);
    private LinearGradient finish;
    private final boolean bassKeys;
    private final float[] keyX, pinX;
    private float faceWidth,faceLeft;
    private final int woodLight,woodDark;
    private final Path washer=new Path();
    private enum Shape { SOLID, SLOTTED, PADDLE, BASS, COMPACT, CROWN, LEAF, SCROLL }
    private final Shape shape;
    private final boolean scrollBox, friction, paired;
    private static final float MIN_GAUGE=.8f, MAX_GAUGE=2.6f;
    private static final float THIN_PERIOD_MS=106f, THICK_PERIOD_MS=184f;
    private final float[] gauges;
    private final int[] stringColors;
    private final android.graphics.Matrix geometry=new android.graphics.Matrix();
    private final Path body=new Path();
    private final Path slotCutouts=new Path();
    private int selected=-1;
    private InstrumentPortrait portrait;
    void attachPortrait(InstrumentPortrait view){portrait=view;requestLayout();}
    boolean hasPortrait(){return portrait!=null;}
    private final java.util.BitSet confirmed=new java.util.BitSet();
    boolean confirmed(int index){return confirmed.get(index);}
    boolean setConfirmed(java.util.BitSet marks){
        if(confirmed.equals(marks))return false;
        confirmed.clear();confirmed.or(marks);invalidate();return true;
    }
    private long pluckStart;
    private int pluckDuration;
    // Audio normally arrives every ~93 ms. Let a late frame arrive before fading out.
    private static final int LEVEL_HOLD_MS=140, LEVEL_FADE_MS=130;
    private long levelAt=-1;
    private float fromLevel, targetLevel;
    private final GestureDetector stringTaps;

    Headstock(Context context,Appearance palette,PegLayout layout,int left,boolean leftHanded,boolean stringsView,String instrument,String variant,int[] notes){
        super(context);
        scope=new StringScopeLayout(instrument,layout.strings);
        stringLights=new int[layout.strings];
        float[] hsv=new float[3];
        android.graphics.Color.colorToHSV(OpticalReadout.emitter(palette),hsv);
        for(int i=0;i<stringLights.length;i++){
            float hue=(hsv[0]+i*137.508f)%360;
            int color=android.graphics.Color.HSVToColor(new float[]{hue,palette.day?.78f:.62f,palette.day?.53f:.98f});
            stringLights[i]=Appearance.mix(color,palette.accent,.13);
        }
        this.stringsView=stringsView;this.palette=palette;this.layout=layout;this.count=layout.strings;this.left=left;this.inline=left==count;this.leftHanded=leftHanded;
        int hue=palette.lampColor & 0x00ffffff;
        pinLight.setShader(new android.graphics.RadialGradient(0,0,1,
            new int[]{0xff000000|hue,0xc0000000|hue,hue},new float[]{0,.36f,1},Shader.TileMode.CLAMP));
        scrollBox=layout.form==PegLayout.Form.SCROLL;
        bassKeys=instrument.equals("Bajo") || instrument.equals("Contrabajo") || instrument.equals("Tololoche");
        friction=scrollBox && !bassKeys;
        shape=shapeFor(instrument,variant);
        boolean nylon=shape==Shape.COMPACT || instrument.equals("Guitalele") || instrument.equals("Requinto") ||
            instrument.equals("Charango") || (shape==Shape.SLOTTED && instrument.equals("Guitarra"));
        keyX=new float[count];pinX=new float[count];
        boolean lacquer=variant.startsWith("Eléctric") && !friction;
        int buttonResource=harp()?0:friction?R.drawable.peg_ebony:bassKeys?R.drawable.peg_clover:
            shape==Shape.SLOTTED?R.drawable.peg_pearl:R.drawable.peg_nickel;
        materials=new PegMaterials(context,buttonResource,lacquer,palette.theme==Appearance.Theme.ASTRO_SKULL,palette.theme);
        if(InstrumentFinish.enabled(palette.theme)){
            int finish=InstrumentFinish.wood(palette.theme);
            woodDark=Appearance.mix(finish,0xff090b0d,lacquer?.62:.38);
            woodLight=Appearance.mix(finish,palette.day?0xffe4d7b9:0xffaaa99e,lacquer?.36:.23);
        }else if(lacquer){
            woodDark=Appearance.mix(palette.theme.background,0xff292321,.56);
            woodLight=Appearance.mix(palette.theme.border,0xff887563,.55);
        }else{
            woodDark=Appearance.mix(palette.tile,palette.day?0xffa47851:0xff4a2c22,.68);
            woodLight=Appearance.mix(palette.border,palette.day?0xffe5c69a:0xffaa754d,.68);
        }
        paired=InstrumentModel.paired(instrument,count);
        gauges=new float[count];
        stringColors=new int[count];
        for(int i=0;i<count;i++){
            gauges[i]=Math.max(MIN_GAUGE,Math.min(MAX_GAUGE,1.45f*(float)Math.pow(2,(50-notes[i])/36.0)));
            if(harp()){
                int pitchClass=notes[i]%12;
                stringColors[i]=pitchClass==0?(palette.day?0xffa43836:0xffdc7f72):
                    pitchClass==5?(palette.day?0xff365779:0xff84a8ca):palette.muted;
            }else{
                boolean wound=gauges[i]>1.5f;
                stringColors[i]=wound?(bassKeys?0xffb5b5b1:0xffd3b38a):(nylon?0xece8dfce:0xffd9dce1);
            }
        }
        int hardware=InstrumentHardware.metal(palette.theme);
        metal=new LinearGradient(-.35f,-1,.28f,1,new int[]{Appearance.mix(hardware,0xff34383e,.65),
            Appearance.mix(hardware,0xfffafafa,.72),hardware,Appearance.mix(hardware,0xff26292e,.65),
            Appearance.mix(hardware,0xffdadddf,.35)},
            new float[]{0,.22f,.5f,.79f,1},Shader.TileMode.CLAMP);
        grip=new LinearGradient(-.7f,-1,.5f,1,new int[]{0xff42352e,0xff756355,0xff302c2c,0xff211f22},
            new float[]{0,.3f,.72f,1},Shader.TileMode.CLAMP);
        for(int k=0;k<6;k++){
            double angle=k*Math.PI/3;
            float x=(float)Math.cos(angle),y=(float)Math.sin(angle);
            if(k==0)washer.moveTo(x,y);else washer.lineTo(x,y);
        }
        washer.close();
        float density=getResources().getDisplayMetrics().density;
        android.content.res.Configuration window=getResources().getConfiguration();
        boolean compact=window.screenHeightDp<650*Math.min(1.35f,window.fontScale);
        if(compact){
            Paint text=new Paint(Paint.ANTI_ALIAS_FLAG);
            text.setTextSize(android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP,14,getResources().getDisplayMetrics()));
            float line=text.descent()-text.ascent();
            pitch=Math.max(Math.round(48*density),(int)Math.ceil(line*2.32f+4*density));
        }else pitch=Math.round(54*density*Math.max(1,window.fontScale));
        inset=Math.round((compact?9:14)*density);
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
        if(scrollBox)return Shape.SCROLL;
        if(inline)return Shape.PADDLE;
        if(bassKeys)return Shape.BASS;
        switch(instrument){
            case "Banjo":return Shape.CROWN;
            case "Mandolina":case "Charango":case "Ronroco":case "Mandola":case "Mandocello":case "Mandolina octavada":case "Bouzouki":return Shape.LEAF;
            case "Vihuela mexicana":case "Jarana jarocha":case "Jarana huasteca":case "Cavaquinho":return Shape.COMPACT;
            case "Oud":case "Laúd":case "Guitarrón mexicano":case "Cuatro puertorriqueño":case "Tiple colombiano":return Shape.SLOTTED;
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
    private float soundEnvelope(long now){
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
        return amplitude;
    }
    private float displacement(float density,long now,float amplitude){
        if(amplitude<=0)return 0;
        long elapsed=now-pluckStart;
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
    boolean harp(){return layout.form==PegLayout.Form.HARP || layout.form==PegLayout.Form.ZITHER;}
    boolean usesRail(){return portrait!=null || harp();}
    private boolean verticalScope(){return portrait==null && stringsView && scope.vertical;}
    private int tuningState;
    private float ringSpeed,ringAngle;
    private long ringFrame;
    void deviation(double cents,int tolerance){
        if(!stringsView)return;
        float speed=Double.isNaN(cents) || Math.abs(cents)<=tolerance?0:
                (float)Math.copySign(Math.min(60,Math.abs(cents)-tolerance+4),cents);
        if(ringSpeed==speed)return;
        ringSpeed=speed;ringFrame=SystemClock.uptimeMillis();invalidate();
    }
    private final Paint ringText=new Paint(Paint.ANTI_ALIAS_FLAG);
    void stringState(int state){
        if(stringsView && state!=tuningState){tuningState=state;invalidate();}
    }
    private int rowHeight(){return Math.max(pitch,Math.round(scopeRowPitch));}
    private float stringY(int i){return inset*1.65f+scope.row(i)*rowHeight();}
    private float scopeX(int i){return (i+.5f)*getWidth()/count;}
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
    private float postX(int i){return pinX[i];}
    private float stringPostPosition(int i){
        if(banjo() && i==0)return faceLeft+faceWidth*.405f;
        if(inline)return faceLeft+faceWidth*(.415f+.17f*i/(count-1));
        float spread=scrollBox?.029f:shape==Shape.COMPACT?.095f:.13f;
        return faceLeft+faceWidth*(.5f+(bassSide(i)?-spread:spread));
    }
    @Override protected void onMeasure(int widthSpec,int heightSpec){
        int width=usesRail()?Math.max(count*pitch,MeasureSpec.getSize(widthSpec)):MeasureSpec.getSize(widthSpec);
        if(portrait!=null){
            int slot=width/count;
            for(int i=0;i<getChildCount();i++)getChildAt(i).measure(
                MeasureSpec.makeMeasureSpec(slot-2,MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(pitch,MeasureSpec.EXACTLY));
            setMeasuredDimension(width,Math.round(pitch*1.62f));return;
        }
        int natural=verticalScope()?5*pitch:stringsView?Math.round(scope.rows()*pitch)+4*inset:harp()?3*pitch:rows()*pitch+2*inset;
        int height=stringsView && MeasureSpec.getMode(heightSpec)!=MeasureSpec.UNSPECIFIED?
            Math.max(natural,MeasureSpec.getSize(heightSpec)):natural;
        scopeRowPitch=stringsView && !scope.vertical?(height-4f*inset)/scope.rows():pitch;
        int w=MeasureSpec.makeMeasureSpec(verticalScope()?width/count:stringsView?Math.min(width/3,Math.round(pitch*1.55f)):usesRail()?pitch-2:Math.min(pitch*3/2,Math.round(width*.23f)),MeasureSpec.EXACTLY);
        int h=MeasureSpec.makeMeasureSpec(stringsView && !scope.vertical?rowHeight():pitch,MeasureSpec.EXACTLY);
        for(int i=0;i<getChildCount();i++)getChildAt(i).measure(w,h);
        setMeasuredDimension(width,height);
    }
    @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
        for(int i=0;i<getChildCount();i++){
            View v=getChildAt(i);
            float half=v.getMeasuredWidth()/2f;
            float labelX=portrait!=null?scopeX(i):verticalScope()?scopeX(i):stringsView?half:harp()?(i+.5f)*pitch:keyX[i]+(bassSide(i)?-1:1)*(half+inset*.84f);
            labelX=Math.max(half,Math.min(getWidth()-half,labelX));
            int x=Math.round(reflected(labelX)-half);
            int y=portrait!=null || verticalScope()?0:stringsView?Math.round(stringY(i)-v.getMeasuredHeight()/2f):usesRail()?0:Math.round(postY(i)-v.getMeasuredHeight()/2f);
            v.layout(x,y,x+v.getMeasuredWidth(),y+v.getMeasuredHeight());
        }
    }
    private void drawKey(Canvas c,int i,float x,float y,float d){
        float sign=bassSide(i)?1:-1;
        float center=keyX[i];
        float width=(bassKeys?23f:friction?21f:18.5f)*d;
        float height=(bassKeys?21f:friction?18f:17f)*d;
        // The axle disappears behind the plate. Only the collar and the removable button sit outside.
        paint.setColor(0x63282320);paint.setStrokeWidth((friction?5.3f:4.5f)*d);
        c.drawLine(center,y+1.1f*d,x,y+1.1f*d,paint);
        paint.setColor(friction?0xff604636:0xff8a8780);paint.setStrokeWidth((friction?4.6f:3.5f)*d);
        c.drawLine(center,y,x,y,paint);
        paint.setColor(friction?0xffba9970:0xffebe8da);paint.setStrokeWidth(.9f*d);
        c.drawLine(center,y-.95f*d,x,y-.95f*d,paint);
        float collar=center+sign*width*.43f;
        paint.setColor(i==selected?palette.accent:friction?0xff403028:0xff625d55);
        c.drawRoundRect(collar-2*d,y-3.1f*d,collar+2*d,y+3.1f*d,d,d,paint);
        paint.setColor(0xabe6dfcc);
        c.drawLine(collar-1.3f*d,y-1.8f*d,collar+1.3f*d,y-1.8f*d,paint);
        materials.button(c,center,y,sign,width,height,(i%3-1)*4f);
    }

    private void drawPost(Canvas c,float x,float y,float radius,boolean active){
        c.save();
        c.translate(x,y);c.scale(radius,radius);
        paint.setColor(palette.panel);
        c.drawCircle(.05f,.14f,1.04f,paint);
        paint.setColor(0xffffffff);paint.setShader(friction?grip:metal);
        if(friction || harp())c.drawCircle(0,0,1,paint);else c.drawPath(washer,paint);
        paint.setShader(null);
        paint.setColor(active?palette.accent:0xff534e49);
        c.drawCircle(0,.06f,.83f,paint);
        paint.setColor(0xffffffff);
        paint.setShader(friction?grip:metal);
        c.drawCircle(0,0,.78f,paint);
        paint.setShader(null);
        if(harp()){
            c.rotate(30);
            paint.setColor(palette.tile);c.drawRect(-.4f,-.4f,.4f,.4f,paint);
            paint.setColor(palette.muted);c.drawRect(-.4f,-.4f,.4f,-.18f,paint);
        }else{
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(.13f);
            paint.setColor(active?palette.accent:0xffbaa789);
            c.drawArc(-.66f,-.54f,.63f,.64f,17,240,false,paint);
            c.drawArc(-.57f,-.46f,.56f,.48f,45,218,false,paint);
            paint.setStyle(Paint.Style.FILL);paint.setColor(0xff342f2b);
            c.drawCircle(.18f,-.18f,.18f,paint);
            paint.setColor(0xffe2d9c3);paint.setStrokeWidth(.14f);
            c.drawLine(-.48f,.28f,.17f,-.18f,paint);
        }
        c.restore();
    }
    @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){
        super.onSizeChanged(w,h,oldW,oldH);
        if(w==0 || h==0 || stringsView)return;
        faceWidth=Math.min(w,nutY()*(scrollBox?1.65f:1.48f));
        faceLeft=(w-faceWidth)*.5f;
        float woodWidth=usesRail()?w:faceWidth;
        finish=new LinearGradient(woodWidth*.3f,0,woodWidth*.69f,woodWidth*.03f,
            new int[]{woodDark,woodLight,Appearance.mix(woodLight,woodDark,.55),woodDark},
            new float[]{0,.24f,.72f,1},Shader.TileMode.CLAMP);
        materials.size(harp()?pitch:faceWidth*.42f,getResources().getDisplayMetrics().density);
        if(usesRail())return;
        buildBody(faceWidth,h,nutY());
        // Mount each key on the actual edge of its plate, including the short banjo peg.
        android.graphics.Region outline=new android.graphics.Region();
        outline.setPath(body,new android.graphics.Region(0,0,(int)Math.ceil(faceWidth),h));
        for(int i=0;i<count;i++){
            int y=Math.round(postY(i)),lo=0,hi=(int)Math.ceil(faceWidth)-1;
            while(lo<hi && !outline.contains(lo,y))lo++;
            while(hi>lo && !outline.contains(hi,y))hi--;
            float margin=Math.min(inset*.43f,(hi-lo)*.5f);
            pinX[i]=Math.max(faceLeft+lo+margin,Math.min(faceLeft+hi-margin,stringPostPosition(i)));
            float extension=inset*(friction?.95f:1.12f);
            keyX[i]=faceLeft+(bassSide(i)?lo-extension:hi+extension);
        }
    }
    private void buildBody(float w,float h,float nutY){
        // Design coordinates use a 100-wide face with the nut at y=100.
        body.rewind();body.moveTo(40,100);
        body.quadTo(40,96,35,91);
        switch(shape){
            case PADDLE:
                body.cubicTo(30,85,34,69,38,57);body.lineTo(51,13);
                body.cubicTo(54,-2,72,-3,72,12);body.cubicTo(74,25,60,28,61,40);
                body.cubicTo(61,62,69,80,60,94);break;
            case BASS:
                body.cubicTo(31,76,31,47,33,22);body.quadTo(34,13,41,10);
                body.lineTo(53,3);body.cubicTo(63,-1,69,8,67,19);
                body.cubicTo(67,29,63,32,63,42);body.quadTo(64,65,65,91);break;
            case SCROLL:
                body.cubicTo(38,76,39,48,41,27);body.quadTo(37,22,41,17);
                body.quadTo(37,11,42,7);body.cubicTo(41,-1,59,-1,58,7);
                body.quadTo(63,11,59,17);body.quadTo(63,22,59,27);
                body.cubicTo(61,48,62,76,65,91);break;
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
        if(shape==Shape.SLOTTED){
            slotCutouts.rewind();
            float top=Math.max(7,(inset+.5f*pitch-9*getResources().getDisplayMetrics().density)*100/nutY);
            float bottom=Math.min(98,(inset+(rows()-.5f)*pitch+7*getResources().getDisplayMetrics().density)*100/nutY);
            for(int side=0;side<2;side++){
                int sign=side==0?1:-1,edge=side==0?0:100;
                slotCutouts.moveTo(edge+sign*34,top+4);
                slotCutouts.cubicTo(edge+sign*34,top-2,edge+sign*42,top-2,edge+sign*42,top+4);
                slotCutouts.lineTo(edge+sign*42,bottom-3);
                slotCutouts.cubicTo(edge+sign*42,bottom+1,edge+sign*36.5f,bottom+1,edge+sign*36.5f,bottom-3);
                slotCutouts.close();
            }
            slotCutouts.transform(geometry);
        }
    }
    private void drawBody(Canvas c,float w,float h,float nutY,float d){
        c.save();c.translate(faceLeft,0);
        paint.setStyle(Paint.Style.FILL);paint.setColor(0x6a191311);
        c.save();c.translate(1.4f*d,2.1f*d);c.drawPath(body,paint);c.restore();
        paint.setColor(0xffffffff);paint.setShader(finish);
        c.drawPath(body,paint);paint.setShader(null);
        materials.veneer(c,body);
        c.save();c.clipPath(body);
        if(palette.theme==Appearance.Theme.PINK_FLOYD){
            float x=w*.5f,y=nutY*.16f,size=Math.min(8*d,w*.044f);
            path.rewind();path.moveTo(x,y-size);path.lineTo(x+size,y+size*.65f);
            path.lineTo(x-size,y+size*.65f);path.close();
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.1f*d);
            paint.setColor(0xb3dfdbc4);c.drawPath(path,paint);
        }
        // Chamfered binding just inside the finished surface.
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth((shape==Shape.LEAF?4.2f:2.8f)*d);
        paint.setColor(scrollBox?0x657c4e2a:0xaca48460);c.drawPath(body,paint);
        paint.setStrokeWidth(.9f*d);paint.setColor(0x99e6cba1);c.drawPath(body,paint);
        c.restore();
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.35f*d);paint.setColor(woodDark);c.drawPath(body,paint);
        paint.setStyle(Paint.Style.FILL);
        if(shape==Shape.SLOTTED){
            c.save();c.clipPath(body);
            paint.setStyle(Paint.Style.FILL_AND_STROKE);paint.setStrokeWidth(2.5f*d);
            paint.setColor(0xffb19272);c.drawPath(slotCutouts,paint);
            paint.setStyle(Paint.Style.FILL);paint.setColor(0xff524034);c.drawPath(slotCutouts,paint);
            c.save();c.clipPath(slotCutouts);c.translate(1.6f*d,2*d);
            paint.setColor(0xff241f1c);c.drawPath(slotCutouts,paint);c.restore();c.restore();
        }else if(scrollBox){
            path.rewind();path.moveTo(w*.468f,nutY*.25f);path.quadTo(w*.5f,nutY*.22f,w*.532f,nutY*.25f);
            path.lineTo(w*.553f,nutY*.83f);path.quadTo(w*.5f,nutY*.87f,w*.447f,nutY*.83f);path.close();
            paint.setColor(0xff2d2320);c.drawPath(path,paint);
            paint.setStyle(Paint.Style.STROKE);paint.setColor(0xff9c7957);paint.setStrokeWidth(.8f*d);c.drawPath(path,paint);
            paint.setColor(0xffc5a47c);paint.setStrokeWidth(2.6f*d);
            c.drawArc(.453f*w,nutY*.025f,.547f*w,nutY*.14f,-40,325,false,paint);
            paint.setColor(woodDark);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.6f*d);
            c.drawArc(.453f*w,nutY*.025f,.547f*w,nutY*.14f,-40,325,false,paint);
            c.drawArc(.477f*w,nutY*.05f,.528f*w,nutY*.115f,140,250,false,paint);
            paint.setColor(0xff927152);paint.setStrokeWidth(1.1f*d);
            c.drawArc(.41f*w,nutY*.069f,.59f*w,nutY*.17f,3,174,false,paint);
            c.drawArc(.41f*w,nutY*.14f,.59f*w,nutY*.235f,3,174,false,paint);
            paint.setStyle(Paint.Style.FILL);
            for(int i=0;i<count;i++){
                float y=postY(i);
                paint.setColor(friction?0xff514234:0xff82817d);
                c.drawRoundRect(w*.458f,y-2.5f*d,w*.542f,y+2.5f*d,d,d,paint);
                paint.setColor(friction?0xff9f8465:0xffd7d4c7);
                c.drawRect(w*.46f,y-1.4f*d,w*.54f,y-.65f*d,paint);
            }
        }
        paint.setColor(scrollBox?0xff302924:Appearance.mix(woodDark,0xff49342c,.6));
        c.drawRect(w*.401f,nutY,w*.599f,h,paint);
        c.restore();
    }

    private void drawNut(Canvas c,float y,float d){
        float l=faceLeft+.40f*faceWidth,r=faceLeft+.60f*faceWidth;
        paint.setColor(0xff51443a);c.drawRoundRect(l,y-2.7f*d,r,y+3*d,d,d,paint);
        paint.setColor(scrollBox?0xff443932:0xffd8cbb2);c.drawRoundRect(l,y-2.35f*d,r,y+1.6f*d,d,d,paint);
        paint.setColor(scrollBox?0xff847268:0xfffff1d6);paint.setStrokeWidth(.7f*d);
        c.drawLine(l+d,y-1.6f*d,r-d,y-1.6f*d,paint);
        paint.setColor(scrollBox?0xff181617:0xff877565);
        for(int i=banjo()?1:0;i<count;i++){
            paint.setStrokeWidth((gauges[i]+.5f)*d);
            c.drawLine(nutX(i),y-1.9f*d,nutX(i),y+1.4f*d,paint);
        }
    }

    private float harpPinY(int i){
        if(layout.form==PegLayout.Form.ZITHER)return pitch*1.25f;
        return pitch*(1.25f+.32f*(float)Math.sin(Math.PI*i/(count-1)));
    }

    private float nutX(int i){
        float index=paired?i/2+(i%2-.5f)*.27f:i;
        float fraction=paired?(index+.135f)/(count/2-1+.27f):index/(count-1);
        return faceLeft+faceWidth*(.412f+.176f*fraction);
    }
    private float nutY(){return getHeight()-1.7f*inset-(banjo()?pitch:0);}
    private float bendY(int i){return banjo() && i==0?postY(i):nutY();}
    private float harpFootY(int i){return getHeight()-inset-(layout.form==PegLayout.Form.ZITHER?0:i*pitch*.027f);}
    private int stringAt(MotionEvent event){
        float x=reflected(event.getX()),y=event.getY();
        if(portrait!=null){int hit=(int)(x*count/getWidth());return x>=0 && x<getWidth() && y>=0 && y<getHeight()?hit:-1;}
        if(stringsView){
            if(verticalScope()){
                int hit=(int)(x*count/getWidth());
                return x>=0 && hit<count && y>=getHeight()*scope.top(hit) && y<=getHeight()-2*inset?hit:-1;
            }
            return scope.hitRow((y-inset*1.65f)/rowHeight());
        }
        float nearest=8*getResources().getDisplayMetrics().density;
        int hit=-1;
        for(int i=0;i<count;i++){
            float lineX;
            if(harp()){
                if(y<harpPinY(i) || y>harpFootY(i))continue;
                lineX=(i+.5f)*pitch;
            }else{
                float rowDistance=Math.abs(y-postY(i));
                if(rowDistance<inset*1.15f && (Math.abs(x-keyX[i])<inset || Math.abs(x-postX(i))<inset*.62f))
                    return i;
                float top=postY(i),bend=bendY(i);
                if(y<top)continue;
                lineX=nutX(i);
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
        paint.setStrokeWidth(thickness+(i==selected?.95f*d:0));
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStyle(Paint.Style.STROKE);
        path.rewind();path.moveTo(nut,h);
        float bend=bendY(i);
        stringSpan(nut,h,nut,bend,offset*.65f);
        stringSpan(nut,bend,x,y,offset);
        boolean wound=gauges[i]>1.5f;
        paint.setColor(0x952f2924);
        c.save();c.translate(.65f*d,.8f*d);c.drawPath(path,paint);c.restore();
        paint.setColor(stringColors[i]);
        if(i==selected){
            paint.setColor(Appearance.contrast(palette.accent,0xff222022)>3?0xff332d30:0xffede3d5);
            paint.setStrokeWidth(thickness+2*d);c.drawPath(path,paint);
            paint.setColor(palette.accent);paint.setStrokeWidth(thickness+.95f*d);
        }
        c.drawPath(path,paint);
        if(i!=selected){
            paint.setStrokeWidth(thickness*.33f);paint.setColor(wound?0xfff3e2bd:0xeafffff8);
            c.save();c.translate(-thickness*.17f,0);c.drawPath(path,paint);c.restore();
        }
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
        long now=SystemClock.uptimeMillis();
        float amplitude=soundEnvelope(now);
        float offset=displacement(d,now,amplitude);
        c.save();
        if(leftHanded){c.translate(w,0);c.scale(-1,1);}
        if(portrait!=null){
            portrait.update(selected,confirmed,stringsView?stringLights:null,offset/d);
            paint.setColor(woodDark);c.drawRoundRect(2*d,pitch+2*d,w-2*d,h-2*d,4*d,4*d,paint);
            paint.setColor(woodLight);paint.setStrokeWidth(d);c.drawLine(3*d,pitch+3*d,w-3*d,pitch+3*d,paint);
            for(int i=0;i<count;i++){
                float x=scopeX(i),y=pitch+12*d;
                boolean lit=i==selected || confirmed.get(i);
                paint.setColor(lit?(stringsView?stringLights[i]:palette.accent):stringColors[i]);
                paint.setStrokeWidth((lit?1.8f:1f)*d);c.drawLine(x,y,x,h-3*d,paint);
                drawPost(c,x,y,4.5f*d,lit);
                if(lit){paint.setColor(stringsView?stringLights[i]:palette.accent);c.drawCircle(x,y,1.6f*d,paint);}
            }
            c.restore();return;
        }
        if(stringsView){
            drawStringScope(c,w,h,d,offset);
            c.restore();return;
        }
        if(harp()){
            float first=pitch*.5f,last=w-first,pillar=first-pitch*.3f;
            float foot=h-inset,tip=harpFootY(count-1);
            // The curved neck carries the pins above the sloping soundboard.
            path.rewind();path.moveTo(pillar,foot);path.lineTo(pillar,1.25f*pitch);path.lineTo(first,harpPinY(0));
            for(int i=1;i<count;i++)path.lineTo(first+i*pitch,harpPinY(i));
            paint.setColor(woodDark);paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setStrokeWidth(inset*.75f);paint.setStyle(Paint.Style.STROKE);c.drawPath(path,paint);
            paint.setColor(woodLight);paint.setStrokeWidth(inset*.5f);c.drawPath(path,paint);
            paint.setColor(0xffc0a279);paint.setStrokeWidth(d);
            c.save();c.translate(0,-inset*.22f);c.drawPath(path,paint);c.restore();
            paint.setStyle(Paint.Style.FILL);
            path.rewind();path.moveTo(pillar,foot);path.lineTo(last,tip);
            path.lineTo(last,tip+3*d);path.lineTo(pillar,foot+inset*.8f);path.close();
            paint.setColor(0xffffffff);paint.setShader(finish);c.drawPath(path,paint);paint.setShader(null);
            materials.veneer(c,path);
            for(int i=0;i<count;i++){
                float x=first+i*pitch,y=harpPinY(i);
                paint.setColor(woodDark);c.drawCircle(x,harpFootY(i),2.7f*d,paint);
                paint.setColor(0xffcdb58b);c.drawCircle(x,harpFootY(i),1.8f*d,paint);
                paint.setColor(i==selected?palette.accent:stringColors[i]);
                paint.setStrokeWidth((gauges[i]+(i==selected?.95f:0))*d);
                paint.setStyle(Paint.Style.STROKE);
                path.rewind();path.moveTo(x,y);
                stringSpan(x,y,x,harpFootY(i),i==selected?offset:0);
                c.drawPath(path,paint);paint.setStyle(Paint.Style.FILL);
                if(i==selected)drawPinLight(c,x,y,d,amplitude);
                drawPost(c,x,y,(i==selected?6:5)*d,i==selected);
            }
            c.restore();return;
        }
        float nutY=nutY();
        for(int i=0;i<count;i++)drawKey(c,i,postX(i),postY(i),d);
        drawBody(c,faceWidth,h,nutY,d);
        drawNut(c,nutY,d);
        if(shape==Shape.SLOTTED){
            for(int i=0;i<count;i++){
                float x=faceLeft+faceWidth*(bassSide(i)?.38f:.62f),y=postY(i),r=faceWidth*.031f;
                paint.setColor(0xffabab9c);c.drawRoundRect(x-r,y-2.8f*d,x+r,y+2.8f*d,d,d,paint);
                paint.setColor(0xffeee8d6);c.drawRect(x-r,y-1.6f*d,x+r,y-.3f*d,paint);
            }
        }
        for(int i=0;i<count;i++)if(i!=selected)drawString(c,i,postX(i),postY(i),nutX(i),nutY,h,d,0);
        if(selected>=0 && selected<count)
            drawString(c,selected,postX(selected),postY(selected),nutX(selected),nutY,h,d,offset);
        for(int i=0;i<count;i++){
            float x=postX(i),y=postY(i);
            if(i==selected)drawPinLight(c,x,y,d,amplitude);
            if(shape==Shape.SLOTTED){
                paint.setStrokeWidth(d);paint.setColor(i==selected?palette.accent:0xff686267);
                for(int wrap=-1;wrap<=1;wrap++)c.drawLine(x+(wrap-1)*1.4f*d,y-2.4f*d,x+wrap*1.4f*d,y+2.4f*d,paint);
            }else drawPost(c,x,y,(friction?3.5f:5f)*d,i==selected);
        }
        c.restore();
    }
    int stringColor(int index){return stringLights[index];}
    private void drawStringScope(Canvas c,float w,float h,float d,float offset){
        float cx=w*.53f,cy=h*.5f,r=Math.min(w*.40f,h*.435f);
        paint.setShader(null);paint.setStyle(Paint.Style.STROKE);
        if(scope.family==StringScopeLayout.Family.GUITAR){
        paint.setColor(palette.muted);paint.setAlpha(35);paint.setStrokeWidth(14*d);
        c.drawCircle(cx,cy,r,paint);
        paint.setStrokeWidth(d);paint.setAlpha(140);
        c.drawCircle(cx,cy,r+7*d,paint);c.drawCircle(cx,cy,r-7*d,paint);
        if(ringSpeed!=0 && motionEnabled()){
            long now=SystemClock.uptimeMillis();
            ringAngle=(ringAngle+ringSpeed*Math.min(now-ringFrame,80)/1000f)%360;
            ringFrame=now;postInvalidateOnAnimation();
        }
        c.save();c.rotate(leftHanded?-ringAngle:ringAngle,cx,cy);
        for(int i=0;i<48;i++){
            paint.setStrokeWidth(i%4==0?1.6f*d:d);paint.setAlpha(i%4==0?165:85);
            c.drawLine(cx,cy-r-2*d,cx,cy-r+(i%4==0?3:1)*d,paint);c.rotate(7.5f,cx,cy);
        }
        c.restore();
        }else drawScopeFrame(c,w,h,d);
        float start=getChildCount()==0?pitch:getChildAt(0).getWidth(),end=w-6*d;
        for(int i=0;i<count;i++){
            float y=stringY(i);
            boolean active=i==selected;
            boolean ready=confirmed.get(i),lit=active || ready;
            float bend=active?(tuningState==1?rowHeight()*.29f:tuningState==3?-rowHeight()*.29f:0)+offset:0;
            path.rewind();
            if(scope.vertical){
                float x=scopeX(i),top=h*scope.top(i),bottom=h-2*inset;
                path.moveTo(x,top);path.quadTo(x+2*bend,(top+bottom)*.5f,x,bottom);
            }else{
                float begin=start+(end-start)*scope.start(i);
                path.moveTo(begin,y);path.quadTo((begin+end)*.5f,y+2*bend,end,y);
            }
            float gauge=gauges[i]*d;
            paint.setColor(lit?stringLights[i]:harp()?stringColors[i]:palette.muted);
            for(int halo=2;halo>=0;halo--){
                paint.setAlpha(halo==0?(active?255:ready?225:110):halo==1?(lit?58:20):(lit?24:8));
                paint.setStrokeWidth(gauge+(active?1:ready?.6f:0)*d+halo*(lit?3:2)*d);
                c.drawPath(path,paint);
            }
            if(scope.pairs && i%2==0 && i+1<count){
                // Separate controls for octave/unison partners; a bracket identifies the course.
                paint.setColor(palette.muted);paint.setAlpha(90);paint.setStrokeWidth(d);
                path.rewind();path.moveTo(end-5*d,y);path.lineTo(end,y);
                path.lineTo(end,stringY(i+1));path.lineTo(end-5*d,stringY(i+1));c.drawPath(path,paint);
            }
        }
        paint.setAlpha(255);
        paint.setStyle(Paint.Style.FILL);
        if(tuningState!=0 && selected>=0){
            String cue=I18n.t(tuningState==1?"SUBE":tuningState==3?"BAJA":"AFINADA");
            ringText.setTextAlign(Paint.Align.CENTER);ringText.setTextSize(12*d);ringText.setColor(stringLights[selected]);
            c.save();
            // Mirror the instrument, but always read the guidance from left to right.
            if(leftHanded)c.scale(-1,1,cx,0);
            c.drawText(cue,cx,h-inset*.58f,ringText);c.restore();
        }
    }
    private void drawScopeFrame(Canvas c,float w,float h,float d){
        paint.setColor(palette.muted);paint.setAlpha(90);paint.setStrokeWidth(2*d);
        float bottom=h-2*inset;
        if(scope.family==StringScopeLayout.Family.ERHU || scope.family==StringScopeLayout.Family.SHAMISEN || scope.family==StringScopeLayout.Family.SITAR){
            float mid=w*.5f,lower=h*.80f;
            c.drawRoundRect(mid-w*.07f,h*.2f,mid+w*.07f,lower,4*d,4*d,paint);
            if(scope.family==StringScopeLayout.Family.ERHU){
                path.rewind();path.moveTo(mid-w*.15f,lower-h*.12f);path.lineTo(mid+w*.15f,lower-h*.12f);
                path.lineTo(mid+w*.25f,lower);path.lineTo(mid+w*.15f,lower+h*.12f);
                path.lineTo(mid-w*.15f,lower+h*.12f);path.lineTo(mid-w*.25f,lower);path.close();c.drawPath(path,paint);
                c.drawLine(mid-w*.35f,h*.51f,mid+w*.35f,h*.54f,paint);
            }else if(scope.family==StringScopeLayout.Family.SHAMISEN){
                c.drawRoundRect(w*.15f,h*.62f,w*.85f,h*.92f,16*d,16*d,paint);
            }else{
                c.drawOval(w*.14f,h*.60f,w*.86f,h*.94f,paint);
                for(int i=0;i<7;i++)c.drawLine(w*.38f,h*(.26f+.045f*i),w*.62f,h*(.26f+.045f*i),paint);
            }
        }else if(scope.family==StringScopeLayout.Family.ZITHER){
            c.drawRoundRect(4*d,h*.18f,w-4*d,bottom+8*d,12*d,12*d,paint);
            paint.setAlpha(65);paint.setStrokeWidth(4*d);
            for(int i=0;i<count;i++){
                float x=scopeX(i),y=h*(.42f+.22f*i/Math.max(1,count-1));
                path.rewind();path.moveTo(x-6*d,y+8*d);path.lineTo(x,y);path.lineTo(x+6*d,y+8*d);c.drawPath(path,paint);
            }
        }else if(scope.family==StringScopeLayout.Family.HARP){
            // Long bass strings, shorter treble strings, curved neck and lower soundboard.
            path.rewind();path.moveTo(scopeX(0),bottom);path.lineTo(scopeX(0),h*scope.top(0));
            for(int i=1;i<count;i++)path.lineTo(scopeX(i),h*scope.top(i));
            path.lineTo(scopeX(count-1),bottom);path.close();c.drawPath(path,paint);
            paint.setStrokeWidth(5*d);paint.setAlpha(55);
            c.drawLine(scopeX(0),bottom,scopeX(count-1),bottom,paint);
        }else if(scope.family==StringScopeLayout.Family.BOWED){
            // Waist, tailpiece and arched bridge instead of a guitar sound-hole.
            float x=w*.5f;
            path.rewind();path.moveTo(x-w*.12f,h*.22f);
            path.cubicTo(w*.08f,h*.24f,w*.09f,h*.43f,w*.25f,h*.49f);
            path.cubicTo(w*.35f,h*.55f,w*.05f,h*.63f,w*.13f,h*.77f);
            path.quadTo(x,h*.99f,w*.87f,h*.77f);
            path.cubicTo(w*.95f,h*.63f,w*.65f,h*.55f,w*.75f,h*.49f);
            path.cubicTo(w*.91f,h*.43f,w*.92f,h*.24f,x+w*.12f,h*.22f);
            c.drawPath(path,paint);
            path.rewind();path.moveTo(w*.09f,h*.72f);path.quadTo(x,h*.65f,w*.91f,h*.72f);
            paint.setAlpha(135);paint.setStrokeWidth(4*d);c.drawPath(path,paint);
            c.drawLine(scopeX(0),h*.23f,scopeX(count-1),h*.23f,paint);
        }else{
            float start=getChildCount()==0?pitch:getChildAt(0).getWidth(),end=w-10*d;
            if(scope.family==StringScopeLayout.Family.BANJO){
                float x=(start+end)*.5f,r=Math.min((end-start)*.48f,h*.40f);
                c.drawCircle(x,h*.5f,r,paint);paint.setAlpha(40);paint.setStrokeWidth(8*d);
                c.drawCircle(x,h*.5f,r-5*d,paint);
            }
            paint.setAlpha(100);paint.setStrokeWidth(3*d);
            c.drawLine(start,stringY(0)-8*d,start,stringY(count-1)+8*d,paint);
            c.drawLine(end,stringY(0)-8*d,end,stringY(count-1)+8*d,paint);
            if(scope.family==StringScopeLayout.Family.BASS){
                paint.setAlpha(50);paint.setStrokeWidth(9*d);
                c.drawLine(end-(end-start)*.23f,stringY(0)-6*d,end-(end-start)*.23f,stringY(count-1)+6*d,paint);
            }
        }
        paint.setAlpha(255);
    }
    private void drawPinLight(Canvas c,float x,float y,float density,float amplitude){
        if(amplitude<=0)return;
        float radius=(9+6*amplitude)*density;
        pinLight.setAlpha(Math.round(190*palette.lampPower*amplitude));
        c.save();c.translate(x,y);c.scale(radius,radius);
        c.drawCircle(0,0,1,pinLight);c.restore();
    }
}
