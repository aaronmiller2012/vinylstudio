package com.halftonestudio;
import java.util.Arrays;
import java.util.Random;
public final class NamedPaletteSnapshot582Test {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args){
        Random r=new Random(582);
        for(int trial=0;trial<1000;trial++){
            int[] live=new int[9];for(int i=0;i<live.length;i++)live[i]=r.nextInt()|0xff000000;
            int[] original=live.clone(),slots={0,3,8},colors={r.nextInt(),r.nextInt(),r.nextInt()};
            check(NamedPaletteSnapshot.capture(live,true,false,slots,colors)==null,"unfinished auto capture accepted");
            int[] manual=NamedPaletteSnapshot.capture(live,false,false,null,null);
            check(Arrays.equals(live,manual)&&manual!=live,"manual capture not isolated");
            int[] result=NamedPaletteSnapshot.capture(live,true,true,slots,colors);
            for(int i=0;i<9;i++)check(result[i]==(i==0?colors[0]:i==3?colors[1]:i==8?colors[2]:original[i]),"slot mapping or fallback changed");
            result[0]^=1;manual[1]^=1;
            check(Arrays.equals(live,original),"capture mutated editor swatches");
        }
        System.out.println("PASS "+checks+" named palette snapshot assertions");
    }
}
