package com.halftonestudio;

import java.io.File;

/** 573 stabilization, defect S1 (was 572 open item E1).
 *
 * <p>Stained Glass exports were refused with "Layer N has a self-intersecting cut contour" for
 * ordinary photographs, uncropped as well as circle-cropped or Snipped (host: chelsea uncropped 18
 * bowtie panes, coffee 11). Cause: StainedGlassEngine simplified each pane isocontour with
 * StyleKit.removeCollinear, which tests every vertex against its ORIGINAL neighbours, so small simple
 * 20–30-point panes collapsed into crossing 4–6-point quads. Fix: removeCollinearKeepingSimple keeps
 * the unsimplified contour whenever simplification would introduce a self-intersection.
 *
 * <p>This test runs the shipped suite path (VinylStyleSuite.generate → SuiteCutStage.prepare →
 * StyleCutGeometryPreflight.inspect, the export source inspection) for real photographs and masks. */
public final class S573StainedGlassSimplePaneTest {
    static final int[] PALETTE={0xfff2dfb8,0xff161616,0xffc0392b,0xff2e86c1,0xff27ae60,0xfff1c40f,0xff8e44ad,0xffe67e22,0xff7f8c8d};
    public static void main(String[] a) throws Exception {
        File photos=new File(a[0]);
        helperContract();
        int cases=0,panes=0;
        String[] names={"chelsea.png","coffee.png","horse.png","astronaut.png"};
        float[] widths={152.4f,279.4f};
        for(String name:names)for(int mask:new int[]{0,1,2,3})for(float width:widths){
            int[] d=new int[2];int[] px=ExportQualificationMatrix.photo(photos,name,false,d);
            VinylStyleSuite.Config cfg=new VinylStyleSuite.Config();
            cfg.style=VinylStyleSuite.GLASS;cfg.widthMm=width;cfg.detail=55;cfg.minimumMm=ExportQualificationMatrix.MIN_CUT;
            cfg.draft=false;cfg.weightMm=.8f;cfg.variant=0;
            cfg.gapMm=VinylStyleSuite.generationGapMm(ExportQualificationMatrix.BRIDGE,ExportQualificationMatrix.MIN_CUT);
            cfg.colorCount=3;cfg.palette=NewStyleColorSlots.fixedPalette(cfg.style,0,3,PALETTE);
            cfg.allowed=ExportQualificationMatrix.mask(mask,d[0],d[1]);
            StyleKit.Result r=VinylStyleSuite.generate(px,d[0],d[1],cfg);
            check(r.layers.size()>=2,name+" mask "+mask+": lead plus glass layers");
            StyleKit.Result cut=SuiteCutStage.prepare(r,cfg.style,ExportQualificationMatrix.MIN_CUT,ExportQualificationMatrix.BRIDGE).cut;
            for(StyleKit.Result res:new StyleKit.Result[]{r,cut})
                for(int li=0;li<res.layers.size();li++)for(float[] loop:res.layers.get(li).loops){
                    check(StyleKit.selfIntersections(loop,1)==0,name+" mask "+mask+" "+width+" mm: self-intersecting pane in layer "+(li+1));
                    panes++;
                }
            // The export's source inspection must not refuse the artwork.
            StyleCutGeometryPreflight.inspect(cut,Math.max(.2f,ExportQualificationMatrix.MIN_CUT),
                StyleCutGeometryPreflight.exportGapMm(ExportQualificationMatrix.BRIDGE,ExportQualificationMatrix.MIN_CUT),500);
            cases++;
        }
        System.out.println("PASS S573 Stained Glass simple panes: "+cases+" cases, "+panes+" contours, 0 self-intersections");
    }
    /** The helper never makes a simple contour non-simple and still simplifies where it is safe. */
    static void helperContract(){
        // Ordinary simplification still happens.
        float[] square=new float[]{0,0,1,0,2,0,3,0,3,1,3,2,3,3,2,3,1,3,0,3,0,2,0,1};
        float[] s=StyleKit.removeCollinearKeepingSimple(square,.01f);
        check(s.length==8&&StyleKit.selfIntersections(s,1)==0,"collinear vertices of a square are removed");
        // Zig-zag sliver: plain removeCollinear crosses itself here; the guarded version must not.
        float[] zig=new float[]{0,0,4,0,4,.05f,3,.1f,2,.05f,1,.1f,0,.05f};
        check(StyleKit.selfIntersections(zig,1)==0,"fixture is simple");
        float[] z=StyleKit.removeCollinearKeepingSimple(zig,.2f);
        check(StyleKit.selfIntersections(z,1)==0,"guarded simplification stays simple");
    }
    static void check(boolean ok,String m){if(!ok)throw new AssertionError(m);}
}
