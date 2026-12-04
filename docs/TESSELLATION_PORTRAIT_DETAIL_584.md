# Tessellation portrait detail (Build 584)

The policy is in `TessellationTuning` (compile-time constants, no runtime switches) and is applied by
`TessellationMotifEngine`. The regression test is `tests/TessellationDetail584Test.java`, run by the
mandatory gate `run-v3-artwork-detail-584-gate.sh`.

## Problem in 583

| Finding | Cause |
|---|---|
| Classic layouts (Square, Kisrhombille, Tetrakis, Floret, Prismatic …) gave ~31 tiles across at max Detail. Faces read as a few blocks. | The reference-layout density boost (1 + 0.9 × Detail) was never applied to the classic layouts. The 2,300-cell budget counted every tile on the canvas, including background tiles that are never cut. |
| Triangular Ribbon Weave showed a visible base. Its apex bands were missing. | `TessellationReferenceLayouts` emitted apex bands with a repeated vertex. The zero-length edge made every apex band fail the weed-gap inset: 566 of 1,105 tiles at 8 in were rejected. |
| Large artwork was no finer than 8 in. | Pitch depended only on Detail, not on physical width. |

## Techniques screened

Each technique was switched on alone against the byte-identical 583 baseline. Before any default was
promoted, 56 of 56 render hashes matched 583 (28 patterns × 4 and 8 in). The screening matrix was 15 priority
patterns × 4, 8 and 11 in × app Detail and max Detail. It used a private portrait fixture that is not in this
repository.

| | Technique | Result | Decision |
|---|---|---|---|
| A | Adaptive supersampling of tile colour | No measurable change | Rejected |
| B | Two-tone tile sampling: a tile straddling a strong photo edge takes its larger side's colour (luminance two-means, split ≥ 0.18) | Small gain on eyes, brows and beard edges | **Promoted** |
| C | Subject-only cell budget, classic-layout density boost, size-aware pitch (× (width / 8 in)^0.5, never coarser), smallest-tile floor | Main gain | **Promoted** |
| D | Stronger tone normalisation and clamp | Lower SSIM, more same-swatch clumping | Rejected (`TessellationToneMapper` is the 583 original) |
| E | Repeated-vertex removal in reference layouts | Triangular Ribbon Weave at 8 in: SSIM 0.352 → 0.411, edge correlation 0.185 → 0.263 | **Promoted** |

The combination B + C + E gave the best screening result: mean SSIM +0.013, edge correlation +0.016,
eye-region SSIM +0.05. It was promoted.

## Manufacturing guards

These were added after the first full-matrix candidate. That candidate raised the sub-1 mm² piece count from
18.7 to 43.1 per case: at 4 in, Kisrhombille triangles turned to dust.

- **Density floor.**
  - A classic layout is never finer than the unit 583 actually rendered (583's own Detail pitch and its budget
    loop, replayed by `legacyUnit583`).
  - The exception is when every tile family still keeps `FEATURE_HALF_WIDTH_MM` (0.45 mm) after the
    worst-case weed-gap inset. `smallestInradiusPerUnit` measures this per pattern.
- **Weedable floor.**
  - A tile, or a silhouette-clipped piece of one, whose cut area would be under `WEED_AREA_MM2` (1 mm²) after
    the inset is not cut. The solid base shows there instead.
  - The contract is that at most 5% of tiles are left to the base. 583's Triangular Ribbon Weave left 48%.
- Budgets are unchanged: 2,300 cells and 4,800 paths per sheet. The Cricut 5,000-shape limit, registration
  marks included, is still enforced at export.
- The 0.254 mm minimum cut width is a software floor, not a guarantee that a material will cut or weed.

## Results

### Synthetic fixture (public test, 8 in, max Detail)

| Layout | 583 tiles | 584 tiles |
|---|---|---|
| Square | 577 | 1,958 |
| Kisrhombille | 1,016 | 1,866 |
| Tetrakis | 1,043 | 1,880 |
| Floret pentagonal | 588 | 1,906 |
| Prismatic pentagonal | 616 | 2,063 |

- Triangular Ribbon Weave: 1,196 bands with a repeated vertex → 0. Inset rejects 644 → 54 (2.9%).
- Square at Detail 50: 524 tiles at 8 in, 724 at 11 in.

### Private portrait matrix (214 cases: 28 patterns, 4 to 11 in, Detail 0 to 100, palettes, surfaces, masks)

| Metric (mean) | 583 | 584 |
|---|---|---|
| SSIM | 0.3734 | 0.3747 |
| Edge correlation | 0.2239 | 0.2329 |
| Eyes ROI SSIM | 0.3109 | 0.3321 |
| Nose and mouth ROI SSIM | 0.3035 | 0.3083 |
| Beard ROI SSIM | 0.4625 | 0.4732 |
| Colour error ΔE (lower is better) | 0.1512 | 0.1555 |
| Pieces < 1 mm² per case | 18.7 | 1.4 |
| Cut-inspection findings | 31.3 | 29.8 |
| Contours per case (max) | 520 (1,694) | 801 (1,927) |
| Largest sheet (contours) | 661 | 771 |
| Host render ms | 54 | 65 |

### Trade-offs

- **Hexagon honeycomb and Trihexagonal.** Global SSIM is lower (−0.06 and −0.03), as is nose/mouth SSIM.
  - The finer tiles make the fixed-width grout cover a larger share of the area.
  - The eye region improves at max Detail.
  - Visual review shows more readable features. The trade-off is reported, not hidden.
- **Cutting and weeding.** More detail means more contours and more cut length (mean 9.8 m → 11.6 m).
- **Colour error** rises slightly (ΔE +0.004).
