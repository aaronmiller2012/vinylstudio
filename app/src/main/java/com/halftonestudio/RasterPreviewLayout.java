package com.halftonestudio;

/** One uniform transform for raster-only artwork previews. Never changes cut geometry. */
final class RasterPreviewLayout {
    final int width, height;
    final double scale, offsetX, offsetY;
    private RasterPreviewLayout(int width,int height,double scale,double sourceW,double sourceH){
        this.width=width;this.height=height;this.scale=scale;
        offsetX=Math.max(0,(width-sourceW*scale)*.5);
        offsetY=Math.max(0,(height-sourceH*scale)*.5);
    }
    /** Minimum applies only to the LONG edge. The maximum always wins. */
    static RasterPreviewLayout fit(double sourceW,double sourceH,int maxSide,int minLongSide,double preferredScale){
        if(!Double.isFinite(sourceW)||!Double.isFinite(sourceH)||sourceW<=0||sourceH<=0||
                maxSide<1||maxSide>4096||minLongSide<1||
                !Double.isFinite(preferredScale)||preferredScale<=0)
            throw new IllegalArgumentException("Invalid raster preview size");
        double longEdge=Math.max(sourceW,sourceH);
        double target=Math.min(maxSide,Math.max(Math.min(minLongSide,maxSide),longEdge*preferredScale));
        double scale=target/longEdge;
        if(!Double.isFinite(scale)||scale<=0)throw new IllegalArgumentException("Invalid raster preview scale");
        int w=Math.max(1,Math.min(maxSide,(int)Math.ceil(sourceW*scale)));
        int h=Math.max(1,Math.min(maxSide,(int)Math.ceil(sourceH*scale)));
        return new RasterPreviewLayout(w,h,scale,sourceW,sourceH);
    }
}
