package com.halftonestudio;

/** Largest upright square that keeps neighboring rotated screen cells separated. */
final class AsciiScreenFootprint {
    private AsciiScreenFootprint() {}
    static float size(float spacing,float gap,float scale,double cosine,double sine){
        if(!Float.isFinite(spacing)||!Float.isFinite(gap)||!Float.isFinite(scale)||
                !Double.isFinite(cosine)||!Double.isFinite(sine)||spacing<=0||gap<0||gap>=spacing||scale<=0||scale>1)return 0;
        double a=spacing*Math.max(Math.abs(cosine),Math.abs(sine));
        double b=spacing*Math.min(Math.abs(cosine),Math.abs(sine));
        // Nearest neighbor boxes: separation is hypot(max(a-f,0),max(b-f,0)).
        double diff=a-b;
        double limit=gap<=diff?a-gap:(a+b-Math.sqrt(Math.max(0,2.0*gap*gap-diff*diff)))*.5;
        // Diagonal and more distant lattice neighbors have at least one axis
        // displacement >= spacing. This bound covers them too.
        return (float)(Math.max(0,Math.min(spacing-gap,limit))*scale);
    }
}
