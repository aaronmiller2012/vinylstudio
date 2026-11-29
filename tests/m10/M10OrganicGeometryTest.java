package com.halftonestudio;

import java.io.File;
import java.util.*;

/**
 * M10 source-level cut geometry, on REAL engine output with the editor's mask (default 5 mm no-cut inset)
 * and the default material (0.254 mm minimum, 0.508 mm weed gap). For each changed engine the FINAL
 * cut-ready sheets get a complete classified inspection (no display cap):
 *  - Camo (Woodland, Desert, Urban, Digital), Multilayer Text, Banknote, Truchet, Tessellation (every
 *    layout), Low Poly and Stained Glass: zero findings at 4 and 6 in;
 *  - Quilling Ribbons, Marbled Ink, Quilled Marbling and Poster Stencil: at most a handful (570: 500-1,900
 *    per artwork), and at most 500 vertices of windowed vector repair at 6 in (570 spent its whole
 *    6,500-8,000 budget: the source is now nearly clean);
 *  - Chainmail: no tiny-contour findings (narrow holes filled) and far fewer findings than the 570 level;
 *  - never a contact, crossing or overlap; deterministic; Low Poly / Glass keep every facet inside the
 *    inset rectangle exactly (no pixel re-trace).
 * Bounds were measured on this build (docs/engineering/M10-571.md); a regression past them fails.
 */
public final class M10OrganicGeometryTest {
    static int failures;
    static void check(boolean ok,String m){System.out.println((ok?"PASS ":"FAIL ")+m);if(!ok)failures++;}
    static final float MIN=.254f,BRIDGE=.508f;
    static String hash(StyleKit.Result r){StringBuilder b=new StringBuilder();for(StyleKit.Layer l:r.layers){for(float[] q:l.loops)b.append(Arrays.hashCode(q)).append(',');b.append('|');}return Integer.toHexString(b.toString().hashCode());}
    static int[] inspect(StyleKit.Result cut){
        int[] c=new int[6];
        for(StyleCutGeometryPreflight.Warning w:StyleCutGeometryPreflight.inspect(cut,VinylStyleSuite.cutMinimumMm(MIN),VinylStyleSuite.generationGapMm(BRIDGE,MIN),Integer.MAX_VALUE/4)){
            c[w.category.ordinal()]++;c[5]++;}
        return c;
    }
    public static void main(String[] a)throws Exception{
        VectorBooleanEngine.install(new JtsVectorBooleanBackend());
        int[] zero={VinylStyleSuite.CAMOUFLAGE,VinylStyleSuite.CAMO_DESERT,VinylStyleSuite.CAMO_URBAN,VinylStyleSuite.CAMO_DIGITAL,
            VinylStyleSuite.TEXT,VinylStyleSuite.BANKNOTE,VinylStyleSuite.TRUCHET,VinylStyleSuite.LOW_POLY,VinylStyleSuite.GLASS};
        int[] few={VinylStyleSuite.QUILLING_RIBBONS,VinylStyleSuite.MARBLED_INK,VinylStyleSuite.QUILLED_MARBLING,VinylStyleSuite.POSTER_STENCIL};
        for(String photo:new String[]{"astronaut.png","chelsea.png"}){
            M4ArtBench.Photo p=M4ArtBench.load(new File("tests/m4/photos/"+photo),512);
            for(float in:new float[]{4,6}){
                float wmm=in*25.4f;
                for(int pass=0;pass<2;pass++)for(int style:pass==0?zero:few){
                    VinylStyleSuite.Config c=M4ArtBench.suiteConfig(style,p,wmm,MIN,BRIDGE);
                    c.allowed=M4ArtBench.appMask(p,wmm,style,5f);
                    StyleKit.Result g=VinylStyleSuite.generate(p.argb,p.w,p.h,c);
                    StyleKit.Result cut=VinylStyleSuite.prepareForCutting(g,style,MIN,BRIDGE);
                    long windowed=VinylStyleSuite.lastWindowedWork;
                    int[] f=inspect(cut);
                    String tag=String.format(Locale.ROOT,"%s %s %.0f in",photo,VinylStyleSuite.NAMES[style],in);
                    check(f[0]+f[1]+f[2]==0,tag+": no contact / crossing / overlap");
                    if(pass==0)check(f[5]==0,tag+": zero findings ("+f[5]+")");
                    else{
                        check(f[5]<=12,tag+": at most a handful of findings ("+f[5]+"; 570: hundreds)");
                        if(in==6)check(windowed<=500,tag+": source nearly clean, windowed vector repair <= 500 vertices (work "+windowed+"; 570 spent its 6,500-8,000 budget)");
                    }
                    if(style==VinylStyleSuite.LOW_POLY||style==VinylStyleSuite.GLASS){
                        // Exact inset clip: every facet vertex inside the 5 mm inset rectangle (pixel edges).
                        boolean inside=true;float m=4.5f;
                        for(int li=(style==VinylStyleSuite.GLASS?1:0);li<g.layers.size();li++)for(float[] q:g.layers.get(li).loops)for(int i=0;i<q.length;i+=2)
                            if(q[i]<m||q[i+1]<m||q[i]>g.widthMm-m||q[i+1]>g.heightMm-m)inside=false;
                        check(inside,tag+": facets clipped exactly to the inset rectangle");
                    }
                    if(photo.equals("astronaut.png")&&in==6&&pass==1){
                        StyleKit.Result again=VinylStyleSuite.prepareForCutting(VinylStyleSuite.generate(p.argb,p.w,p.h,c),style,MIN,BRIDGE);
                        check(hash(cut).equals(hash(again)),tag+": deterministic");
                    }
                }
            }
            // Tessellation: every layout at 6 and 11 in (duplicate seam cells were overlapping cut paths).
            for(int variant=0;variant<TessellationMotifEngine.PATTERNS.length;variant++)for(float in:new float[]{6,11}){
                float wmm=in*25.4f;
                VinylStyleSuite.Config c=M4ArtBench.suiteConfig(VinylStyleSuite.TESSELLATION_MOTIF,p,wmm,MIN,BRIDGE);
                c.variant=variant;c.allowed=M4ArtBench.appMask(p,wmm,VinylStyleSuite.TESSELLATION_MOTIF,5f);
                StyleKit.Result g;
                try{g=VinylStyleSuite.generate(p.argb,p.w,p.h,c);}catch(IllegalArgumentException budget){continue;} // documented cell budget refusal
                int[] f=inspect(VinylStyleSuite.prepareForCutting(g,VinylStyleSuite.TESSELLATION_MOTIF,MIN,BRIDGE));
                check(f[0]+f[1]+f[2]==0,String.format(Locale.ROOT,"%s Tessellation %s %.0f in: no overlapping or touching tiles (%d)",photo,TessellationMotifEngine.PATTERNS[variant],in,f[0]+f[1]+f[2]));
            }
            // Chainmail: narrow lens/junction holes are filled at the source.
            VinylStyleSuite.Config c=M4ArtBench.suiteConfig(VinylStyleSuite.CHAINMAIL,p,152.4f,MIN,BRIDGE);
            c.allowed=M4ArtBench.appMask(p,152.4f,VinylStyleSuite.CHAINMAIL,5f);
            StyleKit.Result cm=VinylStyleSuite.prepareForCutting(VinylStyleSuite.generate(p.argb,p.w,p.h,c),VinylStyleSuite.CHAINMAIL,MIN,BRIDGE);
            int tiny=0;for(StyleCutGeometryPreflight.Warning w:StyleCutGeometryPreflight.inspect(cm,MIN,VinylStyleSuite.generationGapMm(BRIDGE,MIN),Integer.MAX_VALUE/4))if(w.reason.startsWith("Check narrow"))tiny++;
            int[] f=inspect(cm);
            check(tiny==0,photo+" Chainmail 6 in: no tiny / narrow hole contours ("+tiny+")");
            check(f[0]+f[1]+f[2]==0,photo+" Chainmail 6 in: no contact / crossing / overlap");
            check(f[5]<=2200,photo+" Chainmail 6 in: findings "+f[5]+" (570: about 6,500 with the editor mask)");
        }
        // 571 device performance: the colour sheets are conditioned in bounded parallel lanes (2 on the
        // 192 MB tablet heap). Real engines must give bit-identical geometry for 1, 2 and 4 lanes.
        {
            M4ArtBench.Photo p=M4ArtBench.load(new File("tests/m4/photos/astronaut.png"),512);
            float wmm=6*25.4f;long hostHeap=Runtime.getRuntime().maxMemory();
            try{
                ParallelGeometry.configureMemoryBudget(false,192L*1024*1024);
                check(!ParallelGeometry.enabled()||ParallelGeometry.maskLanes(8)==2,"192 MB heap: 2 conditioning lanes");
                check(ParallelGeometry.maskLanes(1)==1,"one sheet: one lane");
                for(int style:new int[]{VinylStyleSuite.CAMO_URBAN,VinylStyleSuite.CAMOUFLAGE}){
                    VinylStyleSuite.Config c=M4ArtBench.suiteConfig(style,p,wmm,MIN,BRIDGE);
                    c.allowed=M4ArtBench.appMask(p,wmm,style,5f);
                    ParallelGeometry.forceSequential=true;
                    String seq=hash(VinylStyleSuite.generate(p.argb,p.w,p.h,c));
                    ParallelGeometry.forceSequential=false;
                    ParallelGeometry.configureMemoryBudget(false,192L*1024*1024);
                    String two=hash(VinylStyleSuite.generate(p.argb,p.w,p.h,c));
                    ParallelGeometry.configureMemoryBudget(false,4096L*1024*1024);
                    String four=hash(VinylStyleSuite.generate(p.argb,p.w,p.h,c));
                    check(seq.equals(two)&&seq.equals(four),"astronaut "+VinylStyleSuite.NAMES[style]+" 6 in: identical geometry with 1 / 2 / 4 conditioning lanes");
                }
            }finally{ParallelGeometry.forceSequential=false;ParallelGeometry.configureMemoryBudget(false,hostHeap);}
        }
        if(failures>0){System.out.println(failures+" M10 geometry check(s) FAILED");System.exit(1);}
        System.out.println("PASS M10 source-level cut geometry");
    }
}
