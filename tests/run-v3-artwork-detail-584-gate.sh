#!/usr/bin/env bash
# Build 584: tessellation portrait detail and Grid Mosaic redesign on SYNTHETIC fixtures
# (no personal photograph). Build 583 fails both tests: Triangular Ribbon Weave apex bands
# were degenerate (644 inset rejects), classic layouts gained no density at max Detail or at
# larger sizes, and Grid Mosaic produced 1085 scattered motif cuts with 855 isolated
# microcells and diagonal edges. Also pins the promoted policy as compile-time constants.
set -Eeuo pipefail
cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.."
printf '\n===== 584 ARTWORK DETAIL GATE (tessellation + Grid Mosaic) =====\n'
TMP="$(mktemp -d)"; trap 'rm -rf -- "$TMP"' EXIT
JTS="$(find "${GRADLE_USER_HOME:-$HOME/.gradle}/caches" -name 'jts-core-1.20.0.jar' 2>/dev/null | head -n 1 || true)"
CP="$TMP${JTS:+:$JTS}"
javac -nowarn -J-Xmx900m -cp "$CP" -sourcepath app/src/main/java:tests/android-host-stubs -d "$TMP" \
  tests/TessellationDetail584Test.java tests/GridMosaic584Test.java tests/DigitalCamoDots584Test.java
java -ea -Djava.awt.headless=true -Xmx1500m -cp "$CP" com.halftonestudio.TessellationDetail584Test
java -ea -Djava.awt.headless=true -Xmx1500m -cp "$CP" com.halftonestudio.GridMosaic584Test
python3 - <<'PYTEST'
import re
from pathlib import Path
src=Path('app/src/main/java/com/halftonestudio')
t=(src/'TessellationTuning.java').read_text()
for field in re.findall(r'^\s*static\s+(?!final)\S+\s+(\w+)\s*=',t,re.M):
    raise AssertionError('runtime-mutable tessellation knob: '+field)
assert 'DEDUPE_VERTICES=true' in t and 'SUBJECT_BUDGET=true' in t and 'LEGACY_DENSITY=1f' in t
assert 'FEATURE_HALF_WIDTH_MM=.45f' in t and 'SIZE_EXPONENT=.5f' in t and 'CLUSTER_EDGES=true' in t
assert 'WEED_AREA_MM2=1.0f' in t, 'dust-sized tiles are left to the solid base'
# Measured per pattern: these classic layouts lost whole-image SSIM with the density boost.
body=re.search(r'static boolean classicDensityBoost\(int pattern\)\{(.*?)\n    \}',t,re.S)
assert body, 'per-pattern density decision present'
kept=set(re.findall(r'TessellationMotifEngine\.(\w+):',body.group(1)))
assert kept=={'HEXAGON','TRIHEX','OCTAGON_SQUARE','PENTAGON_WEAVE','RHOMBITRIHEX','SNUB_TRIHEX'}, kept
m=(src/'TessellationMotifEngine.java').read_text()
assert 'MAX_CELLS=2300, MAX_PATHS=4800' in m, 'tessellation safety budgets unchanged'
assert 'Math.min(unit583,floor)' in m, 'density never coarser than 583, finer only above the tile floor'
assert 'TessellationTuning.classicDensityBoost(o.pattern)?TessellationTuning.LEGACY_DENSITY:0f' in m
assert 'float unit583=legacyUnit583(' in m, 'the 583 reference includes its own budget loop'
g=(src/'GridMosaicEngine.java').read_text()
assert 'getProperty' not in g and 'Random' not in g, 'grid mosaic is deterministic and has no knobs'
assert re.search(r'static final float BLOCK_MM=10f;',g)
e=(src/'TessellationEngine.java').read_text()
assert 'GridMosaicEngine.generate(pixels,width,height,o,null)' in e
assert 'if(stipple==null&&t.holes.length==0){' in e, 'hole-bearing tiles export as even-odd paths'
tm=(src/'TessellationToneMapper.java').read_text()
assert 'Math.max(-.085,Math.min(.085,(mapped-sample[0])*toneStrength))' in tm, 'rejected tone experiment stays reverted'
print('PASS 584 artwork policy pinned: constants only, budgets unchanged, rejected experiments reverted')
PYTEST
printf '\nPASS 584 artwork detail gate\n'
