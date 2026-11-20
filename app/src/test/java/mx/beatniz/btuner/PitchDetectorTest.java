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
    @Test public void keepsFundamentalUnderDominantSecondHarmonicAndNoise() {
        PitchDetector detector=new PitchDetector();
        java.util.Random random=new java.util.Random(9);
        for(double hz:new double[]{32.7,82.41,146.83,329.63,440}){
            short[] frame=new short[PitchDetector.FRAME];
            for(int i=0;i<frame.length;i++){
                double phase=2*Math.PI*i*hz/PitchDetector.RATE;
                frame[i]=(short)(1700*Math.sin(phase)+9000*Math.sin(2*phase)+random.nextGaussian()*120);
            }
            assertEquals(0,PitchTracker.cents(detector.frequency(frame),hz),3);
        }
    }
    @Test public void distinguishesWeakLowBFromActualUpperOctaveWithLowBSelected(){
        PitchDetector detector=new PitchDetector();
        for(int reference:new int[]{432,440,446}){
            double target=PitchTracker.frequency(23,reference);
            for(int cents:new int[]{-35,0,27})for(boolean higher:new boolean[]{false,true}){
                double actual=target*(higher?2:1)*Math.pow(2,cents/1200.0);
                for(int frame=0;frame<8;frame++){
                    short[] samples=new short[PitchDetector.FRAME];
                    for(int i=0;i<samples.length;i++){
                        double t=(i+frame*samples.length)/(double)PitchDetector.RATE;
                        double phase=2*Math.PI*actual*t;
                        double signal=higher?Math.sin(phase)+.3*Math.sin(2*phase+.4):
                            .025*Math.sin(phase)+Math.sin(2*phase+.4);
                        samples[i]=(short)(12000*Math.exp(-.4*t)*signal);
                    }
                    assertEquals(0,PitchTracker.cents(detector.frequency(samples,target),actual),3);
                }
            }
        }
    }
    @Test public void separatesMeasuredNoteFromManualAndAutomaticTargets(){
        for(int reference:new int[]{430,440,450}){
            double e4=PitchTracker.frequency(64,reference);
            assertEquals(reference,PitchTracker.frequency(69,reference),0.001);
            assertEquals(329.62756*reference/440,e4,0.001);
            double sharp=e4*Math.pow(2,8/1200.0);
            assertEquals(64,PitchTracker.detected(sharp,reference));
            assertEquals(8,PitchTracker.cents(sharp,e4),0.001);
            assertEquals(500,PitchTracker.cents(reference,e4),0.001);
            assertEquals(64,Catalog.nearest(Catalog.ALL[0].profiles[0].notes,64.08));
        }
    }
    @Test public void confirmsChangesAndExpiresStaleReadings(){
        PitchTracker tracker=new PitchTracker();
        tracker.update(110,50);assertFalse(tracker.stable());
        tracker.update(110.2,50);tracker.update(110,50);assertTrue(tracker.stable());
        assertEquals(110,tracker.update(220,50),0.2);
        assertEquals(220,tracker.update(220,50),0.01);
        tracker.update(0,50);assertEquals(0,tracker.update(0,50),0);
        assertFalse(tracker.stable());
    }
}
