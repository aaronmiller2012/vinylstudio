# 582 — named palette snapshot and tonal saved hue

Source defects: auto specialty save silently retained fallback colors if the render was stale and mutated the active swatch array when it was ready. Tonal named palette application passed unrotated saved bases to a physical-display mapping that inverse-rotates them, cancelling the saved hue.

Fix: validate final-render readiness before both the name dialog and the actual save/replace; capture rendered swatches in a detached array by physical slot, retaining existing values for omitted or dormant sheets. Manual swatches do not require a render to be saved. Map saved tonal bases directly to photographic source IDs, preserving inactive bases and applying stored hue exactly once. Existing physical-color editing paths retain inverse-hue behavior.

Validation: standalone NamedPaletteSnapshot582Test compiled and executed using host javac: 12,000 assertions passed. TonalSavedHue582Test and source guard added to M3; the full gate and Android application/device qualification are pending. Snapshot test covers pure array capture, not storage or UI. This does not change quantizer source ownership, named specialty palette hue flattening, or RGB precision during arbitrary manual hue edits. No release metadata or geometry changes.
