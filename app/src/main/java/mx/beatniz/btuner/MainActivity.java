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
    private static final int INK=0xffeff6f1, MUTED=0xffb5c9bf;
    private Appearance.Theme theme;
    private Appearance.Light light;
    private int BG,PANEL,GREEN, reference,tolerance,sensitivity,smoothing;
    private boolean expanded,vibrate,referenceSound,locked;
    private double filtered=Double.NaN;
    private int lastGoal=-1, highlighted=-2;
    private LinearLayout stringRow;
    private TextView level, detail;
    private android.media.AudioTrack tone;
    private long toneEnds;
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
        theme=Appearance.Theme.valueOf(prefs.getString("theme","BOSQUE"));
        light=Appearance.Light.valueOf(prefs.getString("light","MENTA"));
        reference=prefs.getInt("reference",440); tolerance=prefs.getInt("tolerance",5);
        sensitivity=prefs.getInt("sensitivity",75); smoothing=prefs.getInt("smoothing",40);
        expanded=prefs.getBoolean("expanded",true); vibrate=prefs.getBoolean("vibrate",false);
        referenceSound=prefs.getBoolean("sound",false);
        render();
    }
    private GradientDrawable background(int color, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color); if(color!=GREEN) shape.setStroke(dp(1),theme.border); shape.setCornerRadius(dp(radius)); return shape;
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
        BG=theme.background; PANEL=theme.panel; GREEN=light.color;
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG); scroll.setFitsSystemWindows(true);
        page=column(); pad(page,12,8); scroll.addView(page); setContentView(scroll);
        LinearLayout header=row(page);
        ImageView logo=new ImageView(this);
        logo.setImageResource(R.drawable.ic_tuner); header.addView(logo,dp(40),dp(40));
        LinearLayout branding=column(); weight(header,branding); pad(branding,8,0);
        bold(label(branding,"B-Tuner",23,INK)); label(branding,"Afinador de instrumentos",12,MUTED);
        quick(header,"☆","Favorito",this::favorites);
        quick(header,"♩","Tocar nota de referencia",this::playReference);
        quick(header,"⚙","Ajustes de apariencia",this::settings);
        space(page,10);
        LinearLayout face=card(page); LinearLayout top=row(face);
        status=label(top,"",12,GREEN); stretch(status); level=label(top,"",12,GREEN);
        FrameLayout dial=new FrameLayout(this); face.addView(dial,-1,dp(150));
        meter=new Meter(this,GREEN); dial.addView(meter,-1,-1);
        LinearLayout values=column(); values.setGravity(Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
        dial.addView(values,-1,-1); note=label(values,"—",48,INK); bold(note);
        reading=label(values,"",17,INK); detail=label(values,"",13,MUTED);
        guidance=label(face,"",15,GREEN); guidance.setGravity(Gravity.CENTER); pad(guidance,8,5);
        space(page,8);
        LinearLayout bank=card(page); LinearLayout modes=row(bank);
        TextView summary=label(modes,instrument().name+" · "+profile().name+" ▾",14,INK);
        stretch(summary); summary.setOnClickListener(v->chooseTuning());
        quick(modes,"Auto","Modo automático",()->selectTarget(0));
        quick(modes,"Manual","Modo manual",()->selectTarget(target>0?target:1));
        TextView activeMode=(TextView)modes.getChildAt(target==0?1:2);
        activeMode.setTextColor(BG); activeMode.setBackground(background(GREEN,20));
        space(bank,6);
        HorizontalScrollView strip=new HorizontalScrollView(this); strip.setHorizontalScrollBarEnabled(false);
        strip.setFillViewport(true); bank.addView(strip,-1,-2); stringRow=new LinearLayout(this); strip.addView(stringRow);
        for(int i=0;i<profile().notes.length;i++){
            final int index=i+1; TextView chip=new TextView(this); chip.setGravity(Gravity.CENTER);
            String pos=position(index);
            chip.setText(Catalog.note(profile().notes[i])+"\n"+pos.replace("Cuerda ","").replace("Tecla ",""));
            chip.setTextSize(14); chip.setMinWidth(dp(41)); pad(chip,4,4);
            chip.setContentDescription(pos+" · "+Catalog.note(profile().notes[i]));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,dp(48),1); lp.setMargins(dp(1),0,dp(1),0);
            stringRow.addView(chip,lp); chip.setOnClickListener(v->selectTarget(index));
        }
        highlighted=-2;
        space(page,8); action=button(page,"",GREEN,BG);
        action.setOnClickListener(v -> {
            if(listening) stopListening();
            else if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED) startListening();
            else requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},1);
        });
        space(page,8);
        String[] families=new String[Catalog.ALL.length];
        for(int i=0;i<families.length;i++) families[i]=Catalog.ALL[i].name;
        LinearLayout first=row(page);
        tile(first,"Instrumento",instrument().name,()->choose("Instrumento",families,family,i->{family=i;variant=tuning=target=0;}));
        tile(first,"Variante",instrument().variants[variant],()->choose("Variante",instrument().variants,variant,i->variant=i));
        LinearLayout second=row(page);
        tile(second,"Afinación",profile().name,this::chooseTuning);
        tile(second,"Objetivo",target==0?"Automático":position(target),()->{
            String[] targets=new String[profile().notes.length+1]; targets[0]="Automático";
            for(int i=1;i<targets.length;i++) targets[i]=position(i)+" · "+Catalog.note(profile().notes[i-1]);
            choose("Objetivo",targets,target,i->target=i);
        });
        space(page,6); advanced();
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
    private LinearLayout column(){ LinearLayout box=new LinearLayout(this); box.setOrientation(1); return box; }
    private void pad(View v,int x,int y){v.setPadding(dp(x),dp(y),dp(x),dp(y));}
    private LinearLayout row(LinearLayout parent){LinearLayout r=new LinearLayout(this); r.setGravity(Gravity.CENTER_VERTICAL);parent.addView(r,-1,-2);return r;}
    private void stretch(View v){v.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));}
    private void weight(LinearLayout r,View v){r.addView(v);stretch(v);}
    private void bold(TextView t){t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);}
    private LinearLayout card(LinearLayout parent){LinearLayout c=column();pad(c,12,9);c.setBackground(background(PANEL,15));parent.addView(c,-1,-2);return c;}
    private void quick(LinearLayout r,String glyph,String desc,Runnable click){
        TextView t=label(r,glyph, glyph.length()>2?13:21,INK);pad(t,7,4);
        t.setMinHeight(dp(38));t.setGravity(Gravity.CENTER);t.setContentDescription(desc);
        t.setBackground(background(PANEL,20));t.setOnClickListener(v->click.run());
    }
    private void tile(LinearLayout r,String title,String value,Runnable click){
        LinearLayout c=column();LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);
        lp.setMargins(dp(2),dp(2),dp(2),dp(2));r.addView(c,lp);pad(c,12,6);
        c.setBackground(background(theme.tile,11));label(c,title,11,MUTED);label(c,value+" ▾",15,INK);
        c.setMinimumHeight(dp(48));c.setOnClickListener(v->click.run());
    }
    private void chooseTuning(){
        String[] names=new String[instrument().profiles.length];
        for(int i=0;i<names.length;i++)names[i]=instrument().profiles[i].name;
        choose("Afinación",names,tuning,i->{tuning=i;target=0;});
    }
    private void choose(String title,String[] options,int current,Selection change){
        new AlertDialog.Builder(this).setTitle(title).setSingleChoiceItems(options,current,(dialog,i)->{
            dialog.dismiss();change.select(i);save();render();
        }).setNegativeButton("Cerrar",null).show();
    }
    private void save(){
        prefs.edit().putInt("family",family).putInt("variant",variant).putInt("tuning",tuning).putInt("target",target)
            .putString("theme",theme.name()).putString("light",light.name()).putInt("reference",reference)
            .putInt("tolerance",tolerance).putInt("sensitivity",sensitivity).putInt("smoothing",smoothing)
            .putBoolean("vibrate",vibrate).putBoolean("sound",referenceSound).putBoolean("expanded",expanded).apply();
    }
    private void selectTarget(int index){target=index;save();render();if(referenceSound && target>0)playReference();}
    private void settings(){
        new AlertDialog.Builder(this).setTitle("Apariencia").setItems(new String[]{"Color de luz · "+light.label,"Tema · "+theme.label},(d,i)->{
            if(i==0){
                Appearance.Light[] lights=Appearance.Light.values();String[] names=new String[lights.length];
                for(int n=0;n<names.length;n++)names[n]=lights[n].label;
                choose("Color de luz",names,light.ordinal(),n->light=lights[n]);
            }else{
                Appearance.Theme[] themes=Appearance.Theme.values();String[] names=new String[themes.length];
                for(int n=0;n<names.length;n++)names[n]=themes[n].label;
                choose("Tema",names,theme.ordinal(),n->theme=themes[n]);
            }
        }).show();
    }
    private void favorites(){
        boolean has=prefs.contains("favFamily");
        new AlertDialog.Builder(this).setTitle("Perfil favorito").setItems(has?new String[]{"Usar favorito","Guardar perfil actual"}:new String[]{"Guardar perfil actual"},(d,i)->{
            if(has && i==0){family=prefs.getInt("favFamily",0);variant=prefs.getInt("favVariant",0);tuning=prefs.getInt("favTuning",0);target=0;save();render();}
            else {prefs.edit().putInt("favFamily",family).putInt("favVariant",variant).putInt("favTuning",tuning).apply();Toast.makeText(this,"Perfil guardado",Toast.LENGTH_SHORT).show();}
        }).show();
    }
    private void advanced(){
        LinearLayout c=card(page);TextView title=label(c,"Ajustes avanzados     "+(expanded?"⌃":"⌄"),16,INK);
        bold(title);pad(title,2,6);title.setOnClickListener(v->{expanded=!expanded;save();render();});
        if(!expanded)return;
        LinearLayout r=row(c);tile(r,"Referencia (A4)",reference+" Hz",()->{
            NumberPicker p=new NumberPicker(this);p.setMinValue(415);p.setMaxValue(466);p.setValue(reference);
            new AlertDialog.Builder(this).setTitle("Referencia (Hz)").setView(p).setPositiveButton("Aplicar",(d,i)->{p.clearFocus();reference=p.getValue();save();render();}).setNegativeButton("Cancelar",null).show();
        });
        tile(r,"Tolerancia","±"+tolerance+" cents",()->{
            int[] choices={2,3,5,10};choose("Tolerancia",new String[]{"±2 cents","±3 cents","±5 cents","±10 cents"},java.util.Arrays.binarySearch(choices,tolerance),i->tolerance=choices[i]);
        });
        LinearLayout sliders=row(c);slider(sliders,"Sensibilidad",sensitivity,true);slider(sliders,"Suavizado",smoothing,false);
        LinearLayout switches=row(c);toggle(switches,"Vibración al afinar",vibrate,true);toggle(switches,"Sonido de referencia",referenceSound,false);
    }
    private void slider(LinearLayout r,String name,int value,boolean gain){
        LinearLayout c=column();weight(r,c);label(c,name,12,MUTED);
        SeekBar s=new SeekBar(this);s.setContentDescription(name);s.setProgress(value);s.setProgressTintList(android.content.res.ColorStateList.valueOf(GREEN));s.setThumbTintList(android.content.res.ColorStateList.valueOf(GREEN));c.addView(s,-1,dp(36));
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar bar,int val,boolean user){if(gain)sensitivity=val;else smoothing=val;}
            public void onStartTrackingTouch(SeekBar bar){} public void onStopTrackingTouch(SeekBar bar){save();}
        });
    }
    private void toggle(LinearLayout r,String name,boolean val,boolean vibration){
        Switch s=new Switch(this);weight(r,s);s.setText(name);s.setTextSize(12);s.setChecked(val);
        s.setThumbTintList(new android.content.res.ColorStateList(new int[][]{{android.R.attr.state_checked},{}},new int[]{GREEN,MUTED}));
        s.setOnCheckedChangeListener((b,on)->{if(vibration)vibrate=on;else referenceSound=on;save();});
    }
    private void playReference(){
        stopTone();int midi=target>0?profile().notes[target-1]:lastGoal>=0?lastGoal:profile().notes[0];
        double hz=reference*Math.pow(2,(midi-69)/12.0);int rate=44100;short[] data=new short[rate/2];
        for(int i=0;i<data.length;i++)data[i]=(short)(6500*Math.min(1,Math.min(i,data.length-1-i)/350.0)*Math.sin(2*Math.PI*hz*i/rate));
        android.media.AudioTrack t=new android.media.AudioTrack(android.media.AudioManager.STREAM_MUSIC,rate,android.media.AudioFormat.CHANNEL_OUT_MONO,
            android.media.AudioFormat.ENCODING_PCM_16BIT,data.length*2,android.media.AudioTrack.MODE_STATIC);
        tone=t;if(t.getState()!=android.media.AudioTrack.STATE_UNINITIALIZED && t.write(data,0,data.length)==data.length){
            t.play();toneEnds=android.os.SystemClock.elapsedRealtime()+650;
        }
        page.postDelayed(()->{if(tone==t)stopTone();},650);
    }
    private void stopTone(){if(tone!=null){tone.release();tone=null;}}
    private void highlight(int index){
        if(index==highlighted)return;highlighted=index;
        for(int i=0;i<stringRow.getChildCount();i++){TextView chip=(TextView)stringRow.getChildAt(i);
            chip.setTextColor(i==index?BG:INK);chip.setBackground(background(i==index?GREEN:theme.tile,9));}
        if(index>=0){View chip=stringRow.getChildAt(index);chip.post(()->((HorizontalScrollView)chip.getParent().getParent()).smoothScrollTo(chip.getLeft()-dp(90),0));}
    }
    private void resetFace() {
        filtered=Double.NaN;locked=false;lastGoal=-1;highlight(target-1);level.setText("▁▂▃▄▅");level.setAlpha(0.35f);
        detail.setText(""); action.setText(listening ? "Pausar micrófono" : "Activar micrófono");
        status.setText(listening ? "Escuchando" : "Micrófono en pausa");
        note.setText(target==0 ? "—" : Catalog.note(profile().notes[target-1]));
        reading.setText("La4 = "+reference+" Hz"); meter.setCents(Double.NaN);
        guidance.setText(listening ? "Toca una sola nota" : "Afinador por micrófono");
    }
    private void startListening() {
        listening=true; resetFace(); mic.start(this);
    }
    private void stopListening() { mic.stop(); listening=false; resetFace(); }
    @Override public void failed() { stopListening(); status.setText("Micrófono no disponible"); }
    @Override public void pitch(double hz,double rms) {
        if(android.os.SystemClock.elapsedRealtime()<toneEnds)return;
        if(rms < 35*Math.pow(20,(100-sensitivity)/100.0))hz=0;
        if (hz <= 0) { resetFace(); return; }
        level.setAlpha((float)Math.min(1,0.4+rms/4000));
        if(!Double.isNaN(filtered) && Math.abs(Math.log(hz/filtered))<0.04)
            hz+=(filtered-hz)*smoothing/110.0;
        filtered=hz;
        double midi=69 + 12*Math.log(hz/reference)/Math.log(2);
        int goal=target==0 ? Catalog.nearest(profile().notes,midi) : profile().notes[target-1];
        double cents=(midi-goal)*100;
        status.setText("●  ESCUCHANDO");int idx=target-1;
        if(target==0){idx=0;while(profile().notes[idx]!=goal)idx++;}
        highlight(idx);boolean inTune=Math.abs(cents)<=tolerance;
        if(inTune && vibrate && (!locked || lastGoal!=goal)) guidance.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
        locked=inTune;lastGoal=goal;
        note.setText(Catalog.note(goal));
        reading.setText(String.format(Locale.getDefault(),"%.1f Hz",hz));
        detail.setText(String.format(Locale.getDefault(),"%+.0f cents",cents));
        guidance.setText(inTune ? "✓  Afinado" : cents<0 ? "Sube el tono ↑" : "Baja el tono ↓");
        meter.setCents(cents);
    }
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results) {
        super.onRequestPermissionsResult(code,permissions,results);
        if (code!=1) return;
        if (results.length>0 && results[0]==PackageManager.PERMISSION_GRANTED) startListening();
        else status.setText("Permite el micrófono en los ajustes de la app");
    }
    @Override protected void onStop() { stopTone(); stopListening(); super.onStop(); }
    @Override protected void onDestroy() { mic.close(); super.onDestroy(); }
}
