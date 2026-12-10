package com.halftonestudio;

import java.io.File;
import java.util.*;

/**
 * Build 586: Topographic sheets reach the windowed vector repair.
 *
 * 585 left Topographic inspection-only at 8 in (device census: 8 "vinyl neck or same-sheet gap"
 * findings on L02/L04/L05). Its contour sheets span the artwork, so the raster repair grid (2.5 M
 * cells at 0.039 mm) refuses them, and the bounded windowed vector repair was reserved for organic
 * styles. Production path with the JTS backend the app installs at start-up: generate with the
 * first-selection defaults, SuiteCutStage.prepare, then the export inspection (0.254 mm cut,
 * 0.508 mm export gap) per sheet. Requires zero findings and every sheet's vinyl area within 0.5 %.
 */
public final class TopographicRepair586Test {
    public static void main(String[] a) throws Exception {
        VectorBooleanEngine.install(new JtsVectorBooleanBackend());
        File photos=new File(a.length>0?a[0]:"tests/m4/photos");
        int cleared=0;
        for(String[] c:new String[][]{{"astronaut.png","8"},{"coffee.png","8"},{"chelsea.png","8"},{"astronaut.png","11"}})
            cleared+=check(photos,c[0],Float.parseFloat(c[1]));
        if(cleared==0)throw new AssertionError("no generated finding was repaired: the test no longer exercises the repair");
        if(VinylStyleSuite.windowedRepairEligible(VinylStyleSuite.TRUCHET)||VinylStyleSuite.windowedRepairEligible(VinylStyleSuite.GLASS))
            throw new AssertionError("exact geometric styles must keep their corners");
        System.out.println("PASS TopographicRepair586Test: "+cleared+" generated findings repaired, none left");
    }
    static int check(File photos,String name,float inches) throws Exception {
        float widthMm=inches*25.4f;
        int[] d=new int[2];int[] px=StainedGlass586Test.load(new File(photos,name),850,d);
        int[] sd=new int[2];int[] sample=StainedGlass586Test.load(new File(photos,name),96,sd);
        int style=VinylStyleSuite.TOPOGRAPHIC;
        PhotoStyleDefaults.Initial init=PhotoStyleDefaults.forNewStyle(style,AutoPhotoTuner.analyze(sample,sd[0],sd[1],null,false),.254f,widthMm);
        VinylStyleSuite.Config c=new VinylStyleSuite.Config();
        c.style=style;c.widthMm=widthMm;c.detail=init.detail;c.minimumMm=.254f;c.draft=false;
        c.weightMm=init.weightMm;c.leadMm=init.leadMm;c.gapMm=VinylStyleSuite.generationGapMm(.5f,.254f);
        c.colorCount=Math.min(NewStyleColorSlots.maximumSelectable(style),6);
        c.palette=NewStyleColorSlots.fixedPalette(style,0,c.colorCount,new int[]{0xfff2dfb8,0xff161616,0xffc0392b,0xff2e86c1,0xff27ae60,0xfff1c40f,0xff8e44ad,0xffe67e22,0xff7f8c8d});
        StyleKit.Result r=VinylStyleSuite.generate(px,d[0],d[1],c);
        StyleKit.Result cut=SuiteCutStage.prepare(r,style,.254f,.5f).cut;
        float gap=StyleCutGeometryPreflight.exportGapMm(.5f,.254f);
        int before=0;
        for(int i=0;i<r.layers.size();i++){
            StyleKit.Layer g=r.layers.get(i),k=cut.layers.get(i);
            before+=inspect(r,g).size();
            List<StyleCutGeometryPreflight.Warning> left=inspect(cut,k);
            if(!left.isEmpty()){StyleCutGeometryPreflight.Warning w=left.get(0);
                throw new AssertionError(String.format(Locale.US,"%s %.0f in %s: %d findings left, first %s at %.2f,%.2f mm",name,inches,k.name,left.size(),w.reason,w.xMm,w.yMm));}
            double a0=VinylStyleSuite.evenOddArea(g.loops),a1=VinylStyleSuite.evenOddArea(k.loops);
            if(Math.abs(a1-a0)>.005*a0)throw new AssertionError(String.format(Locale.US,"%s %.0f in %s: vinyl area %.1f -> %.1f mm2",name,inches,k.name,a0,a1));
        }
        System.out.printf(Locale.US,"  %s %.0f in: %d generated findings, 0 after cut preparation%n",name,inches,before);
        return before;
    }
    static List<StyleCutGeometryPreflight.Warning> inspect(StyleKit.Result frame,StyleKit.Layer layer){
        StyleKit.Result one=new StyleKit.Result(frame.widthMm,frame.heightMm);one.layers.add(layer);
        return StyleCutGeometryPreflight.inspect(one,.254f,StyleCutGeometryPreflight.exportGapMm(.5f,.254f),100000);
    }
}
