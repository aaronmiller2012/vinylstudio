package com.halftonestudio;

/**
 * Build 572: one explicit export status. Geometry qualification ("Ready to export") is a different
 * fact from storage success ("Files saved") or a cutter app being opened, and the Export page
 * shows exactly one of these states.
 */
enum ExportState {
    RENDERING("Rendering artwork…",false),
    PREPARING("Preparing cutting files…",true),
    VALIDATING("Validating cutting files…",true),
    READY("Ready to export",false),
    SAVING("Saving files…",true),
    SAVED("Files saved",false),
    NEEDS_ATTENTION("Export needs attention",false),
    FAILED("Export failed",false),
    CANCELLED("Export cancelled",false);

    final String label;
    /** True while a background export job owns the bundle; destination buttons are locked. */
    final boolean busy;
    ExportState(String label,boolean busy){this.label=label;this.busy=busy;}

    /** The readiness line: what has passed, never more. */
    static String readiness(boolean finalRender,boolean geometryIssues,boolean bundleCurrent,boolean bundleQualified){
        if(!finalRender)return RENDERING.label;
        if(geometryIssues)return NEEDS_ATTENTION.label;
        if(bundleCurrent)return bundleQualified?"Cutting files verified · ready to save or send":
            "Inspection-only files (not cut-qualified) · ZIP only";
        return "Artwork ready · cutting files are verified when you save or send";
    }
}
