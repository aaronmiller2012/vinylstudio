package com.halftonestudio;

import java.util.*;

/**
 * Stained glass: edge-aware Voronoi pieces, each filled with one glass colour, separated by lead came.
 * Lead is produced as a CUT-OUT frame (rectangle with every glass piece punched out) so the glass
 * vinyl sits inside it, or as a solid UNDERLAY the glass pieces are laid over.
 */
public final class StainedGlassEngine {
    private StainedGlassEngine() {}

    public enum LeadMode { CUTOUT, UNDERLAY, NONE }

    public static final class Options {
        public float widthMm = 152.4f;
        public int glassColors = 7;           // 2..14
        public int[] palette = null;          // optional fixed glass vinyl colours
        public float minSpacingMm = 4f;
        /** Legacy compatibility: reserved; maximum spacing is not an active control. */
        @Deprecated public float maxSpacingMm = 14f;
        public float edgeBias = 0.8f;
        public int maxPieces = 1200;
        /** 588: Pane detail 0..1 along the image-aware hierarchy range; maxPieces is the hard cap. */
        public float detail = 1f;
        /** Legacy compatibility: fixed SLIC passes; not a user-selectable iteration count. */
        @Deprecated public int relaxIterations = 1;
        public float leadMm = 1.4f;           // width of the came between pieces
        /** Legacy compatibility: no independently generated outer frame. */
        @Deprecated public float frameMm = 3.0f;
        public LeadMode leadMode = LeadMode.CUTOUT;
        public int leadArgb = 0xff1d1d22;
        public float saturationBoost = 0.25f; // glass looks richer than the photo
        public float minPieceAreaMm2 = 3f;
        /** 588: narrowest glass a pane may keep (cut minimum); thinner tails and necks become lead. */
        public float minNeckMm = .30f;
        /** 588: narrowest weeded gap between pieces of one pane (export weed gap). */
        public float minGapMm = .50f;
        public float gamma = 1f, contrast = 1f;
        public long seed = 7;
        /** 592: glazier layout (GlassGlazing): rounded, divided panes, quarries and a border. */
        public boolean glazed = false;
        public int paperArgb = 0xffffffff;
        public boolean[] allowed = null;
        public Options copy() { Options o = new Options(); o.widthMm = widthMm; o.glassColors = glassColors; o.palette = palette; o.minSpacingMm = minSpacingMm; o.maxSpacingMm = maxSpacingMm; o.edgeBias = edgeBias; o.maxPieces = maxPieces; o.detail = detail; o.relaxIterations = relaxIterations; o.leadMm = leadMm; o.frameMm = frameMm; o.leadMode = leadMode; o.leadArgb = leadArgb; o.saturationBoost = saturationBoost; o.minPieceAreaMm2 = minPieceAreaMm2; o.minNeckMm = minNeckMm; o.minGapMm = minGapMm; o.gamma = gamma; o.contrast = contrast; o.seed = seed; o.paperArgb = paperArgb; o.allowed = allowed; o.glazed = glazed; return o; }
        void validate() {
            if (glassColors < 2 || glassColors > 14) throw new IllegalArgumentException("glassColors must be 2..14");
            if (minSpacingMm < 1.5f || maxSpacingMm < minSpacingMm) throw new IllegalArgumentException("Invalid spacing");
            if (leadMm < 0.3f || leadMm > 6) throw new IllegalArgumentException("leadMm must be 0.3..6");
            if (frameMm < 0 || frameMm > 20) throw new IllegalArgumentException("frameMm must be 0..20");
            if (relaxIterations < 0 || relaxIterations > 3) throw new IllegalArgumentException("relaxIterations must be 0..3");
            if (maxPieces < 8 || maxPieces > 4000) throw new IllegalArgumentException("maxPieces must be 8..4000");
            if (!(detail >= 0f && detail <= 1f)) throw new IllegalArgumentException("detail must be 0..1");
            if (!(minNeckMm >= 0f && minNeckMm <= 3f)) throw new IllegalArgumentException("minNeckMm must be 0..3");
        }
    }

    static boolean allValid(StyleKit.Source src,int x,int y,int w,int h){
        int x0=(int)Math.floor(x*(double)src.w/w),x1=Math.max(x0,(int)Math.ceil((x+1)*(double)src.w/w)-1);
        int y0=(int)Math.floor(y*(double)src.h/h),y1=Math.max(y0,(int)Math.ceil((y+1)*(double)src.h/h)-1);
        x1=Math.min(src.w-1,x1);y1=Math.min(src.h-1,y1);
        for(int yy=y0;yy<=y1;yy++)for(int xx=x0;xx<=x1;xx++)if(!src.valid[yy*src.w+xx])return false;
        return true;
    }
    /** Working resolution is independent of camera resolution; cap memory and keep a
     * predictable number of physical panes on phone hardware. Coordinates in this
     * working bitmap map linearly to the original source's physical artboard. */
    static final class Pixels {
        final int w,h; final float px, yScale;
        final boolean[] valid;
        final int[] rgb;
        final float[] l,a,b, edge;
        int validCount;
        Pixels(StyleKit.Source src) {this(src,Math.min(320f,Math.max(src.w,src.h)));}
        Pixels(StyleKit.Source src,float longSide) {
            float factor=Math.max(src.w,src.h)/longSide;
            w=Math.max(2,Math.round(src.w/factor));h=Math.max(2,Math.round(src.h/factor));
            px=src.widthMm/w; yScale=src.heightMm/(h*px);
            int n=w*h;valid=new boolean[n];rgb=new int[n];
            l=new float[n];a=new float[n];b=new float[n];edge=new float[n];
            for(int y=0;y<h;y++){if(((y)&63)==0)CancellationCheckpoint.check();
                if((y&31)==0)StyleKit.checkCancelled();
                for(int x=0;x<w;x++){if(((x)&63)==0)CancellationCheckpoint.check();
                    int sx=Math.min(src.w-1,(int)((x+.5)*src.w/w));
                    int sy=Math.min(src.h-1,(int)((y+.5)*src.h/h));
                    int si=sy*src.w+sx,i=y*w+x;
                    // 588: a cell is usable only if every photo pixel it covers is allowed, so panes (inset
                    // from unusable cells) never reach an excluded pixel and are never re-traced on the
                    // photo grid by the mask clip (which left sub-gap slivers on transparent PNGs).
                    valid[i]=allValid(src,x,y,w,h);if(valid[i])validCount++;
                    rgb[i]=src.argb[si];float[] lab=StyleKit.toLab(rgb[i]);
                    l[i]=lab[0];a[i]=lab[1];b[i]=lab[2];
                }
            }
            // A low-cost, multi-channel edge estimate steers site positioning.
            // This is photo evidence, not a facial landmark classifier.
            for(int y=1;y<h-1;y++)for(int x=1;x<w-1;x++){if(((x)&63)==0)CancellationCheckpoint.check();
                int i=y*w+x;if(!valid[i])continue;
                int j=i+1,k=i-1,m=i+w,z=i-w;
                float e=0;
                if(valid[j]&&valid[k])e=Math.max(e,(float)Math.sqrt(colorD(j,k)));
                if(valid[m]&&valid[z])e=Math.max(e,(float)Math.sqrt(colorD(m,z)));
                edge[i]=Math.min(1f,e/65f);
            }
        }
        float colorD(int i,int j){float dl=l[i]-l[j],da=a[i]-a[j],db=b[i]-b[j];return dl*dl+da*da+db*db;}
    }

    static final class Seed {
        float x,y,L,A,B;
        Seed(float x,float y,Pixels p){this.x=x;this.y=y;int i=StyleKit.clampI((int)y,0,p.h-1)*p.w+StyleKit.clampI((int)x,0,p.w-1);
            L=p.l[i];A=p.a[i];B=p.b[i];}
    }

    /** Bounded feature-aware seed placement: regular baseline sites for smooth
     * areas, small shifts toward photographic edges for eyes / mouth / contours.
     * SLIC's Lab distance (not the seed alone) ultimately determines boundaries. */
    static ArrayList<Seed> refineSites(Pixels p,Options o){return refineSites(p,o,o.maxPieces);}
    /** 586: {@code budget} is the seed budget (at most maxPieces); a retry lowers it when the lead
     * inset splits enough regions that the physical pane count exceeds maxPieces. */
    static ArrayList<Seed> refineSites(Pixels p,Options o,int budget){
        budget=Math.max(8,Math.min(o.maxPieces,budget));
        int target=Math.max(8,Math.min(budget,p.validCount));
        float step=(float)Math.sqrt(p.validCount/(double)target);
        // Physical minimum spacing prevents thousands of impossible glass pieces.
        step=Math.max(step,Math.max(2f,o.minSpacingMm/p.px*.73f));
        ArrayList<Seed> seeds=new ArrayList<>();
        // Deterministic spatial jitter avoids the checkerboard appearance of a
        // fixed seed lattice without sacrificing minimum physical spacing.
        Random jitter=new Random(o.seed);
        for(float y=step*.5f;y<p.h;y+=step){CancellationCheckpoint.check();
            if(((int)y&15)==0)StyleKit.checkCancelled();
            for(float x=step*.5f;x<p.w;x+=step){CancellationCheckpoint.check();
                float px=StyleKit.clampF(x+(jitter.nextFloat()-.5f)*step*.60f,0,p.w-1);
                float py=StyleKit.clampF(y+(jitter.nextFloat()-.5f)*step*.60f,0,p.h-1);
                int bx=-1,by=-1;float best=-Float.MAX_VALUE;
                int rad=Math.max(1,Math.round(step*.47f));
                for(int yy=Math.max(0,(int)y-rad);yy<=Math.min(p.h-1,(int)y+rad);yy++)
                    for(int xx=Math.max(0,(int)x-rad);xx<=Math.min(p.w-1,(int)x+rad);xx++){if(((xx)&63)==0)CancellationCheckpoint.check();
                        int i=yy*p.w+xx;if(!p.valid[i])continue;
                        float d2=(xx-px)*(xx-px)+(yy-py)*(yy-py);
                        float score=p.edge[i]*Math.max(.1f,o.edgeBias)*Math.min(2f,step*.18f)-d2/(step*step);
                        if(score>best){best=score;bx=xx;by=yy;}
                    }
                if(bx>=0)seeds.add(new Seed(bx+.5f,by+.5f,p));
            }
        }
        if(seeds.size()<3)throw new IllegalArgumentException("Too few panes in the Snip; increase image size");
        // Keep edge-aware work bounded even for tiny spacing values.
        if(seeds.size()>budget){
            ArrayList<Seed> sampled=new ArrayList<>();
            for(int k=0;k<budget;k++)sampled.add(seeds.get((int)((k+.5)*seeds.size()/budget)));
            return sampled;
        }
        return seeds;
    }

    /** Local five-dimensional Lab+XY clustering. Uses an explicit mask and a
     * bounded search footprint, rather than assigning an unbounded full photo
     * to every center. Returns per-working-pixel region IDs. */
    static int[] segment(Pixels p,ArrayList<Seed> seeds){
        int n=p.w*p.h;int[] owner=new int[n];float[] d2=new float[n];
        float step=(float)Math.sqrt(p.validCount/(double)seeds.size());
        float spatial=9f*9f/Math.max(1f,step*step);
        for(int iteration=0;iteration<6;iteration++){if(((iteration)&63)==0)CancellationCheckpoint.check();
            Arrays.fill(owner,-1);Arrays.fill(d2,Float.POSITIVE_INFINITY);
            for(int j=0;j<seeds.size();j++){if(((j)&63)==0)CancellationCheckpoint.check();
                if((j&31)==0)StyleKit.checkCancelled();
                Seed s=seeds.get(j);
                int reach=Math.max(3,(int)Math.ceil(2.6f*step));
                int x0=Math.max(0,(int)s.x-reach),x1=Math.min(p.w-1,(int)s.x+reach);
                int y0=Math.max(0,(int)s.y-reach),y1=Math.min(p.h-1,(int)s.y+reach);
                for(int y=y0;y<=y1;y++)for(int x=x0;x<=x1;x++){if(((x)&63)==0)CancellationCheckpoint.check();
                    int i=y*p.w+x;if(!p.valid[i])continue;
                    float dl=p.l[i]-s.L,da=p.a[i]-s.A,db=p.b[i]-s.B;
                    float dx=x+.5f-s.x,dy=y+.5f-s.y;
                    float dist=dl*dl+da*da+db*db+spatial*(dx*dx+dy*dy);
                    if(dist<d2[i]){d2[i]=dist;owner[i]=j;}
                }
            }
            // A seed at a narrow Snip extremity may leave an otherwise valid
            // pixel just outside all windows: attach it to its nearest seed.
            for(int i=0;i<n;i++)if(p.valid[i]&&owner[i]<0){
                int x=i%p.w,y=i/p.w;int best=0;float dd=Float.MAX_VALUE;
                for(int j=0;j<seeds.size();j++){if(((j)&63)==0)CancellationCheckpoint.check();
                    Seed s=seeds.get(j);float dx=s.x-x,dy=s.y-y;float d=dx*dx+dy*dy;
                    if(d<dd){dd=d;best=j;}
                }owner[i]=best;
            }
            int k=seeds.size();double[] sx=new double[k],sy=new double[k],sl=new double[k],sa=new double[k],sb=new double[k];int[] c=new int[k];
            for(int i=0;i<n;i++)if(owner[i]>=0){int j=owner[i];c[j]++;sx[j]+=i%p.w+.5;sy[j]+=i/p.w+.5;sl[j]+=p.l[i];sa[j]+=p.a[i];sb[j]+=p.b[i];}
            for(int j=0;j<k;j++)if(c[j]>0){Seed s=seeds.get(j);s.x=(float)(sx[j]/c[j]);s.y=(float)(sy[j]/c[j]);s.L=(float)(sl[j]/c[j]);s.A=(float)(sa[j]/c[j]);s.B=(float)(sb[j]/c[j]);}
        }
        return owner;
    }

    /** Remove an actual physical half-lead clearance on both sides of every
     * border. Regions remain non-overlapping even when two panes use the same
     * vinyl HEX; no duplicative nested paths within a color sheet. */
    static boolean[] insetMask(Pixels p,int[] owners,float leadMm){
        int n=owners.length;boolean[] keep=new boolean[n];
        float radius=Math.max(.35f,leadMm*.5f)/p.px;
        int r=Math.max(1,(int)Math.ceil(radius));
        for(int y=0;y<p.h;y++){if(((y)&63)==0)CancellationCheckpoint.check();
            if((y&31)==0)StyleKit.checkCancelled();
            for(int x=0;x<p.w;x++){if(((x)&63)==0)CancellationCheckpoint.check();
                int i=y*p.w+x,label=owners[i];if(label<0)continue;
                boolean good=true;
                loop:for(int dy=-r;dy<=r;dy++)for(int dx=-r;dx<=r;dx++){if(((dx)&63)==0)CancellationCheckpoint.check();
                    // Pixel-center approximation of a circular erosion kernel.
                    if(dx*dx+dy*dy>(radius+.24f)*(radius+.24f))continue;
                    int xx=x+dx,yy=y+dy;
                    if(xx<0||yy<0||xx>=p.w||yy>=p.h||owners[yy*p.w+xx]!=label){good=false;break loop;}
                }
                keep[i]=good;
            }
        }
        return keep;
    }

    /** Ensure every label has one contiguous dominant core. All disconnected
     * fragments are reassigned by multi-source flood expansion from those
     * cores; the expansion is connected to the core that claimed it. This is
     * essential for high-frequency photos where independent SLIC Lab matches
     * otherwise produce hundreds of isolated cut islands per seed. */
    static int[] connectedOwners(Pixels p,int[] owners){return connectedOwners(p,owners,Integer.MAX_VALUE);}
    /** Each label keeps its largest 4-connected component. A detached component of at least
     * {@code keepCells} cells becomes a region of its own (it can carry a pane); smaller ones are
     * flooded from their neighbours. 588: level() used to flood every detached component, so when
     * boundary smoothing cut the thin link between two large parts of one region, the smaller part
     * (a cat's forehead, thousands of cells) was re-divided into straight-edged flood cells at that
     * one Pane detail step and nowhere else. */
    static int[] connectedOwners(Pixels p,int[] owners,int keepCells){
        final int n=owners.length;
        int maxLabel=-1;
        for(int i=0;i<n;i++)if(owners[i]>maxLabel)maxLabel=owners[i];
        if(maxLabel<0)return owners;
        int[] component=new int[n];Arrays.fill(component,-1);
        int[] queue=new int[n];
        ArrayList<Integer> counts=new ArrayList<>(), labels=new ArrayList<>();
        int[] dominant=new int[maxLabel+1];Arrays.fill(dominant,-1);
        for(int i=0;i<n;i++){if(((i)&63)==0)CancellationCheckpoint.check();
            if((i&4095)==0)StyleKit.checkCancelled();
            if(owners[i]<0||component[i]>=0)continue;
            int label=owners[i],id=counts.size(),head=0,tail=1;
            queue[0]=i;component[i]=id;
            while(head<tail){
                int at=queue[head++],x=at%p.w;
                if(x>0&&owners[at-1]==label&&component[at-1]<0){component[at-1]=id;queue[tail++]=at-1;}
                if(x+1<p.w&&owners[at+1]==label&&component[at+1]<0){component[at+1]=id;queue[tail++]=at+1;}
                if(at>=p.w&&owners[at-p.w]==label&&component[at-p.w]<0){component[at-p.w]=id;queue[tail++]=at-p.w;}
                if(at+p.w<n&&owners[at+p.w]==label&&component[at+p.w]<0){component[at+p.w]=id;queue[tail++]=at+p.w;}
            }
            counts.add(tail);labels.add(label);
            if(dominant[label]<0||tail>counts.get(dominant[label]))dominant[label]=id;
        }
        int[] corrected=new int[n];Arrays.fill(corrected,-1);
        int[] newLabel=new int[counts.size()];Arrays.fill(newLabel,-1);int next=maxLabel+1;
        for(int id=0;id<counts.size();id++)
            if(dominant[labels.get(id)]!=id&&counts.get(id)>=keepCells)newLabel[id]=next++;
        int head=0,tail=0;
        for(int i=0;i<n;i++)if(component[i]>=0){
            int id=component[i],label=labels.get(id);
            if(dominant[label]==id){corrected[i]=label;queue[tail++]=i;}
            else if(newLabel[id]>=0){corrected[i]=newLabel[id];queue[tail++]=i;}
        }
        while(head<tail){
            if((head&4095)==0)StyleKit.checkCancelled();
            int at=queue[head++],x=at%p.w,label=corrected[at];
            if(x>0&&component[at-1]>=0&&corrected[at-1]<0){corrected[at-1]=label;queue[tail++]=at-1;}
            if(x+1<p.w&&component[at+1]>=0&&corrected[at+1]<0){corrected[at+1]=label;queue[tail++]=at+1;}
            if(at>=p.w&&component[at-p.w]>=0&&corrected[at-p.w]<0){corrected[at-p.w]=label;queue[tail++]=at-p.w;}
            if(at+p.w<n&&component[at+p.w]>=0&&corrected[at+p.w]<0){corrected[at+p.w]=label;queue[tail++]=at+p.w;}
        }
        // Disjoint Snips are independent physical islands. Keep their existing
        // ownership rather than filling any excluded pixels to connect them.
        for(int i=0;i<n;i++)if(component[i]>=0&&corrected[i]<0)corrected[i]=owners[i];
        return corrected;
    }

    /** Straight physical-distance contour offset. Raster erosion used previously
     * rounded a 0.6 mm lead to zero at six inches. Here the signed distance is
     * sampled at coarse pixel centres and the desired radius is interpolated by
     * marching squares to subpixel coordinates. Distance to the nearest exposed
     * grid-cell edge is measured in millimetres, including diagonal corners. */
    static ArrayList<float[]> extractPanes(Pixels p,int[] owners,boolean[] unused,
                                           int[] paneColors,StyleKit.Layer[] glass,Options o){return extractPanes(p,owners,unused,paneColors,glass,o,null);}
    static ArrayList<float[]> extractPanes(Pixels p,int[] owners,boolean[] unused,
                                           int[] paneColors,StyleKit.Layer[] glass,Options o,float[] paint){
        final int n=p.w*p.h;boolean[] visited=new boolean[n];int[] q=new int[n];
        int[] stamp=new int[n];int serial=0;
        ArrayList<float[]> all=new ArrayList<>();
        final float cellArea=p.px*p.px*p.yScale, inset=o.leadMm*.5f;
        // 588: glass narrower than the cut minimum (thin tails and necks where a region is barely wider
        // than the lead) is opened away below; the distance field must reach that far.
        // Linear marching squares draws a sub-sample disk of radius r as a diamond, so a thin diagonal
        // arm is traced up to sqrt(2) narrower than its field: rho = sqrt(2)/2 * minimum, plus 15 %.
        final float rho=Math.max(0f,o.minNeckMm*NECK_OPENING), pMin=Math.min(p.px,p.px*p.yScale), pMax=Math.max(p.px,p.px*p.yScale);
        final float reach=Math.max(pMax*2f,rho+pMax*2f);
        final int search=Math.max(2,(int)Math.ceil((inset+reach-pMax*2f)/pMin)+2);
        final boolean masked=p.validCount<p.w*p.h;
        for(int initial=0;initial<n;initial++){if(((initial)&63)==0)CancellationCheckpoint.check();
            if((initial&4095)==0)StyleKit.checkCancelled();
            if(owners[initial]<0||visited[initial])continue;
            int label=owners[initial],front=0,back=1,minX=p.w,minY=p.h,maxX=0,maxY=0;
            visited[initial]=true;q[0]=initial;++serial;
            while(front<back){
                int i=q[front++],x=i%p.w,y=i/p.w;
                stamp[i]=serial;
                minX=Math.min(minX,x);minY=Math.min(minY,y);maxX=Math.max(maxX,x);maxY=Math.max(maxY,y);
                if(x>0&&owners[i-1]==label&&!visited[i-1]){visited[i-1]=true;q[back++]=i-1;}
                if(x+1<p.w&&owners[i+1]==label&&!visited[i+1]){visited[i+1]=true;q[back++]=i+1;}
                if(y>0&&owners[i-p.w]==label&&!visited[i-p.w]){visited[i-p.w]=true;q[back++]=i-p.w;}
                if(y+1<p.h&&owners[i+p.w]==label&&!visited[i+p.w]){visited[i+p.w]=true;q[back++]=i+p.w;}
            }
            if(back*cellArea<o.minPieceAreaMm2)continue;
            int pad=search+1,bw=maxX-minX+1+pad*2,bh=maxY-minY+1+pad*2;
            int ox=minX-pad,oy=minY-pad;
            float[] field=new float[bw*bh];
            for(int ly=0;ly<bh;ly++){if(((ly)&63)==0)CancellationCheckpoint.check();
                if((ly&31)==0)StyleKit.checkCancelled();
                int y=oy+ly;
                for(int lx=0;lx<bw;lx++){if(((lx)&63)==0)CancellationCheckpoint.check();
                    int x=ox+lx,idx=y*p.w+x;
                    boolean inside=x>=0&&x<p.w&&y>=0&&y<p.h&&stamp[idx]==serial;
                    // Cap the search radius; values farther away only need
                    // to stay on their corresponding side of the isocontour.
                    float best=inset+reach;
                    int x0=Math.max(minX,x-search),x1=Math.min(maxX,x+search);
                    int y0=Math.max(minY,y-search),y1=Math.min(maxY,y+search);
                    for(int yy=y0;yy<=y1;yy++)for(int xx=x0;xx<=x1;xx++){if(((xx)&63)==0)CancellationCheckpoint.check();
                        int ci=yy*p.w+xx;
                        if(stamp[ci]!=serial)continue;
                        // Boundary of the union of cells belonging to the
                        // current connected pane. Edge distance is exact.
                        if(xx==0||stamp[ci-1]!=serial)
                            best=Math.min(best,segmentDistance(x,y,xx-.5f,yy-.5f,xx-.5f,yy+.5f,p));
                        if(xx+1==p.w||stamp[ci+1]!=serial)
                            best=Math.min(best,segmentDistance(x,y,xx+.5f,yy-.5f,xx+.5f,yy+.5f,p));
                        if(yy==0||stamp[ci-p.w]!=serial)
                            best=Math.min(best,segmentDistance(x,y,xx-.5f,yy-.5f,xx+.5f,yy-.5f,p));
                        if(yy+1==p.h||stamp[ci+p.w]!=serial)
                            best=Math.min(best,segmentDistance(x,y,xx-.5f,yy+.5f,xx+.5f,yy+.5f,p));
                    }
                    field[ly*bw+lx]=(inside?best:-best)-inset;
                }
            }
            if(paint!=null)for(int ly=0;ly<bh;ly++)for(int lx=0;lx<bw;lx++){int x=ox+lx,y=oy+ly;
                if(x>=0&&y>=0&&x<p.w&&y<p.h)field[ly*bw+lx]=Math.min(field[ly*bw+lx],paint[y*p.w+x]);}
            if(o.glazed)soften(field,bw,bh);
            if(rho>0f)field=openField(field,bw,bh,rho,p.px,p.px*p.yScale);
            ArrayList<float[]> traced=tracePane(field,bw,bh,ox,oy,p,o.glazed);
            // 588: a short pinch survives any opening as two lobes that nearly touch (a sub-minimum neck or
            // a sub-gap slit). The export inspector finds it on this pane alone; the pane is severed there
            // by a lead joint and traced again, so no sub-minimum vinyl reaches cut preparation.
            // A thin lead can also let a traced corner stray onto an excluded (Snip or transparent) cell;
            // cut preparation would then re-trace that pane on the photo grid against the mask and leave a
            // sub-gap edge. The corner is pulled back by a lead joint there instead.
            for(int round=0;round<3&&!traced.isEmpty();round++){
                List<StyleCutGeometryPreflight.Warning> pinches=o.minNeckMm>0f?pinches(traced,p,o):Collections.emptyList();
                List<StyleCutGeometryPreflight.Warning> strays=masked?strays(traced,p):Collections.emptyList();
                if(pinches.isEmpty()&&strays.isEmpty())break;
                // Radius 2 x gap: lobes meeting corner to corner end >= 0.71 x radius apart, which keeps the
                // weed gap after simplification (<= 0.08 mm per contour).
                if(!pinches.isEmpty())sever(field,bw,bh,ox,oy,p,pinches,2f*Math.max(o.minGapMm,o.minNeckMm));
                if(!strays.isEmpty())sever(field,bw,bh,ox,oy,p,strays,Math.max(o.minGapMm,pMax*.5f));
                // A joint can cut a small piece down to a sliver narrower than the cut minimum (chelsea
                // 3 in, Pane detail 50: a 0.15 mm bar that the export inspector's caliper width passed and
                // erosion removes). Open the severed field again, as before the first trace, so what a
                // joint leaves behind is either cuttable glass or lead.
                if(rho>0f)field=openField(field,bw,bh,rho,p.px,p.px*p.yScale);
                traced=tracePane(field,bw,bh,ox,oy,p,o.glazed);
            }
            for(float[] poly:traced){glass[paneColors[label]].loops.add(poly);all.add(poly);}
        }
        return all;
    }

    /** Contours of one pane's field, mapped to the artboard, simplified and clipped. */
    private static ArrayList<float[]> tracePane(float[] field,int bw,int bh,int ox,int oy,Pixels p,boolean straight){
        ArrayList<float[]> kept=new ArrayList<>();
        ArrayList<float[]> outlines=TopographicLayersEngine.contours(field,bw,bh,0f,p.px);
        // The marching-square field has a one-sample apron on each side. Map that apron back into the
        // photo coordinate frame: without this normalization border panes can extend ~1px outside the
        // declared SVG artboard despite having an inset.
        final float photoW=p.w*p.px,photoH=p.h*p.px*p.yScale;
        final float sx=photoW/(photoW+2*p.px),sy=photoH/(photoH+2*p.px*p.yScale);
        for(float[] poly:outlines){CancellationCheckpoint.check();
            if(poly.length<6)continue;
            for(int a=0;a<poly.length;a+=2){
                poly[a]=(poly[a]+ox*p.px+p.px)*sx;
                poly[a+1]=((poly[a+1]+oy*p.px+p.px)*p.yScale)*sy;
            }
            poly=StyleKit.simplifyClosedKeepingSimple(poly,straight?Math.min(.2f,p.px*.5f):Math.min(.08f,p.px*.14f));
            poly=StyleKit.clipToArtboardOrOriginal(poly,photoW,photoH);
            if(poly.length<6||Math.abs(StyleKit.signedArea(poly))<.08f)continue;
            kept.add(poly);
        }
        return kept;
    }
    /** 592: two binomial passes; the cell steps of a slanted lead line average out. */
    private static void soften(float[] f,int w,int h){
        float[] t=new float[f.length];
        for(int k=0;k<2;k++){
            for(int y=0;y<h;y++)for(int x=0;x<w;x++){int i=y*w+x;t[i]=(f[x>0?i-1:i]+2*f[i]+f[x+1<w?i+1:i])*.25f;}
            for(int y=0;y<h;y++)for(int x=0;x<w;x++){int i=y*w+x;f[i]=(t[y>0?i-w:i]+2*t[i]+t[y+1<h?i+w:i])*.25f;}
        }
    }
    static float GLAZING_LEVEL=.25f;
    private static StyleKit.Result glazed(StyleKit.Source src,Pixels p,Cached entry,int[] palette,Options o,float requestedLead){
        GlassGlazing g;
        synchronized(entry){g=entry.glazing;if(g!=null&&(entry.glazingNeck!=o.minNeckMm||entry.glazingWidth!=o.widthMm))g=null;}
        if(g==null){
            g=GlassGlazing.build(src,p,level(entry.hz,entry.pl,targetCount(entry.pl,GLAZING_LEVEL)).owner,o);
            synchronized(entry){entry.glazing=g;entry.glazingNeck=o.minNeckMm;entry.glazingWidth=o.widthMm;}
        }
        int[] owner=g.level(o.detail);
        StyleKit.Layer[] glass=new StyleKit.Layer[palette.length];
        for(int k=0;k<palette.length;k++)glass[k]=new StyleKit.Layer("glass-"+(k+1),palette[k]);
        ArrayList<float[]> panes=extractPanes(g.q,owner,null,g.colours(owner,palette,o.palette!=null&&o.palette.length>0),glass,o,g.paint);
        if(panes.isEmpty()||panes.size()>o.maxPieces)
            throw new IllegalArgumentException("No cuttable glass panes at this detail and lead width; reduce Lead thickness or increase artwork size");
        StyleKit.Result res=new StyleKit.Result(src.widthMm,src.heightMm);res.paperArgb=o.paperArgb;
        StyleKit.Layer lead=new StyleKit.Layer("lead",o.leadArgb);lead.loops.add(StyleKit.rect(0f,0f,src.widthMm,src.heightMm));
        if(o.leadMode==LeadMode.CUTOUT)lead.loops.addAll(panes);
        if(o.leadMode!=LeadMode.NONE)res.layers.add(lead);
        for(StyleKit.Layer layer:glass)if(!layer.loops.isEmpty())res.layers.add(layer);
        res.summary="Leaded stained glass: "+panes.size()+" physical panes, "+palette.length+" glass swatches, lead "+o.leadMode+
            (o.leadMm>requestedLead?String.format(java.util.Locale.US,
                "; lead widened from %.2f to %.2f mm to keep a %.2f mm weed gap at this size",requestedLead,o.leadMm,o.minGapMm):"");
        return res;
    }
    /** Export-classified necks and weed gaps within one pane's traced pieces, held
     * SHEET_ROUNDING_MARGIN_MM clear of the export limits. */
    private static List<StyleCutGeometryPreflight.Warning> pinches(ArrayList<float[]> traced,Pixels p,Options o){
        StyleKit.Result one=new StyleKit.Result(p.w*p.px,p.h*p.px*p.yScale);
        StyleKit.Layer layer=new StyleKit.Layer("pane",0xff000000);layer.loops.addAll(traced);one.layers.add(layer);
        try{return StyleCutGeometryPreflight.inspect(one,o.minNeckMm+SHEET_ROUNDING_MARGIN_MM,
                Math.max(o.minNeckMm,o.minGapMm)+SHEET_ROUNDING_MARGIN_MM,16);}
        catch(IllegalArgumentException invalid){return Collections.emptyList();}
    }
    /** Outline points (sampled at a quarter cell) that lie on an excluded working cell, as joint centres. */
    private static List<StyleCutGeometryPreflight.Warning> strays(ArrayList<float[]> traced,Pixels p){
        ArrayList<StyleCutGeometryPreflight.Warning> out=new ArrayList<>();
        final float dy=p.px*p.yScale,step=Math.min(p.px,dy)*.25f;
        for(float[] poly:traced){int n=poly.length/2;
            for(int i=0;i<n&&out.size()<32;i++){
                float ax=poly[2*i],ay=poly[2*i+1],bx=poly[2*((i+1)%n)],by=poly[2*((i+1)%n)+1];
                int steps=Math.max(1,(int)Math.ceil(Math.hypot(bx-ax,by-ay)/step));
                for(int k=0;k<steps;k++){float t=k/(float)steps,x=ax+(bx-ax)*t,y=ay+(by-ay)*t;
                    int cx=(int)Math.floor(x/p.px),cy=(int)Math.floor(y/dy);
                    if(cx<0||cy<0||cx>=p.w||cy>=p.h||p.valid[cy*p.w+cx])continue;
                    out.add(new StyleCutGeometryPreflight.Warning(0,x,y,"stray onto an excluded cell"));break;}
            }
        }
        return out;
    }
    /** Lead joint: subtracts a disk of {@code radius} mm at each finding's closest approach. */
    private static void sever(float[] field,int bw,int bh,int ox,int oy,Pixels p,
                              List<StyleCutGeometryPreflight.Warning> found,float radius){
        final float photoW=p.w*p.px,photoH=p.h*p.px*p.yScale;
        final float sx=photoW/(photoW+2*p.px),sy=photoH/(photoH+2*p.px*p.yScale),dyMm=p.px*p.yScale;
        for(StyleCutGeometryPreflight.Warning w:found){
            // Inverse of tracePane's mapping: global sample x lies at (x + 0.5) * px * sx mm.
            float lx=(w.midXMm/sx/p.px)-.5f-ox,ly=(w.midYMm/sy/p.yScale/p.px)-.5f-oy;
            int r=(int)Math.ceil(radius/Math.min(p.px,dyMm))+1;
            int x0=Math.max(0,(int)Math.floor(lx)-r),x1=Math.min(bw-1,(int)Math.ceil(lx)+r);
            int y0=Math.max(0,(int)Math.floor(ly)-r),y1=Math.min(bh-1,(int)Math.ceil(ly)+r);
            for(int y=y0;y<=y1;y++)for(int x=x0;x<=x1;x++){
                float dx=(x-lx)*p.px,dy=(y-ly)*dyMm,d=(float)Math.sqrt(dx*dx+dy*dy)-radius;
                int i=y*bw+x;if(d<field[i])field[i]=d;
            }
        }
    }
    /** 588: opening of the inset pane {f >= 0} by a disk of radius {@code rho}, on the sampled signed
     *  distance field f (mm). A sample is kept unchanged when the field, followed uphill from it,
     *  reaches rho within rho - f + one sample: a disk of radius rho then fits inside the pane next
     *  to it. Thin tails and necks (whose ridge stays below rho, or where the field is flat along a
     *  pinch) are lowered by rho and become lead, never sub-minimum vinyl. Wide edges are untouched;
     *  the earlier disk-union form scalloped every edge on the coarse grid and cost ~5 % more lead. */
    static float[] openField(float[] f,int bw,int bh,float rho,float sx,float sy){
        float[] out=f.clone();final float step=Math.min(sx,sy)*.5f,near=sx+sy;
        for(int y=0;y<bh;y++){if((y&31)==0)StyleKit.checkCancelled();
            for(int x=0;x<bw;x++){int i=y*bw+x;float v=f[i];
                if(v>=rho||v<=-near)continue;
                float gx=(f[y*bw+Math.min(bw-1,x+1)]-f[y*bw+Math.max(0,x-1)])/(sx*(Math.min(bw-1,x+1)-Math.max(0,x-1)));
                float gy=(f[Math.min(bh-1,y+1)*bw+x]-f[Math.max(0,y-1)*bw+x])/(sy*(Math.min(bh-1,y+1)-Math.max(0,y-1)));
                float g=(float)Math.sqrt(gx*gx+gy*gy);boolean supported=false;
                if(g>.35f){
                    float ux=gx/g,uy=gy/g,reach=rho-v+Math.max(sx,sy),last=v;
                    for(float t=step;t<=reach+1e-4f;t+=step){
                        float w=bilinear(f,bw,bh,x+ux*t/sx,y+uy*t/sy);
                        if(w>=rho){supported=true;break;}
                        if(w<last-.02f)break; // past the ridge
                        last=Math.max(last,w);
                    }
                }
                if(!supported)out[i]=v-rho;
            }
        }
        return out;
    }
    private static float bilinear(float[] f,int bw,int bh,float x,float y){
        if(x<0)x=0;if(y<0)y=0;if(x>bw-1)x=bw-1;if(y>bh-1)y=bh-1;
        int x0=Math.min(bw-2,(int)x),y0=Math.min(bh-2,(int)y);if(x0<0)x0=0;if(y0<0)y0=0;
        float tx=x-x0,ty=y-y0;int i=y0*bw+x0;
        if(bw<2||bh<2)return f[Math.min(f.length-1,i)];
        return (f[i]*(1-tx)+f[i+1]*tx)*(1-ty)+(f[i+bw]*(1-tx)+f[i+bw+1]*tx)*ty;
    }

    private static float segmentDistance(float x,float y,float ax,float ay,float bx,float by,Pixels p){
        float vx=(bx-ax)*p.px,vy=(by-ay)*p.px*p.yScale;
        float dx=(x-ax)*p.px,dy=(y-ay)*p.px*p.yScale;
        float t=(vx*vx+vy*vy)==0?0:StyleKit.clampF((dx*vx+dy*vy)/(vx*vx+vy*vy),0,1);
        return (float)Math.hypot(dx-t*vx,dy-t*vy);
    }

    /** Safety fallback for high-frequency texture that destroys all photo-Lab
     * panes. Fewer purely spatial cells retain useful portrait color sampling
     * without generating unweedable fragments or a lead-only export. */
    static int[] spatialOwners(Pixels p,ArrayList<Seed> sites,int budget){
        int count=Math.min(sites.size(),Math.min(96,Math.max(8,budget/2)));
        int[] owners=new int[p.w*p.h];Arrays.fill(owners,-1);
        for(int y=0;y<p.h;y++){if(((y)&63)==0)CancellationCheckpoint.check();
            if((y&15)==0)StyleKit.checkCancelled();
            for(int x=0;x<p.w;x++){if(((x)&63)==0)CancellationCheckpoint.check();
                int i=y*p.w+x;if(!p.valid[i])continue;
                int best=0;float distance=Float.POSITIVE_INFINITY;
                for(int j=0;j<count;j++){if(((j)&63)==0)CancellationCheckpoint.check();
                    Seed seed=sites.get((int)((j+.5)*sites.size()/count));
                    float dx=x+.5f-seed.x,dy=y+.5f-seed.y;
                    float d=dx*dx+dy*dy;
                    if(d<distance){distance=d;best=j;}
                }
                owners[i]=best;
            }
        }
        return owners;
    }

    // ------------------------------------------------------------------------------------------
    // 588: deterministic feature-preserving segmentation hierarchy.
    //
    // 587 re-seeded a uniform SLIC lattice at every Pane detail step (spacing and pane budget both
    // followed the slider) and re-derived the automatic palette from that step's panes. That gave
    // the background as many panes as the face, re-laid every boundary at every step and reshuffled
    // the glass colours; at the low end a face became a pale blob without eyes, and at the high end
    // the lead covered 40-68 % of the artwork.
    //
    // Now one fine SLIC over-segmentation (Achanta et al., TPAMI 2012) is built per photo, artwork
    // size and lead, and its region adjacency graph is merged greedily, cheapest pair first (the
    // scikit-image merge_hierarchical scheme), with a cost combining the Lab tone/colour difference,
    // the photo gradient along the shared boundary, a feature-importance term (local contrast plus
    // frequency-tuned saliency, Achanta et al., CVPR 2009) and physical pane feasibility after the
    // lead inset. Every slider position is a prefix of the same merge sequence, so raising detail
    // subdivides the artwork and lowering it simplifies the same artwork. The range is image-aware:
    // the top is where further merges become visible while the lead stays within a coverage limit
    // and the pane cap holds; the bottom keeps a fixed share of that. Automatic colours come from
    // the base regions, so they do not change with the slider.
    // ------------------------------------------------------------------------------------------
    static final int BASE_REGION_CAP=3000;
    static final double LEAD_COVERAGE_CAP=.30;
    /** Opening radius as a share of the minimum cut width (see extractPanes). */
    static final float NECK_OPENING=.82f;
    /** 588: the cut sheet is written with SVG coordinates rounded to 0.001 mm, which can move a
     * clearance by up to 0.0015 mm, and both export inspectors accept 0.003 mm under a limit. A pane
     * whose pieces the engine accepted at 0.4972 mm (0.5 mm weed gap) measured 0.4967 mm on the
     * written sheet and failed the final sheet check (chelsea, 3 in, Pane detail 50, census palette;
     * evidence/588/host/gap-margin). The pinch inspection therefore keeps one pane's pieces this far
     * clear of the export neck and gap limits; the export checks themselves are unchanged. */
    static final float SHEET_ROUNDING_MARGIN_MM=.01f;
    /** Fewer physically cuttable panes than this cannot show a subject: say so instead. */
    static final int MIN_USEFUL_PANES=6;

    /** Per-photo analysis and base segmentation shared by every detail level. Immutable. */
    static final class Hierarchy {
        final Pixels p;final int[] base;final int nBase;
        final double[] n,sL,sA,sB,sR,sG,sBl,sImp,sDen,perim;
        final int[] ea,eb;final double[] elen,estr,ecnt;
        final double validArea,cellArea,baseMeanN,gradNorm;
        Hierarchy(Pixels p,int[] base,int nBase,double[] n,double[] sL,double[] sA,double[] sB,double[] sR,double[] sG,double[] sBl,
                  double[] sImp,double[] sDen,double[] perim,int[] ea,int[] eb,double[] elen,double[] estr,double[] ecnt,double gradNorm){
            this.p=p;this.base=base;this.nBase=nBase;this.n=n;this.sL=sL;this.sA=sA;this.sB=sB;this.sR=sR;this.sG=sG;this.sBl=sBl;
            this.sImp=sImp;this.sDen=sDen;this.perim=perim;this.ea=ea;this.eb=eb;this.elen=elen;this.estr=estr;this.ecnt=ecnt;this.gradNorm=gradNorm;
            cellArea=p.px*p.px*p.yScale;validArea=p.validCount*cellArea;
            baseMeanN=p.validCount/(double)Math.max(1,nBase);
        }
    }
    /** Result of cutting the hierarchy at one detail level. */
    static final class Level {
        final int[] owner;final int count,nMin,nMax,target;final double leadFraction;
        Level(int[] owner,int count,int nMin,int nMax,int target,double leadFraction){
            this.owner=owner;this.count=count;this.nMin=nMin;this.nMax=nMax;this.target=target;this.leadFraction=leadFraction;}
    }

    /** Base pane pitch: the smallest cell whose glass, after the lead inset, still meets the
     * physical pane area (Steiner estimate for a cell of side s: s^2 - 3.9 s r + pi r^2, where 3.9
     * is the measured outline length of a SLIC cell relative to 4 s). */
    static float baseSpacingMm(Options o){
        double r=o.leadMm*.5,need=1.25*Math.max(1f,o.minPieceAreaMm2),b=3.9*r;
        double s=(b+Math.sqrt(b*b-4*(Math.PI*r*r-need)))/2;
        return (float)Math.max(o.minSpacingMm,Math.max(o.leadMm+1.5f,s));
    }

    static float[] binomial(float[] v,boolean[] ok,int w,int h){
        float[] t=new float[v.length],o=new float[v.length];
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){int i=y*w+x;if(!ok[i])continue;
            float c=v[i],l=x>0&&ok[i-1]?v[i-1]:c,r=x+1<w&&ok[i+1]?v[i+1]:c;t[i]=(l+2*c+r)*.25f;}
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){int i=y*w+x;if(!ok[i])continue;
            float c=t[i],u=y>0&&ok[i-w]?t[i-w]:c,d=y+1<h&&ok[i+w]?t[i+w]:c;o[i]=(u+2*c+d)*.25f;}
        return o;
    }
    /** Mean over a (2r+1)^2 window of valid pixels (summed-area tables). */
    static float[] boxBlur(float[] v,boolean[] ok,int w,int h,int r){
        double[] S=new double[(w+1)*(h+1)];int[] C=new int[(w+1)*(h+1)];
        for(int y=0;y<h;y++){double rs=0;int rc=0;for(int x=0;x<w;x++){int i=y*w+x;if(ok[i]){rs+=v[i];rc++;}
            S[(y+1)*(w+1)+x+1]=S[y*(w+1)+x+1]+rs;C[(y+1)*(w+1)+x+1]=C[y*(w+1)+x+1]+rc;}}
        float[] o=new float[v.length];
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){int i=y*w+x;if(!ok[i])continue;
            int xa=Math.max(0,x-r),xb=Math.min(w,x+r+1),ya=Math.max(0,y-r),yb=Math.min(h,y+r+1);
            double s=S[yb*(w+1)+xb]-S[ya*(w+1)+xb]-S[yb*(w+1)+xa]+S[ya*(w+1)+xa];
            int c=C[yb*(w+1)+xb]-C[ya*(w+1)+xb]-C[yb*(w+1)+xa]+C[ya*(w+1)+xa];o[i]=c>0?(float)(s/c):0;}
        return o;
    }
    static double percentile(float[] v,boolean[] ok,double q){
        int n=0;for(boolean b:ok)if(b)n++;if(n==0)return 1;
        float[] s=new float[n];int k=0;for(int i=0;i<v.length;i++)if(ok[i])s[k++]=v[i];
        Arrays.sort(s);return Math.max(1e-6,s[Math.min(n-1,(int)(q*(n-1)))]);
    }

    /** Photo analysis: smoothed Lab gradient (boundary evidence) and a feature-importance map. */
    static float[][] analyze(Pixels p){
        final int w=p.w,h=p.h,n=w*h;boolean[] ok=p.valid;
        float[] L=binomial(p.l,ok,w,h),A=binomial(p.a,ok,w,h),B=binomial(p.b,ok,w,h);
        float[] grad=new float[n];
        for(int y=0;y<h;y++){if((y&31)==0)StyleKit.checkCancelled();
            for(int x=0;x<w;x++){int i=y*w+x;if(!ok[i])continue;
                float gl=0,ga=0,gb=0,ql=0,qa=0,qb=0;
                for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){if(dx==0&&dy==0)continue;
                    int xx=Math.max(0,Math.min(w-1,x+dx)),yy=Math.max(0,Math.min(h-1,y+dy)),j=yy*w+xx;if(!ok[j])j=i;
                    float kx=dx*(dy==0?2:1),ky=dy*(dx==0?2:1);
                    gl+=kx*L[j];ga+=kx*A[j];gb+=kx*B[j];ql+=ky*L[j];qa+=ky*A[j];qb+=ky*B[j];}
                grad[i]=(float)Math.sqrt(gl*gl+ga*ga+gb*gb+ql*ql+qa*qa+qb*qb)/8f;}}
        // Local tonal contrast: standard deviation of L in a 5 x 5 window (valid pixels only).
        float[] lc=new float[n];final int r=2;
        for(int y=0;y<h;y++){if((y&31)==0)StyleKit.checkCancelled();
            for(int x=0;x<w;x++){int i=y*w+x;if(!ok[i])continue;
                double s=0,s2=0;int c=0;
                for(int yy=Math.max(0,y-r);yy<=Math.min(h-1,y+r);yy++)for(int xx=Math.max(0,x-r);xx<=Math.min(w-1,x+r);xx++){
                    int j=yy*w+xx;if(!ok[j])continue;s+=p.l[j];s2+=p.l[j]*p.l[j];c++;}
                double m=s/c;lc[i]=(float)Math.sqrt(Math.max(0,s2/c-m*m));}}
        // Frequency-tuned saliency: distance of the blurred Lab colour from the photo's mean Lab.
        double mL=0,mA=0,mB=0;int cnt=0;
        for(int i=0;i<n;i++)if(ok[i]){mL+=p.l[i];mA+=p.a[i];mB+=p.b[i];cnt++;}
        mL/=Math.max(1,cnt);mA/=Math.max(1,cnt);mB/=Math.max(1,cnt);
        float[] L2=binomial(L,ok,w,h),A2=binomial(A,ok,w,h),B2=binomial(B,ok,w,h),sal=new float[n];
        int x0=w,y0=h,x1=0,y1=0;
        for(int i=0;i<n;i++)if(ok[i]){float dl=(float)(L2[i]-mL),da=(float)(A2[i]-mA),db=(float)(B2[i]-mB);
            sal[i]=(float)Math.sqrt(dl*dl+da*da+db*db);int x=i%w,y=i/w;x0=Math.min(x0,x);x1=Math.max(x1,x);y0=Math.min(y0,y);y1=Math.max(y1,y);}
        // Compact features (eyes, pupils, nostrils, mouth corners, highlights): positive scale-
        // normalised determinant of the Hessian of L at two scales (Lindeberg's blob detector).
        // A straight outline, however strong, has a near-zero response, unlike local contrast.
        float[] blob=new float[n];
        float[] g=L;int passes=0;
        for(int[] scale:new int[][]{{4},{14}}){
            while(passes<scale[0]){g=binomial(g,ok,w,h);passes++;}
            double s2=passes*.5+.5, norm=s2*s2; // sigma^2 including the first smoothing
            for(int y=1;y<h-1;y++)for(int x=1;x<w-1;x++){int i=y*w+x;if(!ok[i]||!ok[i-1]||!ok[i+1]||!ok[i-w]||!ok[i+w])continue;
                double xx=g[i-1]-2*g[i]+g[i+1],yy=g[i-w]-2*g[i]+g[i+w];
                double xy=(ok[i-w-1]&&ok[i-w+1]&&ok[i+w-1]&&ok[i+w+1])?(g[i+w+1]-g[i+w-1]-g[i-w+1]+g[i-w-1])*.25:0;
                double det=(xx*yy-xy*xy)*norm;if(det>blob[i])blob[i]=(float)Math.sqrt(det);}
        }
        double lcN=percentile(lc,ok,.98),salN=percentile(sal,ok,.98),blobN=percentile(blob,ok,.985);
        float cx=(x0+x1+1)*.5f,cy=(y0+y1+1)*.5f,rx=Math.max(1,(x1-x0+1)*.5f),ry=Math.max(1,(y1-y0+1)*.5f);
        float[] fine=new float[n];
        for(int i=0;i<n;i++)if(ok[i]){
            float dx=(i%w+.5f-cx)/rx,dy=(i/w+.5f-cy)/ry;
            // Mild centre prior on the Snip's bounding box: subjects are usually framed centrally.
            double centre=.55+.45*Math.exp(-(dx*dx+dy*dy)/.7);
            fine[i]=(float)(centre*Math.min(1,.30*Math.min(1.25,lc[i]/lcN)+.25*Math.min(1.25,sal[i]/salN)+.45*Math.min(1.5,blob[i]/blobN)));}
        fine=binomial(binomial(fine,ok,w,h),ok,w,h);
        // Feature density at the scale of a face (~1/12 of the Snip): high where several compact
        // features cluster, so the skin and hair around them count as part of the subject.
        int rad=Math.max(3,Math.round(Math.max(x1-x0,y1-y0)/24f));
        float[] dens=boxBlur(boxBlur(fine,ok,w,h,rad),ok,w,h,rad);
        double fN=percentile(fine,ok,.98),dN=percentile(dens,ok,.98);
        float[] imp=new float[n];
        for(int i=0;i<n;i++)if(ok[i])imp[i]=(float)Math.min(1,.5*fine[i]/fN+.5*dens[i]/dN);
        for(int i=0;i<n;i++)if(ok[i])dens[i]=(float)Math.min(1,dens[i]/dN);
        return new float[][]{grad,imp,dens};
    }

    /** Fine, regular SLIC seeds (no pane budget cap: the hierarchy reduces the count). */
    static ArrayList<Seed> baseSites(Pixels p,Options o,int target,float stepMinPx){
        float step=Math.max((float)Math.sqrt(p.validCount/(double)Math.max(8,target)),Math.max(2f,stepMinPx));
        ArrayList<Seed> seeds=new ArrayList<>();Random jitter=new Random(o.seed);
        for(float y=step*.5f;y<p.h;y+=step){StyleKit.checkCancelled();
            for(float x=step*.5f;x<p.w;x+=step){
                float px=StyleKit.clampF(x+(jitter.nextFloat()-.5f)*step*.40f,0,p.w-1);
                float py=StyleKit.clampF(y+(jitter.nextFloat()-.5f)*step*.40f,0,p.h-1);
                int bx=-1,by=-1;float best=Float.MAX_VALUE;int rad=Math.max(1,Math.round(step*.5f));
                // Keep seeds off strong edges (the SLIC lowest-gradient rule over the seed's cell):
                // a seed on an edge straddles two regions.
                for(int yy=Math.max(0,(int)py-rad);yy<=Math.min(p.h-1,(int)py+rad);yy++)
                    for(int xx=Math.max(0,(int)px-rad);xx<=Math.min(p.w-1,(int)px+rad);xx++){
                        int i=yy*p.w+xx;if(!p.valid[i])continue;
                        float d2=((xx-px)*(xx-px)+(yy-py)*(yy-py))/(step*step);
                        float score=p.edge[i]*.6f+d2;
                        if(score<best){best=score;bx=xx;by=yy;}
                    }
                if(bx>=0)seeds.add(new Seed(bx+.5f,by+.5f,p));
            }
        }
        if(seeds.size()<3)throw new IllegalArgumentException("Too few panes in the Snip; increase image size");
        return seeds;
    }

    static Hierarchy buildHierarchy(Pixels p,Options o){
        final int w=p.w,h=p.h,n=w*h;
        float[][] an=analyze(p);float[] grad=an[0],imp=an[1],dens=an[2];
        double cellArea=p.px*p.px*p.yScale,area=p.validCount*cellArea;
        float spacing=baseSpacingMm(o);
        int target=(int)Math.max(16,Math.min(BASE_REGION_CAP,Math.round(area/(spacing*spacing))));
        ArrayList<Seed> seeds=baseSites(p,o,target,spacing/p.px);
        int[] raw=connectedOwners(p,segment(p,seeds));
        // One base region per 4-connected component (connectedOwners keeps a label's separate Snip
        // islands under one label); ids in scan order, so the labelling is deterministic.
        int[] base=new int[n];Arrays.fill(base,-1);int nb=0;int[] q=new int[n];
        for(int i=0;i<n;i++){if(raw[i]<0||base[i]>=0)continue;int lab=raw[i],id=nb++;
            int hd=0,tl=1;q[0]=i;base[i]=id;
            while(hd<tl){int at=q[hd++],x=at%w;
                if(x>0&&raw[at-1]==lab&&base[at-1]<0){base[at-1]=id;q[tl++]=at-1;}
                if(x+1<w&&raw[at+1]==lab&&base[at+1]<0){base[at+1]=id;q[tl++]=at+1;}
                if(at>=w&&raw[at-w]==lab&&base[at-w]<0){base[at-w]=id;q[tl++]=at-w;}
                if(at+w<n&&raw[at+w]==lab&&base[at+w]<0){base[at+w]=id;q[tl++]=at+w;}}}
        double[] cnt=new double[nb],sL=new double[nb],sA=new double[nb],sB=new double[nb],sR=new double[nb],sG=new double[nb],sBl=new double[nb],sImp=new double[nb],sDen=new double[nb],per=new double[nb];
        for(int i=0;i<n;i++){int l=base[i];if(l<0)continue;int c=p.rgb[i];
            cnt[l]++;sL[l]+=p.l[i];sA[l]+=p.a[i];sB[l]+=p.b[i];sR[l]+=(c>>16)&255;sG[l]+=(c>>8)&255;sBl[l]+=c&255;sImp[l]+=imp[i];sDen[l]+=dens[i];}
        // Region adjacency graph: shared boundary length (mm) and the summed smoothed-Lab difference
        // ACROSS it (a pixel-gradient magnitude would also count change along the boundary, which
        // kept two same-coloured regions apart wherever their seam met an outline).
        float[] Ls=binomial(p.l,p.valid,w,h),As=binomial(p.a,p.valid,w,h),Bs=binomial(p.b,p.valid,w,h);
        HashMap<Long,Integer> index=new HashMap<>();
        double[] elen=new double[Math.max(16,nb*4)],estr=new double[elen.length],ecnt=new double[elen.length];
        int[] ea=new int[elen.length],eb=new int[elen.length];int ne=0;
        // Lead area traced by extractPanes relative to (staircase length x lead/2). A wide inset rounds
        // the pixel staircase off; an inset under one pixel follows it, and the opening of sub-minimum
        // slivers adds a little more. Measured on portrait, animal, vehicle and object at 3..10.37 in
        // (0.83..1.07, saturating once a pixel exceeds the inset); evidence/588 GlassDebug + GlassAb.
        final double vEdge=p.px*p.yScale,hEdge=p.px,stair=.70+.30*Math.min(1.1,p.px/Math.max(.05,o.leadMm*.5));
        for(int y=0;y<h;y++){if((y&31)==0)StyleKit.checkCancelled();
            for(int x=0;x<w;x++){int i=y*w+x,l=base[i];if(l<0)continue;
                for(int k=0;k<4;k++){
                    int xx=x+(k==0?1:k==1?-1:0),yy=y+(k==2?1:k==3?-1:0);double len=(k<2?vEdge:hEdge)*stair;
                    int m=xx<0||yy<0||xx>=w||yy>=h?-1:base[yy*w+xx];
                    if(m==l)continue;
                    per[l]+=len;
                    if(m<0||m<l)continue; // each internal pair once (from the smaller label)
                    long key=((long)l<<32)|m;Integer e=index.get(key);
                    if(e==null){
                        if(ne==elen.length){int c2=ne*2;elen=Arrays.copyOf(elen,c2);estr=Arrays.copyOf(estr,c2);ecnt=Arrays.copyOf(ecnt,c2);ea=Arrays.copyOf(ea,c2);eb=Arrays.copyOf(eb,c2);}
                        e=ne++;index.put(key,e);ea[e]=l;eb[e]=m;}
                    int j2=yy*w+xx;float dl=Ls[i]-Ls[j2],da=As[i]-As[j2],db=Bs[i]-Bs[j2];
                    elen[e]+=len;estr[e]+=Math.sqrt(dl*dl+da*da+db*db);ecnt[e]++;
                }}}
        double gradNorm=percentile(grad,p.valid,.95);
        return new Hierarchy(p,base,nb,cnt,sL,sA,sB,sR,sG,sBl,sImp,sDen,per,Arrays.copyOf(ea,ne),Arrays.copyOf(eb,ne),
            Arrays.copyOf(elen,ne),Arrays.copyOf(estr,ne),Arrays.copyOf(ecnt,ne),gradNorm);
    }

    /** Minimal binary heap of (cost, edge, stamp) with deterministic tie-breaking on the edge id. */
    static final class Heap {
        double[] c=new double[256];int[] e=new int[256],s=new int[256];int size;
        boolean less(int i,int j){return c[i]<c[j]||(c[i]==c[j]&&e[i]<e[j]);}
        void swap(int i,int j){double t=c[i];c[i]=c[j];c[j]=t;int u=e[i];e[i]=e[j];e[j]=u;u=s[i];s[i]=s[j];s[j]=u;}
        void push(double cost,int edge,int stamp){
            if(size==c.length){c=Arrays.copyOf(c,size*2);e=Arrays.copyOf(e,size*2);s=Arrays.copyOf(s,size*2);}
            int i=size++;c[i]=cost;e[i]=edge;s[i]=stamp;
            while(i>0){int q=(i-1)/2;if(!less(i,q))break;swap(i,q);i=q;}
        }
        void pop(){size--;if(size==0)return;c[0]=c[size];e[0]=e[size];s[0]=s[size];int i=0;
            while(true){int l=2*i+1,r=l+1,m=i;if(l<size&&less(l,m))m=l;if(r<size&&less(r,m))m=r;if(m==i)break;swap(i,m);i=m;}}
    }

    static boolean infeasible(double area,double perimeter,double r,double minArea,double minThick){
        // Steiner estimate of the pane area left after the lead inset, and mean width 2A/P.
        return area-perimeter*r+Math.PI*r*r<minArea||2*area/Math.max(1e-6,perimeter)<minThick;
    }

    /** The complete merge sequence of one hierarchy, computed once; every detail level replays a
     * prefix of it, so levels are strictly nested. */
    static final class Plan {
        final int[] into,from;final int merges;final float[] leadAfter;final int nMin,nMax;
        /** Smallest detached region part (cells) that level() keeps as a region of its own: the pane minimum. */
        int keepCells=Integer.MAX_VALUE;
        /** Diagnostics: region count when every pane first became feasible / the lead first met its cap. */
        int liveFeasible=-1,liveLead=-1;
        Plan(int[] into,int[] from,int merges,float[] leadAfter,int nMin,int nMax){
            this.into=into;this.from=from;this.merges=merges;this.leadAfter=leadAfter;this.nMin=nMin;this.nMax=nMax;}
    }

    static Plan plan(Hierarchy hz,Options o){return plan(hz,o,-1);}
    /** {@code stopAt} > 0 continues merging below the plan's minimum (pane-cap retry only). */
    static Plan plan(Hierarchy hz,Options o,int stopAt){
        final int nb=hz.nBase,ne=hz.ea.length;
        double[] n=hz.n.clone(),sL=hz.sL.clone(),sA=hz.sA.clone(),sB=hz.sB.clone(),sImp=hz.sImp.clone(),per=hz.perim.clone();
        double[] elen=hz.elen.clone(),estr=hz.estr.clone(),ecnt=hz.ecnt.clone();
        int[] ea=hz.ea.clone(),eb=hz.eb.clone();int[] stamp=new int[ne];boolean[] dead=new boolean[ne];
        ArrayList<HashMap<Integer,Integer>> adj=new ArrayList<>(nb);
        for(int i=0;i<nb;i++)adj.add(new HashMap<>());
        for(int e=0;e<ne;e++){adj.get(ea[e]).put(eb[e],e);adj.get(eb[e]).put(ea[e],e);}
        // Physical pane test after the lead inset: the Steiner area estimate must meet the pane
        // minimum, and the mean half-width 2A/P (exact for a disc's radius, a strip's full width)
        // must leave a glass core: 0.5 x lead + 0.6 mm.
        final double r=o.leadMm*.5,cell=hz.cellArea,minArea=Math.max(o.minPieceAreaMm2,1f)*1.25,
            // 2A/P is a strip's full width (and a compact pane's inscribed radius): a strip keeps glass only
            // if it is wider than the lead plus the opening that removes sub-minimum slivers (extractPanes).
            minThick=o.leadMm+2*NECK_OPENING*o.minNeckMm+.1;
        boolean[] bad=new boolean[nb];int nBad=0;
        double totalPer=0;
        for(int i=0;i<nb;i++){totalPer+=per[i];bad[i]=infeasible(n[i]*cell,per[i],r,minArea,minThick);if(bad[i])nBad++;}
        Heap heap=new Heap();
        for(int e=0;e<ne;e++)heap.push(mergeCost(hz,n,sL,sA,sB,sImp,estr[e],ecnt[e],ea[e],eb[e],bad),e,0);
        // Just-noticeable merge: two base regions 5 Lab units apart across a weak boundary.
        final double tauVisible=costOf(hz,hz.baseMeanN,hz.baseMeanN,25,.15,.15);
        // Feature merge: a small region 18 L units from a large neighbour across a clear boundary in
        // an important area (an eye, a brow or a mouth against skin). The simplest level stops before
        // the first such merge, within the bounds below.
        final double tauFeature=costOf(hz,hz.baseMeanN*1.5,hz.baseMeanN*30,1.5*18*18,.45,.40);
        final int cap=Math.max(8,o.maxPieces);
        final int floor=(int)Math.round(Math.max(16,Math.min(60,hz.validArea/700.0)));
        int live=nb,nMax=-1,nMin=-1,m=0,diagFeasible=-1,diagLead=-1;
        int[] into=new int[Math.max(1,nb)],from=new int[Math.max(1,nb)];float[] leadAfter=new float[Math.max(1,nb)];
        while(heap.size>0){
            int e=heap.e[0];double cost=heap.c[0];int st=heap.s[0];
            if(dead[e]||st!=stamp[e]){heap.pop();continue;}
            double lead=totalPer*r/hz.validArea;
            if(diagFeasible<0&&nBad==0)diagFeasible=live;if(diagLead<0&&lead<=LEAD_COVERAGE_CAP)diagLead=live;
            if(nMax<0&&nBad==0&&live<=cap&&cost>=tauVisible&&lead<=LEAD_COVERAGE_CAP)nMax=live;
            if(nMin<0&&nMax>0&&nBad==0){
                // Keep a usable slider range whenever the artwork supports one (no dead slider).
                int upper=Math.max(floor,(int)(nMax*.45));if(nMax>=MIN_USEFUL_PANES)upper=Math.min(upper,(int)Math.round(nMax*.6)); // never a dead slider
                if(live<=upper&&(cost>=tauFeature||live<=Math.min(floor,upper)))nMin=live;
            }
            if(nMin>0&&(stopAt<=0||live<=stopAt))break;
            if(live<=1)break;
            heap.pop();
            int a=ea[e],b=eb[e];
            // Survivor: the larger region (ties: smaller id). Deterministic.
            if(n[b]>n[a]||(n[b]==n[a]&&b<a)){int t=a;a=b;b=t;}
            dead[e]=true;live--;
            if(bad[a])nBad--;if(bad[b])nBad--;
            n[a]+=n[b];sL[a]+=sL[b];sA[a]+=sA[b];sB[a]+=sB[b];sImp[a]+=sImp[b];
            double shared=elen[e];per[a]=per[a]+per[b]-2*shared;totalPer-=2*shared;
            into[m]=a;from[m]=b;leadAfter[m]=(float)(totalPer*r/hz.validArea);m++;
            HashMap<Integer,Integer> A=adj.get(a),Bm=adj.get(b);A.remove(b);Bm.remove(a);
            // b's neighbours in id order, so edge reuse is deterministic.
            Integer[] keys=Bm.keySet().toArray(new Integer[0]);Arrays.sort(keys);
            for(Integer nbI:keys){
                int e2=Bm.get(nbI);HashMap<Integer,Integer> N=adj.get(nbI);N.remove(b);
                Integer ex=A.get(nbI);
                if(ex!=null){elen[ex]+=elen[e2];estr[ex]+=estr[e2];ecnt[ex]+=ecnt[e2];dead[e2]=true;}
                else{if(ea[e2]==b)ea[e2]=a;else eb[e2]=a;A.put(nbI,e2);N.put(a,e2);}
            }
            Bm.clear();
            bad[b]=false;bad[a]=infeasible(n[a]*cell,per[a],r,minArea,minThick);if(bad[a])nBad++;
            for(int e2:A.values()){stamp[e2]++;heap.push(mergeCost(hz,n,sL,sA,sB,sImp,estr[e2],ecnt[e2],ea[e2],eb[e2],bad),e2,stamp[e2]);}
        }
        if(nMax<0)nMax=live;
        if(nMin<0||nMin>nMax)nMin=Math.min(nMax,live);
        Plan out=new Plan(into,from,m,leadAfter,nMin,nMax);out.liveFeasible=diagFeasible;out.liveLead=diagLead;
        out.keepCells=(int)Math.max(1,Math.ceil(minArea/cell));return out;
    }

    /** Pane detail 0..1 to a region count: geometric between the image's own minimum and maximum,
     * so each 5 % step changes the pane count by the same ratio (no dead zone, monotonic). */
    static int targetCount(Plan pl,float detail){
        double d=Math.max(0,Math.min(1,detail));
        return (int)Math.round(pl.nMin*Math.pow(pl.nMax/(double)Math.max(1,pl.nMin),d));
    }

    /** Cuts the hierarchy at {@code count} regions by replaying the plan's first merges, then
     * straightens region outlines (Potts/ICM) where the photo does not decide them. */
    static Level level(Hierarchy hz,Plan pl,int count){
        final int nb=hz.nBase;
        int apply=Math.max(0,Math.min(pl.merges,nb-Math.max(1,count)));
        int[] parent=new int[nb];for(int i=0;i<nb;i++)parent[i]=i;
        for(int k=0;k<apply;k++)parent[pl.from[k]]=pl.into[k];
        int[] root=new int[nb];for(int i=0;i<nb;i++){int x=i;while(parent[x]!=x)x=parent[x];root[i]=x;}
        int[] owner=new int[hz.base.length];
        for(int i=0;i<owner.length;i++){int l=hz.base[i];owner[i]=l<0?-1:root[l];}
        owner=smoothBoundaries(hz,owner,nb);
        owner=connectedOwners(hz.p,owner,pl.keepCells);
        int labelSpan=nb;for(int l:owner)if(l>=labelSpan)labelSpan=l+1;
        int[] compact=new int[labelSpan];Arrays.fill(compact,-1);int k=0;
        for(int i=0;i<owner.length;i++){int l=owner[i];if(l<0)continue;if(compact[l]<0)compact[l]=k++;owner[i]=compact[l];}
        return new Level(owner,k,pl.nMin,pl.nMax,count,apply==0?0:pl.leadAfter[apply-1]);
    }

    /** Iterated conditional modes on a Potts model: a boundary pixel moves to a neighbouring region
     * when that lowers (pixel-to-region Lab error) + beta x (disagreeing 8-neighbours). Region
     * outlines that the photo does not determine (flat areas, where base cells left zigzags)
     * straighten; boundaries with real colour contrast stay. Checkerboard order: deterministic and
     * independent of scan direction. Region means are fixed during the passes. */
    static int[] smoothBoundaries(Hierarchy hz,int[] owner,int nb){
        final Pixels p=hz.p;final int w=p.w,h=p.h;final double beta=14;
        double[] cn=new double[nb],cl=new double[nb],ca=new double[nb],cb=new double[nb];
        for(int i=0;i<owner.length;i++){int l=owner[i];if(l<0)continue;cn[l]++;cl[l]+=p.l[i];ca[l]+=p.a[i];cb[l]+=p.b[i];}
        for(int l=0;l<nb;l++)if(cn[l]>0){cl[l]/=cn[l];ca[l]/=cn[l];cb[l]/=cn[l];}
        int[] cur=owner.clone();int[] cand=new int[8];
        for(int pass=0;pass<4;pass++){StyleKit.checkCancelled();
            for(int parity=0;parity<2;parity++){
                int[] next=cur.clone();
                for(int y=1;y<h-1;y++)for(int x=1+((y+parity)&1);x<w-1;x+=2){
                    int i=y*w+x,l=cur[i];if(l<0)continue;
                    int nc=0;boolean edge=false;
                    for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){if(dx==0&&dy==0)continue;
                        int q=cur[i+dy*w+dx];if(q<0){edge=true;continue;}
                        if(q!=l){boolean seen=false;for(int c=0;c<nc;c++)if(cand[c]==q){seen=true;break;}if(!seen)cand[nc++]=q;}}
                    // Never move a pixel next to the Snip edge or the artboard: that outline is fixed.
                    if(nc==0||edge)continue;
                    double best=energy(p,i,l,cur,w,cl,ca,cb,beta);int bl=l;
                    for(int c=0;c<nc;c++){int q=cand[c];double en=energy(p,i,q,cur,w,cl,ca,cb,beta);
                        if(en<best-1e-9||(Math.abs(en-best)<=1e-9&&q<bl&&bl!=l)){best=en;bl=q;}}
                    next[i]=bl;
                }
                cur=next;
            }
        }
        return cur;
    }
    private static double energy(Pixels p,int i,int l,int[] lab,int w,double[] cl,double[] ca,double[] cb,double beta){
        double dl=p.l[i]-cl[l],da=p.a[i]-ca[l],db=p.b[i]-cb[l];
        double e=Math.min(900,1.5*dl*dl+da*da+db*db);
        int dis=0;
        for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){if(dx==0&&dy==0)continue;int q=lab[i+dy*w+dx];if(q>=0&&q!=l)dis++;}
        return e+beta*dis;
    }

    static double costOf(Hierarchy hz,double na,double nb,double dE2,double edge,double imp){
        // Size enters as sqrt of the harmonic size (Ward-like, small specks merge first) but is
        // capped: two large flat regions are compared on colour, not split for being large.
        double size=Math.min(1.6,Math.sqrt((na*nb/(na+nb))/hz.baseMeanN));
        return (dE2+4)*size*(1+2.5*edge)*(1+6*imp);
    }
    /** Merge cost: Lab difference (tone weighted), reduced for small regions, raised by a strong
     * photo boundary between them and by feature importance. Infeasible panes merge first. */
    static double mergeCost(Hierarchy hz,double[] n,double[] sL,double[] sA,double[] sB,double[] sImp,
                            double estr,double ecnt,int a,int b,boolean[] bad){
        double na=n[a],nb=n[b];
        double dL=sL[a]/na-sL[b]/nb,da=sA[a]/na-sA[b]/nb,db=sB[a]/na-sB[b]/nb;
        double c=costOf(hz,na,nb,1.5*dL*dL+da*da+db*db,Math.min(2,(estr/Math.max(1,ecnt))/hz.gradNorm),
            Math.max(sImp[a]/na,sImp[b]/nb));
        if(bad[a]||bad[b])return c/(c+1)-2; // always before any feasible merge, cheapest first
        return c;
    }

    /** Automatic glass colours from the base regions, independent of Pane detail: weighted k-means
     * in Lab with lightness counted 1.5x (tonal structure first) and weights raised by subject-scale
     * feature density, so a face keeps its own skin swatch when background and clothing dominate by
     * area. Deterministic maximin initialisation; output sorted by luma like StyleKit.kmeans. */
    static int[] autoPalette(Hierarchy hz,int k,long seed,float saturationBoost){
        final int n=hz.nBase;if(n==0)throw new IllegalArgumentException("No colours");
        k=Math.max(1,Math.min(k,n));
        float[][] lab=new float[n][];int[] rgb=new int[n];double[] wt=new double[n];
        for(int j=0;j<n;j++){double c=Math.max(1,hz.n[j]);
            rgb[j]=StyleKit.boostSaturation(0xff000000|((int)(hz.sR[j]/c)<<16)|((int)(hz.sG[j]/c)<<8)|(int)(hz.sBl[j]/c),saturationBoost);
            lab[j]=StyleKit.toLab(rgb[j]);double den=hz.sDen[j]/c;wt[j]=hz.n[j]*(.10+3.0*den*den);}
        // Two deterministic starts, keep the lower weighted distortion: maximin (covers distinct hues)
        // and weighted lightness quantiles (covers the tonal range, which carries a face).
        float[][] best=null;int[] own=null;double bestErr=Double.MAX_VALUE;
        for(int start=0;start<2;start++){
            float[][] c=new float[k][];
            if(start==0){
                double[] m=new double[3];double tw=0;for(int j=0;j<n;j++){for(int q=0;q<3;q++)m[q]+=lab[j][q]*wt[j];tw+=wt[j];}
                float[] mean={(float)(m[0]/tw),(float)(m[1]/tw),(float)(m[2]/tw)};
                int first=0;double bd=Double.MAX_VALUE;for(int j=0;j<n;j++){double d=tone(lab[j],mean);if(d<bd){bd=d;first=j;}}
                c[0]=lab[first].clone();double[] d2=new double[n];Arrays.fill(d2,Double.MAX_VALUE);
                for(int i=1;i<k;i++){int pick=0;double far=-1;
                    for(int j=0;j<n;j++){d2[j]=Math.min(d2[j],tone(lab[j],c[i-1]));double sc=d2[j]*wt[j];if(sc>far){far=sc;pick=j;}}
                    c[i]=lab[pick].clone();}
            }else{
                Integer[] ord=new Integer[n];for(int j=0;j<n;j++)ord[j]=j;
                Arrays.sort(ord,(x,y)->x.equals(y)?0:lab[x][0]!=lab[y][0]?Float.compare(lab[x][0],lab[y][0]):Integer.compare(x,y));
                double tw=0;for(double v:wt)tw+=v;double acc=0;int bin=0;double[][] sm=new double[k][3];double[] sw=new double[k];
                for(int t=0;t<n;t++){int j=ord[t];bin=Math.min(k-1,(int)(acc/tw*k));acc+=wt[j];sw[bin]+=wt[j];for(int q=0;q<3;q++)sm[bin][q]+=lab[j][q]*wt[j];}
                for(int i=0;i<k;i++)c[i]=sw[i]>0?new float[]{(float)(sm[i][0]/sw[i]),(float)(sm[i][1]/sw[i]),(float)(sm[i][2]/sw[i])}:lab[ord[Math.min(n-1,i*n/k)]].clone();
            }
            int[] as=new int[n];double err=0;
            for(int it=0;it<20;it++){
                double[][] sum=new double[k][3];double[] sw=new double[k];err=0;
                for(int j=0;j<n;j++){int b2=0;double bb=Double.MAX_VALUE;for(int i=0;i<k;i++){double d=tone(lab[j],c[i]);if(d<bb){bb=d;b2=i;}}
                    as[j]=b2;sw[b2]+=wt[j];err+=bb*wt[j];for(int q=0;q<3;q++)sum[b2][q]+=lab[j][q]*wt[j];}
                for(int i=0;i<k;i++)if(sw[i]>0)for(int q=0;q<3;q++)c[i][q]=(float)(sum[i][q]/sw[i]);
            }
            if(err<bestErr-1e-9){bestErr=err;best=c;own=as;}
        }
        double[][] acc=new double[k][3];double[] aw=new double[k];
        for(int j=0;j<n;j++){int b=own[j];aw[b]+=wt[j];acc[b][0]+=((rgb[j]>>16)&255)*wt[j];acc[b][1]+=((rgb[j]>>8)&255)*wt[j];acc[b][2]+=(rgb[j]&255)*wt[j];}
        ArrayList<Integer> out=new ArrayList<>();
        for(int i=0;i<k;i++)if(aw[i]>0)out.add(0xff000000|((int)Math.round(acc[i][0]/aw[i])<<16)|((int)Math.round(acc[i][1]/aw[i])<<8)|(int)Math.round(acc[i][2]/aw[i]));
        out.sort(Comparator.comparingInt(StyleKit::luma255));
        int[] r=new int[out.size()];for(int i=0;i<r.length;i++)r[i]=out.get(i);return r;
    }
    private static double tone(float[] a,float[] b){double l=a[0]-b[0],p=a[1]-b[1],q=a[2]-b[2];return 1.5*l*l+p*p+q*q;}

    /** Swatch per pane with hierarchical hysteresis, top-down through the merge tree. Every region at
     * the plan's simplest level takes its own best swatch. Going finer, each split region keeps its
     * parent's swatch unless its own best swatch is clearly closer (by more than INHERIT_MARGIN in
     * tone-weighted Lab), and the pane itself is checked the same way against its pixel mean. Near-equal
     * swatches then do not flip as Pane detail changes, while a genuinely different feature (an eye,
     * a lip, a lighter forehead) takes its colour once it is split off, and keeps it at finer settings.
     * 588: inheriting only from the simplest level let a large region flip back when it split again
     * (cat forehead light at 95, brown at 100). */
    static final double INHERIT_MARGIN=7;
    static int[] paneSwatches(Hierarchy hz,Plan pl,int[] owner,int n,int target,int[] sizes,int[] regionColors,int[] palette,
                              PhotoSwatchAssociation association,float saturationBoost){
        final int nb=hz.nBase;
        final int applyMin=Math.max(0,Math.min(pl.merges,nb-Math.max(1,pl.nMin)));
        final int cur=Math.max(0,Math.min(pl.merges,nb-Math.max(1,target))),top=Math.max(applyMin,cur);
        double[] ar=new double[nb],ag=new double[nb],ab=new double[nb],an=new double[nb];
        for(int i=0;i<nb;i++){ar[i]=hz.sR[i];ag[i]=hz.sG[i];ab[i]=hz.sBl[i];an[i]=hz.n[i];}
        int[] parent=new int[nb];for(int i=0;i<nb;i++)parent[i]=i;
        for(int k=0;k<top;k++){int a=pl.into[k],b=pl.from[k];ar[a]+=ar[b];ag[a]+=ag[b];ab[a]+=ab[b];an[a]+=an[b];parent[b]=a;}
        float[][] pl2=new float[palette.length][];for(int k=0;k<palette.length;k++)pl2[k]=StyleKit.toLab(palette[k]);
        int[] sw=new int[nb];Arrays.fill(sw,-1);
        for(int i=0;i<nb;i++)if(parent[i]==i&&an[i]>0)sw[i]=association.choose(meanColor(ar[i],ag[i],ab[i],an[i],saturationBoost));
        // Undo the merges between the simplest level and this one, coarse to fine.
        for(int k=top-1;k>=cur;k--){
            int a=pl.into[k],b=pl.from[k],inherited=sw[a];
            ar[a]-=ar[b];ag[a]-=ag[b];ab[a]-=ab[b];an[a]-=an[b];
            sw[b]=inherit(inherited,meanColor(ar[b],ag[b],ab[b],an[b],saturationBoost),association,pl2);
            sw[a]=inherit(inherited,meanColor(ar[a],ag[a],ab[a],an[a],saturationBoost),association,pl2);
        }
        int[] root=new int[nb];for(int i=0;i<nb;i++)parent[i]=i;
        for(int k=0;k<cur;k++)parent[pl.from[k]]=pl.into[k];
        for(int i=0;i<nb;i++){int x=i;while(parent[x]!=x)x=parent[x];root[i]=x;}
        // Majority region of each pane (pixels may have moved by a few px in boundary smoothing; a detached
        // part kept as its own pane belongs to the region it came from).
        HashMap<Long,Integer> votes=new HashMap<>();
        for(int i=0;i<owner.length;i++){int j=owner[i],b=hz.base[i];if(j<0||b<0)continue;votes.merge(((long)j<<32)|root[b],1,Integer::sum);}
        int[] major=new int[n],best=new int[n];Arrays.fill(major,-1);
        for(Map.Entry<Long,Integer> e:votes.entrySet()){int j=(int)(e.getKey()>>>32),a=(int)(long)e.getKey();int v=e.getValue();
            if(v>best[j]||(v==best[j]&&a<major[j])){best[j]=v;major[j]=a;}}
        int[] out=new int[n];
        for(int j=0;j<n;j++){if(sizes[j]<=0)continue;
            out[j]=association.choose(regionColors[j]);
            int a=major[j];if(a<0||sw[a]<0)continue;
            out[j]=inherit(sw[a],regionColors[j],association,pl2);
        }
        return out;
    }
    private static int meanColor(double r,double g,double b,double n,float saturationBoost){
        double c=Math.max(1,n);
        return StyleKit.boostSaturation(0xff000000|((int)(r/c)<<16)|((int)(g/c)<<8)|(int)(b/c),saturationBoost);
    }
    /** {@code inherited} unless the colour's own best swatch is clearly closer. */
    private static int inherit(int inherited,int argb,PhotoSwatchAssociation association,float[][] pl2){
        int own=association.choose(argb);
        if(inherited<0||inherited==own)return own;
        float[] m=StyleKit.toLab(argb);
        return Math.sqrt(tone(m,pl2[inherited]))<=Math.sqrt(tone(m,pl2[own]))+INHERIT_MARGIN?inherited:own;
    }

    /** 588: one bounded entry (soft reference) holding the analysis, base segmentation and merge
     * plan of the last photo/size/lead, so Pane detail changes only replay the plan. The key is the
     * exact working raster (compared in full, not by hash) plus every option the plan depends on. */
    private static final Object CACHE_LOCK=new Object();
    private static java.lang.ref.SoftReference<Cached> cached=new java.lang.ref.SoftReference<>(null);
    static volatile int cacheHits,cacheMisses;
    static final class Cached{
        final Pixels p;final float lead,spacing,minArea;final long seed;final int cap;final Hierarchy hz;final Plan pl;
        /** 592: finest pane layout of this photo, built on first use. */
        GlassGlazing glazing;float glazingNeck,glazingWidth;
        Cached(Pixels p,Options o,Hierarchy hz,Plan pl){this.p=p;lead=o.leadMm;spacing=o.minSpacingMm;minArea=o.minPieceAreaMm2;seed=o.seed;cap=o.maxPieces;this.hz=hz;this.pl=pl;}
        boolean matches(Pixels q,Options o){
            return q.w==p.w&&q.h==p.h&&q.px==p.px&&q.yScale==p.yScale&&o.leadMm==lead&&o.minSpacingMm==spacing&&
                o.minPieceAreaMm2==minArea&&o.seed==seed&&o.maxPieces==cap&&Arrays.equals(q.valid,p.valid)&&Arrays.equals(q.rgb,p.rgb);
        }
    }
    static Cached hierarchyFor(Pixels p,Options o){
        synchronized(CACHE_LOCK){Cached c=cached.get();if(c!=null&&c.matches(p,o)){cacheHits++;return c;}}
        Hierarchy hz=buildHierarchy(p,o);Plan pl=plan(hz,o);Cached c=new Cached(p,o,hz,pl);
        synchronized(CACHE_LOCK){cacheMisses++;cached=new java.lang.ref.SoftReference<>(c);}
        return c;
    }
    static void clearCacheForTest(){synchronized(CACHE_LOCK){cached=new java.lang.ref.SoftReference<>(null);cacheHits=0;cacheMisses=0;}}

    public static StyleKit.Result generate(int[] argb,int w,int h,Options o){
        o.validate();
        if(!Float.isFinite(o.gamma)||o.gamma<=0||!Float.isFinite(o.contrast)||o.contrast<=0)
            throw new IllegalArgumentException("Invalid tone settings");
        // Options apply in RGB before segmentation, seed color matching and
        // glass-palette sampling. Source.tone() changes luminance only and had
        // no effect on this color-driven engine.
        int[] adjusted=argb;
        if(Math.abs(o.gamma-1f)>1e-5f||Math.abs(o.contrast-1f)>1e-5f){
            adjusted=argb.clone();
            for(int i=0;i<adjusted.length;i++){if(((i)&63)==0)CancellationCheckpoint.check();
                if((i&4095)==0)StyleKit.checkCancelled();
                int c=argb[i];
                int r=Math.round(255f*StyleKit.toneCurve(((c>>>16)&255)/255f,o.gamma,o.contrast));
                int g=Math.round(255f*StyleKit.toneCurve(((c>>>8)&255)/255f,o.gamma,o.contrast));
                int b=Math.round(255f*StyleKit.toneCurve((c&255)/255f,o.gamma,o.contrast));
                adjusted[i]=(c&0xff000000)|(r<<16)|(g<<8)|b;
            }
        }
        StyleKit.Source src=new StyleKit.Source(adjusted,w,h,o.allowed,o.widthMm);
        if(!src.anyValid())throw new IllegalArgumentException("No usable pixels");
        Pixels p=new Pixels(src);
        if(p.validCount<12)throw new IllegalArgumentException("Snip is too small for cuttable glass");
        // 588: panes are inset by lead/2 and traced on the p.px working grid. Where two same-colour
        // panes meet at a three-pane junction the traced corners close in, so a thin lead leaves less
        // than the weed gap between them on one sheet. Measured margin over the gap that keeps every
        // sheet clean (evidence/588 lead-floor runs): <= 0.1 mm for cells <= 0.4 mm, 0.2-0.3 mm for
        // 0.63-0.82 mm cells, 0.3-0.4 mm for 0.86-0.87 mm cells and <= 0.3 mm for 1.2-2.2 mm cells;
        // 1.05 mm lead was clean everywhere. Widen a thinner lead to that floor and say so in the
        // summary rather than export a failing sheet.
        final float requestedLead=o.leadMm;
        final float leadFloor=o.minGapMm>0f?(float)Math.ceil((o.minGapMm+Math.min(.45f,.47f*p.px))*100f)/100f:0f;
        o=o.copy();
        if(o.leadMm<leadFloor)o.leadMm=leadFloor;
        // 586: a few regions split in two by the lead inset used to push the pane count just past
        // maxPieces, and the engine then fell back to <= 96 spatial cells (astronaut 11 in: 942 panes
        // at 8 in, 97 at 11 in). Retry the edge-aware segmentation with a proportionally smaller seed
        // budget first; the spatial fallback below remains the last resort.
        // 588: one hierarchy per photo, size and lead; a retry only cuts it at a coarser level.
        Cached entry=hierarchyFor(p,o);Hierarchy hz=entry.hz;
        if(entry.pl.nMax<MIN_USEFUL_PANES)
            throw new IllegalArgumentException("Artwork is too small for Stained Glass at this Lead thickness (only "+Math.max(0,entry.pl.nMax)+
                (entry.pl.nMax==1?" cuttable pane":" cuttable panes")+" fit); enlarge the artwork or reduce Lead thickness");
        StyleKit.Result res=null;ArrayList<float[]> panes=null;StyleKit.Layer[] glass=null;
        int[] owner=null;PhotoSwatchAssociation association=null;Level lv=null;Plan pl=entry.pl;int forced=-1;
        final int[] palette=o.palette!=null&&o.palette.length>0?o.palette.clone():
            autoPalette(hz,o.glassColors,o.seed,o.saturationBoost);
        if(o.glazed)return glazed(src,p,entry,palette,o,requestedLead);
        for(int attempt=0;attempt<4;attempt++){
        if(pl==null||(forced>0&&forced<hz.nBase-pl.merges))pl=plan(hz,o,forced);
        lv=level(hz,pl,forced>0?forced:targetCount(pl,o.detail));
        owner=lv.owner;
        int n=lv.count;
        // Palette is derived from the owner map after connectivity correction.
        double[] rr=new double[n],gg=new double[n],bb=new double[n];int[] sizes=new int[n];
        for(int i=0;i<owner.length;i++)if(owner[i]>=0){
            int j=owner[i],c=p.rgb[i];sizes[j]++;rr[j]+=(c>>16)&255;gg[j]+=(c>>8)&255;bb[j]+=c&255;
        }
        int[] regionColors=new int[n];
        for(int j=0;j<n;j++)if(sizes[j]>0){
            regionColors[j]=StyleKit.boostSaturation(0xff000000|((int)(rr[j]/sizes[j])<<16)|((int)(gg[j]/sizes[j])<<8)|(int)(bb[j]/sizes[j]),o.saturationBoost);
        }
        association=new PhotoSwatchAssociation(
            palette,palette.length,null,src,PhotoSwatchAssociation.PANES);
        int[] paneColors=paneSwatches(hz,pl,owner,n,lv.target,sizes,regionColors,palette,association,o.saturationBoost);
        res=new StyleKit.Result(src.widthMm,src.heightMm);res.paperArgb=o.paperArgb;
        glass=new StyleKit.Layer[palette.length];
        for(int k=0;k<palette.length;k++)glass[k]=new StyleKit.Layer("glass-"+(k+1),palette[k]);
        panes=extractPanes(p,owner,null,paneColors,glass,o);
        if(panes.isEmpty()||panes.size()<=o.maxPieces||n<=8)break;
        // The lead inset split some regions, so the physical pane count exceeds the cap: cut the
        // same hierarchy at a proportionally coarser level (a simplification, not a new layout).
        forced=Math.max(8,Math.min(n-1,(int)Math.floor(n*Math.min(.95,o.maxPieces*.97/panes.size()))));
        }
        StyleKit.Layer lead=new StyleKit.Layer("lead",o.leadArgb);
        if(panes.isEmpty()||panes.size()>o.maxPieces){
            // Do not quietly publish a lead-only file or thousands of
            // disconnected cuts. Preserve the original swatches, but rebuild
            // pane sites with spatial connectivity and a smaller safe budget.
            for(StyleKit.Layer layer:glass)layer.loops.clear();
            owner=connectedOwners(p,spatialOwners(p,refineSites(p,o,o.maxPieces),o.maxPieces));
            int spatialLabels=0;for(int label:owner)spatialLabels=Math.max(spatialLabels,label+1);
            int[] spatialColors=new int[spatialLabels];
            int[] chosenCount=new int[spatialLabels];
            double[] sr=new double[spatialLabels],sg=new double[spatialLabels],sb=new double[spatialLabels];
            for(int i=0;i<owner.length;i++)if(owner[i]>=0){
                int j=owner[i],c=p.rgb[i];chosenCount[j]++;sr[j]+=(c>>16)&255;sg[j]+=(c>>8)&255;sb[j]+=c&255;
            }
            for(int j=0;j<spatialLabels;j++)if(chosenCount[j]>0){
                int c=0xff000000|((int)(sr[j]/chosenCount[j])<<16)|((int)(sg[j]/chosenCount[j])<<8)|(int)(sb[j]/chosenCount[j]);
                spatialColors[j]=association.choose(
                    StyleKit.boostSaturation(c,o.saturationBoost));
            }
            panes=extractPanes(p,owner,null,spatialColors,glass,o);
        }
        if(panes.isEmpty()||panes.size()>o.maxPieces)
            throw new IllegalArgumentException("No cuttable glass panes at this detail and lead width; reduce Lead thickness or increase artwork size");
        if(o.leadMode==LeadMode.CUTOUT){lead.loops.add(StyleKit.rect(0f,0f,src.widthMm,src.heightMm));lead.loops.addAll(panes);}
        else if(o.leadMode==LeadMode.UNDERLAY)lead.loops.add(StyleKit.rect(0f,0f,src.widthMm,src.heightMm));
        if(o.leadMode!=LeadMode.NONE)res.layers.add(lead);
        for(StyleKit.Layer layer:glass)if(!layer.loops.isEmpty())res.layers.add(layer);
        res.summary="Edge-aware stained glass: "+panes.size()+" physical panes, "+palette.length+" glass swatches, lead "+o.leadMode+
            ", detail range "+lv.nMin+".."+lv.nMax+" regions (level "+lv.count+")"+
            (o.leadMm>requestedLead?String.format(java.util.Locale.US,
                "; lead widened from %.2f to %.2f mm to keep a %.2f mm weed gap at this size",requestedLead,o.leadMm,o.minGapMm):"");
        return res;
    }
}
