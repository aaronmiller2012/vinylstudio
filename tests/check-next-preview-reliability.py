#!/usr/bin/env python3
"""Guard the next-release raster and library loader contract."""
from pathlib import Path
root=Path(__file__).resolve().parents[1]
p=root/'app/src/main/java/com/halftonestudio'
s=(p/'StudioActivity.java').read_text()
t=(p/'StudioProjectThumbnails.java').read_text()
standard=s.split('private Bitmap renderStandardCompositePreview(',1)[1].split('private Bitmap renderSpaceRibbonPreview(',1)[0]
continuous=s.split('private Bitmap renderAlternatePreviewBitmap(',1)[1].split('private void publishStagedDocument(',1)[0]
assert 'RasterPreviewLayout.fit(boardW,boardH,maxSide,320,6)' in standard
assert 'RasterPreviewLayout.fit(srcW,srcH,maxSide,320,1)' in continuous
for body in (standard,continuous):
    assert 'cv.scale((float)layout.scale,(float)layout.scale)' in body
    assert 'Math.max(320,Math.round(' not in body
assert 'DiscardOldestPolicy' not in t
assert 'ThreadPoolExecutor.AbortPolicy' in t and 'ui.postDelayed(retry,75L)' in t
assert 'view.getTag()!=this' in t and 'onViewDetachedFromWindow' in t
assert 'worker.remove(this)' in t and 'bindings.clear()' in t
assert 'if(id.equals(binding.id)' in t and 'bind(binding.library,id,binding.modified,view)' in t
print('PASS uniform raster preview and bounded gallery retry/rebind wiring')
