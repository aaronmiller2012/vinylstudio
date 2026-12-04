#!/usr/bin/env bash
# Build 584: permanent retirement of the Adaptive Hilbert, Gosper, Peano, Wunderlich, Moore
# and Coil Single Line styles. Host behavior (tombstones, unreachable generators, unchanged
# survivors and TSP, clean picker/favorites/search) plus the legacy-project recovery contract.
# The on-device half is DeviceRegression m584_retired_single_line_project_recovers.
set -Eeuo pipefail
cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.."
printf '\n===== 584 SINGLE LINE RETIREMENT GATE =====\n'
TMP="$(mktemp -d)"; trap 'rm -rf -- "$TMP"' EXIT
javac -nowarn -J-Xmx850m -sourcepath app/src/main/java:tests/android-host-stubs -d "$TMP" tests/SingleLineRetirement584Test.java
java -ea -Xmx900m -cp "$TMP" com.halftonestudio.SingleLineRetirement584Test
python3 - <<'PYTEST'
from pathlib import Path
import re
base=Path('app/src/main/java/com/halftonestudio')
a=(base/'StudioActivity.java').read_text()
c=(base/'ContinuousLineModes.java').read_text()
f=(base/'SpaceFillingCurves.java').read_text()
v=(base/'StudioStylePreview.java').read_text()
r=(base/'StudioThumbnailRegistry.java').read_text()
strings=Path('app/src/main/res/values/strings.xml').read_text()
dev=Path('app/src/androidTest/java/com/halftonestudio/DeviceRegression.java').read_text()
# Removed code stays removed; shared utilities survive.
assert not (base/'ProceduralPortraitLines.java').exists(), 'retired Hilbert/Spirograph engine is back'
assert 'ProceduralPortraitLines' not in a+c, 'retired engine still referenced'
assert 'static int[] hilbertOrder(' in (base/'TspArtEngine.java').read_text(), "TSP's Hilbert ordering removed"
for gen in ('case GOSPER:','case PEANO:','case WUNDERLICH:','case MOORE:','case COIL:','moore'):
    assert gen not in f, 'retired curve generator still present: '+gen
assert 'if(retiredFamily(family))throw' in f
# Enum constants are persisted by name: tombstones only, never deleted.
assert re.search(r'enum LineStyle \{ SPIRAL, CONCENTRIC_RINGS, SINE_RASTER, CONTOUR_HATCH, ADAPTIVE_HILBERT, TONAL_SPIROGRAPH, GOSPER, PEANO, SIERPINSKI, WUNDERLICH, MOORE, COIL, MEURTHE \}',c)
assert 'if (retired(style) || style == LineStyle.TONAL_SPIROGRAPH)' in c
# Picker: Spiral only; no specialty route to the old Hilbert/Spirograph IDs.
assert re.search(r'PRIMARY_SINGLE_LINES=\{\s*ContinuousLineModes\.LineStyle\.SPIRAL\};',a)
assert 'SINGLE_LINE_NAMES={"Spiral"};' in a
assert 'if(idx==26)return;' in a and 'if(idx==4||idx==5)return;' in a
assert 'SingleLineSample' not in a and 'LineStyle.MOORE' not in a and 'SpaceFillingCurves.MOORE' not in a
assert 'case 1:' not in v[v.index('private void single(Canvas c,int type)'):v.index('private void art(Canvas c,int type)')]
assert 'RETIRED_SINGLE = StyleDiscovery.RETIRED_KEYS' in r
assert 'StyleDiscovery.withoutRetired(' in a
# Legacy projects: recognized, never rendered, never silently converted, notice shown.
load=a[a.index('private void restoreArtworkModes(JSONObject json)'):]
load=load[:load.index('tessellationStyle=Math.max(0,Math.min(TessellationEngine.STIPPLE')]
assert 'if(ContinuousLineModes.retired(stored))retiredLine=stored.name();else savedLine=stored.name();' in load
assert 'retiredLineStyleName=retiredLine;' in load and 'showRetiredLineStyleNotice(shown)' in load
assert 'if(!historyReplay){' in load, 'undo/redo must not re-show the notice'
sel=a[a.index('private void applyStyleSelection(StyleSelection s){'):]
assert sel.index('retiredLineStyleName=null;')<sel.index('newStyleId=s.suiteId;'), 'a chosen style must replace the retired one'
assert 'out.put("continuousStyleName",continuousStyle!=null?continuousStyle.name():\n            retiredLineStyleName!=null?retiredLineStyleName:"");' in a, 'save must write the stored retired name back'
assert 'historyReplay=true;try{restoreArtworkModes(restored);}finally{historyReplay=false;}' in a
assert '" (retired) · choose another style"' in a, 'library label must show the retirement'
for k in ('retired_line_style_title','retired_line_style_message','retired_line_style_choose','retired_line_style_later','retired_line_style_status','retired_line_style_toast','retired_line_style_label'):
    assert 'name="'+k+'"' in strings, 'missing string '+k
assert 'photo, crop, Snips, colors and settings are unchanged' in strings
assert 'Moore is a closed' not in strings
assert '"m584_retired_single_line_project_recovers"' in dev and 'void retiredSingleLineProject()' in dev
print('PASS 584 retirement source contracts: engines removed, tombstones kept, legacy projects preserved with notice')
PYTEST
printf '\nPASS 584 Single Line retirement gate\n'
