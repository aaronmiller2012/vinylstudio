#!/usr/bin/env bash
# Redraws the style picker pictures (app/src/main/assets/style-thumbs) with the real style engines, from the
# CC0 cat photo in tests/m4/photos. Run it after adding a style or changing its look, then look at the result.
# Usage: tests/run-style-thumbnails.sh [output folder]   (default: the app's own folder)
set -Eeuo pipefail
cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.."
OUT="${1:-app/src/main/assets/style-thumbs}"
T="$(mktemp -d)";trap 'rm -rf "$T"' EXIT
JAR="${VINYL_JTS_JAR:-$(find "${GRADLE_USER_HOME:-$HOME/.gradle}/caches" -type f -name jts-core-1.20.0.jar -print -quit)}"
[[ -f "$JAR" ]] || { echo 'jts-core-1.20.0.jar not found; build the app once or set VINYL_JTS_JAR' >&2; exit 1; }
mkdir -p "$OUT"
javac -J-Xmx700m -nowarn -cp "$JAR" -sourcepath app/src/main/java:tests:tests/vector-android-stubs:tests/android-host-stubs -d "$T" tests/thumbnails/StyleThumbnailGen.java 2>&1 | { grep -v '^Note:' || true; }
pids=()
for part in "multilayer" "shape line single art" "maze signature tess"; do
  # shellcheck disable=SC2086
  java -Djava.awt.headless=true -Xmx700m -cp "$T:$JAR" com.halftonestudio.StyleThumbnailGen tests/m4/photos/chelsea.png "$OUT" - $part & pids+=($!)
done
rc=0;for p in "${pids[@]}"; do wait "$p" || rc=1; done
exit $rc
