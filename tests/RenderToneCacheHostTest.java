package com.halftonestudio;

import java.util.Arrays;
import java.util.Random;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;

/** Exact cache reuse and parity with the established lighting algorithm. */
public final class RenderToneCacheHostTest {
    private static void check(boolean b,String message){if(!b)throw new AssertionError(message);}
    private static void parity(int[] input,int w,int h,VinylEngine.Settings s,int[] output){
        check(Arrays.equals(output,ImageLevels.apply(input,w,h,s)),"lighting pixels changed");
    }
    public static void main(String[] args)throws Exception{
        RenderToneCache c=new RenderToneCache(1_000_000);
        Random random=new Random(580);
        int w=37,h=269;
        int[] photo=new int[w*h];for(int i=0;i<photo.length;i++)photo[i]=random.nextInt();
        VinylEngine.Settings s=new VinylEngine.Settings();
        // Explicit lighting baseline: default style settings must not affect this test.
        s.levelsBlack=0;s.levelsWhite=255;s.levelsGamma=1f;s.levelsShadows=0;
        s.levelsHighlights=0;s.edgePriority=0;s.exposureStops=0;s.photoContrast=1f;
        check(c.prepare(photo,w,h,1,false,s)==photo&&c.size()==0,"neutral settings should bypass cache");
        s.exposureStops=.5f;s.edgePriority=.7f;
        int[] first=c.prepare(photo,w,h,1,false,s);parity(photo,w,h,s,first);
        check(c.prepare(photo,w,h,1,false,s.copy())==first,"exact settings missed");
        VinylEngine.Settings draftSettings=s.copy();
        int[] draft=c.prepare(photo,w,h,1,true,draftSettings);
        check(draft!=first&&Arrays.equals(draft,first),"draft/final identity or parity");
        check(c.prepare(photo,w,h,1,false,s)==first,"draft displaced final");
        check(c.prepare(photo,w,h,2,false,s)!=first,"changed revision aliased");
        int[] copy=photo.clone();
        check(c.prepare(copy,w,h,2,false,s)!=c.prepare(photo,w,h,2,false,s),"different source identity aliased");
        for(int i=0;i<32;i++){
            s.levelsBlack=i;s.levelsWhite=255-i;s.levelsGamma=.5f+i*.05f;
            s.levelsShadows=(i%5-2)*.1f;s.levelsHighlights=(i%7-3)*.1f;
            s.exposureStops=(i%9-4)*.25f;s.photoContrast=.8f+i*.02f;s.edgePriority=i*.02f;
            int[] actual=c.prepare(photo,w,h,3,false,s);
            parity(photo,w,h,s,actual);
            check(c.prepare(photo,w,h,3,false,s)==actual,"changed lighting failed exact reuse");
        }
        // Byte limit and invalidation of a result which was already computing.
        RenderToneCache tiny=new RenderToneCache(32);
        tiny.prepare(photo,w,h,1,false,s);check(tiny.retainedBytes()==0,"oversize result retained");
        c.clear();check(c.size()==0&&c.retainedBytes()==0,"clear failed");
        CountDownLatch entered=new CountDownLatch(1),release=new CountDownLatch(1);
        AtomicReference<Throwable> failure=new AtomicReference<>();
        Thread worker=new Thread(()->{
            try{c.prepare(photo,w,h,4,false,s,()->{
                entered.countDown();
                try{if(!release.await(5,TimeUnit.SECONDS))throw new AssertionError("release timeout");}
                catch(InterruptedException e){Thread.currentThread().interrupt();throw new CancellationException();}
                return TiledImageLevels.apply(photo,w,h,s);
            });}catch(Throwable t){failure.set(t);}
        });
        worker.start();
        check(entered.await(5,TimeUnit.SECONDS),"worker not started");
        c.clear();release.countDown();worker.join(5000);
        check(!worker.isAlive()&&failure.get()==null,"worker failed: "+failure.get());
        check(c.size()==0&&c.retainedBytes()==0,"stale cache write survived trim");
        RenderPreparationCache<String,int[]> generic=new RenderPreparationCache<>(2,100,a->4L*a.length);
        long ticket=generic.generation();generic.clear();
        check(!generic.putIfCurrent(ticket,"old",new int[3])&&generic.size()==0,"stale specialty insertion");
        check(generic.putIfCurrent(generic.generation(),"new",new int[3])&&generic.size()==1,"current specialty insertion");
        Thread.currentThread().interrupt();
        try{c.prepare(photo,w,h,5,false,s);throw new AssertionError("cancelled request accepted");}
        catch(CancellationException expected){}finally{Thread.interrupted();}
        System.out.println("PASS exact lighting cache: pixel parity, source/revision/quality keys, 32 lighting combinations, budget and in-flight invalidation");
    }
}
