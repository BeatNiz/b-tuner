package mx.beatniz.btuner;

import org.junit.Test;
import static org.junit.Assert.*;

public class PairTuningTest {
    @Test public void requiresAnInTuneAnchorAndASeparateAttack(){
        PairTuning pair=new PairTuning(0,new int[]{57,69});
        for(int i=0;i<8;i++)pair.observe(224,224,true,220,3);
        assertEquals(0,pair.index());
        double anchor=220*Math.pow(2,2.0/1200);
        for(int i=0;i<4;i++)pair.observe(anchor,anchor,true,220,3);
        assertTrue(pair.waitingForMute);
        pair.observe(0,0,false,220,3);
        pair.observe(anchor,anchor,true,220,3);
        assertTrue(pair.waitingForMute);
        for(int i=0;i<2;i++)pair.observe(0,0,false,220,3);
        assertFalse(pair.waitingForMute);
        double sharp=anchor*2*Math.pow(2,7.0/1200);
        pair.observe(sharp,sharp,true,220,3);
        pair.observe(0,0,false,220,3);
        assertEquals(7,PitchTracker.cents(pair.lastSecondHz,pair.expectedHz(220)),1e-8);
    }
    @Test public void usesTheIntervalsInTheProfileIncludingDescendingPairs(){
        for(int interval:new int[]{0,-12,7}){
            PairTuning pair=new PairTuning(2,new int[]{40,52,57,57+interval});
            for(int i=0;i<4;i++)pair.observe(220,220,true,220,3);
            assertEquals(3,pair.index());
            assertEquals(interval*100,PitchTracker.cents(pair.expectedHz(220),220),1e-8);
        }
    }
}
