package mx.beatniz.btuner;
import android.app.*;
import android.content.Intent;
import android.os.Bundle;
import android.graphics.Bitmap;
import java.io.*;
import java.lang.reflect.*;

public final class AutoListeningProbe extends Instrumentation {
    MainActivity activity;
    Object field(Object object,String name){try{Field f=object.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(object);}catch(Exception e){throw new RuntimeException(e);}}
    Object call(Object object,String name,Class<?>[] types,Object...args){try{Method m=object.getClass().getDeclaredMethod(name,types);m.setAccessible(true);return m.invoke(object,args);}catch(Exception e){throw new RuntimeException(e);}}
    void set(String name,Object value){try{Field f=MainActivity.class.getDeclaredField(name);f.setAccessible(true);f.set(activity,value);}catch(Exception e){throw new RuntimeException(e);}}
    void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    void shot(String name)throws Exception{Bitmap b=getUiAutomation().takeScreenshot();try(FileOutputStream out=new FileOutputStream(new File(getTargetContext().getExternalFilesDir(null),name+".png"))){b.compress(Bitmap.CompressFormat.PNG,100,out);}finally{b.recycle();}}
    void dialSamples()throws Exception{
        Bitmap b=Bitmap.createBitmap(1440,1728,Bitmap.Config.ARGB_8888);
        android.graphics.Canvas c=new android.graphics.Canvas(b);
        Appearance.Light[] lights={Appearance.Light.MENTA,Appearance.Light.NEGRO,Appearance.Light.BLANCO,Appearance.Light.AZUL_ELECTRICO};
        runOnMainSync(()->{
            for(int row=0;row<8;row++){
                Appearance palette=new Appearance(Appearance.Theme.CRUZ_AZUL,lights[row/2],row%2==1,false);
                AnalogDial dial=new AnalogDial(activity,palette,3,DialDesign.forTheme(palette.theme));
                for(int col=0;col<3;col++){
                    c.save();c.translate(col*480,row*216);
                    c.clipRect(0,0,480,216);c.drawColor(palette.background);
                    dial.draw(c,480,216,(col-1)*25,false,true,0,(col-1)*25,false);c.restore();
                }
            }
        });
        try(FileOutputStream out=new FileOutputStream(new File(getTargetContext().getExternalFilesDir(null),"cruz-dial-readability.png"))){b.compress(Bitmap.CompressFormat.PNG,100,out);}finally{b.recycle();}
    }
    @Override public void onCreate(Bundle args){super.onCreate(args);start();}
    @Override public void onStart(){Bundle result=new Bundle();try{
        check(getTargetContext().getPackageName().endsWith(".animationqa"),"isolated app required");
        getTargetContext().getSharedPreferences("selection",0).edit().putString("theme","CRUZ_AZUL").putInt("family",0).putInt("variant",0).putBoolean("day",false).putBoolean("lastModePitchBlack",false).commit();
        activity=(MainActivity)startActivitySync(MainActivity.themedTaskIntent(getTargetContext()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));waitForIdleSync();Thread.sleep(500);
        runOnMainSync(()->{check(field(activity,"theme")==Appearance.Theme.CRUZ_AZUL,"saved theme not restored");check((boolean)field(activity,"listening"),"automatic mic missing");check(((android.view.View)field(activity,"action")).getParent()==null,"mic button attached");});
        runOnMainSync(()->{android.view.View page=(android.view.View)field(activity,"page");check(page.getHeight()<=((android.view.View)page.getParent()).getHeight()+1,"home needs scrolling");});
        shot("automatic-home");dialSamples();
        Appearance.Theme[] finishes={Appearance.Theme.GRAFITO,Appearance.Theme.ASTRO_SKULL,Appearance.Theme.EL_CENTAURO,Appearance.Theme.ALBEDO,Appearance.Theme.DALLAS,Appearance.Theme.CRUZ_AZUL,Appearance.Theme.CRUZ_AZUL};
        int[] families={0,0,3,8,0,0,8};
        for(int i=0;i<finishes.length;i++){
            final int sample=i;
            runOnMainSync(()->{set("theme",finishes[sample]);set("family",families[sample]);set("variant",sample==0?1:0);set("day",sample==3 || sample==6);call(activity,"render",new Class<?>[]{});});
            waitForIdleSync();Thread.sleep(180);shot("finish-"+finishes[i].name()+"-"+i);
        }
        runOnMainSync(()->{((Meter)field(activity,"meter")).celebrate();});Thread.sleep(420);shot("cruz-confirmation");
        runOnMainSync(()->call(activity,"appearanceSettings",new Class<?>[]{}));waitForIdleSync();shot("cruz-preview");
        runOnMainSync(()->call(field(activity,"appearancePanel"),"finish",new Class<?>[]{boolean.class},false));waitForIdleSync();
        runOnMainSync(()->call(activity,"openEar",new Class<?>[]{}));waitForIdleSync();shot("automatic-ear");
        runOnMainSync(()->{call(activity,"playTone",new Class<?>[]{int.class,boolean.class},69,false);check(field(activity,"tone")!=null,"tone failed");});Thread.sleep(1500);
        runOnMainSync(()->{Object ear=field(activity,"earPanel");((Dialog)field(ear,"window")).dismiss();call(activity,"openPitchBlack",new Class<?>[]{Bundle.class},new Bundle());});waitForIdleSync();
        runOnMainSync(()->{check((boolean)field(activity,"listening"),"PB mic stopped");Object pb=field(activity,"pb");check(((android.widget.Button)field(pb,"micKey")).getText().toString().equals(I18n.t("De oído")),"PB action incorrect");});shot("automatic-pb");
        runOnMainSync(()->{((Dialog)field(field(activity,"pb"),"window")).dismiss();activity.finish();});waitForIdleSync();
        Thread.sleep(1000);waitForIdleSync();
        runOnMainSync(()->check(!(boolean)field(activity,"listening"),"mic survived close"));
        result.putString("stream","PASS: automatic mic, no attached mic toggle, ear playback, PB ear button, microphone released on close.\n");finish(Activity.RESULT_OK,result);
    }catch(Throwable e){result.putString("stream",android.util.Log.getStackTraceString(e));finish(Activity.RESULT_CANCELED,result);}}
}
