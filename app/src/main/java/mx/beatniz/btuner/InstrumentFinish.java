package mx.beatniz.btuner;

/** Physical finish colours, independent of the user's signal/light colour. */
final class InstrumentFinish {
    static boolean enabled(Appearance.Theme theme){
        return theme!=Appearance.Theme.EL_BOHEMIO && theme!=Appearance.Theme.PUEBLA && theme!=Appearance.Theme.DALLAS;
    }
    static int wood(Appearance.Theme theme){
        switch(theme){
            case BOSQUE:return 0xff72543a; // oiled walnut
            case GRAFITO:return 0xff3e454d; // graphite satin
            case ASTRO_SKULL:return 0xff24282d; // blackened ash
            case EL_CENTAURO:return 0xff65332d; // oxblood lacquer
            case CENTAUROS_Y_CAUDILLOS:return 0xff856348; // aged saddle brown
            case LOCOMOTION_LADTH:return 0xff56412d; // smoked bronze
            case PINK_FLOYD:return 0xff253b3f; // petrol lacquer
            case CRUZ_AZUL:return 0xff193d76; // cobalt lacquer
            case ALBEDO:return 0xff302c37; // ebony violet
            default:return 0xff68503a;
        }
    }
    static int metal(Appearance.Theme theme){
        switch(theme){
            case BOSQUE:case CENTAUROS_Y_CAUDILLOS:case LOCOMOTION_LADTH:case ALBEDO:return 0xffb79b64;
            case EL_CENTAURO:return 0xffb6846a;
            default:return 0xffaeb9c2;
        }
    }
}
