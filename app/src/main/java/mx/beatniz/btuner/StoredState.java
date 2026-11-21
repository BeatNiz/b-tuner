package mx.beatniz.btuner;

/** Bounds shared by persistence loading and the custom-tuning editor. */
final class StoredState {
    static int clamp(int value,int min,int max){return Math.max(min,Math.min(max,value));}
    static Appearance.Light light(String name){
        for(Appearance.Light value:Appearance.Light.values())if(value.name().equals(name))return value;
        return Appearance.Light.MENTA;
    }
    static boolean notes(int family,int[] notes){
        if(family<0 || family>=Catalog.ALL.length)return false;
        if(notes==null || notes.length<1 || notes.length>88)return false;
        for(int note:notes)if(note<21 || note>108)return false;
        for(Catalog.Profile profile:Catalog.ALL[family].profiles)if(profile.notes.length==notes.length)return true;
        return false;
    }
    static boolean favorite(int family,int variant,int tuning,int customCount){
        return family>=0 && family<Catalog.ALL.length && variant>=0 &&
            variant<Catalog.ALL[family].variants.length && tuning>=-customCount &&
            tuning<Catalog.ALL[family].profiles.length;
    }
}
