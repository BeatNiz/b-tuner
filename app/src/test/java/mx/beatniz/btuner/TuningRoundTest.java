package mx.beatniz.btuner;

import org.junit.Test;
import static org.junit.Assert.*;

public class TuningRoundTest {
    @Test public void requiresContinuousStablePitchAndRevokesDetunedTarget(){
        TuningRound round=new TuningRound();
        int[] notes={40,45};
        assertFalse(round.observe(notes,0,true,true,true,0));
        round.interrupt();
        assertFalse(round.observe(notes,0,true,true,true,500));
        assertFalse(round.observe(notes,0,true,true,true,899));
        assertTrue(round.observe(notes,0,true,true,true,900));
        assertFalse(round.observe(notes,1,true,true,true,1000));
        assertTrue(round.confirmed.get(0));
        assertTrue(round.observe(notes,0,true,true,false,1500));
        assertTrue(round.confirmed.isEmpty());
    }
    @Test public void unisonDoesNotConfirmEitherStringUntilManuallyTargeted(){
        TuningRound round=new TuningRound();
        int[] notes={40,52,59,59};
        round.observe(notes,2,true,true,true,0);
        assertTrue(round.observe(notes,2,true,true,true,500));
        assertTrue(round.shared.get(59));assertTrue(round.confirmed.isEmpty());
        round.interrupt();
        round.observe(notes,3,false,true,true,1000);
        assertTrue(round.observe(notes,3,false,true,true,1400));
        assertTrue(round.confirmed.get(3));assertFalse(round.confirmed.get(2));
        round.reset();assertTrue(round.confirmed.isEmpty());assertTrue(round.shared.isEmpty());
    }
}
