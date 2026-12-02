# 582 — specialty style hue persistence

Confirmed source defect: style memory stored the visible colors and rank/order but not hue bases or the angle. activateNewStyle then reset hue to zero every time. The current-style top-level project hue fields did not solve persistence for inactive styles.

Fix: store a defensively copied hue bank and angle per style, serialize optional fields inside each existing style memory entry, clear memory when loading another project, and restore without rotating the stored RGB colors. Camouflage default selection still deliberately creates a fresh hue bank. Legacy memory entries without a valid nine-slot base retain visible colors with a zero hue angle; no inferred original angle. Existing named palette semantics are unchanged.

Validation: standalone StyleHueMemory and StyleHueMemory582Test compiled with local javac and executed successfully: 7,003 assertions over 1,000 randomized cases including defensive copies, style isolation, simulated field round trips, bounds and legacy fallback. Added a host source guard and wired the new test into M3. Android compilation, actual project save/reopen and multi-style device testing still required. The test exercises the pure hue state, not Android serialization. No renderer, export geometry, release branch or build metadata changes.

Remaining palette tasks: named palette save during unfinished auto rendering, exact RGB behavior of inverse hue edits, tonal source-order consistency, and physical device validation.
