package com.halftonestudio;

import java.io.File;
import java.util.*;

/**
 * Build 586 regressions for the layered-cell family (585 device census at 8 in: Bottle Caps 13 and
 * Fish Scales 20 "Touching cut contours", Fish Scales ~4,000 accent-sheet width findings, Offset
 * Cells 4 narrow; Fish Scales refused below ~3 in).
 *
 * 1. RectClip: a U shape crossing one side twice comes back as two separate simple pieces whose
 *    areas sum to the exact clipped area; convex, inside and outside cases are exact.
 * 2. Production engines (Offset Cells, Bottle Caps, Fish Scales) with the app's first-selection
 *    defaults, render-time floors and the default 5 mm no-cut inset mask, per-layer SVG through the
 *    export's final-sheet inspection (FinalCutSheetSafety): no contact, crossing or overlap at
 *    4, 6 and 8 in on two photos, and no finding of any kind at 8 in on the astronaut.
 * 3. The Fish Scales accent glint is at least the minimum feature thick (585: 0.62 x).
 * 4. Fish Scales and Bottle Caps render at 2 in with fewer columns instead of refusing.
 * 5. Bottle Caps at 2 in leaves no sub-minimum sliver at the inset: a small cap accent halved by the
 *    border was kept as a 0.18 mm half-disc (first 586 candidate: 16 to 43 width findings per photo;
 *    585 pixel trace opened them away). Strict: no finding of any kind on astronaut and horse.
 */
public final class LayeredCellEdge586Test {
    public static void main(String[] a) throws Exception {
        rectClip();
        File photos=new File(a.length>0?a[0]:"tests/m4/photos");
        for(String photo:new String[]{"astronaut.png","coffee.png"})for(float in:new float[]{4,6,8})
            for(String kind:new String[]{"offset","caps","scales"})production(photos,photo,in,kind,photo.equals("astronaut.png")&&in==8);
        glint(photos);
        for(String kind:new String[]{"scales","caps"}){
            int[] d=new int[2];int[] px=CellCensus.load(new File(photos,"astronaut.png"),850,d);
            LayeredCellPortraitEngine.Result r=CellCensus.generate(kind,px,d[0],d[1],50.8f);
            if(r.pieces.isEmpty())throw new AssertionError(kind+" at 2 in produced no pieces");
            System.out.println("  "+kind+" at 2 in: "+r.options.columns+" columns, "+r.pieces.size()+" pieces");
        }
        for(String photo:new String[]{"astronaut.png","horse.png"})production(photos,photo,2,"caps",true);
        production(photos,"astronaut.png",2,"scales",true);
        System.out.println("PASS LayeredCellEdge586Test");
    }

    static void rectClip(){
        // U shape: two prongs rising through y = 0 from below (y-down: prongs at y < 0 are outside).
        float[] u={0,10, 10,10, 10,-5, 7,-5, 7,4, 3,4, 3,-5, 0,-5};
        List<float[]> parts=RectClip.clip(u,-100,0,100,100);
        if(parts==null||parts.size()!=1)throw new AssertionError("U clipped below the prongs must stay one piece: "+(parts==null?"null":parts.size()));
        parts=RectClip.clip(u,-100,-100,100,2);
        if(parts==null||parts.size()!=2)throw new AssertionError("U clipped through both prongs must give two pieces: "+(parts==null?"null":parts.size()));
        double sum=0;for(float[] p:parts){if(StyleKit.selfIntersections(p,1)!=0)throw new AssertionError("piece crosses itself");sum+=Math.abs(StyleKit.signedArea(p));}
        if(Math.abs(sum-2*3*7)>1e-3)throw new AssertionError("U prong areas "+sum+" (expected 42)");
        float[] sq={1,1,5,1,5,5,1,5};
        if(RectClip.clip(sq,0,0,10,10).size()!=1)throw new AssertionError("inside square");
        if(!RectClip.clip(sq,6,6,10,10).isEmpty())throw new AssertionError("outside square");
        List<float[]> half=RectClip.clip(sq,3,0,10,10);
        if(half.size()!=1||Math.abs(Math.abs(StyleKit.signedArea(half.get(0)))-8)>1e-4)throw new AssertionError("half square");
        // Randomised concave stars against random rectangles: pieces simple and area-exact against a raster estimate.
        Random r=new Random(586);
        for(int t=0;t<200;t++){
            int n=8+r.nextInt(30);float[] star=new float[2*n];
            for(int i=0;i<n;i++){double th=2*Math.PI*i/n,rad=(i%2==0?10:3+r.nextDouble()*5);star[2*i]=(float)(rad*Math.cos(th));star[2*i+1]=(float)(rad*Math.sin(th));}
            double x0=-12+r.nextDouble()*10,y0=-12+r.nextDouble()*10,x1=x0+4+r.nextDouble()*14,y1=y0+4+r.nextDouble()*14;
            List<float[]> ps=RectClip.clip(star,x0,y0,x1,y1);
            if(ps==null)continue; // uncertifiable: the caller keeps its pixel trace
            double area=0;for(float[] p:ps){if(StyleKit.selfIntersections(p,1)!=0)throw new AssertionError("random piece crosses itself");area+=Math.abs(StyleKit.signedArea(p));}
            double est=0;int N=300;double dx=(x1-x0)/N,dy=(y1-y0)/N;
            for(int iy=0;iy<N;iy++)for(int ix=0;ix<N;ix++)if(inside(star,x0+(ix+.5)*dx,y0+(iy+.5)*dy))est+=dx*dy;
            if(Math.abs(area-est)>.02*Math.max(1,est))throw new AssertionError(String.format(Locale.US,"clip area %.3f vs raster %.3f",area,est));
        }
        System.out.println("  RectClip: concave split, exact areas, 200 random stars");
    }
    static boolean inside(float[] p,double x,double y){boolean odd=false;int n=p.length/2;
        for(int i=0,j=n-1;i<n;j=i++){double xi=p[2*i],yi=p[2*i+1],xj=p[2*j],yj=p[2*j+1];
            if((yi>y)!=(yj>y)&&x<(xj-xi)*(y-yi)/(yj-yi)+xi)odd=!odd;}return odd;}

    static void production(File photos,String photo,float inches,String kind,boolean strict) throws Exception {
        int[] d=new int[2];int[] px=CellCensus.load(new File(photos,photo),850,d);
        LayeredCellPortraitEngine.Result r=CellCensus.generate(kind,px,d[0],d[1],inches*25.4f);
        int contacts=0,narrow=0;
        for(int i=0;i<r.options.layerCount;i++){
            if(r.pieceCounts[i]==0)continue;
            FinalCutSheetSafety.Report rep=FinalCutSheetSafety.inspect("L"+(i+1),r.svg(i),.254f,.508f);
            contacts+=rep.critical;narrow+=rep.narrow+rep.unverified;
            if(rep.critical>0)throw new AssertionError(String.format(Locale.US,"%s %s %.0f in layer %d: %d contacts (%s)",kind,photo,inches,i+1,rep.critical,rep.detail));
        }
        if(strict&&narrow>0)throw new AssertionError(kind+" "+photo+" "+inches+" in: "+narrow+" width findings");
        System.out.printf(Locale.US,"  %-6s %-13s %2.0f in: %d pieces, 0 contacts, %d width findings%n",kind,photo,inches,r.pieces.size(),narrow);
    }
    static void glint(File photos) throws Exception {
        int[] d=new int[2];int[] px=CellCensus.load(new File(photos,"astronaut.png"),850,d);
        LayeredCellPortraitEngine.Result r=CellCensus.generate("scales",px,d[0],d[1],203.2f);
        int accent=r.options.layerCount-1;float mmPx=r.options.widthMm/r.width;int n=0;
        for(LayeredCellPortraitEngine.Piece p:r.pieces){
            if(p.layer!=accent)continue;n++;
            float lo=Float.MAX_VALUE,hi=-Float.MAX_VALUE;
            for(int i=1;i<p.outer.length;i+=2){lo=Math.min(lo,p.outer[i]);hi=Math.max(hi,p.outer[i]);}
            if((hi-lo)*mmPx<r.options.minFeatureMm-1e-3)
                throw new AssertionError(String.format(Locale.US,"glint %.3f mm thick, minimum feature %.3f mm",(hi-lo)*mmPx,r.options.minFeatureMm));
        }
        if(n==0)throw new AssertionError("no Fish Scales accent glints");
        System.out.println("  Fish Scales: "+n+" accent glints, all at least the minimum feature thick");
    }
}
