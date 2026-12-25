#!/usr/bin/env bash
# Build 589: guided tour on the demo photo, illustrated Tips & Tricks, one-time hint cards.
# See docs/engineering/ENGINEERING-589.md.
set -Eeuo pipefail
cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.."
printf '\n===== 589 GUIDED TOUR GATE =====\n'
TMP="$(mktemp -d)"; trap 'rm -rf -- "$TMP"' EXIT
javac -nowarn -sourcepath app/src/main/java:tests -d "$TMP" tests/{GuidedTourPlanTest,VinylGuidePolicyTest,ParseJavaSource}.java
java -ea -cp "$TMP" com.halftonestudio.GuidedTourPlanTest
java -ea -cp "$TMP" com.halftonestudio.VinylGuidePolicyTest
java -cp "$TMP" ParseJavaSource app/src/main/java/com/halftonestudio/{GuidedTour,CoachOverlay,GuideArt}.java
python3 tests/check-v25449-guide.py
printf '\nPASS 589 guided tour gate\n'
