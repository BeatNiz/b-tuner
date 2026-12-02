package mx.beatniz.btuner;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.Locale;

public final class MainActivity extends Activity implements MicInput.Listener {
    private android.app.Presentation upper;
    private android.hardware.display.DisplayManager displays;
    private final android.hardware.display.DisplayManager.DisplayListener displayListener=
        new android.hardware.display.DisplayManager.DisplayListener(){
            public void onDisplayAdded(int id){syncUpper();}
            public void onDisplayRemoved(int id){syncUpper();}
            public void onDisplayChanged(int id){syncUpper();}
        };
    private void syncUpper(){
        if(!visible || displays==null)return;
        android.view.Display next=null;
        for(android.view.Display d:displays.getDisplays(android.hardware.display.DisplayManager.DISPLAY_CATEGORY_PRESENTATION)){
            if(d.getDisplayId()!=getWindowManager().getDefaultDisplay().getDisplayId()){next=d;break;}
        }
        if(upper!=null && next!=null && upper.getDisplay().getDisplayId()==next.getDisplayId() && upper.isShowing())return;
        if(upper==null && next==null)return;
        closeUpper();
        if(next!=null){
            android.app.Presentation window=new android.app.Presentation(this,next);
            window.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE |
                android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN);
            window.setOnDismissListener(d->{if(upper==window){upper=null;if(visible)render();}});
            try{window.show();upper=window;}
            catch(android.view.WindowManager.InvalidDisplayException vanished){upper=null;}
        }
        render();
    }
    private void closeUpper(){
        android.app.Presentation previous=upper;upper=null;
        if(previous!=null)previous.dismiss();
    }
    private int INK,MUTED;
    private boolean day,deep;
    private Appearance palette;
    private Appearance.Theme theme;
    private DialDesign design;
    private Appearance.Light light;
    private int BG,PANEL,accent, reference,tolerance,sensitivity,smoothing;
    private boolean vibrate,referenceSound,locked;
    private AlertDialog advancedWindow;
    private ScrollView advancedScroll;
    private final AutoStringSelector autoStrings=new AutoStringSelector();
    private boolean stringInstrument;
    private final PitchTracker tracker=new PitchTracker();
    private TextView objective, stability;
    private View stabilityLine;
    private boolean resumeMic, guidedListening, waitForRelease;
    private PairTuning pair;
    private Button nextPair;
    private int silentFrames;
    private NamedTunings named;
    private FavoriteProfiles favorites;
    private int chipState=-1;
    private long lastVibration;
    private int lastGoal=-1, highlighted=-2;
    private android.view.ViewGroup stringRow;
    private Headstock headstock;
    private int headLayout;
    private boolean leftHanded;

    private TextView level, detail;
    private android.media.AudioTrack tone;
    private long toneEnds;
    private boolean latinNotes,confirmationSound;
    private String noteName(int midi){return Catalog.note(midi,latinNotes);}
    private EarPanel earPanel;
    private final TuningRound round=new TuningRound();
    private String roundKey="";
    private TextView progress;
    private Button restart;

    private final MicInput mic = new MicInput();
    private int family, variant, tuning, target;
    private boolean listening;
    private LinearLayout page;
    private boolean editingProfile;
    private TextView note, reading, status, guidance;
    private Button action;
    private Meter meter;
    private SharedPreferences prefs;
    private Appearance.Theme[] themeOptions;
    private AppearancePanel appearancePanel;
    private final android.os.Handler audioTimer=new android.os.Handler(android.os.Looper.getMainLooper());
    private boolean visible;
    private int dp(float value) { return Math.round(getResources().getDisplayMetrics().density * value); }
    private Catalog instrument() { return Catalog.ALL[family]; }
    private Catalog.Profile profile(){
        return profile(family,tuning);
    }
    private Catalog.Profile profile(int instrumentId,int tuningId){
        return tuningId<0?named.list(instrumentId).get(-tuningId-1):Catalog.ALL[instrumentId].profiles[tuningId];
    }
    private int valid(int value,int size) { return value >= 0 && value < size ? value : 0; }

    @Override protected void attachBaseContext(android.content.Context base){
        super.attachBaseContext(I18n.wrap(base));
    }
    @Override public void onCreate(Bundle state) {
        if(state==null){
            state=getIntent().getBundleExtra("themeTaskState");
            getIntent().removeExtra("themeTaskState");
        }
        super.onCreate(state);
        prefs = getSharedPreferences("selection",MODE_PRIVATE);
        CymbalSamples.clearAbandoned(getCacheDir());
        family = valid(prefs.getInt("family",0),Catalog.ALL.length);
        variant = valid(prefs.getInt("variant",0),instrument().variants.length);
        named=new NamedTunings(prefs);
        favorites=new FavoriteProfiles(prefs,named);
        tuning=prefs.getInt("tuning",0);
        if(tuning < -named.list(family).size() || tuning>=instrument().profiles.length)tuning=0;
        target = valid(prefs.getInt("target",0),profile().notes.length+1);
        if(!prefs.getBoolean("mandolinPairs",false)){
            if(instrument().name.equals("Mandolina") && target>0)target=2*target-1;
            prefs.edit().putInt("target",target).putBoolean("mandolinPairs",true).apply();
        }
        day=prefs.getBoolean("day",false);deep=prefs.getBoolean("deep",false);
        themeOptions=editionThemes(getString(R.string.available_themes));
        theme=editionTheme(prefs.getString("theme",null));
        light=StoredState.light(prefs.getString("light",theme==Appearance.Theme.ALBEDO?"AMBAR":"MENTA"));
        reference=StoredState.clamp(prefs.getInt("reference",440),415,466); tolerance=StoredState.clamp(prefs.getInt("tolerance",3),1,15);
        sensitivity=StoredState.clamp(prefs.getInt("sensitivity",75),0,100); smoothing=StoredState.clamp(prefs.getInt("smoothing",40),0,100);
        vibrate=prefs.getBoolean("vibrate",false);

        leftHanded=prefs.getBoolean("leftHanded",false);
        latinNotes=prefs.getBoolean("latinNotes",false);
        confirmationSound=prefs.getBoolean("confirmationSound",true);
        referenceSound=prefs.getBoolean("sound",false);
        resumeMic=state!=null && state.getBoolean("listening");
        if(state!=null && state.containsKey("roundKey")){
            guidedListening=state.getBoolean("guidedListening") && target>0;
            waitForRelease=state.getBoolean("waitForRelease");
            roundKey=state.getString("roundKey","");
            long[] confirmed=state.getLongArray("roundConfirmed");
            if(confirmed!=null)round.confirmed.or(java.util.BitSet.valueOf(confirmed));
            long[] shared=state.getLongArray("roundShared");
            if(shared!=null)round.shared.or(java.util.BitSet.valueOf(shared));
            int first=state.getInt("pairFirst",-1);
            if(first>=0 && first%2==0 && first+1<profile().notes.length && InstrumentModel.paired(instrument().name,profile().notes.length)){
                pair=new PairTuning(first,profile().notes);
                pair.anchorHz=state.getDouble("pairAnchor");
                pair.waitingForMute=state.getBoolean("pairMute");
                pair.lastSecondHz=state.getDouble("pairSecond");
            }
        }
        syncLauncher();
        if(state!=null && state.containsKey("previewTheme")){
            appearancePanel=new AppearancePanel();
            theme=editionTheme(state.getString("previewTheme"));
            light=StoredState.light(state.getString("previewLight"));
            day=state.getBoolean("previewDay");deep=state.getBoolean("previewDeep");
            appearancePanel.registerBack();
        }
        render();
        if(state!=null && state.containsKey("pbTab"))openPitchBlack(state);
        else if(state==null && prefs.getBoolean("lastModePitchBlack",false)){
            Bundle mode=new Bundle();mode.putInt("pbTab",valid(prefs.getInt("lastPbTab",0),3));
            openPitchBlack(mode);
        }
        if(state!=null && state.containsKey("stageControls")){openStage();stage.showControls(state.getBoolean("stageControls"));}
        ensureTaskIdentity();
        if(android.os.Build.VERSION.SDK_INT<31 && state==null)showLegacyLaunchIcon();
    }
    private void showLegacyLaunchIcon(){
        FrameLayout content=findViewById(android.R.id.content);
        FrameLayout cover=new FrameLayout(this);
        cover.setBackgroundColor(BG);
        ImageView mark=new ImageView(this);
        styleEmblem(mark);
        cover.addView(mark,new FrameLayout.LayoutParams(dp(96),dp(96),Gravity.CENTER));
        cover.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        content.addView(cover,-1,-1);
        cover.postOnAnimation(()->cover.animate().alpha(0f).setDuration(240)
            .withEndAction(()->content.removeView(cover)).start());
    }
    private InstrumentHardware hardware(InstrumentHardware.Surface surface,int color,int radius){
        return new InstrumentHardware(theme,surface,color,palette.border,design==null?radius:Math.min(radius,design.radius),getResources().getDisplayMetrics().density);
    }
    private Drawable keySurface(int color,int radius){
        return new LayerDrawable(new Drawable[]{hardware(InstrumentHardware.Surface.KEY,color,radius),feedback(color,radius)});
    }
    private Drawable inputSurface(int radius){
        return new LayerDrawable(new Drawable[]{hardware(InstrumentHardware.Surface.WELL,palette.tile,radius),feedback(palette.tile,radius)});
    }
    private Drawable lens(int color,int size){
        GradientDrawable bezel=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{Appearance.mix(palette.border,0xffffffff,.61),palette.border,Appearance.mix(palette.border,0xff000000,.68)});
        bezel.setShape(GradientDrawable.OVAL);bezel.setSize(dp(size),dp(size));
        GradientDrawable glass=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{Appearance.mix(color,0xffffffff,.40),color,color,Appearance.mix(color,0xff000000,.46)});
        glass.setShape(GradientDrawable.OVAL);
        LayerDrawable lens=new LayerDrawable(new Drawable[]{bezel,glass});
        int rim=dp(2);lens.setLayerInset(1,rim,rim,rim,rim);
        return lens;
    }
    private ControlFeedback feedback(int color,int radius){
        return new ControlFeedback(palette,color,design==null?radius:Math.min(radius,design.radius),getResources().getDisplayMetrics().density);
    }
    private ColorStateList keyInk(int color){
        return new ColorStateList(new int[][]{{-android.R.attr.state_enabled},{}},new int[]{palette.muted,color});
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
        button.setAllCaps(false); button.setText(title); button.setTextColor(keyInk(ink));
        button.setBackground(keySurface(color,9));
        button.setMinHeight(dp(48));
        parent.addView(button,-1,-2); return button;
    }
    private void buttonIcon(Button button,String title,int resource,int tint){
        android.graphics.drawable.Drawable icon=AnalogAsset.glyph(this,resource,palette,tint);
        int size=Math.round(button.getTextSize()*1.28f);
        icon.setBounds(0,0,size,size);
        android.text.SpannableString caption=new android.text.SpannableString("\uFFFC\u2002"+title);
        int align=android.os.Build.VERSION.SDK_INT>=29?android.text.style.ImageSpan.ALIGN_CENTER:android.text.style.ImageSpan.ALIGN_BOTTOM;
        caption.setSpan(new android.text.style.ImageSpan(icon,align),0,1,android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        button.setText(caption);
        button.setContentDescription(title);
    }
    private static Appearance.Theme[] editionThemes(String catalog){
        if(catalog.equals("*"))return Appearance.Theme.values();
        String[] names=catalog.split(",");
        Appearance.Theme[] themes=new Appearance.Theme[names.length];
        for(int i=0;i<names.length;i++)themes[i]=Appearance.Theme.valueOf(names[i]);
        return themes;
    }
    private Appearance.Theme editionTheme(String name){
        for(Appearance.Theme option:themeOptions)if(option.name().equals(name))return option;
        return themeOptions[0];
    }
    static android.content.Intent themedTaskIntent(android.content.Context context){
        Appearance.Theme[] allowed=editionThemes(context.getString(R.string.available_themes));
        String saved=context.getSharedPreferences("selection",MODE_PRIVATE).getString("theme",null);
        Appearance.Theme chosen=allowed[0];
        for(Appearance.Theme option:allowed)if(option.name().equals(saved))chosen=option;
        return new android.content.Intent().setComponent(new android.content.ComponentName(
            context.getPackageName(),context.getPackageName()+".Task_"+chosen.name()));
    }
    private boolean ensureTaskIdentity(){
        android.content.Intent next=themedTaskIntent(this);
        android.app.ActivityManager manager=(android.app.ActivityManager)getSystemService(ACTIVITY_SERVICE);
        for(android.app.ActivityManager.AppTask task:manager.getAppTasks()){
            android.app.ActivityManager.RecentTaskInfo info=task.getTaskInfo();
            if(info.id==getTaskId() && next.getComponent().equals(info.baseIntent.getComponent()))return false;
        }
        Bundle state=new Bundle();onSaveInstanceState(state);
        next.putExtra("themeTaskState",state).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK |
            android.content.Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
        startActivity(next);finishAndRemoveTask();overridePendingTransition(0,0);return true;
    }
    private Appearance.Theme taskTheme;
    private boolean taskDay;
    @SuppressWarnings("deprecation")
    private void syncTaskAppearance(){
        Appearance.Theme applied=appearancePanel==null?theme:appearancePanel.savedTheme;
        boolean lightMode=appearancePanel==null?day:appearancePanel.savedDay;
        if(taskTheme==applied && taskDay==lightMode)return;
        String label=getApplicationInfo().loadLabel(getPackageManager()).toString();
        int color=lightMode?applied.dayBackground:applied.background;
        android.app.ActivityManager manager=(android.app.ActivityManager)getSystemService(ACTIVITY_SERVICE);
        int size=manager.getLauncherLargeIconSize();
        android.graphics.Bitmap icon=android.graphics.Bitmap.createBitmap(size,size,android.graphics.Bitmap.Config.ARGB_8888);
        Drawable art=getDrawable(applied.emblem).mutate();
        art.setBounds(0,0,size,size);art.draw(new android.graphics.Canvas(icon));
        // Supply rendered pixels so launchers that cache the application's default resource refresh too.
        android.app.ActivityManager.TaskDescription description=
            new android.app.ActivityManager.TaskDescription(label,icon,color);
        setTaskDescription(description);
        taskTheme=applied;taskDay=lightMode;
    }
    private void syncLauncher(){
        PackageManager pm=getPackageManager();
        if(android.os.Build.VERSION.SDK_INT>=31)
            getSplashScreen().setSplashScreenTheme(day?theme.dayLaunchStyle:theme.launchStyle);
        // Enable the new entry before retiring the previous one.
        for(int pass=0;pass<2;pass++){
            for(Appearance.Theme option:themeOptions){
                boolean selected=option==theme;
                if(selected!=(pass==0))continue;
                android.content.ComponentName alias=new android.content.ComponentName(this,getPackageName()+".Launcher_"+option.name());
                int state=pm.getComponentEnabledSetting(alias);
                boolean enabled=state==PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                    (state==PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && option==themeOptions[0]);
                if(enabled!=selected)pm.setComponentEnabledSetting(alias,selected?PackageManager.COMPONENT_ENABLED_STATE_ENABLED:
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,PackageManager.DONT_KILL_APP);
            }
        }
    }
    private void styleEmblem(ImageView mark){
        mark.setImageDrawable(AnalogAsset.artwork(this,theme.pickArt,palette));
    }
    private void header(LinearLayout bar) {
        boolean wrap=getResources().getConfiguration().screenWidthDp<259+94*getResources().getConfiguration().fontScale;
        LinearLayout identity=bar;
        if(wrap){bar.setOrientation(LinearLayout.VERTICAL);identity=row(bar);}
        ImageView emblem=new ImageView(this);
        styleEmblem(emblem);
        identity.addView(emblem,dp(36),dp(36));
        LinearLayout branding=column();weight(identity,branding);pad(branding,7,0);
        ThemeWordmark title=new ThemeWordmark(this,palette);
        branding.addView(title,new LinearLayout.LayoutParams(-1,dp(36)));
        if(design==null && !shortWindow())label(branding,I18n.t("Afinador de instrumentos"),12,MUTED);
        if(wrap){bar=row(bar);bar.setGravity(Gravity.END);}
        pitchBlackButton(bar);
        ImageButton star=icon(bar,theme.favoriteIcon,I18n.t("Favorito"),this::favorites);
        int activeFavorite=favorites.active(family,variant,tuning);
        if(activeFavorite>=0){
            star.setSelected(true);star.setContentDescription(I18n.t("Favorito activo · ")+favorites.entries.get(activeFavorite).name);
        }
        icon(bar,theme.toneIcon,I18n.t("Tocar nota de referencia"),this::playReference);
        icon(bar,theme.settingsIcon,I18n.t("Ajustes"),this::settings);
    }

    private void references(boolean steel){
        String[] titles=steel?new String[]{I18n.t("Retrato del grupo"),I18n.t("Portada azul")}:new String[]{I18n.t("Fotografía del grupo"),I18n.t("Dragón y nubes")};
        int[] images=steel?new int[]{R.drawable.cyc_group,R.drawable.cyc_cover}:new int[]{R.drawable.ladth_group,R.drawable.ladth_sketch};
        dialog(I18n.t("Imágenes de referencia")).setItems(titles,(d,i)->{
            ImageView full=new ImageView(this);
            full.setImageResource(images[i]);
            full.setScaleType(ImageView.ScaleType.FIT_CENTER);
            full.setAdjustViewBounds(true);
            full.setBackgroundColor(PANEL);
            if(!steel && i==1)full.setColorFilter(INK);
            full.setContentDescription(titles[i]);
            dialog(titles[i]).setView(full).setNegativeButton(I18n.t("Cerrar"),null).show();
        }).show();
    }
    private void render() {
        if(target==0)guidedListening=false;
        String profileKey=family+"/"+variant+"/"+tuning+"/"+reference+"/"+tolerance+"/"+java.util.Arrays.toString(profile().notes);
        if(!profileKey.equals(roundKey)){
            guidedListening=false;
            pair=null;
            round.reset();
            roundKey=profileKey;
        }
        syncTaskAppearance();
        palette=new Appearance(theme,light,day,deep);
        design=DialDesign.forTheme(theme);
        BG=palette.background; PANEL=palette.panel; INK=palette.ink; MUTED=palette.muted; accent=palette.accent;
        int systemUi=day?View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR:0;
        if(day && android.os.Build.VERSION.SDK_INT>=26)systemUi|=View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        getWindow().getDecorView().setSystemUiVisibility(systemUi);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(day && android.os.Build.VERSION.SDK_INT<26?0xff111111:BG);
        TunerViewport scroll=new TunerViewport(this); scroll.setFillViewport(true);
        int priorScroll=page!=null && page.getParent() instanceof ScrollView?((ScrollView)page.getParent()).getScrollY():0;
        LinearLayout screen=column();
        screen.setBackground(hardware(InstrumentHardware.Surface.CASE,BG,0));
        screen.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        if(android.os.Build.VERSION.SDK_INT>=30){
            screen.setOnApplyWindowInsetsListener((v,insets)->{
                android.graphics.Insets safe=insets.getInsets(android.view.WindowInsets.Type.systemBars() |
                    android.view.WindowInsets.Type.displayCutout() | android.view.WindowInsets.Type.ime());
                v.setPadding(safe.left,safe.top,safe.right,safe.bottom);
                return insets;
            });
        }else screen.setFitsSystemWindows(true);
        page=column();
        int margin=Math.max(12,(getResources().getConfiguration().screenWidthDp-1120)/2);
        pad(page,margin,8); scroll.addView(page); setContentView(screen);
        header(row(page));
        space(page,6);
        LinearLayout instrumentPane=page,meterPane=page;
        if(upper!=null){
            LinearLayout glass=column();
            glass.setBackground(hardware(InstrumentHardware.Surface.CASE,BG,0));
            glass.setGravity(Gravity.CENTER_VERTICAL);pad(glass,12,8);
            upper.setContentView(glass);meterPane=glass;
        }else if(twoPanes()){
            LinearLayout panes=row(page);panes.setGravity(Gravity.TOP);
            meterPane=column();weight(panes,meterPane);
            panes.addView(new View(this),dp(12),1);
            instrumentPane=column();weight(panes,instrumentPane);
        }
        LinearLayout face=card(meterPane);
        LinearLayout top=row(face);
        top.setBaselineAligned(false);
        status=meterLabel(top,12,accent,I18n.t("●  ESCUCHANDO"),I18n.t("○  EN PAUSA")); stretch(status);
        int faceWidth=dp(paneWidthDp())-face.getPaddingLeft()-face.getPaddingRight();
        int headerWidth=faceWidth-top.getPaddingLeft()-top.getPaddingRight();
        boolean splitHeader=status.getPaint().measureText(I18n.t("●  ESCUCHANDO")+I18n.t("Entre dos cuerdas")+"▁▂▃▄▅")+dp(24)>headerWidth;
        LinearLayout stateRow=splitHeader?row(face):top;
        stabilityLine=splitHeader?stateRow:null;
        stability=meterLabel(stateRow,12,MUTED,I18n.t("Entre dos cuerdas"));pad(stability,8,0);
        stability.setSingleLine(true);
        stability.setWidth((int)Math.ceil(stability.getPaint().measureText(I18n.t("Entre dos cuerdas")))+dp(16));
        level=meterLabel(top,12,accent,"▁▂▃▄▅");
        level.setWidth((int)Math.ceil(5*Math.max(level.getPaint().measureText("▅"),level.getPaint().measureText("·"))));
        float fontScale=getResources().getConfiguration().fontScale;
        FrameLayout dial=new FrameLayout(this);
        boolean besideDial=upper==null && compactPortrait() && fontScale<=1.2f;
        LinearLayout display=besideDial?row(face):face;
        if(upper!=null){
            android.util.DisplayMetrics metrics=upper.getContext().getResources().getDisplayMetrics();
            int size=Math.min(metrics.widthPixels*9/20,Math.round(metrics.heightPixels*.54f));
            face.addView(dial,-1,size);
        }
        else if(besideDial)display.addView(dial,new LinearLayout.LayoutParams(0,dp(82),1.55f));
        else face.addView(dial,-1,dp(Math.min(shortWindow()?110:160,Math.round((paneWidthDp()-24)*.45f))));
        if(upper==null && !twoPanes() && !besideDial && appearancePanel==null && !editingProfile)
            scroll.fitDial(dial,dp(110),dp(Math.min(250,Math.round((paneWidthDp()-24)*.55f))));
        meter=new Meter(this,palette,tolerance,design);meter.setEffects(dialEffects());dial.addView(meter,-1,-1);
        LinearLayout values=column();
        if(besideDial){
            display.addView(new View(this),dp(3),1);
            display.addView(values,new LinearLayout.LayoutParams(0,-2,1));
        }else{
            space(face,4);face.addView(values,-1,-2);
        }
        values.setBackground(hardware(InstrumentHardware.Surface.WELL,palette.tile,7));
        pad(values,besideDial?2:10,3);
        values.setOrientation(LinearLayout.HORIZONTAL);
        values.setGravity(Gravity.CENTER_VERTICAL);
        values.setBaselineAligned(false);
        note=label(values,"—",besideDial?30:56,accent);
        note.setTypeface(design!=null?design.title:Typeface.create(palette.bosque?"sans-serif-condensed":"monospace",Typeface.BOLD));
        note.setIncludeFontPadding(false);
        note.setGravity(Gravity.CENTER);
        note.setSingleLine(true);
        if(android.os.Build.VERSION.SDK_INT>=28)note.setFallbackLineSpacing(false);
        // Choose the size once for this window and notation, including accidentals and octave.
        float widestNote=0;
        for(int midi=0;midi<128;midi++)widestNote=Math.max(widestNote,note.getPaint().measureText(noteName(midi)));
        int available=faceWidth-values.getPaddingLeft()-values.getPaddingRight();
        if(besideDial)available=Math.round((faceWidth-dp(3))/2.55f)-values.getPaddingLeft()-values.getPaddingRight();
        android.graphics.Paint metricFont=new android.graphics.Paint();
        metricFont.setTypeface(Typeface.MONOSPACE);
        metricFont.setTextSize(android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP,16,getResources().getDisplayMetrics()));
        int metricWidth=Math.max(available/2,(int)Math.ceil(metricFont.measureText("−8888.8 cents"))+dp(12));
        boolean splitReadout=!besideDial && available-metricWidth>=dp(62);
        if(splitReadout){
            stretch(note);
            available-=metricWidth;
        }else{
            values.setOrientation(LinearLayout.VERTICAL);
            note.setLayoutParams(new LinearLayout.LayoutParams(-1,-2));
        }
        if(widestNote>available && available>0)
            note.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,note.getTextSize()*available/widestNote);
        note.setHeight(note.getLineHeight());
        LinearLayout metrics=row(values);
        metrics.setBaselineAligned(false);
        metrics.setGravity(Gravity.CENTER);
        reading=label(metrics,"",besideDial?13:16,INK);
        detail=label(metrics,"",besideDial?13:16,MUTED);
        for(TextView metric:new TextView[]{reading,detail}){
            pad(metric,besideDial?0:6,0);
            metric.setGravity(Gravity.CENTER);
            metric.setFontFeatureSettings("tnum");
            metric.setSingleLine(true);
        }
        if(splitReadout)metrics.setLayoutParams(new LinearLayout.LayoutParams(metricWidth,-2));
        metrics.setOrientation(LinearLayout.VERTICAL);
        reading.setTypeface(Typeface.MONOSPACE);detail.setTypeface(Typeface.MONOSPACE);
        LinearLayout hints=row(face);pad(hints,6,2);
        hints.setBackground(hardware(InstrumentHardware.Surface.WELL,palette.tile,8));
        guidance=new TextView(this){
            @Override public void setText(CharSequence text,TextView.BufferType type){
                String full=text==null?"":text.toString(),shortText=full;
                if(full.equals(I18n.t("Toca una sola nota")))shortText="♪  1";
                else if(full.equals(I18n.t("Escuchando la nota…")))shortText="♪  …";
                else if(full.equals(I18n.t("✓  AFINADO")))shortText="✓  "+I18n.t("Afinado");
                else if(full.equals(I18n.t("↓  GRAVE · Aumenta la tensión")) || full.equals(I18n.t("↓  GRAVE · Sube el tono")))shortText="↗  "+I18n.t("GRAVE");
                else if(full.equals(I18n.t("↑  AGUDO · Disminuye la tensión")) || full.equals(I18n.t("↑  AGUDO · Baja el tono")))shortText="↘  "+I18n.t("AGUDO");
                setContentDescription(full);super.setText(shortText,type);
            }
        };
        guidance.setTextSize(13);guidance.setTextColor(accent);guidance.setGravity(Gravity.CENTER_VERTICAL);
        guidance.setMaxLines(2);guidance.setEllipsize(android.text.TextUtils.TruncateAt.END);
        guidance.setMinHeight(dp(32));hints.addView(guidance,new LinearLayout.LayoutParams(0,-2,1));
        guidance.setOnLongClickListener(v->{notice(guidance.getContentDescription().toString());return true;});
        objective=label(hints,"",13,MUTED);stretch(objective);objective.setSingleLine(true);
        objective.setEllipsize(android.text.TextUtils.TruncateAt.END);objective.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
        objective.setOnLongClickListener(v->{notice(objective.getContentDescription()==null?objective.getText().toString():objective.getContentDescription().toString());return true;});
        LinearLayout controlPane=upper==null?meterPane:page;
        // Retained only as an internal start action for existing guided flows; never attached to UI.
        action=new Button(this);action.setOnClickListener(v->ensureMicrophone(true));
        if(instrumentPane==page)space(page,8);
        LinearLayout bank=card(instrumentPane);
        int count=profile().notes.length;
        PegLayout pegs=PegLayout.forInstrument(instrument().name,count,instrument().variants[variant].equals("Eléctrico"));
        boolean compactSelector=!editingProfile && !twoPanes() && fontScale<=1.2f;
        LinearLayout profileBar=compactSelector?row(bank):bank;
        LinearLayout profile=bank;
        if(compactSelector){profile=column();weight(profileBar,profile);}
        profileSelector(profile);
        tuningModes(compactSelector?profileBar:bank,pegs,compactSelector);
        space(bank,4);
        stringInstrument=pegs!=null;
        updateMicTarget(stringInstrument);
        headstock=null;
        if(pegs!=null){
            String[] layouts=stringViews(pegs);
            String key=pegLayoutKey(count);
            int stored=prefs.getInt(key,1);
            headLayout=pegs.restoredChoice(stored);
            if(stored!=headLayout)prefs.edit().putInt(key,headLayout).apply();

        }
        piano=null;
        if(isPiano()){
            piano=new PianoKeys(bank,m->selectTarget(m-20),target>0?target+20:60);
            stringRow=null;
        }else if(pegs!=null && headLayout!=0){
            headstock=addHeadstock(bank,pegs);
            stringRow=headstock;
        }else if(isDrums()){
            stringRow=addDrumKit(bank);
        }else if(InstrumentModel.board(instrument().name)){
            stringRow=addInstrumentBoard(bank);
        }else{
            HorizontalScrollView strip=new HorizontalScrollView(this);strip.setHorizontalScrollBarEnabled(false);
            strip.setFillViewport(true);bank.addView(strip,-1,-2);
            stringRow=new LinearLayout(this);strip.addView(stringRow);
        }
        for(int i=0;piano==null && i<profile().notes.length;i++){
            final int index=i+1; TextView chip=pegButton(index,headstock!=null && headstock.stringsView);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,dp(48),1); lp.setMargins(dp(1),0,dp(1),0);
            if(headstock==null && !isDrums() && !(stringRow instanceof InstrumentBoard))stringRow.addView(chip,lp);else stringRow.addView(chip);
            chip.setOnClickListener(v->{
                if(pair!=null){
                    if((index-1)/2!=pair.first/2)startPair(index-1);
                    else if(!listening)action.performClick();
                    return;
                }
                selectTarget(index);
                if(headstock!=null)headstock.pluck(index-1,REFERENCE_TONE_MS);
            });
        }
        if(pair!=null){
            LinearLayout steps=row(upper==null?face:bank);
            Button repeat=button(steps,I18n.t("Volver a medir"),palette.tile,INK);stretch(repeat);
            repeat.setOnClickListener(v->startPair(pair.first));
            boolean last=pair.first+2>=count;
            nextPair=button(steps,last?I18n.t("Finalizar"):I18n.t("Siguiente par"),palette.fill,palette.onFill);stretch(nextPair);
            nextPair.setOnClickListener(v->{
                if(last){pair=null;render();notice(I18n.t("Medición de pares finalizada"));}
                else startPair(pair.first+2);
            });
        }
        LinearLayout footer=row(bank);
        if(pair!=null)footer.setVisibility(View.GONE);
        progress=label(footer,"",13,MUTED);stretch(progress);
        restart=button(footer,I18n.t("Reiniciar"),PANEL,INK);
        restart.setLayoutParams(new LinearLayout.LayoutParams(-2,-2));
        restart.setOnClickListener(v->{round.reset();if(guidedListening){target=1;waitForRelease=false;save();render();return;}refreshRound();int current=highlighted;highlighted=-2;highlight(current,chipState);});
        refreshRound();
        highlighted=-2; chipState=-1;
        if (instrument().name.equals("Batería"))
            label(page,I18n.t("Golpea un solo parche a la vez. Las notas del perfil sirven de referencia. En batería electrónica, usa el altavoz del módulo."),14,MUTED);
        resetFace();
        if(appearancePanel!=null){
            if(!listening){
                int index=target>0?target-1:0;
                int midi=profile().notes[index];
                note.setText(noteName(midi));setDeviation(0);highlight(index,2);
                reading.setText(String.format(Locale.getDefault(),"%.2f Hz",PitchTracker.frequency(midi,reference)));
                detail.setText("0 cents");showFeedback(I18n.t("Muestra de afinación"));
            }
            appearancePanel.addDock(screen);
        }
        if(appearancePanel==null)addPracticeDock(screen);
        status.setOnClickListener(v->ensureMicrophone(true));
        if(priorScroll>0)scroll.post(()->scroll.scrollTo(0,priorScroll));
        if(advancedWindow!=null)refreshAdvanced();
        if(pb!=null && pb.window.isShowing())pb.select(pb.tab);
        updateScreenAwake();
    }
    private void openEar(){
        if(earPanel!=null)return;
        if(guidedListening)round.interrupt();
        if(pair!=null){pair.interrupt();tracker.reset();}
        earPanel=new EarPanel();earPanel.show();
    }
    private void addPracticeDock(LinearLayout screen){
        LinearLayout dock=column();
        LinearLayout.LayoutParams dockSize=new LinearLayout.LayoutParams(-1,-2);
        int edge=dp(Math.max(12,(getResources().getConfiguration().screenWidthDp-1120)/2));
        dockSize.setMargins(edge,dp(4),edge,dp(8));screen.addView(dock,dockSize);pad(dock,6,5);
        dock.setBackground(hardware(InstrumentHardware.Surface.PANEL,PANEL,12));
        View line=new View(this);line.setBackgroundColor(Appearance.mix(palette.border,accent,.35));dock.addView(line,-1,dp(1));
        LinearLayout tools=row(dock);
        Button ear=button(tools,I18n.t("Afinar de oído"),palette.tile,INK);stretch(ear);
        buttonIcon(ear,I18n.t("De oído"),theme.toneIcon,headerLight());
        ear.setContentDescription(I18n.t("Afinar de oído"));ear.setOnClickListener(v->openEar());
        Button referenceKey=button(tools,reference+" Hz",PANEL,accent);
        referenceKey.setContentDescription(I18n.t("Referencia ")+noteName(69));referenceKey.setOnClickListener(v->editReference());
        Button toleranceKey=button(tools,centRange(tolerance),PANEL,accent);
        for(Button key:new Button[]{ear,referenceKey,toleranceKey}){
            LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(0,-2,key==ear?1.3f:1);
            size.setMargins(dp(3),dp(4),dp(3),0);key.setLayoutParams(size);
            key.setBackground(feedback(palette.tile,8));
            key.setMinWidth(0);key.setTextSize(14);pad(key,4,0);
        }
        toleranceKey.setContentDescription(I18n.t("Ajustes avanzados"));toleranceKey.setOnClickListener(v->openAdvanced());
    }
    private void ensureMicrophone(boolean explicit){
        if(!visible)return;
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED){startListening();return;}
        if(!prefs.getBoolean("micPermissionAsked",false) || (explicit && shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO))){
            prefs.edit().putBoolean("micPermissionAsked",true).apply();
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},1);
        }else if(explicit){
            startActivity(new android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                android.net.Uri.parse("package:"+getPackageName())));
        }else{status.setText(I18n.t("Sin permiso"));showFeedback(I18n.t("Habilita el micrófono en Ajustes"));}
    }
    // Measure wrapping at the actual width and font scale, independently of the incoming pitch.
    private TextView meterLabel(LinearLayout parent,int sp,int color,String... samples){
        TextView field=new TextView(this){
            private int measuredWidth=-1,reservedHeight;
            @Override protected void onMeasure(int widthSpec,int heightSpec){
                int width=Math.max(1,MeasureSpec.getSize(widthSpec)-getPaddingLeft()-getPaddingRight());
                if(width!=measuredWidth){
                    measuredWidth=width;
                    reservedHeight=0;
                    for(String sample:samples){
                        android.text.StaticLayout layout=android.text.StaticLayout.Builder.obtain(sample,0,sample.length(),
                            getPaint(),width).setBreakStrategy(getBreakStrategy())
                            .setHyphenationFrequency(getHyphenationFrequency()).build();
                        reservedHeight=Math.max(reservedHeight,layout.getHeight());
                    }
                    reservedHeight+=getPaddingTop()+getPaddingBottom();
                }
                super.onMeasure(widthSpec,MeasureSpec.makeMeasureSpec(reservedHeight,MeasureSpec.EXACTLY));
            }
        };
        field.setTextSize(sp);field.setTextColor(color);parent.addView(field);return field;
    }
    private int instrumentIcon(){
        switch(InstrumentModel.kind(instrument().name)){
            case WIND:return R.drawable.ic_wind;
            case PERCUSSION:return R.drawable.ic_percussion;
            case ZITHER:return R.drawable.ic_zither;
            case KEYBOARD:return R.drawable.ic_keyboard;
            default:return isDrums()?R.drawable.ic_percussion:instrument().name.equals("Arpa")?R.drawable.ic_zither:R.drawable.ic_instrument;
        }
    }
    private void profileSelector(LinearLayout panel){
        LinearLayout bar=row(panel);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setMinimumHeight(dp(48));
        ImageView emblem=new ImageView(this);
        emblem.setImageDrawable(AnalogAsset.glyph(this,instrumentIcon(),palette,accent));
        if(!compactPortrait())bar.addView(emblem,dp(26),dp(26));
        LinearLayout summary=column();weight(bar,summary);pad(summary,10,2);
        if(compactPortrait() && !editingProfile)label(summary,I18n.t("Cambiar instrumento"),12,accent);
        TextView name=label(summary,editingProfile?I18n.t("Perfil de afinación"):
            I18n.t(instrument().name)+(compactPortrait()?" ⌄":""),18,INK);
        name.setTypeface(design==null?Typeface.DEFAULT_BOLD:design.title);
        if(!editingProfile){
            label(summary,I18n.t(instrument().variants[variant])+" · "+profile().title(latinNotes),14,INK);
            if(tuning<0)bold(label(summary,I18n.t("Afinación propia"),12,accent));
        }
        if(editingProfile || !compactPortrait()){
            TextView edit=label(bar,editingProfile?I18n.t("Listo"):I18n.t("Cambiar"),14,accent);bold(edit);
            pad(edit,10,6);edit.setBackground(hardware(InstrumentHardware.Surface.KEY,palette.tile,12));
        }
        bar.setContentDescription(editingProfile?I18n.t("Listo, cerrar configuración"):
            I18n.t("Cambiar · ")+I18n.t(instrument().name)+" · "+I18n.t(instrument().variants[variant])+" · "+
            profile().title(latinNotes)+(tuning<0?I18n.t(" · Afinación propia"):""));
        bar.setBackground(feedback(PANEL,12));bar.setFocusable(true);
        bar.setOnClickListener(v->{editingProfile=!editingProfile;render();});
        if(!editingProfile)return;
        boolean compact=paneWidthDp()<356 ||
            getResources().getConfiguration().fontScale>1.15f;
        LinearLayout first=row(panel);
        tile(first,I18n.t("Instrumento"),I18n.t(instrument().name),()->{
            java.util.ArrayList<ProfileOption> options=new java.util.ArrayList<>();
            for(String group:new String[]{"Cuerdas","Cítaras y steel","Percusión afinable","Vientos","Teclados y cromático"}){
                options.add(new ProfileOption(null,I18n.t(group),null));
                for(int i=0;i<Catalog.ALL.length;i++)if(InstrumentModel.category(Catalog.ALL[i].name).equals(group))
                    options.add(new ProfileOption(i,I18n.t(Catalog.ALL[i].name),I18n.t(Catalog.ALL[i].variants[0])));
            }
            profileDialog(I18n.t("Instrumento"),options,family,i->{
                if(i!=family){family=i;variant=tuning=target=0;}
            }).show();
        });
        tile(compact?row(panel):first,I18n.t("Variante"),I18n.t(instrument().variants[variant]),instrument().variants.length==1?null:()->{
            java.util.ArrayList<ProfileOption> options=new java.util.ArrayList<>();
            for(int i=0;i<instrument().variants.length;i++)options.add(new ProfileOption(i,I18n.t(instrument().variants[i]),null));
            profileDialog(I18n.t("Variante"),options,variant,i->variant=i).show();
        });
        tile(row(panel),tuning<0?I18n.t("Afinación propia"):I18n.t("Afinación"),profile().title(latinNotes),
            instrument().profiles.length>1 || canCustomize()?this::chooseTuning:null);
        button(panel,I18n.t("Guía de este instrumento"),palette.tile,INK).setOnClickListener(v->instrumentGuide());
    }

    private PianoKeys piano;
    private boolean isPiano(){return instrument().name.equals("Piano");}

    private final class PianoKeys extends HorizontalScrollView {
        private final TextView[] keys=new TextView[88];
        private FrameLayout board;
        private boolean fillHeight;
        void fillAvailableHeight(){
            fillHeight=true;
            setLayoutParams(new LinearLayout.LayoutParams(-1,dp(240)));
            setMinimumHeight(dp(110));requestLayout();
            View parent=(View)getParent();
            parent.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
                int height=Math.max(dp(110),Math.min(dp(360),Math.min(Math.round((r-l)*.92f),Math.round((b-t)*.63f))));
                if(getLayoutParams().height!=height){getLayoutParams().height=height;requestLayout();}
            });
        }
        @Override protected void onMeasure(int widthSpec,int heightSpec){
            if(fillHeight && board!=null && MeasureSpec.getMode(heightSpec)!=MeasureSpec.UNSPECIFIED){
                int height=Math.max(dp(96),MeasureSpec.getSize(heightSpec)-dp(6));
                board.getLayoutParams().height=height;
                for(int i=0;i<keys.length;i++)if(keys[i]!=null){
                    keys[i].getLayoutParams().height=raised(i+21)?Math.round(height*.61f):height;
                }
            }
            super.onMeasure(widthSpec,heightSpec);
        }
        private int sounding=-1,chosen=-1;
        private final int whiteWidth=dp(42);
        private boolean raised(int midi){
            int pitch=midi%12;
            return pitch==1 || pitch==3 || pitch==6 || pitch==8 || pitch==10;
        }
        PianoKeys(LinearLayout parent,Selection touch,int center){
            this(parent,touch,center,104);
        }
        PianoKeys(LinearLayout parent,Selection touch,int center,int keyHeight){
            super(MainActivity.this);
            board=new FrameLayout(MainActivity.this);
            board.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            board.setBackgroundColor(InstrumentFinish.enabled(theme)?InstrumentFinish.wood(theme):0xff202024);
            addView(board,new HorizontalScrollView.LayoutParams(52*whiteWidth,dp(keyHeight)));
            parent.addView(this,-1,dp(keyHeight+6));
            for(int layer=0;layer<2;layer++){
                int whites=0;
                for(int i=0;i<88;i++){
                    final int midi=i+21;
                    boolean black=raised(midi);
                    if(black==(layer==1)){
                        TextView key=new TextView(MainActivity.this);
                        keys[i]=key;
                        key.setGravity(Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
                        key.setPadding(0,0,0,dp(7));key.setTextSize(black?10:12);
                        key.setSingleLine();key.setText(noteName(midi));
                        key.setContentDescription(I18n.t("Tecla ")+(i+1)+" · "+noteName(midi));
                        key.setFocusable(true);
                        FrameLayout.LayoutParams pos=new FrameLayout.LayoutParams(black?whiteWidth*2/3:whiteWidth-1,dp(black?Math.round(keyHeight*.61f):keyHeight));
                        pos.leftMargin=whites*whiteWidth-(black?pos.width/2:0);
                        board.addView(key,pos);key.setOnClickListener(v->touch.select(midi));
                        paintKey(midi);
                        showProgress(i);
                    }
                    if(!black)whites++;
                }
            }
            getViewTreeObserver().addOnGlobalLayoutListener(new android.view.ViewTreeObserver.OnGlobalLayoutListener(){
                @Override public void onGlobalLayout(){
                    getViewTreeObserver().removeOnGlobalLayoutListener(this);reveal(center);
                }
            });
        }
        void showProgress(int index){
            if(index<0 || index>=keys.length)return;
            String name=noteName(index+21);
            boolean verified=round.confirmed.get(index);
            TextView key=keys[index];
            // Keep the note full-width even on narrow black keys.
            if(verified!=(key.getCompoundDrawables()[3]!=null)){
                key.setCompoundDrawables(null,null,null,verified?TuningBadge.create(MainActivity.this,palette,dp(16)):null);
            }
            keys[index].setContentDescription(I18n.t("Tecla ")+(index+1)+" · "+name+(verified?I18n.t(" · Verificada"):""));
        }
        private void reveal(int midi){
            TextView key=keys[midi-21];
            post(()->{int left=key.getLeft(),right=key.getRight();
                if(left<getScrollX() || right>getScrollX()+getWidth())scrollTo((left+right-getWidth())/2,0);
            });
        }
        private void paintKey(int midi){
            if(midi<21 || midi>108)return;
            TextView key=keys[midi-21];
            boolean black=raised(midi),lit=midi==sounding,goal=midi==chosen;
            int top=lit?palette.fill:black?0xff15171a:0xfff4f0e7;
            int bottom=lit?Appearance.mix(top,accent,.22):black?0xff404246:0xffd6d0c3;
            if(!lit && InstrumentFinish.enabled(theme)){
                boolean digital=instrument().variants[variant].contains("Digital") || instrument().variants[variant].contains("Eléctric");
                int tint=black?InstrumentFinish.wood(theme):InstrumentFinish.metal(theme);
                top=Appearance.mix(top,tint,black?.42:digital?.06:.14);
                bottom=Appearance.mix(bottom,tint,black?.34:.16);
            }
            GradientDrawable surface=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{top,bottom});
            surface.setCornerRadius(dp(3));surface.setStroke(dp(goal?3:1),goal?accent:black?0xff101214:0xffa09b91);
            key.setSelected(goal);key.setActivated(lit);key.setBackground(surface);
            key.setTextColor(lit?palette.onFill:black?0xfffafafa:0xff282624);
        }
        void mark(int signal,int goal){
            if(signal==sounding && goal==chosen)return;
            int oldSound=sounding,oldGoal=chosen;sounding=signal;chosen=goal;
            paintKey(oldSound);paintKey(oldGoal);paintKey(signal);paintKey(goal);
            int focus=signal>=21 && signal<=108?signal:goal;
            if(focus>=21 && focus<=108)reveal(focus);
        }
    }

    private boolean isDrums(){ return instrument().name.equals("Batería"); }

    private DrumKit addDrumKit(LinearLayout parent){
        DrumKit kit=new DrumKit();
        parent.addView(kit,-1,-2);
        return kit;
    }

    // Player's view. Catalog order is floor, middle, high in both orientations.
    private final class DrumKit extends android.view.ViewGroup {
        private final DrumKitArt art=new DrumKitArt();
        DrumKit(){super(MainActivity.this);setWillNotDraw(false);}
        @Override protected void onMeasure(int ws,int hs){
            int width=MeasureSpec.getSize(ws),height=dp(180);
            for(int i=0;i<getChildCount();i++){
                View pad=getChildAt(i);
                int w=Math.round(width*(i>=3?.23f:i==0?.28f:.265f));
                int wSpec=MeasureSpec.makeMeasureSpec(w,MeasureSpec.EXACTLY);
                pad.measure(wSpec,MeasureSpec.UNSPECIFIED);
                int h=Math.max(dp(48),pad.getMeasuredHeight());
                pad.measure(wSpec,MeasureSpec.makeMeasureSpec(h,MeasureSpec.EXACTLY));
                height=Math.max(height,(int)Math.ceil(h*3.6));
            }
            setMeasuredDimension(width,height);
        }
        @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
            for(int i=0;i<getChildCount();i++){
                View pad=getChildAt(i);
                float x=DrumKitArt.X[i]/(float)DrumKitArt.WIDTH;
                int left=Math.round(getWidth()*(leftHanded?1-x:x))-pad.getMeasuredWidth()/2;
                int top=Math.round(getHeight()*DrumKitArt.Y[i]/(float)DrumKitArt.HEIGHT)-pad.getMeasuredHeight()/2;
                pad.layout(left,top,left+pad.getMeasuredWidth(),top+pad.getMeasuredHeight());
            }
        }
        @Override protected void onDraw(android.graphics.Canvas c){
            int active=-1;
            for(int i=0;i<getChildCount();i++)if(getChildAt(i).isSelected())active=i;
            c.save();
            c.scale(getWidth()/(float)DrumKitArt.WIDTH,getHeight()/(float)DrumKitArt.HEIGHT);
            art.draw(c,palette,leftHanded,active,active>=0 && getChildAt(active).isActivated(),instrument().variants[variant].contains("Electrónica"));
            c.restore();
        }
        void style(TextView pad,boolean active,boolean lit){
            pad.setSelected(active);pad.setActivated(lit);
            int ink=INK;
            if(InstrumentFinish.enabled(theme) && indexOfChild(pad)>=0 && indexOfChild(pad)<4)
                ink=instrument().variants[variant].contains("Electrónica")?0xfff4f0e7:0xff272b30;
            pad.setTextColor(lit?palette.onFill:ink);
            invalidate();
        }
    }
    private String[] stringViews(PegLayout pegs){
        return pegs.choices();
    }
    private String pegLayoutKey(int count){
        return instrument().name.equals("Guitarra") && count==6?"headLayout":"pegLayout/"+family+"/"+variant+"/"+count;
    }

    private Headstock addHeadstock(LinearLayout bank,PegLayout pegs){
        int posts=pegs.leftCounts[Math.max(1,pegs.restoredChoice(headLayout))-1];
        Headstock view=new Headstock(this,palette,pegs,posts,leftHanded,false,
            instrument().name,instrument().variants[variant],profile().notes);
        view.setBackground(hardware(InstrumentHardware.Surface.WELL,palette.tile,10));
        if(InstrumentPortrait.strings(instrument().name))view.attachPortrait(addPortrait(bank,false));
        if(view.usesRail()){
            HorizontalScrollView rail=new HorizontalScrollView(this);rail.setFillViewport(true);bank.addView(rail,-1,-2);rail.addView(view);
            if(leftHanded && target==0)rail.post(()->rail.fullScroll(View.FOCUS_RIGHT));
        }else if(pegs.strings>8){
            TextView hint=label(bank,I18n.t("Desliza el clavijero para explorar"),12,MUTED);
            hint.setGravity(Gravity.CENTER);
            ScrollView area=new ScrollView(this);area.setFillViewport(false);area.setNestedScrollingEnabled(true);
            int height=Math.max(144,Math.min(210,Math.round(getResources().getConfiguration().screenHeightDp*.28f)));
            bank.addView(area,-1,dp(height));area.addView(view,-1,-2);
        }else bank.addView(view,-1,-2);
        return view;
    }
    private TextView pegButton(int index,boolean stringLine){
        TextView chip=new TextView(this); chip.setGravity(Gravity.CENTER);
        chip.setFocusable(true);
        boolean verified=pair==null && round.confirmed.get(index-1);
        setPegLabel(chip,index,"",verified,stringLine);
        chip.setTextSize(14);chip.setIncludeFontPadding(false);chip.setMinWidth(dp(48));pad(chip,2,1);
        chip.setContentDescription(position(index)+" · "+noteName(profile().notes[index-1])+(verified?I18n.t(" · Verificada"):""));
        return chip;
    }
    private void stylePeg(TextView peg,boolean active,boolean lit){
        if(peg.getParent() instanceof Headstock && ((Headstock)peg.getParent()).stringsView){
            Headstock scope=(Headstock)peg.getParent();
            int index=scope.indexOfChild(peg);
            boolean verified=scope.confirmed(index);
            peg.setSelected(active);peg.setActivated(lit || verified);
            peg.setTextColor(active || verified?scope.stringColor(index):INK);
            return;
        }
        peg.setSelected(active);
        peg.setTextColor(lit?palette.onFill:active?accent:INK);
        peg.setActivated(lit);
        if(peg.getBackground()!=null)return;
        StateListDrawable surface=new StateListDrawable();
        surface.addState(new int[]{android.R.attr.state_activated},keySurface(palette.fill,16));
        surface.addState(new int[]{android.R.attr.state_selected},keySurface(palette.tile,16));
        surface.addState(new int[]{},feedback(PANEL,16));
        peg.setBackground(new android.graphics.drawable.InsetDrawable(surface,dp(1),dp(3),dp(1),dp(3)));
    }
    private void setPegLabel(TextView chip,int index,String marker,boolean verified,boolean stringLine){
        String pitch=noteName(profile().notes[index-1]);
        android.text.SpannableString text=new android.text.SpannableString(pitch+(verified?" \uFFFC":marker)+(stringLine?"":"\n"+chipPosition(index)));
        if(verified){
            Drawable seal=TuningBadge.create(this,palette,dp(16));
            text.setSpan(new android.text.style.ImageSpan(seal),pitch.length()+1,pitch.length()+2,
                android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        text.setSpan(new android.text.style.StyleSpan(Typeface.BOLD),0,pitch.length(),0);
        text.setSpan(new android.text.style.RelativeSizeSpan(1.32f),0,pitch.length(),0);
        chip.setText(text);
    }
    private String chipPosition(int i){
        return position(i).replace(I18n.t("Cuerda "),"").replace(I18n.t("Tecla "),"").replace(I18n.t("Orden "),"").replace(I18n.t("Par "),"").replace(I18n.t(" · cuerda "),"·");
    }
    private String position(int i) {
        String name=instrument().name;
        if (name.equals("Batería")) return new String[]{I18n.t("Tom de piso"),I18n.t("Tom medio"),I18n.t("Tom agudo"),I18n.t("Tarola"),I18n.t("Bombo")}[i-1];
        if (name.equals("Cromático")) return I18n.t("Nota ")+noteName(profile().notes[i-1]);
        if (name.equals("Piano")) return I18n.t("Tecla ")+i;
        if(InstrumentModel.kind(name)==InstrumentModel.Kind.WIND)return I18n.t("Escrita")+" "+noteName(profile().notes[i-1]+profile().writtenOffset);
        String course=courseLabel(i);
        if(course!=null)return course+I18n.t(" · cuerda ")+InstrumentModel.member(name,profile().notes.length,i-1);
        return InstrumentModel.label(name,profile().notes.length,i-1);
    }
    private String courseLabel(int index){
        String name=instrument().name;int n=profile().notes.length;
        if(!InstrumentModel.grouped(name,n))return null;
        int course=InstrumentModel.course(name,n,index-1);
        return (name.equals("Bajo sexto") || name.equals("Bajo quinto"))?I18n.t("Par ")+(course+1):
            I18n.t("Orden ")+(InstrumentModel.courses(name,n).length-course);
    }
    private InstrumentBoard addInstrumentBoard(LinearLayout parent){
        InstrumentPortrait portrait=InstrumentModel.kind(instrument().name)==InstrumentModel.Kind.WIND?addPortrait(parent,false):null;
        HorizontalScrollView rail=new HorizontalScrollView(this);rail.setFillViewport(true);
        parent.addView(rail,-1,-2);
        InstrumentBoard board=new InstrumentBoard(this,palette,instrument().name,leftHanded);rail.addView(board);
        board.attachPortrait(portrait);
        return board;
    }
    private InstrumentPortrait addPortrait(LinearLayout parent,boolean expanded){
        InstrumentPortrait art=new InstrumentPortrait(this,palette,instrument().name,instrument().variants[variant],profile().notes,leftHanded);
        int windowHeight=getResources().getConfiguration().screenHeightDp;
        int height=windowHeight<480?100:expanded?220:compactPortrait()?120:150;
        parent.addView(art,-1,dp(height));return art;
    }
    private void instrumentGuide(){
        dialog(I18n.t(instrument().name)).setMessage(I18n.t(InstrumentModel.guidance(instrument().name))+"\n\n"+
            I18n.t("Tono real")+": "+tuningNotes(profile())).setPositiveButton(I18n.t("Cerrar"),null).show();
    }

    interface Selection { void select(int index); }
    private LinearLayout column(){ LinearLayout box=new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); return box; }
    private void pad(View v,int x,int y){v.setPadding(dp(x),dp(y),dp(x),dp(y));}
    private LinearLayout row(LinearLayout parent){LinearLayout r=new LinearLayout(this); r.setGravity(Gravity.CENTER_VERTICAL);parent.addView(r,-1,-2);return r;}
    private void stretch(View v){v.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));}
    private void weight(LinearLayout r,View v){r.addView(v);stretch(v);}
    private void bold(TextView t){t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);}
    private LinearLayout card(LinearLayout parent){
        LinearLayout c=column();pad(c,compactPortrait()?8:12,compactPortrait()?4:9);
        c.setBackground(hardware(InstrumentHardware.Surface.PANEL,PANEL,12));
        parent.addView(c,-1,-2);return c;
    }
    private void pitchBlackButton(LinearLayout bar){
        ImageButton button=icon(bar,R.drawable.ic_pitch_black,"Pitch black",()->openPitchBlack(null));
        pad(button,12,12);
    }
    private int headerLight(){
        // Keep the selected hue readable on both enamel and light porcelain.
        int glow=palette.lampColor;
        for(int step=0;step<20 && Appearance.contrast(glow,palette.tile)<4.5;step++)
            glow=Appearance.mix(glow,day?0xff000000:0xffffffff,.20);
        return glow;
    }
    private Drawable headerFace(boolean selected){
        return new ThemeButtonFace(palette,headerLight(),selected);
    }

    private Drawable headerSurface(){
        StateListDrawable states=new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_selected},headerFace(true));
        states.addState(new int[]{android.R.attr.state_pressed},headerFace(true));
        states.addState(new int[]{android.R.attr.state_focused},headerFace(true));
        states.addState(new int[]{},headerFace(false));
        int glow=headerLight();
        return new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x50000000 | (glow & 0xffffff)),states,headerFace(false));
    }
    private Drawable headerGlyph(int resource,boolean active){
        Drawable shadow=getDrawable(resource).mutate();shadow.setTint(0xff020406);
        Drawable face=AnalogAsset.glyph(this,resource,palette,
            active?Appearance.mix(headerLight(),day?0xff000000:0xffffffff,.28):headerLight());
        android.graphics.drawable.LayerDrawable relief=new android.graphics.drawable.LayerDrawable(new Drawable[]{shadow,face});
        relief.setLayerInset(0,dp(1),dp(1),0,0);
        relief.setLayerInset(1,0,0,dp(1),dp(1));
        return relief;
    }
    private ImageButton icon(LinearLayout row,int resource,String description,Runnable click){
        ImageButton image=new ImageButton(this);
        StateListDrawable glyph=new StateListDrawable();
        glyph.addState(new int[]{android.R.attr.state_selected},headerGlyph(resource,true));
        glyph.addState(new int[]{android.R.attr.state_pressed},headerGlyph(resource,true));
        glyph.addState(new int[]{android.R.attr.state_focused},headerGlyph(resource,true));
        glyph.addState(new int[]{},headerGlyph(resource,false));
        image.setImageDrawable(glyph);pad(image,13,13);
        // A compact 40 dp face retains its 48 dp touch target.
        image.setBackground(new android.graphics.drawable.InsetDrawable(headerSurface(),dp(4)));
        image.setContentDescription(description);
        LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(dp(48),dp(48));
        row.addView(image,size);
        image.setOnClickListener(v->click.run());
        return image;
    }
    private int popupStyle(){
        return day?android.R.style.Theme_Material_Light_Dialog_Alert:android.R.style.Theme_Material_Dialog_Alert;
    }
    private AlertDialog.Builder dialog(String title){
        LinearLayout heading=column();
        heading.setBackground(hardware(InstrumentHardware.Surface.PANEL,PANEL,12));
        LinearLayout line=row(heading);pad(line,16,14);
        ImageView emblem=new ImageView(this);
        styleEmblem(emblem);
        line.addView(emblem,dp(30),dp(30));
        TextView text=label(line,title,21,INK);stretch(text);pad(text,10,0);
        text.setTypeface(design==null?Typeface.DEFAULT_BOLD:design.title);
        if(android.os.Build.VERSION.SDK_INT>=28)text.setAccessibilityHeading(true);
        View rule=new View(this);rule.setBackgroundColor(palette.border);heading.addView(rule,-1,dp(1));
        AlertDialog.Builder builder=new AlertDialog.Builder(this,popupStyle()){
            @Override public AlertDialog create(){
                AlertDialog result=super.create();
                result.setOnShowListener(ignored->{
                    android.view.Window window=result.getWindow();
                    window.setBackgroundDrawable(hardware(InstrumentHardware.Surface.PANEL,PANEL,18));
                    window.getDecorView().setClipToOutline(true);
                    int available=page.getWidth()>0?page.getWidth():dp(getResources().getConfiguration().screenWidthDp);
                    int width=Math.min(dp(480),available-dp(24));
                    window.setLayout(width,android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
                    if(android.os.Build.VERSION.SDK_INT>=28)window.getDecorView().setAccessibilityPaneTitle(title);
                    for(int role:new int[]{AlertDialog.BUTTON_NEGATIVE,AlertDialog.BUTTON_POSITIVE,AlertDialog.BUTTON_NEUTRAL}){
                        Button button=result.getButton(role);
                        if(button!=null){
                            boolean primary=role==AlertDialog.BUTTON_POSITIVE;
                            button.setTextColor(keyInk(primary?palette.onFill:accent));
                            button.setBackground(primary?keySurface(palette.fill,10):feedback(PANEL,10));
                        }
                    }
                    ListView list=result.getListView();
                    if(list!=null){
                        list.setBackground(hardware(InstrumentHardware.Surface.WELL,PANEL,8));
                        list.setDivider(new android.graphics.drawable.ColorDrawable(list.getAdapter() instanceof BaseAdapter && !(list.getAdapter() instanceof ArrayAdapter)?PANEL:palette.border));
                        list.setDividerHeight(1);
                        StateListDrawable highlight=new StateListDrawable();
                        highlight.addState(new int[]{android.R.attr.state_enabled},feedback(PANEL,10));
                        highlight.addState(new int[]{},new android.graphics.drawable.ColorDrawable(0));
                        list.setSelector(highlight);
                        list.setDrawSelectorOnTop(true);
                    }
                });
                return result;
            }
            @Override public AlertDialog.Builder setItems(CharSequence[] items,android.content.DialogInterface.OnClickListener click){
                return setAdapter(popupRows(getContext(),items,-1),click);
            }
            @Override public AlertDialog.Builder setSingleChoiceItems(CharSequence[] items,int checked,android.content.DialogInterface.OnClickListener click){
                return setSingleChoiceItems(popupRows(getContext(),items,checked),checked,click);
            }
        };
        builder.setTitle(title);
        return builder.setCustomTitle(heading);
    }
    private ArrayAdapter<CharSequence> popupRows(android.content.Context ctx,CharSequence[] items,int checked){
        int layout=checked<0?android.R.layout.simple_list_item_1:android.R.layout.simple_list_item_single_choice;
        return new ArrayAdapter<CharSequence>(ctx,layout,items){
            @Override public View getView(int index,View recycled,android.view.ViewGroup parent){
                TextView item=(TextView)super.getView(index,recycled,parent);
                item.setTextColor(index==checked?accent:INK);
                item.setTypeface(index==checked?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);
                if(item instanceof CheckedTextView)((CheckedTextView)item).setCheckMarkTintList(
                    android.content.res.ColorStateList.valueOf(accent));
                return item;
            }
        };
    }
    @SuppressWarnings("deprecation")
    private void notice(String message){
        LinearLayout body=column();body.setBackground(hardware(InstrumentHardware.Surface.PANEL,PANEL,16));
        LinearLayout content=row(body);pad(content,14,10);
        ImageView mark=new ImageView(this);styleEmblem(mark);
        content.addView(mark,dp(22),dp(22));
        TextView caption=label(content,message,15,INK);pad(caption,8,0);
        Toast toast=new Toast(this);toast.setView(body);toast.setDuration(Toast.LENGTH_SHORT);toast.show();
    }
    private enum Mode {
        AUTO("Auto","Modo automático"), MANUAL("Manual","Modo manual"),
        PAIR("Pares","Afinar por pares"), WALK("Recorrido","Escuchar y avanzar");
        final String label,description;
        Mode(String label,String description){this.label=label;this.description=description;}
    }
    private void selectMode(Mode mode){
        switch(mode){
            case AUTO: selectTarget(0);break;
            case MANUAL: selectTarget(target>0?target:1);break;
            case PAIR: startPair(Math.max(0,target-1));break;
            case WALK: toggleGuidedListening();break;
        }
    }
    private void tuningModes(LinearLayout parent,PegLayout pegs,boolean compact){
        java.util.ArrayList<Mode> modes=new java.util.ArrayList<>();
        modes.add(Mode.AUTO);modes.add(Mode.MANUAL);
        if(InstrumentModel.paired(instrument().name,profile().notes.length))modes.add(Mode.PAIR);
        if(pegs!=null && pair==null)modes.add(Mode.WALK);
        Mode selected=pair!=null?Mode.PAIR:guidedListening?Mode.WALK:target>0?Mode.MANUAL:Mode.AUTO;
        if(compact){
            TextView current=label(parent,I18n.t(selected.label)+" ⌄",14,INK);
            pad(current,8,0);current.setMinHeight(dp(48));current.setMinWidth(dp(48));
            current.setGravity(Gravity.CENTER);current.setBackground(keySurface(palette.tile,12));
            current.setContentDescription(I18n.t("Modo de afinación · ")+I18n.t(selected.label));current.setFocusable(true);
            current.setOnClickListener(v->{
                String[] labels=new String[modes.size()];
                for(int i=0;i<labels.length;i++)labels[i]=modes.get(i)==Mode.WALK && guidedListening?I18n.t("Salir del recorrido"):I18n.t(modes.get(i).description);
                dialog(I18n.t("Modo de afinación")).setSingleChoiceItems(labels,modes.indexOf(selected),(d,i)->{
                    d.dismiss();selectMode(modes.get(i));
                }).setNegativeButton(I18n.t("Cerrar"),null).show();
            });
            return;
        }
        int columns=paneWidthDp()-24>=modes.size()*68*getResources().getConfiguration().fontScale?modes.size():2;
        LinearLayout line=row(parent);
        for(int i=0;i<modes.size();i++){
            if(i>0 && i%columns==0){space(parent,3);line=row(parent);}
            if(i%columns!=0)line.addView(new View(this),dp(4),1);
            Mode mode=modes.get(i);boolean active=mode==selected;
            TextView key=label(line,I18n.t(mode.label),14,active?palette.onFill:INK);
            stretch(key);key.setMinHeight(dp(48));key.setGravity(Gravity.CENTER);
            key.setBackground(keySurface(active?palette.fill:PANEL,16));key.setSelected(active);
            key.setContentDescription(mode==Mode.WALK && active?I18n.t("Salir del recorrido"):I18n.t(mode.description));
            key.setFocusable(true);key.setOnClickListener(v->selectMode(mode));
        }
    }
    private void toggleGuidedListening(){
        if(guidedListening){selectTarget(target);return;}
        if(round.confirmed.cardinality()==profile().notes.length)round.reset();
        target=round.confirmed.nextClearBit(0)+1;
        guidedListening=true;waitForRelease=false;
        save();render();
        if(!listening)action.performClick();
    }
    private boolean shortWindow(){
        android.content.res.Configuration c=getResources().getConfiguration();
        return c.screenHeightDp<650*Math.min(1.35f,c.fontScale);
    }
    private boolean compactPortrait(){
        android.content.res.Configuration c=getResources().getConfiguration();
        return shortWindow() && c.screenWidthDp<c.screenHeightDp;
    }
    private boolean shortAudioLabels(){
        return paneWidthDp()<325*getResources().getConfiguration().fontScale;
    }
    private void tile(LinearLayout r,String title,String value,Runnable click){
        LinearLayout c=new LinearLayout(this);c.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);
        lp.setMargins(dp(2),dp(2),dp(2),dp(2));r.addView(c,lp);pad(c,10,6);
        c.setBackground(click!=null?keySurface(palette.tile,11):hardware(InstrumentHardware.Surface.WELL,palette.tile,11));
        int icon=0;
        if(title.equals(I18n.t("Instrumento")))icon=instrumentIcon();
        if(title.equals(I18n.t("Variante")))icon=R.drawable.ic_layers;
        if(title.equals(I18n.t("Afinación")) || title.equals(I18n.t("Afinación propia")))icon=theme.toneIcon;
        if(icon!=0){
            ImageView mark=new ImageView(this);mark.setImageDrawable(AnalogAsset.glyph(this,icon,palette,accent));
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
        if(click!=null){c.setFocusable(true);c.setOnClickListener(v->click.run());}
    }
    private boolean canCustomize(){
        return !instrument().name.equals("Piano") && !instrument().name.equals("Cromático");
    }
    private String editorPitch(int midi){
        return noteName(midi)+(InstrumentModel.kind(instrument().name)==InstrumentModel.Kind.WIND?
            "\n"+I18n.t("Escrita")+" "+noteName(midi+profile().writtenOffset):"");
    }
    private void editCustom(boolean editing){
        int[] values=profile().notes.clone();
        LinearLayout notes=column();
        notes.setFocusableInTouchMode(true);
        pad(notes,14,10);
        TextView nameLabel=label(notes,I18n.t("Nombre de la afinación"),14,INK);bold(nameLabel);
        EditText name=new EditText(this);
        name.setId(View.generateViewId());nameLabel.setLabelFor(name.getId());
        name.setSingleLine();name.setSelectAllOnFocus(editing);
        name.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        name.setHint(I18n.t("Ej. ")+I18n.t(instrument().name)+I18n.t(" en directo"));
        name.setTextColor(INK);name.setHintTextColor(MUTED);
        name.setBackground(inputSurface(12));pad(name,12,8);name.setMinHeight(dp(48));
        if(editing)name.setText(profile().name);
        notes.addView(name,-1,-2);
        space(notes,10);
        boolean paired=InstrumentModel.grouped(instrument().name,values.length);
        TextView[] noteViews=new TextView[values.length];
        View[] cells=new View[values.length];
        TextView concert=label(notes,I18n.t("Tono real")+" · "+I18n.t("Trasponer"),13,MUTED);
        LinearLayout transpose=row(notes);
        for(int delta:new int[]{-12,-1,1,12}){
            Button move=button(transpose,(delta>0?"+":"")+delta,palette.tile,INK);stretch(move);
            move.setContentDescription(I18n.t("Trasponer")+" "+delta+" "+I18n.t("semitonos"));
            move.setOnClickListener(v->{
                if(!TuningEdits.transpose(values,delta)){notice(I18n.t("Fuera del registro A0–C8"));return;}
                for(int j=0;j<values.length;j++){
                    noteViews[j].setText(editorPitch(values[j]));
                    cells[j].setContentDescription(editorPitch(values[j])+I18n.t(" · Cambiar nota"));
                }
            });
        }
        space(notes,8);
        boolean stacked=getResources().getConfiguration().fontScale>1.35f;
        LinearLayout group=null;
        for(int i=0;i<values.length;i++){
            String pos=InstrumentModel.kind(instrument().name)==InstrumentModel.Kind.WIND?I18n.t("Nota ")+(i+1):position(i+1);
            boolean courseStart=i==0 || InstrumentModel.course(instrument().name,values.length,i)!=InstrumentModel.course(instrument().name,values.length,i-1);
            if(paired?courseStart:i%2==0){
                if(paired){
                    TextView course=label(notes,courseLabel(i+1),14,accent);
                    bold(course);pad(course,2,4);
                }
                group=row(notes);
            }else if(stacked || InstrumentModel.member(instrument().name,values.length,i)>2)group=row(notes);
            else group.addView(new View(this),dp(6),1);
            LinearLayout cell=column();weight(group,cell);pad(cell,12,6);
            cell.setMinimumHeight(dp(54));cell.setBackground(keySurface(palette.tile,12));
            String caption=paired?I18n.t("Cuerda ")+InstrumentModel.member(instrument().name,values.length,i):pos;
            label(cell,caption,13,MUTED);
            TextView current=label(cell,editorPitch(values[i]),22,INK);bold(current);noteViews[i]=current;cells[i]=cell;
            cell.setFocusable(true);cell.setContentDescription(pos+" · "+noteName(values[i])+I18n.t(" · Cambiar nota"));
            final int index=i;
            cell.setOnClickListener(v->editStringNote(pos,values[index],value->{
                values[index]=value;
                current.setText(editorPitch(value));
                cell.setContentDescription(pos+" · "+editorPitch(value)+I18n.t(" · Cambiar nota"));
            }));
            if(i%2==1 || stacked)space(notes,4);
        }
        ScrollView scroll=new ScrollView(this);scroll.addView(notes);
        AlertDialog editor=dialog(editing?I18n.t("Editar afinación"):I18n.t("Crear afinación")).setView(scroll)
            .setPositiveButton(I18n.t("Guardar"),null).setNegativeButton(I18n.t("Cancelar"),null).show();
        editor.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String title=name.getText().toString().trim();
            if(title.isEmpty()){name.setError(I18n.t("Escribe un nombre"));name.requestFocus();return;}
            for(int i=0;i<named.list(family).size();i++){
                if((!editing || tuning!=-i-1) && named.list(family).get(i).name.equalsIgnoreCase(title)){
                    name.setError(I18n.t("Ya existe una afinación con ese nombre"));name.requestFocus();return;
                }
            }
            SharedPreferences.Editor change=prefs.edit();
            tuning=named.store(change,family,editing?tuning:0,title,values,profile().writtenOffset);
            target=0;
            change.putInt("tuning",tuning).putInt("target",target).apply();
            editor.dismiss();render();
        });
    }
    private void editStringNote(String position,int initial,Selection apply){
        LinearLayout content=column();pad(content,14,10);
        TextView selected=label(content,"",40,INK);
        selected.setTypeface(design==null?Typeface.DEFAULT_BOLD:design.title);
        selected.setGravity(Gravity.CENTER);
        LinearLayout register=row(content);
        Button lower=button(register,"−",palette.tile,INK);
        lower.setLayoutParams(new LinearLayout.LayoutParams(dp(52),-2));
        lower.setContentDescription(I18n.t("Bajar octava"));
        TextView octave=label(register,"",16,INK);stretch(octave);octave.setGravity(Gravity.CENTER);
        Button higher=button(register,"+",palette.tile,INK);
        higher.setLayoutParams(new LinearLayout.LayoutParams(dp(52),-2));
        higher.setContentDescription(I18n.t("Subir octava"));
        int[] draft={initial};
        Button[] keys=new Button[12];
        Runnable refresh=()->{
            selected.setText(noteName(draft[0]));
            int registerIndex=draft[0]/12;
            octave.setText(I18n.t("Octava ")+(registerIndex-1));
            lower.setEnabled(registerIndex>21/12);
            higher.setEnabled(registerIndex<108/12);
            for(int i=0;i<12;i++){
                int midi=registerIndex*12+i;
                boolean active=midi==draft[0];
                Button key=keys[i];
                key.setEnabled(midi>=21 && midi<=108);
                key.setSelected(active);
                key.setText((active?"✓ ":"")+(latinNotes?Catalog.SOLFEGE:Catalog.NAMES)[i]);
                key.setTextColor(keyInk(active?palette.onFill:INK));
                key.setBackground(keySurface(active?palette.fill:palette.tile,10));
            }
        };
        int cols=getResources().getConfiguration().fontScale>1.25f?3:4;
        LinearLayout line=null;
        for(int i=0;i<12;i++){
            if(i%cols==0){space(content,5);line=row(content);}
            else line.addView(new View(this),dp(4),1);
            Button key=button(line,"",palette.tile,INK);stretch(key);pad(key,2,2);keys[i]=key;
            final int pitch=i;
            key.setOnClickListener(v->{draft[0]=draft[0]/12*12+pitch;refresh.run();});
        }
        lower.setOnClickListener(v->{draft[0]=Math.max(21,draft[0]-12);refresh.run();});
        higher.setOnClickListener(v->{draft[0]=Math.min(108,draft[0]+12);refresh.run();});
        refresh.run();
        ScrollView scroll=new ScrollView(this);scroll.addView(content);
        dialog(position).setView(scroll).setNegativeButton(I18n.t("Cancelar"),null)
            .setPositiveButton(I18n.t("Aplicar"),(d,i)->apply.select(draft[0])).show();
    }
    private static final class ProfileOption {
        final Integer id;
        final String name,detail;
        ProfileOption(Integer id,String name,String detail){this.id=id;this.name=name;this.detail=detail;}
    }
    private AlertDialog.Builder profileDialog(String title,java.util.List<ProfileOption> options,int current,Selection select){
        BaseAdapter adapter=new BaseAdapter(){
            public int getCount(){return options.size();}
            public ProfileOption getItem(int i){return options.get(i);}
            public long getItemId(int i){return i;}
            public boolean areAllItemsEnabled(){return false;}
            public boolean isEnabled(int i){return getItem(i).id!=null;}
            public View getView(int i,View recycled,android.view.ViewGroup parent){
                ProfileOption option=getItem(i);
                LinearLayout wrapper=column();pad(wrapper,10,2);
                if(option.id==null){
                    TextView heading=label(wrapper,option.name,13,accent);
                    bold(heading);pad(heading,6,6);
                    if(android.os.Build.VERSION.SDK_INT>=28)heading.setAccessibilityHeading(true);
                    return wrapper;
                }
                boolean active=option.id==current;
                LinearLayout line=row(wrapper);pad(line,12,8);line.setMinimumHeight(dp(48));
                line.setBackground(hardware(InstrumentHardware.Surface.KEY,active?palette.fill:palette.tile,12));
                int ink=active?palette.onFill:INK;
                LinearLayout caption=column();weight(line,caption);
                TextView name=label(caption,option.name,16,ink);
                if(active)bold(name);
                if(option.detail!=null)label(caption,option.detail,13,active?ink:MUTED);
                if(active){
                    TextView check=label(line,"✓",19,ink);bold(check);pad(check,6,0);
                }
                wrapper.setContentDescription(option.name+(option.detail==null?"":" · "+option.detail)+(active?I18n.t(" · Selección activa"):""));
                return wrapper;
            }
        };
        int checked=-1;
        for(int i=0;i<options.size();i++)if(Integer.valueOf(current).equals(options.get(i).id))checked=i;
        AlertDialog.Builder builder=dialog(title);
        if(title.equals(I18n.t("Instrumento"))){
            java.util.List<ProfileOption> all=new java.util.ArrayList<>(options);
            LinearLayout heading=column();pad(heading,14,8);label(heading,title,20,INK);
            EditText search=new EditText(this);search.setSingleLine();search.setHint(I18n.t("Buscar instrumento"));
            search.setTextColor(INK);search.setHintTextColor(MUTED);heading.addView(search,-1,-2);
            search.addTextChangedListener(new android.text.TextWatcher(){
                public void beforeTextChanged(CharSequence t,int st,int count,int after){}
                public void onTextChanged(CharSequence t,int st,int before,int count){
                    String query=TuningEdits.searchKey(t.toString());options.clear();
                    for(ProfileOption item:all)if(query.isEmpty() || item.id!=null &&
                        (TuningEdits.searchKey(item.name).contains(query) || TuningEdits.searchKey(Catalog.ALL[item.id].name).contains(query)))options.add(item);
                    adapter.notifyDataSetChanged();
                }
                public void afterTextChanged(android.text.Editable e){}
            });builder.setCustomTitle(heading);
        }
        return builder.setSingleChoiceItems(adapter,checked,(d,i)->{
            Integer id=options.get(i).id;
            if(id==null)return;
            d.dismiss();select.select(id);save();render();
        }).setNegativeButton(I18n.t("Cerrar"),null);
    }
    private String tuningNotes(Catalog.Profile entry){
        int[] notes=entry.notes;
        if(notes.length>12)return noteName(notes[0])+" – "+noteName(notes[notes.length-1]);
        StringBuilder text=new StringBuilder();
        for(int note:notes){
            if(text.length()>0)text.append("  ");
            text.append(noteName(note));
        }
        return text.toString();
    }
    private void chooseTuning(){
        java.util.ArrayList<ProfileOption> options=new java.util.ArrayList<>();
        if(!named.list(family).isEmpty()){
            options.add(new ProfileOption(null,I18n.t("Mis afinaciones"),null));
            for(int i=0;i<named.list(family).size();i++){
                Catalog.Profile own=named.list(family).get(i);
                options.add(new ProfileOption(-i-1,own.name,tuningNotes(own)));
            }
            options.add(new ProfileOption(null,I18n.t("De catálogo"),null));
        }
        for(int i=0;i<instrument().profiles.length;i++){
            if(family==0 && i==7)continue;
            Catalog.Profile entry=instrument().profiles[i];
            options.add(new ProfileOption(i,entry.title(latinNotes),tuningNotes(entry)));
        }
        AlertDialog.Builder chooser=profileDialog(I18n.t("Afinación"),options,tuning,i->{
            if(tuning!=i){tuning=i;target=0;}
        });
        if(canCustomize())chooser.setPositiveButton(I18n.t("Crear"),(d,i)->editCustom(false));
        if(tuning<0)chooser.setNeutralButton(I18n.t("Editar"),(d,i)->editCustom(true));
        chooser.show();
    }
    private void choose(String title,String[] options,int current,Selection change){
        dialog(title).setSingleChoiceItems(options,current,(dialog,i)->{
            dialog.dismiss();change.select(i);save();render();
        }).setNegativeButton(I18n.t("Cerrar"),null).show();
    }
    private void save(){
        save(prefs.edit());
    }
    private void save(SharedPreferences.Editor editor){
        editor.putInt("family",family).putInt("variant",variant).putInt("tuning",tuning).putInt("target",target)
            .putInt("reference",reference)
            .putInt("tolerance",tolerance).putInt("sensitivity",sensitivity).putInt("smoothing",smoothing)
            .putBoolean("vibrate",vibrate).putBoolean("latinNotes",latinNotes).putBoolean("confirmationSound",confirmationSound).putBoolean("sound",referenceSound).apply();
    }
    private void selectTarget(int index){pair=null;guidedListening=false;target=index;save();render();if(referenceSound && target>0)playReference();}
    private void startPair(int string){
        guidedListening=false;
        pair=new PairTuning(string/2*2,profile().notes);
        render();
        if(!listening)action.performClick();
        ScrollView scroll=(ScrollView)page.getParent();
        scroll.post(()->scroll.scrollTo(0,0));
    }
    private String languageCaption(){String name=I18n.t("Idioma");return name.equals("Language")?name:name+" / Language";}
    private void chooseLanguage(){
        int selected=I18n.index(prefs.getString("language","es-MX"));
        dialog(languageCaption()).setSingleChoiceItems(I18n.NAMES,selected,(d,index)->{
            d.dismiss();if(index==selected)return;
            prefs.edit().putString("language",I18n.TAGS[index]).apply();
            recreate();
        }).setNegativeButton(I18n.t("Cerrar"),null).show();
    }
    private void settings(){
        dialog(I18n.t("Ajustes")).setItems(new String[]{I18n.t("Ajustes de apariencia"),I18n.t("Ajustes avanzados")},
            (d,index)->{if(index==0)appearanceSettings();else openAdvanced();})
            .setNegativeButton(I18n.t("Cerrar"),null).show();
    }
    private void openAdvanced(){
        if(advancedWindow!=null)return;
        advancedScroll=new ScrollView(this);
        advancedWindow=dialog(I18n.t("Ajustes avanzados")).setView(advancedScroll)
            .setNegativeButton(I18n.t("Cerrar"),null).create();
        advancedWindow.setOnDismissListener(d->{advancedWindow=null;advancedScroll=null;});
        refreshAdvanced();advancedWindow.show();
    }
    private void refreshAdvanced(){
        int y=advancedScroll.getScrollY();
        advancedScroll.removeAllViews();
        LinearLayout content=column();pad(content,8,8);advancedScroll.addView(content);
        advanced(content,PegLayout.forInstrument(instrument().name,profile().notes.length,
            instrument().variants[variant].equals("Eléctrico")));
        advancedScroll.post(()->{if(advancedScroll!=null)advancedScroll.scrollTo(0,y);});
    }
    private void appearanceSettings(){
        if(appearancePanel!=null)return;
        appearancePanel=new AppearancePanel();
        appearancePanel.registerBack();
        render();
    }
    // Android 12 and earlier. Newer releases use the callback registered by AppearancePanel.
    @android.annotation.SuppressLint("GestureBackNavigation")
    @Override public void onBackPressed(){
        if(appearancePanel!=null)appearancePanel.finish(false);
        else super.onBackPressed();
    }

    private final class AppearancePanel {
        private final Appearance.Theme savedTheme=theme;
        private final Appearance.Light savedLight=light;
        private final boolean savedDay=day,savedDeep=deep;
        private android.window.OnBackInvokedCallback back;

        void registerBack(){
            if(android.os.Build.VERSION.SDK_INT>=33){
                back=()->finish(false);
                getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,back);
            }
        }
        void finish(boolean apply){
            if(android.os.Build.VERSION.SDK_INT>=33 && back!=null)
                getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(back);
            appearancePanel=null;
            if(apply){
                prefs.edit().putString("theme",theme.name()).putString("light",light.name())
                    .putBoolean("day",day).putBoolean("deep",deep).apply();
                syncLauncher();
                if(ensureTaskIdentity())return;
            }else{
                theme=savedTheme;light=savedLight;day=savedDay;deep=savedDeep;
            }
            render();
        }
        void addDock(LinearLayout screen){
            LinearLayout dock=column();screen.addView(dock,-1,-2);
            dock.setBackground(hardware(InstrumentHardware.Surface.PANEL,PANEL,0));
            View rule=new View(MainActivity.this);rule.setBackgroundColor(palette.border);dock.addView(rule,-1,dp(1));
            int margin=Math.max(12,(getResources().getConfiguration().screenWidthDp-800)/2);
            LinearLayout selectors=row(dock);pad(selectors,margin,4);
            selector(selectors,true);
            selectors.addView(new View(MainActivity.this),dp(8),1);
            selector(selectors,false);
            LinearLayout languageRow=row(dock);pad(languageRow,margin,0);
            TextView language=label(languageRow,languageCaption()+" · "+I18n.NAMES[I18n.index(prefs.getString("language","es-MX"))],14,INK);
            language.setMinHeight(dp(48));language.setGravity(Gravity.CENTER_VERTICAL);stretch(language);
            language.setBackground(feedback(PANEL,8));language.setFocusable(true);
            language.setOnClickListener(v->chooseLanguage());
            LinearLayout actions=row(dock);pad(actions,margin,3);
            TextView preview=label(actions,I18n.t("Vista previa"),14,MUTED);stretch(preview);
            for(boolean apply:new boolean[]{false,true}){
                TextView action=label(actions,apply?I18n.t("Aplicar"):I18n.t("Cancelar"),15,apply?palette.onFill:INK);
                action.setBackground(apply?keySurface(palette.fill,18):feedback(PANEL,18));
                action.setMinHeight(dp(48));action.setGravity(Gravity.CENTER);pad(action,10,0);
                bold(action);action.setFocusable(true);action.setOnClickListener(v->finish(apply));
            }
        }
        private void selector(LinearLayout parent,boolean themes){
            LinearLayout control=new LinearLayout(MainActivity.this);
            weight(parent,control);control.setGravity(Gravity.CENTER_VERTICAL);
            control.setMinimumHeight(dp(54));control.setBackground(keySurface(palette.tile,14));pad(control,8,3);
            marker(control,themes?theme.pickArt:0,deep?light.deep:light.bright,26);
            LinearLayout captions=column();weight(control,captions);pad(captions,6,0);
            String section=themes?I18n.t("Tema"):I18n.t("Luz"), value=themes?theme.label:I18n.t(light.label);
            label(captions,section,12,MUTED);bold(label(captions,value,15,INK));
            label(control,"⌄",17,accent);
            control.setContentDescription(section+" · "+value);control.setFocusable(true);
            control.setOnClickListener(v->chooseAppearance(themes));
        }
        private void marker(LinearLayout parent,int emblem,int color,int size){
            if(emblem!=0){
                Appearance sample=palette;
                for(Appearance.Theme candidate:Appearance.Theme.values())if(candidate.pickArt==emblem)
                    sample=new Appearance(candidate,light,day,deep);
                ImageView image=new ImageView(MainActivity.this);
                image.setImageDrawable(AnalogAsset.artwork(MainActivity.this,emblem,sample));
                parent.addView(image,dp(size),dp(size));
            }else{
                View dot=new View(MainActivity.this);
                dot.setBackground(lens(color,size));parent.addView(dot,dp(size),dp(size));
            }
        }
        private void chooseAppearance(boolean themes){
            ScrollView scroll=new ScrollView(MainActivity.this);
            LinearLayout body=column();scroll.addView(body);pad(body,14,6);
            String title=themes?I18n.t("Tema"):I18n.t("Luz");
            AlertDialog chooser=dialog(title).setView(scroll).setNegativeButton(I18n.t("Cerrar"),null).create();
            label(body,themes?I18n.t("Modo de pantalla"):I18n.t("Intensidad de luz"),14,MUTED);
            RadioGroup modes=new RadioGroup(MainActivity.this);
            modes.setOrientation(getResources().getConfiguration().fontScale>1.45f?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
            body.addView(modes,-1,-2);
            for(boolean first:new boolean[]{true,false}){
                RadioButton mode=new RadioButton(MainActivity.this);
                mode.setText(themes?(first?I18n.t("Claro"):I18n.t("Oscuro")):(first?I18n.t("Clara"):I18n.t("Oscura")));
                mode.setBackground(feedback(PANEL,10));mode.setTextColor(INK);mode.setMinHeight(dp(48));
                mode.setButtonTintList(android.content.res.ColorStateList.valueOf(accent));
                modes.addView(mode);
                mode.setChecked(first==(themes?day:!deep));
                mode.setOnClickListener(v->{if(themes)day=first;else deep=!first;chooser.dismiss();render();});
            }
            View rule=new View(MainActivity.this);rule.setBackgroundColor(palette.border);body.addView(rule,-1,dp(1));
            if(themes && (design==DialDesign.STEEL || design==DialDesign.INK)){
                TextView art=label(body,I18n.t("Imágenes de referencia"),15,accent);art.setMinHeight(dp(48));
                art.setBackground(feedback(PANEL,10));art.setGravity(Gravity.CENTER_VERTICAL);art.setFocusable(true);
                art.setOnClickListener(v->{chooser.dismiss();references(design==DialDesign.STEEL);});
            }
            int count=themes?themeOptions.length:Appearance.Light.values().length;
            for(int i=0;i<count;i++){
                final int index=i;
                Appearance.Theme skin=themes?themeOptions[i]:theme;
                Appearance.Light bulb=themes?light:Appearance.Light.values()[i];
                String name=themes?skin.label:I18n.t(bulb.label);
                boolean selected=themes?skin==theme:bulb==light;
                LinearLayout item=row(body);item.setMinimumHeight(dp(50));pad(item,8,2);
                item.setBackground(selected?keySurface(palette.tile,10):feedback(PANEL,10));
                marker(item,themes?skin.pickArt:0,deep?bulb.deep:bulb.bright,themes?32:22);
                TextView text=label(item,name,16,INK);stretch(text);pad(text,10,0);
                if(selected){bold(text);label(item,"✓",19,accent);}
                item.setSelected(selected);item.setContentDescription(name);item.setFocusable(true);
                item.setOnClickListener(v->{
                    if(themes)theme=themeOptions[index];else light=Appearance.Light.values()[index];
                    chooser.dismiss();render();
                });
            }
            chooser.show();
        }
    }
    private void favorites(){
        LinearLayout body=column();pad(body,12,8);
        ScrollView scroll=new ScrollView(this);scroll.addView(body);
        AlertDialog window=dialog(I18n.t("Favoritos")).setView(scroll).setNegativeButton(I18n.t("Cerrar"),null)
            .setPositiveButton(I18n.t("Guardar perfil actual"),(d,i)->editFavorite(-1)).create();
        int current=favorites.active(family,variant,tuning);
        if(favorites.entries.isEmpty())label(body,I18n.t("Guarda el perfil que estás usando para volver a él desde la estrella."),15,MUTED);
        for(int i=0;i<favorites.entries.size();i++){
            final int index=i;
            FavoriteProfiles.Entry item=favorites.entries.get(i);
            boolean active=i==current;
            Catalog instrument=Catalog.ALL[item.family];
            Catalog.Profile tuningProfile=profile(item.family,item.tuning);
            LinearLayout card=column();body.addView(card,-1,-2);pad(card,12,8);
            card.setBackground(keySurface(active?palette.fill:palette.tile,12));
            int ink=active?palette.onFill:INK;
            LinearLayout top=row(card);
            TextView name=label(top,item.name,19,ink);stretch(name);
            name.setTypeface(design==null?Typeface.DEFAULT_BOLD:design.title);
            TextView state=label(top,active?I18n.t("✓ Activo"):I18n.t("Activar"),14,active?ink:accent);bold(state);
            label(card,I18n.t(instrument.name)+" · "+I18n.t(instrument.variants[item.variant]),15,ink);
            label(card,(item.tuning<0?I18n.t("Afinación propia"):I18n.t("Afinación"))+" · "+tuningProfile.title(latinNotes),14,ink);
            label(card,tuningNotes(tuningProfile),13,active?ink:MUTED);
            card.setSelected(active);
            if(!active){
                card.setFocusable(true);
                card.setContentDescription(I18n.t("Activar ")+item.name+" · "+I18n.t(instrument.name)+" · "+I18n.t(instrument.variants[item.variant])+" · "+tuningProfile.title(latinNotes));
                card.setOnClickListener(v->{
                    guidedListening=false;editingProfile=false;pair=null;
                    family=item.family;variant=item.variant;tuning=item.tuning;target=0;
                    save(prefs.edit().putInt("preferredFavorite",index));window.dismiss();render();
                });
            }
            Button edit=button(body,I18n.t("Editar ")+item.name,PANEL,accent);
            edit.setOnClickListener(v->{window.dismiss();editFavorite(index);});
            space(body,6);
        }
        window.show();
    }
    private void editFavorite(int index){
        FavoriteProfiles.Entry old=index<0?null:favorites.entries.get(index);
        LinearLayout body=column();pad(body,14,10);
        TextView caption=label(body,I18n.t("Nombre del favorito"),14,INK);bold(caption);
        EditText name=new EditText(this);name.setSingleLine();name.setTextColor(INK);name.setHintTextColor(MUTED);
        name.setId(View.generateViewId());caption.setLabelFor(name.getId());name.setHint(I18n.t("Ej. Ensayo"));
        name.setBackground(inputSurface(10));pad(name,10,6);name.setMinHeight(dp(48));
        if(old!=null){name.setText(old.name);name.setSelectAllOnFocus(true);}
        body.addView(name,-1,-2);space(body,8);
        String live=I18n.t(instrument().name)+" · "+I18n.t(instrument().variants[variant])+" · "+profile().title(latinNotes);
        Switch replace=new Switch(this);
        if(old!=null && !old.matches(family,variant,tuning)){
            label(body,I18n.t(Catalog.ALL[old.family].name)+" · "+I18n.t(Catalog.ALL[old.family].variants[old.variant])+" · "+profile(old.family,old.tuning).title(latinNotes),15,INK);
            replace.setText(I18n.t("Reemplazar con el perfil en uso"));replace.setTextColor(INK);replace.setMinHeight(dp(48));
            body.addView(replace,-1,-2);
        }
        label(body,live,14,MUTED);
        ScrollView scroll=new ScrollView(this);scroll.addView(body);
        AlertDialog editor=dialog(old==null?I18n.t("Nuevo favorito"):I18n.t("Editar favorito")).setView(scroll)
            .setPositiveButton(I18n.t("Guardar"),null).setNegativeButton(I18n.t("Cancelar"),null).show();
        editor.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String title=name.getText().toString().trim();
            if(title.isEmpty()){name.setError(I18n.t("Escribe un nombre"));return;}
            for(int i=0;i<favorites.entries.size();i++)if(i!=index && favorites.entries.get(i).name.equalsIgnoreCase(title)){
                name.setError(I18n.t("Ya existe un favorito con ese nombre"));return;
            }
            boolean useCurrent=old==null || replace.isChecked();
            FavoriteProfiles.Entry item=new FavoriteProfiles.Entry(title,useCurrent?family:old.family,
                useCurrent?variant:old.variant,useCurrent?tuning:old.tuning);
            int preferred=favorites.active(family,variant,tuning);
            if(old==null){favorites.entries.add(item);preferred=favorites.entries.size()-1;}
            else{favorites.entries.set(index,item);if(replace.isChecked())preferred=index;}
            favorites.write(preferred);
            editor.dismiss();render();favorites();
        });
    }
    private boolean twoPanes(){
        if(upper!=null)return false;
        android.content.res.Configuration config=getResources().getConfiguration();
        int minimum=config.screenWidthDp>config.screenHeightDp && shortWindow()?560:680;
        return config.screenWidthDp>=Math.max(minimum,(minimum-70)*config.fontScale);
    }
    private int paneWidthDp(){
        int width=Math.min(1120,getResources().getConfiguration().screenWidthDp-24);
        return twoPanes()?(width-12)/2:width;
    }
    private AlertDialog cymbalWindow;
    private void openCymbals(){
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},2);return;
        }
        boolean resume=listening;
        if(listening)stopListening();
        stopTone();
        LinearLayout panel=column();pad(panel,16,10);
        label(panel,I18n.t("Graba dos platillos a la misma distancia y con golpes parecidos. Compara el ataque, cuánto dura la resonancia y si oyes zumbidos. Decide cuál prefieres."),15,INK);
        label(panel,I18n.t("Cada muestra dura hasta 8 s y se borra al cerrar."),13,MUTED);
        TextView statusLine=label(panel,"",15,accent);
        Button[] record=new Button[2],play=new Button[2];
        class Compare {
            final CymbalSamples audio=new CymbalSamples(getCacheDir(),this::refresh);
            void refresh(){
                statusLine.setText(audio.status);
                for(int i=0;i<2;i++){
                    String id=CymbalSamples.letter(i);
                    record[i].setText(audio.recording==i?I18n.t("Terminar ")+id:audio.takes[i]==null?I18n.t("Grabar ")+id:I18n.t("Regrabar ")+id);
                    record[i].setEnabled(audio.recording<0 || audio.recording==i);
                    play[i].setText(audio.playing==i?I18n.t("Parar ")+id:I18n.t("Escuchar ")+id);
                    play[i].setEnabled(audio.recording<0 && audio.takes[i]!=null);
                }
            }
        }
        Compare compare=new Compare();
        for(int i=0;i<2;i++){
            final int slot=i;LinearLayout line=row(panel);
            record[i]=button(line,"",palette.tile,INK);stretch(record[i]);
            play[i]=button(line,"",palette.tile,INK);stretch(play[i]);
            record[i].setOnClickListener(v->{if(compare.audio.recording==slot)compare.audio.finish();else compare.audio.record(slot);});
            play[i].setOnClickListener(v->{
                if(compare.audio.playing==slot){compare.audio.stopPlayback();compare.audio.status=I18n.t("En pausa");compare.refresh();}
                else compare.audio.play(slot);
            });
        }
        compare.refresh();
        ScrollView scroll=new ScrollView(this);scroll.addView(panel);
        cymbalWindow=dialog(I18n.t("Comparar platillos")).setView(scroll).setNegativeButton(I18n.t("Cerrar"),null).create();
        cymbalWindow.setOnDismissListener(d->{
            compare.audio.close();cymbalWindow=null;
            if(resume){if(visible)startListening();else resumeMic=true;}
        });
        cymbalWindow.show();
    }
    private boolean dialEffects(){return prefs.getBoolean("dialEffects",true);}
    @Override public void spectrum(float[] energy){
        if(pb!=null && pb.tab==0)pb.chroma.push(energy);
    }
    private PitchBlackPanel pb;
    private void openPitchBlack(Bundle restored){
        if(pb!=null)return;
        prefs.edit().putBoolean("lastModePitchBlack",true).apply();
        pb=new PitchBlackPanel();
        pb.originalMic=restored==null?listening:restored.getBoolean("pbMic");
        if(restored!=null){int index=restored.getInt("pbString",-1);pb.manual=index>=0 && index<profile().notes.length?index:-1;}
        pb.open(restored==null?valid(prefs.getInt("lastPbTab",0),3):valid(restored.getInt("pbTab"),3));
        if(restored==null && !listening)action.performClick();
    }

    private final class PitchBlackPanel {
        final android.app.Dialog window=new android.app.Dialog(MainActivity.this,day?
            android.R.style.Theme_Material_Light_NoActionBar:android.R.style.Theme_Material_NoActionBar);
        final LinearLayout body=column(), footer=column();
        final ModeSwipeLayout surface=new ModeSwipeLayout(MainActivity.this,this::swipe);
        final Chromagram chroma=new Chromagram(MainActivity.this,palette,latinNotes);
        final Meter gauge=new Meter(MainActivity.this,palette,tolerance,design);
        final TextView value;
        final Button micKey;
        PegLayout layout;
        final PitchTracker pbTracker=new PitchTracker();
        final AutoStringSelector selector=new AutoStringSelector();
        final AlbedoPitchConfirmation chromaticConfirmation=new AlbedoPitchConfirmation();
        final AlbedoPitchCelebration albedoConfirmation;
        Headstock strings;
        PianoKeys keyboard;
        TextView instrumentNote;
        DrumKit drums;
        InstrumentBoard board;
        PitchBlackNotes lamps;
        int tab,manual=-1,active=-1;
        String selectionKey="";
        boolean originalMic;

        PitchBlackPanel(){
            body.setBackgroundColor(BG);pad(body,12,10);body.setFitsSystemWindows(true);
            if(AlbedoPitchConfirmation.enabled(getResources().getBoolean(R.bool.albedo_pb_confirmations),
                    getResources().getBoolean(R.bool.albedo_pb_theme_confirmations),theme==Appearance.Theme.ALBEDO)){
                FrameLayout scene=new FrameLayout(MainActivity.this);
                body.addView(scene,new LinearLayout.LayoutParams(-1,0,1));scene.addView(surface,-1,-1);
                albedoConfirmation=new AlbedoPitchCelebration(MainActivity.this,palette);
                scene.addView(albedoConfirmation,-1,-1);
            }else{
                albedoConfirmation=null;
                body.addView(surface,new LinearLayout.LayoutParams(-1,0,1));
            }
            body.addView(footer,-1,-2);
            value=new TextView(MainActivity.this);value.setTextSize(18);value.setTextColor(INK);
            value.setGravity(Gravity.CENTER);value.setSingleLine(true);
            footer.setBackground(hardware(InstrumentHardware.Surface.PANEL,PANEL,14));pad(footer,4,5);
            LinearLayout actions=row(footer);
            micKey=button(actions,I18n.t("De oído"),palette.fill,palette.onFill);stretch(micKey);
            micKey.setOnClickListener(v->openEar());
            Button close=button(actions,"B-Tuner",PANEL,INK);stretch(close);
            close.setContentDescription(I18n.t("Volver a B-Tuner"));
            close.setOnClickListener(v->{prefs.edit().putBoolean("lastModePitchBlack",false).apply();window.dismiss();});
            Button instruments=button(actions,I18n.t("Instrumento"),PANEL,INK);stretch(instruments);
            for(Button key:new Button[]{micKey,close,instruments}){
                key.setTextSize(12);key.setMaxLines(2);key.setMinimumHeight(dp(64));pad(key,4,5);
                LinearLayout.LayoutParams size=(LinearLayout.LayoutParams)key.getLayoutParams();
                size.setMargins(dp(3),0,dp(3),0);key.setLayoutParams(size);
            }
            footerIcon(close,R.drawable.ic_back,headerLight());
            footerIcon(instruments,instrumentIcon(),headerLight());
            instruments.setOnClickListener(v->{
                java.util.ArrayList<ProfileOption> options=new java.util.ArrayList<>();
                for(String group:new String[]{"Cuerdas","Cítaras y steel","Percusión afinable","Vientos","Teclados y cromático"}){
                options.add(new ProfileOption(null,I18n.t(group),null));
                for(int i=0;i<Catalog.ALL.length;i++)if(InstrumentModel.category(Catalog.ALL[i].name).equals(group))
                    options.add(new ProfileOption(i,I18n.t(Catalog.ALL[i].name),I18n.t(Catalog.ALL[i].variants[0])));
            }
                profileDialog(I18n.t("Instrumento"),options,family,i->{
                    if(i!=family){family=i;variant=tuning=target=0;manual=-1;}
                }).setPositiveButton(I18n.t("Afinación"),(d,i)->chooseTuning())
                    .setNeutralButton(I18n.t("Guía de este instrumento"),(d,i)->instrumentGuide()).show();
            });
            gauge.setPitchBlack();gauge.setEffects(dialEffects());
            window.setTitle("Pitch black");window.setContentView(body);
            window.setOnCancelListener(d->prefs.edit().putBoolean("lastModePitchBlack",false).apply());
            window.getWindow().setStatusBarColor(BG);window.getWindow().setNavigationBarColor(BG);
            window.getWindow().getDecorView().setSystemUiVisibility(day?View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR:0);
        }
        private void footerIcon(Button key,int resource,int tint){
            Drawable icon=AnalogAsset.glyph(MainActivity.this,resource,palette,tint);
            icon.setBounds(0,0,dp(22),dp(22));
            key.setCompoundDrawables(null,icon,null,null);key.setCompoundDrawablePadding(dp(3));
        }
        void open(int initial){
            window.setOnDismissListener(d->{
                if(albedoConfirmation!=null)albedoConfirmation.stop();
                pb=null;mic.setSpectrumReference(0);round.interrupt();highlighted=-2;refreshRound();
                updateMicTarget(stringInstrument);
                resetFace();
                if(visible && upper!=null)render();
            });
            window.show();window.getWindow().setLayout(-1,-1);
            select(initial);micState();
        }
        void swipe(int direction){
            int count=3;
            select((tab+direction+count)%count);
            surface.announceForAccessibility(surface.getContentDescription());
        }
        void select(int selected){
            String nextKey=family+"/"+variant+"/"+tuning+"/"+java.util.Arrays.toString(profile().notes);
            if(!selectionKey.equals(nextKey)){manual=-1;pbTracker.reset();selector.reset();selectionKey=nextKey;}
            if(albedoConfirmation!=null)albedoConfirmation.stop();
            chromaticConfirmation.interrupt();
            tab=valid(selected,3);
            prefs.edit().putInt("lastPbTab",tab).apply();
            layout=PegLayout.forInstrument(instrument().name,profile().notes.length,
                instrument().variants[variant].equals("Eléctrico"));
            surface.removeAllViews();strings=null;keyboard=null;instrumentNote=null;drums=null;board=null;lamps=null;active=-1;
            boolean dual=upper!=null;
            LinearLayout upperPanel=null;
            if(dual){
                upperPanel=column();upperPanel.setBackgroundColor(android.graphics.Color.BLACK);
                pad(upperPanel,12,8);upper.setContentView(upperPanel);
                if(tab!=0){
                    if(gauge.getParent()!=null)((android.view.ViewGroup)gauge.getParent()).removeView(gauge);
                    upperPanel.addView(gauge,-1,-1);gauge.setCents(Double.NaN);
                    gauge.setReading(manual>=0?noteName(profile().notes[manual]):"—","— Hz");
                }
            }
            pbTracker.reset();selector.reset();round.interrupt();
            mic.setSpectrumReference(tab==0?reference:0);
            mic.setTarget(layout!=null && tab!=0 && manual>=0?PitchTracker.frequency(profile().notes[manual],reference):0);
            String mode=new String[]{I18n.t("Cromática"),I18n.t("Aguja"),isPiano()?I18n.t("Teclas"):isDrums()?I18n.t("Batería"):layout==null?I18n.t("Notas"):I18n.t("Cuerdas")}[tab];
            surface.setContentDescription(mode+I18n.t(" · Desliza a los lados para cambiar de vista"));
            value.setVisibility(tab==1?View.GONE:View.VISIBLE);
            value.setTextSize(dual && tab==0?26:18);
            if(value.getParent()!=null)((android.view.ViewGroup)value.getParent()).removeView(value);
            if(tab==0){
                chroma.clear();
                if(chroma.getParent()!=null)((android.view.ViewGroup)chroma.getParent()).removeView(chroma);
                LinearLayout panel=column();surface.addView(panel,-1,-1);
                if(dual){
                    upperPanel.addView(chroma,-1,-1);
                    panel.setGravity(Gravity.CENTER);
                    TextView modeLabel=label(panel,mode,26,accent);modeLabel.setGravity(Gravity.CENTER);
                    panel.addView(value,-1,-2);
                    TextView hint=label(panel,surface.getContentDescription().toString(),14,MUTED);
                    hint.setGravity(Gravity.CENTER);hint.setMaxLines(3);pad(hint,12,18);
                }else{
                    panel.addView(chroma,new LinearLayout.LayoutParams(-1,0,1));panel.addView(value,-1,-2);
                }
            }
            if(tab==1){
                LinearLayout panel=column();panel.setBackgroundColor(android.graphics.Color.BLACK);
                surface.addView(panel,-1,-1);gauge.setCents(Double.NaN);
                if(!dual){
                    if(gauge.getParent()!=null)((android.view.ViewGroup)gauge.getParent()).removeView(gauge);
                    panel.addView(gauge,new LinearLayout.LayoutParams(-1,0,.68f));
                }
                TextView caption=label(panel,I18n.t(instrument().name)+" · "+profile().title(latinNotes),13,0xffb9c5d1);
                caption.setGravity(Gravity.CENTER);caption.setMaxLines(2);
                String[] names=new String[profile().notes.length],positions=new String[names.length];
                for(int i=0;i<names.length;i++){names[i]=noteName(profile().notes[i]);positions[i]=position(i+1);}
                lamps=new PitchBlackNotes(MainActivity.this,palette,names,positions,this::choose);
                if(dual){
                    lamps.useConsoleLayout();
                    FrameLayout targets=new FrameLayout(MainActivity.this);
                    panel.addView(targets,new LinearLayout.LayoutParams(-1,0,1));
                    targets.addView(lamps,new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER));
                }else panel.addView(lamps,new LinearLayout.LayoutParams(-1,0,.32f));
                mark(manual,0);
            }
            if(tab==2 && layout!=null){
                Headstock view=new Headstock(MainActivity.this,palette,layout,layout.leftCounts[0],leftHanded,true,
                        instrument().name,instrument().variants[variant],profile().notes);
                strings=view;
                LinearLayout panel=column();surface.addView(panel,-1,-1);
                ScrollView scroll=new ScrollView(MainActivity.this);
                scroll.setFillViewport(true);panel.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
                panel.addView(value,-1,-2);
                LinearLayout centered=column();centered.setGravity(Gravity.CENTER_VERTICAL);
                scroll.addView(centered,-1,-2);
                TextView caption=label(centered,I18n.t(instrument().name)+" · "+profile().title(latinNotes),14,INK);
                caption.setGravity(Gravity.CENTER);caption.setMaxLines(2);
                if(InstrumentPortrait.strings(instrument().name))view.attachPortrait(addPortrait(centered,true));
                if(view.usesRail()){
                    HorizontalScrollView rail=new HorizontalScrollView(MainActivity.this);
                    rail.setFillViewport(true);centered.addView(rail,new LinearLayout.LayoutParams(-1,-2,view.hasPortrait()?0:1));rail.addView(view);
                    if(leftHanded)rail.post(()->rail.fullScroll(View.FOCUS_RIGHT));
                    TextView hint=label(centered,I18n.t("Desliza las cuerdas para explorar\nDesliza fuera de ellas para cambiar de vista"),12,MUTED);
                    hint.setGravity(Gravity.CENTER);hint.setMaxLines(2);
                }else centered.addView(view,new LinearLayout.LayoutParams(-1,-2,1));
                for(int i=0;i<profile().notes.length;i++){
                    final int index=i;TextView key=pegButton(i+1,true);view.addView(key);
                    key.setOnClickListener(v->choose(index));
                }
                mark(manual,0);
            }
            if(tab==2 && layout==null){
                LinearLayout frame=column();surface.addView(frame,-1,-1);
                LinearLayout panel=column();panel.setGravity(Gravity.CENTER_VERTICAL);
                frame.addView(panel,new LinearLayout.LayoutParams(-1,0,1));frame.addView(value,-1,-2);
                TextView caption=label(panel,I18n.t(instrument().name)+" · "+profile().title(latinNotes),16,INK);
                caption.setGravity(Gravity.CENTER);
                if(isPiano() || instrument().name.equals("Cromático")){
                    instrumentNote=label(panel,"—",72,accent);instrumentNote.setGravity(Gravity.CENTER);
                    instrumentNote.setIncludeFontPadding(false);
                    instrumentNote.setLayoutParams(new LinearLayout.LayoutParams(-1,0,1));
                    int height=Math.max(104,Math.min(176,Math.round(getResources().getConfiguration().screenHeightDp*.28f)));
                    keyboard=new PianoKeys(panel,midi->choose(midi-21),manual>=0?profile().notes[manual]:60,height);
                    keyboard.fillAvailableHeight();
                    TextView hint=label(panel,I18n.t("Desliza el teclado para explorar\nDesliza fuera de él para cambiar de vista"),12,MUTED);
                    hint.setLayoutParams(new LinearLayout.LayoutParams(-1,-2));
                    hint.setGravity(Gravity.CENTER);hint.setSingleLine(false);hint.setMaxLines(2);
                }else if(isDrums()){
                    drums=addDrumKit(panel);
                    for(int i=0;i<profile().notes.length;i++){
                        final int index=i;TextView key=pegButton(i+1,false);drums.addView(key);
                        key.setOnClickListener(v->choose(index));
                    }
                }
                if(InstrumentModel.board(instrument().name)){
                    board=addInstrumentBoard(panel);
                    for(int i=0;i<profile().notes.length;i++){
                        final int index=i;TextView key=pegButton(i+1,false);board.addView(key);
                        key.setOnClickListener(v->choose(index));
                    }
                    TextView hint=label(panel,I18n.t(InstrumentModel.kind(instrument().name)==InstrumentModel.Kind.WIND?"Tono real · nota escrita en cada objetivo":"Referencias editables · golpea un solo parche"),13,MUTED);
                    hint.setGravity(Gravity.CENTER);hint.setOnClickListener(v->instrumentGuide());
                }
                mark(manual,0);
            }
            value.setText(listening?I18n.t("Escuchando…"):I18n.t("Micrófono en pausa"));
        }
        void choose(int index){
            manual=manual==index?-1:index;pbTracker.reset();selector.reset();round.interrupt();active=-1;
            mic.setTarget(layout!=null && manual>=0?PitchTracker.frequency(profile().notes[manual],reference):0);
            mark(manual,0);gauge.setCents(Double.NaN);
            gauge.setReading(manual>=0?noteName(profile().notes[manual]):"—","— Hz");
            if(strings!=null)strings.deviation(Double.NaN,tolerance);
            value.setText(manual>=0?I18n.t("Objetivo · ")+noteName(profile().notes[manual]):I18n.t("Selección automática"));
            surface.announceForAccessibility(manual>=0?value.getText()+I18n.t(" · Toca de nuevo para volver a automático"):I18n.t("Selección automática"));
        }
        void mark(int index,int state){
            if(instrumentNote!=null)instrumentNote.setText(index>=0?noteName(profile().notes[index]):"—");
            if(lamps!=null)lamps.update(index,manual,round.confirmed,round.shared,profile().notes);
            if(keyboard!=null){
                keyboard.mark(index>=0?profile().notes[index]:-1,manual>=0?profile().notes[manual]:-1);
                for(int i=0;i<profile().notes.length;i++)keyboard.showProgress(i);
            }
            if(drums!=null)for(int i=0;i<drums.getChildCount();i++){
                TextView key=(TextView)drums.getChildAt(i);
                setPegLabel(key,i+1,"",round.confirmed.get(i),false);drums.style(key,i==index,i==index);
            }
            if(board!=null)for(int i=0;i<board.getChildCount();i++){
                TextView key=(TextView)board.getChildAt(i);setPegLabel(key,i+1,"",round.confirmed.get(i),false);
                board.style(key,i==index,i==index || round.confirmed.get(i));
            }
            if(strings==null)return;
            if(strings.setConfirmed(round.confirmed))active=-1;
            if(index!=active || active<0){
                for(int i=0;i<strings.getChildCount();i++){
                    TextView key=(TextView)strings.getChildAt(i);
                    setPegLabel(key,i+1,round.shared.get(profile().notes[i])?" ≈":"",round.confirmed.get(i),true);
                    stylePeg(key,i==index,i==index);
                    key.setContentDescription(position(i+1)+" · "+noteName(profile().notes[i])+
                        (round.confirmed.get(i)?I18n.t(" · Afinada"):"")+(manual==i?I18n.t(" · Seleccionada; toca de nuevo para automático"):""));
                }
                active=index;strings.select(index);
                if(index>=0 && index<strings.getChildCount()){
                    View selectedKey=strings.getChildAt(index);
                    selectedKey.post(()->selectedKey.requestRectangleOnScreen(
                        new android.graphics.Rect(0,0,selectedKey.getWidth(),selectedKey.getHeight()),false));
                }
            }
            strings.stringState(state);
        }
        void micState(){
            micKey.setText(I18n.t("De oído"));
            footerIcon(micKey,theme.toneIcon,palette.onFill);
            value.setOnClickListener(v->ensureMicrophone(true));
            int flag=android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON;
            window.getWindow().setFlags(listening?flag:0,flag);
            if(!listening){
                if(albedoConfirmation!=null)albedoConfirmation.stop();
                chromaticConfirmation.interrupt();
                chroma.clear();gauge.setCents(Double.NaN);pbTracker.reset();selector.reset();
                round.interrupt();
                if(strings!=null){strings.damp();strings.deviation(Double.NaN,tolerance);}
                mark(manual,0);
            }
            value.setText(listening?I18n.t("Escuchando…"):I18n.t("Sin permiso").contentEquals(status.getText())?
                    I18n.t("Habilita el micrófono en Ajustes"):I18n.t("Sin entrada").contentEquals(status.getText())?I18n.t("Sin entrada"):I18n.t("Micrófono en pausa"));
        }
        void pitch(double raw,double rms){
            if(android.os.SystemClock.elapsedRealtime()<toneEnds){round.interrupt();chromaticConfirmation.interrupt();return;}
            double hz=pbTracker.update(raw,smoothing);
            if(raw<=0 || hz<=0){
                chromaticConfirmation.interrupt();
                round.interrupt();value.setText(I18n.t("Escuchando…"));gauge.setCents(Double.NaN);
                if(strings!=null)strings.deviation(Double.NaN,tolerance);
                mark(manual,0);return;
            }
            int midi=Math.max(0,PitchTracker.detected(hz,reference));
            int index=-1;boolean settled=pbTracker.stable();
            if(tab!=0){
                index=manual;
                if(index<0){
                    int nearest=Catalog.nearest(profile().notes,69+PitchTracker.cents(raw,reference)/100);
                    int goal=selector.update(nearest,android.os.SystemClock.elapsedRealtime());
                    index=0;while(profile().notes[index]!=goal)index++;
                    settled &= !selector.ambiguous() && goal==nearest
                            && goal==Catalog.nearest(profile().notes,69+PitchTracker.cents(hz,reference)/100);
                }
                midi=profile().notes[index];
            }
            double cents=PitchTracker.cents(hz,PitchTracker.frequency(midi,reference));
            if(tab==0 && albedoConfirmation!=null && chromaticConfirmation.observe(midi,
                    settled && PitchTracker.detected(raw,reference)==midi,
                    cents,tolerance,android.os.SystemClock.elapsedRealtime())){
                albedoConfirmation.celebrate(tab,noteName(midi),I18n.t("Cromática"));
            }
            if(index>=0){
                boolean wasConfirmed=round.confirmed.get(index);
                if(round.observe(profile().notes,index,manual<0,settled,cents,tolerance,android.os.SystemClock.elapsedRealtime())){
                    active=-1;
                    if(!wasConfirmed && round.confirmed.get(index) && confirmationSound)playSamples(CHIME,44100,false);
                    if(!wasConfirmed && round.confirmed.get(index) && albedoConfirmation!=null)
                        albedoConfirmation.celebrate(tab,noteName(midi),position(index+1));
                }
                mark(index,settled?(Math.abs(cents)<=tolerance?2:cents<0?1:3):0);
                if(strings!=null){strings.deviation(cents,tolerance);strings.followStringLevel(rms);}
            }
            if(tab==1 || (upper!=null && tab==2)){
                gauge.setCents(cents);
                String frequency=String.format(Locale.getDefault(),"%.1f Hz",hz);
                gauge.setReading(noteName(midi),frequency);
                gauge.setContentDescription(noteName(midi)+" · "+frequency+" · "+Math.round(cents)+" cents");
                gauge.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
            }
            value.setText(String.format(Locale.getDefault(),"%s   ·   %.1f Hz   ·   %+.0f cents",noteName(midi),hz,cents));
        }
    }

    private StageDialog stage;
    private void openStage(){
        if(stage!=null)return;
        stage=new StageDialog(this,palette,tolerance,design,dialEffects(),()->action.performClick());
        stage.setOnDismissListener(d->stage=null);
        stage.show();updateStage();
    }
    private void updateStage(){
        if(pb!=null)pb.micState();
        if(stage!=null)stage.update(note.getText(),reading.getText(),detail.getText(),status.getText(),
                guidance.getContentDescription(),listening,tracker.stable(),locked,meter.target());
    }
    private void advanced(LinearLayout parent,PegLayout pegs){
        LinearLayout c=card(parent);
        button(c,I18n.t("Modo escenario"),palette.tile,INK).setOnClickListener(v->openStage());
        if(isDrums())button(c,I18n.t("Comparar platillos de oído"),palette.tile,INK).setOnClickListener(v->openCymbals());
        boolean stacked=paneWidthDp()<326 ||
            getResources().getConfiguration().fontScale>1.2f;
        LinearLayout calibration=row(c);
        settingChoice(calibration,I18n.t("Referencia ")+noteName(69),reference+" Hz",this::editReference);
        if(!stacked)calibration.addView(new View(this),dp(6),1);
        settingChoice(stacked?row(c):calibration,I18n.t("Tolerancia"),centRange(tolerance),()->{
            java.util.ArrayList<ProfileOption> options=new java.util.ArrayList<>();
            for(int n:new int[]{1,2,3,5,10})options.add(new ProfileOption(n,centRange(n),null));
            profileDialog(I18n.t("Margen para marcar afinado"),options,tolerance,n->tolerance=n).show();
        });
        slider(c,I18n.t("Sensibilidad"),sensitivity,true);
        slider(c,I18n.t("Suavizado"),smoothing,false);
        toggle(row(c),I18n.t("Estela y efectos de luz"),dialEffects(),on->{
            prefs.edit().putBoolean("dialEffects",on).apply();
            meter.setEffects(on);
        });
        space(c,6);
        if(pegs!=null){
            String[] layouts=stringViews(pegs);
            String key=pegLayoutKey(pegs.strings);
            LinearLayout layout=row(c);
            String viewLabel=instrument().name.equals("Guitarra")?I18n.t("Vista de guitarra"):I18n.t("Clavijero");
            tile(layout,viewLabel,layouts[headLayout],()->choose(viewLabel,layouts,headLayout,i->prefs.edit().putInt(key,i).apply()));
            if(headLayout!=0)tile(stacked?row(c):layout,I18n.t("Orientación"),leftHanded?I18n.t("Zurda"):I18n.t("Diestra"),()->choose(I18n.t("Orientación"),
                new String[]{I18n.t("Diestra"),I18n.t("Zurda")},leftHanded?1:0,i->{
                    leftHanded=i==1;prefs.edit().putBoolean("leftHanded",leftHanded).apply();
                }));
        }
        if(isDrums())tile(row(c),I18n.t("Orientación del set"),leftHanded?I18n.t("Zurda"):I18n.t("Diestra"),()->choose(I18n.t("Orientación del set"),
            new String[]{I18n.t("Diestra"),I18n.t("Zurda")},leftHanded?1:0,i->{
                leftHanded=i==1;prefs.edit().putBoolean("leftHanded",leftHanded).apply();
            }));
        String[] conventions={"C–D–E","Do–Re–Mi"};
        tile(row(c),I18n.t("Notación de notas"),conventions[latinNotes?1:0],
            ()->choose(I18n.t("Notación de notas"),conventions,latinNotes?1:0,i->latinNotes=i==1));
        LinearLayout switches=row(c);toggle(switches,I18n.t("Vibración al afinar"),vibrate,on->vibrate=on);toggle(stacked?row(c):switches,I18n.t("Sonido de referencia"),referenceSound,on->referenceSound=on);
        toggle(row(c),I18n.t("Sonido al confirmar afinación"),confirmationSound,on->{
            confirmationSound=on;
            if(on)playSamples(CHIME,44100,false);
        });
    }
    private String centRange(int n){return "±"+n+(n==1?" cent":" cents");}

    private void settingChoice(LinearLayout parent,String title,String value,Runnable open){
        LinearLayout tile=column();weight(parent,tile);pad(tile,10,8);
        tile.setBackground(keySurface(palette.tile,12));
        label(tile,title,14,INK);
        LinearLayout line=row(tile);
        TextView current=label(line,value,22,accent);stretch(current);bold(current);
        ImageView arrow=new ImageView(this);arrow.setImageResource(R.drawable.ic_down);
        arrow.setColorFilter(accent);line.addView(arrow,dp(16),dp(16));
        tile.setMinimumHeight(dp(56));tile.setFocusable(true);
        tile.setContentDescription(title+" · "+value+I18n.t(" · Cambiar"));
        tile.setOnClickListener(v->open.run());
    }

    private SeekBar settingBar(LinearLayout parent,String title,int max,int value){
        SeekBar bar=new SeekBar(this);bar.setContentDescription(title);bar.setMax(max);bar.setProgress(value);
        bar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(palette.border));
        bar.setProgressTintList(android.content.res.ColorStateList.valueOf(accent));
        bar.setThumbTintList(null);bar.setThumb(lens(accent,22));
        parent.addView(bar,-1,dp(48));return bar;
    }

    private void editReference(){
        LinearLayout body=column();pad(body,14,10);
        LinearLayout line=row(body);
        Button down=button(line,"−",palette.tile,INK);down.setLayoutParams(new LinearLayout.LayoutParams(dp(48),-2));
        down.setContentDescription(I18n.t("Bajar un hercio"));
        TextView value=label(line,"",30,INK);stretch(value);value.setGravity(Gravity.CENTER);bold(value);
        Button up=button(line,"+",palette.tile,INK);up.setLayoutParams(new LinearLayout.LayoutParams(dp(48),-2));
        up.setContentDescription(I18n.t("Subir un hercio"));
        SeekBar bar=settingBar(body,I18n.t("Referencia en hercios"),51,reference-415);
        Button reset=button(body,I18n.t("Restablecer 440 Hz"),palette.tile,INK);
        Runnable update=()->{
            int hz=415+bar.getProgress();value.setText(hz+" Hz");
            down.setEnabled(hz>415);up.setEnabled(hz<466);reset.setEnabled(hz!=440);
            if(android.os.Build.VERSION.SDK_INT>=30)bar.setStateDescription(hz+" Hz");
        };
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar view,int progress,boolean user){update.run();}
            public void onStartTrackingTouch(SeekBar view){} public void onStopTrackingTouch(SeekBar view){}
        });
        down.setOnClickListener(v->bar.setProgress(bar.getProgress()-1));
        up.setOnClickListener(v->bar.setProgress(bar.getProgress()+1));
        reset.setOnClickListener(v->bar.setProgress(25));
        update.run();
        ScrollView scroll=new ScrollView(this);scroll.addView(body);
        dialog(I18n.t("Referencia ")+noteName(69)).setView(scroll).setNegativeButton(I18n.t("Cancelar"),null)
            .setPositiveButton(I18n.t("Aplicar"),(d,i)->{reference=415+bar.getProgress();save();render();}).show();
    }

    private void slider(LinearLayout parent,String title,int initial,boolean gain){
        space(parent,6);
        LinearLayout box=column();parent.addView(box,-1,-2);pad(box,10,6);
        box.setBackground(hardware(InstrumentHardware.Surface.WELL,palette.tile,12));
        LinearLayout line=row(box);
        TextView name=label(line,title,16,INK);stretch(name);bold(name);
        TextView value=label(line,initial+" %",17,accent);bold(value);value.setFontFeatureSettings("tnum");
        label(box,gain?I18n.t("Más sensibilidad detecta sonidos más suaves."):I18n.t("Más suavizado estabiliza la aguja y retrasa su respuesta."),13,MUTED);
        SeekBar bar=settingBar(box,title,100,initial);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar view,int progress,boolean user){
                value.setText(progress+" %");
                if(gain){sensitivity=progress;mic.setSensitivity(progress);}else smoothing=progress;
                prefs.edit().putInt(gain?"sensitivity":"smoothing",progress).apply();
            }
            public void onStartTrackingTouch(SeekBar view){} public void onStopTrackingTouch(SeekBar view){}
        });
    }
    interface ToggleChange { void set(boolean value); }
    private void toggle(LinearLayout r,String name,boolean val,ToggleChange change){
        Switch s=new Switch(this);weight(r,s);s.setText(name);s.setTextColor(INK);s.setTextSize(12);s.setChecked(val);
        s.setTrackTintList(android.content.res.ColorStateList.valueOf(palette.border));
        s.setThumbTintList(new android.content.res.ColorStateList(new int[][]{{android.R.attr.state_checked},{}},new int[]{accent,MUTED}));
        s.setOnCheckedChangeListener((b,on)->{change.set(on);save();});
    }
    private void playReference(){
        int midi=pair!=null?profile().notes[pair.index()]:target>0?profile().notes[target-1]:lastGoal>=0?lastGoal:profile().notes[0];
        if(playTone(midi,false) && piano!=null)piano.mark(midi,target>0?target+20:-1);
    }

    private static final int REFERENCE_TONE_MS=1100;

    private boolean playTone(int midi,boolean continuous){
        double hz=PitchTracker.frequency(midi,reference);
        int rate=44100;
        short[] data=ReferenceTone.render(hz,rate,REFERENCE_TONE_MS,continuous);
        return playSamples(data,rate,continuous);
    }

    private static short[] confirmationChime(){
        // Two overlapping mallet notes, with a soft attack and a short ringing tail.
        int rate=44100;
        short[] data=new short[rate*38/100];
        for(int i=0;i<data.length;i++){
            double t=(double)i/rate;
            double value=.74*bell(t,659.25)+bell(t-.105,987.77);
            double release=Math.min(1,(data.length-1-i)/(rate*.025));
            data[i]=(short)(9000*value*release);
        }
        return data;
    }
    private static double bell(double t,double hz){
        if(t<=0)return 0;
        double phase=2*Math.PI*hz*t;
        return Math.min(1,t/.008)*Math.exp(-11*t)*
            (Math.sin(phase)+.23*Math.exp(-8*t)*Math.sin(2*phase));
    }
    private static final short[] CHIME=confirmationChime();
    private boolean playSamples(short[] data,int rate,boolean continuous){
        stopTone();
        int frames=data.length;
        int releaseAfter=frames*1000/rate+150;
        try{
            android.media.AudioTrack track=new android.media.AudioTrack(android.media.AudioManager.STREAM_MUSIC,rate,
                android.media.AudioFormat.CHANNEL_OUT_MONO,android.media.AudioFormat.ENCODING_PCM_16BIT,
                frames*2,android.media.AudioTrack.MODE_STATIC);
            tone=track;
            if(track.write(data,0,frames)==frames && (!continuous || track.setLoopPoints(0,frames,-1)==android.media.AudioTrack.SUCCESS)){
                track.setVolume(1f);track.play();
                toneEnds=continuous?Long.MAX_VALUE:android.os.SystemClock.elapsedRealtime()+releaseAfter;
                updateScreenAwake();
                if(!continuous)audioTimer.postDelayed(()->{if(tone==track)stopTone();},releaseAfter);
                return true;
            }
        }catch(IllegalArgumentException | IllegalStateException ignored){}
        stopTone();
        notice(I18n.t("No se pudo reproducir el tono"));
        return false;
    }

    private void stopTone(){
        if(tone==null){updateScreenAwake();return;}
        if(piano!=null)piano.mark(-1,target>0?target+20:-1);
        tone.release();
        tone=null;
        toneEnds=android.os.SystemClock.elapsedRealtime()+150;
        updateScreenAwake();
    }

    private void updateScreenAwake(){
        boolean active=visible && (listening || tone!=null || (earPanel!=null && earPanel.sequence!=EarSequence.OFF));
        int flag=android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON;
        getWindow().setFlags(active?flag:0,flag);
        if(upper!=null)upper.getWindow().setFlags(active?flag:0,flag);
        if(earPanel!=null && earPanel.window!=null && earPanel.window.getWindow()!=null)
            earPanel.window.getWindow().setFlags(active?flag:0,flag);
    }
    private enum EarSequence { OFF, REPEAT, WALK }

    private final class EarPanel {
        private final Button[] notes=new Button[12];
        private final android.media.AudioManager audio=(android.media.AudioManager)getSystemService(AUDIO_SERVICE);
        private final android.media.AudioManager.OnAudioFocusChangeListener focus=change->{if(change<0)stop();};
        private int midi=Math.max(21,Math.min(108,prefs.getInt("earNote",target>0?profile().notes[target-1]:69)));
        private boolean playing;
        private TextView pitchLabel,frequency,phaseLabel,octave,stepLabel;
        private boolean sounding;
        private final Runnable finishPulse=()->{
            sounding=false;
            endStringPulse();
            showPhase();
        };
        private LinearLayout freeKeys,steps;
        private Button mode,previous,next;
        private Headstock referencePegs;
        private DrumKit referenceDrums;
        private InstrumentBoard referenceBoard;
        private PianoKeys earKeys;
        private boolean guided;
        private EarSequence sequence=EarSequence.OFF;
        private static final int MAX_PAUSE_SECONDS=10;
        private int pauseSeconds=Math.max(1,Math.min(MAX_PAUSE_SECONDS,prefs.getInt("earPauseSeconds",3)));
        private long lastToneStart;
        private final android.os.Handler timer=new android.os.Handler(android.os.Looper.getMainLooper());
        private final Runnable repeatTick=this::advanceSequence;
        private Button repeat,walk,shorter,longer;
        private TextView pauseLabel;
        private int step=pair!=null?pair.index():Math.max(0,target-1);
        private Button lower,higher,play;
        private AlertDialog window;

        void show(){
            stopTone();
            LinearLayout panel=column();
            boolean shortWindow=getResources().getConfiguration().screenHeightDp<460*getResources().getConfiguration().fontScale;
            ScrollView scroll=new ScrollView(MainActivity.this);
            LinearLayout body=column();scroll.addView(body);
            LinearLayout readout=row(shortWindow?body:panel);
            pad(readout,16,6);
            readout.setBackground(hardware(InstrumentHardware.Surface.WELL,palette.tile,12));
            pitchLabel=label(readout,"",46,INK);
            pitchLabel.setIncludeFontPadding(false);
            pitchLabel.setTypeface(design==null?Typeface.DEFAULT_BOLD:design.title);
            LinearLayout metrics=column();weight(readout,metrics);
            metrics.setGravity(Gravity.END);
            frequency=label(metrics,"",18,INK);
            frequency.setGravity(Gravity.END);frequency.setFontFeatureSettings("tnum");
            phaseLabel=label(metrics,"",14,accent);phaseLabel.setGravity(Gravity.END);
            panel.addView(scroll,-1,-2);
            pad(body,12,8);
            if(isPiano())earKeys=new PianoKeys(body,value->{
                if(guided){step=value-21;playStep();return;}
                select(value);
                if(!playing && acquireFocus()){
                    playing=playTone(midi,true);
                    if(!playing)audio.abandonAudioFocus(focus);
                    refresh();
                }
            },midi);
            steps=column();body.addView(steps,-1,-2);
            stepLabel=label(steps,"",15,MUTED);stepLabel.setGravity(Gravity.CENTER);pad(stepLabel,4,8);
            PegLayout layout=PegLayout.forInstrument(instrument().name,profile().notes.length,instrument().variants[variant].equals("Eléctrico"));
            if(layout!=null){
                guided=true;
                referencePegs=addHeadstock(steps,layout);
                for(int i=0;i<layout.strings;i++){
                    final int string=i;
                    TextView peg=pegButton(i+1,referencePegs.stringsView);
                    peg.setOnClickListener(v->{step=string;playStep();});
                    referencePegs.addView(peg);
                }
            }
            if(isDrums()){
                guided=true;
                referenceDrums=addDrumKit(steps);
                for(int i=0;i<profile().notes.length;i++){
                    final int tom=i;
                    TextView pad=pegButton(i+1,false);
                    pad.setOnClickListener(v->{step=tom;playStep();});
                    referenceDrums.addView(pad);
                }
            }
            if(InstrumentModel.board(instrument().name)){
                guided=true;referenceBoard=addInstrumentBoard(steps);
                for(int i=0;i<profile().notes.length;i++){
                    final int index=i;TextView key=pegButton(i+1,false);referenceBoard.addView(key);
                    key.setOnClickListener(v->{step=index;playStep();});
                }
            }
            LinearLayout nav=row(steps);
            previous=button(nav,I18n.t("Anterior"),palette.tile,INK);stretch(previous);
            nav.addView(new View(MainActivity.this),dp(6),1);
            next=button(nav,I18n.t("Siguiente"),palette.tile,INK);stretch(next);
            previous.setOnClickListener(v->{step--;playStep();});
            next.setOnClickListener(v->{step++;playStep();});
            if(referencePegs!=null || referenceDrums!=null || referenceBoard!=null){
                space(steps,6);
                boolean inline=getResources().getConfiguration().screenWidthDp>=350 &&
                    getResources().getConfiguration().fontScale<=1.15f;
                LinearLayout sequences=inline?row(steps):steps;
                repeat=button(sequences,"",palette.tile,INK);
                if(inline){stretch(repeat);sequences.addView(new View(MainActivity.this),dp(6),1);}
                repeat.setOnClickListener(v->toggleSequence(EarSequence.REPEAT));
                walk=button(sequences,"",palette.tile,INK);
                if(inline)stretch(walk);
                walk.setOnClickListener(v->toggleSequence(EarSequence.WALK));
                space(steps,6);
                LinearLayout timing=row(steps);
                timing.setBackground(hardware(InstrumentHardware.Surface.WELL,palette.tile,12));
                shorter=button(timing,"−",palette.tile,INK);
                shorter.setLayoutParams(new LinearLayout.LayoutParams(dp(52),-2));
                shorter.setContentDescription(I18n.t("Acortar pausa"));
                pauseLabel=label(timing,"",16,INK);
                stretch(pauseLabel);
                pauseLabel.setGravity(Gravity.CENTER);
                longer=button(timing,"+",palette.tile,INK);
                longer.setLayoutParams(new LinearLayout.LayoutParams(dp(52),-2));
                longer.setContentDescription(I18n.t("Alargar pausa"));
                shorter.setOnClickListener(v->setPause(pauseSeconds-1));
                longer.setOnClickListener(v->setPause(pauseSeconds+1));
            }
            freeKeys=column();body.addView(freeKeys,-1,-2);
            if(earKeys==null)label(freeKeys,I18n.t("Nota"),14,MUTED);
            int columns=getResources().getConfiguration().fontScale>1.25f?3:4;
            for(int r=0;earKeys==null && r<12/columns;r++){
                LinearLayout keys=row(freeKeys);
                for(int col=0;col<columns;col++){
                    int pitch=r*columns+col;
                    Button key=button(keys,(latinNotes?Catalog.SOLFEGE:Catalog.NAMES)[pitch],palette.tile,INK);
                    stretch(key);
                    notes[pitch]=key;
                    key.setOnClickListener(v->select(midi/12*12+pitch));
                }
            }
            space(freeKeys,8);
            LinearLayout register=row(freeKeys);
            lower=button(register,"−",palette.tile,INK);
            stretch(lower); lower.setContentDescription(I18n.t("Bajar octava"));
            octave=label(register,"",16,INK); stretch(octave); octave.setGravity(Gravity.CENTER);
            higher=button(register,"+",palette.tile,INK);
            stretch(higher); higher.setContentDescription(I18n.t("Subir octava"));
            lower.setOnClickListener(v->select(Math.max(21,midi-12)));
            higher.setOnClickListener(v->select(Math.min(108,midi+12)));
            space(body,12);
            play=button(body,"",palette.fill,palette.onFill);
            play.setOnClickListener(v->{
                if(guided){playStep();return;}
                if(playing){stop();return;}
                if(!acquireFocus())return;
                playing=playTone(midi,true);
                if(!playing)audio.abandonAudioFocus(focus);
                refresh();
            });
            space(body,6);
            mode=button(body,"",PANEL,INK);
            mode.setOnClickListener(v->{stop();stopTone();guided=!guided;if(guided)playStep();else refresh();});
            refresh();
            window=dialog(I18n.t("Afinar de oído")).setView(panel).setNegativeButton(I18n.t("Cerrar"),null).create();
            window.setOnDismissListener(d->{stop();stopTone();earPanel=null;if(upper!=null)resetFace();});
            window.show();
            updateScreenAwake();
        }

        private void select(int value){
            if(value==midi)return;
            midi=value;
            prefs.edit().putInt("earNote",midi).apply();
            if(playing && !playTone(midi,true))stop();
            refresh();
        }
        private void playStep(){
            soundStep();
            refresh();
        }

        private boolean acquireFocus(){
            if(audio.requestAudioFocus(focus,android.media.AudioManager.STREAM_MUSIC,
                    android.media.AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)==android.media.AudioManager.AUDIOFOCUS_REQUEST_GRANTED)return true;
            notice(I18n.t("Audio no disponible"));
            return false;
        }

        private void soundStep(){
            if(!playTone(profile().notes[step],false)){
                stop();
                return;
            }
            sounding=true;
            if(referencePegs!=null)referencePegs.pluck(step,REFERENCE_TONE_MS);
            showPhase();
            timer.removeCallbacks(finishPulse);
            timer.postDelayed(finishPulse,REFERENCE_TONE_MS);
            lastToneStart=android.os.SystemClock.uptimeMillis();
            if(sequence!=EarSequence.OFF)scheduleRepeat();
        }

        private void toggleSequence(EarSequence requested){
            if(sequence==requested){
                stop();
                return;
            }
            if(sequence==EarSequence.OFF && !acquireFocus())return;
            sequence=requested;
            playStep();
        }

        private void advanceSequence(){
            if(sequence==EarSequence.WALK){
                step=(step+1)%profile().notes.length;
                playStep();
            }else if(sequence==EarSequence.REPEAT){
                soundStep();
            }
        }

        private void scheduleRepeat(){
            timer.removeCallbacks(repeatTick);
            timer.postAtTime(repeatTick,lastToneStart+REFERENCE_TONE_MS+pauseSeconds*1000L);
        }

        private void setPause(int seconds){
            pauseSeconds=seconds;
            prefs.edit().putInt("earPauseSeconds",seconds).apply();
            updateRepeatControls();
            if(sequence!=EarSequence.OFF)scheduleRepeat();
        }

        private void updateRepeatControls(){
            styleSequence(repeat,EarSequence.REPEAT,I18n.t("Repetir nota"),I18n.t("Parar repetición"));
            styleSequence(walk,EarSequence.WALK,I18n.t("Recorrer notas"),I18n.t("Parar recorrido"));
            pauseLabel.setText(I18n.t("Pausa: ")+pauseSeconds+" s");
            shorter.setEnabled(pauseSeconds>1);
            longer.setEnabled(pauseSeconds<MAX_PAUSE_SECONDS);
        }
        private void styleSequence(Button button,EarSequence option,String start,String stop){
            boolean active=sequence==option;
            button.setSelected(active);
            button.setBackground(keySurface(active?palette.fill:palette.tile,12));
            button.setTextColor(active?palette.onFill:INK);
            if(active)buttonIcon(button,stop,R.drawable.ic_stop,palette.onFill);
            else{button.setText(start);button.setContentDescription(start);}
        }
        private void updateBadge(int index){
            if(earKeys!=null){earKeys.showProgress(index);return;}
            android.view.ViewGroup bank=referencePegs!=null?referencePegs:referenceDrums!=null?referenceDrums:referenceBoard;
            if(bank==null)return;
            TextView label=(TextView)bank.getChildAt(index);
            boolean verified=round.confirmed.get(index);
            setPegLabel(label,index+1,"",verified,referencePegs!=null && referencePegs.stringsView);
            label.setContentDescription(position(index+1)+" · "+noteName(profile().notes[index])+(verified?I18n.t(" · Verificada"):""));
        }
        private void showPhase(){
            boolean audible=guided?sounding:playing;
            if(upper!=null){
                int key=guided?profile().notes[step]:midi;
                note.setText(noteName(key));reading.setText(String.format(Locale.getDefault(),"%.2f Hz",PitchTracker.frequency(key,reference)));
                detail.setText(I18n.t("Referencia"));status.setText(audible?I18n.t("●  SONANDO"):I18n.t("○  DE OÍDO"));
                guidance.setVisibility(View.GONE);objective.setVisibility(View.GONE);stability.setVisibility(View.INVISIBLE);
                setDeviation(audible?0:Double.NaN);
            }
            if(earKeys!=null){int pitch=guided?profile().notes[step]:midi;earKeys.mark(audible?pitch:-1,pitch);}
            play.setSelected(audible);
            phaseLabel.setText(audible?I18n.t("●  Sonando"):sequence!=EarSequence.OFF?I18n.t("Pausa · toca y compara"):I18n.t("En espera"));
            phaseLabel.setTextColor(audible?accent:MUTED);
            if(guided && referenceDrums!=null){
                for(int i=0;i<referenceDrums.getChildCount();i++)
                    referenceDrums.style((TextView)referenceDrums.getChildAt(i),i==step,i==step && sounding);
            }
            if(guided && referenceBoard!=null)for(int i=0;i<referenceBoard.getChildCount();i++)
                referenceBoard.style((TextView)referenceBoard.getChildAt(i),i==step,i==step && sounding);
            if(!guided || referencePegs==null)return;
            for(int i=0;i<referencePegs.getChildCount();i++){
                TextView peg=(TextView)referencePegs.getChildAt(i);
                boolean active=i==step;
                boolean lit=active && sounding;
                stylePeg(peg,active,lit);
            }
        }
        private void refresh(){
            mode.setText(guided?I18n.t("Cambiar a tono libre"):referencePegs!=null?(referencePegs.stringsView?I18n.t("Volver a las cuerdas"):I18n.t("Volver al clavijero")):referenceDrums!=null?I18n.t("Volver al set"):I18n.t("Recorrer afinación"));
            steps.setVisibility(guided?View.VISIBLE:View.GONE);
            freeKeys.setVisibility(guided?View.GONE:View.VISIBLE);
            int keyMidi=guided?profile().notes[step]:midi;
            pitchLabel.setText(noteName(keyMidi));
            frequency.setText(String.format(Locale.getDefault(),"%.2f Hz",PitchTracker.frequency(keyMidi,reference)));
            showPhase();
            if(guided){
                stepLabel.setText(profile().title(latinNotes)+" · "+position(step+1)+" ("+(step+1)+"/"+profile().notes.length+")");
                if(referencePegs!=null || referenceDrums!=null || referenceBoard!=null)updateRepeatControls();
                if(referencePegs!=null){
                    referencePegs.select(step);
                    if(referencePegs.usesRail()){
                        View peg=referencePegs.getChildAt(step);
                        HorizontalScrollView rail=(HorizontalScrollView)referencePegs.getParent();
                        rail.post(()->rail.scrollTo(peg.getLeft()-(rail.getWidth()-peg.getWidth())/2,0));
                    }
                }
                previous.setEnabled(step>0);next.setEnabled(step+1<profile().notes.length);
                buttonIcon(play,I18n.t("Tocar esta nota"),R.drawable.ic_play,palette.onFill);
                return;
            }
            octave.setText(I18n.t("Octava ")+(midi/12-1));
            for(int i=0;earKeys==null && i<notes.length;i++){
                int key=midi/12*12+i;
                boolean active=key==midi;
                notes[i].setEnabled(key>=21 && key<=108);
                notes[i].setSelected(active);
                notes[i].setTextColor(keyInk(active?palette.onFill:INK));
                notes[i].setBackground(keySurface(active?palette.fill:palette.tile,8));
            }
            lower.setEnabled(midi/12>21/12);
            higher.setEnabled(midi/12<108/12);
            buttonIcon(play,playing?I18n.t("Detener tono"):I18n.t("Reproducir tono"),playing?R.drawable.ic_stop:R.drawable.ic_play,palette.onFill);
        }
        private void endStringPulse(){
            if(referencePegs!=null)referencePegs.damp();
        }
        private void stop(){
            endStringPulse();
            timer.removeCallbacks(repeatTick);
            timer.removeCallbacks(finishPulse);
            boolean focused=playing || sequence!=EarSequence.OFF;
            if(!focused && !sounding)return;
            sounding=false;
            sequence=EarSequence.OFF;
            playing=false;
            stopTone();
            if(focused)audio.abandonAudioFocus(focus);
            refresh();
        }
    }
    private void showObjective(int midi){
        objective.setText("◎  "+noteName(midi));
        objective.setContentDescription(targetText(midi));
    }
    private String targetText(int midi){
        return String.format(Locale.getDefault(),I18n.t("Objetivo  %s  ·  %.2f Hz"),noteName(midi),PitchTracker.frequency(midi,reference));
    }
    private void refreshRound(){
        int count=round.confirmed.cardinality(), shared=round.shared.cardinality();
        String label=count==profile().notes.length?I18n.t("Ronda completa"):count+I18n.t(" de ")+profile().notes.length+I18n.t(" verificadas");
        if(shared>0)label+=I18n.t(" · Unísonos detectados: ")+shared;
        progress.setText(label);
        progress.setVisibility(count+shared>0 || guidedListening?View.VISIBLE:View.GONE);
        restart.setVisibility(count+shared==0?View.GONE:View.VISIBLE);
    }
    private void highlight(int index,int state){
        if(index==highlighted && state==chipState)return;
        if(piano!=null){
            if(highlighted==-2){for(int i=0;i<88;i++)piano.showProgress(i);}
            else piano.showProgress(index);
            highlighted=index;chipState=state;return;
        }
        int old=highlighted; highlighted=index;chipState=state;
        for(int i=0;i<stringRow.getChildCount();i++){
            if(old!=-2 && i!=old && i!=index)continue;
            TextView chip=(TextView)stringRow.getChildAt(i);
            boolean checked=pair==null && round.confirmed.get(i);
            boolean shared=pair==null && round.shared.get(profile().notes[i]);
            String marker=shared?" ≈":"";
            if(!checked && !shared && i==index && (state==1 || state==3))marker=state==1?" ↓":" ↑";
            setPegLabel(chip,i+1,marker,checked,headstock!=null && headstock.stringsView);
            chip.setSelected(i==index);
            chip.setContentDescription(position(i+1)+" · "+noteName(profile().notes[i])+
                (checked?I18n.t(" · Verificada"):shared?I18n.t(" · Unísono detectado"):"")+(i==index?new String[]{"",I18n.t(" · Grave"),I18n.t(" · Afinado"),I18n.t(" · Agudo")}[state]:""));
            if(stringRow instanceof DrumKit)((DrumKit)stringRow).style(chip,i==index,i==index);
            else if(stringRow instanceof InstrumentBoard)((InstrumentBoard)stringRow).style(chip,i==index,i==index || checked);
            else if(headstock!=null)stylePeg(chip,i==index,i==index);
            else{
                chip.setTextColor(i==index?palette.onFill:INK);
                chip.setBackground(keySurface(i==index?palette.fill:palette.tile,9));
            }
        }
        if(headstock!=null){
            headstock.setConfirmed(pair==null?round.confirmed:new java.util.BitSet());
            headstock.select(index);headstock.stringState(state);
            if(index>=0 && old!=index && headstock.getParent() instanceof ScrollView){
                View peg=headstock.getChildAt(index);
                peg.post(()->peg.requestRectangleOnScreen(new android.graphics.Rect(0,0,peg.getWidth(),peg.getHeight()),false));
            }
        }
        if(stringRow.getParent() instanceof HorizontalScrollView && index>=0 && old!=index){
            View chip=stringRow.getChildAt(index);
            HorizontalScrollView strip=(HorizontalScrollView)stringRow.getParent();
            chip.post(()->strip.smoothScrollTo(chip.getLeft()-(strip.getWidth()-chip.getWidth())/2,0));
        }
    }
    private void setDeviation(double cents){
        meter.setCents(cents);
        if(headstock!=null)headstock.deviation(cents,tolerance);
    }
    private void resetFace() {
        if(stabilityLine!=null)stabilityLine.setVisibility(listening?View.VISIBLE:View.GONE);
        if(headstock!=null)headstock.damp();
        if(pair!=null)pair.interrupt();
        tracker.reset(); clearReading();
        level.setText("▁▂▃▄▅");level.setAlpha(0.35f);
        buttonIcon(action,shortAudioLabels()?(listening?I18n.t("Pausar"):I18n.t("Activar")):(listening?I18n.t("Pausar micrófono"):I18n.t("Activar micrófono")),
            listening?R.drawable.ic_pause:R.drawable.ic_mic,palette.onFill);
        action.setSelected(listening);
        action.setContentDescription(listening?I18n.t("Pausar micrófono"):I18n.t("Activar micrófono"));
        status.setText(listening ? I18n.t("●  ESCUCHANDO") : I18n.t("○  EN PAUSA"));
        updateStage();
    }
    private void clearReading(){
        if(piano!=null)piano.mark(-1,target>0?target+20:-1);
        if(pair!=null){showPair(0,false);return;}
        autoStrings.reset();
        round.interrupt();locked=false;lastGoal=-1;highlight(target-1,0);
        if(target==0){
            note.setText("—");reading.setText("— Hz");detail.setText("— cents");
        }else{
            int goal=profile().notes[target-1];
            note.setText(noteName(goal));
            reading.setText(String.format(Locale.getDefault(),"%.2f Hz",PitchTracker.frequency(goal,reference)));
            detail.setText(I18n.t("Nota objetivo"));
        }
        setDeviation(Double.NaN);guidance.setTextColor(INK);
        stability.setVisibility(View.INVISIBLE);
        stability.setText(listening?I18n.t("Esperando señal"):I18n.t("Micrófono en pausa"));
        guidance.setVisibility(listening?View.VISIBLE:View.GONE);
        guidance.setText(!listening?"":guidedListening?
            (waitForRelease?I18n.t("Apaga la cuerda anterior y toca "):I18n.t("Toca "))+position(target)+" · "+noteName(profile().notes[target-1]):I18n.t("Toca una sola nota"));
        objective.setVisibility(listening?View.VISIBLE:View.GONE);
        if(target==0){objective.setText("◎  "+I18n.t("Auto"));objective.setContentDescription(I18n.t("Objetivo automático"));}
        else showObjective(profile().notes[target-1]);
    }
    private void showFeedback(String message){
        guidance.setVisibility(View.VISIBLE);guidance.setText(message);
    }
    private void showPair(double liveHz,boolean stable){
        int[] notes=profile().notes;
        int index=pair.index();
        boolean second=pair.anchorHz>0;
        double expected=pair.expectedHz(PitchTracker.frequency(notes[pair.first],reference));
        double hz=pair.waitingForMute?0:liveHz>0?liveHz:pair.lastSecondHz;
        double cents=hz>0?PitchTracker.cents(hz,expected):Double.NaN;
        boolean settled=hz>0 && (liveHz>0?stable:pair.lastSecondHz>0);
        boolean inTune=settled && Math.abs(cents)<=tolerance;
        String interval=pair.semitones==0?I18n.t("Unísono"):Math.abs(pair.semitones)==12?I18n.t("Octava"):pair.semitones+I18n.t(" semitonos");
        objective.setVisibility(View.VISIBLE);
        objective.setContentDescription(null);
        objective.setText(courseLabel(index+1)+" · "+interval+" · "+noteName(notes[pair.first])+" / "+noteName(notes[pair.first+1]));
        note.setText(noteName(hz>0?PitchTracker.detected(hz,reference):notes[index]));
        reading.setText(hz>0?String.format(Locale.getDefault(),"%.2f Hz",hz):"");
        detail.setText(hz>0?String.format(Locale.getDefault(),"%+.1f cents",cents):"");
        setDeviation(cents);
        highlight(index,settled?(inTune?2:cents<0?1:3):0);
        stability.setText(I18n.t("Última lectura"));
        stability.setVisibility(liveHz<=0 && pair.lastSecondHz>0?View.VISIBLE:View.INVISIBLE);
        guidance.setTextColor(settled?palette.signal(cents,tolerance):INK);
        guidance.setVisibility(listening?View.VISIBLE:View.GONE);
        if(!listening)guidance.setText("");
        else if(pair.waitingForMute)guidance.setText(I18n.t("Primera cuerda medida · silénciala"));
        else if(!second)guidance.setText(!settled?I18n.t("Toca solo la primera cuerda"):
            inTune?I18n.t("Mantén la primera cuerda"):I18n.t("Afina la primera cuerda · ")+(cents<0?I18n.t("sube el tono"):I18n.t("baja el tono")));
        else guidance.setText(!settled?I18n.t("Toca solo la segunda cuerda"):inTune?I18n.t("✓ Par a intervalo"):
            I18n.t("Segunda cuerda ")+(cents<0?I18n.t("grave · sube el tono"):I18n.t("aguda · baja el tono")));
        nextPair.setEnabled(second && inTune);
    }
    private void updateMicTarget(boolean hasStrings){
        if(pb!=null)return;
        int index=pair==null?target-1:pair.waitingForMute?pair.first:pair.index();
        mic.setTarget(hasStrings && index>=0?PitchTracker.frequency(profile().notes[index],reference):0);
    }
    private void startListening() {
        if(!visible){resumeMic=true;return;}
        if(listening)return;
        mic.setSensitivity(sensitivity);resumeMic=false;listening=true; updateScreenAwake(); resetFace(); mic.start(this);
    }
    private void stopListening() { mic.stop(); listening=false; updateScreenAwake(); resetFace(); }
    @Override public void failed() { stopListening(); status.setText(I18n.t("Sin entrada")); showFeedback(I18n.t("Sin entrada"));updateStage(); }
    @Override public void pitch(double hz,double rms) {
        if(pb!=null){pb.pitch(hz,rms);return;}
        updatePitch(hz,rms);updateStage();
    }
    private void updatePitch(double hz,double rms) {
        if(upper!=null && earPanel!=null)return;
        if(android.os.SystemClock.elapsedRealtime()<toneEnds || ((guidedListening || pair!=null) && earPanel!=null))return;
        if(guidedListening && waitForRelease){
            silentFrames=hz<=0?silentFrames+1:0;
            if(silentFrames>=2){waitForRelease=false;clearReading();}
            return;
        }
        int bars=(int)Math.max(0,Math.min(5,Math.round(Math.log10(1+rms/35)*2)));
        level.setText("▁▂▃▄▅".substring(0,bars)+"·····".substring(bars));level.setAlpha(1);
        level.setContentDescription(I18n.t("Nivel de entrada ")+bars+I18n.t(" de 5"));
        double measured=tracker.update(hz,smoothing);
        if(pair!=null){
            boolean wasWaiting=pair.waitingForMute;
            pair.observe(hz,measured,tracker.stable(),PitchTracker.frequency(profile().notes[pair.first],reference),tolerance);
            if(wasWaiting!=pair.waitingForMute){
                tracker.reset();updateMicTarget(true);measured=0;
            }
            showPair(hz>0?measured:0,tracker.stable());
            if(headstock!=null && hz>0 && !pair.waitingForMute)headstock.followStringLevel(rms);
            return;
        }
        if(measured==0){if(lastGoal!=-1)clearReading();return;}
        objective.setVisibility(View.VISIBLE);
        int detected=PitchTracker.detected(measured,reference);
        if(piano!=null)piano.mark(detected,target>0?target+20:-1);
        double midi=69+PitchTracker.cents(measured,reference)/100;
        int goal=target==0?Catalog.nearest(profile().notes,midi):profile().notes[target-1];
        if(target==0 && stringInstrument){
            if(hz<=0){round.interrupt();return;}
            int rawGoal=Catalog.nearest(profile().notes,69+PitchTracker.cents(hz,reference)/100);
            int held=autoStrings.update(rawGoal,android.os.SystemClock.elapsedRealtime());
            if(autoStrings.ambiguous() || held!=rawGoal || held!=goal){
                round.interrupt();
                locked=false;
                int index=0;
                while(profile().notes[index]!=held)index++;
                highlight(index,0);
                lastGoal=held;
                showObjective(held);
                guidance.setTextColor(MUTED);
                guidance.setText(autoStrings.ambiguous()?
                    (isDrums()?I18n.t("Toca en el set el tambor que vas a afinar"):headstock==null?I18n.t("Elige la nota que vas a afinar"):I18n.t("Elige la cuerda en el clavijero")):
                    I18n.t("Escuchando la nota…"));
                stability.setVisibility(View.VISIBLE);
                stability.setText(autoStrings.ambiguous()?I18n.t("Entre dos cuerdas"):I18n.t("Detectando"));
                note.setText(noteName(held));reading.setText("— Hz");detail.setText("— cents");
                setDeviation(Double.NaN);
                return;
            }
        }
        double cents=PitchTracker.cents(measured,PitchTracker.frequency(goal,reference));
        int idx=target-1;
        if(target==0){idx=0;while(profile().notes[idx]!=goal)idx++;}
        boolean inTune=Math.abs(cents)<=tolerance;
        boolean stable=tracker.stable();
        boolean wasConfirmed=round.confirmed.get(idx);
        if(round.observe(profile().notes,idx,target==0,stable,cents,tolerance,android.os.SystemClock.elapsedRealtime())){
            boolean newlyConfirmed=earPanel==null && !wasConfirmed && round.confirmed.get(idx);
            if(newlyConfirmed && confirmationSound)playSamples(CHIME,44100,false);
            if(earPanel!=null)earPanel.updateBadge(idx);
            highlighted=-2;refreshRound();
            if(guidedListening && round.confirmed.get(idx)){
                int next=round.confirmed.nextClearBit(0);
                if(next>=profile().notes.length){
                    guidedListening=false;
                    render();
                    showFeedback(I18n.t("✓ Ronda completa"));
                }else{
                    waitForRelease=profile().notes[next]==goal;
                    silentFrames=0;
                    target=next+1;
                    updateMicTarget(true);
                    save();
                    tracker.reset();
                    clearReading();
                }
                if(newlyConfirmed)meter.celebrate();
                return;
            }
            if(newlyConfirmed)meter.celebrate();
        }
        highlight(idx,stable?(inTune?2:cents<0?1:3):0);
        if(headstock!=null && earPanel==null && hz>0)headstock.followStringLevel(rms);
        long now=android.os.SystemClock.elapsedRealtime();
        if(stable && inTune && vibrate && (!locked || lastGoal!=goal) && now-lastVibration>1000){
            guidance.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);lastVibration=now;
        }
        if(stable)locked=inTune;
        lastGoal=goal;
        note.setText(noteName(detected));
        reading.setText(String.format(Locale.getDefault(),"%.2f Hz",measured));
        detail.setText(String.format(Locale.getDefault(),"%+.1f cents",cents));
        stability.setVisibility(View.VISIBLE); stability.setText(tracker.state());
        guidance.setTextColor(stable?palette.signal(cents,tolerance):MUTED);
        boolean strings=!instrument().name.equals("Piano") && !instrument().name.equals("Cromático") && !instrument().name.equals("Batería");
        guidance.setText(!stable?I18n.t("Escuchando la nota…"):inTune?I18n.t("✓  AFINADO"):cents<0?
            (strings?I18n.t("↓  GRAVE · Aumenta la tensión"):I18n.t("↓  GRAVE · Sube el tono")):
            (strings?I18n.t("↑  AGUDO · Disminuye la tensión"):I18n.t("↑  AGUDO · Baja el tono")));
        showObjective(goal); setDeviation(cents);
    }
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results) {
        super.onRequestPermissionsResult(code,permissions,results);
        if(code==2){
            if(results.length>0 && results[0]==PackageManager.PERMISSION_GRANTED && isDrums())openCymbals();
            else notice(I18n.t("Se necesita el micrófono para comparar platillos"));
            return;
        }
        if (code!=1) return;
        if (results.length>0 && results[0]==PackageManager.PERMISSION_GRANTED) startListening();
        else{
            status.setText(I18n.t("Sin permiso"));
            showFeedback(I18n.t("Habilita el micrófono en Ajustes"));updateStage();
        }
    }
    @Override protected void onSaveInstanceState(Bundle state){
        if(pair!=null){
            state.putInt("pairFirst",pair.first);state.putDouble("pairAnchor",pair.anchorHz);
            state.putBoolean("pairMute",pair.waitingForMute);state.putDouble("pairSecond",pair.lastSecondHz);
        }
        if(appearancePanel!=null){
            state.putString("previewTheme",theme.name());state.putString("previewLight",light.name());
            state.putBoolean("previewDay",day);state.putBoolean("previewDeep",deep);
        }
        if(pb!=null){state.putInt("pbTab",pb.tab);state.putInt("pbString",pb.manual);state.putBoolean("pbMic",pb.originalMic);}
        if(stage!=null)state.putBoolean("stageControls",stage.controlsVisible());
        state.putBoolean("guidedListening",guidedListening);
        state.putBoolean("waitForRelease",waitForRelease);
        state.putString("roundKey",roundKey);
        state.putLongArray("roundConfirmed",round.confirmed.toLongArray());
        state.putLongArray("roundShared",round.shared.toLongArray());
        state.putBoolean("listening",listening || resumeMic);super.onSaveInstanceState(state);
    }
    @Override protected void onStart(){
        super.onStart();visible=true;
        if(getResources().getBoolean(R.bool.rgds_dual_screen)){
            displays=(android.hardware.display.DisplayManager)getSystemService(DISPLAY_SERVICE);
            displays.registerDisplayListener(displayListener,null);syncUpper();if(upper==null)render();
        }
        updateScreenAwake();
        ensureMicrophone(false);
    }
    @Override protected void onStop() { visible=false;if(displays!=null){displays.unregisterDisplayListener(displayListener);displays=null;closeUpper();}if(cymbalWindow!=null)cymbalWindow.dismiss();resumeMic=listening || resumeMic;if(earPanel!=null){earPanel.stop();earPanel.window.dismiss();}stopTone(); stopListening(); super.onStop(); }
    @Override protected void onDestroy() { if(advancedWindow!=null)advancedWindow.dismiss();if(pb!=null)pb.window.dismiss();if(stage!=null)stage.dismiss();audioTimer.removeCallbacksAndMessages(null);mic.close(); super.onDestroy(); }
}
