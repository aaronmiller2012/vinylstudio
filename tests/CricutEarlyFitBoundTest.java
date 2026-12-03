package com.halftonestudio;

import java.util.Random;

/** Early refusal must not use the larger size-dialog margin. */
public final class CricutEarlyFitBoundTest {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private static final double EPS=.002;
    public static void main(String[] args){
        // 582 P0#3: boundaries follow the enforced 11 in limit (was 10.9 / 11.4 against 11.5 in).
        final double limitIn=CricutMatPreflight.LIMIT_SHORT_IN;
        double inches=limitIn-.6;
        CricutSizeAdvisor.Estimate high=CricutSizeAdvisor.estimate(inches,100,100,true,2.5f,1f,0f,false);
        CricutSizeAdvisor.Estimate low=CricutSizeAdvisor.minimumEstimate(inches,100,100,true,2.5f,1f,0f,false,null);
        check(!high.fits12x12&&low.fits12x12,"Small-margin sheet wrongly refused");
        SheetFrame standard=SheetFrame.of((float)(inches*25.4),(float)(inches*25.4),true,2.5f,1f,null,0f,false);
        check(Math.abs(low.sheetWidthMm-standard.boardWidthMm())<EPS,"Lower bound disagrees with standard frame");
        check(CricutMatPreflight.fitsMat(standard.boardWidthMm(),standard.boardHeightMm(),"12x12"),"Standard frame does not fit");
        check(CricutSizeAdvisor.minimumEstimate(limitIn-.1,100,100,false,2.5f,1f,30f,false,null).fits12x12,"Unmarked specialty may have no margin");
        check(!CricutSizeAdvisor.minimumEstimate(12,100,100,false,2.5f,1f,0f,false,null).fits12x24,"Oversize art passes lower bound");
        Random random=new Random(581);
        for(int i=0;i<2000;i++){
            int sw=100+random.nextInt(201),sh=100+random.nextInt(201);
            double width=4+random.nextDouble()*16;
            float w=(float)(width*25.4),h=(float)(width*25.4*sh/sw);
            float d=2+random.nextFloat()*4,clear=random.nextFloat()*2,pad=random.nextFloat()*30;
            boolean reg=random.nextBoolean(),circle=random.nextBoolean();
            float[][] marks=null;
            if(reg&&i%3==1)marks=RegistrationMarks.aboveBelowPositions(w,h,d,clear);
            if(reg&&i%3==2)marks=new float[][]{{-20,-20},{w+20,-20},{-20,h+20},{w+20,h+20}};
            CricutSizeAdvisor.Estimate bound=CricutSizeAdvisor.minimumEstimate(width,sw,sh,reg,d,clear,pad,circle,marks);
            for(float actualPad:new float[]{pad,SheetFrame.SPECIALTY_PADDING_MM}){
                SheetFrame actual=SheetFrame.of(w,h,reg,d,clear,marks,actualPad,circle);
                check(bound.sheetWidthMm<=actual.boardWidthMm()+EPS&&bound.sheetHeightMm<=actual.boardHeightMm()+EPS,"Lower bound exceeds actual frame");
                check(!CricutMatPreflight.fitsMat(actual.boardWidthMm(),actual.boardHeightMm(),"12x12")||bound.fits12x12,"False early refusal on short mat");
                check(!CricutMatPreflight.fitsMat(actual.boardWidthMm(),actual.boardHeightMm(),"12x24")||bound.fits12x24,"False early refusal on long mat");
            }
        }
        System.out.println("PASS "+checks+" early mat-fit bound checks");
    }
}
