package com.halftonestudio;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * Picker thumbnails for the maze styles (570), drawn by each style's REAL engine on one consistent
 * reference photograph, so the eight tiles differ exactly as the artwork does (lattice, routing,
 * curvature, openings). Android-free; units are the 100 × 60 thumbnail canvas. Cached per process.
 */
final class MazeThumbnails {
    private MazeThumbnails(){}
    /** 50 × 30 grey crop of the CC0/public-domain NASA astronaut portrait (tests/m4/photos/astronaut.png). */
    private static final String REFERENCE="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";
    static final int W=50,H=30;
    private static final List<float[]>[] CACHE=newCache();
    @SuppressWarnings("unchecked") private static List<float[]>[] newCache(){return new List[VinylStyleSuite.MULTILAYER_MAZE-VinylStyleSuite.PORTRAIT_MAZE+1];}
    static int[] reference(){byte[] b=Base64.getDecoder().decode(REFERENCE);int[] px=new int[W*H];for(int i=0;i<px.length;i++){int v=b[i]&255;px[i]=0xff000000|v*0x10101;}return px;}
    /** Wall loops of the style's thumbnail maze in the 100 × 60 canvas. Never fails: an empty list draws nothing. */
    static synchronized List<float[]> walls(int style){
        int i=style-VinylStyleSuite.PORTRAIT_MAZE;if(i<0||i>=CACHE.length)return new ArrayList<>();
        if(CACHE[i]==null){
            try{
                PerfectPortraitMaze.Options o=new PerfectPortraitMaze.Options();o.mode=PerfectPortraitMaze.Mode.values()[i];
                o.widthMm=100;o.thumbnail=true;o.detail=100;o.difficulty=2;o.contrast=70;o.markerSize=3;o.minWallMm=.6;o.minPassageMm=1.4;
                CACHE[i]=PerfectPortraitMaze.generate(reference(),W,H,null,o).wallLoops();
            }catch(RuntimeException failed){CACHE[i]=new ArrayList<>();}
        }
        return CACHE[i];
    }
}
