#!/usr/bin/env bash
# 573 stabilization gate. S1: Stained Glass panes stay simple polygons for uncropped, circle,
# Snip and transparent inputs at 6 and 11 in, through generate → cut preparation → export source
# inspection (572 refused these exports as self-intersecting).
set -Eeuo pipefail
cd "$(dirname "$0")/.."
python3 tests/check-current-release.py >/dev/null
T=$(mktemp -d); trap 'rm -rf "$T"' EXIT
javac -J-Xmx900m -nowarn --release 17 -sourcepath app/src/main/java:tests/android-host-stubs -d "$T" \
  tests/S573StainedGlassSimplePaneTest.java tests/export/ExportQualificationMatrix.java tests/maze/MazeRender.java \
  tests/{V3ExportBundleTest,V3ExportSheetContractTest,V3AllStyleExportMatrixTest,SuiteExportCall}.java 2>&1 | { grep -v '^Note:' || true; }
java -ea -Xmx1200m -Djava.awt.headless=true -cp "$T" com.halftonestudio.S573StainedGlassSimplePaneTest tests/m4/photos
printf 'PASS 573 stabilization gate\n'
