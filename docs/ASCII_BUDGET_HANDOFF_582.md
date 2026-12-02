# 582 handoff: ASCII cut-path budget guidance

The engine retains its existing 4,986 contour threshold (4 reserved in the former 4,990 check). On overflow, identify the affected layer and the observed attempted contour count. Suggest spacing rounded up to the 0.005-inch slider increment using the greater of a 15% increase and a two-contour-per-cell area estimate. Explicitly label this as a starting estimate, not an exact budget guarantee. If the estimate exceeds the 0.400-inch slider maximum, recommend reducing artwork dimensions or selecting a less dense style. Do not mutate saved settings or publish partial sheets. Actual rendering and final cut validation remain authoritative.

Local tests: 20,003 budget guidance assertions, 12,008 slider policy assertions, and V3ShapeAreaToneTest all passed; frozen valid ASCII/Round/Line digests unchanged. Dense 11-inch black fixture at 2.5 mm spacing refused at 4,987 contours and advised about 0.220 inches. This is one synthetic test, not a measured fit at the suggested setting. Full CI and physical cuts pending. Automatic density/budget allocation remains a Claude engineering task.

## 581 qualification blocker update

Release run 46887445323 failed the isolated crop case with "Crop host activity never gained focus before opening dialog." The final diagnostics after test teardown showed NexusLauncher as focused; this does not identify the window which interfered during the test. The previous isolated fixture changes did not establish a reliable baseline. The host verification job was still running when checked. Do not bypass the mandatory test. Next investigation should capture activity/window state and logcat at the actual timeout before teardown, then distinguish launcher/lockscreen/startup dialog/lifecycle issues using the evidence. The 580 published release remains the fallback. Avoid repeated speculative crop geometry modifications.

Handoff plan: finish lightweight UI audit, style research/prototypes, palette verification and isolated cut optimization while the baseline blocker is investigated. Reserve integrated renderer/export architectures and automatic path-budget allocation for Claude Code.
