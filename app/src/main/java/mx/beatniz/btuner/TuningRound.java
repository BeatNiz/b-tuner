package mx.beatniz.btuner;

import java.util.BitSet;

/** Individual confirmations and ambiguous unison readings are kept separately. */
final class TuningRound {
    final BitSet confirmed=new BitSet();
    final BitSet shared=new BitSet();
    private int candidate=-1;
    private long since;
    private int driftIndex=-1, driftDirection;
    private long driftSince, lastDrift;
    private static final int RELEASE_MARGIN_CENTS=3;
    private static final long RELEASE_MS=700, MAX_FRAME_GAP_MS=300;

    void interrupt(){candidate=-1;driftIndex=-1;}
    void reset(){confirmed.clear();shared.clear();interrupt();}

    boolean observe(int[] notes,int index,boolean automatic,boolean stable,double cents,int tolerance,long now){
        if(!stable){interrupt();return false;}
        int midi=notes[index];
        boolean ambiguous=false;
        if(automatic)for(int i=0;i<notes.length;i++){
            if(i!=index && notes[i]==midi){ambiguous=true;break;}
        }
        BitSet marks=ambiguous?shared:confirmed;
        int key=ambiguous?midi:index;
        if(Math.abs(cents)>tolerance){
            candidate=-1;
            if(Math.abs(cents)<=tolerance+RELEASE_MARGIN_CENTS || (!marks.get(key) && !shared.get(midi))){
                driftIndex=-1;
                return false;
            }
            int direction=cents<0?-1:1;
            if(driftIndex!=index || driftDirection!=direction || now-lastDrift>MAX_FRAME_GAP_MS){
                driftIndex=index;driftDirection=direction;driftSince=now;
            }
            lastDrift=now;
            if(now-driftSince<RELEASE_MS)return false;
            marks.clear(key);shared.clear(midi);
            interrupt();
            return true;
        }
        driftIndex=-1;
        if(candidate!=index){candidate=index;since=now;}
        if(now-since<400 || marks.get(key))return false;
        marks.set(key);
        return true;
    }
}
