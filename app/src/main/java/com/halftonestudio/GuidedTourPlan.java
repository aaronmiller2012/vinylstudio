package com.halftonestudio;

/**
 * Pure, host-testable script of the guided tour. The tour runs on the real editor, so what it points
 * at is derived from the editor's live state each time rather than from what the tour last asked for:
 * closing the style picker or switching workspace by hand simply changes the cue, never strands it.
 */
final class GuidedTourPlan {
    private GuidedTourPlan(){}

    enum Step {
        WELCOME(-1,-1), CANVAS(0,0), PREPARE(0,3), SNIP(0,2), SIZE(0,3), STYLES(1,-1), RESULT(2,-1),
        ADJUST(2,-1), COLORS(3,-1), LAYERS(4,-1), CHECKS(5,1), EXPORT(5,3), FINISH(-1,-1);
        /** Workspace and subtool the step is about; -1 when it has none. */
        final int workspace,subtool;
        Step(int workspace,int subtool){this.workspace=workspace;this.subtool=subtool;}
    }
    enum Target { NONE, CANVAS, PREPARE_TOOLS, SIZE_TOOL, TAB, STYLE_TILE, SLIDER, COLOR_PANEL, LAYER_TILE, CHECK_TOOLS, EXPORT_ACTION }
    enum Gesture { NONE, PINCH, SWEEP, OUTLINE, TAP, DRAG, SCROLL }
    /** What the primary button does for the current cue. */
    enum Primary { NEXT, OPEN_WORKSPACE, PICK_STYLE }

    static final class Cue {
        final Target target;final Gesture gesture;final Primary primary;
        /** True when touches inside the spotlight reach the editor. */
        final boolean live;
        Cue(Target target,Gesture gesture,Primary primary,boolean live){
            this.target=target;this.gesture=gesture;this.primary=primary;this.live=live;
        }
    }

    /** The practice photo may be changed freely; somebody's own project is only looked at. */
    static Cue cue(Step step,boolean demo,int workspace,boolean pickerOpen){
        if(step==Step.STYLES){
            if(!demo)return new Cue(Target.TAB,Gesture.TAP,Primary.NEXT,false);
            return pickerOpen?new Cue(Target.STYLE_TILE,Gesture.TAP,Primary.PICK_STYLE,true)
                :new Cue(Target.TAB,Gesture.TAP,Primary.OPEN_WORKSPACE,true);
        }
        if(step.workspace>=2&&step!=Step.RESULT&&workspace!=step.workspace)
            return new Cue(Target.TAB,Gesture.TAP,Primary.OPEN_WORKSPACE,true);
        switch(step){
            case CANVAS:return new Cue(Target.CANVAS,Gesture.PINCH,Primary.NEXT,true);
            case PREPARE:return new Cue(Target.PREPARE_TOOLS,Gesture.SWEEP,Primary.NEXT,false);
            // Never live: a tap on the canvas here would leave a real, unfinished Snip that blocks Styles.
            case SNIP:return new Cue(Target.CANVAS,Gesture.OUTLINE,Primary.NEXT,false);
            case SIZE:return new Cue(Target.SIZE_TOOL,Gesture.TAP,Primary.NEXT,demo);
            case RESULT:return new Cue(Target.CANVAS,Gesture.NONE,Primary.NEXT,true);
            case ADJUST:return new Cue(Target.SLIDER,Gesture.DRAG,Primary.NEXT,demo);
            case COLORS:return new Cue(Target.COLOR_PANEL,Gesture.SCROLL,Primary.NEXT,demo);
            case LAYERS:return new Cue(Target.LAYER_TILE,Gesture.TAP,Primary.NEXT,demo);
            case CHECKS:return new Cue(Target.CHECK_TOOLS,Gesture.SWEEP,Primary.NEXT,false);
            // Shown, never pressed: practice must not write files or open another app.
            case EXPORT:return new Cue(Target.EXPORT_ACTION,Gesture.TAP,Primary.NEXT,false);
            default:return new Cue(Target.NONE,Gesture.NONE,Primary.NEXT,false);
        }
    }
    /** True while the user still has to enter the step's workspace. */
    static boolean entering(Step step,boolean demo,int workspace,boolean pickerOpen){
        return cue(step,demo,workspace,pickerOpen).primary==Primary.OPEN_WORKSPACE;
    }
    /** Steps whose control changes the picture keep the whole canvas lit, so the effect can be seen. */
    static boolean showsArtwork(Step step,boolean entering){
        return !entering&&(step==Step.ADJUST||step==Step.COLORS||step==Step.LAYERS);
    }
    private static boolean included(Step step,boolean demo){
        return demo||step!=Step.WELCOME&&step!=Step.RESULT;
    }
    static Step first(boolean demo){return demo?Step.WELCOME:Step.CANVAS;}
    static Step next(Step step,boolean demo){
        Step[] all=Step.values();
        for(int i=step.ordinal()+1;i<all.length;i++)if(included(all[i],demo))return all[i];
        return step;
    }
    /** Previous step, or null when Back should leave the tour. The photo is loaded after WELCOME, so that is not revisited. */
    static Step previous(Step step,boolean demo){
        Step[] all=Step.values();
        for(int i=step.ordinal()-1;i>Step.WELCOME.ordinal();i--)if(included(all[i],demo))return all[i];
        return null;
    }
    /** 1-based position among the numbered steps; 0 for the welcome and finish cards. */
    static int number(Step step,boolean demo){
        if(step==Step.WELCOME||step==Step.FINISH)return 0;
        int n=0;
        for(Step s:Step.values()){if(s!=Step.WELCOME&&included(s,demo))n++;if(s==step)return n;}
        return n;
    }
    static int count(boolean demo){return number(Step.EXPORT,demo);}

    /**
     * Where the card goes: {left, top}. Prefers below, above, right, then left of the spotlight; when
     * nothing fits (the canvas fills the window) it takes the bottom edge, which keeps the artwork's top visible.
     */
    static int[] place(int w,int h,int margin,int cardW,int cardH,int[] hole){
        int cx=(w-cardW)/2,bottom=Math.max(margin,h-margin-cardH);
        if(hole==null)return new int[]{cx,Math.max(margin,(h-cardH)/2)};
        int alongX=clamp((hole[0]+hole[2]-cardW)/2,margin,w-margin-cardW),alongY=clamp((hole[1]+hole[3]-cardH)/2,margin,h-margin-cardH);
        if(hole[3]+margin+cardH+margin<=h)return new int[]{alongX,hole[3]+margin};
        if(hole[1]-margin-cardH>=margin)return new int[]{alongX,hole[1]-margin-cardH};
        if(hole[2]+margin+cardW+margin<=w)return new int[]{hole[2]+margin,alongY};
        if(hole[0]-margin-cardW>=margin)return new int[]{hole[0]-margin-cardW,alongY};
        // It must overlap (canvas beside the panel, phone on its side): keep to the far edge.
        int off=hole[0]+hole[2]-w;
        return new int[]{off<-w/8?w-margin-cardW:off>w/8?margin:cx,bottom};
    }
    private static int clamp(int v,int lo,int hi){return Math.max(lo,Math.min(Math.max(lo,hi),v));}
}
