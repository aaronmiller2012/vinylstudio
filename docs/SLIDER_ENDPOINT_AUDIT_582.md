# 582 shared slider endpoint audit

Scope: development/582-handoff only. No changes to 581 or release metadata.

Reproduced with min=0, max=.21, step=.1: the old maximum maps to position 2 instead of 3. The final interval may be shorter than the regular increment. The corrected policy compares real neighboring values and maps the maximum explicitly to the final thumb position. The final thumb value is exactly the declared maximum.

Validation: local javac and Java execution of SliderEndpoint582Test passed 326,858 assertions across 5,006 ranges. The same test fails on the previous policy at maximum restoration. Existing SliderRangeRC157Test and the new test are wired into the M3 editor state gate. Full repository CI and Android UI verification remain pending.

Limitations: no proof yet that a shipped control uses an affected fractional endpoint; this is a common policy robustness fix. Range label precision and keyboard/accessibility undo, touch-no-change history, and per-style render effects remain separate audit items. No renderer or export architecture changes.
