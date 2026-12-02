# 582 UI audit: shelf refresh

Confirmed source defect: refreshShelfPanel removed every existing child before switching on the current tool, but only handled tools 1–4. Registration layout changes explicitly called it while tool=5, resulting in a blank shelf. Other unsupported refresh calls could erase controls too.

Fix: share the eleven-tool routing table with initial navigation, reject invalid tool numbers before removing any attached content, construct a detached replacement panel, restore the host reference in finally, then swap the panel and retain scroll. Update layer cut-count labels on Layers refresh. Do not request rendering merely to rebuild the shelf. Existing canvas identity, zoom and navigation remain unchanged.

Qualification: checked source routing and replacement ordering. Added a mandatory host source guard to the M3 gate and an Android regression case (m11_marks_refresh_preserves_panel) that invokes both layout actions and checks the inverse layout label and reset control. This new case uses actual View.performClick, not touchscreen injection; it is available to the perf instrumentation suite, but is not yet part of the two-case release emulator gate. Host/Android compilation and actual execution remain pending. No 581 release changes.

Handoff: this is a targeted UI reliability fix. The remaining broader slider/default/navigation audit, palette checks, and artwork prototypes continue on development/582-handoff. Reserve renderer/export architecture for Claude.
