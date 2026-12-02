# VinylStudio — Claude Code engineering handoff (582 candidate)

## Start here

- Work on development/582-handoff; use the latest branch head, not the published APK or old zip. Evidence base d546a12b5e6f468976ad846fe5bef1660b89c96b.
- Release 581 branch head 3b36c1c9396a6fed416c4812344808d7a47bed06 remains untouched. Comparison to evidence base: merge base 5388bf9b124ec39fe0f21209c67885f3943309a4; ahead 11, behind 1. The release-only patch 3b36c1c is identical file-for-file and patch-for-patch to handoff commit 698f33e3ee2f485aeee5dee0c3a6190c8cf915f6 (DeviceRegression.java, ANDROID_FOCUS_ROOT_CAUSE_581.md, check-library-preview-on-android.sh). Do not reapply blindly. Recheck ancestry and content before integration; preserve both histories without overwriting the release.
- Metadata intentionally remains code 581/version 3.11.5 on the side branch. Do not publish under existing release identity. Reserve version increment and new release branch for a fully qualified integration candidate.
- Read docs/INTEGRATION_AUDIT_582.md, docs/TESSELLATION_ARTWORK_RESEARCH_582.md, docs/TESSELLATION_DIAGNOSTIC_RESULTS_582.md, docs/PRISMATIC_ADAPTIVE_RESULTS_2026-12-01.md, docs/ASCII_BUDGET_HANDOFF_582.md, docs/ASCII_SLIDER_LIMITS_582.md, docs/UI_SHELF_REFRESH_582.md, docs/SLIDER_ENDPOINT_AUDIT_582.md, docs/SLIDER_INPUT_HISTORY_582.md, docs/CMYK_ACCENT_BANK_582.md, docs/STYLE_HUE_MEMORY_582.md and docs/NAMED_PALETTE_SNAPSHOT_582.md. All are evidence and constraints, not a claim of full app qualification.
- Independent run 46919692724 green for both editor and tessellation. Full workflow 46919692486 was running at review. Earlier Android run compiled app and instrumentation, then failed host focus before crop opening. Final window dump showed Nexus Launcher ANR after teardown; this is a plausible contributor, not conclusive proof of focus ownership at the failure instant. The 3 GB AVD and targeted preflight recovery remain hypotheses until verified. Never weaken or skip real touch and library tests.

## Engineering order

P0 — release blockers and correctness. Fetch current CI results, capture exact failing test/logs, reproduce and fix without bypassing gates. Resolve crop focus with at-failure window/log evidence, distinguish onboarding/app ANR/launcher ANR; preserve true touch pixel checks and library save/reopen/repair. Run mandatory host gates, debug/perf compilation, lint and real Android device checks. On Galaxy S22 Ultra and SM-T510, check restored crop rotate and styled library thumbnail, save/reopen, snip after render, slider changes and history, registration refresh, hue/swatches/parked layers. Explicitly test newer code for stale render results after style/photo/project change, export during render, lifecycle restore. No user project data reset.

P1 — manufacture-safe rendering. Reproduce existing unsafe prismatic findings and ASCII cut budget failures. Follow the existing preflight and final cut-preparation code instead of adding a second incompatible safety system. Preserve the minimum control default .010 in (0.254 mm); this is a software lower bound, not proof of a material's cutability. Respect the user's 11-inch artboard limit, registration included, both dimensions, and actual selected mat. Cricut Explore Air 2 manufacturer maximum on 12x12 mat is 11.5x11.5 in; keep the stricter user limit. Test minimum width/neck, spacing, duplicate cuts, same-sheet overlap, valid holes, SVG/DXF unit parity, deterministic output and no stale or incomplete export. Distinguish intentionally layered overlap from illegal same-sheet cuts. Geometry validity or JTS minimum clearance alone is not a physical minimum-feature guarantee. Use topology-aware conditioning, independently measure neck/gap, and verify with scrap cuts before calling a material profile qualified.

P2 — portrait-quality experiments. Establish baseline using the 84-case diagnostic CSV and existing 144-render prismatic comparison. Focus Triangular Ribbon Weave and Isometric Ribbon Cubes. Isolate one change at a time: valid interior sample fallback for concave/masked tiles, edge-aware sampling, prismatic local sampler, then ribbon continuity. No combined adaptive flag promotion until separate trials pass. Preserve exact shared-edge tiling, swatch identities, the solid Snip base and retired pattern IDs. Expand to 2/4/8 swatches (9 for Poster), detail 0/50/100, 4/8/11 inches, sparse/disconnected/circle/rectangular masks, approved real portraits with glasses, shadows, highlights, hair. Compare identical palette, masks and sizes. Assess eye/mouth/nose/hair regions, SSIM/edge/OKLab plus operator feature scores and scrap-cut weedability. Maintain or improve quality per case; no new unsafe paths, no material complexity increase without documented benefit. No fabricated manual scores. Existing qualification/portrait-quality-results.csv is an incomplete historical 552/553 template, not current evidence.

P3 — interaction/persistence completion. Verify the recent patches using real gestures and accessibility actions, not only pure host tests. Check no-op touch keeps redo; one actual drag equals one undo; cancel/detach/drag-back behavior; keyboard and accessibility focus after refresh; hue reset after manual edits and reversible palette operations; 2–8 layer restoration, dormant swatches, CMYK 4–8 anchors, named palettes, manual/auto specialty project switches, exact visible RGB at save/reopen. No mounting-surface palette reordering, no hidden Advanced controls, no reintroducing retired styles. Investigate inverse HSV quantization only if reproducible: preserve exact selected color at its chosen reference angle, avoid cumulative rounding, keep backward-compatible state.

P4 — release engineering. Compare against last verified working baseline and current 581 branch; run full CI and required device/emulator suite, confirm library/crop gates, render and export regression matrix, lint, debug/release build, source/transfer kit verification, SHA256, and exact versionCode/EngineBuild consistency. Do not label a build production-ready on host tests alone. Publish only after qualification and explicit release integration, never overwrite an immutable existing release. Record APK, source commit, test evidence, known limitations, and rollback.

## Commands / evidence

    bash tests/run-v3-m3-editor-state-gate.sh
    bash tests/run-tessellation-diagnostic-582.sh
    bash tests/run-tessellation-reference-gate.sh
    bash tests/run-prismatic-adaptive-quality-bench.sh /tmp/prismatic-ab
    bash scripts/check-library-preview-on-android.sh

Last command is a dedicated emulator test harness; do not run its app-reset operations against a physical user's device. Use existing device tooling for isolated .perf test runs. Full qualification includes all gates in .github/workflows/verify.yml and BUILD_ON_NAS.sh, not just the five commands above.

## Research references

- Cricut Explore Air 2 Quick Start: https://help.cricut.com/hc/en-us/articles/26296804719511-Cricut-Explore-Air-2-Quick-Start-Guide
- Hausner, Simulating Decorative Mosaics, DOI 10.1145/383259.383327: https://dblp.org/rec/conf/siggraph/Hausner01.html (feature alignment inspiration, not license to distort an exact tiling).
- JTS 1.20 MinimumClearance: https://locationtech.github.io/jts/javadoc/org/locationtech/jts/precision/MinimumClearance.html (geometric robustness metric, not cutter validation).
- JTS FAQ: https://locationtech.github.io/jts/jts-faq.html (precision and topology robustness).

Prioritize confirmed defects, isolate changes in reviewable commits, preserve the baseline and record evidence. No large speculative rewrite solely to spend token budget. At every milestone, report what was changed, exact pass/fail evidence, outstanding risks, and the next dependency.


## Final qualification checkpoint (2026-12-02)

Evidence commit 4832723c238b6074f4c290f03518754f1cf666ea: independent workflow [46920455235](https://github.com/aaronmiller2012/vinylstudio/actions/runs/46920455235) passed; full workflow [46920455347](https://github.com/aaronmiller2012/vinylstudio/actions/runs/46920455347) failed only at the first reported host gate, Perceptual swatch regression. Both recent Android jobs passed, including real crop rotation/pixel/cancel and styled library preview/save/reopen/repair cases. Verified exact instrumentation results from job 143600111075. The earlier launcher recovery changes correlate with success; they do not independently prove the root cause.

The perceptual gate's four Java checks passed. Its old inline Python assertion expected a direct clone of specialty swatches, superseded by NamedPaletteSnapshot. Updated to require detached manual and render-ready automatic capture, physical-slot mapping and 8/9-slot bounds. The legacy Fix15 tonal-order guard also expected the former saved-palette call; updated to preserve separate displayed-color and base-color mapping contracts. Added both the perceptual gate and Fix15 check to the independent diagnostic workflow so failures surface early. No production code, geometry, thresholds, release identity or publication conditions changed in this checkpoint. Verify the newly triggered workflow; full host qualification must pass before publication. Later full-gate failures may still emerge because the runner stops on the first failure.

Handoff preparation is complete enough to start engineering; release qualification is NOT complete. Physical S22 Ultra/tablet and cutter tests remain open. Do not claim APK readiness until all required gates actually pass.
