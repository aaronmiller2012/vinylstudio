#!/usr/bin/env python3
"""Ensure all native slider families use the edit transaction policy."""
from pathlib import Path
s=Path('app/src/main/java/com/halftonestudio/StudioActivity.java').read_text()
for start,end in [('private void slider(LinearLayout parent,String label,float value,float min,float max,float increment,java.util.function.Consumer<Float> callback,Runnable afterSettled)', 'private void addSettingHelp'),
                  ('private void inchSlider(', 'private void asciiSpacingSlider('),
                  ('private void vinylPaletteHueControl(', 'LinearLayout paletteActions=horizontal(host);')]:
    part=s.split(start,1)[1].split(end,1)[0]
    assert 'final SliderEditSession edit=new SliderEditSession();' in part,start
    assert 'edit.beginTouch();sliderDragging=true;' in part,start
    assert 'edit.beforeUserChange(sliderHistory);' in part,start
    assert 'if(edit.finishTouch(sliderHistory))' in part,start
    assert 'onStartTrackingTouch(SeekBar seek){checkpoint()' not in part,start
    assert 'onStartTrackingTouch(SeekBar s){checkpoint()' not in part,start
# 582: deferred drag history. checkpoint() and undo/redo commit a pending drag first;
# every history reset drops it; the adapter never checkpoints on touch start.
assert 'private void checkpoint(){cancelPaletteReduction();if(restoring)return;commitPendingGesture();undo.push(snapshot());redo.clear();}' in s
assert 'private void history(boolean forward){cancelPaletteReduction();commitPendingGesture();' in s
assert s.count('undo.clear();redo.clear();')==s.count('undo.clear();redo.clear();pendingGesture.clear();')>=4
commit=s.split('private void commitPendingGesture(){',1)[1].split('\n    }',1)[0]
assert 'pendingGesture.take(snapshot())' in commit and 'if(before!=null){undo.push(before);redo.clear();}' in commit
print('PASS scalar, physical and hue slider edit transaction wiring; deferred drag commit, flush and reset')
