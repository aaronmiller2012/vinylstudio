package com.halftonestudio;

import java.util.Arrays;
import java.util.Random;

public final class AsciiBudgetAdviceTest {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args){
        Random r=new Random(582);
        for(int i=0;i<5000;i++){
            float w=50+r.nextFloat()*350,h=50+r.nextFloat()*600,m=r.nextFloat()*10,sp=1.65f+r.nextFloat()*8.5f;
            double next=AsciiBudgetAdvice.suggestedIn(w,h,m,sp);
            check(next*25.4>=sp*1.15-1e-6,"coarser spacing");
            check(Math.abs(next/.005-Math.rint(next/.005))<1e-7,"slider increment");
            check(next>=AsciiBudgetAdvice.suggestedIn(w,h,m,sp*.9f),"spacing monotonicity");
            check(next>=AsciiBudgetAdvice.suggestedIn(w,h*.8f,m,sp),"area monotonicity");
        }
        check(AsciiBudgetAdvice.message(2,4990,1000,1000,0,10).contains("exceeds the current slider range"),"unreachable advice");
        VinylEngine.Settings s=VinylEngine.Settings.defaults();s.pattern=VinylEngine.ASCII;s.widthMm=279.4f;
        s.masterSpacingMm=2.5f;s.minimumMm=.254f;s.marginMm=2f;s.bridgeMm=.35f;s.shapeScale=.88f;s.registration=false;
        int[] px=new int[96*96];Arrays.fill(px,0xff000000);
        boolean refused=false;
        try{VinylEngine.generate(px,96,96,s);}catch(IllegalArgumentException e){
            refused=e.getMessage().contains("cut path budget")&&e.getMessage().contains("starting estimate")&&e.getMessage().contains("No partial sheet");
            System.out.println(e.getMessage());
        }
        check(refused,"missing budget-specific advice");
        check(s.masterSpacingMm==2.5f,"stored spacing mutated");
        System.out.println("PASS "+checks+" ASCII budget guidance assertions");
    }
}
