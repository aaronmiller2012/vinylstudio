package com.halftonestudio;
import java.util.Random;
public final class TessellationDiagnostics582Test {
    private static int checks;
    private static void check(boolean pass,String why){checks++;if(!pass)throw new AssertionError(why);}
    public static void main(String[] args){
        Random random=new Random(582);
        TessellationDiagnostics d=new TessellationDiagnostics();
        TessellationDiagnostics.Outcome[] outcomes=TessellationDiagnostics.Outcome.values();
        for(int trial=0;trial<1000;trial++){
            d.reset();int[] expected=new int[outcomes.length];int pieces=0;
            for(int i=0;i<100;i++){
                TessellationDiagnostics.Outcome o=outcomes[random.nextInt(outcomes.length)];
                int n=o==TessellationDiagnostics.Outcome.EMITTED?1+random.nextInt(4):0;
                d.record(o,n);expected[o.ordinal()]++;pieces+=n;
            }
            check(d.candidates()==100,"candidate accounting");
            check(d.contours()==pieces,"polygon accounting");
            for(TessellationDiagnostics.Outcome o:outcomes)check(d.count(o)==expected[o.ordinal()],"outcome accounting");
            check(d.attemptedOverlays()==expected[TessellationDiagnostics.Outcome.CLIP_EMPTY.ordinal()]+expected[TessellationDiagnostics.Outcome.EMITTED.ordinal()],"attempt accounting");
        }
        try{d.record(TessellationDiagnostics.Outcome.EMITTED,0);throw new AssertionError("empty emission accepted");}catch(IllegalArgumentException expected){checks++;}
        try{d.record(TessellationDiagnostics.Outcome.BASE,1);throw new AssertionError("base emitted as overlay");}catch(IllegalArgumentException expected){checks++;}
        d.reset();check(d.candidates()==0&&d.contours()==0,"reset failed");
        System.out.println("PASS "+checks+" tessellation diagnostic assertions");
    }
}
