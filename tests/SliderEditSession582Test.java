package com.halftonestudio;

/** 582 slider history: one undo entry per drag that really changed the editor; a
 * no-op touch or a drag that returns to its start keeps redo. Uses the production
 * BoundedEditHistory and the same commit/flush rules as StudioActivity. */
public final class SliderEditSession582Test {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}

    /** Minimal editor: one value; snapshot() is its serialized state. */
    static final class Editor implements SliderEditSession.History {
        int value;
        final BoundedEditHistory undo=new BoundedEditHistory(40,2L*1024*1024),redo=new BoundedEditHistory(40,2L*1024*1024);
        final SliderEditSession.Pending pending=new SliderEditSession.Pending();
        String snapshot(){return "{\"v\":"+value+"}";}
        void restore(String s){value=Integer.parseInt(s.replaceAll("[^-0-9]",""));}
        void commitPendingGesture(){
            if(!pending.isPending())return;
            String before=pending.take(snapshot());
            if(before!=null){undo.push(before);redo.clear();}
        }
        @Override public void beginPending(){pending.begin(snapshot());}
        @Override public void commitPending(){commitPendingGesture();}
        @Override public void checkpoint(){commitPendingGesture();undo.push(snapshot());redo.clear();}
        void history(boolean forward){
            commitPendingGesture();
            BoundedEditHistory src=forward?redo:undo,dest=forward?undo:redo;
            if(src.isEmpty())return;
            dest.push(snapshot());restore(src.pop());
        }
        void resetHistory(){undo.clear();redo.clear();pending.clear();}
        /** One touch gesture moving through the given values. */
        boolean drag(SliderEditSession s,int... values){
            s.beginTouch();
            for(int v:values){if(v==value)continue;s.beforeUserChange(this);value=v;}
            return s.finishTouch(this);
        }
    }

    public static void main(String[] args){
        // Policy: unchanged touch, single checkpoint per drag, discrete edits individually.
        Editor e=new Editor();SliderEditSession s=new SliderEditSession();
        check(!e.drag(s),"unchanged touch needs no final render");
        check(e.undo.isEmpty(),"unchanged touch altered history");
        check(e.drag(s,5,10,15,20),"changed drag needs a final render");
        check(e.undo.size()==1,"drag must create exactly one undo entry, got "+e.undo.size());
        check(!s.finishTouch(e),"duplicate finish must do nothing");
        s.beforeUserChange(e);e.value=21;s.beforeUserChange(e);e.value=22;
        check(e.undo.size()==3,"discrete edits must be individually undoable");

        // Defect 9: drag-back after undo keeps redo.
        e=new Editor();e.value=75;
        e.drag(s,70,65,60);
        e.history(false);
        check(e.value==75&&e.redo.size()==1,"undo did not restore 75 with one redo");
        check(e.drag(s,70,65,60,65,70,75),"drag-back still needs its settled render");
        check(e.value==75,"drag-back did not end at 75");
        check(e.redo.size()==1,"drag-back destroyed redo");
        check(e.undo.isEmpty(),"drag-back created an undo entry");
        e.history(true);
        check(e.value==60,"redo after drag-back did not restore 60");

        // No-op tap after undo keeps redo too.
        e.history(false);check(e.value==75&&e.redo.size()==1,"second undo");
        check(!e.drag(s,75),"tap without change needs no render");
        check(e.redo.size()==1,"no-op tap destroyed redo");

        // A real change after undo still clears redo (normal branch semantics).
        e.drag(s,74,73);
        check(e.redo.isEmpty()&&e.undo.size()==1,"changed drag after undo must clear redo and add one entry");
        e.history(false);check(e.value==75,"undo of post-undo drag");

        // Detach mid-drag: no finishTouch ever arrives. The next undo commits the
        // pending gesture first, so the change is still undoable and ordered.
        e=new Editor();e.value=10;
        e.drag(s,20);                       // entry A: 10
        SliderEditSession detached=new SliderEditSession();
        detached.beginTouch();detached.beforeUserChange(e);e.value=30; // never finished
        e.history(false);
        check(e.value==20,"undo after detached drag must restore the pre-drag value, got "+e.value);
        e.history(false);
        check(e.value==10,"older entry lost after detached drag");
        e.history(true);e.history(true);
        check(e.value==30,"redo chain after detached drag");

        // Another checkpoint during a drag keeps edit order.
        e=new Editor();e.value=1;
        SliderEditSession a=new SliderEditSession();
        a.beginTouch();a.beforeUserChange(e);e.value=2;
        e.checkpoint();e.value=3;           // e.g. a swatch edit from elsewhere mid-gesture
        a.finishTouch(e);
        e.history(false);check(e.value==2,"interleaved checkpoint order (1)");
        e.history(false);check(e.value==1,"interleaved checkpoint order (2)");

        // A history reset (new photo/project) drops a pending gesture of the old project.
        e=new Editor();e.value=40;
        SliderEditSession stale=new SliderEditSession();
        stale.beginTouch();stale.beforeUserChange(e);e.value=41;
        e.resetHistory();e.value=7;         // project replaced
        stale.finishTouch(e);
        check(e.undo.isEmpty(),"stale pre-gesture snapshot leaked into a new project's history");

        // Pending.begin keeps the earliest snapshot.
        SliderEditSession.Pending p=new SliderEditSession.Pending();
        p.begin("a");p.begin("b");check("a".equals(p.take("c")),"earliest snapshot not kept");
        check(!p.isPending()&&p.take("a")==null,"take must clear");
        p.begin("x");check(p.take("x")==null,"identical state must not commit");
        System.out.println("PASS "+checks+" slider edit transaction assertions (drag-back, no-op, detach, order, reset)");
    }
}
