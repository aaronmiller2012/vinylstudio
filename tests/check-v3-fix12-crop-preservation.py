#!/usr/bin/env python3
"""Source-level guard until Android UI crop path is instrumented on a device."""
from pathlib import Path
s = Path('app/src/main/java/com/halftonestudio/StudioActivity.java').read_text()
body=s.split('private void openCropForCurrent(',1)[1].split('private void choosePosterSize(',1)[0]
assert 'SmartHalftonePresets.apply(' not in body, 'Reframing must not reset the selected style'
assert 'settings.widthMm=VinylEngine.toMm(targetWidth)' in body
assert 'acceptCrop(result)' in body
assert 'settings.snips.clear()' in s.split('private void acceptCrop(',1)[1].split('private void openCropForCurrent(',1)[0]
print('PASS crop changes physical width and resets Snip coordinates without resetting style controls')

crop = Path('app/src/main/java/com/halftonestudio/PhotoCropEditor.java').read_text()
studio = s

# Rotation must be a first-class crop control, not a style angle.
assert 'rotateLeft.setOnClickListener(v->crop.rotate(false))' in crop
assert 'rotateRight.setOnClickListener(v->crop.rotate(true))' in crop
assert 'PhotoCropRotation.sourceRect(pixels,image.getWidth(),image.getHeight(),quarterTurns)' in crop
assert 'c.rotate(90f*quarterTurns)' in crop
assert 'cropQuarterTurns=result.quarterTurns' in studio
assert 'out.put("cropQuarterTurns",cropQuarterTurns)' in studio
assert 'restoreCropFrame(projectJson)' in studio and 'restoreCropFrame(obj)' in studio
assert 'PhotoCropEditor.show(this,source,acceptedCropBounds,targetAspect,cropQuarterTurns,' in studio
print('PASS crop rotation, oriented pixel bounds and saved-project wiring')

assert 'PhotoCropRotation.frame(rotationAnchor,rotationAnchorTurns,nextTurns' in crop
assert 'void setAspect(float r){rotationAnchor=null;' in crop
assert 'void setCircle(boolean enabled){rotationAnchor=null;' in crop
assert 'if(e.getX()!=lastX||e.getY()!=lastY)rotationAnchor=null;' in crop
print('PASS stable rotation anchor and explicit frame-change invalidation')
