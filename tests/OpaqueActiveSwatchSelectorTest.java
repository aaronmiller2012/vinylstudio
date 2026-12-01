package com.halftonestudio;

import java.util.Arrays;
import java.util.Random;

public final class OpaqueActiveSwatchSelectorTest {
    private static int checks;
    private static void ok(boolean b,String message){checks++;if(!b)throw new AssertionError(message);}
    private static double error(double[] a,double[] b){return 1.45*Math.pow(a[0]-b[0],2)+Math.pow(a[1]-b[1],2)+Math.pow(a[2]-b[2],2);}
    private static double score(double[][] samples,double[][] chips,int mask){
        int[] nearest=new int[samples.length], population=new int[8];
        for(int j=0;j<samples.length;j++){
            for(int i=1;i<8;i++)if(error(samples[j],chips[i])<error(samples[j],chips[nearest[j]]))nearest[j]=i;
            population[nearest[j]]++;
        }
        double sum=0;
        for(int j=0;j<samples.length;j++){
            double min=Double.POSITIVE_INFINITY;
            for(int i=0;i<8;i++)if((mask&(1<<i))!=0)min=Math.min(min,error(samples[j],chips[i]));
            sum+=min*Math.min(3,Math.sqrt((double)samples.length/population[nearest[j]]));
        }
        return sum;
    }
    public static void main(String[] args){
        double[][] chips={{.5,0,0},{.6,0,0},{.95,0,0},{.1,0,0},{.2,0,0},{.3,0,0},{.4,0,0},{.05,0,0}};
        double[][] samples=new double[100][];
        Arrays.fill(samples,chips[1]); Arrays.fill(samples,0,4,chips[2]); Arrays.fill(samples,4,10,chips[0]);
        ok(OpaqueActiveSwatchSelector.select(samples,chips,0,2)[1]==2,"Minority highlight lost");
        double[][] inverted=new double[8][3];
        for(int i=0;i<8;i++)inverted[i][0]=1-chips[i][0];
        Arrays.fill(samples,inverted[1]); Arrays.fill(samples,0,4,inverted[2]); Arrays.fill(samples,4,10,inverted[0]);
        ok(OpaqueActiveSwatchSelector.select(samples,inverted,0,2)[1]==2,"Minority shadow lost");
        Random rng=new Random(580);
        for(int trial=0;trial<80;trial++){
            chips=new double[8][3]; samples=new double[24][3];
            for(double[][] array:new double[][][]{chips,samples})for(double[] c:array){c[0]=rng.nextDouble();c[1]=rng.nextDouble()*.4-.2;c[2]=rng.nextDouble()*.4-.2;}
            int base=trial%8;
            for(int count=2;count<=8;count++){
                int[] result=OpaqueActiveSwatchSelector.select(samples,chips,base,count);
                int mask=0;for(int i=0;i<count;i++)mask|=1<<result[i];
                int[] sorted=result.clone();Arrays.sort(sorted);
                ok(Arrays.equals(sorted,new int[]{0,1,2,3,4,5,6,7}),"Chip lost or duplicated");
                ok(result[0]==base,"Foundation moved");
                ok(Arrays.equals(result,OpaqueActiveSwatchSelector.select(samples,chips,base,count)),"Non-deterministic order");
                double chosen=score(samples,chips,mask);
                for(int other=1;other<256;other++)if((other&(1<<base))!=0&&Integer.bitCount(other)==count)
                    ok(chosen<=score(samples,chips,other)+1e-9,"Better weighted subset exists");
            }
        }
        double[][] duplicates=new double[8][3];
        int[] result=OpaqueActiveSwatchSelector.select(new double[][]{{0,0,0}},duplicates,7,4);
        Arrays.sort(result);ok(Arrays.equals(result,new int[]{0,1,2,3,4,5,6,7}),"Duplicate RGB chips lost identity");
        System.out.println("PASS "+checks+" active swatch checks");
    }
}
