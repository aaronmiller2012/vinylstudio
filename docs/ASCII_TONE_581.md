# ASCII screen tonal correction (581 development)

Observed defects: the previous selector estimated glyph fill with a thin minimum-width stroke and rewarded diversity strongly enough to swamp tonal accuracy. The renderer then silently skipped all further accepted shapes after its per-sheet contour cap. A minimum cut width is a lower bound, not the desired thickness of every letter.

The new selector constructs reusable physical glyph candidates at several legal stroke widths, scales the actual filled area toward the requested footprint coverage, and uses bounded edge and diversity tie-breaks. Dense punctuation may fill the darkest cells when letterforms cannot supply the requested area. CMYK/spot separation, layer order, screen centers and existing Snip/boundary checks are unchanged. Zero-coverage cells reset residual; contour-limit exhaustion throws rather than returning an incomplete sheet. Increasing spacing remains necessary when an image cannot fit the path budget.

Host qualification: 13,103 new checks, RC63/RC64 ASCII tests, Fix8 cut tuning, and Shapes area/determinism passed. Only the intentionally changed ASCII frozen signature was updated; Round and Line signatures are unchanged.

One private screenshot-derived A/B fixture (not committed) used 11-inch artwork, 4.2 mm spacing, .254 mm minimum, .88 shape scale, and .35 mm bridge. Smoothed luminance correlation 0.784 -> 0.985 (interior, scale-dependent); source-dark region mean luminance 187.9 -> 137.1 on a 0–255 scale. The original three sheets reached 4,986 contours each; the revised sheet counts were 4,559 / 3,704 / 4,621 / 4,300. This is a host raster comparison, not device timing or physical cutting qualification. Exact user project settings were unavailable.

The original image and derived image previews are intentionally excluded from the public repository.
