from pathlib import Path
p=Path("app/src/main/java/com/halftonestudio")
s=(p/"StudioActivity.java").read_text()
prepare=s.split("private void requestPreparePhotoPreview(){",1)[1].split("private void render(){",1)[0]
assert "prepareLightingDebounce.schedule" in prepare
assert "startPreparePhotoPreview(false)" in prepare
assert "draft?RenderDraftPolicy.dimensions(sourceW,sourceH)" in prepare
assert "revision==photoRevision&&draft==sliderDragging" in prepare
assert "postOwnedBitmap(image" in prepare
alternate=s.split("private void requestAlternate(boolean registrationOnly){",1)[1].split("private void startNewStyleRender",1)[0]
assert "cancelNewStyleCutPreparation();cancelStippleCutPreparation();" in alternate
assert "++previewRequestId;" in alternate
for start,end in (("private void switchWorkspaceState(", "private final ArrayList<FrameLayout>"), ("private void closeCurrentProject(){","private void"), ("protected void onDestroy(){", None)):
    part=s.split(start,1)[1]
    if end: part=part.split(end,1)[0]
    assert "prepareLightingDebounce.cancel();" in part,start
print("PASS Prepare draft/final scheduling, cancellation on workspace/close, stale cut-stage invalidation")
