package com.halftonestudio;

/**
 * Build 584 tessellation portrait-detail settings. Each technique was evaluated in isolation
 * on the private portrait fixture (A sampling, B feature preservation, C pitch/budget,
 * D tone mapping, E geometry loss) against the 583 baseline; see
 * docs/TESSELLATION_PORTRAIT_DETAIL_584.md. Package-private and deterministic: the values are
 * the shipped choices; the host experiment harness may vary them, the app never does.
 */
final class TessellationTuning {
    private TessellationTuning(){}
    // E: remove consecutive duplicate vertices (Triangular Ribbon Weave apex bands were
    // degenerate, so every apex tile failed the inset and exposed the base).
    static boolean dedupeVertices=false;
    // C: count only subject cells against the cell budget for every layout (reference
    // layouts already did); scale the tiles-across target with physical size.
    static boolean subjectBudget=false;
    static float sizeExponent=0f;
    // A: photo sampling. grid = samples per axis (583: 7); adaptiveGrid raises it with tile
    // size in source pixels up to maxGrid; interiorFallback re-samples tiny/concave tiles on a
    // finer grid before falling back to the vertex average.
    static int grid=7;
    static boolean adaptiveGrid=false;
    static int maxGrid=15;
    static boolean interiorFallback=false;
    // B: feature-preserving tile color: for tiles whose samples split into two clearly
    // different tones, use the larger tone cluster instead of the blurred mean.
    static boolean clusterEdges=false;
    static float clusterSplit=.18f;
    // D: tone mapping (583: strength per family, clamp 0.085 in CIELAB L 0..1).
    static float toneStrengthScale=1f;
    static float toneClamp=.085f;
}
