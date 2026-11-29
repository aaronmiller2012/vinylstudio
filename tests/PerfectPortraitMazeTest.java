package com.halftonestudio;
import java.util.*;
import java.util.concurrent.CancellationException;

/** Build 570 maze engines: graph topology at every qualification size, determinism, difficulty,
 * cancellation, settings validation and thumbnail mode (Android-free, synthetic portrait). */
public final class PerfectPortraitMazeTest {
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    static int[] portrait(int w,int h){int[] p=new int[w*h];
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){double dx=(x-w*.5)/(w*.22),dy=(y-h*.45)/(h*.3);double face=Math.exp(-(dx*dx+dy*dy));
            double eyes=Math.exp(-(Math.pow((x-w*.42)/(w*.04),2)+Math.pow((y-h*.4)/(h*.03),2)))+Math.exp(-(Math.pow((x-w*.58)/(w*.04),2)+Math.pow((y-h*.4)/(h*.03),2)));
            int v=(int)Math.max(8,Math.min(247,40+200*face-170*eyes+25*Math.sin(x*.3)));p[y*w+x]=0xff000000|v*0x10101;}return p;}
    public static void main(String[] args){
        int w=160,h=192;int[] p=portrait(w,h);int runs=0;
        for(PerfectPortraitMaze.Mode mode:PerfectPortraitMaze.Mode.values())for(double inch:new double[]{2,4,6,8,11}){
            PerfectPortraitMaze.Options o=new PerfectPortraitMaze.Options();o.mode=mode;o.widthMm=inch*25.4;o.detail=90;o.seed=566;
            PerfectPortraitMaze.Result r=PerfectPortraitMaze.generate(p,w,h,null,o);
            String id=mode+"@"+inch+"in";
            check(r.components()>=1,id+": no maze");
            int[] te=r.treeEdges(),comp=r.componentOf();int nodes=0;for(int c:comp)if(c>=0)nodes++;
            check(te.length/2==nodes-r.components(),id+": passages are not a spanning forest ("+te.length/2+" edges, "+nodes+" cells)");
            // Rebuild adjacency from the certificate and check the route of every component.
            Map<Integer,List<Integer>> adj=new HashMap<>();for(int k=0;k<te.length;k+=2){adj.computeIfAbsent(te[k],q->new ArrayList<>()).add(te[k+1]);adj.computeIfAbsent(te[k+1],q->new ArrayList<>()).add(te[k]);}
            for(int c=0;c<r.components();c++){int[] route=r.route(c);Set<Integer> seen=new HashSet<>();
                for(int i=0;i<route.length;i++){check(seen.add(route[i]),id+": repeated route cell");check(comp[route[i]]==c,id+": route leaves its component");
                    if(i>0)check(adj.getOrDefault(route[i-1],Collections.emptyList()).contains(route[i]),id+": route uses a wall");}
                check(route[0]!=route[route.length-1],id+": start equals finish");
                float[] m=r.markers(c);check(Float.isFinite(m[0])&&Float.isFinite(m[1])&&m[8]>=o.minPassageMm/2-1e-6,id+": start marker");
                if(mode==PerfectPortraitMaze.Mode.VORTEX)check(m[6]==0&&m[7]==0,id+": vortex finish must be the centre");
                else check(Math.hypot(m[6],m[7])>.99,id+": finish opening direction");}
            check(r.wallFloorMm>=o.minWallMm&&r.passageFloorMm>=o.minPassageMm,id+": floors");
            check(!r.wallLoops().isEmpty()&&r.wallLoops().size()<=6000,id+": wall loops");
            check(r.solutionLengthMm()>0,id+": solution length");
            check(r.svg(true,0xff000000).contains("FINISH")&&!r.svg(false,0xff000000).contains("E34C31"),id+": reference SVG");
            runs++;
        }
        // Determinism (same input → identical cut loops and SVG).
        for(PerfectPortraitMaze.Mode mode:PerfectPortraitMaze.Mode.values()){
            PerfectPortraitMaze.Options o=new PerfectPortraitMaze.Options();o.mode=mode;o.widthMm=101.6;
            PerfectPortraitMaze.Result a=PerfectPortraitMaze.generate(p,w,h,null,o),b=PerfectPortraitMaze.generate(p,w,h,null,o);
            check(a.svg(true,0xff000000).equals(b.svg(true,0xff000000)),mode+": non-deterministic");}
        // Difficulty: harder never shortens the main route (same lattice and tree; only the finish moves).
        for(PerfectPortraitMaze.Mode mode:new PerfectPortraitMaze.Mode[]{PerfectPortraitMaze.Mode.PORTRAIT,PerfectPortraitMaze.Mode.ORGANIC,PerfectPortraitMaze.Mode.VORTEX}){
            int prev=-1;for(int d=0;d<4;d++){PerfectPortraitMaze.Options o=new PerfectPortraitMaze.Options();o.mode=mode;o.widthMm=101.6;o.difficulty=d;
                int len=PerfectPortraitMaze.generate(p,w,h,null,o).solutionCells().length;check(len>=prev,mode+": difficulty "+d+" shortened the route");prev=len;}}
        // Marker size changes the real cut geometry (flared start / wider finish notch), not only a label.
        for(PerfectPortraitMaze.Mode mode:new PerfectPortraitMaze.Mode[]{PerfectPortraitMaze.Mode.PORTRAIT,PerfectPortraitMaze.Mode.ORGANIC}){
            float[] m0=null,m3=null;String w0=null,w3=null;
            for(int size:new int[]{0,3}){PerfectPortraitMaze.Options o=new PerfectPortraitMaze.Options();o.mode=mode;o.widthMm=152.4;o.markerSize=size;
                PerfectPortraitMaze.Result r=PerfectPortraitMaze.generate(p,w,h,null,o);StringBuilder b=new StringBuilder();for(float[] l:r.wallLoops())b.append(Arrays.toString(l));
                if(size==0){m0=r.markers(0);w0=b.toString();}else{m3=r.markers(0);w3=b.toString();}}
            check(m3[8]>m0[8]*1.3&&m3[9]>m0[9]*1.3,mode+": large markers not larger ("+m0[8]+"/"+m0[9]+" -> "+m3[8]+"/"+m3[9]+")");
            check(!w0.equals(w3),mode+": marker size does not change the cut geometry");}
        // Certification retry levels (used when the shared inspector flags a first result) still give valid,
        // perfect, deterministic mazes with plain markers at level >= 1.
        for(PerfectPortraitMaze.Mode mode:PerfectPortraitMaze.Mode.values())for(int level=1;level<=2;level++){
            PerfectPortraitMaze.Options o=new PerfectPortraitMaze.Options();o.mode=mode;o.widthMm=101.6;o.safety=level;
            PerfectPortraitMaze.Result r=PerfectPortraitMaze.generate(p,w,h,null,o);int[] te=r.treeEdges();int nodes=0;for(int c:r.componentOf())if(c>=0)nodes++;
            check(te.length/2==nodes-r.components()&&r.components()>=1,mode+": safety "+level+" not a spanning forest");}
        PerfectPortraitMaze.Options badSafety=new PerfectPortraitMaze.Options();badSafety.safety=3;
        try{PerfectPortraitMaze.generate(p,w,h,null,badSafety);check(false,"accepted invalid safety level");}catch(IllegalArgumentException expected){}
        // Settings validation and cancellation.
        PerfectPortraitMaze.Options bad=new PerfectPortraitMaze.Options();bad.markerSize=4;
        try{PerfectPortraitMaze.generate(p,w,h,null,bad);check(false,"accepted invalid marker size");}catch(IllegalArgumentException expected){}
        bad=new PerfectPortraitMaze.Options();bad.minPassageMm=Double.NaN;
        try{PerfectPortraitMaze.generate(p,w,h,null,bad);check(false,"accepted NaN passage");}catch(IllegalArgumentException expected){}
        Thread.currentThread().interrupt();
        try{PerfectPortraitMaze.generate(p,w,h,null,new PerfectPortraitMaze.Options());check(false,"ignored cancellation");}catch(CancellationException expected){}
        finally{Thread.interrupted();}
        // Thumbnail mode is small and fast (picker tiles are built on the UI thread once per process).
        for(PerfectPortraitMaze.Mode mode:PerfectPortraitMaze.Mode.values()){
            PerfectPortraitMaze.Options o=new PerfectPortraitMaze.Options();o.mode=mode;o.widthMm=100;o.thumbnail=true;o.minWallMm=.6;o.minPassageMm=1.4;
            long t=System.nanoTime();PerfectPortraitMaze.Result r=PerfectPortraitMaze.generate(MazeThumbnails.reference(),MazeThumbnails.W,MazeThumbnails.H,null,o);
            check(r.nodeCount()<=400,mode+": thumbnail too complex "+r.nodeCount());check((System.nanoTime()-t)/1e6<2000,mode+": thumbnail too slow");}
        System.out.println("PASS "+runs+" maze cases (8 styles x 2/4/6/8/11 in): spanning forest, routes, markers, floors; determinism; difficulty; validation; cancellation; thumbnails");
    }
}
