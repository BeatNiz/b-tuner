package mx.beatniz.btuner;

import org.junit.Test;
import static org.junit.Assert.*;

public class StoredStateTest {
    @Test public void rejectsInvalidMidiAndEmptyProfiles(){
        assertFalse(StoredState.notes(0,null));assertFalse(StoredState.notes(0,new int[0]));
        assertFalse(StoredState.notes(0,new int[]{-1,45,50,55,59,64}));
        assertFalse(StoredState.notes(0,new int[]{40,45,50,55,59,109}));
        assertTrue(StoredState.notes(0,new int[]{40,45,50,55,59,64}));
    }
    @Test public void enforcesPhysicalInstrumentCount(){
        assertFalse(StoredState.notes(3,new int[]{43,48,53,55,36,40}));
        assertTrue(StoredState.notes(3,new int[]{43,48,53,55,36}));
        assertTrue(StoredState.notes(0,Catalog.ALL[0].profiles[8].notes));
    }
    @Test public void validatesFavouriteReferencesBeforeIndexing(){
        assertFalse(StoredState.favorite(-1,0,0,0));assertFalse(StoredState.favorite(999,0,0,0));
        assertFalse(StoredState.favorite(0,999,0,0));assertFalse(StoredState.favorite(0,0,-2,1));
        assertFalse(StoredState.favorite(0,0,Integer.MAX_VALUE,1));
        assertTrue(StoredState.favorite(0,0,-2,2));assertTrue(StoredState.favorite(0,0,0,0));
    }
    @Test public void unknownLightFallsBackAndBoundsStaySafe(){
        assertEquals(Appearance.Light.MENTA,StoredState.light(null));
        assertEquals(Appearance.Light.MENTA,StoredState.light("obsolete"));
        assertEquals(Appearance.Light.AZUL,StoredState.light("AZUL"));
        assertEquals(415,StoredState.clamp(Integer.MIN_VALUE,415,466));
        assertEquals(466,StoredState.clamp(Integer.MAX_VALUE,415,466));
        assertEquals(440,StoredState.clamp(440,415,466));
    }
}
