package mx.beatniz.btuner;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;

/** The persistent seal uses the same motif as the momentary confirmation animation. */
final class TuningBadge {
    private TuningBadge(){}
    static Drawable create(Context context,Appearance palette,int pixels){
        int metal=InstrumentHardware.metal(palette.theme);
        GradientDrawable rim=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{Appearance.mix(metal,0xffffffff,.40),metal,Appearance.mix(metal,0xff111419,.66),metal});
        rim.setShape(GradientDrawable.OVAL);
        int stroke=Math.max(1,Math.round(pixels/16f));
        rim.setStroke(stroke,Appearance.mix(palette.lampColor,0xffe2e6ea,.53));
        GradientDrawable inset=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{Appearance.mix(palette.panel,0xff000000,.25),palette.tile});
        inset.setShape(GradientDrawable.OVAL);
        Drawable motif=AnalogAsset.artwork(context,resource(palette.theme),palette);
        LayerDrawable seal=new LayerDrawable(new Drawable[]{rim,inset,motif});
        seal.setLayerInset(1,stroke,stroke,stroke,stroke);
        seal.setLayerInset(2,stroke*2,stroke*2,stroke*2,stroke*2);
        seal.setBounds(0,0,pixels,pixels);
        return seal;
    }
    static int resource(Appearance.Theme theme){
        switch(theme){
            case ALBEDO:return R.drawable.albedo_confirmation;
            case BOSQUE:return R.drawable.bosque_confirmation;
            case GRAFITO:return R.drawable.grafito_confirmation;
            case ASTRO_SKULL:return R.drawable.astro_confirmation;
            case EL_CENTAURO:return R.drawable.centauro_confirmation;
            case EL_BOHEMIO:return R.drawable.bohemio_confirmation;
            case CENTAUROS_Y_CAUDILLOS:return R.drawable.cyc_confirmation;
            case LOCOMOTION_LADTH:return R.drawable.ladth_confirmation;
            case DALLAS:return R.drawable.dallas_confirmation;
            case PINK_FLOYD:return R.drawable.prism_confirmation;
            case CRUZ_AZUL:return R.drawable.cruz_azul_confirmation;
            case PUEBLA:return R.drawable.puebla_confirmation;
            default:throw new AssertionError(theme);
        }
    }
}
