package mx.beatniz.btuner;

import org.junit.Test;
import static org.junit.Assert.*;

public class PegLayoutTest {
    @Test public void oldGuitarStringsPreferenceMigratesToPhysicalHeadstock(){
        PegLayout guitar=PegLayout.forInstrument("Guitarra",6,false);
        assertEquals(1,guitar.restoredChoice(3));
        assertEquals(0,guitar.restoredChoice(0));
        assertEquals(1,guitar.restoredChoice(1));
        assertEquals(2,guitar.restoredChoice(2));
        for(String choice:guitar.choices())assertNotEquals("Cuerdas",choice);
    }
    @Test public void physicalLayoutsAndInvalidPreferencesRemainSafe(){
        for(String name:new String[]{"Guitarra","Bajo","Banjo","Arpa","Violín","Mandolina"}){
            PegLayout layout=PegLayout.forInstrument(name,6,false);
            assertEquals(1,layout.restoredChoice(-1));assertEquals(1,layout.restoredChoice(99));
            for(int i=0;i<layout.choices().length;i++)assertEquals(i,layout.restoredChoice(i));
        }
    }
}
