#!/usr/bin/env bash
set -Eeuo pipefail
cd "$(dirname "$0")/.."
python3 tests/check-current-release.py
python3 tests/check-library-preview577.py
python3 tests/check-next-preview-reliability.py
python3 tests/check-v3-release-consistency.py
T=$(mktemp -d); trap 'rm -rf "$T"' EXIT
javac -J-Xmx512m --release 17 -sourcepath app/src/main/java:tests/android-host-stubs -d "$T" tests/Audit575GeometryTest.java tests/RasterPreviewLayoutHostTest.java
java -ea -Xmx512m -cp "$T" com.halftonestudio.RasterPreviewLayoutHostTest
java -ea -Xmx512m -cp "$T" com.halftonestudio.Audit575GeometryTest
