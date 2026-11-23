package mx.beatniz.btuner;

import android.content.Context;
import android.graphics.drawable.Drawable;

/** Print placement in the dial's fixed 320 × 144 coordinate system, below the graduations. */
enum DialArtwork {
    PINES(R.drawable.dial_bosque, 145, 91, 138, 64, 151, 179),
    FORK(R.drawable.dial_grafito, 139, 89, 112, 68, 159, 178),
    HELMET(R.drawable.dial_astro, 126, 89, 80, 74, 150, 170),
    HORNS(R.drawable.dial_centauro, 125, 89, 78, 69, 153, 179),
    PORCELAIN(R.drawable.dial_bohemio, 128, 88, 80, 68, 166, 167),
    DESERT(R.drawable.dial_cyc, 126, 94, 102, 54, 162, 176),
    DRAGON(R.drawable.dial_ladth, 156, 92, 159, 58, 165, 181),
    STAR(R.drawable.dial_dallas, 134, 87, 72, 67, 153, 175),
    FRANJA(R.drawable.dial_puebla, 153, 92, 152, 61, 140, 155),
    PRISM(R.drawable.dial_prism, 160, 86, 234, 76, 163, 145),
    RAVEN(R.drawable.dial_albedo, 160, 91, 170, 66, 155, 170);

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
        return image;
    }
}
