#!/usr/bin/env bash
# Build 586 engineering cycle: one executable regression per confirmed defect. Each Java test
# runs production code (engine → cut stage → inspector, or the export/persistence path) and
# fails on build 585 (behaviour or missing API). See docs/engineering/ENGINEERING-586.md.
set -Eeuo pipefail
cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.."
printf '\n===== 586 ENGINEERING GATE =====\n'
TMP="$(mktemp -d)"; trap 'rm -rf -- "$TMP"' EXIT
# The tests compile the cut stage, which needs JTS: take the pinned jar CI provides (VINYL_JTS_JAR,
# from scripts/fetch-pinned-jts.sh), else the local Gradle cache, and stop if there is neither.
JTS="${VINYL_JTS_JAR:-}"
[[ -n "$JTS" ]] || JTS="$(find "${GRADLE_USER_HOME:-$HOME/.gradle}/caches" -name 'jts-core-1.20.0.jar' 2>/dev/null | head -n 1 || true)"
[[ -n "$JTS" && -f "$JTS" ]] || { echo 'JTS 1.20.0 jar unavailable (set VINYL_JTS_JAR)' >&2; exit 4; }
CP="$TMP:$JTS"
TESTS=(StainedGlass586Test LayeredCellEdge586Test TopographicRepair586Test)
SRC=(tests/census/CellCensus.java); for t in "${TESTS[@]}"; do SRC+=("tests/$t.java"); done
javac -nowarn -J-Xmx900m -cp "$CP" -sourcepath app/src/main/java:tests/android-host-stubs -d "$TMP" "${SRC[@]}"
for t in "${TESTS[@]}"; do
  java -ea -Djava.awt.headless=true -Xmx1500m -cp "$CP" "com.halftonestudio.$t" tests/m4/photos
done
# Spiral draws through android.graphics.Path: compile it with the vector Path/Matrix stubs, separately.
TMP2="$TMP/spiral"; mkdir -p "$TMP2"
javac -nowarn -J-Xmx900m -sourcepath app/src/main/java:tests/android-host-stubs -d "$TMP2" \
  tests/vector-android-stubs/android/graphics/{Path,Matrix}.java tests/SpiralGap586Test.java tests/StainedGlass586Test.java
java -ea -Djava.awt.headless=true -Xmx1500m -cp "$TMP2" com.halftonestudio.SpiralGap586Test tests/m4/photos
# Export panel readiness (UI): source guard; the behaviour runs on the device (DeviceRegression).
python3 tests/check-export-panel-readiness-586.py
printf '\nPASS 586 engineering gate\n'
