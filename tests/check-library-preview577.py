#!/usr/bin/env python3
"""Build 579: the saved thumbnail must use the same canvas artwork renderer."""
from pathlib import Path
root=Path(__file__).resolve().parents[1]
s=(root/'app/src/main/java/com/halftonestudio/StudioActivity.java').read_text()
body=s.split('private void saveProjectToLibrary(String projectName,boolean saveAs,Runnable afterSaved)',1)[1].split('private void openLibraryProject',1)[0]
capture=s.split('private Bitmap captureLibraryComposite()',1)[1].split('private byte[] captureVisibleArtworkForTest()',1)[0]
assert 'artwork.captureLibraryComposite()' in body and 'StudioProjectThumbnails.encode(composite)' in body
assert body.index('captureLibraryThumbnail()')<body.index('ProjectSaveGate.begin()')
assert 'StudioProjectThumbnails.encode(photoSnap)' not in body
assert 'alternatePreviewBitmap' not in capture and 'drawEditedPhoto(' not in capture
for method in ('drawNewStyleVectors','drawSpecialtyVectors','drawStippleVectors','drawContinuousVectors','drawStandardArtworkLayers'):
    assert method+'(cv,' in capture or method+'(cv)' in capture, method
assert s.count('drawStandardArtworkLayers(cv,')==2
assert 'specialtyFinalReady():standardFinalReady()' in capture
assert 'chosen=-1;newStyleSelectedLayer=-1;tessSelectedLayer=-1;tonalSelectedLayer=-1;previewMode=0;' in capture
assert 'paint.set(oldPaint)' in capture and 'capturingLibraryComposite=false' in capture
assert 'Project saved; artwork preview unavailable' in body
print('PASS library preview: actual canvas paths, full composite, no original-photo fallback, snapshot before save')
