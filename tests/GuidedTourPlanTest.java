package com.halftonestudio;

import com.halftonestudio.GuidedTourPlan.*;

/** 589: the guided tour's script. It must be finishable from any editor state, and must not act on a user's own project. */
public final class GuidedTourPlanTest {
    private static void check(boolean condition,String message){if(!condition)throw new AssertionError(message);}
    public static void main(String[] args){
        for(boolean demo:new boolean[]{true,false}){
            // Forward through every step with only the primary button.
            Step s=GuidedTourPlan.first(demo);int workspace=0,presses=0,last=0;boolean picker=false;
            while(s!=Step.FINISH){
                check(++presses<40,"tour finishes");
                Cue c=GuidedTourPlan.cue(s,demo,workspace,picker);
                int number=GuidedTourPlan.number(s,demo);
                if(s!=Step.WELCOME){check(number==last||number==last+1,"numbers do not skip at "+s);last=number;}
                switch(c.primary){
                    case OPEN_WORKSPACE:check(c.target==Target.TAB&&c.live,"entering points at a live tab");
                        if(s==Step.STYLES)picker=true;workspace=s.workspace;break;
                    case PICK_STYLE:check(demo&&picker&&c.target==Target.STYLE_TILE,"only the demo changes style");picker=false;workspace=2;s=GuidedTourPlan.next(s,demo);break;
                    default:Step n=GuidedTourPlan.next(s,demo);check(n!=s,"progress from "+s);s=n;
                }
            }
            check(last==GuidedTourPlan.count(demo),"last numbered step is the count");
            check(GuidedTourPlan.next(Step.FINISH,demo)==Step.FINISH,"finish is final");
            // Back always leads out, never to the photo-loading card.
            for(Step from:Step.values()){int n=0;for(Step b=from;b!=null;b=GuidedTourPlan.previous(b,demo)){check(b!=Step.WELCOME||from==Step.WELCOME,"Back never reloads the photo");check(++n<20,"Back terminates");}}
            for(Step step:Step.values())for(int w=0;w<6;w++)for(boolean open:new boolean[]{false,true}){
                Cue c=GuidedTourPlan.cue(step,demo,w,open);
                check(!(step==Step.SNIP&&c.live),"the Snip demonstration must not place real points");
                check(!(c.target==Target.EXPORT_ACTION&&c.live),"practice must not export");
                if(!demo)check(!c.live||c.target==Target.TAB||c.target==Target.CANVAS,"looking around must not edit: "+step);
                if(step.workspace>=2&&step!=Step.RESULT)check(GuidedTourPlan.entering(step,demo,w,open)==(w!=step.workspace),"cue follows the open workspace at "+step);
                if(GuidedTourPlan.showsArtwork(step,GuidedTourPlan.entering(step,demo,w,open)))check(w==step.workspace,"artwork is lit once the control is on screen");
            }
        }
        check(GuidedTourPlan.first(false)==Step.CANVAS&&GuidedTourPlan.next(Step.STYLES,false)==Step.ADJUST,"own project: no welcome, no waiting for a style");
        check(GuidedTourPlan.place(2400,950,31,1100,500,new int[]{0,180,1440,950})[0]==2400-31-1100,"side-by-side layout keeps the artwork visible");
        // Card placement: inside the window, and clear of any target that leaves room for it.
        int m=24;
        for(int[] wh:new int[][]{{1080,2200},{2200,1080},{720,1100},{1920,1200}})for(int cw=600;cw<=1032;cw+=144)for(int ch=300;ch<=900;ch+=200){
            int W=wh[0],H=wh[1];if(cw+2*m>W||ch+2*m>H)continue;
            int[] mid=GuidedTourPlan.place(W,H,m,cw,ch,null);check(mid[0]>=m&&mid[1]>=m&&mid[1]+ch<=H-m,"centered card fits");
            for(int x=0;x<W-100;x+=97)for(int y=0;y<H-60;y+=89)for(int size=60;size<=900;size+=280){
                int[] hole={x,y,Math.min(W,x+size*2),Math.min(H,y+size)},at=GuidedTourPlan.place(W,H,m,cw,ch,hole);
                check(at[0]>=m&&at[1]>=m&&at[0]+cw<=W-m&&at[1]+ch<=H-m,"card inside the window");
                boolean room=hole[3]+2*m+ch<=H||hole[1]-ch>=2*m,overlap=at[0]<hole[2]&&at[0]+cw>hole[0]&&at[1]<hole[3]&&at[1]+ch>hole[1];
                check(!room||!overlap,"card covers its own target");
            }
        }
        System.out.println("PASS guided tour plan: completable, reversible, own projects untouched, no Snip points or exports, card placement");
    }
}
