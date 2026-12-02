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
    assert 'edit.beforeUserChange(StudioActivity.this::checkpoint);' in part,start
    assert 'if(edit.finishTouch())' in part,start
    assert 'onStartTrackingTouch(SeekBar seek){checkpoint()' not in part,start
    assert 'onStartTrackingTouch(SeekBar s){checkpoint()' not in part,start
print('PASS scalar, physical and hue slider edit transaction wiring')
