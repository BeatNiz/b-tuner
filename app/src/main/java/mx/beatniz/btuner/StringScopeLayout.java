package mx.beatniz.btuner;

/** Pitch Black geometry follows string order, including re-entrant and octave pairs. */
final class StringScopeLayout {
    enum Family { GUITAR, FRETTED, BASS, BOWED, BANJO, HARP, ZITHER, ERHU, SHAMISEN, SITAR }
    final Family family;
    final boolean vertical, pairs;
    final int count;
    private final int[] courseIndex;
    private final int courseCount;
    StringScopeLayout(String instrument, int count) {
        this.count=count;
        int[] groups=InstrumentModel.courses(instrument,count);
        courseCount=groups.length;courseIndex=new int[count];
        int string=0;for(int course=0;course<groups.length;course++)for(int j=0;j<groups[course];j++)courseIndex[string++]=course;
        PegLayout pegs=PegLayout.forInstrument(instrument,count,false);
        family=instrument.equals("Arpa")?Family.HARP:
            instrument.equals("Erhu")?Family.ERHU:instrument.equals("Shamisen")?Family.SHAMISEN:
            instrument.equals("Sitar")?Family.SITAR:
            pegs!=null && pegs.form==PegLayout.Form.ZITHER?Family.ZITHER:
            pegs!=null && pegs.form==PegLayout.Form.SCROLL?Family.BOWED:
            instrument.equals("Banjo")?Family.BANJO:instrument.equals("Bajo")?Family.BASS:
            instrument.equals("Guitarra")?Family.GUITAR:Family.FRETTED;
        vertical=family==Family.HARP || family==Family.BOWED || family==Family.ZITHER || family==Family.ERHU || family==Family.SHAMISEN || family==Family.SITAR;
        pairs=InstrumentModel.paired(instrument,count);
    }
    float row(int index) { return index+.5f+(courseCount<count?courseIndex[index]*.25f:0); }
    float rows() { return count+(courseCount<count?(courseCount-1)*.25f:0); }
    float start(int index) { return family==Family.BANJO && count==5 && index==0?.36f:0; }
    float top(int index) { return family==Family.HARP?.20f+.35f*index/Math.max(1,count-1):.23f; }
    int hitRow(float row) {
        for(int i=0;i<count;i++)if(Math.abs(row-row(i))<=.5f)return i;
        return -1;
    }
}
