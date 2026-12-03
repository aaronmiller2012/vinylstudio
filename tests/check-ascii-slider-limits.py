from pathlib import Path
s=Path('app/src/main/java/com/halftonestudio/StudioActivity.java').read_text()
body=s.split('private void asciiSpacingSlider(',1)[1].split('/** Master controls',1)[0]
assert 'AsciiSliderLimits.floorIn(CutWidthPolicy.snapshot(settings),layerIndex)' in body
assert 'if(!AsciiSliderLimits.hasRange(floor))' in body
assert 'AsciiSliderLimits.storedOutside(valueMm,floor)' in body
assert 'checkpoint();setter.accept(VinylEngine.toMm(floor));' in body
assert 'inchSlider(parent,label,valueMm,floor,AsciiSliderLimits.HIGH,AsciiSliderLimits.STEP,setter)' in body
assert 'asciiSpacingSlider(controls,"1 · Spacing",settings.masterSpacingMm,-1' in s
assert 'asciiSpacingSlider(card,"Line / dot spacing",layer.spacing,index' in s
assert 'AsciiSliderLimits.applies(settings,-1)?this::refreshShelfPanel:null' in s
assert 'AsciiSliderLimits.applies(settings,index)?this::refreshShelfPanel:null' in s
print('PASS ASCII linked/per-layer spacing controls and explicit legacy-value recovery wiring')
