package mx.beatniz.btuner;

/** Surface palettes and two tones per light. Stored enum names are stable preference keys. */
final class Appearance {
    enum Theme {
        BOSQUE("Bosque",R.drawable.brand_bosque,DialArtwork.PINES,0,R.mipmap.launcher_bosque,R.style.Launch_bosque,R.style.Launch_bosque_day,
            R.drawable.bosque_favorite,R.drawable.bosque_tone,R.drawable.bosque_controls,
            0xff0b1511,0xff182a23,0xff22372e,0xff476352,
            0xffedf4ee,0xfffbfffb,0xffe1ece3,0xff8ca897),
        GRAFITO("Grafito",R.drawable.brand_grafito,DialArtwork.FORK,0,R.mipmap.launcher_grafito,R.style.Launch_grafito,R.style.Launch_grafito_day,
            R.drawable.grafito_favorite,R.drawable.grafito_tone,R.drawable.grafito_controls,
            0xff101115,0xff191b21,0xff282b33,0xff575a62,
            0xfff0f1f5,0xfffdfdff,0xffe5e7ed,0xff999eaa),
        ASTRO_SKULL("Astro Skull",R.drawable.brand_astro_skull,DialArtwork.HELMET,0,R.mipmap.launcher_astro_skull,R.style.Launch_astro_skull,R.style.Launch_astro_skull_day,
            R.drawable.astro_star,R.drawable.astro_reference,R.drawable.astro_settings,
            0xff090a0b,0xff151719,0xff212427,0xff555a5e,
            0xffe1e2df,0xfff2f2ee,0xffe0e2df,0xff858b8b),
        EL_CENTAURO("El Centauro",R.drawable.brand_el_centauro,DialArtwork.HORNS,R.drawable.watermark_centauro,R.mipmap.launcher_el_centauro,R.style.Launch_el_centauro,R.style.Launch_el_centauro_day,
            R.drawable.centauro_star,R.drawable.centauro_reference,R.drawable.centauro_settings,
            0xff120e10,0xff24191d,0xff37272b,0xff795b56,
            0xfff2e9df,0xfffffaf4,0xffeee1d6,0xffab8e7f),
        EL_BOHEMIO("BLSC",R.drawable.brand_el_bohemio,DialArtwork.PORCELAIN,R.drawable.watermark_blsc,R.mipmap.launcher_el_bohemio,R.style.Launch_el_bohemio,R.style.Launch_el_bohemio_day,
            R.drawable.bohemio_heart,R.drawable.bohemio_reference,R.drawable.bohemio_settings,
            0xff070e28,0xff101e48,0xff172e62,0xff4269c6,
            0xffedf3ff,0xffffffff,0xffe4edff,0xff92afe6),
        CENTAUROS_Y_CAUDILLOS("CyC",R.drawable.brand_centauros_y_caudillos,DialArtwork.DESERT,R.drawable.watermark_cyc,R.mipmap.launcher_centauros_y_caudillos,R.style.Launch_centauros_y_caudillos,R.style.Launch_centauros_y_caudillos_day,
            R.drawable.cyc_favorite,R.drawable.cyc_tone,R.drawable.cyc_controls,
            0xff101820,0xff1b2938,0xff283a4e,0xff627589,
            0xffedf1f4,0xfffafbfc,0xffe0e7ee,0xff899bad),
        LOCOMOTION_LADTH("LLADTH",R.drawable.brand_locomotion_ladth,DialArtwork.DRAGON,0,R.mipmap.launcher_locomotion_ladth,R.style.Launch_locomotion_ladth,R.style.Launch_locomotion_ladth_day,
            R.drawable.ladth_favorite,R.drawable.ladth_tone,R.drawable.ladth_controls,
            0xff161615,0xff232321,0xff30302e,0xff66645d,
            0xfff3f1e9,0xfffffef9,0xffe8e6dd,0xff9d9a8d),
        DALLAS("Dallas",R.drawable.brand_dallas,DialArtwork.STAR,0,R.mipmap.launcher_dallas,R.style.Launch_dallas,R.style.Launch_dallas_day,
            R.drawable.dallas_favorite,R.drawable.dallas_reference,R.drawable.dallas_controls,
            0xff081626,0xff10253c,0xff19344e,0xff5e7892,
            0xffe7ecf1,0xfffcfdff,0xffdce5ed,0xff869cb0),
        PINK_FLOYD("Pink Floyd",R.drawable.brand_pink_floyd,DialArtwork.PRISM,0,R.mipmap.launcher_pink_floyd,R.style.Launch_pink_floyd,R.style.Launch_pink_floyd_day,
            R.drawable.prism_favorite,R.drawable.prism_reference,R.drawable.prism_controls,
            0xff0b1011,0xff151e20,0xff243034,0xff606d6c,
            0xffeee9dc,0xfffbf7eb,0xffe8e4d7,0xff928b7b),
        PUEBLA("Puebla FC",R.drawable.brand_puebla,DialArtwork.FRANJA,0,R.mipmap.launcher_puebla,R.style.Launch_puebla,R.style.Launch_puebla_day,
            R.drawable.puebla_favorite,R.drawable.puebla_reference,R.drawable.puebla_controls,
            0xff091d30,0xff102e48,0xff19435e,0xff5287a4,
            0xffe7f0f6,0xfffafcfe,0xffdfedf5,0xff7396ab),
        CRUZ_AZUL("Cruz Azul FC",R.drawable.brand_cruz_azul,DialArtwork.CEMENTO,0,R.mipmap.launcher_cruz_azul,R.style.Launch_cruz_azul,R.style.Launch_cruz_azul_day,
            R.drawable.cruz_azul_favorite,R.drawable.cruz_azul_reference,R.drawable.cruz_azul_controls,
            0xff07152e,0xff10274a,0xff19395f,0xff7195bd,
            0xffeaf0f8,0xfffafcff,0xffe0e9f5,0xff7291b4),
        ALBEDO("Albedo",R.drawable.brand_albedo,DialArtwork.RAVEN,0,R.mipmap.launcher_albedo,R.style.Launch_albedo,R.style.Launch_albedo_day,
            R.drawable.albedo_favorite,R.drawable.albedo_reference,R.drawable.albedo_controls,
            0xff101013,0xff1d1c20,0xff2b292e,0xff8e7954,
            0xffeee9df,0xfffffbf2,0xffe7dfcf,0xff9b855c);
        final String label;
        final DialArtwork dial;
        final int pickArt, watermark, emblem, launchStyle, dayLaunchStyle;
        final int favoriteIcon, toneIcon, settingsIcon;
        final int background,panel,tile,border;
        final int dayBackground,dayPanel,dayTile,dayBorder;
        Theme(String label,int pickArt,DialArtwork dial,int watermark,int emblem,int launchStyle,int dayLaunchStyle,
              int favoriteIcon,int toneIcon,int settingsIcon,int background,int panel,int tile,int border,
              int dayBackground,int dayPanel,int dayTile,int dayBorder){
            this.favoriteIcon=favoriteIcon;this.toneIcon=toneIcon;this.settingsIcon=settingsIcon;
            this.launchStyle=launchStyle;this.dayLaunchStyle=dayLaunchStyle;
            this.dial=dial;this.watermark=watermark;this.pickArt=pickArt;this.emblem=emblem;this.dayBackground=dayBackground;this.dayPanel=dayPanel;this.dayTile=dayTile;this.dayBorder=dayBorder;
            this.label=label;this.background=background;this.panel=panel;this.tile=tile;this.border=border;
        }
    }
    enum Light {
        MENTA("Menta",0xff80edaa,0xff147247), CIELO("Cielo",0xff85dbff,0xff17668e),
        LILA("Lila",0xffceafff,0xff7045a0), AMBAR("Ámbar",0xffffd080,0xff955900),
        ROSA("Rosa",0xffffa9c9,0xffa03669), ROJO("Rojo",0xffff9c99,0xffac3137),
        NARANJA("Naranja",0xffffaf79,0xffa04812), AMARILLO("Amarillo",0xffffe775,0xff826600),
        VERDE("Verde",0xffa2ed78,0xff467421), CIAN("Cian",0xff71ece8,0xff007570),
        AZUL("Azul",0xff9bbdff,0xff325eaf), VIOLETA("Violeta",0xffc1a1ff,0xff6635a2),
        MAGENTA("Magenta",0xffff9be3,0xff9b277e), MARRON("Marrón",0xffd7b399,0xff674632),
        BLANCO("Blanco",0xffffffff,0xffc9cacc), GRIS("Gris",0xffb4bac2,0xff535b65),
        NEGRO("Negro",0xff53565c,0xff17191d), AZUL_ELECTRICO("Azul eléctrico",0xff2455ff,0xff123bc2),
        LIMA("Lima",0xffcfff43,0xff647e12);
        final String label;final int bright,deep;
        Light(String label,int bright,int deep){this.label=label;this.bright=bright;this.deep=deep;}
    }

    final int background,panel,tile,border,ink,muted,fill,onFill,accent,good,warn,bad;
    final int lampColor;
    final float lampPower;
    final boolean day,bosque;
    final Theme theme;
    Appearance(Theme theme,Light light,boolean day,boolean deep){
        this.day=day;this.theme=theme;
        bosque=theme==Theme.BOSQUE;
        boolean astro=theme==Theme.ASTRO_SKULL;
        background=day?theme.dayBackground:theme.background;
        panel=day?theme.dayPanel:theme.panel;
        tile=day?theme.dayTile:theme.tile;
        border=day?theme.dayBorder:theme.border;
        if(theme==Theme.ALBEDO){
            ink=day?0xff29241e:0xfff4eddf;
            muted=day?0xff655747:0xffc9bda6;
        }else if(theme==Theme.PINK_FLOYD){
            ink=day?0xff252921:0xfff6f2de;
            muted=day?0xff51574f:0xffbdc8c1;
        }else if(theme==Theme.DALLAS || theme==Theme.PUEBLA || theme==Theme.CRUZ_AZUL){
            ink=day?0xff09223a:0xfff4f7fa;
            muted=day?0xff3e5267:0xffc1cedb;
        }else if(theme==Theme.LOCOMOTION_LADTH){
            ink=day?0xff242320:0xfff8f6ee;
            muted=day?0xff55534b:0xffc9c7bd;
        }else if(theme==Theme.CENTAUROS_Y_CAUDILLOS){
            ink=day?0xff17232e:0xfff6f7f8;
            muted=day?0xff45576b:0xffc5d0de;
        }else if(theme==Theme.EL_BOHEMIO){
            ink=day?0xff0c2053:0xffffffff;
            muted=day?0xff415375:0xffc3d4fa;
        }else if(theme==Theme.EL_CENTAURO){
            ink=day?0xff2b171a:0xfffff3e4;
            muted=day?0xff654b49:0xffd5bdb1;
        }else{
            ink=astro?(day?0xff181b1d:0xffedece6):(day?0xff15231c:0xfff1f5f2);
            muted=astro?(day?0xff4c5356:0xffb4b8b9):(day?0xff44584c:0xffb6c5bc);
        }
        int selectedLight=deep?light.deep:light.bright;
        // The emitter uses the chosen hue independently of the contrast-adjusted text ink.
        lampColor=mix(selectedLight,light.bright,deep?.46:0);
        lampPower=(astro?.63f:1f)*(day?.78f:1f)*(deep?.76f:1f);
        fill=(astro || theme==Theme.PINK_FLOYD || theme==Theme.ALBEDO)?mix(day?0xff202427:0xff3d4246,selectedLight,.14):selectedLight;
        onFill=contrast(fill,0xff000000)>contrast(fill,0xffffffff)?0xff000000:0xffffffff;
        int tint=selectedLight;
        while(contrast(tint,tile)<4.6 || contrast(tint,panel)<4.6)
            tint=blend(tint,day?0xff000000:0xffffffff);
        accent=tint;
        good=day?0xff14663e:0xff80edaa; warn=day?0xff845000:0xffffc878;
        bad=day?0xffa22b30:0xffff9691;
    }
    int needleColor(double cents,int tolerance){
        double distance=Math.abs(cents);
        int near=mix(good,accent,.55);
        if(distance<=tolerance)return mix(accent,near,distance/tolerance);
        if(distance<25)return mix(near,warn,(distance-tolerance)/(25-tolerance));
        return mix(warn,bad,Math.min(1,(distance-25)/25));
    }
    static int mix(int from,int to,double amount){
        double weight=amount*amount*(3-2*amount);
        int result=0xff000000;
        for(int shift=0;shift<=16;shift+=8){
            int a=(from>>shift)&255,b=(to>>shift)&255;
            result|=(int)Math.round(a+(b-a)*weight)<<shift;
        }
        return result;
    }
    int signal(double cents,int tolerance){
        return Math.abs(cents)<=tolerance?good:Math.abs(cents)<=25?warn:bad;
    }
    static double contrast(int a,int b){
        double x=luma(a),y=luma(b);
        return (Math.max(x,y)+0.05)/(Math.min(x,y)+0.05);
    }
    private static double luma(int color){
        return .2126*linear(color>>16)+.7152*linear(color>>8)+.0722*linear(color);
    }
    private static double linear(int component){
        double v=(component&255)/255.0;
        return v<=.04045?v/12.92:Math.pow((v+.055)/1.055,2.4);
    }
    private static int blend(int color,int endpoint){
        int out=0xff000000;
        for(int shift=0;shift<=16;shift+=8){
            int a=(color>>shift)&255,b=(endpoint>>shift)&255;
            out|=Math.round(.85f*a+.15f*b)<<shift;
        }
        return out;
    }
}
