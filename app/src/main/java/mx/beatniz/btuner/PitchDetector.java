package mx.beatniz.btuner;

/** YIN difference function with cumulative normalization and sub-sample refinement. */
final class PitchDetector {
    static final int RATE = 44100, FRAME = 4096;
    private final double[] raw = new double[1801];
    double frequency(short[] samples) {
        return frequency(samples,0);
    }
    double frequency(short[] samples,double targetHz) {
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
                double period = center + Math.max(-0.5, Math.min(0.5, shift));
                // A strong overtone can produce an early valley. A genuine subharmonic
                // must repeat the waveform substantially better than that first period.
                period=refine(samples,period);
                double residual = residual(samples, period);
                // When the selected string is an octave below, look for alternating
                // cycles. A genuine upper note already repeats at the shorter period.
                double doubled=period*2;
                if(targetHz>0 && doubled<raw.length-2 &&
                        Math.abs(PitchTracker.cents(RATE/doubled,targetHz))<=120 &&
                        residual>energy*0.000035){
                    double longer=refine(samples,doubled);
                    if(residual(samples,longer)<0.25*residual)return RATE/longer;
                }
                if (residual > energy * 0.0025) {
                    for (int multiple=2; multiple<=3 && period*multiple<raw.length-2; multiple++) {
                        double longer=refine(samples,period*multiple);
                        if (residual(samples,longer) < residual*0.28) {
                            return RATE/longer;
                        }
                    }
                }
                return RATE/period;
            }
            inValley = lag >= 9 && normalized < 0.15;
            previous = normalized;
        }
        return 0;
    }
    private double refine(short[] samples,double estimate) {
        int center=(int)Math.round(estimate);
        int radius=Math.max(2,(int)(estimate*0.035));
        int best=center;
        double minimum=Double.POSITIVE_INFINITY;
        for(int i=Math.max(2,center-radius);i<=Math.min(raw.length-1,center+radius);i++){
            double value=residual(samples,i);
            if(value<minimum){best=i;minimum=value;}
        }
        double left=residual(samples,best-1), right=residual(samples,best+1);
        double curvature=left+right-2*minimum;
        return curvature>0?best+Math.max(-0.5,Math.min(0.5,(left-right)/(2*curvature))):best;
    }
    private double residual(short[] samples,double lag) {
        int base=(int)lag;
        double fraction=lag-base, sum=0;
        for(int i=0;i<2048;i+=2) {
            double interpolated=samples[i+base]+fraction*(samples[i+base+1]-samples[i+base]);
            double error=samples[i]-interpolated;
            sum+=error*error;
        }
        return sum;
    }
}
