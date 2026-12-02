# Tessellation diagnostic results — 2026-12-02

Source commit d546a12b5e6f468976ad846fe5bef1660b89c96b; GitHub Actions [run 46919692724](https://github.com/aaronmiller2012/vinylstudio/actions/runs/46919692724), tessellation job 143597379168. Both jobs passed. CSV is extracted from the job log, not a new render; validated all 84 unique active-pattern/width pairs and completion marker. Diagnostic-on and diagnostic-off SVG equality and contour count parity passed in every case.

Fixture: synthetic oval portrait, detail 80, default options, widths 101.6/203.2/279.4 mm (4/8/11 in). These widths do not imply that the tall artwork including registration fits a square mat. Raw engine results only, not cut-prepared geometry or a physical cut.

Totals: 234 duplicate, 143592 page rejected, 81749 no sample, 1008 exposed base, 3367 inset rejected, 3046 empty clip, 63332 emitted tiles, 63391 emitted overlay contours. Attempted overlays = 66378; empty clip rate 4.59%. Contours are not necessarily independent pieces. Page/no-sample and exposed-base counts must not be interpreted as manufacturing defects.

| Pattern | Inset rejected | Empty clip | Emitted tiles | Empty / attempted |
|---|---:|---:|---:|---:|
| Triangular Ribbon Weave | 1900 | 405 | 3501 | 10.37% |
| Isometric Ribbon Cubes | 0 | 360 | 2643 | 11.99% |
| Kisrhombille (30-60-90) | 0 | 214 | 2596 | 7.62% |
| Tetrakis square | 0 | 202 | 2652 | 7.08% |
| Triakis triangular | 0 | 177 | 2779 | 5.99% |
| Equilateral triangles | 0 | 163 | 2783 | 5.53% |
| Rhombitrihexagonal | 34 | 129 | 2764 | 4.46% |
| Deltoidal trihexagonal | 0 | 113 | 2795 | 3.89% |

Triangular Ribbon Weave alone has 1900 inset rejects (56.4% of all inset rejects), plus 405 empty clips. Start with an outcome trace separating no geometric intersection from minimum-width/area rejection and post-clip safety rejection. Isometric Ribbon Cubes is the next priority by empty count. Report losses relative to actual subject-intersecting cells; do not recover invalid geometry simply to improve the count. Do not change defaults from this synthetic result.

Editor job 143597379947: M3 state gate and Fix14 tonal source contracts passed. New pure regression assertions: 326858 slider endpoints, 10 edit transactions, 26000 CMYK accent bank, 7003 specialty hue memory, 12000 named palette snapshot, 9000 tonal saved hue, 10003 tessellation diagnostics; total 390874. These are not equivalent to that many independent device cases. Full release workflow 46919692486 was still in progress when reviewed. No APK or physical qualification claimed.
