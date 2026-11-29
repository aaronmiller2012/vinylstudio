package com.halftonestudio;

import java.io.File;
import java.util.*;
import java.util.regex.*;

/**
 * M10 registration / mat reconciliation, on the PRODUCTION export path (NewStyleExport.layerSvg, the same
 * SheetFrame the Cricut ZIP writer and Cut Check use):
 *  - with the default corner marks, an 11 in square / landscape artwork's marked sheet is wider than the
 *    292.1 mm cutting area of both Cricut mats (the 570 maze report's "needs 12 x 24" understated it);
 *  - with the M5 above-and-below layout the same sheets fit the 12 x 12 mat without resizing the artwork;
 *  - CricutSizeAdvisor.betterLayout recommends exactly that switch, and never when the current layout fits;
 *  - every physical layer carries identical registration geometry at identical coordinates.
 */
public final class M10MatLayoutTest {
    static int failures;
    static void check(boolean ok,String m){System.out.println((ok?"PASS ":"FAIL ")+m);if(!ok)failures++;}
    static final Pattern WH=Pattern.compile("width=\"([0-9.]+)mm\" height=\"([0-9.]+)mm\"");
    public static void main(String[] a)throws Exception{
        VectorBooleanEngine.install(new JtsVectorBooleanBackend());
        float mark=RegistrationMarks.DEFAULT_DIAMETER_MM,clear=1f;
        for(String photo:new String[]{"astronaut.png","rocket.jpg"}){
            M4ArtBench.Photo p=M4ArtBench.load(new File("tests/m4/photos/"+photo),400);
            double aspect=p.w/(double)p.h;
            VinylStyleSuite.Config c=M4ArtBench.suiteConfig(VinylStyleSuite.PORTRAIT_MAZE,p,279.4f,.254f,.508f);
            StyleKit.Result r=VinylStyleSuite.generate(p.argb,p.w,p.h,c);
            for(int layout:new int[]{RegistrationMarks.PLACEMENT_CORNERS,RegistrationMarks.PLACEMENT_ABOVE_BELOW}){
                float[][] marks=CricutSizeAdvisor.layoutMarks(layout,11,p.w,p.h,mark,clear);
                String name=photo+" 11 in "+(layout==RegistrationMarks.PLACEMENT_CORNERS?"corners":"above/below");
                double w=0,h=0;String firstMarks=null;boolean sameMarks=true;
                for(int i=0;i<r.layers.size();i++){
                    String svg=NewStyleExport.layerSvg(r,i,true,0,mark,clear,marks,.254f,false);
                    Matcher m=WH.matcher(svg);check(m.find(),name+": marked sheet has physical mm size");
                    w=Double.parseDouble(m.group(1));h=Double.parseDouble(m.group(2));
                    String mk=svg.substring(svg.indexOf("</g>")>0?svg.lastIndexOf("</g>"):0);
                    // registration geometry = everything after the artwork group
                    int at=svg.indexOf("registration");String reg=at>=0?svg.substring(at):mk;
                    if(firstMarks==null)firstMarks=reg;else sameMarks&=firstMarks.equals(reg);
                }
                check(sameMarks,name+": identical registration geometry on every layer");
                boolean fit12=CricutMatPreflight.fitsMat(w,h,CricutMatPreflight.MAT_12X12),fit24=CricutMatPreflight.fitsMat(w,h,CricutMatPreflight.MAT_12X24);
                System.out.printf(Locale.ROOT,"INFO %s: sheet %.1f x %.1f mm, 12x12 %s, 12x24 %s%n",name,w,h,fit12,fit24);
                CricutSizeAdvisor.Estimate e=CricutSizeAdvisor.estimate(11,p.w,p.h,true,mark,clear,SheetFrame.SPECIALTY_PADDING_MM,false,marks);
                check(Math.abs(e.sheetWidthMm-w)<.6&&Math.abs(e.sheetHeightMm-h)<.6,name+": advisor estimate matches the exported sheet ("+String.format(Locale.ROOT,"%.1fx%.1f vs %.1fx%.1f",e.sheetWidthMm,e.sheetHeightMm,w,h)+")");
                if(aspect>=1){
                    if(layout==RegistrationMarks.PLACEMENT_CORNERS){
                        check(!fit12&&w>292.1,name+": corner marks make the sheet wider than the 12 x 12 cutting area");
                        check(CricutSizeAdvisor.betterLayout(11,p.w,p.h,true,mark,clear,SheetFrame.SPECIALTY_PADDING_MM,false,layout,CricutMatPreflight.MAT_12X12)==RegistrationMarks.PLACEMENT_ABOVE_BELOW,name+": advisor recommends above-and-below for the 12 x 12 mat");
                    }else{
                        check(fit12,name+": above-and-below marks fit the 12 x 12 mat at full size");
                        check(CricutSizeAdvisor.betterLayout(11,p.w,p.h,true,mark,clear,SheetFrame.SPECIALTY_PADDING_MM,false,layout,CricutMatPreflight.MAT_12X12)==-1,name+": no switch advised when the layout fits");
                    }
                }
            }
        }
        double[] max=CricutSizeAdvisor.maximumWidths(4,3,mark,clear,SheetFrame.SPECIALTY_PADDING_MM,false);
        check(max[1]>=11&&max[0]<11,String.format(Locale.ROOT,"4:3 largest 12 x 12 width: corners %.2f in < 11 <= above/below %.2f in",max[0],max[1]));
        if(failures>0){System.out.println(failures+" mat/layout check(s) FAILED");System.exit(1);}
        System.out.println("PASS M10 registration layout and mat reporting");
    }
}
