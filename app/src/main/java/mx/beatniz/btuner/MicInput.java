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
        void failed();
    }
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private volatile int generation;
    void start(Listener listener) {
        int id = ++generation;
        worker.execute(() -> capture(id, listener));
    }
    void stop() { generation++; }
    void close() { stop(); worker.shutdown(); }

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
            while (generation == id) {
                int filled = 0;
                while (filled < samples.length && generation == id) {
                    int count = record.read(samples, filled, samples.length - filled);
                    if (count <= 0) throw new IllegalStateException("Lectura de micrófono");
                    filled += count;
                }
                if (generation != id) break;
                double hz = detector.frequency(samples);
                double energy=0;
                for(short sample:samples) energy+=(double)sample*sample;
                double rms=Math.sqrt(energy/samples.length);
                ui.post(() -> { if (generation == id) listener.pitch(hz,rms); });
            }
        } catch (RuntimeException ex) {
            ui.post(() -> { if (generation == id) listener.failed(); });
        } finally {
            if (record != null) record.release();
        }
    }
}
