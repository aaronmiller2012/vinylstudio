package com.halftonestudio;

import android.graphics.Bitmap;
import android.graphics.Color;

/** Shared source preparation and conservative export validation. */
public final class SpecialtyCutSafety {
    private SpecialtyCutSafety() {}
    /** Source has already been reframed by PhotoCropEditor. The returned copy
     * retains its pixel coordinates; masked areas become transparent white.
     * Individual continuous paths may NOT treat this mask as a physical snip. */
    public static Bitmap prepare(Bitmap source, SnipMask snips, boolean circle) {
        if(source==null||source.isRecycled())throw new IllegalArgumentException("Missing photograph");
        int w=source.getWidth(),h=source.getHeight();
        if((long)w*h>16000000L)throw new IllegalArgumentException("Image too large for specialty engine");
        if(!circle&&(snips==null||snips.isEmpty()))return source;
        int[] pixels=new int[w*h];source.getPixels(pixels,0,w,0,0,w,h);
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){
            float nx=(x+0.5f)/w,ny=(y+0.5f)/h;
            boolean allowed=!circle||4f*((nx-.5f)*(nx-.5f)+(ny-.5f)*(ny-.5f))<=1f;
            if(allowed&&snips!=null)allowed=snips.allows(nx,ny);
            if(!allowed)pixels[y*w+x]=Color.TRANSPARENT;
        }
        return Bitmap.createBitmap(pixels,w,h,Bitmap.Config.ARGB_8888);
    }
    public static void validateSingleSvg(String svg){SpecialtySvgValidation.validateSingleSvg(svg);}
    public static void validateSingleSvg(String svg,int outputDeviceId){SpecialtySvgValidation.validateSingleSvg(svg,outputDeviceId);}
    public static void validateVinylRibbonSvg(String svg){SpecialtySvgValidation.validateVinylRibbonSvg(svg);}
    public static void validateVinylRibbonSvg(String svg,int outputDeviceId){SpecialtySvgValidation.validateVinylRibbonSvg(svg,outputDeviceId);}
    public static void validateLayerSvg(String svg){SpecialtySvgValidation.validateLayerSvg(svg);}
    public static void validateLayerSvg(String svg,int outputDeviceId){SpecialtySvgValidation.validateLayerSvg(svg,outputDeviceId);}
}
