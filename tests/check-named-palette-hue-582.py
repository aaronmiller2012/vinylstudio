#!/usr/bin/env python3
"""582 audit P1 #7 (and item 10, reverse): specialty named palettes keep their hue.

Storage keeps "colors" = exact visible swatches and "hue" = 0 for specialty saves (older builds
apply them unchanged) and adds optional "hueBases" + "hueReference". Specialty saves capture the
editor's hue bases and angle, specialty applies restore them, bases-and-angle editors only keep an
angle that is exact, and Reverse permutes the exact visible swatches. The pure rules are proven by
NamedPaletteHue582Test; the editor paths on the tablet by DeviceRegression m582_named_palette_hue.
"""
from pathlib import Path
s = Path('app/src/main/java/com/halftonestudio/StudioActivity.java').read_text()

def body(signature, end):
    assert signature in s, signature
    return s.split(signature, 1)[1].split(end, 1)[0]

read = body('private java.util.ArrayList<SavedVinylPaletteLibrary.Entry> readSavedPalettes(){', 'private boolean writeSavedPalettes(')
assert 'item.optJSONArray("hueBases")' in read and 'baseJson.length()==c.length' in read
assert 'item.optInt("hueReference",0)' in read and 'accents,hueBases,reference);' in read

write = body('private boolean writeSavedPalettes(', 'private boolean namedPaletteReady(){')
assert 'j.put("colors",colors);j.put("hue",entry.hueDegrees);' in write
assert 'if(entry.hueBases!=null){' in write and 'j.put("hueBases",hueBases);j.put("hueReference",entry.referenceDegrees);' in write

commit = body('private boolean commitNamedPalette(', 'private int[] savedNewStyleColors(')
assert 'NamedPaletteHue.entry(id,name,NamedPaletteHue.capture(snapshot,newStyleHueBaseColors,newStyleHueDegrees,newStyleMatchVinyl))' in commit

state = body('private NamedPaletteHue.State savedNewStyleState(', 'private void applySavedPalette(SavedVinylPaletteLibrary.Entry saved)')
assert 'NamedPaletteHue.specialty(saved)' in state
assert state.count('PaletteOrientation.reverseActive(expandNewStyleSwatches(') == 2  # swatches and bases alike

apply = body('private void applySavedPalette(SavedVinylPaletteLibrary.Entry entry,boolean record){', 'private void confirmDeleteSavedPalette(')
assert 'applyNewStylePalette(state.visible,state.bases,state.degrees,entry.name,()->selectedPaletteKey=key);' in apply
rest = apply.split('final SavedVinylPaletteLibrary.Entry saved=NamedPaletteHue.forBaseAngleEditors(entry);', 1)
assert len(rest) == 2 and 'saved.' not in rest[0].split('if(newStyleActive()){', 1)[0]
assert 'entry.' not in rest[1], 'bases-and-angle editors must read the converted entry'

ns = body('private void applyNewStylePalette(int[] physicalColors,int[] hueBases,int hueDegrees,String name,Runnable select){', 'private void newStylePalettePicker(){')
assert ns.index('checkpoint();') < ns.index('newStyleColors=expandNewStyleSwatches(physicalColors);')
assert 'newStyleHueBaseColors=hueBases==null?newStyleColors.clone():expandNewStyleSwatches(hueBases);' in ns
assert 'newStyleHueDegrees=hueBases==null?0:PaletteHueShift.clampDegrees(hueDegrees);' in ns

panel = body('final SavedVinylPaletteLibrary.Entry asBases=NamedPaletteHue.forBaseAngleEditors(entry);', 'paletteStrip(item,displayColors')
assert 'newStyleActive()?entry.displayDegrees():asBases.hueDegrees' in panel and 'entry.hueDegrees' not in panel

reverse = body('private void reverseActiveVinylPalette(){', '}else if(tessellationMode||layeredCellMode){')
assert 'newStyleColors=PaletteOrientation.reverseActive(newStyleColors,count,true,keepLead);' in reverse
assert 'applyCurrentVinylHue' not in reverse and 'rememberNewStylePalette();' in reverse

edit = body('private void editNewStyleColor(int slot){', 'private void newStyleSwatchRow(')
assert 'commitNewStyleSwatch(slot,chosenColor);' in edit and 'newStyleColors[slot]=' not in edit.split('private void commitNewStyleSwatch',1)[0]

for hook in ('void setNewStyleSwatchForTest(', 'void reverseVinylPaletteForTest(', 'boolean saveNamedPaletteForTest(',
             'boolean applyNamedPaletteForTest(', 'boolean deleteNamedPaletteForTest('):
    assert 'requirePerfSandbox();' in s.split(hook, 1)[1].split('\n    }', 1)[0] or 'requirePerfSandbox();' in s.split(hook, 1)[1].split('\n', 1)[0], hook
print('PASS 582 named palette hue: storage keys, specialty capture/apply, exact-angle rule, list label, exact reverse, sandbox-only hooks')
