#!/usr/bin/env bash
# Build 592 defaults: every multilayer style opens with all of its sheets in use, high Detail and its own colour
# theme; Shape and Line styles open on white; saved projects keep their artwork.
set -Eeuo pipefail
cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.."
T="$(mktemp -d)";trap 'rm -rf "$T"' EXIT
javac -J-Xmx700m -nowarn -sourcepath app/src/main/java:tests:tests/signature:tests/vector-android-stubs:tests/android-host-stubs -d "$T" tests/StainedGlass586Test.java tests/StyleDefaults592Test.java 2>&1 | { grep -v '^Note:' || true; }
java -ea -Djava.awt.headless=true -Xmx500m -cp "$T" com.halftonestudio.StyleDefaults592Test contracts
python3 - <<'PY'
from pathlib import Path
J=Path('app/src/main/java/com/halftonestudio');a=(J/'StudioActivity.java').read_text()
need={
 'all sheets':'newStyleColorCount=NewStyleColorSlots.maximumSelectable(id);',
 'theme':'if(own!=null){newStyleColors=own;newStyleMatchVinyl=true;',
 'theme source':'int[] theme=StyleThemes.theme(id,variant,NewStyleColorSlots.maximumSelectable(id));',
 'signature design colours':'int[] design=SignatureStylesEngine.designPalette(kind,SignatureStylesEngine.maxSheets(kind));',
 'style colors button':'action(host,"Use this style\'s colors",',
 'theme tones only for themed swatches':'config.themeTones=newStyleMatchVinyl&&newStyleThemeMemory[newStyleId];',
 'older projects keep their artwork':'newStyleThemeMemory[i]=item.optBoolean("themeTones",false);',
 'theme flag is saved':'entry.put("themeTones",newStyleThemeMemory[i]);',
 'cell styles load their theme':'setTessBasePalette(theme);tessPalette=STYLE_THEME;cellTheme=true;',
 'cell theme is saved':'out.put("cellTheme",cellTheme);',
 'older cell projects keep their artwork':'cellTheme=json.optBoolean("cellTheme",false);',
 'older tonal projects keep their artwork':'tonalTheme=json.optBoolean("tonalTheme",false);',
 'white background':'fresh.paper=0xffffffff;',
 'white first sheet':'alternateActive()?FoundationColorPolicy.bestColor(swatches,swatches.length,pixels,false):AutoSilhouetteUnderlay.DEFAULT_COLOR;',
 'finest shapes and lines':'chosenProfile=VinylSizing.DETAIL;'}
for what,text in need.items():assert text in a,what
assert 'DEFAULT_COLOR=0xffffffff' in (J/'AutoSilhouetteUnderlay.java').read_text().replace(' ','')
print('PASS 592 defaults are wired into the editor')
PY
rc=0
for batch in "0 5;6 14" "15 30;31 43" "44 47;48 52" "61 74;76 85"; do
  pids=();IFS=';' read -ra parts <<< "$batch"
  # shellcheck disable=SC2086
  for r in "${parts[@]}"; do java -ea -Djava.awt.headless=true -Xmx500m -cp "$T" com.halftonestudio.StyleDefaults592Test render $r & pids+=($!); done
  for p in "${pids[@]}"; do wait "$p" || rc=1; done
done
exit $rc
