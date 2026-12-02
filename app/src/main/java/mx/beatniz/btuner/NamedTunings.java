package mx.beatniz.btuner;

import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;

final class NamedTunings {
    private final List<List<Catalog.Profile>> families=new ArrayList<>();

    NamedTunings(SharedPreferences prefs){
        for(int family=0;family<Catalog.ALL.length;family++){
            List<Catalog.Profile> list=new ArrayList<>();
            families.add(list);
            try{
                JSONArray records=new JSONArray(prefs.getString("tunings/"+family,"[]"));
                for(int i=0;i<records.length();i++){
                    try{
                        JSONArray row=records.getJSONArray(i);
                        if(row.length()<2 || row.length()>89)throw new JSONException("Invalid string count");
                        int[] notes=new int[row.length()-1];
                        for(int j=0;j<notes.length;j++)notes[j]=row.getInt(j+1);
                        if(Catalog.ALL[family].name.equals("Batería") && notes.length==3){
                            int[] full=Catalog.ALL[family].profiles[0].notes.clone();
                            System.arraycopy(notes,0,full,0,notes.length);notes=full;
                        }
                        if(!StoredState.notes(family,notes))throw new JSONException("Invalid note");
                        int offset=StoredState.clamp(prefs.getInt("tuningTranspose/"+family+"/"+(-i-1),0),-12,24);
                        list.add(new Catalog.Profile(row.getString(0),true,offset,notes));
                    }catch(JSONException invalidRow){
                        // Retain this slot: negative tuning IDs in favourites must not move.
                        list.add(new Catalog.Profile(I18n.t("Afinación recuperada"),true,Catalog.ALL[family].profiles[0].notes.clone()));
                    }
                }
            }catch(JSONException invalid){/* Keep persisted text untouched and let the user open the factory catalogue. */}
        }
        // Guitar index 7 was the single editable slot before named tunings.
        if(!prefs.getBoolean("namedTuningsMigrated",false)){
            SharedPreferences.Editor edit=prefs.edit();
            boolean selected=prefs.getInt("family",0)==0 && prefs.getInt("tuning",0)==7;
            boolean favorite=prefs.getInt("favFamily",-1)==0 && prefs.getInt("favTuning",0)==7;
            if(selected || favorite || prefs.contains("customNote0")){
                int[] notes=Catalog.ALL[0].profiles[7].notes.clone();
                for(int i=0;i<notes.length;i++)notes[i]=StoredState.clamp(prefs.getInt("customNote"+i,notes[i]),21,108);
                int id=store(edit,0,0,"Personalizada",notes);
                if(selected)edit.putInt("tuning",id);
                if(favorite)edit.putInt("favTuning",id);
            }
            edit.putBoolean("namedTuningsMigrated",true).apply();
        }
    }

    List<Catalog.Profile> list(int family){return families.get(family);}

    // Negative IDs are independent of future additions to the factory catalog.
    int store(SharedPreferences.Editor edit,int family,int id,String name,int[] notes){
        return store(edit,family,id,name,notes,0);
    }
    int store(SharedPreferences.Editor edit,int family,int id,String name,int[] notes,int writtenOffset){
        List<Catalog.Profile> list=list(family);
        Catalog.Profile profile=new Catalog.Profile(name,true,writtenOffset,notes);
        if(id==0){list.add(profile);id=-list.size();}
        else list.set(-id-1,profile);
        edit.putInt("tuningTranspose/"+family+"/"+id,writtenOffset);
        JSONArray records=new JSONArray();
        for(Catalog.Profile item:list){
            JSONArray row=new JSONArray().put(item.name);
            for(int note:item.notes)row.put(note);
            records.put(row);
        }
        edit.putString("tunings/"+family,records.toString());
        return id;
    }
}
