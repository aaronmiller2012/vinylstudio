package com.halftonestudio;

/**
 * Build 584 tessellation portrait-detail policy. Each technique was evaluated in isolation on
 * the private portrait fixture against the byte-identical 583 baseline (15 priority patterns x
 * 4/8/11 in x app/max Detail); see docs/TESSELLATION_PORTRAIT_DETAIL_584.md. Promoted:
 *  E  repeated-vertex removal (Triangular Ribbon Weave apex bands were degenerate and were all
 *     inset-rejected, exposing the base: 566 rejects -> 0 at 8 in);
 *  C  subject-only cell budget for every layout, a density boost for the classic layouts
 *     where it measurably helps (583 had ~31 tiles across at max Detail), size-aware pitch, and
 *     a smallest-tile floor so that no tile family of a tessellation is inset away;
 *  B  two-tone sampling: a tile straddling a strong photo edge takes its larger side's color.
 * Rejected (no measurable benefit or worse): adaptive supersampling, the fine interior
 * fallback grid, and stronger tone normalization (more same-swatch clumping, lower SSIM).
 * Constants only: the application has no runtime switches for these.
 */
final class TessellationTuning {
    private TessellationTuning(){}
    static final boolean DEDUPE_VERTICES=true;
    static final boolean SUBJECT_BUDGET=true;
    /** Tiles-across multiplier exponent of (width / 8 in), never below 1 (never coarser). */
    static final float SIZE_EXPONENT=.5f;
    /** Fraction of the reference-layout density boost (1 + .9 Detail) given to classic layouts. */
    static final float LEGACY_DENSITY=1f;
    /** 592: every classic layout gets the full density; {@link #EDGE_SPLIT} recovers the features that
     * 584 lost to grout in Hexagon, Trihexagonal and the other layouts with small secondary tiles. */
    static boolean classicDensityBoost(int pattern){return true;}
    /** Lightness step (0..1) inside one tile from which it is cut in two along the photo edge. */
    static final float EDGE_SPLIT=.13f;
    /** Half-width (mm) the smallest tile of a pattern must keep after the weed-gap inset. */
    static final float FEATURE_HALF_WIDTH_MM=.45f;
    /** A tile (or silhouette-clipped piece) whose cut area would be under this many mm2 after
     * the weed-gap inset is left to the solid base: dust-sized vinyl cannot be weeded or placed. */
    static final float WEED_AREA_MM2=1.0f;
    static final boolean CLUSTER_EDGES=true;
    /** Luminance spread (0..1) above which a tile's samples are split into two tones. */
    static final float CLUSTER_SPLIT=.18f;
}
