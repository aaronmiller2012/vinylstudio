# ASCII screen tonal correction (581 development)

Observed defects: the previous selector estimated glyph fill with a thin minimum-width stroke and rewarded diversity strongly enough to swamp tonal accuracy. The renderer then silently skipped all further accepted shapes after its per-sheet contour cap. A minimum cut width is a lower bound, not the desired thickness of every letter.

The new selector constructs reusable physical glyph candidates at several legal stroke widths, scales the actual filled area toward the requested footprint coverage, and uses bounded edge and diversity tie-breaks. Dense punctuation may fill the darkest cells when letterforms cannot supply the requested area. CMYK/spot separation, layer order, screen centers and existing Snip/boundary checks are unchanged. Zero-coverage cells reset residual; contour-limit exhaustion throws rather than returning an incomplete sheet. Increasing spacing remains necessary when an image cannot fit the path budget.

Host qualification: 13,103 new checks, RC63/RC64 ASCII tests, Fix8 cut tuning, and Shapes area/determinism passed. Only the intentionally changed ASCII frozen signature was updated; Round and Line signatures are unchanged.

One private screenshot-derived A/B fixture (not committed) used 11-inch artwork, 4.2 mm spacing, .254 mm minimum, .88 shape scale, and .35 mm bridge. Smoothed luminance correlation 0.784 -> 0.985 (interior, scale-dependent); source-dark region mean luminance 187.9 -> 137.1 on a 0–255 scale. The original three sheets reached 4,986 contours each; the revised sheet counts were 4,559 / 3,704 / 4,621 / 4,300. This is a host raster comparison, not device timing or physical cutting qualification. Exact user project settings were unavailable.

The original image and derived image previews are intentionally excluded from the public repository.

## Follow-up: screen-angle-aware physical clearance

The old upright bounding square used the worst-case diagonal projection regardless of screen angle. It could also undershoot the requested gap when shape scale approached 100%. The new footprint computes the allowable square from the nearest lattice neighbor's axis displacements and requested Euclidean clearance; a spacing-minus-gap cap also covers diagonal and farther neighbors. The resulting footprint is computed once per layer.

Local tests: 200,006 randomized and boundary-case geometry assertions, 13,103 existing ASCII tone and complete-sheet checks, and the complete Shapes area gate. Round/Line geometry hashes retained; ASCII signature intentionally updated.

Using the same private portrait fixture at 11 inches, 4.2 mm spacing, 0.254 mm minimum, 0.88 shape scale and 0.35 mm gap, a fresh comparison (800-pixel raster, Gaussian blur radius 5 px, 20 px interior crop, Rec.709 luminance) gives correlation 0.789 original / 0.981 prior correction / 0.991 angle-aware. Mean absolute luminance error 94.89 / 73.35 / 59.97 on 0–255 scale. Final contours Y/C/M/K = 4700/3864/4741/4239; all within the existing per-sheet budget. Some layers use more paths than the preceding revision; this is an area/detail improvement, not a blanket contour reduction. Different screen angles now permit different maximum glyph areas; broad palette validation and physical cuts remain pending.

Private photographs and previews are not included in this commit.

## Follow-up: bounded preference for fewer cut contours

A glyph's exact filled area remains the primary score. Add only 0.0005 per extra contour (maximum 0.0015), allowing the selector to prefer easier-to-weed geometry at almost equal tonal coverage. Higher tested weights (0.002, 0.006, 0.018) removed nearly all enclosed characters; rejected in favor of maintaining ASCII variety. The full catalog, minimum stroke, footprint, and path-budget checks are unchanged.

Local A/B: 4 synthetic images (neutral ramp, chromatic gradient, portrait-like features, alpha-cutout portrait) plus one private photograph, each at 4, 8, and 11 inches. Settings: 0.254 mm minimum, 0.35 mm gap, 0.88 scale, 2 mm margin, 1.10 master contrast, CMYK portrait defaults, spacing max(2.6 mm, width/55). 15 complete pairs. Both versions generate 123780 glyphs. Contours 150298 -> 134159 (-10.7%); holes 26518 -> 10379 (-60.9%, signed-ring orientation relative to largest ring); vertices 6181070 -> 6341362 (+2.6%); cut length 1287933.275 -> 1274701.885 mm (-1.0%). Maximum per-render relative total filled-area change 0.000506%. Smoothed before/after image correlation >= 0.99828, maximum mean RGB channel difference 1.20/255 (500-pixel raster, Gaussian radius 3). This demonstrates comparable low-frequency tone, not a new source-photo accuracy metric or a physical-cut guarantee.

New deterministic selector regression: 8100 samples, 8113 assertions, 1163 -> 567 additional contours, unchanged observed symbol counts in all nine footprint/minimum combinations. Existing Shapes area gate, ASCII tone/clearance tests, RC63 and RC64 density/shape tests pass. Round/Line digests unchanged; only ASCII digest updated. No private photograph committed. Full Android and GitHub qualification pending.

## Follow-up: explicit minimum-width feasibility

An ASCII screen with a footprint below the material minimum previously returned no glyphs even where the photo needed visible coverage. For nontrivial sampled coverage, reject this impossible configuration and report the affected physical layer and a spacing recommendation rounded up to the 0.005-inch control increment. The recommendation solves the same angle-aware footprint function rather than using an unrelated constant. Increasing Shape Size or choosing physically appropriate material settings are alternatives, including when the recommended spacing exceeds the existing slider range. No stored settings are silently changed. Transparent or zero-coverage samples remain blank.

This is the minimum spacing for a punctuation mark, not a promise that complex letters fit or that the complete SVG meets its path-count limit. Dynamic slider limits and actual physical cuts are separate tasks.

Local qualification: 20,004 new assertions covering 5,000 randomized settings, minimum-width threshold, rounded recommendation, impossible dark render, transparent source and valid SVG. Full Shapes area gate passed, including 13,103 ASCII tone, 200,006 clearance, and 8,113 weedability assertions. Existing Round, Line and revised ASCII frozen signatures all remain unchanged. Full GitHub/Android qualification pending.
