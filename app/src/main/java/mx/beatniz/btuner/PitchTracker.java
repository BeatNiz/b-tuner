package mx.beatniz.btuner;

/** Confirms transitions across frames before committing a new pitch. */
final class PitchTracker {
    private double hz, candidate;
    private int consecutive, missing;
    static double frequency(int midi,int reference) {
        return reference*Math.pow(2,(midi-69)/12.0);
    }
    static double cents(double measured,double target) {
        return 1200*Math.log(measured/target)/Math.log(2);
    }
    static int detected(double measured,int reference) {
        return (int)Math.round(69+cents(measured,reference)/100);
    }
    double update(double sample,int smoothing) {
        if(sample<=0) {
            if(++missing>=2) reset();
            candidate=0;
            consecutive=0;
            return hz;
        }
        missing=0;
        if(candidate==0 || Math.abs(cents(sample,candidate))>18) consecutive=0;
        candidate=sample;
        consecutive++;
        if(hz>0 && Math.abs(cents(sample,hz))>55 && consecutive==1) return hz;
        if(hz==0 || Math.abs(cents(sample,hz))>55) hz=sample;
        else hz += (sample-hz)*(1-0.8*smoothing/100.0);
        return hz;
    }
    boolean stable(){ return consecutive>=3; }
    String state(){ return stable()?"Estable":consecutive>=2?"Estabilizando":"Detectando"; }
    void reset(){hz=candidate=0; consecutive=missing=0;}
}
