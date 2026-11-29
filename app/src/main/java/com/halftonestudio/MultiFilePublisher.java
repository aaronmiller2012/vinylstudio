package com.halftonestudio;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Build 572: publishes files of a sealed {@link VerifiedExportBundle} to a user-visible destination
 * (MediaStore Downloads, a remembered document folder, ...) one by one, and proves every saved
 * file by reading it back and comparing SHA-256 and size with the verified bundle.
 *
 * <p>Android providers cannot commit several documents atomically, so this never claims to. It
 * tracks exactly which files THIS operation created: a file that failed mid-write or failed
 * read-back is discarded, files that were already proven are kept and reported, and nothing
 * else in the destination is ever touched.
 */
final class MultiFilePublisher {
    private MultiFilePublisher(){}

    /** A place that can create NEW documents. Implementations must never overwrite existing ones. */
    interface Destination {
        /** User-facing location, e.g. "Download/VinylStudio/Rose". Never a private path. */
        String label();
        /** Free bytes at the destination, or -1 when the provider cannot tell. */
        default long freeBytes(){return -1;}
        Target create(String displayName,String mimeType) throws IOException;
    }
    /** One document created by this operation. */
    interface Target {
        String name();
        OutputStream openOutput() throws IOException;
        InputStream openInput() throws IOException;
        /** Makes the finished, verified document visible (e.g. clears MediaStore IS_PENDING). */
        default void commit() throws IOException {}
        /** Removes this incomplete document. Best effort; must not throw. */
        void discard();
    }

    static final class Outcome {
        final String destination;
        final List<String> requested, saved;
        final String failedFile;
        final Exception error;
        final boolean cancelled;
        Outcome(String destination,List<String> requested,List<String> saved,String failedFile,Exception error,boolean cancelled){
            this.destination=destination;this.requested=Collections.unmodifiableList(requested);
            this.saved=Collections.unmodifiableList(saved);this.failedFile=failedFile;this.error=error;this.cancelled=cancelled;
        }
        boolean complete(){return error==null&&!cancelled&&saved.size()==requested.size();}
        boolean partial(){return !saved.isEmpty()&&!complete();}
        /** One short sentence for the user; never reports success for incomplete output. */
        String message(String kind){
            int n=requested.size();
            if(complete())return count(saved.size(),kind)+" saved to "+destination+".";
            String reason=error==null?"":" "+ExportFailureText.publication(error);
            if(cancelled&&saved.isEmpty())return "Export cancelled. No files were saved.";
            if(saved.isEmpty())return "No files were saved."+reason;
            return capital(word(saved.size()))+" of "+word(n)+(saved.size()==1?" files was":" files were")+" saved to "+destination+
                ". The remaining files could not be written."+reason;
        }
    }

    /** Publishes {@code files} in order; stops at the first failure. Runs on a disk thread. */
    static Outcome publish(VerifiedExportBundle bundle,List<ExportManifest.Entry> files,Destination destination){
        return publish(bundle,files,destination,()->false);
    }
    /** @param cancelled polled between blocks; a cancelled file is discarded, proven ones are kept. */
    static Outcome publish(VerifiedExportBundle bundle,List<ExportManifest.Entry> files,Destination destination,
                           java.util.function.BooleanSupplier cancelled){
        List<String> requested=new ArrayList<>(),saved=new ArrayList<>();
        List<String> names=new ArrayList<>();
        java.util.Set<String> used=new java.util.HashSet<>();
        long total=0;
        for(ExportManifest.Entry e:files){
            String name=SharedExportFiles.flatName(VerifiedExportBundle.publishedName(e),used);
            requested.add(name);names.add(name);total+=e.bytes;
        }
        String label=destination.label();
        try{
            if(files.isEmpty())throw new IOException("Nothing to save");
            if(!bundle.qualified())throw new IOException("Inspection-only export cannot be published as cutting files");
            for(ExportManifest.Entry e:files)if(!bundle.entries().contains(e))throw new IOException("File is not part of this verified export");
            for(ExportManifest.Entry e:files)if(!e.role.cutting())throw new IOException("Only cutting files can be saved here: "+e.name);
            bundle.verifyIntegrity();
            long free=destination.freeBytes();
            // Margin for provider metadata and filesystem blocks.
            if(free>=0&&free<total+total/10+64*1024)throw new InsufficientSpace();
        }catch(IOException|RuntimeException early){return new Outcome(label,requested,saved,null,early,false);}
        for(int i=0;i<files.size();i++){
            ExportManifest.Entry e=files.get(i);
            if(cancelled.getAsBoolean()||Thread.currentThread().isInterrupted())return new Outcome(label,requested,saved,null,null,true);
            Target target=null;
            try{
                target=destination.create(names.get(i),SharedExportFiles.mimeType(names.get(i)));
                if(target==null)throw new IOException("Selected storage location is unavailable");
                MessageDigest written=VerifiedExportBundle.sha256();long size=0;
                try(InputStream in=bundle.open(e);OutputStream out=target.openOutput()){
                    if(out==null)throw new IOException("Selected storage location is unavailable");
                    byte[] block=new byte[32768];int n;
                    while((n=in.read(block))!=-1){
                        requireNotCancelled(cancelled);
                        out.write(block,0,n);written.update(block,0,n);size+=n;
                    }
                    out.flush();
                }
                if(size!=e.bytes||!e.sha256.equals(VerifiedExportBundle.hex(written.digest())))
                    throw new IOException("Export files changed while saving");
                requireNotCancelled(cancelled);
                verifyReadBack(target,e,cancelled);
                requireNotCancelled(cancelled);
                target.commit();
                saved.add(target.name()==null?names.get(i):target.name());
            }catch(java.io.InterruptedIOException stop){
                if(target!=null)target.discard();
                return new Outcome(label,requested,saved,names.get(i),null,true);
            }catch(IOException|RuntimeException failure){
                if(target!=null)target.discard();
                return new Outcome(label,requested,saved,names.get(i),failure,false);
            }
        }
        return new Outcome(label,requested,saved,null,null,false);
    }

    /** Reads the provider's persisted copy back; zero-length, truncated or altered output fails. */
    static void verifyReadBack(Target target,ExportManifest.Entry e) throws IOException {
        verifyReadBack(target,e,()->false);
    }
    private static void requireNotCancelled(java.util.function.BooleanSupplier cancelled) throws java.io.InterruptedIOException {
        if(cancelled.getAsBoolean()||Thread.currentThread().isInterrupted())
            throw new java.io.InterruptedIOException("Export cancelled");
    }
    private static void verifyReadBack(Target target,ExportManifest.Entry e,java.util.function.BooleanSupplier cancelled) throws IOException {
        MessageDigest saved=VerifiedExportBundle.sha256();long size=0;
        try(InputStream in=target.openInput()){
            if(in==null)throw new ReadBackFailed("Saved file cannot be read back for verification");
            byte[] block=new byte[32768];int n;
            while((n=in.read(block))!=-1){
                requireNotCancelled(cancelled);
                size+=n;if(size>e.bytes)throw new ReadBackFailed("Saved file is larger than the verified file");
                saved.update(block,0,n);
            }
        }
        if(size==0)throw new ReadBackFailed("Saved file is empty");
        if(size!=e.bytes)throw new ReadBackFailed("Saved file is truncated");
        if(!e.sha256.equals(VerifiedExportBundle.hex(saved.digest())))throw new ReadBackFailed("Saved file differs from the verified file");
    }

    static final class InsufficientSpace extends IOException {
        InsufficientSpace(){super("Insufficient space to save cutting files");}
    }
    static final class ReadBackFailed extends IOException {
        ReadBackFailed(String m){super(m);}
    }

    static String count(int n,String kind){return n+" "+kind+(n==1?"":"s");}
    private static final String[] WORDS={"zero","one","two","three","four","five","six","seven","eight","nine","ten","eleven","twelve"};
    static String word(int n){return n>=0&&n<WORDS.length?WORDS[n]:Integer.toString(n);}
    private static String capital(String s){return s.isEmpty()?s:s.substring(0,1).toUpperCase(Locale.ROOT)+s.substring(1);}
}
