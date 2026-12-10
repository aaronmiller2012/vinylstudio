from pathlib import Path
import xml.etree.ElementTree as ET
p=Path('app/src/main/java/com/halftonestudio')
g=(p/'CutGeometryConditioner.java').read_text();s=(p/'VinylStyleSuite.java').read_text();u=(p/'StudioActivity.java').read_text();f=(p/'StudioProductFlows.java').read_text()
assert 'CutRepairGrid.plan(spanX,spanY,minMm,gapMm,MAX_PIXELS)' in g and 'if(grid==null)throw new BudgetExceededException' in g
# M8: both over-budget call sites still fall back to grouped repair, and an unrepaired sheet is
# deferred to the capped windowed repair only when the caller passed a deferred list. 586: the
# caller passes one for organic styles and windowedRepairEligible (Topographic) only; exact
# geometric styles pass null. Behaviour: M8RepairFeasibilityTest (3, 3b), TopographicRepair586Test.
assert s.count('if(!repairBySeparatedGroups(result,layer,minimumMm,gapMm)&&deferred!=null)deferred.add(layer);')==2
assert s.count('conditionForCutting(out,copy,min,gap,!organic,windowed?deferred:null);')==1
assert 'final boolean windowed=organic||windowedRepairEligible(style);' in s
assert 'static boolean windowedRepairEligible(int style){return style==TOPOGRAPHIC;}' in s
assert 'CutRepairPartitions.group' in s and 'CutRepairGrid.openingRadius(minMm,p)' in g
# 572: the cut ZIP is no longer re-read to share; inspection-only (review) exports are refused for every
# destination except the review ZIP, and only cutting roles can be shared. Behaviour: V3ExportBundleTest
# ("inspection-only bundle is never sent to Cricut", "a reference cannot be shared as a cutting file").
assert 'if(destination!=DEST_ZIP&&!ready.qualified())' in u
assert 'Only cutting files can be shared to a cutter' in (p/'SharedExportFiles.java').read_text()
assert 'ParallelGeometry.configureMemoryBudget' in u and 'onTrimMemory(int level)' in u
assert 'StylePickerFamilies.matches(category,choice.category,choice.previewKind)' in u and 'StylePickerFamilies.tabs()' in u
assert 'paletteRequest!=layeredPhotoPaletteRequest' in u and 'sourceRevision!=photoRevision' in u and 'R.string.photo_suggestion_skipped' in u
strings={e.attrib['name'] for e in ET.parse('app/src/main/res/values/strings.xml').getroot().findall('string')}
assert {'export_inspection_only_title','export_inspection_only_message','photo_suggestion_skipped','photo_suggestion_memory','photo_suggestion_busy'}<=strings
assert 'bash tests/run-nas-source-preflight.sh' in Path('BUILD_ON_NAS.sh').read_text()
print('PASS M6 production call-site and resource wiring')
