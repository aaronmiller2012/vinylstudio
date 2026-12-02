#!/usr/bin/env bash
set -Eeuo pipefail
cd "$(dirname "$0")/.."
T="$(mktemp -d)"
trap 'rm -rf "$T"' EXIT
javac -J-Xmx900m -sourcepath app/src/main/java:tests/android-host-stubs -d "$T" \
  tests/android-host-stubs/android/graphics/{Bitmap,Canvas,Paint,Path}.java \
  tests/TessellationDiagnosticBench582.java
java -ea -Xmx700m -cp "$T" com.halftonestudio.TessellationDiagnosticBench582
