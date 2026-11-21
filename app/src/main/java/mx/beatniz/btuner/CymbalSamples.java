package mx.beatniz.btuner;

import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.os.Handler;
import android.os.Looper;
import java.io.File;
import java.io.IOException;

/** Two temporary takes, compared through the same recording and playback chain. */
final class CymbalSamples {
    final File[] takes=new File[2];
    int recording=-1,playing=-1;
    private final Handler timer=new Handler(Looper.getMainLooper());
    private final File directory;
    private final Runnable refresh;
    private File pending;
    private MediaRecorder recorder;
    private MediaPlayer player;
    String status=I18n.t("Listo para grabar");
    CymbalSamples(File directory,Runnable refresh){this.directory=directory;this.refresh=refresh;}
    static void clearAbandoned(File directory){
        File[] old=directory.listFiles((dir,name)->name.startsWith("platillo-") && name.endsWith(".m4a"));
        if(old!=null)for(File file:old)if(file.isFile())file.delete();
    }
    void record(int slot){
        if(slot<0 || slot>=takes.length || recording>=0)return;
        stopPlayback();
        try{
            pending=File.createTempFile("platillo-", ".m4a",directory);
            recorder=new MediaRecorder();
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            recorder.setAudioEncodingBitRate(128000);
            recorder.setAudioSamplingRate(44100);
            recorder.setOutputFile(pending.getPath());
            recorder.prepare();recorder.start();recording=slot;
            status=I18n.t("Grabando ")+letter(slot)+I18n.t(" · golpea y deja resonar");
            timer.postDelayed(this::finish,8000);
        }catch(IOException | RuntimeException error){
            releaseRecorder();status=I18n.t("No se pudo iniciar la grabación. Vuelve a intentarlo.");
        }
        refresh.run();
    }
    static String letter(int slot){return slot==0?"A":"B";}
    void finish(){
        if(recording<0)return;
        try{
            recorder.stop();
            if(takes[recording]!=null)takes[recording].delete();
            takes[recording]=pending;pending=null;
            status=I18n.t("Muestra ")+letter(recording)+I18n.t(" lista");
        }catch(RuntimeException shortTake){status=I18n.t("Muestra incompleta. Graba otro golpe.");}
        releaseRecorder();refresh.run();
    }
    private void releaseRecorder(){
        timer.removeCallbacksAndMessages(null);
        if(recorder!=null){recorder.release();recorder=null;}
        if(pending!=null){pending.delete();pending=null;}
        recording=-1;
    }
    void play(int slot){
        if(slot<0 || slot>=takes.length || takes[slot]==null || recording>=0)return;
        stopPlayback();
        try{
            player=new MediaPlayer();player.setDataSource(takes[slot].getPath());
            player.setOnCompletionListener(p->{stopPlayback();status=I18n.t("Escucha finalizada");refresh.run();});
            player.setOnErrorListener((p,w,e)->{stopPlayback();status=I18n.t("No se pudo reproducir la muestra");refresh.run();return true;});
            player.prepare();player.start();playing=slot;status=I18n.t("Escuchando ")+letter(slot);
        }catch(IOException | RuntimeException error){stopPlayback();status=I18n.t("No se pudo reproducir la muestra");}
        refresh.run();
    }
    void stopPlayback(){if(player!=null){player.release();player=null;}playing=-1;}
    void close(){
        releaseRecorder();stopPlayback();
        for(File take:takes)if(take!=null)take.delete();
    }
}
