# VinylStudio

**Current build:** versionName 3.11.8, versionCode 585, APK `VinylHalftoneStudio-v3.11.8-Product585.apk`.

VinylStudio is an Android app that turns photos into stacked, opaque vinyl cut sheets. Each color becomes one physical layer, exported as per-color SVG/DXF cut files (plus PNG/PDF artwork and an assembly guide) for cutting machines such as the Cricut Explore Air 2 on a 12 × 12 in mat.

> **Status:** build 585 (3.11.8) is an engineering-hardening release: every cut sheet (registration marks included) is limited to 11 × 11 in on every mat and cutter, Tonal Stencil and Weighted Stipple sheets are conditioned to the 0.254 mm cut floor, and project open/save, style switching and export review were made safer. Qualified on the SM-T510 tablet with the isolated perf build; Galaxy S22 Ultra and physical cutter checks remain separate.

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

## Automatic GitHub downloads

Push a new build (increment versionCode and versionName together) to main or a release/build-* branch. After the full qualification job succeeds, CI verifies the debug APK identity/signature, creates the exact-commit source ZIP and verified TransferKit, and publishes a development prerelease with SHA256SUMS.txt and release notes. Pull requests and failed builds never publish; previously published versions are not overwritten. See [Releases](https://github.com/aaronmiller2012/vinylstudio/releases).

For in-place updates, configure the optional repository Actions secret VINYL_CI_DEBUG_KEYSTORE_BASE64 with the base64 of your existing development debug.keystore (standard androiddebugkey alias/password). Never commit signing keys. Without it each runner may use a different development signing key; back up projects before uninstalling an incompatible APK. These downloads are not production-signed Play Store builds.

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
