package mx.beatniz.btuner;

import java.io.File;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public class CymbalCleanupTest {
    @Rule public TemporaryFolder folder=new TemporaryFolder();
    @Test public void removesOnlyAbandonedCymbalAudio(){
        File stale=new File(folder.getRoot(),"platillo-123.m4a");
        File unrelated=new File(folder.getRoot(),"other.m4a");
        File differentType=new File(folder.getRoot(),"platillo-123.txt");
        File directory=new File(folder.getRoot(),"platillo-folder.m4a");
        try{assertTrue(stale.createNewFile());assertTrue(unrelated.createNewFile());assertTrue(differentType.createNewFile());assertTrue(directory.mkdir());}
        catch(java.io.IOException error){throw new AssertionError(error);}
        CymbalSamples.clearAbandoned(folder.getRoot());
        assertFalse(stale.exists());assertTrue(unrelated.exists());assertTrue(differentType.exists());assertTrue(directory.exists());
        CymbalSamples.clearAbandoned(new File(folder.getRoot(),"absent"));
    }
}
