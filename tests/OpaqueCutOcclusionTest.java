package com.halftonestudio;

import java.util.Random;

public final class OpaqueCutOcclusionTest {
    private static int checks;
    private static void ok(boolean b,String message){checks++;if(!b)throw new AssertionError(message);}
    private static float[] rect(float x,float y,float w,float h){return new float[]{x,y,x+w,y,x+w,y+h,x,y+h};}
    private static float[] reverse(float[] p){float[] out=new float[p.length];for(int i=0;i<p.length;i+=2){out[i]=p[p.length-2-i];out[i+1]=p[p.length-1-i];}return out;}
    public static void main(String[] args){
        float[] upper=rect(0,0,10,10);
        ok(OpaqueCutOcclusion.fullyCovered(rect(2,2,6,6),upper,1),"Interior piece retained");
        ok(OpaqueCutOcclusion.fullyCovered(rect(2,2,6,6),reverse(upper),1),"Winding changed result");
        ok(!OpaqueCutOcclusion.fullyCovered(rect(0,2,6,6),upper,1),"Touching piece removed");
        ok(!OpaqueCutOcclusion.fullyCovered(rect(9,2,2,6),upper,1),"Visible sliver removed");
        ok(!OpaqueCutOcclusion.fullyCovered(rect(.5f,2,6,6),upper,1),"Assembly margin ignored");
        ok(!OpaqueCutOcclusion.fullyCovered(rect(2,2,6,6),upper,0),"Missing margin accepted");
        ok(!OpaqueCutOcclusion.fullyCovered(rect(2,2,6,6),upper,Double.NaN),"Nonfinite margin accepted");
        ok(!OpaqueCutOcclusion.fullyCovered(rect(2,2,6,6),new float[]{0,0,10,0,10,10,5,4,0,10},1),"Concave cover accepted");
        ok(!OpaqueCutOcclusion.fullyCovered(rect(2,2,6,6),new float[]{0,0,10,10,0,10,10,0},1),"Crossing cover accepted");
        ok(!OpaqueCutOcclusion.fullyCovered(rect(2,2,6,6),new float[]{0,0,10,0,10,0,10,10,0,10},1),"Degenerate edge accepted");
        ok(!OpaqueCutOcclusion.fullyCovered(new float[]{0,0,Float.NaN,1,2,2},upper,1),"Nonfinite lower accepted");
        ok(!OpaqueCutOcclusion.fullyCovered(rect(2,2,6,6),new float[]{0,0,10,0,10,10,0,10,0,0,10,0,10,10,0,10},1),"Multiply wound cover accepted");
        ok(!OpaqueCutOcclusion.fullyCovered(rect(2,2,6,6),new float[514],1),"Unbounded complex contour accepted");
        Random rng=new Random(581);
        for(int trial=0;trial<2000;trial++){
            float x=rng.nextInt(200)-100,y=rng.nextInt(200)-100;
            float w=4+rng.nextInt(100),h=4+rng.nextInt(100);
            float[] cover=rect(x,y,w,h);
            ok(OpaqueCutOcclusion.fullyCovered(rect(x+1,y+1,w-2,h-2),cover,.75),"Contained rectangle rejected");
            ok(!OpaqueCutOcclusion.fullyCovered(rect(x+.5f,y+1,w-2,h-2),cover,.75),"Insufficient margin accepted");
            ok(!OpaqueCutOcclusion.fullyCovered(rect(x-1,y+1,w-2,h-2),cover,.75),"Exposed region removed");
            ok(OpaqueCutOcclusion.fullyCovered(rect(x+1,y+1,w-2,h-2),reverse(cover),.75),"Reverse winding rejected");
        }
        System.out.println("PASS "+checks+" whole-piece occlusion checks");
    }
}
