#!/usr/bin/env python3
"""Build 585 source contracts that complement the executable 585 regressions."""
from pathlib import Path
r = Path(__file__).resolve().parents[1]
src = (r / 'app/src/main/java/com/halftonestudio/StudioActivity.java').read_text()
suite = (r / 'app/src/main/java/com/halftonestudio/SuiteExportWriter.java').read_text()

# A1: a specialty-style edit (requestAlternate) marks the project edited when a photo is loaded.
alt = src.split('private void requestAlternate(boolean registrationOnly){', 1)[1].split('\n    }\n', 1)[0]
assert 'if(photo!=null)projectSession.markEdited();' in alt, 'A1: specialty edits must mark the project dirty'

# A2: auto-fit never publishes the pre-fit geometry as the final render.
fit = src.split('private void autoFitPaths(', 1)[1].split('\n    private ', 1)[0]
assert 'latest=fit.result' not in fit and 'renderedSerial' not in fit, 'A2: auto-fit must re-render, not publish'

# C7: Overprint columns restore clamps to the slider minimum.
assert 'static final int LAYERED_COLUMNS_MIN=8;' in src
assert 'layeredColumns=Math.max(LAYERED_COLUMNS_MIN,' in src

# B4: a Snip base is not forced unverified on suite styles; the final-sheet inspector decides.
assert 'geometryDecision.unverified+1' not in src
assert 'Solid Snip base contour requires independent physical review' not in suite

# B3: the Stipple render snapshot floors the same-sheet gaps; Shared mode has no 0.08 mm literal
# for same-sheet dots; the advisory preflight uses the floored (rendered) gap.
assert 'stippleSettings.flooredForCut(' in src
assert 'StipplePreflight.inspect(r,cutMinimumMm(),r.options.overprintGapMm)' in src
stipple = (r / 'app/src/main/java/com/halftonestudio/MultiColorStippleEngine.java').read_text()
assert 'grid.free(p.x,p.y,r,layer,.08f/mmPerPixel,true)' not in stipple

# B2: the app's Tonal render conditions every stacked sheet to the cut width and weed gap in
# effect (TonalSheetConditioning585Test proves the engine; this pins the app wiring).
assert 'final float tonalCutGap=PhysicalSliderFloor.gapMm(settings.bridgeMm,markMinCut);' in src
# 596: only the first quick preview and drafts skip it; the final pass never does.
assert 'final boolean first=pass==0,rough=draft||first;' in src
assert 'options.conditionForCut=!rough;options.cutGapMm=tonalCutGap;' in src

# A3: a style-family switch (style picker, project open, new project) cancels the other family's
# in-flight render and bumps its generation; suite cut preparation never starts for a style that
# is no longer selected.
sel = src.split('private void applyStyleSelection(StyleSelection s){', 1)[1].split('\n    }\n', 1)[0]
assert 'final boolean wasAlternate=alternateActive();' in sel
assert 'if(wasAlternate!=alternateActive())cancelOtherFamily(wasAlternate);' in sel
other = src.split('private void cancelOtherFamily(boolean specialtyAbandoned){', 1)[1].split('\n    }\n', 1)[0]
assert 'renderController.cancel(StudioRenderController.Lane.SPECIALTY);' in other and 'alternateGeneration++' in other
assert 'renderController.cancel(StudioRenderController.Lane.STANDARD);' in other and 'serial++' in other
assert 'discardCutReadyStages();' in other
prep = src.split('private void startNewStyleCutPreparation(int token,StyleKit.Result shown,', 1)[1].split('\n    }\n', 1)[0]
assert 'if(!newStyleActive()||token!=alternateGeneration)return;' in prep

# A4: the open path records an owner in the cache transaction, the editor persists that owner in
# the same SharedPreferences edit as its JSON, restore uses ProjectEncodedOriginal.restore, and both
# save paths pass the owner to the provenance gate (ProjectOriginalOwner585Test proves the cache).
assert 'cacheCommit=ProjectEncodedOriginal.begin(getFilesDir(),encodedStage,openedOwner);' in src
assert 'encodedProjectOriginal=true;encodedOriginalOwner=openedOwner;' in src
assert 'encodedProjectOriginal=false;encodedOriginalOwner="";projectSession.markEdited();' in src
persist = src.split('android.content.SharedPreferences.Editor editorPrefs=getPreferences(MODE_PRIVATE).edit();', 1)[1].split('.apply();', 1)[0]
assert 'ENCODED_ORIGINAL_OWNER_PREF' in persist and 'editorPrefs.putString("editor",saved.editor)' in persist
assert 'ProjectEncodedOriginal.restore(encodedProjectOriginal,' in src
assert src.count('getFilesDir(),requireArchiveOriginal,requireArchiveOwner);') == 2
assert src.count('final String requireArchiveOwner=encodedOriginalOwner;') == 2

# B5: "Maximum cut sheet: 11 x 11 inches, including registration marks" for every mat and cutter.
pre = (r / 'app/src/main/java/com/halftonestudio/CricutMatPreflight.java').read_text()
assert 'static final double LIMIT_SHORT_IN=11.0,LIMIT_LONG_IN=11.0;' in pre
writer = (r / 'app/src/main/java/com/halftonestudio/CutSheetZipWriter.java').read_text()
assert 'else CricutMatPreflight.requireMaximumSheet(report.widthMm,report.heightMm,name);' in writer
mat = src.split('private String selectedCricutMat(){', 1)[1].split('\n    }\n', 1)[0]
assert 'MAT_12X24' not in mat and 'sizeEstimate' not in mat, 'B5: never infer a mat from the sheet size'
early = src.split('private boolean matPreflightRefused(){', 1)[1].split('\n    }\n', 1)[0]
assert 'outputDeviceId!=OutputDeviceProfile.CRICUT||' not in early, 'B5: the early refusal covers every cutter'
assert 'Use 12 × 24 mat' not in early

# B8: Tonal sheets use the shared artwork frame (circle-crop padding budget), not a re-layout of
# the resolved marks (TonalCircleFrame585Test proves the sheet size and mark positions).
mse = (r / 'app/src/main/java/com/halftonestudio/MultilayerStencilEngine.java').read_text()
svg = mse.split('public String svg(int layerIndex) {', 1)[1].split('\n        }\n', 1)[0]
assert 'RegistrationMarks.artworkLayout(widthMm,heightMm,' in svg and 'options.circleCrop' in svg
assert 'RegistrationMarks.layout(' not in svg

# B9: a capped finding report stays UNVERIFIED but is labelled as capped (FindingCap585Test).
pol = (r / 'app/src/main/java/com/halftonestudio/CutSafetyReviewPolicy.java').read_text()
assert 'new Decision(observed.critical,observed.narrow,observed.unverified+1,true)' in pol
fin = (r / 'app/src/main/java/com/halftonestudio/FinalCutSheetSafety.java').read_text()
assert 'if(decision.capped)details.append(' in fin and 'unknown+=decision.unverified' in fin

# B7: the ZIP picker proposes an inspection-only name for an unqualified export.
assert 'ExportFileNames.cutZip(projectLabel,currentStyleName(),ready.qualified())' in src
# B14: the export weed-gap floor is the 0.254 mm physical minimum.
scg = (r / 'app/src/main/java/com/halftonestudio/StyleCutGeometryPreflight.java').read_text()
assert 'return Math.max(VinylEngine.MINIMUM_CUT_WIDTH_MM,gap);' in scg

# C10: Weighted Stipple exports carry its own name.
name = src.split('String currentStyleName(){', 1)[1].split('\n    }\n', 1)[0]
assert 'if(tessellationMode)return tessellationStyleName(tessellationStyle);' in name
helper = src.split('static String tessellationStyleName(int style){', 1)[1].split('\n    }\n', 1)[0]
assert 'style==TessellationEngine.STIPPLE?"Weighted Stipple"' in helper and '"Voronoi Mosaic"' in helper and '"Grid Mosaic"' in helper
assert '"Weighted Stipple"' in src.split('final String[] names={"Tonal Stencil","Voronoi Mosaic","Grid Mosaic"', 1)[1][:200]

# C5: re-selecting Weighted Stipple keeps "Custom" swatches; the promised Regenerate action exists.
assert 'if(!"Custom".equals(tessPalette))tessPalette="Photo-derived";' in src
assert 'if(idx==18&&!"Custom".equals(tessPalette))suggestStipplePhotoColors();' in src
assert 'if(photo!=null)action(derived,"Regenerate swatches from photo",()->{' in src
assert 'Manual edits are kept until you choose Regenerate swatches from photo.' in src

# C3: first activation of a suite style is seeded from the fixed initial bank, not the live tess bank.
act = src.split('final boolean savedPalette=newStylePaletteMemory[id]!=null;', 1)[1].split('newStylePaletteRanks=', 1)[0]
assert 'expandNewStyleSwatches(DEFAULT_TESS_COLORS.clone())' in act and 'expandNewStyleSwatches(tessColors)' not in act
assert 'private int[] tessColors=DEFAULT_TESS_COLORS.clone();' in src

# C8: Colors numbers swatches by physical sheet (as Layers does) and names the Snip base sheet.
assert 'return "L"+PhysicalLayerLayout.physicalNumber(detailIndex,underlayRequested());' in src
colors = src.split('private void activeVinylSwatchesPanel(){', 1)[1].split('\n    private void colorPaletteOnlyPanel()', 1)[0]
assert colors.count('addSnipBaseSheetNote(host,') == 2 and 'labels[i]="L"+(i+1)+channel;' not in colors
assert 'TextView swatch=text(colorSheetLabel(slot),13,' in src
assert 'addSnipBaseSheetNote(derived,tessLayerCount);' in src

# M9 (snip edge): snipped pixels never receive vinyl; sub-gap transparent specks, notches and pinches
# are widened by clearing vinyl once on the whole subject, and a lower stacked sheet never removes a
# pixel of the sheet above (TonalSnipEdge585Test).
pe = (r / 'app/src/main/java/com/halftonestudio/PixelEdgeSheetConditioner.java').read_text()
assert 'int cleared=clearSnipNecks(mask,allowed,w,h,kg,snipNecks,fixed)+clearSnippedGaps(mask,allowed,w,h,kg,sum,fixed);' in pe
assert 'for(int i=0;i<n;i++)mask[i]=!tmp[i]&&allowed[i];' in pe, 'fills stay inside the allowed (shrinking) set'
stack = mse.split('static int conditionStack(', 1)[1].split('\n    }\n', 1)[0]
assert 'PixelEdgeSheetConditioner.condition(support,valid,w,h,mm,minMm,gapMm,allowed);' in stack
assert 'PixelEdgeSheetConditioner.condition(sheet,allowed,w,h,mm,minMm,gapMm,null,above);' in stack

# M5: Weighted Stipple's dot grid key is mixed (bijective), so HashMap buckets do not collapse on
# XOR diagonals (StippleGridHash585Test).
mcs = (r / 'app/src/main/java/com/halftonestudio/MultiColorStippleEngine.java').read_text()
assert 'private long key(int x,int y){return ((((long)x)<<32)^(y&0xffffffffL))*0x9E3779B97F4A7C15L;}' in mcs

print('PASS 585 hardening source contracts')
