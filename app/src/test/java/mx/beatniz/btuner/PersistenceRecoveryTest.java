package mx.beatniz.btuner;

import android.content.SharedPreferences;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import org.junit.Test;
import static org.junit.Assert.*;

public class PersistenceRecoveryTest {
    @Test public void customWindKeepsTranspositionWithoutChangingLegacyJson(){
        int family=0;while(!Catalog.ALL[family].name.equals("Saxofón"))family++;
        Map<String,Object> data=new HashMap<>();
        data.put("tunings/"+family,"[[\"Alto propio\",51,58,63,70]]");
        data.put("tuningTranspose/"+family+"/-1",9);
        Catalog.Profile p=new NamedTunings(preferences(data)).list(family).get(0);
        assertEquals(9,p.writtenOffset);assertEquals(60,p.notes[0]+p.writtenOffset);
    }
    private SharedPreferences preferences(Map<String,Object> data){
        data.put("namedTuningsMigrated",true);
        return (SharedPreferences)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{SharedPreferences.class},(proxy,method,args)->{
            if(method.getName().equals("contains"))return data.containsKey(args[0]);
            if(method.getName().equals("getAll"))return new HashMap<>(data);
            if(method.getName().startsWith("get"))return data.getOrDefault(args[0],args[1]);
            throw new AssertionError("Loading existing data must not write: "+method.getName());
        });
    }
    @Test public void malformedJsonDoesNotPreventOpeningFactoryProfiles(){
        Map<String,Object> data=new HashMap<>();data.put("tunings/0","not json");data.put("favoriteProfiles","[");
        SharedPreferences p=preferences(data);NamedTunings tunings=new NamedTunings(p);
        assertTrue(tunings.list(0).isEmpty());assertTrue(new FavoriteProfiles(p,tunings).entries.isEmpty());
        assertEquals("not json",data.get("tunings/0"));
    }
    @Test public void corruptRowKeepsNegativeIdsOfOtherTunings(){
        Map<String,Object> data=new HashMap<>();
        String rows="[[\"Broken\",-1,45,50,55,59,64],[\"My drop D\",38,45,50,55,59,64]]";
        data.put("tunings/0",rows);
        data.put("favoriteProfiles","[[\"Invalid instrument\",999,0,0],[\"Saved custom\",0,0,-2],[\"Missing custom\",0,0,-3]]");
        SharedPreferences p=preferences(data);NamedTunings tunings=new NamedTunings(p);
        assertEquals(2,tunings.list(0).size());assertEquals("My drop D",tunings.list(0).get(1).name);
        assertArrayEquals(Catalog.ALL[0].profiles[0].notes,tunings.list(0).get(0).notes);
        FavoriteProfiles favourites=new FavoriteProfiles(p,tunings);
        assertEquals(1,favourites.entries.size());assertEquals(-2,favourites.entries.get(0).tuning);
        assertEquals(rows,data.get("tunings/0"));
    }
    @Test public void legacyThreeTomProfileExpandsToFiveDrums(){
        Map<String,Object> data=new HashMap<>();data.put("tunings/3","[[\"Toms\",43,48,53]]");
        NamedTunings tunings=new NamedTunings(preferences(data));
        assertArrayEquals(new int[]{43,48,53,55,36},tunings.list(3).get(0).notes);
    }
    @Test public void zeroStringsAndWrongDrumCountRecoverWithoutShiftingSlots(){
        Map<String,Object> data=new HashMap<>();data.put("tunings/3","[[\"Empty\"],[\"Wrong\",43,48],[\"Valid\",43,48,53,55,36]]");
        NamedTunings tunings=new NamedTunings(preferences(data));
        assertEquals(3,tunings.list(3).size());assertEquals("Valid",tunings.list(3).get(2).name);
        for(Catalog.Profile profile:tunings.list(3))assertEquals(5,profile.notes.length);
    }
}
