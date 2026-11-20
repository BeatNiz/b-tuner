package mx.beatniz.btuner;

/** Compare the second string against the measured first one, using the profile's signed interval. */
final class PairTuning {
    final int first;
    final int semitones;
    double anchorHz, lastSecondHz;
    boolean waitingForMute;
    private double sumHz;
    private int samples, quietFrames;

    PairTuning(int first,int[] notes){
        this.first=first;
        semitones=notes[first+1]-notes[first];
    }
    int index(){return anchorHz==0?first:first+1;}
    double expectedHz(double nominalFirst){
        return anchorHz==0?nominalFirst:anchorHz*Math.pow(2,semitones/12.0);
    }
    void interrupt(){sumHz=0;samples=0;quietFrames=0;}

    void observe(double rawHz,double measured,boolean stable,double nominalFirst,int tolerance){
        if(waitingForMute){
            quietFrames=rawHz<=0?quietFrames+1:0;
            if(quietFrames>=2){waitingForMute=false;interrupt();}
        }else if(anchorHz==0){
            if(rawHz<=0 || !stable || Math.abs(PitchTracker.cents(rawHz,nominalFirst))>tolerance ||
                    Math.abs(PitchTracker.cents(measured,nominalFirst))>tolerance){interrupt();return;}
            sumHz+=rawHz;
            if(++samples>=4){anchorHz=sumHz/samples;waitingForMute=true;interrupt();}
        }else if(rawHz>0){
            lastSecondHz=stable?measured:0;
        }
    }
}
