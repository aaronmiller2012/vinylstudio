package com.halftonestudio;

import java.io.IOException;
import java.io.OutputStream;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CancellationException;
import java.util.function.BooleanSupplier;

/**
 * Build 572: the production assembly of a suite-style export (every {@link VinylStyleSuite} style,
 * including the eight portrait mazes), moved out of StudioActivity.exportNewStyle unchanged so
 * host tests run the SAME code the app runs. It writes the physical sheets through
 * {@link CutSheetZipWriter} and every auxiliary file with an explicit role.
 */
final class SuiteExportWriter {
    private SuiteExportWriter(){}

    /** Writes an opted-in source photo (Android: Bitmap.compress). */
    interface PhotoWriter {void write(OutputStream out) throws IOException;}

    static final class Params {
        int style, device, markStyle, mazeMountingColor;
        String mat;
        float minCut, minGap, markSize, clearance;
        boolean marks, circleCrop, acknowledged, sourceFindings;
        float[][] manualMarks;
        StyleKit.Result cut;
        SuiteCutStage cutStage;
        AutoSilhouetteUnderlay.Output base;
        List<StyleCutGeometryPreflight.Warning> geometryWarnings=java.util.Collections.emptyList();
        PhotoWriter sourcePhoto;
        /** Build 585 (B6): final-sheet findings, filled by write() for the sealed bundle. */
        int foundCritical, foundNarrow, foundUnverified;
        BooleanSupplier cancelled=()->false;
    }

    static String autoBaseFilename(AutoSilhouetteUnderlay.Output base){
        return String.format(Locale.US,"01-solid-snip-%06x.svg",base.color&0xffffff);
    }
    static String safeName(String raw){
        String cleaned=(raw==null?"layer":raw).replaceAll("[^A-Za-z0-9_-]","-").toLowerCase(Locale.US);
        return cleaned.isEmpty()?"layer":cleaned;
    }
    static String colorHex(int color){return String.format(Locale.US,"#%06X",color&0xffffff);}

    /** @return the number of physical sheets written. */
    static int write(ExportEntrySink zip,Params p) throws IOException {
        final StyleKit.Result cut=p.cut;final int style=p.style;final boolean marks=p.marks;
        final CutSheetZipWriter cuts=new CutSheetZipWriter(zip,p.device,p.minCut,p.minGap,p.acknowledged).selectMat(p.mat);
        // A reviewed SOURCE preflight warning remains unqualified even
        // when the final-sheet geometry has no additional findings.
        cuts.noteSourceFindings(p.sourceFindings);
        StringBuilder manifest=new StringBuilder("order,file,color_hex,closed_cuts,pen_paths,registration_marks\n");
        int exported=0;
        final AutoSilhouetteUnderlay.Output base=p.base;
        if(base!=null){String svg=base.svg();CutSvgCompatibility.verify(svg,p.device);
            cuts.put(autoBaseFilename(base),svg);
            manifest.append("1,").append(autoBaseFilename(base)).append(',').append(colorHex(base.color))
                .append(',').append(base.cutContours()).append(",0,").append(marks?4:0).append('\n');
            exported++;
        }
        for(int i=0;i<cut.layers.size();i++){
            if(p.cancelled.getAsBoolean()||Thread.currentThread().isInterrupted())throw new CancellationException();
            StyleKit.Layer layer=cut.layers.get(i);
            if(layer.loops.isEmpty()&&layer.lines.isEmpty())continue;
            if(p.device==OutputDeviceProfile.CRICUT && layer.loops.size()+layer.lines.size()+(marks?4:0)>5000)
                throw new IOException("Too many paths in layer "+(i+1)+"; reduce Detail");
            int physicalSlot=NewStyleColorSlots.slot(style,layer.name,i);
            String filename=String.format(Locale.US,"L%02d-%s-%06x.svg",physicalSlot+(base==null?1:2),safeName(layer.name),layer.color&0xffffff);
            String svg=NewStyleExport.layerSvg(cut,i,marks,p.markStyle,p.markSize,p.clearance,p.manualMarks,p.minCut,p.circleCrop);
            CutSvgCompatibility.verify(svg,p.device);
            if(layer.lines.isEmpty())SpecialtySvgValidation.validateVinylRibbonSvg(svg,p.device);
            cuts.put(filename,svg);
            manifest.append(physicalSlot+(base==null?1:2)).append(',').append(filename).append(',').append(colorHex(layer.color)).append(',')
                .append(layer.loops.size()).append(',').append(layer.lines.size()).append(',').append(marks?4:0).append('\n');
            exported++;
        }
        if(exported==0)throw new IOException("Style contains no exportable geometry");
        if(VinylStyleSuite.isMaze(style)){
            // Flat reference names with explicit roles. Build 570 used a maze-reference/ folder,
            // which the fail-closed ZIP verifier rejected for every maze export.
            text(zip,MazeReferenceFiles.PUZZLE,ExportFileRole.MAZE_PUZZLE_REFERENCE,PortraitMazeSuiteAdapter.puzzleSvg(cut,false,p.mazeMountingColor));
            text(zip,MazeReferenceFiles.SOLUTION,ExportFileRole.MAZE_SOLUTION_REFERENCE,PortraitMazeSuiteAdapter.puzzleSvg(cut,true,p.mazeMountingColor));
            text(zip,MazeReferenceFiles.VERIFICATION,ExportFileRole.DIAGNOSTIC,cut.maze.report()+"\n"+MazeReferenceFiles.NOTE);
        }
        aux(zip,"layer-manifest.csv",cuts.manifest(manifest.toString()));
        if(p.sourcePhoto!=null)try(OutputStream out=zip.open("source-photo.jpg",ExportFileRole.SOURCE_PHOTO)){p.sourcePhoto.write(out);}
        StringBuilder review=new StringBuilder("physical_layer,x_mm,y_mm,warning\n");
        for(StyleCutGeometryPreflight.Warning warning:p.geometryWarnings){
            int slot=NewStyleColorSlots.slot(style,cut.layers.get(warning.layer).name,warning.layer);
            // Match layer-manifest physical numbering when the base
            // silhouette occupies the first vinyl sheet.
            review.append(slot+(base==null?1:2)).append(',').append(warning.xMm).append(',')
                .append(warning.yMm).append(',').append(warning.reason).append('\n');
        }
        if(p.geometryWarnings.size()>=500)
            review.append("0,0,0,Warning report limit reached; remaining cut safety is not verified\n");
        // Build 585 (B4): the base sheet's findings come from the final-sheet inspector
        // (cut-sheet-safety.csv); it is no longer flagged unconditionally here.
        aux(zip,"cut-safety-review.csv",review.toString());
        // M4: what cut prep removed, per sheet (net), so nothing is silently dropped.
        if(p.cutStage!=null)aux(zip,"cut-prep-changes.csv",p.cutStage.repair.csv(cut));
        String repairNote=p.cutStage==null?"":p.cutStage.repairSentence();
        aux(zip,"README.txt",VinylStyleSuite.NAMES[style]+"\n"+cut.summary+"\n"+
            (repairNote.isEmpty()?"":repairNote+" See cut-prep-changes.csv.\n")+
            "Each file is a separate physical layer. Filled outlines are blade cuts; open lines are for pen/engrave only. "+
            "Keep all files at the stated SVG physical scale. Every layer carries its own registration marks; line them up when applying. "+
            "For Stained Glass, apply lead underlay first, then numbered glass color layers. "+
            "Apply every style's sheets in file-number order, L01 at the bottom; Torn-Paper Collage and Marquetry "+
            "pieces deliberately extend under the next sheets, so order matters. "+
            (VinylStyleSuite.isMaze(style)?"REFERENCE-* files are the puzzle and solution previews, not cut sheets. ":"")+
            "Inspect narrow tips and test-cut before applying.\n");
        cuts.finish();
        p.foundCritical=cuts.criticalFindingCount();p.foundNarrow=cuts.narrowFindingCount();p.foundUnverified=cuts.unknownFindingCount();
        aux(zip,"output-target.txt",OutputDeviceProfile.handoffText(p.device));
        return cuts.sheetCount();
    }
    private static void aux(ExportEntrySink zip,String name,String text) throws IOException {zip.putText(name,ExportFileRole.auxiliary(name),text);}
    private static void text(ExportEntrySink zip,String name,ExportFileRole role,String text) throws IOException {
        if(role.cutting())throw new IOException("Cutting files are written only through CutSheetZipWriter");
        zip.putText(name,role,text);
    }
}
