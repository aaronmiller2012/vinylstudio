package com.halftonestudio;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;

/**
 * 586 host census tool: the production final-sheet inspection (FinalCutSheetSafety, the check
 * that decides "qualified" vs "inspection-only"), plus an uncapped StyleCutGeometryPreflight pass
 * that lists every finding with its category and location, for exported SVG cut sheets.
 *
 * Usage: SheetFindings <minCutMm> <gapMm> <out.tsv> <sheet.svg|dir>...
 * A directory is searched recursively for *.svg (00-ALL-LAYERS combined files are skipped:
 * overlapping layers on one artboard are intentional there).
 */
public final class SheetFindings {
    public static void main(String[] a) throws Exception {
        float min=Float.parseFloat(a[0]),gap=Float.parseFloat(a[1]);
        List<File> files=new ArrayList<>();
        for(int i=3;i<a.length;i++)collect(new File(a[i]),files);
        files.sort(Comparator.comparing(File::getPath));
        try(java.io.PrintWriter out=new java.io.PrintWriter(a[2],"UTF-8")){
            out.println("sheet\tstatus\tloops\tcritical\tnarrow\tunverified\tcategory\tx_mm\ty_mm\tmid_x\tmid_y\treason");
            int sheets=0,flagged=0;
            for(File f:files){
                String svg=new String(Files.readAllBytes(f.toPath()),StandardCharsets.UTF_8);
                FinalCutSheetSafety.Report r=FinalCutSheetSafety.inspect(f.getName(),svg,min,gap);
                String head=f.getParentFile().getName()+"/"+f.getName()+"\t"+r.status()+"\t"+r.contours+"\t"+r.critical+"\t"+r.narrow+"\t"+r.unverified;
                sheets++;if(r.needsReview())flagged++;
                System.out.println(head.replace('\t',' '));
                if(!r.needsReview()){out.println(head+"\t-\t\t\t\t\t");continue;}
                SvgDxfR13Exporter.SafetyGeometry g=SvgDxfR13Exporter.safetyGeometry(svg);
                StyleKit.Result doc=new StyleKit.Result((float)g.widthMm,(float)g.heightMm);
                StyleKit.Layer layer=new StyleKit.Layer("final sheet",0xff000000);
                layer.loops.addAll(g.closedLoops);doc.layers.add(layer);
                List<StyleCutGeometryPreflight.Warning> ws;
                try{ws=StyleCutGeometryPreflight.inspect(doc,min,gap,100000);}
                catch(IllegalArgumentException bad){out.println(head+"\tINVALID\t\t\t\t\t"+bad.getMessage());continue;}
                Map<String,Integer> byCat=new TreeMap<>();
                for(StyleCutGeometryPreflight.Warning w:ws){
                    byCat.merge(w.category.name(),1,Integer::sum);
                    out.printf(Locale.US,"%s\t%s\t%.3f\t%.3f\t%.3f\t%.3f\t%s%n",head,w.category,w.xMm,w.yMm,w.midXMm,w.midYMm,w.reason);
                }
                System.out.println("   uncapped: "+byCat);
            }
            System.out.println("sheets "+sheets+" needing review "+flagged);
        }
    }
    static void collect(File f,List<File> out){
        if(f.isDirectory()){File[] k=f.listFiles();if(k!=null)for(File c:k)collect(c,out);}
        else if(f.getName().endsWith(".svg")&&!f.getName().startsWith("00-ALL"))out.add(f);
    }
}
