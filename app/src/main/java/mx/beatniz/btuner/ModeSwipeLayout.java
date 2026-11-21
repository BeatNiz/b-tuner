package mx.beatniz.btuner;

import android.content.Context;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewConfiguration;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;

/** Horizontal navigation with vertical gestures and taps left to the instrument. */
final class ModeSwipeLayout extends FrameLayout {
    interface Listener { void change(int direction); }
    private final Listener listener;
    private final int slop;
    private float downX,downY;
    private boolean horizontal,vertical,cancelled;
    private boolean keyboardGesture;
    private View outgoing,incoming;
    private final PathInterpolator easing=new PathInterpolator(.22f,.8f,.25f,1f);

    ModeSwipeLayout(Context context,Listener listener){
        super(context);this.listener=listener;
        slop=ViewConfiguration.get(context).getScaledTouchSlop();
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }
    private void start(MotionEvent event){
        finishTransition();
        if(getChildCount()>0){
            View content=getChildAt(0);content.animate().cancel();content.setTranslationX(0);
        }
        downX=event.getX();downY=event.getY();
        keyboardGesture=overKeyboard(this,event.getRawX(),event.getRawY());
        horizontal=false;vertical=false;cancelled=false;
    }
    private boolean overKeyboard(View view,float x,float y){
        android.graphics.Rect bounds=new android.graphics.Rect();
        if(!view.getGlobalVisibleRect(bounds) || !bounds.contains((int)x,(int)y))return false;
        if(view instanceof HorizontalScrollView)return true;
        if(view instanceof ViewGroup){
            ViewGroup group=(ViewGroup)view;
            for(int i=0;i<group.getChildCount();i++)if(overKeyboard(group.getChildAt(i),x,y))return true;
        }
        return false;
    }
    private void drag(float distance){
        if(getChildCount()>0)getChildAt(0).setTranslationX(
                Math.max(-getWidth()*.8f,Math.min(getWidth()*.8f,distance*.85f)));
    }
    private void settle(){
        if(getChildCount()>0)getChildAt(0).animate().translationX(0)
                .setDuration(180).setInterpolator(easing).start();
    }
    private void finishTransition(){
        if(outgoing!=null){
            outgoing.animate().withEndAction(null).cancel();
            removeView(outgoing);outgoing.setTranslationX(0);outgoing.setAlpha(1);outgoing=null;
        }
        if(incoming!=null){
            incoming.animate().withEndAction(null).cancel();
            incoming.setTranslationX(0);incoming.setAlpha(1);incoming=null;
        }
    }
    private void change(int direction){
        finishTransition();
        View previous=getChildCount()>0?getChildAt(0):null;
        float offset=previous==null?0:previous.getTranslationX();
        listener.change(direction);
        View next=getChildCount()>0?getChildAt(0):null;
        if(previous==null || next==null || previous==next || getWidth()==0)return;
        outgoing=previous;incoming=next;
        addView(previous,0,new LayoutParams(-1,-1));
        previous.setTranslationX(offset);
        next.setTranslationX(direction*getWidth()+offset);next.setAlpha(.65f);
        previous.animate().translationX(-direction*getWidth()).alpha(.35f)
                .setDuration(280).setInterpolator(easing).start();
        next.animate().translationX(0).alpha(1).setDuration(280).setInterpolator(easing)
                .withEndAction(this::finishTransition).start();
    }
    @Override protected void onDetachedFromWindow(){
        finishTransition();
        if(getChildCount()>0){getChildAt(0).animate().cancel();getChildAt(0).setTranslationX(0);}
        super.onDetachedFromWindow();
    }
    @Override public boolean onInterceptTouchEvent(MotionEvent event){
        switch(event.getActionMasked()){
            case MotionEvent.ACTION_DOWN:start(event);break;
            case MotionEvent.ACTION_POINTER_DOWN:cancelled=true;break;
            case MotionEvent.ACTION_MOVE:
                if(cancelled || vertical || keyboardGesture)return false;
                float dx=Math.abs(event.getX()-downX),dy=Math.abs(event.getY()-downY);
                if(dy>slop && dy>=dx){vertical=true;return false;}
                if(dx>slop*2 && dx>dy*1.5f){
                    horizontal=true;getParent().requestDisallowInterceptTouchEvent(true);
                    return true;
                }
                break;
        }
        return false;
    }
    @Override public boolean onTouchEvent(MotionEvent event){
        switch(event.getActionMasked()){
            case MotionEvent.ACTION_DOWN:start(event);return true;
            case MotionEvent.ACTION_POINTER_DOWN:cancelled=true;settle();return true;
            case MotionEvent.ACTION_MOVE:
                float dx=Math.abs(event.getX()-downX),dy=Math.abs(event.getY()-downY);
                if(!horizontal && dy>slop && dy>=dx)vertical=true;
                if(!vertical && dx>slop*2 && dx>dy*1.5f)horizontal=true;
                if(horizontal && !cancelled)drag(event.getX()-downX);
                return true;
            case MotionEvent.ACTION_UP:
                float distance=event.getX()-downX;
                float threshold=Math.max(slop*3,48*getResources().getDisplayMetrics().density);
                if(horizontal && !vertical && !cancelled && Math.abs(distance)>=threshold)
                    change(distance<0?1:-1);
                else {settle();if(!horizontal && !vertical && !cancelled)performClick();}
                getParent().requestDisallowInterceptTouchEvent(false);
                return true;
            case MotionEvent.ACTION_CANCEL:
                cancelled=true;settle();getParent().requestDisallowInterceptTouchEvent(false);return true;
            default:return true;
        }
    }
    @Override public boolean performClick(){super.performClick();return true;}
    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info){
        super.onInitializeAccessibilityNodeInfo(info);
        info.setScrollable(true);
        info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
        info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
    }
    @Override public boolean performAccessibilityAction(int action,Bundle args){
        if(action==AccessibilityNodeInfo.ACTION_SCROLL_FORWARD){change(1);return true;}
        if(action==AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD){change(-1);return true;}
        return super.performAccessibilityAction(action,args);
    }
}
