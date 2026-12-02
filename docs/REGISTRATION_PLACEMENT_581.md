# Registration placement ownership (development 581)

Research: Android's UI-layer and saved-state guidance favors an explicit source of truth over inferring user intent from a display representation.
- https://developer.android.com/topic/architecture/ui-layer
- https://developer.android.com/topic/libraries/architecture/saving-states

The compact-layout editor now persists its automatic/manual ownership with the mark coordinates and copies that state into render snapshots. Any nonzero drag changes ownership to manual; cancellation restores both coordinates and ownership. Explicit reset, resize, reframe and layout changes clear the previous ownership. Old projects without the flag retain stored coordinates rather than guessing their provenance; Reset all four marks restores automatic placement.

Scope: this corrects editor refresh and serialization. The shared export geometry still has its historical near-compact normalization for differences between original and prepared-raster heights. Explicit export-frame provenance requires a separate cross-exporter change and is not claimed fixed here.

Qualification: 16,000 local ownership assertions and M5SnapshotCopyTest pass. Source wiring and the full Android/release gates are pending on GitHub; no published build changed.
