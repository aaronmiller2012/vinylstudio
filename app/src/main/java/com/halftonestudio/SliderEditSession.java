package com.halftonestudio;

/** Main-thread input transaction for one slider.
 *
 * A drag previews every value immediately but becomes at most ONE undo entry, and
 * only if the editor state at release differs from the state before its first
 * change. A touch that changes nothing, or a drag that leaves and returns to the
 * starting value, therefore keeps redo intact. Keyboard and accessibility steps
 * (no touch session) are each undoable at once. */
final class SliderEditSession {
    /** The editor history as one slider sees it. */
    interface History {
        /** First changed value of a drag: remember the pre-gesture state (not yet undoable). */
        void beginPending();
        /** Release: one undo entry if the state really changed, otherwise nothing. */
        void commitPending();
        /** A discrete edit, undoable immediately. */
        void checkpoint();
    }

    /** The pre-gesture snapshot, shared by every slider of one editor. Any other history
     * operation (checkpoint, undo, redo) commits it first, so entries stay in edit order
     * even when a slider is detached mid-drag and never reports its release. Clearing the
     * history (new photo or project) drops it, so a stale snapshot can never surface. */
    static final class Pending {
        private String before;
        void begin(String snapshot){if(before==null&&snapshot!=null)before=snapshot;}
        boolean isPending(){return before!=null;}
        /** Ends the gesture: the pre-gesture snapshot if the state changed, else null. */
        String take(String now){String b=before;before=null;return b!=null&&!b.equals(now)?b:null;}
        void clear(){before=null;}
    }

    private boolean touching,changed;
    void beginTouch(){touching=true;changed=false;}
    void beforeUserChange(History history){
        if(!touching){history.checkpoint();return;}
        if(!changed){changed=true;history.beginPending();}
    }
    /** Ends the touch. True when the drag changed a value, so a settled (non-draft)
     * render is due even if the value finally returned to where it started. */
    boolean finishTouch(History history){
        boolean moved=touching&&changed;
        touching=false;changed=false;
        if(moved)history.commitPending();
        return moved;
    }
}
