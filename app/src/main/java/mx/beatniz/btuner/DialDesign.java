package mx.beatniz.btuner;

import android.graphics.Typeface;

/** Artwork, lettering and scale geometry for the illustrated instrument faces. */
enum DialDesign {
    STEEL(R.drawable.dial_cyc, R.style.DialSteelDay, R.style.DialSteelNight, "sans-serif-condensed", Typeface.BOLD, 3),
    INK(R.drawable.dial_ladth, R.style.DialInkDay, R.style.DialInkNight, "serif", Typeface.BOLD_ITALIC, 8),
    VELVET(R.drawable.dial_bohemio, R.style.DialVelvetDay, R.style.DialVelvetNight, "serif", Typeface.ITALIC, 18),
    CARMINE(R.drawable.dial_centauro, R.style.DialCarmineDay, R.style.DialCarmineNight, "serif", Typeface.BOLD, 5),
    ORBIT(R.drawable.dial_astro, R.style.DialOrbitDay, R.style.DialOrbitNight, "sans-serif-condensed", Typeface.BOLD, 22),
    GRIDIRON(R.drawable.dial_dallas, R.style.DialDallasDay, R.style.DialDallasNight, "sans-serif-condensed", Typeface.BOLD_ITALIC, 6);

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
            case DALLAS: return GRIDIRON;
            case ASTRO_SKULL: return ORBIT;
            case EL_CENTAURO: return CARMINE;
            case EL_BOHEMIO: return VELVET;
            case CENTAUROS_Y_CAUDILLOS: return STEEL;
            case LOCOMOTION_LADTH: return INK;
            default: return null;
        }
    }

    // u is a signed fraction of the ±50 cents scale. The needle and ticks
    // share this mapping, including the corners of the stepped steel rail.
    float heightAt(float u) {
        float a = Math.abs(u);
        switch (this) {
            case GRIDIRON: return 38;
            case STEEL: return 31 + 51 * a + 28 * Math.max(0, a - .55f);
            case INK: return 40 + 38 * a * a + 9 * (float) Math.sin(u * Math.PI * 1.5);
            case VELVET: return 34 + 55 * a * a;
            case CARMINE: return 35 + 57 * a - 27 * Math.max(0, a - .64f);
            case ORBIT: return 30 + 114 * (1 - (float) Math.sqrt(1 - .88f * u * u));
            default: throw new AssertionError(this);
        }
    }
}
