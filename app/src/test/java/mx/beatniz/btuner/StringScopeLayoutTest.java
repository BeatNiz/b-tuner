package mx.beatniz.btuner;

import org.junit.Test;
import static org.junit.Assert.*;

public class StringScopeLayoutTest {
    @Test public void everyCatalogStringKeepsItsSelectableIdentity() {
        for(String name:new String[]{"Guitarra","Bajo","Arpa","Violín","Mandolina","Charango","Banjo","Bajo sexto"}) {
            for(int n:new int[]{4,5,6,7,8,10,12,26,47}) {
                StringScopeLayout layout=new StringScopeLayout(name,n);
                for(int i=0;i<n;i++)assertEquals(name+" "+i,i,layout.hitRow(layout.row(i)));
                assertEquals(-1,layout.hitRow(-1));
                assertEquals(-1,layout.hitRow(layout.rows()+1));
            }
        }
    }
    @Test public void harpAndBowedStringsAreVerticalWithoutGuitarRing() {
        for(String name:new String[]{"Arpa","Violín","Viola","Violonchelo (celo / violoncelo)","Contrabajo","Tololoche"}) {
            StringScopeLayout layout=new StringScopeLayout(name,4);
            assertTrue(layout.vertical);assertNotEquals(StringScopeLayout.Family.GUITAR,layout.family);
        }
        StringScopeLayout harp=new StringScopeLayout("Arpa",26);
        assertTrue(harp.top(0)<harp.top(25));
    }
    @Test public void pairsAndBanjoDronePreservePhysicalOrder() {
        StringScopeLayout pairs=new StringScopeLayout("Guitarra",12);
        assertTrue(pairs.pairs);
        assertTrue(pairs.row(2)-pairs.row(1)>pairs.row(1)-pairs.row(0));
        StringScopeLayout banjo=new StringScopeLayout("Banjo",5);
        assertTrue(banjo.start(0)>banjo.start(1));
        assertEquals(0,new StringScopeLayout("Banjo",4).start(0),0);
        assertFalse(new StringScopeLayout("Guitarra",7).pairs);
    }
}
