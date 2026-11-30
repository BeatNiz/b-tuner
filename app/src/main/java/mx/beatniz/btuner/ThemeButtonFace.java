package mx.beatniz.btuner;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Miniature hardware keys: each edition has its own silhouette and engraving. */
final class ThemeButtonFace extends Drawable {
    private final Appearance palette;
    private final boolean active;
    private final int light;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path outline=new Path();
    ThemeButtonFace(Appearance palette,int light,boolean active){this.palette=palette;this.light=light;this.active=active;}
    @Override public void draw(Canvas c){
        Rect b=getBounds();int save=c.save();c.translate(b.left,b.top);c.scale(b.width()/40f,b.height()/40f);
        outline.rewind();
        switch(palette.theme){
            case ALBEDO:
                outline.moveTo(20,1);outline.cubicTo(30,1,39,4,39,12);outline.lineTo(37,29);
                outline.quadTo(29,37,20,39);outline.quadTo(11,37,3,29);outline.lineTo(1,12);
                outline.cubicTo(1,4,10,1,20,1);outline.close();break;
            case GRAFITO:case ASTRO_SKULL:case CENTAUROS_Y_CAUDILLOS:
                outline.moveTo(7,1);outline.lineTo(33,1);outline.lineTo(39,7);outline.lineTo(39,33);
                outline.lineTo(33,39);outline.lineTo(7,39);outline.lineTo(1,33);outline.lineTo(1,7);outline.close();break;
            case EL_CENTAURO:
                outline.moveTo(8,1);outline.lineTo(32,1);outline.quadTo(39,1,39,9);outline.lineTo(38,30);
                outline.quadTo(30,37,20,39);outline.quadTo(10,37,2,30);outline.lineTo(1,9);outline.quadTo(1,1,8,1);break;
            case EL_BOHEMIO:case LOCOMOTION_LADTH:
                outline.addRoundRect(1,1,39,39,12,12,Path.Direction.CW);break;
            case DALLAS:case PUEBLA:case CRUZ_AZUL:
                outline.moveTo(6,1);outline.lineTo(34,1);outline.quadTo(39,1,39,6);outline.lineTo(39,31);
                outline.quadTo(30,37,20,39);outline.quadTo(10,37,1,31);outline.lineTo(1,6);outline.quadTo(1,1,6,1);break;
            default:outline.addRoundRect(1,1,39,39,palette.theme==Appearance.Theme.PINK_FLOYD?5:9,palette.theme==Appearance.Theme.PINK_FLOYD?5:9,Path.Direction.CW);
        }
        int metal=InstrumentHardware.metal(palette.theme),base=palette.tile;
        int bright=palette.day?0xfffafbfc:Appearance.mix(metal,0xffffffff,.32);
        p.setStyle(Paint.Style.FILL);p.setShader(new LinearGradient(0,0,40,40,new int[]{bright,metal,0xff11171b,metal},null,Shader.TileMode.CLAMP));
        c.drawPath(outline,p);p.setShader(null);
        c.save();c.scale(.90f,.90f,20,20);
        p.setShader(new LinearGradient(0,2,0,38,new int[]{Appearance.mix(base,light,active?.35:.05),base,Appearance.mix(base,0xff000000,palette.day?.12:.4)},null,Shader.TileMode.CLAMP));
        c.drawPath(outline,p);p.setShader(null);c.restore();
        c.save();c.clipPath(outline);
        p.setStrokeWidth(.35f);p.setColor(palette.day?0x14000000:0x14ffffff);
        for(int y=6;y<36;y+=3)c.drawLine(3,y,37,y+InstrumentHardware.brushing(palette.theme)*2,p);
        p.setColor(light);p.setAlpha(active?255:155);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(active?1.5f:.8f);
        if(palette.theme==Appearance.Theme.ALBEDO){c.drawArc(5,26,19,36,15,130,false,p);c.drawArc(21,26,35,36,35,130,false,p);}
        else if(palette.theme==Appearance.Theme.ASTRO_SKULL){c.drawLine(5,8,9,4,p);c.drawLine(31,36,35,32,p);}
        else if(palette.theme==Appearance.Theme.EL_CENTAURO){c.drawArc(6,26,34,37,20,140,false,p);}
        else if(palette.theme==Appearance.Theme.EL_BOHEMIO){c.drawArc(5,25,35,38,20,140,false,p);}
        else if(palette.theme==Appearance.Theme.CRUZ_AZUL){c.drawLine(16,34,24,34,p);c.drawLine(20,30,20,38,p);}
        else if(palette.theme==Appearance.Theme.PUEBLA){c.drawLine(29,4,35,10,p);c.drawLine(5,30,11,36,p);}
        else if(palette.theme==Appearance.Theme.LOCOMOTION_LADTH){c.drawArc(4,29,12,36,0,260,false,p);c.drawArc(28,29,36,36,-80,260,false,p);}
        else if(palette.theme==Appearance.Theme.PINK_FLOYD){c.drawLine(14,35,20,31,p);c.drawLine(20,31,26,35,p);}
        else{c.drawLine(12,35,28,35,p);}
        p.setAlpha(255);p.setStyle(Paint.Style.FILL);c.restore();c.restoreToCount(save);
    }
    @Override public void setAlpha(int alpha){} @Override public void setColorFilter(ColorFilter filter){}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
