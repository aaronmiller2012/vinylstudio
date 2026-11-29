package com.halftonestudio;

import java.io.File;
import java.util.*;
import java.util.regex.*;

/** Every maze style at the qualification sizes (2/4/6/8/11 in) on a real photograph: zero shared
 * cut-safety findings, cutter SVG verification, DXF parity, 12×12 mat fit of unmarked single-colour
 * sheets, bounded complexity. Usage: java MazePhysicalSizeTest photo.png */
public final class MazePhysicalSizeTest {
    public static void main(String[] a)throws Exception{
        int[] d=new int[2];int[] px=MazeRender.load(new File(a[0]),850,d);List<String> fail=new ArrayList<>();int runs=0;
        Pattern wpat=Pattern.compile("width=\"([0-9.]+)mm\" height=\"([0-9.]+)mm\"");long t0=System.nanoTime();
        for(double in:new double[]{2,4,6,8,11})for(int style=VinylStyleSuite.PORTRAIT_MAZE;style<=VinylStyleSuite.MULTILAYER_MAZE;style++){
            VinylStyleSuite.Config c=new VinylStyleSuite.Config();c.style=style;c.widthMm=(float)(in*25.4);c.detail=90;c.colorCount=2;c.minimumMm=.254f;
            c.gapMm=VinylStyleSuite.generationGapMm(.5f,.254f);c.weightMm=.8f;c.variant=2;
            c.palette=NewStyleColorSlots.fixedPalette(style,0,2,new int[]{0xfff2dfb8,0xff161616,0,0,0,0,0,0,0});
            String id=VinylStyleSuite.NAMES[style]+"@"+(int)in+"in";
            StyleKit.Result r;try{r=VinylStyleSuite.generate(px,d[0],d[1],c);}catch(RuntimeException e){fail.add(id+": "+e);continue;}runs++;
            int findings=StyleCutGeometryPreflight.inspect(r,.254f,c.gapMm,500).size();if(findings!=0)fail.add(id+": "+findings+" cut-safety findings");
            int contours=0,vertices=0;for(StyleKit.Layer l:r.layers)for(float[] loop:l.loops){contours++;vertices+=loop.length/2;}
            if(r.maze.nodeCount()>PerfectPortraitMaze.MAX_NODES*1.3)fail.add(id+": unbounded cell count "+r.maze.nodeCount());
            if(contours>6000*r.layers.size())fail.add(id+": contour complexity "+contours);
            int dxf=0;
            for(int i=0;i<r.layers.size();i++){
                String marked=NewStyleExport.layerSvg(r,i,true,0,6f,2f,null,.254f,false);
                for(int dev:new int[]{OutputDeviceProfile.CRICUT,OutputDeviceProfile.SILHOUETTE_DESIGNER,OutputDeviceProfile.GENERIC_SVG})
                    try{CutSvgCompatibility.verify(marked,dev);}catch(RuntimeException e){fail.add(id+": device "+dev+" rejects marked sheet: "+e.getMessage());}
                String plain=NewStyleExport.layerSvg(r,i,false,0,6f,2f,null,.254f);
                Matcher m=wpat.matcher(plain);
                if(!m.find()||Math.abs(Double.parseDouble(m.group(1))-c.widthMm)>.01)fail.add(id+": physical width/mm units not preserved");
                else if(r.layers.size()==1&&!CricutMatPreflight.fitsMat(Double.parseDouble(m.group(1)),Double.parseDouble(m.group(2)),CricutMatPreflight.MAT_12X12))fail.add(id+": unmarked sheet does not fit 12x12");
                dxf+=SvgDxfR13Exporter.convert(plain).closedContours;}
            if(dxf!=contours)fail.add(id+": DXF contours "+dxf+" != "+contours);
        }
        System.out.printf(Locale.ROOT,"%d size cases in %.1f s%n",runs,(System.nanoTime()-t0)/1e9);
        if(!fail.isEmpty()){fail.forEach(f->System.out.println("FAIL "+f));throw new AssertionError(fail.size()+" physical-size failures");}
        System.out.println("PASS maze physical sizes: 8 styles x 2/4/6/8/11 in, zero cut-safety findings, Cricut/Silhouette/SVG, DXF parity, mm units, 12x12 fit (unmarked)");
    }
}
