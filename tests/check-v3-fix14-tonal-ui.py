#!/usr/bin/env python3
"""Source-level guard: every tonal UI palette is physical-stack mapped."""
from pathlib import Path
s = (Path(__file__).resolve().parents[1]/'app/src/main/java/com/halftonestudio/StudioActivity.java').read_text()
strings=(Path(__file__).resolve().parents[1]/'app/src/main/res/values/strings.xml').read_text()
assert '"Prepare","Styles","Adjust","Colors","Layers","Export"' in s
assert 'showCompactStylePicker("Styles")' in s
from xml.etree import ElementTree as ET
resources = {e.get('name'): e.text or '' for e in ET.fromstring(strings).findall('string')}
assert resources['guide_title_4']=='Pick a style' and 'Tonal Stencil' in resources['guide_tip_4']
assert 'tonalDisplayedColors()' in s
assert 'return TonalPaletteMapping.display(rendered,sources,tonalColorOverrides,' in s
assert 'TonalPaletteMapping.fromPhysical(tonalColorOverrides,physical,sources,hue)' in s
assert 'if(tonalStencilMode)return tonalDisplayedColors();' in s
assert 'if(tonalStencilMode){\n            int[] colors=new int[8];int[] displayed=tonalDisplayedColors();' in s
assert '!tonalStencilMode && !newStyleActive() && !tessellationMode' in s
commit=s.split('private boolean commitNamedPalette(',1)[1].split('private int[] savedNewStyleColors(',1)[0]
assert 'int[] snapshot=currentPaletteBases();' in commit
# 582 P1 #7: specialty saves keep exact swatches at 0 plus hue bases/angle (NamedPaletteHue);
# tonal saves its displayed colors at 0; every other editor saves bases + current hue.
assert 'NamedPaletteHue.entry(id,name,NamedPaletteHue.capture(snapshot,newStyleHueBaseColors,newStyleHueDegrees,newStyleMatchVinyl))' in commit
assert 'snapshot,tonalStencilMode?0:currentVinylHue(),cmyk,black,accents)' in commit
assert 'if(!namedPaletteReady())return false;' in commit
assert 'newStyleCaptureRenderedColors()' not in commit
assert 'if(!applyTonalSourcePaletteColors(' in s  # Built-in presets follow source-tone order
assert 'if(!applyTonalPhysicalColors(java.util.Arrays.copyOf(mapped,tonalLayerCount),saved.hueDegrees,true))return;' in s
assert 'alreadyBase?TonalPaletteMapping.fromBasePhysical(tonalColorOverrides,physical,sources)' in s
# Named user palettes retain physical order and apply saved hue exactly once.
assert 'if(tonalStencilMode&&!tonalReadyForPaletteEdit()){' in s
assert 'for(int i=0;i<tonalLayerCount;i++)tonalColorOverrides[i]=mapped[i]' not in s
assert '"Shapes","Adjust"' not in s
print('PASS Fix14 UI: Styles tab, tonal rendered swatch single source, source-ID palette mapping and named-palette classification')
