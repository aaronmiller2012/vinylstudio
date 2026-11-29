# Build 575 audit disposition

Candidate derived from public 573 and audit PR #1. Local build 574 was not accessible; its changes are not included. No hardware qualification is claimed.

| Item | Candidate disposition |
| --- | --- |
| TSP minimum stroke | Implemented nominal width floor and no-progress termination; regression covers initial and repair bounds. Existing cut preflight is still needed for actual neck width. |
| Project integrity and fail-closed publication | Included from PR #1; prior branch CI succeeded. Candidate needs new CI. |
| SVG 5000 budget | Behavioral test distinguishes elements from compound subpaths. Actual Design Space behavior is unverified. |
| Mat fit | Boundary and registration-extent tests; existing M5 export-path gate retained. |
| SVG fill | Existing even-odd output retained; occupied-region parity fixtures outstanding. |
| Micro-fragment cleanup | Area-only heuristic retained pending measured production cases. Standard thresholds are 0.30 times minimum dimension squared, below the area of a full minimum-diameter disk; an arbitrary larger threshold does not prove a production defect. Change full and local paths together only after fixtures and reference/golden parity. |
| Snip | Canonical cross-engine clipping remains outstanding; avoid changing working styles without boundary fixtures. |
| Source-text tests | New executable regressions; broader migration outstanding. |
| Sorting | No PressurePlotSortingStrategy class located; no speculative sorter. |
| Attach/group | Design Space workflow; no invented proprietary SVG extension. |
| Text/image | Existing cut SVG restrictions retained; separate Print Then Cut design required. |
| D13 resolution | No increase without measured device/geometry evidence. |
| Version metadata | Candidate version, transfer and mapping names, and gate references updated. |
| Golden re-record | Existing policy retained; no unverified re-record. |

Run all host gates and Android unit/lint/build variants. Device and cutter fixtures should include 4, 8 and 11-inch artwork, nested holes, diagonal/circle/concave Snips, TSP tight turns, registration and compound paths. Record cutter/material settings; host passes do not establish physical cut quality.
