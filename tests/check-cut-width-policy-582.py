#!/usr/bin/env python3
"""582 audit P0#4: one minimum-cut-width policy in every render, validation and export path.

The stored settings.minimumMm (fresh 0.254 mm, legacy 0.051..20 mm) is kept as saved.
Every editor read and every render/export snapshot uses CutWidthPolicy, which raises it to
the 0.254 mm software floor, so the standard engine, specialty styles, marks, cut checks
and cut sheets agree, and the cut panel shows the value in effect.
CutWidthPolicy582Test proves the policy with real engine renders.
"""
from pathlib import Path
import re
src = Path('app/src/main/java/com/halftonestudio')
s = (src / 'StudioActivity.java').read_text()
policy = (src / 'CutWidthPolicy.java').read_text()

# Raw reads of the stored value: only the accessor, the auto-fit capture and the cut panel.
raw = [s[s.rfind('\n', 0, m.start()) + 1:s.find('\n', m.end())].strip()
       for m in re.finditer(r'(?<![\w.])settings\.minimumMm(?!\s*=[^=])', s)]
allowed = ('private float cutMinimumMm(){return CutWidthPolicy.effectiveMm(settings.minimumMm);}',
           'final float storedMinimumMm=settings.minimumMm;',
           'final boolean cutWidthRaised=CutWidthPolicy.raisedToFloor(settings.minimumMm);',
           'CutWidthPolicy.summary(settings.minimumMm)',
           'inchSlider(a,"Minimum cut width",settings.minimumMm,CutWidthPolicy.SLIDER_MIN_IN,CutWidthPolicy.sliderMaxIn(settings.minimumMm),')
for line in raw:
    assert any(a in line for a in allowed), 'raw minimum cut width read: ' + line[:160]
assert len(set(raw)) == 5, sorted(set(raw))
assert s.count('cutMinimumMm()') >= 35

# Every render/export snapshot carries the effective value.
assert 'settings.copy()' not in s, 'render snapshot without CutWidthPolicy'
assert s.count('CutWidthPolicy.snapshot(settings)') >= 11
assert 'final VinylEngine.Settings exportSettings=CutWidthPolicy.snapshot(captured.settings);' in s
assert not re.search(r'(?<!effectiveMm\()(?<![\w.])(result|captured)\.settings\.minimumMm', s)

# Auto-fit writes its tuned settings back without rewriting the stored minimum.
fit = s.split('private void autoFitPaths(){', 1)[1].split('\n    private ', 1)[0]
assert fit.index('final float storedMinimumMm=settings.minimumMm;') < fit.index('fit.settings.minimumMm=storedMinimumMm;settings=fit.settings;')

# Persistence keeps the raw value and the legacy parse range.
assert 'out.put("minimumMm",s.minimumMm);' in s
assert 's.minimumMm=finiteRange(json.optDouble("minimumMm",VinylEngine.MINIMUM_CUT_WIDTH_MM),.051f,20f,VinylEngine.MINIMUM_CUT_WIDTH_MM);' in s

# The cut panel always states the value in effect, for every material profile.
cut = s.split('private void cutPanel(){', 1)[1].split('\n    private ', 1)[0]
assert cut.index('CutWidthPolicy.summary(settings.minimumMm)') < cut.index('if(cutMaterialProfileId==CutMaterialProfile.CUSTOM){')

# UI helpers that size things for the render use the same floor.
assert 'AsciiSliderLimits.floorIn(CutWidthPolicy.snapshot(settings),layerIndex)' in s
assert 'starSafeRadius(PhysicalSliderFloor.featureMm(settings.minimumMm))' in (src / 'SmartHalftonePresets.java').read_text()
assert 'static float effectiveMm(float storedMm){return PhysicalSliderFloor.featureMm(storedMm);}' in policy
assert 'SLIDER_MIN_IN=.010f' in policy and 'not a material guarantee' in policy
print('PASS 582 cut width policy: raw value kept, effective floor in every render, check, export and display')
