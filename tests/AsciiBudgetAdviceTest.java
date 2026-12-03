package com.halftonestudio;

import java.util.Arrays;
import java.util.Random;

public final class AsciiBudgetAdviceTest {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private static String geometry(java.util.List<VinylEngine.Shape> shapes){
        StringBuilder b=new StringBuilder();
        for(VinylEngine.Shape shape:shapes){
            float[][] rings=shape.contours==null?new float[][]{shape.xy}:shape.contours;
            for(float[] ring:rings){b.append('[');for(float v:ring)b.append(Float.floatToIntBits(v)).append(',');b.append(']');}
            b.append(';');
        }
        return b.toString();
    }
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
        // ---- 582 P1 automatic path-budget allocation: grid, range and search helpers.
        for(int i=0;i<5000;i++){
            float req=.5f+r.nextFloat()*11f;int k=1+r.nextInt(40);
            float fit=AsciiBudgetAdvice.fitSpacingMm(req,k);
            check(fit>req,"a fit step must be coarser than the saved spacing");
            check(Math.abs(fit/25.4/.005-Math.rint(fit/25.4/.005))<1e-4,"fit spacing on the 0.005-in slider grid");
            check(fit<AsciiBudgetAdvice.fitSpacingMm(req,k+1),"fit steps increase");
            int max=AsciiBudgetAdvice.maxFitSteps(req);
            if(max>0)check(AsciiBudgetAdvice.fitSpacingMm(req,max)<=.400*25.4+1e-4,"max step within the slider");
            check(AsciiBudgetAdvice.fitSpacingMm(req,max+1)>.400*25.4,"max step is the last in range");
            int threshold=1+r.nextInt(60),limit=1+r.nextInt(60);
            int[] tests={0};java.util.Set<Integer> fitting=new java.util.HashSet<>();
            int got=AsciiBudgetAdvice.smallestFittingStep(limit,step->{tests[0]++;check(step>=1&&step<=limit,"step out of range");
                if(step>=threshold){fitting.add(step);return true;}return false;});
            check(got==(threshold<=limit?threshold:-1),"smallest fitting step "+got+" for threshold "+threshold+" limit "+limit);
            check(got<0||fitting.contains(got),"returned step was not itself tested");
            check(tests[0]<=2*(32-Integer.numberOfLeadingZeros(limit))+2,"too many renders: "+tests[0]);
        }
        check(AsciiBudgetAdvice.smallestFittingStep(0,k->true)==-1,"no steps above the slider maximum");

        // ---- A dense 11-inch black fixture that the saved spacing cannot cut within budget.
        VinylEngine.Settings s=VinylEngine.Settings.defaults();s.pattern=VinylEngine.ASCII;s.widthMm=279.4f;
        s.masterSpacingMm=2.5f;s.minimumMm=.254f;s.marginMm=2f;s.bridgeMm=.35f;s.shapeScale=.88f;s.registration=false;
        int[] px=new int[96*96];Arrays.fill(px,0xff000000);
        float[] saved=new float[s.layers.size()];for(int i=0;i<saved.length;i++)saved[i]=s.layers.get(i).spacing;
        VinylEngine.Result fitted=VinylEngine.generate(px,96,96,s);
        for(int i=0;i<saved.length;i++)check(s.layers.get(i).spacing==saved[i],"stored layer spacing mutated");
        check(s.masterSpacingMm==2.5f,"stored spacing mutated");
        String note=AsciiBudgetAdvice.fittedSummary(fitted,-1);
        check(note!=null&&note.contains("cut budget")&&note.contains("saved "),"fitted spacing not reported: "+note);
        System.out.println(note);
        int raised=0;
        float[] used=new float[saved.length];
        for(int i=0;i<saved.length;i++){
            if(!s.layers.get(i).enabled)continue;
            int contours=0;for(VinylEngine.Shape shape:fitted.shapes.get(i))contours+=shape.contours==null?1:shape.contours.length;
            check(contours<=AsciiBudgetAdvice.CONTOUR_LIMIT,"layer "+(i+1)+" exceeds the budget: "+contours);
            used[i]=fitted.budgetFitSpacingMm[i];
            if(used[i]==0){used[i]=saved[i];continue;}
            raised++;
            float req=Math.max(.5f,saved[i]);
            check(used[i]>req&&Math.abs(used[i]/25.4/.005-Math.rint(used[i]/25.4/.005))<1e-4,"fit spacing grid");
            check(contours>0,"fitted layer is empty");
        }
        // Exact: saving the fitted spacings renders the identical geometry with no fit
        // (every layer stays enabled: the spot separation depends on the whole palette).
        VinylEngine.Settings direct=VinylEngine.Settings.defaults();direct.pattern=s.pattern;direct.widthMm=s.widthMm;
        direct.masterSpacingMm=s.masterSpacingMm;direct.minimumMm=s.minimumMm;direct.marginMm=s.marginMm;direct.bridgeMm=s.bridgeMm;
        direct.shapeScale=s.shapeScale;direct.registration=false;
        direct.linkedControls=false; // per-layer spacing; linked controls would copy the master spacing
        for(int j=0;j<saved.length;j++)direct.layers.get(j).spacing=used[j];
        VinylEngine.Result same=VinylEngine.generate(px,96,96,direct);
        for(int i=0;i<saved.length;i++){
            check(same.budgetFitSpacingMm[i]==0,"layer "+(i+1)+": the fitted spacing itself needed another fit");
            check(geometry(same.shapes.get(i)).equals(geometry(fitted.shapes.get(i))),"layer "+(i+1)+" differs from rendering its fitted spacing directly");
        }
        // Minimal: one slider step finer (still coarser than saved) does not fit, so it fits one step up.
        for(int i=0;i<saved.length;i++){
            float finer=(float)(used[i]-.005*25.4);
            if(fitted.budgetFitSpacingMm[i]==0||finer<=Math.max(.5f,saved[i])+1e-3)continue;
            for(int j=0;j<saved.length;j++)direct.layers.get(j).spacing=j==i?finer:used[j];
            VinylEngine.Result one=VinylEngine.generate(px,96,96,direct);
            check(Math.abs(one.budgetFitSpacingMm[i]-used[i])<1e-3,"layer "+(i+1)+" fit is not the smallest slider step: "+one.budgetFitSpacingMm[i]+" vs "+used[i]);
        }
        check(raised>0,"fixture did not exercise the budget fit");
        // Deterministic: preview, final and export renders agree.
        VinylEngine.Result again=VinylEngine.generate(px,96,96,s);
        for(int i=0;i<saved.length;i++){
            check(again.budgetFitSpacingMm[i]==fitted.budgetFitSpacingMm[i],"fit spacing not deterministic");
            check(geometry(again.shapes.get(i)).equals(geometry(fitted.shapes.get(i))),"fit geometry not deterministic");
        }
        // Still refused, with no partial sheet, when even the 0.400-in maximum cannot fit.
        VinylEngine.Settings huge=VinylEngine.Settings.defaults();huge.pattern=VinylEngine.ASCII;huge.widthMm=1000f; // engine maximum
        huge.minimumMm=.254f;huge.marginMm=2f;huge.bridgeMm=.35f;huge.shapeScale=.88f;huge.registration=false;
        for(VinylEngine.Layer l:huge.layers)l.spacing=6f;
        boolean refused=false;
        try{VinylEngine.generate(px,96,96,huge);}catch(IllegalArgumentException e){
            refused=e.getMessage().contains("even at the 0.400 in maximum spacing")&&e.getMessage().contains("No partial sheet");
            System.out.println(e.getMessage());
        }
        check(refused,"an unreachable budget must still be refused");
        System.out.println("PASS "+checks+" ASCII budget guidance and automatic fit assertions");
    }
}
