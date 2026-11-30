# VinylStudio

**Current build:** versionName 3.11.0, versionCode 576, APK `VinylHalftoneStudio-v3.11.0-Product576.apk`.

VinylStudio is an Android app that turns photos into stacked, opaque vinyl cut sheets. Each color becomes one physical layer, exported as per-color SVG/DXF cut files (plus PNG/PDF artwork and an assembly guide) for cutting machines such as the Cricut Explore Air 2 on a 12 × 12 in mat.

> **Status:** build 576 (3.11.0) audit release candidate, based on public build 573 plus the project-integrity audit and SVG fill-rule parity fixes. Candidate CI and device qualification are required. Last recorded device qualification: build 572. Cricut Design Space, Silhouette Studio and physical cutter qualification are outstanding. The debug APK is a development build.

## Features

- Import from the photo picker, Share or "Open with"; crop and Snip (polygon cut-out).
- 100+ style tiles, including eight portrait maze styles that generate inside crops, circles and Snips, each a verified perfect maze: CMYK/spot halftones, line art, engraving, linocut, tessellations, layered cells, Prismatic ribbons, organic flow and more.
- Photo-derived palettes (OKLab analysis) mapped to physical vinyl colors.
- Cut-safety preflight against the material's minimum cut width and weed gap; unverified sheets need explicit review.
- One verified export bundle: Send to Cricut, Save SVGs / Save DXFs (one file per layer, read back and checksum-checked), cut ZIP (SVG and DXF R13) and Share, all from the same bytes; registration marks, and mat-fit checks that refuse exports that do not fit.
- No network access, no analytics, no accounts. Projects stay on the device.

## Requirements

- JDK 17+ (CI uses 21)
- Android SDK with platform 36 (`ANDROID_HOME` set)
- Python 3 for the gate scripts

## Build

```bash
./gradlew --no-daemon :app:assembleDebug
```

Release builds (`assembleRelease` / `bundleRelease`) are deliberately fail-closed. They need a public `VINYL_PRIVACY_URL` and the `VINYL_RELEASE_*` signing variables.

## Test

```bash
python3 -I tests/check-gate-manifest.py              # gate list consistency
bash tests/run-v3-host-gate.sh                       # one host gate
./gradlew --no-daemon :app:testDebugUnitTest :app:lintDebug
```

The full list of mandatory gates is in `tests/gates.manifest`, and CI (`.github/workflows/verify.yml`) runs all of them. Host gates compile engines directly against JTS 1.20.0. Set `VINYL_JTS_JAR`, or let the scripts find it in the Gradle cache.

## Documentation

- `docs/ARCHITECTURE.md`: code map
- `docs/RENDER_PIPELINE.md`: render pipeline
- `docs/CUT_SAFETY.md`: cut-safety rules
- `docs/QUALITY_GATES.md`: test gates
- `docs/ROADMAP.md`: plan
- `docs/DECISIONS/`: architecture decision records
- `docs/RELEASE-NOTES.md`: historical per-build notes
- `CHANGELOG.md`

## Third-party

Uses the LocationTech JTS Topology Suite 1.20.0 (EPL-2.0 / EDL-1.0). See `legal/JTS-NOTICE.md`.
