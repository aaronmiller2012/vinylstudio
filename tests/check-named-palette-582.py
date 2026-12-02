#!/usr/bin/env python3
from pathlib import Path
s=Path('app/src/main/java/com/halftonestudio/StudioActivity.java').read_text()
ready=s.split('private boolean namedPaletteReady(){',1)[1].split('private int[] currentPaletteBases()',1)[0]
assert 'tonalReadyForPaletteEdit()' in ready and 'specialtyFinalReady()' in ready
prompt=s.split('private void promptSaveNamedPalette(){',1)[1].split('private boolean commitNamedPalette(',1)[0]
assert 'if(!namedPaletteReady())return;' in prompt
commit=s.split('private boolean commitNamedPalette(',1)[1].split('private int[] savedNewStyleColors(',1)[0]
assert 'if(!namedPaletteReady())return false;' in commit
assert 'newStyleCaptureRenderedColors()' not in commit
assert 'snapshot=currentPaletteBases()' in commit
apply=s.split('private void applySavedPalette(SavedVinylPaletteLibrary.Entry saved,boolean record)',1)[1].split('private void confirmDeleteSavedPalette',1)[0]
assert 'saved.hueDegrees,true))return;' in apply
assert 'tonalColorOverrides[i]=mapped[i]' in apply
print('PASS named palette readiness, non-mutating snapshot and saved tonal hue wiring')
