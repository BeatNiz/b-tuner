package mx.beatniz.btuner;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

final class Meter extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private double cents = Double.NaN;
    Meter(Context context) { super(context); }
    void setCents(double value) { cents = value; invalidate(); }
    @Override protected void onDraw(Canvas canvas) {
        float d = getResources().getDisplayMetrics().density;
        float half = getWidth()/2f, span = half - 18*d, baseline = getHeight() - 7*d;
        paint.setStrokeWidth(2*d);
        for (int tick = -10; tick <= 10; tick++) {
            float x = half + span * tick / 10f;
            paint.setColor(Math.abs(tick) <= 1 ? 0xff9bf5b6 : 0xff596c63);
            canvas.drawLine(x, baseline, x, baseline - (tick % 5 == 0 ? 20 : 9)*d, paint);
        }
        if (!Double.isNaN(cents)) {
            float x = half + (float)Math.max(-1,Math.min(1,cents/50)) * span;
            paint.setColor(Math.abs(cents) <= 5 ? 0xff9bf5b6 : 0xffffcc87);
            paint.setStrokeWidth(4*d);
            canvas.drawLine(x, baseline-30*d, x, baseline+2*d, paint);
        }
    }
}
