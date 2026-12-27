package com.halftonestudio;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Build 572: what "Send to Cricut" hands over, and the honest instructions around it.
 *
 * <p>Cricut documents one Android route for user files: Upload → Upload Image → Browse files.
 * It documents no share-sheet or "Open with" import, and Design Space for Android does not accept
 * DXF. VinylStudio therefore always saves the verified SVGs to Downloads first; a direct share is
 * attempted only when the installed Design Space actually declares an SVG share target, and even
 * then the result is reported as "sent", never as "imported".
 *
 * <p>Exactly one representation is handed over: the single-upload SVG when it qualified, otherwise
 * the separate layer SVGs in bottom-to-top order. Never both (that would duplicate the artwork).
 */
final class CricutHandoff {
    /** Package id of Cricut Design Space on Google Play. */
    static final String DESIGN_SPACE_PACKAGE="com.cricut.designspace";

    private CricutHandoff(){}

    static final class Plan {
        final List<ExportManifest.Entry> files;
        final boolean singleUpload;
        /** Why a single-upload SVG is not used (null when it is, or for a one-layer export). */
        final String singleUnavailable;
        /** Layers sharing a color: Design Space puts same-colored objects on one mat. */
        final List<String> sharedColors;
        Plan(List<ExportManifest.Entry> files,boolean single,String unavailable,List<String> shared){
            this.files=Collections.unmodifiableList(files);this.singleUpload=single;
            this.singleUnavailable=unavailable;this.sharedColors=Collections.unmodifiableList(shared);
        }
    }

    /** @throws IllegalStateException for DXF or inspection-only bundles (never sent to a cutter). */
    static Plan plan(VerifiedExportBundle bundle,String skippedNote){
        if(!bundle.qualified())throw new IllegalStateException("Inspection-only cut files are never sent to a cutter. Save the cut ZIP for review instead.");
        if(bundle.dxf())throw new IllegalStateException("Design Space for Android imports SVG, not DXF. Choose the Cricut output to make SVGs.");
        List<ExportManifest.Entry> sheets=bundle.physicalSheets();
        List<String> shared=sharedColors(sheets);
        ExportManifest.Entry combined=bundle.combined();
        if(combined!=null&&sheets.size()>1&&shared.isEmpty())
            return new Plan(Collections.singletonList(combined),true,null,shared);
        String reason=null;
        if(sheets.size()>1){
            if(combined!=null&&!shared.isEmpty())reason="Two or more layers share a color, and Design Space would merge them onto one mat.";
            else reason=firstLine(skippedNote);
            if(reason==null)reason="A single-upload SVG was not made for this export.";
        }
        return new Plan(new ArrayList<>(sheets),false,reason,shared);
    }

    static List<String> sharedColors(List<ExportManifest.Entry> sheets){
        Map<Integer,List<Integer>> byColor=new LinkedHashMap<>();
        for(ExportManifest.Entry e:sheets)byColor.computeIfAbsent(e.rgb,k->new ArrayList<>()).add(e.order);
        List<String> out=new ArrayList<>();
        for(Map.Entry<Integer,List<Integer>> c:byColor.entrySet())if(c.getValue().size()>1){
            StringBuilder s=new StringBuilder();
            for(int order:c.getValue())s.append(s.length()==0?"":" and ").append(String.format(Locale.US,"L%02d",order));
            out.add(s+" (#"+String.format(Locale.US,"%06X",c.getKey()&0xffffff)+")");
        }
        return out;
    }

    /** Steps shown after the files are saved; {@code folder} is the user-visible folder they are in. */
    static String instructions(Plan plan,String folder,boolean marks){
        StringBuilder s=new StringBuilder();
        int n=plan.files.size();
        if(plan.singleUpload)s.append("Saved one SVG containing all layers to ").append(folder).append(".\n\n");
        else s.append("Saved ").append(MultiFilePublisher.count(n,"SVG")).append(" to ").append(folder).append(".\n\n");
        s.append("In Design Space: Upload → Upload Image → Browse files, go to ").append(folder).append(", open the file");
        s.append(plan.singleUpload||n==1?", then Upload.\n":"s one at a time (L01 first), then Upload each.\n");
        s.append("Keep the uploaded size. Do not resize or Attach different layers together.");
        if(plan.singleUpload)s.append(" Design Space shows the layers as one group; each color is cut on its own mat.");
        s.append(marks?"\nEach layer carries its own registration marks: cut and keep them, and line them up when applying the layers in order. In the mat preview, check that each layer still has its marks in place; if they moved, use Attach on that one layer and its marks only.":"\nRegistration marks are off: align layers by eye.");
        if(!plan.singleUpload&&plan.singleUnavailable!=null)s.append("\n\nOne-upload SVG unavailable: ").append(plan.singleUnavailable);
        if(!plan.sharedColors.isEmpty())s.append("\n\nSame color on several layers: ").append(String.join("; ",plan.sharedColors))
            .append(". Design Space puts same-colored layers on one mat; cut them in separate Make sessions.");
        return s.toString();
    }

    private static String firstLine(String note){
        if(note==null)return null;
        String[] lines=note.split("\\r?\\n");
        return lines.length>1&&!lines[1].trim().isEmpty()?lines[1].trim():null;
    }
}
