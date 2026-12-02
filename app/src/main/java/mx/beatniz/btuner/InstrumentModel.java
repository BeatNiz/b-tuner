package mx.beatniz.btuner;

/** Organology and physical order, independent from translated names and saved catalogue IDs. */
final class InstrumentModel {
    enum Kind { STRINGS, ZITHER, WIND, PERCUSSION, KEYBOARD }
    static Kind kind(String name){
        switch(name){
            case "Flauta traversa": case "Clarinete": case "Saxofón": case "Trompeta":
            case "Trombón": case "Corno": case "Bombardino": case "Tuba": return Kind.WIND;
            case "Timbales orquestales": case "Congas": case "Bongós": case "Timbales latinos": case "Tabla": return Kind.PERCUSSION;
            case "Koto": case "Guzheng": case "Salterio": case "Dulcémele de montaña":
            case "Lap steel": case "Pedal steel": return Kind.ZITHER;
            case "Piano": case "Cromático":return Kind.KEYBOARD;
            default:return Kind.STRINGS;
        }
    }
    static boolean board(String name){return kind(name)==Kind.WIND || kind(name)==Kind.PERCUSSION;}
    static int[] courses(String name,int n){
        switch(name){
            case "Guitarra":if(n!=12)break;
            case "Mandolina":case "Charango":case "Bajo sexto":case "Bajo quinto":
            case "Tres cubano":case "Cuatro puertorriqueño":case "Ronroco":case "Mandola":
            case "Mandolina octavada":case "Mandocello":case "Bouzouki":return groups(n,2);
            case "Tiple colombiano":return groups(n,3);
            case "Jarana jarocha":if(n==8)return new int[]{1,2,2,2,1};break;
            case "Quinta huapanguera":if(n==8)return new int[]{2,2,2,1,1};break;
            case "Laúd":if(n==11)return new int[]{2,2,2,2,2,1};if(n==12)return groups(n,2);break;
            case "Oud":if(n==11)return new int[]{1,2,2,2,2,2};break;
            case "Dulcémele de montaña":if(n==4)return new int[]{1,1,2};break;
        }
        return groups(n,1);
    }
    private static int[] groups(int n,int size){
        if(n%size!=0)size=1;int[] groups=new int[n/size];java.util.Arrays.fill(groups,size);return groups;
    }
    static boolean paired(String name,int n){for(int size:courses(name,n))if(size!=2)return false;return n>0;}
    static boolean grouped(String name,int n){return courses(name,n).length<n;}
    static int course(String name,int n,int index){int start=0,c=0;for(int size:courses(name,n)){if(index<start+size)return c;start+=size;c++;}return -1;}
    static int member(String name,int n,int index){for(int size:courses(name,n)){if(index<size)return index+1;index-=size;}return 1;}
    static String label(String name,int n,int index){
        if(kind(name)==Kind.WIND)return I18n.t("Nota ")+(index+1);
        switch(name){
            case "Congas":return I18n.t(n==2?new String[]{"Conga","Quinto"}[index]:new String[]{"Tumba","Conga","Quinto"}[index]);
            case "Bongós":case "Timbales latinos":return I18n.t(index==0?"Hembra":"Macho");
            case "Tabla":return index==0?"Bayan":"Dayan";
            case "Timbales orquestales":return I18n.t("Caldero")+" "+(index+1);
            case "Shamisen":return new String[]{"Ichi no ito","Ni no ito","San no ito"}[index];
            case "Erhu":return I18n.t(index==0?"Interior":"Exterior");
        }
        if(kind(name)==Kind.ZITHER && !name.equals("Guzheng"))return I18n.t("Cuerda ")+(index+1);
        return I18n.t("Cuerda ")+(n-index);
    }
    static String category(String name){
        switch(kind(name)){
            case WIND:return "Vientos";
            case PERCUSSION:return "Percusión afinable";
            case ZITHER:return "Cítaras y steel";
            case KEYBOARD:return "Teclados y cromático";
            default:return name.equals("Batería")?"Percusión afinable":"Cuerdas";
        }
    }
    static String guidance(String name){
        if(kind(name)==Kind.WIND)return "La nota y los Hz indican el tono real. Cada objetivo muestra también la nota escrita. Sostén una nota cómoda, sin vibrato; ajusta la bomba o la unión y comprueba otros registros.";
        if(kind(name)==Kind.PERCUSSION)return name.equals("Tabla")?
            "La tónica del dayan depende de la pieza. El bayan no tiene una altura fija durante la ejecución. Estas notas son referencias editables; usa golpes abiertos y deja decaer el sonido.":
            "Las notas propuestas son referencias, no una afinación obligatoria. El tamaño, el parche y la técnica cambian la lectura. Selecciona un tambor, golpea sin apagarlo y compara también de oído; no fuerces el parche para alcanzar una nota.";
        switch(name){
            case "Sitar":return "Plantilla de siete cuerdas principales con tónica elegida. El orden y las cuerdas simpáticas dependen del instrumento, la escuela y el raga; no están incluidas. Personaliza esta referencia antes de afinar. La app utiliza temperamento igual, no shrutis.";
            case "Salterio":return "Plantilla diatónica para salterio de arco de 22 cuerdas. Otros salterios tienen distinta distribución, registro u órdenes: adapta las notas a tu instrumento.";
            case "Leona jarocha":case "Jarana jarocha":case "Quinta huapanguera":return "El temple, las octavas y los órdenes varían según la región y la construcción. Comprueba las notas de esta plantilla y guarda tu temple con nombre. No cambies de octava solo para alcanzar la referencia.";
            case "Shamisen":case "Koto":return "La altura de partida depende de la pieza y del intérprete. Estas afinaciones son ejemplos transponibles; usa Trasponer en el editor para conservar los intervalos.";
            case "Guzheng":return "Referencia pentatónica de 21 cuerdas; la cuerda 1 es la más aguda. Los puentes y las cuerdas deben corresponder al registro del instrumento. Las notas presionadas no son cuerdas adicionales.";
            case "Arpa":return "Elige el número de cuerdas y coloca todas las palancas o pedales en la posición indicada antes de afinar. Los registros varían por modelo; personaliza las notas si es necesario.";
            case "Pedal steel":return "Referencia de cuerdas abiertas, sin pedales ni palancas. El copedent y los ajustes compensados varían por intérprete; los presets usan temperamento igual.";
            case "Oud":return "Los órdenes y el bordón varían por escuela. Los presets indican cuerdas abiertas en temperamento igual; no describen los intervalos microtonales de un maqam.";
            default:return "Afina una cuerda a la vez. Los órdenes dobles o triples muestran cada cuerda por separado, incluidas las octavas. Elige una afinación compatible con el encordado y el registro de tu instrumento.";
        }
    }
}
