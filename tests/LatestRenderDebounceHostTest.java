package com.halftonestudio;

import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicInteger;

/** Deterministic fake UI scheduler; no timing sleeps or Android dependencies. */
public final class LatestRenderDebounceHostTest {
    private static void check(boolean ok,String reason){if(!ok)throw new AssertionError(reason);}
    private static final class Fake implements LatestRenderDebounce.Scheduler {
        final ArrayList<Runnable> posted=new ArrayList<>(),removed=new ArrayList<>();
        boolean accept=true;
        @Override public boolean postDelayed(Runnable r,long delay){if(accept)posted.add(r);return accept;}
        @Override public void remove(Runnable r){removed.add(r);}
    }
    public static void main(String[] args){
        Fake fake=new Fake();
        LatestRenderDebounce gate=new LatestRenderDebounce(fake);
        AtomicInteger value=new AtomicInteger(-1),runs=new AtomicInteger();
        for(int i=0;i<1000;i++){final int n=i;gate.schedule(()->{value.set(n);runs.incrementAndGet();},60);}
        check(fake.removed.size()==999,"superseded callbacks not removed");
        // Deliberately execute even removed callbacks to simulate already-dequeued work.
        for(Runnable task:fake.posted)task.run();
        check(value.get()==999&&runs.get()==1,"obsolete requests launched work");
        fake.posted.get(999).run();check(runs.get()==1,"duplicate callback launched twice");
        gate.schedule(runs::incrementAndGet,60);Runnable late=fake.posted.get(1000);
        gate.cancel();late.run();check(runs.get()==1,"cancelled draft survived release or workspace change");
        fake.accept=false;gate.schedule(runs::incrementAndGet,60);
        fake.accept=true;gate.schedule(runs::incrementAndGet,60);
        fake.posted.get(1001).run();check(runs.get()==2,"rejection prevented next request");
        System.out.println("PASS latest-only UI render scheduling: 1000 rapid updates, cancellation, duplicate delivery and rejection");
    }
}
