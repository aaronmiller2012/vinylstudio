package com.halftonestudio;
import java.util.Arrays;
import java.util.Random;
public final class CmykAccentBank582Test {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args){
        Random r=new Random(582);
        for(int trial=0;trial<1000;trial++){
            int[] bank=new int[4],physical=new int[8];
            for(int i=0;i<4;i++)bank[i]=r.nextInt()|0xff000000;
            for(int count=4;count<=8;count++){
                for(int i=0;i<8;i++)physical[i]=r.nextInt()|0xff000000;
                int[] original=physical.clone(),before=bank.clone();
                CmykAccentBank.syncActive(physical,count,bank);
                for(int i=0;i<4;i++)check(bank[i]==(i<count-4?physical[i+3]:before[i]),"active sync or parked preservation");
                check(Arrays.equals(original,physical),"physical palette modified");
            }
            int[] full=bank.clone();
            CmykAccentBank.syncActive(physical,4,bank);
            check(Arrays.equals(full,bank),"four-channel mode lost parked accents");
        }
        System.out.println("PASS "+checks+" CMYK accent bank assertions");
    }
}
