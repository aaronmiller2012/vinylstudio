#!/usr/bin/env bash
# Build 587 engineering cycle: one executable regression per corrected defect, on production code
# paths with fixed fixtures. See docs/engineering/ENGINEERING-587.md.
set -Eeuo pipefail
cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.."
printf '\n===== 587 ENGINEERING GATE =====\n'
TMP="$(mktemp -d)"; trap 'rm -rf -- "$TMP"' EXIT
# The cut stage needs JTS: the pinned jar CI provides (VINYL_JTS_JAR), else the local Gradle cache.
JTS="${VINYL_JTS_JAR:-}"
[[ -n "$JTS" ]] || JTS="$(find "${GRADLE_USER_HOME:-$HOME/.gradle}/caches" -name 'jts-core-1.20.0.jar' 2>/dev/null | head -n 1 || true)"
[[ -n "$JTS" && -f "$JTS" ]] || { echo 'JTS 1.20.0 jar unavailable (set VINYL_JTS_JAR)' >&2; exit 4; }
javac -nowarn -J-Xmx1200m -cp "$JTS" -sourcepath app/src/main/java:tests/android-host-stubs -d "$TMP" \
  tests/ConfettiDenseSheet587Test.java tests/ChainmailWeave587Test.java tests/maze/MazeRender.java
java -ea -Djava.awt.headless=true -Xmx2500m -cp "$TMP:$JTS" com.halftonestudio.ConfettiDenseSheet587Test tests/m4/photos
java -ea -Djava.awt.headless=true -Xmx2500m -cp "$TMP:$JTS" com.halftonestudio.ChainmailWeave587Test tests/m4/photos
printf '\nPASS 587 engineering gate\n'
