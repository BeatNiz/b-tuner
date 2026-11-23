package mx.beatniz.btuner;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/** Soft, single-ink impression printed inside the scale of a moving-coil dial. */
final class DialWatermark {
    private static final int SAMPLES_PER_UNIT = 4;
    private static final Bitmap[] masks = new Bitmap[Appearance.Theme.values().length];
    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF bounds = new RectF();
    private final Bitmap mask;

    DialWatermark(Context context, Appearance colors, int trim) {
        int index = colors.theme.ordinal();
        if (masks[index] == null) {
            Drawable plate = context.getDrawable(colors.theme.watermark);
            float density = context.getResources().getDisplayMetrics().density;
            int width = Math.round(plate.getIntrinsicWidth() * SAMPLES_PER_UNIT / density);
            int height = Math.round(plate.getIntrinsicHeight() * SAMPLES_PER_UNIT / density);
            masks[index] = soften(plate, width, height);
        }
        mask = masks[index];
        float halfWidth = mask.getWidth() / (2f * SAMPLES_PER_UNIT);
        float halfHeight = mask.getHeight() / (2f * SAMPLES_PER_UNIT);
        // A small maker's signature opposite the illustration, below the scale.
        boolean centauro=colors.theme==Appearance.Theme.EL_CENTAURO;
        boolean cyc=colors.theme==Appearance.Theme.CENTAUROS_Y_CAUDILLOS;
        float scale=Math.min((centauro?75f:cyc?44f:72f)/(2*halfWidth),(centauro?64f:cyc?40f:13f)/(2*halfHeight));
        float x=centauro?204:160,y=centauro?95:cyc?76:119;
        bounds.set(x-halfWidth*scale,y-halfHeight*scale,x+halfWidth*scale,y+halfHeight*scale);
        int pigment = Appearance.mix(trim, colors.ink, colors.day ? .73 : .56);
        ink.setColor(Appearance.mix(pigment, colors.accent, .12));
        ink.setAlpha(centauro?(colors.day?155:174):(colors.day?100:119));
    }

    private static Bitmap soften(Drawable plate, int width, int height) {
        Bitmap source = Bitmap.createBitmap(width + 8, height + 8, Bitmap.Config.ARGB_8888);
        plate.setBounds(4, 4, width + 4, height + 4);
        plate.draw(new Canvas(source));
        Paint edge = new Paint();
        edge.setMaskFilter(new BlurMaskFilter(.40f * SAMPLES_PER_UNIT, BlurMaskFilter.Blur.NORMAL));
        Bitmap result = source.extractAlpha(edge, null);
        source.recycle();
        return result;
    }

    void draw(Canvas canvas) {
        canvas.drawBitmap(mask, null, bounds, ink);
    }
}
