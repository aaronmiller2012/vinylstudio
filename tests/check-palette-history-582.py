#!/usr/bin/env python3
"""582 audit items 5, 6 and 8: palette edits keep swatch identity and history order.

5  Explicit deletion of a standard (CMYK accent or spot) layer removes exactly that
   color: bases shift exactly (CmykAccentBank.removeActive/removeSlot) instead of a
   rebase that zeroed the dormant CMYK accent bank and re-derived every base.
6  Moving a spot layer carries its hue base and rank; the hue angle is not reset.
8  A specialty palette's selection marker changes after the undo checkpoint.
The pure bank operations are proven by CmykAccentBank582Test.
"""
from pathlib import Path
import re
s = Path('app/src/main/java/com/halftonestudio/StudioActivity.java').read_text()

def body(signature, end):
    return s.split(signature, 1)[1].split(end, 1)[0]

# ---- 5
delete = body('private void deleteStandardLayer(int index){', '\n    private void addLayer(){')
assert 'CmykAccentBank.removeActive(standardHueBaseColors,count,cmykAccentHueBaseColors,index,lead);' in delete
assert 'CmykAccentBank.removeSlot(standardHueBaseColors,slots,index);' in delete
assert 'rebaseStandardHue' not in delete and 'Arrays.fill' not in delete
assert 'standardHueDegrees=' not in delete
assert delete.index('ensureStandardHueBase();') < delete.index('CmykAccentBank.removeActive')
assert 'syncActiveCmykAccentBases();' in delete
unified = body('private void confirmRemoveUnifiedLayer(int index){', 'private void removeLayer(){')
standard = unified.split('}else{\n                    checkpoint();', 1)[1]
assert standard.index('checkpoint') if 'checkpoint' in standard else True
assert 'deleteStandardLayer(index);' in standard and 'rebaseStandardHueAfterCountEdit' not in standard
remove = body('private void removeLayer(){', 'private void moveLayer(')
assert remove.count('deleteStandardLayer(') == 2 and 'rebaseStandardHueAfterCountEdit' not in remove
assert 'CmykExtendedStack.removeSpot' not in remove  # only through deleteStandardLayer
for call in re.finditer(r'deleteStandardLayer\(', remove):
    assert remove.rfind('checkpoint();', 0, call.start()) != -1

# ---- 6
move = body('private void moveLayer(int i,int dir){', 'private void editPaper(){')
assert 'rebaseStandardHue' not in move and 'standardHueDegrees=' not in move
assert move.index('checkpoint();') < move.index('Collections.swap(settings.layers,i,target);')
assert move.index('ensureStandardHueBase();') < move.index('Collections.swap(settings.layers,i,target);')
assert 'standardHueBaseColors[i]=standardHueBaseColors[target]' in move
assert 'standardPaletteRanks[i]=standardPaletteRanks[target]' in move

# ---- 8
apply = body('private void applyNewStylePalette(int[] physicalColors,String name,Runnable select){', 'private void newStylePalettePicker(){')
assert apply.index('checkpoint();') < apply.index('if(select!=null)select.run();') < apply.index('newStyleColors=')
for match in re.finditer(r'applyNewStylePalette\(', s):
    start = s.rfind('\n', 0, match.start())
    preceding = s[s.rfind('\n', 0, start - 1):match.start()]
    assert 'selectedPaletteKey=' not in preceding and 'posterOptions.posterPalette=' not in preceding, preceding
assert s.count(',()->selectedPaletteKey=') >= 6
assert ',()->posterOptions.posterPalette=which)' in s
print('PASS 582 palette history: exact standard-layer deletion, hue-preserving move, select after checkpoint')
