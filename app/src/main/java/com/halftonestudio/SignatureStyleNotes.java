package com.halftonestudio;

/** Picker subtitles and style-panel notes for the looks of builds 590 and 591. */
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
