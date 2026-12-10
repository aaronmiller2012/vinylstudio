package com.halftonestudio;

import java.io.File;
import java.util.Locale;

/**
 * Build 586: Spiral ribbons keep the export's same-sheet gap between turns.
 *
 * 585: the app generated Spiral with a 0.45 mm turn gap (export inspection: 0.508 mm) and measured
 * the gap radially although adjacent turns are oblique (cut-to-cut = pitch x cos phi). Device census
 * at 8 in: 5,689 width/gap findings, sheet never qualified. Production engine with the app's options
 * (SpiralPortraitRibbon.turnGapMm, 0.45 mm minimum ribbon, 5 mm inset) at 512 px, through the final
 * SVG sheet inspection: every sheet is qualified (no finding) across photos, sizes and detail.
 */
public final class SpiralGap586Test {
    public static void main(String[] a) throws Exception {
        File photos=new File(a.length>0?a[0]:"tests/m4/photos");
        if(SpiralPortraitRibbon.turnGapMm(1.2f,.254f)<1.2f)throw new AssertionError("a wider bridge setting must widen the turn gap");
        int sheets=0;float gap=0;
        // 0.5 mm: app default bridge; 0.508 mm (0.02 in): the tablet census setting.
        for(float bridge:new float[]{.5f,.508f})
        for(String photo:new String[]{"astronaut.png","coffee.png"})for(float in:new float[]{4,8,11})for(int detail:new int[]{1,65,100}){
            gap=SpiralPortraitRibbon.turnGapMm(bridge,.254f);float export=StyleCutGeometryPreflight.exportGapMm(bridge,.254f);
            if(gap<export)throw new AssertionError("turn gap "+gap+" below the export gap "+export);
            int[] d=new int[2];int[] px=StainedGlass586Test.load(new File(photos,photo),512,d);
            SpiralPortraitRibbon.Options o=new SpiralPortraitRibbon.Options();
            o.detail=detail;o.widthMm=in*25.4f;o.minCutMm=.45f;o.minGapMm=gap;o.insetMm=5f;
            SpiralPortraitRibbon.Result r=SpiralPortraitRibbon.generate(px,d[0],d[1],o);
            FinalCutSheetSafety.Report rep=FinalCutSheetSafety.inspect("spiral",r.svg(),.254f,export);
            if(rep.critical+rep.narrow+rep.unverified>0)
                throw new AssertionError(String.format(Locale.US,"%s %.0f in detail %d: %d contacts, %d width/gap, %d unverified (%s)",
                    photo,in,detail,rep.critical,rep.narrow,rep.unverified,rep.detail));
            sheets++;
        }
        System.out.println("PASS SpiralGap586Test: "+sheets+" spiral sheets (bridge 0.5 and 0.508 mm), no export findings");
    }
}
