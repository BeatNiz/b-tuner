package mx.beatniz.btuner;
import android.content.Context;
import android.graphics.*;
import android.view.View;

final class Meter extends View {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Appearance palette;
    private final android.graphics.drawable.Drawable chart, badge, orbit;
    private double cents=Double.NaN;
    private final int tolerance;
    private final RadialGradient glow;
    private static final int[] MARKS={-50,-25,-10,0,10,25,50};
    Meter(Context context,Appearance palette,int tolerance,Appearance.Theme theme) {
        super(context); this.palette=palette; this.tolerance=tolerance;
        boolean astro=theme==Appearance.Theme.ASTRO_SKULL;
        boolean bohemio=theme==Appearance.Theme.EL_BOHEMIO;
        switch(theme){
            case LOCOMOTION_LADTH:
                chart=context.getDrawable(R.drawable.ladth_trails).mutate();
                badge=context.getDrawable(R.drawable.ladth_disc);
                break;
            case CENTAUROS_Y_CAUDILLOS:
                chart=context.getDrawable(R.drawable.cyc_riffs).mutate();
                badge=context.getDrawable(R.drawable.cyc_guitarist);
                break;
            case EL_BOHEMIO:
                chart=context.getDrawable(R.drawable.bohemio_marquee).mutate();
                badge=context.getDrawable(R.drawable.bohemio_portrait);
                break;
            case EL_CENTAURO:
                chart=context.getDrawable(R.drawable.centauro_engraving).mutate();
                badge=context.getDrawable(R.drawable.centauro_mask);
                break;
            case ASTRO_SKULL:
                chart=context.getDrawable(R.drawable.astro_chart).mutate();
                badge=context.getDrawable(R.drawable.astro_skull);
                break;
            default:
                chart=null;badge=null;
        }
        orbit=astro?context.getDrawable(R.drawable.astro_orbit).mutate():null;
        if(chart!=null){
            chart.setTint(palette.accent); chart.setAlpha(palette.day?112:140);
            chart.setBounds(-175,-209,175,-76);
            if(bohemio || theme==Appearance.Theme.CENTAUROS_Y_CAUDILLOS || theme==Appearance.Theme.LOCOMOTION_LADTH)badge.setBounds(-122,-100,-48,-26);
            else badge.setBounds(-116,-94,-51,-29);
        }
        if(orbit!=null){
            orbit.setBounds(badge.getBounds()); orbit.setTint(palette.accent);
        }
        glow=new RadialGradient(0,-90,100,(palette.accent&0xffffff)|0x24000000,0,Shader.TileMode.CLAMP);
    }
    void setCents(double value) { cents=value; invalidate(); }
    @Override protected void onDraw(Canvas c) {
        float scale=Math.min(getWidth()/360f,getHeight()/150f);
        c.translate(getWidth()/2f,(getHeight()-150*scale)/2+150*scale); c.scale(scale,scale);
        c.translate(0,38);
        p.setColor(0xffffffff);p.setShader(glow);
        c.drawCircle(0,-90,100,p); p.setShader(null);
        if(chart!=null){chart.draw(c);badge.draw(c);}
        if(orbit!=null){orbit.draw(c);}
        for(int t=-50;t<=50;t+=2) {
            c.save(); c.rotate(t*1.48f);
            p.setColor(palette.signal(t,tolerance));
            p.setAlpha(100); p.setStrokeWidth(6); c.drawLine(0,-158,0,-148,p);
            p.setAlpha(255); p.setStrokeWidth(1); c.drawLine(0,-158,0,t%10==0?-143:-152,p);
            c.restore();
        }
        p.setTextSize(10); p.setTextAlign(Paint.Align.CENTER); p.setColor(palette.muted);
        for(int t:MARKS) {
            double angle=Math.toRadians(t*1.48);
            c.drawText((t>0?"+":"")+t,(float)(169*Math.sin(angle)),(float)(-169*Math.cos(angle)),p);
        }
        if(!Double.isNaN(cents)) {
            c.rotate((float)Math.max(-50,Math.min(50,cents))*1.48f);
            p.setColor(palette.signal(cents,tolerance)); p.setStrokeWidth(4); p.setStrokeCap(Paint.Cap.ROUND);
            c.drawLine(0,-164,0,-132,p);
        }
    }
}
