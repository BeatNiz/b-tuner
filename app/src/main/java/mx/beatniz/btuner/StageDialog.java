package mx.beatniz.btuner;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** A second readout of the existing tuner, with no separate recording session. */
final class StageDialog extends Dialog {
    private final LinearLayout controls;
    private final TextView pitch,frequency,offset,signal;
    private final Button mic;
    private final Meter meter;
    private boolean chrome=true;
    private final LinearLayout body;

    StageDialog(Activity activity,Appearance palette,int tolerance,DialDesign design,boolean effects,Runnable toggleMic){
        super(activity,android.R.style.Theme_Material_NoActionBar_Fullscreen);
        body=new LinearLayout(getContext());
        body.setBackgroundColor(Color.BLACK);
        body.setOrientation(LinearLayout.VERTICAL);
        int pad=dp(14);body.setPadding(pad,pad,pad,pad);
        int luminous=palette.lampColor;
        while(Appearance.contrast(luminous,Color.BLACK)<4.5)
            luminous=Appearance.mix(luminous,Color.WHITE,.16);
        signal=text(body,16,0xffcbd2d8);
        meter=new Meter(getContext(),palette,tolerance,design);meter.setEffects(effects);
        body.addView(meter,new LinearLayout.LayoutParams(-1,0,1.25f));
        pitch=text(body,76,luminous);
        pitch.setLayoutParams(new LinearLayout.LayoutParams(-1,0,1));
        pitch.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));
        pitch.setSingleLine(true);
        if(android.os.Build.VERSION.SDK_INT>=26)pitch.setAutoSizeTextTypeUniformWithConfiguration(22,124,2,android.util.TypedValue.COMPLEX_UNIT_SP);
        frequency=text(body,20,0xffb9c2ca);offset=text(body,26,Color.WHITE);
        offset.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        controls=new LinearLayout(getContext());
        body.addView(controls,-1,-2);
        mic=button(I18n.t("Activar micrófono"));mic.setOnClickListener(v->toggleMic.run());
        button(I18n.t("Salir del escenario")).setOnClickListener(v->dismiss());
        body.setFocusable(true);showControls(true);
        body.setOnClickListener(v->showControls(!chrome));
        setContentView(body);
        Window window=getWindow();
        window.setLayout(-1,-1);
        window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN |
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }
    boolean controlsVisible(){return chrome;}
    void showControls(boolean show){
        chrome=show;controls.setVisibility(show?View.VISIBLE:View.GONE);
        body.setContentDescription(show?I18n.t("Ocultar controles"):I18n.t("Mostrar controles"));
    }
    private int dp(int size){return Math.round(size*getContext().getResources().getDisplayMetrics().density);}
    private TextView text(LinearLayout parent,int sp,int color){
        TextView view=new TextView(getContext());view.setTextSize(sp);view.setTextColor(color);view.setGravity(Gravity.CENTER);
        parent.addView(view,-1,-2);return view;
    }
    private Button button(String label){
        Button b=new Button(getContext());b.setText(label);b.setAllCaps(false);b.setTextColor(Color.WHITE);
        GradientDrawable bg=new GradientDrawable();bg.setColor(0xff192127);bg.setCornerRadius(dp(8));
        b.setBackground(bg);b.setMinHeight(dp(48));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(3),dp(8),dp(3),0);
        controls.addView(b,lp);return b;
    }
    private static void set(TextView view,CharSequence value){
        if(!TextUtils.equals(view.getText(),value))view.setText(value);
    }
    void update(CharSequence note,CharSequence hz,CharSequence cents,CharSequence status,
                CharSequence guidance,boolean listening,boolean stable,boolean inTune,double deviation){
        meter.setCents(listening?deviation:Double.NaN);
        set(pitch,note);set(frequency,hz);set(offset,cents);
        set(signal,stable && listening?guidance:status);
        int color=stable && inTune?0xff98efbe:0xfff2f4f8;
        if(offset.getCurrentTextColor()!=color)offset.setTextColor(color);
        set(mic,listening?I18n.t("Pausar micrófono"):I18n.t("Activar micrófono"));
        int flag=WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON;
        if(((getWindow().getAttributes().flags & flag)!=0)!=listening)
            getWindow().setFlags(listening?flag:0,flag);
    }
}
