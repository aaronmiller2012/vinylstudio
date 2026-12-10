#!/usr/bin/env python3
"""586 (SM-T510, release-exact R8 smoke): the Export panel must follow render readiness.

A 585-saved project restored onto the Export tab showed "Final artwork is not ready" next to a
finished render, and kept saying so until the user left the tab and came back. The same happened
when Export was opened while any specialty style was still rendering: the panel is built once
when opened, and neither specialty completion path rebuilt it. The behaviour is covered on the
device by DeviceRegression m586_export_panel_follows_render_readiness; this gate pins the three
refresh points so none is lost in a refactor.
"""
from pathlib import Path
s = Path('app/src/main/java/com/halftonestudio/StudioActivity.java').read_text()
def body(start, end, text=s):
    assert start in text, 'missing: ' + start
    return text.split(start, 1)[1].split(end, 1)[0]

helper = body('private void refreshExportPanelIfShown(){', '}')
assert 'activeWorkspace==5&&tool==7' in helper and 'refreshShelfPanel()' in helper
assert 'case 7:exportStepPanel();break;' in s, 'tool 7 must stay the Export step panel'

suite = body('private void startNewStyleRender(boolean draft){', 'private void startAlternateRender(boolean draft){')
final = suite.split('alternateReadyGeneration=token;alternatePreviewDraft=draft;', 1)[1]
assert 'refreshExportPanelIfShown();' in final.split('startNewStyleCutPreparation(', 1)[0], 'suite render completion'

cut = body('private void publishNewStyleCut(', 'private void startNewStyleCutPreparation(')
assert 'refreshExportPanelIfShown();' in cut, 'suite cut-ready publication'

legacy = s.split('private void startAlternateRender(boolean draft){', 1)[1]
published = legacy.split('alternateReadyGeneration=token;\n                    alternatePreviewDraft=draft;', 1)[1]
assert 'refreshExportPanelIfShown();' in published.split('artwork.invalidate();setRenderBusy(false);', 1)[0], 'legacy render completion'

# The readiness text itself and the guard that decides it are unchanged.
review = body('private void appendSpecialtyCutReview(LinearLayout panel){', 'if(newStyleActive()){')
assert 'if(!specialtyFinalReady()){' in review and 'Final artwork is not ready.' in review

d = Path('app/src/androidTest/java/com/halftonestudio/DeviceRegression.java').read_text()
assert 'cases.put("m586_export_panel_follows_render_readiness",this::exportPanelFollowsReadiness);' in d
case = body('void exportPanelFollowsReadiness()throws Exception{', 'void layerCountRefreshesPanel()', d)
assert '"maze.vortex","multilayer.tonal"' in case and 'openWorkspaceSubtoolForTest(5,3)' in case
assert 'restorePristineEditorForTest' in case and 'waitSettled(' in case
print('PASS Export panel rebuilt on suite render, suite cut-ready and legacy render completion (device case wired)')
