#!/usr/bin/env bash
# Build 584: Digital Camouflage isolated-dot regression on a synthetic portrait-like fixture.
# Build 583 measured 20 interior dots and 10 interior base exposures on this fixture (fails);
# 584 must stay at or under 8 / 2, keep the photo-supported eye highlights and add no cut
# findings. Also asserts the cleanup is wired only into Digital Camo, before AND after mask
# conditioning, with the conditioner's own physical radii.
set -Eeuo pipefail
cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.."
printf '\n===== 584 DIGITAL CAMO DOTS GATE =====\n'
TMP="$(mktemp -d)"; trap 'rm -rf -- "$TMP"' EXIT
JTS="$(find "${GRADLE_USER_HOME:-$HOME/.gradle}/caches" -name 'jts-core-1.20.0.jar' 2>/dev/null | head -n 1 || true)"
CP="$TMP${JTS:+:$JTS}"
javac -nowarn -J-Xmx900m -cp "$CP" -sourcepath app/src/main/java:tests/android-host-stubs -d "$TMP" tests/DigitalCamoDots584Test.java
java -ea -Djava.awt.headless=true -Xmx1200m -cp "$CP" com.halftonestudio.DigitalCamoDots584Test
python3 - <<'PYTEST'
from pathlib import Path
e=Path('app/src/main/java/com/halftonestudio/NineLayerCraftPatternEngine.java').read_text()
c=Path('app/src/main/java/com/halftonestudio/DigitalCamoCleanup.java').read_text()
i=e.index('resolveCamoOcclusion(surface,cells,colors,pitch,o);\n')
block=e[i:e.index('int subjectMotifs=0;',i)]
assert block.index('if(o.pattern==CAMO_DIGITAL)digitalCleanup(surface,cells,colors,o,true);')<block.index('OrganicFlowPortraitEngine.conditionMasks(surface,o.minCutMm,o.gapMm,o.pattern==CAMO_DIGITAL);')<block.index('if(o.pattern==CAMO_DIGITAL)digitalCleanup(surface,cells,colors,o,false);'), 'cleanup must bracket conditioning'
assert 'int sliver=beforeConditioning?Math.max(1,(int)Math.ceil((o.minCutMm*.50f+.08f)/surface.mm)):0;' in e
assert 'int rim=Math.max(1,(int)Math.ceil((o.gapMm*.50f+.07f)/surface.mm));' in e
assert 'getInteger' not in e and 'getProperty' not in e, 'no tuning knobs in production'
assert 'blur' not in c.lower().replace('never blurs','')
print('PASS 584 Digital Camo cleanup wiring: Digital only, around conditioning, physical radii')
PYTEST
printf '\nPASS 584 Digital Camo dots gate\n'
