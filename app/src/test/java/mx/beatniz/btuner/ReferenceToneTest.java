package mx.beatniz.btuner;
import org.junit.Test;
import static org.junit.Assert.*;
public class ReferenceToneTest {
    @Test public void pulseHasSoftEdgesHeadroomAndAudibleBody(){
        short[] tone=ReferenceTone.render(440,44100,1100,false);
        assertEquals(48510,tone.length);assertEquals(0,tone[0]);assertEquals(0,tone[tone.length-1]);
        double energy=0;int peak=0;
        for(short sample:tone){energy+=(double)sample*sample;peak=Math.max(peak,Math.abs((int)sample));}
        assertTrue(peak<28000);assertTrue(Math.sqrt(energy/tone.length)>7000);
    }
    @Test public void sustainedToneLoopsWithoutDiscontinuity(){
        for(double hz:new double[]{30.8677,82.4069,440,4186}){
            short[] tone=ReferenceTone.render(hz,44100,1100,true);
            int largest=0;for(int i=1;i<tone.length;i++)largest=Math.max(largest,Math.abs(tone[i]-tone[i-1]));
            assertTrue(Math.abs(tone[tone.length-1]-tone[0])<=largest+2);
        }
    }
}
