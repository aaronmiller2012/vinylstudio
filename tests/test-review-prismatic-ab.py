#!/usr/bin/env python3
import csv
import importlib.util
import tempfile
import unittest
from pathlib import Path

spec = importlib.util.spec_from_file_location('review', Path(__file__).with_name('review-prismatic-ab.py'))
review = importlib.util.module_from_spec(spec)
spec.loader.exec_module(review)


class ReviewTests(unittest.TestCase):
    def setUp(self):
        self.root = tempfile.TemporaryDirectory()
        self.addCleanup(self.root.cleanup)
        self.path = Path(self.root.name) / 'metrics.tsv'
        self.rows = []
        for f, s, z in sorted(review.EXPECTED):
            for mode in ('legacy', 'adaptive'):
                self.rows.append(dict(photo='000-'+f, style=s, size_in=z, mode=mode,
                    tone_corr=.8, ssim=.7, edge_corr=.6, dE_oklab=.1, pieces=100,
                    holes=5, cut_len_mm=1000, find_after=0, open=0, tiny=0))

    def save(self):
        with self.path.open('w', newline='') as handle:
            writer = csv.DictWriter(handle, fieldnames=self.rows[0].keys(), delimiter='\t')
            writer.writeheader(); writer.writerows(self.rows)

    def load(self):
        self.save()
        return review.load(Path(self.root.name))

    def test_complete(self):
        cases = self.load()
        self.assertEqual(len(cases), 72)
        self.assertEqual(sum(review.classify(v)[0]=='NO CLEAR GAIN' for v in cases.values()), 72)
        self.assertIn('72 complete paired cases', review.report(cases))

    def test_missing(self):
        self.rows.pop()
        with self.assertRaises(ValueError): self.load()

    def test_duplicate(self):
        self.rows.append(self.rows[0].copy())
        with self.assertRaises(ValueError): self.load()

    def test_invalid_style(self):
        self.rows[0]['style'] = 'wrong'
        with self.assertRaises(ValueError): self.load()

    def test_nonfinite(self):
        self.rows[0]['ssim'] = 'NaN'
        with self.assertRaises(ValueError): self.load()

    def test_invalid_count(self):
        self.rows[0]['pieces'] = 1.5
        with self.assertRaises(ValueError): self.load()

    def test_classification(self):
        base = {m: float(self.rows[0][m]) for m in review.METRICS}
        for name, edits in [('PROMISING', {'ssim': .73}),
                            ('SAFETY REVIEW', {'ssim': .8, 'find_after': 1}),
                            ('QUALITY REGRESSION', {'ssim': .8, 'edge_corr': .5}),
                            ('COMPLEXITY REVIEW', {'ssim': .8, 'pieces': 120}),
                            ('NO CLEAR GAIN', {'holes': 10})]:
            with self.subTest(name=name):
                self.assertEqual(review.classify({'legacy':base, 'adaptive':dict(base, **edits)})[0], name)


if __name__ == '__main__':
    unittest.main()
