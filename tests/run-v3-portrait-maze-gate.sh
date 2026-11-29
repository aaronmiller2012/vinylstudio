#!/usr/bin/env bash
# Maze engines (build 570): topology at 2–11 in, input policy (inset/crop/Snip/transparency root cause),
# and the maze-engine quality gate (8 styles x 10 artwork-preparation cases on a real photograph:
# geometric solvability, no enclosed islands, domain containment, shared cut-safety validator,
# export equivalence, determinism).
set -Eeuo pipefail
cd "$(dirname "$0")/.."
T=$(mktemp -d); trap 'rm -rf "$T"' EXIT
javac -J-Xmx900m -nowarn --release 17 -sourcepath app/src/main/java -d "$T" \
  tests/PerfectPortraitMazeTest.java tests/MazeInputPolicyTest.java tests/maze/MazeEngineGateTest.java tests/maze/MazeRender.java 2>&1 | { grep -v '^Note:' || true; }
java -ea -Xmx1g -cp "$T" com.halftonestudio.PerfectPortraitMazeTest
java -ea -Xmx1g -cp "$T" com.halftonestudio.MazeInputPolicyTest
java -ea -Xmx1500m -Djava.awt.headless=true -cp "$T" com.halftonestudio.MazeEngineGateTest tests/m4/photos
