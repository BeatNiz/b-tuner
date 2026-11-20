package mx.beatniz.btuner;

import org.junit.Test;
import static org.junit.Assert.*;

public class PitchDetectorTest {
    @Test public void detectsEveryPianoKeyWithDetuningAndOvertones() {
        PitchDetector detector = new PitchDetector();
        for (int key : Catalog.keyboard()) {
            for (int offset : new int[]{-25,0,25}) {
                double hz = 440 * Math.pow(2,(key-69+offset/100.0)/12);
                short[] frame = new short[PitchDetector.FRAME];
                for (int i=0; i<frame.length; i++) {
                    double phase = 2*Math.PI*hz*i/PitchDetector.RATE;
                    frame[i]=(short)(6000*Math.sin(phase)+2500*Math.sin(2*phase));
                }
                double actual = detector.frequency(frame);
                assertEquals(Catalog.note(key),0,1200*Math.log(actual/hz)/Math.log(2),5);
            }
        }
    }
    @Test public void rejectsSilenceAndNoise() {
        short[] frame = new short[PitchDetector.FRAME];
        PitchDetector detector = new PitchDetector();
        assertEquals(0,detector.frequency(frame),0);
        java.util.Random noise = new java.util.Random(6);
        for (int i=0;i<frame.length;i++) frame[i]=(short)(noise.nextInt(10000)-5000);
        assertEquals(0,detector.frequency(frame),0);
    }
    @Test public void matchesReentrantAndDoubledStrings() {
        assertEquals(67,Catalog.nearest(new int[]{67,60,64,69},66.8));
        assertEquals(43,Catalog.nearest(new int[]{38,50,43,43,48,48},43.2));
    }
}
