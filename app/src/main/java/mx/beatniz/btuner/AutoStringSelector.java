package mx.beatniz.btuner;

/** Follow physical string pitches before visual pitch smoothing hides alternation. */
final class AutoStringSelector {
    private static final long REVERSAL_MS=650, SETTLE_MS=500;
    private int selected=-1, candidate=-1, previous=-1, consecutive;
    private long since;
    private boolean ambiguous;

    int update(int nearest,long now){
        if(selected<0)selected=nearest;
        if(candidate!=nearest){
            if(nearest==previous && now-since<=REVERSAL_MS)ambiguous=true;
            previous=candidate;
            candidate=nearest;
            consecutive=1;
            since=now;
        }else{
            consecutive++;
            if(ambiguous && now-since>=SETTLE_MS)ambiguous=false;
        }
        if(!ambiguous && consecutive>=2)selected=candidate;
        return selected;
    }

    boolean ambiguous(){return ambiguous;}

    void reset(){
        selected=candidate=previous=-1;
        consecutive=0;
        ambiguous=false;
    }
}
