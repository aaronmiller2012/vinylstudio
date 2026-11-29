package com.halftonestudio;

import java.io.File;
import java.util.*;

/**
 * M10 manual maze start / finish. Real engines, unmodified and circle-cropped artwork, every maze style:
 *  - automatic placement (NaN) is byte-identical to the 570 default (no hint set);
 *  - a manual start (and finish, except Vortex) moves the openings toward the requested positions;
 *  - the requested positions are snapped to valid exits: the exported cut geometry is still solved by
 *    flood fill (start reaches finish, no pockets, no wall islands, no findings) via the maze gate checks;
 *  - Vortex keeps its centre finish; Hidden ignores manual requests (adjacent pair by design);
 *  - a position outside the artwork (any value) still yields a valid, certified maze;
 *  - deterministic; the geometry memo key distinguishes manual from automatic;
 *  - project values: only finite 0..1 coordinates are restored (malformed -> automatic).
 */
public final class MazeEndpointTest {
    static int failures;
    static void check(boolean ok,String m){if(!ok){System.out.println("FAIL "+m);failures++;}}
    static VinylStyleSuite.Config config(int style,boolean[] allowed){
        VinylStyleSuite.Config c=new VinylStyleSuite.Config();c.style=style;c.widthMm=127f;c.detail=80;c.colorCount=2;c.minimumMm=.254f;
        c.gapMm=VinylStyleSuite.generationGapMm(.5f,.254f);c.weightMm=.8f;c.allowed=allowed;c.variant=2;
        c.palette=NewStyleColorSlots.fixedPalette(style,0,2,new int[]{0xfff2dfb8,0xff161616,0,0,0,0,0,0,0});return c;
    }
    static String key(StyleKit.Result r){StringBuilder b=new StringBuilder();for(StyleKit.Layer l:r.layers)for(float[] q:l.loops)b.append(Arrays.hashCode(q)).append(',');return b.toString();}
    public static void main(String[] a)throws Exception{
        int[] d=new int[2];int[] px=MazeRender.load(new File(a[0],"astronaut.png"),320,d);int w=d[0],h=d[1];
        boolean[] circle=new boolean[w*h];for(int y=0;y<h;y++)for(int x=0;x<w;x++){double nx=(x+.5)/w,ny=(y+.5)/h;circle[y*w+x]=4*((nx-.5)*(nx-.5)+(ny-.5)*(ny-.5))<=1;}
        int cases=0;
        for(boolean[] allowed:new boolean[][]{null,circle}){
            boolean[] dom=new boolean[w*h];for(int i=0;i<dom.length;i++)dom[i]=(allowed==null||allowed[i])&&MazeInputPolicy.allowsPixel(true,px[i]);
            MazeEngineGateTest.Case cs=new MazeEngineGateTest.Case(allowed==null?"unmodified":"circle",null,false,false);
            for(int style=VinylStyleSuite.PORTRAIT_MAZE;style<=VinylStyleSuite.MULTILAYER_MAZE;style++){
                String tag=(allowed==null?"rect ":"circle ")+VinylStyleSuite.NAMES[style];
                VinylStyleSuite.Config auto=config(style,dom);
                StyleKit.Result ra=VinylStyleSuite.generate(px,w,h,auto);
                VinylStyleSuite.Config man=config(style,dom);
                // Start top-centre, finish bottom-centre: the automatic layout uses left and right.
                man.mazeStartX=.5;man.mazeStartY=0;man.mazeFinishX=.5;man.mazeFinishY=1;
                StyleKit.Result rm=VinylStyleSuite.generate(px,w,h,man);
                StyleKit.Result rm2=VinylStyleSuite.generate(px,w,h,man);
                check(key(rm).equals(key(rm2)),tag+": manual placement deterministic");
                check(rm.maze.certification!=null&&rm.maze.certification.clean(),tag+": manual maze cut-certified ("+(rm.maze.certification==null?"none":rm.maze.certification.describe())+")");
                check(!NewStyleGeometryMemo.same(auto,man),tag+": geometry memo key distinguishes manual endpoints");
                float[] ma=ra.maze.markers(0),mm=rm.maze.markers(0);
                double W=ra.maze.widthMm,H=ra.maze.heightMm;
                if(style==VinylStyleSuite.HIDDEN_MAZE){
                    check(key(ra).equals(key(rm)),tag+": manual request ignored (adjacent pair by design)");
                }else{
                    double autoStart=Math.hypot(ma[0]-.5*W,ma[1]-0),manStart=Math.hypot(mm[0]-.5*W,mm[1]-0);
                    check(manStart<autoStart,String.format(Locale.ROOT,"%s: start moved toward the request (%.1f -> %.1f mm)",tag,autoStart,manStart));
                    if(style!=VinylStyleSuite.VORTEX_MAZE){
                        double autoFin=Math.hypot(ma[4]-.5*W,ma[5]-H),manFin=Math.hypot(mm[4]-.5*W,mm[5]-H);
                        check(manFin<autoFin,String.format(Locale.ROOT,"%s: finish moved toward the request (%.1f -> %.1f mm)",tag,autoFin,manFin));
                    }else check(mm[6]==0&&mm[7]==0,tag+": Vortex finish stays at the centre");
                }
                // Full physical solve of the exported cut geometry (shared with the maze gate).
                int before=MazeEngineGateTest.failures.size();
                MazeEngineGateTest.verifyResult(tag+" manual",rm,man,dom,w,h,cs,null);
                for(int i=before;i<MazeEngineGateTest.failures.size();i++)check(false,MazeEngineGateTest.failures.get(i));
                // An out-of-artwork request still gives a valid maze (snapped).
                VinylStyleSuite.Config odd=config(style,dom);odd.mazeStartX=.02;odd.mazeStartY=.98;odd.mazeFinishX=.97;odd.mazeFinishY=.03;
                StyleKit.Result ro=VinylStyleSuite.generate(px,w,h,odd);
                check(ro.maze.certification!=null&&ro.maze.certification.clean(),tag+": corner requests snap to a certified maze");
                before=MazeEngineGateTest.failures.size();
                MazeEngineGateTest.verifyResult(tag+" corner",ro,odd,dom,w,h,cs,null);
                for(int i=before;i<MazeEngineGateTest.failures.size();i++)check(false,MazeEngineGateTest.failures.get(i));
                cases++;
            }
        }
        // Automatic (NaN) is the 570 default: identical to a config that never set the fields.
        VinylStyleSuite.Config plain=config(VinylStyleSuite.PORTRAIT_MAZE,null),nan=config(VinylStyleSuite.PORTRAIT_MAZE,null);
        nan.mazeStartX=Double.NaN;nan.mazeFinishY=Double.NaN;
        check(key(VinylStyleSuite.generate(px,w,h,plain)).equals(key(VinylStyleSuite.generate(px,w,h,nan))),"NaN endpoints = automatic placement");
        // Project restore: only finite 0..1 values survive.
        check(MazeInputPolicy.endpointCoordinate(.25)==.25,"valid coordinate restored");
        check(Double.isNaN(MazeInputPolicy.endpointCoordinate(1.5)),"out-of-range coordinate -> automatic");
        check(Double.isNaN(MazeInputPolicy.endpointCoordinate(Double.POSITIVE_INFINITY)),"non-finite coordinate -> automatic");
        check(Double.isNaN(MazeInputPolicy.endpointCoordinate(Double.NaN)),"absent/malformed coordinate (optDouble NaN) -> automatic");
        if(failures>0){System.out.println(failures+" maze endpoint check(s) FAILED");System.exit(1);}
        System.out.println("PASS M10 manual maze endpoints: "+cases+" style/crop cases");
    }
}
