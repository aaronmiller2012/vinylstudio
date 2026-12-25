package com.halftonestudio;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Dimmed layer with a spotlight on one real control, an animated fingertip showing the gesture, and a
 * card of instructions. It never touches artwork or settings. Touches inside a live spotlight fall
 * through to the editor; everywhere else they only pulse the spotlight.
 */
final class CoachOverlay extends FrameLayout {
    private static final long FRAME_MS=33;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    private final RectF hole=new RectF(),shown=new RectF(),lit=new RectF();
    private final Rect insets=new Rect();
    private final float d;
    private final LinearLayout card;
    private final ScrollView scroller;
    final TextView kicker,title,body,back,skip,primary,secondary;
    final GuideArt art;
    private final View progress;
    private float fraction;
    private boolean hasHole,holeShown,live;
    private GuidedTourPlan.Gesture gesture=GuidedTourPlan.Gesture.NONE;
    /** Where the demonstrated outline is drawn: the artwork itself, not the whole canvas view. */
    private RectF artwork;
    private long started=SystemClock.uptimeMillis(),nudged;

    CoachOverlay(Activity activity){
        super(activity);d=getResources().getDisplayMetrics().density;
        setWillNotDraw(false);setClipChildren(false);
        card=new LinearLayout(activity);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(18),dp(14),dp(18),dp(14));
        card.setBackground(shape(StudioTheme.SURFACE,StudioTheme.OUTLINE_STRONG,20));card.setElevation(dp(10));card.setClickable(true);
        LinearLayout head=new LinearLayout(activity);head.setGravity(Gravity.CENTER_VERTICAL);card.addView(head,new LinearLayout.LayoutParams(-1,-2));
        kicker=label(12,StudioTheme.ACCENT_INK,true);head.addView(kicker,new LinearLayout.LayoutParams(0,-2,1));
        skip=label(13,StudioTheme.MUTED,true);skip.setGravity(Gravity.CENTER);skip.setMinHeight(dp(48));skip.setMinWidth(dp(48));skip.setPadding(dp(10),0,dp(4),0);
        head.addView(skip,new LinearLayout.LayoutParams(-2,-2));
        progress=new View(activity){@Override protected void onDraw(Canvas c){
            p.setPathEffect(null);p.setStyle(Paint.Style.FILL);float r=getHeight()/2f;
            p.setColor(StudioTheme.OUTLINE);c.drawRoundRect(0,0,getWidth(),getHeight(),r,r,p);
            p.setColor(StudioTheme.ACCENT);c.drawRoundRect(0,0,getWidth()*fraction,getHeight(),r,r,p);}};
        progress.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        card.addView(progress,new LinearLayout.LayoutParams(-1,dp(4)));
        scroller=new ScrollView(activity);card.addView(scroller,new LinearLayout.LayoutParams(-1,-2,1));
        LinearLayout words=new LinearLayout(activity);words.setOrientation(LinearLayout.VERTICAL);words.setPadding(0,dp(10),0,dp(8));scroller.addView(words);
        art=new GuideArt(activity,GuideArt.BUILD);LinearLayout.LayoutParams al=new LinearLayout.LayoutParams(-1,dp(150));al.bottomMargin=dp(12);words.addView(art,al);
        title=label(18,StudioTheme.TEXT,true);if(Build.VERSION.SDK_INT>=28)title.setAccessibilityHeading(true);words.addView(title);
        body=label(14.5f,StudioTheme.TEXT,false);body.setPadding(0,dp(6),0,0);body.setLineSpacing(dp(2),1);words.addView(body);
        words.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
        LinearLayout actions=new LinearLayout(activity);card.addView(actions,new LinearLayout.LayoutParams(-1,-2));
        back=button(false);primary=button(true);secondary=button(false);
        LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(0,-2,1);bl.rightMargin=dp(8);actions.addView(back,bl);
        actions.addView(primary,new LinearLayout.LayoutParams(0,-2,2));
        LinearLayout.LayoutParams sl=new LinearLayout.LayoutParams(-1,-2);sl.topMargin=dp(8);card.addView(secondary,sl);
        addView(card,new LayoutParams(-2,-2));
        setOnApplyWindowInsetsListener((v,in)->{
            // Before API 35 the window is already laid out inside the bars.
            if(Build.VERSION.SDK_INT>=35){android.graphics.Insets b=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
                insets.set(b.left,b.top,b.right,b.bottom);requestLayout();}
            return in;
        });
    }
    private int dp(float v){return Math.round(v*d);}
    private GradientDrawable shape(int fill,int stroke,float radius){GradientDrawable g=new GradientDrawable();g.setColor(fill);g.setCornerRadius(radius*d);g.setStroke(dp(1),stroke);return g;}
    private TextView label(float size,int color,boolean strong){TextView t=new TextView(getContext());t.setTextSize(size);t.setTextColor(color);
        if(strong)t.setTypeface(android.graphics.Typeface.create("sans-serif-medium",android.graphics.Typeface.NORMAL));return t;}
    private TextView button(boolean filled){
        TextView t=label(14,filled?StudioTheme.BG:StudioTheme.TEXT,true);t.setGravity(Gravity.CENTER);t.setMinHeight(dp(48));t.setPadding(dp(10),dp(4),dp(10),dp(4));
        android.graphics.drawable.Drawable base=filled?shape(StudioTheme.ACCENT_INK,StudioTheme.ACCENT_INK,14):shape(StudioTheme.SURFACE_HIGH,StudioTheme.OUTLINE,14);
        t.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(StudioTheme.RIPPLE),base,null));return t;
    }
    void setProgress(float value){fraction=value;progress.setVisibility(value<=0?GONE:VISIBLE);progress.invalidate();}
    /** New card contents: restart the demonstration and bring the card in. */
    void announceStep(){
        started=SystemClock.uptimeMillis();scroller.scrollTo(0,0);requestLayout();
        card.animate().cancel();card.setAlpha(0);card.setTranslationY(dp(14));card.animate().alpha(1).translationY(0).setDuration(220).start();
    }
    /**
     * @param target window coordinates of the control, or null for none
     * @param alsoLit second area left undimmed, for looking only, or null
     * @param art the artwork's bounds, for OUTLINE
     */
    void point(Rect target,Rect alsoLit,RectF art,GuidedTourPlan.Gesture next,boolean passThrough){
        if(getWidth()==0)return; // Not laid out yet: the next refresh places it.
        if(gesture!=next)started=SystemClock.uptimeMillis();
        gesture=next;live=passThrough;boolean had=hasHole;hasHole=target!=null;
        int[] at=new int[2];getLocationInWindow(at);
        if(art!=null){artwork=new RectF(art);artwork.offset(-at[0],-at[1]);}else artwork=null;
        if(alsoLit==null)lit.setEmpty();else{lit.set(alsoLit);lit.offset(-at[0],-at[1]);}
        float l=0,t=0,r=0,b=0;
        if(target!=null){float pad=4*d;l=Math.max(0,target.left-at[0]-pad);t=Math.max(0,target.top-at[1]-pad);
            r=Math.min(getWidth(),target.right-at[0]+pad);b=Math.min(getHeight(),target.bottom-at[1]+pad);}
        if(had!=hasHole||l!=hole.left||t!=hole.top||r!=hole.right||b!=hole.bottom){hole.set(l,t,r,b);requestLayout();}
        invalidate();
    }

    @Override protected void onMeasure(int ws,int hs){
        // Phones on their side: let the words, not the picture, have the height.
        boolean shortWindow=MeasureSpec.getSize(hs)-insets.top-insets.bottom<dp(480);
        art.getLayoutParams().height=dp(shortWindow?84:150);card.setPadding(dp(18),dp(shortWindow?4:14),dp(18),dp(shortWindow?10:14));
        super.onMeasure(ws,hs);
        int w=getMeasuredWidth()-insets.left-insets.right-dp(24),h=getMeasuredHeight()-insets.top-insets.bottom;
        int room=Math.round(h*(hasHole&&!shortWindow?.58f:.94f));
        card.measure(MeasureSpec.makeMeasureSpec(Math.max(0,Math.min(w,dp(420))),MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(Math.max(0,room),MeasureSpec.AT_MOST));
    }
    @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
        int w=r-l-insets.left-insets.right,h=b-t-insets.top-insets.bottom;
        int[] box=hasHole?new int[]{Math.round(hole.left)-insets.left,Math.round(hole.top)-insets.top,Math.round(hole.right)-insets.left,Math.round(hole.bottom)-insets.top}:null;
        int[] at=GuidedTourPlan.place(w,h,dp(12),card.getMeasuredWidth(),card.getMeasuredHeight(),box);
        int x=at[0]+insets.left,y=at[1]+insets.top;card.layout(x,y,x+card.getMeasuredWidth(),y+card.getMeasuredHeight());
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        if(e.getActionMasked()==MotionEvent.ACTION_DOWN){
            if(!hasHole&&live)return false;
            if(live&&hole.contains(e.getX(),e.getY()))return false;
            nudged=SystemClock.uptimeMillis();invalidate();
        }else if(e.getActionMasked()==MotionEvent.ACTION_UP)performClick();
        return true;
    }
    @Override public boolean performClick(){super.performClick();return true;}

    @Override protected void onDraw(Canvas c){
        super.onDraw(c);
        boolean moving=ValueAnimator.areAnimatorsEnabled();long now=SystemClock.uptimeMillis();
        if(!hasHole)holeShown=false;
        else if(!holeShown||!moving){shown.set(hole);holeShown=true;}
        else{ // Glide to the next control so the eye follows it.
            float k=.28f;shown.set(shown.left+(hole.left-shown.left)*k,shown.top+(hole.top-shown.top)*k,shown.right+(hole.right-shown.right)*k,shown.bottom+(hole.bottom-shown.bottom)*k);}
        p.setPathEffect(null);p.setStyle(Paint.Style.FILL);
        boolean big=hasHole&&hole.height()>getHeight()*.4f;
        // Without a target to look at (it scrolled away), leave a live step undimmed and usable.
        p.setColor(!hasHole&&live?0x33000000:0xb8060A0F);
        path.reset();path.setFillType(Path.FillType.EVEN_ODD);path.addRect(0,0,getWidth(),getHeight(),Path.Direction.CW);
        if(hasHole)path.addRoundRect(shown,12*d,12*d,Path.Direction.CW);
        if(!lit.isEmpty()){c.save();c.clipOutRect(lit);c.drawPath(path,p);c.restore();}else c.drawPath(path,p);
        if(hasHole){
            float beat=moving?(now-started)%1500/1500f:0,kick=moving?Math.max(0,1-(now-nudged)/350f):0;
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth((2+3*kick)*d);p.setColor(StudioTheme.ACCENT);c.drawRoundRect(shown,12*d,12*d,p);
            if(!big&&live&&moving){float grow=beat*10*d;p.setStrokeWidth(2*d);p.setColor((StudioTheme.ACCENT&0xffffff)|(Math.round(170*(1-beat))<<24));
                c.drawRoundRect(shown.left-grow,shown.top-grow,shown.right+grow,shown.bottom+grow,12*d+grow,12*d+grow,p);}
            demonstrate(c,moving?(now-started)%2600/2600f:.5f);
        }
        if(moving&&isShown())postInvalidateDelayed(FRAME_MS);
    }
    private static float ease(float t,float a,float b){float x=Math.max(0,Math.min(1,(t-a)/(b-a)));return x*x*(3-2*x);}
    private void demonstrate(Canvas c,float t){
        // The card may cover part of a large target: demonstrate in what is left.
        RectF v=new RectF(shown);if(v.bottom>card.getTop()&&v.top<card.getTop()&&card.getLeft()<v.right&&card.getRight()>v.left)v.bottom=Math.max(v.top+40*d,card.getTop());
        float cx=v.centerX(),cy=v.centerY(),fade=1-ease(t,.88f,1);
        switch(gesture){
            case TAP:
                // Land beside the label, not on it.
                cx+=v.width()*.27f;cy+=v.height()*.22f;
                GuideArt.finger(c,p,d,cx+(1-ease(t,0,.3f))*22*d,cy+(1-ease(t,0,.3f))*26*d,ease(t,.32f,.4f)-ease(t,.55f,.65f),fade);break;
            case DRAG:{cy=v.bottom-28*d;float half=Math.min(v.width()*.30f,110*d),x=cx-half+2*half*(t<.5f?ease(t,.1f,.45f):1-ease(t,.55f,.9f));GuideArt.finger(c,p,d,x,cy,1,1);break;}
            case SWEEP:{float x=v.left+22*d+(v.width()-44*d)*ease(t,.05f,.85f);GuideArt.finger(c,p,d,x,cy,.25f,fade);break;}
            case SCROLL:{float half=Math.min(v.height()*.3f,60*d);GuideArt.finger(c,p,d,v.right-36*d,cy+half-2*half*ease(t,.15f,.7f),1,fade);break;}
            case PINCH:{float reach=(26+58*(t<.5f?ease(t,.08f,.45f):1-ease(t,.55f,.92f)))*d;
                GuideArt.finger(c,p,d,cx-reach*.75f,cy+reach*.75f,1,1);GuideArt.finger(c,p,d,cx+reach*.75f,cy-reach*.75f,1,1);break;}
            case OUTLINE:{
                if(artwork==null)break;
                Path line=new Path(),part=new Path();GuideArt.outline(line,artwork.left,artwork.top,artwork.width());PathMeasure m=new PathMeasure(line,false);
                float slow=ValueAnimator.areAnimatorsEnabled()?(SystemClock.uptimeMillis()-started)%6000/6000f:.8f,at=ease(slow,.03f,.75f);
                m.getSegment(0,m.getLength()*at,part,true);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2.5f*d);p.setColor(StudioTheme.ACCENT_INK);
                p.setPathEffect(at<1?new DashPathEffect(new float[]{7*d,5*d},0):null);c.drawPath(part,p);p.setPathEffect(null);
                float[] q=new float[2];p.setStyle(Paint.Style.FILL);
                float unit=artwork.width()/100,along=0;
                for(int i=0;i<GuideArt.OUTLINE.length;i+=2){
                    q[0]=artwork.left+GuideArt.OUTLINE[i]*unit;q[1]=artwork.top+GuideArt.OUTLINE[i+1]*unit;
                    if(i>0)along+=Math.hypot(GuideArt.OUTLINE[i]-GuideArt.OUTLINE[i-2],GuideArt.OUTLINE[i+1]-GuideArt.OUTLINE[i-1])*unit;
                    if(along>m.getLength()*at)break;
                    p.setColor(StudioTheme.BG);c.drawCircle(q[0],q[1],5.5f*d,p);p.setColor(StudioTheme.ACCENT_INK);c.drawCircle(q[0],q[1],4*d,p);}
                if(at<1){m.getPosTan(m.getLength()*at,q,null);GuideArt.finger(c,p,d,q[0],q[1],.7f,1);}break;}
            default:break;
        }
    }
}
