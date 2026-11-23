package mx.beatniz.btuner;

import android.content.Context;
import android.view.View;
import android.widget.ScrollView;

/** Gives the dial the space left by actual measured controls, including system insets. */
final class TunerViewport extends ScrollView {
    private View dial;
    private int minimum,maximum;
    TunerViewport(Context context){super(context);}
    void fitDial(View view,int min,int max){dial=view;minimum=min;maximum=max;}
    @Override protected void onMeasure(int widthSpec,int heightSpec){
        super.onMeasure(widthSpec,heightSpec);
        if(dial==null || getChildCount()==0 || MeasureSpec.getMode(heightSpec)==MeasureSpec.UNSPECIFIED)return;
        View content=getChildAt(0);
        // Ignore fillViewport's minimum while measuring the content's intrinsic height.
        content.measure(MeasureSpec.makeMeasureSpec(getMeasuredWidth()-getPaddingLeft()-getPaddingRight(),MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(0,MeasureSpec.UNSPECIFIED));
        int controls=content.getMeasuredHeight()-dial.getMeasuredHeight();
        int available=getMeasuredHeight()-getPaddingTop()-getPaddingBottom();
        int height=Math.max(minimum,Math.min(maximum,available-controls));
        dial.getLayoutParams().height=height;
        dial.forceLayout();
        for(android.view.ViewParent parent=dial.getParent();parent instanceof View && parent!=this;parent=parent.getParent())
            ((View)parent).forceLayout();
        // Preserve scrolling as an accessibility fallback, never crop large text or touch targets.
        super.onMeasure(widthSpec,heightSpec);
    }
}
