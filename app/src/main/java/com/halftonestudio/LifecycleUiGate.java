package com.halftonestudio;
/** Drop both queued and future UI callbacks after Activity destruction. */
final class LifecycleUiGate {
    interface Poster { boolean post(Runnable task); }
    private volatile boolean closed;
    boolean dispatch(Poster poster,Runnable callback){
        if(closed)return false;
        return poster.post(()->{if(!closed)callback.run();});
    }
    // Owned deliveries have a terminal outcome even when Handler removes all
    // queued callbacks during destruction. Access to this registry is synchronized.
    private final java.util.Set<OwnedDelivery> owned=new java.util.HashSet<>();
    private final class OwnedDelivery implements Runnable {
        final Runnable callback,discard;
        OwnedDelivery(Runnable callback,Runnable discard){this.callback=callback;this.discard=discard;}
        @Override public void run(){
            synchronized(LifecycleUiGate.this){
                if(!owned.remove(this))return; // already disposed
            }
            if(closed)discard.run();else callback.run();
        }
        void cancel(){
            synchronized(LifecycleUiGate.this){if(!owned.remove(this))return;}
            discard.run();
        }
    }
    /** Transfer responsibility for a private resource to this gate. On failed
     * delivery or close, discard is invoked exactly once. Callback owns it on delivery. */
    boolean dispatchOwned(Poster poster,Runnable callback,Runnable discard){
        OwnedDelivery delivery=new OwnedDelivery(callback,discard);
        boolean rejected;
        synchronized(this){
            rejected=closed;
            if(!rejected)owned.add(delivery);
        }
        if(rejected){discard.run();return false;}
        boolean accepted=false;
        try{accepted=poster.post(delivery);return accepted;}
        finally{if(!accepted)delivery.cancel();}
    }
    void close(){
        java.util.List<OwnedDelivery> pending;
        synchronized(this){
            closed=true;
            pending=new java.util.ArrayList<>(owned);
            owned.clear();
        }
        for(OwnedDelivery delivery:pending)delivery.discard.run();
    }
}
