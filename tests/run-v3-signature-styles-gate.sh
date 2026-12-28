#!/usr/bin/env bash
# Builds 590 to 597: comic, painted, botanical, watercolor, feather, retro, graffiti, folk art, wildlife, water,
# craft, modern art, element, optical, mandala, Bauhaus, textile, craft, flowing pattern, ornament, fold, dye, world craft, festival and playground looks (style IDs 61-310 without the retired ones),
# and the picture of every style in the picker.
# Usage: run-v3-signature-styles-gate.sh [part/parts]   CI runs the parts side by side; without an argument every style runs.
set -Eeuo pipefail
part="${1:-1/1}";[[ "$part" =~ ^([1-9])/([1-9])$ ]] && ((BASH_REMATCH[1]<=BASH_REMATCH[2])) || { echo "usage: $0 [part/parts]" >&2; exit 2; }
k=${BASH_REMATCH[1]};of=${BASH_REMATCH[2]};at=0
cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.."
T="$(mktemp -d)";trap 'rm -rf "$T"' EXIT
javac -J-Xmx700m -nowarn -sourcepath app/src/main/java:tests:tests/vector-android-stubs:tests/android-host-stubs -d "$T" tests/signature/{SignatureStylesTest,SmallDiskMorphologyTest}.java tests/thumbnails/StyleThumbnailAssetTest.java 2>&1 | { grep -v '^Note:' || true; }
java -ea -cp "$T" com.halftonestudio.SmallDiskMorphologyTest
java -ea -Djava.awt.headless=true -Xmx256m -cp "$T" com.halftonestudio.StyleThumbnailAssetTest app/src/main/assets/style-thumbs
# 256 MB: the app has no large heap; every size and detail level must fit an ordinary one.
rc=0
for batch in "61 65;66 67;72 74;76 77" "78 78;79 79;80 82;83 85" "86 92;93 99;100 107;108 115" "116 120;121 125;126 130;131 135" "136 142;143 148;149 154;155 160" "161 164;165 168;169 172;173 175" "176 179;180 183;184 187;188 190" "191 194;195 198;199 202;203 205" "206 209;210 213;214 217;218 220" "221 224;225 228;229 232;233 236" "237 240;241 244;245 248;249 252" "253 256;257 260;261 264;265 268" "269 272;273 276;277 280;281 284" "285 288;289 292;293 296;297 300" "301 304;305 307;308 310"; do
  ((++at%of==k%of)) || continue
  pids=();IFS=';' read -ra parts <<< "$batch"
  # shellcheck disable=SC2086
  for r in "${parts[@]}"; do java -ea -Djava.awt.headless=true -Xmx256m -cp "$T" com.halftonestudio.SignatureStylesTest $r & pids+=($!); done
  for p in "${pids[@]}"; do wait "$p" || rc=1; done
done
((rc)) || echo "PASS signature styles part $k of $of"
exit $rc
