package com.halftonestudio;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;
import java.util.zip.*;

/**
 * Build 572 export architecture, exercised through the production classes:
 *  - explicit file roles (no extension inference for new exports), maze references never sheets;
 *  - one sealed, disk-backed bundle → ZIP / direct files / share copies with identical bytes;
 *  - the fail-closed ZIP verifier (traversal, nested, duplicates, unlisted/missing members,
 *    manifest hash/size, CRC, empty cut files, manifest position, mixed formats by role);
 *  - legacy archives: presentation SVG + DXF sheets stay valid, previews are not sheets;
 *  - multi-file publication: low space, null streams, failed/zero/truncated read-back,
 *    mid-write provider failure, partial results, cancellation, no overwrite;
 *  - Cricut plan (single upload xor separate sheets, shared colors, inspection-only, DXF);
 *  - specific failure text and path-free diagnostics.
 */
public final class V3ExportBundleTest {
    static int failures, checks;
    static void check(boolean ok,String m){checks++;if(!ok){failures++;System.out.println("FAIL "+m);}else System.out.println("PASS "+m);}
    static void throwsIo(String m,IoRun r){
        try{r.run();check(false,m+" (no exception)");}
        catch(Exception expected){check(true,m+" -> "+expected.getMessage());}
    }
    interface IoRun{void run() throws Exception;}

    static File tmp;
    static File dir(String name){File d=new File(tmp,name);d.mkdirs();return d;}

    /** A real two-layer artwork: an outer square with a hole and a smaller disconnected square. */
    static StyleKit.Result artwork(int[] colors){
        StyleKit.Result r=new StyleKit.Result(101.6f,76.2f);
        for(int i=0;i<colors.length;i++){
            StyleKit.Layer l=new StyleKit.Layer("layer-"+(i+1),colors[i]);
            float o=8+i*6;
            l.loops.add(new float[]{o,o, 90-o,o, 90-o,66-o, o,66-o});
            l.loops.add(new float[]{o+10,o+10, o+10,o+20, o+20,o+20, o+20,o+10}); // hole (opposite winding)
            l.loops.add(new float[]{93,5, 98,5, 98,10, 93,10});                   // disconnected island
            r.layers.add(l);
        }
        return r;
    }
    static PreparedExport bundle(StyleKit.Result r,int device,boolean marks,boolean stageZip,String mazeRefs) throws IOException {
        VerifiedExportBundle.Builder b=VerifiedExportBundle.builder(dir("cache"));
        CutSheetZipWriter cuts=new CutSheetZipWriter(b,device,.254f,.5f,false).selectMat("12x12");
        for(int i=0;i<r.layers.size();i++){
            String svg=NewStyleExport.layerSvg(r,i,marks,0,6f,3f,null,.254f,false);
            cuts.put(String.format(Locale.US,"L%02d-%s-%06x.svg",i+1,r.layers.get(i).name,r.layers.get(i).color&0xffffff),svg);
        }
        if(mazeRefs!=null){
            b.putText(MazeReferenceFiles.PUZZLE,ExportFileRole.MAZE_PUZZLE_REFERENCE,mazeRefs);
            b.putText(MazeReferenceFiles.SOLUTION,ExportFileRole.MAZE_SOLUTION_REFERENCE,mazeRefs);
        }
        b.putText("layer-manifest.csv",ExportFileRole.LAYER_MANIFEST,"order,file\n");
        cuts.finish();
        return PreparedExport.seal(b,stageZip,dir("cache"));
    }
    static byte[] read(File f) throws IOException {return Files.readAllBytes(f.toPath());}
    static byte[] zipBytes(String[][] members) throws IOException {
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        try(ZipOutputStream z=new ZipOutputStream(out)){
            for(String[] m:members){z.putNextEntry(new ZipEntry(m[0]));z.write(m[1].getBytes(StandardCharsets.UTF_8));z.closeEntry();}
        }
        return out.toByteArray();
    }
    static StagedCutZip stageOf(byte[] bytes) throws IOException {
        StagedCutZip s=new StagedCutZip(dir("cache"));
        try(OutputStream o=s.openStream()){o.write(bytes);}
        return s;
    }

    /** Directory-backed destination with injectable provider faults. */
    static final class FakeDestination implements MultiFilePublisher.Destination {
        final File root;long free=-1;int failCreateAt=-1,failWriteAt=-1,truncateAt=-1,nullOutAt=-1,emptyReadAt=-1,corruptAt=-1;
        int created,committed;final List<File> discarded=new ArrayList<>();
        int cancelReadAt=-1;boolean cancelRequested;
        FakeDestination(File root){this.root=root;root.mkdirs();}
        @Override public String label(){return "Download/VinylStudio/Test/run";}
        @Override public long freeBytes(){return free;}
        @Override public MultiFilePublisher.Target create(String name,String mime) throws IOException {
            int index=created++;
            if(index==failCreateAt)throw new IOException("Provider exception: document creation refused");
            // Never overwrite: like MediaStore, rename on collision.
            File f=new File(root,name);int n=1;
            while(f.exists())f=new File(root,name.replace(".",(" ("+(n++)+").")));
            final File target=f;
            if(!target.createNewFile())throw new IOException("Cannot create "+name);
            return new MultiFilePublisher.Target(){
                @Override public String name(){return target.getName();}
                @Override public OutputStream openOutput() throws IOException {
                    if(index==nullOutAt)return null;
                    FileOutputStream real=new FileOutputStream(target);
                    return new FilterOutputStream(real){
                        long w;
                        @Override public void write(byte[] b,int o,int len) throws IOException {
                            if(index==failWriteAt){out.write(b,o,Math.min(len,100));throw new IOException("No space left on device (ENOSPC)");}
                            if(index==truncateAt){out.write(b,o,Math.min(len,200));w+=len;return;} // provider silently drops bytes
                            out.write(b,o,len);w+=len;
                        }
                    };
                }
                @Override public InputStream openInput() throws IOException {
                    if(index==emptyReadAt)return new ByteArrayInputStream(new byte[0]);
                    if(index==corruptAt){byte[] b=read(target);b[b.length/2]^=1;return new ByteArrayInputStream(b);}
                    if(index==cancelReadAt){
                        return new FilterInputStream(new FileInputStream(target)){
                            @Override public int read(byte[] b,int o,int len)throws IOException{
                                int n=super.read(b,o,len);cancelRequested=true;return n;
                            }
                        };
                    }
                    return new FileInputStream(target);
                }
                @Override public void commit(){committed++;}
                @Override public void discard(){discarded.add(target);target.delete();}
            };
        }
    }

    public static void main(String[] args) throws Exception {
        tmp=Files.createTempDirectory("vs572-bundle").toFile();
        try{run();}finally{VerifiedExportBundle.deleteTree(tmp);}
        System.out.println(checks+" checks, "+failures+" failure(s)");
        if(failures>0)System.exit(1);
        System.out.println("PASS 572 export bundle, roles, archive security and publication");
    }

    static void run() throws Exception {
        // ---------- roles ----------
        check(ExportFileRole.auxiliary("README.txt")==ExportFileRole.DIAGNOSTIC&&ExportFileRole.auxiliary("whole-image-preview.jpg")==ExportFileRole.PRESENTATION,
            "auxiliary roles for reports and previews");
        throwsIo("an SVG cannot be written without an explicit role",()->ExportFileRole.auxiliary("REFERENCE-maze-puzzle.svg"));
        for(String legacy:new String[]{"maze-reference/puzzle.svg","maze-reference/solution.svg","maze-combined-preview.svg","REFERENCE-maze-solution.svg","nested/L01.svg"})
            check(!ExportFileRole.legacy(legacy).physicalSheet(),"legacy name is never a physical sheet: "+legacy);
        check(ExportFileRole.legacy("02-vinyl-ff00ff.svg")==ExportFileRole.CUT_SHEET&&ExportFileRole.legacy("L01-a-000000.dxf")==ExportFileRole.CUT_SHEET,"legacy top-level SVG/DXF sheets still count");
        check(ExportFileRole.legacy(CombinedLayerSvg.FILENAME)==ExportFileRole.COMBINED_CUT_SVG,"legacy combined SVG is the combined role, not a sheet");

        // ---------- the 570 layout can no longer be produced, and is still rejected ----------
        VerifiedExportBundle.Builder b570=VerifiedExportBundle.builder(dir("cache"));
        throwsIo("bundle refuses nested member names (570 maze-reference/)",()->b570.open("maze-reference/puzzle.svg",ExportFileRole.MAZE_PUZZLE_REFERENCE));
        b570.close();
        StyleKit.Result two=artwork(new int[]{0xffffff00,0xff000000});
        String sheet=NewStyleExport.layerSvg(two,0,true,0,6f,3f,null,.254f,false);
        throwsIo("verifier still rejects a nested member (archive validation not weakened)",()->stageOf(zipBytes(new String[][]{
            {"L01-a-ffff00.svg",sheet},{"maze-reference/puzzle.svg",sheet}})).verify());

        // ---------- sealed bundle: one set of bytes for every destination ----------
        PreparedExport ready=bundle(two,OutputDeviceProfile.CRICUT,true,true,"<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"10mm\" height=\"10mm\"/>");
        VerifiedExportBundle bundle=ready.bundle;
        List<ExportManifest.Entry> sheets=bundle.physicalSheets();
        check(sheets.size()==2&&sheets.get(0).order==1&&sheets.get(1).order==2,"two physical sheets in bottom-to-top order");
        check(sheets.get(0).rgb==0xffff00&&sheets.get(1).rgb==0x000000,"sheet colors are the actual layer colors");
        check(VerifiedExportBundle.publishedName(sheets.get(0)).equals("L01-Yellow-FFFF00.svg")&&
            VerifiedExportBundle.publishedName(sheets.get(1)).equals("L02-Black-000000.svg"),"published names L01-Yellow-FFFF00.svg / L02-Black-000000.svg");
        check(bundle.combined()!=null,"single-upload SVG made for two distinct colors");
        for(ExportManifest.Entry e:bundle.entries())if(e.name.startsWith("REFERENCE-"))
            check(!e.role.cutting(),"maze reference has a non-cutting role: "+e.name+" = "+e.role.token);
        check(bundle.qualified(),"qualified bundle (no inspection notice)");
        StagedCutZip zip=ready.zip();
        check(zip!=null,"ZIP staged from the same bundle");
        // Shared-from-ZIP sheets equal the bundle sheets byte for byte; references excluded.
        SharedExportFiles.CutShare share;
        try(InputStream in=new FileInputStream(zip.verifiedFile())){share=SharedExportFiles.extractCutShare(in,dir("share"));}
        check(share.sheets.size()==2&&share.combined!=null,"ZIP share: 2 sheets + combined kept apart, references excluded");
        boolean same=true;
        for(int i=0;i<2;i++)same&=Arrays.equals(read(share.sheets.get(i)),read(bundle.file(sheets.get(i))));
        check(same,"sheets read back from the ZIP are byte-identical to the bundle");
        List<File> copies=SharedExportFiles.shareBundleFiles(bundle,sheets,dir("share"));
        check(copies.get(0).getName().equals("L01-Yellow-FFFF00.svg")&&Arrays.equals(read(copies.get(1)),read(bundle.file(sheets.get(1)))),
            "share copies use published names and identical bytes");
        throwsIo("a reference cannot be shared as a cutting file",()->SharedExportFiles.shareBundleFiles(bundle,
            Collections.singletonList(bundle.entry(MazeReferenceFiles.PUZZLE)),dir("share")));
        try(java.util.zip.ZipFile z=new java.util.zip.ZipFile(zip.verifiedFile())){
            check(z.entries().nextElement().getName().equals(ExportManifest.FILENAME),"export-manifest.csv is the first ZIP member");
            check(SharedExportFiles.holdsPhysicalSheets(z),"library check sees physical sheets via roles");
        }
        check(StudioProjectLibrary.validExportedCuts(zip.verifiedFile()),"project library accepts the verified ZIP");
        // Integrity: a changed cache file is detected before any publication.
        File victim=bundle.file(sheets.get(0));byte[] orig=read(victim);
        byte[] bad=orig.clone();bad[bad.length/3]^=1;Files.write(victim.toPath(),bad);
        throwsIo("tampered bundle file is detected",bundle::verifyIntegrity);
        Files.write(victim.toPath(),orig);
        bundle.verifyIntegrity();check(true,"restored bundle verifies");

        // ---------- DXF with SVG references passes the role-based mixed-format check ----------
        PreparedExport dxf=bundle(two,OutputDeviceProfile.SILHOUETTE_BASIC,true,true,"<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"10mm\" height=\"10mm\"/>");
        check(dxf.bundle.dxf()&&dxf.zip()!=null&&dxf.bundle.combined()==null,"DXF sheets + SVG references: ZIP verifies, no combined SVG");
        check(VerifiedExportBundle.publishedName(dxf.bundle.physicalSheets().get(0)).endsWith(".dxf"),"DXF published names keep .dxf");
        throwsIo("Cricut handoff refuses DXF",()->CricutHandoff.plan(dxf.bundle,null));
        // Legacy archive (no manifest): presentation SVG + DXF sheets is valid and the preview is not a sheet.
        String dxfText=new String(read(dxf.bundle.file(dxf.bundle.physicalSheets().get(0))),StandardCharsets.US_ASCII);
        StagedCutZip legacy=stageOf(zipBytes(new String[][]{{"01-vinyl-ffff00.dxf",dxfText},{"maze-combined-preview.svg",sheet},{"README.txt","x"}}));
        legacy.verify();check(true,"legacy ZIP with a presentation SVG and DXF sheets verifies");
        try(InputStream in=new FileInputStream(legacy.verifiedFile())){
            SharedExportFiles.CutShare ls=SharedExportFiles.extractCutShare(in,dir("share"));
            check(ls.sheets.size()==1&&ls.sheets.get(0).getName().endsWith(".dxf"),"legacy share offers only the DXF sheet, not the preview");
        }
        throwsIo("two real sheet formats are still one-job-mixed and rejected",()->stageOf(zipBytes(new String[][]{{"01-a-000000.dxf",dxfText},{"02-b-ffffff.svg",sheet}})).verify());

        // ---------- archive security on manifest-bearing ZIPs ----------
        byte[] good=read(zip.verifiedFile());
        Map<String,byte[]> members=new LinkedHashMap<>();
        try(ZipInputStream z=new ZipInputStream(new ByteArrayInputStream(good))){ZipEntry e;while((e=z.getNextEntry())!=null)members.put(e.getName(),z.readAllBytes());}
        throwsIo("unlisted member rejected",()->stageOf(rezip(members,"extra.svg",sheet.getBytes(StandardCharsets.UTF_8),null)).verify());
        throwsIo("manifest member missing rejected",()->stageOf(rezip(members,null,null,sheets.get(1).name)).verify());
        Map<String,byte[]> altered=new LinkedHashMap<>(members);
        byte[] changed=altered.get(sheets.get(0).name).clone();changed[changed.length/2]^=1;altered.put(sheets.get(0).name,changed);
        throwsIo("member differing from manifest hash rejected",()->stageOf(rezip(altered,null,null,null)).verify());
        Map<String,byte[]> late=new LinkedHashMap<>();
        for(Map.Entry<String,byte[]> e:members.entrySet())if(!e.getKey().equals(ExportManifest.FILENAME))late.put(e.getKey(),e.getValue());
        late.put(ExportManifest.FILENAME,members.get(ExportManifest.FILENAME));
        throwsIo("manifest not first rejected",()->stageOf(rezip(late,null,null,null)).verify());
        throwsIo("path traversal member rejected",()->stageOf(zipBytes(new String[][]{{"../L01.svg",sheet}})).verify());
        throwsIo("absolute path member rejected",()->stageOf(zipBytes(new String[][]{{"/sdcard/L01.svg",sheet}})).verify());
        throwsIo("backslash member rejected",()->stageOf(zipBytes(new String[][]{{"a\\L01.svg",sheet}})).verify());
        throwsIo("case-insensitive duplicate member rejected",()->stageOf(zipBytes(new String[][]{{"L01.svg",sheet},{"l01.SVG",sheet}})).verify());
        throwsIo("empty legacy cut sheet rejected",()->stageOf(zipBytes(new String[][]{{"L01.svg",""},{"L02.svg",sheet}})).verify());
        byte[] crc=good.clone();
        int at=indexOf(crc,"<path".getBytes(StandardCharsets.US_ASCII));
        if(at<0)at=crc.length/2; crc[at+2]^=0x20;
        throwsIo("CRC/content corruption rejected",()->stageOf(crc).verify());
        throwsIo("truncated archive rejected",()->stageOf(Arrays.copyOf(good,good.length/2)).verify());
        throwsIo("too many members rejected (96 bound kept)",()->{String[][] m=new String[100][];for(int i=0;i<100;i++)m[i]=new String[]{"n"+i+".txt","x"};stageOf(zipBytes(m)).verify();});
        VerifiedExportBundle.Builder dup=VerifiedExportBundle.builder(dir("cache"));
        dup.putText("README.txt",ExportFileRole.DIAGNOSTIC,"a");
        throwsIo("duplicate bundle file rejected",()->dup.putText("readme.TXT",ExportFileRole.DIAGNOSTIC,"b"));
        throwsIo("reserved manifest name rejected",()->dup.putText(ExportManifest.FILENAME,ExportFileRole.DIAGNOSTIC,"b"));
        throwsIo("bundle without physical sheets cannot seal",dup::seal);

        // ---------- direct multi-file publication ----------
        FakeDestination ok=new FakeDestination(dir("dl-ok"));
        MultiFilePublisher.Outcome o=MultiFilePublisher.publish(bundle,sheets,ok);
        check(o.complete()&&o.saved.size()==2,"two SVGs saved: "+o.message("SVG"));
        check(o.message("SVG").equals("2 SVGs saved to Download/VinylStudio/Test/run."),"confirmation shows count and destination");
        check(Arrays.equals(read(new File(ok.root,"L01-Yellow-FFFF00.svg")),read(bundle.file(sheets.get(0)))),"saved bytes equal the verified sheet");
        MultiFilePublisher.Outcome again=MultiFilePublisher.publish(bundle,sheets,ok);
        check(again.complete()&&new File(ok.root,"L01-Yellow-FFFF00 (1).svg").isFile()&&
            Arrays.equals(read(new File(ok.root,"L01-Yellow-FFFF00.svg")),read(bundle.file(sheets.get(0)))),"repeat export never overwrites earlier files");
        FakeDestination full=new FakeDestination(dir("dl-full"));full.free=100;
        o=MultiFilePublisher.publish(bundle,sheets,full);
        check(!o.complete()&&o.saved.isEmpty()&&full.created==0&&o.message("SVG").contains("Insufficient space"),"low disk refused before writing: "+o.message("SVG"));
        FakeDestination nul=new FakeDestination(dir("dl-null"));nul.nullOutAt=0;
        o=MultiFilePublisher.publish(bundle,sheets,nul);
        check(!o.complete()&&o.saved.isEmpty()&&nul.discarded.size()==1&&o.message("SVG").contains("unavailable"),"null output stream: incomplete file discarded: "+o.message("SVG"));
        FakeDestination mid=new FakeDestination(dir("dl-mid"));mid.failWriteAt=1;
        o=MultiFilePublisher.publish(bundle,sheets,mid);
        check(o.partial()&&o.saved.size()==1&&mid.discarded.size()==1&&new File(mid.root,"L01-Yellow-FFFF00.svg").isFile()&&
            !new File(mid.root,"L02-Black-000000.svg").exists(),"partial write: proven file kept, failed file discarded");
        check(o.message("SVG").startsWith("One of two files was saved")&&o.message("SVG").contains("Insufficient space"),"partial message: "+o.message("SVG"));
        FakeDestination trunc=new FakeDestination(dir("dl-trunc"));trunc.truncateAt=0;
        o=MultiFilePublisher.publish(bundle,sheets,trunc);
        check(!o.complete()&&trunc.discarded.size()==1&&o.error instanceof MultiFilePublisher.ReadBackFailed,"silently truncated provider write fails read-back");
        FakeDestination empty=new FakeDestination(dir("dl-empty"));empty.emptyReadAt=0;
        o=MultiFilePublisher.publish(bundle,sheets,empty);
        check(!o.complete()&&String.valueOf(o.error.getMessage()).contains("empty"),"zero-length read-back fails");
        FakeDestination corrupt=new FakeDestination(dir("dl-corrupt"));corrupt.corruptAt=1;
        o=MultiFilePublisher.publish(bundle,sheets,corrupt);
        check(o.partial()&&String.valueOf(o.error.getMessage()).contains("differs"),"altered read-back fails (SHA-256)");
        FakeDestination refused=new FakeDestination(dir("dl-refuse"));refused.failCreateAt=0;
        o=MultiFilePublisher.publish(bundle,sheets,refused);
        check(!o.complete()&&o.saved.isEmpty(),"provider exception on create: nothing saved, reported");
        FakeDestination cancel=new FakeDestination(dir("dl-cancel"));
        o=MultiFilePublisher.publish(bundle,sheets,cancel,()->cancel.created>=2);
        check(o.cancelled&&!o.complete()&&o.saved.size()==1&&cancel.discarded.size()==1&&cancel.committed==1,"cancellation stops publication and discards only the open file");
        FakeDestination cancelRead=new FakeDestination(dir("dl-cancel-read"));cancelRead.cancelReadAt=1;
        o=MultiFilePublisher.publish(bundle,sheets,cancelRead,()->cancelRead.cancelRequested);
        check(o.cancelled&&!o.complete()&&o.saved.size()==1&&cancelRead.committed==1&&cancelRead.discarded.size()==1&&
            new File(cancelRead.root,"L01-Yellow-FFFF00.svg").isFile()&&!new File(cancelRead.root,"L02-Black-000000.svg").exists(),
            "cancellation during provider read-back cannot publish the uncommitted sheet");
        throwsIo("references cannot be direct-saved",()->{MultiFilePublisher.Outcome r=MultiFilePublisher.publish(bundle,
            Collections.singletonList(bundle.entry(MazeReferenceFiles.SOLUTION)),new FakeDestination(dir("dl-ref")));if(!r.complete())throw new IOException(String.valueOf(r.error));});

        // ---------- Cricut plan ----------
        CricutHandoff.Plan plan=CricutHandoff.plan(bundle,null);
        check(plan.singleUpload&&plan.files.size()==1&&plan.files.get(0).role==ExportFileRole.COMBINED_CUT_SVG,"Cricut: one combined upload, never with the separate sheets");
        String steps=CricutHandoff.instructions(plan,"Download/VinylStudio/Rose/run",true);
        check(steps.contains("Upload → Upload Image → Browse files")&&steps.contains("Download/VinylStudio/Rose/run")&&steps.contains("registration"),"instructions name folder and Browse files route");
        String custom=CricutHandoff.instructions(plan,"SD card/My Cuts/Portrait/Run-01",true);
        check(!custom.contains("Download")&&custom.split("SD card/My Cuts/Portrait/Run-01",-1).length==3&&custom.contains("that one layer"),"a chosen folder is the only folder named: "+custom);
        cancelGate();
        PreparedExport shared=bundle(artwork(new int[]{0xff000000,0xffff0000,0xff000000}),OutputDeviceProfile.CRICUT,true,false,null);
        check(shared.bundle.combined()==null&&String.valueOf(shared.bundle.text(CombinedLayerSvg.SKIPPED_NOTE)).contains("share the color"),"same-colored layers: no combined SVG (Design Space would put them on one mat)");
        CricutHandoff.Plan p3=CricutHandoff.plan(shared.bundle,shared.bundle.text(CombinedLayerSvg.SKIPPED_NOTE));
        check(!p3.singleUpload&&p3.files.size()==3&&p3.sharedColors.size()==1&&p3.singleUnavailable.contains("share the color"),"separate ordered sheets with shared-color advice");
        check(CricutHandoff.instructions(p3,"X",true).contains("L01 and L03"),"advice names the layers");
        // Inspection-only bundles never go to a cutter.
        VerifiedExportBundle.Builder ib=VerifiedExportBundle.builder(dir("cache"));
        CutSheetZipWriter iw=new CutSheetZipWriter(ib,OutputDeviceProfile.CRICUT,.254f,.5f,true).selectMat("12x12");
        iw.noteSourceFindings(true);iw.put("L01-a-ffff00.svg",sheet);iw.finish();
        PreparedExport insp=PreparedExport.seal(ib,true,dir("cache"));
        check(!insp.qualified()&&insp.zip()!=null,"inspection-only bundle still makes a review ZIP");
        throwsIo("inspection-only bundle is never sent to Cricut",()->CricutHandoff.plan(insp.bundle,null));
        FakeDestination blocked=new FakeDestination(dir("dl-inspection"));
        o=MultiFilePublisher.publish(insp.bundle,insp.bundle.physicalSheets(),blocked);
        check(!o.complete()&&o.saved.isEmpty()&&blocked.created==0,"inspection-only direct publication refused before creating documents");
        FakeDestination foreign=new FakeDestination(dir("dl-foreign"));
        o=MultiFilePublisher.publish(bundle,shared.bundle.physicalSheets(),foreign);
        check(!o.complete()&&foreign.created==0,"foreign manifest entry refused before creating documents");

        // ---------- complexity budget for the combined upload ----------
        StyleKit.Result dense=new StyleKit.Result(101.6f,101.6f);
        for(int c=0;c<2;c++){StyleKit.Layer l=new StyleKit.Layer("d"+c,c==0?0xffff0000:0xff0000ff);
            for(int i=0;i<2600;i++){float x=2+(i%60)*1.6f+c*.7f,y=2+(i/60)*1.6f;l.loops.add(new float[]{x,y,x+.5f,y,x+.5f,y+.5f,x,y+.5f});}
            dense.layers.add(l);}
        PreparedExport big=bundle(dense,OutputDeviceProfile.CRICUT,false,false,null);
        check(big.bundle.combined()==null&&String.valueOf(big.bundle.text(CombinedLayerSvg.SKIPPED_NOTE)).contains("5000"),
            "combined upload over the 5,000 budget is omitted, separate sheets retained");
        check(big.bundle.physicalSheets().size()==2,"both 2,600-shape sheets remain valid individually");

        // ---------- failure text and diagnostics ----------
        check(ExportFailureText.headline(ExportFailureText.Stage.PREPARE,new IOException("Too many paths in layer 3; reduce Detail")).equals("Layer 3 exceeds the supported SVG complexity limit."),"layer complexity headline");
        check(ExportFailureText.headline(ExportFailureText.Stage.VALIDATE,new IOException("Selected Cricut mat is 12 × 12 in: L01 is 11.80 x 11.60 inches including registration marks, larger than the 11.5 x 11.5 inch cutting area.")).contains("11 × 11 in maximum cut sheet"),"mat headline (585: no larger mat)");
        check(ExportFailureText.headline(ExportFailureText.Stage.SAVE,new MultiFilePublisher.InsufficientSpace()).equals("Insufficient space to save cutting files."),"space headline");
        check(ExportFailureText.headline(ExportFailureText.Stage.SAVE,new SecurityException("Permission Denial")).equals("Selected storage location is unavailable."),"permission headline");
        check(ExportFailureText.headline(ExportFailureText.Stage.PREPARE,new java.util.concurrent.CancellationException("Superseded export")).contains("Artwork changed"),"changed-artwork headline");
        check(ExportFailureText.headline(ExportFailureText.Stage.ZIP,new IOException("x")).equals("ZIP verification failed."),"ZIP stage headline");
        check(ExportFailureText.headline(ExportFailureText.Stage.PREPARE,new IllegalArgumentException("Self-intersecting vinyl contour in layer 2")).startsWith("Layer 2 has a self-intersecting cut contour"),"self-intersection headline names the layer");
        String diag=ExportFailureText.diagnostics(ExportFailureText.Stage.SAVE,new IOException("open failed: /storage/emulated/0/Download/VinylStudio/Rose/L01.svg content://media/external/downloads/42"),
            54,"Organic Maze",OutputDeviceProfile.CRICUT,"12x12","bundle_sheets: 2");
        check(diag.contains("stage: SAVE")&&diag.contains("style: 54 Organic Maze")&&diag.contains("output_profile: 0")&&!diag.contains("/storage/")&&!diag.contains("content://"),"diagnostics: stage/style/profile, no private paths");
        check(ExportState.readiness(true,false,false,false).contains("verified when you save"),"readiness never claims storage success");
        check(ExportFolders.project("../Rose / Garden").equals("_Rose _ Garden")||!ExportFolders.project("../Rose / Garden").contains("/"),"project folder name is a single safe segment");
        check(ExportFolders.relativePath("Rose",ExportFolders.run("Portrait Maze",0L)).startsWith("Download/VinylStudio/Rose/Portrait Maze "),"Downloads path Download/VinylStudio/<Project>/<run>/");
        // Bundles delete their files when closed; a closed bundle cannot be published.
        File kept=bundle.file(sheets.get(0));ready.close();
        check(!kept.exists(),"closing the export removes its staged files");
        MultiFilePublisher.Outcome closed=MultiFilePublisher.publish(bundle,sheets,new FakeDestination(dir("dl-closed")));
        check(!closed.complete()&&closed.saved.isEmpty(),"an expired export is not published");
    }
    static byte[] rezip(Map<String,byte[]> members,String addName,byte[] addBytes,String drop) throws IOException {
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        try(ZipOutputStream z=new ZipOutputStream(out)){
            for(Map.Entry<String,byte[]> e:members.entrySet()){
                if(e.getKey().equals(drop))continue;
                z.putNextEntry(new ZipEntry(e.getKey()));z.write(e.getValue());z.closeEntry();
            }
            if(addName!=null){z.putNextEntry(new ZipEntry(addName));z.write(addBytes);z.closeEntry();}
        }
        return out.toByteArray();
    }
    static int indexOf(byte[] h,byte[] n){outer:for(int i=0;i+n.length<=h.length;i++){for(int j=0;j<n.length;j++)if(h[i+j]!=n[j])continue outer;return i;}return -1;}
    /** A cancel and the first written byte race: exactly one of them wins, every time. */
    static void cancelGate() throws Exception {
        ExportCancelGate g=new ExportCancelGate();
        check(g.commit()&&!g.cancel()&&!g.cancelled(),"a cancel after writing began is not accepted");
        g.open();check(g.cancel()&&!g.cancel()&&!g.commit()&&!g.committed(),"a cancelled export never starts writing");
        g.open();check(!g.cancelled()&&g.commit(),"the next export starts fresh");
        for(int i=0;i<2000;i++){
            g.open();final boolean[] won=new boolean[2];
            java.util.concurrent.CyclicBarrier start=new java.util.concurrent.CyclicBarrier(2);
            Thread t=new Thread(()->{try{start.await();}catch(Exception e){throw new IllegalStateException(e);}won[0]=g.commit();});
            t.start();start.await();won[1]=g.cancel();t.join();
            check(won[0]!=won[1]&&g.cancelled()==won[1]&&g.committed()==won[0],"cancel and commit both won or both lost");
        }
    }
}
