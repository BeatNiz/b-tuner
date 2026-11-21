package mx.beatniz.btuner;

import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;

final class FavoriteProfiles {
    static final class Entry {
        final String name;
        final int family,variant,tuning;
        Entry(String name,int family,int variant,int tuning){
            this.name=name;this.family=family;this.variant=variant;this.tuning=tuning;
        }
        boolean matches(int f,int v,int t){return family==f && variant==v && tuning==t;}
    }

    final List<Entry> entries=new ArrayList<>();
    private final SharedPreferences prefs;
    FavoriteProfiles(SharedPreferences prefs,NamedTunings named){
        this.prefs=prefs;
        String saved=prefs.getString("favoriteProfiles",null);
        if(saved==null){
            int f=prefs.getInt("favFamily",-1),v=prefs.getInt("favVariant",0),t=prefs.getInt("favTuning",0);
            if(valid(named,f,v,t)){
                entries.add(new Entry(Catalog.ALL[f].name,f,v,t));
                write(0);
            }
            return;
        }
        try{
            JSONArray rows=new JSONArray(saved);
            for(int i=0;i<rows.length();i++){
                try{
                    JSONArray row=rows.getJSONArray(i);
                    int f=row.getInt(1),v=row.getInt(2),t=row.getInt(3);
                    if(valid(named,f,v,t))entries.add(new Entry(row.getString(0),f,v,t));
                }catch(JSONException invalidRow){/* Keep the other favourites usable. */}
            }
        }catch(JSONException invalid){/* Leave the original data untouched; an invalid list must not block launch. */}
    }
    private boolean valid(NamedTunings named,int f,int v,int t){
        return StoredState.favorite(f,v,t,f>=0 && f<Catalog.ALL.length?named.list(f).size():0);
    }
    int active(int f,int v,int t){
        int preferred=prefs.getInt("preferredFavorite",-1);
        if(preferred>=0 && preferred<entries.size() && entries.get(preferred).matches(f,v,t))return preferred;
        for(int i=0;i<entries.size();i++)if(entries.get(i).matches(f,v,t))return i;
        return -1;
    }
    void write(int preferred){
        JSONArray rows=new JSONArray();
        for(Entry e:entries)rows.put(new JSONArray().put(e.name).put(e.family).put(e.variant).put(e.tuning));
        prefs.edit().putString("favoriteProfiles",rows.toString()).putInt("preferredFavorite",preferred).apply();
    }
}
