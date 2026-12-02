# Build 582 — slider input history audit

Android documentation distinguishes progress changes initiated by users (touch or keys) from programmatic updates, while start/stop callbacks describe touch only:
https://developer.android.com/reference/android/widget/SeekBar.OnSeekBarChangeListener
https://android.googlesource.com/platform/frameworks/base/+/master/core/java/android/widget/AbsSeekBar.java

Source findings: all three native slider families checkpointed immediately on touch start, clearing redo on an unchanged gesture. Discrete user changes lacked a checkpoint. Hue unconditionally refreshed the shelf and artwork on touch stop, but omitted swatch refresh for discrete edits.

Fix: SliderEditSession lazily records a checkpoint on the first changed touch value, and on each discrete user change. Unchanged releases do not request a final render. Standard and physical slider draft/final behavior and callback signatures are preserved. Hue rejects pending auto-palette edits before history creation, refreshes swatches for discrete changes and attempts to restore keyboard focus after the rebuild.

Validation: compiled the standalone policy and its test with javac; 10 assertions passed locally. Added a source integration guard, mandatory M3 host test, expanded existing unchanged-touch device test and added an accessibility SET_PROGRESS/Undo device case. Full repository compilation, lint, CI, real Android keyboard and accessibility focus verification remain pending. The instrumentation cases are registered in the perf sandbox suite, not newly added to the release emulator gate. No claim that every clamping callback is a semantic edit; drag-away-and-back history coalescing and interruption/detachment require separate follow-up. No release metadata or renderer/export architecture changes.

Branch: development/582-handoff only.
