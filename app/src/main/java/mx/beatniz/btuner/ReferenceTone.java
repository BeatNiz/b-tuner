package mx.beatniz.btuner;

/** Warm harmonic reference: a soft attack, resonant body and release without changing pitch. */
final class ReferenceTone {
    static short[] render(double hz,int rate,int durationMs,boolean continuous){
        int cycles=Math.max(1,(int)Math.round(hz));
        int frames=continuous?(int)Math.round(rate*cycles/hz):rate*durationMs/1000;
        short[] pcm=new short[frames];
        for(int i=0;i<frames;i++){
            double t=i/(double)rate;
            double phase=continuous?2*Math.PI*cycles*i/frames:2*Math.PI*hz*t;
            double signal=Math.sin(phase),weight=1;
            for(int h=2;h<=5;h++)if(h*hz<rate*.45){
                double amplitude=(h==2?.30:h==3?.16:h==4?.06:.025);
                // Higher partials fade faster, like a gently plucked string.
                amplitude*=continuous?1:Math.exp(-t*(h-1)*2.2);
                signal+=amplitude*Math.sin(h*phase);weight+=amplitude;
            }
            double attack=continuous?1:Math.pow(Math.sin(Math.min(1,t/.022)*Math.PI/2),2);
            double release=continuous?1:Math.pow(Math.sin(Math.min(1,(frames-1-i)/(rate*.28))*Math.PI/2),2);
            double body=continuous?1:.52+.48*Math.exp(-t*2.8);
            pcm[i]=(short)Math.round(27000*signal/weight*attack*release*body);
        }
        return pcm;
    }
}
