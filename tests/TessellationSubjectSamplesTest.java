package com.halftonestudio;

import java.util.Arrays;
import java.util.Random;

public final class TessellationSubjectSamplesTest {
    private static int checks;
    private static void ok(boolean pass,String why){checks++;if(!pass)throw new AssertionError(why);}
    private static final Runnable NOOP=()->{};
    public static void main(String[] args){
        boolean[] sparse=new boolean[120000];
        for(int i=1;i<sparse.length;i+=10)sparse[i]=true;
        int[] samples=TessellationSubjectSamples.indices(sparse,12000,NOOP);
        ok(samples.length==12000,"Sparse Snip underrepresented");
        ok(samples[0]==1&&samples[samples.length-1]==119991,"Wrong sparse endpoints");
        ok(TessellationSubjectSamples.indices(new boolean[100],12000,NOOP).length==0,"Empty subject sampled");
        int[] calls={0};
        TessellationSubjectSamples.indices(sparse,17,()->calls[0]++);
        ok(calls[0]>=30,"Cancellation not checked regularly");
        Random rng=new Random(584);
        for(int trial=0;trial<500;trial++){
            boolean[] valid=new boolean[1+rng.nextInt(2000)];
            int[] population=new int[valid.length];int n=0;
            for(int i=0;i<valid.length;i++)if(valid[i]=rng.nextBoolean())population[n++]=i;
            int limit=1+rng.nextInt(120);
            int[] actual=TessellationSubjectSamples.indices(valid,limit,NOOP);
            ok(actual.length==Math.min(n,limit),"Sample budget mismatch");
            ok(Arrays.equals(actual,TessellationSubjectSamples.indices(valid,limit,NOOP)),"Nondeterministic sample");
            for(int i=0;i<actual.length;i++){
                ok(actual[i]==population[(int)(((2L*i+1)*n)/(2L*actual.length))],"Incorrect valid-rank sample");
                ok(valid[actual[i]]&&(i==0||actual[i]>actual[i-1]),"Invalid or duplicate sample");
            }
        }
        System.out.println("PASS "+checks+" subject sampling checks");
    }
}
