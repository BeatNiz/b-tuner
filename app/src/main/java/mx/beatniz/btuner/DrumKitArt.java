package mx.beatniz.btuner;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;

/** Three-quarter view from the stool. Geometry is in stage coordinates (400 by 184). */
final class DrumKitArt {
    static final int WIDTH=400, HEIGHT=184;
    static final int[] X={322,244,127,83,194}, Y={123,48,48,127,119};
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    private static final int STEEL=0xffced3cf, EDGE=0xff444b4e, SHADOW=0x44000000;
    private void solid(int color){p.setShader(null);p.setColor(color);}
    private void gradient(float x,float y,float u,float v,int... colors){
        solid(-1);p.setShader(new LinearGradient(x,y,u,v,colors,null,Shader.TileMode.CLAMP));
    }
    private void disc(Canvas c,float x,float y,float rx,float ry){
        c.drawOval(x-rx,y-ry,x+rx,y+ry,p);
    }
    private void rod(Canvas c,float x,float y,float u,float v,float width,int color){
        solid(color);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(width);c.drawLine(x,y,u,v,p);
    }
    private void stand(Canvas c,int x,int y,int foot){
        rod(c,x,y,x,foot,3,EDGE);rod(c,x-0.5f,y,x-0.5f,foot,1,STEEL);
        for(int dir:new int[]{-1,1})rod(c,x,foot-11,x+dir*12,foot+3,2,STEEL);
    }
    private void cymbal(Canvas c,int x,int y,int radius){
        c.save();c.rotate(-10,x,y);
        solid(0xff674326);disc(c,x,y+2,radius,radius*.33f);
        gradient(x-radius,y-5,x+radius,y+6,0xff88602c,0xffefcc82,0xffaa7634,0xfff7d99b,0xff966534);
        disc(c,x,y,radius,radius*.33f);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.65f);solid(0x88795425);
        for(int r=10;r<radius;r+=4)disc(c,x,y,r,r*.33f);
        p.setStyle(Paint.Style.FILL);solid(0xffcfaa62);disc(c,x,y-1,7,3.5f);
        rod(c,x,y-1,x,y-5,2.6f,EDGE);c.restore();
    }
    private void drum(Canvas c,int x,int y,int r,int ry,int depth,int shell,int head,int rim){
        // A curved front shell, chrome hoops, tension rods and lugs around a coated head.
        gradient(x-r,y,x+r,y,EDGE,shell,0xff52565a,shell,0xff23272b);
        path.reset();path.moveTo(x-r,y);path.lineTo(x-r,y+depth);
        path.cubicTo(x-r,y+depth+ry*1.34f,x+r,y+depth+ry*1.34f,x+r,y+depth);
        path.lineTo(x+r,y);path.close();c.drawPath(path,p);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);solid(0xffb0b5b5);
        c.drawArc(x-r,y+depth-ry,x+r,y+depth+ry,0,180,false,p);
        p.setStyle(Paint.Style.FILL);
        for(float t:new float[]{-.90f,-.55f,0,.55f,.90f}){
            float u=x+t*r,v=y+(float)Math.sqrt(1-t*t)*ry;
            rod(c,u,v,u,v+depth-2,2.5f,EDGE);rod(c,u-.4f,v,u-.4f,v+depth-2,1,STEEL);
            solid(STEEL);c.drawRoundRect(u-2,v+depth*.45f,u+2,v+depth*.80f,1,1,p);
        }
        gradient(x-r,y-ry,x+r,y+ry,STEEL,EDGE,STEEL,0xff899195);
        disc(c,x,y,r+1,ry+1);solid(rim);disc(c,x,y,r-1,ry-1);
        gradient(x,y-ry,x,y+ry,Appearance.mix(head,0xffffffff,.14f),head,Appearance.mix(head,0xff000000,.12f));
        disc(c,x,y,r-3,ry-3);
        for(int a=0;a<360;a+=60){
            double angle=Math.toRadians(a);
            solid(STEEL);disc(c,x+(float)Math.cos(angle)*(r-1),y+(float)Math.sin(angle)*(ry-1),1.7f,1.1f);
        }
    }
    void draw(Canvas c,Appearance theme,boolean mirrored,int selected,boolean lit,boolean electronic){
        if(mirrored){c.translate(WIDTH,0);c.scale(-1,1);}
        int lacquer=Appearance.mix(theme.tile,theme.fill,.32f);
        boolean custom=InstrumentFinish.enabled(theme.theme);
        if(custom)lacquer=InstrumentFinish.wood(theme.theme);
        int membrane=custom?(electronic?0xff272b30:Appearance.mix(0xffded8c9,InstrumentFinish.metal(theme.theme),.10)):theme.tile;
        solid(SHADOW);disc(c,205,154,153,17);
        stand(c,53,82,146);stand(c,347,25,106);
        // Kick shell seen along its axis, wooden hoops and a pedal on the player's side.
        rod(c,160,111,146,143,4,STEEL);rod(c,223,111,237,143,4,STEEL);
        gradient(149,0,229,0,EDGE,lacquer,STEEL,lacquer,EDGE);
        c.drawRoundRect(148,42,230,139,21,21,p);
        solid(0xffab845b);disc(c,189,121,41,25);solid(selected==4?theme.fill:EDGE);disc(c,194,119,47,30);
        int kick=selected==4 && lit?theme.fill:theme.tile;
        gradient(160,105,215,140,Appearance.mix(kick,STEEL,.16),kick);disc(c,194,119,44,27);
        rod(c,190,151,191,140,2,EDGE);solid(0xffede7da);disc(c,191,140,3.5f,4);
        gradient(182,145,196,164,STEEL,EDGE);c.drawRoundRect(184,143,197,168,4,4,p);
        for(int y=148;y<=162;y+=3)rod(c,187,y,194,y,1,STEEL);
        cymbal(c,347,25,41);cymbal(c,53,88,33);cymbal(c,53,84,33);
        stand(c,83,130,167);drum(c,83,127,45,27,10,STEEL,selected==3 && lit?theme.fill:membrane,selected==3?theme.fill:EDGE);
        rod(c,285,135,279,170,3,STEEL);rod(c,352,133,358,164,3,STEEL);
        for(int i=2;i>=0;i--){
            boolean active=selected==i;
            int skin=active && lit?theme.fill:membrane;
            drum(c,X[i],Y[i],i==0?59:54,i==0?31:29,i==0?21:15,lacquer,skin,active?theme.fill:EDGE);
        }
    }
}
