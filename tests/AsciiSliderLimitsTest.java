package com.halftonestudio;

import java.util.Random;

public final class AsciiSliderLimitsTest {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args){
        Random r=new Random(582);
        for(int i=0;i<1000;i++){
            VinylEngine.Settings s=VinylEngine.Settings.defaults();
            s.pattern=VinylEngine.ASCII;s.anglePreset=VinylEngine.ANGLES_CUSTOM;
            s.minimumMm=.254f+r.nextFloat()*2;s.bridgeMm=r.nextFloat()*2;s.shapeScale=.3f+r.nextFloat()*.65f;
            for(VinylEngine.Layer l:s.layers)l.angle=r.nextFloat()*180;
            s.layers.get(1).enabled=false;s.layers.get(2).lineStyleOverride=VinylEngine.ROUND;
            float master=AsciiSliderLimits.floorIn(s,-1);
            float largest=AsciiSliderLimits.LOW;
            for(int k=0;k<4;k++){
                VinylEngine.Layer l=s.layers.get(k);float oldAngle=l.angle,oldSpacing=l.spacing;
                float floor=AsciiSliderLimits.floorIn(s,k);
                check(l.angle==oldAngle&&l.spacing==oldSpacing,"editor mutated");
                if(k==1||k==2){check(floor==AsciiSliderLimits.LOW,"inactive/non-ASCII constrained");continue;}
                largest=Math.max(largest,floor);
                double a=Math.toRadians(l.angle);
                check(AsciiScreenFootprint.size(VinylEngine.toMm(floor),s.bridgeMm,s.shapeScale,Math.cos(a),Math.sin(a))>=Math.max(.2f,s.minimumMm),"unsafe slider floor");
                check(Math.abs(floor/.005-Math.rint(floor/.005))<.0001,"off-grid spacing");
            }
            check(master==largest,"linked master missed layer");
            check(AsciiSliderLimits.hasRange(master)==(master<=AsciiSliderLimits.HIGH),"inverted range");
        }
        VinylEngine.Settings s=VinylEngine.Settings.defaults();s.pattern=VinylEngine.ROUND;
        check(!AsciiSliderLimits.applies(s,-1),"unrelated style constrained");
        s.layers.get(0).lineStyleOverride=VinylEngine.ASCII;
        check(AsciiSliderLimits.applies(s,-1),"override omitted");
        s.layers.get(0).silhouetteBase=true;
        check(!AsciiSliderLimits.applies(s,-1),"base constrained");
        s.layers.get(0).silhouetteBase=false;s.pattern=VinylEngine.ASCII;s.anglePreset=VinylEngine.ANGLES_CLASSIC;
        s.minimumMm=2;s.bridgeMm=1;s.shapeScale=.5f;
        s.layers.get(3).angle=0;float master=AsciiSliderLimits.floorIn(s,-1);
        check(s.layers.get(3).angle==0,"preset calculation mutated stored angle");
        check(master>=AsciiSliderLimits.floorIn(s,3),"preset master floor");
        check(AsciiSliderLimits.storedOutside(1,master),"invalid saved value not reported");
        check(!AsciiSliderLimits.hasRange(.405f),"empty legal range");
        check(!AsciiSliderLimits.storedOutside(VinylEngine.toMm(.2f),.2f),"valid stored endpoint rejected");
        System.out.println("PASS "+checks+" ASCII slider policy assertions");
    }
}
