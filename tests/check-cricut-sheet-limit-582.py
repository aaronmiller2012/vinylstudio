#!/usr/bin/env python3
"""582 audit P0#3: one Cricut cut-sheet envelope, the user's 11 in limit.

CricutMatPreflight owns the enforced limit (11 x 11 in on 12x12; 585 B5: also 11 x 11 in on 12x24,
the 582 assumption of 11 x 23.5 in is withdrawn, and every other cutter profile gets the same
maximum through requireMaximumSheet) and
keeps the manufacturer area (11.5 in) for messages only. Every consumer reads it from there:
the size advisor, circular-mark padding, the early refusal, and the writer's fail-closed
check of every actual sheet and of the combined single-upload SVG. CricutSheetLimit582Test
proves it on real exports.
"""
from pathlib import Path
import re
src = Path('app/src/main/java/com/halftonestudio')
pre = (src / 'CricutMatPreflight.java').read_text()
assert 'static final double LIMIT_SHORT_IN=11.0,LIMIT_LONG_IN=11.0;' in pre
assert 'static final double HARDWARE_SHORT_IN=11.5,HARDWARE_LONG_IN=23.5;' in pre
assert 'static final double SHORT_MM=LIMIT_SHORT_IN*25.4;' in pre and 'static final double LONG_MM=LIMIT_LONG_IN*25.4;' in pre
# The manufacturer area never decides a fit.
fit = pre.split('static String requiredMat(', 1)[1].split('\n    }', 1)[0]
assert 'SHORT_MM' in fit and 'LONG_MM' in fit and 'HARDWARE' not in fit

# No second copy of a mat limit anywhere in production code.
for f in src.glob('*.java'):
    if f.name == 'CricutMatPreflight.java':
        continue
    t = f.read_text()
    for bad in re.finditer(r'(11\.5|23\.5)f?\s*\*\s*25\.4|25\.4f?\s*\*\s*(11\.5|23\.5)|29[12]\.[0-9]|"11\.5 ×', t):
        raise AssertionError(f'{f.name}: hard-coded Cricut limit {bad.group(0)!r}')
adv = (src / 'CricutSizeAdvisor.java').read_text()
assert 'private static final double SHORT=CricutMatPreflight.SHORT_MM;' in adv
assert 'private static final double LONG=CricutMatPreflight.LONG_MM;' in adv
assert 'final float makerShortMm=(float)CricutMatPreflight.SHORT_MM;' in (src / 'RegistrationMarks.java').read_text()

# The writer checks every actual sheet and the combined upload against the selected mat.
w = (src / 'CutSheetZipWriter.java').read_text()
assert 'if(outputDeviceId==OutputDeviceProfile.CRICUT)\n            CricutMatPreflight.requireFits(report.widthMm,report.heightMm,name,selectedMat);\n        else CricutMatPreflight.requireMaximumSheet(report.widthMm,report.heightMm,name);' in w
assert 'CricutMatPreflight.requireFits(whole.widthMm,whole.heightMm,CombinedLayerSvg.FILENAME,selectedMat);' in w
# Every cut writer selects the mat.
for f in ('StudioActivity.java', 'SuiteExportWriter.java'):
    t = (src / f).read_text()
    assert t.count('new CutSheetZipWriter(') == t.count('.selectMat('), f

# The early refusal names both limits; the UI never quotes the manufacturer area as the limit.
a = (src / 'StudioActivity.java').read_text()
early = a.split('private boolean matPreflightRefused(){', 1)[1].split('\n    private ', 1)[0]
assert 'CricutMatPreflight.limitLabel(mat),CricutMatPreflight.hardwareLabel(mat)' in early
fail = (src / 'ExportFailureText.java').read_text()
assert 'm.contains("cricut mat limit")' in fail
assert '11 × 11 inches' in Path('app/src/main/res/values/strings.xml').read_text()
print('PASS 582 Cricut sheet limit: one 11 in envelope for advisor, marks, early refusal, sheets and combined SVG')
