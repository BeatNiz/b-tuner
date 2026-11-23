package mx.beatniz.btuner;

/** A small continuous deformation rig; facial features and horns remain rigid. */
final class AlbedoPortraitMotion {
    static final int GRID=24;
    static final int VALUES=(GRID+1)*(GRID+1)*2;
    static void update(float[] vertices,float progress,boolean reduced){
        float wing=reduced?0:(float)Math.sin(progress*Math.PI*2);
        float gesture=reduced?0:(float)Math.sin(progress*Math.PI*2.8)*
            (float)Math.sin(progress*Math.PI);
        float breath=reduced?0:(float)Math.sin(progress*Math.PI*2);
        int at=0;
        for(int row=0;row<=GRID;row++)for(int column=0;column<=GRID;column++){
            float x=column/(float)GRID,y=row/(float)GRID;
            float dx=0,dy=0;
            if(!(x>=.30f && x<=.76f && y<=.44f)){
                float left=weight(x,y,.12f,.79f,.22f,.28f);
                float right=weight(x,y,.92f,.77f,.18f,.30f);
                float hand=weight(x,y,.14f,.60f,.18f,.10f);
                float hair=weight(x,y,.76f,.70f,.11f,.30f);
                float chest=weight(x,y,.57f,.77f,.20f,.24f);
                float hem=1-smooth(.92f,1,y);
                dx=hem*(1.7f*(right-left)*wing+.65f*hair*gesture+.6f*hand*gesture+
                    (x-.57f)*1.2f*chest*breath);
                dy=hem*(-1.2f*(left+right)*wing-2.1f*hand*gesture-.55f*chest*breath);
            }
            vertices[at++]=110*x+dx;vertices[at++]=110*y+dy;
        }
    }
    private static float weight(float x,float y,float cx,float cy,float rx,float ry){
        float nx=(x-cx)/rx,ny=(y-cy)/ry;
        float distance=nx*nx+ny*ny;
        if(distance>=1)return 0;
        float v=1-distance;return v*v;
    }
    private static float smooth(float from,float to,float value){
        float t=Math.max(0,Math.min(1,(value-from)/(to-from)));return t*t*(3-2*t);
    }
}
