package mx.beatniz.btuner;

import static mx.beatniz.btuner.Catalog.p;

/** Append-only factory profiles. MIDI values are always sounding pitches (C4 = 60). */
final class ExtendedCatalog {
    static int[] scale(int first,int count,int... steps){
        int[] notes=new int[count];
        for(int i=0;i<count;i++)notes[i]=first+12*(i/steps.length)+steps[i%steps.length];
        return notes;
    }
    static int[] range(int first,int last){int[] n=new int[last-first+1];for(int i=0;i<n.length;i++)n[i]=first+i;return n;}
    static Catalog.Profile wind(String name,int offset,int... written){
        int[] sounding=written.clone();for(int i=0;i<sounding.length;i++)sounding[i]-=offset;
        return new Catalog.Profile(name,false,offset,sounding);
    }
    static Catalog[] append(Catalog[] old){
        Catalog[] extra={
            new Catalog("Vihuela mexicana","Acústica/Electroacústica",p("Mariachi · reentrante",57,62,67,59,64)),
            new Catalog("Guitarrón mexicano","Acústico/Electroacústico",p("Mariachi · La reentrante",33,38,43,48,52,45)),
            new Catalog("Jarana jarocha","Acústica/Electroacústica",p("Por cuatro · 8 cuerdas",55,60,60,64,64,69,69,67),p("Por menor antiguo · 8 cuerdas",55,60,60,64,64,69,69,64)),
            new Catalog("Jarana huasteca","Acústica/Electroacústica",p("Tradicional · 5 cuerdas",55,59,62,66,69)),
            new Catalog("Quinta huapanguera","Acústica/Electroacústica",p("Sol · 8 cuerdas / 5 órdenes",43,43,50,50,55,55,59,64),p("Sol · 5 cuerdas",43,50,55,59,64)),
            new Catalog("Leona jarocha","Acústica/Electroacústica",p("Referencia en Do · 4 cuerdas",36,38,43,48)),
            new Catalog("Tres cubano","Acústico/Electroacústico",p("Do · 3 órdenes",55,67,60,60,64,64),p("Re · 3 órdenes",57,69,62,62,66,66)),
            new Catalog("Cuatro puertorriqueño","Acústico/Electroacústico",p("Si–Mi–La–Re–Sol · 5 órdenes",47,59,52,64,57,57,62,62,67,67)),
            new Catalog("Tiple colombiano","Acústico/Electroacústico",p("Re–Sol–Si–Mi · 4 órdenes triples",62,50,62,67,55,67,71,59,71,64,64,64),p("Do–Fa–La–Re · 4 órdenes triples",60,48,60,65,53,65,69,57,69,62,62,62)),
            new Catalog("Bandola llanera","Acústica/Electroacústica",p("La–Re–La–Mi · 4 cuerdas",45,50,57,64)),
            new Catalog("Cavaquinho","Acústico/Electroacústico",p("Brasil · Re–Sol–Si–Re",62,67,71,74),p("Portugal · Re–Sol–Si–Mi",62,67,71,76)),
            new Catalog("Ronroco","Acústico/Electroacústico",p("Argentina · 5 órdenes",62,62,67,67,59,71,64,64,71,71),p("Bolivia · 5 órdenes",55,67,48,60,64,64,69,69,64,64)),
            new Catalog("Mandola","Acústica/Eléctrica",p("Do–Sol–Re–La · 4 pares",48,48,55,55,62,62,69,69)),
            new Catalog("Mandolina octavada","Acústica/Eléctrica",p("Sol–Re–La–Mi · 4 pares",43,43,50,50,57,57,64,64)),
            new Catalog("Mandocello","Acústico/Eléctrico",p("Do–Sol–Re–La · 4 pares",36,36,43,43,50,50,57,57)),
            new Catalog("Bouzouki","Acústico/Electroacústico",p("Irlandés · GDAD al unísono",43,43,50,50,57,57,62,62),p("Irlandés · GDAE al unísono",43,43,50,50,57,57,64,64),p("Griego · 4 órdenes",48,60,53,65,57,57,62,62),p("Griego · 3 órdenes",50,62,57,57,62,62)),
            new Catalog("Laúd","Acústico/Electroacústico",p("Español · 6 órdenes",44,44,49,49,54,54,59,59,64,64,69,69),p("Renacentista · Sol / 6 órdenes",43,55,48,60,53,53,57,57,62,62,67)),
            new Catalog("Oud","Acústico/Electroacústico",p("Árabe · Do / 11 cuerdas",36,41,41,45,45,50,50,55,55,60,60),p("Turco · 11 cuerdas",37,42,42,47,47,52,52,57,57,62,62)),
            new Catalog("Balalaika","Acústica/Electroacústica",p("Prima · Mi–Mi–La",64,64,69),p("Popular · Sol–Si–Re",55,59,62)),
            new Catalog("Dulcémele de montaña","Acústico/Electroacústico",p("Re mixolidio · 3 cuerdas",50,57,62),p("Re jónico · 3 cuerdas",50,57,57),p("Re mixolidio · melodía doble",50,57,62,62)),
            new Catalog("Salterio","Arco/Pulsado",p("Referencia diatónica · Do / 22 cuerdas",scale(60,22,0,2,4,5,7,9,11))),
            new Catalog("Sitar","Acústico/Electroacústico",p("Referencia Do · 7 principales",53,48,43,36,55,60,72),p("Referencia Do♯ · 7 principales",54,49,44,37,56,61,73)),
            new Catalog("Shamisen","Acústico/Electroacústico",p("Hon chōshi · base Do",48,53,60),p("Ni agari · base Do",48,55,60),p("San sagari · base Do",48,53,58)),
            new Catalog("Koto","Acústico/Electroacústico",p("Hira jōshi · base Re",50,55,57,58,62,63,67,69,70,74,75,79,81)),
            new Catalog("Guzheng","Acústico/Electroacústico",p("Re pentatónica · 21 cuerdas",scale(38,21,0,2,4,7,9)),p("Sol pentatónica · 21 cuerdas",scale(38,21,0,2,5,7,9))),
            new Catalog("Erhu","Acústico/Eléctrico",p("Re–La · 2 cuerdas",62,69)),
            new Catalog("Timbales orquestales","Acústicos",p("Referencia · 4 calderos",41,46,50,55),p("Referencia · 2 calderos",41,48)),
            new Catalog("Congas","Acústicas",p("Referencia · tumba / conga / quinto",48,52,55),p("Referencia · conga / quinto",48,53)),
            new Catalog("Bongós","Acústicos",p("Referencia · hembra / macho",65,72)),
            new Catalog("Timbales latinos","Acústicos",p("Referencia · hembra / macho",60,65)),
            new Catalog("Tabla","Acústica",p("Referencia · bayan / dayan en Do",48,60),p("Referencia · bayan / dayan en Re",50,62)),
            new Catalog("Flauta traversa","Acústica",wind("Do · notas largas",0,60,67,69,72,79),wind("Do · registro cromático",0,range(60,96))),
            new Catalog("Clarinete","Acústico",wind("Si♭ · notas largas",2,60,67,72,76),wind("La · notas largas",3,60,67,72,76),wind("Mi♭ · notas largas",-3,60,67,72,76),wind("Si♭ · registro cromático",2,range(52,84)),wind("La · registro cromático",3,range(52,84)),wind("Mi♭ · registro cromático",-3,range(52,84))),
            new Catalog("Saxofón","Acústico",wind("Alto · Mi♭",9,60,67,72,79),wind("Tenor · Si♭",14,60,67,72,79),wind("Soprano · Si♭",2,60,67,72,79),wind("Barítono · Mi♭",21,60,67,72,79),wind("Alto · registro cromático",9,range(58,90)),wind("Tenor · registro cromático",14,range(58,90)),wind("Soprano · registro cromático",2,range(58,90)),wind("Barítono · registro cromático",21,range(57,90))),
            new Catalog("Trompeta","Acústica",wind("Si♭ · notas largas",2,60,67,72,76),wind("Do · notas largas",0,60,67,72,76),wind("Si♭ · registro cromático",2,range(54,84)),wind("Do · registro cromático",0,range(54,84))),
            new Catalog("Trombón","Tenor/Bajo",wind("Tono real · notas largas",0,34,41,46,53,58),wind("Tono real · registro cromático",0,range(40,70))),
            new Catalog("Corno","Acústico",wind("Fa · notas largas",7,48,55,60,67),wind("Fa · registro cromático",7,range(48,77))),
            new Catalog("Bombardino","Acústico",wind("Clave de fa · tono real",0,34,41,46,53,58),wind("Clave de sol · Si♭",14,48,55,60,67,72),wind("Tono real · registro cromático",0,range(40,70)),wind("Si♭ · registro cromático",14,range(54,84))),
            new Catalog("Tuba","Acústica",wind("Tono real · Si♭",0,34,41,46,53),wind("Tono real · Do",0,36,43,48,55),wind("Tono real · Mi♭",0,39,46,51,58),wind("Tono real · Fa",0,41,48,53,60),wind("Tono real · registro cromático",0,range(29,65))),
            new Catalog("Lap steel","Eléctrica",p("Do6 · 6 cuerdas",48,52,55,57,60,64),p("Sol abierto · 6 cuerdas",43,47,50,55,59,62),p("Mi abierto · 6 cuerdas",40,47,52,56,59,64)),
            new Catalog("Pedal steel","Eléctrica",p("Mi9 · 10 cuerdas / pedales libres",47,50,52,54,56,59,64,68,63,66),p("Do6 · 10 cuerdas / pedales libres",36,41,45,48,52,55,57,60,64,67))
        };
        Catalog[] all=java.util.Arrays.copyOf(old,old.length+extra.length);
        System.arraycopy(extra,0,all,old.length,extra.length);return all;
    }
}
