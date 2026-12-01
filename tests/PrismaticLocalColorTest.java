package com.halftonestudio;

import java.util.Arrays;
import java.util.Random;

public final class PrismaticLocalColorTest {
    private static int checks;
    private static void ok(boolean pass,String why){checks++;if(!pass)throw new AssertionError(why);}
    private static int gray(int x){return 0xff000000|(x<<16)|(x<<8)|x;}
    private static int legacy(int[] colors,int count){
        float r=0,g=0,b=0,total=0;
        for(int i=0;i<count;i++){
            int c=colors[i];float w=i==0?2f:1f;
            r+=w*((c>>>16)&255);g+=w*((c>>>8)&255);b+=w*(c&255);total+=w;
        }
        return 0xff000000|(Math.round(r/total)<<16)|(Math.round(g/total)<<8)|Math.round(b/total);
    }
    public static void main(String[] args){
        int[] edge={gray(20),gray(20),gray(20),gray(230),gray(230),gray(230),gray(230),gray(230),gray(230)};
        ok((PrismaticLocalColor.average(edge,9,1)&255)<(legacy(edge,9)&255)-50,"Dark edge washed out");
        for(int i=0;i<9;i++)edge[i]=gray(255-(edge[i]&255));
        ok((PrismaticLocalColor.average(edge,9,1)&255)>(legacy(edge,9)&255)+50,"Highlight washed out");
        Arrays.fill(edge,gray(200));edge[0]=gray(0);
        ok(PrismaticLocalColor.average(edge,9,1)==legacy(edge,9),"Single dark pixel amplified");
        edge[0]=gray(255);Arrays.fill(edge,1,9,gray(10));
        ok(PrismaticLocalColor.average(edge,9,1)==legacy(edge,9),"Single bright pixel amplified");
        int[] chromatic={0xffff0000,0xffff0000,0xffff0000,0xff006f00,0xff006f00,0xff006f00};
        ok(((PrismaticLocalColor.average(chromatic,6,1)>>>16)&255)>((legacy(chromatic,6)>>>16)&255),"Chromatic edge lost");
        Random rng=new Random(582);
        for(int trial=0;trial<2000;trial++){
            int[] colors=new int[9];int count=1+rng.nextInt(9);
            for(int i=0;i<9;i++)colors[i]=0xff000000|rng.nextInt(0x1000000);
            ok(PrismaticLocalColor.average(colors,count,0)==legacy(colors,count),"Feature zero changed legacy mean");
            int actual=PrismaticLocalColor.average(colors,count,.76f);
            ok(actual==PrismaticLocalColor.average(colors,count,.76f),"Non-deterministic mean");
            for(int shift:new int[]{0,8,16}){
                int lo=255,hi=0;for(int i=0;i<count;i++){int v=(colors[i]>>>shift)&255;lo=Math.min(lo,v);hi=Math.max(hi,v);}
                int v=(actual>>>shift)&255;ok(v>=lo&&v<=hi,"Color outside sample range");
            }
            int uniform=colors[0];Arrays.fill(colors,uniform);
            ok(PrismaticLocalColor.average(colors,count,1)==uniform,"Flat color drift");
        }
        System.out.println("PASS "+checks+" prismatic local color checks");
    }
}
