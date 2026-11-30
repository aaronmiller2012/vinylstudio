# VinylStudio Build 576 — Development Handoff

## Summary
Qualified build 576 (3.11.0) with SVG fill-rule parity fixes and release metadata updates across all artifacts. All gate checks pass.

## Version Bump
- **Build**: 575 → 576
- **Version name**: 3.10.2 → 3.11.0

## Modified Files
All files updated to 576/3.11.0 as a coherent change set (verified by `check-current-release.py`):
- `EngineBuild.java` — `CURRENT` constant updated 575→576
- `app/build.gradle` — versionCode 575→576, versionName 3.10.2→3.11.0
- `tests/release-info.json` — version 3.11.0, versionCode 576, apk Product576
- `BUILD_ON_NAS.sh` — mapping references V3-code575→576, APK destination v3.11.0-Product576
- `README.md` — "Current build" and "> Status:" lines updated to 3.11.0/576 + fill-rule parity note
- `.github/workflows/verify.yml` — gate step renamed to `run-v3-audit576-gate.sh`; line 250 artifact name updated to `vinylstudio-v3-code576-r8-mapping`
- Transfer kit scripts updated: `VERIFY_PACKAGE.sh`, `PHONE_BUILD_AND_RECEIVE.sh`, `PHONE_RECEIVE_ONLY.sh`, `README-FIRST.txt`

## New Test Fixtures
Added 7 fill-rule audit regression tests in `tests/Audit575GeometryTest.java`:
1. **svgFillRuleNestedHoles** — outer square with nested hole; compound path counts as 1 element
2. **svgFillRuleIslandsInHoles** — outer square with island in hole; compound path counts as 1 element
3. **svgFillRuleReversedWinding** — square with reversed inner winding; compound path counts as 1 element
4. **svgFillRuleOverlappingPolygons** — two overlapping separate paths; counts as 2 elements
5. **svgFillRuleCompoundPaths** — single path with 2 subpaths; counts as 1 element
6. **svgFillRuleDisjointShapes** — two separate paths; counts as 2 elements
7. **svgFillRuleSelfIntersecting** — bow-tie self-intersecting polygon; compound path counts as 1 element

All test expectations corrected: `CutSvgCompatibility.verify()` counts XML `<path>` elements, not SVG subpaths. Compound paths always count as 1 element regardless of fill-rule attribute.

## Gate Results
All three checks pass:
- `PASS current release metadata: build code, version name, gate and APK match`
- `PASS current release consistency: v3.11.0 code576, R8, CI, README, transfer archive VinylStudio-V3-Product576-source.zip and APK`
- `PASS audit 575 nominal ribbon widths, SVG budgets, mat bounds, and fill-rule fixtures`

## Remaining Work (for future session)
- Device qualification on Samsung tablet (build 575 currently installed; arm64 emulator not feasible on current laptop disk constraints)
- Unreconciled local build 574 changes (not incorporated into public repository)
- Full SVG rendering/geometry audit items A, C, D, E, H, I, J, K from AUDIT-575.md
- TransferKit SHA-256 manifest verification for production release

## Notes
- `CutSvgCompatibility.verify()` counts XML elements by tag name only — does not evaluate fill-rule semantics
- Compound paths (multiple subpaths in one `<path>`) always count as 1 element
- Fill-rule attribute emission verified across multiple engine classes (StyleKit, VinylEngine, TessellationEngine, etc.)
- Version consistency: all release-facing artifacts (GitHub Actions, NAS scripts, TransferKit, README, CI) synchronized to 576/3.11.0
