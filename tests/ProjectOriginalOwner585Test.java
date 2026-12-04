package com.halftonestudio;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;

/**
 * Build 585 (audit A4): the encoded-original cache is bound to the editor that opened it.
 *
 * A project open commits project B's full-resolution original (journal deleted) and the
 * "encodedProjectOriginal" flag BEFORE the editor that owns them is persisted (the editor JSON
 * autosaves later; the photo is encoded asynchronously). After a process death in that window the
 * restored editor is still project A, and build 584's save gate,
 * {@code requireSelected(dir,true)}, returned B's original, so A's next library revision carried
 * B's photo as its full-resolution source. The import path had the mirror case: the flag was
 * committed false before the new editor existed, so A was restored without its original and the
 * next save silently re-encoded A from the bounded preview bitmap.
 *
 * This drives the real cache transaction and the real startup decision
 * ({@link ProjectEncodedOriginal#restore}) through both windows and the legacy migration.
 * Build 584 has neither the owner nor the restore decision (it does not compile there); the
 * first case also shows 584's call returning the other project's photo.
 */
public final class ProjectOriginalOwner585Test {
    static int checks=0;
    static void check(boolean ok,String what){checks++;if(!ok)throw new AssertionError(what);System.out.println("ok - "+what);}
    static byte[] bytes(int seed){byte[] b=new byte[96];Arrays.fill(b,(byte)seed);b[0]=(byte)(seed+1);return b;}
    static File fresh() throws IOException {return Files.createTempDirectory("vinyl-585-owner-").toFile();}
    static void delete(File dir){File[] files=dir.listFiles();if(files!=null)for(File f:files)f.delete();dir.delete();}
    static ProjectEncodedOriginal.Stage stage(File dir,int seed,String suffix) throws IOException {
        File incoming=new File(dir,"incoming.bin");Files.write(incoming.toPath(),bytes(seed));
        try{return ProjectEncodedOriginal.stage(dir,incoming,suffix);}finally{incoming.delete();}
    }
    /** Opens a project: commits its original with a fresh owner, as the open accept block does. */
    static String open(File dir,int seed) throws IOException {
        String owner=java.util.UUID.randomUUID().toString();
        ProjectEncodedOriginal.begin(dir,stage(dir,seed,"png"),owner).finish();
        return owner;
    }
    static boolean refuses(File dir,ProjectEncodedOriginal.Restored r,String containing){
        try{ProjectEncodedOriginal.requireSelected(dir,r.expected,r.owner);return false;}
        catch(IOException refused){return refused.getMessage().contains(containing);}
    }
    static byte[] saved(File dir,ProjectEncodedOriginal.Restored r) throws IOException {
        File f=ProjectEncodedOriginal.requireSelected(dir,r.expected,r.owner);
        return f==null?null:Files.readAllBytes(f.toPath());
    }

    public static void main(String[] args) throws Exception {
        // 1. Open B over A (A was itself opened from a ZIP); death before B's editor is persisted.
        File dir=fresh();
        try{
            String ownerA=open(dir,11);                  // A open; A's editor persisted with ownerA
            String ownerB=open(dir,22);                  // B open committed (flag=true committed too)
            check(!ownerA.equals(ownerB)&&ProjectEncodedOriginal.owner(dir).equals(ownerB),"cache records the opening project's owner");
            File legacy=ProjectEncodedOriginal.requireSelected(dir,true);
            check(Arrays.equals(Files.readAllBytes(legacy.toPath()),bytes(22)),"584 gate (no owner) hands editor A project B's photo");
            ProjectEncodedOriginal.Restored r=ProjectEncodedOriginal.restore(true,true,ownerA,ProjectEncodedOriginal.owner(dir));
            check(r.expected&&ownerA.equals(r.owner)&&!r.adopt,"restored editor A keeps its own owner");
            check(refuses(dir,r,"belongs to a different project"),"save of A fails closed instead of storing B's photo");
            // Once B's editor is persisted (same edit as its JSON), B saves normally.
            ProjectEncodedOriginal.Restored b=ProjectEncodedOriginal.restore(true,true,ownerB,ProjectEncodedOriginal.owner(dir));
            check(Arrays.equals(saved(dir,b),bytes(22)),"editor B saves B's original");
        }finally{delete(dir);}

        // 2. Open B over a plain photo project A (no encoded original): A saves from its own bitmap.
        dir=fresh();
        try{
            open(dir,33);
            ProjectEncodedOriginal.Restored r=ProjectEncodedOriginal.restore(true,true,"",ProjectEncodedOriginal.owner(dir));
            check(!r.expected&&saved(dir,r)==null,"flag committed by B's open is ignored for A (owner stored with A's editor is empty)");
        }finally{delete(dir);}

        // 3. Import mirror: the flag is committed false, then the cache is cleared asynchronously,
        //    before the new editor is persisted. Restored editor A still owns an encoded original.
        dir=fresh();
        try{
            String ownerA=open(dir,44);
            ProjectEncodedOriginal.Restored r=ProjectEncodedOriginal.restore(false,true,ownerA,ProjectEncodedOriginal.owner(dir));
            check(r.expected,"584 flag=false does not drop A's original requirement");
            check(Arrays.equals(saved(dir,r),bytes(44)),"death before the cache was cleared: A keeps its full-resolution original");
            ProjectEncodedOriginal.clear(dir);
            check(refuses(dir,r,"missing"),"death after the cache was cleared: save fails closed, no silent re-encode of A");
        }finally{delete(dir);}

        // 4. The owner is part of the journalled transaction: rollback and crash recovery restore it.
        dir=fresh();
        try{
            String ownerA=open(dir,55);
            ProjectEncodedOriginal.Commit pending=ProjectEncodedOriginal.begin(dir,stage(dir,66,"jpg"),java.util.UUID.randomUUID().toString());
            pending.rollback();
            check(ProjectEncodedOriginal.owner(dir).equals(ownerA)&&Arrays.equals(Files.readAllBytes(ProjectEncodedOriginal.active(dir).toPath()),bytes(55)),"rollback restores owner and original");
            ProjectEncodedOriginal.faults=phase->{if(phase.equals("owner"))throw new Error("process death at "+phase);};
            try{ProjectEncodedOriginal.begin(dir,stage(dir,77,"png"),java.util.UUID.randomUUID().toString());}catch(Error death){}
            finally{ProjectEncodedOriginal.faults=null;}
            ProjectEncodedOriginal.recover(dir);
            check(ProjectEncodedOriginal.owner(dir).equals(ownerA)&&Arrays.equals(Files.readAllBytes(ProjectEncodedOriginal.active(dir).toPath()),bytes(55)),"death after the owner write recovers the previous owner and original");
            boolean invalid=false;
            try{ProjectEncodedOriginal.begin(dir,stage(dir,88,"png"),"bad owner/../x");}catch(IOException rejected){invalid=true;}
            check(invalid&&ProjectEncodedOriginal.owner(dir).equals(ownerA),"invalid owner rejected before the cache changes");
        }finally{delete(dir);}

        // 5. Legacy migration: a pre-585 editor and cache adopt an owner; a pre-585 editor restored
        //    over a cache that a 585 open already committed fails closed.
        dir=fresh();
        try{
            ProjectEncodedOriginal.commit(dir,stage(dir,99,"png"));    // legacy commit, no owner
            ProjectEncodedOriginal.Restored r=ProjectEncodedOriginal.restore(true,false,"",ProjectEncodedOriginal.owner(dir));
            check(r.expected&&r.owner==null&&r.adopt,"legacy editor + legacy cache: adopt");
            String adopted=ProjectEncodedOriginal.adoptOwner(dir,java.util.UUID.randomUUID().toString());
            check(!adopted.isEmpty()&&adopted.equals(ProjectEncodedOriginal.owner(dir)),"adopted owner recorded");
            check(ProjectEncodedOriginal.adoptOwner(dir,java.util.UUID.randomUUID().toString()).equals(adopted),"adoption never replaces a recorded owner");
            check(Arrays.equals(saved(dir,ProjectEncodedOriginal.restore(true,true,adopted,ProjectEncodedOriginal.owner(dir))),bytes(99)),"adopted editor saves its original");
            open(dir,111);                                               // first 585 open after upgrade
            ProjectEncodedOriginal.Restored stale=ProjectEncodedOriginal.restore(true,false,"",ProjectEncodedOriginal.owner(dir));
            check(!stale.adopt&&refuses(dir,stale,"belongs to a different project"),"legacy editor over a 585-opened cache fails closed");
            check(!ProjectEncodedOriginal.restore(false,false,"",ProjectEncodedOriginal.owner(dir)).expected,"legacy editor without an encoded original");
        }finally{delete(dir);}
        System.out.println("PASS 585 encoded-original owner ("+checks+" checks): open/import death windows fail closed, legacy migration");
    }
}
