package mx.beatniz.btuner;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.ContextThemeWrapper;
import android.view.View;

final class Meter extends View {
    private static final int[] MARKS = {-50, -25, -10, 0, 10, 25, 50};
    private static final String[] LABELS = {"-50","-25","-10","0","+10","+25","+50"};
    private static final Typeface SCALE_FONT = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path rail = new Path();
    private final Path pointer = new Path();
    private final Appearance palette;
    private final DialDesign design;
    private final BosqueDial bosqueFace;
    private final Drawable artwork;
    private final RadialGradient glow;
    private final int tolerance;
    private final int fieldColor;
    private double cents = Double.NaN;
    private double targetCents = Double.NaN;
    private long lastFrame;
    private final int[] scaleColors = new int[51];

    Meter(Context context, Appearance palette, int tolerance, DialDesign design) {
        super(context);
        this.palette = palette;
        this.tolerance = tolerance;
        this.design = design;
        bosqueFace=palette.bosque?new BosqueDial(palette,tolerance):null;
        for(int i=0;i<scaleColors.length;i++)scaleColors[i]=palette.needleColor(i,tolerance);
        if (design != null) {
            Context themed = new ContextThemeWrapper(context, palette.day ? design.dayStyle : design.nightStyle);
            android.util.TypedValue field = new android.util.TypedValue();
            themed.getTheme().resolveAttribute(R.attr.dialField, field, true);
            fieldColor = field.data;
            setBackgroundColor(fieldColor);
            artwork = themed.getDrawable(design.artwork).mutate();
            artwork.setAlpha(185);
            artwork.setBounds(0, 0, 360, 184);
            for (int i = -50; i <= 50; i++) {
                float u = i / 50f;
                if (i == -50) rail.moveTo(x(u), design.heightAt(u));
                else rail.lineTo(x(u), design.heightAt(u));
            }
        } else {
            artwork = null;
            fieldColor = palette.panel;
        }
        glow = new RadialGradient(0, -90, 100, (palette.accent & 0xffffff) | 0x24000000, 0, Shader.TileMode.CLAMP);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    void setCents(double value) {
        targetCents = Math.max(-50, Math.min(50, value));
        // Acquire a new signal at its actual position, and clear silence immediately.
        if (Double.isNaN(cents) || Double.isNaN(value)) {
            cents = targetCents;
            lastFrame = android.os.SystemClock.uptimeMillis();
        } else if (cents == targetCents) {
            return;
        } else if (lastFrame == 0) {
            lastFrame = android.os.SystemClock.uptimeMillis();
        }
        postInvalidateOnAnimation();
    }

    private static float x(float u) { return 180 + 146 * u; }

    @Override protected void onDraw(Canvas canvas) {
        if (!Double.isNaN(cents) && cents != targetCents) {
            long now = android.os.SystemClock.uptimeMillis();
            // Time-based easing follows a moving target without restarting an animator per sample.
            double elapsed = Math.max(0, now - lastFrame);
            cents = targetCents + (cents - targetCents) * Math.exp(-elapsed / 58.0);
            lastFrame = now;
            if (Math.abs(targetCents - cents) < .08) cents = targetCents;
            else postInvalidateOnAnimation();
        }
        if (cents == targetCents) lastFrame = 0;
        if(bosqueFace!=null){
            bosqueFace.draw(canvas,getWidth(),getHeight(),cents,getWidth()<210*getResources().getDisplayMetrics().density);
            return;
        }
        if (design == null) {
            classic(canvas);
            return;
        }
        // A single transform registers the printed artwork, scale and needle.
        float scale = Math.min(getWidth() / 360f, getHeight() / 184f);
        canvas.translate((getWidth() - 360 * scale) / 2, (getHeight() - 184 * scale) / 2);
        canvas.scale(scale, scale);
        artwork.draw(canvas);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setColor(palette.border);
        paint.setStrokeWidth(design == DialDesign.INK ? 7 : 4);
        canvas.drawPath(rail, paint);
        paint.setColor(palette.accent);
        paint.setStrokeWidth(1);
        canvas.drawPath(rail, paint);
        paint.setStyle(Paint.Style.FILL);
        for (int tick = -50; tick <= 50; tick += 2) {
            float u = tick / 50f;
            canvas.save();
            orient(canvas, u);
            boolean major = tick % 10 == 0;
            paint.setColor(major ? palette.ink : palette.muted);
            paint.setStrokeWidth(major ? 1.8f : .85f);
            float depth = major ? 10 : 5;
            if (design == DialDesign.INK) canvas.drawLine(-2, 1, 2, depth, paint);
            else if (design == DialDesign.ORBIT && !major) canvas.drawCircle(0, 5, 1.25f, paint);
            else canvas.drawLine(0, 1, 0, depth, paint);
            canvas.restore();
        }
        paint.setTypeface(SCALE_FONT);
        paint.setTextSize(12);
        paint.setTextAlign(Paint.Align.CENTER);
        for (int i=0;i<MARKS.length;i++) {
            int tick=MARKS[i];
            float u = tick / 50f;
            String numeral = LABELS[i];
            float y = design.heightAt(u) - 8;
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2.5f);
            paint.setColor(fieldColor);
            canvas.drawText(numeral, x(u), y, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(tick == 0 ? palette.accent : palette.ink);
            canvas.drawText(numeral, x(u), y, paint);
        }
        // Bracket the in-tune zone with two longer ticks, visible with every light.
        for(int sign:new int[]{-1,1}){
            canvas.save();
            orient(canvas,sign*tolerance/50f);
            paint.setColor(palette.accent);paint.setStrokeWidth(2.4f);
            canvas.drawLine(0,0,0,12,paint);
            canvas.restore();
        }
        if (!Double.isNaN(cents)) {
            float u = (float) Math.max(-1, Math.min(1, cents / 50));
            orient(canvas, u);
            needleLight(canvas, 7);
            pointer.rewind();
            pointer.moveTo(0, -4);
            switch(design){
                case GRIDIRON:
                    pointer.cubicTo(8, 1, 8, 11, 0, 17);
                    pointer.cubicTo(-8, 11, -8, 1, 0, -4);
                    break;
                case INK:
                    pointer.quadTo(9, 10, 1, 19); pointer.quadTo(-8, 14, 0, -4); break;
                case CARMINE:
                    pointer.lineTo(7, 17); pointer.lineTo(0, 12); pointer.lineTo(-7, 17); break;
                case STEEL:
                    pointer.lineTo(5, 4); pointer.lineTo(5, 13); pointer.lineTo(0, 18);
                    pointer.lineTo(-5, 13); pointer.lineTo(-5, 4); break;
                case ORBIT:
                    pointer.cubicTo(4, 2, 8, 15, 0, 19); pointer.cubicTo(-8, 15, -4, 2, 0, -4); break;
                case VELVET:
                    pointer.lineTo(4, 10); pointer.lineTo(0, 22); pointer.lineTo(-4, 10); break;
            }
            pointer.close();
            canvas.drawPath(pointer, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.8f);
            paint.setColor(fieldColor);
            canvas.drawPath(pointer, paint);
            if (design == DialDesign.GRIDIRON) {
                canvas.drawLine(0, 2, 0, 11, paint);
                for (int y = 3; y <= 10; y += 3) canvas.drawLine(-1.6f, y, 1.6f, y, paint);
            }
            paint.setStyle(Paint.Style.FILL);
        }
    }

    private void needleLight(Canvas canvas,float y) {
        int color = palette.needleColor(cents,tolerance);
        float near = (float)Math.max(0,1-Math.abs(cents)/(tolerance+12.0));
        paint.setColor(color);
        paint.setAlpha((int)(42*near));
        canvas.drawCircle(0,y,6+9*near,paint);
        paint.setColor(color);
    }

    private void orient(Canvas canvas, float u) {
        float low = Math.max(-1, u - .005f), high = Math.min(1, u + .005f);
        float dy = design.heightAt(high) - design.heightAt(low);
        canvas.translate(x(u), design.heightAt(u));
        canvas.rotate((float) Math.toDegrees(Math.atan2(dy, x(high) - x(low))));
    }

    private void classic(Canvas c) {
        float scale = Math.min(getWidth() / 360f, getHeight() / 150f);
        c.translate(getWidth() / 2f, (getHeight() - 150 * scale) / 2 + 188 * scale);
        c.scale(scale, scale);
        paint.setColor(0xffffffff);
        paint.setShader(glow);
        c.drawCircle(0, -90, 100, paint);
        paint.setShader(null);
        for (int t = -50; t <= 50; t += 2) {
            c.save();
            c.rotate(t * 1.48f);
            paint.setColor(scaleColors[Math.abs(t)]);
            paint.setAlpha(100); paint.setStrokeWidth(6); c.drawLine(0, -158, 0, -148, paint);
            paint.setAlpha(255); paint.setStrokeWidth(1); c.drawLine(0, -158, 0, t % 10 == 0 ? -143 : -152, paint);
            c.restore();
        }
        paint.setTextSize(12); paint.setTextAlign(Paint.Align.CENTER); paint.setColor(palette.muted);
        for (int t : MARKS) {
            double angle = Math.toRadians(t * 1.48);
            c.drawText((t > 0 ? "+" : "") + t, (float) (169 * Math.sin(angle)), (float) (-169 * Math.cos(angle)), paint);
        }
        if (!Double.isNaN(cents)) {
            c.rotate((float) Math.max(-50, Math.min(50, cents)) * 1.48f);
            paint.setStrokeCap(Paint.Cap.ROUND);paint.setColor(palette.panel);paint.setStrokeWidth(7);
            c.drawLine(0,-164,0,-132,paint);
            needleLight(c, -148); paint.setStrokeWidth(4); paint.setStrokeCap(Paint.Cap.ROUND);
            c.drawLine(0, -164, 0, -132, paint);
        }
    }
}
