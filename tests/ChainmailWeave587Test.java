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
 * Part 1 checks the two lattice rules directly. Part 2 runs the production path as the 586 census
 * (PhotoStyleDefaults -> VinylStyleSuite.generate -> SuiteCutStage -> StyleCutGeometryPreflight), astronaut
 * photo at 8 in with the tablet palette: no finding, total vinyl within 3 % of 586 (the pitch moves
 * it by -1.7 %) and every layer within 1 % of the 587 measurement (--measure prints it).
 * On 586 part 2 fails (500 findings).
 * Usage: ChainmailWeave587Test <photosDir> [--measure]
 */
public final class ChainmailWeave587Test {
    static final float WIDTH_MM=8f*25.4f;
    static final int[] PALETTE={0x000000,0x1A0B0E,0x5E2223,0x9A563D,0xC29989,0xE8DFDF};
    static final double TOTAL_586=34735.9;                  // L02..L06 vinyl, 586 census sheets (mm2)
    static final double[] AREA_587={6706.7,5259.5,7489.0,8305.0,6382.4}; // L02..L06, 587 --measure (mm2)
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
            float w=InterlockingChainmailEngine.borderWall(wall,r,WIDTH_MM,WIDTH_MM,wallMin,wallMax,.254f);
            check(w>=wallMin-1e-4f&&w<=wallMax+1e-4f,"border wall stays in the normal wall range: "+w);
            check(InterlockingChainmailEngine.borderClean(w,r,WIDTH_MM,WIDTH_MM,.254f+.08f),"border ring is clean at wall "+w);
            if(Math.abs(w-wall)>1e-4f)moved++;
            InterlockingChainmailEngine.Ring inner=new InterlockingChainmailEngine.Ring(100f,100f,rx,ry,tilt,.5f,0,1,20,1);
            check(InterlockingChainmailEngine.borderWall(wall,inner,WIDTH_MM,WIDTH_MM,wallMin,wallMax,.254f)==wall,"interior ring keeps its luminance wall");
            InterlockingChainmailEngine.Ring edge=new InterlockingChainmailEngine.Ring(0f,100f,rx,ry,-tilt,.5f,0,0,0,2);
            check(InterlockingChainmailEngine.borderWall(wall,edge,WIDTH_MM,WIDTH_MM,wallMin,wallMax,.254f)==wall,"ring centred on the border keeps its wall");
        }
        check(moved>0,"the near-tangent border ring is corrected for some luminance");
        System.out.println("lattice rules: course pitch "+py+" -> "+npy+" mm (clearance "+before+" -> "+after+"), border walls moved "+moved+"/34");
    }

    public static void main(String[] a)throws Exception{
        VectorBooleanEngine.install(new JtsVectorBooleanBackend());
        boolean measure=a.length>1&&a[1].equals("--measure");
        lattice();
        File photos=new File(a[0]);
        final float MIN=.254f,BRIDGE=.5f;final int style=28;
        int[] d=new int[2];int[] px=MazeRender.load(new File(photos,"astronaut.png"),850,d);
        int[] sd=new int[2];int[] sample=MazeRender.load(new File(photos,"astronaut.png"),96,sd);
        AutoPhotoTuner.Stats stats=AutoPhotoTuner.analyze(sample,sd[0],sd[1],null,false);
        PhotoStyleDefaults.Initial init=PhotoStyleDefaults.forNewStyle(style,stats,MIN,WIDTH_MM);
        VinylStyleSuite.Config cfg=new VinylStyleSuite.Config();
        cfg.style=style;cfg.widthMm=WIDTH_MM;cfg.detail=init.detail;cfg.minimumMm=MIN;cfg.draft=false;
        cfg.weightMm=init.weightMm;cfg.leadMm=init.leadMm;cfg.variant=0;
        cfg.gapMm=VinylStyleSuite.generationGapMm(BRIDGE,MIN);
        cfg.colorCount=PALETTE.length;cfg.palette=new int[PALETTE.length];
        for(int i=0;i<PALETTE.length;i++)cfg.palette[i]=0xff000000|PALETTE[i];
        long t0=System.currentTimeMillis();
        StyleKit.Result r=VinylStyleSuite.generate(px,d[0],d[1],cfg);
        SuiteCutStage stage=SuiteCutStage.prepare(r,style,MIN,BRIDGE);
        float minGap=StyleCutGeometryPreflight.exportGapMm(BRIDGE,MIN);
        List<StyleCutGeometryPreflight.Warning> w=StyleCutGeometryPreflight.inspect(stage.cut,Math.max(.2f,MIN),minGap,500);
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
        System.out.println(measure?"measured":"PASS 587 Chainmail weave: lattice rules hold, no finding, vinyl within 3 % of 586 and 1 % of 587 per layer");
    }
}
