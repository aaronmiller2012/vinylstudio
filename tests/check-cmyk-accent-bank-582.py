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
# 582 audit 5 (legacy solid Snip base): every CMYK channel/accent index is offset by cmykLead(),
# and adding or removing the base shifts hue bases exactly instead of re-deriving them.
def body(start,end):return s.split(start,1)[1].split(end,1)[0]
assert 'rebaseStandardHueAfterCountEdit' not in s
for start,end in [('private void rebaseStandardHue(){','private void ensureStandardHueBase()'),
                  ('private void syncActiveCmykAccentBases(){','private int cmykLead()'),
                  ('private void reverseActiveVinylPalette(){','private int[] tonalDisplayedColors()'),
                  ('private int[] currentPaletteBases(){','private void promptSaveNamedPalette()'),
                  ('private void deleteStandardLayer(int index){','private void addLayer()'),
                  ('private void setCmyk(){','private void configureCmyk()'),
                  ('JSONArray savedAccents=json.optJSONArray','tonalHueDegrees=PaletteHueShift.clampDegrees(json.optInt'),
                  ('if("cmyk".equals(key)){','settings.paletteId=-1;')]:
    assert 'cmykLead()' in body(start,end),start
apply=body('int[] mapped=Arrays.copyOf(saved.baseColors,8);','applyStandardHue(saved.hueDegrees)')
assert 'lead=cmykLead()' in apply and 'System.arraycopy(cmyk,0,mapped,lead,8-lead);' in apply
add=body('private void addSolidSnipBackground(int color,boolean hideSubstrateLayer){','private void removeSolidSnipBackground()')
rm=body('private void removeSolidSnipBackground(){','private void offerSolidSnipBackground(')
assert 'CmykAccentBank.insertSlot(standardHueBaseColors' in add and 'CmykAccentBank.removeSlot(standardHueBaseColors' in rm
for b in (add,rm):
    assert 'rebaseStandardHue' not in b and 'java.util.Arrays.fill(cmykAccentHueBaseColors' not in b
    assert 'repairStandardHueBasesFromVisible();syncActiveCmykAccentBases();' in b
cfg=body('private void configureCmyk(){','private static final String[] LOOK_NAMES')
assert 'if(l.silhouetteBase){solidBases.add(l);it.remove();}' in cfg and 'settings.layers.addAll(0,solidBases);' in cfg
assert 'CmykAccentBank.removeActive(standardHueBaseColors,count,cmykAccentHueBaseColors,index,lead);' in body('private void deleteStandardLayer(int index){','private void addLayer()')
print('PASS CMYK active/parked palette synchronization, shared add/count path, independent mounting presentation, legacy solid-base offset')
