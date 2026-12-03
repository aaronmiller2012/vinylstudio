package com.halftonestudio;

/** 582 audit P0#4: one minimum-cut-width policy for render, validation and export.
 * Fresh and legacy projects; the stored value is never rewritten; real engine renders. */
public final class CutWidthPolicy582Test {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private static final float FLOOR=VinylEngine.MINIMUM_CUT_WIDTH_MM;

    public static void main(String[] args){
        // Effective value: floor below, stored value at or above (legacy parse range 0.051..20 mm).
        check(FLOOR==.254f,"software floor is 0.010 in");
        for(float raw:new float[]{.051f,.1f,.18f,.2539f}){
            check(CutWidthPolicy.effectiveMm(raw)==FLOOR,"legacy "+raw+" mm must take effect at the floor");
            check(CutWidthPolicy.raisedToFloor(raw),"legacy "+raw+" mm must be reported as raised");
        }
        for(float raw:new float[]{FLOOR,.3f,.65f,.8f,1.1f,3.048f,5f,20f}){
            check(CutWidthPolicy.effectiveMm(raw)==raw,raw+" mm must be kept");
            check(!CutWidthPolicy.raisedToFloor(raw),raw+" mm is not raised");
        }
        check(CutWidthPolicy.effectiveMm(Float.NaN)==FLOOR&&CutWidthPolicy.effectiveMm(Float.POSITIVE_INFINITY)==FLOOR,"non-finite");
        check(CutWidthPolicy.raisedToFloor(Float.NaN),"non-finite is reported");
        // Same rule as the specialty suite and the physical slider floors.
        for(float raw=.05f;raw<4f;raw+=.013f){
            check(CutWidthPolicy.effectiveMm(raw)==VinylStyleSuite.cutMinimumMm(raw),"specialty suite disagrees at "+raw);
            check(CutWidthPolicy.effectiveMm(raw)==PhysicalSliderFloor.featureMm(raw),"physical floor disagrees at "+raw);
        }

        // Snapshot: carries the effective value, never touches the stored one.
        VinylEngine.Settings stored=VinylEngine.Settings.defaults();
        stored.minimumMm=.1f;stored.widthMm=101.6f;stored.registration=false;
        VinylEngine.Settings snap=CutWidthPolicy.snapshot(stored);
        check(snap!=stored&&snap.minimumMm==FLOOR,"snapshot must carry the floor");
        check(stored.minimumMm==.1f,"stored legacy value rewritten");
        stored.minimumMm=.8f;
        check(CutWidthPolicy.snapshot(stored).minimumMm==.8f,"value above the floor must pass through");

        // Custom slider shows the effective value: low end is the floor; larger saved values widen the range.
        check(Math.abs(VinylEngine.toMm(CutWidthPolicy.SLIDER_MIN_IN)-FLOOR)<1e-4f,"slider low end is the floor");
        check(CutWidthPolicy.sliderMaxIn(.1f)==CutWidthPolicy.SLIDER_MAX_IN,"legacy small value keeps the range");
        check(CutWidthPolicy.sliderMaxIn(1.1f)==CutWidthPolicy.SLIDER_MAX_IN,"profile value keeps the range");
        check(CutWidthPolicy.sliderMaxIn(VinylEngine.toMm(.120f))==CutWidthPolicy.SLIDER_MAX_IN,"exact top keeps the range");
        for(float raw:new float[]{3.2f,5f,20f}){
            float max=CutWidthPolicy.sliderMaxIn(raw);
            check(max>=VinylEngine.toInches(raw)-1e-5f&&max-VinylEngine.toInches(raw)<CutWidthPolicy.SLIDER_STEP_IN+1e-5f,"range must just include "+raw+" mm, got "+max);
        }

        // Cut panel text names the value in effect, and the saved value when raised.
        String fresh=CutWidthPolicy.summary(FLOOR),legacy=CutWidthPolicy.summary(.1f),large=CutWidthPolicy.summary(5f);
        check(fresh.contains("0.010 in")&&fresh.contains("not a material guarantee"),fresh);
        check(legacy.contains("in effect: 0.010 in")&&legacy.contains("saved 0.004 in")&&legacy.contains("kept until you change it"),legacy);
        check(large.contains("in effect: 0.197 in (5.00 mm)"),large);

        // Real engine renders. Fresh projects: the snapshot is the identity (no geometry change).
        int w=72,h=72;int[] px=new int[w*h];
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){int g=(x*255/(w-1)+y*96/(h-1))%256;px[y*w+x]=0xff000000|(g<<16)|((255-g)<<8)|((g*3)&255);}
        VinylEngine.Settings freshProject=VinylEngine.Settings.defaults();
        freshProject.minimumMm=FLOOR;freshProject.widthMm=101.6f;freshProject.registration=false;
        String direct=report(VinylEngine.generate(px,w,h,freshProject.copy()));
        VinylEngine.Result viaPolicy=VinylEngine.generate(px,w,h,CutWidthPolicy.snapshot(freshProject));
        check(direct.equals(report(viaPolicy)),"fresh project geometry changed by the policy");
        check(viaPolicy.settings.minimumMm==FLOOR,"fresh render minimum");

        // Legacy project below the floor: rendered, validated and reported at the floor.
        VinylEngine.Settings legacyProject=freshProject.copy();legacyProject.minimumMm=.1f;
        VinylEngine.Result legacyRender=VinylEngine.generate(px,w,h,CutWidthPolicy.snapshot(legacyProject));
        check(legacyRender.settings.minimumMm==FLOOR,"legacy render must use the floor, got "+legacyRender.settings.minimumMm);
        check(report(legacyRender).equals(direct),"legacy-below-floor project must render exactly like a fresh one");
        check(VinylEngine.report(legacyRender).contains("Minimum requested cut width: 0.254 mm"),"cut report must state the effective minimum");
        check(legacyProject.minimumMm==.1f,"legacy stored value rewritten by a render");
        // Sensitivity: the raw legacy value really produces different geometry, so a path that
        // bypassed the policy would be caught by the comparison above.
        check(!report(VinylEngine.generate(px,w,h,legacyProject.copy())).equals(direct),"test image does not exercise the floor");

        // Legacy project above the floor (e.g. 0.8 mm material profile): untouched.
        VinylEngine.Settings conservative=freshProject.copy();conservative.minimumMm=.8f;
        check(report(VinylEngine.generate(px,w,h,conservative.copy())).equals(report(VinylEngine.generate(px,w,h,CutWidthPolicy.snapshot(conservative)))),
            "values above the floor must render exactly as before");
        System.out.println("PASS "+checks+" cut width policy assertions (fresh, legacy below/above floor, slider range, real renders)");
    }

    /** Geometry signature: every layer's SVG plus the cut report. */
    private static String report(VinylEngine.Result r){
        StringBuilder b=new StringBuilder();
        for(int i=0;i<r.settings.layers.size();i++)b.append(VinylEngine.svg(r,i)).append('\n');
        return b.toString();
    }
}
