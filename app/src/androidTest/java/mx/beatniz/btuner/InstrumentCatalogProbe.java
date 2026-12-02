package mx.beatniz.btuner;

import android.app.*;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.*;
import java.io.*;
import java.lang.reflect.*;

/** Opt-in integration sweep in an isolated package; never changes production preferences. */
public final class InstrumentCatalogProbe extends Instrumentation {
    MainActivity activity;
    Object field(Object target,String name){try{Field f=target.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(target);}catch(Exception e){throw new RuntimeException(e);}}
    void set(String name,Object value){try{Field f=MainActivity.class.getDeclaredField(name);f.setAccessible(true);f.set(activity,value);}catch(Exception e){throw new RuntimeException(e);}}
    Object call(Object target,String name,Class<?>[] types,Object... args){try{Method m=target.getClass().getDeclaredMethod(name,types);m.setAccessible(true);return m.invoke(target,args);}catch(Exception e){throw new RuntimeException(name,e);}}
    void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    void shot(String name)throws Exception{Bitmap b=getUiAutomation().takeScreenshot();try(FileOutputStream out=new FileOutputStream(new File(getTargetContext().getExternalFilesDir(null),name+".png"))){b.compress(Bitmap.CompressFormat.PNG,100,out);}finally{b.recycle();}}
    void render(int family,int tuning){set("family",family);set("tuning",tuning);set("variant",0);set("target",0);call(activity,"render",new Class<?>[]{});}
    int find(String name){for(int i=0;i<Catalog.ALL.length;i++)if(Catalog.ALL[i].name.equals(name))return i;throw new AssertionError(name);}
    @Override public void onCreate(Bundle args){super.onCreate(args);start();}
    @Override public void onStart(){Bundle results=new Bundle();try{
        check(getTargetContext().getPackageName().endsWith(".animationqa"),"isolated package required");
        getTargetContext().getSharedPreferences("selection",0).edit().clear().putString("theme","ASTRO_SKULL").putBoolean("lastModePitchBlack",false).commit();
        activity=(MainActivity)startActivitySync(MainActivity.themedTaskIntent(getTargetContext()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));waitForIdleSync();
        runOnMainSync(()->call(activity,"stopListening",new Class<?>[]{}));
        int profiles=0;
        for(int f=0;f<Catalog.ALL.length;f++)for(int t=0;t<Catalog.ALL[f].profiles.length;t++){
            final int family=f,tuning=t;
            runOnMainSync(()->{
                render(family,tuning);
                ViewGroup bank=(ViewGroup)field(activity,"stringRow");
                if(!Catalog.ALL[family].name.equals("Piano"))check(bank.getChildCount()==Catalog.ALL[family].profiles[tuning].notes.length,"missing target: "+Catalog.ALL[family].name);
                if(InstrumentModel.board(Catalog.ALL[family].name))check(bank instanceof InstrumentBoard,"wrong board");
            });waitForIdleSync();profiles++;
        }
        for(String name:new String[]{"Tiple colombiano","Oud","Koto","Arpa","Congas","Saxofón","Pedal steel","Erhu"}){
            int id=find(name);
            runOnMainSync(()->{render(id,0);set("leftHanded",false);});waitForIdleSync();shot("instruments-home-"+id);
            runOnMainSync(()->call(activity,"openPitchBlack",new Class<?>[]{Bundle.class},new Bundle()));waitForIdleSync();
            for(int tab=0;tab<3;tab++){
                final int current=tab;
                runOnMainSync(()->call(field(activity,"pb"),"select",new Class<?>[]{int.class},current));waitForIdleSync();
                if(tab==2){runOnMainSync(()->call(field(activity,"pb"),"choose",new Class<?>[]{int.class},0));waitForIdleSync();shot("instruments-pb-"+id);}
            }
            runOnMainSync(()->((Dialog)field(field(activity,"pb"),"window")).dismiss());waitForIdleSync();
            runOnMainSync(()->call(activity,"openEar",new Class<?>[]{}));waitForIdleSync();
            runOnMainSync(()->{
                Object ear=field(activity,"earPanel");check((boolean)field(ear,"guided"),"missing ear guide: "+name);
                call(ear,"playStep",new Class<?>[]{});check(field(activity,"tone")!=null,"missing tone: "+name);
            });Thread.sleep(80);shot("instruments-ear-"+id);
            runOnMainSync(()->((Dialog)field(field(activity,"earPanel"),"window")).dismiss());waitForIdleSync();
            runOnMainSync(()->{set("day",true);set("leftHanded",true);call(activity,"render",new Class<?>[]{});});waitForIdleSync();shot("instruments-left-light-"+id);
            runOnMainSync(()->{set("day",false);set("leftHanded",false);});
        }
        runOnMainSync(()->{render(find("Tiple colombiano"),0);call(activity,"editCustom",new Class<?>[]{boolean.class},false);});waitForIdleSync();shot("instruments-triple-editor");
        sendKeyDownUpSync(KeyEvent.KEYCODE_BACK);waitForIdleSync();
        runOnMainSync(()->{render(find("Saxofón"),0);call(activity,"editCustom",new Class<?>[]{boolean.class},false);});waitForIdleSync();shot("instruments-wind-editor");
        sendKeyDownUpSync(KeyEvent.KEYCODE_BACK);waitForIdleSync();
        runOnMainSync(()->activity.finish());waitForIdleSync();
        results.putString("stream","PASS: "+Catalog.ALL.length+" instruments, "+profiles+" profiles; home, PB tabs, ear tone, mirrored/light layouts and editors.\n");finish(Activity.RESULT_OK,results);
    }catch(Throwable e){results.putString("stream",android.util.Log.getStackTraceString(e));finish(Activity.RESULT_CANCELED,results);}}
}
