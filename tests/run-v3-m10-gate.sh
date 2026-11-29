#!/usr/bin/env bash
# Build 571 (3.9.0) M10 release gate: geometry, performance, artwork quality and reliability milestone.
#  1. CutMaskConditionerTest: source-level sheet conditioning (close -> open -> pinch merging) judged by the
#     export inspector on synthetic X pinches, slivers, necks, knight's-move gaps; only adds vinyl, stays in
#     the artwork, deterministic; exact feature transform; separate mode keeps a full weed gap.
#  2. M10OrganicGeometryTest: REAL engines with the editor's 5 mm inset mask and the default material —
#     Camo x4, Text, Banknote, Truchet, Low Poly, Glass: zero final findings at 4/6 in; Quilling, Marbled,
#     Quilled Marbling, Poster: a handful at most; Tessellation layouts: no overlapping tiles at 6/11 in;
#     Chainmail: narrow holes filled; never a contact/crossing/overlap; deterministic.
#  3. MazeThumbnailTest: embedded picker thumbnails equal the real engines' output; individual; fallback
#     never cached.
#  4. MazeEndpointTest: optional manual start/finish on every maze style, rectangle and circle crop; exported
#     cut geometry still solved by flood fill; Vortex centre finish; Hidden unchanged; persistence values.
#  5. MazeCertificationTest: retries ranked by complete inspection (no 64-cap ties); explicit status.
#  6. M10MeasurementBudgetTest: cut-measurement footprint section is device-speed independent (F1).
#  7. M10MatLayoutTest: production marked SVGs at 11 in, corners vs above-and-below vs the 12 x 12 / 12 x 24
#     mats; the advisor recommends the layout that fits; identical marks on every layer.
set -Eeuo pipefail
cd "$(dirname "$0")/.."
T=$(mktemp -d); trap 'rm -rf "$T"' EXIT
CACHE="${GRADLE_USER_HOME:-$HOME/.gradle}/caches/modules-2/files-2.1/org.locationtech.jts/jts-core/1.20.0"
JAR="${VINYL_JTS_JAR:-}"
if [[ -z "$JAR" && -d "$CACHE" ]]; then JAR="$(find "$CACHE" -type f -name jts-core-1.20.0.jar -print -quit)"; fi
if [[ -z "$JAR" ]]; then JAR="$T/jts-core-1.20.0.jar";curl -fL --retry 2 --connect-timeout 15 --max-time 120 'https://repo.maven.apache.org/maven2/org/locationtech/jts/jts-core/1.20.0/jts-core-1.20.0.jar' -o "$JAR"; fi
printf '%s  %s\n' '6a783d8f9dba3d3cf7265435f134402f63c05838aa6cbcc4297ad3a5b2842baf' "$JAR" | sha256sum -c - >/dev/null
javac -J-Xmx900m -nowarn -cp "$JAR" -sourcepath app/src/main/java:tests:tests/m10:tests/maze -d "$T" \
  tests/vector-android-stubs/android/graphics/{Path,Matrix}.java \
  tests/m10/{CutMaskConditionerTest,M10OrganicGeometryTest,MazeThumbnailTest,M10MeasurementBudgetTest,M10MatLayoutTest}.java \
  tests/maze/{MazeEndpointTest,MazeCertificationTest,MazeEngineGateTest,MazeRender}.java tests/M4ArtBench.java \
  app/src/main/java/com/halftonestudio/JtsVectorBooleanBackend.java 2>&1 | { grep -v '^Note:' || true; }
java -ea -Xmx900m -cp "$T" com.halftonestudio.CutMaskConditionerTest
java -ea -Xmx1500m -Djava.awt.headless=true -cp "$T:$JAR" com.halftonestudio.M10OrganicGeometryTest
java -ea -Xmx900m -cp "$T" com.halftonestudio.MazeThumbnailTest
java -ea -Xmx1500m -Djava.awt.headless=true -cp "$T:$JAR" com.halftonestudio.MazeEndpointTest tests/m4/photos
java -ea -Xmx1200m -Djava.awt.headless=true -cp "$T" com.halftonestudio.MazeCertificationTest tests/m4/photos
java -ea -Xmx1500m -Djava.awt.headless=true -cp "$T:$JAR" com.halftonestudio.M10MeasurementBudgetTest
java -ea -Xmx1500m -Djava.awt.headless=true -cp "$T:$JAR" com.halftonestudio.M10MatLayoutTest
printf 'PASS M10 (build 571) gate: cut conditioning, organic geometry, maze thumbnails/endpoints/certification, measurement budget, mat layout\n'
