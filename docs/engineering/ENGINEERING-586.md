# Build 586 — cut-geometry engineering cycle

Starting point: build 585 (3.11.8), the last qualified release. Its tablet census at 8 in (astronaut
fixture, app defaults, every selectable style through the real export path) left 17 of 108 styles
inspection-only. This cycle traced each geometric cause to its source, fixed the ones that could be
fixed without removing image detail, and added one production-path regression per fix
(`tests/run-v3-engineering-586-gate.sh`, in the mandatory manifest). Each test fails on 585, either on
behaviour or because the API it needs is missing.

Measurement tools (host, production code paths, the app's first-selection defaults):

- `tests/census/SuiteCensus.java`: suite styles through generate → cut stage → export writer at the app's
  final-render photo size (850 px), with the JTS vector backend installed as `StudioActivity` does.
- `tests/census/CellCensus.java`: Layered / Offset / Bottle Caps / Fish Scales with the app's layered
  defaults, render floors and the default 5 mm no-cut inset.
- `tests/census/SheetFindings.java`: the export's final-sheet inspection (`FinalCutSheetSafety`) plus
  an uncapped classified inspection per SVG sheet.

## Fixes

### G1 — Stained Glass: same-sheet intersections

`StyleKit.removeCollinear` removes a run of near-collinear vertices but measures each one against the
original neighbours, not the chord that replaces the run. The chord can drift up to about 45 × the
tolerance, and on Stained Glass one pane edge crossed the lead gap: 11 intersections on the tablet.

Fix: `StyleKit.simplifyClosedKeepingSimple`, a closed Douglas-Peucker with true point-to-segment
distance (Hausdorff distance ≤ tolerance) that never returns a self-crossing ring. It is used for the
glass panes.

Host, astronaut 8 in: 16 intersections and 64 width findings → 0. Coffee 8 in: 4 and 29 → 0.

### G2 — Stained Glass: detail cliff at large sizes

Pane splitting at the lead inset made the pane count exceed `maxPieces` by a few. The engine then fell
back to a coarse spatial segmentation of at most 96 cells.

Fix: the edge-aware segmentation is retried, at most 4 times, with a seed budget scaled by the
overshoot. The spatial fallback remains the last resort.

| Size, photo | 585 panes | 586 panes |
|---|---|---|
| 10.37 in (largest exportable), astronaut | 104 | 943 |
| 10.37 in, Chelsea | 100 | 919 |

Both qualify. Render time is unchanged (host: about 1.0 s).

### G3 — Layered cells: contacts at the no-cut inset

Affected styles: Bottle Caps, Fish Scales, Offset Cells and Layered Cells.

Cells crossing the default 5 mm inset, or the canvas edge, were clipped by a pixel trace. The result
had stepped edges and 1-pixel squares touching at their corners. Fish Scales then inset those pieces
and folded their acute corners. Tablet at 8 in: Bottle Caps 13 contacts, Fish Scales 20 contacts and
overlaps, Offset Cells 4 narrow.

Fix:

- `RectClip`: an exact clip of a concave polygon to a rectangle. Crossing pairs split it into
  separate simple pieces, and it returns null when the result cannot be certified.
- It is used only while the whole allowed region (opaque pixels inside the Snip mask) is one
  rectangle. That is the default inset or the full canvas, signalled by the thread-local
  `RasterRegionClipper.RECTANGULAR_REGION`.
- Curved Snips, circle crops and alpha cut-outs keep the 585 pixel trace byte for byte (RC117
  legacy hash unchanged).
- Exact pieces skip the Fish Scales pixel inset.
- Border remnants that fail the feature width are dropped when they are a minor part of the shape
  (< 25 %) or thinner than the feature minimum across their whole extent. A small cap accent halved by
  the border at 2 in otherwise left a 0.18 mm half-disc; the 585 pixel trace opened such pieces away.
- Points closer than 0.02 px are merged. A 0.001 mm SVG rounding once turned such a pair into a
  needle.

Related fixes:

- The Fish Scales accent glint was an ellipse at 0.62 × the requested thickness (0.32 mm, tapering
  below the 0.304 mm layered floor): about 4,000 width findings on the accent sheet. It is now a true
  stadium.
- Fish Scales and Bottle Caps now reduce their column count at small sizes, using the engine's own
  limits, instead of refusing. 585 refused Fish Scales below about 3 in.

Host sweep: 4 photos × 2/4/6/8/11 in × 4 styles, 5 mm inset. Sheets needing review per photo and size:

| | 585 | 586 |
|---|---|---|
| 4 in and above (16 photo × size cases) | 2–17 | 0 in 14 of 16 cases |
| Exceptions | | horse 6 in Offset L07 (4 narrow, also on 585); horse 8 in Fish Scales (32 narrow; 585 had contacts there) |

- At 2 in all four styles now render, and every 2 in case is clean (585: Fish Scales refused; the
  first 586 candidate left 16–43 Bottle Caps slivers per photo). Bottle Caps area per layer at 2 in
  versus 585: −0.1 to −0.5 %.
- Area per layer: Bottle Caps and Offset Cells within ±0.2 %. Fish Scales +0.9–5 %, because the exact
  clip keeps vinyl the pixel trace removed.

### G4 — Topographic: inspection-only

Topographic contour sheets span the artwork, so the raster repair grid (2.5 M cells at 0.039 mm)
refuses them. The bounded windowed vector repair was reserved for organic styles.

Fix: `VinylStyleSuite.windowedRepairEligible` (Topographic only) defers those sheets to the windowed
repair (8,000-vertex budget). Exact geometric styles still pass no deferred list and keep their
corners.

Host results:

- Astronaut, coffee and Chelsea at 8 in plus astronaut at 11 in: 46 generated findings → 0, area
  change below 0.01 %.
- The repair runs in the background cut-preparation stage.

### G5 — Spiral: never cut-qualified

Two causes:

- The app generated Spiral with a 0.45 mm turn gap; the export inspects at the bridge setting
  (0.5 mm, or 0.508 mm when set as 0.02 in).
- The engine measured the gap radially. Adjacent turns are oblique, so the cut-to-cut gap is
  pitch · cos φ, about 1.3 % of the pitch smaller at the innermost turn.

Tablet at 8 in: 5,689 width/gap findings.

Fix: `SpiralPortraitRibbon.turnGapMm(bridge, min)` for the app, and an obliquity-corrected maximum
side width in the engine.

Host: 45 sheets (3 photos × 2–11 in × detail 1/65/100) inspect clean. The maximum ribbon width
drops 2.7 % (2.17 → 2.11 mm at 8 in).

### U1 — Export panel kept "Final artwork is not ready" after the render finished

**Found** on the SM-T510 during the release-exact R8 smoke test of candidate `abf3cc0`. A project saved by 585 on the Export tab
opened under 586 directly onto Export. The Vortex Maze rendered and settled, yet the panel still said "Final artwork is
not ready. Finish adjustments and let this style render before exporting." Leaving the tab and coming back showed the
correct text. The same happens when Export is opened while any specialty style is still rendering.

**Cause.** The Export step panel (tool 7) is built once when opened and reads `specialtyFinalReady()` at that moment.
The suite-style render, its cut-ready publication and the legacy specialty render each rebuild only the Adjust, Colors
or Layers panel when they finish, never Export. The code dates from before 586.

**Fix.** `refreshExportPanelIfShown()` rebuilds the open Export panel (scroll kept, no render requested) at those three
completion points. Export eligibility itself was never affected: it is checked again when an export starts.

**Test.** `DeviceRegression` case `m586_export_panel_follows_render_readiness` (Vortex Maze, the suite path; Tonal
Stencil, the legacy path) opens Export in the same main-thread turn that starts the render, waits for it to settle
and requires the not-ready text to be gone. On the tablet it **fails on `abf3cc0`** ("maze.vortex on Export after
the render finished: still says the final artwork is not ready") and passes with the fix. A source guard,
`tests/check-export-panel-readiness-586.py` (run by the 586 gate), pins the three refresh points.

## Measured but not changed

| Style | Measurement | Why not changed in 586 |
|---|---|---|
| Chainmail | 314–949 near-touch findings per sheet (locked vector unions, no conditioning). Morphological conditioning (close at half the gap, open at half the minimum) clears them: 0 findings, vinyl area +1.0–3.9 %. | Host render time 11.6 → 32 s; at about 60k vertices per sheet and about 0.7 ms per vertex on the SM-T510, minutes per artwork. Confetti's conditioning makes it worse (loops × 2, findings × 5). |
| ASCII | Glyphs at the default 2.7 mm spacing have strokes and counters below 0.254 / 0.508 mm: 13,828 findings on one 8 in sheet. The "unverified" count is the inspector's 48-finding cap overflowing. | The glyph rendering itself needs re-weighting. The export review continues to say so. |
| Confetti (6 styles) | 2–14 findings per sheet on the host with the vector backend. | Small; the existing conditioning already applies. |
| Prismatic Contour Flow | 3 findings on one locked sheet (host). | Small. |
| TSP | Mixed blade and drawing paths. | A policy result, not geometry. |
| Stained Glass at 2 in | 3 narrow findings on one sheet (host, astronaut), the same as 585. | Pane size meets the lead inset at that scale; inspection-only, reported. |
| 11 in | Refused at export. | By design: every cut sheet, marks included, stays within 11 × 11 in. The largest exportable artwork is about 10.37 in. |

## Tests

`tests/run-v3-engineering-586-gate.sh`:

- `StainedGlass586Test`: bounded-simplifier property on 400 seeded rings; production glass at 8 and
  11 in with no same-sheet contact; 11 in keeps at least 70 % of the 8 in pane count.
- `LayeredCellEdge586Test`:
  - RectClip concave split and 200 random stars;
  - Offset Cells, Bottle Caps and Fish Scales at 4/6/8 in on two photos, with no contact, crossing
    or overlap and, for the astronaut at 8 in, no finding at all;
  - Bottle Caps at 2 in on two photos and Fish Scales at 2 in with no finding at all;
  - glint thickness;
  - 2 in renders.
- `TopographicRepair586Test`: production cut preparation with the JTS backend; 0 findings left; vinyl
  area within 0.5 %.
- `SpiralGap586Test`: 36 sheets (bridge 0.5 and 0.508 mm) clear the final-sheet inspection.
- `check-export-panel-readiness-586.py`: source guard for U1. The behaviour runs on the device:
  `DeviceRegression` case `m586_export_panel_follows_render_readiness`.
