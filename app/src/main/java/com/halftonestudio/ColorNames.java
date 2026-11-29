package com.halftonestudio;

/** Build 572: a short human color word for cut-sheet file names (L01-Yellow-FFFF00.svg). The exact
 *  edited color is always in the hex part; the word is only a reading aid. */
final class ColorNames {
    private ColorNames(){}
    private static final String[] NAMES={"Black","White","Gray","Silver","Red","Maroon","Orange","Gold","Yellow","Olive",
        "Lime","Green","Teal","Cyan","Blue","Navy","Purple","Magenta","Pink","Brown","Tan","Beige","Cream","Charcoal"};
    private static final int[] RGB={0x000000,0xffffff,0x808080,0xc0c0c0,0xe02020,0x800000,0xff8c00,0xd4a017,0xffff00,0x808000,
        0x9acd32,0x228b22,0x008080,0x00ffff,0x1e50dc,0x000080,0x800080,0xff00ff,0xffa0c8,0x8b4513,0xd2b48c,0xf2dfb8,0xfffdd0,0x36454f};

    static String name(int rgb){
        int r=(rgb>>16)&255,g=(rgb>>8)&255,b=rgb&255;
        int best=0;double bestD=Double.MAX_VALUE;
        for(int i=0;i<RGB.length;i++){
            int cr=(RGB[i]>>16)&255,cg=(RGB[i]>>8)&255,cb=RGB[i]&255;
            // "Redmean" weighted distance: cheap and adequate for naming.
            double rm=(r+cr)/2.0,dr=r-cr,dg=g-cg,db=b-cb;
            double d=(2+rm/256)*dr*dr+4*dg*dg+(2+(255-rm)/256)*db*db;
            if(d<bestD){bestD=d;best=i;}
        }
        return NAMES[best];
    }
}
