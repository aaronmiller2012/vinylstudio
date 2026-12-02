package com.halftonestudio;

/** Largest upright square that keeps neighboring rotated screen cells separated. */
final class AsciiScreenFootprint {
    private AsciiScreenFootprint() {}
    /** Smallest spacing at which a legal minimum-width punctuation mark fits.
     * This is a geometry floor, not a guarantee of a complete sheet or a letterform. */
    static float minimumSpacing(float minimum,float gap,float scale,double cosine,double sine){
        if(!Float.isFinite(minimum)||minimum<=0||!Float.isFinite(gap)||gap<0||
                !Float.isFinite(scale)||scale<=0||scale>1||!Double.isFinite(cosine)||!Double.isFinite(sine)||
                Math.abs(Math.hypot(cosine,sine)-1)>1e-6)
            throw new IllegalArgumentException("Invalid ASCII cut geometry");
        float low=0,high=(float)(2.0*(minimum/(double)scale+gap));
        if(!Float.isFinite(high))throw new IllegalArgumentException("ASCII spacing is unrepresentable");
        for(int i=0;i<40;i++){
            float mid=low+(high-low)*.5f;
            if(mid==low||mid==high)break;
            if(size(mid,gap,scale,cosine,sine)>=minimum)high=mid;else low=mid;
        }
        return high;
    }
    /** Round UP to the spacing control's 0.005-inch increment. */
    static double suggestedSpacingIn(float minimum,float gap,float scale,double cosine,double sine){
        double inches=minimumSpacing(minimum,gap,scale,cosine,sine)/25.4;
        return Math.max(.065,Math.ceil(inches/.005)*.005);
    }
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
