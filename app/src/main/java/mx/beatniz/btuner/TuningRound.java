package mx.beatniz.btuner;

import java.util.BitSet;

/** Individual confirmations and ambiguous unison readings are kept separately. */
final class TuningRound {
    final BitSet confirmed=new BitSet();
    final BitSet shared=new BitSet();
    private int candidate=-1;
    private long since;

    void interrupt(){candidate=-1;}
    void reset(){confirmed.clear();shared.clear();interrupt();}

    boolean observe(int[] notes,int index,boolean automatic,boolean stable,boolean inTune,long now){
        if(!stable){interrupt();return false;}
        int midi=notes[index];
        boolean ambiguous=false;
        if(automatic)for(int i=0;i<notes.length;i++){
            if(i!=index && notes[i]==midi){ambiguous=true;break;}
        }
        BitSet marks=ambiguous?shared:confirmed;
        int key=ambiguous?midi:index;
        if(!inTune){
            interrupt();
            boolean changed=marks.get(key);
            marks.clear(key);
            if(shared.get(midi)){shared.clear(midi);changed=true;}
            return changed;
        }
        if(candidate!=index){candidate=index;since=now;}
        if(now-since<400 || marks.get(key))return false;
        marks.set(key);
        return true;
    }
}
