package mx.beatniz.btuner;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

/** Powder-coated housing, raised keys and recessed windows for the Bosque enclosure. */
final class BosqueHardware extends Drawable {
    enum Surface { CASE, PANEL, KEY, WELL }
    private static final Bitmap GRAIN=grainTile();
    private final BitmapShader texture=new BitmapShader(GRAIN,Shader.TileMode.REPEAT,Shader.TileMode.REPEAT);
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF shell=new RectF(),inner=new RectF();
    private final int base,edge;
    private final float radius,density;
    private final Surface surface;
    private Shader chrome,finish;
    private boolean pressed;
    BosqueHardware(Surface surface,int base,int edge,float radius,float density){
        this.surface=surface;this.base=base;this.edge=edge;this.radius=radius*density;this.density=density;
    }
    private static Bitmap grainTile(){
        int[] pixels=new int[64*64];java.util.Random noise=new java.util.Random(39);
        for(int i=0;i<pixels.length;i++)
            pixels[i]=(noise.nextInt(16)<<24)|(noise.nextBoolean()?0xffffff:0);
        return Bitmap.createBitmap(pixels,64,64,Bitmap.Config.ARGB_8888);
    }
    private int tint(int toward,float amount){return android.graphics.Color.rgb(
        Math.round(Color.red(base)+(Color.red(toward)-Color.red(base))*amount),
        Math.round(Color.green(base)+(Color.green(toward)-Color.green(base))*amount),
        Math.round(Color.blue(base)+(Color.blue(toward)-Color.blue(base))*amount));}
    @Override protected void onBoundsChange(Rect bounds){super.onBoundsChange(bounds);prepare();}
    private void prepare(){
        shell.set(getBounds());inner.set(shell);
        if(shell.isEmpty())return;
        boolean inset=surface==Surface.WELL || pressed;
        if(surface!=Surface.CASE)inner.inset(density*(surface==Surface.KEY?1.8f:1.3f),density*1.5f);
        int first=inset?tint(Color.BLACK,.45f):tint(Color.WHITE,surface==Surface.KEY?.36f:.18f);
        int last=inset?tint(Color.WHITE,.18f):tint(Color.BLACK,.48f);
        chrome=new LinearGradient(0,shell.top,0,shell.bottom,new int[]{first,edge,last},null,Shader.TileMode.CLAMP);
        int top=inset?tint(Color.BLACK,.20f):tint(Color.WHITE,surface==Surface.KEY?.15f:.065f);
        finish=new LinearGradient(0,shell.top,0,shell.bottom,new int[]{top,base,tint(Color.BLACK,inset?.04f:.16f)},null,Shader.TileMode.CLAMP);
    }
    @Override public void draw(Canvas c){
        if(shell.isEmpty())return;
        paint.setShader(chrome);c.drawRoundRect(shell,radius,radius,paint);
        float r=Math.max(0,radius-(inner.left-shell.left));
        paint.setShader(finish);c.drawRoundRect(inner,r,r,paint);
        paint.setShader(texture);c.drawRoundRect(inner,r,r,paint);
    }
    @Override public boolean isStateful(){return surface==Surface.KEY;}
    @Override protected boolean onStateChange(int[] state){
        boolean down=false;
        for(int value:state)if(value==android.R.attr.state_pressed){down=true;break;}
        if(down==pressed)return false;
        pressed=down;prepare();invalidateSelf();return true;
    }
    @Override public void getOutline(Outline outline){outline.setRoundRect(getBounds(),radius);}
    @Override public void setAlpha(int alpha){paint.setAlpha(alpha);invalidateSelf();}
    @Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
