package com.halftonestudio;

import java.util.Locale;

/** Advisory text and the automatic spacing fit for ASCII and Shapes cut-path budgets. The exact
 * accepted contour count of an actual render remains authoritative. Both Spacing sliders use the
 * same 0.005-in increment and 0.400-in maximum. */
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
    /** Slider increment and maximum of the ASCII and Shapes Spacing controls. */
    static final double STEP_IN=.005,MAX_SPACING_IN=.400;
    /** One ASCII layer would exceed {@link #CONTOUR_LIMIT}; no partial layer is kept. */
    static final class Exceeded extends IllegalArgumentException {
        final int layer,contours;
        Exceeded(int layer,int contours,String message){super(message);this.layer=layer;this.contours=contours;}
    }
    /** 582 P1 automatic path-budget allocation: the spacing {@code steps} slider increments
     * above the requested value, on the 0.005-in grid (steps >= 1 is always coarser). */
    static float fitSpacingMm(float requestedMm,int steps){
        if(!Float.isFinite(requestedMm)||requestedMm<=0||steps<1)throw new IllegalArgumentException("Invalid ASCII fit step");
        double grid=Math.floor(requestedMm/25.4/STEP_IN+1e-6);
        return (float)((grid+steps)*STEP_IN*25.4);
    }
    /** Steps available before the 0.400-in slider maximum (0 when already at or above it). */
    static int maxFitSteps(float requestedMm){
        int n=0;while(fitSpacingMm(requestedMm,n+1)<=MAX_SPACING_IN*25.4+1e-4)n++;
        return n;
    }
    /** Smallest step in 1..maxSteps for which {@code fits} holds, assuming coarser spacing
     * never needs more contours: gallop 1, 2, 4… then bisect. Returns -1 when even maxSteps
     * does not fit. Every returned step was itself tested and fit. */
    static int smallestFittingStep(int maxSteps,java.util.function.IntPredicate fits){
        if(maxSteps<1)return -1;
        int fail=0,ok=-1;
        for(int k=1;;k=Math.min(maxSteps,k*2)){
            if(fits.test(k)){ok=k;break;}
            fail=k;if(k==maxSteps)return -1;
        }
        while(ok-fail>1){int mid=(fail+ok)>>>1;if(fits.test(mid))ok=mid;else fail=mid;}
        return ok;
    }
    /** Status note for a render whose screen spacing was raised; null when none was. */
    static String fittedSummary(VinylEngine.Result r,int onlyLayer){
        if(r==null||r.budgetFitSpacingMm==null)return null;
        StringBuilder b=null;
        for(int i=0;i<r.budgetFitSpacingMm.length&&i<r.settings.layers.size();i++){
            if(!(r.budgetFitSpacingMm[i]>0)||(onlyLayer>=0&&i!=onlyLayer))continue;
            float saved=Math.max(.5f,r.settings.layers.get(i).spacing);
            b=b==null?new StringBuilder(r.settings.pattern==VinylEngine.ASCII
                    ?String.format(Locale.US,"ASCII spacing raised to fit the %,d-path cut budget:",CONTOUR_LIMIT)
                    :"Spacing raised to fit the Cricut 5,000-shape limit:"):b.append(',');
            b.append(String.format(Locale.US," L%d %.3f in (saved %.3f in)",i+1,r.budgetFitSpacingMm[i]/25.4,saved/25.4));
        }
        return b==null?null:b.toString();
    }
    static String unreachable(int layer,float requestedMm){
        return String.format(Locale.US,
            "ASCII layer %d exceeds the %,d-path cut budget even at the %.3f in maximum spacing (saved %.3f in). Reduce artwork dimensions or choose a less dense style. No partial sheet was returned.",
            layer,CONTOUR_LIMIT,MAX_SPACING_IN,requestedMm/25.4);
    }
    static String unreachableShapes(int layer,float requestedMm){
        return String.format(Locale.US,
            "Layer %d exceeds the Cricut 5,000-shape SVG limit even at the %.3f in maximum spacing (saved %.3f in). Reduce artwork dimensions or choose a less dense style. No partial sheet was returned.",
            layer,MAX_SPACING_IN,requestedMm/25.4);
    }
    static String message(int layer,int contours,float width,float height,float margin,float spacing){
        double suggestion=suggestedIn(width,height,margin,spacing);
        return String.format(Locale.US,
            "ASCII layer %d exceeds the cut path budget (%d contours; limit %d). Increase Spacing from %.3f in to about %.3f in and render again. This is a starting estimate, not a guaranteed fit.%s No partial sheet was returned.",
            layer,contours,CONTOUR_LIMIT,spacing/25.4,suggestion,
            suggestion>.400001?" The estimate exceeds the current slider range; reduce artwork dimensions or choose a less dense style.":"");
    }
}
