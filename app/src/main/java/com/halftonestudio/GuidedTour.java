package com.halftonestudio;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

/**
 * Runs {@link GuidedTourPlan} over the live editor. It re-reads the editor a few times a second, so the
 * spotlight follows panels that are rebuilt, animated, scrolled or rotated, and moves into the style
 * picker's window while that is open.
 */
final class GuidedTour {
    /** The editor, as far as the tour needs it. */
    interface Host {
        int workspace();
        boolean hasPhoto();
        boolean finalReady();
        /** The open style picker, or null. */
        Dialog stylePicker();
        /** Live views that make up a target; empty or hidden ones are ignored. tab is used by Target.TAB. */
        View[] views(GuidedTourPlan.Target target,int tab);
        /** Artwork bounds in window coordinates, or null. */
        RectF artworkBounds();
        String workspaceLabel(int workspace);
        void open(int workspace,int subtool);
        void pickPracticeStyle();
        /** Leaves a single-sheet preview. */
        void showAllLayers();
        void loadPracticePhoto();
        void importOwnPhoto();
        /** Called once however the tour ends. */
        void ended(boolean completed);
    }
    private static final long REFRESH_MS=120;
    private final Activity activity;private final Host host;private final boolean demo;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private CoachOverlay overlay;private Dialog attachedTo;
    private GuidedTourPlan.Step step;private String shownState="";
    private boolean running;
    private final Runnable tick=new Runnable(){@Override public void run(){if(!running)return;refresh();if(running)handler.postDelayed(this,REFRESH_MS);}};

    /** @param demo true to practice on the bundled photo; false only looks around the open project */
    GuidedTour(Activity activity,Host host,boolean demo){this.activity=activity;this.host=host;this.demo=demo;step=GuidedTourPlan.first(demo);}
    boolean running(){return running;}
    GuidedTourPlan.Step step(){return step;}
    boolean demo(){return demo;}
    void start(){running=true;enter();tick.run();}
    /** Continues where a recreated activity (font size, theme, display change) left off. */
    void resume(GuidedTourPlan.Step at){step=at;start();}
    /** The activity is going away but the tour is not over: no result is recorded. */
    void suspend(){running=false;handler.removeCallbacks(tick);detach();}
    /** Presses the card's main button (androidTest). */
    void primaryForTest(){refresh();if(overlay!=null)overlay.primary.performClick();}
    /** True when the current cue has a visible control to point at (androidTest). */
    boolean targetVisibleForTest(){
        for(View v:host.views(GuidedTourPlan.cue(step,demo,host.workspace(),host.stylePicker()!=null).target,step.workspace))if(bounds(v)!=null)return true;
        return false;
    }
    void stop(boolean completed){
        if(!running)return;
        if(demo&&step==GuidedTourPlan.Step.LAYERS&&host.hasPhoto()&&!activity.isFinishing())host.showAllLayers();
        running=false;handler.removeCallbacks(tick);detach();host.ended(completed);
    }
    /** System Back: one step back, or out of the tour from its first step. */
    void back(){
        GuidedTourPlan.Step previous=GuidedTourPlan.previous(step,demo);
        if(previous==null){stop(false);return;}
        go(previous);
    }
    /** The style picker reports a choice; closing it without one keeps the step. */
    void onStylePicked(){if(running&&demo&&step==GuidedTourPlan.Step.STYLES)handler.post(()->{if(running&&step==GuidedTourPlan.Step.STYLES)go(GuidedTourPlan.Step.RESULT);});}

    private void go(GuidedTourPlan.Step next){
        if(demo&&step==GuidedTourPlan.Step.LAYERS)host.showAllLayers();
        step=next;enter();refresh();}
    /** Prepare steps open their own tool; later workspaces are opened by the user, tab by tab. */
    private void enter(){
        shownState="";
        if(step.workspace==0||GuidedTourPlan.previous(step,demo)!=null&&host.workspace()==step.workspace&&step.subtool>=0)host.open(step.workspace,step.subtool);
    }
    private void primary(){
        GuidedTourPlan.Cue cue=GuidedTourPlan.cue(step,demo,host.workspace(),host.stylePicker()!=null);
        if(step==GuidedTourPlan.Step.WELCOME){host.loadPracticePhoto();if(host.hasPhoto())go(GuidedTourPlan.next(step,true));return;}
        if(step==GuidedTourPlan.Step.FINISH){stop(true);return;}
        if(cue.primary==GuidedTourPlan.Primary.OPEN_WORKSPACE){host.open(step.workspace,step.subtool);refresh();return;}
        if(cue.primary==GuidedTourPlan.Primary.PICK_STYLE){host.pickPracticeStyle();return;}
        go(GuidedTourPlan.next(step,demo));
    }
    private void refresh(){
        if(activity.isFinishing()||activity.isDestroyed()){stop(false);return;}
        // The project was closed underneath the tour (Exit project, Back): nothing is left to show.
        if(step!=GuidedTourPlan.Step.WELCOME&&!host.hasPhoto()){stop(false);return;}
        Dialog picker=host.stylePicker();
        attach(picker);
        int workspace=host.workspace();boolean entering=GuidedTourPlan.entering(step,demo,workspace,picker!=null),ready=host.finalReady();
        String state=step+"|"+entering+"|"+(picker!=null)+"|"+(step==GuidedTourPlan.Step.RESULT&&ready);
        GuidedTourPlan.Cue cue=GuidedTourPlan.cue(step,demo,workspace,picker!=null);
        if(!state.equals(shownState)){
            // Arriving in Export by its tab lands on Boundary; bring forward the tool this step explains.
            if(!shownState.isEmpty()&&!entering&&step.workspace==5&&workspace==5)host.open(5,step.subtool);
            shownState=state;write(cue,entering,ready);overlay.announceStep();
        }
        Rect target=null;
        for(View v:host.views(cue.target,step.workspace)){Rect b=bounds(v);if(b!=null){if(target==null)target=b;else target.union(b);}}
        Rect canvas=null;
        if(GuidedTourPlan.showsArtwork(step,entering))for(View v:host.views(GuidedTourPlan.Target.CANVAS,-1))canvas=bounds(v);
        overlay.point(target,canvas,host.artworkBounds(),cue.gesture,cue.live);
    }
    private static Rect bounds(View view){
        if(view==null||!view.isShown()||view.getWidth()==0)return null;
        Rect visible=new Rect();if(!view.getGlobalVisibleRect(visible))return null;
        // getGlobalVisibleRect is relative to the window's root view, as getLocationInWindow is.
        return visible.height()<view.getResources().getDisplayMetrics().density*14?null:visible;
    }
    private static final int[][] WORDS={
        {R.string.tour_welcome_title,R.string.tour_welcome_body},{R.string.tour_canvas_title,R.string.tour_canvas_body},
        {R.string.tour_prepare_title,R.string.tour_prepare_body},{R.string.tour_snip_title,R.string.tour_snip_body},
        {R.string.tour_size_title,R.string.tour_size_body},{R.string.tour_styles_title,R.string.tour_styles_body},
        {R.string.tour_result_title,R.string.tour_result_body},{R.string.tour_adjust_title,R.string.tour_adjust_body},
        {R.string.tour_colors_title,R.string.tour_colors_body},{R.string.tour_layers_title,R.string.tour_layers_body},
        {R.string.tour_checks_title,R.string.tour_checks_body},{R.string.tour_export_title,R.string.tour_export_body},
        {R.string.tour_finish_title,R.string.tour_finish_body}};
    private void write(GuidedTourPlan.Cue cue,boolean entering,boolean ready){
        CoachOverlay o=overlay;int number=GuidedTourPlan.number(step,demo),count=GuidedTourPlan.count(demo);
        boolean welcome=step==GuidedTourPlan.Step.WELCOME,finish=step==GuidedTourPlan.Step.FINISH,waiting=step==GuidedTourPlan.Step.RESULT&&!ready;
        o.kicker.setText(number>0?activity.getString(R.string.tour_step,number,count):activity.getString(R.string.tour_kicker));
        o.setProgress(number/(float)count);
        o.art.setVisibility(welcome||finish?View.VISIBLE:View.GONE);if(welcome||finish)o.art.setScene(welcome?GuideArt.BUILD:GuideArt.WEED);
        String tab=step.workspace>=0?host.workspaceLabel(step.workspace):"";
        boolean picking=cue.primary==GuidedTourPlan.Primary.PICK_STYLE;
        if(entering){o.title.setText(activity.getString(R.string.tour_enter_title,tab));o.body.setText(enterBody());}
        else if(picking){o.title.setText(R.string.tour_pick_title);o.body.setText(R.string.tour_pick_body);}
        else if(waiting){o.title.setText(R.string.tour_wait_title);o.body.setText(R.string.tour_wait_body);}
        else{o.title.setText(WORDS[step.ordinal()][0]);o.body.setText(!demo&&step==GuidedTourPlan.Step.SIZE?R.string.tour_size_body_look:WORDS[step.ordinal()][1]);}
        o.primary.setText(welcome?activity.getString(R.string.tour_start):finish?activity.getString(demo?R.string.tour_keep_playing:R.string.guide_done):
            entering?activity.getString(R.string.tour_open_for_me,tab):picking?activity.getString(R.string.tour_pick_for_me):activity.getString(R.string.guide_next));
        o.primary.setOnClickListener(v->primary());
        o.back.setText(R.string.guide_back);o.back.setVisibility(welcome||GuidedTourPlan.previous(step,demo)==null?View.GONE:View.VISIBLE);o.back.setOnClickListener(v->{
            if(host.stylePicker()!=null){host.stylePicker().dismiss();return;}
            back();});
        o.skip.setText(finish?"":activity.getString(R.string.tour_skip));o.skip.setVisibility(finish?View.INVISIBLE:View.VISIBLE);o.skip.setOnClickListener(v->{Dialog picker=host.stylePicker();stop(false);if(picker!=null)picker.dismiss();});
        o.secondary.setVisibility(finish&&demo?View.VISIBLE:View.GONE);o.secondary.setText(R.string.tour_own_photo);
        o.secondary.setOnClickListener(v->{stop(true);host.importOwnPhoto();});
    }
    private int enterBody(){
        switch(step){
            case STYLES:return R.string.tour_styles_body;
            case ADJUST:return R.string.tour_enter_adjust;
            case COLORS:return R.string.tour_enter_colors;
            case LAYERS:return R.string.tour_enter_layers;
            default:return R.string.tour_enter_export;
        }
    }
    private void attach(Dialog picker){
        if(overlay!=null&&attachedTo==picker)return;
        detach();
        overlay=new CoachOverlay(activity);attachedTo=picker;shownState="";
        ViewGroup.LayoutParams full=new FrameLayout.LayoutParams(-1,-1);
        if(picker!=null)picker.addContentView(overlay,full);else activity.addContentView(overlay,full);
        overlay.requestApplyInsets();
    }
    private void detach(){
        if(overlay==null)return;
        if(overlay.getParent() instanceof ViewGroup)((ViewGroup)overlay.getParent()).removeView(overlay);
        overlay=null;attachedTo=null;
    }
}
