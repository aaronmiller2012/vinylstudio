# Build 592 — thirty styles, glazed Stained Glass, edge-split tessellations, full-detail themes

Starting point: build 591 (3.14.0, main ba15ed6).

## New styles (IDs 86–115)

86 Dragon Scale, 87 Leopard, 88 Snakeskin, 89 Sea Turtle, 90 Tiger Stripe, 91 Honeycomb, 92 Macaw, 93 Hummingbird, 94 Jewel Beetle, 95 Coral Reef, 96 Ammonite, 97 Water Ripples, 98 Sunflower Spiral, 99 Tree Rings, 100 Byzantine Mosaic, 101 Talavera Tile, 102 Mandala, 103 Paisley, 104 Mola, 105 Art Deco Fans, 106 Cubist Shards, 107 Bauhaus Blocks, 108 Op Art Bulge, 109 Memphis Party, 110 Paper Cutouts, 111 Wildfire, 112 Agate Slice, 113 Lava Flow, 114 Gemstone, 115 Pixel Arcade.

They use the role map and ink mask of build 591, in `WildLooks`, `WaterLooks`, `PlantLooks`, `CraftLooks`, `ArtLooks` and `ElementLooks`. `SignatureLooks.create` picks the class. Every look has eight sheets. 36 candidates were drawn; six were dropped because the pattern hid the face or the look was thin. `SignatureLooks.seed` keeps the random seeds of the approved drawings.

## Stained Glass

`GlassGlazing` plans the window that `StainedGlassEngine` cuts when `Options.glazed` is set: rounded panes, short straight cuts, diamond quarries on plain background, a colored border, and dark photo lines painted as lead. The sheet order, the nesting between Detail levels and the cut stage are unchanged.

## Tessellations

- A convex tile that lies across an edge of the photo is cut in two along the best straight line (`splitAtEdge`). Both parts must stay weedable.
- The grid budget stays at 2,300 cells; splits may raise the total to 3,000.
- Retired layouts: 8, 9, 26, 29, 34 and 35. Their IDs stay reserved; `NewStyleVariantPolicy.restore` opens such a project in Trihexagonal.

## Defaults for a newly chosen style

- All sheets, and Detail 100 (`PhotoStyleDefaults`).
- Exception: Marquetry, Fingerprint, Reduction Woodcut, Woven Ribbon, Woodgrain and Torn Collage draw lines at a pitch set by Detail alone. Above a certain Detail their necks fall below the cutter minimum on small artwork. They open at 100 from 8 in, 60 at 6 in and 30 at 4 in; a wider cut minimum lowers this further.
- One theme per style, and per tessellation layout (`StyleThemes`, `TessellationThemes`). Changing the layout changes the theme only while the theme is untouched.
- `ThemeTones` shares the tones of the photo out over the theme before a style matches colors, so every sheet is used. It runs only for swatches that began as a theme. "Photo colors" turns it off. Projects saved before 592 load with it off, so their artwork is unchanged.
- The cell, mosaic, overprint and tonal styles share one swatch bank. Choosing one loads its theme (`StyleThemes.specialty`) while the bank is untouched; a palette or swatch chosen by the user stays.
- Comic Ink, Pop Art Comic: with a theme, the tones share out the part of the picture that the ink leaves visible (`Run.shared`), so all sheets show. Without it (older projects, photo colors) the 590 split is used.
- Shape and Line styles: white mounting surface and white first sheet unless the user picks a color, and the finest cut-safe pitch.
- Topographic has a larger repair budget (40,000 vertices), because eight sheets at Detail 100 exceeded the shared one.

## Known limits

- At Detail 100, export inspection after cut preparation still found 2 to 20 narrow spots per design in the Prismatic styles (8 and 11 in). Fishnet and Text Portrait had hundreds; they also did at lower Detail. Cut Check lists them. Lower Detail reduces them in the Prismatic styles.
- Not checked: a physical device, and cutting.

Gates: `run-v3-signature-styles-gate` (new styles), `run-v3-defaults-592-gate` (defaults, themes, every sheet visible).
