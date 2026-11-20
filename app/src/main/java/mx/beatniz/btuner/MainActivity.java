package mx.beatniz.btuner;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.Locale;

public final class MainActivity extends Activity implements MicInput.Listener {
    private static final int BG=0xff101915, PANEL=0xff20332a, GREEN=0xffa4f2bb,
        INK=0xfff1f6ee, MUTED=0xffb4c5b9;
    private final MicInput mic = new MicInput();
    private int family, variant, tuning, target;
    private boolean listening;
    private LinearLayout page;
    private TextView note, reading, status, guidance;
    private Button action;
    private Meter meter;
    private SharedPreferences prefs;
    private int dp(float value) { return Math.round(getResources().getDisplayMetrics().density * value); }
    private Catalog instrument() { return Catalog.ALL[family]; }
    private Catalog.Profile profile() { return instrument().profiles[tuning]; }
    private int valid(int value,int size) { return value >= 0 && value < size ? value : 0; }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("selection",MODE_PRIVATE);
        family = valid(prefs.getInt("family",0),Catalog.ALL.length);
        variant = valid(prefs.getInt("variant",0),instrument().variants.length);
        tuning = valid(prefs.getInt("tuning",0),instrument().profiles.length);
        target = valid(prefs.getInt("target",0),profile().notes.length+1);
        render();
    }
    private GradientDrawable background(int color, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color); shape.setCornerRadius(dp(radius)); return shape;
    }
    private TextView label(LinearLayout parent,String value,int sp,int color) {
        TextView text = new TextView(this);
        text.setText(value); text.setTextSize(sp); text.setTextColor(color);
        parent.addView(text); return text;
    }
    private void space(LinearLayout parent,int height) {
        parent.addView(new View(this),1,dp(height));
    }
    private Button button(LinearLayout parent,String title,int color,int ink) {
        Button button = new Button(this);
        button.setAllCaps(false); button.setText(title); button.setTextColor(ink);
        button.setBackground(background(color,12)); button.setMinHeight(dp(48));
        parent.addView(button,-1,-2); return button;
    }
    private void render() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true); scroll.setBackgroundColor(BG);
        scroll.setFitsSystemWindows(true);
        page = new LinearLayout(this); page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20),dp(20),dp(20),dp(24)); scroll.addView(page);
        setContentView(scroll);
        TextView brand = label(page,"B-Tuner",30,INK);
        brand.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        space(page,14);
        LinearLayout face = new LinearLayout(this); face.setOrientation(LinearLayout.VERTICAL);
        face.setGravity(Gravity.CENTER); face.setPadding(dp(12),dp(16),dp(12),dp(14));
        face.setBackground(background(PANEL,20)); page.addView(face,-1,-2);
        status = label(face,"",14,MUTED);
        note = label(face,"—",56,GREEN); note.setTypeface(Typeface.MONOSPACE);
        reading = label(face,"La4 = 440 Hz",15,INK);
        meter = new Meter(this); face.addView(meter,-1,dp(46));
        guidance = label(face,"",14,MUTED);
        space(page,12);
        action = button(page,"",GREEN,BG);
        action.setOnClickListener(v -> {
            if (listening) stopListening();
            else if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) startListening();
            else requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},1);
        });
        space(page,18);
        String[] families = new String[Catalog.ALL.length];
        for (int i=0;i<families.length;i++) families[i]=Catalog.ALL[i].name;
        String[] profiles = new String[instrument().profiles.length];
        for (int i=0;i<profiles.length;i++) profiles[i]=instrument().profiles[i].name;
        picker("Instrumento",families,family,i -> {family=i; variant=0; tuning=0; target=0;});
        picker("Variante",instrument().variants,variant,i -> variant=i);
        picker("Afinación",profiles,tuning,i -> {tuning=i; target=0;});
        String[] targets = new String[profile().notes.length+1];
        targets[0]="Automático";
        for (int i=1;i<targets.length;i++)
            targets[i]=position(i)+"  ·  "+Catalog.note(profile().notes[i-1]);
        picker("Objetivo",targets,target,i -> target=i);
        if (instrument().name.equals("Batería"))
            label(page,"Toca un tom a la vez. Las notas son referencias ajustables por elección de perfil. En batería electrónica, usa el altavoz del módulo.",14,MUTED);
        resetFace();
    }
    private String position(int i) {
        String name=instrument().name;
        if (name.equals("Batería")) return new String[]{"Tom de piso","Tom medio","Tom agudo"}[i-1];
        if (name.equals("Piano")) return "Tecla "+i;
        if (name.equals("Bajo sexto") || name.equals("Bajo quinto"))
            return "Par "+((i+1)/2)+" · cuerda "+((i-1)%2+1);
        if (name.equals("Mandolina")) return "Orden "+i;
        return "Cuerda "+(profile().notes.length-i+1);
    }
    interface Selection { void select(int index); }
    private void picker(String title,String[] options,int selected,Selection change) {
        label(page,title,13,MUTED);
        Button choice=button(page,options[selected]+"   ▾",PANEL,INK);
        choice.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        choice.setPadding(dp(16),0,dp(16),0);
        choice.setContentDescription(title+", "+options[selected]);
        choice.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle(title)
            .setSingleChoiceItems(options,selected,(dialog,i) -> {
                dialog.dismiss(); change.select(i);
                prefs.edit().putInt("family",family).putInt("variant",variant)
                    .putInt("tuning",tuning).putInt("target",target).apply();
                render();
            }).setNegativeButton("Cerrar",null).show());
        space(page,8);
    }
    private void resetFace() {
        action.setText(listening ? "Pausar micrófono" : "Activar micrófono");
        status.setText(listening ? "Escuchando" : "Micrófono en pausa");
        note.setText(target==0 ? "—" : Catalog.note(profile().notes[target-1]));
        reading.setText("La4 = 440 Hz"); meter.setCents(Double.NaN);
        guidance.setText(listening ? "Toca una sola nota" : "Afinador por micrófono");
    }
    private void startListening() {
        listening=true; resetFace(); mic.start(this);
    }
    private void stopListening() { mic.stop(); listening=false; resetFace(); }
    @Override public void failed() { stopListening(); status.setText("Micrófono no disponible"); }
    @Override public void pitch(double hz) {
        if (hz <= 0) { resetFace(); return; }
        double midi=69 + 12*Math.log(hz/440)/Math.log(2);
        int goal=target==0 ? Catalog.nearest(profile().notes,midi) : profile().notes[target-1];
        double cents=(midi-goal)*100;
        status.setText(target==0 ? "Objetivo automático" : "Objetivo fijo");
        note.setText(Catalog.note(goal));
        reading.setText(String.format(Locale.getDefault(),"%.1f Hz   ·   %+.0f cents",hz,cents));
        guidance.setText(Math.abs(cents)<=5 ? "Afinado" : cents<0 ? "Sube el tono ↑" : "Baja el tono ↓");
        meter.setCents(cents);
    }
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results) {
        super.onRequestPermissionsResult(code,permissions,results);
        if (code!=1) return;
        if (results.length>0 && results[0]==PackageManager.PERMISSION_GRANTED) startListening();
        else status.setText("Permite el micrófono en los ajustes de la app");
    }
    @Override protected void onStop() { stopListening(); super.onStop(); }
    @Override protected void onDestroy() { mic.close(); super.onDestroy(); }
}
