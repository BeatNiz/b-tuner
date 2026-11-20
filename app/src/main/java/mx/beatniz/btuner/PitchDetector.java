package mx.beatniz.btuner;

/** YIN difference function with cumulative normalization and sub-sample refinement. */
final class PitchDetector {
    static final int RATE = 44100, FRAME = 4096;
    private final double[] raw = new double[1801];
    double frequency(short[] samples) {
        double energy = 0;
        for (short sample : samples) energy += (double) sample * sample;
        if (energy < samples.length * 35.0 * 35.0) return 0;
        double sum = 0, previous = 1;
        boolean inValley = false;
        for (int lag = 1; lag < raw.length; lag++) {
            double difference = 0;
            // A common analysis window keeps the difference values comparable across lags.
            for (int i = 0; i < 2048; i += 2) {
                int delta = samples[i] - samples[i + lag];
                difference += (double) delta * delta;
            }
            raw[lag] = difference;
            sum += difference;
            double normalized = sum > 0 ? difference * lag / sum : 1;
            if (inValley && normalized >= previous) {
                int center = lag - 1;
                double left = raw[center-1], middle = raw[center], right = raw[lag];
                double curvature = left + right - 2 * middle;
                double shift = curvature > 0 ? 0.5 * (left-right) / curvature : 0;
                return RATE / (center + Math.max(-0.5, Math.min(0.5, shift)));
            }
            inValley = lag >= 9 && normalized < 0.15;
            previous = normalized;
        }
        return 0;
    }
}
