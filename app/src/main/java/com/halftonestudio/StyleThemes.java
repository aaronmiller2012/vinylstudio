package com.halftonestudio;

/**
 * 592: the default colour theme of every multilayer style. It is applied once, when a style is opened
 * for the first time in a project; saved projects, photo colours and the user's own swatches always win.
 * The designed signature looks keep their colours in their engines, camouflage in {@link CamouflagePalette}
 * and Poster Stencil in its own palette choice.
 */
final class StyleThemes {
    private StyleThemes(){}
    /** Nine colours in physical layer order for {@code count} sheets, or null when the style has its own source of colours. */
    static int[] theme(int style,int variant,int count){
        if(CamouflagePalette.isCamouflage(style)||!NewStyleColorSlots.multi(style)||VinylStyleSuite.isMaze(style))return null;
        int[] base=style==VinylStyleSuite.TESSELLATION_MOTIF?TessellationThemes.theme(variant):colours(style);
        if(base==null)return null;
        int[] out=new int[9];int[] eight=java.util.Arrays.copyOf(base,8);
        // Glass, tessellation, Word and nine-sheet themes are written in physical order already.
        boolean fixed=VinylStyleSuite.isSignature(style)||style==VinylStyleSuite.TESSELLATION_MOTIF||style==VinylStyleSuite.GLASS||style==VinylStyleSuite.TEXT||count>8;
        System.arraycopy(fixed?eight:PaletteStylePolicy.arrange(PaletteStylePolicy.familyForNewStyle(style),eight,Math.max(2,Math.min(8,count)),0xffffffff),0,out,0,8);
        out[8]=base.length>8?base[8]:base[7];
        return out;
    }
    /** Theme of a cell, mosaic or tonal style by its picker ID (these share one swatch bank), or null. */
    static int[] specialty(int id){
        switch(id){
            case 6:return c(0x121526,0x2b2d5e,0x5b3a86,0x9a4488,0xd65c73,0xf28f5f,0xf9c66f,0xfff3cf);  // tonal stencil
            case 8:return c(0x101820,0x173a52,0x1f6f78,0x3fa58a,0x9ac86b,0xf2c14e,0xf78154,0xfff4dd);  // Voronoi
            case 9:return c(0x17151f,0x4b2142,0x8a2f4f,0xc94f4a,0xe98a45,0xf5bd5a,0x7fb5a5,0xfdf3da);  // grid mosaic
            case 10:return c(0x0e1626,0x1f3b73,0x2f6fb7,0x35a7c2,0x7fd0b0,0xf3d36b,0xf59a5f,0xfff6e3); // layered cells
            case 19:return c(0x1b1020,0x4d1f5c,0x8f2f7a,0xd1487a,0xf27b6b,0xf9ae6a,0xfbd78c,0xfff5de); // offset cells
            case 20:return c(0x14171c,0x7a1c24,0xc0322f,0x1f5f8a,0x2f9a8a,0xe8a33b,0xf4d06a,0xf7f1e1); // bottle caps
            case 21:return c(0x0b1a2b,0x123f5e,0x17708a,0x2aa6a0,0x7fcfa6,0xf0a57a,0xf6d49a,0xf4fbf3); // fish scales
            case 22:return c(0x15102a,0x43208a,0x7c35b5,0xc04bb0,0xf06a8e,0xff9a6a,0xffcf70,0xfff6dc); // overprint orbits
            case 23:return c(0x0d1f1a,0x17493c,0x23785a,0x45a35f,0x8fc657,0xd5d95a,0xf7e79a,0xfdfbe8); // overprint lozenge
            case 24:return c(0x1c0f14,0x5a1830,0x98243c,0xd0433f,0xee7a3e,0xf7ad4a,0xfad98a,0xfff6e2); // overprint diamonds
            case 25:return c(0x0f1726,0x24406e,0x3a6fa6,0x5a9fc0,0xd99a8a,0xf2c59a,0xfbe6c0,0xfffaf0); // overprint mixed
            default:return null;
        }
    }
    private static int[] colours(int style){
        switch(style){
            case VinylStyleSuite.COMIC_INK:return c(0xfff6e0,0xffe08a,0xffb35c,0xf47b5b,0xd64a63,0x4d79c7,0x2c3f8f,0x121019);
            case VinylStyleSuite.PAINT_BRUSH:return c(0xfdf3dc,0xf6d58e,0xe9a95c,0xd0785a,0x8f6a8c,0x4f6fa0,0x2c4468,0x141a2c);
            case VinylStyleSuite.PAINT_KNIFE:return c(0xfbf6e9,0xf3d9a4,0xe7a05a,0xc8583d,0x4f9a94,0x2b6f7c,0x23405a,0x111824);
            case VinylStyleSuite.PAINT_SWIRL:return c(0xfff3b0,0xffd34d,0xf2a22c,0x7fb8d6,0x3f86c4,0x2459a4,0x1b3575,0x0d1536);
            case VinylStyleSuite.BOTANICAL_MEADOW:return c(0x0f1f17,0x1f4a30,0x3b7a3f,0x7fae4a,0xc9d36a,0xf2b84b,0xe8748a,0xfff4d6);
            case VinylStyleSuite.BOTANICAL_BLOSSOM:return c(0x1a1026,0x4a1f4f,0x8f2f63,0xd4567f,0xf08a94,0xf7b9a6,0x8fbf8a,0xfff1e4);
            case VinylStyleSuite.GLASS:return c(0x24252c,0xffefbf,0xf7b32b,0x86cfe6,0xd7263d,0x1f9e6e,0x7a35a8,0x1c2f7c);
            case VinylStyleSuite.LOW_POLY:return c(0x14213d,0x264e86,0x2a9d8f,0x8ab17d,0xe9c46a,0xf4a261,0xe76f51,0xfff3dc);
            case VinylStyleSuite.TEXT:return c(0x101418,0xfff1c9,0xffc145,0xff6b6c,0x5fd0c5,0xc49bff,0x7fb2ff,0xf7fbff);
            case VinylStyleSuite.TOPOGRAPHIC:return c(0xf6f1d6,0xcfe0a0,0x8fbf73,0xe0b05a,0xc47a3c,0x8a4b2d,0x3f5f73,0x1b2c3d);
            case VinylStyleSuite.MARQUETRY:return c(0x2b150d,0x5a2d18,0x8a4a24,0xb5702f,0xd39a50,0x6f7f3f,0xe8c487,0xf8ead0);
            case VinylStyleSuite.REDUCTION_WOODCUT:return c(0xfbf3dc,0xf3cf7a,0xe8963f,0xcf5a34,0x9c3340,0x5c2a50,0x2f2145,0x120f1f);
            case VinylStyleSuite.WOVEN_RIBBON:return c(0x1d2a4d,0xc7364b,0xf0a63a,0xfff0cf,0x2e8b84,0x6d4a96,0xe88aa0,0x101426);
            case VinylStyleSuite.TORN_COLLAGE:return c(0x2a2d34,0x3d5a80,0x5fa8a0,0xe0654f,0xf2a65a,0xf6d186,0xd9cbb8,0xfbf7ee);
            case VinylStyleSuite.PRISMATIC_DIAGONAL:return c(0xfff7d6,0xffd23f,0xff8a3d,0xf0386b,0xa229a3,0x4b3fc0,0x1787c9,0x101035);
            case VinylStyleSuite.PRISMATIC_CONTOUR_FLOW:return c(0xeefbe4,0xb7e36b,0x4fc48c,0x17a2a8,0x1f73b7,0x3a3f9e,0x5b2375,0x14142b);
            case VinylStyleSuite.PRISMATIC_TWILL:return c(0xfdf2e4,0xf6c28b,0xe88b5a,0xc9504a,0x8f2f55,0x55306b,0x2b2f63,0x0f1530);
            case VinylStyleSuite.PRISMATIC_SILK:return c(0xfff4f4,0xfcc6cf,0xf48fb1,0xd45aa8,0x9a4fc4,0x5f4bb6,0x2f3f8f,0x151a3d);
            case VinylStyleSuite.PRISMATIC_BRAIDED_FLOW:return c(0xfff6df,0xf7cf6b,0x9ccf5a,0x2fa56f,0x147a83,0x1d4f8c,0x3b2a6b,0x120e26);
            case VinylStyleSuite.PRISMATIC_CHEVRON:return c(0xf4fbff,0x9fe0f0,0x3fb6dd,0xffa552,0xf0594b,0xb52a5c,0x4a2370,0x10102a);
            case VinylStyleSuite.CHAINMAIL:return c(0x0f1216,0x2b333d,0x4d5b69,0x7a8b99,0x9c7a3f,0xc9a75a,0xb9c6cf,0xf3f6f7);
            case VinylStyleSuite.CONFETTI:return c(0x160f2e,0x4b1d8f,0x8e24aa,0xe0218a,0xff5a5f,0xff9a3c,0xffd23f,0xfff8e6);
            case VinylStyleSuite.CONFETTI_ROUND:return c(0x0f1b38,0x1f3f92,0x2272cf,0x1ba3b8,0x35c48f,0x9bdc5a,0xf5e663,0xfffdf0);
            case VinylStyleSuite.CONFETTI_SQUARE:return c(0x1f0f14,0x6b1530,0xb3243c,0xe0492f,0xf37f2c,0xf9b23b,0xfbdd82,0xfff9e8);
            case VinylStyleSuite.CONFETTI_PAPER:return c(0x2b1f33,0x553463,0x86457f,0xbd5f8c,0xe48792,0xf5b39a,0xf9d9b4,0xfffaf0);
            case VinylStyleSuite.CONFETTI_STREAMER:return c(0x0d1230,0x2c1f8f,0x6a27c4,0xb535cf,0xf04fa8,0xff8f7a,0xffcf6b,0xffffff);
            case VinylStyleSuite.CONFETTI_FALLEN:return c(0x1d100a,0x5a1d14,0x9a3218,0xcf5520,0xe8832b,0xf2ae45,0xf8d684,0xfff5da);
            case VinylStyleSuite.QUILLING_RIBBONS:return c(0x1b1f3b,0x5b2a86,0xb8336a,0xe8664a,0xf5a742,0x3fa796,0xf9dc8a,0xfffaf0);
            case VinylStyleSuite.MARBLED_INK:return c(0x0c1b33,0x123f6b,0x1b7a9b,0x46b3b0,0xd9a441,0xa8dccf,0xf2dba0,0xfbfaf3);
            case VinylStyleSuite.QUILLED_MARBLING:return c(0x23102e,0x5c1f55,0x9c2f6a,0xd85a6b,0xf3947a,0x7a8fc9,0xf9cfa8,0xfff5ea);
            case VinylStyleSuite.FISHNET:return c(0x0b1d2a,0x11445a,0x1b7385,0x3aa39d,0xe2695a,0xf4a26b,0x9fd8c8,0xf8e2b0,0xfffaf0);
            case VinylStyleSuite.CROCHET:return c(0x2b1a2f,0x643257,0xa5406b,0xd9657a,0x4f8a8b,0xf09a7e,0xf6bf8f,0xb9d3b0,0xfff6e5);
            default:return null;
        }
    }
    private static int[] c(int... rgb){for(int i=0;i<rgb.length;i++)rgb[i]|=0xff000000;return rgb;}
}
