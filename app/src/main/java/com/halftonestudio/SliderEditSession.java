package com.halftonestudio;

/** Main-thread input transaction: one undo snapshot per changed drag or discrete user edit. */
final class SliderEditSession {
    private boolean touching, changed;
    void beginTouch(){touching=true;changed=false;}
    void beforeUserChange(Runnable checkpoint){
        if(!touching||!changed)checkpoint.run();
        if(touching)changed=true;
    }
    boolean finishTouch(){
        boolean commit=touching&&changed;
        touching=false;changed=false;
        return commit;
    }
}
