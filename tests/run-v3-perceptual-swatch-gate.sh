#!/usr/bin/env bash
set -Eeuo pipefail
cd "$(dirname "$0")/.."
T="$(mktemp -d)"; trap 'rm -rf "$T"' EXIT
javac -J-Xmx750m -sourcepath app/src/main/java:tests -d "$T" tests/V3PerceptualSwatchRepairTest.java tests/RC100PaletteOrganizationTest.java tests/SavedVinylPaletteLibraryTest.java tests/NewStylePalettePresetsTest.java
for test in V3PerceptualSwatchRepairTest RC100PaletteOrganizationTest NewStylePalettePresetsTest; do java -ea -Xmx850m -cp "$T" "com.halftonestudio.$test"; done
java -ea -cp "$T" SavedVinylPaletteLibraryTest
python3 - <<'PY'
from pathlib import Path
s=Path('app/src/main/java/com/halftonestudio/StudioActivity.java').read_text()
assert 'if(a.length()!=8&&a.length()!=9)continue;' in s
# Manual and photo-auto specialty palettes use a detached snapshot of 9 physical slots.
capture=s.split('private int[] currentPaletteBases(){',1)[1].split('private void promptSaveNamedPalette()',1)[0]
assert 'if(newStyleActive()){' in capture
assert 'NamedPaletteSnapshot.capture(newStyleColors,false,false,null,null)' in capture
assert 'if(!specialtyFinalReady())return null;' in capture
assert 'NewStyleColorSlots.slot(newStyleId,layer.name,i)' in capture
assert 'NamedPaletteSnapshot.capture(newStyleColors,true,true,slots,colors)' in capture
policy=Path('app/src/main/java/com/halftonestudio/NamedPaletteSnapshot.java').read_text()
assert 'current.length!=8&&current.length!=9' in policy
assert 'int[] copy=current.clone();' in policy
assert 'if(!ready)return null;' in policy
# Gallery previews and apply share one saved-palette mapping (582 P1 #7: apply also takes the
# hue bases, through the same savedNewStyleState that savedNewStyleColors returns).
assert s.count('savedNewStyleColors(')>=3
assert 'return savedNewStyleState(saved,reversed).visible;' in s
assert 'NamedPaletteHue.State state=savedNewStyleState(entry,reversed);' in s
assert 'OpaqueOverlayPaletteMapping.saved(Arrays.copyOf(saved.baseColors,8)' in s
assert 'newStylePresetForKey(key,base)' in s
assert 'if(!newStyleActive()&&!tessellationMode&&!layeredCellMode&&!tonalStencilMode&&!cmyk' in s
print('PASS Android source wiring: nine-slot storage, legacy bounds, gallery/apply parity')
PY
python3 tests/check-v3-release-consistency.py
