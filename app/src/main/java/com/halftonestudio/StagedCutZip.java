package com.halftonestudio;

import java.io.*;
import java.util.*;
import java.util.zip.*;

/** Build, validate and bound a cutter ZIP on app-private disk before SAF publication.
 * This does not imply that the selected content provider offers atomic commits.
 */
final class StagedCutZip implements AutoCloseable {
    static final long MAX_ZIP_BYTES=128_000_000L;
    static final long MAX_ENTRY_BYTES=48_000_000L;
    private final File file;
    private boolean opened, verified;
    StagedCutZip(File cache) throws IOException {
        file=File.createTempFile("vinyl-cut-", ".pending.zip",cache);
    }
    OutputStream openStream() throws IOException {
        if(opened)throw new IOException("Export stage already opened");opened=true;verified=false;
        return new BufferedOutputStream(new FilterOutputStream(new FileOutputStream(file)) {
            private long written;
            private void budget(int n)throws IOException {if(n<0||written+n>MAX_ZIP_BYTES)
                throw new IOException("Cut archive exceeds staging disk budget");written+=n;}
            @Override public void write(int b)throws IOException {budget(1);out.write(b);}
            @Override public void write(byte[] b,int o,int n)throws IOException {budget(n);out.write(b,o,n);}
        },32768);
    }
    /** Build 572: the cut ZIP is one publication of a sealed {@link VerifiedExportBundle}. */
    static StagedCutZip from(VerifiedExportBundle bundle,File cache) throws IOException {
        StagedCutZip stage=new StagedCutZip(cache);
        try{
            try(OutputStream out=stage.openStream()){bundle.writeZip(out);}
            stage.verify();
            return stage;
        }catch(IOException|RuntimeException failure){stage.close();throw failure;}
    }
    /** Path of the verified stage (read-only use: library copy, legacy share). */
    File verifiedFile() throws IOException {
        if(!verified)throw new IOException("Cut archive has not passed final verification");
        return file;
    }
    static final int MAX_MEMBERS=ExportManifest.MAX_ENTRIES;
    /** Every member name must be a single safe segment: no folders, traversal or separators. */
    static boolean safeMember(String name){
        return name!=null&&!name.isEmpty()&&name.length()<=160&&name.indexOf('/')<0&&name.indexOf('\\')<0&&
            !name.contains("..")&&name.indexOf('\0')<0&&!name.startsWith(".");
    }
    void verify() throws IOException {
        verified=false;
        if(!opened||file.length()<32||file.length()>MAX_ZIP_BYTES)throw new IOException("Incomplete cut export stage");
        // Pass 1: the central directory, which is what ZipFile-based readers (and the library) see.
        Set<String> central=new HashSet<>();
        ExportManifest roles=null;
        try(ZipFile zip=new ZipFile(file)){
            java.util.Enumeration<? extends ZipEntry> all=zip.entries();
            while(all.hasMoreElements()){
                ZipEntry e=all.nextElement();
                if(central.size()>=MAX_MEMBERS||e.isDirectory()||!safeMember(e.getName())||
                    !central.add(e.getName().toLowerCase(Locale.ROOT)))
                    throw new IOException("Unsafe cut ZIP member: "+printable(e.getName()));
            }
            ZipEntry m=zip.getEntry(ExportManifest.FILENAME);
            if(m!=null)try(InputStream in=zip.getInputStream(m)){roles=ExportManifest.parse(readBounded(in,ExportManifest.MAX_BYTES));}
        }catch(ZipException ex){throw new IOException("Cut ZIP is damaged",ex);}
        int files=0,svgs=0,dxfs=0;long bytes=0;
        Set<String> names=new HashSet<>();
        // Pass 2: stream every member. ZipInputStream checks entry CRC on closeEntry.
        try(ZipInputStream zip=new ZipInputStream(new BufferedInputStream(new FileInputStream(file)))) {
            ZipEntry e;byte[] block=new byte[32768];
            while((e=zip.getNextEntry())!=null){
                String name=e.getName();
                if(++files>MAX_MEMBERS||!safeMember(name)||e.isDirectory()||!names.add(name)||
                    !central.contains(name.toLowerCase(Locale.ROOT)))throw new IOException("Unsafe cut ZIP member: "+printable(name));
                boolean isManifest=ExportManifest.FILENAME.equals(name);
                if(roles!=null&&isManifest!=(files==1))throw new IOException("Export manifest must be the first ZIP member");
                ExportManifest.Entry listed=null;
                ExportFileRole role;
                if(isManifest)role=ExportFileRole.DIAGNOSTIC;
                else if(roles!=null){
                    listed=roles.get(name);
                    if(listed==null)throw new IOException("ZIP member is not listed in the export manifest: "+printable(name));
                    role=listed.role;
                }else role=ExportFileRole.legacy(name);
                String lower=name.toLowerCase(Locale.ROOT);
                boolean svg=role.physicalSheet()&&lower.endsWith(".svg");
                boolean dxf=role.physicalSheet()&&lower.endsWith(".dxf");
                if(role.physicalSheet()&&!svg&&!dxf)throw new IOException("Physical sheet is not SVG/DXF: "+printable(name));
                if(svg)svgs++;
                if(dxf)dxfs++;
                java.security.MessageDigest digest=listed!=null?VerifiedExportBundle.sha256():null;
                java.io.ByteArrayOutputStream dxfStart=dxf?new java.io.ByteArrayOutputStream():null;
                byte[] dxfTail=dxf?new byte[64]:null;int tailCount=0;
                int n;long member=0;
                while((n=zip.read(block))!=-1){
                    member+=n;bytes+=n;
                    if(digest!=null)digest.update(block,0,n);
                    if(dxf){
                        int first=Math.min(n,2048-dxfStart.size());if(first>0)dxfStart.write(block,0,first);
                        for(int b=0;b<n;b++)dxfTail[(tailCount++)%dxfTail.length]=block[b];
                    }
                    if(member>MAX_ENTRY_BYTES||bytes>MAX_ZIP_BYTES*2)throw new IOException("Cut ZIP exceeds entry budget");
                }
                if(role.cutting()&&member==0)throw new IOException("Cut ZIP contains an empty cutting file: "+printable(name));
                if(listed!=null&&(member!=listed.bytes||!listed.sha256.equals(VerifiedExportBundle.hex(digest.digest()))))
                    throw new IOException("Cut ZIP member differs from its export manifest: "+printable(name));
                if(dxf){
                    String prefix=dxfStart.toString("US-ASCII");
                    if(!prefix.startsWith("0\r\nSECTION\r\n")||!prefix.contains("AC1012"))
                        throw new IOException("Cut ZIP contains invalid/non-R13 DXF sheet: "+name);
                    byte[] last=new byte[Math.min(tailCount,dxfTail.length)];
                    int from=tailCount-last.length;
                    for(int i=0;i<last.length;i++)last[i]=dxfTail[(from+i)%dxfTail.length];
                    String suffix=new String(last,java.nio.charset.StandardCharsets.US_ASCII);
                    if(!suffix.contains("0\r\nENDSEC\r\n0\r\nEOF\r\n"))
                        throw new IOException("Cut ZIP DXF sheet is incomplete: "+name);
                }
                zip.closeEntry();
            }
        }catch(ZipException ex){throw new IOException("Cut ZIP CRC verification failed",ex);}
        if(names.size()!=central.size())throw new IOException("Cut ZIP directory and contents disagree");
        if(roles!=null)for(ExportManifest.Entry listed:roles.entries.values())
            if(!names.contains(listed.name))throw new IOException("Export manifest lists a missing file: "+printable(listed.name));
        if(svgs==0&&dxfs==0)throw new IOException("Cut export has no SVG or DXF sheets");
        // Each output destination uses one physical coordinate convention.
        // Mixing R13 DXF and SVG in a single job can silently change scale. Reference and
        // presentation SVGs are not cut sheets and do not count here (build 572).
        if(svgs>0&&dxfs>0)throw new IOException("Mixed SVG/DXF cut sheets are not one cutter job");
        try(ZipFile zip=new ZipFile(file)){
            ZipEntry csv=zip.getEntry("layer-manifest.csv");
            if(csv!=null){
                // Never allocate the manifest based on an untrusted ZIP size.
                if(csv.getSize()>1_000_000)throw new IOException("Oversized layer manifest");
                String manifest;
                try(InputStream in=zip.getInputStream(csv)){manifest=new String(readBounded(in,1_000_000),"UTF-8");}
                String[] lines=manifest.split("\\r?\\n");
                for(int i=1;i<lines.length;i++){
                    String[] fields=lines[i].split(",",-1);
                    if(fields.length>1&&(fields[1].endsWith(".svg")||fields[1].endsWith(".dxf"))&&!names.contains(fields[1]))
                        throw new IOException("Layer manifest refers to missing cut sheet: "+fields[1]);
                }
            }
        }
        // Publication must be impossible unless the *entire* ZIP was read and
        // its CRC, member names, roles and layer references were checked.
        verified=true;
    }
    private static String printable(String name){
        if(name==null)return "(unnamed)";
        String s=name.replaceAll("[^A-Za-z0-9 ._()+/\\\\-]","?");
        return s.length()>80?s.substring(0,80)+"…":s;
    }
    static byte[] readBounded(InputStream in,int max) throws IOException {
        ByteArrayOutputStream buffer=new ByteArrayOutputStream();byte[] chunk=new byte[4096];int n;
        while((n=in.read(chunk))!=-1){if(buffer.size()+n>max)throw new IOException("Oversized export report");buffer.write(chunk,0,n);}
        return buffer.toByteArray();
    }
    void copyTo(OutputStream destination) throws IOException {
        if(!verified)throw new IOException("Cut archive has not passed final verification");
        if(destination==null)throw new IOException("Export destination unavailable");
        try(InputStream in=new BufferedInputStream(new FileInputStream(file))){
            byte[] block=new byte[32768];int n;
            while((n=in.read(block))!=-1){if(Thread.currentThread().isInterrupted())throw new IOException("Export interrupted");destination.write(block,0,n);}
            destination.flush();
        }
    }
    /** Verify that a document provider actually persisted the exact ZIP bytes.
     * Some providers return a writable stream but leave a zero-length or
     * truncated document after it closes. No bitmap or ZIP is loaded in RAM.
     */
    void verifyPublishedCopy(InputStream published) throws IOException {
        if(!verified)throw new IOException("Unverified cut archive cannot be checked for publication");
        if(published==null)throw new IOException("Unable to read saved cut ZIP for verification");
        byte[] sourceBytes=new byte[32768],savedBytes=new byte[32768];
        try(InputStream expected=new BufferedInputStream(new FileInputStream(file))){
            int n;
            while((n=expected.read(sourceBytes))!=-1){
                int offset=0;
                while(offset<n){
                    int got=published.read(savedBytes,offset,n-offset);
                    if(got<0)throw new IOException("Saved cut ZIP is truncated or empty");
                    if(got==0){
                        int next=published.read();
                        if(next<0)throw new IOException("Saved cut ZIP is truncated or empty");
                        savedBytes[offset++]=(byte)next;
                    }else offset+=got;
                }
                for(int i=0;i<n;i++)if(sourceBytes[i]!=savedBytes[i])
                    throw new IOException("Saved cut ZIP differs from verified export stage");
            }
            if(published.read()!=-1)throw new IOException("Saved cut ZIP contains unexpected extra bytes");
        }
    }
    @Override public void close(){if(file.exists()&&!file.delete())file.deleteOnExit();}
}
