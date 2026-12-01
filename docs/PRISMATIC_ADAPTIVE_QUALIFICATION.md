# Prismatic adaptive photo-detail qualification

The adaptive local sampler and ribbon continuity are experimental and remain off in the normal renderer until paired quality review. The historical direct-engine build-559 pin remains meaningful.

Run from the repository root:

```bash
PRISMATIC_SMOKE=true bash tests/run-prismatic-adaptive-quality-bench.sh /tmp/prismatic-smoke
bash tests/run-prismatic-adaptive-quality-bench.sh /tmp/prismatic-ab
bash tests/run-prismatic-adaptive-quality-bench.sh /tmp/prismatic-real /path/to/approved/photos
```

The full synthetic run covers four fixtures (glasses, highlights, deep shadows, low contrast), six styles and three widths (4, 8 and 11 inches): 72 paired comparisons, 144 renders. Smoke covers three paired comparisons for Diagonal. The same production vector backend, auto-tuning, physical settings, geometry conditioning and cut preparation are used in both arms. Only the internal adaptive switch differs. Defaults: minimum 0.8 mm and gap 0.5 mm; override with VINYL_MIN_MM and VINYL_GAP_MM. The script obtains the checksum-pinned JTS dependency.

Outputs: paired PNG composites, source PNGs, incremental metrics.tsv. Metrics include tonal correlation, structural similarity, edge correlation, OKLab error, highlight/midtone/shadow error, pieces, holes, cut length, findings and host rendering time. A run failing before its COMPLETE line is incomplete. No synthetic image metric is a physical weeding assessment or proof of facial recognition.

Review paired images and findings before enabling the feature. Compare per-case cut complexity and tone/edge scores rather than only an average. Repeat timing measurements on representative hardware. Retain the manual photographic quality gate and physical cut tests.

## Side-branch CI

The separate Prismatic adaptive portrait benchmark workflow shards the 72 synthetic comparisons across four fixtures, with 18 pairs per job. Each job uploads previews, metrics and a validated summary; incomplete or malformed paired metrics fail validation. This workflow never publishes an APK and does not replace the mandatory qualification workflow. Run an individual fixture locally with `PRISMATIC_FIXTURE=syn-glasses` and summarize with `python3 tests/summarize-prismatic-adaptive.py OUT_DIR/metrics.tsv --expected 18 --output OUT_DIR/summary.md`.

## Combined review

Extract the four artifacts from the **same** benchmark workflow run to one directory. Run `python3 tests/review-prismatic-ab.py ARTIFACT_DIRECTORY --output review.md`. The tool requires all 72 exact fixture/style/width pairs and reports individual and per-style outcomes. The numerical thresholds are provisional review heuristics, not release gates; no experimental flag is enabled by the script. Run its regression tests with `python3 tests/test-review-prismatic-ab.py`.
