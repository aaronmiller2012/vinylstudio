package com.halftonestudio;

import java.util.Locale;

/**
 * Build 572: the authoritative purpose of every file in a cut export. Roles are assigned by the
 * code that PRODUCES a file, recorded in {@code export-manifest.csv}, and never inferred from a
 * file extension for new exports. Only {@link CutSheetZipWriter#put} can create a physical sheet
 * role, after the sheet passed final-cut validation, so a preview, a maze puzzle or a solution
 * reference can never be counted, shared or saved as a cutting file.
 *
 * <p>Build 570 exposed why this matters: the eight portrait mazes added three reference files
 * under {@code maze-reference/}. The archive verifier (which rejects nested members) failed every
 * maze export, and allowing the folder would have made {@link SharedExportFiles} flatten the
 * puzzle and solution SVGs into the list of sheets offered to the cutter.
 */
enum ExportFileRole {
    /** A physical, closed, weedable vinyl sheet (one material color). */
    CUT_SHEET("cut_sheet"),
    /** A physical sheet carrying open pen / engraving / mixed toolpaths; never "filled vinyl". */
    PEN_TOOLPATH("pen_toolpath"),
    /** One SVG holding every qualified physical sheet (single Design Space upload). */
    COMBINED_CUT_SVG("combined_cut_svg"),
    /** Finished-look previews (JPEG/SVG); never cut. */
    PRESENTATION("presentation"),
    MAZE_PUZZLE_REFERENCE("maze_puzzle_reference"),
    MAZE_SOLUTION_REFERENCE("maze_solution_reference"),
    ASSEMBLY_GUIDE("assembly_guide"),
    COMPOSITE("composite"),
    /** Inspection and geometry reports (CSV/TXT), README, mat note, handoff text. */
    DIAGNOSTIC("diagnostic"),
    /** NOT-CUT-QUALIFIED.txt: its presence makes the whole export inspection-only. */
    INSPECTION_NOTICE("inspection_notice"),
    PROJECT_BACKUP("project_backup"),
    /** The original photograph, only when the user opted in. */
    SOURCE_PHOTO("source_photo"),
    /** The legacy layer-manifest.csv (kept byte-compatible). */
    LAYER_MANIFEST("layer_manifest");

    final String token;
    ExportFileRole(String token){this.token=token;}

    /** A sheet a cutter app is meant to cut or draw: the only roles ever saved as "cutting files". */
    boolean physicalSheet(){return this==CUT_SHEET||this==PEN_TOOLPATH;}
    /** Anything a cutter would act on, including the combined single-upload SVG. */
    boolean cutting(){return physicalSheet()||this==COMBINED_CUT_SVG;}

    static ExportFileRole parse(String token){
        for(ExportFileRole r:values())if(r.token.equals(token))return r;
        throw new IllegalArgumentException("Unknown export file role: "+token);
    }

    /** Role of an auxiliary (non-sheet) file written by export code: reports, README, previews.
     *  Never returns a cutting role, and refuses vector files, which must state an explicit
     *  role (a sheet through {@link CutSheetZipWriter#put}, a reference via its own role). */
    static ExportFileRole auxiliary(String name){
        String n=name==null?"":name.toLowerCase(Locale.ROOT);
        if(n.endsWith(".svg")||n.endsWith(".dxf"))
            throw new IllegalArgumentException("Vector export file needs an explicit role: "+name);
        if(n.equals("layer-manifest.csv"))return LAYER_MANIFEST;
        if(n.equals("source-photo.jpg"))return SOURCE_PHOTO;
        if(n.endsWith(".jpg")||n.endsWith(".jpeg")||n.endsWith(".png"))return PRESENTATION;
        if(n.equalsIgnoreCase(SharedExportFiles.UNQUALIFIED))return INSPECTION_NOTICE;
        return DIAGNOSTIC;
    }

    /** Legacy archives (before build 572) have no role manifest. Classify conservatively: only
     *  top-level SVG/DXF files that are not a known reference, preview or combined file count as
     *  sheets. Nested members are never physical sheets. */
    static ExportFileRole legacy(String entryName){
        String raw=entryName==null?"":entryName.replace('\\','/');
        String base=raw.substring(raw.lastIndexOf('/')+1).toLowerCase(Locale.ROOT);
        boolean vector=base.endsWith(".svg")||base.endsWith(".dxf");
        if(raw.indexOf('/')>=0)return vector?referenceRole(raw.toLowerCase(Locale.ROOT)):ExportFileRole.DIAGNOSTIC;
        if(base.equals(CombinedLayerSvg.FILENAME.toLowerCase(Locale.ROOT)))return COMBINED_CUT_SVG;
        if(base.equalsIgnoreCase(SharedExportFiles.UNQUALIFIED))return INSPECTION_NOTICE;
        if(base.equals("layer-manifest.csv"))return LAYER_MANIFEST;
        if(base.equals("source-photo.jpg"))return SOURCE_PHOTO;
        if(vector){
            if(base.startsWith("reference-")||base.contains("preview"))return referenceRole(base);
            return CUT_SHEET;
        }
        if(base.endsWith(".jpg")||base.endsWith(".png"))return PRESENTATION;
        return DIAGNOSTIC;
    }
    private static ExportFileRole referenceRole(String name){
        if(name.contains("solution"))return MAZE_SOLUTION_REFERENCE;
        if(name.contains("puzzle"))return MAZE_PUZZLE_REFERENCE;
        return PRESENTATION;
    }
}
