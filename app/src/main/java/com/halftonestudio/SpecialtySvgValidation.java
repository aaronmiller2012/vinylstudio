package com.halftonestudio;

/** Build 572: the Android-free SVG validators of {@link SpecialtyCutSafety}, so the shared export
 *  assembly ({@link SuiteExportWriter}) runs unchanged in host tests. Behavior is unchanged. */
final class SpecialtySvgValidation {
    private SpecialtySvgValidation(){}
    public static void validateSingleSvg(String svg){validateSingleSvg(svg,OutputDeviceProfile.CRICUT);}
    public static void validateSingleSvg(String svg,int outputDeviceId){
        if(svg==null||!svg.contains("<svg")||!svg.contains("<path")||!svg.contains("fill=\"none\""))
            throw new IllegalArgumentException("Missing open centerline SVG geometry");
        if(outputDeviceId==OutputDeviceProfile.CRICUT)CutSvgCompatibility.verify(svg);
        else CutSvgCompatibility.verify(svg,outputDeviceId);
        int count=count(svg,"<path");
        if(count!=1)throw new IllegalArgumentException("Expected exactly one continuous toolpath");
        if(!svg.contains(" d=\"M"))throw new IllegalArgumentException("Toolpath has no starting move");
    }
    /** Dedicated single-line vinyl mode: pen strokes must never masquerade as closed cut silhouettes. */
    public static void validateVinylRibbonSvg(String svg){validateVinylRibbonSvg(svg,OutputDeviceProfile.CRICUT);}
    public static void validateVinylRibbonSvg(String svg,int outputDeviceId){
        validateLayerSvg(svg,outputDeviceId);
        if(svg.contains("fill=\"none\"")||svg.contains("stroke=\"")||
           svg.contains("<line ")||svg.contains("<polyline "))
            throw new IllegalArgumentException("Vinyl export contains pen/engraving strokes");
        // Union contour export is expected to be closed, not a centerline.
        if(!svg.matches("(?s).*\\b[Zz]\\b.*"))
            throw new IllegalArgumentException("Vinyl export contains no closed cut outline");
    }
    public static void validateLayerSvg(String svg){validateLayerSvg(svg,OutputDeviceProfile.CRICUT);}
    public static void validateLayerSvg(String svg,int outputDeviceId){
        if(svg==null||!svg.contains("<svg")||!svg.contains("<path"))
            throw new IllegalArgumentException("Blank SVG stencil layer");
        if(outputDeviceId==OutputDeviceProfile.CRICUT)CutSvgCompatibility.verify(svg);
        else CutSvgCompatibility.verify(svg,outputDeviceId);
    }
    private static int count(String s,String sub){int n=0,p=0;while((p=s.indexOf(sub,p))>=0){n++;p+=sub.length();}return n;}
}
