#!/usr/bin/env python3
"""Structural review of the Android-specific state boundaries; JVM tests own math."""
from pathlib import Path
p=Path(__file__).resolve().parents[1]
s=(p/'app/src/main/java/com/halftonestudio/StudioActivity.java').read_text()
start=s.index('private void loadProject(') if 'private void loadProject(' in s else s.index('private void loadProject')
end=s.index('private JSONObject toJson',start)
load=s[start:end]
assert 'ProjectOpenPreflight.validate(projectJson)' in load
assert 'final VinylEngine.Settings saved=fromJson(projectJson)' not in load
# 582: decode is pure (decodeProject) and is applied only after the original
# cache commit and ownership transfer succeed; see check-project-load-transaction-582.py.
assert load.index('posted=postUi(()->{') < load.index('decoded=decodeProject(projectJson)')
assert load.index('projectSession.revision()!=openedAtEditRevision') < load.index('decoded=decodeProject(projectJson)')
assert load.index('decoded=decodeProject(projectJson)') < load.index('acceptedSettings=applyDecodedProject(decoded)')
assert 'skipNextPhotoPaletteSuggestion=true;changedPhoto();' in load
assert 'skipNextPhotoPaletteSuggestion=true;\n                changedPhoto();' in s
assert 'newStyleHueBaseColors=newStyleColors.clone();' in s
assert 'if(!freezeRenderedNewStylePalette())return;' in s
assert 'PhysicalLayerColorReverse.reverse(' in s
assert 'projectSettingsSnapshot=toJson(exportSettings).toString()' in s
assert 'exportSettings=CutWidthPolicy.snapshot(captured.settings);' in s and 'exportSettings.paper=paper;' in s
surface=s.split('private void selectMountingSurface(int color){',1)[1].split('private void usePreset(',1)[0]
assert 'projectSession.markEdited()' in surface and 'scheduleEditorAutosave()' in surface
assert 'lifecycleEditorSnapshot.invalidate()' in surface and 'invalidateToolPanels()' in surface
assert 'latest.settings.paper' not in surface and 'requestRender(' not in surface and 'requestAlternate(' not in surface
assert 'cv.drawColor(settings.paper)' in s and 'int inspectionPaper=settings.paper;' in s
assert 'renderStandardCompositePreview(result,1600,base,baseOnly,paper)' in s
assert 'productionSummary(result,paper)' in s
assert 'ArtworkDocumentExport.standard(latest,base,baseOnly,true,paper)' in s
assert 'continuousStyle,settings.paper}' in s
assert 'putZip(zip,"project-settings.json",projectSettingsSnapshot)' in s
assert 'projectSourceJson.remove("dotToDotPortrait")' in s
assert (p/'app/src/main/java/com/halftonestudio/ProjectOpenPreflight.java').exists()
print('PASS UI integration: accepted project load, restore palette, auto swatches, serialized export snapshot, legacy migration')
