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
        final boolean literal;
        final int writtenOffset;
        Profile(String name,int... notes){
            this(name,false,notes);
        }
        Profile(String name,boolean literal,int... notes){
            this(name,literal,0,notes);
        }
        Profile(String name,boolean literal,int writtenOffset,int[] notes){
            this.name=name;this.notes=notes;this.literal=literal;
            this.writtenOffset=writtenOffset;
            letters=literal?name:displayName(name,false);
            solfege=literal?name:displayName(name,true);
        }
        private static String displayName(String text,boolean latin){
            // Only translate whole note tokens, including those followed by octave numbers.
            for(int i=0;i<12;i++){
                String source=(latin?NAMES:SOLFEGE)[i],dest=(latin?SOLFEGE:NAMES)[i];
                text=text.replaceAll("(?<![\\p{L}♯])"+source+"(?![\\p{L}♯])",dest);
            }
            return latin?text.replace("DADGAD","Re–La–Re–Sol–La–Re"):text;
        }
        String title(boolean latin){return literal?name:displayName(I18n.t(name),latin);}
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
    static final Catalog[] ALL = ExtendedCatalog.append(new Catalog[]{
        new Catalog("Guitarra", "Acústica/Eléctrica/Electroacústica",
            p("Estándar · 6 cuerdas",40,45,50,55,59,64), p("Drop D",38,45,50,55,59,64),
            p("Medio tono abajo",39,44,49,54,58,63), p("Drop C",36,43,48,53,57,62),
            p("Open G",38,43,50,55,59,62), p("DADGAD",38,45,50,55,57,62),
            p("Open D",38,45,50,54,57,62), p("Personalizada",40,45,50,55,59,64),
            p("Estándar · 7 cuerdas",35,40,45,50,55,59,64),
            p("Estándar · 12 cuerdas",40,52,45,57,50,62,55,67,59,59,64,64),
            p("Un tono abajo · 6 cuerdas",38,43,48,53,57,62),
            p("Drop A · 7 cuerdas",33,40,45,50,55,59,64),
            p("Estándar · 8 cuerdas",30,35,40,45,50,55,59,64),
            p("Drop E · 8 cuerdas",28,35,40,45,50,55,59,64),
            p("Barítona · Si",35,40,45,50,54,59),
            p("Barítona · La",33,38,43,48,52,57),
            p("Tenor · quintas",48,55,62,69),
            p("Tenor · Chicago",50,55,59,64)),
        new Catalog("Bajo","Eléctrico/Acústico/Electroacústico",
            p("Estándar · 4 cuerdas",28,33,38,43), p("Drop D",26,33,38,43),
            p("Estándar · 5 cuerdas",23,28,33,38,43), p("Estándar · 6 cuerdas",23,28,33,38,43,48),
            p("Medio tono abajo · 4 cuerdas",27,32,37,42),
            p("Drop C · 4 cuerdas",24,31,36,41),
            p("Drop A · 5 cuerdas",21,28,33,38,43)),
        new Catalog("Banjo","Acústico/Eléctrico",
            p("Sol abierto · 5 cuerdas",67,50,55,59,62), p("Doble Do · 5 cuerdas",67,48,55,60,62),
            p("Tenor · quintas",48,55,62,69), p("Tenor irlandés",43,50,57,64),
            p("Sawmill · 5 cuerdas",67,50,55,60,62),
            p("Re abierto · 5 cuerdas",66,50,54,57,62)),
        new Catalog("Batería","Acústica/Electrónica",
            p("Set · referencia grave",43,48,53,55,36), p("Set · referencia media",45,50,55,57,38)),
        new Catalog("Mandolina","Acústica/Eléctrica",p("Estándar · órdenes al unísono",55,55,62,62,69,69,76,76),
            p("Sol abierto",55,55,62,62,67,67,71,71),
            p("GDGD · órdenes al unísono",55,55,62,62,67,67,74,74)),
        new Catalog("Ukelele (ukulele)","Acústico/Electroacústico/Eléctrico",
            p("Sol agudo",67,60,64,69), p("Sol grave",55,60,64,69), p("Barítono",50,55,59,64),
            p("Slack key · Do abierto",67,60,64,67),
            p("Re · tradicional",69,62,66,71)),
        new Catalog("Violín","Acústico/Eléctrico",p("Estándar",55,62,69,76),p("Cross A",57,64,69,76),
            p("GDGD",55,62,67,74)),
        new Catalog("Violonchelo (celo / violoncelo)","Acústico/Eléctrico",p("Estándar",36,43,50,57),
            p("Scordatura · La a Sol",36,43,50,55),
            p("Medio tono abajo",35,42,49,56)),
        new Catalog("Piano","Acústico/Eléctrico/Digital",p("Temperamento igual · 88 teclas",keyboard())),
        new Catalog("Bajo sexto","Acústico/Electroacústico",p("Estándar · 6 pares",28,40,33,45,38,50,43,43,48,48,53,53),
            p("Medio tono abajo",27,39,32,44,37,49,42,42,47,47,52,52)),
        new Catalog("Tololoche","Acústico/Electroacústico",p("La–Re–Sol–Do",33,38,43,48),p("Mi–La–Re–Sol",28,33,38,43),
            p("Medio tono abajo · desde Mi–La–Re–Sol",27,32,37,42)),
        new Catalog("Requinto","Acústico/Electroacústico",p("Romántico · 6 cuerdas",45,50,55,60,64,69),
            p("Medio tono abajo",44,49,54,59,63,68)),
        new Catalog("Viola","Acústica/Eléctrica",p("Estándar",48,55,62,69),
            p("Medio tono abajo",47,54,61,68)),
        new Catalog("Contrabajo","Acústico/Eléctrico",p("Orquesta",28,33,38,43),p("Solista",30,35,40,45),
            p("Medio tono abajo",27,32,37,42)),
        new Catalog("Bajo quinto","Acústico/Electroacústico",p("Estándar · 5 pares",33,45,38,50,43,43,48,48,53,53),
            p("Medio tono abajo",32,44,37,49,42,42,47,47,52,52)),
        new Catalog("Cromático","Universal",p("Doce semitonos · A0–C8",keyboard())),
        new Catalog("Guitalele","Acústico/Electroacústico",p("Estándar en La",45,50,55,60,64,69),
            p("Medio tono abajo",44,49,54,59,63,68)),
        new Catalog("Charango","Acústico/Electroacústico",p("Temple natural · 5 pares",67,67,72,72,64,76,69,69,76,76),
            p("Medio tono abajo",66,66,71,71,63,75,68,68,75,75)),
        new Catalog("Cuatro venezolano","Acústico/Electroacústico",p("Tradicional · Si reentrante",57,62,66,59),
            p("Medio tono abajo",56,61,65,58)),
        new Catalog("Arpa","Diatónica/Palancas/Pedales",p("Do mayor · 26 cuerdas (C3–G6)",
            48,50,52,53,55,57,59,60,62,64,65,67,69,71,72,74,76,77,79,81,83,84,86,88,89,91),
            p("Sol mayor · 26 cuerdas",48,50,52,54,55,57,59,60,62,64,66,67,69,71,72,74,76,78,79,81,83,84,86,88,90,91),
            p("Do mayor · 22 cuerdas",ExtendedCatalog.scale(48,22,0,2,4,5,7,9,11)),
            p("Do mayor · 34 cuerdas",ExtendedCatalog.scale(36,34,0,2,4,5,7,9,11)),
            p("Do mayor · 36 cuerdas",ExtendedCatalog.scale(36,36,0,2,4,5,7,9,11)),
            p("Pedales naturales · 47 cuerdas",ExtendedCatalog.scale(24,47,0,2,4,5,7,9,11)),
            p("Pedales bemoles · 47 cuerdas",ExtendedCatalog.scale(23,47,0,2,4,5,7,9,11)))
    });
    static int nearest(int[] notes, double midi) {
        int best = notes[0];
        for (int note : notes) if (Math.abs(note-midi) < Math.abs(best-midi)) best = note;
        return best;
    }
}
