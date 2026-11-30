package mx.beatniz.btuner;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

/** Powder-coated housing, raised keys and recessed windows for the tuner enclosures. */
final class InstrumentHardware extends Drawable {
    static int metal(Appearance.Theme theme){return Finish.forTheme(theme).metal;}
    static float polish(Appearance.Theme theme){return Finish.forTheme(theme).gloss;}
    static float brushing(Appearance.Theme theme){return Finish.forTheme(theme).direction;}
    enum Surface { CASE, PANEL, KEY, WELL }
    private enum Mount { SLOT, SOCKET, STUD, INLAY }
    private enum Finish {
        FIELD(0xffbaa06a,.18f,.12f,Mount.SLOT),
        MILLED(0xff9caeb9,.28f,.68f,Mount.SOCKET),
        TITANIUM(0xff9fa7aa,.16f,.35f,Mount.SOCKET),
        CARMINE(0xffc58968,.43f,.24f,Mount.STUD),
        PORCELAIN(0xffced9eb,.39f,.74f,Mount.INLAY),
        STEEL(0xffbc9b68,.26f,.85f,Mount.SLOT),
        BRONZE(0xffb59965,.22f,.50f,Mount.STUD),
        ENAMEL(0xff9fc8dc,.44f,.64f,Mount.INLAY),
        NAVY(0xffb9c7d0,.35f,.20f,Mount.INLAY),
        SMOKE(0xffa8b5b1,.30f,.92f,Mount.INLAY),
        COBALT(0xffbacde2,.38f,.40f,Mount.SOCKET),
        GILDED(0xffc7ad74,.34f,.65f,Mount.INLAY);

        final int metal;
        final float gloss, direction;
        final Mount mount;
        Finish(int metal,float gloss,float direction,Mount mount){
            this.metal=metal;this.gloss=gloss;this.direction=direction;this.mount=mount;
        }
        static Finish forTheme(Appearance.Theme theme){
            switch(theme){
                case CRUZ_AZUL:return COBALT;
                case ALBEDO:return GILDED;
                case BOSQUE:return FIELD;
                case GRAFITO:return MILLED;
                case ASTRO_SKULL:return TITANIUM;
                case EL_CENTAURO:return CARMINE;
                case EL_BOHEMIO:return PORCELAIN;
                case CENTAUROS_Y_CAUDILLOS:return STEEL;
                case LOCOMOTION_LADTH:return BRONZE;
                case PUEBLA:return ENAMEL;
                case DALLAS:return NAVY;
                case PINK_FLOYD:return SMOKE;
                default:throw new AssertionError(theme);
            }
        }
    }
    private static final Bitmap[] tiles=new Bitmap[Appearance.Theme.values().length];
    private final BitmapShader texture;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF shell=new RectF(),inner=new RectF();
    private final int base,edge;
    private final float radius,density;
    private final Surface surface;
    private final Finish material;
    private final Paint detail=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final android.graphics.Path engraving=new android.graphics.Path();
    private final RectF trim=new RectF();
    private Shader chrome,finish;
    private int opacity=255;
    private boolean pressed;
    InstrumentHardware(Appearance.Theme theme,Surface surface,int base,int edge,float radius,float density){
        if(tiles[theme.ordinal()]==null)tiles[theme.ordinal()]=grainTile(theme);
        texture=new BitmapShader(tiles[theme.ordinal()],Shader.TileMode.REPEAT,Shader.TileMode.REPEAT);
        Matrix grainScale=new Matrix();
        grainScale.setScale(density*.54f,density*.54f);
        texture.setLocalMatrix(grainScale);
        material=Finish.forTheme(theme);
        this.surface=surface;this.base=base;this.edge=edge;this.radius=radius*density;this.density=density;
        engrave();
    }
    private void engrave(){
        switch(material){
            case COBALT:
                engraving.moveTo(-3,0);engraving.lineTo(3,0);engraving.moveTo(0,-3);engraving.lineTo(0,3);break;
            case GILDED:
                engraving.moveTo(-4,3);engraving.quadTo(-1,-4,4,-3);engraving.quadTo(4,2,-4,3);
                engraving.moveTo(-3,2);engraving.lineTo(3,-2);break;
            case FIELD:
                engraving.moveTo(-4,2);engraving.quadTo(-1,-3,4,-2);engraving.quadTo(2,3,-4,2);
                engraving.moveTo(-4,2);engraving.lineTo(3,-1);break;
            case MILLED:
                for(int x=-3;x<=3;x+=3){engraving.moveTo(x-1,2);engraving.lineTo(x+1,-2);}break;
            case TITANIUM:
                engraving.moveTo(-4,2);engraving.lineTo(-4,-2);engraving.lineTo(0,-2);
                engraving.moveTo(0,2);engraving.lineTo(4,2);engraving.lineTo(4,-2);break;
            case CARMINE:
                engraving.moveTo(-4,-3);engraving.quadTo(-4,3,0,1);engraving.quadTo(4,3,4,-3);break;
            case PORCELAIN:
                engraving.moveTo(-4,1);engraving.cubicTo(-4,-3,1,-3,0,0);engraving.cubicTo(-1,3,4,3,4,-1);break;
            case STEEL:
                engraving.moveTo(-4,2);engraving.lineTo(-2,-1);engraving.lineTo(0,1);
                engraving.lineTo(2,-2);engraving.lineTo(4,0);break;
            case BRONZE:
                engraving.moveTo(-4,1);engraving.cubicTo(-5,-2,-1,-3,0,-1);
                engraving.cubicTo(3,-4,5,0,3,1);engraving.lineTo(-4,1);break;
            case ENAMEL:
                engraving.moveTo(-4,1);engraving.lineTo(2,-3);engraving.moveTo(-2,3);engraving.lineTo(4,-1);break;
            case NAVY:
                for(int i=0;i<5;i++){
                    double a=-Math.PI/2+i*Math.PI*2/5;
                    float x=(float)Math.cos(a)*3,y=(float)Math.sin(a)*3;
                    if(i==0)engraving.moveTo(x,y);else engraving.lineTo(x,y);
                }engraving.close();break;
            case SMOKE:
                engraving.moveTo(0,-3);engraving.lineTo(4,3);engraving.lineTo(-4,3);engraving.close();
                engraving.moveTo(0,-3);engraving.lineTo(1,1);engraving.lineTo(-4,3);break;
        }
    }
    private void makerMark(Canvas c,float x,float y){
        c.save();c.translate(x,y);c.scale(density,density);
        detail.setStyle(Paint.Style.STROKE);detail.setStrokeWidth(.65f);detail.setStrokeCap(Paint.Cap.ROUND);
        detail.setColor(Color.BLACK);detail.setAlpha(opacity*48/255);
        c.drawPath(engraving,detail);c.translate(0,-.4f);
        detail.setColor(material.metal);detail.setAlpha(opacity*84/255);c.drawPath(engraving,detail);
        c.restore();
    }
    private static Bitmap grainTile(Appearance.Theme theme){
        int[] pixels=new int[64*64];java.util.Random noise=new java.util.Random(39);
        for(int i=0;i<pixels.length;i++){
            int x=i%64,y=i/64,alpha=noise.nextInt(16);
            boolean highlight=noise.nextBoolean();
            switch(theme){
                case BOSQUE: // Fine stipple on the enamel of a field instrument.
                    alpha=alpha/2+((x*17+y*29)%61==0?17:0);break;
                case GRAFITO: // Cross-feed marks from a milled graphite panel.
                    alpha=alpha/2+(y%4==0?12:0);
                    highlight=y%4<2;break;
                case CENTAUROS_Y_CAUDILLOS: // Narrow vertical flutes in a steel casting.
                    alpha=alpha/2+(x%8<2?16:2);highlight=x%8!=1;break;
                case ASTRO_SKULL: // Fine directional brushing on the anodized shell and keys.
                    alpha=alpha/3+(y%8==0?9:y%8==1?5:0);
                    if(y%8<2)highlight=y%8==0;
                    break;
                case EL_BOHEMIO: // Subtle diagonal weave under the blue satin finish.
                    alpha=alpha/4+((x+y)%8==0?8:0);break;
                case LOCOMOTION_LADTH: // Hammer marks on aged brass.
                    alpha=alpha/2+(x%8==y%8 && y%4<2?15:0);break;
                case EL_CENTAURO: // Paired diagonal impressions under carmine lacquer.
                    alpha=alpha/3+(((x-y)&15)<2?13:0);highlight=((x-y)&15)!=1;break;
                case PINK_FLOYD: alpha=alpha/3+(y%8==0?4:0);break;
                case DALLAS: // Closely spaced diagonal ribs in navy enamel.
                    alpha=alpha/3+((x+y)%8==0?10:0);highlight=(x+y)%8<4;break;
                default: break;
            }
            pixels[i]=(alpha<<24)|(highlight?0xffffff:0);
        }
        return Bitmap.createBitmap(pixels,64,64,Bitmap.Config.ARGB_8888);
    }
    private int tint(int toward,float amount){
        return android.graphics.Color.rgb(
            Math.round(Color.red(base)+(Color.red(toward)-Color.red(base))*amount),
            Math.round(Color.green(base)+(Color.green(toward)-Color.green(base))*amount),
            Math.round(Color.blue(base)+(Color.blue(toward)-Color.blue(base))*amount));
    }
    @Override protected void onBoundsChange(Rect bounds){super.onBoundsChange(bounds);prepare();}
    private void prepare(){
        shell.set(getBounds());inner.set(shell);
        if(shell.isEmpty())return;
        boolean inset=surface==Surface.WELL || pressed;
        if(surface!=Surface.CASE){
            inner.inset(1.65f*density,1.5f*density);
            if(surface==Surface.KEY && !pressed)inner.bottom-=1.4f*density;
        }
        int metal=tint(material.metal,.70f);
        int bright=tint(material.metal,.92f),shadow=tint(Color.BLACK,.55f);
        chrome=new LinearGradient(shell.left,shell.top,shell.right,shell.bottom,
            inset?new int[]{shadow,edge,metal,bright}:new int[]{bright,edge,metal,shadow},
            new float[]{0,.30f,.63f,1},Shader.TileMode.CLAMP);
        float sheen=material.gloss;
        int[] coat;
        float[] stops;
        if(inset){
            coat=new int[]{tint(Color.BLACK,.27f),base,tint(material.metal,.07f),tint(Color.WHITE,.07f)};
            stops=new float[]{0,.12f,.75f,1};
        }else{
            float depth=surface==Surface.KEY?1f:surface==Surface.PANEL?.66f:.45f;
            coat=new int[]{tint(material.metal,sheen*depth),tint(Color.WHITE,sheen*depth*.46f),
                base,tint(Color.BLACK,.15f*depth),tint(Color.BLACK,.27f*depth)};
            stops=new float[]{0,.13f,.50f,.88f,1};
        }
        // Project both corners onto the light direction so long keys keep their full tonal range.
        float slope=material.direction*Math.min(1f,shell.height()/shell.width());
        float travel=(shell.width()*slope+shell.height())/(1+slope*slope);
        finish=new LinearGradient(shell.left,shell.top,shell.left+travel*slope,shell.top+travel,coat,stops,Shader.TileMode.CLAMP);
    }
    @Override public void draw(Canvas c){
        if(shell.isEmpty())return;
        if(surface!=Surface.CASE){paint.setShader(chrome);c.drawRoundRect(shell,radius,radius,paint);}
        float r=Math.max(0,radius-(inner.left-shell.left));
        paint.setShader(finish);c.drawRoundRect(inner,r,r,paint);
        paint.setShader(texture);c.drawRoundRect(inner,r,r,paint);
        if(surface==Surface.PANEL && shell.width()>132*density && shell.height()>52*density){
            float inset=Math.max(5.2f*density,Math.min(radius*.50f,7*density));
            mount(c,shell.left+inset,shell.top+inset);
            mount(c,shell.right-inset,shell.bottom-inset);
            makerMark(c,shell.right-inset-4*density,shell.top+inset);
            makerMark(c,shell.left+inset+4*density,shell.bottom-inset);
        }
        if(surface==Surface.WELL || surface==Surface.KEY){
            trim.set(inner);
            trim.inset(.5f*density,.5f*density);
            detail.setStyle(Paint.Style.STROKE);detail.setStrokeWidth(.65f*density);
            detail.setColor(surface==Surface.WELL || pressed?Color.BLACK:Color.WHITE);
            detail.setAlpha(opacity*(surface==Surface.WELL?60:55)/255);
            c.drawRoundRect(trim,r,r,detail);
        }
    }
    private void mount(Canvas c,float x,float y){
        float d=density;
        detail.setStyle(Paint.Style.FILL);
        detail.setColor(tint(Color.BLACK,.73f));detail.setAlpha(opacity);
        if(material.mount==Mount.INLAY){
            detail.setStrokeWidth(1.25f*d);
            c.drawLine(x-2*d,y+d,x+2*d,y+d,detail);
            detail.setColor(material.metal);detail.setAlpha(opacity*3/4);
            c.drawLine(x-2*d,y,x+2*d,y,detail);
            return;
        }
        c.drawCircle(x,y+.45f*d,1.9f*d,detail);
        detail.setColor(material.metal);detail.setAlpha(opacity*4/5);
        c.drawCircle(x,y,1.45f*d,detail);
        detail.setColor(tint(Color.BLACK,.6f));detail.setAlpha(opacity);
        if(material.mount==Mount.SLOT){
            detail.setStrokeWidth(.55f*d);c.drawLine(x-.95f*d,y+.4f*d,x+.95f*d,y-.4f*d,detail);
        }else if(material.mount==Mount.SOCKET)c.drawCircle(x,y,.68f*d,detail);
        else{
            detail.setColor(Color.WHITE);detail.setAlpha(opacity/2);
            c.drawCircle(x-.42f*d,y-.42f*d,.53f*d,detail);
        }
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
    @Override public void setAlpha(int alpha){opacity=alpha;paint.setAlpha(alpha);invalidateSelf();}
    @Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);detail.setColorFilter(filter);invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
