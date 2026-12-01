package com.halftonestudio;

import java.util.Random;

public final class PrismaticRibbonContinuityTest {
    private static int checks;
    private static void ok(boolean pass,String why){checks++;if(!pass)throw new AssertionError(why);}
    private static float[] lab(float l,float a,float b){return new float[]{l,a,b};}
    public static void main(String[] args){
        float[] mid=lab(50,10,20);
        ok(PrismaticRibbonContinuity.scale(mid,mid,1)>1,"Flat tone must favor continuity");
        ok(PrismaticRibbonContinuity.scale(mid,lab(90,10,20),1)<1,"Highlight boundary suppressed");
        ok(PrismaticRibbonContinuity.scale(mid,lab(10,10,20),1)<1,"Shadow boundary suppressed");
        ok(PrismaticRibbonContinuity.scale(mid,lab(50,-40,20),1)<1,"Chromatic boundary suppressed");
        ok(PrismaticRibbonContinuity.scale(mid,null,1)==1,"Snip boundary changed penalty");
        ok(PrismaticRibbonContinuity.scale(null,mid,1)==1,"Lane boundary changed penalty");
        // For identical local color evidence, change only the cost of switching.
        ok(110<100*PrismaticRibbonContinuity.scale(mid,mid,1),"Smooth-area switch not discouraged");
        ok(80>100*PrismaticRibbonContinuity.scale(mid,lab(90,10,20),1),"Strong-edge switch not allowed");
        Random rng=new Random(583);
        for(int trial=0;trial<3000;trial++){
            float[] a=lab(rng.nextFloat()*100,rng.nextFloat()*200-100,rng.nextFloat()*200-100);
            float[] b=lab(rng.nextFloat()*100,rng.nextFloat()*200-100,rng.nextFloat()*200-100);
            float f=rng.nextFloat();
            float value=PrismaticRibbonContinuity.scale(a,b,f);
            ok(Float.isFinite(value)&&value>=.55f&&value<=1.30f,"Unbounded transition penalty");
            ok(value==PrismaticRibbonContinuity.scale(b,a,f),"Direction-dependent edge penalty");
            ok(PrismaticRibbonContinuity.scale(a,b,0)==1f,"Zero feature emphasis changed behavior");
            ok(value==PrismaticRibbonContinuity.scale(a,b,f),"Non-deterministic transition weight");
        }
        float prev=Float.POSITIVE_INFINITY;
        for(int delta=0;delta<=100;delta++){
            float value=PrismaticRibbonContinuity.scale(lab(0,0,0),lab(delta,0,0),1);
            ok(value<=prev,"Penalty increased with stronger edge");prev=value;
        }
        System.out.println("PASS "+checks+" prismatic transition weighting checks");
    }
}
