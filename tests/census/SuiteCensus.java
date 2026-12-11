package com.halftonestudio;

import java.io.File;
import java.nio.file.Files;
import java.util.*;

/**
 * 586 host census: suite styles through the production export path (VinylStyleSuite.generate →
 * SuiteCutStage → source inspection → SuiteExportWriter → sealed bundle), the physical sheets
 * written to <outDir>/<styleId>-<name>/ for SheetFindings. Same configuration as the 572 export
 * matrix (app defaults: 0.254 mm cut, 0.5 mm bridge, circle marks), but at the app's final-render
 * photo resolution (the matrix uses 160 px for speed).
 *
 * Usage: SuiteCensus <photosDir> <photo> <widthIn> <colors> <outDir> <styleId>[,<styleId>...]|all
 */
public final class SuiteCensus {
    /** StudioActivity.specialtyPrepared: final renders use the photo at up to 850 px (draft 480). */
    static final int MAX_SIDE=Integer.getInteger("census.maxSide",850);
    public static void main(String[] a) throws Exception {
        // StudioActivity.onCreate installs the JTS vector backend; without it the export repair takes
        // the raster-only paths and the census would not match the device.
        VectorBooleanEngine.install(new JtsVectorBooleanBackend());
        File photos=new File(a[0]);String photo=a[1];float widthMm=Float.parseFloat(a[2])*25.4f;int colors=Integer.parseInt(a[3]);
        File out=new File(a[4]);out.mkdirs();
        List<Integer> styles=new ArrayList<>();
        if(a[5].equals("all")){for(int s=0;s<VinylStyleSuite.NAMES.length;s++)if(!VinylStyleSuite.isRetiredStyleId(s)&&NewStyleVariantPolicy.selectable(s))styles.add(s);}
        else for(String s:a[5].split(","))styles.add(Integer.parseInt(s.trim()));
        ExportQualificationMatrix.tmp=Files.createTempDirectory("vs586-census").toFile();
        final float MIN=ExportQualificationMatrix.MIN_CUT,BRIDGE=Float.parseFloat(System.getProperty("census.bridge",String.valueOf(ExportQualificationMatrix.BRIDGE)));
        try{
            for(int style:styles){
                long t0=System.currentTimeMillis();
                String name=VinylStyleSuite.NAMES[style];
                int[] d=new int[2];int[] px=MazeRender.load(new File(photos,photo),MAX_SIDE,d);
                VinylStyleSuite.Config cfg=new VinylStyleSuite.Config();
                int[] sd=new int[2];int[] sample=MazeRender.load(new File(photos,photo),96,sd);
                AutoPhotoTuner.Stats stats=AutoPhotoTuner.analyze(sample,sd[0],sd[1],null,false);
                // StudioActivity first selection: PhotoStyleDefaults.forNewStyle(id, 96 px stats, cut minimum, artwork width).
                PhotoStyleDefaults.Initial init=PhotoStyleDefaults.forNewStyle(style,stats,MIN,widthMm);
                cfg.style=style;cfg.widthMm=widthMm;cfg.detail=Integer.getInteger("census.detail",init.detail);cfg.minimumMm=MIN;cfg.draft=false;
                cfg.weightMm=init.weightMm;cfg.leadMm=init.leadMm;
                // 587: StudioActivity.activateNewStyle loads the Confetti/Chainmail family's spacing and
                // organic memory (TRIO_SPACING_DEFAULTS / TRIO_ORGANIC_DEFAULTS, private there; mirrored
                // here). Chainmail uses 0.45 mm, not the Config default 0.40, which moves its lattice.
                if(style>=VinylStyleSuite.CONFETTI&&style<=VinylStyleSuite.CONFETTI_FALLEN){
                    cfg.trioSpacingMm=new float[]{.35f,.45f,.40f,.35f,.35f,.35f,.35f,.35f}[style-VinylStyleSuite.CONFETTI];
                    cfg.trioOrganic=new int[]{70,50,45,65,65,70,60,85}[style-VinylStyleSuite.CONFETTI];}cfg.variant=VinylStyleSuite.isMaze(style)?1:0;
                cfg.gapMm=VinylStyleSuite.generationGapMm(BRIDGE,MIN);
                cfg.colorCount=Math.max(style==VinylStyleSuite.GLASS?3:2,Math.min(NewStyleColorSlots.maximumSelectable(style),colors));
                cfg.palette=NewStyleColorSlots.fixedPalette(style,cfg.variant,cfg.colorCount,
                    new int[]{0xfff2dfb8,0xff161616,0xffc0392b,0xff2e86c1,0xff27ae60,0xfff1c40f,0xff8e44ad,0xffe67e22,0xff7f8c8d});
                // 587: -Dcensus.palette=RRGGBB,... reproduces a device export's layer colours exactly
                // (its layer-manifest.csv), so host and tablet sheets can be compared one to one.
                String pal=System.getProperty("census.palette");
                if(pal!=null){String[] hx=pal.split(",");cfg.palette=new int[hx.length];
                    for(int i=0;i<hx.length;i++)cfg.palette[i]=0xff000000|Integer.parseInt(hx[i].trim().replace("#",""),16);cfg.colorCount=hx.length;}
                // 587: StudioActivity's final render masks the source with the editor's no-cut inset
                // (VinylEngine.Settings default 5 mm; 0 for mazes) at pixel centres. Without it the host
                // clipped at the artboard while the tablet clips at the inset rectangle (5.08..198.12 mm
                // at 8 in). -Dcensus.margin=-1 restores the old unmasked census.
                float margin=Float.parseFloat(System.getProperty("census.margin","5"));
                if(margin>=0){float m=VinylStyleSuite.isMaze(style)?0f:margin,hm=widthMm*d[1]/(float)d[0];
                    cfg.allowed=new boolean[d[0]*d[1]];
                    for(int y=0;y<d[1];y++)for(int x=0;x<d[0];x++){int i=y*d[0]+x;float mx=(x+.5f)*widthMm/d[0],my=(y+.5f)*hm/d[1];
                        cfg.allowed[i]=(px[i]>>>24)>=128&&mx>=m&&my>=m&&mx<=widthMm-m&&my<=hm-m;}}
                StyleKit.Result r=VinylStyleSuite.generate(px,d[0],d[1],cfg);
                long tRender=System.currentTimeMillis()-t0;
                SuiteCutStage stage=SuiteCutStage.prepare(r,style,MIN,BRIDGE);
                long tCut=System.currentTimeMillis()-t0-tRender;
                float minGap=StyleCutGeometryPreflight.exportGapMm(BRIDGE,MIN);
                List<StyleCutGeometryPreflight.Warning> warnings=StyleCutGeometryPreflight.inspect(stage.cut,Math.max(.2f,MIN),minGap,500);
                CutSafetyReviewPolicy.Decision review=CutSafetyReviewPolicy.assess(warnings,500);
                SuiteExportWriter.Params p=new SuiteExportWriter.Params();
                p.style=style;p.device=OutputDeviceProfile.CRICUT;p.mat=CricutMatPreflight.MAT_12X12;p.minCut=MIN;p.minGap=minGap;
                p.acknowledged=true;p.sourceFindings=review.requiresConfirmation();
                p.marks=true;p.markStyle=RegistrationMarks.CIRCLE;p.markSize=ExportQualificationMatrix.MARK_MM;p.clearance=ExportQualificationMatrix.CLEAR_MM;p.circleCrop=false;
                p.mazeMountingColor=0xfffaf9f5;p.cut=stage.cut;p.cutStage=stage;p.geometryWarnings=warnings;
                File dir=new File(out,String.format(Locale.US,"%02d-%s",style,name.replaceAll("[^A-Za-z0-9]+","_")));dir.mkdirs();
                String verdict;
                try(PreparedExport ready=ExportQualificationMatrix.writeSuite(p)){
                    verdict=ready.qualified()?"QUALIFIED":"INSPECTION";
                    for(ExportManifest.Entry e:ready.bundle.physicalSheets())
                        Files.copy(ready.bundle.file(e).toPath(),new File(dir,e.name).toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                    String csv=ready.bundle.text("cut-sheet-safety.csv");
                    if(csv!=null)Files.write(new File(dir,"cut-sheet-safety.csv").toPath(),csv.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                }catch(Throwable t){verdict="ERROR "+t.getClass().getSimpleName()+": "+t.getMessage();}
                // 587: source findings in the tablet's cut-safety-review.csv format (1-based layer, artwork mm).
                StringBuilder rev=new StringBuilder("physical_layer,x_mm,y_mm,warning\n");
                for(StyleCutGeometryPreflight.Warning wv:warnings)rev.append(String.format(Locale.US,"%d,%.4f,%.4f,%s%n",wv.layer+1,wv.midXMm,wv.midYMm,wv.reason.replace(',',';')));
                Files.write(new File(dir,"cut-safety-review.csv").toPath(),rev.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
                int loops=0;for(StyleKit.Layer l:stage.cut.layers)loops+=l.loops.size();
                System.out.printf(Locale.US,"%-30s %-11s detail=%d source=%d loops=%d render=%dms cut=%dms total=%dms%n",style+" "+name,verdict,cfg.detail,warnings.size(),loops,tRender,tCut,System.currentTimeMillis()-t0);
            }
        }finally{VerifiedExportBundle.deleteTree(ExportQualificationMatrix.tmp);}
    }
}
