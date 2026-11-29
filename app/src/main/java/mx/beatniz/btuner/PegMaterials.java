package mx.beatniz.btuner;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Canvas;
import android.graphics.drawable.BitmapDrawable;

/** Photographed surfaces mapped to the mechanical parts, independently of the peg layout. */
final class PegMaterials {
    private final Bitmap button, veneer;
    private final BitmapShader grain;
    private final Paint grainInk=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Paint buttonInk=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final RectF paddle=new RectF();
    private final Matrix mapping=new Matrix();

    PegMaterials(Context context,int buttonResource,boolean lacquer,boolean charcoal,Appearance.Theme theme){
        button=buttonResource==0?null:bitmap(context,buttonResource);
        veneer=bitmap(context,R.drawable.peg_walnut);
        grain=new BitmapShader(veneer,Shader.TileMode.MIRROR,Shader.TileMode.MIRROR);
        grainInk.setShader(grain);
        ColorMatrix tone=new ColorMatrix();
        tone.setSaturation(charcoal?.16f:lacquer?.35f:.82f);
        if(InstrumentFinish.enabled(theme)){
            int tint=InstrumentFinish.wood(theme);float mix=.32f;
            tone.postConcat(new ColorMatrix(new float[]{.68f,0,0,0,android.graphics.Color.red(tint)*mix,
                0,.68f,0,0,android.graphics.Color.green(tint)*mix,0,0,.68f,0,android.graphics.Color.blue(tint)*mix,0,0,0,1,0}));
            int metal=InstrumentFinish.metal(theme);
            buttonInk.setColorFilter(new ColorMatrixColorFilter(new ColorMatrix(new float[]{
                .80f,0,0,0,android.graphics.Color.red(metal)*.20f,0,.80f,0,0,android.graphics.Color.green(metal)*.20f,
                0,0,.80f,0,android.graphics.Color.blue(metal)*.20f,0,0,0,1,0})));
        }
        grainInk.setColorFilter(new ColorMatrixColorFilter(tone));
        grainInk.setAlpha(lacquer?65:charcoal?86:178);
    }
    private static Bitmap bitmap(Context context,int resource){
        return ((BitmapDrawable)context.getDrawable(resource)).getBitmap();
    }
    void size(float boardWidth,float density){
        // Keep fibres at instrument scale, also on long twelve-string heads and harp consoles.
        float width=Math.min(boardWidth,105*density);
        float scale=width/veneer.getWidth();
        mapping.setScale(scale,scale);
        grain.setLocalMatrix(mapping);
    }
    void veneer(Canvas c,Path outline){c.drawPath(outline,grainInk);}
    void button(Canvas c,float x,float y,float direction,float width,float height,float angle){
        float scale=Math.min(width/button.getWidth(),height/button.getHeight());
        float halfW=button.getWidth()*scale*.5f,halfH=button.getHeight()*scale*.5f;
        paddle.set(-halfW,-halfH,halfW,halfH);
        c.save();c.translate(x,y);c.scale(direction,1);c.rotate(angle);
        c.drawBitmap(button,null,paddle,buttonInk);c.restore();
    }
}
