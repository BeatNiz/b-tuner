package mx.beatniz.btuner;

import org.junit.Test;
import static org.junit.Assert.*;

public class AlbedoPortraitMotionTest {
    @Test public void portraitMovesWithoutWarpingFaceOrFoldingMesh(){
        float[] vertices=new float[AlbedoPortraitMotion.VALUES];
        float maxMotion=0;
        int grid=AlbedoPortraitMotion.GRID,stride=grid+1;
        for(int frame=0;frame<=100;frame++){
            AlbedoPortraitMotion.update(vertices,frame/100f,false);
            for(int row=0;row<=grid;row++)for(int col=0;col<=grid;col++){
                int index=(row*stride+col)*2;float x=col/(float)grid,y=row/(float)grid;
                maxMotion=Math.max(maxMotion,Math.abs(vertices[index]-110*x)+Math.abs(vertices[index+1]-110*y));
                if(x>=.30f && x<=.76f && y<=.44f){
                    assertEquals(110*x,vertices[index],0);assertEquals(110*y,vertices[index+1],0);
                }
                if(row<grid && col<grid){
                    int right=index+2,below=index+stride*2,diagonal=below+2;
                    assertTrue(area(vertices,index,right,below)>0);
                    assertTrue(area(vertices,right,diagonal,below)>0);
                }
            }
        }
        assertTrue("Visible local movement",maxMotion>1.5f);
        assertTrue("Restrained motion",maxMotion<4);
    }
    @Test public void reducedMotionKeepsEveryVertexStill(){
        float[] vertices=new float[AlbedoPortraitMotion.VALUES];
        AlbedoPortraitMotion.update(vertices,.42f,true);
        int at=0;
        for(int row=0;row<=24;row++)for(int col=0;col<=24;col++){
            assertEquals(110*(col/24f),vertices[at++],0);
            assertEquals(110*(row/24f),vertices[at++],0);
        }
    }
    private float area(float[] v,int a,int b,int c){
        return (v[b]-v[a])*(v[c+1]-v[a+1])-(v[b+1]-v[a+1])*(v[c]-v[a]);
    }
}
