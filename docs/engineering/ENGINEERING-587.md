# Build 587 — cut-geometry engineering cycle

Starting point: build 586 (3.11.9, tag `v3.11.9-build586`, commit 0c6266f), the current stable release.
Its tablet census at 8 in (astronaut fixture, app defaults, every selectable style through the real
export path) qualified 97 of 108 styles. The 11 inspection-only styles were TSP, Chainmail, the six
Confetti styles, Fishnet, Prismatic Contour Flow and ASCII.

This cycle has four steps:
1. Build a failure corpus from the 586 tablet exports. Each finding is classified by its local geometry.
2. Trace the root cause of each group.
3. Fix the causes where they arise, without removing image detail, widening a tolerance or adding a
   universal minimum.
4. Add one production-path regression per fix (`tests/run-v3-engineering-587-gate.sh`, mandatory
   manifest). Each regression fails on 586.

No feature, style, control or default was added or retired.

Measurement tools (host, production code paths, first-selection defaults, the tablet's palette):

- `tests/census/SuiteCensus.java` runs suite styles through generate → cut stage → export writer at the
  app's resolution. It writes cut-sheet-safety.csv, and in 587 also `cut-safety-review.csv` with each
  finding's position.
  - `-Dcensus.palette` selects the palette and `-Dcensus.bridge` sets the bridge.
  - `-Dcensus.detail` overrides the detail.
  - Since cef80ce it applies the editor's no-cut inset mask as StudioActivity does (`-Dcensus.margin`,
    default 5 mm, 0 for mazes). It also loads the Confetti/Chainmail spacing and organic memory.
    Without these, the host clipped at the artboard while the tablet clips at the inset rectangle
    (5.08..198.12 mm at 8 in), and Chainmail used 0.40 mm spacing instead of 0.45. The host then could
    not reproduce the tablet's Chainmail, Fishnet, Contour Flow and Stained Glass 2 in results; it now
    reproduces all four.
- An independent sheet checker (JTS only, no app inspector code) checks the exported SVGs:
  - SELF: a ring that is not simple;
  - CONTACT: two rings that touch or cross;
  - VINYL: two rings bounding vinyl closer than the minimum width;
  - WASTE: two rings bounding waste closer than the gap;
  - NECK: a vinyl piece that erosion splits or removes.

## Failure corpus (586 tablet, 8 in)

| Style | Findings | Local geometry |
|---|---|---|
| Confetti ×6 | only on the two lightest, densest layers | slivers and pair gaps left by the bounded repair |
| Chainmail | 500 (inspection cap) | self-necks 234, pair gaps 156, other 110 |
| Fishnet | 118 | self-necks 64, pair gaps 30, other 24 |
| Prismatic Contour Flow | 4 | one 0.479 mm gap, L02 |
| ASCII | about 9,000 per sheet | glyph strokes below the cut floor |
| TSP | 0 geometry findings | "mixed blade and open drawing paths" advisory |
| Stained Glass 2 in | 4 | self-necks 0.106–0.166 mm |
| Topographic 10.37 in | 1 | self-neck 0.182 mm |

## Fixes

### C1 — Confetti (six styles): dense layers stayed inspection-only

- **Cause.**
  - The raw Boolean union of every Confetti sheet is clean: 0 fragments.
  - The two lightest layers are dense (thousands of overlapping motifs). They went through the bounded
    per-group repair, which stops at its attempt budget and left 104–158 findings per sheet.
  - The localized pass also added slivers at its seams.
  - Whole-sheet morphology removes every finding and keeps 99.98 % of the vinyl. It was refused only
    because its buffer arcs tripled the vertex count (25,837 → 88,064), past the repair's 60,000-point
    inspection budget.
- **Fix** (`VectorBooleanEngine.repairConfetti`).
  - Dense sheets try the whole-sheet morphology first.
  - The result is compacted with the existing bounded simplifier at 0.01 mm (88,064 → 25,500 points).
  - It is accepted through the unchanged acceptance guard: coverage kept, fewer findings.
  - Small sheets and the group search are unchanged.
- **Result** (host, tablet palette):

  | Size | 586 qualified | 587 qualified |
  |---|---|---|
  | 4 in | 5/6 | 6/6 |
  | 8 in | 0/6 | 6/6 |
  | 10.37 in | 0/6 | 6/6 |

  - Vinyl area changes by at most 0.35 % per layer.
  - Independent check: 0 findings (586: 3–8 per style).
- **Test:** `ConfettiDenseSheet587Test` (Round, Square, 8 in, production path).
  - Asserts no finding, with area within 1 % and piece count within 2 % of 586.
  - On 586 it fails with 230 / 170 findings.

### C2 — Chainmail: inspection-only at every size

586: 500 findings (the inspection cap) at 4, 8 and 10.37 in. The independent check found 59 / 129 / 202
issues at those sizes. There are three causes, each fixed where it arises.

1. **Weave clearance.**
   - Cause: rings two courses apart share column and tilt, and their outlines stood 0.38–0.40 mm apart.
     That is a waste channel narrower than the weed gap at every such pair.
   - Fix: `InterlockingChainmailEngine.clearPitch` opens the course pitch just enough for same-tilt
     neighbours to clear the gap. It changes the pitch only while adjacent courses still interlock.
     At 8 in the pitch goes 2.814 → 2.882 mm (+2.4 %).
   - Result: 500 → 200 findings.
2. **Sub-gap horns.**
   - Cause: where a ring crosses its neighbour's hole, the crescent hole ends in horns narrower than the
     gap. That waste cannot be weeded.
   - Fix: `JtsVectorBooleanBackend.fillNarrowHoles` now keeps each hole's opening by the half gap and
     fills the rest. Islands inside a filled horn are dropped as before.
   - Result: 200 → 37 findings.
   - Performance: done hole by hole, the opening doubled the render time (8 in: 3.7 → 7.8 s on the host,
     and the tablet finishes sheets one at a time). The final form:
     - opens all holes of a polygon in one buffer pass (holes are disjoint, so this equals the per-hole
       opening);
     - dilates 3 µm less than it erodes, so the kept part stays inside its hole without a clipping
       overlay;
     - keeps the exact outline of any hole without a horn.
     - Render at 8 in: 4.1 s (586: 3.7–3.9 s).
   - Rejected variants:
     - a convex-hull prefilter (91 findings returned);
     - a corner-angle prefilter (correct, small gain);
     - a batch clip with the old overlay (34 s).
3. **Border tangency.**
   - Cause: the first odd-course rings sit at x = pitch/2 ≈ 2.47 mm. Their hole half-width is 2.4–2.8 mm
     across the luminance-driven wall range, so the artwork's left edge ran nearly tangent to their holes.
     The result was hairline vinyl strips (hole just inside) or knife-edge tips (hole just across).
   - Fix: `InterlockingChainmailEngine.borderWall`.
     - Positions and outer outlines are kept.
     - Only for a ring the border reaches, the wall moves to the nearest value in its normal range at
       which the hole clears the border by a cuttable strip (minimum cut + 0.08 mm), or crosses it at
       ≥ 60° with cuttable tips.
     - Where a hole crosses two borders beside a corner, the clip can leave a vinyl fleck below the
       micro-fragment floor (0.004 mm² at 4 in). The existing floor is applied after the clip as well,
       for vinyl only.
   - Rejected: a morphological trim after the clip (37 → 83 findings; it makes new tips at the
     threshold).
4. **The border is the inset clip, not the artboard** (found on the tablet).
   - Cause: the first 587 tablet census (b7a12e8) left Chainmail inspection-only with 10 findings,
     all at x = 198.12 mm. The app clips every sheet to the editor's 5 mm no-cut inset, but
     `borderWall` tested 0..203.2 mm. The host census had no inset mask, so it could not see this.
     With the mask and the app's spacing, the host reproduces the 10 findings.
   - Fix: the border test uses the bounding box of the valid mask (the clip). The wall search is tiered:
     1. a ≥ 60° crossing in the normal wall range;
     2. else ≥ 45° (the inspection accepts a tapering dead-end tip; it flags strips and thin tips);
     3. else a thicker wall, down to a hole 2 × minimum cut across;
     4. else the ring is drawn without its hole (solid).

     Solid rings measured on the astronaut census: 1 of 592 at 4 in, 0 of 2,613 at 8 in, 1 of 4,488
     at 10.37 in. A 60°-only rule made the whole first course under the top inset solid (39 rings at
     8 in), and was rejected.
   - On the Chainmail path only, consecutive output vertices closer than 2 µm are merged. Without this,
     the 3-decimal export folded a 48° tip apex into a 0.0003 mm spike, which the sheet check reported
     as touching contours (4 in; the source inspection was clean).
- **Result** (host, tablet-matched census: tablet palette, inset mask, spacing 0.45 mm):

  | Size | 586 findings | 587 findings | Independent check, 587 | Render 587 |
  |---|---|---|---|---|
  | 4 in | 500 | 0 | 0 | 1.4 s |
  | 8 in | 500 | 0 | 0 | 3.7 s |
  | 10.37 in | 500 | 0 | 0 | 6.3 s |

  - The default census palette at 8 in, and 3 in with and without the inset, also give 0 findings.
  - Vinyl on layers 2–6 is −1.1 % in total against 586 under the same inputs (31,060.5 →
    30,717.3 mm²). Per-layer swings of a few percent come from rings redistributing among the tone
    bands as the pitch opens.
  - The horn and border steps change vinyl by less than 0.4 % per layer, and the piece counts are
    unchanged.
  - The hole count on the lightest layer falls (992 → 599) because the widened channels merge waste
    pockets. No ring is lost.
  - Only the Chainmail path (`localCleanup`) reaches these changes.
- **Test:** `ChainmailWeave587Test`.
  - Lattice rules:
    - the opened pitch clears the gap, by at most +5 %;
    - adjacent courses still interlock;
    - a clear lattice is unchanged;
    - the near-tangent border ring is corrected at every wall in the luminance range;
    - interior and centred rings keep their wall.
  - Inset edge: a ring swept across the right inset edge always gets a clean wall, or is drawn solid.
    The 45° tier is used only where no 60° wall exists.
  - Production path as on the tablet (inset mask, spacing 0.45 mm) at 8 in:
    - no finding;
    - total vinyl within 3 % of 586;
    - each layer within 1 % of 587.
  - The same path at 4 in (the corner case): no finding.
  - It does not compile on 586, and on 586 the production part gives 500 findings.

### M1 — CI signing check (maintenance)

`.github/workflows/verify.yml` now compares the certificate in `VINYL_CI_DEBUG_KEYSTORE_BASE64` with the
release signing certificate (SHA-256 b997a84c…d2c0). On a mismatch it fails the main and release-branch
runs, instead of signing CI APKs with another key.

**Correction (2026-12-11).** The tagged version of this section (`v3.11.10-build587`, `b45726f`) said
that the secret installed on 2026-12-11 carries certificate 94c4be41…, and that main and release-branch
runs fail until it is replaced. That was wrong:
- **The secret is correct.** The check passed on main run 48808759237, the CI run of the release
  commit: the secret holds the release certificate b997a84c…d2c0. It was not changed.
- **The CI build does not use it.** The CI APKs of that run are signed ad9a1241…, and those of run
  48685567519 were signed 94c4be41…. The CI build ignores the installed keystore and signs with a
  temporary debug key that it creates on each run. 94c4be41… was one of those temporary keys, not the
  secret's certificate.
- **The published 587 APK is not affected.** It was built on the build host, not by CI, and is signed
  with the release certificate b997a84c…d2c0. Its SHA-256 (3d85ae0d…432b) is unchanged.
- **The cause is not yet diagnosed.** Most likely the Android Gradle Plugin looks for the debug keystore
  somewhere other than `$HOME/.android/debug.keystore`, where this step installs the secret. Build 588
  will make the CI build use the installed key, and check the certificate of the APK that CI actually
  builds. The comment in the signing step that repeats the 94c4be41… claim will be corrected with it.

## Measured but not changed

Each style below is measured and reproducible on the host with the tablet-matched census. No change
was made to it in 587; each is a candidate for the next phase.

| Style | Tablet 8 in | Host, tablet-matched | What remains |
|---|---|---|---|
| Fishnet | 117 narrow | 116 | self-necks and pair gaps across L02–L06 |
| Prismatic Contour Flow | 4 narrow | 8 | interior necks on L04, at (23.8, 36.0) and (111.2, 91.7) mm |
| ASCII | inspection-only | — | glyph strokes below the cut floor (a type-size decision, not a geometry repair) |
| TSP | inspection-only | — | "mixed blade and open drawing paths" advisory: a pen/blade product decision |
| Stained Glass at 2 in | — (the census runs at 8 in) | 4 (L04, L05) | self-necks 0.11–0.17 mm at the smallest size |
| Topographic at 10.37 in | — | 1 (586 corpus) | one self-neck, 0.18 mm |

None of these thresholds was relaxed, and no style was hidden or retired to raise the count.

## Device qualification

Samsung SM-T510 (TrebleDroid GSI, Android 13, 32-bit), the isolated perf build
(`com.halftonestudio.perf`, in-place update), the public astronaut fixture, app defaults.

- **First census, b7a12e8** (before the inset fix): 103 of 108 qualified. Confetti ×6 qualified;
  Chainmail was left with 10 narrow findings, all at x = 198.12 mm, the right edge of the editor's no-cut
  inset. That finding led to fix 4 above and to the census change (inset mask, spacing memory).
- **Final run, 4c4ef9d** (2026-12-11):
  - `DeviceRegression`: 36/36 cases plus the process-death scenario (b9set / b9check) pass.
  - All-style export census at 8 in: **108 styles, 104 qualified, 4 inspection-only, 0 failures**
    (586: 97 / 11 / 0). The four are Fishnet (0 / 117 / 1), Prismatic Contour Flow (0 / 4 / 0), ASCII and
    TSP, with the same counts as 586. Host file check 108/108 folders.
  - Cut files (SVG) of 101 styles are byte-identical to 586's tablet census. Only Chainmail and the six
    Confetti styles changed.
  - Independent check (JTS only) on the tablet's sheets of the seven fixed styles: 42 sheets, 0 findings.
    On 586's tablet sheets the same checker reports 123 findings for Chainmail and 2 for Confetti Round.
  - 17-style render bench, 8 in, one trial: 15 unchanged styles within run-to-run noise of 586 with
    identical artwork; Confetti Square 24.7 → 28.5 s, Chainmail 25.1 → 27.4 s.
  - Export preparation, Chainmail: 10.0 → 22.2 s. 586's inspector stopped at its finding cap and left
    5 sheets unverified; 587's sheets are clean and every sheet is inspected completely. Confetti
    preparation is faster for four of the six styles (for example Round 21.1 → 8.7 s).
  - 0 FATAL, ANR or OOM lines. Production app and the public Downloads listing unchanged.
- **R8 harness build** (`com.halftonestudio.r8h`): release R8 configuration plus keep rules for the test hooks,
  in-place update. `DeviceRegression` 36/36 plus the process-death scenario; 11 styles exported at 4 in,
  11/11 qualified, and **77/77 cut files byte-identical** to the perf build of the same source; 6/6
  bench artworks identical; 0 crash or linkage-error lines.
- Two earlier attempts on 4c4ef9d stalled because the tablet was on battery behind a PIN lock and the
  screen dozed; no result from them is used. `awake-run.sh` keeps the screen on for one run and waits
  for the owner to unlock the tablet.

## Tests

- `tests/run-v3-engineering-587-gate.sh` (mandatory manifest): `ConfettiDenseSheet587Test`,
  `ChainmailWeave587Test`. It needs JTS from `VINYL_JTS_JAR` or the Gradle cache, and exits 4 without
  it.
- Full gate manifest: 102/102 pass on a clean `git archive` tree of 4c4ef9d (39.8 min), the golden gate and
  `run-v3-engineering-587-gate` included.
