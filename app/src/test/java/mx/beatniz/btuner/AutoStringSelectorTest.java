package mx.beatniz.btuner;

import org.junit.Test;
import static org.junit.Assert.*;

public class AutoStringSelectorTest {
    @Test public void holdsReversalsUntilOneCandidatePersists(){
        AutoStringSelector selector=new AutoStringSelector();
        assertEquals(40,selector.update(40,0));
        assertEquals(40,selector.update(45,90));
        assertEquals(40,selector.update(40,180));
        assertTrue(selector.ambiguous());
        assertEquals(40,selector.update(45,270));
        assertEquals(40,selector.update(45,725));
        assertEquals(45,selector.update(45,810));
        assertFalse(selector.ambiguous());
    }

    @Test public void cleanTransitionAndFreshAttackDoNotNeedAmbiguityTimeout(){
        AutoStringSelector selector=new AutoStringSelector();
        selector.update(50,0);
        selector.update(45,1000);
        assertEquals(45,selector.update(45,1090));
        assertFalse(selector.ambiguous());
        selector.reset();
        assertEquals(50,selector.update(50,1180));
        assertFalse(selector.ambiguous());
    }
}
