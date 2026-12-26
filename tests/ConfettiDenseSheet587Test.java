package com.halftonestudio;

import java.io.File;
import java.util.List;
import java.util.Locale;

/**
 * 587: Confetti's dense (lightest) layers stayed inspection-only at 8 in on the tablet. The bounded
 * group repair left 104-158 findings per dense sheet, and the whole-sheet morphology that removes them
 * was refused only because its buffer arcs tripled the vertex count past the repair's inspection
 * budget. Production path, as the 586 census: PhotoStyleDefaults -> VinylStyleSuite.generate ->
 * SuiteCutStage -> StyleCutGeometryPreflight, astronaut photo at 8 in with the tablet palette.
 * Asserts no finding on any layer, and per-layer vinyl area and piece count within 1 % / 2 % of 586
 * (measured on 586 with --measure). On 586 the first assertion fails (Round 230, Square 170).
 * Usage: ConfettiDenseSheet587Test <photosDir> [--measure]
 */
public final class ConfettiDenseSheet587Test {
    static final float WIDTH_MM=8f*25.4f;
    // style id, tablet palette (586 census layer-manifest.csv), 586 area per layer L02..L06 (mm2), 586 pieces per layer
    static final Object[][] CASES={
        {30,new int[]{0x000000,0x1A0B0E,0x5E2223,0x9A563D,0xC29989,0xE8DFDF},
            new double[]{2743.2,1536.0,2704.6,5506.5,7369.0},new int[]{337,183,306,548,573}},
        {31,new int[]{0x000000,0x1A0B0E,0x5E2223,0x9A563D,0xC29989,0xE8DFDF},
            new double[]{2962.3,1747.0,2882.9,5454.0,7581.3},new int[]{297,180,288,468,513}},
    };
    static void check(boolean ok,String what){if(!ok)throw new AssertionError(what);}
    public static void main(String[] a)throws Exception{
        VectorBooleanEngine.install(new JtsVectorBooleanBackend());
        boolean measure=a.length>1&&a[1].equals("--measure");
        File photos=new File(a[0]);
        final float MIN=.254f,BRIDGE=.5f;
        for(Object[] c:CASES){
            int style=(Integer)c[0];int[] pal=(int[])c[1];double[] area586=(double[])c[2];int[] pieces586=(int[])c[3];
            int[] d=new int[2];int[] px=MazeRender.load(new File(photos,"astronaut.png"),850,d);
            int[] sd=new int[2];int[] sample=MazeRender.load(new File(photos,"astronaut.png"),96,sd);
            AutoPhotoTuner.Stats stats=AutoPhotoTuner.analyze(sample,sd[0],sd[1],null,false);
            PhotoStyleDefaults.Initial init=PhotoStyleDefaults.forNewStyle(style,stats,MIN,WIDTH_MM);
            VinylStyleSuite.Config cfg=new VinylStyleSuite.Config();
            cfg.style=style;cfg.widthMm=WIDTH_MM;
            // The Detail at which 586 opened these two styles; since 592 they open at 100 (checked below).
            cfg.detail=Math.max(25,Math.min(90,Math.round(82+(Math.max(0,Math.min(1,.56f*stats.edge+.44f*stats.contrast))-.40f)*18)));cfg.minimumMm=MIN;cfg.draft=false;
            cfg.weightMm=init.weightMm;cfg.leadMm=init.leadMm;cfg.variant=0;
            cfg.gapMm=VinylStyleSuite.generationGapMm(BRIDGE,MIN);
            cfg.colorCount=pal.length;cfg.palette=new int[pal.length];
            for(int i=0;i<pal.length;i++)cfg.palette[i]=0xff000000|pal[i];
            long t0=System.currentTimeMillis();
            StyleKit.Result r=VinylStyleSuite.generate(px,d[0],d[1],cfg);
            SuiteCutStage stage=SuiteCutStage.prepare(r,style,MIN,BRIDGE);
            float minGap=StyleCutGeometryPreflight.exportGapMm(BRIDGE,MIN);
            List<StyleCutGeometryPreflight.Warning> w=StyleCutGeometryPreflight.inspect(stage.cut,Math.max(.2f,MIN),minGap,500);
            StringBuilder line=new StringBuilder(String.format(Locale.US,"%s findings=%d ms=%d",VinylStyleSuite.NAMES[style],w.size(),System.currentTimeMillis()-t0));
            for(int i=1;i<stage.cut.layers.size()&&i<=5;i++){
                List<float[]> loops=stage.cut.layers.get(i).loops;double area=0;int pieces=0;
                for(float[] p:loops){double s=0;for(int k=0,j=p.length-2;k<p.length;j=k,k+=2)s+=p[j]*p[k+1]-p[k]*p[j+1];area+=s*.5;}
                for(float[] p:loops){double s=0;for(int k=0,j=p.length-2;k<p.length;j=k,k+=2)s+=p[j]*p[k+1]-p[k]*p[j+1];if(Math.signum(s)==Math.signum(area))pieces++;}
                area=Math.abs(area);
                line.append(String.format(Locale.US," L%02d=%.1f/%d",i+1,area,pieces));
                if(!measure){
                    check(Math.abs(area-area586[i-1])<=area586[i-1]*.01,String.format(Locale.US,"%s L%02d area %.1f vs 586 %.1f",VinylStyleSuite.NAMES[style],i+1,area,area586[i-1]));
                    check(Math.abs(pieces-pieces586[i-1])<=Math.max(2,pieces586[i-1]*.02),String.format(Locale.US,"%s L%02d pieces %d vs 586 %d",VinylStyleSuite.NAMES[style],i+1,pieces,pieces586[i-1]));
                }
            }
            System.out.println(line);
            if(!measure)check(w.isEmpty(),VinylStyleSuite.NAMES[style]+": "+w.size()+" cut-geometry findings on the dense Confetti sheets");
            if(!measure){cfg.detail=init.detail;
                int open=StyleCutGeometryPreflight.inspect(SuiteCutStage.prepare(VinylStyleSuite.generate(px,d[0],d[1],cfg),style,MIN,BRIDGE).cut,Math.max(.2f,MIN),minGap,500).size();
                check(init.detail==100&&open==0,VinylStyleSuite.NAMES[style]+": "+open+" findings at the opening Detail "+init.detail);}
        }
        System.out.println(measure?"measured":"PASS 587 Confetti dense sheets: no finding, area within 1 % and pieces within 2 % of 586");
    }
}
