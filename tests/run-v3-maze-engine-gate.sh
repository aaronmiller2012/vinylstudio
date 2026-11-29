#!/usr/bin/env bash
# Build 570 maze-engine milestone gate (release gate).
#  1. MazeEngineGateTest: 8 maze styles x 10 artwork-preparation cases on a real photograph
#     (unmodified, circle, star Snip, internal hole, multiple Snips, disconnected regions, narrow neck,
#     concave boundary, narrow strip, transparent silhouette): geometric solvability through the cut
#     geometry, no inaccessible pockets, no enclosed wall islands, no vinyl outside the artwork, shared
#     StyleCutGeometryPreflight (export mode) with zero findings, export equivalence, determinism.
#  2. MazePhysicalSizeTest: every style at 2/4/6/8/11 in on a real photograph through VinylStyleSuite:
#     zero cut-safety findings, Cricut/Silhouette/generic SVG verification, DXF contour parity,
#     unmarked single-colour sheets fit the 12 x 12 mat, bounded cell count and wall complexity.
set -Eeuo pipefail
cd "$(dirname "$0")/.."
T=$(mktemp -d); trap 'rm -rf "$T"' EXIT
javac -J-Xmx900m -nowarn --release 17 -sourcepath app/src/main/java -d "$T" \
  tests/maze/MazeEngineGateTest.java tests/maze/MazePhysicalSizeTest.java tests/maze/MazeRender.java 2>&1 | { grep -v '^Note:' || true; }
java -ea -Xmx1500m -Djava.awt.headless=true -cp "$T" com.halftonestudio.MazeEngineGateTest tests/m4/photos
java -ea -Xmx1500m -Djava.awt.headless=true -cp "$T" com.halftonestudio.MazePhysicalSizeTest tests/m4/photos/astronaut.png
