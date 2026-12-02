package mx.beatniz.btuner;

import android.app.*;
import android.content.Intent;
import android.graphics.*;
import android.os.Bundle;
import android.view.*;
import java.io.*;
import java.lang.reflect.*;

/** Opt-in integration sweep in an isolated package; never changes production preferences. */
public final class InstrumentArtworkProbe extends Instrumentation {
    MainActivity activity;
    Object field(Object target,String name){try{Field f=target.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(target);}catch(Exception e){throw new RuntimeException(e);}}
    void set(String name,Object value){try{Field f=MainActivity.class.getDeclaredField(name);f.setAccessible(true);f.set(activity,value);}catch(Exception e){throw new RuntimeException(e);}}
    Object call(Object target,String name,Class<?>[] types,Object... args){try{Method m=target.getClass().getDeclaredMethod(name,types);m.setAccessible(true);return m.invoke(target,args);}catch(Exception e){throw new RuntimeException(name,e);}}
    void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    void shot(String name)throws Exception{Bitmap b=getUiAutomation().takeScreenshot();try(FileOutputStream out=new FileOutputStream(new File(getTargetContext().getExternalFilesDir(null),name+".png"))){b.compress(Bitmap.CompressFormat.PNG,100,out);}finally{b.recycle();}}
    void render(int family,int tuning){set("family",family);set("tuning",tuning);set("variant",0);set("target",0);call(activity,"render",new Class<?>[]{});}
    int find(String name){for(int i=0;i<Catalog.ALL.length;i++)if(Catalog.ALL[i].name.equals(name))return i;throw new AssertionError(name);}
    @Override public void onCreate(Bundle args){super.onCreate(args);start();}
    InstrumentPortrait portrait(View view){
        if(view instanceof InstrumentPortrait)return (InstrumentPortrait)view;
        if(view instanceof ViewGroup)for(int i=0;i<((ViewGroup)view).getChildCount();i++){
            InstrumentPortrait found=portrait(((ViewGroup)view).getChildAt(i));if(found!=null)return found;
        }
        return null;
    }
    void atlas(boolean day)throws Exception{
        String[] names={"Arpa","Arpa","Arpa","Koto","Guzheng","Salterio","Dulcémele de montaña","Lap steel","Pedal steel","Sitar","Erhu","Shamisen","Flauta traversa","Clarinete","Saxofón","Trompeta","Trombón","Corno","Bombardino","Tuba"};
        Bitmap sheet=Bitmap.createBitmap(1440,1150,Bitmap.Config.ARGB_8888);
        runOnMainSync(()->{
            Canvas c=new Canvas(sheet);Paint p=new Paint(3);p.setTextSize(20);
            Appearance a=new Appearance(day?Appearance.Theme.BOSQUE:Appearance.Theme.ASTRO_SKULL,Appearance.Light.CIELO,day,false);
            c.drawColor(a.panel);
            for(int i=0;i<names.length;i++){
                Catalog item=Catalog.ALL[find(names[i])];
                String variant=i<3?new String[]{"Diatónica","Palancas","Pedales"}[i]:item.variants[0];
                int[] notes=i==2?item.profiles[item.profiles.length-1].notes:item.profiles[0].notes;
                InstrumentPortrait art=new InstrumentPortrait(activity,a,names[i],variant,notes,false);
                art.layout(0,0,360,202);c.save();c.translate(i%4*360,i/4*230);
                art.draw(c);p.setColor(a.ink);c.drawText(names[i]+(i<3?" · "+variant:""),10,225,p);c.restore();
            }
        });
        try(FileOutputStream out=new FileOutputStream(new File(getTargetContext().getExternalFilesDir(null),"artwork-"+(day?"day":"night")+".png"))){sheet.compress(Bitmap.CompressFormat.PNG,100,out);}finally{sheet.recycle();}
    }
    @Override public void onStart(){Bundle results=new Bundle();try{
        check(getTargetContext().getPackageName().endsWith(".animationqa"),"isolated package required");
        getTargetContext().getSharedPreferences("selection",0).edit().clear().putString("theme","ASTRO_SKULL").putBoolean("lastModePitchBlack",false).commit();
        activity=(MainActivity)startActivitySync(MainActivity.themedTaskIntent(getTargetContext()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));waitForIdleSync();
        runOnMainSync(()->call(activity,"stopListening",new Class<?>[]{}));
        atlas(false);atlas(true);
        for(String name:new String[]{"Saxofón","Clarinete","Arpa","Guzheng","Erhu","Pedal steel"}){
            int id=find(name);
            runOnMainSync(()->render(id,0));waitForIdleSync();Thread.sleep(500);shot("artwork-before-"+id);
            runOnMainSync(()->{
                ViewGroup bank=(ViewGroup)field(activity,"stringRow");
                InstrumentPortrait art=portrait(activity.getWindow().getDecorView());
                check(art!=null && art.getWidth()>0 && art.getHeight()>0,"missing fixed portrait: "+name+"; art="+art+"; destroyed="+activity.isDestroyed()+"; focus="+activity.hasWindowFocus());
                int width=art.getWidth();bank.getChildAt(bank.getChildCount()-1).performClick();
                check(art.getWidth()==width,"note selection resized portrait");
                check(bank.getChildCount()==Catalog.ALL[id].profiles[0].notes.length,"missing notes");
            });waitForIdleSync();Thread.sleep(300);shot("artwork-home-"+id);
            runOnMainSync(()->call(activity,"openPitchBlack",new Class<?>[]{Bundle.class},new Bundle()));waitForIdleSync();
            runOnMainSync(()->call(field(activity,"pb"),"select",new Class<?>[]{int.class},2));waitForIdleSync();
            runOnMainSync(()->call(field(activity,"pb"),"choose",new Class<?>[]{int.class},0));waitForIdleSync();Thread.sleep(300);shot("artwork-pb-"+id);
            runOnMainSync(()->((Dialog)field(field(activity,"pb"),"window")).dismiss());waitForIdleSync();
            runOnMainSync(()->{set("day",true);set("leftHanded",true);call(activity,"render",new Class<?>[]{});call(activity,"openEar",new Class<?>[]{});});waitForIdleSync();
            runOnMainSync(()->call(field(activity,"earPanel"),"playStep",new Class<?>[]{}));Thread.sleep(100);shot("artwork-ear-left-day-"+id);
            runOnMainSync(()->((Dialog)field(field(activity,"earPanel"),"window")).dismiss());waitForIdleSync();
            runOnMainSync(()->{set("day",false);set("leftHanded",false);});
        }
        runOnMainSync(()->activity.finish());waitForIdleSync();
        results.putString("stream","PASS: 20 instrument portraits in light/dark; six families in main/PB/ear, mirrored layout, note selection and reference tone.\n");finish(Activity.RESULT_OK,results);
    }catch(Throwable e){results.putString("stream",android.util.Log.getStackTraceString(e));finish(Activity.RESULT_CANCELED,results);}}
}
