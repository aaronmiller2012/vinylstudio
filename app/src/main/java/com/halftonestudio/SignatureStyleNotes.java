package com.halftonestudio;

/** Picker subtitles and style-panel notes for the seven looks of build 590. */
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
            default:throw new IllegalArgumentException("Not a signature style: "+style);
        }
    }
    static String note(int style){
        if(style==VinylStyleSuite.COMIC_POP_ART)return "Snip the subject and Keep inside to get the solid backdrop on L1. The last layer is the ink.";
        if(style==VinylStyleSuite.COMIC_INK)return "Colors overlap from light to dark; the last layer is the ink.";
        if(style>=VinylStyleSuite.PAINT_BRUSH&&style<=VinylStyleSuite.PAINT_SWIRL)
            return "Colors overlap from light to dark, so small alignment errors never show a gap. Lower Detail for broader strokes.";
        return "L1 is the solid dark base. Best for pets, objects and scenery.";
    }
}
