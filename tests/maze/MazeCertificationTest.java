package com.halftonestudio;

import java.io.File;

/**
 * M10: maze retries are ranked by a COMPLETE classified inspection, and the outcome is explicit.
 *  - ranking: complete beats incomplete; fewer contacts/crossings beats more; then fewer findings —
 *    including candidates whose counts exceed the 570 cap of 64 (64 vs 900 must not tie);
 *  - every final maze carries its certification; drafts carry none; the summary states the outcome;
 *  - a real final render on a photo is certified clean.
 */
public final class MazeCertificationTest {
    static int failures;
    static void check(boolean ok,String m){System.out.println((ok?"PASS ":"FAIL ")+m);if(!ok)failures++;}
    public static void main(String[] a)throws Exception{
        PortraitMazeSuiteAdapter.Certification c64=new PortraitMazeSuiteAdapter.Certification(0,0,64,true);
        PortraitMazeSuiteAdapter.Certification c900=new PortraitMazeSuiteAdapter.Certification(1,0,900,true);
        PortraitMazeSuiteAdapter.Certification crit=new PortraitMazeSuiteAdapter.Certification(1,3,10,true);
        PortraitMazeSuiteAdapter.Certification inc=new PortraitMazeSuiteAdapter.Certification(2,0,0,false);
        PortraitMazeSuiteAdapter.Certification clean=new PortraitMazeSuiteAdapter.Certification(2,0,0,true);
        check(c64.betterThan(c900)&&!c900.betterThan(c64),"64 findings rank ahead of 900 (570's 64-capped lists tied them)");
        check(c900.betterThan(crit),"no contacts beats 3 contacts even with more narrow findings");
        check(c900.betterThan(inc)&&!inc.betterThan(c900),"a complete inspection beats an incomplete one");
        check(clean.clean()&&!inc.clean()&&!c64.clean(),"only a complete zero-finding inspection is clean");
        check(inc.describe().contains("incomplete")&&c64.describe().startsWith("Not cut-certified")&&clean.describe().startsWith("Cut-certified"),"outcome text is explicit");
        int[] d=new int[2];int[] px=MazeRender.load(new File(a[0],"astronaut.png"),320,d);
        for(int style=VinylStyleSuite.PORTRAIT_MAZE;style<=VinylStyleSuite.MULTILAYER_MAZE;style++){
            VinylStyleSuite.Config c=new VinylStyleSuite.Config();c.style=style;c.widthMm=152.4f;c.detail=80;c.colorCount=2;c.minimumMm=.254f;
            c.gapMm=VinylStyleSuite.generationGapMm(.5f,.254f);c.weightMm=.8f;c.variant=2;
            c.palette=NewStyleColorSlots.fixedPalette(style,0,2,new int[]{0xfff2dfb8,0xff161616,0,0,0,0,0,0,0});
            StyleKit.Result r=VinylStyleSuite.generate(px,d[0],d[1],c);
            check(r.maze.certification!=null&&r.maze.certification.clean(),VinylStyleSuite.NAMES[style]+": final render certified clean");
            check(r.summary.contains("Cut-certified"),VinylStyleSuite.NAMES[style]+": summary states the certification");
            c.draft=true;StyleKit.Result dr=VinylStyleSuite.generate(px,d[0],d[1],c);
            check(dr.maze.certification==null,VinylStyleSuite.NAMES[style]+": draft carries no certification");
        }
        if(failures>0){System.out.println(failures+" maze certification check(s) FAILED");System.exit(1);}
        System.out.println("PASS M10 maze certification ranking and status");
    }
}
