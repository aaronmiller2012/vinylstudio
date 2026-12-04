package com.halftonestudio;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Physical mat dimensions for the Cricut Explore Air 2, driven by REAL standard exports.
 *  - Sheets whose marked board fits 11 x 11 in are labelled for a 12 x 12 mat.
 *  - Anything larger is rejected and nothing is published. 585 (B5): this includes sheets that
 *    584 labelled for a 12 x 24 mat (up to 11 x 23.5 in): the maximum cut sheet is 11 x 11 in,
 *    registration marks included, on either mat.
 * The requirement is written into the ZIP (CricutMatPreflight.NOTE_FILE) and exposed by the writer.
 * 582 P0#3: the limits are the user's 11 in short axis, stricter than Cricut's 11.5 in.
 */
public final class V3CricutMatRequirementTest {
    static void ok(boolean v,String m){if(!v)throw new AssertionError(m);}

    static VinylEngine.Result render(float widthMm,int w,int h){
        VinylEngine.Settings s=VinylEngine.Settings.defaults();
        s.widthMm=widthMm;s.minimumMm=.254f;s.registration=true;s.outerSpacingMm=8f;
        int[] px=V3AllStyleExportMatrixTest.portrait(w,h);
        return VinylEngine.generate(px,w,h,s);
    }
    /** Returns the mat note written into the ZIP, or throws the writer's rejection. */
    static String export(VinylEngine.Result r,String[] matOut) throws IOException {
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        try(ZipOutputStream zip=new ZipOutputStream(bytes)){
            CutSheetZipWriter w=new CutSheetZipWriter(zip,OutputDeviceProfile.CRICUT,.254f,true);
            for(int i=0;i<r.settings.layers.size();i++)if(VinylEngine.cutLayer(r,i))w.put(String.format("%02d.svg",i+1),VinylEngine.svg(r,i));
            w.finish();
            matOut[0]=w.requiredCricutMat();
        }
        try(ZipInputStream in=new ZipInputStream(new ByteArrayInputStream(bytes.toByteArray()))){
            for(ZipEntry e;(e=in.getNextEntry())!=null;)
                if(e.getName().equals(CricutMatPreflight.NOTE_FILE))return new String(in.readAllBytes(),StandardCharsets.UTF_8);
        }
        return null;
    }

    public static void main(String[] args) throws Exception {
        String[] mat=new String[1];
        // 8 x 8 in square art + 8 mm margins = 219.2 mm board: 12 x 12.
        String note=export(render(203.2f,60,60),mat);
        ok("12x12".equals(mat[0]),"8 in square should need a 12x12 mat, got "+mat[0]);
        ok(note!=null&&note.contains("12 × 12"),"ZIP lacks 12 x 12 mat note: "+note);
        // 10 in wide portrait (5:6) = 270.0 x 320.8 mm board: 584 labelled it for a 12 x 24 mat;
        // 585 refuses it (taller than the 11 x 11 in maximum cut sheet).
        boolean overLong=false;
        try{export(render(254f,60,72),mat);}catch(IOException expected){overLong=expected.getMessage().contains("mat limit")&&expected.getMessage().contains("11 × 11 in");}
        ok(overLong,"a 10 in wide portrait marked sheet (12.6 in tall) must exceed the 11 x 11 in maximum");
        // 10.5 in wide portrait = 282.7 mm: over the 11 in short axis of either mat (Cricut's 11.5 in would allow it).
        boolean overShort=false;
        try{export(render(266.7f,60,72),mat);}catch(IOException expected){overShort=expected.getMessage().contains("mat limit");}
        ok(overShort,"a 10.5 in wide marked sheet (11.13 in) must exceed the 11 in limit");
        // 11 in wide (the 11 x 14 preset) + 8 mm margins = 295.4 mm: no Cricut mat.
        boolean rejected=false;
        try{export(render(279.4f,60,76),mat);}catch(IOException expected){rejected=expected.getMessage().contains("mat limit");}
        ok(rejected,"an 11 in wide marked sheet exceeds every Cricut mat and must be rejected");
        // Classification boundaries, independent of rendering.
        ok("12x12".equals(CricutMatPreflight.requiredMat(279.4,279.4)),"11 in square is 12x12");
        ok(CricutMatPreflight.requiredMat(279.4,279.5)==null,"just over 11 in fits no mat (585)");
        ok(CricutMatPreflight.requiredMat(596.9,279.4)==null,"landscape 23.5 x 11 in fits no mat (585)");
        ok(CricutMatPreflight.requiredMat(279.5,279.5)==null,"over 11 in on both sides fits no mat");
        ok(CricutMatPreflight.requiredMat(292.1,292.1)==null,"Cricut's 11.5 in square exceeds the 11 in limit");
        ok(CricutMatPreflight.requiredMat(Double.NaN,10)==null,"NaN fits no mat");
        System.out.println("PASS Cricut mat requirement: 12x12 labelled from real sheets; anything over 11 x 11 in rejected");
    }
}
