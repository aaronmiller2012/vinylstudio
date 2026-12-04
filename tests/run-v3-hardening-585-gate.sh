#!/usr/bin/env bash
# Build 585 engineering hardening: one regression per fixed audit finding. Every Java test
# here fails on build 584 (behaviour or missing API) and passes on 585; see
# MULTI-AGENT-CODE-AUDIT for the finding IDs.
set -Eeuo pipefail
cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.."
printf '\n===== 585 HARDENING GATE =====\n'
TMP="$(mktemp -d)"; trap 'rm -rf -- "$TMP"' EXIT
JTS="$(find "${GRADLE_USER_HOME:-$HOME/.gradle}/caches" -name 'jts-core-1.20.0.jar' 2>/dev/null | head -n 1 || true)"
CP="$TMP${JTS:+:$JTS}"
TESTS=(ExportReview585Test StippleSheetGap585Test TonalSheetConditioning585Test ProjectOriginalOwner585Test TonalCircleFrame585Test FindingCap585Test InspectionOnlyName585Test TonalSnipEdge585Test StippleGridHash585Test)
SRC=(); for t in "${TESTS[@]}"; do SRC+=("tests/$t.java"); done
javac -nowarn -J-Xmx900m -cp "$CP" -sourcepath app/src/main/java:tests/android-host-stubs -d "$TMP" "${SRC[@]}"
for t in "${TESTS[@]}"; do
  java -ea -Djava.awt.headless=true -Xmx1200m -cp "$CP" "com.halftonestudio.$t"
done
python3 tests/check-hardening-585.py
printf '\nPASS 585 hardening gate\n'
