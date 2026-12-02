package com.halftonestudio;

import java.util.Arrays;
import java.util.Random;

/** Minimum-width feasibility, not a promise that the cut-path budget will fit. */
public final class AsciiPhysicalSettingsTest {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args){
        Random random=new Random(581);
        for(int i=0;i<5000;i++){
            float min=.2f+random.nextFloat()*3f,gap=random.nextFloat()*3f,scale=.3f+random.nextFloat()*.7f;
            double angle=random.nextDouble()*Math.PI*2,ca=Math.cos(angle),sa=Math.sin(angle);
            float required=AsciiScreenFootprint.minimumSpacing(min,gap,scale,ca,sa);
            check(AsciiScreenFootprint.size(required,gap,scale,ca,sa)>=min,"floor cannot fit minimum");
            check(AsciiScreenFootprint.size(required*.999f,gap,scale,ca,sa)<min,"floor not minimal");
            double suggested=AsciiScreenFootprint.suggestedSpacingIn(min,gap,scale,ca,sa);
            check(AsciiScreenFootprint.size((float)(suggested*25.4),gap,scale,ca,sa)+.00001>=min,"rounded advice too small");
            check(Math.abs(suggested/.005-Math.rint(suggested/.005))<1e-7,"not a slider increment");
        }
        VinylEngine.Settings s=VinylEngine.Settings.defaults();
        s.pattern=VinylEngine.ASCII;s.widthMm=100;s.marginMm=2;s.registration=false;
        s.minimumMm=.8f;s.bridgeMm=.5f;s.masterSpacingMm=1.65f;s.shapeScale=.3f;
        int[] pixels=new int[48*48];Arrays.fill(pixels,0xff101010);
        boolean refused=false;
        try{VinylEngine.generate(pixels,48,48,s);}catch(IllegalArgumentException e){
            refused=e.getMessage().contains("glyphs cannot meet the minimum cut width")&&e.getMessage().contains("Spacing to at least");
        }
        check(refused,"impossible ASCII settings silently produced blank art");
        Arrays.fill(pixels,0x00000000);
        check(VinylEngine.generate(pixels,48,48,s).count()==0,"transparent source should remain blank");
        Arrays.fill(pixels,0xff101010);s.masterSpacingMm=5f;s.shapeScale=.88f;
        VinylEngine.Result result=VinylEngine.generate(pixels,48,48,s);
        check(result.count()>0,"feasible artwork missing");
        check(VinylEngine.validateExport(result)==null,"feasible artwork invalid");
        System.out.println("PASS "+checks+" ASCII physical settings assertions");
    }
}
