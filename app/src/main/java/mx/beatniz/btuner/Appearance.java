package mx.beatniz.btuner;

final class Appearance {
    enum Theme {
        BOSQUE("Bosque",0xff0b1511,0xff182a23,0xff22372e,0xff305344),
        GRAFITO("Grafito",0xff101115,0xff191b21,0xff282b33,0xff444954);
        final String label;
        final int background, panel, tile, border;
        Theme(String label,int background,int panel,int tile,int border) {
            this.label=label; this.background=background; this.panel=panel; this.tile=tile; this.border=border;
        }
    }
    enum Light {
        MENTA("Menta",0xff80edaa), CIELO("Cielo",0xff85dbff), LILA("Lila",0xffceafff),
        AMBAR("Ámbar",0xffffd080), ROSA("Rosa",0xffffa9c9);
        final String label; final int color;
        Light(String label,int color) { this.label=label; this.color=color; }
    }
}
