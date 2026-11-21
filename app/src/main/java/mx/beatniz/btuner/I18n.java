package mx.beatniz.btuner;

import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;
import java.util.Locale;

/** Translates presentation strings only. Stored IDs and user-supplied names stay untouched. */
final class I18n {
    static final String[] TAGS={"es-MX","en-GB","ja","ru"};
    static final String[] NAMES={"Español (México) · ES-MX","English (UK) · EN-GB","日本語 · JP","Русский · RU"};
    private static Resources resources;
    static int index(String tag){for(int i=0;i<TAGS.length;i++)if(TAGS[i].equals(tag))return i;return 0;}
    static Context wrap(Context base){
        String tag=base.getSharedPreferences("selection",Context.MODE_PRIVATE).getString("language","es-MX");
        Locale locale=Locale.forLanguageTag(TAGS[index(tag)]);
        Locale.setDefault(locale);
        Configuration config=new Configuration(base.getResources().getConfiguration());
        config.setLocale(locale);config.setLayoutDirection(locale);
        Context local=base.createConfigurationContext(config);
        resources=local.getResources();return local;
    }
    static String t(String source){
        if(resources==null || source==null)return source;
        Integer id=UiStrings.IDS.get(source);
        return id==null?source:resources.getString(id);
    }
}
