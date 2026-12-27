# Build 596 (3.19.0)

IDs 191 to 220: `OrnamentLooks` (191-205) and `FoldAndDyeLooks` (206-220). Both extend `FlowPatternLooks`; see `ENGINEERING-594.md` for how a pattern becomes sheets.

- Palette ranks hold each sheet's place in the style's own order. Code that picks fewer sheets must permute the ranks with the colors, or raising the layer count scrambles them. `SmartPaletteReduction.restoreOrder` undoes every earlier reduction.
- `intersectTrimmed` trims only the pieces at the Snip edge. A trimmed corner can round onto an untouched neighbour one grid step away; it then trims the whole sheet instead (`TrimmedSnip596Test`).
- The first preview of Tonal and Prismatic styles is not cut-conditioned and is never exportable.
- `ParallelGeometry.conditionLanes` allows 2 sheets at once on a 192 MB heap and up to 4 on 256 MB, judged by the average sheet. Peak memory for a large Prismatic design has not been measured on the 192 MB tablet.
