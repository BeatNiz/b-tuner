package mx.beatniz.btuner;

import org.junit.Test;
import static org.junit.Assert.*;

public class ChromaAnalyzerTest {
    @Test public void detailedSpectrumSeparatesOctavesAndKeepsFoldedView(){
        ChromaAnalyzer analyzer=new ChromaAnalyzer();
        float[] result=null;
        for(int frame=0;frame<8;frame++){
            short[] pcm=new short[PitchDetector.FRAME];
            for(int i=0;i<pcm.length;i++){
                double t=(frame*pcm.length+i)/(double)PitchDetector.RATE;
                pcm[i]=(short)(4500*Math.sin(2*Math.PI*110*t)+4500*Math.sin(2*Math.PI*440*t));
            }
            result=analyzer.analyzeDetailed(pcm,440,100,0);
        }
        assertEquals(100,result.length);
        assertTrue(result[12+45-21]>.65f); // A2
        assertTrue(result[12+69-21]>.65f); // A4
        assertTrue(result[12+57-21]<.20f); // No invented A3
        assertTrue(result[9]>.65f);
        for(int frame=0;frame<8;frame++)result=analyzer.analyzeDetailed(new short[PitchDetector.FRAME],440,100,0);
        for(float value:result)assertEquals(0f,value,0f);
    }
    @Test public void octaveHarmonicDoesNotOutshineKnownFundamental(){
        ChromaAnalyzer analyzer=new ChromaAnalyzer();
        float[] result=null;
        for(int frame=0;frame<8;frame++){
            short[] pcm=new short[PitchDetector.FRAME];
            for(int i=0;i<pcm.length;i++){
                double t=(frame*pcm.length+i)/(double)PitchDetector.RATE;
                pcm[i]=(short)(900*Math.sin(2*Math.PI*110*t)+6000*Math.sin(2*Math.PI*220*t));
            }
            result=analyzer.analyzeDetailed(pcm,440,100,110);
        }
        assertTrue(result[12+45-21]>2*result[12+57-21]);
    }
    private static float[] observe(ChromaAnalyzer analyzer,int reference,double... tones){
        float[] levels=null;
        for(int frame=0;frame<5;frame++){
            short[] pcm=new short[PitchDetector.FRAME];
            for(int i=0;i<pcm.length;i++){
                double time=(frame*pcm.length+i)/(double)PitchDetector.RATE;
                double sample=0;
                for(double hz:tones)sample+=4500*Math.sin(2*Math.PI*hz*time);
                pcm[i]=(short)sample;
            }
            levels=analyzer.analyze(pcm,reference,100);
        }
        return levels;
    }
    @Test public void distinguishesSimultaneousNotesAndReleasesInSilence(){
        ChromaAnalyzer analyzer=new ChromaAnalyzer();
        float[] levels=observe(analyzer,440,130.8128,164.8138,195.9977);
        for(int i=0;i<12;i++){
            if(i==0 || i==4 || i==7)assertTrue("pitch class "+i,levels[i]>.65f);
            else assertTrue("leakage "+i,levels[i]<.20f);
        }
        for(float level:observe(analyzer,440))assertEquals(0f,level,0f);
    }
    @Test public void respectsCalibrationAndFoldsOctaves(){
        float[] levels=observe(new ChromaAnalyzer(),432,108,216,432,648);
        assertTrue(levels[9]>.65f);
        assertTrue(levels[4]>.65f);
        assertTrue(levels[8]<.15f && levels[10]<.15f);
    }

    @Test public void foregroundsFundamentalWithStrongHarmonicsAndFades(){
        ChromaAnalyzer analyzer=new ChromaAnalyzer();
        float previous=2;
        for(double volume:new double[]{1,.35,.08,0}){
            float[] levels=null;
            for(int frame=0;frame<6;frame++){
                short[] pcm=new short[PitchDetector.FRAME];
                for(int i=0;i<pcm.length;i++){
                    double t=(frame*pcm.length+i)/(double)PitchDetector.RATE;
                    pcm[i]=(short)(volume*(900*Math.sin(2*Math.PI*110*t)+
                        6000*Math.sin(2*Math.PI*330*t)+4000*Math.sin(2*Math.PI*550*t)));
                }
                levels=analyzer.analyze(pcm,440,100,volume>0?110:0);
            }
            assertTrue("decaying fundamental",levels[9]<previous);
            if(volume>0){
                assertTrue("E harmonic",levels[9]>2*levels[4]);
                assertTrue("C sharp harmonic",levels[9]>2*levels[1]);
            }else for(float value:levels)assertEquals(0f,value,0f);
            previous=levels[9];
        }
    }
}
