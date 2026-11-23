package mx.beatniz.btuner;

import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.os.Handler;
import android.os.Looper;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class MicInput {
    interface Listener {
        void pitch(double hz,double rms);
        void spectrum(float[] energy);
        void failed();
    }
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private volatile int generation;
    private volatile double minimumRms=35;
    private volatile double targetHz;
    private volatile int spectrumReference;
    void setSpectrumReference(int reference){spectrumReference=reference;}
    void setTarget(double hz){targetHz=hz;}
    void setSensitivity(int value) {
        minimumRms=35*Math.pow(20,(100-value)/100.0);
    }
    void start(Listener listener) {
        int id = ++generation;
        worker.execute(() -> {
            try {
                capture(id,listener);
            } catch (IllegalStateException interrupted) {
                if(generation!=id)return;
                // Recreate the recorder once when Android invalidates the audio route.
                try { capture(id,listener); }
                catch(RuntimeException unavailable){ reportFailure(id,listener); }
            } catch(RuntimeException unavailable){ reportFailure(id,listener); }
        });
    }
    void stop() { generation++; }
    void close() { stop(); worker.shutdown(); }

    private void reportFailure(int id,Listener listener) {
        ui.post(() -> { if(generation==id)listener.failed(); });
    }

    private void capture(int id, Listener listener) {
        AudioRecord record = null;
        try {
            if (generation != id) return;
            int size = AudioRecord.getMinBufferSize(PitchDetector.RATE, AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT);
            if (size <= 0) throw new IllegalStateException("Formato de audio");
            record = new AudioRecord(MediaRecorder.AudioSource.MIC, PitchDetector.RATE,
                AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT,
                Math.max(size, PitchDetector.FRAME * 4));
            record.startRecording();
            if (record.getRecordingState() != AudioRecord.RECORDSTATE_RECORDING)
                throw new IllegalStateException("Micrófono ocupado");
            short[] samples = new short[PitchDetector.FRAME];
            PitchDetector detector = new PitchDetector();
            ChromaAnalyzer analyzer=null;
            while (generation == id) {
                int filled = 0;
                while (filled < samples.length && generation == id) {
                    int count = record.read(samples, filled, samples.length - filled);
                    if (count <= 0) throw new IllegalStateException("Lectura de micrófono");
                    filled += count;
                }
                if (generation != id) break;
                double energy=0;
                for(short sample:samples) energy+=(double)sample*sample;
                double rms=Math.sqrt(energy/samples.length);
                double expected=targetHz;
                double hz=rms>=minimumRms?detector.frequency(samples,expected):0;
                int calibration=spectrumReference;
                if(calibration>0){
                    if(analyzer==null)analyzer=new ChromaAnalyzer();
                    float[] levels=analyzer.analyzeDetailed(samples,calibration,minimumRms,hz);
                    ui.post(()->{if(generation==id && spectrumReference==calibration)listener.spectrum(levels);});
                }else analyzer=null;
                ui.post(() -> { if (generation == id && expected==targetHz) listener.pitch(hz,rms); });
            }

        } catch(SecurityException denied){
            reportFailure(id,listener);
        } finally {
            if (record != null) record.release();
        }
    }
}
