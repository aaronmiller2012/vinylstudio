package com.halftonestudio;

import java.util.Arrays;
import java.util.Random;

public final class PhotoCropRotationFrameTest {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args){
        Random r=new Random(581);
        float[] ratios={.5f,.8f,1f,1.25f,2f};
        for(int i=0;i<1500;i++){
            int w=80+r.nextInt(2321),h=80+r.nextInt(2321),from=r.nextInt(4);
            float aspect=ratios[r.nextInt(ratios.length)];
            float[] anchor=PhotoCropMath.fitAspect(new float[]{.12f,.21f,.84f,.91f},
                PhotoCropRotation.width(w,h,from),PhotoCropRotation.height(w,h,from),aspect);
            float[] snapshot=anchor.clone();
            for(int delta=-8;delta<=8;delta++){
                int to=from+delta;
                float[] result=PhotoCropRotation.frame(anchor,from,to,w,h,aspect);
                check(PhotoCropRotation.valid(result),"valid bounds");
                double physical=(result[2]-result[0])*PhotoCropRotation.width(w,h,to)/
                    ((result[3]-result[1])*PhotoCropRotation.height(w,h,to));
                check(Math.abs(physical-aspect)<.0002,"aspect lock changed");
                check(Arrays.equals(result,PhotoCropRotation.frame(anchor,from,to+4,w,h,aspect)),"orientation-cycle drift");
                if(delta%4==0)check(Arrays.equals(anchor,result),"return to anchor changed crop");
            }
            check(Arrays.equals(snapshot,anchor),"source anchor mutated");
            check(Arrays.equals(PhotoCropRotation.frame(anchor,from,from+1,w,h,0),PhotoCropRotation.turn(anchor,true)),"free crop changed");
        }
        System.out.println("PASS "+checks+" stable aspect-locked rotation checks");
    }
}
