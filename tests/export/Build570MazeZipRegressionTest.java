package com.halftonestudio;

import java.io.*;
import java.nio.file.Files;
import java.util.*;
import java.util.zip.*;

/**
 * Regression for the confirmed Build 570/571 defect: every portrait maze export failed with
 * "Unsafe cut ZIP member" because StudioActivity added maze-reference/puzzle.svg,
 * maze-reference/solution.svg and maze-reference/verification.txt, and StagedCutZip rejects
 * nested members (correctly). The ZIP was never offered to the Save picker.
 *
 * Part 1 replays the 570 layout on REAL maze renders and proves the verifier still rejects it
 * (the fix must not weaken archive validation). Part 2 runs the 572 production assembly
 * (SuiteExportWriter → VerifiedExportBundle → StagedCutZip) for all eight mazes, SVG and DXF,
 * and proves: the ZIP verifies, the puzzle/solution references are present with reference
 * roles, they never appear among physical sheets, never in a share from the ZIP, never in a
 * direct save, and the DXF job is not failed by the SVG references.
 */
public final class Build570MazeZipRegressionTest {
    static int failures;
    static void check(boolean ok,String m){System.out.println((ok?"PASS ":"FAIL ")+m);if(!ok)failures++;}

    public static void main(String[] a) throws Exception {
        File tmp=Files.createTempDirectory("vs570").toFile();
        try{run(new File(a[0]),tmp);}finally{VerifiedExportBundle.deleteTree(tmp);}
        if(failures>0){System.out.println(failures+" regression check(s) FAILED");System.exit(1);}
        System.out.println("PASS build 570 maze ZIP regression (8 mazes, SVG + DXF)");
    }

    static void run(File photos,File tmp) throws Exception {
        int[] d=new int[2];int[] px=MazeRender.load(new File(photos,"astronaut.png"),160,d);
        float minCut=.254f,bridge=.5f,minGap=StyleCutGeometryPreflight.exportGapMm(bridge,minCut);
        for(int style=VinylStyleSuite.PORTRAIT_MAZE;style<=VinylStyleSuite.MULTILAYER_MAZE;style++){
            String name=VinylStyleSuite.NAMES[style];
            VinylStyleSuite.Config c=new VinylStyleSuite.Config();c.style=style;c.widthMm=101.6f;c.detail=55;c.colorCount=2;c.minimumMm=minCut;
            c.gapMm=VinylStyleSuite.generationGapMm(bridge,minCut);c.weightMm=.8f;c.variant=1;
            c.palette=NewStyleColorSlots.fixedPalette(style,1,2,new int[]{0xfff2dfb8,0xff161616,0,0,0,0,0,0,0});
            StyleKit.Result r=VinylStyleSuite.generate(px,d[0],d[1],c);
            SuiteCutStage stage=SuiteCutStage.prepare(r,style,minCut,bridge);
            PortraitMazeSuiteAdapter.verify(stage.cut,style,minCut,minGap);

            // ---- Part 1: the 570 archive layout, exactly as StudioActivity built it ----
            StagedCutZip old=new StagedCutZip(tmp);
            try(OutputStream os=old.openStream();ZipOutputStream zip=new ZipOutputStream(os)){
                CutSheetZipWriter cuts=new CutSheetZipWriter(zip,OutputDeviceProfile.CRICUT,minCut,minGap,false).selectMat("12x12");
                for(int i=0;i<stage.cut.layers.size();i++){StyleKit.Layer l=stage.cut.layers.get(i);
                    cuts.put(String.format(Locale.US,"L%02d-%s-%06x.svg",i+1,l.name,l.color&0xffffff),
                        NewStyleExport.layerSvg(stage.cut,i,true,0,2.5f,1f,null,minCut,false));}
                for(String[] m:new String[][]{{"maze-reference/puzzle.svg",PortraitMazeSuiteAdapter.puzzleSvg(stage.cut,false,0xfffaf9f5)},
                        {"maze-reference/solution.svg",PortraitMazeSuiteAdapter.puzzleSvg(stage.cut,true,0xfffaf9f5)},
                        {"maze-reference/verification.txt","x"}}){
                    zip.putNextEntry(new ZipEntry(m[0]));zip.write(m[1].getBytes("UTF-8"));zip.closeEntry();}
                cuts.finish();zip.finish();
            }
            String rejected=null;
            try{old.verify();}catch(IOException e){rejected=e.getMessage();}
            old.close();
            check(rejected!=null&&rejected.startsWith("Unsafe cut ZIP member"),name+": 570 layout reproduces \"Unsafe cut ZIP member\" (verifier still strict): "+rejected);

            // ---- Part 2: the 572 production path ----
            for(int device:new int[]{OutputDeviceProfile.CRICUT,OutputDeviceProfile.SILHOUETTE_BASIC}){
                String tag=name+(device==OutputDeviceProfile.CRICUT?" SVG":" DXF");
                SuiteExportWriter.Params p=new SuiteExportWriter.Params();
                p.style=style;p.device=device;p.mat="12x12";p.minCut=minCut;p.minGap=minGap;p.marks=true;p.markStyle=0;
                p.markSize=2.5f;p.clearance=1f;p.mazeMountingColor=0xfffaf9f5;p.cut=stage.cut;p.cutStage=stage;
                p.geometryWarnings=StyleCutGeometryPreflight.inspect(stage.cut,Math.max(.2f,minCut),minGap,500);
                VerifiedExportBundle.Builder b=VerifiedExportBundle.builder(tmp);
                SuiteExportWriter.write(b,p);
                PreparedExport ready=PreparedExport.seal(b,true,tmp);
                try{
                    check(ready.zip()!=null,tag+": cut ZIP stages and verifies");
                    check(ready.qualified(),tag+": cut-qualified");
                    ExportManifest.Entry puzzle=ready.bundle.entry(MazeReferenceFiles.PUZZLE),solution=ready.bundle.entry(MazeReferenceFiles.SOLUTION);
                    check(puzzle!=null&&puzzle.role==ExportFileRole.MAZE_PUZZLE_REFERENCE&&solution!=null&&solution.role==ExportFileRole.MAZE_SOLUTION_REFERENCE,
                        tag+": puzzle and solution references present with reference roles");
                    List<ExportManifest.Entry> sheets=ready.bundle.physicalSheets();
                    boolean noRef=true;for(ExportManifest.Entry e:sheets)noRef&=!e.name.startsWith("REFERENCE-");
                    check(noRef&&sheets.size()==stage.cut.layers.size(),tag+": "+sheets.size()+" physical sheet(s), no reference among them");
                    SharedExportFiles.CutShare share;
                    try(InputStream in=new FileInputStream(ready.zip().verifiedFile())){share=SharedExportFiles.extractCutShare(in,new File(tmp,"share"));}
                    boolean shareClean=share.sheets.size()==sheets.size();
                    for(File f:share.sheets)shareClean&=!f.getName().startsWith("REFERENCE-")&&!f.getName().contains("puzzle")&&!f.getName().contains("solution");
                    check(shareClean,tag+": sharing from the ZIP offers only physical sheets");
                    V3ExportBundleTest.FakeDestination dest=new V3ExportBundleTest.FakeDestination(new File(tmp,"dl-"+style+"-"+device));
                    MultiFilePublisher.Outcome o=MultiFilePublisher.publish(ready.bundle,sheets,dest);
                    String[] saved=dest.root.list();
                    check(o.complete()&&saved!=null&&saved.length==sheets.size(),tag+": direct save writes "+sheets.size()+" file(s), no references");
                }finally{ready.close();}
            }
        }
    }
}
