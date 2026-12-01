#!/usr/bin/env python3
"""Validate complete paired benchmark data and summarize adaptive-minus-legacy changes."""
import argparse
import csv
import math
import statistics
from pathlib import Path

METRICS = {
    "tone_corr": 1, "ssim": 1, "edge_corr": 1, "dE_oklab": -1,
    "err_hi": -1, "err_mid": -1, "err_sh": -1, "pieces": -1,
    "holes": -1, "tiny": -1, "open": -1, "vertices": -1,
    "cut_len_mm": -1, "find_after": -1, "render_ms": -1,
    "cutready_ms": -1, "peak_heap_mb": -1,
}
OPTIONAL_BANDS = {"err_hi", "err_mid", "err_sh"}
NONNEGATIVE = set(METRICS) - {"tone_corr", "ssim", "edge_corr"}

def summarize(path, expected):
    with path.open(newline="", encoding="utf-8") as handle:
        reader = csv.DictReader(handle, delimiter="\t")
        required = {"photo", "style", "size_in", "mode", *METRICS}
        if not reader.fieldnames or not required.issubset(reader.fieldnames):
            raise ValueError("Missing benchmark columns")
        pairs = {}
        for row in reader:
            if None in row or any(v is None for v in row.values()):
                raise ValueError("Malformed benchmark row")
            key = tuple(row[k] for k in ("photo", "style", "size_in"))
            if not all(key) or row["mode"] not in {"legacy", "adaptive"}:
                raise ValueError("Invalid case identity or mode")
            size = float(key[2])
            if size not in (4, 8, 11):
                raise ValueError("Unexpected artwork width")
            arm = pairs.setdefault(key, {})
            if row["mode"] in arm:
                raise ValueError("Duplicate case/mode: "+str(key))
            values = {}
            for name in METRICS:
                value = float(row[name])
                if math.isnan(value) and name in OPTIONAL_BANDS:
                    values[name] = value
                    continue
                if not math.isfinite(value) or (name in NONNEGATIVE and value < 0):
                    raise ValueError("Invalid "+name+" in "+str(key))
                values[name] = value
            arm[row["mode"]] = values
    if len(pairs) != expected or any(set(a) != {"legacy", "adaptive"} for a in pairs.values()):
        raise ValueError("Incomplete comparison matrix: "+str(len(pairs)))
    groups = {}
    for photo, style, size in pairs:
        groups.setdefault((photo, style), set()).add(float(size))
    if any(sizes != {4, 8, 11} for sizes in groups.values()):
        raise ValueError("Missing physical width in photo/style group")
    lines = ["# Prismatic adaptive A/B report", "",
             f"Complete paired comparisons: **{len(pairs)}**.", "",
             "Positive deltas mean adaptive is numerically higher. Metrics are synthetic or photo proxies; timing is host-only.", "",
             "| Metric | Comparable pairs | Improved | Unchanged | Worsened | Median delta |",
             "|---|---:|---:|---:|---:|---:|"]
    for name, direction in METRICS.items():
        deltas = [a["adaptive"][name]-a["legacy"][name] for a in pairs.values()]
        deltas = [v for v in deltas if math.isfinite(v)]
        better = sum(v*direction > 1e-9 for v in deltas)
        worse = sum(v*direction < -1e-9 for v in deltas)
        same = len(deltas)-better-worse
        median = f"{statistics.median(deltas):+.4g}" if deltas else "n/a"
        lines.append(f"| {name} | {len(deltas)} | {better} | {same} | {worse} | {median} |")
    regressions = [(k,a) for k,a in pairs.items() if a["adaptive"]["find_after"] > a["legacy"]["find_after"]]
    lines += ["", f"Cases with increased post-preparation cut findings: **{len(regressions)}**.",
              "Do not enable the experiment based on this summary alone."]
    return "\n".join(lines)+"\n"

def main():
    p = argparse.ArgumentParser()
    p.add_argument("metrics", type=Path)
    p.add_argument("--expected", type=int, required=True)
    p.add_argument("--output", type=Path, required=True)
    args = p.parse_args()
    if args.expected <= 0:
        p.error("--expected must be positive")
    try:
        result = summarize(args.metrics, args.expected)
        args.output.write_text(result, encoding="utf-8")
    except (OSError, ValueError) as exc:
        p.exit(2, f"Benchmark report rejected: {exc}\n")
    print(result, end="")

if __name__ == "__main__":
    main()
