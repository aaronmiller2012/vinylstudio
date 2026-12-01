#!/usr/bin/env bash
# Report-only A/B benchmark; not a substitute for mandatory cutter gates.
set -Eeuo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
[[ $# -ge 1 && $# -le 2 ]] || { echo "Usage: $0 OUT_DIR [PHOTO_DIR]" >&2; exit 2; }
T="$(mktemp -d)"; trap 'rm -rf "$T"' EXIT
JAR="$T/jts-core-1.20.0.jar"
bash scripts/fetch-pinned-jts.sh "$JAR"
javac -J-Xmx850m -cp "$JAR" -sourcepath app/src/main/java:tests:tests/android-host-stubs -d "$T" \
    tests/PrismaticAdaptiveQualityBench.java tests/M4ArtBench.java tests/M5Fixtures.java \
    app/src/main/java/com/halftonestudio/JtsVectorBooleanBackend.java
java -Djava.awt.headless=true -Dprismatic.smoke="${PRISMATIC_SMOKE:-false}" \
    -Dprismatic.fixture="${PRISMATIC_FIXTURE:-}" \
    -Dm4.min="${VINYL_MIN_MM:-0.8}" -Dm4.bridge="${VINYL_GAP_MM:-0.5}" \
    -ea -Xmx1500m -cp "$T:$JAR" com.halftonestudio.PrismaticAdaptiveQualityBench "$@"
