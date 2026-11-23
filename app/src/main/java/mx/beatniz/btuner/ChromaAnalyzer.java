package mx.beatniz.btuner;

import java.util.Arrays;

/** Fold interpolated spectral peaks into pitch classes, retaining simultaneous notes. */
final class ChromaAnalyzer {
    static final int FIRST_NOTE=21, LAST_NOTE=108, CLASSES=12;
    static final int BANDS=CLASSES+LAST_NOTE-FIRST_NOTE+1;
    private static final int N=8192;
    private final double[] history=new double[N], real=new double[N], imag=new double[N];
    private final double[] window=new double[N], power=new double[N/2];
    private final double[] cos=new double[N/2], sin=new double[N/2];
    private int cursor;

    ChromaAnalyzer(){
        for(int i=0;i<N;i++)window[i]=.5-.5*Math.cos(2*Math.PI*i/N);
        for(int i=0;i<N/2;i++){cos[i]=Math.cos(2*Math.PI*i/N);sin[i]=-Math.sin(2*Math.PI*i/N);}
    }
    float[] analyze(short[] pcm,int reference,double gate){
        return analyze(pcm,reference,gate,0);
    }
    float[] analyze(short[] pcm,int reference,double gate,double fundamental){
        return Arrays.copyOf(analyzeDetailed(pcm,reference,gate,fundamental),CLASSES);
    }
    float[] analyzeDetailed(short[] pcm,int reference,double gate,double fundamental){
        // Four overlapping observations per window. Pair averaging attenuates high frequencies.
        for(int i=0;i+1<pcm.length;i+=2){
            history[cursor]=(pcm[i]+pcm[i+1])*.5;
            cursor=(cursor+1)&(N-1);
        }
        Arrays.fill(imag,0);
        for(int i=0;i<N;i++)real[Integer.reverse(i)>>>Integer.numberOfLeadingZeros(N-1)]=history[(cursor+i)&(N-1)]*window[i];
        for(int width=2;width<=N;width*=2){
            int half=width/2,stride=N/width;
            for(int block=0;block<N;block+=width)for(int i=0;i<half;i++){
                int a=block+i,b=a+half,k=i*stride;
                double x=cos[k]*real[b]-sin[k]*imag[b], y=sin[k]*real[b]+cos[k]*imag[b];
                real[b]=real[a]-x;imag[b]=imag[a]-y;real[a]+=x;imag[a]+=y;
            }
        }
        float[] energy=new float[BANDS];
        double binHz=PitchDetector.RATE/(2.0*N);
        int last=(int)(4300/binHz);
        for(int i=1;i<=last+1;i++)power[i]=real[i]*real[i]+imag[i]*imag[i];
        int principal=fundamental>0?Math.floorMod(PitchTracker.detected(fundamental,reference),12):-1;
        int principalNote=fundamental>0?PitchTracker.detected(fundamental,reference):-1;
        float harmonicEnergy=0;
        double floor=Math.max(22,gate*.4);
        for(int i=(int)(26/binHz);i<=last;i++){
            double b=power[i];
            if(b<=power[i-1] || b<=power[i+1])continue;
            double amplitude=4*Math.sqrt(b)/N;
            if(amplitude<=floor)continue;
            double left=Math.log(Math.max(1e-15,power[i-1]/b));
            double right=Math.log(Math.max(1e-15,power[i+1]/b));
            double offset=.5*(left-right)/(left+right);
            int note=PitchTracker.detected((i+offset)*binHz,reference);
            float level=(float)Math.min(1,Math.log1p((amplitude-floor)/floor)/5);
            int pc=note%12;
            float octaveLevel=level;
            if(principal>=0){
                double frequency=(i+offset)*binHz;
                int multiple=(int)Math.round(frequency/fundamental);
                boolean harmonic=multiple>=2 && multiple<=12 &&
                    Math.abs(PitchTracker.cents(frequency,fundamental*multiple))<32;
                if(pc==principal || harmonic)harmonicEnergy=Math.max(harmonicEnergy,level);
                if(pc!=principal)level*=harmonic?.28f:.72f;
                if(note!=principalNote)octaveLevel*=harmonic?.28f:.72f;
            }
            energy[pc]=Math.max(energy[pc],level);
            if(note>=FIRST_NOTE && note<=LAST_NOTE){
                int band=CLASSES+note-FIRST_NOTE;
                energy[band]=Math.max(energy[band],octaveLevel);
            }
        }
        if(principal>=0)energy[principal]=Math.max(energy[principal],harmonicEnergy*.94f);
        if(principalNote>=FIRST_NOTE && principalNote<=LAST_NOTE){
            int band=CLASSES+principalNote-FIRST_NOTE;
            energy[band]=Math.max(energy[band],harmonicEnergy*.94f);
        }
        return energy;
    }
}
