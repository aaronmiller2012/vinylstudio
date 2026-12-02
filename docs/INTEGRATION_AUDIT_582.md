# 582 — integration audit, 2026-12-02

Evidence: https://github.com/aaronmiller2012/vinylstudio/actions/runs/46916689788 (head f0ba7ab). Android assemblePerf and assemblePerfAndroidTest succeeded. The verify job failed in check-v3-fix14-tonal-ui.py because exact source contracts still described the old named palette capture and tonal hue path. Updated assertions retain the physical-order contract, check the snapshot/ready gate, and check direct mapping of saved bases without inverse rotation.

Android behavioral gate failed before crop testing: activities-final.txt identifies mCurrentFocus as the Nexus Launcher ANR dialog. This also occurred on the earlier slider commit run 46893641611. Do not treat it as a passing crop case or a proven app crash. Proposed CI-only mitigation: raise AVD guest RAM from 2048 to 3072 MB and capture a pre-instrumentation window dump, recovering only an already-observed Nexus Launcher ANR on the isolated emulator. No app ANRs hidden, no test retries, no behavioral assertions removed, no publication gate bypassed. Effectiveness is unverified; diagnose post-start ANRs separately if they recur.

Dedicated 582 workflow runs M3 and tonal contracts independently of earlier release gates and runs the 84-case tessellation diagnostic benchmark in a parallel job. It does not publish APKs. Require the COMPLETE marker and artifact evidence before claiming benchmark success. Local container lacks GitHub network access; full checkout/benchmark was not possible here. New workflow and emulator changes require CI verification.

Handoff branch only. Release build 581 remains untouched and metadata remains 581 until release integration. Keep experimental prismatic adaptation disabled.
