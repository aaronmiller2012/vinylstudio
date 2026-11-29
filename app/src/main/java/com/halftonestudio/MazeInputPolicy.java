package com.halftonestudio;

/** Input contract for the photographic maze styles (build 570).
 *
 * <p>Root cause of the historic "Maze needs a rectangular/opaque crop" refusal (567–569): the editor
 * turned the default 5 mm no-cut inset and every pixel with alpha &lt; 128 into "not allowed" pixels,
 * and the maze engine refused ANY not-allowed pixel because it could only generate a rectangular
 * puzzle and clipping would cut through passages. A freshly captured, uncropped photo therefore failed
 * because of the inset alone. 568 removed the inset for mazes and 569 ignored alpha, but circle crops
 * and Snips were still refused by design.
 *
 * <p>Since 570 the engines generate the maze INSIDE the artwork domain, so the domain is the ordinary
 * one: crop ∧ Snip ∧ alpha ≥ 128. Transparent pixels are not artwork (never black or white tone).
 * The no-cut inset remains a material/layout setting that mazes ignore, so the entrance and exit
 * reach the artwork edge; outside material spacing is unaffected. Saved settings are never mutated.
 */
final class MazeInputPolicy {
    private MazeInputPolicy(){}
    static float effectiveInsetMm(boolean portraitMaze,float savedInsetMm){
        return portraitMaze?0f:savedInsetMm;
    }
    /** Pixel eligibility for the artwork domain: identical for every style (alpha ≥ 128 is artwork). */
    static boolean allowsPixel(boolean portraitMaze,int argb){
        return (argb>>>24)>=128;
    }
    /** M10: a saved manual maze endpoint coordinate (normalised 0..1), or NaN = automatic placement
     *  for absent, malformed, non-finite or out-of-range values. */
    static double endpointCoordinate(double v){return Double.isFinite(v)&&v>=0&&v<=1?v:Double.NaN;}
}
