package com.halftonestudio;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * 582 audit P0#3: the user's 11 in Cricut cut-sheet limit, enforced on the ACTUAL exported
 * artboard (registration marks and padding included) in both axes, for the selected mat.
 * Real standard-engine sheets written through the production CutSheetZipWriter: separate
 * SVG sheets and the combined single-upload SVG; the DXF route belongs to another cutter
 * profile and is not limited; switching back to Cricut applies the limit again.
 * Sheets at 10.99, 11.00 and 11.01 in, portrait and landscape, registration on and off,
 * custom marks. Nothing is ever rescaled: accepted sheets keep the exact requested size.
 */
public final class CricutSheetLimit582Test {
    static int checks=0;
    static void check(boolean ok,String what){checks++;if(!ok)throw new AssertionError(what);}
    static final double IN=25.4;

    static final class Zip {IOException rejected;Map<String,String> files=new HashMap<>();double w,h;}

    static Zip export(int device,String mat,VinylEngine.Result r)throws IOException{
        Zip z=new Zip();
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        try(ZipOutputStream zip=new ZipOutputStream(bytes)){
            CutSheetZipWriter cuts=new CutSheetZipWriter(zip,device,.8f,.5f,true).selectMat(mat);
            try{
                for(int i=0;i<r.settings.layers.size();i++)if(VinylEngine.cutLayer(r,i))
                    cuts.put(String.format(Locale.US,"%02d.svg",i+1),VinylEngine.svg(r,i));
                cuts.finish();
            }catch(IOException e){z.rejected=e;return z;}
        }
        try(ZipInputStream in=new ZipInputStream(new ByteArrayInputStream(bytes.toByteArray()))){
            for(ZipEntry e;(e=in.getNextEntry())!=null;)z.files.put(e.getName(),new String(in.readAllBytes(),StandardCharsets.UTF_8));
        }
        String[] row=z.files.get("physical-artboards.csv").split("\n")[1].split(",");
        z.w=Double.parseDouble(row[1]);z.h=Double.parseDouble(row[2]);
        return z;
    }

    /** Standard render whose marked sheet measures targetIn on its LONG side. */
    static VinylEngine.Result sheet(double targetIn,boolean portrait,boolean registration,boolean customMarks){
        int w=portrait?60:84,h=portrait?84:60;
        VinylEngine.Settings s=VinylEngine.Settings.defaults();
        s.registration=registration;s.markStyle=RegistrationMarks.CIRCLE;s.outerSpacingMm=8f;
        float d=s.markSizeMm,clear=s.registrationClearanceMm;
        // Padding the exporter will add (registration frame or plain outer spacing).
        float pad;
        float[][] marks=null;
        if(!registration)pad=s.outerSpacingMm;
        else{
            float probeW=100f,probeH=probeW*h/w;
            if(customMarks)marks=new float[][]{{-11,-11},{probeW+11,-11},{-11,probeH+11},{probeW+11,probeH+11}};
            pad=SheetFrame.of(probeW,probeH,true,d,clear,marks,s.outerSpacingMm,false).paddingMm;
        }
        double longArt=targetIn*IN-2*pad;
        float widthMm=(float)(portrait?longArt*w/h:longArt);
        s.widthMm=widthMm;
        if(customMarks){
            float hMm=widthMm*h/w;
            s.marks=new float[][]{{-11,-11},{widthMm+11,-11},{-11,hMm+11},{widthMm+11,hMm+11}};
        }
        return VinylEngine.generate(V3AllStyleExportMatrixTest.portrait(w,h),w,h,s);
    }

    public static void main(String[] args)throws Exception{
        // ---- Policy: one envelope, kept apart from the manufacturer area.
        // 585 (B5): "Maximum cut sheet: 11 x 11 inches, including registration marks" on every mat;
        // the 582 assumption of an 11 x 23.5 in sheet on the 12 x 24 mat is withdrawn.
        check(CricutMatPreflight.LIMIT_SHORT_IN==11.0&&CricutMatPreflight.LIMIT_LONG_IN==11.0,"enforced limit");
        check(CricutMatPreflight.HARDWARE_SHORT_IN==11.5&&CricutMatPreflight.HARDWARE_LONG_IN==23.5,"manufacturer area");
        check(Math.abs(CricutMatPreflight.SHORT_MM-279.4)<1e-9&&Math.abs(CricutMatPreflight.LONG_MM-279.4)<1e-9,"limit in mm");
        check("11 × 11 in".equals(CricutMatPreflight.limitLabel("12x12"))&&"11 × 11 in".equals(CricutMatPreflight.limitLabel("12x24")),"labels");
        check("11.5 × 11.5 in".equals(CricutMatPreflight.hardwareLabel("12x12")),"hardware label");

        // ---- Pure classification at 10.99 / 11.00 / 11.01 in, both axes, both orientations.
        for(double t:new double[]{10.99,11.00,11.01}){
            double mm=t*IN;boolean within=t<=11.0;
            check(within==("12x12".equals(CricutMatPreflight.requiredMat(mm,mm))),"square "+t);
            check(within==CricutMatPreflight.fitsMat(mm,5*IN,"12x12")&&within==CricutMatPreflight.fitsMat(5*IN,mm,"12x12"),"one long axis "+t+" on 12x12");
            check(within==CricutMatPreflight.fitsMat(mm,5*IN,"12x24")&&within==CricutMatPreflight.fitsMat(5*IN,mm,"12x24"),"12x24 long axis also 11 in: "+t);
            // 585 (B5): a 15 in long axis is over the 11 x 11 in maximum whatever the short axis (582 accepted it on 12x24).
            check(!CricutMatPreflight.fitsMat(mm,15*IN,"12x24")&&!CricutMatPreflight.fitsMat(15*IN,mm,"12x24"),"12x24 refuses a 15 in long axis at "+t);
            CricutSizeAdvisor.Estimate e=CricutSizeAdvisor.estimate(t-16/IN,1,1,false,2.5f,1f,8f,false);
            check(Math.abs(e.sheetWidthMm-mm)<1e-6&&e.fits12x12==within,"size advisor agrees at "+t);
        }
        check(CricutMatPreflight.requiredMat(11.5*IN,11.5*IN)==null,"Cricut's 11.5 in square is over the user's limit");
        check(CricutMatPreflight.fitsMat(5*IN,11*IN,"12x24")&&!CricutMatPreflight.fitsMat(5*IN,11.01*IN,"12x24")&&
            !CricutMatPreflight.fitsMat(5*IN,23.5*IN,"12x24"),"12x24 long axis is 11 in (585)");

        // ---- Actual exported artboards: separate and combined SVG, registration on/off, custom marks.
        int exports=0;
        for(boolean portrait:new boolean[]{true,false})
        for(boolean registration:new boolean[]{true,false})
        for(boolean custom:registration?new boolean[]{false,true}:new boolean[]{false})
        for(double t:new double[]{10.99,11.00,11.01}){
            String label=String.format(Locale.US,"%s reg=%s custom=%s %.2f in",portrait?"portrait":"landscape",registration,custom,t);
            VinylEngine.Result r=sheet(t,portrait,registration,custom);
            Zip on12=export(OutputDeviceProfile.CRICUT,"12x12",r);exports++;
            Zip on24=export(OutputDeviceProfile.CRICUT,"12x24",r);exports++;
            boolean within=t<=11.0;
            // 585 (B5): the 12x24 mat accepts exactly what the 12x12 mat accepts.
            check(within==(on24.rejected==null),label+": 12x24 must accept exactly sheets within 11 x 11 in: "+(on24.rejected==null?"accepted":on24.rejected.getMessage()));
            if(within){
                double longSide=Math.max(on24.w,on24.h),shortSide=Math.min(on24.w,on24.h);
                check(Math.abs(longSide-t*IN)<.01,label+": actual sheet "+longSide+" mm, expected "+t*IN);
                check((portrait?on24.h>on24.w:on24.w>on24.h),label+": orientation kept, never rotated");
                check(shortSide<11*IN,label+": short side");
            }else check(on24.rejected.getMessage().contains("11 × 11 in cut-sheet limit")&&on24.rejected.getMessage().contains("never silently rescale"),
                label+": 12x24 refusal names the 11 x 11 in limit: "+on24.rejected.getMessage());
            check(within==(on12.rejected==null),label+": 12x12 must accept exactly sheets within 11 x 11 in, got "+
                (on12.rejected==null?"accepted "+on12.w+" x "+on12.h:on12.rejected.getMessage()));
            if(within){
                String combined=on12.files.get(CombinedLayerSvg.FILENAME);
                check(combined!=null,label+": combined single-upload SVG written");
                SvgDxfR13Exporter.SafetyGeometry g=SvgDxfR13Exporter.safetyGeometry(combined);
                check(Math.abs(g.widthMm-on12.w)<.01&&Math.abs(g.heightMm-on12.h)<.01,label+": combined SVG shares the checked artboard");
                check(on12.files.get(CricutMatPreflight.NOTE_FILE).contains("11 × 11 in")&&on12.files.get(CricutMatPreflight.NOTE_FILE).contains("11.5 × 11.5 in"),
                    label+": note names the enforced limit and the manufacturer area");
                check(Math.abs(on12.w-on24.w)<1e-6&&Math.abs(on12.h-on24.h)<1e-6,label+": same sheets on both mats, not rescaled");
            }else{
                String m=on12.rejected.getMessage();
                check(m.contains("Selected Cricut mat is 12 × 12 in")&&m.contains("11 × 11 in cut-sheet limit")&&m.contains("never silently rescale"),label+": refusal text "+m);
                check(ExportFailureText.headline(ExportFailureText.Stage.VALIDATE,on12.rejected).contains("11 × 11 in maximum cut sheet"),label+": headline (585: no larger mat)");
            }
        }
        // Both axes over 11 in: no Cricut mat, even though Cricut's own 11.5 in area would take it.
        VinylEngine.Settings big=VinylEngine.Settings.defaults();big.registration=false;big.outerSpacingMm=8f;
        big.widthMm=(float)(11.01*IN-16);
        VinylEngine.Result square=VinylEngine.generate(V3AllStyleExportMatrixTest.portrait(60,60),60,60,big);
        Zip sq=export(OutputDeviceProfile.CRICUT,"12x24",square);
        check(sq.rejected!=null&&sq.rejected.getMessage().contains("cut-sheet limit"),"11.01 x 11.01 in refused on 12x24: "+sq.rejected);
        check(ExportFailureText.headline(ExportFailureText.Stage.VALIDATE,sq.rejected).contains("11 × 11 in maximum cut sheet"),"headline for no-mat sheet (585)");

        // ---- 585 (B5): other cutter profiles have the same 11 x 11 in maximum cut sheet (584 left them
        // unlimited), including the DXF route. 11.00 in is accepted at its exact size; 11.01 in is
        // refused, never rescaled; switching back to Cricut applies the mat check to the same sheets.
        VinylEngine.Result over=sheet(11.01,true,true,false),edge=sheet(11.00,true,true,false);
        for(int device:new int[]{OutputDeviceProfile.SILHOUETTE_BASIC,OutputDeviceProfile.GENERIC_SVG,OutputDeviceProfile.SILHOUETTE_DESIGNER,
                OutputDeviceProfile.GRAPHTEC_STUDIO,OutputDeviceProfile.SISER_LEONARDO,OutputDeviceProfile.BROTHER_CANVAS}){
            Zip refused=export(device,"12x12",over);
            check(refused.rejected!=null&&refused.rejected.getMessage().contains("Maximum cut sheet")&&refused.rejected.getMessage().contains("11 × 11 in")
                &&refused.rejected.getMessage().contains("never silently rescale"),"device "+device+": 11.01 in refused: "+refused.rejected);
            Zip z=export(device,"12x12",edge);
            check(z.rejected==null,"device "+device+": 11.00 in accepted: "+(z.rejected==null?"":z.rejected.getMessage()));
            check(Math.abs(Math.max(z.w,z.h)-11.00*IN)<.01,"device "+device+": exact sheet size");
            check(!z.files.containsKey(CricutMatPreflight.NOTE_FILE),"device "+device+": no Cricut mat note");
            if(device==OutputDeviceProfile.SILHOUETTE_BASIC){
                check(z.files.keySet().stream().anyMatch(n->n.endsWith(".dxf")),"DXF route wrote DXF sheets");
                check(z.files.get("dimensions-dxf.txt")!=null,"DXF dimensions reported");
            }
        }
        check(export(OutputDeviceProfile.CRICUT,"12x12",over).rejected!=null,"switching back to Cricut re-applies the limit");
        System.out.println("PASS "+checks+" Cricut 11 in sheet-limit checks over "+exports+" real Cricut exports (10.99/11.00/11.01 in, portrait/landscape, registration on/off, custom marks, SVG/combined/DXF routes)");
    }
}
