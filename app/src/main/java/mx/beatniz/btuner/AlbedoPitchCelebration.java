package mx.beatniz.btuner;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.view.View;
import android.view.animation.LinearInterpolator;

/** Non-interactive, bounded confirmation overlay, gated by edition and theme inside PB. */
final class AlbedoPitchCelebration extends View {
    private final Appearance palette;
    private final Bitmap albedo;
    private final float[] portraitMesh=new float[AlbedoPortraitMotion.VALUES];
    private final Paint portraitInk=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    private final ValueAnimator clock=ValueAnimator.ofFloat(0,1);
    private float progress=1;
    private int mode;
    private boolean reduced;
    private String note="",position="";
    private final Runnable dismiss=this::stop;

    AlbedoPitchCelebration(Context context,Appearance palette){
        super(context);this.palette=palette;
        BitmapFactory.Options imageOptions=new BitmapFactory.Options();
        imageOptions.inScaled=false;imageOptions.inSampleSize=2;
        albedo=BitmapFactory.decodeResource(context.getResources(),R.drawable.albedo_pb_guide,imageOptions);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        setClickable(false);setFocusable(false);
        clock.setDuration(2300);clock.setInterpolator(new LinearInterpolator());
        clock.addUpdateListener(a->{progress=(float)a.getAnimatedValue();invalidate();});
    }
    void celebrate(int mode,String note,String position){
        stop();this.mode=mode;this.note=note;this.position=position;
        reduced=android.provider.Settings.Global.getFloat(getContext().getContentResolver(),
            android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,1f)==0;
        announceForAccessibility(note+" · "+position+" · "+I18n.t("Afinado"));
        if(reduced){progress=.45f;invalidate();postDelayed(dismiss,2300);}else clock.start();
    }
    void stop(){removeCallbacks(dismiss);clock.cancel();progress=1;invalidate();}
    @Override protected void onDetachedFromWindow(){stop();super.onDetachedFromWindow();}
    @Override protected void onWindowVisibilityChanged(int visibility){super.onWindowVisibilityChanged(visibility);if(visibility!=VISIBLE)stop();}
    @Override protected void onDraw(Canvas canvas){
        if(progress>=1 || getWidth()==0 || getHeight()==0)return;
        float d=getResources().getDisplayMetrics().density,t=progress;
        float unit=Math.min(d,Math.min(getWidth()/310f,getHeight()/410f));
        float width=142*unit,height=178*unit;
        float x=getWidth()-width-8*unit;
        // Keep the left-side spectrum labels, central needle and bottom actions readable.
        float y=mode==1?getHeight()*.02f:mode==0?getHeight()*.12f:getHeight()*.20f;
        y=Math.min(y,getHeight()-height-36*unit);
        float alpha=reduced?1:Math.min(1,Math.min(t*7,(1-t)*5));
        int a=Math.round(alpha*255);
        int save=canvas.save();canvas.translate(x,y);canvas.scale(unit,unit);
        float entry=reduced?0:(float)Math.pow(1-Math.min(1,t/.25f),3);
        canvas.translate(12*entry,5*entry);
        ink.setStyle(Paint.Style.FILL);
        ink.setColor(palette.day?0xfff7f2e9:0xff101217);ink.setAlpha(a);
        canvas.drawRoundRect(1,8,141,177,16,16,ink);
        ink.setColor(palette.lampColor);ink.setAlpha(Math.round(a*.65f));
        ink.setStyle(Paint.Style.STROKE);ink.setStrokeWidth(.8f);
        canvas.drawRoundRect(1,8,141,177,16,16,ink);
        ornament(canvas,t,a);
        int character=canvas.save();
        float rise=reduced?0:3*(float)Math.sin(Math.PI*t);
        canvas.translate(0,-rise);canvas.rotate(reduced?0:-3*(float)Math.sin(Math.PI*t),78,104);
        canvas.translate(16,0);portraitInk.setAlpha(a);
        AlbedoPortraitMotion.update(portraitMesh,t,reduced);
        canvas.drawBitmapMesh(albedo,AlbedoPortraitMotion.GRID,AlbedoPortraitMotion.GRID,
            portraitMesh,0,null,0,portraitInk);
        canvas.restoreToCount(character);
        ink.setStyle(Paint.Style.FILL);ink.setColor(palette.ink);ink.setAlpha(a);
        ink.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        text(canvas,"✓ "+note,25,134,130);
        text(canvas,position,11,151,130);
        ink.setColor(palette.accent);ink.setAlpha(a);
        text(canvas,I18n.t("Afinado"),12,168,130);
        canvas.restoreToCount(save);
    }
    private void text(Canvas canvas,String text,float size,float baseline,float maxWidth){
        ink.setTextSize(size);ink.setTextSize(Math.min(size,size*maxWidth/Math.max(1,ink.measureText(text))));
        ink.setTextAlign(Paint.Align.CENTER);canvas.drawText(text,71,baseline,ink);
    }
    private void ornament(Canvas canvas,float t,int alpha){
        float expansion=reduced?1:Math.min(1,t*3);
        ink.setStyle(Paint.Style.STROKE);ink.setColor(palette.lampColor);
        ink.setAlpha((int)(alpha*.65f));ink.setStrokeWidth(1.4f);ink.setStrokeCap(Paint.Cap.ROUND);
        if(mode==0){
            // A calm luminous wave resolves into a level line beside the presenting hand.
            path.rewind();
            for(int i=0;i<=30;i++){
                float x=5+i*4.4f,y=93+(float)Math.sin(i*.6-t*4)*6*(1-expansion);
                if(i==0)path.moveTo(x,y);else path.lineTo(x,y);
            }
            canvas.drawPath(path,ink);
        }else if(mode==1){
            canvas.drawArc(15,18,127,116,190,160*expansion,false,ink);
            canvas.drawLine(71,22,71,13,ink);
            canvas.drawCircle(71,18,3+3*expansion,ink);
        }else{
            // Feather-shaped strokes rise from the confirmed string/key.
            for(int i=0;i<4;i++){
                float side=i%2==0?1:-1,x=71+side*(44+i*2),y=104-i*19-9*expansion;
                path.rewind();path.moveTo(x,y+12);path.quadTo(x-side*10,y,x+side*3,y-7);
                path.quadTo(x+side*8,y+3,x,y+12);canvas.drawPath(path,ink);
            }
        }
    }
}
