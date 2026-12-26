package com.halftonestudio;

/**
 * M7: exact, linear-time binary morphology with the same semantics as the original
 * brute-force kernel loop in OrganicFlowPortraitEngine (kept as {@link #bruteForce} for tests).
 *
 * Kernel: all integer offsets with x*x+y*y &lt;= r*r (disk) or |x|,|y| &lt;= r (orthogonal).
 * Pixels outside the image are background: dilation ignores them; erosion fails on them.
 * <ul>
 * <li>Disk: dilation(p) == (squared Euclidean distance from p to the nearest set pixel) &lt;= r^2;
 *   erosion(p) == (squared distance to the nearest unset-or-outside pixel) &gt; r^2. Distances
 *   come from an exact integer two-pass lower-envelope transform (Felzenszwalb-Huttenlocher).</li>
 * <li>Orthogonal: the square is separable, so a sliding-window count along rows then columns.</li>
 * </ul>
 * Cost O(w*h) instead of O(w*h*kernel); the Camouflage/Organic Flow mask conditioning used
 * 4 passes of up to ~300-tap kernels per colour sheet. Pure Java.
 */
final class BinaryMorphology {
    private BinaryMorphology(){}

    static void apply(boolean[] in,boolean[] out,int w,int h,int r,boolean orthogonal,boolean dilation){
        if(r<=0){System.arraycopy(in,0,out,0,w*h);return;}
        if(orthogonal)square(in,out,w,h,r,dilation);else disk(in,out,w,h,r,dilation);
    }

    // ------------------------------------------------------------ orthogonal (separable)
    private static void square(boolean[] in,boolean[] out,int w,int h,int r,boolean dilation){
        int win=2*r+1;
        int[] rows=new int[w*h];
        for(int y=0;y<h;y++){
            if((y&31)==0)StyleKit.checkCancelled();
            int base=y*w,count=0;
            for(int x=0;x<=Math.min(r,w-1);x++)if(in[base+x])count++;
            for(int x=0;x<w;x++){
                rows[base+x]=count;
                int add=x+r+1,rem=x-r;
                if(add<w&&in[base+add])count++;
                if(rem>=0&&in[base+rem])count--;
            }
        }
        // rows[p] = set pixels in the horizontal window; full row window == win (out of range counts 0)
        for(int x=0;x<w;x++){
            if((x&31)==0)StyleKit.checkCancelled();
            int count=0,full=0;
            for(int y=0;y<=Math.min(r,h-1);y++){int v=rows[y*w+x];count+=v;if(v==win)full++;}
            for(int y=0;y<h;y++){
                out[y*w+x]=dilation?count>0:full==win;
                int add=y+r+1,rem=y-r;
                if(add<h){int v=rows[add*w+x];count+=v;if(v==win)full++;}
                if(rem>=0){int v=rows[rem*w+x];count-=v;if(v==win)full--;}
            }
        }
    }

    // ------------------------------------------------------------ small disk (590)
    static final int SMALL_RADIUS=6;
    /** Tests only: compare against the distance-transform path. */
    static volatile boolean forceDistanceTransform=false;
    /** Same result as the exact distance transform, bit for bit, for the 1..6 cell radii of cut conditioning:
     *  a cell is covered when some row dy holds a source cell within floor(sqrt(r^2-dy^2)) columns. */
    private static void smallDisk(boolean[] in,boolean[] out,int w,int h,int r,boolean dilation){
        final byte[] near=new byte[w*h];final int cap=r+1;
        ParallelGeometry.forRange(h,2L*w,(from,to)->{for(int y=from;y<to;y++){
            if((y&31)==0)StyleKit.checkCancelled();
            // Dilation looks for set cells; erosion for unset ones, and everything outside the grid is unset.
            int b=y*w,d=dilation?cap:0;
            for(int x=0;x<w;x++){d=in[b+x]==dilation?0:Math.min(cap,d+1);near[b+x]=(byte)d;}
            d=dilation?cap:0;
            for(int x=w-1;x>=0;x--){d=in[b+x]==dilation?0:Math.min(cap,d+1);if(d<near[b+x])near[b+x]=(byte)d;}
        }});
        final int[] reach=new int[2*r+1];for(int dy=-r;dy<=r;dy++)reach[dy+r]=(int)Math.floor(Math.sqrt(r*r-dy*dy));
        ParallelGeometry.forRange(h,(2L*r+1)*w,(from,to)->{
            for(int y=from;y<to;y++){
                if((y&31)==0)StyleKit.checkCancelled();
                int b=y*w;
                if(!dilation&&(y<r||y>=h-r)){java.util.Arrays.fill(out,b,b+w,false);continue;}
                java.util.Arrays.fill(out,b,b+w,!dilation);
                for(int dy=Math.max(-r,-y);dy<=Math.min(r,h-1-y);dy++){int s=(y+dy)*w,k=reach[dy+r];for(int x=0;x<w;x++)if(near[s+x]<=k)out[b+x]=dilation;}
            }
        });
    }

    // ------------------------------------------------------------ disk (exact EDT)
    private static void disk(boolean[] in,boolean[] out,int w,int h,int r,boolean dilation){
        if(r<=SMALL_RADIUS&&!forceDistanceTransform){smallDisk(in,out,w,h,r,dilation);return;}
        long r2=(long)r*r;
        if(dilation){
            int[] d=edt(w,h,i->in[i]);
            for(int i=0;i<w*h;i++)out[i]=d[i]<=r2;
        }else{
            // Pad by r so outside pixels are features of the background set.
            int pw=w+2*r,ph=h+2*r;
            int[] d=edt(pw,ph,i->{int x=i%pw-r,y=i/pw-r;return x<0||y<0||x>=w||y>=h||!in[y*w+x];});
            for(int y=0;y<h;y++){int row=(y+r)*pw+r,o=y*w;for(int x=0;x<w;x++)out[o+x]=d[row+x]>r2;}
        }
    }
    interface Feature{boolean at(int i);}
    /** Exact squared distance to the nearest feature pixel. "No feature" uses w+h+1, which is
     * larger than any in-image distance, so every intermediate stays exact in a double. */
    private static int[] edt(int w,int h,Feature feature){
        final int INF=w+h+1;
        int[] g=new int[w*h];
        // Column pass: 1D distance (squared later) to the nearest feature in the column.
        for(int x=0;x<w;x++){
            if((x&31)==0)StyleKit.checkCancelled();
            int last=-1;
            for(int y=0;y<h;y++){int i=y*w+x;if(feature.at(i))last=y;g[i]=last<0?INF:Math.min(INF,y-last);}
            last=-1;
            for(int y=h-1;y>=0;y--){int i=y*w+x;if(g[i]==0)last=y;if(last>=0)g[i]=Math.min(g[i],last-y);}
        }
        // Row pass: lower envelope of parabolas f(q)+(x-q)^2 with f(q)=g^2.
        int[] out=new int[w*h];
        long[] f=new long[w];int[] v=new int[w];double[] z=new double[w+1];
        for(int y=0;y<h;y++){
            if((y&31)==0)StyleKit.checkCancelled();
            int base=y*w;
            for(int x=0;x<w;x++){long t=g[base+x];f[x]=t*t;}
            int k=0;v[0]=0;z[0]=Double.NEGATIVE_INFINITY;z[1]=Double.POSITIVE_INFINITY;
            for(int q=1;q<w;q++){
                double s=((f[q]+(long)q*q)-(f[v[k]]+(long)v[k]*v[k]))/(2.0*(q-v[k]));
                while(s<=z[k]){k--;s=((f[q]+(long)q*q)-(f[v[k]]+(long)v[k]*v[k]))/(2.0*(q-v[k]));}
                k++;v[k]=q;z[k]=s;z[k+1]=Double.POSITIVE_INFINITY;
            }
            k=0;
            for(int q=0;q<w;q++){
                while(z[k+1]<q)k++;
                long dq=q-v[k],val=f[v[k]]+dq*dq;
                out[base+q]=(int)Math.min(Integer.MAX_VALUE,val);
            }
        }
        return out;
    }

    /**
     * M10: resolves pinches that opening and closing cannot remove. Where two disks are tangent
     * inside the vinyl (or inside the waste) the junction stays a fraction of a pixel wide: opening
     * keeps a zero-width vinyl neck, closing keeps a zero-width weed sliver, typically on a
     * DIAGONAL chord that a pixel-centre distance field does not see.
     *
     * A pixel is a pinch when some chord through it (horizontal, vertical or either diagonal)
     * crosses fewer same-side pixels than the physical limit, ends on the other side at both ends,
     * and the perpendicular line continues on the same side in both directions. The last condition
     * separates necks and slivers from convex corners, dead-end tips and straight walls, which the
     * export inspector does not flag either. Limits are in pixels; traced boundaries lie on pixel
     * mid-lines, so a chord of n pixels with step s is n*s wide.
     *
     * Each pinch is merged deliberately: a vinyl disk of radius {@code paintR} is painted there
     * (inside {@code valid}), joining the two pieces with a bridge at least the minimum width
     * instead of leaving an uncuttable neck or an unweedable sliver. Only adds vinyl; deterministic;
     * O(w*h). Returns the number of pinch pixels painted.
     */
    static int mergePinches(boolean[] mask,boolean[] valid,int w,int h,double minPx,double gapPx,int paintR){
        return mergePinches(mask,valid,w,h,minPx,gapPx,paintR,null,0,0,w,h);
    }
    /** @param scratch optional reusable buffer of at least w*h bytes; only pinches inside the core
     *  rectangle [cx0,cx1)x[cy0,cy1) are painted (chords are still measured over the whole image). */
    static int mergePinches(boolean[] mask,boolean[] valid,int w,int h,double minPx,double gapPx,int paintR,byte[] scratch,
                            int cx0,int cy0,int cx1,int cy1){
        return mergePinches(mask,valid,w,h,minPx,gapPx,paintR,scratch,cx0,cy0,cx1,cy1,null);
    }
    /**
     * Reusable per-thread buffers for {@link #mergePinches}. A full-sheet pass otherwise allocates
     * ~26 bytes per pixel (about 20 MB for an 880 x 880 sheet) and the conditioner runs several
     * passes per sheet; on a 192 MB device heap that churn was a large share of the render time.
     * Every buffer is fully rewritten (or cleared) before it is read, so results are identical.
     * The labelling queue is dead once {@link #labels} returns and is reused as the column-distance
     * buffer of the feature transform, so the retained set (18 bytes per pixel) is no larger than the
     * peak of one pass with fresh allocations.
     */
    static final class Scratch {
        private boolean[] paint;private byte[] sd;private int[] lab,queue,row,near;
        private long[] f;private int[] v;private double[] z;
        void ensure(int w,int h){
            int n=w*h;
            if(paint==null||paint.length<n){paint=new boolean[n];sd=new byte[n];lab=new int[n];queue=new int[n];row=new int[n];near=new int[n];}
            if(f==null||f.length<w){f=new long[w];v=new int[w];z=new double[w+1];}
        }
    }
    /** @param buffers optional reusable buffers (not shared between threads); null allocates. */
    static int mergePinches(boolean[] mask,boolean[] valid,int w,int h,double minPx,double gapPx,int paintR,byte[] scratch,
                            int cx0,int cy0,int cx1,int cy1,Scratch buffers){
        final int n=w*h;
        Scratch sb=buffers!=null?buffers:new Scratch();
        sb.ensure(w,h);
        byte[] run=scratch!=null&&scratch.length>=n?scratch:new byte[n];
        // flag bit per pixel, packed into the high bit of a second pass over 'run' is fragile;
        // a separate boolean array keeps the code obvious (1 byte per pixel).
        boolean[] paint=sb.paint;
        java.util.Arrays.fill(paint,0,n,false);
        // side: 1 vinyl, 0 waste, -1 outside the artwork (neither side).
        byte[] sd=sb.sd;
        for(int i=0;i<n;i++)sd[i]=(byte)(mask[i]?1:valid!=null&&!valid[i]?-1:0);
        final int[] UX={1,0,1,1},UY={0,1,1,-1};
        final double[] STEP={1,1,Math.sqrt(2),Math.sqrt(2)};
        final double maxLimit=Math.max(minPx,gapPx);
        for(int k=0;k<4;k++){
            StyleKit.checkCancelled();
            final int ux=UX[k],uy=UY[k],vx=-uy,vy=ux;
            final double step=STEP[k];
            if(step>=maxLimit)continue; // no single-pixel chord can be thin in this direction
            final int vinylMax=(int)Math.ceil(minPx/step)-1,wasteMax=(int)Math.ceil(gapPx/step)-1; // longest thin run
            // run[p] != 0: p lies on a closed same-side run along u that is thinner than the limit.
            java.util.Arrays.fill(run,0,n,(byte)0);
            // Line starts: pixels whose predecessor along u lies outside the image.
            final int starts=ux==0?w:uy==0?h:h+w-1;
            for(int st=0;st<starts;st++){
                int sx,sy;
                if(ux==0){sx=st;sy=0;}                       // vertical: top row
                else if(st<h){sx=0;sy=st;}                   // left column
                else{sx=st-h+1;sy=uy>0?0:h-1;}               // top row (down-right) or bottom row (up-right)
                int x=sx,y=sy;
                // prev: side of the pixel before the current run (-2: outside the image)
                int prev=-2;
                while(x>=0&&y>=0&&x<w&&y<h){
                    int i=y*w+x,c=sd[i];
                    if(c<0){prev=-1;x+=ux;y+=uy;continue;}
                    int len=0,ex=x,ey=y;
                    while(ex>=0&&ey>=0&&ex<w&&ey<h&&sd[ey*w+ex]==c){len++;ex+=ux;ey+=uy;}
                    int next=ex>=0&&ey>=0&&ex<w&&ey<h?sd[ey*w+ex]:-2;
                    boolean ink=c==1;
                    // Closed: vinyl ends on waste, outside the artwork or the image; waste ends on vinyl.
                    boolean closed=ink?(prev!=1&&next!=1):(prev==1&&next==1);
                    if(closed&&len<=(ink?vinylMax:wasteMax)){
                        for(int t=0,xx=x,yy=y;t<len;t++,xx+=ux,yy+=uy)run[yy*w+xx]=1;
                    }
                    prev=c;x=ex;y=ey;
                }
            }
            for(int y=Math.max(1,cy0);y<Math.min(h-1,cy1);y++)for(int x=Math.max(1,cx0);x<Math.min(w-1,cx1);x++){
                int i=y*w+x;
                if(run[i]==0||paint[i])continue;
                int c=sd[i];
                // Perpendicular continuation on the same side, both ways.
                if(sd[i+vy*w+vx]==c&&sd[i-vy*w-vx]==c)paint[i]=true;
            }
        }
        // Corner-only contacts: a 2x2 checkerboard block. Two vinyl pixels that share only a corner trace
        // as a zero-width junction (and the two waste pixels as a zero-width sliver), yet at coarse grids
        // (11 in: 0.32 mm per pixel) no single-pixel chord is below the minimum, so the chord test cannot
        // see it. Merge deliberately: both waste pixels of the block become vinyl.
        for(int y=Math.max(0,cy0);y<Math.min(h-1,cy1);y++)for(int x=Math.max(0,cx0);x<Math.min(w-1,cx1);x++){
            int i=y*w+x;
            int a=sd[i],b=sd[i+1],c=sd[i+w],d=sd[i+w+1];
            if(a<0||b<0||c<0||d<0)continue;
            if(a==d&&b==c&&a!=b){
                if(a==0){paint[i]=true;paint[i+w+1]=true;}else{paint[i+1]=true;paint[i+w]=true;}
            }
        }
        // Gaps between two DIFFERENT pieces that no pixel chord crosses (convex corners offset by a knight's
        // move, curved ends facing each other): skeleton by influence zones. Every waste pixel gets its
        // nearest vinyl pixel (exact feature transform); where two neighbouring waste pixels are closest to
        // different pieces, the pieces' nearest pixels are the narrowest point between them. Their traced
        // clearance is the centre distance minus one pixel; below the weed gap both pixels are merged.
        int[] comp=labels(sd,w,h,sb.lab,sb.queue);
        int[] near=nearestFeature(w,h,i->sd[i]==1,sb.queue,sb.row,sb.near,sb.f,sb.v,sb.z); // queue is dead after labels()
        final double gapLimit=gapPx+1;
        for(int y=Math.max(0,cy0);y<Math.min(h-1,cy1);y++)for(int x=Math.max(0,cx0);x<Math.min(w-1,cx1);x++){
            int i=y*w+x;if(sd[i]!=0||near[i]<0)continue;
            for(int k=0;k<4;k++){
                int j=k==0?i+1:k==1?i+w:k==2?i+w+1:(x>0?i+w-1:-1);
                if(j<0||sd[j]!=0||near[j]<0)continue;
                int qa=near[i],qb=near[j];
                if(comp[qa]==comp[qb])continue;
                double dx=qa%w-qb%w,dy=qa/w-qb/w;
                if(Math.sqrt(dx*dx+dy*dy)<gapLimit){paint[i]=true;paint[j]=true;}
            }
        }
        int painted=0;
        long r2=(long)paintR*paintR;
        for(int i=0;i<n;i++){
            if(!paint[i])continue;
            painted++;
            int cx=i%w,cy=i/w;
            for(int yy=Math.max(0,cy-paintR);yy<=Math.min(h-1,cy+paintR);yy++)
                for(int xx=Math.max(0,cx-paintR);xx<=Math.min(w-1,cx+paintR);xx++){
                    long ddx=xx-cx,ddy=yy-cy;
                    int j=yy*w+xx;
                    if(ddx*ddx+ddy*ddy<=r2&&(valid==null||valid[j]))mask[j]=true;
                }
        }
        return painted;
    }
    /** 8-connected labels of the vinyl pixels (side 1); -1 elsewhere. */
    private static int[] labels(byte[] sd,int w,int h,int[] lab,int[] q){
        int n=w*h;java.util.Arrays.fill(lab,0,n,-1);int next=0;
        for(int s=0;s<n;s++){
            if(sd[s]!=1||lab[s]>=0)continue;
            int head=0,tail=0;q[tail++]=s;lab[s]=next;
            while(head<tail){int c=q[head++],cx=c%w,cy=c/w;
                for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){int xx=cx+dx,yy=cy+dy;
                    if(xx<0||yy<0||xx>=w||yy>=h)continue;int j=yy*w+xx;
                    if(sd[j]==1&&lab[j]<0){lab[j]=next;q[tail++]=j;}}}
            next++;
        }
        return lab;
    }
    /** Index of the nearest feature pixel (exact Euclidean, Felzenszwalb-Huttenlocher with argmin); -1 if none. */
    static int[] nearestFeature(int w,int h,Feature feature){
        int n=w*h;
        return nearestFeature(w,h,feature,new int[n],new int[n],new int[n],new long[w],new int[w],new double[w+1]);
    }
    /** Buffer-reusing variant: g, row, out hold at least w*h entries, f and v w, z w+1. Only the
     *  first w*h entries of {@code out} are meaningful (it may be longer when reused). */
    private static int[] nearestFeature(int w,int h,Feature feature,int[] g,int[] row,int[] out,long[] f,int[] v,double[] z){
        final int INF=w+h+1;
        for(int x=0;x<w;x++){
            if((x&31)==0)StyleKit.checkCancelled();
            int last=-1;
            for(int y=0;y<h;y++){int i=y*w+x;if(feature.at(i))last=y;g[i]=last<0?INF:y-last;row[i]=last;}
            last=-1;
            for(int y=h-1;y>=0;y--){int i=y*w+x;if(g[i]==0)last=y;if(last>=0&&last-y<g[i]){g[i]=last-y;row[i]=last;}}
        }
        for(int y=0;y<h;y++){
            if((y&31)==0)StyleKit.checkCancelled();
            int base=y*w;
            for(int x=0;x<w;x++){long t=g[base+x];f[x]=t>=INF?Long.MAX_VALUE/4:t*t;}
            int k=0;v[0]=0;z[0]=Double.NEGATIVE_INFINITY;z[1]=Double.POSITIVE_INFINITY;
            for(int q=1;q<w;q++){
                double s=((f[q]+(long)q*q)-(f[v[k]]+(long)v[k]*v[k]))/(2.0*(q-v[k]));
                while(k>0&&s<=z[k]){k--;s=((f[q]+(long)q*q)-(f[v[k]]+(long)v[k]*v[k]))/(2.0*(q-v[k]));}
                if(s<=z[k]){v[k]=q;z[k+1]=Double.POSITIVE_INFINITY;continue;}
                k++;v[k]=q;z[k]=s;z[k+1]=Double.POSITIVE_INFINITY;
            }
            k=0;
            for(int q=0;q<w;q++){
                while(z[k+1]<q)k++;
                int col=v[k];int r=row[base+col];
                out[base+q]=g[base+col]>=INF||r<0?-1:r*w+col;
            }
        }
        return out;
    }
    /** 1 vinyl, 0 waste, -1 outside the artwork (neither side). */
    private static int side(boolean[] mask,boolean[] valid,int i){
        if(mask[i])return 1;
        return valid!=null&&!valid[i]?-1:0;
    }
    /** Same side as {@code ink}. Outside the image or the artwork counts as waste for vinyl and
     *  as neither side for waste (an artwork edge is not a weed gap). */
    private static boolean same(boolean[] mask,boolean[] valid,int w,int h,int x,int y,boolean ink){
        if(x<0||y<0||x>=w||y>=h)return false;
        int j=y*w+x;
        if(!ink&&valid!=null&&!valid[j])return false;
        return mask[j]==ink;
    }
    private static boolean other(boolean[] mask,boolean[] valid,int w,int h,int x,int y,boolean ink){
        if(x<0||y<0||x>=w||y>=h)return ink;
        int j=y*w+x;
        if(valid!=null&&!valid[j])return ink;
        return mask[j]!=ink;
    }

    /** The original O(w*h*kernel) loop (reference for equivalence tests). */
    static void bruteForce(boolean[] input,boolean[] output,int w,int h,int radius,boolean orthogonal,boolean dilation){
        int count=0;
        for(int y=-radius;y<=radius;y++)for(int x=-radius;x<=radius;x++)if(orthogonal||x*x+y*y<=radius*radius)count++;
        int[] dx=new int[count],dy=new int[count];int n=0;
        for(int y=-radius;y<=radius;y++)for(int x=-radius;x<=radius;x++)if(orthogonal||x*x+y*y<=radius*radius){dx[n]=x;dy[n]=y;n++;}
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){
            boolean value=!dilation;
            for(int k=0;k<dx.length;k++){
                int xx=x+dx[k],yy=y+dy[k];
                boolean inside=xx>=0&&xx<w&&yy>=0&&yy<h&&input[yy*w+xx];
                if(dilation&&inside){value=true;break;}
                if(!dilation&&!inside){value=false;break;}
            }
            output[y*w+x]=value;
        }
    }
}
