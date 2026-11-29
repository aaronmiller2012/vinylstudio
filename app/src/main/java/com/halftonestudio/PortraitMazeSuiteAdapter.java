package com.halftonestudio;

import java.util.List;

/** Adapter for the existing vector preview and cut export contract. */
final class PortraitMazeSuiteAdapter {
    private PortraitMazeSuiteAdapter() {}
    /** Final renders are certified by the shared export-mode cut inspector (StyleCutGeometryPreflight).
     * If it flags anything, the maze is regenerated at a stricter, deterministic safety level (extra margin,
     * plain markers, no fillet). The best result is returned; any residual finding remains visible to the
     * normal Cut Check review, which fails closed at export. Drafts are never certified here.
     *
     * M10: candidates are ranked by a COMPLETE classified inspection (contacts/crossings/overlaps first,
     * then all findings). 570 compared warning lists capped at 64, so two defective candidates with 64
     * and 900 findings ranked equal and the first was kept. The outcome is recorded on the maze
     * ({@link PerfectPortraitMaze.Result#certification}) and in the summary, never implied. */
    static StyleKit.Result generate(int[] pixels,int width,int height,VinylStyleSuite.Config c,float minimum){
        StyleKit.Result best=null;Certification bestCert=null;
        for(int level=0;level<=(c.draft?0:MAX_LEVEL);level++){
            StyleKit.Result r=generate(pixels,width,height,c,minimum,level);
            if(c.draft)return r;
            Certification cert=certify(r,minimum,c.gapMm,level);
            if(bestCert==null||cert.betterThan(bestCert)){best=r;bestCert=cert;}
            if(cert.clean())break;
        }
        best.maze.certification=bestCert;
        best.summary=best.summary+" "+bestCert.describe();
        return best;
    }
    static final int MAX_LEVEL=2;
    /** Inspection bound for certification: far above any real maze (two loops, <= ~120k vertices). */
    static final int CERT_LIMIT=1_000_000;
    /** Outcome of the shared export inspection of one maze candidate. */
    static final class Certification {
        final int level,critical,total;final boolean complete;
        Certification(int level,int critical,int total,boolean complete){this.level=level;this.critical=critical;this.total=total;this.complete=complete;}
        boolean clean(){return complete&&total==0;}
        /** Complete beats incomplete; then fewer contacts/crossings/overlaps; then fewer findings; then the lower level. */
        boolean betterThan(Certification o){
            if(complete!=o.complete)return complete;
            if(critical!=o.critical)return critical<o.critical;
            return total<o.total;
        }
        String describe(){
            if(!complete)return "Cut certification incomplete (inspection could not finish); export review applies.";
            if(total==0)return "Cut-certified: 0 findings"+(level>0?" (safety level "+level+")":"")+".";
            return "Not cut-certified: "+total+" finding(s)"+(critical>0?", "+critical+" contact/crossing":"")+" remain after "+(level+1)+" safety level(s).";
        }
    }
    static Certification certify(StyleKit.Result r,float minimum,float gapMm,int level){
        List<StyleCutGeometryPreflight.Warning> found;
        try{found=StyleCutGeometryPreflight.inspect(r,Math.max(.2f,minimum),Math.max(minimum,gapMm),CERT_LIMIT);}
        catch(IllegalArgumentException invalid){return new Certification(level,1,1,false);}
        boolean complete=found.size()<CERT_LIMIT;
        int critical=0;
        for(StyleCutGeometryPreflight.Warning w:found){
            if(w.reason.startsWith("Detailed local-width scan exceeded"))complete=false;
            StyleCutGeometryPreflight.Category k=w.category;
            if(k==StyleCutGeometryPreflight.Category.CONTACT||k==StyleCutGeometryPreflight.Category.INTERSECTION||k==StyleCutGeometryPreflight.Category.OVERLAP)critical++;
        }
        return new Certification(level,critical,found.size(),complete);
    }
    static StyleKit.Result generate(int[] pixels,int width,int height,VinylStyleSuite.Config c,float minimum,int safety){
        PerfectPortraitMaze.Options o=new PerfectPortraitMaze.Options();o.safety=safety;
        o.mode=PerfectPortraitMaze.Mode.values()[c.style-VinylStyleSuite.PORTRAIT_MAZE];
        o.widthMm=c.widthMm;o.detail=c.detail;o.difficulty=Math.max(0,Math.min(3,c.variant));
        o.contrast=Math.max(0,Math.min(100,c.mazeContrast));o.markerSize=Math.max(0,Math.min(3,c.mazeMarkers));
        o.minWallMm=minimum;o.minPassageMm=passageMm(c);
        o.startX=c.mazeStartX;o.startY=c.mazeStartY;o.finishX=c.mazeFinishX;o.finishY=c.mazeFinishY;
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
