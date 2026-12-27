package com.halftonestudio;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;
import org.locationtech.jts.geom.Geometry;

/** 596: on phone heaps a heavy sheet is conditioned alone even when the average sheet is light, and the
 *  schedule never changes the geometry. Run with a heap of at most 512 MB, as the engine reads it. */
public final class ConditionLanes596Test {
    private static final AtomicInteger active=new AtomicInteger();
    private static volatile int peak;
    private static volatile boolean heavySeen,heavyShared;
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}

    /** The real backend, watching which sheets are conditioned at the same time. */
    private static VectorBooleanEngine.Backend watch(VectorBooleanEngine.Backend real){
        return (VectorBooleanEngine.Backend)Proxy.newProxyInstance(ConditionLanes596Test.class.getClassLoader(),
            new Class<?>[]{VectorBooleanEngine.Backend.class},(proxy,method,args)->{
                boolean sheet=method.getName().equals("cutConditionLocal");
                boolean heavy=sheet&&((Geometry)args[0]).getNumPoints()>ParallelGeometry.LIGHT_SHEET_POINTS;
                if(sheet){
                    int now=active.incrementAndGet();
                    synchronized(active){peak=Math.max(peak,now);}
                    if(heavy){heavySeen=true;heavyShared|=now>1;}
                    Thread.sleep(40); // let a wrongly scheduled neighbour overlap
                    if(heavy)heavyShared|=active.get()>1;
                }
                try{
                    Object out=method.invoke(real,args);
                    return method.getName().equals("unsnapped")?watch((VectorBooleanEngine.Backend)out):out;
                }catch(InvocationTargetException e){throw e.getCause();}
                finally{if(sheet)active.decrementAndGet();}
            });
    }
    private static float[] circle(double cx,double cy,double r,int n){
        float[] p=new float[n*2];
        for(int i=0;i<n;i++){double a=Math.PI*2*i/n;p[i*2]=(float)(cx+r*Math.cos(a));p[i*2+1]=(float)(cy+r*Math.sin(a));}
        return p;
    }
    /** Slot {@code heavySlot} holds {@code heavyDots} dots of 100 points, the other seven hold 20. */
    private static ArrayList<ArrayList<float[]>> run(int heavySlot,int heavyDots,boolean sequential,double[][] area){
        active.set(0);peak=0;heavySeen=heavyShared=false;
        ParallelGeometry.forceSequential=sequential;
        try{
            VectorBooleanEngine.Session s=new VectorBooleanEngine.Session(watch(new JtsVectorBooleanBackend()),9,.5f,.5f);
            s.setClip(new ArrayList<>(Arrays.asList(new float[][]{{0,0,150,0,150,150,0,150}})));
            for(int slot=1;slot<9;slot++)for(int i=0,dots=slot==heavySlot?heavyDots:20;i<dots;i++)
                s.add(slot,circle(4+(i%28)*5,4+(i/28)*5,2,100));
            return s.finishConditionedAll(150,150,.1f,.1f,.1f,.1f,area);
        }finally{ParallelGeometry.forceSequential=false;}
    }
    private static void same(int heavySlot,int heavyDots,boolean parallel){
        double[][] a=new double[9][2],b=new double[9][2];
        ArrayList<ArrayList<float[]>> laned=run(heavySlot,heavyDots,false,a);
        int lanedPeak=peak;boolean seen=heavySeen,shared=heavyShared;
        ArrayList<ArrayList<float[]>> plain=run(heavySlot,heavyDots,true,b);
        check(peak==1,"sequential reference overlapped");
        check(seen==(heavyDots*100>ParallelGeometry.LIGHT_SHEET_POINTS),"fixture lost its heavy sheet");
        check(!shared,"a heavy sheet shared memory with another sheet");
        check(parallel?lanedPeak==2:lanedPeak==1,"unexpected overlap "+lanedPeak);
        check(Arrays.deepEquals(a,b),"measured areas changed");
        for(int i=0;i<9;i++)check(Arrays.deepEquals(laned.get(i).toArray(),plain.get(i).toArray()),"sheet "+i+" changed");
    }
    public static void main(String[] args){
        check(Runtime.getRuntime().maxMemory()<=512L<<20,"run with -Xmx512m or less");
        final long mb=1L<<20;final int light=ParallelGeometry.LIGHT_SHEET_POINTS;
        if(ParallelGeometry.PARALLELISM<2){System.out.println("SKIP condition lanes: one processor");return;}
        ParallelGeometry.configureMemoryBudget(false,192*mb);
        check(ParallelGeometry.conditionLanes(8,8,8L*15_000)==2,"192 MB light sheets");
        check(ParallelGeometry.conditionLanes(1,8,8L*15_000)==1,"one light sheet needs no lanes");
        check(ParallelGeometry.conditionLanes(7,8,8L*light+8)==1,"heavy average must stay sequential");
        same(5,20,true);    // all light: two at a time
        same(5,500,true);   // one 50,000 point sheet, average under 7,000: alone, then two at a time
        same(5,700,true);
        ParallelGeometry.configureMemoryBudget(false,128*mb);
        check(ParallelGeometry.conditionLanes(8,8,8L*15_000)==1,"small heap stays sequential");
        same(5,500,false);
        System.out.println("PASS condition lanes: heavy sheets run alone, light sheets in pairs, geometry unchanged");
    }
}
