package com.halftonestudio;

import java.util.Arrays;

/**
 * 592: translates a photo into the tones of a designed colour theme before a style matches colours.
 * Without it a brown or grey photo meets only one or two swatches of a teal and coral theme and the
 * other sheets stay almost empty. Half of the mapping follows lightness, half shares the picture out
 * evenly, so every sheet gets a real part. Transparent and masked pixels never count.
 */
final class ThemeTones {
    private ThemeTones(){}
    /** Styles whose engine matches photo colours to swatches (glass and signature looks map tones themselves). */
    static boolean applies(int style){
        return NewStyleColorSlots.multi(style)&&style!=VinylStyleSuite.GLASS&&!VinylStyleSuite.isSignature(style)
            &&!VinylStyleSuite.isMaze(style)&&!CamouflagePalette.isCamouflage(style);
    }
    static int[] apply(int[] argb,boolean[] allowed,int[] palette){
        final int k=palette.length,n=argb.length;if(k<2)return argb;
        Integer[] order=new Integer[k];double[] light=new double[k];for(int i=0;i<k;i++){order[i]=i;light[i]=StyleKit.toLab(palette[i])[0];}
        Arrays.sort(order,(a,b)->light[a]!=light[b]?Double.compare(light[a],light[b]):Integer.compare(a,b));
        int[] hist=new int[256];int total=0;
        for(int i=0;i<n;i++){if((i&65535)==0)StyleKit.checkCancelled();if((argb[i]>>>24)<128||allowed!=null&&!allowed[i])continue;hist[luma(argb[i])]++;total++;}
        if(total==0)return argb;
        int lo=0,hi=255,cut=total/40;for(int s=hist[0];s<=cut&&lo<254;)s+=hist[++lo];for(int s=hist[255];s<=cut&&hi>lo+1;)s+=hist[--hi];
        int[] ramp=new int[256];double below=0;
        // A flat photo has no tones to share out: it keeps one swatch instead of amplified noise.
        double even=Math.min(.5,(hi-lo)/120.);
        for(int v=0;v<256;v++){
            double rank=(below+hist[v]*.5)/total,line=Math.max(0,Math.min(1,(v-lo)/(double)(hi-lo)));below+=hist[v];
            double at=(even*rank+(1-even)*line)*k-.5;at=Math.max(0,Math.min(k-1,at));
            int a=(int)at,b=Math.min(k-1,a+1);double f=Math.max(0,Math.min(1,(at-a-.5)*3+.5));
            ramp[v]=mix(palette[order[a]],palette[order[b]],f)&0xffffff;
        }
        int[] out=new int[n];for(int i=0;i<n;i++)out[i]=(argb[i]&0xff000000)|ramp[luma(argb[i])];
        return out;
    }
    private static int luma(int c){return (54*((c>>>16)&255)+183*((c>>>8)&255)+19*(c&255))>>8;}
    private static int mix(int a,int b,double f){int r=0;for(int s=0;s<=16;s+=8)r|=(int)Math.round(((a>>>s)&255)*(1-f)+((b>>>s)&255)*f)<<s;return r;}
}
