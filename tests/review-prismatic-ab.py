#!/usr/bin/env python3
"""Combine the four synthetic benchmark artifacts; review, never auto-qualify."""
import argparse
import csv
import math
from pathlib import Path

FIXTURES = ('syn-glasses', 'syn-highlights', 'syn-deep-shadow', 'syn-low-contrast')
STYLES = ('Prismatic Diagonal Portrait', 'Prismatic Contour Flow', 'Prismatic Twill',
          'Prismatic Silk', 'Prismatic Braided Flow', 'Prismatic Chevron')
SIZES = (4, 8, 11)
EXPECTED = {(f, s, z) for f in FIXTURES for s in STYLES for z in SIZES}
METRICS = ('tone_corr', 'ssim', 'edge_corr', 'dE_oklab', 'pieces', 'holes',
           'cut_len_mm', 'find_after', 'open', 'tiny')
COUNTS = {'pieces', 'holes', 'find_after', 'open', 'tiny'}


def load(root):
    cases = {}
    for path in sorted(root.rglob('metrics.tsv')):
        with path.open(encoding='utf-8', newline='') as handle:
            reader = csv.DictReader(handle, delimiter='\t')
            required = {'mode', 'photo', 'style', 'size_in', *METRICS}
            if not reader.fieldnames or not required.issubset(reader.fieldnames):
                raise ValueError(f'{path}: missing columns')
            for row in reader:
                if None in row or any(v is None for v in row.values()):
                    raise ValueError(f'{path}: malformed row')
                # Artifact fixture filtering prefixes names with a numerical ID.
                fixture = row['photo'].partition('-')[2]
                size = float(row['size_in'])
                key = (fixture, row['style'], size)
                mode = row['mode']
                if key not in EXPECTED or mode not in ('legacy', 'adaptive'):
                    raise ValueError(f'{path}: unexpected case {key} {mode}')
                arms = cases.setdefault(key, {})
                if mode in arms:
                    raise ValueError(f'duplicate case: {key} {mode}')
                values = {m: float(row[m]) for m in METRICS}
                for name, val in values.items():
                    if not math.isfinite(val):
                        raise ValueError(f'{key}: nonfinite {name}')
                    if name in ('tone_corr', 'ssim', 'edge_corr'):
                        if not -1.0001 <= val <= 1.0001:
                            raise ValueError(f'{key}: out-of-range {name}')
                    elif val < 0 or (name in COUNTS and not val.is_integer()):
                        raise ValueError(f'{key}: invalid {name}')
                arms[mode] = values
    missing = EXPECTED - cases.keys()
    incomplete = [k for k, v in cases.items() if set(v) != {'legacy', 'adaptive'}]
    if missing or incomplete:
        raise ValueError(f'incomplete matrix: {len(missing)} missing, {len(incomplete)} unpaired')
    return cases


def classify(arms):
    a, b = arms['adaptive'], arms['legacy']
    delta = {m: a[m] - b[m] for m in METRICS}
    # Review thresholds are deliberately explicit, not physical qualification.
    if a['find_after'] > 0 or delta['open'] > 0 or delta['tiny'] > 0:
        status = 'SAFETY REVIEW'
    elif delta['ssim'] < -.015 or delta['edge_corr'] < -.02 or delta['tone_corr'] < -.02 or delta['dE_oklab'] > .01:
        status = 'QUALITY REGRESSION'
    elif a['pieces'] > b['pieces'] * 1.10 + 2 or a['cut_len_mm'] > b['cut_len_mm'] * 1.10:
        status = 'COMPLEXITY REVIEW'
    elif delta['ssim'] >= .015 or delta['edge_corr'] >= .02 or delta['tone_corr'] >= .02 or delta['dE_oklab'] <= -.01:
        status = 'PROMISING'
    else:
        status = 'NO CLEAR GAIN'
    return status, delta


def report(cases):
    lines = ['# Prismatic adaptive review', '', '72 complete paired cases. Review only; not release or physical cutter qualification.', '',
             'Thresholds: SSIM 0.015, tone/edge correlation 0.02, OKLab error 0.01; complexity +10% (pieces also +2 allowance).',
             'Any adaptive cut finding, new open contour or increased tiny-contour count requires safety review. Hole changes are reported, not treated as inherently good or bad.', '',
             '| Style | Promising | No clear gain | Quality regression | Complexity review | Safety review |', '|---|---:|---:|---:|---:|---:|']
    categories = ('PROMISING', 'NO CLEAR GAIN', 'QUALITY REGRESSION', 'COMPLEXITY REVIEW', 'SAFETY REVIEW')
    classified = {k: classify(v) for k, v in cases.items()}
    for style in STYLES:
        statuses = [v[0] for k, v in classified.items() if k[1] == style]
        lines.append('| '+style+' | '+' | '.join(str(statuses.count(c)) for c in categories)+' |')
    lines += ['', '## Per-case review', '', '| Fixture | Style | Width (in) | Status | ΔSSIM | Δedge | Δtone | ΔOKLab | Δpieces | Δholes | Δcut mm | Adaptive findings |', '|---|---|---:|---|---:|---:|---:|---:|---:|---:|---:|---:|']
    for key in sorted(classified, key=lambda k: (STYLES.index(k[1]), FIXTURES.index(k[0]), k[2])):
        status, d = classified[key]
        f, s, z = key
        lines.append(f'| {f} | {s} | {z:g} | {status} | {d["ssim"]:+.4f} | {d["edge_corr"]:+.4f} | {d["tone_corr"]:+.4f} | {d["dE_oklab"]:+.4f} | {d["pieces"]:+.0f} | {d["holes"]:+.0f} | {d["cut_len_mm"]:+.0f} | {cases[key]["adaptive"]["find_after"]:.0f} |')
    lines += ['', 'Inspect paired images, particularly eyes and facial boundaries, and perform physical test cuts before enabling adaptive rendering.']
    return '\n'.join(lines)+'\n'


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('artifact_directory', type=Path)
    parser.add_argument('--output', required=True, type=Path)
    args = parser.parse_args()
    try:
        args.output.write_text(report(load(args.artifact_directory)), encoding='utf-8')
    except (OSError, ValueError) as exc:
        parser.exit(2, f'Review rejected: {exc}\n')


if __name__ == '__main__':
    main()
