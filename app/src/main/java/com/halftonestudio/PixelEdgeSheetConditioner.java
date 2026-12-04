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
 *   waste pixels inside {@code valid} becomes vinyl;</li>
 * <li>snipped (transparent) pixels never receive vinyl, so a sub-gap transparent speck, notch or
 *   pinch cannot be closed: the vinyl of a kG-window around it is cleared instead, and the cleared
 *   window may no longer receive vinyl (585, found on a cut-out portrait: every remaining Tonal
 *   finding lay within 0.6 mm of the snip edge).</li>
 * </ol>
 * Steps 2-4 repeat until nothing changes, bounded by {@link #MAX_ROUNDS}. Fills only add vinyl inside
 * a set of allowed pixels that clearing only shrinks, so the loop settles (measured: at most 4
 * rounds on the portrait, 1-3 on the astronaut fixture).
 * A union of kG-squares has a diagonal width of at least sqrt(2)(kG-1) pixels, so kG is raised by
 * one when that would fall below the gap. Square kernels of any size (even or odd) are applied with
 * integral images: O(pixels) per pass. Deterministic; no tuning knobs.
 */
final class PixelEdgeSheetConditioner {
    private PixelEdgeSheetConditioner(){}
    static final int MAX_ROUNDS=8;
    /** Diagnostics for tests (last call on any thread; not used for geometry). */
    static volatile int lastRounds,lastResidual;

    /** Side of the square that guarantees {@code mm} on a pixel-edge grid of {@code pitch}. */
    static int side(float mm,float pitch,boolean diagonalSafe){
        int k=Math.max(1,(int)Math.ceil(mm/pitch-1e-4));
        if(diagonalSafe)while(k>1&&Math.sqrt(2)*(k-1)*pitch+1e-4<mm)k++;
        return k;
    }

    /** Conditions {@code mask} in place; returns the number of pixels that changed. */
    static int condition(boolean[] mask,boolean[] valid,int w,int h,float pitchMm,float minMm,float gapMm){
        return condition(mask,valid,w,h,pitchMm,minMm,gapMm,null);
    }
    /**
     * As {@link #condition(boolean[],boolean[],int,int,float,float,float)}; when {@code allowedOut} is
     * given it receives {@code valid} minus the windows cleared around snipped pixels (step 4), i.e. the
     * pixels that may still carry vinyl.
     */
    static int condition(boolean[] mask,boolean[] valid,int w,int h,float pitchMm,float minMm,float gapMm,boolean[] allowedOut){
        return condition(mask,valid,w,h,pitchMm,minMm,gapMm,allowedOut,null);
    }
    /**
     * @param fixed pixels that stay vinyl whatever this sheet needs (the conditioned sheet above, in a
     *   nested stack: it is merged back into this sheet afterwards, so removing one of its pixels here
     *   would be undone and could leave a point contact). A removal picks a non-fixed pixel instead.
     *   Must lie inside {@code valid}.
     */
    static int condition(boolean[] mask,boolean[] valid,int w,int h,float pitchMm,float minMm,float gapMm,boolean[] allowedOut,
                         boolean[] fixed){
        final int n=w*h;
        boolean[] before=mask.clone();
        final int kv=side(minMm,pitchMm,false),kg=side(gapMm,pitchMm,true);
        int[] sum=new int[(w+1)*(h+1)];
        boolean[] tmp=new boolean[n];
        for(int i=0;i<n;i++)mask[i]&=valid[i];
        open(mask,tmp,w,h,kv,false,sum);
        orFixed(mask,fixed);
        // Pixels that may receive vinyl. Snip clearing (step 4) removes the cleared windows from it, so
        // no later fill can re-add them: vinyl only grows inside a shrinking set, and the loop settles.
        boolean[] allowed=valid.clone();
        for(int round=0;round<MAX_ROUNDS;round++){
            CancellationCheckpoint.check();
            // Closing == opening of the waste (outside the image and outside allowed is waste).
            for(int i=0;i<n;i++)tmp[i]=!mask[i];
            open(tmp,mask,w,h,kg,true,sum);
            for(int i=0;i<n;i++)mask[i]=!tmp[i]&&allowed[i];
            orFixed(mask,fixed);
            int fixes=fillCheckerboards(mask,allowed,w,h,fixed);
            java.util.ArrayList<int[]> snipNecks=new java.util.ArrayList<>();
            fixes+=bridgeNecks(mask,allowed,w,h,gapMm/pitchMm,false,kv,snipNecks);
            fixes+=bridgeNecks(mask,allowed,w,h,minMm/pitchMm,true,kv,snipNecks);
            int cleared=clearSnipNecks(mask,allowed,w,h,kg,snipNecks,fixed)+clearSnippedGaps(mask,allowed,w,h,kg,sum,fixed);
            if(cleared>0){open(mask,tmp,w,h,kv,false,sum);orFixed(mask,fixed);} // clearing can leave a sub-minimum strand
            fixes+=cleared;
            lastRounds=round+1;lastResidual=fixes;
            if(fixes==0)break;
        }
        if(allowedOut!=null)System.arraycopy(allowed,0,allowedOut,0,n);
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
        return bridgeNecks(m,valid,w,h,limitPx,vinylRegion,kv,null);
    }
    /**
     * @param snipNecks when given, necks that cannot be repaired by adding vinyl because a pixel that
     *   must receive it is outside {@code valid} (snipped) are not skipped but reported as pixel pairs
     *   for {@link #clearSnipNecks}: a waste neck as its two pinching vinyl pixels, a vinyl neck as the
     *   neck's own two pixels.
     */
    static int bridgeNecks(boolean[] m,boolean[] valid,int w,int h,double limitPx,boolean vinylRegion,int kv,
                           java.util.List<int[]> snipNecks){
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
            if(m[i]!=region||(!vinylRegion&&!valid[i]&&snipNecks==null)||near[i]<0)continue;
            {int q=near[i];int dx=q%w-x,dy=q/w-y;if(dx*dx+dy*dy>reach2)continue;}
            for(int k=0;k<4;k++){
                int xx=k==0?x+1:k==1?x:k==2?x+1:x-1,yy=k==0?y:y+1;
                if(xx<0||xx>=w||yy>=h)continue;
                int j=yy*w+xx;
                if(m[j]!=region||(!vinylRegion&&!valid[j]&&snipNecks==null)||near[j]<0)continue;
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
                if(snipNecks!=null){
                    // Waste neck through snipped pixels: no bridge can be painted there. Vinyl neck
                    // pinched by snipped pixels: it cannot be thickened. Both are cleared instead.
                    if(!vinylRegion&&(!valid[i]||!valid[j])){snipNecks.add(new int[]{qa,qb});continue;}
                    if(vinylRegion&&(!valid[qa]||!valid[qb])){snipNecks.add(new int[]{i,j});continue;}
                }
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

    /**
     * Waste that may not be filled — pixels outside {@code valid}, i.e. snipped or transparent photo
     * pixels, which never receive vinyl — must still be a full weed gap wide. The closing step can only
     * fill valid pixels, so a transparent speck inside the subject or a narrow transparent notch into
     * its outline stays a sub-gap hole or channel. For every such pixel that no full kG x kG window of
     * waste covers, the vinyl of the kG window containing it with the least vinyl (ties: first in scan
     * order) is cleared, so the pixel lies in a full-gap waste window. Only removes vinyl.
     * Deterministic. Returns the number of pixels cleared.
     */
    private static void orFixed(boolean[] m,boolean[] fixed){
        if(fixed!=null)for(int i=0;i<m.length;i++)m[i]|=fixed[i];
    }
    /** Window cost: vinyl pixels, and a window holding a fixed pixel only as a last resort. */
    private static final int FIXED_COST=1<<20;
    static int clearSnippedGaps(boolean[] m,boolean[] allowed,int w,int h,int kg,int[] sum){
        return clearSnippedGaps(m,allowed,w,h,kg,sum,null);
    }
    static int clearSnippedGaps(boolean[] m,boolean[] allowed,int w,int h,int kg,int[] sum,boolean[] fixed){
        if(kg<=1)return 0;
        final int n=w*h,W=w+1;
        boolean[] covered=new boolean[n],scratch=new boolean[n];
        for(int i=0;i<n;i++)covered[i]=!m[i];
        open(covered,scratch,w,h,kg,true,sum);
        // Integral image of vinyl, for choosing the cheapest window (outside the image is waste).
        for(int i=0;i<sum.length;i++)sum[i]=0;
        for(int y=0;y<h;y++){
            int row=0;
            for(int x=0;x<w;x++){
                if(m[y*w+x])row++;
                sum[(y+1)*W+x+1]=sum[y*W+x+1]+row;
            }
        }
        int[] fsum=null;
        if(fixed!=null){
            fsum=new int[sum.length];
            for(int y=0;y<h;y++){
                int row=0;
                for(int x=0;x<w;x++){
                    if(fixed[y*w+x])row++;
                    fsum[(y+1)*W+x+1]=fsum[y*W+x+1]+row;
                }
            }
        }
        int cleared=0;
        for(int y=0;y<h;y++){
            if((y&63)==0)CancellationCheckpoint.check();
            for(int x=0;x<w;x++){
                int i=y*w+x;
                if(allowed[i]||covered[i])continue;
                int best=Integer.MAX_VALUE,bx=0,by=0;
                for(int oy=y-kg+1;oy<=y;oy++)for(int ox=x-kg+1;ox<=x;ox++){
                    int cx0=Math.max(0,ox),cy0=Math.max(0,oy),cx1=Math.min(w,ox+kg),cy1=Math.min(h,oy+kg);
                    int vinyl=sum[cy1*W+cx1]-sum[cy0*W+cx1]-sum[cy1*W+cx0]+sum[cy0*W+cx0];
                    if(fsum!=null&&fsum[cy1*W+cx1]-fsum[cy0*W+cx1]-fsum[cy1*W+cx0]+fsum[cy0*W+cx0]>0)vinyl+=FIXED_COST;
                    if(vinyl<best){best=vinyl;bx=ox;by=oy;}
                }
                for(int yy=Math.max(0,by);yy<Math.min(h,by+kg);yy++)for(int xx=Math.max(0,bx);xx<Math.min(w,bx+kg);xx++){
                    int j=yy*w+xx;
                    covered[j]=true;
                    if(fixed!=null&&fixed[j])continue;
                    if(m[j]){m[j]=false;cleared++;}
                    allowed[j]=false;
                }
            }
        }
        return cleared;
    }

    /**
     * Clears the vinyl of the kG x kG window that contains both pixels of each reported snip neck (the
     * window with the least vinyl, ties first in scan order; when the pair does not fit one window, a
     * window around each pixel), so the passage becomes a full weed gap. Cleared windows leave
     * {@code allowed}. Only removes vinyl. Returns the number of pixels cleared.
     */
    static int clearSnipNecks(boolean[] m,boolean[] allowed,int w,int h,int kg,java.util.List<int[]> necks,boolean[] fixed){
        int cleared=0;
        for(int[] pair:necks){
            int a=pair[0],b=pair[1];
            int ax=a%w,ay=a/w,bx=b%w,by=b/w;
            if(Math.abs(ax-bx)<kg&&Math.abs(ay-by)<kg)cleared+=clearCheapestWindow(m,allowed,fixed,w,h,kg,
                Math.max(ax,bx)-kg+1,Math.min(ax,bx),Math.max(ay,by)-kg+1,Math.min(ay,by));
            else{
                cleared+=clearCheapestWindow(m,allowed,fixed,w,h,kg,ax-kg+1,ax,ay-kg+1,ay);
                cleared+=clearCheapestWindow(m,allowed,fixed,w,h,kg,bx-kg+1,bx,by-kg+1,by);
            }
        }
        return cleared;
    }
    private static int clearCheapestWindow(boolean[] m,boolean[] allowed,boolean[] fixed,int w,int h,int k,int ox0,int ox1,int oy0,int oy1){
        int best=Integer.MAX_VALUE,bx=0,by=0;
        for(int oy=oy0;oy<=oy1;oy++)for(int ox=ox0;ox<=ox1;ox++){
            int vinyl=0;
            for(int yy=Math.max(0,oy);yy<Math.min(h,oy+k);yy++)for(int xx=Math.max(0,ox);xx<Math.min(w,ox+k);xx++){
                int j=yy*w+xx;
                if(m[j])vinyl++;
                if(fixed!=null&&fixed[j]&&m[j])vinyl+=FIXED_COST;
            }
            if(vinyl<best){best=vinyl;bx=ox;by=oy;}
        }
        int cleared=0;
        for(int yy=Math.max(0,by);yy<Math.min(h,by+k);yy++)for(int xx=Math.max(0,bx);xx<Math.min(w,bx+k);xx++){
            int j=yy*w+xx;
            if(fixed!=null&&fixed[j])continue;
            if(m[j]){m[j]=false;cleared++;}
            allowed[j]=false;
        }
        return cleared;
    }

    /** Fills one waste pixel of every 2x2 checkerboard (a vinyl point contact). Returns fills. */
    static int fillCheckerboards(boolean[] m,boolean[] valid,int w,int h){
        return fillCheckerboards(m,valid,w,h,null);
    }
    /** As above; when the contact cannot be filled, the vinyl pixel removed is never a {@code fixed} one. */
    static int fillCheckerboards(boolean[] m,boolean[] valid,int w,int h,boolean[] fixed){
        int filled=0;
        for(int y=0;y+1<h;y++)for(int x=0;x+1<w;x++){
            int a=y*w+x,b=a+1,c=a+w,d=c+1;
            if(m[a]&&m[d]&&!m[b]&&!m[c]){
                if(valid[b]){m[b]=true;filled++;}else if(valid[c]){m[c]=true;filled++;}
                else if(fixed==null||!fixed[d]){m[d]=false;filled++;}
                else if(!fixed[a]){m[a]=false;filled++;}
            }else if(m[b]&&m[c]&&!m[a]&&!m[d]){
                if(valid[a]){m[a]=true;filled++;}else if(valid[d]){m[d]=true;filled++;}
                else if(fixed==null||!fixed[c]){m[c]=false;filled++;}
                else if(!fixed[b]){m[b]=false;filled++;}
            }
        }
        return filled;
    }
}
