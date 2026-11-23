package mx.beatniz.btuner;

/** Chromatic confirmation has the same dwell and release rules as a physical string. */
final class AlbedoPitchConfirmation {
    static boolean enabled(boolean albedoEdition,boolean completeEdition,boolean albedoTheme){
        return albedoEdition || (completeEdition && albedoTheme);
    }
    private final TuningRound round=new TuningRound();
    private final int[] notes=new int[128];
    AlbedoPitchConfirmation(){for(int i=0;i<notes.length;i++)notes[i]=i;}
    void interrupt(){round.interrupt();}
    boolean observe(int midi,boolean stable,double cents,int tolerance,long now){
        if(midi<0 || midi>=notes.length || !Double.isFinite(cents)){interrupt();return false;}
        boolean before=round.confirmed.get(midi);
        return round.observe(notes,midi,false,stable,cents,tolerance,now) && !before && round.confirmed.get(midi);
    }
}
