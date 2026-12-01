package com.halftonestudio;

/** Exhaustive representative aspect/size combinations plus extreme and invalid cases. */
public final class RasterPreviewLayoutHostTest {
    private static void require(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private static void check(double w,double h,int max,int min,double preferred){
        RasterPreviewLayout out=RasterPreviewLayout.fit(w,h,max,min,preferred);
        require(out.width>=1&&out.height>=1&&out.width<=max&&out.height<=max,"side limit");
        require(Math.max(out.width,out.height)>=Math.min(min,max),"minimum long edge");
        require(Math.abs(out.width-w*out.scale)<=1.000001,"width rounding");
        require(Math.abs(out.height-h*out.scale)<=1.000001,"height rounding");
        require(out.offsetX>=0&&out.offsetX<=.500001&&out.offsetY>=0&&out.offsetY<=.500001,"centering");
        require(Math.abs((w*out.scale)/(h*out.scale)/(w/h)-1)<1e-10,"uniform geometry");
        require((long)out.width*out.height<=(long)max*max,"memory cap");
    }
    private static void invalid(double w,double h,int max,int min,double preferred){
        try{RasterPreviewLayout.fit(w,h,max,min,preferred);throw new AssertionError("invalid size accepted");}
        catch(IllegalArgumentException expected){}
    }
    public static void main(String[] args){
        int cases=0;
        for(double w:new double[]{.01,1,25.4,100,279.4,400,600,1000,2400,6000})
        for(double h:new double[]{.01,1,25.4,100,279.4,400,600,1000,2400,6000})
        for(int max:new int[]{1,120,320,360,720,1200,1600,3000,4096})
        for(int min:new int[]{1,320})
        for(double scale:new double[]{.5,1,6}){
            check(w,h,max,min,scale);cases++;
        }
        RasterPreviewLayout portrait=RasterPreviewLayout.fit(600,1000,360,320,1);
        require(portrait.width==216&&portrait.height==360,"portrait aspect regression");
        RasterPreviewLayout landscape=RasterPreviewLayout.fit(1000,400,360,320,1);
        require(landscape.width==360&&landscape.height==144,"landscape aspect regression");
        invalid(0,100,360,320,1);invalid(-1,100,360,320,1);invalid(Double.NaN,100,360,320,1);
        invalid(100,Double.POSITIVE_INFINITY,360,320,1);invalid(100,100,0,320,1);
        invalid(100,100,4097,320,1);invalid(100,100,360,0,1);invalid(100,100,360,320,0);
        System.out.println("PASS uniform bounded raster preview layout: "+cases+" combinations, portrait/landscape and invalid inputs");
    }
}
