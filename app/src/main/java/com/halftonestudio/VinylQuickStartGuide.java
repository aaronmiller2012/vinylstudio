package com.halftonestudio;

import android.app.Activity;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.CheckBox;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.function.IntConsumer;

/**
 * First-install detection, the illustrated Tips &amp; Tricks library and the one-time in-app hints. The
 * guided tour itself is {@link GuidedTour}. Offline; never references or modifies the render engine.
 */
public final class VinylQuickStartGuide {
    private VinylQuickStartGuide() {}
    static final String KEY_SEEN="quickStartGuideSeenV2494";
    static final String KEY_TIPS="quickStartTipsEnabledV2494";
    private static final String HINT_SEEN="quickStartTipSeen_";
    private static final int BG=StudioTheme.SURFACE, PANEL=StudioTheme.SURFACE_HIGH, PRIMARY=StudioTheme.ACCENT_INK, TEXT=StudioTheme.TEXT, SECONDARY=StudioTheme.MUTED;
    static final int[] TITLES={R.string.guide_title_0,R.string.guide_title_1,R.string.guide_title_2,R.string.guide_title_3,R.string.guide_title_4,R.string.guide_title_5,R.string.guide_title_6,R.string.guide_title_7,R.string.guide_title_8,R.string.guide_title_9,R.string.guide_title_10,R.string.guide_title_11,R.string.guide_title_12,R.string.guide_title_13,R.string.guide_title_14,R.string.guide_title_15,R.string.guide_title_16};
    static final int[] BODIES={R.string.guide_body_0,R.string.guide_body_1,R.string.guide_body_2,R.string.guide_body_3,R.string.guide_body_4,R.string.guide_body_5,R.string.guide_body_6,R.string.guide_body_7,R.string.guide_body_8,R.string.guide_body_9,R.string.guide_body_10,R.string.guide_body_11,R.string.guide_body_12,R.string.guide_body_13,R.string.guide_body_14,R.string.guide_body_15,R.string.guide_body_16};
    static final int[] TIPS={R.string.guide_tip_0,R.string.guide_tip_1,R.string.guide_tip_2,R.string.guide_tip_3,R.string.guide_tip_4,R.string.guide_tip_5,R.string.guide_tip_6,R.string.guide_tip_7,R.string.guide_tip_8,R.string.guide_tip_9,R.string.guide_tip_10,R.string.guide_tip_11,R.string.guide_tip_12,R.string.guide_tip_13,R.string.guide_tip_14,R.string.guide_tip_15,R.string.guide_tip_16};
    private static final int[] SCENES={GuideArt.BUILD,GuideArt.LIGHT,GuideArt.SNIP,GuideArt.MAT,GuideArt.STYLE,GuideArt.LINES,GuideArt.CELLS,GuideArt.RENDER,GuideArt.SWATCH,GuideArt.SHEETS,GuideArt.LIGHT,GuideArt.CUT,GuideArt.MARKS,GuideArt.SEND,GuideArt.SEND,GuideArt.WEED,GuideArt.SAVE};
    private static int dp(Activity a,int value){return Math.round(value*a.getResources().getDisplayMetrics().density);}
    private static GradientDrawable shape(int fill,int radius){GradientDrawable d=new GradientDrawable();d.setColor(fill);d.setCornerRadius(radius);return d;}
    private static TextView label(Activity a,int size,int color){TextView t=new TextView(a);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL);return t;}
    private static TextView button(Activity a,String name,boolean primary){TextView t=label(a,14,primary?BG:TEXT);t.setText(name);t.setGravity(Gravity.CENTER);t.setTypeface(null,android.graphics.Typeface.BOLD);t.setBackground(shape(primary?PRIMARY:PANEL,dp(a,13)));t.setMinimumHeight(dp(a,48));t.setPadding(dp(a,8),0,dp(a,8),0);return t;}

    public static boolean isFirstInstall(Activity activity,SharedPreferences prefs){
        if(prefs.contains(KEY_SEEN))return false;
        boolean oldState=prefs.contains("v231SwipeTip")||prefs.contains("editor")||prefs.contains("workflowStep")||prefs.contains("draftSnipV22")||prefs.contains("sizeProfile")||prefs.contains("recentProjectUris")
            ||PhotoRevisionStore.hasPhoto(activity.getFilesDir())||new java.io.File(activity.getFilesDir(),"editing-photo.png").exists()||new java.io.File(activity.getFilesDir(),"editing-photo.jpg").exists();
        boolean updated=true; // On uncertainty, do not interrupt an existing user.
        try{
            PackageInfo info=activity.getPackageManager().getPackageInfo(activity.getPackageName(),0);
            updated=info.lastUpdateTime-info.firstInstallTime>2000L;
        }catch(Exception ignored){}
        boolean show=VinylGuidePolicy.shouldAutoShow(false,oldState,updated);
        if(!show)prefs.edit().putBoolean(KEY_SEEN,true).putBoolean(KEY_TIPS,prefs.getBoolean(KEY_TIPS,false)).apply();
        return show;
    }
    /** The tour ended: never auto-start it again, and retire the hints it already taught. */
    static void markTourSeen(SharedPreferences prefs,boolean completed){
        SharedPreferences.Editor e=prefs.edit().putBoolean(KEY_SEEN,true);
        if(!prefs.contains(KEY_TIPS))e.putBoolean(KEY_TIPS,true);
        if(completed)for(VinylGuidePolicy.Hint h:VinylGuidePolicy.Hint.values())if(h.taughtByTour)e.putBoolean(HINT_SEEN+h.key,true);
        e.apply();
    }
    public static boolean tipsEnabled(SharedPreferences prefs){return prefs.getBoolean(KEY_TIPS,false);}
    /** Turning hints on also makes the ones already shown available again. */
    public static void setTips(SharedPreferences prefs,boolean enabled){
        SharedPreferences.Editor e=prefs.edit().putBoolean(KEY_TIPS,enabled);
        if(enabled){e.putBoolean(KEY_SEEN,true);for(VinylGuidePolicy.Hint h:VinylGuidePolicy.Hint.values())e.remove(HINT_SEEN+h.key);}
        e.apply();
    }
    private static final int[] HINT_TEXT={R.string.hint_lighting,R.string.hint_snip,R.string.hint_adjust,R.string.hint_colors,R.string.hint_layers,R.string.hint_marks,R.string.hint_cutcheck,R.string.hint_export};
    private static final long HINT_MS=12000;
    /**
     * Shows a one-time hint as a card at the foot of the canvas, clear of the controls it describes.
     * A null hint only removes the previous card.
     */
    static void hint(Activity a,SharedPreferences prefs,FrameLayout canvas,VinylGuidePolicy.Hint hint,IntConsumer openTopic){
        View old=canvas.findViewWithTag(HINT_SEEN);
        if(hint==null){if(old!=null)canvas.removeView(old);return;}
        if(old!=null&&hint.key.equals(old.getContentDescription()))return;
        if(old!=null)canvas.removeView(old);
        if(!VinylGuidePolicy.mayShowTip(prefs.getBoolean(KEY_SEEN,false),prefs.getBoolean(KEY_TIPS,false),prefs.getBoolean(HINT_SEEN+hint.key,false)))return;
        prefs.edit().putBoolean(HINT_SEEN+hint.key,true).apply();
        LinearLayout card=new LinearLayout(a);card.setTag(HINT_SEEN);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(a,16),dp(a,12),dp(a,8),dp(a,2));
        GradientDrawable back=shape(StudioTheme.SCRIM,dp(a,16));back.setStroke(dp(a,1),StudioTheme.ACCENT);card.setBackground(back);card.setClickable(true);card.setElevation(dp(a,4));
        TextView words=label(a,14,TEXT);words.setText(HINT_TEXT[hint.ordinal()]);words.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);words.setPadding(0,0,dp(a,8),0);card.addView(words);
        LinearLayout row=new LinearLayout(a);row.setGravity(Gravity.END);card.addView(row,new LinearLayout.LayoutParams(-1,-2));
        Runnable close=()->{if(card.getParent()==canvas)canvas.removeView(card);};
        for(int i=0;i<2;i++){
            final boolean more=i==0;TextView b=label(a,14,PRIMARY);b.setText(more?R.string.hint_more:R.string.hint_got_it);b.setTypeface(null,android.graphics.Typeface.BOLD);
            b.setGravity(Gravity.CENTER);b.setMinHeight(dp(a,48));b.setMinWidth(dp(a,48));b.setPadding(dp(a,12),0,dp(a,12),0);row.addView(b);
            b.setOnClickListener(v->{close.run();if(more)openTopic.accept(hint.topic);});
        }
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(Math.min(dp(a,400),Math.max(dp(a,220),canvas.getWidth()-dp(a,24))),-2,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
        lp.bottomMargin=dp(a,10);canvas.addView(card,lp);
        card.setAlpha(0);card.setTranslationY(dp(a,18));card.animate().alpha(1).translationY(0).setDuration(220).start();
        // Screen-reader users dismiss it themselves; a timeout could remove it mid-sentence.
        android.view.accessibility.AccessibilityManager am=(android.view.accessibility.AccessibilityManager)a.getSystemService(android.content.Context.ACCESSIBILITY_SERVICE);
        if(am==null||!am.isTouchExplorationEnabled())card.postDelayed(close,HINT_MS);
    }

    /**
     * Tips &amp; Tricks.
     * @param topic page to open on
     * @param suggestedFor workspace name to credit the first page to, or null
     */
    static void show(Activity activity,SharedPreferences prefs,int topic,String suggestedFor,boolean hasPhoto,String[] workspaceLabels,IntConsumer openWorkspace){
        final int count=VinylGuidePolicy.TOPICS,suggested=Math.max(0,Math.min(count-1,topic));
        Dialog dialog=new Dialog(activity);
        LinearLayout root=new LinearLayout(activity);root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(activity,19),dp(activity,17),dp(activity,19),dp(activity,16));root.setBackground(shape(BG,dp(activity,22)));
        ScrollView scroller=new ScrollView(activity);scroller.setFillViewport(true);scroller.addView(root);
        // Floating dialogs normally receive safe bounds; also honor IME/cutout insets
        // when a device/vendor renders them edge-to-edge (Android 15/16).
        scroller.setOnApplyWindowInsetsListener((v,insets)->{
            if(Build.VERSION.SDK_INT>=35){
                android.graphics.Insets bars=insets.getInsets(android.view.WindowInsets.Type.systemBars()|
                    android.view.WindowInsets.Type.displayCutout()|android.view.WindowInsets.Type.ime());
                scroller.setPadding(bars.left,bars.top,bars.right,bars.bottom);
            }else scroller.setPadding(0,0,0,0); // pre-35 dialog window already fits bars
            return insets;
        });
        dialog.setContentView(scroller);
        LinearLayout head=new LinearLayout(activity);head.setGravity(Gravity.CENTER_VERTICAL);root.addView(head);
        TextView kicker=label(activity,12,PRIMARY);head.addView(kicker,new LinearLayout.LayoutParams(0,-2,1));
        TextView page=label(activity,12,SECONDARY);head.addView(page);
        TextView topics=button(activity,activity.getString(R.string.guide_topics),false);
        LinearLayout.LayoutParams tl=new LinearLayout.LayoutParams(-1,dp(activity,48));tl.topMargin=dp(activity,10);root.addView(topics,tl);
        LinearLayout content=new LinearLayout(activity);content.setOrientation(LinearLayout.VERTICAL);content.setPadding(dp(activity,14),dp(activity,14),dp(activity,14),dp(activity,14));
        content.setBackground(shape(PANEL,dp(activity,15)));LinearLayout.LayoutParams card=new LinearLayout.LayoutParams(-1,-2);card.topMargin=dp(activity,10);root.addView(content,card);
        GuideArt art=new GuideArt(activity,SCENES[suggested]);content.addView(art,new LinearLayout.LayoutParams(-1,dp(activity,140)));
        TextView title=label(activity,20,TEXT);title.setTypeface(null,android.graphics.Typeface.BOLD);title.setPadding(0,dp(activity,12),0,0);content.addView(title);
        TextView description=label(activity,15,TEXT);description.setPadding(0,dp(activity,8),0,dp(activity,12));description.setLineSpacing(dp(activity,2),1);content.addView(description);
        TextView tip=label(activity,13,PRIMARY);tip.setPadding(dp(activity,11),dp(activity,10),dp(activity,11),dp(activity,10));tip.setBackground(shape(BG,dp(activity,10)));content.addView(tip);
        TextView go=button(activity,"",false);
        LinearLayout.LayoutParams gol=new LinearLayout.LayoutParams(-1,dp(activity,48));gol.topMargin=dp(activity,10);root.addView(go,gol);
        CheckBox hints=new CheckBox(activity);hints.setText(R.string.guide_show_hints);hints.setTextColor(TEXT);hints.setMinHeight(dp(activity,48));
        hints.setChecked(tipsEnabled(prefs));hints.setOnCheckedChangeListener((b,on)->setTips(prefs,on));root.addView(hints);
        LinearLayout actions=new LinearLayout(activity);actions.setGravity(Gravity.CENTER_VERTICAL);root.addView(actions);
        TextView close=button(activity,activity.getString(R.string.guide_close),false);
        TextView back=button(activity,activity.getString(R.string.guide_back),false);
        TextView next=button(activity,"",true);
        LinearLayout.LayoutParams s=new LinearLayout.LayoutParams(0,dp(activity,48),1);s.rightMargin=dp(activity,6);actions.addView(close,s);
        LinearLayout.LayoutParams b=new LinearLayout.LayoutParams(0,dp(activity,48),1);b.rightMargin=dp(activity,6);actions.addView(back,b);
        actions.addView(next,new LinearLayout.LayoutParams(0,dp(activity,48),1.6f));
        final int[] index={suggested};
        Runnable render=()->{
            int i=index[0];page.setText(activity.getString(R.string.guide_page,i+1,count));
            kicker.setText(suggestedFor!=null&&i==suggested?activity.getString(R.string.guide_suggested,suggestedFor):activity.getString(R.string.guide_menu));
            int target=VinylGuidePolicy.workspaceForTopic(i);
            boolean offer=openWorkspace!=null&&VinylGuidePolicy.mayOfferShortcut(target,hasPhoto);
            go.setVisibility(offer?View.VISIBLE:View.GONE);
            if(offer)go.setText(activity.getString(R.string.guide_go,workspaceLabels[target]));
            art.setScene(SCENES[i]);title.setText(TITLES[i]);description.setText(BODIES[i]);tip.setText(activity.getString(R.string.guide_tip_prefix,activity.getString(TIPS[i])));
            scroller.scrollTo(0,0);
            content.animate().cancel();content.setAlpha(.2f);content.animate().alpha(1).setDuration(180).start();
            back.setVisibility(i==0?View.INVISIBLE:View.VISIBLE);
            next.setText(i==count-1?R.string.guide_done:R.string.guide_next);
        };
        topics.setOnClickListener(v->{
            String[] names=new String[count];
            for(int j=0;j<count;j++)names[j]=activity.getString(TITLES[j]);
            new android.app.AlertDialog.Builder(activity).setTitle(R.string.guide_topics)
                .setItems(names,(d,which)->{index[0]=which;render.run();}).show();
        });
        close.setOnClickListener(v->dialog.dismiss());
        back.setOnClickListener(v->{index[0]=Math.max(0,index[0]-1);render.run();});
        next.setOnClickListener(v->{if(index[0]>=count-1)dialog.dismiss();else{index[0]++;render.run();}});
        go.setOnClickListener(v->{
            int target=VinylGuidePolicy.workspaceForTopic(index[0]);dialog.dismiss();
            if(openWorkspace!=null&&target>=0)openWorkspace.accept(target);
        });
        final float[] touch=new float[2];
        // Swipe handling; taps fall through to performClick() so TalkBack activation still works.
        //noinspection ClickableViewAccessibility
        content.setOnTouchListener((v,e)->{
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:touch[0]=e.getX();touch[1]=e.getY();return true;
                case MotionEvent.ACTION_UP:
                    float dx=e.getX()-touch[0],dy=e.getY()-touch[1];
                    if(Math.abs(dx)>dp(activity,55)&&Math.abs(dx)>Math.abs(dy)*1.4f){index[0]=Math.min(count-1,Math.max(0,index[0]+(dx<0?1:-1)));render.run();}
                    else v.performClick();return true;
                default:return true;
            }
        });
        render.run();dialog.show();
        Window win=dialog.getWindow();if(win!=null){win.setBackgroundDrawableResource(android.R.color.transparent);win.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            WindowManager.LayoutParams lp=win.getAttributes();lp.width=Math.min(activity.getResources().getDisplayMetrics().widthPixels-dp(activity,18),dp(activity,480));lp.height=-2;lp.gravity=Gravity.CENTER;lp.dimAmount=.5f;win.setAttributes(lp);}
    }
}
