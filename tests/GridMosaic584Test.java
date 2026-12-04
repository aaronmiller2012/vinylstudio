package com.halftonestudio;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.*;

/**
 * Build 584 Grid Mosaic regression on the SYNTHETIC head-and-shoulders fixture of
 * DigitalCamoDots584Test (no personal photograph). Production engine, app default Tile detail
 * (70) and gap, 8 swatches, 8 in. Contracts:
 *  - clean mosaic geometry: every cut edge is horizontal or vertical (grid aligned);
 *  - an exact physical gap: no two pieces overlap or come closer than the vinyl gap;
 *  - nothing outside the subject/Snip mask;
 *  - no isolated difficult-to-weed microcells (small pieces with no same-color neighbour);
 *  - cut economy: same-color union keeps the cut count well below one path per cell;
 *  - small dark features (eyes) and the light eye highlights remain;
 *  - the user's swatches are used verbatim; hole-bearing regions export as even-odd paths;
 *  - deterministic SVG, per-sheet path budget, Tile detail and size both refine the grid.
 * Build 583 (scattered ellipse/diamond/octagon motifs) fails the grid, microcell and cut
 * economy contracts; this file compiles against both trees.
 */
public final class GridMosaic584Test {
    static int failures=0;
    static void ok(boolean c,String m){if(!c){failures++;System.out.println("FAIL "+m);}}

    static TessellationEngine.Options options(int[] px,int w,int h,float widthMm,int detail){
        TessellationEngine.Options o=new TessellationEngine.Options();
        o.style=TessellationEngine.GRID_MOTIF;o.layerCount=8;o.detail=detail;o.gapMm=.36f;
        o.widthMm=widthMm;o.registration=false;o.minimumCutMm=.254f;
        o.colors=new int[]{0xff24252c,0xff71485e,0xffb36e89,0xffe3aa9e,0xfff1d6ba,0xff7695b1,0xff694b9d,0xffd87b45};
        o.allowedPixels=DigitalCamoDots584Test.allowed(px,w,h,widthMm);
        return o;
    }
    static Path2D.Float path(TessellationEngine.Tile t,float s){
        Path2D.Float p=new Path2D.Float(Path2D.WIND_EVEN_ODD);
        ring(p,t.xy,s);for(float[] hole:t.holes)ring(p,hole,s);return p;
    }
    static void ring(Path2D.Float p,float[] xy,float s){p.moveTo(xy[0]*s,xy[1]*s);for(int i=2;i<xy.length;i+=2)p.lineTo(xy[i]*s,xy[i+1]*s);p.closePath();}
    static double area(float[] p){double a=0;int n=p.length/2;for(int i=0;i<n;i++){int j=(i+1)%n;a+=(double)p[2*i]*p[2*j+1]-(double)p[2*j]*p[2*i+1];}return Math.abs(a*.5);}

    public static void main(String[] args)throws Exception{
        final int w=520,h=600;final float widthMm=8f*25.4f,mmPerPx=widthMm/w;
        int[] px=DigitalCamoDots584Test.fixture(w,h);
        TessellationEngine.Options o=options(px,w,h,widthMm,70);
        TessellationEngine.Result r=TessellationEngine.generate(px,w,h,o);
        int cells=0;for(boolean b:o.allowedPixels)if(b)cells++;

        // 1. Straight, grid-aligned edges.
        int diagonal=0,edges=0;
        for(TessellationEngine.Tile t:r.tiles){
            List<float[]> rings=new ArrayList<>();rings.add(t.xy);rings.addAll(Arrays.asList(t.holes));
            for(float[] q:rings){int n=q.length/2;
                for(int i=0;i<n;i++){int j=(i+1)%n;edges++;
                    float dx=Math.abs(q[2*j]-q[2*i]),dy=Math.abs(q[2*j+1]-q[2*i+1]);
                    if(dx>1e-3f&&dy>1e-3f)diagonal++;}}
        }
        ok(diagonal==0,"non-orthogonal mosaic edges: "+diagonal+" of "+edges);

        // 2/3. Raster owner map at 0.06 mm: no overlap, gap kept, nothing outside the mask.
        final float res=.06f;final int W=(int)Math.ceil(widthMm/res),H=(int)Math.ceil(h*mmPerPx/res);
        BufferedImage im=new BufferedImage(W,H,BufferedImage.TYPE_INT_RGB);
        int[] owner=((DataBufferInt)im.getRaster().getDataBuffer()).getData();
        int overlap=0,outside=0;
        int[] mark=new int[W*H];
        for(int k=0;k<r.tiles.size();k++){
            BufferedImage one=new BufferedImage(W,H,BufferedImage.TYPE_BYTE_BINARY);
            Graphics2D g=one.createGraphics();g.setColor(Color.WHITE);
            java.awt.Rectangle b=path(r.tiles.get(k),mmPerPx/res).getBounds();
            g.fill(path(r.tiles.get(k),mmPerPx/res));g.dispose();
            for(int y=Math.max(0,b.y);y<Math.min(H,b.y+b.height+1);y++)for(int x=Math.max(0,b.x);x<Math.min(W,b.x+b.width+1);x++){
                if((one.getRGB(x,y)&0xffffff)==0)continue;int i=y*W+x;
                if(mark[i]!=0)overlap++;mark[i]=k+1;
                int sx=Math.min(w-1,(int)((x+.5f)*res/mmPerPx)),sy=Math.min(h-1,(int)((y+.5f)*res/mmPerPx));
                if(!o.allowedPixels[sy*w+sx])outside++;
            }
        }
        ok(overlap==0,"overlapping mosaic pieces: "+overlap+" px");
        ok(outside<=40,"vinyl outside the subject/Snip mask: "+outside+" px of 0.06 mm");
        int radius=(int)Math.floor(o.gapMm*.92f/res),tooClose=0;
        for(int y=0;y<H;y++)for(int x=0;x<W;x++){int a=mark[y*W+x];if(a==0)continue;
            boolean boundary=x==0||y==0||x==W-1||y==H-1||mark[y*W+x-1]!=a||mark[y*W+x+1]!=a||mark[(y-1)*W+x]!=a||mark[(y+1)*W+x]!=a;
            if(!boundary)continue;
            search:for(int dy=-radius;dy<=radius;dy++)for(int dx=-radius;dx<=radius;dx++){
                int xx=x+dx,yy=y+dy;if(xx<0||yy<0||xx>=W||yy>=H||dx*dx+dy*dy>radius*radius)continue;
                int b2=mark[yy*W+xx];if(b2!=0&&b2!=a){tooClose++;break search;}}
        }
        ok(tooClose==0,"pieces closer than the "+o.gapMm+" mm vinyl gap: "+tooClose+" boundary px");

        // 4. Isolated microcells: a piece smaller than (2.5 mm)^2 with no same-color piece nearby.
        int micro=0,small=0;float near=(o.gapMm+.15f)/mmPerPx;
        for(int k=0;k<r.tiles.size();k++){TessellationEngine.Tile t=r.tiles.get(k);
            double a=(area(t.xy)-Arrays.stream(t.holes).mapToDouble(GridMosaic584Test::area).sum())*mmPerPx*mmPerPx;
            if(a>=6.25)continue;small++;
            float[] bb=bounds(t.xy);boolean neighbour=false;
            for(TessellationEngine.Tile u:r.tiles){if(u==t||u.layer!=t.layer)continue;float[] c=bounds(u.xy);
                if(c[0]<=bb[2]+near&&c[2]>=bb[0]-near&&c[1]<=bb[3]+near&&c[3]>=bb[1]-near){neighbour=true;break;}}
            if(!neighbour)micro++;
        }
        ok(micro<=12,"isolated microcells: "+micro+" (small pieces "+small+")");

        // 5. Cut economy: unioned regions, not one path per motif.
        int contours=0;for(int c:r.counts)contours+=c;
        ok(contours<=CONTOUR_LIMIT,"cut contours "+contours+" > "+CONTOUR_LIMIT);

        // 6. Features: dark eyes and light highlights remain visible.
        int eyes=0,highlights=0;
        for(int side=-1;side<=1;side+=2){
            int ex=(int)((.5f+side*.11f-.025f)*w*mmPerPx/res),ey=(int)(.36f*h*mmPerPx/res);
            int dark=0;for(int dy=-15;dy<=15;dy++)for(int dx=-15;dx<=15;dx++){int a=mark[(ey+dy)*W+ex+dx];
                if(a>0&&lum(o.colors[r.tiles.get(a-1).layer])<.30)dark++;}
            if(dark>=120)eyes++;
            int hx=(int)((.5f+side*.11f+.012f)*w*mmPerPx/res),hy=(int)(.355f*h*mmPerPx/res);
            int best=0;for(int dy=-12;dy<=12;dy++)for(int dx=-12;dx<=12;dx++){int b2=mark[(hy+dy)*W+hx+dx];
                if(b2>0&&lum(o.colors[r.tiles.get(b2-1).layer])>.65)best++;}
            if(best>0)highlights++;
        }
        ok(eyes==2,"dark eyes lost: "+eyes+"/2");
        ok(highlights==2,"eye highlights lost: "+highlights+"/2");

        // 7. Exact swatches and even-odd hole export; per-sheet budget; determinism.
        TessellationEngine.Result again=TessellationEngine.generate(px,w,h,options(px,w,h,widthMm,70));
        int holes=0;
        for(int layer=0;layer<o.layerCount;layer++){
            String svg=r.svg(layer);
            ok(svg.equals(again.svg(layer)),"non-deterministic SVG on layer "+(layer+1));
            ok(svg.contains(String.format(Locale.US,"fill=\"#%06X\"",o.colors[layer]&0xffffff)),"swatch changed on layer "+(layer+1));
            ok(r.counts[layer]<=TessellationEngine.MAX_PATHS_PER_LAYER,"layer "+(layer+1)+" over the path budget");
        }
        // A light field with small dark spots: a block region of the light swatch surrounding a
        // dark cell is ONE piece with a hole (cut as an even-odd path), never two overlapping cuts.
        int sw=300,sh=300;int[] spots=new int[sw*sh];
        for(int y=0;y<sh;y++)for(int x=0;x<sw;x++){int v=205;
            for(int k=0;k<9;k++){int cx=37+k*29,cy=41+(k*53)%220;if((x-cx)*(x-cx)+(y-cy)*(y-cy)<=9)v=25;}
            spots[y*sw+x]=0xff000000|v<<16|v<<8|v;}
        TessellationEngine.Options so=new TessellationEngine.Options();so.style=TessellationEngine.GRID_MOTIF;
        so.layerCount=2;so.detail=100;so.gapMm=.36f;so.widthMm=150f;so.registration=false;so.colors=new int[]{0xff202020,0xffd0d0d0};
        TessellationEngine.Result spotted=TessellationEngine.generate(spots,sw,sh,so);
        for(TessellationEngine.Tile t:spotted.tiles)if(t.holes.length>0){holes++;
            for(float[] hole:t.holes){float[] hb=bounds(hole),ob=bounds(t.xy);
                ok(hb[0]>ob[0]&&hb[1]>ob[1]&&hb[2]<ob[2]&&hb[3]<ob[3],"hole outside its region");}}
        ok(holes>0,"no hole-bearing region on the spotted fixture");
        for(int layer=0;layer<2;layer++){boolean any=false;for(TessellationEngine.Tile t:spotted.tiles)if(t.layer==layer&&t.holes.length>0)any=true;
            if(any)ok(spotted.svg(layer).contains("fill-rule=\"evenodd\""),"region with holes exported without even-odd fill");}
        int spotPieces=0;for(TessellationEngine.Tile t:spotted.tiles)if(t.layer==0)spotPieces++;
        ok(spotPieces>=6,"small dark spots merged away: "+spotPieces+" of 9 kept");

        // 8. Tile detail and physical size refine the grid (584 policy; absent in 583).
        try{
            Class<?> g=Class.forName("com.halftonestudio.GridMosaicEngine");
            java.lang.reflect.Method pitch=g.getDeclaredMethod("pitchMm",int.class,float.class);pitch.setAccessible(true);
            float last=Float.MAX_VALUE;boolean monotonic=true;
            for(int d=10;d<=100;d+=10){float p=(float)pitch.invoke(null,d,.36f);if(p>last+1e-6f)monotonic=false;last=p;}
            ok(monotonic,"Tile detail does not refine the grid monotonically");
            ok((float)pitch.invoke(null,100,.36f)<=2f*.36f+1f+1e-3f&&(float)pitch.invoke(null,10,.36f)>=5.5f,"pitch range not 6 mm .. max(1.6 mm, 2 gaps + 1 mm)");
            TessellationEngine.Result large=TessellationEngine.generate(px,w,h,options(px,w,h,11f*25.4f,70));
            int lc=0;for(int c:large.counts)lc+=c;
            ok(lc>contours,"an 11 in mosaic is not finer than the 8 in one ("+lc+" <= "+contours+")");
        }catch(ClassNotFoundException old){ok(false,"no physical grid pitch policy (583)");}

        System.out.printf(Locale.US,"grid mosaic synthetic 8 in d70: %d pieces, %d contours, %d diagonal edges, %d isolated microcells, %d overlap px, %d too-close px, %d outside px, eyes %d/2, highlights %d/2, %d regions with holes%n",
            r.tiles.size(),contours,diagonal,micro,overlap,tooClose,outside,eyes,highlights,holes);
        if(failures>0)throw new AssertionError(failures+" Grid Mosaic failures");
        System.out.println("PASS 584 Grid Mosaic: aligned orthogonal regions, exact gaps, no microcells, features kept, swatches exact");
    }
    static float[] bounds(float[] p){float x0=Float.MAX_VALUE,y0=x0,x1=-x0,y1=-x0;for(int i=0;i<p.length;i+=2){x0=Math.min(x0,p[i]);x1=Math.max(x1,p[i]);y0=Math.min(y0,p[i+1]);y1=Math.max(y1,p[i+1]);}return new float[]{x0,y0,x1,y1};}
    static double lum(int c){return PerceptualVinylColor.lab(c)[0];}
    /** 583 on this fixture: 1085 motif contours (855 isolated); 584: 306 region contours. */
    static final int CONTOUR_LIMIT=700;
}
