package com.halftonestudio;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Build 572: specific, user-facing export failure text with the failing stage, plus a copyable
 * diagnostic record (stage, style, output profile, layer, exception chain) that never contains
 * private file paths or photo data.
 */
final class ExportFailureText {
    private ExportFailureText(){}

    enum Stage {
        RENDER("Rendering artwork"), PREPARE("Preparing cutting files"), VALIDATE("Validating cutting files"),
        BUNDLE("Assembling verified export"), ZIP("Building cut ZIP"), SAVE("Saving files"),
        READ_BACK("Verifying saved files"), HANDOFF("Opening the cutter app");
        final String label;
        Stage(String label){this.label=label;}
    }

    private static final Pattern LAYER=Pattern.compile("(?i)\\b(?:layer|swatch)\\s+(\\d{1,3})\\b|\\bL(\\d{2})-");

    /** Layer number named by a failure message, or -1. */
    static int layerOf(String message){
        if(message==null)return -1;
        Matcher m=LAYER.matcher(message);
        if(!m.find())return -1;
        return Integer.parseInt(m.group(1)!=null?m.group(1):m.group(2));
    }

    /** One short headline for the user, specific whenever the cause is known. */
    static String headline(Stage stage,Throwable error){
        String m=chain(error).toLowerCase(Locale.ROOT);
        int layer=layerOf(chain(error));
        String which=layer>0?"Layer "+layer:"A layer";
        if(m.contains("5000-contour")||m.contains("5,000 vector")||m.contains("too many paths in layer")||m.contains("contours. lower level"))
            return which+" exceeds the supported SVG complexity limit.";
        // 585 (B5): the 11 x 11 in maximum applies on either mat and to every cutter; no larger mat.
        if(m.contains("selected cricut mat is 12 × 12")||m.contains("selected cricut mat is 12 × 24")||
           m.contains("cricut mat limit")||m.contains("cricut maker mat limit")||m.startsWith("maximum cut sheet"))
            return "Registration marks and artwork are larger than the 11 × 11 in maximum cut sheet. Reduce the artwork width.";
        if(m.contains("self-intersecting")||m.contains("intersecting or invalid contours"))
            return which+" has a self-intersecting cut contour, so nothing was exported. Change the crop, detail or style and try again.";
        if(m.contains("registration")&&(m.contains("overlap")||m.contains("mark")))
            return "Registration marks need attention.";
        if(error instanceof MultiFilePublisher.InsufficientSpace||m.contains("enospc")||m.contains("no space left")||m.contains("insufficient space"))
            return "Insufficient space to save cutting files.";
        if(m.contains("superseded")||m.contains("artwork changed")||m.contains("changed before"))
            return "Artwork changed during export. Export again.";
        if(error instanceof OutOfMemoryError||m.contains("insufficient memory")||m.contains("outofmemory"))
            return "Not enough memory to prepare these cutting files. Lower Level of detail and try again.";
        if(stage==Stage.ZIP)return "ZIP verification failed.";
        if(stage==Stage.SAVE||stage==Stage.READ_BACK)return publication(error);
        if(stage==Stage.HANDOFF)return "The cutter app could not be opened.";
        if(stage==Stage.VALIDATE)return "The cutting files did not pass final validation.";
        return "SVG preparation failed.";
    }

    /** Storage/provider failures in plain words. */
    static String publication(Throwable error){
        String m=chain(error).toLowerCase(Locale.ROOT);
        if(error instanceof MultiFilePublisher.InsufficientSpace||m.contains("enospc")||m.contains("no space left")||m.contains("insufficient space"))
            return "Insufficient space to save cutting files.";
        if(error instanceof MultiFilePublisher.ReadBackFailed)return "A saved file could not be verified ("+error.getMessage()+").";
        if(error instanceof SecurityException||m.contains("permission")||m.contains("unavailable")||m.contains("filenotfound")||m.contains("no such file"))
            return "Selected storage location is unavailable.";
        if(m.contains("cancel"))return "Export cancelled.";
        return "The files could not be written.";
    }

    /** Copyable diagnostics. Absolute paths are removed; no photo or project content is included. */
    static String diagnostics(Stage stage,Throwable error,int styleId,String styleName,int outputDevice,String mat,String extra){
        StringBuilder s=new StringBuilder("VinylStudio export diagnostics\n");
        s.append("build: ").append(EngineBuild.CURRENT).append('\n');
        s.append("stage: ").append(stage==null?"unknown":stage.name()+" ("+stage.label+")").append('\n');
        s.append("style: ").append(styleId).append(' ').append(styleName==null?"":styleName).append('\n');
        s.append("output_profile: ").append(outputDevice).append(' ').append(OutputDeviceProfile.byId(outputDevice).name).append('\n');
        s.append("mat: ").append(mat==null?"-":mat).append('\n');
        int layer=layerOf(chain(error));
        if(layer>0)s.append("layer: ").append(layer).append('\n');
        if(extra!=null&&!extra.isEmpty())s.append(scrub(extra)).append('\n');
        Throwable t=error;int depth=0;
        while(t!=null&&depth++<4){
            s.append(depth==1?"error: ":"cause: ").append(t.getClass().getName()).append(": ").append(scrub(String.valueOf(t.getMessage()))).append('\n');
            StackTraceElement[] st=t.getStackTrace();
            for(int i=0;i<Math.min(6,st.length);i++)s.append("  at ").append(st[i]).append('\n');
            t=t.getCause();
        }
        return s.toString();
    }

    static String chain(Throwable error){
        StringBuilder s=new StringBuilder();
        for(Throwable t=error;t!=null&&s.length()<4000;t=t.getCause())s.append(t.getClass().getSimpleName()).append(": ").append(t.getMessage()).append(" | ");
        return s.toString();
    }
    /** Removes absolute file system paths (app data, storage, content authorities). */
    static String scrub(String text){
        if(text==null)return "";
        return text.replaceAll("(?:/data|/storage|/sdcard|/mnt|/tmp|/home)(?:/[^\\s:,;)]*)+","<path>")
            .replaceAll("content://[^\\s,;)]+","<content-uri>");
    }
}
