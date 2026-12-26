package com.halftonestudio;

import java.io.File;
import java.util.List;
import java.util.Locale;

/**
 * 587: Chainmail was inspection-only at every size on the tablet (500 findings, the inspection cap,
 * at 8 in). Three causes, each corrected where it arises:
 *  1. rings two courses apart share column and tilt and stood 0.38-0.40 mm apart, a waste channel
 *     under the weed gap: the course pitch is opened just enough (InterlockingChainmailEngine.clearPitch);
 *  2. crescent holes kept horns narrower than the weed gap: unweedable waste, filled
 *     (JtsVectorBooleanBackend.fillNarrowHoles);
 *  3. the artwork border ran nearly tangent to the holes of the first odd-course rings: hairline strips
 *     and knife-edge tips; those rings take the nearest legal wall (InterlockingChainmailEngine.borderWall),
 *     and a fleck the clip leaves below the micro-fragment floor at a corner is dropped (4 in).
 *     The border is the cut clip, i.e. the editor's 5 mm no-cut inset (5.08..198.12 mm at 8 in on the
 *     tablet), not the artboard: the first 587 tablet census still had 10 findings on the inset's right
 *     edge because borderWall tested 0..203.2. A corner ring with no cuttable hole is drawn solid.
 * Part 1 checks the lattice and border rules directly. Part 2 runs the production path as StudioActivity
 * does on the tablet (PhotoStyleDefaults -> 5 mm inset mask, Chainmail spacing 0.45 mm / organic 50 ->
 * VinylStyleSuite.generate -> SuiteCutStage -> StyleCutGeometryPreflight), astronaut photo with the
 * tablet palette: at 8 in no finding, total vinyl within 3 % of 586 under the same inputs (-1.1 %) and
 * every layer within 1 % of the 587 measurement (--measure prints it); at 4 in (the corner case) no finding.
 * On 586 part 2 fails (500 findings at 8 in).
 * Usage: ChainmailWeave587Test <photosDir> [--measure]
 */
public final class ChainmailWeave587Test {
    static final float WIDTH_MM=8f*25.4f;
    static final int[] PALETTE={0x000000,0x1A0B0E,0x5E2223,0x9A563D,0xC29989,0xE8DFDF};
    static final double TOTAL_586=31060.5;                  // L02..L06 vinyl, 586 tablet-matched census sheets (mm2)
    static final double[] AREA_587={6026.0,4507.7,7026.7,7407.2,5749.6}; // L02..L06, 587 --measure (mm2)
    static final float[] ARTBOARD={0f,0f,WIDTH_MM,WIDTH_MM},INSET={5.08f,5.08f,198.12f,198.12f};
    static void check(boolean ok,String what){if(!ok)throw new AssertionError(what);}

    static void lattice(){
        // Default 8 in lattice (detail 72, spacing 0.40, organic 0): diameter 6.46 mm.
        float d=6.46f,px=d*.75f+.40f*.22f,py=d*.43f+.40f*.09f,rx=d*.54f,ry=d*.40f,tilt=.26f*.84f,need=.5f+.04f;
        float before=InterlockingChainmailEngine.clearance(0f,2f*py,rx,ry,tilt,tilt);
        check(before>0f&&before<need,"fixture: same-tilt rings two courses apart start under the weed gap ("+before+")");
        float npy=InterlockingChainmailEngine.clearPitch(py,0f,2f,rx,ry,tilt,need,px,py);
        float after=InterlockingChainmailEngine.clearance(0f,2f*npy,rx,ry,tilt,tilt);
        check(after>=need-.002f,"opened course pitch clears the weed gap: "+after);
        check(npy<=py*1.05f,"course pitch opened by at most 5 %: "+py+" -> "+npy);
        check(InterlockingChainmailEngine.clearance(px*.5f,npy,rx,ry,-tilt,tilt)==0f,"adjacent courses still interlock");
        check(InterlockingChainmailEngine.clearPitch(npy,0f,2f,rx,ry,tilt,need,px,npy)==npy,"a clear lattice is left unchanged");
        // First odd-course ring at the left border: hole nearly tangent to x = 0 for every luminance wall.
        float wallMin=.254f*1.5f,wallMax=ry*.66f;int moved=0;
        for(float wall=.70f;wall<=1.03f;wall+=.01f){
            InterlockingChainmailEngine.Ring r=new InterlockingChainmailEngine.Ring(px*.5f,100f,rx,ry,tilt,.5f,0,1,0,0);
            float w=InterlockingChainmailEngine.borderWall(wall,r,ARTBOARD,wallMin,wallMax,.254f);
            check(w>=wallMin-1e-4f&&w<=wallMax+1e-4f,"border wall stays in the normal wall range: "+w);
            check(InterlockingChainmailEngine.borderClean(w,r,ARTBOARD,.254f+.08f),"border ring is clean at wall "+w);
            if(Math.abs(w-wall)>1e-4f)moved++;
            InterlockingChainmailEngine.Ring inner=new InterlockingChainmailEngine.Ring(100f,100f,rx,ry,tilt,.5f,0,1,20,1);
            check(InterlockingChainmailEngine.borderWall(wall,inner,ARTBOARD,wallMin,wallMax,.254f)==wall,"interior ring keeps its luminance wall");
            InterlockingChainmailEngine.Ring edge=new InterlockingChainmailEngine.Ring(0f,100f,rx,ry,-tilt,.5f,0,0,0,2);
            check(InterlockingChainmailEngine.borderWall(wall,edge,ARTBOARD,wallMin,wallMax,.254f)==wall,"ring centred on the border keeps its wall");
        }
        check(moved>0,"the near-tangent border ring is corrected for some luminance");
        // The inset clip: sweep a ring across the right inset edge. Every result is a clean wall: a 60
        // degree crossing in the normal range if one exists, else 45 degrees (normal range, then thicker
        // down to a hole 2 x minCut across), else NaN (solid); the artboard test alone would have left
        // the inset-edge rings untouched.
        int insetMoved=0,solid=0,n=0;
        for(float x=192f;x<=198.1f;x+=.05f)for(float wall=.70f;wall<=1.03f;wall+=.11f){n++;
            InterlockingChainmailEngine.Ring r=new InterlockingChainmailEngine.Ring(x,100f,rx,ry,tilt,.5f,0,1,0,3);
            float w=InterlockingChainmailEngine.borderWall(wall,r,INSET,wallMin,wallMax,.254f);
            if(Float.isNaN(w)){solid++;continue;}
            check(w>=wallMin-1e-4f&&w<=ry-2f*.254f+1e-4f,"inset border wall in the cuttable range: "+w);
            check(InterlockingChainmailEngine.borderClean(w,r,INSET,.254f+.08f,InterlockingChainmailEngine.TIP),"inset border ring is clean at x "+x+" wall "+w);
            if(w>=wallMin-1e-4f&&w<=wallMax+1e-4f&&!InterlockingChainmailEngine.borderClean(w,r,INSET,.254f+.08f))
                check(Float.isNaN(InterlockingChainmailEngine.nearestClean(wall,r,INSET,wallMin,wallMax,.254f+.08f,InterlockingChainmailEngine.STEEP)),
                    "a 45 degree crossing only where no 60 degree wall exists in the normal range (x "+x+")");
            if(Math.abs(w-wall)>1e-4f&&InterlockingChainmailEngine.borderClean(wall,r,ARTBOARD,.254f+.08f))insetMoved++;
        }
        check(insetMoved>0,"rings clean against the artboard but not the inset are corrected");
        check(solid*20<n,"solid fallback stays rare on a straight edge: "+solid+"/"+n);
        System.out.println("lattice rules: course pitch "+py+" -> "+npy+" mm (clearance "+before+" -> "+after+"), border walls moved "+moved+"/34, inset edge moved "+insetMoved+" solid "+solid+"/"+n);
    }

    static final float MIN=.254f,BRIDGE=.5f;static final int STYLE=28;
    /** StudioActivity's final-render configuration for Chainmail at widthMm (see class comment). */
    static SuiteCutStage tablet(File photos,float widthMm,VinylStyleSuite.Config cfg)throws Exception{return tablet(photos,widthMm,cfg,false);}
    /** opening = the Detail the app opens the style with (100 since 592); else the one 587 used, for the pinned areas. */
    static SuiteCutStage tablet(File photos,float widthMm,VinylStyleSuite.Config cfg,boolean opening)throws Exception{
        final int style=STYLE;
        int[] d=new int[2];int[] px=MazeRender.load(new File(photos,"astronaut.png"),850,d);
        int[] sd=new int[2];int[] sample=MazeRender.load(new File(photos,"astronaut.png"),96,sd);
        AutoPhotoTuner.Stats stats=AutoPhotoTuner.analyze(sample,sd[0],sd[1],null,false);
        PhotoStyleDefaults.Initial init=PhotoStyleDefaults.forNewStyle(style,stats,MIN,widthMm);
        cfg.style=style;cfg.widthMm=widthMm;cfg.detail=opening?init.detail:Math.max(25,Math.min(90,Math.round(68+(Math.max(0,Math.min(1,.56f*stats.edge+.44f*stats.contrast))-.40f)*13)));cfg.minimumMm=MIN;cfg.draft=false;
        cfg.trioSpacingMm=.45f;cfg.trioOrganic=50; // StudioActivity TRIO_*_DEFAULTS[CHAINMAIL-CONFETTI]
        float m=5f,hm=widthMm*d[1]/(float)d[0];cfg.allowed=new boolean[d[0]*d[1]]; // VinylEngine.Settings marginMm
        for(int y=0;y<d[1];y++)for(int x=0;x<d[0];x++){int i=y*d[0]+x;float mx=(x+.5f)*widthMm/d[0],my=(y+.5f)*hm/d[1];
            cfg.allowed[i]=(px[i]>>>24)>=128&&mx>=m&&my>=m&&mx<=widthMm-m&&my<=hm-m;}
        cfg.weightMm=init.weightMm;cfg.leadMm=init.leadMm;cfg.variant=0;
        cfg.gapMm=VinylStyleSuite.generationGapMm(BRIDGE,MIN);
        cfg.colorCount=PALETTE.length;cfg.palette=new int[PALETTE.length];
        for(int i=0;i<PALETTE.length;i++)cfg.palette[i]=0xff000000|PALETTE[i];
        StyleKit.Result r=VinylStyleSuite.generate(px,d[0],d[1],cfg);
        return SuiteCutStage.prepare(r,style,MIN,BRIDGE);
    }
    static List<StyleCutGeometryPreflight.Warning> findings(SuiteCutStage stage){
        return StyleCutGeometryPreflight.inspect(stage.cut,Math.max(.2f,MIN),StyleCutGeometryPreflight.exportGapMm(BRIDGE,MIN),500);
    }

    public static void main(String[] a)throws Exception{
        VectorBooleanEngine.install(new JtsVectorBooleanBackend());
        boolean measure=a.length>1&&a[1].equals("--measure");
        lattice();
        File photos=new File(a[0]);final int style=STYLE;
        long t0=System.currentTimeMillis();
        VinylStyleSuite.Config cfg=new VinylStyleSuite.Config();
        SuiteCutStage stage=tablet(photos,WIDTH_MM,cfg);
        List<StyleCutGeometryPreflight.Warning> w=findings(stage);
        StringBuilder line=new StringBuilder(String.format(Locale.US,"%s detail=%s findings=%d ms=%d",VinylStyleSuite.NAMES[style],cfg.detail,w.size(),System.currentTimeMillis()-t0));
        double total=0;
        for(int i=1;i<stage.cut.layers.size()&&i<=5;i++){
            double area=0;for(float[] p:stage.cut.layers.get(i).loops){double s=0;for(int k=0,j=p.length-2;k<p.length;j=k,k+=2)s+=p[j]*p[k+1]-p[k]*p[j+1];area+=s*.5;}
            area=Math.abs(area);total+=area;
            line.append(String.format(Locale.US," L%02d=%.1f",i+1,area));
            if(!measure)check(Math.abs(area-AREA_587[i-1])<=AREA_587[i-1]*.01,String.format(Locale.US,"L%02d area %.1f vs 587 %.1f",i+1,area,AREA_587[i-1]));
        }
        line.append(String.format(Locale.US," total=%.1f (%+.2f%% vs 586)",total,(total-TOTAL_586)/TOTAL_586*100));
        System.out.println(line);
        if(!measure){
            check(Math.abs(total-TOTAL_586)<=TOTAL_586*.03,"total vinyl within 3 % of 586");
            check(w.isEmpty(),VinylStyleSuite.NAMES[style]+": "+w.size()+" cut-geometry findings");
        }
        List<StyleCutGeometryPreflight.Warning> w4=findings(tablet(photos,4f*25.4f,new VinylStyleSuite.Config()));
        System.out.println("4 in findings="+w4.size());
        if(!measure)check(w4.isEmpty(),VinylStyleSuite.NAMES[style]+" 4 in: "+w4.size()+" cut-geometry findings");
        for(float in:new float[]{4,8}){VinylStyleSuite.Config full=new VinylStyleSuite.Config();int n=findings(tablet(photos,in*25.4f,full,true)).size();
            System.out.println(in+" in at the opening Detail "+full.detail+": findings="+n);
            if(!measure)check(full.detail==100&&n==0,VinylStyleSuite.NAMES[style]+" "+in+" in at the opening Detail: "+n+" cut-geometry findings");}
        System.out.println(measure?"measured":"PASS 587 Chainmail weave: lattice rules hold, no finding at 8 or 4 in, vinyl within 3 % of 586 and 1 % of 587 per layer");
    }
}
