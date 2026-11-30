package mx.beatniz.btuner;

import android.graphics.Typeface;

/** Lettering and bezel geometry for the illustrated instrument faces. */
enum DialDesign {
    STEEL("sans-serif-condensed", Typeface.BOLD, 3),
    INK("serif", Typeface.BOLD_ITALIC, 8),
    VELVET("serif", Typeface.ITALIC, 18),
    CARMINE("serif", Typeface.BOLD, 5),
    ORBIT("sans-serif-condensed", Typeface.BOLD, 8),
    GRIDIRON("sans-serif-condensed", Typeface.BOLD_ITALIC, 6),
    FRANJA("sans-serif-condensed", Typeface.BOLD_ITALIC, 9),
    PRISM("serif", Typeface.NORMAL, 7),
    CEMENTO("sans-serif-condensed", Typeface.BOLD, 6),
    RAVEN("serif", Typeface.BOLD, 12);

    final int radius;
    final Typeface title;

    DialDesign(String family, int style, int radius) {
        this.radius = radius;
        title = Typeface.create(family, style);
    }

    static DialDesign forTheme(Appearance.Theme theme) {
        switch (theme) {
            case CRUZ_AZUL: return CEMENTO;
            case ALBEDO: return RAVEN;
            case PINK_FLOYD: return PRISM;
            case PUEBLA: return FRANJA;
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
