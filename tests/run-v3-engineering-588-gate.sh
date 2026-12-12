#!/usr/bin/env bash
# Build 588 (final): Stained Glass Pane detail on one image-aware hierarchy, and the CI signing fix.
# See docs/engineering/ENGINEERING-588.md.
set -Eeuo pipefail
cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.."
printf '\n===== 588 ENGINEERING GATE =====\n'
TMP="$(mktemp -d)"; trap 'rm -rf -- "$TMP"' EXIT
# The cut stage needs JTS: the pinned jar CI provides (VINYL_JTS_JAR), else the local Gradle cache.
JTS="${VINYL_JTS_JAR:-}"
[[ -n "$JTS" ]] || JTS="$(find "${GRADLE_USER_HOME:-$HOME/.gradle}/caches" -name 'jts-core-1.20.0.jar' 2>/dev/null | head -n 1 || true)"
[[ -n "$JTS" && -f "$JTS" ]] || { echo 'JTS 1.20.0 jar unavailable (set VINYL_JTS_JAR)' >&2; exit 4; }
javac -nowarn -J-Xmx1200m -cp "$JTS" -sourcepath app/src/main/java:tests/android-host-stubs -d "$TMP" \
  tests/StainedGlass588Test.java tests/StainedGlassPortraitRC79Test.java
java -ea -Djava.awt.headless=true -Xmx2000m -cp "$TMP:$JTS" com.halftonestudio.StainedGlass588Test tests/m4/photos
java -ea -Djava.awt.headless=true -Xmx2000m -cp "$TMP:$JTS" com.halftonestudio.StainedGlassPortraitRC79Test tests/m4/photos
python3 tests/check-ci-signing-588.py
printf '\nPASS 588 engineering gate\n'
