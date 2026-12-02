package com.halftonestudio;

public final class SliderEditSession582Test {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args){
        SliderEditSession session=new SliderEditSession();
        int[] history={0};Runnable checkpoint=()->history[0]++;
        session.beginTouch();
        check(history[0]==0,"touch alone checkpointed");
        check(!session.finishTouch(),"unchanged touch committed");
        check(history[0]==0,"unchanged touch altered history");
        session.beginTouch();
        for(int i=0;i<100;i++)session.beforeUserChange(checkpoint);
        check(history[0]==1,"drag must checkpoint exactly once");
        check(session.finishTouch(),"changed drag did not commit");
        check(!session.finishTouch(),"duplicate finish committed");
        session.beforeUserChange(checkpoint);
        session.beforeUserChange(checkpoint);
        check(history[0]==3,"discrete edits must be individually undoable");
        check(!session.finishTouch(),"discrete edit must not leave pending drag");
        session.beginTouch();session.beforeUserChange(checkpoint);
        check(history[0]==4&&session.finishTouch(),"next gesture did not start a fresh transaction");
        session.beginTouch();check(!session.finishTouch()&&history[0]==4,"subsequent no-op touch changed history");
        System.out.println("PASS "+checks+" slider edit transaction assertions");
    }
}
