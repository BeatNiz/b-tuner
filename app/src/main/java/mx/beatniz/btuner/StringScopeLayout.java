package mx.beatniz.btuner;

/** Pitch Black geometry follows string order, including re-entrant and octave pairs. */
final class StringScopeLayout {
    enum Family { GUITAR, FRETTED, BASS, BOWED, BANJO, HARP }
    final Family family;
    final boolean vertical, pairs;
    final int count;
    StringScopeLayout(String instrument, int count) {
        this.count=count;
        PegLayout pegs=PegLayout.forInstrument(instrument,count,false);
        family=instrument.equals("Arpa")?Family.HARP:
            pegs!=null && pegs.form==PegLayout.Form.SCROLL?Family.BOWED:
            instrument.equals("Banjo")?Family.BANJO:instrument.equals("Bajo")?Family.BASS:
            instrument.equals("Guitarra")?Family.GUITAR:Family.FRETTED;
        vertical=family==Family.HARP || family==Family.BOWED;
        pairs=count%2==0 && (instrument.equals("Mandolina") || instrument.equals("Charango") ||
            instrument.equals("Bajo sexto") || instrument.equals("Bajo quinto") ||
            (instrument.equals("Guitarra") && count==12));
    }
    float row(int index) { return index+.5f+(pairs?index/2*.25f:0); }
    float rows() { return count+(pairs?(count-1)/2*.25f:0); }
    float start(int index) { return family==Family.BANJO && count==5 && index==0?.36f:0; }
    float top(int index) { return family==Family.HARP?.20f+.35f*index/Math.max(1,count-1):.23f; }
    int hitRow(float row) {
        for(int i=0;i<count;i++)if(Math.abs(row-row(i))<=.5f)return i;
        return -1;
    }
}
