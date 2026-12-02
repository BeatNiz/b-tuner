package mx.beatniz.btuner;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import java.util.BitSet;

/** Material instrument illustrations in a fixed viewport; the note rail never stretches the body. */
final class InstrumentPortrait extends View {
    private final Appearance palette;
    private final String instrument,variant;
    private final int[] notes;
    private final Paint p=new Paint(3);
    private final Path shape=new Path(),line=new Path();
    private final Shader metal,wood,ebony,skin;
    private final int rim,grain;
    private final boolean mirrored;
    private final BitSet confirmed=new BitSet();
    private int active=-1;
    private int[] lights;
    private float motion;

    InstrumentPortrait(Context context,Appearance palette,String instrument,String variant,int[] notes,boolean mirrored){
        super(context);this.palette=palette;this.instrument=instrument;this.variant=variant;this.notes=notes.clone();this.mirrored=mirrored;
        int brass=InstrumentFinish.metal(palette.theme);
        if(instrument.equals("Flauta traversa"))brass=Appearance.mix(brass,0xffc4d0da,.78);
        int timber=InstrumentFinish.enabled(palette.theme)?InstrumentFinish.wood(palette.theme):0xff8a5e35;
        rim=Appearance.mix(brass,0xff242329,.68);grain=Appearance.mix(timber,0xfff8d5a1,.6);
        metal=new LinearGradient(0,22,0,170,new int[]{Appearance.mix(brass,0xff1e2025,.50),
            Appearance.mix(brass,0xfffff6df,.80),brass,Appearance.mix(brass,0xff2d2925,.62),
            Appearance.mix(brass,0xffffffff,.65),brass},new float[]{0,.18f,.34f,.57f,.75f,1},Shader.TileMode.CLAMP);
        wood=new LinearGradient(20,25,280,160,new int[]{Appearance.mix(timber,0xff151419,.5),
            Appearance.mix(timber,0xffd6ac77,.25),timber,Appearance.mix(timber,0xff0d1013,.48)},null,Shader.TileMode.CLAMP);
        ebony=new LinearGradient(0,65,0,120,new int[]{0xff171a20,0xff52565b,0xff191c22,0xff070a10},null,Shader.TileMode.CLAMP);
        skin=new LinearGradient(0,85,0,176,new int[]{0xffe5ddc8,0xffaca48f,0xffddd6c3},null,Shader.TileMode.CLAMP);
        setContentDescription(I18n.t(instrument)+" · "+I18n.t(variant));
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO); // Accessible note targets are in the adjacent rail.
    }
    static boolean strings(String name){
        return name.equals("Arpa") || name.equals("Sitar") || name.equals("Erhu") || name.equals("Shamisen") ||
            InstrumentModel.kind(name)==InstrumentModel.Kind.ZITHER;
    }
    void update(int selected,BitSet marks,int[] colours,float displacement){
        if(active==selected && confirmed.equals(marks) && motion==displacement && lights==colours)return;
        active=selected;confirmed.clear();confirmed.or(marks);lights=colours;motion=displacement;invalidate();
    }
    void windActive(boolean on){int next=on?0:-1;if(active!=next){active=next;invalidate();}}
    private void fill(Canvas c,Shader material,boolean timber){
        p.setShader(null);p.setStyle(Paint.Style.FILL);p.setColor(0x50000000);
        c.save();c.translate(1.8f,3);c.drawPath(shape,p);c.restore();
        p.setColor(0xffffffff);p.setShader(material);c.drawPath(shape,p);p.setShader(null);
        if(timber){
            c.save();c.clipPath(shape);p.setColor(grain);p.setAlpha(42);p.setStrokeWidth(.5f);
            for(int i=0;i<28;i++)c.drawLine(0,24+i*5,360,18+i*5,p);
            c.restore();p.setAlpha(255);
        }
        p.setStyle(Paint.Style.STROKE);p.setColor(rim);p.setStrokeWidth(1.2f);c.drawPath(shape,p);
        p.setColor(0x68fff1d6);p.setStrokeWidth(.6f);c.save();c.translate(0,-.7f);c.drawPath(shape,p);c.restore();
        p.setStyle(Paint.Style.FILL);
    }
    private void tube(Canvas c,float width){
        p.setStyle(Paint.Style.STROKE);p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeCap(Paint.Cap.ROUND);
        p.setShader(null);p.setColor(0x65000000);p.setStrokeWidth(width+3);c.save();c.translate(1.5f,2);c.drawPath(line,p);c.restore();
        p.setColor(rim);p.setStrokeWidth(width+1);c.drawPath(line,p);
        p.setColor(0xffffffff);p.setShader(metal);p.setStrokeWidth(width);c.drawPath(line,p);p.setShader(null);
        p.setColor(0x94fff8e5);p.setStrokeWidth(Math.max(.7f,width*.16f));c.save();c.translate(0,-width*.25f);c.drawPath(line,p);c.restore();
        p.setStyle(Paint.Style.FILL);
    }
    private void rod(Canvas c,float x1,float y1,float x2,float y2,float width){line.rewind();line.moveTo(x1,y1);line.lineTo(x2,y2);tube(c,width);}
    private void pin(Canvas c,float x,float y,float radius){
        p.setStyle(Paint.Style.FILL);p.setColor(0xff171b20);c.drawCircle(x+1,y+1,radius+1,p);
        p.setShader(metal);c.drawCircle(x,y,radius,p);p.setShader(null);
        p.setColor(0xffe8e3d5);c.drawCircle(x-.6f,y-.8f,radius*.45f,p);
        p.setColor(rim);p.setStrokeWidth(.6f);c.drawLine(x-radius*.45f,y,x+radius*.45f,y,p);
    }
    private void zone(Canvas c,float x,float y,float rx,float ry){
        if(active<0)return;
        p.setShader(null);p.setColor(palette.accent);p.setStyle(Paint.Style.STROKE);
        for(int i=2;i>=0;i--){p.setAlpha(i==0?215:25);p.setStrokeWidth(1.3f+i*2);c.drawOval(x-rx,y-ry,x+rx,y+ry,p);}
        p.setAlpha(255);p.setStyle(Paint.Style.FILL);
    }
    private void string(Canvas c,int i,float x1,float y1,float x2,float y2){
        boolean lit=i==active || confirmed.get(i);
        int color=lit?(lights!=null?lights[i]:palette.accent):notes[i]%12==0?0xffb96753:notes[i]%12==5?0xff6389ad:0xffd9c9a7;
        float length=(float)Math.hypot(x2-x1,y2-y1),bend=i==active?motion*.7f:0;
        float normalX=length>0?(y2-y1)/length:0,normalY=length>0?-(x2-x1)/length:0;
        line.rewind();line.moveTo(x1,y1);line.quadTo((x1+x2)*.5f+bend*normalX,(y1+y2)*.5f+bend*normalY,x2,y2);
        p.setShader(null);p.setStyle(Paint.Style.STROKE);p.setColor(color);
        if(lit){p.setAlpha(45);p.setStrokeWidth(4);c.drawPath(line,p);}
        p.setAlpha(lit?255:190);p.setStrokeWidth(lit?1.25f:.65f);c.drawPath(line,p);
        p.setAlpha(255);p.setStyle(Paint.Style.FILL);
    }
    @Override protected void onDraw(Canvas c){
        float scale=Math.min((getWidth()-12f)/360f,(getHeight()-8f)/190f);
        if(scale<=0)return;
        c.save();c.translate((getWidth()-360*scale)*.5f,(getHeight()-190*scale)*.5f);c.scale(scale,scale);
        if(mirrored){c.translate(360,0);c.scale(-1,1);}
        switch(instrument){
            case "Arpa":harp(c);break;
            case "Koto":case "Guzheng":zither(c);break;
            case "Salterio":psaltery(c);break;
            case "Dulcémele de montaña":dulcimer(c);break;
            case "Lap steel":case "Pedal steel":steel(c);break;
            case "Sitar":sitar(c);break;
            case "Erhu":case "Shamisen":asianNeck(c);break;
            case "Flauta traversa":flute(c);break;
            case "Clarinete":clarinet(c);break;
            case "Saxofón":saxophone(c);break;
            case "Trompeta":trumpet(c);break;
            case "Trombón":trombone(c);break;
            case "Corno":horn(c);break;
            case "Bombardino":case "Tuba":lowBrass(c);break;
        }
        c.restore();
    }
    private float harpTop(float t){return 27+18*(float)Math.sin(Math.PI*t)+11*t;}
    private void harp(Canvas c){
        boolean pedal=notes.length>=40 || variant.equals("Pedales");
        // Three structural members, with an open sound cavity and progressively shorter strings.
        shape.rewind();shape.moveTo(66,166);shape.lineTo(61,31);shape.quadTo(66,17,77,27);shape.lineTo(86,166);shape.close();fill(c,wood,true);
        shape.rewind();shape.moveTo(77,27);shape.cubicTo(101,0,128,8,151,26);shape.cubicTo(193,58,230,22,270,33);
        shape.lineTo(277,48);shape.cubicTo(229,35,192,69,147,39);shape.cubicTo(123,22,105,16,82,41);shape.close();fill(c,wood,true);
        shape.rewind();shape.moveTo(104,165);shape.lineTo(262,39);shape.lineTo(280,48);shape.lineTo(137,174);shape.close();fill(c,wood,true);
        p.setColor(0xff18171a);for(int i=0;i<3;i++){float x=144+i*30,y=145-i*24;c.drawOval(x-3,y-7,x+3,y+7,p);}
        if(pedal){for(int i=0;i<3;i++)rod(c,66+i*5,40,70+i*5,156,1.3f);}
        for(int i=0;i<notes.length;i++){
            float t=i/(float)Math.max(1,notes.length-1),x=87+t*171,top=harpTop(t),bottom=164-t*116;
            string(c,i,x,top+7,108+t*151,bottom);pin(c,x,top+6,1.65f);
            if(!pedal && !variant.equals("Diatónica"))rod(c,x,top+9,x+2,top+15,1.2f);
        }
        shape.rewind();shape.moveTo(55,169);shape.quadTo(96,155,141,170);shape.lineTo(151,182);shape.lineTo(51,182);shape.close();fill(c,wood,true);
        if(pedal)for(int i=0;i<7;i++)rod(c,66+i*10,179,61+i*11,186,2.5f);
        pin(c,70,26,5);pin(c,75,161,4);
    }
    private void zither(Canvas c){
        shape.rewind();shape.moveTo(20,48);shape.quadTo(177,17,326,35);shape.lineTo(340,148);shape.quadTo(180,170,33,161);shape.close();fill(c,wood,true);
        // End caps and a curved soundboard rather than a harp triangle.
        rod(c,33,51,45,156,4);rod(c,313,39,326,146,4);
        p.setColor(0x50000000);c.drawOval(303,152,329,159,p);c.drawOval(45,163,75,170,p);
        for(int i=0;i<notes.length;i++){
            float t=i/(float)Math.max(1,notes.length-1),y=149-t*92,bridge=90+t*185;
            shape.rewind();shape.moveTo(bridge-5,y+3);shape.lineTo(bridge,y-6);shape.lineTo(bridge+6,y+3);shape.close();
            fill(c,instrument.equals("Koto")?skin:wood,false);
            string(c,i,42,y+3,319,y-11);pin(c,327,y-11,1.4f);
        }
    }
    private void psaltery(Canvas c){
        shape.rewind();shape.moveTo(180,14);shape.lineTo(328,174);shape.lineTo(32,174);shape.close();fill(c,wood,true);
        p.setColor(0xff171719);c.drawCircle(180,126,15,p);p.setColor(grain);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.3f);c.drawCircle(180,126,18,p);p.setStyle(Paint.Style.FILL);
        for(int i=0;i<notes.length;i++){
            float t=i/(float)Math.max(1,notes.length-1),y=162-t*124,span=(y-14)*.82f;
            string(c,i,180-span,y,180+span,y);pin(c,178-span,y,1.7f);pin(c,182+span,y,1.7f);
        }
    }
    private void dulcimer(Canvas c){
        shape.rewind();shape.moveTo(25,95);shape.cubicTo(30,22,111,28,144,59);shape.cubicTo(169,80,206,76,224,55);
        shape.cubicTo(269,15,336,40,336,95);shape.cubicTo(336,153,269,176,224,135);shape.cubicTo(206,114,169,110,144,131);shape.cubicTo(111,162,30,168,25,95);shape.close();fill(c,wood,true);
        shape.rewind();shape.addRoundRect(47,78,313,112,4,4,Path.Direction.CW);fill(c,ebony,false);
        p.setColor(0xff11141a);c.drawOval(78,51,93,65,p);c.drawOval(78,125,93,139,p);
        for(int fret=1;fret<16;fret++)rod(c,75+fret*14,80,75+fret*14,110,.7f);
        for(int i=0;i<notes.length;i++){float y=85+i*20f/Math.max(1,notes.length-1);string(c,i,49,y,310,y);pin(c,322,y,3);}
    }
    private void steel(Canvas c){
        boolean pedal=instrument.equals("Pedal steel");
        if(pedal){rod(c,49,114,35,176,5);rod(c,310,114,326,176,5);rod(c,40,165,323,165,3);for(int i=0;i<4;i++){rod(c,100+i*21,164,100+i*21,178,3);rod(c,100+i*21,172,112+i*21,181,3);}}
        shape.rewind();shape.addRoundRect(25,49,335,124,12,12,Path.Direction.CW);fill(c,wood,true);
        shape.rewind();shape.addRoundRect(65,60,291,113,3,3,Path.Direction.CW);fill(c,ebony,false);
        for(int i=1;i<15;i++)rod(c,75+i*13,63,75+i*13,110,.65f);
        rod(c,264,60,264,114,8);rod(c,302,59,302,116,9);
        for(int i=0;i<notes.length;i++){float y=65+i*44f/Math.max(1,notes.length-1);string(c,i,57,y,306,y);pin(c,43,y,2.4f);}
        pin(c,322,83,5);pin(c,322,106,5);
    }
    private void sitar(Canvas c){
        c.save();c.translate(22,21);c.rotate(-19,150,90);
        shape.rewind();shape.addOval(20,54,129,147,Path.Direction.CW);fill(c,wood,true);
        shape.rewind();shape.addRoundRect(98,72,301,109,9,9,Path.Direction.CW);fill(c,wood,true);
        p.setColor(grain);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1);c.drawOval(30,64,119,137,p);p.setStyle(Paint.Style.FILL);
        for(int f=0;f<13;f++){float x=130+f*11;line.rewind();line.moveTo(x,74);line.quadTo(x+3,91,x,108);tube(c,1.3f);}
        for(int i=0;i<notes.length;i++){float y=81+i*18f/Math.max(1,notes.length-1);string(c,i,62,y,290,y);pin(c,289-i*7,69,2.8f);}
        shape.rewind();shape.addRoundRect(57,80,69,106,2,2,Path.Direction.CW);fill(c,skin,false);c.restore();
    }
    private void asianNeck(Canvas c){
        boolean erhu=instrument.equals("Erhu");
        shape.rewind();shape.addRoundRect(erhu?177:174,18,erhu?185:188,158,3,3,Path.Direction.CW);fill(c,wood,true);
        shape.rewind();
        if(erhu){shape.moveTo(154,133);shape.lineTo(184,124);shape.lineTo(211,143);shape.lineTo(205,170);shape.lineTo(173,179);shape.lineTo(148,160);}
        else shape.addRoundRect(144,117,219,175,14,14,Path.Direction.CW);
        shape.close();fill(c,wood,true);
        shape.rewind();shape.addRoundRect(erhu?160:151,erhu?136:124,erhu?203:212,168,7,7,Path.Direction.CW);fill(c,skin,false);
        for(int i=0;i<notes.length;i++){float x=177+i*8f/Math.max(1,notes.length-1);string(c,i,x,25,x,164);rod(c,181,30+i*14,i%2==0?161:203,30+i*14,3);pin(c,i%2==0?159:205,30+i*14,4);}
        if(erhu){rod(c,109,113,249,143,2);p.setColor(0xffe5d6b2);p.setStrokeWidth(.7f);c.drawLine(109,116,249,146,p);}
    }
    private void flute(Canvas c){
        shape.rewind();shape.addRoundRect(22,84,336,103,8,8,Path.Direction.CW);fill(c,metal,false);
        rod(c,26,82,26,105,3);rod(c,89,82,89,105,3);rod(c,280,82,280,105,3);
        shape.rewind();shape.addOval(45,77,75,98,Path.Direction.CW);fill(c,metal,false);p.setColor(0xff252c33);c.drawOval(53,83,66,91,p);
        rod(c,110,76,318,76,2);
        for(int i=0;i<10;i++){float x=114+i*21;rod(c,x,76,x,95,1.7f);pin(c,x,98,6);}
        zone(c,88,93,9,18);
    }
    private void clarinet(Canvas c){
        shape.rewind();shape.moveTo(25,91);shape.lineTo(55,80);shape.lineTo(69,84);shape.lineTo(69,102);shape.lineTo(25,102);shape.close();fill(c,ebony,false);
        shape.rewind();shape.addRoundRect(65,81,293,108,6,6,Path.Direction.CW);fill(c,ebony,false);
        for(int x:new int[]{68,94,186,280})rod(c,x,81,x,109,2.5f);
        shape.rewind();shape.moveTo(282,83);shape.quadTo(307,85,330,65);shape.lineTo(330,124);shape.quadTo(307,105,282,107);shape.close();fill(c,ebony,false);
        rod(c,329,66,329,123,3);rod(c,103,80,275,80,1.5f);
        for(int i=0;i<9;i++){float x=109+i*18;rod(c,x,80,x+3,94,1.3f);pin(c,x+3,97,i%3==0?4:3);}
        rod(c,49,84,49,105,2);rod(c,58,83,58,104,2);zone(c,80,94,13,21);
    }
    private void bell(Canvas c,float x,float y,float width,float height){
        p.setShader(metal);p.setStyle(Paint.Style.FILL);c.drawOval(x-width*.5f,y-height*.5f,x+width*.5f,y+height*.5f,p);p.setShader(null);
        p.setColor(0xff29231d);c.drawOval(x-width*.43f,y-height*.36f,x+width*.43f,y+height*.36f,p);
        p.setColor(0xffcfb785);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.5f);c.drawOval(x-width*.5f,y-height*.5f,x+width*.5f,y+height*.5f,p);p.setStyle(Paint.Style.FILL);
    }
    private void saxophone(Canvas c){
        line.rewind();line.moveTo(126,29);line.cubicTo(169,16,172,36,163,60);tube(c,9);
        shape.rewind();shape.moveTo(160,48);shape.lineTo(173,51);shape.lineTo(162,132);shape.cubicTo(162,163,197,164,201,128);
        shape.lineTo(222,120);shape.cubicTo(223,188,141,183,145,132);shape.close();fill(c,metal,false);
        shape.rewind();shape.moveTo(199,138);shape.quadTo(200,111,190,91);shape.lineTo(242,80);shape.quadTo(224,109,222,138);shape.close();fill(c,metal,false);
        c.save();c.rotate(-16,217,88);bell(c,217,88,58,24);c.restore();
        shape.rewind();shape.moveTo(108,29);shape.lineTo(132,24);shape.lineTo(136,35);shape.lineTo(110,38);shape.close();fill(c,ebony,false);
        rod(c,157,58,148,130,2);for(int i=0;i<7;i++){float y=60+i*10;pin(c,165-(y-60)*.13f,y,3.7f);}
        for(int i=0;i<3;i++)pin(c,187+i*8,148-i*4,4);zone(c,134,30,13,14);
    }
    private void valves(Canvas c,float x,float y){
        for(int i=0;i<3;i++){float at=x+i*21;rod(c,at,y,at,y+47,10);rod(c,at,y-11,at,y,3);pin(c,at,y-14,6);rod(c,at,y+47,at+8,y+51,3);}
    }
    private void trumpet(Canvas c){
        line.rewind();line.moveTo(50,83);line.lineTo(252,83);tube(c,8);
        line.rewind();line.moveTo(124,84);line.lineTo(82,84);line.cubicTo(50,84,51,136,83,136);line.lineTo(213,136);line.lineTo(213,99);tube(c,9);
        shape.rewind();shape.moveTo(191,93);shape.quadTo(271,100,325,56);shape.lineTo(325,123);shape.quadTo(271,97,191,104);shape.close();fill(c,metal,false);bell(c,325,90,15,70);
        valves(c,139,73);rod(c,25,82,52,82,4);rod(c,24,76,24,88,7);zone(c,74,113,17,27);
    }
    private void trombone(Canvas c){
        line.rewind();line.moveTo(137,66);line.lineTo(84,66);line.cubicTo(53,66,54,100,83,100);line.lineTo(243,100);tube(c,7);
        shape.rewind();shape.moveTo(132,66);shape.quadTo(256,70,325,36);shape.lineTo(325,102);shape.quadTo(254,74,132,76);shape.close();fill(c,metal,false);bell(c,325,69,14,70);
        line.rewind();line.moveTo(77,111);line.lineTo(294,111);line.cubicTo(331,111,333,149,296,149);line.lineTo(77,149);tube(c,5);
        rod(c,110,110,110,150,3);rod(c,157,110,157,150,3);rod(c,53,110,78,110,4);pin(c,51,110,4);zone(c,68,83,13,21);
    }
    private void horn(Canvas c){
        line.rewind();line.addOval(94,48,222,168,Path.Direction.CW);tube(c,9);
        line.rewind();line.addOval(109,63,205,153,Path.Direction.CW);tube(c,6);
        line.rewind();line.addOval(122,76,191,141,Path.Direction.CW);tube(c,5);
        shape.rewind();shape.moveTo(196,70);shape.quadTo(254,83,280,40);shape.lineTo(304,124);shape.quadTo(250,105,211,113);shape.close();fill(c,metal,false);
        c.save();c.rotate(-15,290,81);bell(c,290,81,20,91);c.restore();
        rod(c,115,56,109,20,4);rod(c,109,20,85,20,4);pin(c,82,20,4);
        for(int i=0;i<3;i++){pin(c,142+i*16,102,8);rod(c,142+i*16,102,136+i*16,78,2);pin(c,136+i*16,76,4);}
        zone(c,101,102,14,30);
    }
    private void lowBrass(Canvas c){
        boolean large=instrument.equals("Tuba");float left=large?96:121,right=large?247:230;
        line.rewind();line.moveTo(left,75);line.lineTo(left,127);line.cubicTo(left,185,right,183,right,122);line.lineTo(right,70);tube(c,large?22:16);
        line.rewind();line.moveTo(left+23,66);line.lineTo(left+23,128);line.cubicTo(left+23,156,right-23,156,right-23,127);line.lineTo(right-23,77);tube(c,10);
        shape.rewind();shape.moveTo(right-12,109);shape.quadTo(right-11,57,right-49,31);shape.lineTo(right+39,31);shape.quadTo(right+3,59,right+5,109);shape.close();fill(c,metal,false);bell(c,right-5,31,large?100:86,23);
        valves(c,left+35,68);rod(c,left-29,60,left+35,60,5);rod(c,left-29,48,left-29,62,5);pin(c,left-29,46,5);
        zone(c,left+5,137,18,20);
    }
}
