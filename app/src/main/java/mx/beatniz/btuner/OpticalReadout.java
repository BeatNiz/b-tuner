package mx.beatniz.btuner;

import android.graphics.*;

/** Two masked light apertures and a tapered optical pointer, in dial coordinates. */
final class OpticalReadout {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Matrix scroll=new Matrix();
    private final Shader fringe, aperture;
    private final Shader[] blades=new Shader[64];
    private final int[] bladeKeys=new int[64];
    private final Path pointer=new Path();
    private final int hue;


    OpticalReadout(Appearance colors){this(colors,false);}
    OpticalReadout(Appearance colors,boolean blackGlass){
        boolean day=colors.day;
        hue=emitter(colors);
        int white=blackGlass?0xfff0f2f5:day?Appearance.mix(colors.panel,colors.ink,.56):Appearance.mix(hue,Color.WHITE,.85);
        int edge=blackGlass?0xff050608:day?Appearance.mix(colors.panel,colors.ink,.20):Appearance.mix(colors.background,hue,.27);
        fringe=new LinearGradient(-32,0,32,0,new int[]{edge,white,edge},null,Shader.TileMode.REPEAT);
        // Feather all four edges. The stationary mask is independent of the moving light.
        int width=80,height=42;
        int[] pixels=new int[width*height];
        for(int y=0;y<height;y++)for(int x=0;x<width;x++){
            double nx=(2*x+1.0)/width-1,ny=(2*y+1.0)/height-1;
            double strength=Math.max(0,1-Math.pow(Math.abs(nx),3))*Math.max(0,1-Math.pow(Math.abs(ny),6));
            pixels[y*width+x]=Color.argb((int)(strength*230),255,255,255);
        }
        Bitmap mask=Bitmap.createBitmap(pixels,width,height,Bitmap.Config.ARGB_8888);
        Shader window=new BitmapShader(mask,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);
        aperture=new ComposeShader(fringe,window,PorterDuff.Mode.DST_IN);
        pointer.moveTo(-5,0);pointer.lineTo(-1,-101);pointer.quadTo(0,-105,1,-101);
        pointer.lineTo(5,0);pointer.close();
    }
    static int emitter(Appearance colors){
        int selected=colors.lampColor;
        int chroma=Math.max(Color.red(selected),Math.max(Color.green(selected),Color.blue(selected)))-
                Math.min(Color.red(selected),Math.min(Color.green(selected),Color.blue(selected)));
        return colors.theme==Appearance.Theme.ASTRO_SKULL && chroma<36?
                (colors.day?0xff3279ac:0xff66baff):colors.accent;
    }
    void lamps(Canvas c,float phase){lamps(c,phase,1);}
    void lamps(Canvas c,float phase,float intensity){
        scroll.setTranslate(40+phase*(64f/12f),0);fringe.setLocalMatrix(scroll);
        paint.setStyle(Paint.Style.FILL);paint.setShader(aperture);paint.setColor(Color.WHITE);paint.setAlpha(Math.round(255*intensity));
        for(int side=0;side<2;side++){
            c.save();c.translate(side==0?75:165,70);c.drawRect(0,0,80,42,paint);c.restore();
        }
        paint.setShader(null);
    }
    void pointer(Canvas c,float angle,boolean live,boolean glow,int hue){
        int slot=(hue ^ (hue>>>9) ^ (hue>>>17)) & 63;
        if(blades[slot]==null || bladeKeys[slot]!=hue){
            bladeKeys[slot]=hue;
        blades[slot]=new LinearGradient(-5,0,5,0,new int[]{Appearance.mix(hue,Color.BLACK,.65),hue,
                Appearance.mix(hue,Color.WHITE,.9),hue,Appearance.mix(hue,Color.BLACK,.72)},
                new float[]{0,.36f,.54f,.68f,1},Shader.TileMode.CLAMP);
        }
        c.save();c.translate(160,131);c.rotate(angle);
        if(glow && live){
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setColor(hue);
            for(int i=3;i>0;i--){
                paint.setAlpha(12+(3-i)*12);paint.setStrokeWidth(i*2.4f);c.drawPath(pointer,paint);
            }
        }
        paint.setStyle(Paint.Style.FILL);paint.setColor(Color.WHITE);
        paint.setShader(blades[slot]);paint.setAlpha(live?255:125);
        c.drawPath(pointer,paint);paint.setShader(null);c.restore();
    }
}
