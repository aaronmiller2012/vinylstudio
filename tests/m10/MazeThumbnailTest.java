package com.halftonestudio;

import java.util.*;

/**
 * M10 maze thumbnails: the picker tiles are the real engines' output (embedded data equals the
 * quantized live engine output for all eight styles), individual (pairwise different), cheap to obtain
 * (no engine work on the picker path), and a damaged entry yields a non-empty fallback that is NOT
 * cached, so the real tile returns once the data is readable again.
 */
public final class MazeThumbnailTest {
    static int failures;
    static void check(boolean ok,String m){System.out.println((ok?"PASS ":"FAIL ")+m);if(!ok)failures++;}
    public static void main(String[] a){
        List<String> encoded=new ArrayList<>();
        for(int s=VinylStyleSuite.PORTRAIT_MAZE;s<=VinylStyleSuite.MULTILAYER_MAZE;s++){
            int i=s-VinylStyleSuite.PORTRAIT_MAZE;
            String live=MazeThumbnails.encode(MazeThumbnails.generate(s));
            check(live.equals(MazeThumbnailData.WALLS[i]),VinylStyleSuite.NAMES[s]+": embedded thumbnail equals the real engine output (regenerate with tests/m10/MazeThumbnailDataGen if the engine changed intentionally)");
            encoded.add(MazeThumbnailData.WALLS[i]);
        }
        check(new HashSet<>(encoded).size()==8,"all eight maze thumbnails are individual");
        MazeThumbnails.clearCache();
        long t=System.nanoTime();
        int verts=0;
        for(int s=VinylStyleSuite.PORTRAIT_MAZE;s<=VinylStyleSuite.MULTILAYER_MAZE;s++){
            List<float[]> w=MazeThumbnails.walls(s);
            check(!w.isEmpty(),VinylStyleSuite.NAMES[s]+": picker tile has wall loops");
            for(float[] l:w){verts+=l.length/2;for(float v:l)if(!(v>=0&&v<=100))check(false,"coordinate inside the 100 x 60 canvas");}
        }
        long ms=(System.nanoTime()-t)/1_000_000;
        System.out.println("INFO cold decode of all eight tiles: "+ms+" ms, "+verts+" vertices");
        check(ms<500,"cold picker decode is far below engine generation (bound 500 ms on a loaded host)");
        // Damaged entry: fallback, not cached; real tile comes back when the data is readable.
        String saved=MazeThumbnailData.WALLS[3];
        MazeThumbnails.clearCache();
        MazeThumbnailData.WALLS[3]="%%%not base64%%%";
        List<float[]> f=MazeThumbnails.walls(VinylStyleSuite.PORTRAIT_MAZE+3);
        check(!f.isEmpty(),"damaged data gives a non-empty fallback tile");
        MazeThumbnailData.WALLS[3]=saved;
        List<float[]> back=MazeThumbnails.walls(VinylStyleSuite.PORTRAIT_MAZE+3);
        check(MazeThumbnails.encode(back).equals(saved),"fallback was not cached: the real tile returns");
        check(!MazeThumbnails.walls(VinylStyleSuite.PORTRAIT_MAZE-1).isEmpty(),"out-of-range style still draws a tile");
        if(failures>0){System.out.println(failures+" maze thumbnail check(s) FAILED");System.exit(1);}
        System.out.println("PASS M10 maze thumbnails");
    }
}
