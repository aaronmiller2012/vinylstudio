package com.halftonestudio;

/**
 * Build 585 (B2): cut conditioning for a binary sheet whose contours are traced along PIXEL EDGES
 * (Tonal Stencil's union tracer), so a run of n pixels is exactly n * pitch wide.
 *
 * The physical rule for one vinyl sheet: every piece of kept vinyl is at least the minimum cut width
 * wide, every weed-waste region is at least the weed gap wide, and no two pieces touch at a point.
 * On a pixel-edge grid that is enforced exactly as:
 * <ol>
 * <li>vinyl := opening with a kV x kV square, kV = ceil(min / pitch): every vinyl pixel lies in a
 *   full kV-square of vinyl (thinner strands and spurs are removed);</li>
 * <li>waste := opening with a kG x kG square, kG = ceil(gap / pitch), i.e. vinyl := closing: every
 *   waste pixel lies in a full kG-square of waste (sub-gap channels, slits and hole tips are filled
 *   with vinyl). Pixels outside {@code valid} are always waste and never filled;</li>
 * <li>a 2x2 checkerboard (two vinyl pixels meeting only at a corner) is a point contact: one of its
 *   waste pixels inside {@code valid} becomes vinyl. Steps 2-3 repeat (they only add vinyl, so the
 *   loop is monotone) until nothing changes, bounded by {@link #MAX_ROUNDS}.</li>
 * </ol>
 * A union of kG-squares has a diagonal width of at least sqrt(2)(kG-1) pixels, so kG is raised by
 * one when that would fall below the gap. Square kernels of any size (even or odd) are applied with
 * integral images: O(pixels) per pass. Deterministic; no tuning knobs.
 */
final class PixelEdgeSheetConditioner {
    private PixelEdgeSheetConditioner(){}
    static final int MAX_ROUNDS=8;

    /** Side of the square that guarantees {@code mm} on a pixel-edge grid of {@code pitch}. */
    static int side(float mm,float pitch,boolean diagonalSafe){
        int k=Math.max(1,(int)Math.ceil(mm/pitch-1e-4));
        if(diagonalSafe)while(k>1&&Math.sqrt(2)*(k-1)*pitch+1e-4<mm)k++;
        return k;
    }

    /** Conditions {@code mask} in place; returns the number of pixels that changed. */
    static int condition(boolean[] mask,boolean[] valid,int w,int h,float pitchMm,float minMm,float gapMm){
        final int n=w*h;
        boolean[] before=mask.clone();
        final int kv=side(minMm,pitchMm,false),kg=side(gapMm,pitchMm,true);
        int[] sum=new int[(w+1)*(h+1)];
        boolean[] tmp=new boolean[n];
        for(int i=0;i<n;i++)mask[i]&=valid[i];
        open(mask,tmp,w,h,kv,false,sum);
        for(int round=0;round<MAX_ROUNDS;round++){
            CancellationCheckpoint.check();
            // Closing == opening of the waste (outside the image and outside valid is waste).
            for(int i=0;i<n;i++)tmp[i]=!mask[i];
            open(tmp,mask,w,h,kg,true,sum);
            for(int i=0;i<n;i++)mask[i]=!tmp[i]&&valid[i];
            int fixes=fillCheckerboards(mask,valid,w,h);
            fixes+=bridgeNecks(mask,valid,w,h,gapMm/pitchMm,false,kv);
            fixes+=bridgeNecks(mask,valid,w,h,minMm/pitchMm,true,kv);
            if(fixes==0)break;
        }
        int changed=0;
        for(int i=0;i<n;i++)if(mask[i]!=before[i])changed++;
        return changed;
    }

    /**
     * Opening of {@code set} (in place) with a k x k square: a pixel survives when some k x k window
     * containing it lies wholly inside the set. {@code outsideSet}: pixels beyond the image count as
     * members (true for waste, false for vinyl). {@code scratch} receives the eroded set.
     */
    static void open(boolean[] set,boolean[] scratch,int w,int h,int k,boolean outsideSet,int[] sum){
        if(k<=1)return;
        final int W=w+1;
        // Window origins range over [-(k-1), w-1] x [-(k-1), h-1] when the outside counts as a member.
        final int lo=outsideSet?-(k-1):0;
        final int ow=w-lo,oh=h-lo; // origin grid size (origins lo..w-1 when outside counts; else 0..w-k)
        // Integral image of members inside the image.
        for(int i=0;i<sum.length;i++)sum[i]=0;
        for(int y=0;y<h;y++){
            int row=0;
            for(int x=0;x<w;x++){
                if(set[y*w+x])row++;
                sum[(y+1)*W+x+1]=sum[y*W+x+1]+row;
            }
        }
        // full[o] for window origin (ox,oy): every pixel of the window is a member.
        boolean[] full=new boolean[ow*oh];
        for(int oy=lo;oy<h;oy++)for(int ox=lo;ox<w;ox++){
            int x0=ox,y0=oy,x1=ox+k,y1=oy+k;
            if(!outsideSet&&(x1>w||y1>h))continue;
            int cx0=Math.max(0,x0),cy0=Math.max(0,y0),cx1=Math.min(w,x1),cy1=Math.min(h,y1);
            int inside=(cx1-cx0)*(cy1-cy0);
            int members=inside<=0?0:sum[cy1*W+cx1]-sum[cy0*W+cx1]-sum[cy1*W+cx0]+sum[cy0*W+cx0];
            if(members==inside)full[(oy-lo)*ow+(ox-lo)]=true;
        }
        // Dilate the window origins back: pixel p survives if any origin in (p-k, p] is full.
        int[] fs=new int[(ow+1)*(oh+1)];
        final int FW=ow+1;
        for(int y=0;y<oh;y++){
            int row=0;
            for(int x=0;x<ow;x++){
                if(full[y*ow+x])row++;
                fs[(y+1)*FW+x+1]=fs[y*FW+x+1]+row;
            }
        }
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){
            int i=y*w+x;
            if(!set[i]){scratch[i]=false;continue;}
            int ox0=Math.max(lo,x-k+1)-lo,oy0=Math.max(lo,y-k+1)-lo,ox1=Math.min(w-1,x)-lo+1,oy1=Math.min(h-1,y)-lo+1;
            if(ox1<=ox0||oy1<=oy0){scratch[i]=false;continue;}
            int c=fs[oy1*FW+ox1]-fs[oy0*FW+ox1]-fs[oy1*FW+ox0]+fs[oy0*FW+ox0];
            scratch[i]=c>0;
        }
        System.arraycopy(scratch,0,set,0,w*h);
    }

    /**
     * Necks that opening cannot see: two parts of one region joined through a passage narrower than
     * the limit (e.g. two 2-pixel channels offset by one pixel leave a 1-pixel step). For every pair
     * of 8-neighbouring pixels of the region whose nearest pixels ON THE OTHER SIDE differ (the
     * medial axis), the traced clearance between those two other-side pixels is their box distance
     * (pixel-edge contours). Below {@code limitPx}, and when the two are not joined through the other
     * side within a small window (a corner or a tip, not a neck), the passage is a neck.
     * Waste necks are bridged with vinyl (the hole splits into two full-gap holes); vinyl necks are
     * thickened with vinyl (the strand joins at full width). Only adds vinyl, inside {@code valid}.
     * @param vinylRegion false: the region is the waste (gap necks); true: the vinyl (width necks).
     */
    static int bridgeNecks(boolean[] m,boolean[] valid,int w,int h,double limitPx,boolean vinylRegion,int kv){
        final int n=w*h;
        final boolean region=vinylRegion; // pixels of the region have m==region (waste: m==false)
        final int[] near=BinaryMorphology.nearestFeature(w,h,i->vinylRegion?!m[i]:m[i]);
        final int window=(int)Math.ceil(limitPx*2)+2;
        boolean[] paint=new boolean[n];
        int[] seen=new int[n],dist=new int[n];int stamp=0;
        int[] queue=new int[(2*window+1)*(2*window+1)];
        int found=0;
        // A neck's own pixels lie within about half its clearance of both sides; pixels further from
        // the other side are medial axis of a wide area (or the far end of a corner's axis).
        final double reach=limitPx+2;final double reach2=reach*reach;
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){
            int i=y*w+x;
            if(m[i]!=region||(!vinylRegion&&!valid[i])||near[i]<0)continue;
            {int q=near[i];int dx=q%w-x,dy=q/w-y;if(dx*dx+dy*dy>reach2)continue;}
            for(int k=0;k<4;k++){
                int xx=k==0?x+1:k==1?x:k==2?x+1:x-1,yy=k==0?y:y+1;
                if(xx<0||xx>=w||yy>=h)continue;
                int j=yy*w+xx;
                if(m[j]!=region||(!vinylRegion&&!valid[j])||near[j]<0)continue;
                int qa=near[i],qb=near[j];
                if(qa==qb)continue;
                int ax=qa%w,ay=qa/w,bx=qb%w,by=qb/w;
                double gx=Math.max(0,Math.abs(ax-bx)-1),gy=Math.max(0,Math.abs(ay-by)-1);
                if(Math.sqrt(gx*gx+gy*gy)+1e-6>=limitPx)continue;
                // Joined through the other side by a path about as short as the straight line? Then it
                // is a corner, not a neck. A neck's two sides only meet the long way round (or not at
                // all), e.g. around the far end of a slit or around a whole hole.
                stamp++;
                int straight=Math.abs(ax-bx)+Math.abs(ay-by);
                // Only "short way round" matters, so the search stops at that length.
                if(walk(m,!region,w,h,qa,qb,(ax+bx)/2,(ay+by)/2,window,straight+2,seen,dist,stamp,queue)>=0)continue;
                paint[i]=true;paint[j]=true;found++;
                if(!vinylRegion){paint[qa]=true;paint[qb]=true;}
            }
        }
        if(found==0)return 0;
        // Paint vinyl: waste necks get a bridge at least the minimum width; vinyl necks are thickened
        // by filling the waste pixels at their narrowest point.
        final int r=Math.max(0,(kv-1)/2+1);
        int added=0;
        boolean[] out=m.clone();
        for(int i=0;i<n;i++){
            if(!paint[i])continue;
            if(vinylRegion){
                // the narrowest point of a vinyl neck: fill the other-side pixels that pinch it
                int q=near[i];if(q>=0&&valid[q]&&!out[q]){out[q]=true;added++;}
                continue;
            }
            int cx=i%w,cy=i/w;
            for(int yy=Math.max(0,cy-r);yy<=Math.min(h-1,cy+r);yy++)for(int xx=Math.max(0,cx-r);xx<=Math.min(w-1,cx+r);xx++){
                int j=yy*w+xx;if(valid[j]&&!out[j]){out[j]=true;added++;}
            }
        }
        System.arraycopy(out,0,m,0,n);
        return added;
    }
    /** 4-connected path length (at most {@code maxDist}) between two pixels with m==side inside a square window; -1: none. */
    private static int walk(boolean[] m,boolean side,int w,int h,int from,int to,int cx,int cy,int window,int maxDist,int[] seen,int[] dist,int stamp,int[] queue){
        int x0=Math.max(0,cx-window),y0=Math.max(0,cy-window),x1=Math.min(w-1,cx+window),y1=Math.min(h-1,cy+window);
        int fx=from%w,fy=from/w,tx=to%w,ty=to/w;
        if(fx<x0||fx>x1||fy<y0||fy>y1||tx<x0||tx>x1||ty<y0||ty>y1)return -1;
        int head=0,tail=0;queue[tail++]=from;seen[from]=stamp;dist[from]=0;
        while(head<tail){
            int p=queue[head++];if(p==to)return dist[p];
            if(dist[p]>=maxDist)continue;
            int px=p%w,py=p/w;
            for(int d=0;d<4;d++){
                int nx=px+(d==0?1:d==1?-1:0),ny=py+(d==2?1:d==3?-1:0);
                if(nx<x0||nx>x1||ny<y0||ny>y1)continue;
                int q=ny*w+nx;
                if(seen[q]==stamp||m[q]!=side)continue;
                seen[q]=stamp;dist[q]=dist[p]+1;queue[tail++]=q;
            }
        }
        return -1;
    }

    /** Fills one waste pixel of every 2x2 checkerboard (a vinyl point contact). Returns fills. */
    static int fillCheckerboards(boolean[] m,boolean[] valid,int w,int h){
        int filled=0;
        for(int y=0;y+1<h;y++)for(int x=0;x+1<w;x++){
            int a=y*w+x,b=a+1,c=a+w,d=c+1;
            if(m[a]&&m[d]&&!m[b]&&!m[c]){
                if(valid[b]){m[b]=true;filled++;}else if(valid[c]){m[c]=true;filled++;}
                else{m[d]=false;filled++;}
            }else if(m[b]&&m[c]&&!m[a]&&!m[d]){
                if(valid[a]){m[a]=true;filled++;}else if(valid[d]){m[d]=true;filled++;}
                else{m[c]=false;filled++;}
            }
        }
        return filled;
    }
}
