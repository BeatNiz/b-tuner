package mx.beatniz.btuner;

/** Surface palettes and two tones per light. Stored enum names are stable preference keys. */
final class Appearance {
    enum Theme {
        BOSQUE("Bosque",0xff0b1511,0xff182a23,0xff22372e,0xff476352,
            0xffedf4ee,0xfffbfffb,0xffe1ece3,0xff8ca897),
        GRAFITO("Grafito",0xff101115,0xff191b21,0xff282b33,0xff575a62,
            0xfff0f1f5,0xfffdfdff,0xffe5e7ed,0xff999eaa),
        ASTRO_SKULL("Astro Skull",0xff0c0a1a,0xff1b162e,0xff2c2441,0xff655778,
            0xffece8f5,0xfffcf9ff,0xffe9e0f2,0xff9d89ae),
        EL_CENTAURO("El Centauro",0xff120e10,0xff24191d,0xff37272b,0xff795b56,
            0xfff2e9df,0xfffffaf4,0xffeee1d6,0xffab8e7f),
        EL_BOHEMIO("El Bohemio",0xff070e28,0xff101e48,0xff172e62,0xff4269c6,
            0xffedf3ff,0xffffffff,0xffe4edff,0xff92afe6),
        CENTAUROS_Y_CAUDILLOS("Centauros y Caudillos",0xff0b1717,0xff152a2a,0xff203b39,0xff688884,
            0xfff1e7d4,0xfffff8e9,0xffe9dfca,0xffa49177),
        LOCOMOTION_LADTH("Locomotion - LADTH",0xff161615,0xff232321,0xff30302e,0xff66645d,
            0xfff3f1e9,0xfffffef9,0xffe8e6dd,0xff9d9a8d);
        final String label;
        final int background,panel,tile,border;
        final int dayBackground,dayPanel,dayTile,dayBorder;
        Theme(String label,int background,int panel,int tile,int border,
              int dayBackground,int dayPanel,int dayTile,int dayBorder){
            this.dayBackground=dayBackground;this.dayPanel=dayPanel;this.dayTile=dayTile;this.dayBorder=dayBorder;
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
    final boolean day;
    Appearance(Theme theme,Light light,boolean day,boolean deep){
        this.day=day;
        boolean astro=theme==Theme.ASTRO_SKULL;
        background=day?theme.dayBackground:theme.background;
        panel=day?theme.dayPanel:theme.panel;
        tile=day?theme.dayTile:theme.tile;
        border=day?theme.dayBorder:theme.border;
        if(theme==Theme.LOCOMOTION_LADTH){
            ink=day?0xff242320:0xfff8f6ee;
            muted=day?0xff55534b:0xffc9c7bd;
        }else if(theme==Theme.CENTAUROS_Y_CAUDILLOS){
            ink=day?0xff192d2b:0xfffff1d1;
            muted=day?0xff4a5954:0xffc4cec0;
        }else if(theme==Theme.EL_BOHEMIO){
            ink=day?0xff0c2053:0xffffffff;
            muted=day?0xff415375:0xffc3d4fa;
        }else if(theme==Theme.EL_CENTAURO){
            ink=day?0xff2b171a:0xfffff3e4;
            muted=day?0xff654b49:0xffd5bdb1;
        }else{
            ink=astro?(day?0xff211830:0xfff7f0ff):(day?0xff15231c:0xfff1f5f2);
            muted=astro?(day?0xff56475f:0xffc4b8d0):(day?0xff44584c:0xffb6c5bc);
        }
        fill=deep?light.deep:light.bright;
        onFill=contrast(fill,0xff000000)>contrast(fill,0xffffffff)?0xff000000:0xffffffff;
        int tint=fill;
        while(contrast(tint,tile)<4.6 || contrast(tint,panel)<4.6)
            tint=blend(tint,day?0xff000000:0xffffffff);
        accent=tint;
        good=day?0xff14663e:0xff80edaa; warn=day?0xff845000:0xffffc878;
        bad=day?0xffa22b30:0xffff9691;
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
