package mx.beatniz.btuner;

import org.junit.Test;
import static org.junit.Assert.assertTrue;

public class AppearanceTest {
    @Test public void allLightsHaveReadableLabelsAndTuningStates(){
        for(Appearance.Theme theme:Appearance.Theme.values())
            for(Appearance.Light light:Appearance.Light.values())
                for(boolean day:new boolean[]{false,true})
                    for(boolean deep:new boolean[]{false,true}){
                        Appearance palette=new Appearance(theme,light,day,deep);
                        String context=theme+" "+light+" day="+day+" deep="+deep;
                        assertTrue(context,Appearance.contrast(palette.onFill,palette.fill)>=4.5);
                        for(int surface:new int[]{palette.background,palette.panel,palette.tile})
                            for(int color:new int[]{palette.ink,palette.muted,palette.accent})
                                assertTrue(context,Appearance.contrast(color,surface)>=4.5);
                        for(double cents:new double[]{0,10,40})
                            assertTrue(context,Appearance.contrast(palette.signal(cents,3),palette.panel)>=4.5);
                    }
    }
}
