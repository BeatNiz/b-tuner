package mx.beatniz.btuner;

import org.junit.Test;
import static org.junit.Assert.*;

public class TuningRoundTest {
    @Test public void requiresContinuousStablePitchAndRevokesDetunedTarget(){
        TuningRound round=new TuningRound();
        int[] notes={40,45};
        assertFalse(round.observe(notes,0,true,true,0,3,0));
        round.interrupt();
        assertFalse(round.observe(notes,0,true,true,0,3,500));
        assertFalse(round.observe(notes,0,true,true,0,3,899));
        assertTrue(round.observe(notes,0,true,true,0,3,900));
        assertFalse(round.observe(notes,1,true,true,0,3,1000));
        assertTrue(round.confirmed.get(0));
        assertFalse(round.observe(notes,0,true,true,15,3,1500));
        for(int t=1600;t<2200;t+=100)assertFalse(round.observe(notes,0,true,true,15,3,t));
        assertTrue(round.observe(notes,0,true,true,15,3,2200));
        assertTrue(round.confirmed.isEmpty());
    }
    @Test public void replayOfE4ToleratesAttackSilenceAndBorderlinePitch(){
        int[] notes={64};
        TuningRound round=new TuningRound();
        round.observe(notes,0,false,true,2,3,0);
        assertTrue(round.observe(notes,0,false,true,2,3,400));
        for(int t=500;t<=1200;t+=100)assertFalse(round.observe(notes,0,false,true,5,3,t));
        for(int t=1300;t<=1800;t+=100)round.observe(notes,0,false,true,12,3,t);
        round.observe(notes,0,false,false,0,3,1900);
        for(int t=2000;t<=2500;t+=100)round.observe(notes,0,false,true,12,3,t);
        round.observe(notes,0,false,true,-12,3,2600);
        round.observe(notes,0,false,true,-12,3,4000);
        round.observe(notes,0,false,true,1,3,4100);
        assertTrue(round.confirmed.get(0));
    }
    @Test public void unisonDoesNotConfirmEitherStringUntilManuallyTargeted(){
        TuningRound round=new TuningRound();
        int[] notes={40,52,59,59};
        round.observe(notes,2,true,true,0,3,0);
        assertTrue(round.observe(notes,2,true,true,0,3,500));
        assertTrue(round.shared.get(59));assertTrue(round.confirmed.isEmpty());
        round.interrupt();
        round.observe(notes,3,false,true,0,3,1000);
        assertTrue(round.observe(notes,3,false,true,0,3,1400));
        assertTrue(round.confirmed.get(3));assertFalse(round.confirmed.get(2));
        round.reset();assertTrue(round.confirmed.isEmpty());assertTrue(round.shared.isEmpty());
    }
}
