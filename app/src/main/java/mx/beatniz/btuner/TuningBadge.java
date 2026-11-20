package mx.beatniz.btuner;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;

/** The persistent seal uses the same motif as the momentary confirmation animation. */
final class TuningBadge {
    private TuningBadge(){}
    static Drawable create(Context context,Appearance palette,int pixels){
        GradientDrawable rim=new GradientDrawable();
        rim.setShape(GradientDrawable.OVAL);
        rim.setColor(0xff26303b);
        int stroke=Math.max(1,Math.round(pixels/16f));
        rim.setStroke(stroke,Appearance.mix(palette.lampColor,0xffe2e6ea,.53));
        Drawable motif=context.getDrawable(resource(palette.theme)).mutate();
        LayerDrawable seal=new LayerDrawable(new Drawable[]{rim,motif});
        seal.setLayerInset(1,stroke,stroke,stroke,stroke);
        seal.setBounds(0,0,pixels,pixels);
        return seal;
    }
    static int resource(Appearance.Theme theme){
        switch(theme){
            case BOSQUE:return R.drawable.bosque_confirmation;
            case GRAFITO:return R.drawable.grafito_confirmation;
            case ASTRO_SKULL:return R.drawable.astro_confirmation;
            case EL_CENTAURO:return R.drawable.centauro_confirmation;
            case EL_BOHEMIO:return R.drawable.bohemio_confirmation;
            case CENTAUROS_Y_CAUDILLOS:return R.drawable.cyc_confirmation;
            case LOCOMOTION_LADTH:return R.drawable.ladth_confirmation;
            case DALLAS:return R.drawable.dallas_confirmation;
            case PINK_FLOYD:return R.drawable.prism_confirmation;
            case PUEBLA:return R.drawable.puebla_confirmation;
            default:throw new AssertionError(theme);
        }
    }
}
