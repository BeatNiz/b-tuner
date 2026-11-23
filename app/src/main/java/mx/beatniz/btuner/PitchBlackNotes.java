package mx.beatniz.btuner;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.GridLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.BitSet;

/** Responsive target lamps. Physical strings retain separate identities at unison. */
final class PitchBlackNotes extends ScrollView {
    interface Selection { void select(int index); }
    private final GridLayout grid;
    private final TextView[] keys;
    private final String[] notes,positions;
    private final int[] colors,states;
    private int gridWidth,active=-1;
    private boolean consoleLayout;
    private final float density;

    PitchBlackNotes(Context context,Appearance palette,String[] notes,String[] positions,Selection touch){
        super(context);this.notes=notes;this.positions=positions;
        density=getResources().getDisplayMetrics().density;
        setFillViewport(false);setClipToPadding(false);
        grid=new GridLayout(context);grid.setPadding(4,4,4,4);addView(grid);
        keys=new TextView[notes.length];colors=new int[notes.length];states=new int[notes.length];
        java.util.Arrays.fill(states,-1);
        float[] hsv=new float[3];Color.colorToHSV(OpticalReadout.emitter(palette),hsv);
        for(int i=0;i<notes.length;i++){
            final int index=i;
            colors[i]=Appearance.mix(Color.HSVToColor(new float[]{(hsv[0]+i*137.508f)%360,.62f,.98f}),palette.accent,.13);
            TextView key=new TextView(context);keys[i]=key;
            key.setGravity(Gravity.CENTER);key.setTextSize(17);key.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
            key.setFocusable(true);key.setOnClickListener(v->touch.select(index));grid.addView(key);
        }
        update(-1,-1,new BitSet(),new BitSet(),new int[notes.length]);
    }
    void useConsoleLayout(){
        consoleLayout=true;gridWidth=0;
        for(TextView key:keys)key.setTextSize(23);
        requestLayout();
    }
    @Override protected void onMeasure(int widthSpec,int heightSpec){
        int w=MeasureSpec.getSize(widthSpec);
        if(w!=gridWidth && w>0)arrange(w);
        super.onMeasure(widthSpec,heightSpec);
    }
    private void arrange(int w){
        int capacity=Math.max(2,Math.min(8,(int)(w/(76*density))));
        if(consoleLayout)capacity=Math.min(4,Math.max(2,(int)(w/(175*density))));
        int rows=(keys.length+capacity-1)/capacity;
        int count=(keys.length+rows-1)/rows;
        gridWidth=w;grid.removeAllViews();grid.setColumnCount(count);
        for(int i=0;i<keys.length;i++){
            GridLayout.LayoutParams lp=new GridLayout.LayoutParams(GridLayout.spec(i/count),GridLayout.spec(i%count));
            lp.width=Math.max(1,(w-8)/count-(int)(8*density));lp.height=(int)((consoleLayout?86:62)*density);
            lp.setMargins((int)(4*density),(int)(4*density),(int)(4*density),(int)(4*density));grid.addView(keys[i],lp);
        }
    }
    void update(int signal,int selected,BitSet confirmed,BitSet shared,int[] midi){
        for(int i=0;i<keys.length;i++){
            boolean done=confirmed.get(i),lit=signal==i,chosen=selected==i,unison=shared.get(midi[i]);
            int state=(done?1:0)|(lit?2:0)|(chosen?4:0)|(unison?8:0);
            if(states[i]==state)continue;states[i]=state;
            int color=colors[i];TextView key=keys[i];
            int top=Appearance.mix(0xff101318,color,done?.72:lit?.38:.06);
            GradientDrawable face=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{top,Appearance.mix(0xff06080b,color,done?.35:lit?.18:.025)});
            face.setCornerRadius(10*density);face.setStroke((int)((done||lit||chosen?2:1)*density),
                    done||lit||chosen?color:0xff394047);
            key.setBackground(face);key.setTextColor(done||lit?Color.WHITE:0xffbec7d0);
            key.setShadowLayer(done||lit?6*density:0,0,0,color);
            String title=notes[i]+(done?" ✓":unison?" ≈":"");
            android.text.SpannableString text=new android.text.SpannableString(title+"\n"+positions[i]);
            text.setSpan(new android.text.style.RelativeSizeSpan(.65f),title.length()+1,text.length(),0);
            key.setText(text);
            key.setSelected(chosen);key.setActivated(done||lit);
            key.setContentDescription(positions[i]+" · "+notes[i]+(done?I18n.t(" · Afinada"):unison?I18n.t(" · Unísono, selecciona para verificar"):"")+(chosen?I18n.t(" · Seleccionada"):""));
        }
        int focus=signal>=0?signal:selected;
        if(focus>=0 && focus!=active){active=focus;post(()->{
            if(active!=focus)return;
            TextView key=keys[focus];if(key.getTop()<getScrollY() || key.getBottom()>getScrollY()+getHeight())
                smoothScrollTo(0,Math.max(0,key.getTop()-getHeight()/2+key.getHeight()/2));
        });}
    }
}
