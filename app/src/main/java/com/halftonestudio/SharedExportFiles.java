package com.halftonestudio;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Host-testable file rules behind {@link SharedExportProvider}: traversal-safe paths,
 * MIME types, bounded extraction of cutter sheets from an exported cut ZIP, and expiry.
 */
final class SharedExportFiles {
    static final int MAX_SHEETS=200;
    static final int MAX_REPORT_BYTES=256*1024;
    static final String UNQUALIFIED="NOT-CUT-QUALIFIED.txt", MAT_NOTE="CRICUT-MAT.txt";
    static final class CutShare {
        /** Physical sheets only (bottom-to-top as archived); never references or previews. */
        final List<File> sheets;
        /** The single-upload SVG, kept apart so it is never shared together with the sheets. */
        final File combined;
        final String warning,matNote;
        CutShare(List<File> sheets,String warning,String matNote){this(sheets,null,warning,matNote);}
        CutShare(List<File> sheets,File combined,String warning,String matNote){
            this.sheets=sheets;this.combined=combined;this.warning=warning;this.matNote=matNote;
        }
        boolean reviewOnly(){return warning!=null;}
    }
    static final long MAX_TOTAL_BYTES=96L*1024*1024;
    static final long MAX_SHEET_BYTES=48L*1024*1024;
    static final long EXPIRY_MS=24L*60*60*1000;
    private SharedExportFiles() { }

    static String mimeType(String name){
        String n=name==null?"":name.toLowerCase(Locale.ROOT);
        if(n.endsWith(".svg"))return "image/svg+xml";
        if(n.endsWith(".dxf"))return "image/vnd.dxf";
        if(n.endsWith(".zip"))return "application/zip";
        if(n.endsWith(".png"))return "image/png";
        if(n.endsWith(".jpg")||n.endsWith(".jpeg"))return "image/jpeg";
        if(n.endsWith(".pdf"))return "application/pdf";
        if(n.endsWith(".txt"))return "text/plain";
        return "application/octet-stream";
    }

    static final String CAMERA_PREFIX="camera-";
    /** Only {@code camera-<uuid>/capture.jpg} may be opened for writing by a camera app. */
    static boolean isCameraCapture(List<String> segments){
        return segments!=null&&segments.size()==2&&segments.get(0).startsWith(CAMERA_PREFIX)&&
            segments.get(0).length()>CAMERA_PREFIX.length()&&"capture.jpg".equals(segments.get(1));
    }
    /** Creates an empty capture target the camera app will fill. */
    static File newCameraCapture(File root) throws IOException {
        prune(root,System.currentTimeMillis());
        File dir=new File(root,CAMERA_PREFIX+UUID.randomUUID());
        if(!dir.mkdirs())throw new IOException("Cannot create camera folder");
        File target=new File(dir,"capture.jpg");
        if(!target.createNewFile())throw new IOException("Cannot create camera file");
        return target;
    }

    /** Legacy (pre-572, no role manifest) classification only. New exports carry explicit roles:
     *  a file extension alone never makes a preview or maze reference a cutting sheet. */
    static boolean isCutSheet(String name){
        return ExportFileRole.legacy(name).physicalSheet();
    }

    /** True when the archive holds at least one physical sheet, judged by its role manifest
     *  when present (build 572+) and by the conservative legacy rules otherwise. */
    static boolean holdsPhysicalSheets(java.util.zip.ZipFile zip) throws IOException {
        java.util.zip.ZipEntry m=zip.getEntry(ExportManifest.FILENAME);
        if(m!=null){
            try(InputStream in=zip.getInputStream(m)){
                ExportManifest roles=ExportManifest.parse(StagedCutZip.readBounded(in,ExportManifest.MAX_BYTES));
                for(ExportManifest.Entry e:roles.physicalSheets())if(zip.getEntry(e.name)!=null&&e.bytes>0)return true;
                return false;
            }
        }
        java.util.Enumeration<? extends java.util.zip.ZipEntry> all=zip.entries();
        while(all.hasMoreElements())if(isCutSheet(all.nextElement().getName()))return true;
        return false;
    }

    /** Copies selected files of a sealed bundle into a fresh share folder under their published
     *  names (L01-Yellow-FFFF00.svg), proving each copy byte-identical. Nothing kept on failure. */
    static List<File> shareBundleFiles(VerifiedExportBundle bundle,List<ExportManifest.Entry> files,File root) throws IOException {
        if(files==null||files.isEmpty())throw new IOException("Nothing to share");
        for(ExportManifest.Entry e:files)if(!e.role.cutting())throw new IOException("Only cutting files can be shared to a cutter: "+e.name);
        if(!root.isDirectory()&&!root.mkdirs())throw new IOException("Cannot create share folder");
        prune(root,System.currentTimeMillis());
        File share=new File(root,UUID.randomUUID().toString());
        if(!share.mkdirs())throw new IOException("Cannot create share folder");
        List<File> out=new ArrayList<>();Set<String> used=new HashSet<>();boolean ok=false;
        try{
            byte[] buffer=new byte[32768];
            for(ExportManifest.Entry e:files){
                File target=new File(share,flatName(VerifiedExportBundle.publishedName(e),used));
                try(InputStream in=bundle.open(e);FileOutputStream stream=new FileOutputStream(target)){
                    int n;while((n=in.read(buffer))!=-1){
                        if(Thread.currentThread().isInterrupted())throw new IOException("Share preparation cancelled");
                        stream.write(buffer,0,n);
                    }
                }
                if(target.length()!=e.bytes||!e.sha256.equals(VerifiedExportBundle.sha256(target)))
                    throw new IOException("Share copy differs from the verified export: "+e.name);
                out.add(target);
            }
            ok=true;return out;
        }finally{if(!ok)deleteTree(share);}
    }

    /** A single safe path segment; never empty, dot-only, or containing separators. */
    static boolean safeSegment(String part){
        return part!=null&&!part.isEmpty()&&part.length()<=128&&!part.equals(".")&&!part.equals("..")&&
            part.indexOf('/')<0&&part.indexOf('\\')<0&&part.indexOf('\0')<0;
    }

    static File resolve(File root,String... segments) throws IOException {
        if(segments==null||segments.length!=2)throw new IOException("Shared path must be <share>/<file>");
        for(String part:segments)if(!safeSegment(part))throw new IOException("Unsafe shared path");
        File canonicalRoot=root.getCanonicalFile();
        File file=new File(new File(canonicalRoot,segments[0]),segments[1]).getCanonicalFile();
        File parent=file.getParentFile();
        if(parent==null||!canonicalRoot.equals(parent.getParentFile()))throw new IOException("Shared path escapes root");
        return file;
    }

    static String relativePath(File root,File file) throws IOException {
        File canonicalRoot=root.getCanonicalFile(),canonical=file.getCanonicalFile();
        File share=canonical.getParentFile();
        if(share==null||!canonicalRoot.equals(share.getParentFile()))throw new IOException("File is not a shared export");
        return share.getName()+"/"+canonical.getName();
    }

    /** Keeps the sheet's own name (color/layer label), flattened and made filesystem-safe. */
    static String flatName(String entryName,Set<String> used){
        String base=entryName.replace('\\','/');
        base=base.substring(base.lastIndexOf('/')+1).replaceAll("[^A-Za-z0-9 ._()+-]","_").trim();
        if(base.isEmpty()||base.startsWith("."))base="sheet"+base;
        if(base.length()>100){
            int dot=base.lastIndexOf('.');
            String ext=dot>0?base.substring(dot):"";
            base=base.substring(0,100-ext.length())+ext;
        }
        String candidate=base;int n=2;
        while(!used.add(candidate.toLowerCase(Locale.ROOT))){
            int dot=base.lastIndexOf('.');
            candidate=dot>0?base.substring(0,dot)+"-"+n+base.substring(dot):base+"-"+n;n++;
        }
        return candidate;
    }

    /** Extract every SVG/DXF sheet into a fresh share folder. Nothing is kept on failure. */
    static List<File> extractCutSheets(InputStream zipBytes,File root) throws IOException {
        return extractCutShare(zipBytes,root).sheets;
    }

    /** Safety metadata and sheets come from the same read of the saved ZIP. */
    static CutShare extractCutShare(InputStream zipBytes,File root) throws IOException {
        prune(root,System.currentTimeMillis());
        File share=new File(root,UUID.randomUUID().toString());
        if(!share.mkdirs())throw new IOException("Cannot create share folder");
        List<File> sheets=new ArrayList<>();
        File combined=null;
        Set<String> used=new HashSet<>();
        boolean ok=false;long total=0;byte[] buffer=new byte[32768];
        String warning=null,matNote=null;
        ExportManifest roles=null;boolean first=true;
        try(ZipInputStream zip=new ZipInputStream(zipBytes)){
            ZipEntry entry;
            while((entry=zip.getNextEntry())!=null){
                if(Thread.currentThread().isInterrupted())throw new IOException("Share preparation cancelled");
                boolean wasFirst=first;first=false;
                if(entry.isDirectory())continue;
                // Build 572: the role manifest is the first member of new archives; when present it is
                // authoritative and nothing unlisted is ever treated as a sheet.
                if(ExportManifest.FILENAME.equals(entry.getName())){
                    if(!wasFirst||roles!=null)throw new IOException("Export manifest must be the first ZIP member");
                    roles=ExportManifest.parse(StagedCutZip.readBounded(zip,ExportManifest.MAX_BYTES));
                    continue;
                }
                String normalized=entry.getName().replace('\\','/');
                String name=normalized.substring(normalized.lastIndexOf('/')+1);
                ExportFileRole role;
                if(roles!=null){
                    ExportManifest.Entry listed=roles.get(entry.getName());
                    if(listed==null)throw new IOException("ZIP member is not listed in the export manifest");
                    role=listed.role;
                }else role=ExportFileRole.legacy(entry.getName());
                if(UNQUALIFIED.equalsIgnoreCase(name)||MAT_NOTE.equalsIgnoreCase(name)){
                    boolean isWarning=UNQUALIFIED.equalsIgnoreCase(name);
                    if(isWarning?warning!=null:matNote!=null)throw new IOException("Duplicate cut safety report");
                    java.io.ByteArrayOutputStream report=new java.io.ByteArrayOutputStream();
                    int read;
                    while((read=zip.read(buffer))!=-1){
                        if(Thread.currentThread().isInterrupted())throw new IOException("Share preparation cancelled");
                        total+=read;
                        if(report.size()+read>MAX_REPORT_BYTES||total>MAX_TOTAL_BYTES)throw new IOException("Cut safety report too large");
                        report.write(buffer,0,read);
                    }
                    String value=new String(report.toByteArray(),java.nio.charset.StandardCharsets.UTF_8);
                    if(isWarning)warning=value;else matNote=value;
                    continue;
                }
                if(!role.cutting())continue;
                if(role==ExportFileRole.COMBINED_CUT_SVG&&combined!=null)throw new IOException("Duplicate single-upload SVG");
                if(sheets.size()>=MAX_SHEETS)throw new IOException("Too many cut sheets to share");
                File out=new File(share,flatName(entry.getName(),used));
                long size=0;
                try(FileOutputStream stream=new FileOutputStream(out)){
                    int read;
                    while((read=zip.read(buffer))!=-1){
                        if(Thread.currentThread().isInterrupted())throw new IOException("Share preparation cancelled");
                        size+=read;total+=read;
                        if(size>MAX_SHEET_BYTES||total>MAX_TOTAL_BYTES)throw new IOException("Cut sheets too large to share");
                        stream.write(buffer,0,read);
                    }
                }
                if(size==0)throw new IOException("Empty cut sheet in export");
                if(role==ExportFileRole.COMBINED_CUT_SVG)combined=out;else sheets.add(out);
            }
            if(sheets.isEmpty())throw new IOException("Export has no SVG or DXF sheets");
            ok=true;
            return new CutShare(sheets,combined,warning,matNote);
        }finally{if(!ok)deleteTree(share);}
    }

    /** Small text entry (by base name) from a cut ZIP, bounded to 256 KB; null if absent. */
    static String readTextEntry(InputStream zipBytes,String baseName) throws IOException {
        try(ZipInputStream zip=new ZipInputStream(zipBytes)){
            ZipEntry entry;
            while((entry=zip.getNextEntry())!=null){
                String n=entry.getName().replace('\\','/');
                if(entry.isDirectory()||!n.substring(n.lastIndexOf('/')+1).equals(baseName))continue;
                java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();
                byte[] buf=new byte[8192];int read;
                while((read=zip.read(buf))!=-1){out.write(buf,0,read);if(out.size()>256*1024)throw new IOException("Report too large");}
                return new String(out.toByteArray(),java.nio.charset.StandardCharsets.UTF_8);
            }
        }
        return null;
    }

    /** Remove share folders older than a day; receiving apps copy files on import. */
    static int prune(File root,long nowMs){
        File[] shares=root.listFiles();
        int removed=0;
        if(shares!=null)for(File share:shares){
            long age=nowMs-share.lastModified();
            if(age>EXPIRY_MS||age<-EXPIRY_MS){deleteTree(share);removed++;}
        }
        return removed;
    }

    private static void deleteTree(File file){
        File[] children=file.listFiles();
        if(children!=null)for(File child:children)deleteTree(child);
        file.delete();
    }
}
