#!/usr/bin/env bash
# Build 572 (3.10.0) release gate: export repair, direct SVG/DXF saving and Cricut handoff.
#  1. Build570MazeZipRegressionTest: replays the confirmed 570 "Unsafe cut ZIP member" layout on real
#     maze renders (the verifier must still reject it), then runs the 572 production assembly for all
#     eight mazes, SVG and DXF: ZIP verifies, references carry reference roles and never reach the
#     physical-sheet list, a share from the ZIP, or a direct save.
#  2. V3ExportBundleTest: explicit file roles; sealed disk-backed bundle shared by ZIP / direct files /
#     share copies (identical bytes); fail-closed ZIP verification (traversal, nesting, duplicates,
#     unlisted or missing members, manifest hash/size/position, CRC, truncation, empty sheets, mixed
#     formats by role); legacy archives; multi-file publication under provider faults (low space, null
#     stream, mid-write failure, truncation, zero/altered read-back, cancellation, no overwrite);
#     Cricut plan (one upload xor separate sheets, shared colors, 5,000 budget, inspection-only, DXF);
#     specific failure text; path-free diagnostics.
#  3. ExportQualificationMatrix (gate mode): every selectable registry style through render → cut prep →
#     inspection → SuiteExportWriter → bundle → ZIP → read-back → direct save → share → Cricut plan, for
#     Cricut SVG, Silhouette Basic DXF and generic SVG; standard/tessellation/cell/stencil families; the
#     11 in mat contract. No FAIL rows allowed; all eight mazes must qualify for SVG and DXF.
#  4. (582) ArtworkExportLayoutHostTest and PngPhysicalSize582Test: PNG/PDF artwork documents at
#     physical size; the PNG declares its pixel density (pHYs) so it prints at the board size.
set -Eeuo pipefail
cd "$(dirname "$0")/.."
T=$(mktemp -d); MATRIX="${VINYL_MATRIX_OUT:-$T/matrix.tsv}"; trap 'rm -rf "$T"' EXIT
python3 tests/check-current-release.py >/dev/null
javac -J-Xmx900m -nowarn --release 17 -sourcepath app/src/main/java:tests/android-host-stubs -d "$T" \
  tests/export/{Build570MazeZipRegressionTest,ExportQualificationMatrix}.java tests/maze/MazeRender.java \
  tests/{V3ExportBundleTest,V3ExportSheetContractTest,V3AllStyleExportMatrixTest,SuiteExportCall}.java 2>&1 | { grep -v '^Note:' || true; }
java -ea -Xmx1200m -Djava.awt.headless=true -cp "$T" com.halftonestudio.Build570MazeZipRegressionTest tests/m4/photos
java -ea -Xmx1g -cp "$T" com.halftonestudio.V3ExportBundleTest
java -ea -Xmx1500m -Djava.awt.headless=true -cp "$T" com.halftonestudio.ExportQualificationMatrix tests/m4/photos "$MATRIX" gate | tail -4
# 582: PNG/PDF artwork documents keep physical size (layout limits; PNG declares its density).
mkdir -p "$T/doc"
javac -J-Xmx256m -nowarn -sourcepath app/src/main/java:tests -d "$T/doc" tests/ArtworkExportLayoutHostTest.java tests/PngPhysicalSize582Test.java
java -ea -cp "$T/doc" com.halftonestudio.ArtworkExportLayoutHostTest
java -ea -Djava.awt.headless=true -cp "$T/doc" com.halftonestudio.PngPhysicalSize582Test
printf 'PASS 572 export gate: 570 maze ZIP regression, bundle/roles/publication, all-style export qualification, artwork document size\n'
