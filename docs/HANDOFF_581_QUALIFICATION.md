# Claude handoff — 581 qualification blocker

Status: 581 source consolidated at 15233b2687544772e3caadfcf51d6cd81e54aedc; 580 remains the last published known-good release. Host/Android qualification of the first ASCII tone correction (46879452646) passed. Later Android crop tests have passed some runs and failed others with input injection ownership, orientation-cycle or focus errors. Release run 46885747370 failed focus before a rotation tap; library preview passed. Do not interpret this as proof of a production crop geometry defect or as a qualified release.

Targeted correction: independently run both mandatory Android cases in fresh perf-only emulator app state. The Crop case explicitly seeds the post-onboarding preference before launch and waits for its activity to gain focus. No production preferences are changed. Keep per-turn real touchscreen injection and exact pixel comparisons, no retries on behavioral failures. Capture focused-window/activity diagnostics on failure.

Acceptance: both fresh-process cases pass on the exact release commit; full host qualification passes; release asset checksums match. If focus still fails, use window/activity/logcat diagnostics before changing production code. Do not bypass or loosen the behavioral gate.

Handoff priorities after baseline: finish targeted ASCII controls, UI regression audit, prototype style improvements, palette checks, physical cut optimization, and assemble the prioritized Claude prompt. Heavy cross-exporter registration ownership, Snip/render lifecycle architecture, incremental rendering and device performance remain Claude tasks. No private photo committed.
