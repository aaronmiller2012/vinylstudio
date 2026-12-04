#!/usr/bin/env python3
"""582 P0: project open is transactional.

Nothing belonging to the open project (editor fields, encoded-original cache,
library identity) may change until every fallible acceptance step has passed.
The behaviour of the recoverable cache commit is proven by
ProjectLoadTransaction582Test; this check pins the call order in StudioActivity
so a later edit cannot quietly reintroduce the commit-before-decode defect.
"""
from pathlib import Path
s = Path('app/src/main/java/com/halftonestudio/StudioActivity.java').read_text()
o = Path('app/src/main/java/com/halftonestudio/ProjectEncodedOriginal.java').read_text()

start = s.index('posted=postUi(()->{\n            if(ownership.isCancelled()||!projectSession.isCurrentLoad(loadToken)')
end = s.index('pendingProjectLoads.remove(ownership);', start)
accept = s[start:end]

order = [
    'projectSession.revision()!=openedAtEditRevision',
    'decoded=decodeProject(projectJson)',
    # 585 (A4): the commit records the opening project's owner token.
    'cacheCommit=ProjectEncodedOriginal.begin(getFilesDir(),encodedStage,openedOwner)',
    'ownership.transferToUi()',
    'cacheCommit.finish()',
    'acceptedSettings=applyDecodedProject(decoded)',
]
positions = [accept.index(token) for token in order]
assert positions == sorted(positions), list(zip(order, positions))
# The immediate (non-revocable) commit must not be used by the open path.
assert 'ProjectEncodedOriginal.commit(' not in accept
# Refused ownership rolls the cache back before the lease is discarded.
refused = accept.split('if(!ownership.transferToUi()){', 1)[1].split('}\n            try{cacheCommit.finish();}', 1)[0]
assert refused.index('cacheCommit.rollback()') < refused.index('discardProjectLoad(ownership)')
# A decode failure leaves the cache untouched: begin() comes strictly after it.
decode_fail = accept.split('try{decoded=decodeProject(projectJson);}', 1)[1].split('cacheCommit=ProjectEncodedOriginal.begin', 1)[0]
assert 'discardProjectLoad(ownership)' in decode_fail and 'return;' in decode_fail

# decodeProject is pure: it never assigns editor fields; applyDecodedProject does.
decode = s.split('private DecodedProject decodeProject(JSONObject json) throws JSONException {', 1)[1].split('private static final class DecodedProject', 1)[0]
import re
for field in ['projectSourceSchema', 'newerProjectSchemaWarning', 'projectEngineBuild', 'projectSourceJson',
              'autoSilhouetteColor', 'autoSilhouetteColorManual', 'silhouetteOnlyMode', 'chosenProfile',
              'designType', 'selectedPaletteKey', 'preparedPhotoPalette', 'preparedPhotoPaletteKey',
              'newStyleHueBaseColors', 'newStyleHueDegrees', 'settings']:
    # An unqualified assignment (not d.field= / s.field=) would write the live editor.
    assert not re.search(r'(?<![\w.])' + field + r'\s*=(?!=)', decode), field
assert not re.search(r'(?<![\w.])paletteReversed\.(clear|put)', decode)
apply = s.split('private VinylEngine.Settings applyDecodedProject(DecodedProject d){', 1)[1].split('private VinylEngine.Settings fromJson', 1)[0]
assert 'throw' not in apply and 'json' not in apply.lower().replace('projectsourcejson', '')
# Legacy callers (undo, autosave) still decode before applying.
assert 'return applyDecodedProject(decodeProject(json));' in s

# Startup recovers an open interrupted by process death before reading the cache.
create = s[s.index('try{ProjectEncodedOriginal.recover(directory);}') - 400:]
assert create.index('ProjectEncodedOriginal.recover(directory)') < create.index('encodedProjectOriginal=prefs.getBoolean("encodedProjectOriginal",false)')

# Cache transaction invariants.
assert 'recover(appDir); // never stack on an interrupted transaction' in o
assert o.index('writeDurably(new File(appDir,JOURNAL)') < o.index('move(staged.pending,target)')
assert 'static void clear(File dir)' in o and 'new File(dir,JOURNAL).delete()' in o
print('PASS 582 transactional project open: decode -> recoverable cache commit -> ownership -> apply; startup recovery')
