#!/usr/bin/env python3
"""Guard the shared panel routing, including the formerly blank Marks panel."""
from pathlib import Path
import re
s=Path('app/src/main/java/com/halftonestudio/StudioActivity.java').read_text()
builder=s.split('private void populateShelfPanel(){',1)[1].split('private void refreshShelfPanel(){',1)[0]
routes=[int(x) for x in re.findall(r'case (\d+):',builder)]
assert routes==list(range(11)), routes
for expected in ['case 5:marksPanel();break;','case 6:if(boundaryPanelSelected)boundaryPanel();else cutPanel();break;',
                 'case 7:exportStepPanel();break;','case 8:snipPanel();break;','case 10:levelsPanel();break;']:
    assert expected in builder, expected
refresh=s.split('private void refreshShelfPanel(){',1)[1].split('private String toolPanelCacheKey',1)[0]
assert 'tool<0||tool>10)return;' in refresh
assert refresh.index('tool<0||tool>10') < refresh.index('host.removeAllViews()')
assert refresh.index('try{populateShelfPanel();}finally{sheetContent=host;}') < refresh.index('host.removeAllViews()')
assert 'host.addView(replacement' in refresh
assert 'sheetScroll.post(()->sheetScroll.scrollTo(0,y))' in refresh
assert 'if(tool==3)updateVisibleLayerCutLabels();' in refresh
assert 'requestRender()' not in refresh
navigation=s.split('private void setToolInternal(int t){',1)[1].split('private void rebuildLayers(){',1)[0]
assert 'populateShelfPanel();' in navigation
assert 'switch(tool)' not in navigation and 'switch(tool)' not in refresh
d=Path('app/src/androidTest/java/com/halftonestudio/DeviceRegression.java').read_text()
assert 'cases.put("m11_marks_refresh_preserves_panel",this::marksRefresh)' in d
assert 'clickableText(root,"Reset all four marks")!=null' in d
print('PASS unified routing for all eleven shelf tools, atomic replacement, registration action regression wiring')
