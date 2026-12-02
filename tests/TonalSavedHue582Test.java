package com.halftonestudio;
import java.util.Arrays;
import java.util.Random;
public final class TonalSavedHue582Test {
    public static void main(String[] args){
        Random r=new Random(582);int checks=0;
        for(int trial=0;trial<1000;trial++){
            int n=2+r.nextInt(7),hue=r.nextInt(361)-180;
            int[] old=new int[8],bases=new int[n],order=new int[n];
            for(int i=0;i<8;i++)old[i]=r.nextInt()|0xff000000;
            for(int i=0;i<n;i++){bases[i]=r.nextInt()|0xff000000;order[i]=i;}
            for(int i=n-1;i>0;i--){int j=r.nextInt(i+1),v=order[i];order[i]=order[j];order[j]=v;}
            int[] before=old.clone(),mapped=TonalPaletteMapping.fromBasePhysical(old,bases,order);
            if(!Arrays.equals(old,before))throw new AssertionError("old overrides mutated");checks++;
            int[] displayed=TonalPaletteMapping.display(new int[n],order,mapped,0,hue);
            for(int i=0;i<n;i++){
                if(mapped[order[i]]!=bases[i]||displayed[i]!=PaletteHueShift.rotateOne(bases[i],hue))
                    throw new AssertionError("saved hue not applied exactly once");
                checks++;
            }
            for(int i=n;i<8;i++){if(mapped[i]!=old[i])throw new AssertionError("inactive override changed");checks++;}
        }
        System.out.println("PASS "+checks+" tonal saved hue assertions");
    }
}
