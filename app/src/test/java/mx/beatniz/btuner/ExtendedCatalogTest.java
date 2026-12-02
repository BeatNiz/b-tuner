package mx.beatniz.btuner;

import org.junit.Test;
import static org.junit.Assert.*;

public class ExtendedCatalogTest {
    private Catalog find(String name){for(Catalog c:Catalog.ALL)if(c.name.equals(name))return c;throw new AssertionError(name);}
    @Test public void persistedInstrumentIdsRemainStable(){
        String[] old={"Guitarra","Bajo","Banjo","Batería","Mandolina","Ukelele (ukulele)","Violín","Violonchelo (celo / violoncelo)","Piano","Bajo sexto","Tololoche","Requinto","Viola","Contrabajo","Bajo quinto","Cromático","Guitalele","Charango","Cuatro venezolano","Arpa"};
        for(int i=0;i<old.length;i++)assertEquals(old[i],Catalog.ALL[i].name);
        assertEquals("Personalizada",Catalog.ALL[0].profiles[7].name);
        assertArrayEquals(new int[]{40,52,45,57,50,62,55,67,59,59,64,64},Catalog.ALL[0].profiles[9].notes);
    }
    @Test public void everyProfileCanBeSavedAndEveryPhysicalStringHasOneCourse(){
        java.util.Set<String> names=new java.util.HashSet<>();
        assertEquals(61,Catalog.ALL.length);
        for(int f=0;f<Catalog.ALL.length;f++){
            Catalog c=Catalog.ALL[f];assertTrue(names.add(c.name));assertTrue(c.variants.length>0);
            for(Catalog.Profile p:c.profiles){
                assertTrue(c.name+" / "+p.name,StoredState.notes(f,p.notes));
                int sum=0;for(int size:InstrumentModel.courses(c.name,p.notes.length))sum+=size;
                assertEquals(p.notes.length,sum);
                for(int i=0;i<p.notes.length;i++)assertTrue(InstrumentModel.course(c.name,p.notes.length,i)>=0);
                if(InstrumentModel.board(c.name))assertNull(PegLayout.forInstrument(c.name,p.notes.length,false));
                if(InstrumentModel.kind(c.name)==InstrumentModel.Kind.WIND)for(int n:p.notes)assertTrue(n+p.writtenOffset>=0 && n+p.writtenOffset<128);
            }
        }
    }
    @Test public void mixedAndTripleCoursesNeverEnableTwoStringWorkflow(){
        assertArrayEquals(new int[]{3,3,3,3},InstrumentModel.courses("Tiple colombiano",12));
        assertArrayEquals(new int[]{1,2,2,2,1},InstrumentModel.courses("Jarana jarocha",8));
        assertArrayEquals(new int[]{1,2,2,2,2,2},InstrumentModel.courses("Oud",11));
        assertFalse(InstrumentModel.paired("Tiple colombiano",12));
        assertFalse(InstrumentModel.paired("Oud",11));
        assertTrue(InstrumentModel.paired("Tres cubano",6));
        assertEquals(3,InstrumentModel.member("Tiple colombiano",12,5));
        assertEquals(1,InstrumentModel.member("Tiple colombiano",12,6));
        assertArrayEquals(new int[]{62,50,62,67,55,67,71,59,71,64,64,64},find("Tiple colombiano").profiles[0].notes);
    }
    @Test public void transposingWindsUseConcertFrequencyAndWrittenLabels(){
        Catalog.Profile alto=find("Saxofón").profiles[0],tenor=find("Saxofón").profiles[1];
        assertEquals(60,alto.notes[0]+alto.writtenOffset);assertEquals(51,alto.notes[0]);
        assertEquals(60,tenor.notes[0]+tenor.writtenOffset);assertEquals(46,tenor.notes[0]);
        assertEquals(58,find("Trompeta").profiles[0].notes[0]);
        assertEquals(60,find("Trompeta").profiles[1].notes[0]);
        assertEquals(63,find("Clarinete").profiles[2].notes[0]);
        assertEquals(155.56,PitchTracker.frequency(alto.notes[0],440),.01);
    }
    @Test public void reentrantAndOctaveCoursesAreNotSorted(){
        assertArrayEquals(new int[]{57,62,67,59,64},find("Vihuela mexicana").profiles[0].notes);
        assertArrayEquals(new int[]{47,59,52,64,57,57,62,62,67,67},find("Cuatro puertorriqueño").profiles[0].notes);
        assertArrayEquals(new int[]{62,62,67,67,59,71,64,64,71,71},find("Ronroco").profiles[0].notes);
        assertArrayEquals(new int[]{55,67,48,60,64,64,69,69,64,64},find("Ronroco").profiles[1].notes);
    }
    @Test public void harpAndZitherRangesHaveCorrectEndpoints(){
        int[] guzheng=find("Guzheng").profiles[0].notes;assertEquals(21,guzheng.length);assertEquals(38,guzheng[0]);assertEquals(86,guzheng[20]);
        Catalog harp=find("Arpa");assertEquals(47,harp.profiles[5].notes.length);assertEquals(24,harp.profiles[5].notes[0]);assertEquals(103,harp.profiles[5].notes[46]);
        for(String name:new String[]{"Koto","Guzheng","Salterio","Lap steel","Pedal steel"}){
            assertEquals(PegLayout.Form.ZITHER,PegLayout.forInstrument(name,find(name).profiles[0].notes.length,false).form);
            assertTrue(new StringScopeLayout(name,find(name).profiles[0].notes.length).vertical);
        }
    }
    @Test public void transpositionIsAtomicAndPreservesReentrantIntervals(){
        int[] notes={55,67,60,60,64,64};assertTrue(TuningEdits.transpose(notes,2));assertArrayEquals(new int[]{57,69,62,62,66,66},notes);
        int[] high={21,108};assertFalse(TuningEdits.transpose(high,1));assertArrayEquals(new int[]{21,108},high);
        assertFalse(TuningEdits.transpose(high,-1));assertArrayEquals(new int[]{21,108},high);
        assertEquals("guitarron",TuningEdits.searchKey("  GUITARRÓN "));
    }
}
