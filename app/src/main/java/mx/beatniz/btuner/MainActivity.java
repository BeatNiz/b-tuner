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
    private int INK,MUTED;
    private boolean day,deep;
    private Appearance palette;
    private Appearance.Theme theme;
    private Appearance.Light light;
    private int BG,PANEL,accent, reference,tolerance,sensitivity,smoothing;
    private boolean expanded,vibrate,referenceSound,locked;
    private final PitchTracker tracker=new PitchTracker();
    private TextView objective, stability;
    private boolean resumeMic;
    private Catalog.Profile custom;
    private int chipState=-1;
    private long lastVibration;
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
    private Catalog.Profile profile() { Catalog.Profile selected=instrument().profiles[tuning];
        return selected.name.equals("Personalizada") ? custom : selected; }
    private int valid(int value,int size) { return value >= 0 && value < size ? value : 0; }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("selection",MODE_PRIVATE);
        family = valid(prefs.getInt("family",0),Catalog.ALL.length);
        variant = valid(prefs.getInt("variant",0),instrument().variants.length);
        tuning = valid(prefs.getInt("tuning",0),instrument().profiles.length);
        int[] strings=new int[6];
        for(int i=0;i<6;i++) strings[i]=prefs.getInt("customNote"+i,Catalog.ALL[0].profiles[0].notes[i]);
        custom=Catalog.p("Personalizada",strings);
        target = valid(prefs.getInt("target",0),profile().notes.length+1);
        day=prefs.getBoolean("day",false);deep=prefs.getBoolean("deep",false);
        theme=Appearance.Theme.valueOf(prefs.getString("theme","BOSQUE"));
        light=Appearance.Light.valueOf(prefs.getString("light","MENTA"));
        reference=prefs.getInt("reference",440); tolerance=prefs.getInt("tolerance",3);
        sensitivity=prefs.getInt("sensitivity",75); smoothing=prefs.getInt("smoothing",40);
        expanded=prefs.getBoolean("expanded",false); vibrate=prefs.getBoolean("vibrate",false);
        referenceSound=prefs.getBoolean("sound",false);
        resumeMic=state!=null && state.getBoolean("listening");
        render();
    }
    private GradientDrawable background(int color, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color); shape.setStroke(dp(1),color==palette.fill?accent:palette.border); shape.setCornerRadius(dp(radius)); return shape;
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
    private enum HeaderArt {
        STANDARD(R.drawable.ic_pick,R.drawable.ic_favorite,R.drawable.ic_fork,R.drawable.ic_settings),
        ASTRO(R.drawable.ic_pick,R.drawable.astro_star,R.drawable.astro_reference,R.drawable.astro_settings),
        CENTAURO(R.drawable.centauro_wordmark,R.drawable.centauro_star,R.drawable.centauro_reference,R.drawable.centauro_settings),
        BOHEMIO(R.drawable.bohemio_cover,R.drawable.bohemio_heart,R.drawable.bohemio_reference,R.drawable.bohemio_settings),
        CAUDILLOS(R.drawable.cyc_emblem,R.drawable.cyc_favorite,R.drawable.cyc_tone,R.drawable.cyc_controls),
        LADTH(R.drawable.ladth_signature,R.drawable.ic_favorite,R.drawable.ic_fork,R.drawable.ic_settings);

        final int logo,favorite,reference,settings;
        HeaderArt(int logo,int favorite,int reference,int settings){
            this.logo=logo;this.favorite=favorite;this.reference=reference;this.settings=settings;
        }
    }
    private HeaderArt headerArt(){
        switch(theme){
            case LOCOMOTION_LADTH: return HeaderArt.LADTH;
            case CENTAUROS_Y_CAUDILLOS: return HeaderArt.CAUDILLOS;
            case EL_BOHEMIO: return HeaderArt.BOHEMIO;
            case EL_CENTAURO: return HeaderArt.CENTAURO;
            case ASTRO_SKULL: return HeaderArt.ASTRO;
            default: return HeaderArt.STANDARD;
        }
    }
    private LinearLayout bohemioHeader(LinearLayout header,int cover){
        header.setBackground(background(PANEL,16));
        header.setClipToOutline(true);
        int available=getResources().getConfiguration().screenWidthDp;
        int coverSize=Math.min(122,Math.max(76,available/3-8));
        ImageView portrait=new ImageView(this);
        portrait.setImageResource(cover);
        portrait.setScaleType(ImageView.ScaleType.CENTER_CROP);
        portrait.setContentDescription("El Bohemio con su máscara blanca y micrófono de época");
        header.addView(portrait,dp(coverSize),dp(coverSize));

        LinearLayout details=column();
        weight(header,details);
        pad(details,6,4);
        TextView name=label(details,"B-Tuner  ·  El Bohemio",13,MUTED);
        name.setGravity(Gravity.CENTER);
        ImageView lettering=new ImageView(this);
        lettering.setImageResource(R.drawable.bohemio_corazon);
        lettering.setScaleType(ImageView.ScaleType.FIT_CENTER);
        lettering.setColorFilter(day?0xff1745da:INK);
        lettering.setContentDescription("Corazón");
        details.addView(lettering,-1,dp(42));
        LinearLayout actions=row(details);
        actions.setGravity(Gravity.CENTER);
        return actions;
    }
    private void artworkThumbnail(LinearLayout strip,int resource,String title,float proportion,boolean ink){
        ImageView thumbnail=new ImageView(this);
        thumbnail.setImageResource(resource);
        thumbnail.setScaleType(ImageView.ScaleType.FIT_CENTER);
        thumbnail.setBackgroundColor(ink?PANEL:BG);
        if(ink)thumbnail.setColorFilter(INK);
        thumbnail.setContentDescription("Ampliar "+title);
        int width=getResources().getConfiguration().screenWidthDp;
        int height=Math.min(112,Math.max(76,(width-24)*3/10));
        if(theme==Appearance.Theme.CENTAUROS_Y_CAUDILLOS)height=Math.min(160,(width-24)*2/5);
        strip.addView(thumbnail,new LinearLayout.LayoutParams(0,dp(height),proportion));
        thumbnail.setOnClickListener(v->{
            ImageView full=new ImageView(this);
            full.setImageResource(resource);
            full.setScaleType(ImageView.ScaleType.FIT_CENTER);
            full.setAdjustViewBounds(true);
            full.setBackgroundColor(PANEL);
            full.setContentDescription(title);
            if(ink)full.setColorFilter(INK);
            dialog().setTitle(title).setView(full).setNegativeButton("Cerrar",null).show();
        });
    }
    private void render() {
        palette=new Appearance(theme,light,day,deep);
        BG=palette.background; PANEL=palette.panel; INK=palette.ink; MUTED=palette.muted; accent=palette.accent;
        int systemUi=day?View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR:0;
        if(day && android.os.Build.VERSION.SDK_INT>=26)systemUi|=View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        getWindow().getDecorView().setSystemUiVisibility(systemUi);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(day && android.os.Build.VERSION.SDK_INT<26?0xff111111:BG);
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG); scroll.setFitsSystemWindows(true);
        page=column(); pad(page,12,8); scroll.addView(page); setContentView(scroll);
        LinearLayout header=row(page);
        boolean centauro=theme==Appearance.Theme.EL_CENTAURO;
        boolean bohemio=theme==Appearance.Theme.EL_BOHEMIO;
        HeaderArt art=headerArt();
        boolean ladth=art==HeaderArt.LADTH;
        boolean caudillos=art==HeaderArt.CAUDILLOS;
        boolean themedHeader=art!=HeaderArt.STANDARD;
        LinearLayout actions=header;
        if(bohemio){
            actions=bohemioHeader(header,art.logo);
        }else if(ladth){
            ImageView wordmark=new ImageView(this);
            wordmark.setImageResource(art.logo);
            wordmark.setColorFilter(INK);
            wordmark.setContentDescription("Locomotion · Los Amantes De Tu Hermana");
            wordmark.setScaleType(ImageView.ScaleType.FIT_START);
            pad(wordmark,3,2);
            header.addView(wordmark,new LinearLayout.LayoutParams(0,dp(64),1));
        }else{
            ImageView logo=new ImageView(this);
            logo.setImageResource(art.logo);
            if(centauro || caudillos)logo.setColorFilter(INK);
            else if(art==HeaderArt.ASTRO || art==HeaderArt.STANDARD)logo.setColorFilter(accent);
            int logoSize=dp(centauro || caudillos?56:40);
            header.addView(logo,logoSize,logoSize);
            LinearLayout branding=column(); weight(header,branding); pad(branding,8,0);
            bold(label(branding,"B-Tuner",23,INK)); label(branding,themedHeader?theme.label:"Afinador de instrumentos",12,themedHeader?accent:MUTED);
        }
        icon(actions,art.favorite,"Favorito",this::favorites);
        icon(actions,art.reference,"Tocar nota de referencia",this::playReference);
        icon(actions,art.settings,"Ajustes de apariencia",this::settings);
        if(ladth || caudillos){
            space(page,5);
            LinearLayout strip=row(page);
            strip.setBackground(background(PANEL,12));
            strip.setClipToOutline(true);
            if(caudillos){
                artworkThumbnail(strip,R.drawable.cyc_group,"Centauros y Caudillos en blanco y negro",3,false);
                artworkThumbnail(strip,R.drawable.cyc_cover,"Portada azul con siluetas",2,false);
            }else{
                artworkThumbnail(strip,R.drawable.ladth_group,"Fotografía del grupo",4,false);
                artworkThumbnail(strip,R.drawable.ladth_sketch,"Dragón y nubes",6,true);
            }
        }
        space(page,10);
        LinearLayout face=card(page); LinearLayout top=row(face);
        status=label(top,"",12,accent); stretch(status);
        level=label(top,"",12,accent);
        FrameLayout dial=new FrameLayout(this); face.addView(dial,-1,dp(185));
        meter=new Meter(this,palette,tolerance,theme); dial.addView(meter,-1,-1);
        LinearLayout values=column(); values.setGravity(Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
        dial.addView(values,-1,-1); note=label(values,"—",48,INK); bold(note);
        reading=label(values,"",17,INK); detail=label(values,"",13,MUTED);
        for(TextView value:new TextView[]{note,reading,detail}) value.setGravity(Gravity.CENTER);
        stability=label(face,"",13,MUTED); stability.setGravity(Gravity.CENTER);
        guidance=label(face,"",15,accent); guidance.setGravity(Gravity.CENTER); pad(guidance,8,5);
        objective=label(face,"",13,MUTED); objective.setGravity(Gravity.CENTER);
        space(page,8);
        LinearLayout bank=card(page); LinearLayout modes=row(bank);
        stretch(label(modes,"Modo de afinación",14,INK));
        quick(modes,"Auto","Modo automático",()->selectTarget(0));
        quick(modes,"Manual","Modo manual",()->selectTarget(target>0?target:1));
        TextView activeMode=(TextView)modes.getChildAt(target==0?1:2);
        activeMode.setTextColor(palette.onFill); activeMode.setBackground(background(palette.fill,20));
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
        highlighted=-2; chipState=-1;
        space(page,8); action=button(page,"",palette.fill,palette.onFill);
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
        tile(first,"Variante",instrument().variants[variant],instrument().variants.length==1 ? null :
            ()->choose("Variante",instrument().variants,variant,i->variant=i));
        LinearLayout second=row(page);
        tile(second,"Afinación",profile().name,instrument().profiles.length==1 ? null : this::chooseTuning);
        if(profile()==custom) button(page,"Editar las seis cuerdas",PANEL,INK).setOnClickListener(v->editCustom());
        space(page,6); advanced();
        if (instrument().name.equals("Batería"))
            label(page,"Toca un tom a la vez. Las notas son referencias ajustables por elección de perfil. En batería electrónica, usa el altavoz del módulo.",14,MUTED);
        resetFace();
    }
    private String position(int i) {
        String name=instrument().name;
        if (name.equals("Batería")) return new String[]{"Tom de piso","Tom medio","Tom agudo"}[i-1];
        if (name.equals("Cromático")) return "Nota "+Catalog.note(profile().notes[i-1]);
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
    private void icon(LinearLayout row,int resource,String description,Runnable click){
        ImageButton image=new ImageButton(this);
        image.setImageResource(resource);image.setColorFilter(accent);pad(image,12,12);
        image.setBackground(background(PANEL,24));image.setContentDescription(description);
        LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(dp(48),dp(48));
        size.setMarginStart(dp(3));row.addView(image,size);
        image.setOnClickListener(v->click.run());
    }
    private AlertDialog.Builder dialog(){
        return new AlertDialog.Builder(this,day?android.R.style.Theme_Material_Light_Dialog_Alert:
            android.R.style.Theme_Material_Dialog_Alert){
            @Override public AlertDialog create(){
                AlertDialog result=super.create();
                result.setOnShowListener(ignored->{
                    for(int role:new int[]{AlertDialog.BUTTON_NEGATIVE,AlertDialog.BUTTON_POSITIVE,AlertDialog.BUTTON_NEUTRAL}){
                        Button button=result.getButton(role);
                        if(button!=null)button.setTextColor(accent);
                    }
                    ListView list=result.getListView();
                    if(list!=null)list.getViewTreeObserver().addOnGlobalLayoutListener(()->{
                        android.content.res.ColorStateList tint=android.content.res.ColorStateList.valueOf(accent);
                        for(int i=0;i<list.getChildCount();i++){
                            View item=list.getChildAt(i);
                            if(item instanceof CheckedTextView){
                                CheckedTextView choice=(CheckedTextView)item;
                                if(!tint.equals(choice.getCheckMarkTintList()))choice.setCheckMarkTintList(tint);
                            }
                        }
                    });
                });
                return result;
            }
        };
    }
    private void quick(LinearLayout r,String glyph,String desc,Runnable click){
        TextView t=label(r,glyph, glyph.length()>2?13:21,INK);pad(t,7,4);
        t.setMinWidth(dp(48)); t.setMinHeight(dp(48));t.setGravity(Gravity.CENTER);t.setContentDescription(desc);
        t.setBackground(background(PANEL,20));t.setOnClickListener(v->click.run());
    }
    private void tile(LinearLayout r,String title,String value,Runnable click){
        LinearLayout c=new LinearLayout(this);c.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);
        lp.setMargins(dp(2),dp(2),dp(2),dp(2));r.addView(c,lp);pad(c,10,6);
        c.setBackground(background(palette.tile,11));
        int icon=0;
        if(title.equals("Instrumento"))icon=R.drawable.ic_instrument;
        if(title.equals("Variante"))icon=R.drawable.ic_layers;
        if(title.equals("Afinación"))icon=R.drawable.ic_fork;
        if(icon!=0){
            ImageView mark=new ImageView(this);mark.setImageResource(icon);mark.setColorFilter(accent);
            c.addView(mark,dp(22),dp(22));
        }
        LinearLayout caption=column();weight(c,caption);pad(caption,icon==0?0:6,0);
        label(caption,title,11,MUTED);label(caption,value,15,INK);
        if(click!=null){
            ImageView chevron=new ImageView(this);chevron.setImageResource(R.drawable.ic_down);
            chevron.setColorFilter(MUTED);c.addView(chevron,dp(16),dp(16));
            c.setContentDescription(title+" · "+value);
        }
        c.setMinimumHeight(dp(48));
        if(click!=null)c.setOnClickListener(v->click.run());
    }
    private void editCustom(){
        LinearLayout notes=column();
        NumberPicker[] pickers=new NumberPicker[6];
        String[] labels=new String[88];
        for(int n=0;n<labels.length;n++) labels[n]=Catalog.note(n+21);
        for(int rowIndex=0;rowIndex<2;rowIndex++){
            LinearLayout group=row(notes);
            for(int col=0;col<3;col++){
                int i=rowIndex*3+col; LinearLayout field=column(); weight(group,field);
                label(field,"Cuerda "+(6-i),13,MUTED).setGravity(Gravity.CENTER);
                NumberPicker picker=new NumberPicker(dialog().getContext()); pickers[i]=picker;
                picker.setMinValue(0);picker.setMaxValue(87);picker.setDisplayedValues(labels);
                picker.setValue(custom.notes[i]-21);picker.setDescendantFocusability(NumberPicker.FOCUS_BLOCK_DESCENDANTS);
                field.addView(picker,-1,-2);
            }
        }
        ScrollView scroll=new ScrollView(this);scroll.addView(notes);
        dialog().setTitle("Afinación personalizada").setView(scroll)
            .setPositiveButton("Guardar",(d,which)->{
                SharedPreferences.Editor edit=prefs.edit();
                for(int i=0;i<6;i++){custom.notes[i]=pickers[i].getValue()+21;edit.putInt("customNote"+i,custom.notes[i]);}
                edit.apply();render();
            }).setNegativeButton("Cancelar",null).show();
    }
    private void chooseTuning(){
        String[] names=new String[instrument().profiles.length];
        for(int i=0;i<names.length;i++)names[i]=instrument().profiles[i].name;
        choose("Afinación",names,tuning,i->{tuning=i;target=0;});
    }
    private void choose(String title,String[] options,int current,Selection change){
        dialog().setTitle(title).setSingleChoiceItems(options,current,(dialog,i)->{
            dialog.dismiss();change.select(i);save();render();
        }).setNegativeButton("Cerrar",null).show();
    }
    private void save(){
        prefs.edit().putInt("family",family).putInt("variant",variant).putInt("tuning",tuning).putInt("target",target)
            .putBoolean("day",day).putBoolean("deep",deep).putString("theme",theme.name()).putString("light",light.name()).putInt("reference",reference)
            .putInt("tolerance",tolerance).putInt("sensitivity",sensitivity).putInt("smoothing",smoothing)
            .putBoolean("vibrate",vibrate).putBoolean("sound",referenceSound).putBoolean("expanded",expanded).apply();
    }
    private void selectTarget(int index){target=index;save();render();if(referenceSound && target>0)playReference();}
    private void settings(){
        String[] options={"Color de luz · "+light.label,"Intensidad · "+(deep?"Oscura":"Clara"),
            "Tema · "+theme.label,"Fondo · "+(day?"Claro":"Oscuro")};
        dialog().setTitle("Apariencia").setItems(options,(d,i)->{
            switch(i){
                case 0: chooseLight();break;
                case 1: choose("Intensidad de la luz",new String[]{"Clara","Oscura"},deep?1:0,n->deep=n==1);break;
                case 2:
                    Appearance.Theme[] themes=Appearance.Theme.values();String[] names=new String[themes.length];
                    for(int n=0;n<names.length;n++)names[n]=themes[n].label;
                    choose("Tema",names,theme.ordinal(),n->theme=themes[n]);break;
                case 3: choose("Fondo",new String[]{"Claro","Oscuro"},day?0:1,n->day=n==0);break;
            }
        }).show();
    }
    private void chooseLight(){
        LinearLayout list=column(); list.setBackgroundColor(PANEL);pad(list,8,8);
        ScrollView scroll=new ScrollView(this);scroll.addView(list);
        AlertDialog picker=dialog().setTitle("Color de luz").setView(scroll).setNegativeButton("Cerrar",null).create();
        LinearLayout pair=null;
        for(Appearance.Light option:Appearance.Light.values()){
            if(option.ordinal()%2==0)pair=row(list);
            Appearance sample=new Appearance(theme,option,day,deep);
            TextView swatch=new TextView(this);swatch.setText((option==light?"✓  ":"")+option.label);
            swatch.setSelected(option==light);swatch.setTextColor(sample.onFill);swatch.setGravity(Gravity.CENTER);
            swatch.setBackground(background(sample.fill,12));swatch.setMinHeight(dp(48));
            LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(0,-2,1);
            size.setMargins(dp(3),dp(3),dp(3),dp(3));pair.addView(swatch,size);
            swatch.setOnClickListener(v->{light=option;save();picker.dismiss();render();});
        }
        picker.show();
    }
    private void favorites(){
        boolean has=prefs.contains("favFamily");
        dialog().setTitle("Perfil favorito").setItems(has?new String[]{"Usar favorito","Guardar perfil actual"}:new String[]{"Guardar perfil actual"},(d,i)->{
            if(has && i==0){family=prefs.getInt("favFamily",0);variant=prefs.getInt("favVariant",0);tuning=prefs.getInt("favTuning",0);target=0;save();render();}
            else {prefs.edit().putInt("favFamily",family).putInt("favVariant",variant).putInt("favTuning",tuning).apply();Toast.makeText(this,"Perfil guardado",Toast.LENGTH_SHORT).show();}
        }).show();
    }
    private void advanced(){
        LinearLayout c=card(page);TextView title=label(c,"Ajustes avanzados     "+(expanded?"⌃":"⌄"),16,INK);
        bold(title);pad(title,2,6);title.setOnClickListener(v->{expanded=!expanded;save();render();});
        if(!expanded)return;
        LinearLayout r=row(c);tile(r,"Referencia (A4)",reference+" Hz",()->{
            NumberPicker p=new NumberPicker(dialog().getContext());p.setMinValue(415);p.setMaxValue(466);p.setValue(reference);
            dialog().setTitle("Referencia (Hz)").setView(p).setPositiveButton("Aplicar",(d,i)->{p.clearFocus();reference=p.getValue();save();render();}).setNegativeButton("Cancelar",null).show();
        });
        tile(r,"Tolerancia","±"+tolerance+" cents",()->{
            int[] choices={1,2,3,5,10};choose("Tolerancia",new String[]{"±1 cent","±2 cents","±3 cents","±5 cents","±10 cents"},java.util.Arrays.binarySearch(choices,tolerance),i->tolerance=choices[i]);
        });
        LinearLayout sliders=row(c);slider(sliders,"Sensibilidad",sensitivity,true);slider(sliders,"Suavizado",smoothing,false);
        LinearLayout switches=row(c);toggle(switches,"Vibración al afinar",vibrate,true);toggle(switches,"Sonido de referencia",referenceSound,false);
    }
    private void slider(LinearLayout r,String name,int value,boolean gain){
        LinearLayout c=column();weight(r,c);label(c,name,12,MUTED);
        SeekBar s=new SeekBar(this);s.setContentDescription(name);s.setProgress(value);s.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(palette.border));s.setProgressTintList(android.content.res.ColorStateList.valueOf(accent));s.setThumbTintList(android.content.res.ColorStateList.valueOf(accent));c.addView(s,-1,dp(36));
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar bar,int val,boolean user){if(gain){sensitivity=val;mic.setSensitivity(val);}else smoothing=val;}
            public void onStartTrackingTouch(SeekBar bar){} public void onStopTrackingTouch(SeekBar bar){save();}
        });
    }
    private void toggle(LinearLayout r,String name,boolean val,boolean vibration){
        Switch s=new Switch(this);weight(r,s);s.setText(name);s.setTextColor(INK);s.setTextSize(12);s.setChecked(val);
        s.setTrackTintList(android.content.res.ColorStateList.valueOf(palette.border));
        s.setThumbTintList(new android.content.res.ColorStateList(new int[][]{{android.R.attr.state_checked},{}},new int[]{accent,MUTED}));
        s.setOnCheckedChangeListener((b,on)->{if(vibration)vibrate=on;else referenceSound=on;save();});
    }
    private void playReference(){
        stopTone();int midi=target>0?profile().notes[target-1]:lastGoal>=0?lastGoal:profile().notes[0];
        double hz=PitchTracker.frequency(midi,reference);int rate=44100;short[] data=new short[rate/2];
        for(int i=0;i<data.length;i++)data[i]=(short)(6500*Math.min(1,Math.min(i,data.length-1-i)/350.0)*Math.sin(2*Math.PI*hz*i/rate));
        android.media.AudioTrack t=new android.media.AudioTrack(android.media.AudioManager.STREAM_MUSIC,rate,android.media.AudioFormat.CHANNEL_OUT_MONO,
            android.media.AudioFormat.ENCODING_PCM_16BIT,data.length*2,android.media.AudioTrack.MODE_STATIC);
        tone=t;if(t.getState()!=android.media.AudioTrack.STATE_UNINITIALIZED && t.write(data,0,data.length)==data.length){
            t.play();toneEnds=android.os.SystemClock.elapsedRealtime()+650;
        }
        page.postDelayed(()->{if(tone==t)stopTone();},650);
    }
    private void stopTone(){if(tone!=null){tone.release();tone=null;}}
    private String targetText(int midi){
        return String.format(Locale.getDefault(),"Objetivo  %s  ·  %.2f Hz",Catalog.note(midi),PitchTracker.frequency(midi,reference));
    }
    private void highlight(int index,int state){
        if(index==highlighted && state==chipState)return;
        int old=highlighted; highlighted=index;chipState=state;
        for(int i=0;i<stringRow.getChildCount();i++){
            if(old!=-2 && i!=old && i!=index)continue;
            TextView chip=(TextView)stringRow.getChildAt(i);
            String marker=i==index?new String[]{""," ↓"," ✓"," ↑"}[state]:"";
            chip.setText(Catalog.note(profile().notes[i])+marker+"\n"+position(i+1).replace("Cuerda ","").replace("Tecla ",""));
            chip.setSelected(i==index);
            chip.setContentDescription(position(i+1)+" · "+Catalog.note(profile().notes[i])+
                (i==index?new String[]{""," · Grave"," · Afinado"," · Agudo"}[state]:""));
            chip.setTextColor(i==index?palette.onFill:INK);chip.setBackground(background(i==index?palette.fill:palette.tile,9));
        }
        if(index>=0 && old!=index){
            View chip=stringRow.getChildAt(index);
            HorizontalScrollView strip=(HorizontalScrollView)stringRow.getParent();
            chip.post(()->strip.smoothScrollTo(chip.getLeft()-(strip.getWidth()-chip.getWidth())/2,0));
        }
    }
    private void resetFace() {
        tracker.reset(); clearReading();
        level.setText("▁▂▃▄▅");level.setAlpha(0.35f);
        android.graphics.drawable.Drawable symbol=getDrawable(listening?R.drawable.ic_pause:R.drawable.ic_mic).mutate();
        symbol.setTint(palette.onFill);symbol.setBounds(0,0,dp(22),dp(22));
        action.setCompoundDrawablesRelative(symbol,null,null,null);pad(action,14,6);
        action.setText(listening ? "Pausar micrófono" : "Activar micrófono");
        status.setText(listening ? "●  ESCUCHANDO" : "○  EN PAUSA");
    }
    private void clearReading(){
        locked=false;lastGoal=-1;highlight(target-1,0);
        note.setText("—");reading.setText("— Hz");detail.setText("— cents");
        meter.setCents(Double.NaN);guidance.setTextColor(INK);
        stability.setText(listening?"Esperando señal":"Micrófono en pausa");
        guidance.setText(listening?"Toca una sola nota":"Activa el micrófono para afinar");
        objective.setText(target==0?"Objetivo automático":targetText(profile().notes[target-1]));
    }
    private void startListening() {
        mic.setSensitivity(sensitivity);resumeMic=false;listening=true; resetFace(); mic.start(this);
    }
    private void stopListening() { mic.stop(); listening=false; resetFace(); }
    @Override public void failed() { stopListening(); status.setText("Micrófono no disponible"); guidance.setText("Pulsa Activar para reintentar"); }
    @Override public void pitch(double hz,double rms) {
        if(android.os.SystemClock.elapsedRealtime()<toneEnds)return;
        int bars=(int)Math.max(0,Math.min(5,Math.round(Math.log10(1+rms/35)*2)));
        level.setText("▁▂▃▄▅".substring(0,bars)+"·····".substring(bars));level.setAlpha(1);
        level.setContentDescription("Nivel de entrada "+bars+" de 5");
        double measured=tracker.update(hz,smoothing);
        if(measured==0){if(lastGoal!=-1)clearReading();return;}
        int detected=PitchTracker.detected(measured,reference);
        double midi=69+PitchTracker.cents(measured,reference)/100;
        int goal=target==0?Catalog.nearest(profile().notes,midi):profile().notes[target-1];
        double cents=PitchTracker.cents(measured,PitchTracker.frequency(goal,reference));
        int idx=target-1;
        if(target==0){idx=0;while(profile().notes[idx]!=goal)idx++;}
        boolean inTune=Math.abs(cents)<=tolerance;
        boolean stable=tracker.stable();
        highlight(idx,stable?(inTune?2:cents<0?1:3):0);
        long now=android.os.SystemClock.elapsedRealtime();
        if(stable && inTune && vibrate && (!locked || lastGoal!=goal) && now-lastVibration>1000){
            guidance.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);lastVibration=now;
        }
        if(stable)locked=inTune;
        lastGoal=goal;
        note.setText(Catalog.note(detected));
        reading.setText(String.format(Locale.getDefault(),"%.2f Hz",measured));
        detail.setText(String.format(Locale.getDefault(),"%+.1f cents",cents));
        stability.setText(tracker.state());
        guidance.setTextColor(stable?palette.signal(cents,tolerance):MUTED);
        boolean strings=!instrument().name.equals("Piano") && !instrument().name.equals("Cromático") && !instrument().name.equals("Batería");
        guidance.setText(!stable?"Escuchando la nota…":inTune?"✓  AFINADO":cents<0?
            (strings?"↓  GRAVE · Aumenta la tensión":"↓  GRAVE · Sube el tono"):
            (strings?"↑  AGUDO · Disminuye la tensión":"↑  AGUDO · Baja el tono"));
        objective.setText(targetText(goal)); meter.setCents(cents);
    }
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results) {
        super.onRequestPermissionsResult(code,permissions,results);
        if (code!=1) return;
        if (results.length>0 && results[0]==PackageManager.PERMISSION_GRANTED) startListening();
        else status.setText("Permite el micrófono en los ajustes de la app");
    }
    @Override protected void onSaveInstanceState(Bundle state){
        state.putBoolean("listening",listening || resumeMic);super.onSaveInstanceState(state);
    }
    @Override protected void onStart(){
        super.onStart();
        if(resumeMic && checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED)startListening();
    }
    @Override protected void onStop() { resumeMic=listening;stopTone(); stopListening(); super.onStop(); }
    @Override protected void onDestroy() { mic.close(); super.onDestroy(); }
}
