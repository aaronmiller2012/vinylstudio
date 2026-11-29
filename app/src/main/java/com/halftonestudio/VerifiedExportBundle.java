package com.halftonestudio;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Build 572: the single product of export preparation. Cut-ready geometry is generated, serialized
 * and validated ONCE into this immutable, disk-backed set of files; every destination (Save SVGs /
 * DXFs, Send to Cricut, share, cut ZIP, project library) publishes these same bytes. Nothing is
 * re-rendered or re-serialized per destination.
 *
 * <p>Files live under {@code cache/export-bundles/<uuid>/}, each with an explicit
 * {@link ExportFileRole}, size and SHA-256 recorded in {@link ExportManifest}. A bundle can only be
 * sealed when it holds at least one physical sheet that went through {@link CutSheetZipWriter#put},
 * and sealing re-reads every file to prove it matches what was written.
 */
final class VerifiedExportBundle implements AutoCloseable {
    static final String DIRECTORY="export-bundles";
    static final long MAX_ENTRY_BYTES=StagedCutZip.MAX_ENTRY_BYTES;
    static final long MAX_TOTAL_BYTES=StagedCutZip.MAX_ZIP_BYTES;
    static final int MAX_FILES=ExportManifest.MAX_ENTRIES-1;
    static final long EXPIRY_MS=24L*60*60*1000;

    /** Reserved names that producers cannot use. */
    private static final Set<String> RESERVED=new HashSet<>(Collections.singletonList(ExportManifest.FILENAME));

    static boolean safeName(String name){
        if(name==null||name.isEmpty()||name.length()>128||name.startsWith(".")||name.contains(".."))return false;
        for(int i=0;i<name.length();i++){
            char c=name.charAt(i);
            if(!(c>='a'&&c<='z'||c>='A'&&c<='Z'||c>='0'&&c<='9'||c=='-'||c=='_'||c=='.'||c=='('||c==')'||c=='+'))return false;
        }
        return true;
    }

    // ---------------------------------------------------------------- builder

    static Builder builder(File cacheDir) throws IOException {return new Builder(cacheDir);}

    static final class Builder implements ExportEntrySink, AutoCloseable {
        private final File dir;
        private final List<ExportManifest.Entry> written=new ArrayList<>();
        private final Set<String> names=new HashSet<>();
        private final java.util.Map<String,int[]> sheetInfo=new java.util.HashMap<>();
        private boolean open, sealed;
        private long total;

        private Builder(File cacheDir) throws IOException {
            File root=new File(cacheDir,DIRECTORY);
            if(!root.isDirectory()&&!root.mkdirs())throw new IOException("Cannot create export staging folder");
            prune(root,System.currentTimeMillis());
            dir=new File(root,UUID.randomUUID().toString());
            if(!dir.mkdir())throw new IOException("Cannot create export staging folder");
        }

        @Override public OutputStream open(String name,ExportFileRole role) throws IOException {
            if(sealed)throw new IOException("Export bundle is already sealed");
            if(open)throw new IOException("Previous export file is still open");
            if(role==null)throw new IOException("Export file has no role: "+name);
            if(!safeName(name)||RESERVED.contains(name))throw new IOException("Unsafe export file name: "+name);
            if(!names.add(name.toLowerCase(Locale.ROOT)))throw new IOException("Duplicate export file: "+name);
            if(written.size()>=MAX_FILES)throw new IOException("Too many export files");
            final MessageDigest digest=sha256();
            final File target=new File(dir,name);
            open=true;
            return new FilterOutputStream(new BufferedOutputStream(new FileOutputStream(target),32768)){
                private long size;private boolean closed;
                private void budget(int n) throws IOException {
                    if(n<0||size+n>MAX_ENTRY_BYTES)throw new IOException("Export file exceeds size budget: "+name);
                    if(total+n>MAX_TOTAL_BYTES)throw new IOException("Export exceeds staging disk budget");
                    size+=n;total+=n;
                }
                @Override public void write(int b) throws IOException {budget(1);digest.update((byte)b);out.write(b);}
                @Override public void write(byte[] b,int off,int len) throws IOException {budget(len);digest.update(b,off,len);out.write(b,off,len);}
                @Override public void close() throws IOException {
                    if(closed)return;closed=true;
                    try{out.flush();((BufferedOutputStream)out).close();}
                    finally{open=false;}
                    written.add(new ExportManifest.Entry(name,role,size,hex(digest.digest()),0,-1));
                }
            };
        }

        @Override public void describeSheet(String name,int physicalOrder,int rgb){
            sheetInfo.put(name,new int[]{physicalOrder,rgb&0xffffff});
        }

        /** Validates the file set, records roles and hashes, then re-reads every byte. */
        VerifiedExportBundle seal() throws IOException {
            if(sealed)throw new IOException("Export bundle already sealed");
            if(open)throw new IOException("An export file is still open");
            sealed=true;
            try{return sealChecked();}
            catch(IOException|RuntimeException failure){deleteTree(dir);throw failure;}
        }
        private VerifiedExportBundle sealChecked() throws IOException {
            List<ExportManifest.Entry> entries=new ArrayList<>();
            int physical=0;String sheetExt=null;
            for(ExportManifest.Entry e:written){
                if(e.role.cutting()&&e.bytes==0)throw new IOException("Empty cutting file: "+e.name);
                int[] info=sheetInfo.get(e.name);
                if(e.role.physicalSheet()){
                    physical++;
                    String ext=extension(e.name);
                    if(!ext.equals("svg")&&!ext.equals("dxf"))throw new IOException("Physical sheet is not SVG/DXF: "+e.name);
                    // One coordinate convention per cutter job; reference SVGs are not sheets.
                    if(sheetExt!=null&&!sheetExt.equals(ext))throw new IOException("Mixed SVG/DXF cut sheets are not one cutter job");
                    sheetExt=ext;
                    if(info==null)throw new IOException("Physical sheet has no layer order: "+e.name);
                    entries.add(new ExportManifest.Entry(e.name,e.role,e.bytes,e.sha256,info[0],info[1]));
                }else{
                    if(e.role==ExportFileRole.COMBINED_CUT_SVG&&!extension(e.name).equals("svg"))
                        throw new IOException("Combined cut file must be SVG");
                    entries.add(e);
                }
            }
            if(physical==0)throw new IOException("No physical cut sheets exported");
            byte[] manifest=ExportManifest.write(entries).getBytes(StandardCharsets.UTF_8);
            try(OutputStream out=new FileOutputStream(new File(dir,ExportManifest.FILENAME))){out.write(manifest);}
            VerifiedExportBundle bundle=new VerifiedExportBundle(dir,entries,manifest);
            bundle.verifyIntegrity();
            return bundle;
        }

        /** Discards an unsealed bundle (failed or cancelled preparation). */
        @Override public void close(){if(!sealed)deleteTree(dir);}
    }

    // ---------------------------------------------------------------- sealed bundle

    private final File dir;
    private final List<ExportManifest.Entry> entries;
    private final byte[] manifest;
    private volatile boolean closed;

    private VerifiedExportBundle(File dir,List<ExportManifest.Entry> entries,byte[] manifest){
        this.dir=dir;this.entries=Collections.unmodifiableList(new ArrayList<>(entries));this.manifest=manifest.clone();
    }

    List<ExportManifest.Entry> entries(){return entries;}

    /** Physical sheets in bottom-to-top application order. */
    List<ExportManifest.Entry> physicalSheets(){
        List<ExportManifest.Entry> out=new ArrayList<>();
        for(ExportManifest.Entry e:entries)if(e.role.physicalSheet())out.add(e);
        out.sort(Comparator.comparingInt((ExportManifest.Entry e)->e.order).thenComparing(e->e.name));
        return out;
    }
    ExportManifest.Entry combined(){
        for(ExportManifest.Entry e:entries)if(e.role==ExportFileRole.COMBINED_CUT_SVG)return e;
        return null;
    }
    ExportManifest.Entry entry(String name){
        for(ExportManifest.Entry e:entries)if(e.name.equals(name))return e;
        return null;
    }
    /** False when NOT-CUT-QUALIFIED.txt is present: such a bundle may only be saved as a ZIP. */
    boolean qualified(){
        for(ExportManifest.Entry e:entries)if(e.role==ExportFileRole.INSPECTION_NOTICE)return false;
        return true;
    }
    boolean dxf(){
        for(ExportManifest.Entry e:physicalSheets())return extension(e.name).equals("dxf");
        return false;
    }
    boolean hasPenToolpaths(){
        for(ExportManifest.Entry e:entries)if(e.role==ExportFileRole.PEN_TOOLPATH)return true;
        return false;
    }
    long totalBytes(){long n=0;for(ExportManifest.Entry e:entries)n+=e.bytes;return n;}
    byte[] manifestBytes(){return manifest.clone();}

    File file(ExportManifest.Entry e) throws IOException {
        requireOpen();
        if(e==null||!entries.contains(e))throw new IOException("Not a file of this export");
        return new File(dir,e.name);
    }
    InputStream open(ExportManifest.Entry e) throws IOException {
        return new BufferedInputStream(new FileInputStream(file(e)),32768);
    }
    /** Small text member (README, mat note, complexity CSV); bounded to 256 KB. */
    String text(String name) throws IOException {
        ExportManifest.Entry e=entry(name);
        if(e==null)return null;
        if(e.bytes>256*1024)throw new IOException("Report too large");
        try(InputStream in=open(e)){
            ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[8192];int n;
            while((n=in.read(b))!=-1)out.write(b,0,n);
            return new String(out.toByteArray(),StandardCharsets.UTF_8);
        }
    }

    /** Re-hash every file against the manifest; detects truncation or tampering of the cache. */
    void verifyIntegrity() throws IOException {
        requireOpen();
        for(ExportManifest.Entry e:entries){
            File f=new File(dir,e.name);
            if(!f.isFile()||f.length()!=e.bytes)throw new IOException("Export file changed on disk: "+e.name);
            if(!e.sha256.equals(sha256(f)))throw new IOException("Export file checksum mismatch: "+e.name);
        }
    }

    /** The cut ZIP: export-manifest.csv first, then every file in production order. */
    void writeZip(OutputStream destination) throws IOException {
        requireOpen();
        ZipOutputStream zip=new ZipOutputStream(destination);
        zip.putNextEntry(new ZipEntry(ExportManifest.FILENAME));zip.write(manifest);zip.closeEntry();
        byte[] block=new byte[32768];
        for(ExportManifest.Entry e:entries){
            if(Thread.currentThread().isInterrupted())throw new IOException("Export interrupted");
            zip.putNextEntry(new ZipEntry(e.name));
            try(InputStream in=open(e)){int n;while((n=in.read(block))!=-1)zip.write(block,0,n);}
            zip.closeEntry();
        }
        zip.finish();
    }

    /** File name used when a sheet is saved or shared on its own: L01-Yellow-FFFF00.svg. */
    static String publishedName(ExportManifest.Entry e){
        if(e.role==ExportFileRole.COMBINED_CUT_SVG)return CombinedLayerSvg.FILENAME;
        if(!e.role.physicalSheet())return e.name;
        int rgb=e.rgb<0?0:e.rgb;
        return String.format(Locale.US,"L%02d-%s-%06X%s.%s",Math.max(1,e.order),ColorNames.name(rgb),rgb,
            e.role==ExportFileRole.PEN_TOOLPATH?"-pen":"",extension(e.name));
    }

    boolean closed(){return closed;}
    private void requireOpen() throws IOException {if(closed)throw new IOException("Export files expired; export again");}
    @Override public void close(){closed=true;deleteTree(dir);}

    // ---------------------------------------------------------------- helpers

    static String extension(String name){
        int dot=name.lastIndexOf('.');
        return dot<0?"":name.substring(dot+1).toLowerCase(Locale.ROOT);
    }
    static MessageDigest sha256(){
        try{return MessageDigest.getInstance("SHA-256");}
        catch(NoSuchAlgorithmException impossible){throw new IllegalStateException(impossible);}
    }
    static String sha256(File f) throws IOException {
        MessageDigest d=sha256();
        try(InputStream in=new FileInputStream(f)){byte[] b=new byte[32768];int n;while((n=in.read(b))!=-1)d.update(b,0,n);}
        return hex(d.digest());
    }
    static String hex(byte[] bytes){
        StringBuilder s=new StringBuilder(bytes.length*2);
        for(byte b:bytes)s.append(Character.forDigit((b>>4)&15,16)).append(Character.forDigit(b&15,16));
        return s.toString();
    }
    /** Removes bundles abandoned for over a day (process death); live bundles are younger. */
    static int prune(File root,long now){
        File[] old=root.listFiles();int n=0;
        if(old!=null)for(File f:old){long age=now-f.lastModified();if(age>EXPIRY_MS||age<-EXPIRY_MS){deleteTree(f);n++;}}
        return n;
    }
    static void deleteTree(File f){
        File[] children=f.listFiles();
        if(children!=null)for(File c:children)deleteTree(c);
        f.delete();
    }
}
