#!/usr/bin/env python3
"""CMYK palette synchronization and shared count-path source contracts."""
from pathlib import Path
s=Path('app/src/main/java/com/halftonestudio/StudioActivity.java').read_text()
for start,end in [
    ('private void applyStandardHue(', 'private void preserveManualStandardColor('),
    ('private void preserveManualStandardColor(', 'private int currentVinylHue('),
    ('private boolean commitNamedPalette(', 'private int[] savedNewStyleColors('),
    ('JSONArray stdBase=json.optJSONArray', 'tonalHueDegrees=PaletteHueShift.clampDegrees(json.optInt'),
    ('JSONArray standardHueBase=new JSONArray()', 'out.put("tonalHueDegrees"'),
    ('private void countLayersCommitted(int n,int[] precomputed)', 'private void layerCountControl(')]:
    assert 'syncActiveCmykAccentBases();' in s.split(start,1)[1].split(end,1)[0],start
add=s.split('private void addLayer(){',1)[1].split('/** One confirmed deletion',1)[0]
assert 'countLayersCommitted(settings.layers.size()+1,null,true);' in add
assert 'rebaseStandardHue' not in add and 'CmykExtendedStack.addSpot' not in add
mount=s.split('private void selectMountingSurface(',1)[1].split('private void usePreset(',1)[0]
assert 'settings.paper=color' in mount
for forbidden in ['applyActivePresetColors(', 'applyStandardHue(', 'rebaseStandardHue(', 'requestRender(', 'requestAlternate(']:
    assert forbidden not in mount,forbidden
print('PASS CMYK active/parked palette synchronization, shared add/count path, independent mounting presentation')
