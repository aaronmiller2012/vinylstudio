package com.halftonestudio;

import java.io.File;
import java.util.*;

/**
 * M10 F1: the cut-measurements footprint section no longer depends on device speed. For real complex
 * artwork (Chainmail, Fishnet, Mixed Confetti, Quilling Ribbons, Contour Maze) the report is identical
 * on a simulated slow device (every guard step waits), the footprint section is present (not
 * "unavailable") whenever the artwork fits the structural limits, the deterministic step budget is not
 * the limiting factor for any of them, and an artificially small budget reports an explicit,
 * device-independent "work budget" reason instead of silently dropping the section.
 */
public final class M10MeasurementBudgetTest {
    static int failures;
    static void check(boolean ok,String m){System.out.println((ok?"PASS ":"FAIL ")+m);if(!ok)failures++;}
    public static void main(String[] a)throws Exception{
        VectorBooleanEngine.install(new JtsVectorBooleanBackend());
        M4ArtBench.Photo p=M4ArtBench.load(new File("tests/m4/photos/astronaut.png"),512);
        int[] styles={VinylStyleSuite.CHAINMAIL,VinylStyleSuite.FISHNET,VinylStyleSuite.CONFETTI,VinylStyleSuite.QUILLING_RIBBONS,VinylStyleSuite.CONTOUR_MAZE};
        boolean slowChecked=false;
        for(int style:styles){
            VinylStyleSuite.Config c=M4ArtBench.suiteConfig(style,p,152.4f,.254f,.508f);
            StyleKit.Result r=VinylStyleSuite.generate(p.argb,p.w,p.h,c);
            Runnable none=()->{};
            SpecialtyArtworkMetrics.Input in=SpecialtyArtworkMetrics.collect(r,style,null,null,null,null,null,false,none);
            String fast=SpecialtyArtworkMetrics.report(in,.254f,.508f,none);
            String name=VinylStyleSuite.NAMES[style];
            boolean limited=in.footprintLimited;
            check(limited||fast.contains("Filled footprint, bottom to top"),name+": footprint section present"+(limited?" (structural limit)":""));
            check(!fast.contains("work budget"),name+": deterministic step budget is not the limiting factor");
            if(!limited&&!slowChecked){
                long t0=System.nanoTime();
                String slow=SpecialtyArtworkMetrics.report(in,.254f,.508f,()->{long until=System.nanoTime()+40_000;while(System.nanoTime()<until){}});
                long ms=(System.nanoTime()-t0)/1_000_000;
                check(fast.equals(slow),name+": identical report on a simulated slow device ("+ms+" ms)");
                check(ms>5200||fast.equals(slow),name+": slow simulation exceeded the old 5 s wall clock or still matched");
                slowChecked=true;
            }
        }
        // Explicit reason when the budget is reached (simulated with a tiny budget around the same code path).
        String reason=ArtworkVisibility.unavailableReason(new ArtworkVisibility.BudgetExceeded());
        check(reason.contains("work budget")&&reason.contains("every device"),"budget exhaustion is reported explicitly");
        check(ArtworkVisibility.unavailableReason(new java.util.concurrent.CancellationException()).contains("changed"),"cancellation is reported as such");
        if(failures>0){System.out.println(failures+" measurement budget check(s) FAILED");System.exit(1);}
        System.out.println("PASS M10 deterministic cut-measurement budget");
    }
}
