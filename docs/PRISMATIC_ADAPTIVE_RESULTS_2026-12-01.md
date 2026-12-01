# Prismatic adaptive experiment — decision, 2026-12-01

Evidence: [GitHub Actions run 46659273932](https://github.com/aaronmiller2012/vinylstudio/actions/runs/46659273932), source e8ae3017af534ba5802cc9a18684ba3413ba7825. All four fixture jobs completed successfully; 72 unique complete pairs, 144 renders. Metrics were extracted from the workflow logs and classified using the provisional thresholds in review-prismatic-ab.py. This is synthetic portrait evidence, not a physical cut or real-photograph qualification.

| Style | Promising | No clear gain | Complexity review | Safety review |
|---|---:|---:|---:|---:|
| Diagonal | 0 | 6 | 3 | 3 |
| Contour Flow | 0 | 9 | 2 | 1 |
| Twill | 0 | 10 | 0 | 2 |
| Silk | 0 | 12 | 0 | 0 |
| Braided Flow | 0 | 9 | 1 | 2 |
| Chevron | 0 | 11 | 0 | 1 |
| Total | 0 | 57 | 6 | 9 |

Zero cases met the quality-regression threshold after safety-priority classification. Total cut pieces 7127 -> 7015; cut length 1103125 -> 1085161 mm; post-preparation findings 9 -> 11. Mean adaptive-minus-legacy tone correlation -0.000925; SSIM -0.0000472; edge correlation -0.001306; OKLab error +0.000940. At 11 inches mean SSIM -0.002592 and edge correlation -0.003921. New findings occurred in Braided Flow, 4 inches, synthetic glasses and deep-shadow fixtures (0 -> 1 each).

Decision: retain qualified legacy sampling/continuity by default; no promotion of the combined adaptive experiment. The classification thresholds are review heuristics. Future research should isolate sampling and transition weighting separately and use real-photo and physical review rather than assume the combined experiment helps. Existing baseline findings also merit investigation.
