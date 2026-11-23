package mx.beatniz.btuner;

import org.junit.Test;
import static org.junit.Assert.*;

public class AlbedoPitchConfirmationTest {
    @Test public void enabledOnlyInRequestedEditionsAndTheme(){
        assertTrue(AlbedoPitchConfirmation.enabled(true,false,false));
        assertTrue(AlbedoPitchConfirmation.enabled(false,true,true));
        assertFalse(AlbedoPitchConfirmation.enabled(false,true,false));
        assertFalse(AlbedoPitchConfirmation.enabled(false,false,true));
        assertFalse(AlbedoPitchConfirmation.enabled(false,false,false));
    }
    @Test public void confirmsOnceAfterDwellAndKeepsConfirmationAcrossSilence(){
        AlbedoPitchConfirmation c=new AlbedoPitchConfirmation();
        assertFalse(c.observe(69,true,0,3,0));
        assertFalse(c.observe(69,true,0,3,300));
        assertTrue(c.observe(69,true,0,3,450));
        assertFalse(c.observe(69,true,0,3,600));
        c.interrupt();
        assertFalse(c.observe(69,true,0,3,2000));
        assertFalse(c.observe(69,true,0,3,2500));
        assertFalse(c.observe(70,true,0,3,3000));
        assertTrue(c.observe(70,true,0,3,3450));
    }
    @Test public void retuningAfterSustainedDriftCanCelebrateAgain(){
        AlbedoPitchConfirmation c=new AlbedoPitchConfirmation();
        c.observe(45,true,0,3,0);assertTrue(c.observe(45,true,0,3,450));
        for(int time=600;time<=1500;time+=100)assertFalse(c.observe(45,true,12,3,time));
        assertFalse(c.observe(45,true,0,3,1600));
        assertTrue(c.observe(45,true,0,3,2050));
    }
    @Test public void unstableMissingAndInvalidReadingsNeverCelebrate(){
        AlbedoPitchConfirmation c=new AlbedoPitchConfirmation();
        for(int time=0;time<2000;time+=100)assertFalse(c.observe(69,false,0,3,time));
        assertFalse(c.observe(69,true,0,3,2000));c.interrupt();
        assertFalse(c.observe(69,true,0,3,3000));
        assertFalse(c.observe(-1,true,0,3,3500));
        assertFalse(c.observe(69,true,Double.NaN,3,4000));
    }
}
