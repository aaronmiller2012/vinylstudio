package com.halftonestudio;

/** UI-thread-confined trailing-edge request coalescer.
 * An obsolete callback cannot launch work even if the scheduler had already dequeued it.
 */
final class LatestRenderDebounce {
    interface Scheduler {
        boolean postDelayed(Runnable callback,long delayMs);
        void remove(Runnable callback);
    }
    private final Scheduler scheduler;
    private Runnable pending;
    LatestRenderDebounce(Scheduler scheduler){this.scheduler=scheduler;}
    void schedule(Runnable task,long delayMs){
        if(delayMs<0)throw new IllegalArgumentException("Negative delay");
        cancel();
        Runnable next=new Runnable(){
            @Override public void run(){
                if(pending!=this)return;
                pending=null;
                task.run();
            }
        };
        pending=next;
        boolean posted=false;
        try{posted=scheduler.postDelayed(next,delayMs);}
        finally{if(!posted&&pending==next)pending=null;}
    }
    void cancel(){
        Runnable old=pending;
        pending=null;
        if(old!=null)scheduler.remove(old);
    }
}
