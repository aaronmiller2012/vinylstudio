#!/usr/bin/env python3
"""Guard the vector-only and selected-layer library preview regression."""
from pathlib import Path
root=Path(__file__).resolve().parents[1]
s=(root/'app/src/main/java/com/halftonestudio/StudioActivity.java').read_text()
body=s.split('private void saveProjectToLibrary(String projectName,boolean saveAs,Runnable afterSaved)',1)[1].split('private void openLibraryProject',1)[0]
assert 'ArtworkDocumentExport.newStyle(newStyleResult,newStyleVectors' in body
assert 'newStyleVectors.source==newStyleResult' in body
assert 'StudioProjectThumbnails.renderPage(thumbnailPage)' in body
assert 'ArtworkDocumentExport.specialty(specialtyVectorCache' in body
assert 'ArtworkDocumentExport.stipple(stippleVectorCache.layers' in body
assert 'renderLayeredPreview(thumbnailCell,360,-1,thumbnailPresentation)' in body
assert 'renderTessPreview(thumbnailTess,360,-1,thumbnailPresentation)' in body
assert 'renderTonalPreview(thumbnailTonal,360,-1,thumbnailPresentation)' in body
assert 'StudioProjectThumbnails.encode(photoSnap)' not in body
assert 'waitingForLibraryPreview' in body and 'requestedRevision' in body
assert 'Project saved; artwork preview unavailable' in body
print('PASS library preview: vector composites, full layers, render readiness and no raw-photo substitution')
