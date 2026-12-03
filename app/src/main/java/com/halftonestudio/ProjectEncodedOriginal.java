package com.halftonestudio;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/** Encoded archive-original cache; project reopening must never downgrade the
 * original entry to a sampled display preview on the next project save.
 * This is intentionally independent of Android's Bitmap decoder.
 */
final class ProjectEncodedOriginal {
    private static final String PNG="editing-archive-original.png";
    private static final String JPG="editing-archive-original.jpg";
    private static final String ACTIVE="editing-archive-original.active";
    private ProjectEncodedOriginal(){}
    static final class Stage {
        final File pending;final String suffix;
        Stage(File pending,String suffix){this.pending=pending;this.suffix=suffix;}
        void discard(){pending.delete();}
    }
    static Stage stage(File appDir,byte[] encoded) throws IOException {
        String suffix=ProjectImageSignature.format(encoded);
        if(encoded.length>ProjectArchiveReader.MAX_IMAGE_ENTRY)
            throw new IOException("Original image exceeds project limit");
        File staged=File.createTempFile("vinyl-archive-original-",".pending",appDir);
        try(FileOutputStream out=new FileOutputStream(staged)){
            out.write(encoded);out.getFD().sync();
        }catch(IOException failure){staged.delete();throw failure;}
        return new Stage(staged,suffix);
    }
    /** v3 streaming equivalent: no 32 MB intermediate byte[] on project open. */
    static Stage stage(File appDir,File verifiedImage,String suffix) throws IOException {
        if(verifiedImage==null||!verifiedImage.isFile()||
                verifiedImage.length()<32||verifiedImage.length()>ProjectArchiveReader.MAX_IMAGE_ENTRY||
                !("png".equals(suffix)||"jpg".equals(suffix)))
            throw new IOException("Verified encoded project original is unavailable");
        File staged=File.createTempFile("vinyl-archive-original-",".pending",appDir);
        try(java.io.InputStream in=new java.io.BufferedInputStream(new java.io.FileInputStream(verifiedImage));
            FileOutputStream out=new FileOutputStream(staged)){
            byte[] buffer=new byte[32768];int n;long count=0;
            while((n=in.read(buffer))!=-1){
                if(Thread.currentThread().isInterrupted())throw new IOException("Project open canceled");
                count+=n;if(count>ProjectArchiveReader.MAX_IMAGE_ENTRY)
                    throw new IOException("Project original exceeds size limit");
                out.write(buffer,0,n);
            }
            if(count!=verifiedImage.length())throw new IOException("Project original changed during staging");
            out.getFD().sync();
        }catch(IOException|RuntimeException failure){staged.delete();throw failure;}
        return new Stage(staged,suffix);
    }
    /** Immediate, non-revocable commit (tests and callers that accept at once). */
    static void commit(File appDir,Stage staged) throws IOException {
        begin(appDir,staged).finish();
    }

    // ---- Recoverable commit -------------------------------------------------
    // Project open publishes the new original BEFORE the UI has finally accepted
    // the load. Until finish(), the previous project's cache is kept in
    // *.rollback files and a journal names which of them existed. rollback(),
    // or recover() after process death, restores the previous cache exactly.
    private static final String JOURNAL="editing-archive-original.txn";
    private static final String BACKUP=".rollback";
    private static final String[] NAMES={ACTIVE,PNG,JPG}; // marker first: fail closed
    /** Test hook: throws at a named phase to prove every partial state recovers. */
    interface FaultInjector { void at(String phase) throws IOException; }
    static volatile FaultInjector faults=null;
    private static void fault(String phase) throws IOException {
        FaultInjector hook=faults;if(hook!=null)hook.at(phase);
    }

    /** An in-flight cache replacement. Exactly one of finish()/rollback() ends it. */
    static final class Commit {
        private final File dir;private boolean ended;
        private Commit(File dir){this.dir=dir;}
        /** Accept: the previous project's cache is discarded. */
        synchronized void finish() throws IOException {
            if(ended)return;ended=true;
            File journal=new File(dir,JOURNAL);
            // Deleting the journal is the commit point; leftovers are orphans.
            if(journal.exists()&&!journal.delete())throw new IOException("Original cache journal cannot be closed");
            for(String name:NAMES)new File(dir,name+BACKUP).delete();
        }
        /** Reject: restore the previous project's cache byte-for-byte. */
        synchronized void rollback() throws IOException {
            if(ended)return;ended=true;
            recover(dir);
        }
    }

    static Commit begin(File appDir,Stage staged) throws IOException {
        if(staged==null||!staged.pending.isFile())throw new IOException("Original source staging missing");
        recover(appDir); // never stack on an interrupted transaction
        StringBuilder existed=new StringBuilder();
        for(String name:NAMES)if(new File(appDir,name).exists())existed.append(name).append('\n');
        writeDurably(new File(appDir,JOURNAL),existed.toString());
        Commit commit=new Commit(appDir);
        try{
            fault("journal");
            for(String name:NAMES){
                File live=new File(appDir,name);
                if(live.exists())move(live,new File(appDir,name+BACKUP));
                fault("backup:"+name);
            }
            File target=new File(appDir,"png".equals(staged.suffix)?PNG:JPG);
            move(staged.pending,target);
            fault("image");
            // The committed format is an explicit revision decision. An older PNG
            // must never win over a newer JPEG if the process dies before cleanup.
            writeDurably(new File(appDir,ACTIVE),staged.suffix);
            fault("marker");
        }catch(IOException|RuntimeException failure){
            try{commit.rollback();}
            catch(IOException rollbackFailure){failure.addSuppressed(rollbackFailure);}
            throw failure;
        }
        return commit;
    }

    /** Roll back an interrupted transaction (journal present) or drop orphaned
     * backups from one that already committed. Idempotent; safe at every startup. */
    static void recover(File dir) throws IOException {
        File journal=new File(dir,JOURNAL);
        if(!journal.isFile()){
            for(String name:NAMES)new File(dir,name+BACKUP).delete();
            return;
        }
        java.util.Set<String> existed=new java.util.HashSet<>(java.util.Arrays.asList(
            new String(Files.readAllBytes(journal.toPath()),java.nio.charset.StandardCharsets.US_ASCII).split("\n")));
        IOException failure=null;
        for(String name:NAMES){
            File live=new File(dir,name),backup=new File(dir,name+BACKUP);
            try{
                if(existed.contains(name)){
                    // No backup yet means the original was never moved aside.
                    if(backup.exists())move(backup,live);
                }else if(live.exists()&&!live.delete())
                    throw new IOException("Uncommitted original cache file cannot be removed: "+name);
            }catch(IOException error){if(failure==null)failure=error;else failure.addSuppressed(error);}
        }
        // Keep the journal if anything failed, so the next recover() retries.
        if(failure!=null)throw failure;
        if(!journal.delete())throw new IOException("Original cache journal cannot be removed");
    }

    private static void move(File from,File to) throws IOException {
        try{Files.move(from.toPath(),to.toPath(),
                StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}
        catch(AtomicMoveNotSupportedException unsupported){
            Files.move(from.toPath(),to.toPath(),StandardCopyOption.REPLACE_EXISTING);
        }
    }
    private static void writeDurably(File target,String text) throws IOException {
        File temp=File.createTempFile("vinyl-source-choice-",".pending",target.getParentFile());
        try{
            try(FileOutputStream out=new FileOutputStream(temp)){
                out.write(text.getBytes(java.nio.charset.StandardCharsets.US_ASCII));
                out.getFD().sync();
            }
            move(temp,target);
        }finally{temp.delete();}
    }
    enum Provenance { SELECTED, MISSING, AMBIGUOUS, CORRUPT }
    static Provenance provenance(File dir){
        File png=new File(dir,PNG),jpg=new File(dir,JPG),marker=new File(dir,ACTIVE);
        if(marker.exists()){
            if(!marker.isFile())return Provenance.CORRUPT;
            try{
                String choice=new String(Files.readAllBytes(marker.toPath()),java.nio.charset.StandardCharsets.US_ASCII);
                if(!"png".equals(choice)&&!"jpg".equals(choice))return Provenance.CORRUPT;
                File selected="png".equals(choice)?png:jpg;
                return selected.isFile()&&selected.length()>0?Provenance.SELECTED:Provenance.CORRUPT;
            }catch(IOException error){return Provenance.CORRUPT;}
        }
        if(png.isFile()&&jpg.isFile())return Provenance.AMBIGUOUS;
        if(png.isFile()||jpg.isFile())return Provenance.SELECTED;
        return Provenance.MISSING;
    }
    /** Fail closed if a project was opened from an encoded original. A null
     * fallback would re-encode the downsampled display bitmap and silently
     * discard its source fidelity in the next ZIP. Never guess by file mtime.
     */
    static File requireSelected(File dir,boolean expected) throws IOException {
        if(!expected)return null;
        Provenance state=provenance(dir);
        if(state!=Provenance.SELECTED)throw new IOException(
            "Full-resolution project original is "+state.name().toLowerCase(java.util.Locale.US)+
            "; reopen the original project ZIP before saving to avoid image quality loss");
        File chosen=active(dir);
        if(chosen==null||!chosen.isFile())throw new IOException("Original image source cannot be recovered");
        return chosen;
    }
    static File active(File dir){
        File png=new File(dir,PNG),jpg=new File(dir,JPG),marker=new File(dir,ACTIVE);
        if(marker.isFile())try{
            String format=new String(Files.readAllBytes(marker.toPath()),java.nio.charset.StandardCharsets.US_ASCII);
            File selected="png".equals(format)?png:"jpg".equals(format)?jpg:null;
            return selected!=null&&selected.isFile()?selected:null;
        }catch(IOException ignored){return null;}
        // Legacy migration: one file is unambiguous, but choosing between
        // two formats by mtime or extension would silently corrupt provenance.
        if(png.isFile()&&jpg.isFile())return null;
        return png.isFile()?png:jpg.isFile()?jpg:null;
    }
    static void clear(File dir){
        new File(dir,ACTIVE).delete();new File(dir,PNG).delete();new File(dir,JPG).delete();
        new File(dir,JOURNAL).delete();for(String name:NAMES)new File(dir,name+BACKUP).delete();
    }
    static String zipName(File file){return file!=null&&file.getName().endsWith(".jpg")?"original.jpg":"original.png";}
    static InputStream open(File file) throws IOException{return Files.newInputStream(file.toPath());}
}
