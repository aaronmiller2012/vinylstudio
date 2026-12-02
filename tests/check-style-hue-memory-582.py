#!/usr/bin/env python3
"""Guard per-style hue state and legacy fallback wiring."""
from pathlib import Path
s=Path('app/src/main/java/com/halftonestudio/StudioActivity.java').read_text()
activate=s.split('private void activateNewStyle(int id,int requestedVariant)',1)[1].split('private void selectTessellationLayout',1)[0]
assert activate.index('rememberNewStylePalette();')<activate.index('applyStyleSelection(StyleSelection.suite(id))')
assert 'savedPalette&&!useCamoDefaults?newStyleHueMemory[id]:null' in activate
assert 'newStyleHueBaseColors=remembered.baseColors();newStyleHueDegrees=remembered.degrees;' in activate
assert 'PaletteHueShift.rotate(' not in activate
remember=s.split('private void rememberNewStylePalette()',1)[1].split('private void newStyleCaptureRenderedColors()',1)[0]
assert 'newStyleHueMemory[newStyleId]=StyleHueMemory.restore(newStyleColors,newStyleHueBaseColors,newStyleHueDegrees);' in remember
save=s.split('JSONArray memories=new JSONArray();',1)[1].split('out.put("newStylePaletteMemory",memories)',1)[0]
assert 'entry.put("hueBaseColors",hueBases);entry.put("hueDegrees",hueMemory.degrees);' in save
load=s.split('JSONArray memories=json.optJSONArray("newStylePaletteMemory");',1)[1].split('newStyleWords=json.optString',1)[0]
assert 'newStyleHueMemory[i]=null;' in load
assert 'StyleHueMemory.restore(slots,hueBases,item.optInt("hueDegrees",0))' in load
print('PASS specialty style hue memory, project serialization, independent style restoration and legacy fallback wiring')
