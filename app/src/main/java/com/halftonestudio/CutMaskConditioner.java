package com.halftonestudio;

/**
 * M10: source-level cut conditioning of one binary colour-sheet mask before it is traced.
 *
 * The physical rule for one vinyl sheet is two-sided: every piece of kept vinyl is at least the
 * minimum cut width wide, and every weed-waste region between pieces of the same sheet is at least
 * the weed gap wide. Where two same-colour pieces almost touch they must either be merged
 * deliberately or keep a full gap — never a sliver.
 *
 * Build 570 used close(gap) then open(min). That order ends with an opening, which removes a
 * sub-minimum neck and leaves a sub-gap sliver exactly where the neck was; and neither operator can
 * see an X-shaped pinch (two disks tangent at a point keep a junction a fraction of a pixel wide).
 * On real Camo / Organic Flow sheets ~90% of the residual export findings were those slivers.
 *
 * Here:
 * <ol>
 * <li>close(gap) then open(min), exactly as 570 (opening first was measured: it erased thin
 *   Quilling/Marbling ribbons, tone correlation 0.84 -> 0.64 at 6 in);</li>
 * <li>{@link BinaryMorphology#mergePinches} merges every remaining pinch (vinyl or waste) with a
 *   minimum-width bridge, followed by an extensive closing; repeated a bounded number of rounds,
 *   only inside 64-pixel tiles that changed (a margin of twice the closing radius plus the chord
 *   reach keeps every tile core exactly as a full-image pass would see it).</li>
 * </ol>
 * Step 2 repairs what step 1 leaves: the sliver where the opening cut a neck is re-bridged at the
 * minimum width, and X-pinches are merged. After step 1 the conditioner only ever ADDS vinyl, inside {@code valid}. Deterministic, bounded,
 * O(sheet pixels) for step 1 and O(changed tiles) per later round. No wall clock.
 */
final class CutMaskConditioner {
    private CutMaskConditioner(){}
    static final int TILE=64;
    /** Bound on the merge rounds after the global pass (deterministic work bound). Measured on Woodland
     *  and Quilling (2 photos x 6/6/11 in): 0 rounds 21/308 findings, 4 rounds 0/8, 16 rounds 0/4; time
     *  grows ~10% per extra 4 rounds. Merges cascade through dense near-touching patches. */
    static final int MAX_ROUNDS=16;
    /** Diagnostics for tests (rounds used by the last call on any thread; not used for geometry). */
    static volatile int lastRounds,lastPinches;

    /** Reusable buffers for all sheets of one artwork (not shared between threads). */
    static final class Work {
        final int w,h;final boolean[] a,b;final byte[] run;
        final BinaryMorphology.Scratch pinch=new BinaryMorphology.Scratch();
        /** Window buffers, grown on demand to the largest window used (tile windows are small). */
        private boolean[] before,sub,subValid;
        Work(int w,int h){this.w=w;this.h=h;a=new boolean[w*h];b=new boolean[w*h];run=new byte[w*h];}
        void ensureWindow(int n,boolean window){
            if(before==null||before.length<n)before=new boolean[n];
            if(window&&(sub==null||sub.length<n)){sub=new boolean[n];subValid=new boolean[n];}
        }
    }

    /**
     * Conditions {@code mask} in place. Pixel size {@code mm}; {@code close}/{@code open} are the
     * kernel radii in pixels already derived from the physical gap/minimum by the caller (unchanged
     * from 570 so the strand/merge scale stays the same); {@code minMm}/{@code gapMm} are the
     * physical limits the pinch pass enforces on the traced width.
     */
    static void condition(boolean[] mask,boolean[] valid,int w,int h,float mm,int close,int open,
                          boolean orthogonal,float minMm,float gapMm,Work work){
        condition(mask,valid,w,h,mm,close,open,orthogonal,minMm,gapMm,work,false);
    }
    /** @param separate widen near-touching gaps to a full weed gap instead of merging the pieces. */
    static void condition(boolean[] mask,boolean[] valid,int w,int h,float mm,int close,int open,
                          boolean orthogonal,float minMm,float gapMm,Work work,boolean separate){
        if(work==null||work.w!=w||work.h!=h)work=new Work(w,h);
        final boolean[] a=work.a,b=work.b;
        // 570 order: close(gap) merges near-touching pieces first, so thin ribbons that belong to a
        // larger form survive; open(min) then drops strands that are thin everywhere. open<=0 skips
        // the opening (necks are then thickened by the pinch pass instead of removed).
        BinaryMorphology.apply(mask,a,w,h,close,orthogonal,true);
        BinaryMorphology.apply(a,b,w,h,close,orthogonal,false);
        if(open>0){
            BinaryMorphology.apply(b,a,w,h,open,orthogonal,false);
            BinaryMorphology.apply(a,b,w,h,open,orthogonal,true);
        }
        for(int i=0;i<b.length;i++)b[i]&=valid[i];
        if(separate){
            // Keep the separation instead of merging it: every sub-gap waste channel (what the
            // closing above filled) is widened to a full weed gap by trimming the vinyl on both
            // sides; strands that become thinner than the minimum are then dropped by an opening.
            // b = closed mask; the original mask is the input.
            boolean[] narrow=new boolean[w*h];
            for(int i=0;i<narrow.length;i++)narrow[i]=b[i]&&!mask[i]&&valid[i];
            int grow=Math.max(1,(int)Math.ceil((gapMm*.5f+.04f)/mm));
            BinaryMorphology.apply(narrow,a,w,h,grow,orthogonal,true);
            for(int i=0;i<b.length;i++)b[i]=mask[i]&&!a[i]&&valid[i];
            int o2=Math.max(1,(int)Math.ceil((minMm*.50f+.08f)/mm));
            BinaryMorphology.apply(b,a,w,h,o2,orthogonal,false);
            BinaryMorphology.apply(a,b,w,h,o2,orthogonal,true);
        }
        final double minPx=(minMm+.05f)/mm,gapPx=(gapMm+.05f)/mm;
        final int paintR=Math.max(close,Math.max(1,open));
        final int reach=(int)Math.ceil(Math.max(minPx,gapPx))+2;
        final int margin=2*close+reach+paintR+2;
        final int tx=(w+TILE-1)/TILE,ty=(h+TILE-1)/TILE;
        boolean[] dirty=new boolean[tx*ty];
        // Round 0: the whole sheet.
        int total=0,rounds=0;
        boolean[] painted=new boolean[w*h];
        int[] box=new int[4];
        int n=pinchPass(b,valid,w,h,0,0,w,h,0,0,w,h,minPx,gapPx,paintR,work,painted,box);
        total+=n;
        if(n>0){
            closeAround(b,valid,w,h,painted,close,orthogonal);
            markDirty(painted,w,h,tx,ty,dirty);
        }
        while(n>0&&rounds<MAX_ROUNDS){
            StyleKit.checkCancelled();
            rounds++;
            n=0;
            boolean[] next=new boolean[tx*ty];
            java.util.Arrays.fill(painted,false);
            int nd=0;for(boolean d:dirty)if(d)nd++;
            if(nd*5>dirty.length){
                // Dense round: one full-sheet pass is cheaper than many overlapping tile windows.
                n=pinchPass(b,valid,w,h,0,0,w,h,0,0,w,h,minPx,gapPx,paintR,work,painted,box);
                if(n>0){closeAround(b,valid,w,h,painted,close,orthogonal);markDirty(painted,w,h,tx,ty,next);}
                total+=n;dirty=next;continue;
            }
            for(int t=0;t<dirty.length;t++){
                if(!dirty[t])continue;
                int cx0=(t%tx)*TILE,cy0=(t/tx)*TILE,cx1=Math.min(w,cx0+TILE),cy1=Math.min(h,cy0+TILE);
                int x0=Math.max(0,cx0-margin),y0=Math.max(0,cy0-margin),x1=Math.min(w,cx1+margin),y1=Math.min(h,cy1+margin);
                int m=pinchPass(b,valid,w,h,x0,y0,x1,y1,cx0,cy0,cx1,cy1,minPx,gapPx,paintR,work,painted,box);
                if(m>0){
                    n+=m;
                    // Closing can only change pixels within 2*close of the new vinyl; a further 2*close
                    // of context keeps that band exactly as a full-image closing computes it.
                    int pad=4*close+1;
                    closeWindow(b,valid,w,h,Math.max(0,box[0]-pad),Math.max(0,box[1]-pad),
                        Math.min(w,box[2]+1+pad),Math.min(h,box[3]+1+pad),close,orthogonal);
                }
            }
            total+=n;
            if(n>0)markDirty(painted,w,h,tx,ty,next);
            dirty=next;
        }
        lastRounds=rounds;lastPinches=total;
        for(int i=0;i<mask.length;i++)mask[i]=b[i]&&valid[i];
    }

    /** Pinch merge inside window [x0,x1)x[y0,y1); only pinches in the core [cx0,cx1)x[cy0,cy1) are painted. */
    private static int pinchPass(boolean[] b,boolean[] valid,int w,int h,int x0,int y0,int x1,int y1,
                                 int cx0,int cy0,int cx1,int cy1,double minPx,double gapPx,int paintR,Work work,boolean[] painted,int[] box){
        int ww=x1-x0,hh=y1-y0;
        boolean full=x0==0&&y0==0&&x1==w&&y1==h;
        // Window buffers come from Work (sized for the full sheet; only the first ww*hh entries are used,
        // and all of them are copied in before use).
        boolean[] sub,subValid;
        work.ensureWindow(ww*hh,!full);
        if(full){sub=b;subValid=valid;}
        else{
            sub=work.sub;subValid=work.subValid;
            for(int y=0;y<hh;y++){System.arraycopy(b,(y+y0)*w+x0,sub,y*ww,ww);System.arraycopy(valid,(y+y0)*w+x0,subValid,y*ww,ww);}
        }
        boolean[] before=work.before;
        System.arraycopy(sub,0,before,0,ww*hh);
        int m=BinaryMorphology.mergePinches(sub,subValid,ww,hh,minPx,gapPx,paintR,work.run,
            cx0-x0,cy0-y0,cx1-x0,cy1-y0,work.pinch);
        if(m==0)return 0;
        box[0]=Integer.MAX_VALUE;box[1]=Integer.MAX_VALUE;box[2]=-1;box[3]=-1;
        for(int y=0;y<hh;y++)for(int x=0;x<ww;x++){
            int i=y*ww+x;
            if(sub[i]&&!before[i]){painted[(y+y0)*w+x+x0]=true;
                box[0]=Math.min(box[0],x+x0);box[1]=Math.min(box[1],y+y0);box[2]=Math.max(box[2],x+x0);box[3]=Math.max(box[3],y+y0);}
        }
        if(box[2]<0){box[0]=cx0;box[1]=cy0;box[2]=cx1-1;box[3]=cy1-1;}
        if(!full)for(int y=0;y<hh;y++)System.arraycopy(sub,y*ww,b,(y+y0)*w+x0,ww);
        return m;
    }
    /** Extensive closing inside a window: never removes vinyl, stays inside valid. */
    private static void closeWindow(boolean[] b,boolean[] valid,int w,int h,int x0,int y0,int x1,int y1,int close,boolean orthogonal){
        int ww=x1-x0,hh=y1-y0;
        boolean[] sub=new boolean[ww*hh],tmp=new boolean[ww*hh],out=new boolean[ww*hh];
        for(int y=0;y<hh;y++)System.arraycopy(b,(y+y0)*w+x0,sub,y*ww,ww);
        BinaryMorphology.apply(sub,tmp,ww,hh,close,orthogonal,true);
        BinaryMorphology.apply(tmp,out,ww,hh,close,orthogonal,false);
        for(int y=0;y<hh;y++)for(int x=0;x<ww;x++){
            int i=y*ww+x,j=(y+y0)*w+x+x0;
            b[j]=(out[i]||sub[i])&&valid[j];
        }
    }
    /** Round 0: extensive closing around every tile's new vinyl only. */
    private static void closeAround(boolean[] b,boolean[] valid,int w,int h,boolean[] painted,int close,boolean orthogonal){
        int tx=(w+TILE-1)/TILE,ty=(h+TILE-1)/TILE;
        int[] lo=new int[tx*ty*2],hi=new int[tx*ty*2];
        java.util.Arrays.fill(lo,Integer.MAX_VALUE);java.util.Arrays.fill(hi,-1);
        for(int i=0;i<painted.length;i++){
            if(!painted[i])continue;
            int x=i%w,y=i/w,t=(y/TILE)*tx+x/TILE;
            lo[2*t]=Math.min(lo[2*t],x);lo[2*t+1]=Math.min(lo[2*t+1],y);
            hi[2*t]=Math.max(hi[2*t],x);hi[2*t+1]=Math.max(hi[2*t+1],y);
        }
        int pad=4*close+1;
        for(int t=0;t<tx*ty;t++){
            if(hi[2*t]<0)continue;
            closeWindow(b,valid,w,h,Math.max(0,lo[2*t]-pad),Math.max(0,lo[2*t+1]-pad),
                Math.min(w,hi[2*t]+1+pad),Math.min(h,hi[2*t+1]+1+pad),close,orthogonal);
        }
    }
    private static void markDirty(boolean[] painted,int w,int h,int tx,int ty,boolean[] dirty){
        for(int i=0;i<painted.length;i++){
            if(!painted[i])continue;
            int x=i%w,y=i/w,t0x=x/TILE,t0y=y/TILE;
            for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
                int X=t0x+dx,Y=t0y+dy;
                if(X>=0&&Y>=0&&X<tx&&Y<ty)dirty[Y*tx+X]=true;
            }
        }
    }
}
