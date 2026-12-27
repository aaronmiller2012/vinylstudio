#!/usr/bin/env bash
# Builds 590 to 596: comic, painted, botanical, watercolor, feather, retro, graffiti, folk art, wildlife, water,
# craft, modern art, element, optical, mandala, Bauhaus, textile, craft, flowing pattern, ornament, fold and dye looks (style IDs 61-220 without the retired ones),
# and the picture of every style in the picker.
set -Eeuo pipefail
cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.."
T="$(mktemp -d)";trap 'rm -rf "$T"' EXIT
javac -J-Xmx700m -nowarn -sourcepath app/src/main/java:tests:tests/vector-android-stubs:tests/android-host-stubs -d "$T" tests/signature/{SignatureStylesTest,SmallDiskMorphologyTest}.java tests/thumbnails/StyleThumbnailAssetTest.java 2>&1 | { grep -v '^Note:' || true; }
java -ea -cp "$T" com.halftonestudio.SmallDiskMorphologyTest
java -ea -Djava.awt.headless=true -Xmx256m -cp "$T" com.halftonestudio.StyleThumbnailAssetTest app/src/main/assets/style-thumbs
# 256 MB: the app has no large heap; every size and detail level must fit an ordinary one.
rc=0
for batch in "61 65;66 67;72 74;76 77" "78 78;79 79;80 82;83 85" "86 92;93 99;100 107;108 115" "116 120;121 125;126 130;131 135" "136 142;143 148;149 154;155 160" "161 164;165 168;169 172;173 175" "176 179;180 183;184 187;188 190" "191 194;195 198;199 202;203 205" "206 209;210 213;214 217;218 220"; do
  pids=();IFS=';' read -ra parts <<< "$batch"
  # shellcheck disable=SC2086
  for r in "${parts[@]}"; do java -ea -Djava.awt.headless=true -Xmx256m -cp "$T" com.halftonestudio.SignatureStylesTest $r & pids+=($!); done
  for p in "${pids[@]}"; do wait "$p" || rc=1; done
done
exit $rc
