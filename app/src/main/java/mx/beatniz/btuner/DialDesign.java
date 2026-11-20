package mx.beatniz.btuner;

import android.graphics.Typeface;

/** Artwork, lettering and bezel geometry for the illustrated instrument faces. */
enum DialDesign {
    STEEL(R.drawable.dial_cyc, R.style.DialSteelDay, R.style.DialSteelNight, "sans-serif-condensed", Typeface.BOLD, 3),
    INK(R.drawable.dial_ladth, R.style.DialInkDay, R.style.DialInkNight, "serif", Typeface.BOLD_ITALIC, 8),
    VELVET(R.drawable.dial_bohemio, R.style.DialVelvetDay, R.style.DialVelvetNight, "serif", Typeface.ITALIC, 18),
    CARMINE(R.drawable.dial_centauro, R.style.DialCarmineDay, R.style.DialCarmineNight, "serif", Typeface.BOLD, 5),
    ORBIT(R.drawable.dial_astro, R.style.DialOrbitDay, R.style.DialOrbitNight, "sans-serif-condensed", Typeface.BOLD, 8),
    GRIDIRON(R.drawable.dial_dallas, R.style.DialDallasDay, R.style.DialDallasNight, "sans-serif-condensed", Typeface.BOLD_ITALIC, 6),
    PRISM(R.drawable.dial_prism, R.style.DialPrismDay, R.style.DialPrismNight, "serif", Typeface.NORMAL, 7);

    final int artwork, dayStyle, nightStyle, radius;
    final Typeface title;

    DialDesign(int artwork, int dayStyle, int nightStyle, String family, int style, int radius) {
        this.artwork = artwork;
        this.dayStyle = dayStyle;
        this.nightStyle = nightStyle;
        this.radius = radius;
        title = Typeface.create(family, style);
    }

    static DialDesign forTheme(Appearance.Theme theme) {
        switch (theme) {
            case PINK_FLOYD: return PRISM;
            case DALLAS: return GRIDIRON;
            case ASTRO_SKULL: return ORBIT;
            case EL_CENTAURO: return CARMINE;
            case EL_BOHEMIO: return VELVET;
            case CENTAUROS_Y_CAUDILLOS: return STEEL;
            case LOCOMOTION_LADTH: return INK;
            default: return null;
        }
    }
}
