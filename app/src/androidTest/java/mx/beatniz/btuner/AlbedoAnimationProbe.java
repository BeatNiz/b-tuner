package mx.beatniz.btuner;

import android.app.*;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import java.io.*;
import java.lang.reflect.*;

/** Opt-in device check: injects stable pitch readings after detection, without microphone/audio. */
public final class AlbedoAnimationProbe extends Instrumentation {
    private MainActivity activity;
    private static Object field(Object object,String name){
        try{Field f=object.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(object);}
        catch(Exception e){throw new RuntimeException(e);}
    }
    private static void set(Object object,String name,Object value){
        try{Field f=object.getClass().getDeclaredField(name);f.setAccessible(true);f.set(object,value);}
        catch(Exception e){throw new RuntimeException(e);}
    }
    private static Object call(Object object,String name,Class<?>[] types,Object...args){
        try{Method m=object.getClass().getDeclaredMethod(name,types);m.setAccessible(true);return m.invoke(object,args);}
        catch(Exception e){throw new RuntimeException(e);}
    }
    @Override public void onCreate(Bundle args){super.onCreate(args);start();}
    @Override public void onStart(){
        Bundle result=new Bundle();
        try{
            if(!getTargetContext().getPackageName().endsWith(".animationqa"))throw new AssertionError("Use -PanimationQa");
            getTargetContext().getSharedPreferences("selection",0).edit().putBoolean("lastModePitchBlack",false).commit();
            activity=(MainActivity)startActivitySync(MainActivity.themedTaskIntent(getTargetContext()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            waitForIdleSync();
            runOnMainSync(()->{
                android.view.View page=(android.view.View)field(activity,"page");
                android.widget.ScrollView viewport=(android.widget.ScrollView)page.getParent();
                if(page.getHeight()>viewport.getHeight()+1)throw new AssertionError("Main guitar screen requires scrolling");
                android.view.View meter=(android.view.View)field(activity,"meter");
                if(meter.getHeight()<160*activity.getResources().getDisplayMetrics().density)throw new AssertionError("Dial did not use available height");
            });
            Bitmap home=getUiAutomation().takeScreenshot();
            try(FileOutputStream out=new FileOutputStream(new File(getTargetContext().getExternalFilesDir(null),"home-viewport.png"))){home.compress(Bitmap.CompressFormat.PNG,100,out);}finally{home.recycle();}
            runOnMainSync(()->{
                call(activity,"openAdvanced",new Class<?>[]{});
                if(field(activity,"advancedWindow")==null)throw new AssertionError("Missing advanced settings");
                call(activity,"render",new Class<?>[]{});
                ((Dialog)field(activity,"advancedWindow")).dismiss();
            });
            for(int selected=0;selected<3;selected++){
                final int tab=selected;
                runOnMainSync(()->{
                    if(field(activity,"pb")==null)call(activity,"openPitchBlack",new Class<?>[]{Bundle.class},new Bundle());
                    call(field(activity,"pb"),"select",new Class<?>[]{int.class},tab);
                    activity.finish();
                });
                waitForIdleSync();
                activity=(MainActivity)startActivitySync(MainActivity.themedTaskIntent(getTargetContext()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                waitForIdleSync();
                runOnMainSync(()->{
                    Object panel=field(activity,"pb");
                    if(panel==null || (int)field(panel,"tab")!=tab)throw new AssertionError("Pitch Black did not restore tab "+tab);
                });
            }
            runOnMainSync(()->((Dialog)field(field(activity,"pb"),"window")).dismiss());
            Bitmap catalog=Bitmap.createBitmap(1280,Appearance.Theme.values().length*320,Bitmap.Config.ARGB_8888);
            android.graphics.Canvas art=new android.graphics.Canvas(catalog);
            int row=0;
            for(Appearance.Theme theme:Appearance.Theme.values()){
                for(boolean light:new boolean[]{false,true}){
                    Appearance palette=new Appearance(theme,Appearance.Light.AMBAR,light,false);
                    int x=light?640:0,y=row*320;
                    art.save();art.translate(x,y);art.clipRect(0,0,640,320);art.drawColor(palette.background);
                    android.graphics.Paint title=new android.graphics.Paint(3);title.setColor(palette.ink);title.setTextSize(22);
                    art.drawText(theme.name()+(light?" / LIGHT":" / DARK"),14,27,title);
                    art.translate(0,32);
                    new AnalogDial(getTargetContext(),palette,3,DialDesign.forTheme(theme)).draw(art,640,288,0,false,false,0,0,false);
                    art.restore();
                }
                row++;
            }
            try(FileOutputStream out=new FileOutputStream(new File(getTargetContext().getExternalFilesDir(null),"dial-catalog.png"))){catalog.compress(Bitmap.CompressFormat.PNG,100,out);}finally{catalog.recycle();}
            for(boolean day:new boolean[]{false,true})for(int mode=0;mode<4;mode++){
                final int view=mode==3?2:mode;
                final boolean piano=mode==2;
                runOnMainSync(()->{
                    set(activity,"theme",Appearance.Theme.ALBEDO);set(activity,"light",Appearance.Light.AMBAR);
                    set(activity,"day",day);set(activity,"confirmationSound",false);
                    set(activity,"family",piano?8:0);set(activity,"variant",0);set(activity,"tuning",0);set(activity,"target",0);
                    ((TuningRound)field(activity,"round")).reset();
                    call(activity,"render",new Class<?>[]{});
                    Bundle state=new Bundle();state.putInt("pbTab",view);
                    call(activity,"openPitchBlack",new Class<?>[]{Bundle.class},state);
                });
                for(int frame=0;frame<12;frame++){
                    runOnMainSync(()->call(field(activity,"pb"),"pitch",new Class<?>[]{double.class,double.class},PitchTracker.frequency(64,440),3000d));
                    Thread.sleep(90);
                }
                runOnMainSync(()->{
                    Object effect=field(field(activity,"pb"),"albedoConfirmation");
                    if(effect==null || (float)field(effect,"progress")>=1 || !"E4".equals(field(effect,"note")))throw new AssertionError("Missing confirmation "+view);
                });
                Bitmap screenshot=getUiAutomation().takeScreenshot();
                try(FileOutputStream out=new FileOutputStream(new File(getTargetContext().getExternalFilesDir(null),"albedo-"+(day?"day":"dark")+"-"+mode+".png"))){
                    screenshot.compress(Bitmap.CompressFormat.PNG,100,out);
                }finally{screenshot.recycle();}
                runOnMainSync(()->{
                    Object panel=field(activity,"pb"),effect=field(panel,"albedoConfirmation");
                    call(panel,"select",new Class<?>[]{int.class},view);
                    if((float)field(effect,"progress")!=1)throw new AssertionError("Animation survived a mode change");
                    ((Dialog)field(panel,"window")).dismiss();
                });
            }
            runOnMainSync(()->{
                set(activity,"theme",Appearance.Theme.BOSQUE);call(activity,"render",new Class<?>[]{});
                call(activity,"openPitchBlack",new Class<?>[]{Bundle.class},new Bundle());
                if(field(field(activity,"pb"),"albedoConfirmation")!=null)throw new AssertionError("Albedo leaked into Bosque");
                ((Dialog)field(field(activity,"pb"),"window")).dismiss();activity.finish();
            });
            result.putString("stream","PASS: advanced settings, restart restores all three PB tabs; chromatic/needle/keys/strings, light/dark, E4 confirmation, cancellation, complete edition theme isolation. Injected readings; not an acoustic test.\n");
            finish(Activity.RESULT_OK,result);
        }catch(Throwable error){result.putString("stream",android.util.Log.getStackTraceString(error));finish(Activity.RESULT_CANCELED,result);}
    }
}
