package com.halftonestudio;

/** Picker subtitles and style-panel notes for the looks of builds 590 to 592. */
final class SignatureStyleNotes {
    private SignatureStyleNotes(){}
    static String picker(int style){
        switch(style){
            case VinylStyleSuite.COMIC_INK:return "Bold ink lines over flat photo colors";
            case VinylStyleSuite.COMIC_POP_ART:return "Loud poster colors · dots · ink";
            case VinylStyleSuite.PAINT_BRUSH:return "Brush strokes that follow the photo";
            case VinylStyleSuite.PAINT_KNIFE:return "Square, chunky palette-knife strokes";
            case VinylStyleSuite.PAINT_SWIRL:return "Long strokes swirling around the subject";
            case VinylStyleSuite.BOTANICAL_MEADOW:return "Leaves and small flowers";
            case VinylStyleSuite.BOTANICAL_BLOSSOM:return "Mostly blossoms";
            case VinylStyleSuite.WASH_BLOOM:return "Watercolor washes with dark dried edges";
            case VinylStyleSuite.RAINBOW_SPLASH:return "Rainbow watercolor with paint splashes";
            case VinylStyleSuite.PLUMAGE:return "Overlapping feathers in warm colors";
            case VinylStyleSuite.PEACOCK:return "Peacock feathers with bright eyes";
            case VinylStyleSuite.SUNSHINE_STRIPES:return "Curved 1970s stripes";
            case VinylStyleSuite.GROOVY_ECHO:return "Rainbow bands rippling outward";
            case VinylStyleSuite.SUPERGRAPHIC_SUNBURST:return "Bold sun rays across the photo";
            case VinylStyleSuite.DRIP_PIECE:return "Graffiti colors · outlines · drips";
            case VinylStyleSuite.STENCIL_SPRAY:return "Street stencil over spray paint";
            case VinylStyleSuite.PAPEL_PICADO:return "Mexican cut-paper shapes and fringe";
            case VinylStyleSuite.DRAGON_SCALE:return "Scales that turn with the photo";
            case VinylStyleSuite.LEOPARD:return "Leopard rosettes around the subject";
            case VinylStyleSuite.SNAKESKIN:return "Snake scales with a diamond pattern";
            case VinylStyleSuite.SEA_TURTLE:return "Shell plates in teal and amber";
            case VinylStyleSuite.HONEYCOMB:return "Honey cells and drips";
            case VinylStyleSuite.MACAW:return "Parrot feathers in tropical colors";
            case VinylStyleSuite.HUMMINGBIRD:return "Shiny throat feathers";
            case VinylStyleSuite.JEWEL_BEETLE:return "Polished, iridescent wing cases";
            case VinylStyleSuite.CORAL_REEF:return "Brain coral, branches and polyps";
            case VinylStyleSuite.WATER_RIPPLES:return "Pool light and ripple rings";
            case VinylStyleSuite.SUNFLOWER_SPIRAL:return "Seeds in a spiral, petals around";
            case VinylStyleSuite.TREE_RINGS:return "Wood rings with a bark edge";
            case VinylStyleSuite.BYZANTINE_MOSAIC:return "Small stones on a gold ground";
            case VinylStyleSuite.TALAVERA_TILE:return "Painted Mexican tiles";
            case VinylStyleSuite.MANDALA:return "Rings of petals and beads";
            case VinylStyleSuite.PAISLEY:return "Beaded paisley drops of every size";
            case VinylStyleSuite.BAUHAUS_BLOCKS:return "Circles, bars and quarter rounds";
            case VinylStyleSuite.OP_ART_BULGE:return "A checkerboard that bulges";
            case VinylStyleSuite.WILDFIRE:return "Flames that build the photo";
            case VinylStyleSuite.LAVA_FLOW:return "Dark rocks over glowing lava";
            case VinylStyleSuite.PIXEL_ARCADE:return "8-bit pixels and dithered colors";
            case VinylStyleSuite.TWISTED_CORD:return "Circles that seem to spiral";
            case VinylStyleSuite.MOIRE_RINGS:return "Crossing rings that shimmer";
            case VinylStyleSuite.WHIRLING_SQUARES:return "Straight squares that twist and bulge";
            case VinylStyleSuite.IMPOSSIBLE_TRIANGLES:return "Beams that could never be built";
            case VinylStyleSuite.BILLOWING_FOLDS:return "Flat bands that billow like cloth";
            case VinylStyleSuite.LOTUS_MANDALA:return "Broad petals opening ring by ring";
            case VinylStyleSuite.STAR_LATTICE:return "Interlaced bands weaving giant stars";
            case VinylStyleSuite.TEMPLE_MANDALA:return "Stepped squares and circles, nested";
            case VinylStyleSuite.WHIRL_MANDALA:return "Beaded blades sweeping round a center";
            case VinylStyleSuite.DREAM_WEB:return "Curved threads and jewel diamonds";
            case VinylStyleSuite.CIRCLE_OVERLAP:return "Crossing discs and bars that swap color";
            case VinylStyleSuite.HALF_CIRCLES:return "Half-round targets in warm retro tones";
            case VinylStyleSuite.DIAGONAL_BEAMS:return "Slanted bars in red, black and ochre";
            case VinylStyleSuite.TEXTILE_BLOCKS:return "Stripes, checks and steps";
            case VinylStyleSuite.BAUHAUS_POSTER:return "One giant circle, triangle and square";
            case VinylStyleSuite.KENTE:return "Strips of woven blocks and stripes";
            case VinylStyleSuite.KENTE_DIAMONDS:return "Large stepped diamonds over many strips";
            case VinylStyleSuite.KENTE_ZIGZAG:return "Zigzag ribbons in narrow strips";
            case VinylStyleSuite.IKAT:return "Medallions with feathered edges";
            case VinylStyleSuite.IKAT_BANDS:return "Rows of blurred diamonds";
            case VinylStyleSuite.PATOLA:return "Double-ikat squares and flowers";
            case VinylStyleSuite.ANDEAN_STEPS:return "Stepped crosses in hot colors";
            case VinylStyleSuite.ANDEAN_STRIPES:return "Bright stripes with woven bands";
            case VinylStyleSuite.ANDEAN_WAVES:return "Hooked steps that lock together";
            case VinylStyleSuite.SUZANI_ROUNDS:return "Embroidered rounds with petal rims";
            case VinylStyleSuite.SUZANI_VINES:return "Curling vines and leaves";
            case VinylStyleSuite.SUZANI_MOONS:return "Moon discs in toothed rings";
            case VinylStyleSuite.PERSIAN_CARPET:return "Medallion, vines and a full border";
            case VinylStyleSuite.TURKISH_KILIM:return "Slit-woven diamonds with toothed edges";
            case VinylStyleSuite.GARDEN_CARPET:return "Panels of trees, stars and flowers";
            case VinylStyleSuite.BATIK_CLOUDS:return "Banded clouds in deep dye";
            case VinylStyleSuite.BATIK_CRACKLE:return "Leaves under fine crackle lines";
            case VinylStyleSuite.BATIK_DOTS:return "Stars and rings built from dots";
            case VinylStyleSuite.KUBA_CLOTH:return "Interlaced diamond bands";
            case VinylStyleSuite.KUBA_MAZE:return "Offbeat nested corners";
            case VinylStyleSuite.KUBA_PATCHES:return "Bold cloth shapes, neatly edged";
            case VinylStyleSuite.PHULKARI:return "Satin-stitched diamonds in silk colors";
            case VinylStyleSuite.PHULKARI_STARS:return "Eight-point stars in silk stitches";
            case VinylStyleSuite.PHULKARI_WAVES:return "Rows of rainbow zigzag stitching";
            case VinylStyleSuite.TARTAN:return "Crossing bands of colored wool";
            case VinylStyleSuite.BIAS_PLAID:return "Plaid turned on the diagonal";
            case VinylStyleSuite.ARGYLE:return "Knitted diamonds with crossing lines";
            case VinylStyleSuite.EYE_DAZZLER:return "Serrated diamonds that vibrate";
            case VinylStyleSuite.STAR_QUILT:return "One great star of diamond patches";
            case VinylStyleSuite.PATCHWORK_BANDS:return "Rows of small pieced patterns";
            default:throw new IllegalArgumentException("Not a signature style: "+style);
        }
    }
    static String note(int style){
        if(style==VinylStyleSuite.COMIC_POP_ART)return "Snip the subject and Keep inside to get the solid backdrop on L1. The last layer is the ink.";
        if(style==VinylStyleSuite.COMIC_INK)return "Colors overlap from light to dark; the last layer is the ink.";
        if(style>=VinylStyleSuite.PAINT_BRUSH&&style<=VinylStyleSuite.PAINT_SWIRL)
            return "Colors overlap from light to dark, so small alignment errors never show a gap. Lower Detail for broader strokes.";
        if(style==VinylStyleSuite.PLUMAGE||style==VinylStyleSuite.PEACOCK)return "The last layer is one dark net that outlines every feather. Lower Detail for bigger feathers and easier weeding.";
        if(style>=VinylStyleSuite.WASH_BLOOM)return "Sheets overlap from L1 up; the last layer is the darkest. Lower Detail for bigger, simpler shapes.";
        return "L1 is the solid dark base. Best for pets, objects and scenery.";
    }
}
