package com.halftonestudio;

/** Independent fish-scale shingle style. All legacy modes remain unchanged. */
public final class FishScaleMosaicEngine {
    private FishScaleMosaicEngine() { }
    public static LayeredCellPortraitEngine.Result generate(
            int[] pixels,int width,int height,LayeredCellPortraitEngine.Options settings){
        if(settings==null)throw new IllegalArgumentException("Fish scale options required");
        LayeredCellPortraitEngine.Options o=settings.copy();
        o.fishScales=true;o.bottleCaps=false;o.offsetRows=false;
        while(o.columns>4){
            float pitch=width/(float)o.columns;
            int rows=(int)Math.ceil(height/(pitch*.69f))+3;
            if((long)(o.columns+2)*rows<=LayeredCellPortraitEngine.MAX_DETAIL_CELLS)break;
            o.columns--;
        }
        // 586: a small artwork gets fewer, larger scales instead of a refusal. These are the engine's
        // own cut limits (LayeredCellPortraitEngine.generateFishScales), so a column count that already
        // works is never changed; 585 refused Fish Scales below about 3 in at the default 34 columns.
        while(o.columns>4&&!fits(o.widthMm/o.columns,o.gapMm,o.minFeatureMm))o.columns--;
        return LayeredCellPortraitEngine.generate(pixels,width,height,o);
    }
    /** Mirrors generateFishScales: narrow side, row height and scallop wave room, all in mm, plus the
     *  usable scale width after fishScaleShape's 1.75 x gap side clearance on both sides (without it
     *  every scale is empty and the engine reports "No fish scales inside the Snip"). */
    static boolean fits(float pitchMm,float gapMm,float minFeatureMm){
        float row=pitchMm*.69f;
        return pitchMm-gapMm>=minFeatureMm*2.5f&&pitchMm-3.5f*gapMm>=minFeatureMm*2.5f&&row-gapMm>=minFeatureMm*1.8f
            &&Math.min(row*.76f,row-gapMm-minFeatureMm*1.10f)>row*.12f;
    }
}
