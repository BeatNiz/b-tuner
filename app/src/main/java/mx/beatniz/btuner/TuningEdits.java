package mx.beatniz.btuner;

final class TuningEdits {
    static boolean transpose(int[] notes,int delta){
        for(int note:notes)if(note+delta<21 || note+delta>108)return false;
        for(int i=0;i<notes.length;i++)notes[i]+=delta;
        return true;
    }
    static String searchKey(String text){
        return java.text.Normalizer.normalize(text,java.text.Normalizer.Form.NFD)
            .replaceAll("\\p{M}","").toLowerCase(java.util.Locale.ROOT).trim();
    }
}
