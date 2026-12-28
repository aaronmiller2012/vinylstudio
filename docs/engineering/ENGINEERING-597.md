# Build 597 (3.20.0)

IDs 221 to 310, fifteen in each class: `PiecedAndWovenLooks` (221-235), `GlazeAndLineLooks` (236-250), `SilkAndStoneLooks` (251-265), `StitchAndBeadLooks` (266-280), `FestivalLooks` (281-295) and `PlaygroundLooks` (296-310). All extend `FlowPatternLooks`; see `ENGINEERING-594.md` for how a pattern becomes sheets.

- Patterns were tuned to a real cut (Kente, 6 in, 5 sheets, Explore Air 2): lines of at least 0.8 mm, and about as many loose pieces under 1.5 mm as Kente has.
- Rows of single stitches on a diagonal fall apart into loose dots. Use bands two stitches wide, or a continuous seam line.
- `tests/run-v3-signature-styles-gate.sh` takes `part/parts`. CI runs four parts as the `styles` job, and `publish` needs all of them. Without an argument the gate runs every style, as the NAS and Gradle builds do.
