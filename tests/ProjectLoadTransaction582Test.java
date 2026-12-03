package com.halftonestudio;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.TreeMap;

/**
 * 582 P0: opening a project must not alter the open project's encoded-original
 * cache unless the new load is finally accepted. Faults are injected at every
 * commit phase, both as recoverable I/O errors (immediate rollback) and as
 * simulated process death (no rollback; recover() at next startup).
 */
public final class ProjectLoadTransaction582Test {
    private static final String[] PHASES={
        "journal","backup:editing-archive-original.active","backup:editing-archive-original.png",
        "backup:editing-archive-original.jpg","image","marker"};
    /** Not an IOException/RuntimeException, so begin() cannot roll back: a crash. */
    static final class ProcessDeath extends Error { ProcessDeath(String p){super(p);} }

    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}

    static TreeMap<String,String> snapshot(File dir) throws IOException {
        TreeMap<String,String> out=new TreeMap<>();
        File[] files=dir.listFiles();if(files==null)return out;
        for(File f:files){
            if(f.getName().startsWith("vinyl-archive-original-")&&f.getName().endsWith(".pending"))continue; // staging inputs
            if(f.getName().equals("incoming.bin"))continue;
            out.put(f.getName(),Arrays.toString(Files.readAllBytes(f.toPath())));
        }
        return out;
    }
    static byte[] bytes(int seed){byte[] b=new byte[96];Arrays.fill(b,(byte)seed);b[0]=(byte)(seed+1);return b;}
    static File fresh() throws IOException {return Files.createTempDirectory("vinyl-582-load-txn-").toFile();}
    static void delete(File dir){File[] files=dir.listFiles();if(files!=null)for(File f:files)f.delete();dir.delete();}
    static ProjectEncodedOriginal.Stage stage(File dir,int seed,String suffix) throws IOException {
        File incoming=new File(dir,"incoming.bin");Files.write(incoming.toPath(),bytes(seed));
        try{return ProjectEncodedOriginal.stage(dir,incoming,suffix);}finally{incoming.delete();}
    }
    /** Previously open project: a committed JPEG original. */
    static void seedJpeg(File dir) throws IOException {ProjectEncodedOriginal.commit(dir,stage(dir,3,"jpg"));}
    /** Legacy two-format cache without a marker (ambiguous, must survive verbatim). */
    static void seedLegacyPair(File dir) throws IOException {
        Files.write(new File(dir,"editing-archive-original.png").toPath(),bytes(5));
        Files.write(new File(dir,"editing-archive-original.jpg").toPath(),bytes(6));
    }
    interface Seed { void apply(File dir) throws IOException; }

    static void acceptedCommitReplacesCache() throws Exception {
        File dir=fresh();
        try{
            seedJpeg(dir);
            ProjectEncodedOriginal.Commit c=ProjectEncodedOriginal.begin(dir,stage(dir,9,"png"));
            c.finish();
            File active=ProjectEncodedOriginal.active(dir);
            check(active!=null&&active.getName().endsWith(".png"),"accepted PNG not selected");
            check(Arrays.equals(bytes(9),Files.readAllBytes(active.toPath())),"accepted bytes changed");
            check(!new File(dir,"editing-archive-original.jpg").exists(),"previous JPEG survived acceptance");
            check(snapshot(dir).keySet().equals(new java.util.TreeSet<>(Arrays.asList(
                "editing-archive-original.active","editing-archive-original.png"))),"journal/backups leaked: "+snapshot(dir).keySet());
            c.rollback(); // ended transactions ignore late rollback
            check(ProjectEncodedOriginal.active(dir).getName().endsWith(".png"),"late rollback undid accepted load");
        }finally{delete(dir);}
    }

    static void rejectedLoadRestoresPreviousCache(Seed seed,String label) throws Exception {
        for(String suffix:new String[]{"png","jpg"}){
            File dir=fresh();
            try{
                seed.apply(dir);
                TreeMap<String,String> before=snapshot(dir);
                ProjectEncodedOriginal.Commit c=ProjectEncodedOriginal.begin(dir,stage(dir,11,suffix));
                check(!snapshot(dir).equals(before),label+": begin did not publish the new original");
                c.rollback(); // UI refused (cancel / destroyed / superseded)
                check(snapshot(dir).equals(before),label+"/"+suffix+": rejected load changed cache "+snapshot(dir).keySet());
                c.finish(); // ended transactions ignore late finish
                check(snapshot(dir).equals(before),label+": late finish changed cache");
            }finally{delete(dir);}
        }
    }

    static void ioFaultAtEveryPhaseRollsBack(Seed seed,String label) throws Exception {
        for(String phase:PHASES){
            File dir=fresh();
            try{
                seed.apply(dir);
                TreeMap<String,String> before=snapshot(dir);
                ProjectEncodedOriginal.Stage s=stage(dir,13,"png");
                ProjectEncodedOriginal.faults=p->{if(p.equals(phase))throw new IOException("injected "+p);};
                boolean threw=false;
                try{ProjectEncodedOriginal.begin(dir,s);}catch(IOException expected){threw=true;}
                finally{ProjectEncodedOriginal.faults=null;}
                // Some phases are skipped when that file never existed: no fault, no failure.
                if(threw)check(snapshot(dir).equals(before),label+": I/O fault at "+phase+" changed cache "+snapshot(dir).keySet());
                else ProjectEncodedOriginal.recover(dir);
                s.discard();
            }finally{delete(dir);}
        }
    }

    static void processDeathAtEveryPhaseRecoversAtStartup(Seed seed,String label) throws Exception {
        int crashed=0;
        for(String phase:PHASES){
            File dir=fresh();
            try{
                seed.apply(dir);
                TreeMap<String,String> before=snapshot(dir);
                ProjectEncodedOriginal.Stage s=stage(dir,17,"png");
                ProjectEncodedOriginal.faults=p->{if(p.equals(phase))throw new ProcessDeath(p);};
                boolean died=false;
                try{ProjectEncodedOriginal.begin(dir,s);}catch(ProcessDeath expected){died=true;}
                finally{ProjectEncodedOriginal.faults=null;}
                if(!died)continue;
                crashed++;
                check(new File(dir,"editing-archive-original.txn").isFile(),label+": no journal after crash at "+phase);
                ProjectEncodedOriginal.recover(dir); // next process start
                check(snapshot(dir).equals(before),label+": crash at "+phase+" not recovered "+snapshot(dir).keySet());
                ProjectEncodedOriginal.recover(dir); // idempotent
                check(snapshot(dir).equals(before),label+": second recover changed cache");
            }finally{delete(dir);}
        }
        check(crashed>=3,label+": too few crash phases exercised ("+crashed+")");
    }

    /** Crash after the journal was deleted (commit point) but before backup cleanup. */
    static void crashAfterCommitPointKeepsAcceptedProject() throws Exception {
        File dir=fresh();
        try{
            seedJpeg(dir);
            ProjectEncodedOriginal.begin(dir,stage(dir,19,"png"));
            check(new File(dir,"editing-archive-original.txn").delete(),"journal missing");
            ProjectEncodedOriginal.recover(dir);
            File active=ProjectEncodedOriginal.active(dir);
            check(active!=null&&Arrays.equals(bytes(19),Files.readAllBytes(active.toPath())),"committed load was rolled back");
            check(snapshot(dir).keySet().equals(new java.util.TreeSet<>(Arrays.asList(
                "editing-archive-original.active","editing-archive-original.png"))),"orphan backups survived: "+snapshot(dir).keySet());
        }finally{delete(dir);}
    }

    /** A new load after an interrupted one must first restore, never stack. */
    static void beginRecoversInterruptedTransactionFirst() throws Exception {
        File dir=fresh();
        try{
            seedJpeg(dir);
            TreeMap<String,String> before=snapshot(dir);
            ProjectEncodedOriginal.faults=p->{if(p.equals("image"))throw new ProcessDeath(p);};
            try{ProjectEncodedOriginal.begin(dir,stage(dir,23,"png"));}catch(ProcessDeath expected){}
            finally{ProjectEncodedOriginal.faults=null;}
            ProjectEncodedOriginal.Commit second=ProjectEncodedOriginal.begin(dir,stage(dir,29,"png"));
            second.rollback();
            check(snapshot(dir).equals(before),"stacked transaction lost the original project: "+snapshot(dir).keySet());
        }finally{delete(dir);}
    }

    public static void main(String[] args) throws Exception {
        Seed empty=dir->{},jpeg=ProjectLoadTransaction582Test::seedJpeg,legacy=ProjectLoadTransaction582Test::seedLegacyPair;
        acceptedCommitReplacesCache();
        rejectedLoadRestoresPreviousCache(empty,"no previous original");
        rejectedLoadRestoresPreviousCache(jpeg,"committed JPEG");
        rejectedLoadRestoresPreviousCache(legacy,"legacy dual-format");
        ioFaultAtEveryPhaseRollsBack(empty,"no previous original");
        ioFaultAtEveryPhaseRollsBack(jpeg,"committed JPEG");
        ioFaultAtEveryPhaseRollsBack(legacy,"legacy dual-format");
        processDeathAtEveryPhaseRecoversAtStartup(jpeg,"committed JPEG");
        processDeathAtEveryPhaseRecoversAtStartup(legacy,"legacy dual-format");
        crashAfterCommitPointKeepsAcceptedProject();
        beginRecoversInterruptedTransactionFirst();
        System.out.println("PASS 582 project-load transaction: rollback, every-phase I/O faults, crash recovery, commit point");
    }
}
