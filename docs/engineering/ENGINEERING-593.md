# Build 593 (3.16.0)

## Style buttons in full screen
`StudioActivity.stepStyle` walks `collectStylePickerChoices`, so the order and the action of a step are those of the picker's All tab. A tap only moves the name; the style opens 350 ms after the last tap (`STYLE_STEP_DELAY_MS`) or at once when full screen ends. Each opened style is one undo step. The buttons are hidden without a photo and refuse while a Snip is unfinished. Stepping does not change Recent. Device case: `m593_full_screen_style_buttons`.

## Retired looks
IDs 90, 96, 104, 105, 106, 109, 110, 112 and 114 are reserved for good. Their rows in `COLORS` and `MERGE` are null so that `SignatureLooks.family/look/seed` keep the number, seed and drawing of every remaining look. Their picker keys are in `StyleDiscovery.RETIRED_LOOKS`; a saved project opens in photo mode (`restoredStyleId` = -1).

## Changed drawings
Honeycomb 91 (bees), Macaw 92 (parrots), Hummingbird 93 (birds), Jewel Beetle 94 (wing cases, not insects), Paisley 103 (packing, beads, echo lines, florets), Pixel Arcade 115 (icons; ground strip only when the picture is not cut out). In the golden file only 94, 103, 115 and the retired IDs change (its synthetic photo never had room for the animals).

## Style pictures
`StyleThumbnailGen.look` replaces `panel`: the same cut-out subject on black as every other picture. These looks keep motifs off busy fur, so the fur is smoothed first, except around the eyes and nose; the drawing is the engine's own.
