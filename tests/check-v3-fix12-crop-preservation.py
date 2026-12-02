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
assert 'rotateLeft.setOnClickListener(v->{crop.rotate(false);tip.setText(crop.orientationTip());})' in crop
assert 'rotateRight.setOnClickListener(v->{crop.rotate(true);tip.setText(crop.orientationTip());})' in crop
assert 'tip.setTag("crop_orientation_readout")' in crop
assert 'String orientationTip(){return (quarterTurns*90)' in crop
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

device = Path('app/src/androidTest/java/com/halftonestudio/DeviceRegression.java').read_text()
tap=device.split('private void tapCrop(',1)[1].split('private String cropOrientation(',1)[0]
assert 'decor.hasWindowFocus()' in tap
assert 'java.util.Arrays.equals(current,previous)' in tap
assert 'MotionEvent.obtain(now,SystemClock.uptimeMillis(),MotionEvent.ACTION_UP' in tap
assert tap.count('in.sendPointerSync(')==2, 'One down/up only; do not retry missed clicks'
assert 'for(int i=0;i<4;i++)rotateCrop(dialog,true,((i+1)%4)*90)' in device
assert 'expectCropOrientation(dialog,expectedDegrees)' in device
print('PASS orientation readout and focused, per-turn touchscreen verification wiring')
