# Build 595 (3.18.0)

IDs 161 to 190: `CraftPatternLooks` (161-175) and `FlowPatternLooks` (176-190, which reuses its helpers). Both use `MandalaLooks.paint`; see `ENGINEERING-594.md` for how a pattern becomes sheets.

- `girih` draws star tiling by rays from the middle of every polygon side; both polygons of a tiling must use the same lean, or the straps do not meet.
- ACCENT and EDGE of the cool half share a role in the two lightest tones. Do not rely on that pair for a stripe that must stay visible.
- The dot looks are plain dot patterns, in colours other than ochre on purpose, and do not imitate Aboriginal painting.
- `check-library-preview-on-android.sh` gives a case 2100 s instead of 650 s: build 594 was cut off on a slow runner at style 145 while still progressing at about 11 s a style.
