package com.halftonestudio;

import java.util.ArrayList;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/** Simulates handler rejection, destruction, queued delivery and racing shutdown. */
public final class OwnedUiDeliveryHostTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        AtomicInteger shown=new AtomicInteger(),disposed=new AtomicInteger();
        LifecycleUiGate gate=new LifecycleUiGate();
        ArrayList<Runnable> queue=new ArrayList<>();
        check(gate.dispatchOwned(r->{queue.add(r);return true;},shown::incrementAndGet,disposed::incrementAndGet),"queue rejected");
        queue.remove(0).run();
        check(shown.get()==1&&disposed.get()==0,"successful callback lost ownership");
        check(!gate.dispatchOwned(r->false,shown::incrementAndGet,disposed::incrementAndGet),"rejection accepted");
        check(disposed.get()==1,"rejected resource not released");
        try{
            gate.dispatchOwned(r->{throw new IllegalStateException("poster failure");},shown::incrementAndGet,disposed::incrementAndGet);
            throw new AssertionError("poster exception swallowed");
        }catch(IllegalStateException expected){}
        check(disposed.get()==2,"throwing poster leaked");
        for(int i=0;i<32;i++)gate.dispatchOwned(r->{queue.add(r);return true;},shown::incrementAndGet,disposed::incrementAndGet);
        gate.close();
        check(disposed.get()==34,"close did not release queued resources");
        for(Runnable delivery:queue)delivery.run();
        gate.close();
        check(shown.get()==1&&disposed.get()==34,"queued callback delivered or disposed twice");
        check(!gate.dispatchOwned(r->{throw new AssertionError("closed gate posted");},shown::incrementAndGet,disposed::incrementAndGet),"closed accepted");
        check(disposed.get()==35,"closed gate failed to release resource");
        ExecutorService pool=Executors.newFixedThreadPool(2);
        try{
            for(int i=0;i<1000;i++){
                LifecycleUiGate race=new LifecycleUiGate();
                AtomicInteger outcomes=new AtomicInteger();
                java.util.concurrent.atomic.AtomicReference<Runnable> pending=new java.util.concurrent.atomic.AtomicReference<>();
                CountDownLatch start=new CountDownLatch(1);
                Future<?> posting=pool.submit(()->{await(start);race.dispatchOwned(r->{pending.set(r);return true;},outcomes::incrementAndGet,outcomes::incrementAndGet);});
                Future<?> closing=pool.submit(()->{await(start);race.close();});
                start.countDown();posting.get(5,TimeUnit.SECONDS);closing.get(5,TimeUnit.SECONDS);
                if(pending.get()!=null)pending.get().run();
                check(outcomes.get()==1,"resource delivered or discarded more or less than once");
            }
        }finally{pool.shutdownNow();}
        System.out.println("PASS owned UI delivery: rejection, close, late callbacks, 1000 shutdown races");
    }
    private static void await(CountDownLatch l){
        try{l.await();}catch(InterruptedException e){Thread.currentThread().interrupt();throw new CancellationException();}
    }
}
