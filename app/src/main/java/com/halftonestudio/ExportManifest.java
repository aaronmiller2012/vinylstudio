package com.halftonestudio;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Build 572 {@code export-manifest.csv}: the authoritative file-role list of a cut export.
 * It is the FIRST member of every new cut ZIP so streaming readers learn every role before the
 * files arrive. Every other member must be listed with its exact size and SHA-256.
 * The legacy {@code layer-manifest.csv} is unchanged and still written for older readers.
 */
final class ExportManifest {
    static final String FILENAME="export-manifest.csv";
    static final String HEADER="file,role,bytes,sha256,physical_order,color_hex";
    static final int MAX_BYTES=256*1024;
    /** Same bound the pre-572 cut ZIP verifier enforced (96 members including this manifest). */
    static final int MAX_ENTRIES=96;

    static final class Entry {
        final String name;final ExportFileRole role;final long bytes;final String sha256;
        /** Bottom-to-top physical order (1 = applied first); 0 for non-sheets. */
        final int order;
        /** 0xRRGGBB, or -1 when not a sheet. */
        final int rgb;
        Entry(String name,ExportFileRole role,long bytes,String sha256,int order,int rgb){
            this.name=name;this.role=role;this.bytes=bytes;this.sha256=sha256;this.order=order;this.rgb=rgb;
        }
        String csv(){
            return name+","+role.token+","+bytes+","+sha256+","+order+","+(rgb<0?"":String.format(Locale.US,"%06X",rgb&0xffffff));
        }
    }

    final Map<String,Entry> entries;
    private ExportManifest(Map<String,Entry> entries){this.entries=Collections.unmodifiableMap(entries);}

    static String write(List<Entry> list){
        StringBuilder out=new StringBuilder(HEADER).append('\n');
        for(Entry e:list)out.append(e.csv()).append('\n');
        return out.toString();
    }

    Entry get(String name){return entries.get(name);}

    static ExportManifest parse(byte[] bytes) throws IOException {
        if(bytes==null||bytes.length==0||bytes.length>MAX_BYTES)throw new IOException("Export manifest missing or oversized");
        String[] lines=new String(bytes,StandardCharsets.UTF_8).split("\\r?\\n");
        if(lines.length<2||!HEADER.equals(lines[0]))throw new IOException("Export manifest header is invalid");
        Map<String,Entry> map=new LinkedHashMap<>();
        for(int i=1;i<lines.length;i++){
            if(lines[i].isEmpty())continue;
            String[] f=lines[i].split(",",-1);
            if(f.length!=6)throw new IOException("Export manifest row "+i+" is malformed");
            if(!VerifiedExportBundle.safeName(f[0]))throw new IOException("Export manifest names an unsafe file");
            ExportFileRole role;
            try{role=ExportFileRole.parse(f[1]);}catch(IllegalArgumentException bad){throw new IOException(bad.getMessage());}
            long bytesValue;int order,rgb;
            try{
                bytesValue=Long.parseLong(f[2]);order=Integer.parseInt(f[4]);
                rgb=f[5].isEmpty()?-1:Integer.parseInt(f[5],16);
            }catch(NumberFormatException bad){throw new IOException("Export manifest row "+i+" has invalid numbers");}
            if(bytesValue<0||!f[3].matches("[0-9a-f]{64}"))throw new IOException("Export manifest row "+i+" has invalid size or hash");
            if(map.put(f[0].toLowerCase(Locale.ROOT),new Entry(f[0],role,bytesValue,f[3],order,rgb))!=null)
                throw new IOException("Export manifest lists a file twice: "+f[0]);
            if(map.size()>MAX_ENTRIES)throw new IOException("Export manifest lists too many files");
        }
        // Re-key by exact name now that case-insensitive duplicates are excluded.
        Map<String,Entry> exact=new LinkedHashMap<>();
        for(Entry e:map.values())exact.put(e.name,e);
        return new ExportManifest(exact);
    }

    List<Entry> physicalSheets(){
        List<Entry> out=new ArrayList<>();
        for(Entry e:entries.values())if(e.role.physicalSheet())out.add(e);
        return out;
    }
}
