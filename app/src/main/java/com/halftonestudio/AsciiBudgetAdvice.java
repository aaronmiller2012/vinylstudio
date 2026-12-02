package com.halftonestudio;

import java.util.Locale;

/** Advisory only: the exact accepted-contour count remains authoritative. */
final class AsciiBudgetAdvice {
    static final int CONTOUR_LIMIT=4986;
    private AsciiBudgetAdvice(){}
    /** Starting estimate using two contours per cell and a coarser current screen.
     * Sparse images may need less spacing; complex glyphs may need more. */
    static double suggestedIn(float width,float height,float margin,float spacing){
        if(!Float.isFinite(width)||!Float.isFinite(height)||!Float.isFinite(margin)||
                !Float.isFinite(spacing)||width<=0||height<=0||margin<0||spacing<=0)
            throw new IllegalArgumentException("Invalid ASCII budget dimensions");
        double area=Math.max(0,width-2.0*margin)*Math.max(0,height-2.0*margin);
        double mm=Math.max(spacing*1.15,Math.sqrt(2.0*area/CONTOUR_LIMIT));
        return Math.max(.065,Math.ceil(mm/25.4/.005)*.005);
    }
    static String message(int layer,int contours,float width,float height,float margin,float spacing){
        double suggestion=suggestedIn(width,height,margin,spacing);
        return String.format(Locale.US,
            "ASCII layer %d exceeds the cut path budget (%d contours; limit %d). Increase Spacing from %.3f in to about %.3f in and render again. This is a starting estimate, not a guaranteed fit.%s No partial sheet was returned.",
            layer,contours,CONTOUR_LIMIT,spacing/25.4,suggestion,
            suggestion>.400001?" The estimate exceeds the current slider range; reduce artwork dimensions or choose a less dense style.":"");
    }
}
