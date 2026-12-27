package com.halftonestudio;

import java.io.*;
import java.nio.file.Files;
import java.util.*;

/**
 * Build 572 export qualification matrix. Every selectable style in the live registry is taken
 * through the SAME preparation and publication code the app runs:
 *   render (VinylStyleSuite.generate) → cut preparation (SuiteCutStage) → source inspection
 *   (StyleCutGeometryPreflight + CutSafetyReviewPolicy, acknowledged like "Export with warning")
 *   → SuiteExportWriter (registration frame, physical sheets, serialization, final validation)
 *   → sealed VerifiedExportBundle → cut ZIP (StagedCutZip.from + verify) → ZIP read-back share
 *   → direct multi-file publication with SHA-256 read-back → share copies → Cricut plan.
 * Standard halftone/line, tessellation, layered-cell and multilayer-stencil families are assembled
 * with the V3ExportSheetContractTest fixtures and published through the same bundle path.
 *
 * Outcome per row: QUALIFIED (cut-qualified, every destination verified), INSPECTION (exported for
 * review only; direct/Cricut destinations correctly refuse), RESTRICTED (explicit user-facing
 * refusal with a known cause, e.g. mat size), FAIL (unexpected failure or contract violation;
 * the stage is recorded). The gate fails on any FAIL, and requires every maze style QUALIFIED
 * for SVG and DXF.
 *
 * Usage: ExportQualificationMatrix <photosDir> <out.tsv> [gate|full]
 */
public final class ExportQualificationMatrix {
    static final float MIN_CUT=.254f, BRIDGE=.5f, MARK_MM=2.5f, CLEAR_MM=1f; // app defaults (VinylEngine.Settings)
    static final int[] DEVICES={OutputDeviceProfile.CRICUT,OutputDeviceProfile.SILHOUETTE_BASIC,OutputDeviceProfile.GENERIC_SVG};
    static File tmp;static PrintWriter tsv;
    static int rows, qualified, inspection, restricted, blocked, failed;
    static final List<String> failures=new ArrayList<>();
    static final Map<String,String> mazeOutcome=new TreeMap<>();

    static final class Case {
        final String id;final float widthMm;final int mask;final boolean marks,landscape;final int colors,detail;final String photo;
        Case(String id,float widthMm,boolean marks,int mask,boolean landscape,int colors,int detail,String photo){
            this.id=id;this.widthMm=widthMm;this.marks=marks;this.mask=mask;this.landscape=landscape;this.colors=colors;this.detail=detail;this.photo=photo;}
    }
    /** 0 none, 1 circle crop, 2 irregular Snip, 3 transparent subject, 4 internal hole, 5 disconnected. */
    static final String[] MASKS={"full","circle","snip","transparent","hole","disconnected"};
    static boolean[] mask(int kind,int w,int h){
        if(kind==0)return null;
        boolean[] m=new boolean[w*h];
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){
            double nx=(x+.5)/w*2-1,ny=(y+.5)/h*2-1;boolean in;
            switch(kind){
                case 1:in=nx*nx+ny*ny<=.92;break;
                case 2:in=ny>-.8&&ny<.85&&nx>-.75+.25*Math.sin(ny*4)&&nx<.7-.2*Math.abs(ny)&&!(nx>.2&&ny<-.3);break;
                case 3:in=(nx*nx)/.5+(ny+.1)*(ny+.1)/.7<=1||(nx*nx+(ny-.75)*(ny-.75)<.12);break;
                case 4:{double r=nx*nx+ny*ny;in=r<=.85&&r>=.12;break;}
                default:in=(nx+.45)*(nx+.45)+ny*ny<.18||(nx-.45)*(nx-.45)+ny*ny<.18;break;
            }
            m[y*w+x]=in;
        }
        return m;
    }

    static final Map<String,int[]> photos=new HashMap<>();
    static int[] photo(File dir,String name,boolean landscape,int[] dims) throws Exception {
        String key=name+landscape;
        if(!photos.containsKey(key)){
            int[] d=new int[2];int[] px=MazeRender.load(new File(dir,name),160,d);
            if(landscape&&d[1]>d[0]||!landscape&&d[0]>d[1]){ // rotate to the requested orientation
                int[] r=new int[px.length];for(int y=0;y<d[1];y++)for(int x=0;x<d[0];x++)r[x*d[1]+(d[1]-1-y)]=px[y*d[0]+x];
                px=r;int t=d[0];d[0]=d[1];d[1]=t;
            }
            photos.put(key,px);photos.put(key+"#",d);
        }
        int[] d=photos.get(key+"#");dims[0]=d[0];dims[1]=d[1];return photos.get(key);
    }

    public static void main(String[] a) throws Exception {
        File photosDir=new File(a[0]);boolean full=a.length>2&&a[2].equals("full");
        tmp=Files.createTempDirectory("vs572-matrix").toFile();
        tsv=new PrintWriter(new FileWriter(a[1]));
        tsv.println("family\tstyle_id\tstyle\tcase\tdevice\toutcome\tstage\tsheets\tcombined\tmat\tdetail");
        long t0=System.currentTimeMillis();
        try{
            List<Case> cases=new ArrayList<>();
            cases.add(new Case("4in-marks-portrait",101.6f,true,0,false,4,55,"astronaut.png"));
            List<Case> mazeCases=new ArrayList<>(cases);
            for(float in:new float[]{2,6,11})mazeCases.add(new Case(((int)in)+"in-marks",in*25.4f,true,0,false,2,55,"astronaut.png"));
            if(full){
                cases.add(new Case("2in-nomarks-landscape",50.8f,false,0,true,2,55,"horse.png"));
                cases.add(new Case("6in-marks-circle",152.4f,true,1,false,3,55,"chelsea.png"));
                cases.add(new Case("8in-marks-snip-highdetail",203.2f,true,2,false,6,85,"coffee.png"));
                cases.add(new Case("6in-nomarks-transparent",152.4f,false,3,false,4,55,"rocket.jpg"));
                cases.add(new Case("4in-marks-hole",101.6f,true,4,true,3,55,"camera.png"));
                cases.add(new Case("4in-marks-disconnected",101.6f,true,5,false,2,55,"moon.png"));
                cases.add(new Case("11in-marks-portrait",279.4f,true,0,false,4,55,"astronaut.png"));
                mazeCases.add(new Case("8in-marks-circle",203.2f,true,1,false,2,55,"chelsea.png"));
                mazeCases.add(new Case("4in-nomarks-snip",101.6f,false,2,true,2,55,"horse.png"));
                mazeCases.add(new Case("6in-marks-transparent",152.4f,true,3,false,2,55,"rocket.jpg"));
            }
            for(int style=0;style<VinylStyleSuite.NAMES.length;style++){
                if(VinylStyleSuite.isRetiredStyleId(style)||!NewStyleVariantPolicy.selectable(style))continue;
                for(Case c:VinylStyleSuite.isMaze(style)?mazeCases:cases)suiteCase(photosDir,style,c);
            }
            otherFamilies(full);
            mat11Cases();
        }finally{
            tsv.close();VerifiedExportBundle.deleteTree(tmp);
        }
        System.out.printf(Locale.US,"Export qualification: %d rows · QUALIFIED %d · INSPECTION %d · RESTRICTED %d · BLOCKED %d · FAIL %d · %.0f s%n",
            rows,qualified,inspection,restricted,blocked,failed,(System.currentTimeMillis()-t0)/1000.0);
        int mazeOk=0;for(String v:mazeOutcome.values())if(v.equals("QUALIFIED"))mazeOk++;
        System.out.println("Maze styles QUALIFIED (SVG+DXF, standard case): "+mazeOk+" of "+mazeOutcome.size());
        boolean mazesOk=mazeOutcome.size()==16&&mazeOk==16;
        if(!mazesOk)failures.add("not every maze style qualified for SVG and DXF: "+mazeOutcome);
        if(!failures.isEmpty()){for(String f:failures)System.out.println("FAIL "+f);System.exit(1);}
        System.out.println("PASS 572 export qualification matrix");
    }

    static String deviceName(int d){return d==OutputDeviceProfile.CRICUT?"cricut-svg":d==OutputDeviceProfile.SILHOUETTE_BASIC?"silhouette-dxf":"generic-svg";}

    static void suiteCase(File photosDir,int style,Case c){
        String name=VinylStyleSuite.NAMES[style];
        int[] d=new int[2];StyleKit.Result r;SuiteCutStage stage;
        try{
            int[] px=photo(photosDir,c.photo,c.landscape,d);
            VinylStyleSuite.Config cfg=new VinylStyleSuite.Config();
            cfg.style=style;cfg.widthMm=c.widthMm;cfg.detail=c.detail;cfg.minimumMm=MIN_CUT;cfg.draft=false;cfg.weightMm=.8f;cfg.variant=VinylStyleSuite.isMaze(style)?1:0;
            cfg.gapMm=VinylStyleSuite.generationGapMm(BRIDGE,MIN_CUT);
            // Exactly as StudioActivity builds the suite config (single-ink styles still pass 2).
            cfg.colorCount=Math.max(style==VinylStyleSuite.GLASS?3:2,Math.min(NewStyleColorSlots.maximumSelectable(style),c.colors));
            cfg.palette=NewStyleColorSlots.fixedPalette(style,cfg.variant,cfg.colorCount,
                new int[]{0xfff2dfb8,0xff161616,0xffc0392b,0xff2e86c1,0xff27ae60,0xfff1c40f,0xff8e44ad,0xffe67e22,0xff7f8c8d});
            cfg.allowed=mask(c.mask,d[0],d[1]);
            r=VinylStyleSuite.generate(px,d[0],d[1],cfg);
            if(r==null||r.layers.isEmpty())throw new IllegalStateException("no layers");
        }catch(Throwable e){for(int dev:DEVICES)row("suite",style,name,c.id,dev,"FAIL","render",0,"-","-",e);return;}
        try{stage=SuiteCutStage.prepare(r,style,MIN_CUT,BRIDGE);}
        catch(Throwable e){for(int dev:DEVICES)row("suite",style,name,c.id,dev,"FAIL","cut-preparation",0,"-","-",e);return;}
        float minGap=StyleCutGeometryPreflight.exportGapMm(BRIDGE,MIN_CUT);
        List<StyleCutGeometryPreflight.Warning> warnings;CutSafetyReviewPolicy.Decision review;
        try{
            if(VinylStyleSuite.isMaze(style))PortraitMazeSuiteAdapter.verify(stage.cut,style,MIN_CUT,minGap);
            warnings=StyleCutGeometryPreflight.inspect(stage.cut,Math.max(.2f,MIN_CUT),minGap,500);
            review=CutSafetyReviewPolicy.assess(warnings,500);
        }catch(Throwable e){
            // Fail-closed refusal of engine geometry (e.g. a self-intersecting contour): the export is
            // correctly blocked with a specific message; recorded as an engine defect, not a pipeline failure.
            String o=String.valueOf(e.getMessage()).contains("Self-intersecting")?"BLOCKED":"FAIL";
            for(int dev:DEVICES)row("suite",style,name,c.id,dev,o,"source-inspection",0,"-","-",e);return;}
        for(int dev:DEVICES){
            SuiteExportWriter.Params p=new SuiteExportWriter.Params();
            p.style=style;p.device=dev;p.mat=CricutMatPreflight.MAT_12X12;p.minCut=MIN_CUT;p.minGap=minGap;
            p.acknowledged=review.requiresConfirmation();p.sourceFindings=review.requiresConfirmation();
            p.marks=c.marks;p.markStyle=RegistrationMarks.CIRCLE;p.markSize=MARK_MM;p.clearance=CLEAR_MM;p.circleCrop=c.mask==1;
            p.mazeMountingColor=0xfffaf9f5;p.cut=stage.cut;p.cutStage=stage;p.geometryWarnings=warnings;
            String exp="suite";
            try{
                PreparedExport ready=writeSuite(p);
                if(ready==null){row(exp,style,name,c.id,dev,"FAIL","bundle",0,"-","-",new IllegalStateException("no export"));continue;}
                try{qualifyBundle(exp,style,name,c.id,dev,ready,c.marks?NewStyleExport.frame(stage.cut,MARK_MM,CLEAR_MM,null,c.mask==1):null,
                    stage.cut.widthMm,c.marks);}
                finally{ready.close();}
            }catch(FinalCutReviewRequired review2){
                // The app offers an inspection-only ZIP after review.
                p.acknowledged=true;
                try{PreparedExport insp=writeSuite(p);
                    try{qualifyBundle(exp,style,name,c.id,dev,insp,null,stage.cut.widthMm,c.marks);}finally{insp.close();}}
                catch(Throwable e){row(exp,style,name,c.id,dev,"FAIL","final-validation",0,"-","-",e);}
            }catch(Throwable e){
                String m=String.valueOf(e.getMessage());
                // 585 (B5): every cutter refuses a sheet over the 11 x 11 in maximum ("Maximum cut sheet").
                if(m.contains("Selected Cricut mat")||m.contains("Cricut mat limit")||m.startsWith("Maximum cut sheet"))row(exp,style,name,c.id,dev,"RESTRICTED","mat-preflight",0,"-",CricutMatPreflight.MAT_12X12,e);
                else if(m.contains("5000-contour")||m.contains("Too many paths in layer"))row(exp,style,name,c.id,dev,"RESTRICTED","complexity",0,"-","-",e);
                else row(exp,style,name,c.id,dev,"FAIL",stageOf(e),0,"-","-",e);
            }
        }
    }
    static String stageOf(Throwable e){
        String m=String.valueOf(e.getMessage());
        if(m.contains("registration")||m.contains("Registration"))return "registration";
        if(m.contains("Cut sheet rejected")||m.contains("SVG")||m.contains("artboard"))return "serialization/final-validation";
        return "final-validation";
    }
    static PreparedExport writeSuite(SuiteExportWriter.Params p) throws IOException {
        VerifiedExportBundle.Builder b=VerifiedExportBundle.builder(new File(tmp,"cache"));
        try{
            SuiteExportWriter.write(b,p);
            return PreparedExport.seal(b,true,new File(tmp,"cache"));
        }catch(IOException|RuntimeException e){b.close();throw e;}
    }

    /** Every destination of one prepared export, plus the physical-sheet contract. */
    static void qualifyBundle(String family,int style,String name,String caseId,int device,PreparedExport ready,
                              SheetFrame frame,float artWidthMm,boolean marks) throws Exception {
        String stage="zip";
        try{
            VerifiedExportBundle bundle=ready.bundle;
            List<ExportManifest.Entry> sheets=bundle.physicalSheets();
            StagedCutZip zip=ready.stageZip(new File(tmp,"cache"));
            stage="roles";
            for(ExportManifest.Entry e:bundle.entries()){
                if(e.name.startsWith("REFERENCE-")&&e.role.cutting())throw new AssertionError("reference classified as cutting: "+e.name);
                if(e.role.cutting()&&e.bytes==0)throw new AssertionError("empty cutting file "+e.name);
            }
            if(VinylStyleSuite.isMaze(style)&&(bundle.entry(MazeReferenceFiles.PUZZLE)==null||bundle.entry(MazeReferenceFiles.SOLUTION)==null))
                throw new AssertionError("maze references missing");
            Set<String> hashes=new HashSet<>(),names=new HashSet<>();
            for(ExportManifest.Entry e:sheets){
                if(!hashes.add(e.sha256))throw new AssertionError("duplicate cutting sheet "+e.name);
                if(!names.add(VerifiedExportBundle.publishedName(e).toLowerCase(Locale.ROOT)))throw new AssertionError("duplicate published name "+e.name);
                String ext=VerifiedExportBundle.extension(e.name);
                if(!ext.equals(device==OutputDeviceProfile.SILHOUETTE_BASIC?"dxf":"svg"))throw new AssertionError("wrong extension "+e.name);
            }
            stage="zip-readback";
            SharedExportFiles.CutShare share;
            try(InputStream in=new FileInputStream(zip.verifiedFile())){share=SharedExportFiles.extractCutShare(in,new File(tmp,"share"));}
            if(share.sheets.size()!=sheets.size())throw new AssertionError("ZIP share has "+share.sheets.size()+" sheets, bundle "+sheets.size());
            for(int i=0;i<sheets.size();i++){
                ExportManifest.Entry e=sheets.get(i);File f=null;
                for(File s:share.sheets)if(s.getName().equals(e.name))f=s;
                if(f==null||!Arrays.equals(Files.readAllBytes(f.toPath()),Files.readAllBytes(bundle.file(e).toPath())))
                    throw new AssertionError("ZIP sheet differs from bundle: "+e.name);
            }
            stage="sheet-contract";
            if(device!=OutputDeviceProfile.SILHOUETTE_BASIC){
                double w0=-1,h0=-1;List<double[]> refMarks=null;
                for(ExportManifest.Entry e:sheets){
                    String svg=new String(Files.readAllBytes(bundle.file(e).toPath()),java.nio.charset.StandardCharsets.UTF_8);
                    SvgDxfR13Exporter.SafetyGeometry g=SvgDxfR13Exporter.safetyGeometry(svg);
                    if(w0<0){w0=g.widthMm;h0=g.heightMm;}
                    else if(Math.abs(g.widthMm-w0)>.05||Math.abs(g.heightMm-h0)>.05)throw new AssertionError("artboard differs: "+e.name);
                    if(frame!=null&&Math.abs(g.widthMm-frame.boardWidthMm())>.05)throw new AssertionError(String.format(Locale.US,
                        "physical width %.2f mm, frame %.2f mm: %s",g.widthMm,frame.boardWidthMm(),e.name));
                    if(frame==null&&!marks&&e.name.startsWith("L")&&Math.abs(g.widthMm-artWidthMm)>.05)
                        throw new AssertionError(String.format(Locale.US,"unmarked width %.2f mm ≠ artwork %.2f mm",g.widthMm,artWidthMm));
                    String hex=String.format(Locale.US,"#%06X",e.rgb&0xffffff);
                    if(!svg.toUpperCase(Locale.ROOT).contains(hex))throw new AssertionError("sheet does not carry its color "+hex+": "+e.name);
                    if(marks&&frame!=null){
                        List<double[]> m=new ArrayList<>();
                        for(double[] cc:g.circles)if(Math.abs(cc[2]-MARK_MM/2)<.002)m.add(new double[]{cc[0],g.heightMm-cc[1]});
                        m.sort((x,y)->x[1]!=y[1]?Double.compare(x[1],y[1]):Double.compare(x[0],y[0]));
                        if(m.size()<4)throw new AssertionError("sheet has "+m.size()+" registration marks: "+e.name);
                        if(refMarks==null)refMarks=m;
                        else for(int k=0;k<4;k++)if(Math.hypot(m.get(k)[0]-refMarks.get(k)[0],m.get(k)[1]-refMarks.get(k)[1])>.01)
                            throw new AssertionError("registration mark "+k+" moved on "+e.name);
                        float[][] expected=frame.marks();float pad=frame.paddingMm;
                        List<double[]> want=new ArrayList<>();for(float[] q:expected)want.add(new double[]{q[0]+pad,q[1]+pad});
                        want.sort((x,y)->x[1]!=y[1]?Double.compare(x[1],y[1]):Double.compare(x[0],y[0]));
                        for(int k=0;k<4;k++)if(Math.hypot(m.get(k)[0]-want.get(k)[0],m.get(k)[1]-want.get(k)[1])>.01)
                            throw new AssertionError("registration mark "+k+" not at the preview position on "+e.name);
                    }
                }
            }
            stage="direct-save";
            File out=new File(tmp,"dl/"+style+"-"+caseId+"-"+device+"-"+System.nanoTime());
            V3ExportBundleTest.FakeDestination dest=new V3ExportBundleTest.FakeDestination(out);
            if(ready.qualified()){
                MultiFilePublisher.Outcome o=MultiFilePublisher.publish(bundle,sheets,dest);
                if(!o.complete())throw new AssertionError("direct save incomplete: "+o.message("file"));
                String[] saved=out.list();
                if(saved==null||saved.length!=sheets.size())throw new AssertionError("saved "+(saved==null?0:saved.length)+" files for "+sheets.size()+" sheets");
                for(String s:saved)if(!s.matches("L\\d{2}-[A-Za-z]+-[0-9A-F]{6}(-pen)?\\.(svg|dxf)"))throw new AssertionError("unexpected saved name "+s);
                stage="share";
                List<File> copies=SharedExportFiles.shareBundleFiles(bundle,sheets,new File(tmp,"share"));
                if(copies.size()!=sheets.size())throw new AssertionError("share copies");
            }
            String combined="-";
            if(device==OutputDeviceProfile.CRICUT){
                stage="cricut-handoff";
                if(ready.qualified()){
                    CricutHandoff.Plan plan=CricutHandoff.plan(bundle,bundle.text(CombinedLayerSvg.SKIPPED_NOTE));
                    if(plan.singleUpload){
                        ExportManifest.Entry c=bundle.combined();
                        String svg=new String(Files.readAllBytes(bundle.file(c).toPath()),java.nio.charset.StandardCharsets.UTF_8);
                        CutSvgCompatibility.verify(svg,OutputDeviceProfile.CRICUT);
                        SvgDxfR13Exporter.SafetyGeometry g=SvgDxfR13Exporter.safetyGeometry(svg);
                        SvgDxfR13Exporter.SafetyGeometry first=SvgDxfR13Exporter.safetyGeometry(new String(Files.readAllBytes(bundle.file(sheets.get(0)).toPath()),java.nio.charset.StandardCharsets.UTF_8));
                        if(Math.abs(g.widthMm-first.widthMm)>.05||Math.abs(g.heightMm-first.heightMm)>.05)throw new AssertionError("combined artboard differs");
                        int groups=svg.split("<g id=\"",-1).length-1;
                        if(groups<sheets.size())throw new AssertionError("combined SVG has "+groups+" groups for "+sheets.size()+" layers");
                        if(plan.files.size()!=1)throw new AssertionError("combined plan carries extra files");
                        combined="single-upload";
                    }else{
                        if(plan.files.size()!=sheets.size())throw new AssertionError("separate plan size");
                        combined=sheets.size()==1?"one-sheet":"separate("+String.valueOf(plan.singleUnavailable).replace('\t',' ')+")";
                    }
                }else{
                    try{CricutHandoff.plan(bundle,null);throw new AssertionError("inspection-only bundle accepted for Cricut");}
                    catch(IllegalStateException refused){combined="refused(inspection-only)";}
                }
            }
            String mat=device==OutputDeviceProfile.CRICUT?String.valueOf(bundle.text(CricutMatPreflight.NOTE_FILE)).split("\n")[0]:"-";
            row(family,style,name,caseId,device,ready.qualified()?"QUALIFIED":"INSPECTION","complete",sheets.size(),combined,mat,null);
        }catch(Throwable e){row(family,style,name,caseId,device,"FAIL",stage,0,"-","-",e);}
    }

    static void row(String family,int style,String name,String caseId,int device,String outcome,String stage,int sheets,String combined,String mat,Throwable e){
        rows++;
        switch(outcome){case "QUALIFIED":qualified++;break;case "INSPECTION":inspection++;break;case "RESTRICTED":restricted++;break;case "BLOCKED":blocked++;break;default:failed++;}
        // A geometry defect is not a deliberate size refusal: the gate names and refuses it.
        if(outcome.equals("BLOCKED"))failures.add("blocked by geometry: "+family+" "+name+" ["+caseId+"] "+deviceName(device));
        String detail=e==null?"":(e.getClass().getSimpleName()+": "+String.valueOf(e.getMessage())).replace('\t',' ').replace('\n',' ');
        if(detail.length()>300)detail=detail.substring(0,300);
        tsv.println(family+"\t"+style+"\t"+name+"\t"+caseId+"\t"+deviceName(device)+"\t"+outcome+"\t"+stage+"\t"+sheets+"\t"+combined+"\t"+mat+"\t"+detail);
        tsv.flush();
        System.out.println(outcome+" "+family+" "+style+" "+name+" ["+caseId+"] "+deviceName(device)+(outcome.equals("QUALIFIED")?"":" @"+stage+" "+detail));
        if(outcome.equals("FAIL"))failures.add(family+" "+name+" ["+caseId+"] "+deviceName(device)+" @"+stage+": "+detail);
        if(VinylStyleSuite.isMaze(style)&&family.equals("suite")&&caseId.equals("4in-marks-portrait")&&device!=OutputDeviceProfile.GENERIC_SVG)
            mazeOutcome.put(name+"/"+deviceName(device),outcome);
    }

    /** Standard, tessellation, layered-cell and stencil families, assembled as StudioActivity does. */
    static void otherFamilies(boolean full) throws Exception {
        float[] sizes=full?new float[]{76.2f,152.4f,266.7f}:new float[]{101.6f};
        for(float size:sizes)for(boolean circle:full?new boolean[]{false,true}:new boolean[]{false}){
            String caseId=String.format(Locale.US,"%.1fin%s",size/25.4,circle?"-circle":"");
            for(String fam:new String[]{"standard","standard+base","tessellation","cells","stencil"}){
                V3ExportSheetContractTest.Export e;
                try{
                    e=fam.equals("standard")?V3ExportSheetContractTest.standard(size,circle,false):
                      fam.equals("standard+base")?V3ExportSheetContractTest.standard(size,circle,true):
                      fam.equals("tessellation")?V3ExportSheetContractTest.tessellation(size,circle,false):
                      fam.equals("cells")?V3ExportSheetContractTest.cells(size,circle):V3ExportSheetContractTest.stencil(size,circle);
                }catch(Throwable t){for(int dev:DEVICES)row(fam,-1,fam,caseId,dev,"FAIL","render",0,"-","-",t);continue;}
                for(int dev:DEVICES){
                    VerifiedExportBundle.Builder b=VerifiedExportBundle.builder(new File(tmp,"cache"));
                    try{
                        CutSheetZipWriter cuts=new CutSheetZipWriter(b,dev,MIN_CUT,StyleCutGeometryPreflight.exportGapMm(BRIDGE,MIN_CUT),true).selectMat(CricutMatPreflight.MAT_12X12);
                        for(Map.Entry<String,String> s:e.sheets.entrySet())cuts.put(s.getKey(),s.getValue());
                        b.putText("layer-manifest.csv",ExportFileRole.LAYER_MANIFEST,cuts.manifest("order,file\n"));
                        b.putText("whole-image-preview.jpg",ExportFileRole.PRESENTATION,"jpeg");
                        cuts.finish();
                        PreparedExport ready=PreparedExport.seal(b,true,new File(tmp,"cache"));
                        try{qualifyBundle(fam,-1,fam,caseId,dev,ready,null,e.artW,true);}finally{ready.close();}
                    }catch(Throwable t){
                        b.close();String m=String.valueOf(t.getMessage());
                        if(m.contains("Selected Cricut mat")||m.contains("mat limit")||m.startsWith("Maximum cut sheet"))row(fam,-1,fam,caseId,dev,"RESTRICTED","mat-preflight",0,"-","12x12",t);
                        else row(fam,-1,fam,caseId,dev,"FAIL",stageOf(t),0,"-","-",t);
                    }
                }
            }
        }
    }

    /** Section 11: a marked sheet near the limit needs a mat that matches the COMPLETE registered sheet.
     *  582 P0#3: the 12x12 limit is the user's 11 in, so the near-limit artwork is 10.5 in (it was
     *  11 in against Cricut's 11.5 in): corner marks make 11.13 in (refused), above-and-below 10.97 in. */
    static void mat11Cases(){
        final float art=(float)((CricutMatPreflight.LIMIT_SHORT_IN-.5)*25.4);
        StyleKit.Result r=new StyleKit.Result(art,art);
        StyleKit.Layer l=new StyleKit.Layer("square",0xff000000);l.loops.add(new float[]{10,10,art-10.4f,10,art-10.4f,art-10.4f,10,art-10.4f});r.layers.add(l);
        for(int layout=0;layout<2;layout++){
            float[][] custom=layout==1?RegistrationMarks.aboveBelowPositions(art,art,2.5f,1f):null;
            String id=layout==0?"10.5in-corner-marks-12x12":"10.5in-above-below-marks-12x12";
            VerifiedExportBundle.Builder b=null;
            try{
                b=VerifiedExportBundle.builder(new File(tmp,"cache"));
                CutSheetZipWriter cuts=new CutSheetZipWriter(b,OutputDeviceProfile.CRICUT,MIN_CUT,.5f,false).selectMat(CricutMatPreflight.MAT_12X12);
                cuts.put("L01-square-000000.svg",NewStyleExport.layerSvg(r,0,true,RegistrationMarks.CIRCLE,2.5f,1f,custom,MIN_CUT,false));
                cuts.finish();
                PreparedExport ready=PreparedExport.seal(b,false,new File(tmp,"cache"));
                String note=ready.bundle.text(CricutMatPreflight.NOTE_FILE);ready.close();
                boolean expectFit=layout==1;
                row("mat-contract",-1,"10.5in square",id,OutputDeviceProfile.CRICUT,expectFit?"QUALIFIED":"FAIL",expectFit?"complete":"mat-preflight",1,"-",note.split("\n")[0],
                    expectFit?null:new AssertionError("corner marks at 10.5 in (11.13 in sheet) were accepted for 12x12"));
            }catch(Throwable t){
                if(b!=null)b.close();
                // 10.5 in + corner marks = 11.13 in square: over the 11 in short side of both mats.
                String m=String.valueOf(t.getMessage());
                boolean expected=layout==0&&(m.contains("Selected Cricut mat is 12 × 12")||m.contains("Cricut mat limit"));
                row("mat-contract",-1,"10.5in square",id,OutputDeviceProfile.CRICUT,expected?"RESTRICTED":"FAIL","mat-preflight",0,"-","12x12",t);
                // 585 (B5): the headline names the 11 x 11 in maximum cut sheet (it said "larger mat").
                if(expected&&!ExportFailureText.headline(ExportFailureText.Stage.VALIDATE,t).contains("11 × 11 in maximum cut sheet"))
                    failures.add("mat refusal headline is not specific");
            }
        }
    }
}
