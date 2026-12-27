#!/usr/bin/env python3
"""Guide copy and wiring contract (589: guided tour, 17-topic Tips & Tricks, one-time hint cards). No Android SDK needed."""
from pathlib import Path
from xml.etree import ElementTree as ET
import re
root=Path(__file__).resolve().parents[1]
src=root/'app/src/main/java/com/halftonestudio'
strings={n.attrib['name']:n.text or '' for n in ET.parse(root/'app/src/main/res/values/strings.xml').getroot().findall('string')}
java=(src/'VinylQuickStartGuide.java').read_text()
tour=(src/'GuidedTour.java').read_text()
overlay=(src/'CoachOverlay.java').read_text()
art=(src/'GuideArt.java').read_text()
policy=(src/'VinylGuidePolicy.java').read_text()
activity=(src/'StudioActivity.java').read_text()
everything='\n'.join(p.read_text() for p in src.glob('*.java'))
TOPICS=17
assert f'TOPICS={TOPICS};' in policy
assert 'KEY_SEEN="quickStartGuideSeenV2494"' in java, 'Existing users must not be re-onboarded'
assert 'KEY_TIPS="quickStartTipsEnabledV2494"' in java, 'Do not reset hint preferences'
for kind in ('title','body','tip'):
    ids=re.findall(r'R\.string\.guide_'+kind+r'_(\d+)',java)
    assert ids==[str(i) for i in range(TOPICS)], f'{kind}: topics must be complete and ordered: {ids}'
    assert f'guide_{kind}_{TOPICS}' not in strings, 'stale guide resource left behind'
    for i in range(TOPICS):
        txt=strings[f'guide_{kind}_{i}']
        assert len(txt)>(8 if kind=='title' else 40), (kind,i,txt)
        assert len(txt)<{'title':40,'body':190,'tip':115}[kind], ('keep it simple',kind,i,len(txt))
assert java.split('SCENES={',1)[1].split('}',1)[0].count('GuideArt.')==TOPICS, 'every topic needs an illustration'
# Every tour, hint and guide string is used, and every one used exists.
used=set(re.findall(r'R\.string\.((?:tour|hint|guide)_\w+)',everything))
have={n for n in strings if re.match(r'(tour|hint|guide)_',n)}
assert used==have, ('missing',sorted(used-have),'unused',sorted(have-used))
for n in have:
    if n.startswith('tour_') and n.endswith('_body'): assert 40<len(strings[n])<190, (n,len(strings[n]))
    if n.startswith('hint_') and n not in ('hint_got_it','hint_more'): assert 30<len(strings[n])<110, (n,len(strings[n]))
# Controls the guides name must exist under exactly that name in the editor.
labels=everything+'\n'.join(v for k,v in strings.items() if k not in have)
for name in ('Close points','Apply snip','Keep inside','Remove inside','Auto levels','Exposure','Shadows','Hue shift','Mounting surface',
             'Show all layers','Show cut risks','Send to Cricut','Light-area lines','Motif family','Cell density','Raised edge accent sheet',
             'Export assembly guide PDF','Save to library','Save as new project','Export project ZIP','Copy last crash report',
             '00-ALL-LAYERS-one-upload.svg','dimensions-dxf.txt','Tonal Stencil','Fish Scales'):
    assert any(name in strings[n] for n in have), f'{name}: no longer explained by any guide'
    assert name in labels, f'{name}: named by a guide but not in the app'
# 596: Show all layers sits directly below the layer count in both Layers panels.
for start,end in (('private void newStyleLayersPanel(){','private static boolean isLayeredSpecialtyId('),('private void unifiedLayersPanel(){','private void selectUnifiedLayer(')):
    panel=activity[activity.index(start):activity.index(end)]
    assert panel.count('layerCountPicker(')==2 and panel.count('showAllLayersButton(')==2, start
    for part in panel.split('layerCountPicker(')[1:]:
        after=part[part.index('});')+3:].lstrip()
        assert after.startswith(('if(!silhouetteOnly())showAllLayersButton(','if(!underlayRequested())showAllLayersButton(')), (start,after[:80])
assert '11.5-inch' in strings['guide_body_3'] and '11 × 11 inches' in strings['guide_body_3']
assert 'test cut on scrap' in strings['guide_tip_11'] and 'Test on scrap' in strings['tour_finish_body']
assert 'not Print Then Cut' in strings['guide_tip_12'] and 'Heat-transfer vinyl' in strings['guide_tip_15']
# Remove inside is the editor's default, so outlining a subject without this instruction deletes it.
assert 'snipAction=SnipMask.REMOVE_INSIDE' in activity
for n in ('guide_body_2','tour_snip_body','hint_snip'): assert 'choose Keep inside' in strings[n] or 'Choose Keep inside' in strings[n], n
# Wiring
assert 'postUi(()->startGuidedTour(true))' in activity, 'first run starts the tour with the demo photo'
assert 'chooseGuidedTour()' in activity and 'showTips(-1)' in activity
assert 'requestProjectSwitch(()->{closeCurrentProject();if(photo==null)startGuidedTour(true);}' in activity, 'replay must offer to save an open project'
assert 'if(guidedTour!=null&&guidedTour.running()){guidedTour.back();return;}' in activity
assert 'VinylQuickStartGuide.TITLES' in activity, 'Search help covers every topic'
assert 'VinylGuidePolicy.mayOfferShortcut(target,hasPhoto)' in java
assert 'Toast' not in java, 'hints must not cover the controls they explain'
for f in (overlay,art): assert 'ValueAnimator.areAnimatorsEnabled()' in f, 'respect the system animation setting'
for forbidden in (r'exportTo\(',r'requestRender',r'\bsettings\.\w'): assert not re.search(forbidden,tour+overlay+art), forbidden
print(f'Guide PASS: guided tour, {TOPICS} illustrated topics, one-time hints, control names match the app, cutting safety')
