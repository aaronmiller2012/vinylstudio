package com.halftonestudio;

/** Bounded, symmetric transition weighting for neighboring CIE Lab targets. */
final class PrismaticRibbonContinuity {
    private PrismaticRibbonContinuity() {}

    static float scale(float[] a,float[] b,float feature) {
        // A missing neighbor is a Snip/lane boundary, not a photo edge.
        if(a==null||b==null||feature<=0f)return 1f;
        float dl=a[0]-b[0],da=a[1]-b[1],db=a[2]-b[2];
        float contrast=dl*dl+.5f*(da*da+db*db);
        // Small fluctuations favor continuous ribbons. Strong coherent color
        // changes relax the penalty, but never remove it completely.
        float edge=Math.max(0f,Math.min(1f,(contrast-36f)/864f));
        return 1f+Math.min(1f,feature)*(.30f-.75f*edge);
    }
}
