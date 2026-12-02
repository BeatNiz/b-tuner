package mx.beatniz.btuner;

/** Physical post order follows the instrument's strings, never sorted pitch. */
final class PegLayout {
    enum Form { HEAD, SCROLL, SHORT_FIFTH, HARP, ZITHER }
    final Form form;
    final int strings;
    final int[] leftCounts;

    private PegLayout(Form form,int strings,int... leftCounts){
        this.form=form;this.strings=strings;this.leftCounts=leftCounts;
    }
    static PegLayout forInstrument(String name,int n,boolean electric){
        if(InstrumentModel.board(name))return null;
        if(InstrumentModel.kind(name)==InstrumentModel.Kind.ZITHER)return new PegLayout(Form.ZITHER,n,n);
        switch(name){
            case "Piano": case "Batería": case "Cromático": return null;
            case "Arpa": return new PegLayout(Form.HARP,n,n);
            case "Banjo": return n==5?new PegLayout(Form.SHORT_FIFTH,n,2):new PegLayout(Form.HEAD,n,2);
            case "Erhu":return new PegLayout(Form.SCROLL,n,n);
            case "Shamisen":return new PegLayout(Form.SCROLL,n,2);
            case "Sitar":return new PegLayout(Form.ZITHER,n,n);
            case "Violín": case "Viola": case "Contrabajo": case "Tololoche":
            case "Violonchelo (celo / violoncelo)": return new PegLayout(Form.SCROLL,n,2);
            case "Bajo":
                if(n==5)return new PegLayout(Form.HEAD,n,electric?4:3,electric?3:4,n);
                return new PegLayout(Form.HEAD,n,electric?n:n/2,electric?n/2:n);
            case "Guitarra":
                if(n==8)return new PegLayout(Form.HEAD,n,4,8);
                if(n==4)return new PegLayout(Form.HEAD,n,2,4);
                if(n==7)return new PegLayout(Form.HEAD,n,4,3,7);
                if(n==6)return new PegLayout(Form.HEAD,n,3,6);
                break;
        }
        return new PegLayout(Form.HEAD,n,(n+1)/2);
    }
    String[] choices(){
        String[] values=new String[leftCounts.length+1];
        values[0]=I18n.t("Fila de notas");
        for(int i=0;i<leftCounts.length;i++){
            int left=leftCounts[i];
            if(form==Form.HARP)values[i+1]=I18n.t("Consola de arpa");
            else if(form==Form.ZITHER)values[i+1]=I18n.t("Plano de cuerdas");
            else if(form==Form.SHORT_FIFTH)values[i+1]=I18n.t("2+2 y quinta lateral");
            else values[i+1]=left==strings?strings+I18n.t(" en línea"):left+"+"+(strings-left);
        }
        return values;
    }
    int restoredChoice(int stored){return stored>=0 && stored<=leftCounts.length?stored:1;}
}
