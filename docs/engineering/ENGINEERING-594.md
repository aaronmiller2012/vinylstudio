# Build 594 (3.17.0)

## New looks
IDs 116 to 160: `OpticalLooks` (116-120), `MandalaLooks` (121-125), `BauhausLooks` (126-130), `TextileLooks` (131-145) and `ClothLooks` (146-160). Mandala and textile looks share `MandalaLooks.paint`: a `Pattern` names a part (line, field, second, accent, edge, strap; plus the cool hue) for each point, and the tone of the photo picks its colour from `SET`, or from the gentler `SOFT` in detailed light areas. A new look of this kind is one pattern function, one palette row and one merge row. Roles 1+2, 3+4 and 5+6 of a palette must be pairs of like tone.

## Whiskers
The shared pinch repair (`CutMaskConditioner`) can grow a straight whisker, several mm long, out of a hairline cusp. `SignatureLooks.condition` rounds the shape around a whisker off and repairs it again. This runs only for kinds from `NEW594` on, so every older look keeps its golden signature; older looks may still show a whisker now and then.

## Textile sources
The patterns are drawn from the technique (strip weaving, resist-dyed warp, tapestry steps, satin stitch, pieced diamonds) and copy no particular cloth. Ceremonial and clan designs are avoided, and styles are named after the craft.
