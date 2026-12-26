# Build 590 — comic, painted and botanical styles, and new style pictures

Starting point: build 589 (3.12.0, main 7142ef8). No existing ID, name, default or sheet changes.

New style IDs: 61 Comic Ink, 62 Pop Art Comic, 65 Brush Strokes, 66 Palette Knife, 67 Swirl Strokes, 72 Meadow Botanical, 74 Blossom Botanical. IDs 63, 64, 68–71, 73 and 75 belonged to looks that were dropped before release. They stay reserved as retired IDs and must not be reused.

| Class | Role |
|---|---|
| `SignatureStylesEngine` | All seven looks. No Android types. The photo decides the shapes; a palette only recolors them. |
| `SignatureStyleNotes` | Picker and Adjust text. |
| `StudioStylePreview` | Shows one picture from `assets/style-thumbs`, read when its tile is first drawn, in a 6 MB cache. |

Rules the gate `run-v3-signature-styles-gate` holds, for every new style:
- No cut finding at 3, 6 and 11 in, at Detail 15 and 95, at every sheet count, with a 0.8 mm minimum, snipped and framed, in a 256 MB heap.
- The same input gives the same sheets, and a palette change moves no cut line.
- Artwork stays inside the Snip. Only a designed backdrop may use the rest of the crop.

## Style pictures

`tests/run-style-thumbnails.sh` draws all pictures with the real engines from the CC0 photo `tests/m4/photos/chelsea.png`. The photo stops at the cat's forehead, so the generator draws the ears. Colors are chosen per style for contrast on black, and spacing is coarser than the app's defaults so the marks can be seen at tile size. One-color styles use a negative of the photo, because the vinyl is the light part on black.

The gate checks that every offered style has exactly one picture, 320 × 180, on black, with vivid color, and that no two are the same. It does not redraw them: run the script again and look at the result after changing a style's look. The hand-drawn tile code, its palettes and the embedded maze tiles are gone.

`BinaryMorphology` has a second path for radii up to 6 cells. `SmallDiskMorphologyTest` compares it with the distance transform bit for bit, and the golden signatures of every earlier style are unchanged. It shortened painted styles at 11 in from about 5 s to about 1.5 s on the development host.

Not checked: a physical device, and cutting.
