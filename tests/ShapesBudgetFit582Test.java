package com.halftonestudio;

import java.util.Arrays;

/** 582 P1: every Shapes screen (not only ASCII) renders a layer whole at the smallest coarser
 * Spacing slider step that keeps it inside the Cricut 5,000-shape limit, instead of refusing.
 * Reproduced on the SM-T510: default Round Dots on a portrait rendered at 4 and 6 in but was
 * refused at 8 and 11 in ("Layer 1 exceeds the Cricut 5,000-shape SVG limit") on 5538891. */
public final class ShapesBudgetFit582Test {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private static final int[] DOTS={VinylEngine.ROUND,VinylEngine.SQUARE,VinylEngine.ELLIPSE,VinylEngine.DIAMOND,
        VinylEngine.DASH,VinylEngine.HEX,VinylEngine.SPIRAL,VinylEngine.CROSS,VinylEngine.STAR,VinylEngine.TRIANGLE,
        VinylEngine.OCTAGON,VinylEngine.ROUNDED_SQUARE,VinylEngine.TEARDROP,VinylEngine.HEART,VinylEngine.CAPSULE};
    private static String geometry(java.util.List<VinylEngine.Shape> shapes){
        StringBuilder b=new StringBuilder();
        for(VinylEngine.Shape shape:shapes){
            if(shape.circle){b.append('o').append(Float.floatToIntBits(shape.x)).append(',').append(Float.floatToIntBits(shape.y))
                .append(',').append(Float.floatToIntBits(shape.r)).append(';');continue;}
            float[][] rings=shape.contours==null?new float[][]{shape.xy}:shape.contours;
            for(float[] ring:rings){b.append('[');for(float v:ring)b.append(Float.floatToIntBits(v)).append(',');b.append(']');}
            b.append(';');
        }
        return b.toString();
    }
    private static int paths(java.util.List<VinylEngine.Shape> shapes){
        int n=0;for(VinylEngine.Shape s:shapes)n+=s.contours==null?1:s.contours.length;return n;
    }
    /** Dark, mid-tone portrait-like raster: every CMYK channel carries dense coverage. */
    private static int[] fixture(int n){
        int[] px=new int[n*n];
        for(int y=0;y<n;y++)for(int x=0;x<n;x++){
            double cx=(x-n/2.0)/n,cy=(y-n/2.0)/n,d=Math.hypot(cx,cy);
            int r=(int)(70+40*Math.sin(x*.31)+30*d*100%30),g=(int)(55+35*Math.cos(y*.27)),b=(int)(60+30*Math.sin((x+y)*.19));
            px[y*n+x]=0xff000000|(clamp(r)<<16)|(clamp(g)<<8)|clamp(b);
        }
        return px;
    }
    private static int clamp(int v){return Math.max(0,Math.min(255,v));}
    private static VinylEngine.Settings settings(int style,float widthMm){
        VinylEngine.Settings s=VinylEngine.Settings.defaults();s.pattern=style;s.widthMm=widthMm;
        s.masterSpacingMm=2.54f; // 0.100 in, inside the 0.065-0.400 in Shapes slider
        for(VinylEngine.Layer l:s.layers)l.spacing=s.masterSpacingMm;
        s.minimumMm=VinylEngine.MINIMUM_CUT_WIDTH_MM;s.registration=true;
        return s;
    }
    public static void main(String[] args){
        final int n=128;final int[] px=fixture(n);
        int exercised=0;
        for(int style:DOTS){
            VinylEngine.Settings s=settings(style,279.4f); // the user's 11 in maximum
            float[] saved=new float[s.layers.size()];for(int i=0;i<saved.length;i++)saved[i]=s.layers.get(i).spacing;
            VinylEngine.Result fitted;
            try{fitted=VinylEngine.generate(px,n,n,s);}
            catch(IllegalArgumentException refused){throw new AssertionError("style "+style+" still refused at 11 in: "+refused.getMessage());}
            for(int i=0;i<saved.length;i++)check(s.layers.get(i).spacing==saved[i],"style "+style+": stored layer spacing mutated");
            check(s.masterSpacingMm==2.54f,"style "+style+": stored master spacing mutated");
            check(VinylEngine.validateExport(fitted)==null,"style "+style+": export validation "+VinylEngine.validateExport(fitted));
            float[] used=new float[saved.length];int raised=0;
            for(int i=0;i<saved.length;i++){
                int p=paths(fitted.shapes.get(i));
                check(VinylEngine.svgElementsForLayer(fitted,i)<=5000,"style "+style+" layer "+(i+1)+" over the SVG limit");
                used[i]=fitted.budgetFitSpacingMm[i];
                if(used[i]==0){used[i]=saved[i];check(p<4990,"unfitted layer at the add() ceiling");continue;}
                raised++;
                check(p<=AsciiBudgetAdvice.CONTOUR_LIMIT,"style "+style+" layer "+(i+1)+" fitted above the 4,986 budget: "+p);
                check(p>0,"fitted layer is empty");
                check(used[i]>saved[i]&&used[i]<=.400f*25.4f+1e-3f,"fit outside the slider range");
                check(Math.abs(used[i]/25.4/.005-Math.rint(used[i]/25.4/.005))<1e-4,"fit spacing off the 0.005-in grid");
            }
            String note=AsciiBudgetAdvice.fittedSummary(fitted,-1);
            if(raised==0){check(note==null,"note without a fit");continue;}
            exercised++;
            check(note!=null&&note.startsWith("Spacing raised to fit the Cricut 5,000-shape limit:")&&note.contains("saved 0.100 in"),"fit not reported: "+note);
            check(!note.contains("ASCII"),"Shapes note names ASCII: "+note);
            String all=LayerRenderStatus.describe(fitted,null,-1,null);
            check(all.contains(note),"status omits the fit: "+all);
            if(style==VinylEngine.ROUND)System.out.println("Round Dots 11 in: "+all);
            // Exact: rendering the fitted spacings directly gives identical geometry and no fit.
            VinylEngine.Settings direct=settings(style,279.4f);direct.linkedControls=false;
            for(int j=0;j<saved.length;j++)direct.layers.get(j).spacing=used[j];
            VinylEngine.Result same=VinylEngine.generate(px,n,n,direct);
            for(int i=0;i<saved.length;i++){
                check(same.budgetFitSpacingMm[i]==0,"style "+style+" layer "+(i+1)+": fitted spacing needed another fit");
                check(geometry(same.shapes.get(i)).equals(geometry(fitted.shapes.get(i))),"style "+style+" layer "+(i+1)+" differs from its fitted spacing rendered directly");
            }
            // Minimal: one slider step finer does not fit within the budget.
            for(int i=0;i<saved.length;i++){
                if(fitted.budgetFitSpacingMm[i]==0)continue;
                float finer=(float)(used[i]-.005*25.4);
                if(finer<=saved[i]+1e-3)continue; // one step was the smallest possible
                for(int j=0;j<saved.length;j++)direct.layers.get(j).spacing=j==i?finer:used[j];
                VinylEngine.Result one=VinylEngine.generate(px,n,n,direct);
                check(one.budgetFitSpacingMm[i]>0||paths(one.shapes.get(i))>AsciiBudgetAdvice.CONTOUR_LIMIT,
                    "style "+style+" layer "+(i+1)+": one step finer also fits, so the fit is not minimal");
            }
            // Deterministic: preview, final and export renders agree.
            VinylEngine.Result again=VinylEngine.generate(px,n,n,s);
            for(int i=0;i<saved.length;i++){
                check(again.budgetFitSpacingMm[i]==fitted.budgetFitSpacingMm[i],"fit spacing not deterministic");
                check(geometry(again.shapes.get(i)).equals(geometry(fitted.shapes.get(i))),"fit geometry not deterministic");
            }
        }
        check(exercised>=8,"fixture exercised the fit for only "+exercised+" Shapes styles");
        // Unchanged where it already fit: 4 in Round Dots takes the single-render path.
        VinylEngine.Result small=VinylEngine.generate(px,n,n,settings(VinylEngine.ROUND,101.6f));
        for(float f:small.budgetFitSpacingMm)check(f==0,"a 4 in render that fits must not be refit");
        check(AsciiBudgetAdvice.fittedSummary(small,-1)==null,"no note without a fit");
        // Still refused, with no partial sheet, when even the 0.400-in maximum cannot fit.
        int[] black=new int[96*96];Arrays.fill(black,0xff000000);
        VinylEngine.Settings huge=settings(VinylEngine.ROUND,1000f); // engine maximum width
        boolean refused=false;
        try{VinylEngine.generate(black,96,96,huge);}catch(VinylEngine.ShapeLimitExceeded e){
            refused=e.getMessage().contains("even at the 0.400 in maximum spacing")&&e.getMessage().contains("No partial sheet")
                &&e.getMessage().contains("5,000-shape");
            System.out.println(e.getMessage());
        }
        check(refused,"an unreachable shape budget must still be refused");
        System.out.println("PASS "+checks+" Shapes budget fit assertions ("+exercised+" styles fitted at 11 in)");
    }
}
