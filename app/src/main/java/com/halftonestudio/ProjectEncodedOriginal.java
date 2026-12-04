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
    /** Build 585 (A4): which opened project the cache belongs to (an opaque token the editor
     *  stores beside its own settings). Written inside the same journalled transaction. */
    private static final String OWNER="editing-archive-original.owner";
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
    private static final String[] NAMES={ACTIVE,PNG,JPG,OWNER}; // marker first: fail closed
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

    static Commit begin(File appDir,Stage staged) throws IOException {return begin(appDir,staged,null);}
    /** As {@link #begin(File,Stage)}, recording {@code owner} (585 A4) with the new original. */
    static Commit begin(File appDir,Stage staged,String owner) throws IOException {
        if(staged==null||!staged.pending.isFile())throw new IOException("Original source staging missing");
        if(owner!=null&&!validOwner(owner))throw new IOException("Invalid original cache owner");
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
            if(owner!=null){writeDurably(new File(appDir,OWNER),owner);fault("owner");}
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
        return requireSelected(dir,true,null);
    }
    /**
     * Build 585 (A4): as above, and the cache must belong to the editor's project. {@code owner}
     * is the token the editor stored with its own settings when it opened the project; null means
     * a legacy editor (saved before 585) and skips the check. A project open commits the new
     * original before its editor is persisted, so after a process death in that window the
     * restored editor of the PREVIOUS project would otherwise save the newly opened project's photo
     * as its own full-resolution original.
     */
    static File requireSelected(File dir,boolean expected,String owner) throws IOException {
        if(!expected)return null;
        Provenance state=provenance(dir);
        if(state!=Provenance.SELECTED)throw new IOException(
            "Full-resolution project original is "+state.name().toLowerCase(java.util.Locale.US)+
            "; reopen the original project ZIP before saving to avoid image quality loss");
        if(owner!=null&&!owner.equals(owner(dir)))throw new IOException(
            "Full-resolution project original belongs to a different project (an interrupted open); "+
            "reopen the original project ZIP before saving to avoid saving the wrong photo");
        File chosen=active(dir);
        if(chosen==null||!chosen.isFile())throw new IOException("Original image source cannot be recovered");
        return chosen;
    }
    /** Never written to a cache: a legacy editor restored over another project's cache. */
    static final String UNOWNED_LEGACY_EDITOR="legacy-editor-without-owner";
    /** Startup decision for the restored editor (585 A4). */
    static final class Restored {
        /** Whether saving requires the encoded original. */
        final boolean expected;
        /** Owner the save must find in the cache; null skips the check (legacy, see adopt). */
        final String owner;
        /** Legacy editor and legacy cache: the caller adopts the cache with a new owner. */
        final boolean adopt;
        Restored(boolean expected,String owner,boolean adopt){this.expected=expected;this.owner=owner;this.adopt=adopt;}
    }
    /**
     * @param flag the separately committed "encodedProjectOriginal" preference
     * @param hasOwnerPref whether the editor was persisted by 585 or later (owner stored with it)
     * @param ownerPref that owner ("" when the editor has no encoded original)
     * @param cacheOwner {@link #owner(File)} of the committed cache
     */
    static Restored restore(boolean flag,boolean hasOwnerPref,String ownerPref,String cacheOwner){
        // The owner stored WITH the editor JSON is authoritative: open and import commit the flag
        // before the editor that owns it is persisted.
        if(hasOwnerPref){
            String owner=ownerPref==null?"":ownerPref;
            return new Restored(!owner.isEmpty(),owner,false);
        }
        if(!flag)return new Restored(false,"",false);
        if(cacheOwner==null||cacheOwner.isEmpty())return new Restored(true,null,true);
        // A 585 open committed this cache after the legacy editor was saved and the process died
        // before the new editor was persisted: the cache is another project's. Fail closed.
        return new Restored(true,UNOWNED_LEGACY_EDITOR,false);
    }
    static boolean validOwner(String owner){return owner!=null&&owner.matches("[A-Za-z0-9-]{8,80}");}
    /** The owner token of the committed cache; "" when none was recorded (legacy or none). */
    static String owner(File dir){
        File file=new File(dir,OWNER);
        if(!file.isFile()||file.length()>128)return "";
        try{
            String token=new String(Files.readAllBytes(file.toPath()),java.nio.charset.StandardCharsets.US_ASCII).trim();
            return validOwner(token)?token:"";
        }catch(IOException unreadable){return "";}
    }
    /** Legacy migration (585 A4): a cache committed before owners existed adopts {@code owner}.
     *  Never replaces a recorded owner. Returns the cache's owner afterwards. */
    static String adoptOwner(File dir,String owner) throws IOException {
        String current=owner(dir);
        if(!current.isEmpty()||!validOwner(owner)||provenance(dir)!=Provenance.SELECTED||new File(dir,JOURNAL).exists())return current;
        writeDurably(new File(dir,OWNER),owner);
        return owner(dir);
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
        new File(dir,ACTIVE).delete();new File(dir,PNG).delete();new File(dir,JPG).delete();new File(dir,OWNER).delete();
        new File(dir,JOURNAL).delete();for(String name:NAMES)new File(dir,name+BACKUP).delete();
    }
    static String zipName(File file){return file!=null&&file.getName().endsWith(".jpg")?"original.jpg":"original.png";}
    static InputStream open(File file) throws IOException{return Files.newInputStream(file.toPath());}
}
