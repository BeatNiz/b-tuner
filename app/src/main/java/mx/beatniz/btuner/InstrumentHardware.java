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

/** Powder-coated housing, raised keys and recessed windows for the tuner enclosures. */
final class InstrumentHardware extends Drawable {
    enum Surface { CASE, PANEL, KEY, WELL }
    private static final Bitmap[] tiles=new Bitmap[Appearance.Theme.values().length];
    private final BitmapShader texture;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF shell=new RectF(),inner=new RectF();
    private final int base,edge;
    private final float radius,density;
    private final Surface surface;
    private Shader chrome,finish;
    private boolean pressed;
    InstrumentHardware(Appearance.Theme theme,Surface surface,int base,int edge,float radius,float density){
        if(tiles[theme.ordinal()]==null)tiles[theme.ordinal()]=grainTile(theme);
        texture=new BitmapShader(tiles[theme.ordinal()],Shader.TileMode.REPEAT,Shader.TileMode.REPEAT);
        this.surface=surface;this.base=base;this.edge=edge;this.radius=radius*density;this.density=density;
    }
    private static Bitmap grainTile(Appearance.Theme theme){
        int[] pixels=new int[64*64];java.util.Random noise=new java.util.Random(39);
        for(int i=0;i<pixels.length;i++){
            int x=i%64,y=i/64,alpha=noise.nextInt(16);
            boolean highlight=noise.nextBoolean();
            switch(theme){
                case GRAFITO: case CENTAUROS_Y_CAUDILLOS:
                    alpha+=(theme==Appearance.Theme.GRAFITO?y:x)%4==0?12:0;
                    highlight=(theme==Appearance.Theme.GRAFITO?y:x)%4<2;break;
                case ASTRO_SKULL: // Fine directional brushing on the anodized shell and keys.
                    alpha=alpha/3+(y%8==0?9:y%8==1?5:0);
                    if(y%8<2)highlight=y%8==0;
                    break;
                case EL_BOHEMIO: alpha/=3;break;
                case LOCOMOTION_LADTH: alpha+=(x+y)%16==0?12:0;break;
                case EL_CENTAURO: alpha+=(x-y)%8==0?10:0;break;
                case PINK_FLOYD: alpha=alpha/3+(y%8==0?4:0);break;
                case DALLAS: alpha/=2;break;
                default: break;
            }
            pixels[i]=(alpha<<24)|(highlight?0xffffff:0);
        }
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
        boolean down=false,enabled=false;
        for(int value:state){
            if(value==android.R.attr.state_enabled)enabled=true;
            if(value==android.R.attr.state_pressed)down=true;
        }
        down=enabled && down;
        if(down==pressed)return false;
        pressed=down;prepare();invalidateSelf();return true;
    }
    @Override public void getOutline(Outline outline){outline.setRoundRect(getBounds(),radius);}
    @Override public void setAlpha(int alpha){paint.setAlpha(alpha);invalidateSelf();}
    @Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
