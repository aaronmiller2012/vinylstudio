package com.halftonestudio;

/** Image-aware initial settings, applied once when choosing a style, not at every redraw.
 * All units returned for cut geometry are millimeters. This never changes colors,
 * masks, registration positions, layer count, or the selected material's minimum.
 */
final class PhotoStyleDefaults {
    static final class Initial {
        final int detail;
        final float weightMm,leadMm;
        Initial(int d,float weight,float lead){detail=d;weightMm=weight;leadMm=lead;}
    }
    private PhotoStyleDefaults(){}
    private static float clamp(float n,float low,float high){return Math.max(low,Math.min(high,n));}
    static Initial forNewStyle(int style,AutoPhotoTuner.Stats stats,float minCutMm,float artWidthMm){
        if(style<0||style>=VinylStyleSuite.NAMES.length)throw new IllegalArgumentException("Style ID");
        final float min=Math.max(VinylEngine.MINIMUM_CUT_WIDTH_MM,
            Float.isFinite(minCutMm)?minCutMm:VinylEngine.MINIMUM_CUT_WIDTH_MM);
        final float complexity=stats==null?.40f:clamp(.56f*stats.edge+.44f*stats.contrast,0f,1f);
        final float width=Math.max(25f,Float.isFinite(artWidthMm)?artWidthMm:152.4f);
        // 592: every style opens at full Detail; most engines bound pieces and minimum sizes themselves.
        final int detail=tracedLines(style)?cleanDetail(width*VinylEngine.MINIMUM_CUT_WIDTH_MM/min):100;
        float weight=VinylStyleSuite.isOrganicFlow(style)?1f:
            Math.max(min,clamp(.70f+.13f*complexity,.62f,1.1f));
        float lead=Math.max(.6f,Math.max(min*1.15f,1.05f));
        return new Initial(detail,weight,lead);
    }
    /** Styles that trace photo-following lines at a pitch set by Detail alone. */
    private static boolean tracedLines(int style){
        return style==VinylStyleSuite.MARQUETRY||style==VinylStyleSuite.FINGERPRINT||style==VinylStyleSuite.REDUCTION_WOODCUT||
            style==VinylStyleSuite.WOVEN_RIBBON||style==VinylStyleSuite.WOODGRAIN||style==VinylStyleSuite.TORN_COLLAGE;
    }
    /** The most Detail whose lines still cut at this size: 100 from 8 in, 60 at 6 in, 30 at 4 in (measured
     * with the export inspection on portraits; above it their necks drop below the cutter minimum). */
    static int cleanDetail(float widthMm){
        float d=widthMm>152.4f?60f+(widthMm-152.4f)*.79f:60f-(152.4f-widthMm)*.6f;
        return Math.round(clamp(d,10f,100f));
    }
}
