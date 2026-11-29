package com.halftonestudio;

import java.io.File;
import java.util.List;
import java.util.Locale;

/**
 * M10 baseline / after survey (not a gate). For each selectable suite style, photo and physical
 * width: generate, run the production cut-ready stage, then a COMPLETE classified inspection of the
 * final cut sheets (no display cap). Prints one TSV row per render.
 *
 * java ... M10Survey <styleIds,comma|all> <photos,comma> <widthsIn,comma> [maxSide]
 */
public final class M10Survey {
    static final int UNCAPPED=Integer.MAX_VALUE/4;
    public static void main(String[] a)throws Exception{
        VectorBooleanEngine.install((VectorBooleanEngine.Backend)Class.forName("com.halftonestudio.JtsVectorBooleanBackend").getDeclaredConstructor().newInstance());
        int maxSide=a.length>3?Integer.parseInt(a[3]):512;
        float min=Float.parseFloat(System.getProperty("min",".254")),bridge=Float.parseFloat(System.getProperty("gap",".508"));
        java.util.ArrayList<Integer> ids=new java.util.ArrayList<>();
        if("all".equals(a[0])){for(int i=0;i<VinylStyleSuite.NAMES.length;i++)if(!VinylStyleSuite.isRetiredStyleId(i)&&i!=VinylStyleSuite.RETIRED_STYLE_ID)ids.add(i);}
        else for(String s:a[0].split(","))ids.add(Integer.parseInt(s.trim()));
        System.out.println("style\tname\tphoto\tin\tengineMs\tcutMs\tinspectMs\tlayers\tloops\tverts\tcutM\tINTERSECTION\tOVERLAP\tCONTACT\tCLEARANCE\tOTHER\ttotal\twindowedWork");
        for(String photo:a[1].split(",")){
            M4ArtBench.Photo p=M4ArtBench.load(new File("tests/m4/photos/"+photo),maxSide);
            for(String win:a[2].split(",")){
                float in=Float.parseFloat(win),wmm=in*25.4f;
                for(int id:ids){
                    try{
                        VinylStyleSuite.Config c=M4ArtBench.suiteConfig(id,p,wmm,min,bridge);
                        c.allowed=appMask(p,wmm,id);
                        long t0=System.nanoTime();
                        StyleKit.Result g=VinylStyleSuite.generate(p.argb,p.w,p.h,c);
                        long t1=System.nanoTime();
                        StyleKit.Result cut=VinylStyleSuite.prepareForCutting(g,id,min,bridge);
                        long t2=System.nanoTime();
                        long ww=VinylStyleSuite.lastWindowedWork;
                        int[] cat=new int[5];
                        List<StyleCutGeometryPreflight.Warning> f=StyleCutGeometryPreflight.inspect(cut,VinylStyleSuite.cutMinimumMm(min),VinylStyleSuite.generationGapMm(bridge,min),UNCAPPED);
                        long t3=System.nanoTime();
                        for(StyleCutGeometryPreflight.Warning w:f)cat[w.category.ordinal()]++;
                        int loops=0;long verts=0;double len=0;
                        for(StyleKit.Layer l:cut.layers){loops+=l.loops.size();for(float[] q:l.loops){verts+=q.length/2;for(int i=0;i<q.length;i+=2){int j=(i+2)%q.length;len+=Math.hypot(q[j]-q[i],q[j+1]-q[i+1]);}}
                            for(float[] q:l.lines){verts+=q.length/2;for(int i=0;i+3<q.length;i+=2)len+=Math.hypot(q[i+2]-q[i],q[i+3]-q[i+1]);}}
                        System.out.printf(Locale.US,"%d\t%s\t%s\t%.1f\t%d\t%d\t%d\t%d\t%d\t%d\t%.2f\t%d\t%d\t%d\t%d\t%d\t%d\t%d%n",id,VinylStyleSuite.NAMES[id],photo,in,
                            (t1-t0)/1_000_000,(t2-t1)/1_000_000,(t3-t2)/1_000_000,cut.layers.size(),loops,verts,len/1000.0,cat[0],cat[1],cat[2],cat[3],cat[4],f.size(),ww);
                    }catch(Throwable t){
                        System.out.printf(Locale.US,"%d\t%s\t%s\t%.1f\tERROR %s%n",id,VinylStyleSuite.NAMES[id],photo,in,t.toString().replace('\t',' '));
                    }
                    System.out.flush();
                }
            }
        }
    }
    /** -Dmargin (default 5 mm, the editor default; -1 = no mask). */
    static boolean[] appMask(M4ArtBench.Photo p,float widthMm,int style){
        float m=Float.parseFloat(System.getProperty("margin","5"));
        return m<0?null:M4ArtBench.appMask(p,widthMm,style,m);
    }
}
