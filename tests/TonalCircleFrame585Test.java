package com.halftonestudio;

import java.io.ByteArrayOutputStream;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipOutputStream;

/**
 * Build 585 (audit B8): a Tonal Stencil sheet uses the same physical frame as every other engine.
 *
 * {@code MultilayerStencilEngine.Result.svg()} re-laid its already-resolved registration marks as
 * "selected" positions with {@code RegistrationMarks.layout}, which skips the circle-crop padding
 * budget in {@code RegistrationMarks.artworkLayout}. On build 584 a 10.5 in circle crop became a
 * 282.7 mm sheet: the size advisor and early refusal (which use {@link SheetFrame}) accepted
 * 279.1 mm, and the Cricut writer then refused the export. This checks, on real Tonal output:
 * the sheet size equals the SheetFrame board, the marks are written exactly where SheetFrame (and
 * the preview) put them, the artwork is not rescaled, and the production writer accepts a sheet
 * exactly when it is inside the 11 x 11 in maximum. Fails on 584 (10.5 in circle crop), passes on 585.
 */
public final class TonalCircleFrame585Test {
    static int checks=0;
    static void check(boolean ok,String what){checks++;if(!ok)throw new AssertionError(what);}
    static final Pattern SIZE=Pattern.compile("<svg[^>]* width=\"([0-9.]+)mm\" height=\"([0-9.]+)mm\"");

    static int[] fixture(int w,int h,boolean circle){
        int[] px=new int[w*h];
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){
            double dx=(x-w*.5)/(w*.5),dy=(y-h*.5)/(h*.5);
            int k=(int)(255*Math.max(0,Math.min(1,.2+.6*(dx*dx+dy*dy)+.15*Math.sin(x*.3)*Math.cos(y*.2))));
            px[y*w+x]=0xff000000|(k<<16)|(k<<8)|k;
            double nx=(x+.5-w*.5)/(w*.5),ny=(y+.5-h*.5)/(h*.5);
            if(circle&&nx*nx+ny*ny>1)px[y*w+x]=0;
        }
        return px;
    }

    public static void main(String[] args) throws Exception {
        int w=200,h=200;
        for(boolean circle:new boolean[]{true,false})for(float in:new float[]{6f,10.2f,10.5f}){
            MultilayerStencilEngine.Options o=new MultilayerStencilEngine.Options();
            o.layerCount=3;o.widthMm=in*25.4f;o.registration=true;o.circleCrop=circle;o.outerSpacingMm=8f;
            o.minimumCutMm=.254f;o.markDiameterMm=2.5f;o.registrationClearanceMm=1f;o.sourceColorMode=true;
            MultilayerStencilEngine.Result r=MultilayerStencilEngine.generate(fixture(w,h,circle),w,h,o);
            SheetFrame f=SheetFrame.of(o.widthMm,r.heightMm,true,o.markDiameterMm,o.registrationClearanceMm,
                null,o.outerSpacingMm,circle);
            String tag=String.format(Locale.US,"%.1f in %s",in,circle?"circle crop":"rectangle");
            check(Math.abs(r.widthMm-o.widthMm)<1e-4,tag+": artwork width is exactly the requested width");
            float[][] marks=f.marks();
            for(int m=0;m<4;m++)check(Math.abs(marks[m][0]-r.registrationPoints[m][0])<1e-4&&
                Math.abs(marks[m][1]-r.registrationPoints[m][1])<1e-4,tag+": result marks are the SheetFrame marks");
            int sheets=0;
            boolean fits=f.boardWidthMm()<=CricutMatPreflight.SHORT_MM+.001&&f.boardHeightMm()<=CricutMatPreflight.SHORT_MM+.001;
            String refused=null;
            ByteArrayOutputStream bytes=new ByteArrayOutputStream();
            try(ZipOutputStream zip=new ZipOutputStream(bytes)){
                CutSheetZipWriter writer=new CutSheetZipWriter(zip,OutputDeviceProfile.CRICUT,.254f,true);
                for(int i=0;i<r.layers.size();i++){
                    if(r.isEmpty(i))continue;
                    String svg=r.svg(i);sheets++;
                    Matcher sz=SIZE.matcher(svg);
                    check(sz.find(),tag+": sheet has a physical size");
                    double sw=Double.parseDouble(sz.group(1)),sh=Double.parseDouble(sz.group(2));
                    check(Math.abs(sw-f.boardWidthMm())<.002&&Math.abs(sh-f.boardHeightMm())<.002,
                        String.format(Locale.US,"%s: L%d sheet %.3f x %.3f mm, SheetFrame board %.3f x %.3f mm",
                            tag,i+1,sw,sh,f.boardWidthMm(),f.boardHeightMm()));
                    for(float[] m:marks){
                        String mark=RegistrationMarks.svgMark(o.markStyle,m[0]+f.paddingMm,m[1]+f.paddingMm,
                            o.markDiameterMm,o.minimumCutMm);
                        check(svg.contains(mark),tag+": L"+(i+1)+" mark written where SheetFrame and the preview put it");
                    }
                    if(refused==null){
                        try{writer.put(String.format(Locale.US,"%02d-stencil.svg",i+1),svg);}
                        catch(java.io.IOException e){refused=e.getMessage();}
                    }
                }
                if(refused==null)writer.finish();
            }
            check(sheets>=2,tag+": fixture produced at least two sheets");
            // The writer's verdict agrees with the size advisor's frame: accepted iff inside 11 x 11 in.
            check(fits==(refused==null),tag+": writer "+(refused==null?"accepted":"refused ("+refused+")")+
                " a "+String.format(Locale.US,"%.3f",f.boardWidthMm())+" mm sheet");
            if(circle)check(fits,tag+": the circle-crop frame fits the 11 x 11 in maximum");
            System.out.println(String.format(Locale.US,"ok - %s: %d sheets %.3f x %.3f mm = SheetFrame board (limit %.1f mm), writer %s",
                tag,sheets,f.boardWidthMm(),f.boardHeightMm(),CricutMatPreflight.SHORT_MM,refused==null?"accepted":"refused (no rescale)"));
        }
        System.out.println("PASS 585 Tonal Stencil sheet frame ("+checks+" checks): circle-crop padding budget, marks, writer");
    }
}
