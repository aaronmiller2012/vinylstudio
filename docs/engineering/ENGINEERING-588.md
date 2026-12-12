# Build 588 — Stained Glass Pane detail, final qualification

Starting point: build 587 (3.11.10, tag `v3.11.10-build587`, release commit b45726f; main 39b4117 adds the
dated ENGINEERING-587 M1 correction). 108 styles: 104 cut-qualified on the SM-T510 tablet census at 8 in,
4 inspection-only (Fishnet, Prismatic Contour Flow, ASCII, TSP).

Build 588 is the final planned build. It changes one style's geometry, Stained Glass. Every other
style, palette, control, default and export path is unchanged. No feature, style or control was added or
removed, and no cut check was relaxed.

## S1 — Stained Glass: the photo dissolved as Pane detail moved

### Reproduction (587, host, production path)

Harness `evidence/588/tools/GlassSweep.java` runs the app's path: `VinylStyleSuite.generate` with the
automatic palette, then `SuiteCutStage`, then the export inspector. It covers 11 fixtures:
- portraits: close-up, complex, light/dark;
- low contrast, animal, vehicle, object, landscape, high contrast;
- an irregular Snip;
- a transparent PNG.

It renders all 21 Pane detail positions with the editor's 5 mm no-cut inset, lead 1.05 mm and 6 colours,
and records:
- MS-SSIM and ROI SSIM of the rendered vinyl against the photo;
- CIEDE2000 colour error;
- edge recall and precision;
- the share of glass pixels that change colour between adjacent steps;
- lead nesting between steps;
- lead coverage;
- the preview/export difference;
- the cut findings.

587 at 8 in, all 11 fixtures × 21 steps:
- **Lead overwhelmed the photo:** 41–68 % of the artwork at maximum detail, and already 16–32 % at minimum.
- **Colours churned:** on average 12–28 % of the glass changed colour at every 5 % step, with up to 40 %
  in one step.
- **Panes were re-laid at each step:** lead nesting between adjacent steps fell as low as 0.51.
- **Faces dissolved at low detail:** MS-SSIM at minimum detail was 0.40–0.52 on 9 of the 11 fixtures
  (close-up portrait 0.44). The eyes and mouth merged into skin.

At 3 in, lead reached 80–89 %, and every fixture had sub-minimum cut findings: 21–133 per 21-step sweep.

### Root cause

587's Stained Glass treated Pane detail as a seed budget. Each slider step:
- re-seeded a uniform SLIC lattice at a spacing taken from the slider;
- re-fitted the automatic palette on the new panes;
- traced every pane independently.

So nothing carried over between steps: boundaries, colours and pane counts were recomputed from scratch
at every position. Lead was never budgeted, so small artwork became mostly lead. Panes that met a Snip or
transparent edge were re-traced on the photo grid by the generic mask clipper, which left sub-gap slivers.

### Fix: one image-aware segmentation hierarchy (`StainedGlassEngine`)

- **Analysis once per photo, size and lead** (cached; key = working grid, physical size, lead, spacing,
  mask). It runs after crop, rotation and Snip, on a working grid of at most 320 cells on the long side:
  - Feature-weighted SLIC base cells (frequency-tuned saliency plus determinant-of-Hessian blobs mark
    eyes, mouths and small dark features).
  - A greedy region-adjacency-graph merge in tone-weighted Lab with edge strength. The heap tie-break
    and the survivor rule are deterministic.
  - The complete merge sequence is recorded. Every detail level replays a prefix of it, so levels are
    strictly nested: going finer only splits panes.
- **Slider range from the image.**
  - `nMax`: the finest level where every pane is physically cuttable after the lead inset, using a
    Steiner area estimate and a strip-width test against lead + 2 × opening + 0.1 mm. Lead coverage must
    also be at most 30 %, measured with a calibrated traced-lead estimate.
    - The estimate is a budget, not a bound on the cut file. In the host sweeps the traced lead is above 30 % in
      253 of 2122 renders, at every size, and at most 34.4 % (`evidence/588/host/lead-over-30-f70dc16.txt`).
  - `nMin`: the simplest level before a feature merge (a small, distinct, salient region into a large
    neighbour).
    - It is at most the larger of 0.45 × `nMax` and an area floor (artwork mm² / 700, clamped to 16–60
      regions), and never above 0.6 × `nMax` when six or more panes fit. So the slider keeps a usable
      range.
    - Where feature merges already begin at a higher region count than that bound (small artwork, busy
      composition), the 0 % level includes some of them. See the limitation below.
  - Pane detail maps geometrically from `nMin` to `nMax`: each 5 % step changes the region count by the
    same ratio, rounded to whole regions. The level never falls as detail rises.
  - The physical piece count in the status line can dip at a step, e.g. 143 → 147 → 139 → 147 while the
    level rises 74 → 79 → 82 → 83. The lead inset and thin-glass opening decide how many pieces each
    region traces to. Of 1,160 steps at 1.05 mm lead and 6 colours, it dipped at 21.
  - Where the photo has fewer cuttable levels than the slider has positions, neighbouring positions share
    a level (dead steps). The counts are 40 of 60 at 2 in, 96 of 220 at 3 in, 10 of 220 at 5 in and none
    at 8 in or larger. The minimum possible is 40, 92 and 8, i.e. max(0, 20 − (nMax − nMin)) per photo.
    The 6 avoidable ones were left: changing the mapping at the freeze would move most small-size
    positions. Evidence: `evidence/588/host/slider-steps`.
- **Too small, honestly.** If fewer than six cuttable panes fit, the render stops with "Artwork is too
  small for Stained Glass at this Lead thickness (only N cuttable panes fit); enlarge the artwork or
  reduce Lead thickness", instead of exporting a lead sheet.
- **Colour.**
  - The automatic palette is a weighted k-means in tone-weighted Lab. It is computed once per hierarchy,
    so it is independent of Pane detail.
  - Swatches are inherited top-down through the merge tree. A split region keeps its parent's swatch
    unless its own is clearly closer (> 7 ΔE in tone-weighted Lab).
  - Unchanged: user swatches, Reverse, Solid Black/White, the L1 lead underlay, and the limits of
    8 layers / 7 glass colours.
- **Boundaries.** A Potts/ICM pass straightens outlines where the photo does not decide them; real
  contrast edges stay. A detached part of a region that is large enough to be a pane stays a region of
  its own. (Flooding it from its neighbours re-divided a cat's forehead into straight cells at one
  slider step.)
- **Physical correction (`extractPanes`).**
  - Each connected pane is inset by half the lead on an exact signed distance field and traced with
    marching squares.
  - Glass narrower than the cut minimum (thin tails, necks) is opened into lead by a gradient-ray
    morphological opening. It removes material only where a disk of the minimum width cannot fit.
  - A remaining pinch (two lobes that nearly touch) is found by the export inspector on that pane alone.
    It is severed with a round lead joint and traced again.
  - A thin-lead corner that strays onto an excluded Snip or transparent cell is pulled back the same way.
  - Cells are valid only if every photo pixel they cover is valid. A pane outline that stays on allowed
    pixels is kept as traced; holes inside it are not crossings.
- **Thin lead (`Lead thickness` below the size's floor).**
  - Same-colour panes meeting at a three-pane junction close in by up to about half a working cell. A
    0.6–0.7 mm lead then leaves less than the 0.5 mm weed gap on one sheet: 587 had 500+ sub-gap
    findings at 8 in, and so did the first 588 engine.
  - The lead is widened to a measured floor, gap + min(0.45, 0.47 × cell) mm, which is at most 0.95 mm,
    so the 1.05 mm default is never touched. The status line says so: "lead widened from 0.60 to 0.80 mm
    to keep a 0.50 mm weed gap at this size".
  - Floor measurements: 0.6 mm is clean on 0.24–0.40 mm cells (3 and 5 in). On 0.63–0.82 mm cells,
    0.7 mm fails and 0.8 mm is clean. On 0.86–0.87 mm cells, 0.8 mm leaves 2–3 findings and 0.9 mm is
    clean. On 1.2–2.2 mm cells (tall crops), 0.7 mm fails and 0.8 mm is clean.
- **Preview = export.**
  - Glass drafts render the exact level; there is no reduced-detail draft (`StudioActivity`).
  - The final render's cut-ready geometry is what is shown and exported.
  - The hierarchy is cached, and a cold run gives byte-identical geometry.

### Results (host, production path, final engine f70dc16)

Evidence: `evidence/588/host/qual-tables-f70dc16.md` (every fixture, size, lead and colour count), `evidence/588/sheets/`
(587 upper vs 588 lower rows, original first, Pane detail 0–100 in steps of 10, at 3, 5, 8 and 11 in) and
`evidence/588/host/*/png` (every rendered step).

| Sweep | Renders | Cut findings (app; independent JTS) | Errors | Preview/export max difference |
|---|---|---|---|---|
| 8 in, 11 fixtures × 21 positions | 231 | 0; 0 | 0 | 0.000 |
| 11 in (max), 11 × 21 | 231 | 0; 0 | 0 | 0.000 |
| Matrix: 2, 3, 5 and 10.37 in; at 8 in, lead 0.6/2/3 mm and 3/8 colours | 1176 | 0; 0 | 0 | 0.000 |
| 0.6 mm lead (widened to the floor) at 3, 5, 8 and 11 in, 11 positions each | 484 | 0; 0 | 0 | 0.000 |
| **588 total** | **2122** | **0; 0** | **0** | **0.000** |
| 587, 3/5/11 in, 11 positions each | 363 | 11 812 in 150 renders | 0 | 0.115 |

The independent column is the 586 JTS sheet check, run in every render on the glass layers rounded as the SVG writer rounds them.

The same sweeps on 15eb3eb and on ed1a974 gave the same app totals; the independent check was not in the sweeps then.
- Against 15eb3eb, 791 of the 2122 renders differ, at every size. The differences are at most 18 pieces (thin lead at 11 in: 1111 → 1093), 0.003 lead coverage and 0.002 MS-SSIM (`evidence/588/host/sweeps-rc2-rc3-rc4.txt`).
- The 8 in measures below are unchanged at the precision shown (`evidence/588/host/measures-8in-f70dc16.txt`).
- The 8 and 11 in comparison sheets of the portraits and other fixtures are byte-identical. The contrast sheets differ only in small changes.

At 8 in, 587 → 588, range over the 11 fixtures:

| Measure | 587 | 588 |
|---|---|---|
| Lead coverage at maximum detail | 41–68 % | 10–32 % |
| Glass changing colour per 5 % step, mean (max) | 12–28 % (40 %) | 0–3 % (29 %, transparent PNG, one step where a forehead region splits) |
| Lead nesting between steps, minimum | 0.51–0.84 | 0.96–1.00 |
| MS-SSIM at minimum detail | 0.40–0.74 | 0.55–0.83 |
| MS-SSIM at maximum detail | 0.29–0.73 | 0.46–0.80 |
| Panes, minimum → maximum detail | about 140–160 → 975–1135 (a seed lattice) | image-aware: 18 → 74 (silhouette) to 135 → 508 (close-up portrait) |

Visual review, all sheets:
- **8 and 11 in.** Every fixture keeps its subject at every position.
  - The close-up and camera-operator portraits keep faces from 0 %. At 11 in, so do the astronaut mid-shots
    (complex and irregular Snip).
  - 587 dissolved every fixture into a lattice at every position.
- **5 in.** Subjects, silhouettes and the close-up face (from 10 %) hold. The astronaut mid-shot's face (about
  20 mm wide) has no eyes or mouth at any position.
- **3 in.** Silhouettes and main shapes hold. Faces and the cat's features reduce to one to three elements, and
  the close-up gains eye and mouth lines from about 30–40 %. 587 at 3 in was 80–89 % lead, with cut findings.
- **Known weakness.** At high detail a few contour-like lead lines appear in smooth gradients (sky, backdrop,
  moon). They are cut-ready, and the colour stays the same on both sides.

### Written-sheet weed gap and a joint sliver (found in final qualification; fixed in ed1a974 and f70dc16)

Investigation: `evidence/588/host/gap-margin/README.md`.

- **What happened.** The independent Glass census ran on 15eb3eb with the production export path, the census palette and the editor inset, across 4 photos, 3/5/8 in and Pane detail 0/50/100. One case of 36 went to INSPECTION: chelsea, 3 in, detail 50.
  - The final sheet check reported two pieces of the black glass 0.4967 mm apart, against the 0.5 mm weed gap.
  - The 586 independent JTS check found the same pair. It was the only finding on 158 colour sheets.
- **Cause, measured.**
  - Both pieces belong to one pane: a dark band that traced as six pieces after thin glass was opened away. The engine left them 0.49717 mm apart.
  - The engine's per-pane pinch check uses the export inspector, which accepts a clearance within 0.003 mm of a limit, so it passed.
  - The SVG writer rounds coordinates to 0.001 mm. That moved the clearance to 0.4967 mm, below the allowance, and the final sheet check reported it correctly.
- **Fix.**
  - The per-pane pinch check holds one pane's pieces 0.01 mm clear of the export neck and gap limits (`SHEET_ROUNDING_MARGIN_MM`). A piece that comes closer is severed by a lead joint, as before.
  - The export checks are unchanged.
  - The golden signatures are unchanged: 92 cases match, with no SVG hash drift.
- **Second finding: a sliver from the joint (ed1a974).**
  - The independent check of ed1a974 found one piece on the same sheet that erosion by half the cut minimum removes. The joint that keeps the new clearance had cut the small piece down to an L-shaped sliver: 0.10 mm², with a 0.15 mm bar.
  - The export inspector passed it. Its small-loop width is a caliper (convex hull) width, which a bent sliver exceeds.
  - The engine opened thin glass away only before the first trace. **f70dc16** opens the severed field again before tracing it, so what a joint leaves behind is either cuttable glass or lead.
  - The golden signatures still match. The independent check of the written sheets is clean (`evidence/588/host/indep-glass-f70dc16`).
- **Test.** `StainedGlass588Test` section 7 rounds the cut geometry exactly as the SVG writer does and requires two things:
  - the export inspector must pass it;
  - every glass piece must survive erosion by half the cut minimum (JTS, the independent check's NECK rule).

  It fails on 15eb3eb with the two clearance findings, and on ed1a974 with the sliver.
- **Independent check in the sweeps.** Since f70dc16 every GlassSweep render also runs the 586 independent JTS check on its glass layers, rounded as written (column `indep`).
  - 15eb3eb, swept again with it, had 3 findings that the app's inspector did not report. They are in 3 of 484 thin-lead renders (vehicle and object at 3 in, detail 90–100), with 0 in its 231 renders at 8 in.
  - f70dc16 has 0 in all 2122 renders (`evidence/588/host/indep-exposure-15eb3eb.txt`).

### Limitation: small faces at the lowest Pane detail

Investigation: `evidence/588/host/face-limit/README.md`.

- **What happens.** On the astronaut mid-shot compositions at 8 in (face about 32 mm wide), the face is
  backdrop-coloured and featureless at 0–35 %. Eyes and mouth appear as lead lines from about 40–50 %.
- **Causes, measured.**
  - At that scale the eyes and mouth are 1–2 base cells. They merge as cheaply as background texture.
  - The skin differs from the neutral backdrop mainly in chroma. Within at most 7 glass colours, the automatic
    palette gives it the backdrop swatch.
- **Fixes tried, none adopted.**
  - A higher detail floor (nMin bound 0.45 → 0.6 × nMax).
  - Density-weighted palettes.
  - A contrast-preserving palette reduction.
  - Chroma-weighted palette metrics.

  None was robust; some dropped the orange suit on the close-up.
- **What a fix needs.** An explicit subject (face) prior in the merge order and the palette. That is new-feature
  work, not a freeze fix.
- **What works today.**
  - Make the face larger on the cut: 11 in, or a tighter crop or Snip on the head.
  - Use Pane detail ≥ 40–50 % on mid-shots at 8 in.
  - A manual skin swatch helps only once the face is a region of its own (25 %+ at 8 in).

## Inspection-only styles (unchanged; exact causes)

Host census with the tablet-matched inputs (editor's 5 mm inset mask, Confetti/Chainmail spacing memory),
8 in. The 588 code of these styles is identical to 587.

| Style | Findings | Exact cause |
|---|---|---|
| Fishnet | 116 | All 116 lie within 0.15 mm of the 5 mm no-cut inset clip (x or y = 5.08 or 198.12 mm); 0 are interior. Cords and mesh holes meet the clip line nearly tangentially. The sheets are vector-locked, so cut preparation does not repair them. A fix needs Fishnet's own border rule (as Chainmail got in 587); 587 showed that a post-clip morphological trim creates new tips. |
| Prismatic Contour Flow | 8 (tablet 4) | Interior necks on L04 at (23.8, 36.0) and (111.2, 91.7) mm. They survive the one-pass close/open in `VectorBooleanEngine.conditionSheet`, which all five ribbon styles share; changing it would change those styles' cut files. |
| ASCII | glyph strokes | Glyph strokes at the default spacing are thinner than the 0.254 mm cut floor. This is a type-size decision, not a geometry repair. |
| TSP | advisory | The "mixed blade and open drawing paths" advisory: an open pen tour plus blade registration marks. This is a pen/blade product decision; there are 0 geometry findings. |

These are not changed at the freeze: none has a fix that is both safe and evidence-backed without
changing other styles' files. The export review continues to report each.

## M1 — CI signing (follow-up to 587 M1)

- **Cause.** The secret `VINYL_CI_DEBUG_KEYSTORE_BASE64` was correct (release certificate b997a84c…d2c0),
  but the CI build did not use it. AGP looked for the debug keystore elsewhere and signed with a
  temporary key it created per run (94c4be41…, 9df4d406…, ad9a1241…).
- **Fix.**
  - The signing step exports `VINYL_DEBUG_KEYSTORE` (the installed keystore).
  - `app/build.gradle` signs debug builds with that file when the variable is set; local builds are
    unchanged.
  - "Verify APK identity" now checks the certificate of the APK that CI actually built. It fails main and
    release runs unless it is b997a84c…d2c0.
- **Guard.** `tests/check-ci-signing-588.py`.
- **Not yet verified on CI.** That needs a main or release-branch run, i.e. a push.

## 587 documentation discrepancy

- The tagged ENGINEERING-587 M1 (`v3.11.10-build587`, b45726f) says the secret carried 94c4be41… and had
  to be replaced. That was wrong; the evidence is CI run 48808759237, where the check passed with
  b997a84c…d2c0.
- The dated correction is on main (39b4117), and this branch descends from it. The tag keeps the
  original wording; tags are not moved.
- The published 587 APK was built on the build host with the release certificate and is not affected.

## Publication review (engineering vs owner decisions)

- **Privacy.**
  - `legal/privacy-policy-template.html` matches the app:
    - The manifest requests no INTERNET permission, and there is no network code.
    - `allowBackup=false`, with device-to-device transfer rules.
    - Shared cut files go through a non-exported FileProvider.
    - Crash reports stay local until the user shares them.
  - It still has three owner placeholders (publication date, developer name, contact). It must be hosted
    at a public URL, which is `VINYL_PRIVACY_URL`. **Owner decision.**
- **Signing.**
  - Published APKs are debug-signed with the development key b997a84c…d2c0. The README says so.
  - A Play upload needs a separate upload key (`VINYL_RELEASE_KEYSTORE`, `_ALIAS`, `_STORE_PASSWORD`,
    `_KEY_PASSWORD`). None exists on the build host, and none was created. **Owner decision.**
- **Play bundle.** `BUILD_PLAY_BUNDLE_ON_NAS.sh` refuses to build without the upload key, a live privacy
  URL and `VINYL_PRIVACY_CONTACT`. It was not run. No engineering defect was found in it.

## Qualification (final engine f70dc16)

The release candidate is f70dc16 plus a documentation-only commit. Every host result below was made on a clean
`git archive` of f70dc16 on the build host. Evidence: `evidence/588/host/` and `evidence/588/build/`.

- **Builds.** All four steps returned 0:
  - the debug, perf and release-exact R8 (`r8qual`) APKs;
  - unit tests and lint;
  - the R8 harness patch;
  - the R8 harness build.

  The debug APK's SHA-256 is `082fae04…`.
- **Unit tests and lint.**
  - `testDebugUnitTest`: 27/27.
  - `lintDebug`: 0 errors, and the same 5 warnings as 587.
- **Mandatory gates.** All 103 gates in `tests/gates.manifest` pass, run in order on a clean `git archive` tree (2539 s).
  This includes the 588 engineering gate and the golden signatures: 92 style-size cases and 286 sheets match, with
  0 exact-SVG hash drifts.
- **Stained Glass sweeps.** 2122 renders, with 0 app findings, 0 independent findings, 0 errors and 0.000
  preview/export difference (see Results above).
- **Independent Glass census.**
  - Inputs: the four census photos × 3, 5, 8 and 10.37 in × Pane detail 0/50/100, with the census palette, the
    editor's 5 mm inset and 1.05 mm lead.
  - Result: 48 of 48 QUALIFIED by the app.
  - The 586 JTS check of all 214 written colour sheets found 0 contacts, 0 necks, 0 sub-gap waste, 0 sub-floor
    vinyl and 0 self-intersections.
  - The 11 in size is 10.37 in of artwork, because the registration marks make a full 11 in artwork an 11.63 in
    sheet, which the app refuses.
- **All styles (host census, 8 in, inputs matched to the tablet census).**
  - 46 exporting styles: 41 QUALIFIED and 5 INSPECTION (TSP, Fishnet, Prismatic Contour Flow, Prismatic Silk,
    Prismatic Braided Flow). This is the same outcome as 587's host census on the same inputs.
  - 45 of the 46 styles' exported files are byte-identical to 587's. The exception is Stained Glass, the style
    588 changes. The 587 tablet census qualified Prismatic Silk and Braided Flow, and their files are unchanged.
- **Performance.** On the host (4 cores, idle), `GlassTiming` measured five runs after a warm-up, at Pane detail 60 with 1.05 mm lead
  (`evidence/588/host/glass-timing-f70dc16.txt`):
  - The analysis runs once per photo, size and lead: grid 12–19 ms, hierarchy 97–145 ms, merge plan 7–13 ms.
  - A slider move reuses the cached analysis. The level takes 11–18 ms, and the whole render takes 144–225 ms on
    the portrait close-up, the astronaut mid-shot and the cat at 8 and 11 in.
  - With the Java heap capped at 192 MB, the largest case (close-up, 11 in) completes, in 360 ms.
  - Across the sweeps, with two running at once, each render took a median of 173–186 ms and at most 1.25 s.
    The maximum is the first render of a fixture: analysis plus JVM warm-up.

  The cache holds one analysis behind a `SoftReference`, and the working grid is at most 320 cells on the long side.
- **Device.** SM-T510 tablet (Android 13, 32-bit ARM), perf sandbox build of f70dc16, installed in place. The owner
  unlocked the tablet by hand. Evidence: `evidence/588/device/final-f70dc16/SUMMARY.md`.
  - Regression: 37/37 on-device cases, and the two-phase process-death scenario.
  - `m588`: all 21 Pane detail positions through the real slider are cut-ready with a pane summary. The pane count
    never falls, 33 → 53; it holds at 35 between 10 and 15 %. Each position takes 0.65–0.77 s including settle, with a Java heap
    of 17–31 MB.
  - All-style census at 8 in: 108 styles, **104 qualified**, 4 inspection-only, 0 failures. That is 587's result
    style for style. Cut files of 107 styles are byte-identical to 587's tablet census; Stained Glass is the
    only change.
  - R8 parity: the R8 harness build passes 37/37 on-device cases. Its 77 cut files of 11 styles at 4 in are byte-identical
    to the unminified build, and its 6 benched artworks are CRC-identical.
  - The production app, Downloads and the crash log were unchanged or clean.

## Tests

- `tests/run-v3-engineering-588-gate.sh` (mandatory manifest):
  - `StainedGlass588Test`. Production path, astronaut close-up:
    - 8 in, details 0–100: the same glass colours, pane counts that never fall, nested lead (≥ 0.90),
      lead ≤ 36 % at maximum;
    - cut-ready as generated at 8 and 3 in;
    - cache parity and determinism;
    - transparent PNG: no glass outside the silhouette;
    - the too-small message;
    - 0.6 mm lead at 8 and 11 in: widened, reported, cut-ready;
    - chelsea at 3 in with the census palette, detail 0/50/100: cut-ready after rounding to the SVG
      writer's 0.001 mm, and every glass piece survives erosion by half the cut minimum.
  - `StainedGlassPortraitRC79Test` (updated to Pane detail 0/1).
  - The CI signing guard.
- `DeviceRegression.m588_glass_pane_detail_every_setting` (androidTest): all 21 positions through the real
  slider on the device. Each must be cut-ready with a pane summary; time and heap are logged.
- Golden signatures: the Stained Glass rows were re-recorded; every other style matches.
