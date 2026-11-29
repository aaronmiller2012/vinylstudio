package com.halftonestudio;

import java.util.List;

/** Adapter for the existing vector preview and cut export contract. */
final class PortraitMazeSuiteAdapter {
    private PortraitMazeSuiteAdapter() {}
    /** Final renders are certified by the shared export-mode cut inspector (StyleCutGeometryPreflight).
     * If it flags anything, the maze is regenerated at a stricter, deterministic safety level (extra margin,
     * plain markers, no fillet). The best result is returned; any residual finding remains visible to the
     * normal Cut Check review, which fails closed at export. Drafts are never certified here. */
    static StyleKit.Result generate(int[] pixels,int width,int height,VinylStyleSuite.Config c,float minimum){
        StyleKit.Result best=null;int bestFindings=Integer.MAX_VALUE;
        for(int level=0;level<=(c.draft?0:2);level++){
            StyleKit.Result r=generate(pixels,width,height,c,minimum,level);
            if(c.draft)return r;
            int findings=StyleCutGeometryPreflight.inspect(r,Math.max(.2f,minimum),Math.max(minimum,c.gapMm),64).size();
            if(findings<bestFindings){best=r;bestFindings=findings;}
            if(findings==0)break;
        }
        return best;
    }
    static StyleKit.Result generate(int[] pixels,int width,int height,VinylStyleSuite.Config c,float minimum,int safety){
        PerfectPortraitMaze.Options o=new PerfectPortraitMaze.Options();o.safety=safety;
        o.mode=PerfectPortraitMaze.Mode.values()[c.style-VinylStyleSuite.PORTRAIT_MAZE];
        o.widthMm=c.widthMm;o.detail=c.detail;o.difficulty=Math.max(0,Math.min(3,c.variant));
        o.contrast=Math.max(0,Math.min(100,c.mazeContrast));o.markerSize=Math.max(0,Math.min(3,c.mazeMarkers));
        o.minWallMm=minimum;o.minPassageMm=passageMm(c);
        PerfectPortraitMaze.Result maze=PerfectPortraitMaze.generate(pixels,width,height,c.allowed,o);
        StyleKit.Result result=new StyleKit.Result((float)maze.widthMm,(float)maze.heightMm);
        result.paperArgb=c.paper;result.maze=maze;result.summary=maze.report();
        boolean multi=o.mode==PerfectPortraitMaze.Mode.MULTILAYER;
        int[] palette=c.palette;int base=palette!=null&&palette.length>=2?palette[0]:0xfff2dfb8;
        int ink=palette!=null&&palette.length>0?palette[multi&&palette.length>=2?1:0]:0xff161616;
        if(multi){StyleKit.Layer layer=new StyleKit.Layer("maze-base-1",base);layer.vectorGeometryLocked=true;
            // The base sheet follows the artwork domain (crop, circle, Snips, transparency), not the bounding box.
            layer.loops.addAll(maze.domainLoops());result.layers.add(layer);}
        StyleKit.Layer walls=new StyleKit.Layer(multi?"maze-walls-2":"maze-walls-1",ink);walls.vectorGeometryLocked=true;
        walls.loops.addAll(maze.wallLoops());result.layers.add(walls);return result;
    }
    /** Passage floor: the selected width, never below 0.8 mm or the weed gap of the material. */
    static float passageMm(VinylStyleSuite.Config c){return Math.max(c.weightMm,Math.max(.8f,c.gapMm));}
    /** Fail closed when the cut copy no longer is the certified maze (layers, floors, loops, base). */
    static void verify(StyleKit.Result r,int style,float minWall,float minGap){
        boolean multi=style==VinylStyleSuite.MULTILAYER_MAZE;
        if(r==null||r.maze==null||r.layers.size()!=(multi?2:1)||r.maze.wallFloorMm<minWall||r.maze.passageFloorMm<Math.max(.8f,minGap))throw new IllegalStateException("Maze certification missing or cut settings changed; render again");
        if(multi)same(r.layers.get(0),r.maze.domainLoops(),"Maze base geometry changed");
        same(r.layers.get(r.layers.size()-1),r.maze.wallLoops(),"Maze wall geometry changed");
    }
    private static void same(StyleKit.Layer l,List<float[]> expected,String message){
        if(!l.vectorGeometryLocked||!l.lines.isEmpty()||l.loops.size()!=expected.size())throw new IllegalStateException(message);
        for(int i=0;i<expected.size();i++)if(!java.util.Arrays.equals(l.loops.get(i),expected.get(i)))throw new IllegalStateException(message);
    }
    static String puzzleSvg(StyleKit.Result r,boolean solved,int mountingColor){
        if(r.maze==null||r.layers.isEmpty())throw new IllegalArgumentException("No verified maze");
        int background=r.layers.size()>1?r.layers.get(0).color:mountingColor;
        return r.maze.svg(solved,r.layers.get(r.layers.size()-1).color,background);
    }
}
