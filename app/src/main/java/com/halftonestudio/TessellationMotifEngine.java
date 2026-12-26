package com.halftonestudio;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

/**
 * Photo-colored polygon tessellations, designed for opaque stacked vinyl.
 * Only filled, closed polygon loops are exported. No Android dependencies.
 * The base geometry is a shared gapless tiling; insetting creates physical weed gaps.
 * Cairo-type preset is a periodic pentagon-weave approximation, not the
 * mathematically exact dual of the snub-square (3.3.4.3.4) tiling.
 */
public final class TessellationMotifEngine {
    private TessellationMotifEngine() { }
    public static final int SQUARE=0, TRIANGLE=1, HEXAGON=2, TRIHEX=3,
        RHOMBILLE=4, OCTAGON_SQUARE=5, PENTAGON_WEAVE=6, RHOMBITRIHEX=7;
    // IDs 0..7 are persistent project variant IDs: never renumber.
    public static final int TRUNCATED_HEX=8, TRUNCATED_TRIHEX=9,
        SNUB_TRIHEX=10, KISRHOMBILLE=11, TETRAKIS=12,
        ELONGATED_TRIANGLE=13, DELTOIDAL_TRIHEX=14, TRIAKIS=15,
        FLORET_PENTAGON=16, PRISMATIC_PENTAGON=17,
        RUNNING_BOND=18, BASKET_WEAVE=19, HERRINGBONE=20, PYTHAGOREAN=21;
    // IDs 18..21 are retired saved-project variants: leave them unavailable.
    // Seven new photographic reference geometries receive IDs 22..28.
    public static final int INTERLOCKING_BASKET=22, FRAMED_SQUARE=23,
        INTERLOCKING_DUMBBELL=24, TRIANGULAR_RIBBONS=25,
        STEPPED_CROSS=26, DIAMOND_STAR=27, ISOMETRIC_RIBBONS=28;
    // New reference IDs are append-only to preserve saved projects.
    public static final int CROSSHAIR_GRID=29, ROUNDED_HEX_NETWORK=30,
        DIAGONAL_FRAMED_SQUARE=31, CIRCLE_CHAIN_LATTICE=32,
        DIAMOND_ARC_ROSETTE=33, NESTED_HEXAGONS=34,
        INSET_RHOMBUS_CUBES=35, OCTAGON_DIAMOND_LINKS=36;
    // IDs 24, 27, 32, 33 and 36 are retired by user request (Beta 8).
    // Stable tombstones prevent old saved variants from silently changing meaning.
    public static final int ACTIVE_PATTERN_COUNT=22;
    public static final int PATTERN_SLOT_COUNT=OCTAGON_DIAMOND_LINKS+1;
    public static boolean retiredPattern(int pattern){
        return (pattern>=RUNNING_BOND && pattern<=PYTHAGOREAN) ||
            // 592: too few or too thin tiles to carry a face, whatever the Detail.
            pattern==TRUNCATED_HEX || pattern==TRUNCATED_TRIHEX || pattern==STEPPED_CROSS ||
            pattern==CROSSHAIR_GRID || pattern==NESTED_HEXAGONS || pattern==INSET_RHOMBUS_CUBES ||
            pattern==INTERLOCKING_DUMBBELL || pattern==DIAMOND_STAR ||
            pattern==CIRCLE_CHAIN_LATTICE || pattern==DIAMOND_ARC_ROSETTE ||
            pattern==OCTAGON_DIAMOND_LINKS;
    }
    public static boolean selectablePattern(int pattern){
        return pattern>=0 && pattern<PATTERN_SLOT_COUNT && !retiredPattern(pattern);
    }
    public static final String[] PATTERNS={"Square","Equilateral triangles","Hexagon honeycomb",
        "Trihexagonal","Rhombille diamonds","Octagon + square",
        "Pentagonal weave","Rhombitrihexagonal",
        "Truncated hexagonal (3.12.12)","Truncated trihexagonal (4.6.12)",
        "Snub trihexagonal (3.3.3.3.6)","Kisrhombille (30-60-90)",
        "Tetrakis square","Elongated triangular (3.3.3.4.4)",
        "Deltoidal trihexagonal","Triakis triangular","Floret pentagonal",
        "Prismatic pentagonal","Running bond","Basket weave","Herringbone",
        "Pythagorean squares", "Interlocking Basketweave", "Framed Square Lattice",
        "Interlocking Dumbbells", "Triangular Ribbon Weave", "Stepped Cross Interlock",
        "Diamond Star Lattice", "Isometric Ribbon Cubes",
        "Crosshair Grid", "Rounded Hexagon Network", "Diagonal Framed Squares",
        "Circle Chain Lattice", "Diamond Arc Rosette", "Nested Hexagon Frames",
        "Inset Rhombus Cubes", "Octagon Diamond Links"};
    // Reserved legacy motif IDs: old project JSON may still contain an index.
    // They no longer select shapes or consume a dedicated physical sheet.
    /** Count of reserved legacy motif IDs accepted when reading old project JSON. */
    public static final int LEGACY_MOTIF_COUNT=8;
    @Deprecated public static final String[] MOTIFS={"Photo adaptive","Circles","Diamonds",
        "Hexagons","Stars","Rings","Capsules","Flowers"};
    private static final int GRID_CELLS=2300, MAX_CELLS=3000, MAX_PATHS=4800;
    private static final double ROOT3=Math.sqrt(3.0);

    public static final class Options {
        public float widthMm=152.4f, minimumMm=.254f, gapMm=.22f;
        public int detail=85, pattern=TRIHEX, motif=0, layerCount=8;
        // The two legacy fields are accepted for compatibility; neither enables motifs.
        public boolean solidBase=true, extraMotifs=false;
        public int[] palette={0xff251d23,0xff6a403a,0xffad6a55,0xffd7a88b,
            0xfff1d3b9,0xff6b7890,0xff846c89,0xff261e29};
        public int paperArgb=0xfffaf9f5;
        public boolean[] allowed;
        public Options copy(){Options n=new Options();n.widthMm=widthMm;n.minimumMm=minimumMm;
            n.gapMm=gapMm;n.detail=detail;n.pattern=pattern;n.motif=motif;
            n.layerCount=layerCount;n.solidBase=solidBase;n.extraMotifs=extraMotifs;
            n.palette=palette==null?null:palette.clone();n.paperArgb=paperArgb;
            n.allowed=allowed==null?null:allowed.clone();return n;}
        public void validate(){
            if(!Float.isFinite(widthMm)||widthMm<20||widthMm>2000||
                !Float.isFinite(minimumMm)||minimumMm<.10f||minimumMm>20.1f||
                !Float.isFinite(gapMm)||gapMm<.10f||gapMm>20.1f||
                detail<0||detail>100||!selectablePattern(pattern)||
                motif<0||motif>=LEGACY_MOTIF_COUNT||layerCount<2||layerCount>8||
                palette==null||palette.length<layerCount)
                throw new IllegalArgumentException("Invalid tessellation options");
        }
    }

    private static float[] poly(double... xy){float[] f=new float[xy.length];
        for(int i=0;i<xy.length;i++)f[i]=(float)xy[i];return f;}
    private static float[] regular(double x,double y,double radius,int sides,double phase){
        float[] p=new float[sides*2];for(int i=0;i<sides;i++){if(((i)&63)==0)CancellationCheckpoint.check();
            double a=phase+2*Math.PI*i/sides;p[2*i]=(float)(x+radius*Math.cos(a));
            p[2*i+1]=(float)(y+radius*Math.sin(a));}return p;
    }
    private static float signed(float[] p){double sum=0;int n=p.length/2;
        for(int i=0;i<n;i++){if(((i)&63)==0)CancellationCheckpoint.check();int j=(i+1)%n;
            sum+=(double)p[2*i]*p[2*j+1]-(double)p[2*j]*p[2*i+1];}
        return (float)(.5*sum);
    }
    private static float[] reverse(float[] p){int n=p.length/2;float[] q=new float[p.length];
        for(int i=0;i<n;i++){if(((i)&63)==0)CancellationCheckpoint.check();q[2*i]=p[2*(n-i-1)];q[2*i+1]=p[2*(n-i-1)+1];}return q;}
    /** Polygon intersection with the interior of an oriented edge, offset by distance mm. */
    private static float[] halfPlane(float[] p,double ax,double ay,double bx,double by,double inset){
        int n=p.length/2;if(n<3)return new float[0];
        double dx=bx-ax,dy=by-ay, len=Math.hypot(dx,dy);
        if(len<1e-8)return new float[0];double limit=inset*len;
        float[] output=new float[(2*n+2)*2];int out=0;
        double px=p[2*(n-1)],py=p[2*(n-1)+1];
        double pd=dx*(py-ay)-dy*(px-ax)-limit;
        for(int i=0;i<n;i++){if(((i)&63)==0)CancellationCheckpoint.check();
            double x=p[2*i],y=p[2*i+1],d=dx*(y-ay)-dy*(x-ax)-limit;
            if((pd>=0)!=(d>=0)){
                double t=pd/(pd-d);output[out++]=(float)(px+(x-px)*t);
                output[out++]=(float)(py+(y-py)*t);
            }
            if(d>=-1e-6){output[out++]=(float)x;output[out++]=(float)y;}
            px=x;py=y;pd=d;
        }
        return Arrays.copyOf(output,out);
    }
    static float[] inset(float[] src,float mm){
        if(src.length<6)return new float[0];
        float[] oriented=signed(src)<0?reverse(src):src.clone();
        float[] p=oriented;
        for(int i=0,n=oriented.length/2;i<n;i++){if(((i)&63)==0)CancellationCheckpoint.check();
            int j=(i+1)%n;p=halfPlane(p,oriented[2*i],oriented[2*i+1],oriented[2*j],oriented[2*j+1],mm);
            if(p.length<6)return new float[0];
        }
        return p;
    }
    private static float[] clipTo(float[] p,float[] region){
        float[] q=signed(region)<0?reverse(region):region;
        for(int i=0,n=q.length/2;i<n;i++){if(((i)&63)==0)CancellationCheckpoint.check();
            int j=(i+1)%n;
            p=halfPlane(p,q[2*i],q[2*i+1],q[2*j],q[2*j+1],0);
            if(p.length<6)return new float[0];
        }return p;
    }
    private static float[] rect(float x0,float y0,float x1,float y1){return new float[]{x0,y0,x1,y0,x1,y1,x0,y1};}
    private static void append(List<float[]> dest,float[] p,HashSet<String> seen){
        if(p.length<6||Math.abs(signed(p))<.05f)return;
        float cx=0,cy=0;for(int i=0;i<p.length;i+=2){if(((i)&63)==0)CancellationCheckpoint.check();cx+=p[i];cy+=p[i+1];}
        cx/=p.length/2;cy/=p.length/2;
        // Periodic constructions visit shared edges/vertices multiple times.
        String key=p.length+":"+Math.round(cx*1000)+":"+Math.round(cy*1000);
        if(seen.add(key))dest.add(p);
    }
    /** Builds exact periodic triangular / hexagonal / square-lattice tilings. */
    static List<float[]> tiles(int pattern,float w,float h,float unit){
        return GeometryTemplateCache.get(GeometryTemplateCache.key("tess",pattern,w,h,unit),()->buildTiles(pattern,w,h,unit));
    }
    private static List<float[]> buildTiles(int pattern,float w,float h,float unit){
        if(pattern>=CROSSHAIR_GRID)
            return TessellationSecondReferenceLayouts.tiles(pattern,w,h,unit);
        if(pattern>=INTERLOCKING_BASKET)
            return TessellationReferenceLayouts.tiles(pattern,w,h,unit);
        if(pattern>=TRUNCATED_HEX)
            return TessellationExtendedLayouts.tiles(pattern,w,h,unit);
        ArrayList<float[]> out=new ArrayList<>();HashSet<String> seen=new HashSet<>();
        if(pattern==SQUARE||pattern==OCTAGON_SQUARE||pattern==PENTAGON_WEAVE){
            int nx=(int)Math.ceil(w/unit)+2,ny=(int)Math.ceil(h/unit)+2;
            for(int y=-2;y<=ny;y++){
                StyleKit.checkCancelled();
                for(int x=-2;x<=nx;x++){if(((x)&63)==0)CancellationCheckpoint.check();
                    double a=x*unit,b=y*unit,s=unit;
                    if(pattern==SQUARE)append(out,poly(a,b,a+s,b,a+s,b+s,a,b+s),seen);
                    else if(pattern==OCTAGON_SQUARE){
                        double k=s/(2+Math.sqrt(2));
                        append(out,poly(a+k,b,a+s-k,b,a+s,b+k,a+s,b+s-k,
                            a+s-k,b+s,a+k,b+s,a,b+s-k,a,b+k),seen);
                        append(out,poly(a,b-k,a+k,b,a,b+k,a-k,b),seen);
                    }else{
                        // Two edge-matched pentagons per square unit. A convex
                        // classical Cairo pentagon requires a snub-square dual;
                        // this is deliberately a different pentagonal weave.
                        double m=a+s*.5, k=s*.20*(1-2*(y&1));
                        append(out,poly(a,b,m,b,m+k,b+s*.5,m,b+s,a,b+s),seen);
                        append(out,poly(m,b,a+s,b,a+s,b+s,m,b+s,m+k,b+s*.5),seen);
                    }
                }
            }
        }else if(pattern==TRIANGLE){
            double dy=unit*ROOT3*.5;
            int nx=(int)Math.ceil(w/unit)+4,ny=(int)Math.ceil(h/dy)+4;
            for(int row=-3;row<=ny;row++){
                StyleKit.checkCancelled();double y=row*dy, shift=(row&1)*unit*.5;
                for(int col=-3;col<=nx;col++){if(((col)&63)==0)CancellationCheckpoint.check();
                    double x=col*unit+shift;
                    // Triangular lattice edges: two up/down equilateral triangles per parallelogram.
                    double next=x+((row&1)==0?unit*.5:-unit*.5),y2=y+dy;
                    if((row&1)==0){
                        append(out,poly(x,y,x+unit,y,next,y2),seen);
                        append(out,poly(x+unit,y,next+unit,y2,next,y2),seen);
                    }else{
                        append(out,poly(x,y,x+unit,y,next+unit,y2),seen);
                        append(out,poly(x,y,next+unit,y2,next,y2),seen);
                    }
                }
            }
        }else{
            double r=unit,dy=ROOT3*r;
            int nx=(int)Math.ceil(w/(1.5*r))+5,ny=(int)Math.ceil(h/dy)+6;
            double ratio=1/(1+1/ROOT3);
            for(int q=-4;q<=nx;q++){
                StyleKit.checkCancelled();
                for(int row=-4;row<=ny;row++){if(((row)&63)==0)CancellationCheckpoint.check();
                    double cx=1.5*r*q,cy=dy*(row+(q&1)*.5);
                    float[] hex=regular(cx,cy,r,6,0);
                    if(pattern==HEXAGON){append(out,hex,seen);continue;}
                    if(pattern==RHOMBILLE){
                        for(int k=0;k<6;k+=2){if(((k)&63)==0)CancellationCheckpoint.check();int a=k,b=(k+1)%6,c=(k+2)%6;
                            append(out,poly(cx,cy,hex[2*a],hex[2*a+1],
                                hex[2*b],hex[2*b+1],hex[2*c],hex[2*c+1]),seen);}
                        continue;
                    }
                    if(pattern==TRIHEX){
                        float[] small=new float[12];
                        for(int k=0;k<6;k++){if(((k)&63)==0)CancellationCheckpoint.check();int j=(k+1)%6;
                            small[2*k]=.5f*(hex[2*k]+hex[2*j]);
                            small[2*k+1]=.5f*(hex[2*k+1]+hex[2*j+1]);}
                        append(out,small,seen);
                        for(int k=0;k<6;k++){if(((k)&63)==0)CancellationCheckpoint.check();
                            int prev=(k+5)%6,next=(k+1)%6;
                            double vx=hex[2*k],vy=hex[2*k+1];
                            append(out,poly((vx+hex[2*prev])*.5,(vy+hex[2*prev+1])*.5,
                                (vx+hex[2*next])*.5,(vy+hex[2*next+1])*.5,
                                vx+(vx-cx)*.5,vy+(vy-cy)*.5),seen);
                        }
                    }else if(pattern==RHOMBITRIHEX){
                        float[] small=new float[12];
                        for(int k=0;k<6;k++){if(((k)&63)==0)CancellationCheckpoint.check();
                            small[2*k]=(float)(cx+ratio*(hex[2*k]-cx));
                            small[2*k+1]=(float)(cy+ratio*(hex[2*k+1]-cy));
                        }
                        append(out,small,seen);
                        for(int k=0;k<6;k++){if(((k)&63)==0)CancellationCheckpoint.check();
                            int next=(k+1)%6;
                            double angle=(k+.5)*Math.PI/3;
                            double ox=cx+ROOT3*r*Math.cos(angle),oy=cy+ROOT3*r*Math.sin(angle);
                            append(out,poly(small[2*k],small[2*k+1],small[2*next],small[2*next+1],
                                ox+ratio*(hex[2*next]-ox),oy+ratio*(hex[2*next+1]-oy),
                                ox+ratio*(hex[2*k]-ox),oy+ratio*(hex[2*k+1]-oy)),seen);
                            double angPrev=(k-.5)*Math.PI/3;
                            double o2x=cx+ROOT3*r*Math.cos(angPrev),o2y=cy+ROOT3*r*Math.sin(angPrev);
                            double vx=hex[2*k],vy=hex[2*k+1];
                            append(out,poly(small[2*k],small[2*k+1],
                                ox+ratio*(vx-ox),oy+ratio*(vy-oy),
                                o2x+ratio*(vx-o2x),o2y+ratio*(vy-o2y)),seen);
                        }
                    }
                }
            }
        }
        return out;
    }
    private static float[] bounds(float[] p){float x0=Float.POSITIVE_INFINITY,y0=x0,x1=-x0,y1=-x0;
        for(int i=0;i<p.length;i+=2){if(((i)&63)==0)CancellationCheckpoint.check();x0=Math.min(x0,p[i]);y0=Math.min(y0,p[i+1]);
            x1=Math.max(x1,p[i]);y1=Math.max(y1,p[i+1]);}
        return new float[]{x0,y0,x1,y1};}
    private static float centroid(float[] p,boolean horizontal){double s=0;for(int i=horizontal?0:1;i<p.length;i+=2)s+=p[i];return (float)(s/(p.length/2));}
    private static int photoRgb(StyleKit.Source s,float[] polygon,float detailEmphasis){
        float[] box=bounds(polygon);
        int color=sampleTile(s,polygon,box,7,detailEmphasis);
        if(color!=0)return color;
        float x=centroid(polygon,true),y=centroid(polygon,false);
        return s.validAt(x,y)?s.colorAt(x,y):0;
    }
    /** Existing layouts retain their original uniform area mean. Reference motifs use a mild
     * centre-weighted area sample to preserve eyes, mouth and other localized contrast without
     * dithering or changing a user's chosen palette. Samples outside the Snip or the polygon
     * never influence tone (including at the page perimeter). Returns 0 with no sample. */
    private static int sampleTile(StyleKit.Source s,float[] polygon,float[] box,int n,float detailEmphasis){
        final boolean cluster=TessellationTuning.CLUSTER_EDGES;
        float[] lum=cluster?new float[n*n]:null;int[] rgb=cluster?new int[n*n]:null;float[] wt=cluster?new float[n*n]:null;
        int count=0;
        double r=0,g=0,b=0,weightTotal=0;
        final double mid=(n-1)/2.0,half=n/2.0;
        for(int y=0;y<n;y++)for(int x=0;x<n;x++){
            if((x&63)==0)CancellationCheckpoint.check();
            float px=box[0]+(x+.5f)/n*(box[2]-box[0]);
            float py=box[1]+(y+.5f)/n*(box[3]-box[1]);
            if(px<0||py<0||px>=s.widthMm||py>=s.heightMm||
                !s.validAt(px,py)||!MaskedFacetClipper.inside(polygon,px,py))continue;
            int color=s.colorAt(px,py);
            double dx=(x-mid)/half,dy=(y-mid)/half;
            double weight=1.0+1.5*detailEmphasis*Math.max(0,1.0-(dx*dx+dy*dy));
            r+=((color>>>16)&255)*weight;
            g+=((color>>>8)&255)*weight;
            b+=(color&255)*weight;
            weightTotal+=weight;
            if(cluster){rgb[count]=color;wt[count]=(float)weight;
                lum[count]=(.2126f*((color>>>16)&255)+.7152f*((color>>>8)&255)+.0722f*(color&255))/255f;count++;}
        }
        if(weightTotal==0)return 0;
        if(cluster&&count>=6){int c=dominantTone(rgb,lum,wt,count);if(c!=0)return c;}
        return 0xff000000|((int)(r/weightTotal)<<16)|
            ((int)(g/weightTotal)<<8)|(int)(b/weightTotal);
    }
    /** Two-tone split on luminance (deterministic 2-means). A tile straddling a strong photo
     * edge takes the color of its larger side rather than the muddy average; ordinary tiles
     * return 0 (keep the mean). */
    private static int dominantTone(int[] rgb,float[] lum,float[] wt,int count){
        float lo=Float.POSITIVE_INFINITY,hi=Float.NEGATIVE_INFINITY;
        for(int i=0;i<count;i++){lo=Math.min(lo,lum[i]);hi=Math.max(hi,lum[i]);}
        if(hi-lo<TessellationTuning.CLUSTER_SPLIT)return 0;
        float c0=lo,c1=hi;
        for(int it=0;it<6;it++){
            double s0=0,w0=0,s1=0,w1=0;
            for(int i=0;i<count;i++){if(Math.abs(lum[i]-c0)<=Math.abs(lum[i]-c1)){s0+=lum[i]*wt[i];w0+=wt[i];}else{s1+=lum[i]*wt[i];w1+=wt[i];}}
            if(w0==0||w1==0)return 0;
            c0=(float)(s0/w0);c1=(float)(s1/w1);
        }
        if(c1-c0<TessellationTuning.CLUSTER_SPLIT)return 0;
        double r=0,g=0,b=0,w=0,wOther=0;
        double w0=0,w1=0;
        for(int i=0;i<count;i++){if(Math.abs(lum[i]-c0)<=Math.abs(lum[i]-c1))w0+=wt[i];else w1+=wt[i];}
        boolean darkSide=w0>=w1;
        for(int i=0;i<count;i++){
            boolean dark=Math.abs(lum[i]-c0)<=Math.abs(lum[i]-c1);
            if(dark!=darkSide){wOther+=wt[i];continue;}
            int c=rgb[i];r+=((c>>>16)&255)*wt[i];g+=((c>>>8)&255)*wt[i];b+=(c&255)*wt[i];w+=wt[i];
        }
        if(w<=0)return 0;
        return 0xff000000|((int)(r/w)<<16)|((int)(g/w)<<8)|(int)(b/w);
    }
    /** The two sides of a convex tile that lies across a photo edge, or null. Both must stay weedable. */
    private static float[][] splitAtEdge(StyleKit.Source s,float[] tile,Options o){
        final int m=11;float[] b=bounds(tile),X=new float[m*m],Y=new float[m*m],L=new float[m*m];int n=0;float lo=1,hi=0;
        if(Math.abs(signed(tile))<3.2f*TessellationTuning.WEED_AREA_MM2)return null;
        for(int y=0;y<m;y++)for(int x=0;x<m;x++){float px=b[0]+(x+.5f)/m*(b[2]-b[0]),py=b[1]+(y+.5f)/m*(b[3]-b[1]);
            if(px<0||py<0||px>=s.widthMm||py>=s.heightMm||!s.validAt(px,py)||!MaskedFacetClipper.inside(tile,px,py))continue;
            int c=s.colorAt(px,py);float l=(.2126f*((c>>>16)&255)+.7152f*((c>>>8)&255)+.0722f*(c&255))/255f;X[n]=px;Y[n]=py;L[n++]=l;lo=Math.min(lo,l);hi=Math.max(hi,l);}
        if(n<20||hi-lo<TessellationTuning.EDGE_SPLIT)return null;
        float c0=lo,c1=hi;for(int it=0;it<5;it++){double a=0,d=0;int na=0;for(int i=0;i<n;i++)if(L[i]-c0<=c1-L[i]){a+=L[i];na++;}else d+=L[i];if(na==0||na==n)return null;c0=(float)(a/na);c1=(float)(d/(n-na));}
        if(c1-c0<TessellationTuning.EDGE_SPLIT)return null;
        double ax=0,ay=0,dx=0,dy=0;int na=0;for(int i=0;i<n;i++)if(L[i]-c0<=c1-L[i]){ax+=X[i];ay+=Y[i];na++;}else{dx+=X[i];dy+=Y[i];}
        if(na<n*.2||na>n*.8)return null;
        ax/=na;ay/=na;dx/=n-na;dy/=n-na;double ux=dx-ax,uy=dy-ay,len=Math.hypot(ux,uy);if(len<.22*Math.max(b[2]-b[0],b[3]-b[1]))return null;ux/=len;uy/=len;
        // The straight cut that leaves the fewest samples on the wrong side.
        double best=0;int wrong=Integer.MAX_VALUE;
        for(int k=1;k<16;k++){double at=-len*.5+len*2*k/16;int w=0;for(int i=0;i<n;i++)if(((X[i]-ax)*ux+(Y[i]-ay)*uy>at)!=(L[i]-c0>c1-L[i]))w++;if(w<wrong){wrong=w;best=at;}}
        if(wrong>n*.2)return null;
        double cx=ax+ux*best,cy=ay+uy*best;
        float[] p=halfPlane(tile,cx,cy,cx-uy,cy+ux,0),q=halfPlane(tile,cx,cy,cx+uy,cy-ux,0);
        for(float[] side:new float[][]{p,q}){if(side.length<6)return null;float[] cut=inset(side,o.gapMm*.55f);if(cut.length<6||Math.abs(signed(cut))<TessellationTuning.WEED_AREA_MM2||VinylEngine.tinyPiece(cut,Math.max(o.minimumMm,.6f)))return null;}
        if(signed(p)*signed(tile)<0)p=reverse(p);if(signed(q)*signed(tile)<0)q=reverse(q);
        return new float[][]{p,q};
    }
    private static void addMaskClipped(StyleKit.Layer layer,float[] polygon,StyleKit.Source src){
        addMaskClipped(layer,polygon,src,0f);
    }
    /** Pieces narrower than the cut minimum (edge slivers from the page or
     * Snip clip, very small tiles) can be neither cut nor weeded: skip them. */
    private static void addMaskClipped(StyleKit.Layer layer,float[] polygon,StyleKit.Source src,float minimumMm){
        addMaskClipped(layer,polygon,src,minimumMm,0f);
    }
    private static void addMaskClipped(StyleKit.Layer layer,float[] polygon,StyleKit.Source src,float minimumMm,float minimumAreaMm2){
        if(polygon.length<6||Math.abs(signed(polygon))<.015)return;
        if(VinylStyleSuite.fullyInside(polygon,src)){
            if(minimumMm<=0||!VinylEngine.tinyPiece(polygon,minimumMm))layer.loops.add(polygon);
            return;
        }
        for(float[] piece:MaskedFacetClipper.intersect(polygon,src))
            if((minimumMm<=0||cuttableEdgePiece(piece,minimumMm))&&Math.abs(signed(piece))>=minimumAreaMm2)layer.loops.add(piece);
    }
    /** A silhouette-clipped piece is re-traced on the photo grid; keep it only
     * if it is, on its own, a cuttable piece of vinyl (no sub-minimum neck). */
    private static boolean cuttableEdgePiece(float[] piece,float minimumMm){
        if(VinylEngine.tinyPiece(piece,minimumMm))return false;
        StyleKit.Result one=new StyleKit.Result(1f,1f);
        StyleKit.Layer layer=new StyleKit.Layer("edge piece",0);
        layer.loops.add(piece);one.layers.add(layer);
        try{return StyleCutGeometryPreflight.inspect(one,minimumMm,minimumMm,1).isEmpty();}
        catch(IllegalArgumentException invalid){return false;}
    }
    public static StyleKit.Result generate(int[] argb,int w,int h,Options opts){
        return generate(argb,w,h,opts,null);
    }
    /** Opt-in host diagnostics; the production geometry and budgets remain identical. */
    static StyleKit.Result generate(int[] argb,int w,int h,Options opts,TessellationDiagnostics diagnostics){
        if(diagnostics!=null)diagnostics.reset();
        if(opts==null)throw new IllegalArgumentException("Options required");opts.validate();Options o=opts.copy();
        StyleKit.Source src=new StyleKit.Source(argb,w,h,o.allowed,o.widthMm);
        if(!src.anyValid())throw new IllegalArgumentException("No visible subject");
        StyleKit.Result res=new StyleKit.Result(src.widthMm,src.heightMm);res.paperArgb=o.paperArgb;
        for(int i=0;i<o.layerCount;i++)res.layers.add(new StyleKit.Layer(
            i==0&&o.solidBase&&o.layerCount>=2?"tessellation-base-1":"tessellation-color-"+(i+1),o.palette[i]));
        boolean base=o.solidBase&&o.layerCount>=2;
        // Every non-base sheet is photographic tile color. Older project motif
        // selections are deliberately ignored rather than stealing a color sheet.
        TessellationToneMapper tonalMapper=new TessellationToneMapper(src,o,base);
        if(base)res.layers.get(0).loops.addAll(VinylStyleSuite.subjectLoops(src));
        // The reference patterns are built from macrocells with 2..9 small
        // pieces each. Beta 5 counted Detail against the sub-cell pitch, so
        // even at 100 the photographed face had only ~100..500 actual pieces.
        // Increase their density progressively, but preserve legacy tessellation
        // geometry, the 0..100 slider contract, physical millimetre dimensions,
        // and the existing 2300-cell/4800-path hard safety budgets.
        final boolean reference=o.pattern>=INTERLOCKING_BASKET;
        final float fractionalDetail=o.detail/100f;
        final float densityBoost=reference?1f+.90f*fractionalDetail:
            1f+.90f*fractionalDetail*(TessellationTuning.classicDensityBoost(o.pattern)?TessellationTuning.LEGACY_DENSITY:0f);
        float across=(10f+21f*fractionalDetail)*densityBoost;
        // 584: a larger sheet carries proportionally more physical tiles at the same Detail;
        // never fewer than 583 (factor >= 1). The 2.6 mm floor and both budgets still apply.
        across*=(float)Math.max(1.0,Math.pow(o.widthMm/203.2,TessellationTuning.SIZE_EXPONENT));
        float unit=Math.max(2.6f,o.widthMm/across);
        if(!reference){
            // Never coarser than 583 actually rendered (including its full-canvas budget loop);
            // finer only while every tile family survives the inset at a weedable size.
            float unit583=legacyUnit583(o.pattern,src.widthMm,src.heightMm,o.widthMm,fractionalDetail);
            float worstMargin=o.gapMm*.5f+.34f*o.gapMm*.24f+src.mmPerPx*.75f;
            float floor=(worstMargin+TessellationTuning.FEATURE_HALF_WIDTH_MM)/smallestInradiusPerUnit(o.pattern);
            unit=Math.max(unit,Math.min(unit583,floor));
        }
        final boolean subjectBudget=reference||TessellationTuning.SUBJECT_BUDGET;
        List<float[]> cells=null;
        for(int tryNum=0;tryNum<9;tryNum++){
            StyleKit.checkCancelled();cells=tiles(o.pattern,src.widthMm,src.heightMm,unit);
            int visible=0;
            for(float[] candidate:cells){CancellationCheckpoint.check();
                float[] b=bounds(candidate);
                if(b[2]>0 && b[0]<src.widthMm && b[3]>0 && b[1]<src.heightMm &&
                   // A silhouette covering 30% of the canvas should not lose
                   // 70% of the available detail budget to empty background.
                   // Legacy layouts keep the exact old full-canvas budget.
                   (!subjectBudget || photoRgb(src,candidate,reference?fractionalDetail:0f)!=0))visible++;
            }
            if(visible<=GRID_CELLS-40)break;
            // Preserve all cells by reducing density globally. Never truncate
            // the bottom-right of the portrait at the cut-piece ceiling.
            unit*=Math.max(1.08f,(float)Math.sqrt(visible/(double)(GRID_CELLS-80))*1.05f);
        }
        float[] page=rect(.05f,.05f,src.widthMm-.05f,src.heightMm-.05f);
        int used=0;
        // M10: some tilings emit the same cell twice at a period seam (same polygon, another start
        // vertex), which became two overlapping cut paths on one sheet at 11 in. Keep the first.
        java.util.HashSet<String> seen=new java.util.HashSet<>();
        for(float[] raw:cells){CancellationCheckpoint.check();
            if(!seen.add(cellKey(raw))){
                if(diagnostics!=null)diagnostics.record(TessellationDiagnostics.Outcome.DUPLICATE,0);
                continue;
            }
            if((used&63)==0)StyleKit.checkCancelled();
            float[] cropped=clipTo(raw,page);
            if(cropped.length<6||Math.abs(signed(cropped))<o.minimumMm*o.minimumMm*3){
                if(diagnostics!=null)diagnostics.record(TessellationDiagnostics.Outcome.PAGE_REJECTED,0);
                continue;
            }
            final boolean concave=o.pattern==INTERLOCKING_DUMBBELL ||
                o.pattern==STEPPED_CROSS || o.pattern==DIAMOND_STAR ||
                o.pattern==CROSSHAIR_GRID || o.pattern==DIAMOND_ARC_ROSETTE;
            // 592: a tile lying across a clear edge of the photo is cut in two along that edge, so
            // outlines, eyes and mouths keep their shape inside the pattern.
            float[][] parts=concave||used>MAX_CELLS-2?null:splitAtEdge(src,cropped,o);
            for(int part=0;part<(parts==null?1:2);part++){
            if(parts!=null)cropped=parts[part];
            int color=photoRgb(src,cropped,reference?fractionalDetail:0f);
            if(color==0){
                if(diagnostics!=null)diagnostics.record(TessellationDiagnostics.Outcome.NO_SAMPLE,0);
                continue;
            }
            float baseLuma=(.2126f*((color>>>16)&255)+.7152f*((color>>>8)&255)+.0722f*(color&255))/255f;
            int layer=tonalMapper.select(color);
            if(layer==TessellationToneMapper.BASE){ // expose matching solid-base vinyl
                if(diagnostics!=null)diagnostics.record(TessellationDiagnostics.Outcome.BASE,0);
                continue;
            }
            // Keep a real edge-parallel physical gap. Short smooth regions show more base color,
            // while important features keep large photo-colored cells.
            float margin=o.gapMm*.5f + Math.max(0,.34f-baseLuma)*o.gapMm*.24f;
            float[] tile=concave
                ? TessellationReferenceLayouts.insetConcave(cropped,margin)
                : inset(cropped,margin);
            // A tile crossing the Snip/silhouette edge is re-traced on the photo
            // pixel grid, which can move its edges by up to half a pixel and
            // eat the weed gap to its neighbour. Pull such tiles in further.
            if(tile.length>=6&&!VinylStyleSuite.fullyInside(tile,src)){
                float extra=margin+src.mmPerPx*.75f;
                tile=concave?TessellationReferenceLayouts.insetConcave(cropped,extra):inset(cropped,extra);
            }
            if(tile.length<6||Math.abs(signed(tile))<Math.max(o.minimumMm*o.minimumMm*3,TessellationTuning.WEED_AREA_MM2)){
                if(diagnostics!=null)diagnostics.record(TessellationDiagnostics.Outcome.INSET_REJECTED,0);
                continue;
            }
            StyleKit.Layer target=res.layers.get(layer);
            int before=target.loops.size();
            addMaskClipped(target,tile,src,o.minimumMm,TessellationTuning.WEED_AREA_MM2);used++;
            if(diagnostics!=null){
                int pieces=target.loops.size()-before;
                diagnostics.record(pieces==0?TessellationDiagnostics.Outcome.CLIP_EMPTY:
                    TessellationDiagnostics.Outcome.EMITTED,pieces);
            }
            if(used>MAX_CELLS)
                throw new IllegalArgumentException("Tessellation exceeds cell budget; reduce Detail");
            }
        }
        // Bound each physical SVG sheet; never publish an incomplete excess-path cut sheet.
        for(StyleKit.Layer l:res.layers)if(l.loops.size()>MAX_PATHS)
            throw new IllegalArgumentException("Tessellation exceeds cut limit; reduce Detail");
        res.summary="Tessellation Portrait: "+PATTERNS[o.pattern]+", "+used+
            " photo-colored tiles, "+o.layerCount+" sheets";
        return res;
    }
    /** The unit build 583 settled on for a classic layout: its Detail pitch, then its budget loop
     * that counted every on-canvas cell (bounds only). */
    private static float legacyUnit583(int pattern,float w,float h,float widthMm,float fractionalDetail){
        float unit=Math.max(2.6f,widthMm/(10f+21f*fractionalDetail));
        for(int tryNum=0;tryNum<9;tryNum++){
            StyleKit.checkCancelled();List<float[]> cells=tiles(pattern,w,h,unit);
            int visible=0;
            for(float[] c:cells){CancellationCheckpoint.check();float[] b=bounds(c);
                if(b[2]>0&&b[0]<w&&b[3]>0&&b[1]<h)visible++;}
            if(visible<=GRID_CELLS-40)break;
            unit*=Math.max(1.08f,(float)Math.sqrt(visible/(double)(GRID_CELLS-80))*1.05f);
        }
        return unit;
    }
    private static final float[] INRADIUS_PER_UNIT=new float[PATTERN_SLOT_COUNT];
    /** Largest inset distance (per unit length) that the pattern's smallest convex tile survives,
     * measured once on a sample patch with the production inset. Deterministic and cached. */
    static synchronized float smallestInradiusPerUnit(int pattern){
        if(INRADIUS_PER_UNIT[pattern]>0f)return INRADIUS_PER_UNIT[pattern];
        final float unit=10f,size=200f;float best=Float.POSITIVE_INFINITY;
        for(float[] t:buildTiles(pattern,size,size,unit)){
            float[] b=bounds(t);if(b[0]<20||b[1]<20||b[2]>size-20||b[3]>size-20)continue;
            float lo=0f,hi=unit*2f;
            for(int i=0;i<22;i++){float mid=(lo+hi)*.5f;if(inset(t,mid).length>=6)lo=mid;else hi=mid;}
            if(lo>1e-4f)best=Math.min(best,lo);
        }
        float ratio=Float.isFinite(best)?best/unit:.05f;
        INRADIUS_PER_UNIT[pattern]=ratio;return ratio;
    }
    /** Rotation- and direction-invariant key of a cell polygon at 0.001 mm resolution. */
    static String cellKey(float[] p){
        int n=p.length/2;long[] q=new long[n];
        for(int i=0;i<n;i++)q[i]=(Math.round(p[2*i]*1000.0)<<32)^(Math.round(p[2*i+1]*1000.0)&0xffffffffL);
        long[] sorted=q.clone();java.util.Arrays.sort(sorted);
        StringBuilder b=new StringBuilder(n*12);for(long v:sorted)b.append(v).append(',');
        return b.toString();
    }
}
