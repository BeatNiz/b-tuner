package mx.beatniz.btuner;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;

/** A small cast/engraved relief, rendered once per size rather than on every audio frame. */
final class AnalogAsset extends Drawable {
    private final Drawable source;
    private final Appearance palette;
    private final Integer light;
    private final float density;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private Bitmap relief;

    static Drawable glyph(Context context,int resource,Appearance palette,int light){
        return new AnalogAsset(context,resource,palette,light);
    }
    static Drawable artwork(Context context,int resource,Appearance palette){
        return new AnalogAsset(context,resource,palette,null);
    }
    private AnalogAsset(Context context,int resource,Appearance palette,Integer light){
        source=context.getDrawable(resource).mutate();this.palette=palette;this.light=light;
        density=context.getResources().getDisplayMetrics().density;
    }
    @Override public int getIntrinsicWidth(){return source.getIntrinsicWidth();}
    @Override public int getIntrinsicHeight(){return source.getIntrinsicHeight();}
    @Override protected void onBoundsChange(Rect bounds){
        if(bounds.isEmpty())return;
        // Dial artwork is drawn in logical units; oversample for its subsequent canvas scale.
        float scale=Math.min(light==null?Math.max(1,density):1,384f/Math.max(bounds.width(),bounds.height()));
        int w=Math.max(1,Math.round(bounds.width()*scale)),h=Math.max(1,Math.round(bounds.height()*scale));
        if(relief!=null && relief.getWidth()==w && relief.getHeight()==h)return;
        Bitmap mask=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        source.setBounds(0,0,w,h);source.draw(new Canvas(mask));
        int[] pixels=new int[w*h],shaded=new int[w*h];mask.getPixels(pixels,0,w,0,0,w,h);mask.recycle();
        float polish=InstrumentHardware.polish(palette.theme);
        float direction=InstrumentHardware.brushing(palette.theme);
        int metal=InstrumentHardware.metal(palette.theme);
        int reach=Math.max(1,Math.round(Math.min(w,h)*.012f));
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){
            int at=y*w+x,original=pixels[at],alpha=Color.alpha(original);
            if(alpha==0)continue;
            int color=light==null?original:light;
            float height=(y+x*direction)/(h+w*direction);
            float sheen=(float)Math.exp(-Math.pow((height-.24)/.12,2));
            int before=Color.alpha(pixels[Math.max(0,y-reach)*w+Math.max(0,x-reach)]);
            int after=Color.alpha(pixels[Math.min(h-1,y+reach)*w+Math.min(w-1,x+reach)]);
            float bevel=(after-before)/255f;
            double strength=light==null?.13:.30;
            color=Appearance.mix(color,metal,light==null?.10:.16);
            if(light==null && palette.theme==Appearance.Theme.ASTRO_SKULL){
                int gray=(Color.red(color)+Color.green(color)+Color.blue(color))/3;
                color=Appearance.mix(color,Color.rgb(gray,gray,gray),.35);
            }
            double shine=Math.max(0,bevel)*strength+sheen*polish*(light==null?.17:.38);
            double shade=Math.max(0,-bevel)*strength+Math.max(0,height-.55)*(light==null?.15:.35);
            color=Appearance.mix(color,Color.WHITE,Math.min(.62,shine));
            color=Appearance.mix(color,Color.BLACK,Math.min(.48,shade));
            shaded[at]=(alpha<<24)|(color&0xffffff);
        }
        relief=Bitmap.createBitmap(shaded,w,h,Bitmap.Config.ARGB_8888);
    }
    @Override public void draw(Canvas canvas){if(relief!=null)canvas.drawBitmap(relief,null,getBounds(),paint);}
    @Override public void setAlpha(int value){paint.setAlpha(value);invalidateSelf();}
    @Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
