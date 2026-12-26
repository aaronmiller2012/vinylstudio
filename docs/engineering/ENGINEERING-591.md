# Build 591 — watercolor, feather, retro, graffiti and folk art styles

Starting point: build 590 (3.13.0, main afa5162). No existing ID, name, default or sheet changes.

New style IDs: 76 Wash & Bloom, 77 Rainbow Splash, 78 Plumage, 79 Peacock, 80 Sunshine Stripes, 81 Groovy Echo, 82 Supergraphic Sunburst, 83 Drip Piece, 84 Stencil & Spray, 85 Papel Picado.

`SignatureLooks` draws all ten on the working grid of `SignatureStylesEngine`. Each look paints a map of color roles and one ink mask:
- Role 0 is the solid bottom sheet. Sheet j carries every role of rank j or higher, and colors continue beneath the ink, so a small registration error opens no gap.
- Each look has its own full sheet count (5 to 8). With fewer sheets, the least important roles merge into a neighbor (`MERGE`).
- Colors are designed, not taken from the photo. A palette only recolors the slots.
- Openings and closings use the smallest radius that still meets the material's limits, so outlines stay thin but cuttable.
- In Plumage and Peacock the outlines of all feathers form one net on the last sheet; the feather colors lie beneath it. At most about 1,800 feathers are drawn, which keeps the net below the 100,000 points the export inspector checks in full.

The gate `run-v3-signature-styles-gate` holds the build 590 rules for these styles too: no cut finding at 3, 6 and 11 in, at Detail 15 and 95, at every sheet count, with a 0.8 mm minimum, snipped and framed, in a 256 MB heap.

Not checked: a physical device, and cutting.
