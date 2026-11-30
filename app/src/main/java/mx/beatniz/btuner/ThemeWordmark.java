package mx.beatniz.btuner;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** A fitted maker's inscription, independent of the note's typography. */
final class ThemeWordmark extends View {
    private final Appearance colors;
    private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path letters=new Path(),glyph=new Path();
    ThemeWordmark(Context context,Appearance colors){
        super(context);this.colors=colors;setContentDescription("B-Tuner");
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);
        float d=getResources().getDisplayMetrics().density;
        String family="sans-serif-condensed";int style=Typeface.BOLD;
        float skew=0,spacing=.015f;
        switch(colors.theme){
            case ALBEDO:family="serif";style=Typeface.BOLD;spacing=.035f;break;
            case BOSQUE:style=Typeface.BOLD_ITALIC;break;
            case GRAFITO:family="monospace";spacing=-.045f;break;
            case ASTRO_SKULL:family="sans-serif-medium";spacing=.025f;break;
            case EL_CENTAURO:family="serif";spacing=-.02f;break;
            case EL_BOHEMIO:family="serif";style=Typeface.BOLD_ITALIC;spacing=-.035f;break;
            case LOCOMOTION_LADTH:family="serif";style=Typeface.BOLD_ITALIC;skew=-.08f;break;
            case CENTAUROS_Y_CAUDILLOS:spacing=.04f;break;
            case DALLAS:style=Typeface.BOLD_ITALIC;break;
            case CRUZ_AZUL:family="sans-serif-black";spacing=.015f;break;
            case PUEBLA:style=Typeface.BOLD_ITALIC;spacing=.025f;break;
            case PINK_FLOYD:family="sans-serif-thin";style=Typeface.NORMAL;spacing=.065f;break;
        }
        ink.setTypeface(Typeface.create(family,style));ink.setTextSkewX(skew);
        ink.setTextSize(27*d);String title="B-Tuner";
        float natural=ink.measureText(title)+6*27*d*spacing;
        float fit=Math.min(1,(getWidth()-3*d)/Math.max(1,natural));
        ink.setTextSize(27*d*fit);
        float baseline=(getHeight()-ink.ascent()-ink.descent())*.5f;
        letters.rewind();float x=d;
        for(int i=0;i<title.length();i++){
            glyph.rewind();ink.getTextPath(title,i,i+1,x,baseline,glyph);letters.addPath(glyph);
            x+=ink.measureText(title,i,i+1)+27*d*fit*spacing;
        }
        int metal=InstrumentHardware.metal(colors.theme);
        int top=colors.day?Appearance.mix(colors.ink,metal,.2):Appearance.mix(colors.ink,metal,.18);
        int bottom=colors.day?colors.ink:Appearance.mix(metal,colors.ink,.35);
        c.save();c.translate(0,.7f*d);ink.setColor(colors.day?0x70ffffff:0xc0000000);
        ink.setStyle(Paint.Style.STROKE);ink.setStrokeWidth(.7f*d);c.drawPath(letters,ink);c.restore();
        ink.setStyle(Paint.Style.FILL);ink.setAlpha(255);
        ink.setShader(new LinearGradient(0,baseline+ink.ascent(),0,baseline,
            new int[]{top,colors.ink,bottom},new float[]{0,.48f,1},Shader.TileMode.CLAMP));
        c.drawPath(letters,ink);ink.setShader(null);
        // A small coloured maker's dash; the word itself remains clear metal/porcelain.
        ink.setColor(colors.accent);ink.setStrokeWidth(1.4f*d);ink.setStrokeCap(Paint.Cap.ROUND);
        float dashX=ink.measureText("B")+2*d;
        if(colors.theme!=Appearance.Theme.PINK_FLOYD)
            c.drawLine(dashX,baseline+2*d,Math.min(x-2*d,dashX+7*d),baseline+2*d,ink);
    }
}
