package com.halftonestudio;

import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Build 572: where export producers write their files, each with an explicit {@link ExportFileRole}.
 * Production writes into a disk-backed {@link VerifiedExportBundle}; the ZIP is just one way of
 * publishing that bundle. {@link #zip} keeps the pre-572 direct-to-ZIP behavior for callers and
 * tests that still stream straight into an archive.
 */
interface ExportEntrySink {
    /** Opens a new member; the caller must close the stream before opening the next one. */
    OutputStream open(String name,ExportFileRole role) throws IOException;

    /** Physical metadata for a sheet already written with {@link #open}: bottom-to-top order and color. */
    default void describeSheet(String name,int physicalOrder,int rgb){}

    default void put(String name,ExportFileRole role,byte[] bytes) throws IOException {
        try(OutputStream out=open(name,role)){out.write(bytes);}
    }
    default void putText(String name,ExportFileRole role,String text) throws IOException {
        put(name,role,text.getBytes(StandardCharsets.UTF_8));
    }

    /** Pre-572 adapter: roles are not recorded; the archive is classified by legacy rules. */
    static ExportEntrySink zip(ZipOutputStream zip){
        return (name,role)->{
            zip.putNextEntry(new ZipEntry(name));
            return new FilterOutputStream(zip){
                @Override public void write(byte[] b,int off,int len) throws IOException {out.write(b,off,len);}
                @Override public void close() throws IOException {zip.closeEntry();}
            };
        };
    }
}
