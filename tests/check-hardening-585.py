#!/usr/bin/env python3
"""Build 585 source contracts that complement the executable 585 regressions."""
from pathlib import Path
r = Path(__file__).resolve().parents[1]
src = (r / 'app/src/main/java/com/halftonestudio/StudioActivity.java').read_text()
suite = (r / 'app/src/main/java/com/halftonestudio/SuiteExportWriter.java').read_text()

# A1: a specialty-style edit (requestAlternate) marks the project edited when a photo is loaded.
alt = src.split('private void requestAlternate(boolean registrationOnly){', 1)[1].split('\n    }\n', 1)[0]
assert 'if(photo!=null)projectSession.markEdited();' in alt, 'A1: specialty edits must mark the project dirty'

# A2: auto-fit never publishes the pre-fit geometry as the final render.
fit = src.split('private void autoFitPaths(', 1)[1].split('\n    private ', 1)[0]
assert 'latest=fit.result' not in fit and 'renderedSerial' not in fit, 'A2: auto-fit must re-render, not publish'

# C7: Overprint columns restore clamps to the slider minimum.
assert 'static final int LAYERED_COLUMNS_MIN=8;' in src
assert 'layeredColumns=Math.max(LAYERED_COLUMNS_MIN,' in src

# B4: a Snip base is not forced unverified on suite styles; the final-sheet inspector decides.
assert 'geometryDecision.unverified+1' not in src
assert 'Solid Snip base contour requires independent physical review' not in suite

# B3: the Stipple render snapshot floors the same-sheet gaps; Shared mode has no 0.08 mm literal
# for same-sheet dots; the advisory preflight uses the floored (rendered) gap.
assert 'stippleSettings.flooredForCut(' in src
assert 'StipplePreflight.inspect(r,cutMinimumMm(),r.options.overprintGapMm)' in src
stipple = (r / 'app/src/main/java/com/halftonestudio/MultiColorStippleEngine.java').read_text()
assert 'grid.free(p.x,p.y,r,layer,.08f/mmPerPixel,true)' not in stipple

# B2: the app's Tonal render conditions every stacked sheet to the cut width and weed gap in
# effect (TonalSheetConditioning585Test proves the engine; this pins the app wiring).
assert 'final float tonalCutGap=PhysicalSliderFloor.gapMm(settings.bridgeMm,markMinCut);' in src
assert 'options.conditionForCut=true;options.cutGapMm=tonalCutGap;' in src

print('PASS 585 hardening source contracts')
