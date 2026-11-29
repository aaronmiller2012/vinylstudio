package com.halftonestudio;

import java.io.File;
import java.io.PrintWriter;
import java.util.*;
import java.util.regex.*;

/**
 * Build 570 maze qualification report (host; not a gate — the gate is MazeEngineGateTest).
 * java MazeQualification photosDir outDir sizesIn(comma)
 * For every photo × size × maze style, through the real VinylStyleSuite path:
 *  cut safety (shared StyleCutGeometryPreflight, export mode) by category; measurements (contours,
 *  vertices, cut length per sheet, solution length, components); timing and allocation;
 *  export: marked layer SVGs (registration marks, mm units) verified for Cricut, Silhouette Designer
 *  and generic SVG; SVG→DXF R13 conversion with matching closed-contour count; 12×12 mat fit.
 */
public final class MazeQualification {
    public static void main(String[] a)throws Exception{
        File photos=new File(a[0]);File out=new File(a[1]);out.mkdirs();
        double[] sizes=Arrays.stream(a[2].split(",")).mapToDouble(Double::parseDouble).toArray();
        File[] files=photos.listFiles((d,n)->n.endsWith(".png")||n.endsWith(".jpg"));Arrays.sort(files);
        Pattern wpat=Pattern.compile("width=\"([0-9.]+)mm\" height=\"([0-9.]+)mm\"");
        java.lang.management.ThreadMXBean tm=java.lang.management.ManagementFactory.getThreadMXBean();
        com.sun.management.ThreadMXBean st=(com.sun.management.ThreadMXBean)tm;
        int failures=0,rows=0;
        try(PrintWriter tsv=new PrintWriter(new File(out,"maze-qualification.tsv"),"UTF-8")){
            tsv.println("photo\tsize_in\tstyle\tms\talloc_mb\tcells\tcomponents\tsheets\tcontours\tvertices\tcut_length_mm\tsolution_mm\tintersection\toverlap\tcontact\tclearance\tother\tcricut\tsilhouette\tgeneric\tdxf_contours\tsheet_w_mm\tsheet_h_mm\tfits_12x12");
            for(File f:files){int[] d=new int[2];int[] px=MazeRender.load(f,850,d);String photo=f.getName().replaceAll("\\..*","");
                for(double in:sizes)for(int style=VinylStyleSuite.PORTRAIT_MAZE;style<=VinylStyleSuite.MULTILAYER_MAZE;style++){
                    VinylStyleSuite.Config c=new VinylStyleSuite.Config();c.style=style;c.widthMm=(float)(in*25.4);c.detail=90;c.colorCount=2;c.minimumMm=.254f;
                    c.gapMm=VinylStyleSuite.generationGapMm(.5f,.254f);c.weightMm=.8f;c.variant=2;
                    c.palette=NewStyleColorSlots.fixedPalette(style,0,2,new int[]{0xfff2dfb8,0xff161616,0,0,0,0,0,0,0});
                    long alloc0=st.getThreadAllocatedBytes(Thread.currentThread().getId());long t=System.nanoTime();
                    StyleKit.Result r;try{r=VinylStyleSuite.generate(px,d[0],d[1],c);}catch(RuntimeException e){tsv.printf(Locale.ROOT,"%s\t%.0f\t%s\tFAIL %s%n",photo,in,VinylStyleSuite.NAMES[style],e);failures++;continue;}
                    long ms=(System.nanoTime()-t)/1_000_000;double mb=(st.getThreadAllocatedBytes(Thread.currentThread().getId())-alloc0)/1048576.0;
                    int contours=0,vertices=0;double cut=0;
                    for(StyleKit.Layer l:r.layers)for(float[] loop:l.loops){contours++;vertices+=loop.length/2;for(int i=0;i<loop.length;i+=2){int j=(i+2)%loop.length;cut+=Math.hypot(loop[j]-loop[i],loop[j+1]-loop[i+1]);}}
                    int[] cat=new int[5];
                    for(StyleCutGeometryPreflight.Warning w:StyleCutGeometryPreflight.inspect(r,.254f,c.gapMm,500))cat[w.category.ordinal()]++;
                    int okC=1,okS=1,okG=1,dxfC=0;double sw=0,sh=0;
                    for(int i=0;i<r.layers.size();i++){String svg=NewStyleExport.layerSvg(r,i,true,0,6f,2f,null,.254f,false);
                        try{CutSvgCompatibility.verify(svg,OutputDeviceProfile.CRICUT);}catch(RuntimeException e){okC=0;}
                        try{CutSvgCompatibility.verify(svg,OutputDeviceProfile.SILHOUETTE_DESIGNER);}catch(RuntimeException e){okS=0;}
                        try{CutSvgCompatibility.verify(svg,OutputDeviceProfile.GENERIC_SVG);}catch(RuntimeException e){okG=0;}
                        SvgDxfR13Exporter.Result dx=SvgDxfR13Exporter.convert(NewStyleExport.layerSvg(r,i,false,0,6f,2f,null,.254f));
                        dxfC+=dx.closedContours;
                        Matcher m=wpat.matcher(svg);if(m.find()){sw=Math.max(sw,Double.parseDouble(m.group(1)));sh=Math.max(sh,Double.parseDouble(m.group(2)));}}
                    boolean fits=CricutMatPreflight.fitsMat(sw,sh,CricutMatPreflight.MAT_12X12);
                    int bad=cat[0]+cat[1]+cat[2]+cat[3]+cat[4];if(bad>0||okC==0||okS==0||okG==0||dxfC!=contours)failures++;
                    tsv.printf(Locale.ROOT,"%s\t%.0f\t%s\t%d\t%.1f\t%d\t%d\t%d\t%d\t%d\t%.0f\t%.0f\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%.1f\t%.1f\t%s%n",
                        photo,in,VinylStyleSuite.NAMES[style],ms,mb,r.maze.nodeCount(),r.maze.components(),r.layers.size(),contours,vertices,cut,r.maze.solutionLengthMm(),
                        cat[0],cat[1],cat[2],cat[3],cat[4],okC,okS,okG,dxfC,sw,sh,fits);tsv.flush();rows++;
                }
            }
        }
        System.out.println("maze qualification: "+rows+" renders, "+failures+" with findings or export failures");
    }
}
