package mx.beatniz.btuner;

import android.content.Context;
import android.graphics.drawable.Drawable;

/** Print placement in the dial's fixed 320 × 144 coordinate system, below the graduations. */
enum DialArtwork {
    PINES(R.drawable.dial_bosque, 160, 94, 142, 60, 150, 155),
    FORK(R.drawable.dial_grafito, 160, 92, 74, 46, 135, 145),
    HELMET(R.drawable.dial_astro, 160, 88, 106, 82, 160, 155),
    HORNS(R.drawable.dial_centauro, 125, 89, 78, 69, 153, 179),
    PORCELAIN(R.drawable.dial_bohemio, 160, 83, 86, 68, 160, 170),
    DESERT(R.drawable.dial_cyc, 160, 105, 144, 36, 135, 145),
    DRAGON(R.drawable.dial_ladth, 160, 92, 158, 57, 140, 155),
    STAR(R.drawable.dial_dallas, 160, 88, 66, 64, 150, 165),
    FRANJA(R.drawable.dial_puebla, 160, 90, 116, 65, 145, 160),
    PRISM(R.drawable.dial_prism, 160, 90, 208, 68, 145, 145),
    CEMENTO(R.drawable.dial_cruz_azul, 160, 85, 96, 92, 125, 138),
    RAVEN(R.drawable.dial_albedo, 160, 91, 158, 64, 140, 150);

    private final int resource, centerX, centerY, width, height, dayAlpha, nightAlpha;

    DialArtwork(int resource, int centerX, int centerY, int width, int height, int dayAlpha, int nightAlpha) {
        this.resource=resource;
        this.centerX=centerX;
        this.centerY=centerY;
        this.width=width;
        this.height=height;
        this.dayAlpha=dayAlpha;
        this.nightAlpha=nightAlpha;
    }

    Drawable print(Context context, Appearance palette) {
        Drawable image=AnalogAsset.artwork(context,this==RAVEN && palette.day?R.drawable.albedo_dial_day:resource,palette);
        int sourceWidth=image.getIntrinsicWidth(), sourceHeight=image.getIntrinsicHeight();
        float scale=Math.min((float)width/sourceWidth, (float)height/sourceHeight);
        int w=Math.round(sourceWidth*scale), h=Math.round(sourceHeight*scale);
        int left=centerX-w/2, top=centerY-h/2;
        image.setBounds(left, top, left+w, top+h);
        image.setAlpha(palette.day?dayAlpha:nightAlpha);
        if(this!=HORNS){
            // A restrained ink impression shares the enamel's pigment instead of a pasted photo.
            android.graphics.ColorMatrix matrix=new android.graphics.ColorMatrix();
            matrix.setSaturation(this==HELMET?.12f:this==CEMENTO?.46f:.55f);
            int pigment=palette.day?palette.border:palette.panel;
            float blend=this==CEMENTO?(palette.day?.24f:.30f):(palette.day?.16f:.20f), gain=1-blend;
            android.graphics.ColorMatrix enamel=new android.graphics.ColorMatrix(new float[]{
                gain,0,0,0,android.graphics.Color.red(pigment)*blend,
                0,gain,0,0,android.graphics.Color.green(pigment)*blend,
                0,0,gain,0,android.graphics.Color.blue(pigment)*blend,
                0,0,0,1,0});
            matrix.postConcat(enamel);
            image.setColorFilter(new android.graphics.ColorMatrixColorFilter(matrix));
        }
        return image;
    }
}
