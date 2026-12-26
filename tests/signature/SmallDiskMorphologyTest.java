package com.halftonestudio;

import java.util.*;

/** 590: the small-radius path of BinaryMorphology equals the exact distance transform bit for bit. */
public final class SmallDiskMorphologyTest {
    public static void main(String[] a){
        Random r=new Random(590);int cases=0;
        int[][] sizes={{1,1},{1,9},{9,1},{5,4},{13,40},{64,64},{97,53},{700,600}};
        for(int[] s:sizes)for(int t=0;t<(s[0]>500?3:25);t++){
            int w=s[0],h=s[1];boolean[] m=new boolean[w*h];double p=new double[]{0,1,.02,.5,.97}[t%5];
            for(int i=0;i<m.length;i++)m[i]=r.nextDouble()<p;
            if(t%2==1)for(int k=0;k<4;k++){int cx=r.nextInt(w),cy=r.nextInt(h),q=1+r.nextInt(12);for(int y=Math.max(0,cy-q);y<Math.min(h,cy+q);y++)for(int x=Math.max(0,cx-q);x<Math.min(w,cx+q);x++)m[y*w+x]=k%2==0;}
            for(int radius=0;radius<=BinaryMorphology.SMALL_RADIUS+1;radius++)for(boolean grow:new boolean[]{true,false}){
                // The distance transform's "no feature" value is w+h+1: meaningless on grids smaller than the radius.
                if(w+h+1<=radius)continue;
                boolean[] fast=new boolean[w*h],exact=new boolean[w*h],in=m.clone();
                BinaryMorphology.apply(m,fast,w,h,radius,false,grow);
                BinaryMorphology.forceDistanceTransform=true;BinaryMorphology.apply(m,exact,w,h,radius,false,grow);BinaryMorphology.forceDistanceTransform=false;
                if(!Arrays.equals(fast,exact))throw new AssertionError(w+"x"+h+" r="+radius+" dilation="+grow+" case "+t);
                if(!Arrays.equals(in,m))throw new AssertionError("input changed");cases++;
            }
        }
        System.out.println("PASS SmallDiskMorphologyTest ("+cases+" masks)");
    }
}
