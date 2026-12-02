#!/usr/bin/env python3
from pathlib import Path
s=(Path(__file__).resolve().parents[1]/'app/src/main/java/com/halftonestudio/StudioActivity.java').read_text()
early=s.split('private boolean matPreflightRefused(){',1)[1].split('private float[][] sizeAdvisorMarks(',1)[0]
assert 'CricutSizeAdvisor.minimumEstimate(widthIn,imageW,imageH' in early
assert 'sizeAdvisorMarks(widthIn,true)' in early
assert 'CricutMatPreflight.fitsMat(low.sheetWidthMm,low.sheetHeightMm,mat)' in early
marks=s.split('private float[][] sizeAdvisorMarks(',1)[1].split('private CricutSizeAdvisor.Estimate sizeEstimate(',1)[0]
assert 'if(currentWidth&&settings.marks!=null)return settings.marks;' in marks
assert 'CricutSizeAdvisor.layoutMarks(settings.markLayout,widthIn,imageW,imageH' in marks
dialog=s.split('private CricutSizeAdvisor.Estimate sizeEstimate(',1)[1].split('private String cricutSizeFeedback(',1)[0]
assert 'CricutSizeAdvisor.estimate(widthIn,imageW,imageH' in dialog
assert 'sizeAdvisorMarks(widthIn,currentWidth)' in dialog
print('PASS distinct early-refusal bound and size feedback with saved registration layout')
