package com.halftonestudio;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Build 584 Grid Mosaic ("Rectangular photo tiles"). A single, globally aligned square grid
 * whose physical pitch follows Tile detail (and therefore gains cells on larger artwork);
 * every cell takes the area color of the photograph under it (alpha- and Snip-aware, with a
 * two-tone split at strong edges so an eyelid or nostril is not averaged into mud), is matched
 * to the user's own swatches by the same perceptual ownership as 583, and same-color
 * neighbours are unioned into exact orthogonal regions (inside mosaic blocks) so that only
 * color changes and block joints are cut. Isolated single cells that the photograph does not
 * clearly support are merged into the neighbouring color that shares their longest border.
 *
 * Every region is offset inward by half the vinyl gap with exact mitred orthogonal offsets:
 * straight, grid-aligned edges and an exact gap between all differently colored pieces.
 * Cells that are not entirely inside the Snip/subject are left to the solid Snip base.
 * Pure Java, deterministic, bounded: cells, regions and per-sheet paths are budgeted and the
 * pitch grows (never truncates) when a budget would be exceeded.
 */
final class GridMosaicEngine {
    private GridMosaicEngine(){}
    /** Pitch range in millimetres for Tile detail 10..100. */
    static final float COARSE_PITCH_MM=6.0f, FINE_PITCH_MM=1.6f;
    /** Same-color cells are unioned inside square mosaic blocks of about this size (mm), so the
     * mosaic grain is the same at every Tile detail: full union looked like posterization and
     * single cells needed ~6x more cuts (see docs/GRID_MOSAIC_584.md). */
    static final float BLOCK_MM=10f;
    static int blockCells(float pitchMm){return Math.max(1,Math.round(BLOCK_MM/pitchMm));}
    static final int MAX_CELLS=60000, MAX_REGIONS=9000;
    /** Luminance spread (0..1) that splits a cell into two tones. */
    static final float SPLIT=.20f;

    static final class Stats {
        float pitchMm;int cols,rows,block,cells,regions,merged,kept;
        @Override public String toString(){
            return String.format(java.util.Locale.US,"pitch %.2f mm, %dx%d grid, %d-cell blocks, %d cells, %d regions, %d isolated cells merged, %d kept by photo",
                pitchMm,cols,rows,block,cells,regions,merged,kept);
        }
    }

    static float pitchMm(int detail,float gapMm){
        float t=Math.max(0f,Math.min(1f,(detail-10f)/90f));
        float pitch=(float)(COARSE_PITCH_MM*Math.pow(FINE_PITCH_MM/COARSE_PITCH_MM,t));
        // A single cell must survive the gap inset with at least 1 mm of vinyl.
        return Math.max(pitch,2f*gapMm+1f);
    }

    static List<TessellationEngine.Tile> generate(int[] px,int w,int h,TessellationEngine.Options o,Stats stats){
        final float mmPerPx=o.widthMm/w;
        float pitchMm=pitchMm(o.detail,o.gapMm);
        // Keep at least 12 cells across even on tiny artwork.
        pitchMm=Math.min(pitchMm,Math.max(2f*o.gapMm+1f,o.widthMm/12f));
        MultiColorStippleEngine.PhotoColorMatcher matcher=
            new MultiColorStippleEngine.PhotoColorMatcher(o.colors,o.layerCount,null);
        double[][] swatchLab=new double[o.layerCount][];
        for(int i=0;i<o.layerCount;i++)swatchLab[i]=PerceptualVinylColor.lab(o.colors[i]);
        for(int attempt=0;attempt<14;attempt++){
            CancellationCheckpoint.check();
            float pitchPx=pitchMm/mmPerPx;
            int cols=(int)Math.ceil(w/pitchPx),rows=(int)Math.ceil(h/pitchPx);
            if((long)cols*rows>MAX_CELLS){pitchMm*=1.12f;continue;}
            // Centre the grid on the canvas: identical alignment for every size and crop.
            float ox=(w-cols*pitchPx)*.5f,oy=(h-rows*pitchPx)*.5f;
            int[] label=new int[cols*rows],color=new int[cols*rows];
            Arrays.fill(label,-1);
            for(int r=0;r<rows;r++)for(int c=0;c<cols;c++){
                if(((r*cols+c)&255)==0)CancellationCheckpoint.check();
                int rgb=cellColor(px,w,h,o.allowedPixels,ox+c*pitchPx,oy+r*pitchPx,pitchPx);
                if(rgb==0)continue;
                color[r*cols+c]=rgb;label[r*cols+c]=matcher.choose(rgb);
            }
            int merged=0,kept=0;
            int[] counts=cleanIsolated(label,color,cols,rows,swatchLab);
            merged=counts[0];kept=counts[1];
            int[] comp=components(label,cols,rows,blockCells(pitchMm));
            int regionCount=0;for(int v:comp)regionCount=Math.max(regionCount,v+1);
            if(regionCount>MAX_REGIONS){pitchMm*=1.12f;continue;}
            float pad=o.gapMm*.5f/mmPerPx;
            ArrayList<TessellationEngine.Tile> tiles=regions(label,comp,regionCount,color,cols,rows,ox,oy,pitchPx,pad);
            int[] paths=new int[o.layerCount];boolean over=false;
            for(TessellationEngine.Tile t:tiles){paths[t.layer]+=1+t.holes.length;
                if(paths[t.layer]+(o.registration?4:0)>TessellationEngine.MAX_PATHS_PER_LAYER)over=true;}
            if(over){pitchMm*=1.12f;continue;}
            if(stats!=null){stats.pitchMm=pitchMm;stats.cols=cols;stats.rows=rows;stats.block=blockCells(pitchMm);
                int n=0;for(int v:label)if(v>=0)n++;stats.cells=n;stats.regions=tiles.size();
                stats.merged=merged;stats.kept=kept;}
            return tiles;
        }
        throw new IllegalArgumentException("Grid Mosaic exceeds the cut budget; reduce Tile detail");
    }

    /** Area color of one cell, or 0 when any covered pixel is outside the subject or Snip. */
    static int cellColor(int[] px,int w,int h,boolean[] mask,float x0,float y0,float size){
        int ix0=(int)Math.floor(x0),iy0=(int)Math.floor(y0);
        int ix1=(int)Math.ceil(x0+size)-1,iy1=(int)Math.ceil(y0+size)-1;
        if(ix0<0||iy0<0||ix1>=w||iy1>=h)return 0;
        // Bounded sampling: at most 10x10 samples, plus every covered pixel tested for validity.
        for(int y=iy0;y<=iy1;y++)for(int x=ix0;x<=ix1;x++){
            int i=y*w+x;if((px[i]>>>24)<128||(mask!=null&&!mask[i]))return 0;
        }
        int n=Math.max(1,Math.min(10,(int)Math.ceil(size)));
        int count=n*n;int[] rgb=new int[count];float[] lum=new float[count];
        for(int sy=0;sy<n;sy++)for(int sx=0;sx<n;sx++){
            int x=Math.min(ix1,Math.max(ix0,(int)(x0+(sx+.5f)*size/n)));
            int y=Math.min(iy1,Math.max(iy0,(int)(y0+(sy+.5f)*size/n)));
            int c=px[y*w+x];int k=sy*n+sx;rgb[k]=c;
            lum[k]=(.2126f*((c>>>16)&255)+.7152f*((c>>>8)&255)+.0722f*(c&255))/255f;
        }
        return toneColor(rgb,lum,count);
    }
    /** Mean color, or the mean of the larger side when the samples split into two clearly
     * different tones (deterministic two-means on luminance). */
    static int toneColor(int[] rgb,float[] lum,int count){
        float lo=1,hi=0;for(int i=0;i<count;i++){lo=Math.min(lo,lum[i]);hi=Math.max(hi,lum[i]);}
        float c0=lo,c1=hi;boolean split=hi-lo>=SPLIT&&count>=4;
        if(split){
            for(int it=0;it<6&&split;it++){
                double s0=0,s1=0;int n0=0,n1=0;
                for(int i=0;i<count;i++){if(Math.abs(lum[i]-c0)<=Math.abs(lum[i]-c1)){s0+=lum[i];n0++;}else{s1+=lum[i];n1++;}}
                if(n0==0||n1==0)split=false;else{c0=(float)(s0/n0);c1=(float)(s1/n1);}
            }
            split=split&&c1-c0>=SPLIT;
        }
        int dark=0;if(split)for(int i=0;i<count;i++)if(Math.abs(lum[i]-c0)<=Math.abs(lum[i]-c1))dark++;
        boolean keepDark=dark*2>=count;
        long r=0,g=0,b=0;int n=0;
        for(int i=0;i<count;i++){
            if(split&&(Math.abs(lum[i]-c0)<=Math.abs(lum[i]-c1))!=keepDark)continue;
            int c=rgb[i];r+=(c>>>16)&255;g+=(c>>>8)&255;b+=c&255;n++;
        }
        if(n==0)return 0;
        return 0xff000000|((int)(r/n)<<16)|((int)(g/n)<<8)|(int)(b/n);
    }

    /**
     * Isolated single cells (no 4-neighbour of the same swatch) are difficult to weed. Merge one
     * into the neighbouring swatch with the longest shared border unless the photograph clearly
     * prefers its own swatch (an eye highlight or pupil): kept when the neighbour swatch is
     * perceptually much further from the cell's photo color than its own swatch.
     * Returns {merged, kept}.
     */
    static int[] cleanIsolated(int[] label,int[] color,int cols,int rows,double[][] swatchLab){
        int merged=0,kept=0;int[] next=label.clone();
        for(int r=0;r<rows;r++)for(int c=0;c<cols;c++){
            int i=r*cols+c,l=label[i];if(l<0)continue;
            int[] votes=new int[swatchLab.length];boolean alone=true;
            int[] nb={c>0?i-1:-1,c<cols-1?i+1:-1,r>0?i-cols:-1,r<rows-1?i+cols:-1};
            for(int k:nb){if(k<0||label[k]<0)continue;if(label[k]==l){alone=false;break;}votes[label[k]]++;}
            if(!alone)continue;
            int best=-1;for(int s=0;s<votes.length;s++)if(votes[s]>0&&(best<0||votes[s]>votes[best]))best=s;
            if(best<0)continue;
            double[] p=PerceptualVinylColor.lab(color[i]);
            // CIELAB scaled to 0..1: keep the cell only when the neighbouring swatch is more than
            // KEEP_DELTA further from the photograph than its own swatch (a real feature such as an
            // eye highlight or pupil); otherwise it is noise and joins its neighbour.
            double own=Math.sqrt(dist(p,swatchLab[l])),other=Math.sqrt(dist(p,swatchLab[best]));
            if(other-own<=KEEP_DELTA){next[i]=best;merged++;}else kept++;
        }
        System.arraycopy(next,0,label,0,label.length);
        return new int[]{merged,kept};
    }
    static final double KEEP_DELTA=.12;
    private static double dist(double[] a,double[] b){double dl=a[0]-b[0],da=a[1]-b[1],db=a[2]-b[2];return dl*dl+da*da+db*db;}

    /** 4-connected same-label components, optionally confined to block x block cell blocks. */
    static int[] components(int[] label,int cols,int rows,int block){
        int[] comp=new int[label.length];Arrays.fill(comp,-1);int[] queue=new int[label.length];int next=0;
        for(int start=0;start<label.length;start++){
            if(label[start]<0||comp[start]>=0)continue;
            int head=0,tail=0;queue[tail++]=start;comp[start]=next;
            while(head<tail){int i=queue[head++],c=i%cols,r=i/cols;
                if((head&1023)==0)CancellationCheckpoint.check();
                int[] nb={c>0?i-1:-1,c<cols-1?i+1:-1,r>0?i-cols:-1,r<rows-1?i+cols:-1};
                for(int k:nb){if(k<0||comp[k]>=0||label[k]!=label[i])continue;
                    if(block>0){int kc=k%cols,kr=k/cols;if(kc/block!=c/block||kr/block!=r/block)continue;}
                    comp[k]=next;queue[tail++]=k;}
            }
            next++;
        }
        return comp;
    }

    /**
     * Exact orthogonal boundaries of every component, offset inward by pad pixels. Directed
     * boundary edges keep the region on their rotation side; at a saddle vertex the trace hugs
     * the current cell, so diagonal-only contact never joins two pieces.
     */
    static ArrayList<TessellationEngine.Tile> regions(int[] label,int[] comp,int regionCount,int[] color,
            int cols,int rows,float ox,float oy,float pitch,float pad){
        // Directed edges on the (cols+1)x(rows+1) lattice: id = vertex*4 + dir (0:+x 1:+y 2:-x 3:-y).
        final int vw=cols+1;
        int[][] byRegion=new int[regionCount][];int[] fill=new int[regionCount];
        int[] perRegion=new int[regionCount];
        for(int i=0;i<label.length;i++){if(comp[i]<0)continue;int c=i%cols,r=i/cols,k=comp[i];
            if(r==0||comp[i-cols]!=k)perRegion[k]++;if(r==rows-1||comp[i+cols]!=k)perRegion[k]++;
            if(c==0||comp[i-1]!=k)perRegion[k]++;if(c==cols-1||comp[i+1]!=k)perRegion[k]++;}
        for(int k=0;k<regionCount;k++)byRegion[k]=new int[perRegion[k]];
        for(int i=0;i<label.length;i++){if(comp[i]<0)continue;int c=i%cols,r=i/cols,k=comp[i];
            if(r==0||comp[i-cols]!=k)byRegion[k][fill[k]++]=(r*vw+c)*4;            // top: +x from (c,r)
            if(c==cols-1||comp[i+1]!=k)byRegion[k][fill[k]++]=(r*vw+c+1)*4+1;     // right: +y from (c+1,r)
            if(r==rows-1||comp[i+cols]!=k)byRegion[k][fill[k]++]=((r+1)*vw+c+1)*4+2; // bottom: -x from (c+1,r+1)
            if(c==0||comp[i-1]!=k)byRegion[k][fill[k]++]=((r+1)*vw+c)*4+3;         // left: -y from (c,r+1)
        }
        int[] regionLayer=new int[regionCount];long[] sumR=new long[regionCount],sumG=new long[regionCount],sumB=new long[regionCount];int[] area=new int[regionCount];
        for(int i=0;i<label.length;i++)if(comp[i]>=0){int k=comp[i];regionLayer[k]=label[i];int c=color[i];
            sumR[k]+=(c>>>16)&255;sumG[k]+=(c>>>8)&255;sumB[k]+=c&255;area[k]++;}
        ArrayList<TessellationEngine.Tile> out=new ArrayList<>(regionCount);
        java.util.HashMap<Integer,Integer> outgoing=new java.util.HashMap<>();
        for(int k=0;k<regionCount;k++){
            if((k&63)==0)CancellationCheckpoint.check();
            int[] edges=byRegion[k];outgoing.clear();
            // A vertex has at most two outgoing edges of one region (a saddle); keep both.
            int[] second=new int[edges.length];Arrays.fill(second,-1);
            for(int e=0;e<edges.length;e++){int v=edges[e]>>2;Integer prev=outgoing.put(v,e);if(prev!=null)second[e]=prev;}
            boolean[] used=new boolean[edges.length];
            ArrayList<float[]> loops=new ArrayList<>();
            for(int e0=0;e0<edges.length;e0++){
                if(used[e0])continue;
                ArrayList<int[]> corners=new ArrayList<>();
                int e=e0;
                while(!used[e]){
                    used[e]=true;int id=edges[e],v=id>>2,dir=id&3;
                    int vx=v%vw,vy=v/vw;
                    int ex=vx+(dir==0?1:dir==2?-1:0),ey=vy+(dir==1?1:dir==3?-1:0);
                    int end=ey*vw+ex;
                    // Choose the outgoing edge at the end vertex: prefer the turn toward the
                    // region (rotation side) so a saddle hugs the current cell.
                    Integer a=outgoing.get(end);int cand=a==null?-1:a,alt=cand<0?-1:second[cand];
                    int pick=cand;
                    // Saddle: turn toward the region side ((dir+1)%4 with y down) to hug this cell.
                    if(alt>=0)pick=(edges[cand]&3)==((dir+1)&3)?cand:alt;
                    corners.add(new int[]{vx,vy,dir});
                    if(pick<0)break;
                    e=pick;
                }
                float[] loop=offsetLoop(corners,ox,oy,pitch,pad);
                if(loop!=null)loops.add(loop);
            }
            // Orientation: outer loops run clockwise on screen (positive shoelace with y down).
            float[] outer=null;ArrayList<float[]> holes=new ArrayList<>();
            for(float[] l:loops){if(area(l)>0&&(outer==null||area(l)>area(outer))){if(outer!=null)holes.add(outer);outer=l;}else holes.add(l);}
            if(outer==null)continue;
            ArrayList<float[]> realHoles=new ArrayList<>();
            ArrayList<float[]> extraOuters=new ArrayList<>();
            for(float[] l:holes){if(area(l)<0)realHoles.add(l);else extraOuters.add(l);}
            int rgb=0xff000000|((int)(sumR[k]/area[k])<<16)|((int)(sumG[k]/area[k])<<8)|(int)(sumB[k]/area[k]);
            float tone=(((rgb>>16)&255)*.2126f+((rgb>>8)&255)*.7152f+(rgb&255)*.0722f);
            out.add(new TessellationEngine.Tile(outer,realHoles.toArray(new float[0][]),regionLayer[k],tone));
            for(float[] extra:extraOuters)out.add(new TessellationEngine.Tile(extra,new float[0][],regionLayer[k],tone));
        }
        return out;
    }
    /** Removes collinear corners, then moves every corner inward along both adjacent normals. */
    private static float[] offsetLoop(ArrayList<int[]> corners,float ox,float oy,float pitch,float pad){
        int n=corners.size();if(n<4)return null;
        ArrayList<int[]> turns=new ArrayList<>();
        for(int i=0;i<n;i++){int[] cur=corners.get(i),prev=corners.get((i+n-1)%n);if(cur[2]!=prev[2])turns.add(new int[]{cur[0],cur[1],prev[2],cur[2]});}
        int m=turns.size();if(m<4)return null;
        float[] out=new float[m*2];
        for(int i=0;i<m;i++){int[] t=turns.get(i);
            // Inward normal of direction d (y down, region on the rotation side): (-dy, dx).
            float nx=normalX(t[2])+normalX(t[3]),ny=normalY(t[2])+normalY(t[3]);
            out[2*i]=ox+t[0]*pitch+nx*pad;out[2*i+1]=oy+t[1]*pitch+ny*pad;}
        return out;
    }
    private static float dx(int d){return d==0?1:d==2?-1:0;}
    private static float dy(int d){return d==1?1:d==3?-1:0;}
    private static float normalX(int d){return -dy(d);}
    private static float normalY(int d){return dx(d);}
    static float area(float[] p){double s=0;int n=p.length/2;for(int i=0;i<n;i++){int j=(i+1)%n;s+=(double)p[2*i]*p[2*j+1]-(double)p[2*j]*p[2*i+1];}return (float)(s*.5);}
}
