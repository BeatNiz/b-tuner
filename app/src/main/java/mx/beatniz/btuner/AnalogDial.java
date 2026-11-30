package mx.beatniz.btuner;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;

/** Moving-coil meter. All positions, including the live pointer, share one pivot and scale. */
final class AnalogDial {
    private static final String[] OPTICAL_LABELS={"−50","−40","−30","−20","−10","0","+10","+20","+30","+40","+50"};
    private static final int[] MARKS={-50,-25,-10,0,10,25,50};
    private static final String[] LABELS={"−50","−25","−10","0","+10","+25","+50"};
    private static final float CX=160,CY=131,SCALE_RADIUS=104,DEGREES_PER_CENT=1.39f;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path needle=new Path(),glass=new Path();
    private final Path collar=new Path(),incisions=new Path();
    private final Appearance colors;
    private final int tolerance,ink,brass,hardwareEdge,hardwareShadow;
    private final Shader enamel,metal,paper,glassLight,cap,lamp;

    private final android.graphics.drawable.Drawable illustration;
    private final DialWatermark watermark;
    private final android.graphics.drawable.Drawable scorpion;
    private final DialLight lightGuide;
    private final OpticalReadout optics;
    private final Path engraving=new Path();
    private final int corner;
    AnalogDial(android.content.Context context,Appearance colors,int tolerance,DialDesign design){
        optics=new OpticalReadout(colors);
        this.colors=colors;this.tolerance=tolerance;
        boolean day=colors.day;
        corner=design==null?(colors.bosque?11:4):Math.min(18,design.radius);
        ink=colors.bosque?(day?0xff30382e:0xffe6e5c8):colors.ink;
        int trim;
        switch(colors.theme){
            case ALBEDO: trim=0xffccb174;break;
            case GRAFITO: trim=0xffa6b7c1;break;
            case ASTRO_SKULL: trim=0xff858b8e;break;
            case EL_CENTAURO: trim=0xffce8b68;break;
            case EL_BOHEMIO: trim=0xff91aee0;break;
            case CENTAUROS_Y_CAUDILLOS: trim=0xffd5ad70;break;
            case LOCOMOTION_LADTH: trim=0xffb29860;break;
            case PINK_FLOYD: trim=0xffb6b8a8;break;
            case CRUZ_AZUL: trim=0xffb1c9e5;break;
            case PUEBLA: trim=0xff8ac9e5;break;
            case DALLAS: trim=0xffaebecb;break;
            default: trim=0xffbbaa83;
        }
        watermark=colors.theme.watermark==0?null:new DialWatermark(context,colors,trim);
        scorpion=colors.theme==Appearance.Theme.EL_CENTAURO?AnalogAsset.glyph(context,R.drawable.centauro_scorpion,colors,day?0xff6b4234:0xffc58968):null;
        if(scorpion!=null){scorpion.setBounds(261,100,300,128);scorpion.setAlpha(colors.day?155:183);}

        lightGuide=new DialLight(colors,SCALE_RADIUS-18,50*DEGREES_PER_CENT);
        brass=colors.bosque?(day?0xff80602e:0xffc8ad75):Appearance.mix(trim,ink,.38);
        hardwareEdge=Appearance.mix(trim,Color.WHITE,.42);
        hardwareShadow=Appearance.mix(trim,Color.BLACK,.66);
        metal=colors.bosque?wash(0,144,0xffa5a698,0xff555c54,0xff303c34,0xff878c7c):
            wash(0,144,Appearance.mix(trim,Color.WHITE,.45),trim,Appearance.mix(trim,Color.BLACK,.73),trim);
        enamel=colors.bosque?wash(0,144,0xff39463d,0xff23322a,0xff152019):
            wash(0,144,colors.theme.tile,colors.theme.panel,colors.theme.background);
        paper=colors.bosque?(day?wash(6,137,0xffb9b69e,0xffede7ce,0xffe4dfc6,0xffd1cbb0)
            :wash(6,137,0xff283a31,0xff44574b,0xff394b40,0xff293c32)):
            wash(6,137,colors.tile,Appearance.mix(colors.panel,trim,day?.22:.33),colors.panel,colors.tile);
        illustration=colors.theme.dial.print(context,colors);
        glassLight=wash(8,88,day?0x20ffffff:0x15ffffff,0x00ffffff);
        int backlight=(colors.accent&0xffffff)|(design==DialDesign.ORBIT?0x0e000000:0x30000000);
        lamp=new RadialGradient(CX,27,158,colors.bosque?(day?0x46fff5cb:0x308fa782):backlight,0,Shader.TileMode.CLAMP);
        cap=colors.bosque?wash(123,138,0xffe5d6ac,0xff9b8c6d,0xff5a5546,0xffc8bea1):wash(123,138,Color.WHITE,trim,colors.theme.panel,trim);
        buildNeedle(colors.theme);
        buildEngraving(colors.theme);
        glass.moveTo(11,11);glass.lineTo(307,11);glass.lineTo(307,24);
        glass.cubicTo(211,16,147,60,11,78);glass.close();
        p.setTypeface(colors.theme==Appearance.Theme.GRAFITO?Typeface.MONOSPACE:Typeface.create("sans-serif-condensed",Typeface.BOLD));p.setTextAlign(Paint.Align.CENTER);
    }
    private void buildNeedle(Appearance.Theme theme){
        // The tip stays on the calibrated radius. Only the ferrule near the pivot changes.
        needle.moveTo(0,-113);
        needle.lineTo(1,-98);needle.lineTo(2.2f,5);
        needle.lineTo(-2.2f,5);needle.lineTo(-1,-98);needle.close();
        switch(theme){
            case ALBEDO:
                collar.moveTo(0,-33);collar.quadTo(7,-28,3,-19);collar.lineTo(0,-15);
                collar.quadTo(-5,-24,0,-33);collar.close();
                incisions.moveTo(0,-30);incisions.lineTo(0,-18);
                incisions.moveTo(0,-24);incisions.lineTo(3,-27);break;
            case BOSQUE: // A small lanceolate leaf with a single vein.
                collar.moveTo(0,-33);collar.quadTo(8,-21,0,-13);collar.quadTo(-8,-21,0,-33);collar.close();
                incisions.moveTo(0,-16);incisions.lineTo(0,-27);incisions.moveTo(0,-21);incisions.lineTo(2,-24);break;
            case GRAFITO: // Milled sleeve with two oblique tool cuts.
                collar.moveTo(-2,-29);collar.lineTo(3,-29);collar.lineTo(3,-17);
                collar.lineTo(1,-15);collar.lineTo(-3,-15);collar.lineTo(-3,-27);collar.close();
                incisions.moveTo(-2,-23);incisions.lineTo(2,-26);incisions.moveTo(-2,-19);incisions.lineTo(2,-22);break;
            case ASTRO_SKULL: // A machined visor latch, with a shoulder and two grip grooves.
                collar.moveTo(-2,-26);collar.lineTo(2,-26);collar.lineTo(3.2f,-23);
                collar.lineTo(3.2f,-17);collar.lineTo(2,-15.5f);collar.lineTo(-2,-15.5f);
                collar.lineTo(-3.2f,-17);collar.lineTo(-3.2f,-23);collar.close();
                incisions.moveTo(-2,-22);incisions.lineTo(2,-22);
                incisions.moveTo(-2,-19);incisions.lineTo(2,-19);break;
            case EL_CENTAURO: // Two swept horns rising from the foot of the pointer.
                collar.moveTo(-1,-14);collar.quadTo(-6,-19,-5,-29);collar.quadTo(-3,-23,0,-21);
                collar.quadTo(3,-23,5,-29);collar.quadTo(6,-19,1,-14);collar.close();
                incisions.moveTo(-2.5f,-21);incisions.quadTo(-1,-19,0,-18);incisions.lineTo(2.5f,-21);break;
            case EL_BOHEMIO: // Pen nib recalling the hand-lettered signature.
                collar.moveTo(0,-32);collar.lineTo(4,-22);collar.quadTo(3,-18,1.5f,-16);
                collar.lineTo(-1.5f,-16);collar.quadTo(-3,-18,-4,-22);collar.close();
                incisions.moveTo(0,-30);incisions.lineTo(0,-23);incisions.addCircle(0,-22,1,Path.Direction.CW);break;
            case CENTAUROS_Y_CAUDILLOS: // Stepped chevrons from the CyC monogram.
                collar.moveTo(0,-29);collar.lineTo(4,-25);collar.lineTo(4,-18);collar.lineTo(0,-15);
                collar.lineTo(-4,-18);collar.lineTo(-4,-25);collar.close();
                for(int y=-22;y<=-18;y+=4){incisions.moveTo(-3,y);incisions.lineTo(0,y-3);incisions.lineTo(3,y);}break;
            case LOCOMOTION_LADTH: // A curled cloud stamped into the brass collar.
                collar.moveTo(-1,-30);collar.cubicTo(7,-27,6,-21,2,-19);collar.quadTo(-2,-17,0,-14);
                collar.cubicTo(-6,-16,-5,-22,-1,-24);collar.quadTo(3,-26,-1,-30);collar.close();
                incisions.moveTo(-2,-18);incisions.quadTo(-3,-21,1,-23);incisions.quadTo(4,-25,2,-27);break;
            case PINK_FLOYD: // A faceted prism on the foot of the pointer.
                collar.moveTo(0,-29);collar.lineTo(5,-17);collar.lineTo(-5,-17);collar.close();
                incisions.moveTo(0,-26);incisions.lineTo(1,-20);incisions.lineTo(-3,-18);
                incisions.moveTo(1,-20);incisions.lineTo(3,-18);break;
            case CRUZ_AZUL:
                collar.addRoundRect(-4,-29,4,-15,2,2,Path.Direction.CW);
                incisions.moveTo(-2.5f,-22);incisions.lineTo(2.5f,-22);
                incisions.moveTo(0,-25);incisions.lineTo(0,-19);break;
            case PUEBLA:
                collar.moveTo(-3,-27);collar.lineTo(3,-27);collar.lineTo(3,-20);collar.lineTo(0,-16);collar.lineTo(-3,-20);collar.close();
                incisions.moveTo(-2.5f,-20);incisions.lineTo(2.5f,-25);break;
            case DALLAS: // A small five-point silver inlay.
                for(int i=0;i<10;i++){
                    double angle=i*Math.PI/5;float radius=i%2==0?5.5f:2.5f;
                    float x=radius*(float)Math.sin(angle),y=-21-radius*(float)Math.cos(angle);
                    if(i==0)collar.moveTo(x,y);else collar.lineTo(x,y);
                }
                collar.close();incisions.moveTo(0,-25);incisions.lineTo(0,-21);incisions.lineTo(3,-20);break;
        }
    }
    private void buildEngraving(Appearance.Theme theme){
        // Maker's engraving occupies the cheeks, outside the swept area of the pointer.
        for(int side=0;side<2;side++){
            Path mark=new Path();
            switch(theme){
                case ALBEDO:
                    mark.moveTo(17,43);mark.quadTo(26,19,48,17);mark.quadTo(45,35,17,43);
                    mark.moveTo(20,39);mark.lineTo(44,21);
                    for(int i=0;i<4;i++){mark.moveTo(24+i*5,36-i*4);mark.lineTo(24+i*5,29-i*3);}
                    break;
                case BOSQUE: // A fir sprig cut into the brass cheek of a field meter.
                    mark.moveTo(19,34);mark.quadTo(28,21,44,16);
                    mark.moveTo(24,27);mark.lineTo(22,19);mark.moveTo(24,27);mark.lineTo(33,26);
                    mark.moveTo(31,22);mark.lineTo(30,16);mark.moveTo(31,22);mark.lineTo(40,21);
                    break;
                case GRAFITO:
                    for(int i=0;i<6;i++){mark.moveTo(18+i*3,28);mark.lineTo(26+i*3,18);}
                    mark.moveTo(16,42);mark.lineTo(16,20);mark.lineTo(22,14);mark.lineTo(53,14);break;
                case ASTRO_SKULL: // Recessed vents with a chamfered retaining lip.
                    mark.moveTo(17,35);mark.lineTo(17,20);mark.lineTo(22,15);mark.lineTo(46,15);
                    for(int i=0;i<3;i++){
                        mark.moveTo(22+i*6,25);mark.lineTo(26+i*6,21);
                    }
                    break;
                case EL_CENTAURO:
                    mark.moveTo(18,16);mark.cubicTo(19,29,31,45,57,48);mark.quadTo(33,39,30,23);
                    mark.moveTo(19,22);mark.quadTo(30,48,52,51);break;
                case EL_BOHEMIO:
                    for(int i=0;i<3;i++){mark.moveTo(16+i*4,48-i*5);mark.lineTo(16+i*4,15+i*4);mark.lineTo(54-i*7,15+i*4);}
                    mark.moveTo(21,37);mark.quadTo(30,27,41,24);break;
                case CENTAUROS_Y_CAUDILLOS:
                    for(int i=0;i<3;i++){mark.moveTo(17+i*4,48-i*4);mark.lineTo(17+i*4,28+i);mark.lineTo(31,17+i*4);mark.lineTo(44-i*2,25+i*3);}
                    break;
                case LOCOMOTION_LADTH:
                    mark.moveTo(14,43);mark.cubicTo(25,46,22,18,35,19);mark.cubicTo(48,16,46,32,37,31);
                    mark.cubicTo(30,30,34,23,38,25);mark.moveTo(20,46);mark.quadTo(30,47,38,37);break;
                case CRUZ_AZUL:
                    mark.addCircle(32,30,12,Path.Direction.CW);
                    mark.moveTo(25,30);mark.lineTo(39,30);mark.moveTo(32,23);mark.lineTo(32,37);
                    mark.moveTo(18,48);mark.lineTo(46,48);break;
                case PUEBLA:
                    for(int i=0;i<3;i++){mark.moveTo(18+i*5,44);mark.lineTo(37+i*5,23);}break;
                case DALLAS:
                    for(int i=0;i<10;i++){double a=i*Math.PI/5;float r=i%2==0?12:5.3f;
                        float x=32+(float)Math.sin(a)*r,y=30-(float)Math.cos(a)*r;
                        if(i==0)mark.moveTo(x,y);else mark.lineTo(x,y);}
                    mark.close();mark.moveTo(17,47);mark.lineTo(45,47);mark.moveTo(20,50);mark.lineTo(42,50);break;
                default: return;
            }
            if(side==1){android.graphics.Matrix mirror=new android.graphics.Matrix();mirror.setScale(-1,1,160,0);mark.transform(mirror);}
            engraving.addPath(mark);
        }
    }
    private static Shader wash(float top,float bottom,int... colors){
        return new LinearGradient(0,top,0,bottom,colors,null,Shader.TileMode.CLAMP);
    }
    private void solid(int color){p.setShader(null);p.setColor(color);p.setStyle(Paint.Style.FILL);}
    private void material(Shader shader){solid(Color.WHITE);p.setShader(shader);}
    private void bolt(Canvas c,float x,float y){
        if(colors.theme==Appearance.Theme.ASTRO_SKULL){
            solid(0xff111316);c.drawCircle(x,y+.45f,3.7f,p);
            solid(0xff63696d);c.drawCircle(x,y,2.9f,p);
            solid(0xffd8dbd9);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.55f);
            c.drawArc(x-2.6f,y-2.6f,x+2.6f,y+2.6f,195,118,false,p);
            solid(0xff171a1e);c.drawCircle(x,y,1.25f,p);
            return;
        }
        if(colors.theme!=Appearance.Theme.PINK_FLOYD){
            solid(hardwareShadow);c.drawCircle(x,y+.55f,3.5f,p);
            solid(brass);c.drawCircle(x,y,2.8f,p);
            solid(hardwareEdge);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.65f);
            c.drawArc(x-2.55f,y-2.55f,x+2.55f,y+2.55f,195,118,false,p);
            solid(hardwareShadow);p.setStrokeWidth(1);
            c.drawLine(x-1.5f,y+.75f,x+1.5f,y-.75f,p);
            return;
        }
        solid(0xff121b16);c.drawCircle(x,y+.6f,3.5f,p);
        solid(0xffa3a294);c.drawCircle(x,y,2.65f,p);
        solid(0xff474b40);p.setStrokeWidth(.95f);c.drawLine(x-1.55f,y+.9f,x+1.55f,y-.9f,p);
    }
    private int astroSignal(double cents){
        if(Double.isNaN(cents))return hardwareEdge;
        double error=Math.abs(cents);
        if(error<=tolerance)return colors.good;
        if(error<=tolerance+6)return Appearance.mix(colors.good,OpticalReadout.emitter(colors),(error-tolerance)/6);
        if(error<=25)return Appearance.mix(OpticalReadout.emitter(colors),colors.warn,(error-tolerance-6)/(25-tolerance-6));
        return Appearance.mix(colors.warn,colors.bad,Math.min(1,(error-25)/15));
    }
    private void drawAstroPivot(Canvas c,int emitter){
        solid(hardwareShadow);c.drawCircle(CX,CY+1,7.6f,p);
        material(cap);c.drawCircle(CX,CY,7,p);
        solid(0xff181c21);c.drawCircle(CX,CY,5.3f,p);
        solid(hardwareEdge);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.8f);
        c.drawArc(CX-4.6f,CY-4.6f,CX+4.6f,CY+4.6f,190,130,false,p);
        solid(emitter);c.drawCircle(CX,CY,2.1f,p);
    }
    boolean astro(){return colors.theme==Appearance.Theme.ASTRO_SKULL;}
    private void drawUnderprint(Canvas c){
        if(colors.theme==Appearance.Theme.EL_CENTAURO)return;
        // Fine guilloche cut into the same faceplate, concentric with the calibrated scale.
        solid(Appearance.mix(colors.border,colors.ink,.22));
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.35f);p.setAlpha(colors.day?30:24);
        c.drawArc(78,49,242,213,200,140,false,p);
        c.drawArc(81,52,239,210,200,140,false,p);
        // Quiet flanking engravings connect the artwork to the instrument's axis.
        for(int side=-1;side<=1;side+=2){
            c.save();c.translate(CX,0);c.scale(side,1);
            switch(colors.theme){
                case GRAFITO:
                    for(int i=0;i<3;i++)c.drawArc(49+i*5,79-i*4,69+i*5,112+i*4,-65,130,false,p);
                    break;
                case ASTRO_SKULL:
                    c.drawLine(53,91,75,91,p);c.drawLine(69,87,69,95,p);
                    c.drawArc(-65,61,65,121,-18,36,false,p);
                    break;
                case DALLAS: case PUEBLA:
                    c.drawLine(42,100,77,100,p);c.drawLine(47,103,73,103,p);
                    break;
                case EL_BOHEMIO: case ALBEDO:
                    c.drawArc(43,86,79,117,5,145,false,p);
                    c.drawArc(47,91,73,115,5,145,false,p);
                    break;
                default:
                    c.drawLine(68,114,87,114,p);c.drawLine(73,117,87,117,p);
            }
            c.restore();
        }
        p.setAlpha(255);p.setStyle(Paint.Style.FILL);
    }
    void draw(Canvas c,int width,int height,double cents,boolean small,boolean effects,float phase,double trail,boolean pitchBlack){
        int save=c.save();
        float scale=Math.min(width/320f,height/144f);
        float scaleY=Math.min(height/144f,scale*1.22f);
        c.translate((width-320*scale)/2,(height-144*scaleY)/2);c.scale(scale,scaleY);
        material(metal);c.drawRoundRect(0,0,320,144,corner,corner,p);
        material(enamel);c.drawRoundRect(1.4f,1.4f,318.6f,142.6f,corner-1,corner-1,p);
        solid(0xff121b16);c.drawRoundRect(7,5,313,139,8,8,p);
        material(paper);c.drawRoundRect(9,7,311,136.5f,6.5f,6.5f,p);
        c.save();c.clipRect(12,9,308,135);
        drawUnderprint(c);
        if(colors.theme==Appearance.Theme.CRUZ_AZUL){
            // Keep the machined medallion circular when the responsive faceplate stretches vertically.
            c.save();c.scale(1,scale/scaleY,illustration.getBounds().exactCenterX(),illustration.getBounds().exactCenterY());
            illustration.draw(c);c.restore();
        }else illustration.draw(c);
        c.restore();
        if(watermark!=null)watermark.draw(c);
        if(scorpion!=null)scorpion.draw(c);
        material(lamp);c.drawRoundRect(9,7,311,136.5f,6.5f,6.5f,p);
        if(effects && pitchBlack){
            solid(colors.day?colors.tile:Color.BLACK);p.setAlpha(104);
            c.drawRoundRect(9,7,311,136.5f,6.5f,6.5f,p);
        }
        // The two optical apertures belong exclusively to PitchBlackDial.
        material(glassLight);c.drawPath(glass,p);
        solid(0x60515746);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.4f);
        c.drawRoundRect(9.7f,7.7f,310.3f,136,6,6,p);
        solid(0x65f4f2d8);p.setStrokeWidth(.75f);c.drawLine(17,7.5f,302,7.5f,p);
        solid(brass);p.setAlpha(colors.day?145:175);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.25f);
        if(colors.theme==Appearance.Theme.ASTRO_SKULL){
            c.save();c.translate(0,.7f);p.setColor(colors.day?0xb8ffffff:0x647b8288);
            c.drawPath(engraving,p);c.restore();
            p.setColor(colors.day?0xff768084:0xff16191b);
        }else if(!engraving.isEmpty()){
            // Offset highlight catches the lip of each cut. The trim follows the theme's metal.
            c.save();c.translate(0,.85f);p.setColor(hardwareEdge);p.setAlpha(colors.day?160:111);
            c.drawPath(engraving,p);c.restore();
            p.setColor(hardwareShadow);p.setAlpha(colors.day?146:177);
        }
        c.drawPath(engraving,p);
        bolt(c,4.6f,9);bolt(c,315.4f,9);bolt(c,4.6f,134);bolt(c,315.4f,134);

        // The mechanical stop is outside the printed range during silence.
        float angle=Double.isNaN(cents)?-76:(float)cents*DEGREES_PER_CENT;
        boolean astro=colors.theme==Appearance.Theme.ASTRO_SKULL;
        if(!pitchBlack)lightGuide.draw(c,CX,CY,angle,cents,tolerance);
        solid(ink);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.85f);
        c.drawArc(CX-SCALE_RADIUS,CY-SCALE_RADIUS,CX+SCALE_RADIUS,CY+SCALE_RADIUS,270-50*DEGREES_PER_CENT,100*DEGREES_PER_CENT,false,p);
        solid(brass);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2.6f);
        c.drawArc(CX-SCALE_RADIUS+5,CY-SCALE_RADIUS+5,CX+SCALE_RADIUS-5,CY+SCALE_RADIUS-5,270-tolerance*DEGREES_PER_CENT,2*tolerance*DEGREES_PER_CENT,false,p);
        if(pitchBlack){
            for(int t=-50;t<=50;t+=5){
                c.save();c.rotate(t*DEGREES_PER_CENT,CX,CY);solid(ink);
                p.setStrokeWidth(3.4f);p.setAlpha(46);
                c.drawLine(CX,CY-SCALE_RADIUS,CX,CY-SCALE_RADIUS+6,p);
                p.setStrokeWidth(t==0?1.9f:1.3f);p.setAlpha(225);
                c.drawLine(CX,CY-SCALE_RADIUS,CX,CY-SCALE_RADIUS+(t==0?10:6),p);
                c.restore();
            }
            p.setTextSize(small?13:10);solid(ink);
            for(int i=-5;i<=5;i++){
                if(small && i%2!=0 && Math.abs(i)!=5)continue;
                double a=Math.toRadians(i*10*DEGREES_PER_CENT);
                c.drawText(OPTICAL_LABELS[i+5],CX+(float)Math.sin(a)*120,CY-(float)Math.cos(a)*120+4,p);
            }
        }else{
        for(int t=-50;t<=50;t++){
            if(t%2!=0 && t%5!=0)continue;
            c.save();c.rotate(t*DEGREES_PER_CENT,CX,CY);
            boolean major=t%5==0;
            solid(ink);p.setStrokeWidth(t==0?2.3f:major?1.25f:.7f);
            if(colors.theme==Appearance.Theme.ASTRO_SKULL && !major)c.drawCircle(CX,CY-SCALE_RADIUS+4,1.1f,p);
            else c.drawLine(CX,CY-SCALE_RADIUS,CX+(colors.theme==Appearance.Theme.LOCOMOTION_LADTH && !major?2:0),CY-SCALE_RADIUS+(t==0?15:major?9:4),p);
            c.restore();
        }
        p.setTextSize(small?16:11);solid(ink);
        for(int i=0;i<MARKS.length;i++){
            if(small && Math.abs(MARKS[i])==10)continue;
            double labelAngle=Math.toRadians(MARKS[i]*DEGREES_PER_CENT);
            c.drawText(LABELS[i],CX+(float)Math.sin(labelAngle)*(SCALE_RADIUS+13),CY-(float)Math.cos(labelAngle)*(SCALE_RADIUS+13)+3,p);
        }
        }
        p.setTextSize(small?13:9);c.drawText("CENTS",59,121,p);
        int signal=Double.isNaN(cents)?brass:colors.needleColor(cents,tolerance);
        if(effects && Math.abs(cents-trail)>.5){
            c.save();c.translate(CX,CY);
            for(int i=1;i<=4;i++){
                c.save();c.rotate((float)(cents+(trail-cents)*i/4)*DEGREES_PER_CENT);
                solid(signal);p.setAlpha(47-i*8);c.drawPath(needle,p);c.restore();
            }
            c.restore();
        }
        if(astro || pitchBlack){
            int emitter=pitchBlack?OpticalReadout.emitter(colors):astroSignal(cents);
            optics.pointer(c,angle,!Double.isNaN(cents),effects,emitter);
            if(astro && !pitchBlack)drawAstroPivot(c,emitter);
        }else{
        c.save();c.translate(CX+1.6f,CY+2);c.rotate(angle);
        solid(0x560d130e);c.drawPath(needle,p);c.drawPath(collar,p);c.restore();
        c.save();c.translate(CX,CY);c.rotate(angle);
        solid(0xff19241c);p.setStrokeWidth(1.25f);p.setStyle(Paint.Style.FILL_AND_STROKE);c.drawPath(needle,p);
        solid(signal);c.drawPath(needle,p);
        if(effects){
            c.restore();optics.pointer(c,angle,true,true,OpticalReadout.emitter(colors));
            c.save();c.translate(CX,CY);c.rotate(angle);
        }
        solid(0xff252728);p.setStyle(Paint.Style.FILL_AND_STROKE);p.setStrokeWidth(1);c.drawPath(collar,p);
        solid(brass);c.drawPath(collar,p);
        solid(colors.day?0xaff5f0e6:0xc3262829);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1);c.drawPath(incisions,p);
        c.restore();
        solid(0xff15221a);c.drawCircle(CX,CY,8.2f,p);
        material(cap);c.drawCircle(CX,CY-.5f,6.7f,p);
        solid(colors.theme==Appearance.Theme.ASTRO_SKULL?0xffc9ced0:0xffd0c29b);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.65f);
        c.drawArc(CX-6.2f,CY-6.7f,CX+6.2f,CY+5.7f,194,105,false,p);
        solid(0xff515344);p.setStrokeWidth(1.1f);c.drawLine(CX-2.7f,CY+.8f,CX+2.7f,CY-1.8f,p);
        }
        c.restoreToCount(save);
    }
}
