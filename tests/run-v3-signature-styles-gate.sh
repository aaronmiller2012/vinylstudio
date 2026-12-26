#!/usr/bin/env bash
# Build 590: Comic Ink, Pop Art Comic, painted strokes and botanical looks (style IDs 61, 62, 65-67, 72, 74),
# and the picture of every style in the picker.
set -Eeuo pipefail
cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.."
T="$(mktemp -d)";trap 'rm -rf "$T"' EXIT
javac -J-Xmx700m -nowarn -sourcepath app/src/main/java:tests:tests/vector-android-stubs:tests/android-host-stubs -d "$T" tests/signature/{SignatureStylesTest,SmallDiskMorphologyTest}.java tests/thumbnails/StyleThumbnailAssetTest.java 2>&1 | { grep -v '^Note:' || true; }
java -ea -cp "$T" com.halftonestudio.SmallDiskMorphologyTest
java -ea -Djava.awt.headless=true -Xmx256m -cp "$T" com.halftonestudio.StyleThumbnailAssetTest app/src/main/assets/style-thumbs
# 256 MB: the app has no large heap; every size and detail level must fit an ordinary one.
pids=()
for r in "61 65" "66 67" "72 74"; do java -ea -Djava.awt.headless=true -Xmx256m -cp "$T" com.halftonestudio.SignatureStylesTest $r & pids+=($!); done
rc=0;for p in "${pids[@]}"; do wait "$p" || rc=1; done
exit $rc
