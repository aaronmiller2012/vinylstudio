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
            case VinylStyleSuite.TIGER_STRIPE:return "Tiger stripes that follow the photo";
            case VinylStyleSuite.HONEYCOMB:return "Honey cells · drips · bees";
            case VinylStyleSuite.MACAW:return "Parrot feathers in tropical colors";
            case VinylStyleSuite.HUMMINGBIRD:return "Shiny throat feathers and small birds";
            case VinylStyleSuite.JEWEL_BEETLE:return "A swarm of shiny beetles";
            case VinylStyleSuite.CORAL_REEF:return "Brain coral, branches and polyps";
            case VinylStyleSuite.AMMONITE:return "Spiral fossil shells";
            case VinylStyleSuite.WATER_RIPPLES:return "Pool light and ripple rings";
            case VinylStyleSuite.SUNFLOWER_SPIRAL:return "Seeds in a spiral, petals around";
            case VinylStyleSuite.TREE_RINGS:return "Wood rings with a bark edge";
            case VinylStyleSuite.BYZANTINE_MOSAIC:return "Small stones on a gold ground";
            case VinylStyleSuite.TALAVERA_TILE:return "Painted Mexican tiles";
            case VinylStyleSuite.MANDALA:return "Rings of petals and beads";
            case VinylStyleSuite.PAISLEY:return "Curled paisley drops";
            case VinylStyleSuite.MOLA:return "Layered cloth outlines and slits";
            case VinylStyleSuite.ART_DECO_FANS:return "Gold 1920s fans";
            case VinylStyleSuite.CUBIST_SHARDS:return "Broken, shifted planes";
            case VinylStyleSuite.BAUHAUS_BLOCKS:return "Circles, bars and quarter rounds";
            case VinylStyleSuite.OP_ART_BULGE:return "A checkerboard that bulges";
            case VinylStyleSuite.MEMPHIS_PARTY:return "1980s shapes and squiggles";
            case VinylStyleSuite.PAPER_CUTOUTS:return "Cut-paper leaves with shadows";
            case VinylStyleSuite.WILDFIRE:return "Flames that build the photo";
            case VinylStyleSuite.AGATE_SLICE:return "Stone bands and crystals";
            case VinylStyleSuite.LAVA_FLOW:return "Dark rocks over glowing lava";
            case VinylStyleSuite.GEMSTONE:return "Cut jewels with bright facets";
            case VinylStyleSuite.PIXEL_ARCADE:return "8-bit pixels and game items";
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
