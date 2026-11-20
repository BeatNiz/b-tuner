package mx.beatniz.btuner;

final class Catalog {
    static final String[] NAMES = {"C","C♯","D","D♯","E","F","F♯","G","G♯","A","A♯","B"};
    static final String[] SOLFEGE={"Do","Do♯","Re","Re♯","Mi","Fa","Fa♯","Sol","Sol♯","La","La♯","Si"};
    static String note(int midi){return note(midi,false);}
    static String note(int midi,boolean latin){return (latin?SOLFEGE:NAMES)[midi%12]+(midi/12-1);}

    static final class Profile {
        final String name;
        final int[] notes;
        final String letters,solfege;
        Profile(String name,int... notes){
            this.name=name;this.notes=notes;
            letters=displayName(name,false);
            solfege=displayName(name,true);
        }
        private static String displayName(String text,boolean latin){
            // Only translate whole note tokens, including those followed by octave numbers.
            for(int i=0;i<12;i++){
                String source=(latin?NAMES:SOLFEGE)[i],dest=(latin?SOLFEGE:NAMES)[i];
                text=text.replaceAll("(?<![\\p{L}♯])"+source+"(?![\\p{L}♯])",dest);
            }
            return latin?text.replace("DADGAD","Re–La–Re–Sol–La–Re"):text;
        }
        String title(boolean latin){return latin?solfege:letters;}
    }
    final String name;
    final String[] variants;
    final Profile[] profiles;
    Catalog(String name, String variants, Profile... profiles) {
        this.name = name;
        this.variants = variants.split("/");
        this.profiles = profiles;
    }
    static Profile p(String name, int... notes) { return new Profile(name, notes); }
    static int[] keyboard() {
        int[] notes = new int[88];
        for (int i = 0; i < notes.length; i++) notes[i] = 21 + i;
        return notes;
    }
    static final Catalog[] ALL = {
        new Catalog("Guitarra", "Acústica/Eléctrica/Electroacústica",
            p("Estándar · 6 cuerdas",40,45,50,55,59,64), p("Drop D",38,45,50,55,59,64),
            p("Medio tono abajo",39,44,49,54,58,63), p("Drop C",36,43,48,53,57,62),
            p("Open G",38,43,50,55,59,62), p("DADGAD",38,45,50,55,57,62),
            p("Open D",38,45,50,54,57,62), p("Personalizada",40,45,50,55,59,64),
            p("Estándar · 7 cuerdas",35,40,45,50,55,59,64),
            p("Estándar · 12 cuerdas",40,52,45,57,50,62,55,67,59,59,64,64)),
        new Catalog("Bajo","Eléctrico/Acústico/Electroacústico",
            p("Estándar · 4 cuerdas",28,33,38,43), p("Drop D",26,33,38,43),
            p("Estándar · 5 cuerdas",23,28,33,38,43), p("Estándar · 6 cuerdas",23,28,33,38,43,48)),
        new Catalog("Banjo","Acústico/Eléctrico",
            p("Sol abierto · 5 cuerdas",67,50,55,59,62), p("Doble Do · 5 cuerdas",67,48,55,60,62),
            p("Tenor · quintas",48,55,62,69), p("Tenor irlandés",43,50,57,64)),
        new Catalog("Batería","Acústica/Electrónica",
            p("Toms · referencia grave",43,48,53), p("Toms · referencia media",45,50,55)),
        new Catalog("Mandolina","Acústica/Eléctrica",p("Estándar · órdenes al unísono",55,55,62,62,69,69,76,76),
            p("Sol abierto",55,55,62,62,67,67,71,71)),
        new Catalog("Ukelele (ukulele)","Acústico/Electroacústico/Eléctrico",
            p("Sol agudo",67,60,64,69), p("Sol grave",55,60,64,69), p("Barítono",50,55,59,64)),
        new Catalog("Violín","Acústico/Eléctrico",p("Estándar",55,62,69,76),p("Cross A",57,64,69,76)),
        new Catalog("Violonchelo (celo / violoncelo)","Acústico/Eléctrico",p("Estándar",36,43,50,57),
            p("Scordatura · La a Sol",36,43,50,55)),
        new Catalog("Piano","Acústico/Eléctrico/Digital",p("Temperamento igual · 88 teclas",keyboard())),
        new Catalog("Bajo sexto","Acústico/Electroacústico",p("Estándar · 6 pares",28,40,33,45,38,50,43,43,48,48,53,53)),
        new Catalog("Tololoche","Acústico/Electroacústico",p("La–Re–Sol–Do",33,38,43,48),p("Mi–La–Re–Sol",28,33,38,43)),
        new Catalog("Requinto","Acústico/Electroacústico",p("Romántico · 6 cuerdas",45,50,55,60,64,69)),
        new Catalog("Viola","Acústica/Eléctrica",p("Estándar",48,55,62,69)),
        new Catalog("Contrabajo","Acústico/Eléctrico",p("Orquesta",28,33,38,43),p("Solista",30,35,40,45)),
        new Catalog("Bajo quinto","Acústico/Electroacústico",p("Estándar · 5 pares",33,45,38,50,43,43,48,48,53,53)),
        new Catalog("Cromático","Universal",p("Doce semitonos · A0–C8",keyboard())),
        new Catalog("Guitalele","Acústico/Electroacústico",p("Estándar en La",45,50,55,60,64,69)),
        new Catalog("Charango","Acústico/Electroacústico",p("Temple natural · 5 pares",67,67,72,72,64,76,69,69,76,76)),
        new Catalog("Cuatro venezolano","Acústico/Electroacústico",p("Tradicional · Si reentrante",57,62,66,59)),
        new Catalog("Arpa","Diatónica",p("Do mayor · 26 cuerdas (C3–G6)",
            48,50,52,53,55,57,59,60,62,64,65,67,69,71,72,74,76,77,79,81,83,84,86,88,89,91))
    };
    static int nearest(int[] notes, double midi) {
        int best = notes[0];
        for (int note : notes) if (Math.abs(note-midi) < Math.abs(best-midi)) best = note;
        return best;
    }
}
