#!/usr/bin/env python3
"""582 (SM-T510 UI pass): a sheet-count change must never reuse a cached Layers card, and the
Adjust card's Base screen summary must follow the Spacing slider.

On the tablet, opening Layers after a render cached its card; tapping 9 sheets then rendered nine
sheets under a card that still said "5 sheets" and offered Delete/Skip buttons bound to the old
layer indexes (in a CMYK stack a stale "Delete L5" names an accent but index 3 is now Black).
The behaviour is covered on the device by DeviceRegression m582_layer_count_refreshes_panel; this
gate pins the two independent guards so neither is lost in a refactor.
"""
from pathlib import Path
s = Path('app/src/main/java/com/halftonestudio/StudioActivity.java').read_text()
def body(start, end, text=s): return text.split(start, 1)[1].split(end, 1)[0]

key = body('private String toolPanelCacheKey(int t){', 'private void setToolInternal(int t){')
assert '"|"+settings.layers.size()' in key, 'panel cache key must include the standard sheet count'

count = body('private void countLayersCommitted(int n,int[] precomputed,boolean selectNewAccent){',
             'private void layerCountControl(')
cmyk = count.split('if(settings.mode==VinylEngine.CMYK){', 1)[1].split('return;\n        }', 1)[0]
spot = count.split('reselectStandardLayers(n,precomputed);', 1)[1]
for name, path in (('CMYK', cmyk), ('spot', spot)):
    assert 'invalidateToolPanels();rebuildLayers();setToolInternal(3);requestRender();' in path, name
    assert path.index('invalidateToolPanels()') < path.index('setToolInternal(3)'), name

d = Path('app/src/androidTest/java/com/halftonestudio/DeviceRegression.java').read_text()
assert 'cases.put("m582_layer_count_refreshes_panel",this::layerCountRefreshesPanel);' in d
case = body('void layerCountRefreshesPanel()throws Exception{', 'private static View clickableDescription(', d)
assert 'chip.performClick()' in case and 'new int[]{8,5,4}' in case and 'restorePristineEditorForTest' in case

# Same tablet pass: the Adjust card's "Base screen" summary must follow the Spacing slider.
adjust = body('linkedMasterControlsNotice(controls);', 'private void chooseChannelLineStyle(int index){')
assert adjust.count('baseScreen.setText(baseScreenSummary());') == 2, 'both Spacing sliders refresh the summary'
assert 'controls.addView(baseScreen);' in adjust and '"Base screen: %.1f LPI' not in adjust
assert 'cases.put("m582_spacing_updates_base_screen",this::spacingUpdatesBaseScreen);' in d
print('PASS layer-count changes rebuild the Layers card; Base screen follows Spacing (device cases wired)')
