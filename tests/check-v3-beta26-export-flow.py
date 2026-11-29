#!/usr/bin/env python3
"""Enforce safety and atomic-save requirements for every style export path."""
from pathlib import Path
root=Path(__file__).resolve().parents[1]
s=(root/'app/src/main/java/com/halftonestudio/StudioActivity.java').read_text()
writer=(root/'app/src/main/java/com/halftonestudio/CutSheetZipWriter.java').read_text()
compat=(root/'app/src/main/java/com/halftonestudio/CutSvgCompatibility.java').read_text()
for call in ('exportNewStyle(null)','exportSilhouetteOnly(null,currentUnderlay())','exportAlternate(null)'):
    assert call in s, 'Specialty route bypasses prepare-before-save: '+call
# 572: four producers seal a verified bundle; the ZIP staged from it is verified (StagedCutZip.from)
# before the picker opens and again after publication. Behaviour: Build570MazeZipRegressionTest,
# V3ExportBundleTest, ExportQualificationMatrix.
assert 'offerPreparedSpecialtyBundle' in s and 'publishPendingZip' in s
assert s.count('PreparedExport.seal(stage,')>=4, 'bundle sealing absent on an export route'
assert 'stage.verify();' in (root/'app/src/main/java/com/halftonestudio/StagedCutZip.java').read_text().split('static StagedCutZip from(')[1].split('File verifiedFile()')[0]
assert 'publishStagedCutZip(zip,uri)' in s
assert 'discardPreparedSpecialtyCutZip()' in s
assert 'if(req==EXPORT||req==ALTERNATE_EXPORT){' in s
assert 'if(!reviewApproved && narrowFindingCount()>0)' in writer
assert 'NOT-CUT-QUALIFIED.txt' in writer
assert 'CricutMatPreflight.requireFits' in writer
assert 'CutSvgCompatibility.verify(svg,outputDeviceId)' in writer
assert 'deviceId==OutputDeviceProfile.CRICUT&&count>MAX_ELEMENTS' in compat
assert 'params.sourceFindings=cutReview.requiresConfirmation();' in s
assert 'cuts.noteSourceFindings(p.sourceFindings);' in (root/'app/src/main/java/com/halftonestudio/SuiteExportWriter.java').read_text()
assert 'preparingSpecialtyCutZip=false;' in s[s.index('if(cutReview.requiresConfirmation()&&!acknowledgedCutSafety)'):s.index('stage=VerifiedExportBundle.builder(getCacheDir());',s.index('if(cutReview.requiresConfirmation()&&!acknowledgedCutSafety)'))]
for f in ('V3AllStyleExportMatrixTest.java','V3ExportProfilesTest.java'):
    assert (root/'tests'/f).is_file()
print('PASS alternate-style pre-save, incomplete warnings, per-cutter path and mat gates')
