# Grid Mosaic redesign (Build 584)

The engine is `GridMosaicEngine`, reached from `TessellationEngine` for `GRID_MOTIF`; the picker label is
"Rectangular photo tiles". The regression test is `tests/GridMosaic584Test.java`, run by the mandatory gate
`run-v3-artwork-detail-584-gate.sh`.

## Problem in 583

- **Not a grid.** 583's adaptive grid drew rotated squares, diamonds and octagons of many sizes, centred on a
  thinned lattice. A synthetic head at 8 in produced 6,524 diagonal edges.
- **Dust.** It produced 855 isolated micro-cells and 1,085 contours.
- **Little of the face covered.** Only about 38% of the subject area was covered by vinyl, so faces read as
  scattered dots.

## Design

| Step | Rule |
|---|---|
| Grid | One square grid, centred on the canvas, with a physical pitch: 6 mm at Tile detail 10 down to 1.6 mm at 100 (geometric), never below 2 × gap + 1 mm, and at least 12 cells across. Larger artwork therefore gets more cells. |
| Cell colour | Area colour of the photo under the cell (up to 10 × 10 samples). A cell with any pixel outside the subject (alpha < 128) or the Snip is left to the solid base. At a strong edge (luminance spread ≥ 0.20) the cell takes the mean of its larger tone, so an eyelid or nostril is not averaged into mud. |
| Swatch | `PhotoColorMatcher.choose`: the same perceptual swatch ownership as 583. Palette, hue, layer count and CMYK accents are untouched. |
| Isolated cells | A single cell with no same-swatch 4-neighbour is merged into the neighbouring swatch with the longest shared border. It is kept when the photo clearly prefers it (ΔE margin 0.12), for example an eye highlight. |
| Regions | Same-swatch cells inside each ~10 mm mosaic block are unioned exactly along lattice edges. Only colour changes and block joints are cut. |
| Inset | Exact mitred orthogonal inward offset of half the gap: straight, grid-aligned edges and an exact gap between differently coloured pieces. |
| Holes | A region enclosing another colour keeps it as a hole and exports as one even-odd SVG path. Metrics, preview and registration paths already handled holes. |
| Budgets | 60,000 cells, 9,000 regions, and 5,000 paths per sheet including marks. If a budget would be exceeded the pitch grows by ×1.12 (up to 14 tries). Nothing is truncated; failing that, the render refuses with "reduce Tile detail". |
| Determinism | Pure Java, no randomness, no system properties. |

## Block size

All variants were compared at 8 in with the app's own Detail on a private portrait fixture (not in this repository):

| Variant | SSIM | Contours |
|---|---|---|
| 583 | 0.259 | 1,153 |
| Full same-colour union | 0.559 | 102 |
| ~10 mm blocks (chosen) | 0.425 | 477 |
| Single cells | 0.433 | 2,867 |

Full union scored highest but looked like a posterization, not a mosaic. Single cells needed about six times
as many cuts for 0.008 more SSIM. About 10 mm blocks keep the mosaic grain at every Tile detail.

## Results

### Synthetic fixture (public test, 8 in, Detail 70, 8 swatches)

| | 583 | 584 |
|---|---|---|
| Diagonal edges | 6,524 | 0 |
| Isolated micro-cells | 855 | 0 |
| Contours | 1,085 | 306 |

Both eyes and both highlights are kept. Spotted regions export with holes (even-odd), and the result is
deterministic.

### Private portrait matrix (31 cases, 4 to 11 in, Detail 0 to 100, palettes, surfaces, masks)

| Metric (mean) | 583 | 584 | Cases better |
|---|---|---|---|
| SSIM | 0.261 | 0.407 | 31/31 |
| Colour error ΔE | 0.333 | 0.154 | 31/31 |
| Edge correlation | 0.105 | 0.188 | 24/31 |
| Eyes ROI SSIM | 0.172 | 0.379 | 29/31 |
| Nose and mouth ROI SSIM | 0.192 | 0.373 | 30/31 |
| Beard ROI SSIM | 0.089 | 0.266 | 31/31 |
| Subject covered by vinyl | 38% | 90% | |
| Contours (max) | 898 (1,573) | 421 (906) | |
| Pieces < 1 mm² | 227 | 0 | |
| Cut-inspection findings | 3.4 | 0 | |
| Host render ms | 43 | 17 | |

Cut length rises (6.5 m → 10.4 m on average) because the vinyl now covers the face instead of floating
dots. The 0.254 mm minimum cut width is a software floor, not a guarantee that a material will cut or weed.
