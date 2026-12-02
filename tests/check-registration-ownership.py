#!/usr/bin/env python3
from pathlib import Path
s=(Path(__file__).resolve().parents[1]/'app/src/main/java/com/halftonestudio/StudioActivity.java').read_text()
materialize=s.split('private void materializeMarkLayout(){',1)[1].split('private void requestRegistrationRender(){',1)[0]
assert 'RegistrationPlacementState.refresh(settings,w,h)' in materialize
assert 'isAboveBelowNear' not in materialize and 'materializedCompactMarks' not in s
assert 'RegistrationPlacementState.move(settings,draggedMark,pos[0],pos[1],gw,gh)' in s
assert 'originalMarksAutoCompact=settings.marksAutoCompact;' in s
assert 'settings.marksAutoCompact=originalMarksAutoCompact;' in s
assert 'out.put("marksAutoCompact",RegistrationPlacementState.restoredAutomatic(s.marksAutoCompact,s.markLayout,s.marks))' in s
assert 'RegistrationPlacementState.restoredAutomatic(json.optBoolean("marksAutoCompact",false),s.markLayout,s.marks)' in s
import re
assert not re.search(r'settings\.marks=null;(?!settings\.marksAutoCompact=false;)',s)
print('PASS explicit registration ownership, rollback, persistence and reset wiring')
