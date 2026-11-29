package com.halftonestudio;

import java.io.File;
import java.io.IOException;

/**
 * Build 572: one prepared export — the sealed {@link VerifiedExportBundle} and, only when a cut ZIP
 * is being saved, the verified ZIP staged from it. Built on a worker thread; owned by the UI
 * thread once offered. Every destination publishes {@link #bundle}; nothing is re-rendered.
 */
final class PreparedExport implements AutoCloseable {
    final VerifiedExportBundle bundle;
    private StagedCutZip zip;
    /** Inspection findings carried by the standard path (0 when qualified). */
    final int critical, narrow, unverified;

    PreparedExport(VerifiedExportBundle bundle,StagedCutZip zip,int critical,int narrow,int unverified){
        this.bundle=bundle;this.zip=zip;this.critical=critical;this.narrow=narrow;this.unverified=unverified;
    }

    /** Seals the builder; stages the ZIP too when that is the requested destination. */
    static PreparedExport seal(VerifiedExportBundle.Builder builder,boolean stageZip,File cache) throws IOException {
        return seal(builder,stageZip,cache,0,0,0);
    }
    static PreparedExport seal(VerifiedExportBundle.Builder builder,boolean stageZip,File cache,
                               int critical,int narrow,int unverified) throws IOException {
        VerifiedExportBundle bundle=builder.seal();
        try{
            return new PreparedExport(bundle,stageZip?StagedCutZip.from(bundle,cache):null,critical,narrow,unverified);
        }catch(IOException|RuntimeException failure){bundle.close();throw failure;}
    }

    boolean qualified(){return bundle.qualified()&&critical+narrow+unverified==0;}
    int sheets(){return bundle.physicalSheets().size();}

    synchronized StagedCutZip zip(){return zip;}
    /** Builds (or returns) the verified cut ZIP from the same bundle. Disk thread only. */
    synchronized StagedCutZip stageZip(File cache) throws IOException {
        if(zip==null)zip=StagedCutZip.from(bundle,cache);
        return zip;
    }
    /** Releases the staged ZIP (the bundle can rebuild it); the bundle stays usable. */
    synchronized void releaseZip(){if(zip!=null){zip.close();zip=null;}}

    @Override public synchronized void close(){releaseZip();bundle.close();}
}
