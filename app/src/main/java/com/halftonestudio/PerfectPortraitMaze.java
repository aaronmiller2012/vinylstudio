package com.halftonestudio;

import java.util.*;
import java.util.concurrent.CancellationException;

/**
 * Deterministic, Android-free photographic maze engines (build 570). All dimensions are millimetres.
 *
 * <p>Pipeline: (1) mask-aware photo analysis and a cleaned geometry domain ({@link MazeImageField});
 * (2) a style-specific lattice generated <i>inside</i> that domain with physical clearance; (3) a
 * style-specific perfect spanning tree per connected domain component; (4) accessible entrance and
 * exit on the domain boundary; (5) tone-driven passage widths capped by every physical clearance;
 * (6) the vinyl walls are traced once, as smooth closed contours, from a signed distance field
 * ({@link MazeContourTracer}). Preview, measurement, reference SVG and cut export use these loops.
 *
 * <p>Styles (IDs 53–60 keep their saved identities):
 * <ul><li>PORTRAIT – orthogonal grid, Kruskal with photographic edge-aware weights, square passages;</li>
 * <li>ORGANIC – density-adaptive centroidal point lattice, growing-tree carving with tonal and
 * directional momentum, filleted round corridors;</li>
 * <li>HIDDEN – the unique solution traces the photograph's dark regions (2×2 block backbone);</li>
 * <li>GEOMETRIC – edge-aware recursive division: long architectural walls placed on photo edges;</li>
 * <li>CONTOUR – flow-field routing: corridors follow the photograph's isophotes (structure tensor);</li>
 * <li>VORONOI_INSPIRED – irregular polygonal rooms with tone-weighted walls and doorways;</li>
 * <li>VORTEX – polar (theta) maze with a twisted spiral lattice; the finish is the centre;</li>
 * <li>MULTILAYER – PORTRAIT topology with rounded corridors over a domain-shaped base sheet.</li></ul>
 * Every non-VORTEX component has exactly two exterior openings; every component is a tree, so the
 * solution is unique. Components too small to hold a maze stay solid vinyl and are reported.
 */
public final class PerfectPortraitMaze {
    private PerfectPortraitMaze() {}
    public enum Mode { PORTRAIT, ORGANIC, HIDDEN, GEOMETRIC, CONTOUR, VORONOI_INSPIRED, VORTEX, MULTILAYER }
    static final int MAX_NODES=24000, MIN_COMPONENT=6;
    /** Raster/simplification tolerance folded into every physical floor. */
    static final double TOL=.04;

    public static final class Options {
        public Mode mode=Mode.PORTRAIT;
        public double widthMm=279.4, minWallMm=.254, minPassageMm=.8;
        public int detail=85, difficulty=2;
        /** Local-contrast / feature emphasis 0..100. */
        public int contrast=60;
        /** Start/finish marker size 0 (plain openings) .. 3 (large). */
        public int markerSize=2;
        public long seed=566L;
        /** Certification retry level 0..2 (set by the suite adapter when the shared cut inspector flags the
         * first result): extra wall/passage margin, plain markers (≥1) and no corridor fillet (2). */
        public int safety=0;
        /** Coarse lattice for picker thumbnails (never used for cut export). */
        public boolean thumbnail=false;
        /** M10 manual endpoints: requested start / finish positions in normalised artwork coordinates
         * (0..1 across width and height), or NaN for automatic placement (the default). Each request is
         * snapped to the nearest eligible exit of the largest maze region (a clear corridor to the outer
         * exterior, clear of the other opening). Vortex ignores the finish (its finish is the centre);
         * Hidden ignores both (its adjacent start and finish are part of the puzzle). */
        public double startX=Double.NaN,startY=Double.NaN,finishX=Double.NaN,finishY=Double.NaN;
        boolean manualStart(){return Double.isFinite(startX)&&Double.isFinite(startY);}
        boolean manualFinish(){return Double.isFinite(finishX)&&Double.isFinite(finishY);}
    }

    // ------------------------------------------------------------------ result

    public static final class Result {
        public final double widthMm,heightMm,wallFloorMm,passageFloorMm,pitchMm;
        public final int columns,rows,start,finish;
        public final Mode mode;
        private final double[] nx,ny,radius;
        private final int[] treeA,treeB;
        private final int[] componentOf;
        private final int[][] routes;           // per component: node path start→finish
        private final float[][] solutions;      // per component: polyline incl. openings
        private final float[][] markers;        // per component: sx,sy,dx,dy,fx,fy,dx,dy,startR,finishR
        private final List<float[]> walls,domain;
        private final boolean rectangular;
        final int droppedComponents,droppedNodes;
        final long buildMs;
        /** M10: shared cut-inspector outcome set by the suite adapter for final renders (null: draft / not inspected). */
        PortraitMazeSuiteAdapter.Certification certification;
        private Result(Mode mode,double w,double h,double wall,double pass,double pitch,int cols,int rows,
                       double[] x,double[] y,double[] r,int[] ta,int[] tb,int[] comp,int[][] routes,float[][] sol,float[][] mk,
                       List<float[]> walls,List<float[]> domain,boolean rect,int dropC,int dropN,long ms){
            this.mode=mode;widthMm=w;heightMm=h;wallFloorMm=wall;passageFloorMm=pass;pitchMm=pitch;columns=cols;this.rows=rows;
            nx=x;ny=y;radius=r;treeA=ta;treeB=tb;componentOf=comp;this.routes=routes;solutions=sol;markers=mk;this.walls=walls;this.domain=domain;
            rectangular=rect;droppedComponents=dropC;droppedNodes=dropN;buildMs=ms;
            start=routes.length>0?routes[0][0]:-1;finish=routes.length>0?routes[0][routes[0].length-1]:-1;
        }
        public int nodeCount(){return nx.length;}
        public int components(){return routes.length;}
        public int[] treeEdges(){int[] e=new int[2*treeA.length];for(int i=0;i<treeA.length;i++){e[2*i]=treeA[i];e[2*i+1]=treeB[i];}return e;}
        public int[] componentOf(){return componentOf.clone();}
        public double[] nodeXY(){double[] p=new double[2*nx.length];for(int i=0;i<nx.length;i++){p[2*i]=nx[i];p[2*i+1]=ny[i];}return p;}
        public double[] passageRadii(){return radius.clone();}
        /** Main component's route (node ids), start first. */
        public int[] solutionCells(){return routes.length==0?new int[0]:routes[0].clone();}
        public int[] route(int component){return routes[component].clone();}
        public float[] solutionMm(){return solutions.length==0?new float[0]:solutions[0].clone();}
        public float[] solutionMm(int component){return solutions[component].clone();}
        /** sx,sy,outward dx,dy, fx,fy,dx,dy (finish direction 0,0 = interior centre), startR, finishR. */
        public float[] markers(int component){return markers[component].clone();}
        public boolean rectangularDomain(){return rectangular;}
        public List<float[]> wallLoops(){ArrayList<float[]> copy=new ArrayList<>();for(float[] p:walls)copy.add(p.clone());return copy;}
        /** Closed outline(s) of the geometry domain (the base sheet of Multilayer). */
        public List<float[]> domainLoops(){ArrayList<float[]> copy=new ArrayList<>();for(float[] p:domain)copy.add(p.clone());return copy;}
        public double solutionLengthMm(){double s=0;for(float[] p:solutions)for(int i=2;i<p.length;i+=2)s+=Math.hypot(p[i]-p[i-2],p[i+1]-p[i-1]);return s;}
        public String report(){
            StringBuilder b=new StringBuilder();
            b.append(name(mode)).append(" maze: ").append(nx.length).append(" cells; ").append(treeA.length).append(" passages; ")
             .append(routes.length).append(routes.length==1?" component, one solution of ":" components, each with one solution; main route ")
             .append(routes.length==0?0:routes[0].length).append(" cells; ")
             .append(mode==Mode.VORTEX?"entrance on the boundary, finish at the centre":"two marked exterior openings per component").append(". ")
             .append(String.format(Locale.ROOT,"Spacing %.2f mm; wall/passage >= %.3f / %.3f mm.",pitchMm,wallFloorMm,passageFloorMm));
            if(droppedComponents>0)b.append(' ').append(droppedComponents).append(" artwork region(s) too small for passages stay solid vinyl.");
            b.append(" Physical cut qualification separate.");
            return b.toString();
        }
        public String svg(boolean solved,int color){return svg(solved,color,0xffffffff);}
        public String svg(boolean solved,int color,int background){
            StringBuilder b=new StringBuilder();double m=Math.max(4,widthMm*.03);
            b.append("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"").append(f(widthMm+2*m)).append("mm\" height=\"").append(f(heightMm+2*m))
             .append("mm\" viewBox=\"").append(f(-m)).append(' ').append(f(-m)).append(' ').append(f(widthMm+2*m)).append(' ').append(f(heightMm+2*m)).append("\">")
             .append("<rect x=\"").append(f(-m)).append("\" y=\"").append(f(-m)).append("\" width=\"").append(f(widthMm+2*m)).append("\" height=\"").append(f(heightMm+2*m)).append("\" fill=\"white\"/>")
             .append("<path fill-rule=\"evenodd\" fill=\"").append(hex(background)).append("\" d=\"");
            for(float[] p:domain)path(b,p,true);
            b.append("\"/><path fill-rule=\"evenodd\" fill=\"").append(hex(color)).append("\" d=\"");
            for(float[] p:walls)path(b,p,true);
            b.append("\"/>");
            if(solved){b.append("<path fill=\"none\" stroke=\"#E34C31\" stroke-linejoin=\"round\" stroke-linecap=\"round\" stroke-width=\"").append(f(passageFloorMm*.45)).append("\" d=\"");
                for(float[] s:solutions)path(b,s,false);b.append("\"/>");}
            double fs=Math.max(2.2,Math.min(m*.5,widthMm/28));
            b.append("<g font-family=\"sans-serif\" font-weight=\"bold\" font-size=\"").append(f(fs)).append("\" fill=\"#222\" text-anchor=\"middle\">");
            for(float[] k:markers){
                double sx=k[0]+k[2]*fs*1.4,sy=k[1]+k[3]*fs*1.4+fs*.35;
                b.append("<text x=\"").append(f(sx)).append("\" y=\"").append(f(sy)).append("\">START</text>");
                boolean centre=k[6]==0&&k[7]==0;double fx=k[4]+k[6]*fs*1.4,fy=k[5]+k[7]*fs*1.4+fs*.35;
                b.append("<text x=\"").append(f(fx)).append("\" y=\"").append(f(centre?k[5]+fs*.35:fy)).append("\">FINISH</text>");
            }
            return b.append("</g></svg>").toString();
        }
    }
    static String name(Mode m){switch(m){case ORGANIC:return "Organic";case HIDDEN:return "Hidden portrait";case GEOMETRIC:return "Geometric";case CONTOUR:return "Contour";case VORONOI_INSPIRED:return "Voronoi";case VORTEX:return "Vortex";case MULTILAYER:return "Multilayer";default:return "Portrait";}}
    private static String hex(int c){return String.format(Locale.ROOT,"#%06X",c&0xffffff);}
    private static String f(double v){return String.format(Locale.ROOT,"%.4f",v);}
    private static void path(StringBuilder b,float[] p,boolean closed){for(int i=0;i+1<p.length;i+=2)b.append(i==0?'M':'L').append(f(p[i])).append(' ').append(f(p[i+1]));if(closed&&p.length>0)b.append('Z');}
    private static final class Prof{long t=System.nanoTime();StringBuilder b=new StringBuilder();
        void mark(String k){long n=System.nanoTime();b.append(k).append('=').append((n-t)/1000000).append(' ');t=n;}
        void print(Mode m){if(Boolean.getBoolean("maze.prof"))System.out.println("  prof "+m+": "+b);}}
    private static void cancel(){if(Thread.currentThread().isInterrupted()||ParallelGeometry.cancelled())throw new CancellationException("Maze cancelled");}

    // ------------------------------------------------------------------ graph

    /** Primitive-array lattice. Edge polylines (including both endpoints) are stored flat. */
    static final class Graph {
        int n;double[] x=new double[64],y=new double[64],area=new double[64];int[] col=new int[64],row=new int[64];
        int m;int[] ea=new int[64],eb=new int[64],ps=new int[65];float[] poly=new float[256];int pl;
        // Voronoi cell data (rooms): per edge, the shared Voronoi segment.
        float[] vx1,vy1,vx2,vy2;
        /** Every Voronoi adjacency (also degenerate ones that are not corridors): rooms are bounded by all of them. */
        int[] vnA=new int[0],vnB=new int[0];float[] vseg;int[] edgePair;double[] hwPair;boolean[] pairOpen;
        int addNode(double px,double py,double a,int c,int r){if(n==x.length){x=Arrays.copyOf(x,n*2);y=Arrays.copyOf(y,n*2);area=Arrays.copyOf(area,n*2);col=Arrays.copyOf(col,n*2);row=Arrays.copyOf(row,n*2);}
            x[n]=px;y[n]=py;area[n]=a;col[n]=c;row[n]=r;return n++;}
        int addEdge(int a,int b,float[] pts){if(m==ea.length){ea=Arrays.copyOf(ea,m*2);eb=Arrays.copyOf(eb,m*2);ps=Arrays.copyOf(ps,m*2+1);}
            if(pts==null)pts=new float[]{(float)x[a],(float)y[a],(float)x[b],(float)y[b]};
            while(pl+pts.length>poly.length)poly=Arrays.copyOf(poly,poly.length*2);
            ps[m]=pl;System.arraycopy(pts,0,poly,pl,pts.length);pl+=pts.length;ea[m]=a;eb[m]=b;ps[m+1]=pl;return m++;}
        int other(int e,int v){return ea[e]==v?eb[e]:ea[e];}
        double length(int e){double s=0;for(int k=ps[e]+2;k<ps[e+1];k+=2)s+=Math.hypot(poly[k]-poly[k-2],poly[k+1]-poly[k-1]);return s;}
        int[] adjStart,adj;
        void buildAdjacency(boolean[] use){adjStart=new int[n+1];for(int e=0;e<m;e++)if(use==null||use[e]){adjStart[ea[e]+1]++;adjStart[eb[e]+1]++;}
            for(int i=0;i<n;i++)adjStart[i+1]+=adjStart[i];adj=new int[adjStart[n]];int[] fill=adjStart.clone();
            for(int e=0;e<m;e++)if(use==null||use[e]){adj[fill[ea[e]]++]=e;adj[fill[eb[e]]++]=e;}}
    }
    static final class DSU {final int[] p,s;DSU(int n){p=new int[n];s=new int[n];for(int i=0;i<n;i++){p[i]=i;s[i]=1;}}
        int root(int x){while(x!=p[x]){p[x]=p[p[x]];x=p[x];}return x;}
        boolean join(int a,int b){a=root(a);b=root(b);if(a==b)return false;if(s[a]<s[b]){int t=a;a=b;b=t;}p[b]=a;s[a]+=s[b];return true;}}

    /** Everything generate() derives before tracing; package-visible for tests and benchmarks. */
    static final class Plan {
        Options o;MazeImageField field;Graph g;double pitch,wall,pass,fillet,res;boolean box,rooms;
        boolean[] tree;double[] r;double[] hw;int cols,rows;
        int[] comp;int[][] routes;ArrayList<double[]> openings=new ArrayList<>();// x0,y0,x1,y1,r0,r1,kind(0 capsule,1 box)
        float[][] markers;int dropC,dropN;boolean angular;
        int[] hiddenEnds;double[] hiddenDir;int hiddenCells;
        boolean manualUsed;int manualStartNode=-1,manualFinishNode=-1;
        boolean[] toneDoor;int specks;HashMap<Integer,Integer> vortexCentre=new HashMap<>();ArrayList<double[]> chambers=new ArrayList<>();int[] bucketList;
    }

    // ------------------------------------------------------------------ generate

    public static Result generate(int[] img,int w,int h,boolean[] allowed,Options o){
        long t0=System.nanoTime();
        if(o==null||o.mode==null||w<2||h<2||img==null||img.length!=(long)w*h||allowed!=null&&allowed.length!=img.length||!Double.isFinite(o.widthMm)||!Double.isFinite(o.minWallMm)||!Double.isFinite(o.minPassageMm)||o.widthMm<=0||o.widthMm>2000||o.minWallMm<=0||o.minPassageMm<=0||o.detail<0||o.detail>100||o.difficulty<0||o.difficulty>3||o.safety<0||o.safety>2||o.contrast<0||o.contrast>100||o.markerSize<0||o.markerSize>3)
            throw new IllegalArgumentException("Invalid maze settings");
        double height=o.widthMm*h/w;if(!Double.isFinite(height)||height>2000)throw new IllegalArgumentException("Maze dimensions too large");
        Plan p=new Plan();p.o=o;
        p.wall=o.minWallMm+TOL+.06*o.safety;p.pass=o.minPassageMm+TOL+.06*o.safety;
        p.box=o.mode==Mode.PORTRAIT||o.mode==Mode.HIDDEN||o.mode==Mode.GEOMETRIC;
        // Voronoi (570): straight square-ended corridors on the Voronoi-cell lattice. Each box is inscribed in
        // the capsule the clearance system certifies (half-width r/√2), so the internal passage floor is
        // scaled by √2 and every capsule proof carries over unchanged.
        p.angular=o.mode==Mode.VORONOI_INSPIRED;p.rooms=false;
        if(p.angular)p.pass*=Math.sqrt(2);
        p.fillet=o.safety>=2?0:o.mode==Mode.ORGANIC?.35*p.pass:o.mode==Mode.CONTOUR||o.mode==Mode.MULTILAYER||o.mode==Mode.VORTEX?.25*p.pass:0;
        double scale=o.mode==Mode.VORONOI_INSPIRED?1.0:o.mode==Mode.ORGANIC||o.mode==Mode.CONTOUR?1.05:1;
        double pmin=Math.max(1.85*(p.wall+p.pass),1.9),pmax=Math.max(2.6*pmin,6);
        double pitch=(pmin+(pmax-pmin)*Math.pow(1-o.detail/100.0,1.15))*scale;
        int budget=o.thumbnail?260:MAX_NODES;
        pitch=Math.max(pitch,Math.sqrt(o.widthMm*height/budget)*(scale>1?1.0:1));
        if(o.thumbnail)pitch=Math.max(pitch,Math.min(o.widthMm,height)/(o.mode==Mode.VORTEX?17:13));
        p.pitch=pitch;
        Prof pf=new Prof();
        p.field=new MazeImageField(img,w,h,allowed,o.widthMm,pitch,1.3*o.contrast/100.0,p.wall,p.pass);
        if(p.field.domainAreaMm2<pitch*pitch*MIN_COMPONENT)throw new IllegalArgumentException("Artwork area too small for a maze at these wall and passage widths; enlarge the artwork or reduce Passage width.");
        cancel();pf.mark("field");
        switch(o.mode){
            case ORGANIC:case CONTOUR:case VORONOI_INSPIRED:buildPoints(p);break;
            case VORTEX:buildPolar(p);break;
            default:buildGrid(p);break;
        }
        pf.mark("lattice");boolean[] valid=validateEdges(p);
        cancel();pf.mark("validate");
        int[][] conflicts=p.box?null:conflicts(p,valid);
        cancel();pf.mark("conflicts");
        switch(o.mode){
            case HIDDEN:hiddenTree(p,valid);break;
            case GEOMETRIC:divisionTree(p,valid);break;
            case ORGANIC:growingTree(p,valid,conflicts);break;
            default:kruskalTree(p,valid,conflicts);break;
        }
        cancel();pf.mark("tree");
        components(p);pf.mark("endpoints");
        if(p.routes.length==0)throw new IllegalArgumentException("No maze fits inside this crop at the selected passage width; enlarge the artwork, widen the crop or reduce Passage width.");
        radii(p);
        cancel();pf.mark("radii");
        List<float[]> walls=trace(p);pf.mark("trace");
        walls=removeSpecks(walls,p.wall*p.wall,p);
        List<float[]> domain=domainLoops(p);pf.mark("domain");pf.print(o.mode);
        if(walls.isEmpty())throw new IllegalStateException("Maze produced no wall geometry");
        if(walls.size()>6000)throw new IllegalStateException("Maze contour complexity exceeds cutter budget; reduce Detail");
        Graph g=p.g;int edges=0;for(boolean b:p.tree)if(b)edges++;
        int[] ta=new int[edges],tb=new int[edges];int k=0;for(int e=0;e<g.m;e++)if(p.tree[e]){ta[k]=g.ea[e];tb[k]=g.eb[e];k++;}
        float[][] sol=new float[p.routes.length][];for(int c=0;c<sol.length;c++)sol[c]=solutionPolyline(p,c);
        verifyTopology(p);
        return new Result(o.mode,o.widthMm,height,o.minWallMm,o.minPassageMm,pitch,p.cols,p.rows,
            Arrays.copyOf(g.x,g.n),Arrays.copyOf(g.y,g.n),p.r,ta,tb,p.comp,p.routes,sol,p.markers,walls,domain,p.field.rectangular,p.dropC,p.dropN,(System.nanoTime()-t0)/1_000_000L);
    }

    // ------------------------------------------------------------------ lattices

    /** Same boundary rule as the width caps, so an admitted node or corridor can always be cut at minimum width. */
    private static boolean nodeFits(Plan p,double x,double y,double rad){
        if(p.box&&!p.field.rectangular)return boxFits(p,x,y,x,y,rad);
        return boundaryCap(p,x,y)>=rad;}
    /** Square-ended box (segment a→b, half-width r) sampled on its perimeter: every point keeps a full wall
     * to the domain edge. Exact for curved Snip outlines and tips, unlike a normal-based estimate. */
    static boolean boxFits(Plan p,double ax,double ay,double bx,double by,double r){
        double dx=bx-ax,dy=by-ay,l=Math.sqrt(dx*dx+dy*dy),ux=l<1e-9?1:dx/l,uy=l<1e-9?0:dy/l,vx=-uy,vy=ux;
        double need=p.wall+.08,step=.12;
        double[][] corners={{ax-ux*r+vx*r,ay-uy*r+vy*r},{bx+ux*r+vx*r,by+uy*r+vy*r},{bx+ux*r-vx*r,by+uy*r-vy*r},{ax-ux*r-vx*r,ay-uy*r-vy*r}};
        for(int c=0;c<4;c++){double[] P=corners[c],Q=corners[(c+1)%4];double L=Math.hypot(Q[0]-P[0],Q[1]-P[1]);int n=Math.max(1,(int)Math.ceil(L/step));
            for(int i=0;i<=n;i++){double x=P[0]+(Q[0]-P[0])*i/n,y=P[1]+(Q[1]-P[1])*i/n;if(-p.field.sdfAt(x,y)<need)return false;}}
        return true;}
    /** Largest box half-width in [lo,hi] that fits (bisection); lo-1e-9 when even lo does not fit. */
    static double boxCap(Plan p,double ax,double ay,double bx,double by,double lo,double hi){
        if(boxFits(p,ax,ay,bx,by,hi))return hi;if(!boxFits(p,ax,ay,bx,by,lo))return lo-1e-9;
        for(int it=0;it<10;it++){double m=(lo+hi)/2;if(boxFits(p,ax,ay,bx,by,m))lo=m;else hi=m;}return lo;}
    private static void buildGrid(Plan p){
        MazeImageField f=p.field;Graph g=new Graph();p.g=g;
        int cols=Math.max(3,(int)Math.round(f.widthMm/p.pitch)),rows=Math.max(3,(int)Math.round(f.heightMm/p.pitch));
        if(p.o.mode==Mode.HIDDEN){cols-=cols%2;rows-=rows%2;cols=Math.max(4,cols);rows=Math.max(4,rows);}
        p.cols=cols;p.rows=rows;double cw=f.widthMm/cols,ch=f.heightMm/rows;
        if(2*(p.pass/2)+p.wall>Math.min(cw,ch)-1e-9)throw new IllegalArgumentException("Cannot fit physical maze widths");
        int[] id=new int[cols*rows];Arrays.fill(id,-1);double rmin=p.pass/2;
        for(int j=0;j<rows;j++)for(int i=0;i<cols;i++){double x=(i+.5)*cw,y=(j+.5)*ch;if(nodeFits(p,x,y,rmin))id[j*cols+i]=g.addNode(x,y,cw*ch,i,j);}
        for(int j=0;j<rows;j++)for(int i=0;i<cols;i++){int a=id[j*cols+i];if(a<0)continue;
            if(i+1<cols&&id[j*cols+i+1]>=0)g.addEdge(a,id[j*cols+i+1],null);
            if(j+1<rows&&id[(j+1)*cols+i]>=0)g.addEdge(a,id[(j+1)*cols+i],null);}
        p.pitch=Math.min(cw,ch);
    }
    /** Density-adaptive centroidal Voronoi lattice; neighbours are true Voronoi adjacencies. */
    private static void buildPoints(Plan p){
        MazeImageField f=p.field;Random rng=new Random(p.o.seed*31+p.o.mode.ordinal());
        double clear=(p.pass+p.wall+p.fillet*.5)/.8;
        double smin=Math.max(p.pitch*.7,clear),smax=Math.max(p.pitch*1.25,smin*1.6),rmin=p.pass/2;
        if(p.rooms){smin=Math.max(smin,p.pass+2*p.wall+.4);smax=Math.max(smax,smin*1.6);}
        // Candidate darts on a jittered grid in seeded random order; accept with variable radius.
        double step=smin*.5;int cx=(int)Math.ceil(f.widthMm/step),cy=(int)Math.ceil(f.heightMm/step);
        int total=cx*cy;int[] order=new int[total];for(int i=0;i<total;i++)order[i]=i;
        for(int i=total-1;i>0;i--){int j=rng.nextInt(i+1);int t=order[i];order[i]=order[j];order[j]=t;}
        double bucket=smax;int bw=(int)Math.ceil(f.widthMm/bucket)+1,bh=(int)Math.ceil(f.heightMm/bucket)+1;
        ArrayList<Integer>[] grid=bucketGrid(bw*bh);
        double[] px=new double[Math.max(16,total/4)],py=new double[px.length],ps=new double[px.length];int n=0;
        for(int k=0;k<total;k++){if((k&4095)==0)cancel();int c=order[k];
            double x=(c%cx+rng.nextDouble())*step,y=(c/cx+rng.nextDouble())*step;
            if(x>=f.widthMm||y>=f.heightMm||!nodeFits(p,x,y,rmin))continue;
            double s=spacing(p,x,y,smin,smax);
            int bx=(int)(x/bucket),by=(int)(y/bucket);boolean ok=true;
            for(int yy=Math.max(0,by-1);yy<=Math.min(bh-1,by+1)&&ok;yy++)for(int xx=Math.max(0,bx-1);xx<=Math.min(bw-1,bx+1)&&ok;xx++)
                for(int q:grid[yy*bw+xx]){double need=.5*(s+ps[q])*.88;if(sq(px[q]-x)+sq(py[q]-y)<need*need){ok=false;break;}}
            if(!ok)continue;
            if(n==px.length){px=Arrays.copyOf(px,n*2);py=Arrays.copyOf(py,n*2);ps=Arrays.copyOf(ps,n*2);}
            px[n]=x;py[n]=y;ps[n]=s;grid[by*bw+bx].add(n);n++;
            if(n>MAX_NODES*1.2)break;
        }
        if(n<MIN_COMPONENT)throw new IllegalArgumentException("Artwork area too small for a maze at these wall and passage widths");
        // Weighted Lloyd relaxation on the analysis grid (density ∝ 1/spacing²).
        for(int it=0;it<(p.o.thumbnail?2:3);it++){cancel();
            double[] sx=new double[n],sy=new double[n],sw=new double[n];
            int[] lab=nearestLabels(f,px,py,n,smax);
            for(int i=0;i<lab.length;i++){int q=lab[i];if(q<0)continue;double x=(i%f.tw+.5)*f.tpx,y=(i/f.tw+.5)*f.tpx;double s=spacing(p,x,y,smin,smax);double wgt=1/(s*s);sx[q]+=wgt*x;sy[q]+=wgt*y;sw[q]+=wgt;}
            for(int q=0;q<n;q++)if(sw[q]>0){double x=sx[q]/sw[q],y=sy[q]/sw[q];if(nodeFits(p,x,y,rmin)){px[q]=x;py[q]=y;}}
        }
        // Remove sites that drifted too close (keeps the clearance argument valid).
        boolean[] dead=new boolean[n];grid=bucketGrid(bw*bh);final double sep=p.rooms?Math.max(smin*.6,p.pass+p.wall+.3):smin*.6;
        for(int q=0;q<n;q++){int bx=(int)(px[q]/bucket),by=(int)(py[q]/bucket);bx=Math.max(0,Math.min(bw-1,bx));by=Math.max(0,Math.min(bh-1,by));boolean ok=true;
            for(int yy=Math.max(0,by-1);yy<=Math.min(bh-1,by+1)&&ok;yy++)for(int xx=Math.max(0,bx-1);xx<=Math.min(bw-1,bx+1)&&ok;xx++)
                for(int o:grid[yy*bw+xx]){if(sq(px[o]-px[q])+sq(py[o]-py[q])<sq(sep)){ok=false;break;}}
            if(ok)grid[by*bw+bx].add(q);else dead[q]=true;}
        Graph g=new Graph();p.g=g;int[] map=new int[n];
        for(int q=0;q<n;q++)map[q]=dead[q]?-1:g.addNode(px[q],py[q],0,-1,-1);
        // Voronoi cells by half-plane clipping against nearby sites; record the owner of every cell edge.
        int gn=g.n;double R=smax*2.6;ArrayList<float[]> seg=new ArrayList<>();ArrayList<int[]> pairs=new ArrayList<>();
        double[] cellArea=new double[gn];
        for(int q=0;q<n;q++){if(dead[q])continue;if((q&511)==0)cancel();int i=map[q];
            double x=px[q],y=py[q];
            double[] poly={x-R,y-R,x+R,y-R,x+R,y+R,x-R,y+R};int[] own={-1,-1,-1,-1};
            int bx=(int)(x/bucket),by=(int)(y/bucket);
            ArrayList<int[]> near=new ArrayList<>();
            for(int yy=Math.max(0,by-3);yy<=Math.min(bh-1,by+3);yy++)for(int xx=Math.max(0,bx-3);xx<=Math.min(bw-1,bx+3);xx++)
                for(int o:grid[yy*bw+xx])if(o!=q)near.add(new int[]{o,(int)Math.min(Integer.MAX_VALUE,(long)((sq(px[o]-x)+sq(py[o]-y))*1e4))});
            near.sort((a,b)->a[1]!=b[1]?Integer.compare(a[1],b[1]):Integer.compare(a[0],b[0]));
            for(int[] nb:near){int o=nb[0];double ox=px[o],oy=py[o];
                double far=0;for(int k=0;k<poly.length;k+=2)far=Math.max(far,sq(poly[k]-x)+sq(poly[k+1]-y));
                if(sq(ox-x)+sq(oy-y)>4*far)break;
                Object[] cl=clip(poly,own,x,y,ox,oy,map[o]);poly=(double[])cl[0];own=(int[])cl[1];if(poly.length<6)break;}
            cellArea[i]=Math.abs(area(poly));
            int k=poly.length/2;for(int e=0;e<k;e++){int j=own[e];if(j<0||j<=i)continue;int e2=(e+1)%k;
                float[] s={(float)poly[2*e],(float)poly[2*e+1],(float)poly[2*e2],(float)poly[2*e2+1]};
                seg.add(s);pairs.add(new int[]{i,j});}
        }
        double nominal=.87*p.pitch*p.pitch;
        for(int i=0;i<gn;i++)g.area[i]=Math.max(.5*nominal,Math.min(1.6*nominal,cellArea[i]>0?cellArea[i]:nominal));
        // Keep each adjacency once (both sides may report it; take i<j side only) and drop near-degenerate ones.
        int m=pairs.size();g.vnA=new int[m];g.vnB=new int[m];g.vseg=new float[4*m];
        for(int k=0;k<m;k++){g.vnA[k]=pairs.get(k)[0];g.vnB[k]=pairs.get(k)[1];System.arraycopy(seg.get(k),0,g.vseg,4*k,4);}
        g.edgePair=new int[m];
        g.vx1=new float[m];g.vy1=new float[m];g.vx2=new float[m];g.vy2=new float[m];int kept=0;
        for(int k=0;k<m;k++){int[] pr=pairs.get(k);float[] s=seg.get(k);double len=Math.hypot(s[2]-s[0],s[3]-s[1]);
            double d=Math.hypot(g.x[pr[0]]-g.x[pr[1]],g.y[pr[0]]-g.y[pr[1]]);
            if(len<.28*Math.min(d,p.pitch))continue;
            int e=g.addEdge(pr[0],pr[1],null);g.vx1[e]=s[0];g.vy1[e]=s[1];g.vx2[e]=s[2];g.vy2[e]=s[3];g.edgePair[e]=k;kept++;}
        if(kept<1)throw new IllegalArgumentException("Artwork area too small for a maze");
    }
    @SuppressWarnings("unchecked") private static ArrayList<Integer>[] bucketGrid(int n){ArrayList<Integer>[] a=new ArrayList[n];for(int i=0;i<n;i++)a[i]=new ArrayList<>(4);return a;}
    /** Adaptive density: fine cells on photographic edges, larger cells (thicker vinyl) in flat shadows,
     * because a lattice with a passage in every cell cannot be darker than ~1 − pass/spacing. */
    private static double spacing(Plan p,double x,double y,double smin,double smax){
        double imp=p.field.importanceAt(x,y);
        if(p.o.mode==Mode.CONTOUR)imp=Math.max(imp,.6*p.field.coherenceAt(x,y));
        double dark=1-p.field.lightAt(x,y);
        double flat=Math.pow(1-imp,1.3);
        return smin*(1+.55*dark*dark*flat)+(smax-smin)*flat*(.25+.75*(1-dark));
    }
    private static int[] nearestLabels(MazeImageField f,double[] px,double[] py,int n,double bucket){
        int bw=(int)Math.ceil(f.widthMm/bucket)+1,bh=(int)Math.ceil(f.heightMm/bucket)+1;ArrayList<Integer>[] grid=bucketGrid(bw*bh);
        for(int q=0;q<n;q++){int bx=Math.max(0,Math.min(bw-1,(int)(px[q]/bucket))),by=Math.max(0,Math.min(bh-1,(int)(py[q]/bucket)));grid[by*bw+bx].add(q);}
        int[] lab=new int[f.tw*f.th];
        for(int yy=0;yy<f.th;yy++){if((yy&31)==0)cancel();for(int xx=0;xx<f.tw;xx++){int i=yy*f.tw+xx;double x=(xx+.5)*f.tpx,y=(yy+.5)*f.tpx;
            if(f.sdfAt(x,y)>0){lab[i]=-1;continue;}
            int bx=(int)(x/bucket),by=(int)(y/bucket);int best=-1;double bd=Double.MAX_VALUE;
            for(int r=1;r<=3&&best<0;r++)for(int gy=Math.max(0,by-r);gy<=Math.min(bh-1,by+r);gy++)for(int gx=Math.max(0,bx-r);gx<=Math.min(bw-1,bx+r);gx++)
                for(int q:grid[gy*bw+gx]){double d=sq(px[q]-x)+sq(py[q]-y);if(d<bd){bd=d;best=q;}}
            lab[i]=best;}}
        return lab;
    }
    /** Clip polygon by the half-plane closer to (x,y) than to (ox,oy); the new edge is owned by neighbour j. */
    private static Object[] clip(double[] poly,int[] own,double x,double y,double ox,double oy,int j){
        double nx=ox-x,ny=oy-y,c=(ox*ox+oy*oy-x*x-y*y)/2;int k=poly.length/2;
        double[] out=new double[2*k+4];int[] ow=new int[k+2];int m=0;boolean any=false;
        for(int i=0;i<k;i++){int i2=(i+1)%k;double ax=poly[2*i],ay=poly[2*i+1],bx=poly[2*i2],by=poly[2*i2+1];
            double da=ax*nx+ay*ny-c,db=bx*nx+by*ny-c;boolean ain=da<=0,bin=db<=0;
            if(ain){if(m==ow.length){out=Arrays.copyOf(out,out.length*2);ow=Arrays.copyOf(ow,ow.length*2);}out[2*m]=ax;out[2*m+1]=ay;ow[m]=own[i];m++;}
            if(ain!=bin){any=true;double t=da/(da-db);if(m==ow.length){out=Arrays.copyOf(out,out.length*2);ow=Arrays.copyOf(ow,ow.length*2);}
                out[2*m]=ax+t*(bx-ax);out[2*m+1]=ay+t*(by-ay);ow[m]=ain?j:own[i];m++;}
        }
        if(!any)return new Object[]{poly,own};
        return new Object[]{Arrays.copyOf(out,2*m),Arrays.copyOf(ow,m)};
    }
    private static double area(double[] p){double a=0;int k=p.length/2;for(int i=0;i<k;i++){int j=(i+1)%k;a+=p[2*i]*p[2*j+1]-p[2*j]*p[2*i+1];}return a/2;}
    /** Polar (theta) lattice around the domain's deepest point, with a spiral twist. */
    private static void buildPolar(Plan p){
        MazeImageField f=p.field;Graph g=new Graph();p.g=g;
        double best=Double.MAX_VALUE,cx=f.widthMm/2,cy=f.heightMm/2;
        for(int yy=0;yy<f.th;yy++)for(int xx=0;xx<f.tw;xx++){double x=(xx+.5)*f.tpx,y=(yy+.5)*f.tpx;double d=f.sdfAt(x,y)+.002*Math.hypot(x-f.widthMm/2,y-f.heightMm/2);if(d<best){best=d;cx=x;cy=y;}}
        double rmax=0;for(double[] c:new double[][]{{0,0},{f.widthMm,0},{0,f.heightMm},{f.widthMm,f.heightMm}})rmax=Math.max(rmax,Math.hypot(c[0]-cx,c[1]-cy));
        double pitch=p.pitch;int rings=(int)Math.ceil(rmax/pitch)+1;double twist=1.15/Math.max(1,rmax);
        double rmin=p.pass/2;
        ArrayList<int[]> ringIds=new ArrayList<>();int[] counts=new int[rings];
        int centre=nodeFits(p,cx,cy,rmin)?g.addNode(cx,cy,pitch*pitch,0,0):-1;ringIds.add(new int[]{centre});counts[0]=1;
        int cells=6;
        for(int k=1;k<rings;k++){
            double rho=k*pitch;
            if(k>1&&2*Math.PI*rho/cells>1.9*pitch)cells*=2;
            counts[k]=cells;int[] ids=new int[cells];
            for(int i=0;i<cells;i++){double th=(i+.5)*2*Math.PI/cells+twist*rho*2*Math.PI*.18;double x=cx+rho*Math.cos(th),y=cy+rho*Math.sin(th);
                ids[i]=x>=0&&y>=0&&x<=f.widthMm&&y<=f.heightMm&&nodeFits(p,x,y,rmin)?g.addNode(x,y,2*Math.PI*rho/cells*pitch,i,k):-1;}
            ringIds.add(ids);
        }
        for(int k=1;k<rings;k++){int[] ids=ringIds.get(k);int c=counts[k];double rho=k*pitch;
            for(int i=0;i<c;i++){int a=ids[i];if(a<0)continue;
                int b=ids[(i+1)%c];if(b>=0&&b!=a&&c>2){ // arc
                    double t0=(i+.5)*2*Math.PI/c,t1=(i+1.5)*2*Math.PI/c,tw=twist*rho*2*Math.PI*.18;int steps=Math.max(2,(int)Math.ceil((t1-t0)*rho/(pitch*.4)));
                    float[] pts=new float[2*(steps+1)];for(int s=0;s<=steps;s++){double th=t0+(t1-t0)*s/steps+tw;pts[2*s]=(float)(cx+rho*Math.cos(th));pts[2*s+1]=(float)(cy+rho*Math.sin(th));}
                    pts[0]=(float)g.x[a];pts[1]=(float)g.y[a];pts[2*steps]=(float)g.x[b];pts[2*steps+1]=(float)g.y[b];
                    g.addEdge(a,b,pts);}
                int parent=k==1?ringIds.get(0)[0]:ringIds.get(k-1)[(int)((long)i*counts[k-1]/c)];
                if(parent>=0)g.addEdge(a,parent,null);
            }
        }
        p.cols=0;p.rows=rings;
    }

    // ------------------------------------------------------------------ physical validity

    /** An edge is a candidate only if its whole corridor, at minimum width, keeps a wall to the domain edge. */
    private static boolean[] validateEdges(Plan p){
        Graph g=p.g;boolean[] ok=new boolean[g.m];double need=p.pass/2+p.wall,step=Math.max(.12,p.pitch*.12);double[] inr=p.rooms?inradii(g):null;
        for(int e=0;e<g.m;e++){if((e&1023)==0)cancel();boolean good=true;
            for(int k=g.ps[e];k+3<g.ps[e+1]&&good;k+=2){double ax=g.poly[k],ay=g.poly[k+1],bx=g.poly[k+2],by=g.poly[k+3];int s=Math.max(1,(int)Math.ceil(Math.hypot(bx-ax,by-ay)/step));
                if(p.box&&!p.field.rectangular){good=boxFits(p,ax,ay,bx,by,p.pass/2);break;}
                for(int t=0;t<=s;t++){double x=ax+(bx-ax)*t/s,y=ay+(by-ay)*t/s;if(boundaryCap(p,x,y)<p.pass/2){good=false;break;}}}
            if(good&&p.rooms){double len=Math.hypot(g.vx2[e]-g.vx1[e],g.vy2[e]-g.vy1[e]);
                // A doorway must hold a full passage between the (tonal) walls meeting at its two ends.
                double hw=Math.max(toneHw(p,g.ea[e],inr[g.ea[e]]),toneHw(p,g.eb[e],inr[g.eb[e]]))*1.15;
                if(p.toneDoor==null)p.toneDoor=new boolean[g.m];
                p.toneDoor[e]=len>=p.pass*1.3+2*Math.max(hw,p.wall/2)+.06;
                good=len>=p.pass+2*p.wall+.15&&p.field.sdfAt((g.vx1[e]+g.vx2[e])/2,(g.vy1[e]+g.vy2[e])/2)<=-(p.pass/2+p.wall);}
            ok[e]=good;}
        return ok;
    }
    /** Pairs of candidate corridors that could never both be cut at minimum width with a wall between. */
    private static int[][] conflicts(Plan p,boolean[] valid){
        Graph g=p.g;double limit=p.pass+p.wall+p.fillet*.5;
        if(p.rooms)return new int[g.m][0]; // rooms: walls are Voronoi bisectors, clearance is by construction
        double cell=Math.max(p.pitch*1.5,limit*2);double minX=0,minY=0;int bw=(int)Math.ceil(p.field.widthMm/cell)+2,bh=(int)Math.ceil(p.field.heightMm/cell)+2;
        ArrayList<Integer>[] grid=bucketGrid(bw*bh);
        for(int e=0;e<g.m;e++){if(!valid[e])continue;double[] bb=bbox(g,e);
            for(int y=bi(bb[1],cell,bh);y<=bi(bb[3],cell,bh);y++)for(int x=bi(bb[0],cell,bw);x<=bi(bb[2],cell,bw);x++)grid[y*bw+x].add(e);}
        ArrayList<Integer>[] out=bucketGrid(g.m);
        int[] stamp=new int[g.m];Arrays.fill(stamp,-1);
        for(int e=0;e<g.m;e++){if(!valid[e])continue;if((e&1023)==0)cancel();double[] bb=bbox(g,e);
            for(int y=bi(bb[1]-limit,cell,bh);y<=bi(bb[3]+limit,cell,bh);y++)for(int x=bi(bb[0]-limit,cell,bw);x<=bi(bb[2]+limit,cell,bw);x++)
                for(int f2:grid[y*bw+x]){if(f2<=e||stamp[f2]==e)continue;stamp[f2]=e;
                    int shared=g.ea[f2]==g.ea[e]||g.ea[f2]==g.eb[e]?g.ea[f2]:g.eb[f2]==g.ea[e]||g.eb[f2]==g.eb[e]?g.eb[f2]:-1;
                    if(shared>=0){ // two corridors leaving one node at an acute angle leave a wall spike below the minimum
                        if(angleAt(g,e,shared,f2)<Math.toRadians(38)){out[e].add(f2);out[f2].add(e);}continue;}
                    if(polyDist(g,e,f2)<limit){out[e].add(f2);out[f2].add(e);}}}
        int[][] r=new int[g.m][];for(int e=0;e<g.m;e++){r[e]=new int[out[e].size()];for(int k=0;k<r[e].length;k++)r[e][k]=out[e].get(k);Arrays.sort(r[e]);}
        return r;
    }
    /** Angle between the first segments of edges e and f where they leave node v. */
    private static double angleAt(Graph g,int e,int v,int f){double[] a=leave(g,e,v),b=leave(g,f,v);
        double c=(a[0]*b[0]+a[1]*b[1])/Math.max(1e-12,Math.hypot(a[0],a[1])*Math.hypot(b[0],b[1]));return Math.acos(Math.max(-1,Math.min(1,c)));}
    private static double[] leave(Graph g,int e,int v){int k0=g.ps[e],k1=g.ps[e+1];
        if(g.ea[e]==v)return new double[]{g.poly[k0+2]-g.poly[k0],g.poly[k0+3]-g.poly[k0+1]};
        return new double[]{g.poly[k1-4]-g.poly[k1-2],g.poly[k1-3]-g.poly[k1-1]};}
    private static int bi(double v,double cell,int n){return Math.max(0,Math.min(n-1,(int)Math.floor(v/cell)+1));}
    private static double[] bbox(Graph g,int e){double x0=1e9,y0=1e9,x1=-1e9,y1=-1e9;for(int k=g.ps[e];k<g.ps[e+1];k+=2){x0=Math.min(x0,g.poly[k]);x1=Math.max(x1,g.poly[k]);y0=Math.min(y0,g.poly[k+1]);y1=Math.max(y1,g.poly[k+1]);}return new double[]{x0,y0,x1,y1};}
    static double polyDist(Graph g,int e,int f){double best=Double.MAX_VALUE;
        for(int a=g.ps[e];a+3<g.ps[e+1];a+=2)for(int b=g.ps[f];b+3<g.ps[f+1];b+=2)
            best=Math.min(best,segSeg(g.poly[a],g.poly[a+1],g.poly[a+2],g.poly[a+3],g.poly[b],g.poly[b+1],g.poly[b+2],g.poly[b+3]));
        return best;}
    static double segSeg(double ax,double ay,double bx,double by,double cx,double cy,double dx,double dy){
        if(intersects(ax,ay,bx,by,cx,cy,dx,dy))return 0;
        return Math.min(Math.min(ptSeg(ax,ay,cx,cy,dx,dy),ptSeg(bx,by,cx,cy,dx,dy)),Math.min(ptSeg(cx,cy,ax,ay,bx,by),ptSeg(dx,dy,ax,ay,bx,by)));}
    private static boolean intersects(double ax,double ay,double bx,double by,double cx,double cy,double dx,double dy){
        double d1=orient(cx,cy,dx,dy,ax,ay),d2=orient(cx,cy,dx,dy,bx,by),d3=orient(ax,ay,bx,by,cx,cy),d4=orient(ax,ay,bx,by,dx,dy);
        return ((d1>0&&d2<0)||(d1<0&&d2>0))&&((d3>0&&d4<0)||(d3<0&&d4>0));}
    private static double orient(double ax,double ay,double bx,double by,double cx,double cy){return (bx-ax)*(cy-ay)-(by-ay)*(cx-ax);}
    static double ptSeg(double px,double py,double ax,double ay,double bx,double by){double dx=bx-ax,dy=by-ay,l=dx*dx+dy*dy;double t=l<1e-18?0:Math.max(0,Math.min(1,((px-ax)*dx+(py-ay)*dy)/l));double ex=px-ax-t*dx,ey=py-ay-t*dy;return Math.sqrt(ex*ex+ey*ey);}
    private static double sq(double v){return v*v;}

    // ------------------------------------------------------------------ spanning trees

    private static boolean conflictFree(int e,int[][] conflicts,boolean[] tree){if(conflicts==null)return true;for(int f:conflicts[e])if(tree[f])return false;return true;}
    private static void kruskalTree(Plan p,boolean[] valid,int[][] conflicts){
        Graph g=p.g;Random rng=new Random(p.o.seed);double[] w=new double[g.m];Integer[] order=new Integer[g.m];
        double contrast=p.o.contrast/100.0;
        for(int e=0;e<g.m;e++){order[e]=e;double r=rng.nextDouble();int a=g.ea[e],b=g.eb[e];
            double mx=(g.x[a]+g.x[b])/2,my=(g.y[a]+g.y[b])/2;
            double dl=Math.abs(p.field.lightAt(g.x[a],g.y[a])-p.field.lightAt(g.x[b],g.y[b]));
            switch(p.o.mode){
                case CONTOUR:{double ex=g.x[b]-g.x[a],ey=g.y[b]-g.y[a],l=Math.hypot(ex,ey);double[] t=p.field.tangentAt(mx,my);
                    double align=Math.abs((ex*t[0]+ey*t[1])/Math.max(1e-9,l));double coh=Math.min(1,.35+p.field.coherenceAt(mx,my));
                    w[e]=.35*r+1.6*(1-align)*coh+.6*dl;break;}
                case VORTEX:w[e]=r+(g.ps[e+1]-g.ps[e]==4?.38:0)+.4*dl;break;
                case VORONOI_INSPIRED:w[e]=r+.5*dl;break;
                default:w[e]=r+(.4+1.6*contrast)*dl*3;break; // walls favour photographic edges
            }}
        Arrays.sort(order,(a,b)->w[a]!=w[b]?Double.compare(w[a],w[b]):Integer.compare(a,b));
        DSU d=new DSU(g.n);p.tree=new boolean[g.m];
        // Voronoi: doorways that keep the tonal wall thickness first; shorter doorways only to stay connected.
        for(int pass=p.rooms&&p.toneDoor!=null?0:1;pass<2;pass++)
            for(int e:order){if(!valid[e]||p.tree[e]||pass==0&&!p.toneDoor[e]||!conflictFree(e,conflicts,p.tree))continue;if(d.join(g.ea[e],g.eb[e]))p.tree[e]=true;}
    }
    /** Growing tree (newest 88 %) with tonal and directional momentum: long, flowing corridors. */
    private static void growingTree(Plan p,boolean[] valid,int[][] conflicts){
        Graph g=p.g;g.buildAdjacency(valid);Random rng=new Random(p.o.seed^0x5DEECE66DL);p.tree=new boolean[g.m];boolean[] seen=new boolean[g.n];
        int[] stack=new int[g.n];int[] via=new int[g.n];Arrays.fill(via,-1);
        Integer[] roots=new Integer[g.n];for(int i=0;i<g.n;i++)roots[i]=i;
        Arrays.sort(roots,(a,b)->g.x[a]!=g.x[b]?Double.compare(g.x[a],g.x[b]):Integer.compare(a,b));
        for(int root:roots){if(seen[root])continue;int sp=0;stack[sp++]=root;seen[root]=true;
            while(sp>0){if((sp&255)==0)cancel();
                int pick=rng.nextDouble()<.88?sp-1:rng.nextInt(sp);int v=stack[pick];
                double best=-1;int bestE=-1;
                for(int k=g.adjStart[v];k<g.adjStart[v+1];k++){int e=g.adj[k];int u=g.other(e,v);if(seen[u]||!conflictFree(e,conflicts,p.tree))continue;
                    double dt=Math.abs(p.field.lightAt(g.x[u],g.y[u])-p.field.lightAt(g.x[v],g.y[v]));double mom=1;
                    if(via[v]>=0){int pv=g.other(via[v],v);double ax=g.x[v]-g.x[pv],ay=g.y[v]-g.y[pv],bx=g.x[u]-g.x[v],by=g.y[u]-g.y[v];
                        double c=(ax*bx+ay*by)/Math.max(1e-9,Math.hypot(ax,ay)*Math.hypot(bx,by));mom=1+1.2*Math.max(0,c);}
                    double score=Math.exp(-5*dt)*mom*(.35+rng.nextDouble());if(score>best){best=score;bestE=e;}}
                if(bestE<0){stack[pick]=stack[--sp];continue;}
                int u=g.other(bestE,v);p.tree[bestE]=true;seen[u]=true;via[u]=bestE;stack[sp++]=u;}}
    }
    /** Edge-aware recursive division over the lattice rectangle, then reconnected inside the domain. */
    private static void divisionTree(Plan p,boolean[] valid){
        Graph g=p.g;int cols=p.cols,rows=p.rows;Random rng=new Random(p.o.seed*7+3);
        boolean[] hOpen=new boolean[cols*rows],vOpen=new boolean[cols*rows];Arrays.fill(hOpen,true);Arrays.fill(vOpen,true);
        double cw=p.field.widthMm/cols,ch=p.field.heightMm/rows;float[] L=new float[cols*rows];
        for(int j=0;j<rows;j++)for(int i=0;i<cols;i++)L[j*cols+i]=(float)p.field.lightAt((i+.5)*cw,(j+.5)*ch);
        ArrayDeque<int[]> stack=new ArrayDeque<>();stack.push(new int[]{0,0,cols,rows});
        while(!stack.isEmpty()){int[] c=stack.pop();int x0=c[0],y0=c[1],x1=c[2],y1=c[3],wd=x1-x0,ht=y1-y0;if(wd<2||ht<2)continue;
            boolean horizontal=ht>wd||(ht==wd&&rng.nextBoolean());
            if(horizontal){int best=-1;double bs=-1;for(int t=0;t<Math.min(6,ht-1);t++){int y=y0+rng.nextInt(ht-1);double s=0;for(int x=x0;x<x1;x++)s+=Math.abs(L[y*cols+x]-L[(y+1)*cols+x]);s=s/wd+.08*rng.nextDouble();if(s>bs){bs=s;best=y;}}
                int door=-1;double ds=9;for(int t=0;t<3;t++){int x=x0+rng.nextInt(wd);double s=Math.abs(L[best*cols+x]-L[(best+1)*cols+x]);if(s<ds){ds=s;door=x;}}
                for(int x=x0;x<x1;x++)if(x!=door)vOpen[best*cols+x]=false;
                stack.push(new int[]{x0,y0,x1,best+1});stack.push(new int[]{x0,best+1,x1,y1});}
            else{int best=-1;double bs=-1;for(int t=0;t<Math.min(6,wd-1);t++){int x=x0+rng.nextInt(wd-1);double s=0;for(int y=y0;y<y1;y++)s+=Math.abs(L[y*cols+x]-L[y*cols+x+1]);s=s/ht+.08*rng.nextDouble();if(s>bs){bs=s;best=x;}}
                int door=-1;double ds=9;for(int t=0;t<3;t++){int y=y0+rng.nextInt(ht);double s=Math.abs(L[y*cols+best]-L[y*cols+best+1]);if(s<ds){ds=s;door=y;}}
                for(int y=y0;y<y1;y++)if(y!=door)hOpen[y*cols+best]=false;
                stack.push(new int[]{x0,y0,best+1,y1});stack.push(new int[]{best+1,y0,x1,y1});}}
        DSU d=new DSU(g.n);p.tree=new boolean[g.m];
        for(int e=0;e<g.m;e++){if(!valid[e])continue;int a=g.ea[e],b=g.eb[e];int ia=g.row[a]*cols+g.col[a];boolean open=g.row[a]==g.row[b]?hOpen[ia]:vOpen[ia];
            if(open&&d.join(a,b))p.tree[e]=true;}
        Integer[] order=new Integer[g.m];double[] w=new double[g.m];for(int e=0;e<g.m;e++){order[e]=e;w[e]=rng.nextDouble();}
        Arrays.sort(order,(a,b)->w[a]!=w[b]?Double.compare(w[a],w[b]):Integer.compare(a,b));
        for(int e:order){if(!valid[e]||p.tree[e])continue;if(d.join(g.ea[e],g.eb[e]))p.tree[e]=true;}
    }
    /** Hidden picture: the solution visits every dark 2×2 block (spliced block-tree cycle), cut at the boundary. */
    private static void hiddenTree(Plan p,boolean[] valid){
        Graph g=p.g;int cols=p.cols,rows=p.rows;int[] node=new int[cols*rows];Arrays.fill(node,-1);for(int i=0;i<g.n;i++)node[g.row[i]*cols+g.col[i]]=i;
        HashMap<Long,Integer> edgeOf=new HashMap<>();for(int e=0;e<g.m;e++)if(valid[e])edgeOf.put(key(g.ea[e],g.eb[e]),e);
        int bx=cols/2,by=rows/2,nb=bx*by;boolean[] ok=new boolean[nb];double[] tone=new double[nb];
        for(int b=0;b<nb;b++){int k=(b/bx*2)*cols+(b%bx)*2;int c0=node[k],c1=node[k+1],c2=node[k+cols],c3=node[k+cols+1];
            if(c0<0||c1<0||c2<0||c3<0)continue;
            if(edge(edgeOf,c0,c1)<0||edge(edgeOf,c0,c2)<0||edge(edgeOf,c1,c3)<0||edge(edgeOf,c2,c3)<0)continue;
            ok[b]=true;tone[b]=1-(p.field.lightAt(g.x[c0],g.y[c0])+p.field.lightAt(g.x[c1],g.y[c1])+p.field.lightAt(g.x[c2],g.y[c2])+p.field.lightAt(g.x[c3],g.y[c3]))/4;}
        // Root: a block whose west (or other) side has two clear exits.
        int root=-1,side=-1;double bestScore=Double.MAX_VALUE;
        for(int b=0;b<nb;b++){if(!ok[b])continue;int k=(b/bx*2)*cols+(b%bx)*2;int[] c={node[k],node[k+1],node[k+cols+1],node[k+cols]};
            for(int s=0;s<4;s++){int a=c[(s+3)%4],bb=c[s];double[] dir=s==0?new double[]{0,-1}:s==1?new double[]{1,0}:s==2?new double[]{0,1}:new double[]{-1,0};
                // s: 0 north (TL,TR), 1 east (TR,BR), 2 south (BR,BL), 3 west (BL,TL)
                int ca=s==0?c[0]:s==1?c[1]:s==2?c[2]:c[3],cb=s==0?c[1]:s==1?c[2]:s==2?c[3]:c[0];
                if(exitLength(p,ca,dir,null)<0||exitLength(p,cb,dir,null)<0)continue;
                double score=g.x[ca]+.5*Math.abs(g.y[ca]-p.field.heightMm/2)+(s==3?0:p.pitch*3);
                if(score<bestScore){bestScore=score;root=b;side=s;}}}
        if(root<0){kruskalTree(p,valid,null);return;}
        // Coarse tree over valid blocks (dark first), pruned to required dark blocks.
        ArrayList<int[]> ce=new ArrayList<>();
        for(int b=0;b<nb;b++){if(!ok[b])continue;int k=(b/bx*2)*cols+(b%bx)*2;
            if(b%bx+1<bx&&ok[b+1]&&edge(edgeOf,node[k+1],node[k+2])>=0&&edge(edgeOf,node[k+cols+1],node[k+cols+2])>=0)ce.add(new int[]{b,b+1,0});
            if(b/bx+1<by&&ok[b+bx]&&edge(edgeOf,node[k+cols],node[k+2*cols])>=0&&edge(edgeOf,node[k+cols+1],node[k+2*cols+1])>=0)ce.add(new int[]{b,b+bx,1});}
        ce.sort((u,v)->{double a=2-tone[u[0]]-tone[u[1]],b=2-tone[v[0]]-tone[v[1]];return a!=b?Double.compare(a,b):u[0]!=v[0]?Integer.compare(u[0],v[0]):Integer.compare(u[1],v[1]);});
        DSU coarse=new DSU(nb);ArrayList<int[]>[] adj=bucketGridArr(nb);
        for(int[] e:ce)if(coarse.join(e[0],e[1])){adj[e[0]].add(e);adj[e[1]].add(e);}
        boolean[] keep=new boolean[nb];int rc=coarse.root(root);
        for(int b=0;b<nb;b++)keep[b]=ok[b]&&coarse.root(b)==rc;
        boolean[] required=new boolean[nb];for(int b=0;b<nb;b++)required[b]=keep[b]&&tone[b]>=.52;required[root]=true;
        int[] deg=new int[nb];for(int b=0;b<nb;b++)if(keep[b])for(int[] e:adj[b])if(keep[e[0]]&&keep[e[1]])deg[b]++;
        ArrayDeque<Integer> q=new ArrayDeque<>();for(int b=0;b<nb;b++)if(keep[b]&&!required[b]&&deg[b]<=1)q.add(b);
        while(!q.isEmpty()){int b=q.remove();if(!keep[b]||required[b]||deg[b]>1)continue;keep[b]=false;for(int[] e:adj[b]){int o=e[0]==b?e[1]:e[0];if(keep[o]){deg[o]--;if(!required[o]&&deg[o]<=1)q.add(o);}}}
        p.tree=new boolean[g.m];DSU d=new DSU(g.n);
        // Each kept block: four-cycle. Splice along kept coarse edges.
        HashSet<Long> open=new HashSet<>();
        for(int b=0;b<nb;b++){if(!keep[b])continue;int k=(b/bx*2)*cols+(b%bx)*2;int c0=node[k],c1=node[k+1],c2=node[k+cols],c3=node[k+cols+1];
            open.add(key(c0,c1));open.add(key(c0,c2));open.add(key(c1,c3));open.add(key(c2,c3));}
        for(int b=0;b<nb;b++){if(!keep[b])continue;int k=(b/bx*2)*cols+(b%bx)*2;
            for(int[] e:adj[b]){if(e[0]!=b||!keep[e[1]])continue;
                if(e[2]==0){int j=k+2;open.remove(key(node[k+1],node[k+cols+1]));open.remove(key(node[j],node[j+cols]));open.add(key(node[k+1],node[j]));open.add(key(node[k+cols+1],node[j+cols]));}
                else{int j=k+2*cols;open.remove(key(node[k+cols],node[k+cols+1]));open.remove(key(node[j],node[j+1]));open.add(key(node[k+cols],node[j]));open.add(key(node[k+cols+1],node[j+1]));}}}
        int k=(root/bx*2)*cols+(root%bx)*2;int[] c={node[k],node[k+1],node[k+cols+1],node[k+cols]};
        int a=side==0?c[0]:side==1?c[1]:side==2?c[2]:c[3],b=side==0?c[1]:side==1?c[2]:side==2?c[3]:c[0];
        if(!open.remove(key(a,b)))throw new IllegalStateException("Hidden route root edge missing");
        int kept=0;for(boolean v:keep)if(v)kept+=4;
        for(long kk:open){int e=edgeOf.get(kk);p.tree[e]=true;if(!d.join(g.ea[e],g.eb[e]))throw new IllegalStateException("Hidden route cycle");}
        // Remaining cells join without cycles (random Kruskal).
        Random rng=new Random(p.o.seed);Integer[] order=new Integer[g.m];double[] w=new double[g.m];for(int e=0;e<g.m;e++){order[e]=e;w[e]=rng.nextDouble();}
        Arrays.sort(order,(x,y)->w[x]!=w[y]?Double.compare(w[x],w[y]):Integer.compare(x,y));
        for(int e:order){if(!valid[e]||p.tree[e])continue;if(d.join(g.ea[e],g.eb[e]))p.tree[e]=true;}
        p.hiddenEnds=new int[]{a,b};p.hiddenDir=side==0?new double[]{0,-1}:side==1?new double[]{1,0}:side==2?new double[]{0,1}:new double[]{-1,0};p.hiddenCells=kept;
    }
    @SuppressWarnings("unchecked") private static ArrayList<int[]>[] bucketGridArr(int n){ArrayList<int[]>[] a=new ArrayList[n];for(int i=0;i<n;i++)a[i]=new ArrayList<>(4);return a;}
    private static long key(int a,int b){return a<b?((long)a<<32)|b:((long)b<<32)|a;}
    private static int edge(HashMap<Long,Integer> m,int a,int b){if(a<0||b<0)return -1;Integer e=m.get(key(a,b));return e==null?-1:e;}

    // ------------------------------------------------------------------ components and endpoints

    private static void components(Plan p){
        Graph g=p.g;g.buildAdjacency(p.tree);int[] comp=new int[g.n];Arrays.fill(comp,-1);
        ArrayList<int[]> members=new ArrayList<>();int[] queue=new int[g.n];
        for(int s=0;s<g.n;s++){if(comp[s]>=0)continue;int t=0,r=0;queue[t++]=s;comp[s]=-2;
            while(r<t){int v=queue[r++];for(int k=g.adjStart[v];k<g.adjStart[v+1];k++){int u=g.other(g.adj[k],v);if(comp[u]==-1){comp[u]=-2;queue[t++]=u;}}}
            members.add(Arrays.copyOf(queue,t));for(int i=0;i<t;i++)comp[queue[i]]=members.size()-1;}
        // Largest components first; tiny ones stay solid vinyl.
        Integer[] order=new Integer[members.size()];for(int i=0;i<order.length;i++)order[i]=i;
        Arrays.sort(order,(a,b)->members.get(a).length!=members.get(b).length?Integer.compare(members.get(b).length,members.get(a).length):Integer.compare(members.get(a)[0],members.get(b)[0]));
        ArrayList<int[]> routes=new ArrayList<>();ArrayList<float[]> marks=new ArrayList<>();int[] finalComp=new int[g.n];Arrays.fill(finalComp,-1);
        boolean[] keepNode=new boolean[g.n];
        for(int oi:order){int[] mem=members.get(oi);
            int needed=p.o.thumbnail?3:MIN_COMPONENT;
            if(mem.length<needed||routes.size()>=64){p.dropC++;p.dropN+=mem.length;continue;}
            int[] ends=endpoints(p,mem,comp,oi);
            if(ends==null){p.dropC++;p.dropN+=mem.length;continue;}
            int id=routes.size();for(int v:mem){finalComp[v]=id;keepNode[v]=true;}
            routes.add(path(g,ends[0],ends[1]));marks.add(null);
        }
        // Remove dropped nodes' edges from the tree (they become solid wall).
        for(int e=0;e<g.m;e++)if(p.tree[e]&&!keepNode[g.ea[e]])p.tree[e]=false;
        p.comp=finalComp;p.routes=routes.toArray(new int[0][]);p.markers=new float[p.routes.length][];
        g.buildAdjacency(p.tree);
    }
    /** Choose start (left-most clear exit) and finish (far, right-hand, difficulty percentile of tree distance). */
    private static int[] endpoints(Plan p,int[] mem,int[] comp,int c){
        Graph g=p.g;
        if(p.hiddenEnds!=null&&comp[p.hiddenEnds[0]]==c&&comp[p.hiddenEnds[1]]==c){
            int a=p.hiddenEnds[0],b=p.hiddenEnds[1];double la=exitLength(p,a,p.hiddenDir,null),lb=exitLength(p,b,p.hiddenDir,null);
            if(la>=0&&lb>=0){addOpening(p,a,p.hiddenDir,la,true);addOpening(p,b,p.hiddenDir,lb,false);return new int[]{a,b};}}
        double minX=1e9,maxX=-1e9,minY=1e9,maxY=-1e9;for(int v:mem){minX=Math.min(minX,g.x[v]);maxX=Math.max(maxX,g.x[v]);minY=Math.min(minY,g.y[v]);maxY=Math.max(maxY,g.y[v]);}
        double diam=Math.hypot(maxX-minX,maxY-minY),cy=(minY+maxY)/2;
        // Boundary candidates with a clear exit.
        ArrayList<Integer> cand=new ArrayList<>();HashMap<Integer,double[]> dirOf=new HashMap<>();
        for(int v:mem){if(p.field.sdfAt(g.x[v],g.y[v])<-(p.pitch*1.25+p.wall))continue;double[] dir=exitDirection(p,v);if(dir!=null){cand.add(v);dirOf.put(v,dir);}}
        // M10: manual endpoints apply to the largest region only (the first one placed).
        final boolean manual=!p.manualUsed&&p.o.mode!=Mode.HIDDEN&&(p.o.manualStart()||p.o.manualFinish());
        if(manual)p.manualUsed=true;
        if(p.o.mode==Mode.VORTEX){
            int centre=-1;double bd=Double.MAX_VALUE;for(int v:mem){double d=p.field.sdfAt(g.x[v],g.y[v]);if(d<bd||d==bd&&v<centre){bd=d;centre=v;}}
            if(g.row[mem[0]]>=0){for(int v:mem)if(g.row[v]==0){centre=v;break;}}
            if(cand.isEmpty())return null;
            int[] dist=treeDistances(g,centre);cand.sort((a,b)->dist[a]!=dist[b]?Integer.compare(dist[a],dist[b]):Integer.compare(a,b));
            int s=cand.get(Math.min(cand.size()-1,(int)Math.round((cand.size()-1)*finishFraction(p.o.difficulty))));
            if(manual&&p.o.manualStart()){s=nearest(p,cand,p.o.startX,p.o.startY);p.manualStartNode=s;}
            double[] dir=dirOf.get(s);addOpening(p,s,dir,exitLength(p,s,dir,null),true);p.vortexCentre.put(c,centre);
            return new int[]{s,centre};}
        if(cand.size()<2)return null;
        int start=-1;double bs=Double.MAX_VALUE;for(int v:cand){double s=g.x[v]+.6*Math.abs(g.y[v]-cy);if(s<bs||s==bs&&v<start){bs=s;start=v;}}
        if(manual&&p.o.manualStart()){start=nearest(p,cand,p.o.startX,p.o.startY);p.manualStartNode=start;}
        double[] sdir=dirOf.get(start);addOpening(p,start,sdir,exitLength(p,start,sdir,null),true);
        int[] dist=treeDistances(g,start);
        if(manual&&p.o.manualFinish()){
            // Any eligible exit except the start, clear of the start opening; nearest to the request.
            ArrayList<Integer> ok=new ArrayList<>();
            for(int v:cand)if(v!=start&&exitLength(p,v,dirOf.get(v),null)>=0)ok.add(v);
            if(!ok.isEmpty()){
                int finish=nearest(p,ok,p.o.finishX,p.o.finishY);p.manualFinishNode=finish;
                double[] fdir=dirOf.get(finish);addOpening(p,finish,fdir,exitLength(p,finish,fdir,null),false);
                return new int[]{start,finish};
            }
            // No eligible finish exit besides the start: fall through to automatic placement.
        }
        ArrayList<Integer> far=new ArrayList<>();
        for(int v:cand){if(v==start)continue;double e=Math.hypot(g.x[v]-g.x[start],g.y[v]-g.y[start]);if(e>=.45*diam&&g.x[v]>=g.x[start]+.3*(maxX-minX))far.add(v);}
        if(far.isEmpty())for(int v:cand){if(v!=start&&Math.hypot(g.x[v]-g.x[start],g.y[v]-g.y[start])>=.3*diam)far.add(v);}
        if(far.isEmpty())for(int v:cand)if(v!=start)far.add(v);
        // The finish opening must stay clear of the start opening.
        far.removeIf(v->exitLength(p,v,dirOf.get(v),null)<0);
        if(far.isEmpty()){p.openings.remove(p.openings.size()-1);return null;}
        far.sort((a,b)->dist[a]!=dist[b]?Integer.compare(dist[a],dist[b]):Integer.compare(a,b));
        int finish=far.get((int)Math.round((far.size()-1)*finishFraction(p.o.difficulty)));
        double[] fdir=dirOf.get(finish);addOpening(p,finish,fdir,exitLength(p,finish,fdir,null),false);
        return new int[]{start,finish};
    }
    /** Candidate nearest to a normalised artwork position (ties: lower node id). */
    private static int nearest(Plan p,List<Integer> cand,double nx,double ny){
        double tx=nx*p.field.widthMm,ty=ny*p.field.heightMm;int best=-1;double bd=Double.MAX_VALUE;
        for(int v:cand){double d=Math.hypot(p.g.x[v]-tx,p.g.y[v]-ty);if(d<bd||d==bd&&v<best){bd=d;best=v;}}
        return best;
    }
    private static double finishFraction(int difficulty){return new double[]{.35,.6,.82,1}[difficulty];}
    private static int[] treeDistances(Graph g,int s){int[] d=new int[g.n];Arrays.fill(d,-1);int[] q=new int[g.n];int t=0,r=0;q[t++]=s;d[s]=0;
        while(r<t){int v=q[r++];for(int k=g.adjStart[v];k<g.adjStart[v+1];k++){int u=g.other(g.adj[k],v);if(d[u]<0){d[u]=d[v]+1;q[t++]=u;}}}return d;}
    private static int[] path(Graph g,int a,int b){int[] prev=new int[g.n];Arrays.fill(prev,-1);int[] q=new int[g.n];int t=0,r=0;q[t++]=a;prev[a]=a;
        while(r<t&&prev[b]<0){int v=q[r++];for(int k=g.adjStart[v];k<g.adjStart[v+1];k++){int u=g.other(g.adj[k],v);if(prev[u]<0){prev[u]=v;q[t++]=u;}}}
        if(prev[b]<0)throw new IllegalStateException("Unsolvable maze component");
        int len=1;for(int v=b;v!=a;v=prev[v])len++;int[] route=new int[len];int v=b;for(int i=len-1;i>=0;i--){route[i]=v;v=prev[v];}return route;}
    /** Outward direction for an opening at node v, or null when no clear exit exists. */
    private static double[] exitDirection(Plan p,int v){
        Graph g=p.g;double x=g.x[v],y=g.y[v];
        if(p.box||p.o.mode==Mode.MULTILAYER){double[][] dirs={{-1,0},{1,0},{0,-1},{0,1}};double best=Double.MAX_VALUE;double[] out=null;
            for(double[] d:dirs){double l=exitLength(p,v,d,null);if(l>=0&&l<best){best=l;out=d;}}return out;}
        double[] n=p.field.outward(x,y);
        for(double a:new double[]{0,.3,-.3}){double c=Math.cos(a),s=Math.sin(a);double[] d={n[0]*c-n[1]*s,n[0]*s+n[1]*c};if(exitLength(p,v,d,null)>=0)return d;}
        return null;
    }
    /** Length of a clear exit ray from node v (beyond the domain), or -1 if blocked. */
    private static double exitLength(Plan p,int v,double[] d,double[] ignored){
        Graph g=p.g;double x=g.x[v],y=g.y[v],step=Math.max(.08,p.pitch*.1),limit=p.pitch*1.6+p.wall+p.pass;double rr=p.pass/2;
        double len=-1;
        for(double t=step;t<=limit;t+=step){double sx=x+d[0]*t,sy=y+d[1]*t;double sd=p.field.sdfAt(sx,sy);
            if(sd>rr+p.wall*.5){len=t+rr+step*2;break;}}
        if(len<0)return -1;
        // The mouth must open to the OUTER exterior and never re-enter artwork (another region, a Snip hole).
        {double bx=x+d[0]*len,by=y+d[1]*len;if(!p.field.outerOutside(bx,by))return -1;
            double reach=p.pitch*1.6*2.7+p.wall;
            for(double t=len;t<=len+reach;t+=step){double sx=x+d[0]*t,sy=y+d[1]*t;if(sx<-reach||sy<-reach||sx>p.field.widthMm+reach||sy>p.field.heightMm+reach)break;
                if(p.field.sdfAt(sx,sy)<rr+p.wall)return -1;}}
        double ex=x+d[0]*len,ey=y+d[1]*len;double need=p.pass+p.wall+p.fillet*.5;
        // Clear of every corridor that does not touch v, and of other openings.
        if(p.rooms){
            for(int q=0;q<g.vnA.length;q++){if(g.vnA[q]!=v&&g.vnB[q]!=v)continue;int o=g.vnA[q]==v?g.vnB[q]:g.vnA[q];double nx=g.x[o]-x,ny=g.y[o]-y,l=Math.hypot(nx,ny);nx/=l;ny/=l;
                double mx=(x+g.x[o])/2,my=(y+g.y[o])/2;
                for(double t=0;t<=len;t+=step){double sx=x+d[0]*t,sy=y+d[1]*t;if(p.field.sdfAt(sx,sy)>0)break;if((sx-mx)*nx+(sy-my)*ny>-(rr+p.wall))return -1;}}}
        else if(p.tree!=null)for(int e=0;e<g.m;e++){if(!p.tree[e]||g.ea[e]==v||g.eb[e]==v)continue;
            {int k0=g.ps[e];double x0=Math.min(x,ex)-need,x1=Math.max(x,ex)+need,y0=Math.min(y,ey)-need,y1=Math.max(y,ey)+need;
                double ux=g.poly[k0],uy=g.poly[k0+1],vx=g.poly[g.ps[e+1]-2],vy=g.poly[g.ps[e+1]-1];double sp=p.pitch*1.2;
                if(Math.max(ux,vx)+sp<x0||Math.min(ux,vx)-sp>x1||Math.max(uy,vy)+sp<y0||Math.min(uy,vy)-sp>y1)continue;}
            for(int k=g.ps[e];k+3<g.ps[e+1];k+=2)if(segSeg(x,y,ex,ey,g.poly[k],g.poly[k+1],g.poly[k+2],g.poly[k+3])<need)return -1;}
        for(double[] op:p.openings)if(segSeg(x,y,ex,ey,op[0],op[1],op[2],op[3])<need+p.pass)return -1;
        return len;
    }
    private static void addOpening(Plan p,int v,double[] d,double len,boolean start){
        Graph g=p.g;p.openings.add(new double[]{g.x[v],g.y[v],g.x[v]+d[0]*len,g.y[v]+d[1]*len,v,start?1:0,d[0],d[1]});
    }

    // ------------------------------------------------------------------ tone → passage width

    private static void radii(Plan p){
        Graph g=p.g;MazeImageField f=p.field;int n=g.n;double rmin=p.pass/2;p.r=new double[n];
        double[] L=new double[n];int[] deg=new int[n];
        for(int e=0;e<g.m;e++)if(p.tree[e]){double l=g.length(e);L[g.ea[e]]+=l;L[g.eb[e]]+=l;deg[g.ea[e]]++;deg[g.eb[e]]++;}
        double cell=Math.sqrt(meanArea(g));
        double[] cap=new double[n];
        for(int i=0;i<n;i++){
            double rmax=p.box||p.o.mode==Mode.MULTILAYER?(p.pitch-p.wall)/2:(cell*.87-p.wall-p.fillet*.5)/2;
            cap[i]=Math.min(rmax,p.box&&!f.rectangular?rmax:boundaryCap(p,g.x[i],g.y[i]));}
        if(p.box&&!f.rectangular){
            for(int i=0;i<n;i++)if(p.comp[i]>=0)cap[i]=boxCap(p,g.x[i],g.y[i],g.x[i],g.y[i],rmin,Math.max(rmin,cap[i]));
            for(int e=0;e<g.m;e++){if(!p.tree[e])continue;int a=g.ea[e],b=g.eb[e];double c=boxCap(p,g.x[a],g.y[a],g.x[b],g.y[b],rmin,Math.max(rmin,Math.min(cap[a],cap[b])));
                // The corridor is drawn at min(ra,rb): capping the smaller end is enough, but both stay safe.
                cap[a]=Math.min(cap[a],Math.max(c,cap[a]<=cap[b]?c:cap[a]));cap[b]=Math.min(cap[b],Math.max(c,cap[b]<cap[a]?c:cap[b]));}
        }
        // Every corridor point keeps a wall to the domain edge.
        double step=Math.max(.12,p.pitch*.12);
        for(int e=0;e<g.m;e++){if(!p.tree[e])continue;int a=g.ea[e],b=g.eb[e];if(p.box&&!f.rectangular)continue;
            for(int k=g.ps[e];k+3<g.ps[e+1];k+=2){double ax=g.poly[k],ay=g.poly[k+1],bx=g.poly[k+2],by=g.poly[k+3];int s=Math.max(1,(int)Math.ceil(Math.hypot(bx-ax,by-ay)/step));
                for(int t=0;t<=s;t++){double x=ax+(bx-ax)*t/s,y=ay+(by-ay)*t/s;double c=boundaryCap(p,x,y);
                    double along=(k-g.ps[e]+(double)t/s*2)/(g.ps[e+1]-g.ps[e]-2);
                    if(p.box){if(along<=.5)cap[a]=Math.min(cap[a],c);else cap[b]=Math.min(cap[b],c);}else{cap[a]=Math.min(cap[a],c);cap[b]=Math.min(cap[b],c);}}}}
        // Non-adjacent corridors keep a full wall between them: linear constraints on the tapered radii.
        Constraints cs=p.box?null:constraints(p);
        double[] hiR=new double[n];for(int i=0;i<n;i++)hiR[i]=Math.max(rmin,cap[i]);
        if(cs!=null)cs.project(hiR,rmin);
        double[] Rlo=new double[n],Rhi=new double[n];
        double lo=1,hi=0;
        for(int i=0;i<n;i++){if(p.comp[i]<0)continue;double Li=.5*(2*p.pitch)+.5*Math.max(L[i],p.pitch);double a=g.area[i];
            Rlo[i]=Math.min(1,rmin*Li/a);Rhi[i]=Math.min(1,hiR[i]*Li/a);lo=Math.min(lo,Rlo[i]);hi=Math.max(hi,Rhi[i]);}
        // Robust range: the 90th percentile of the per-cell maximum, not a single outlier cell.
        double[] his=new double[n];int hk=0;for(int i=0;i<n;i++)if(p.comp[i]>=0)his[hk++]=Rhi[i];Arrays.sort(his,0,hk);if(hk>0)hi=Math.max(lo+1e-3,his[(int)(hk*.9)]);
        // Reflectance range the physical lattice can show; map perceptual lightness linearly in L*.
        double lstarLo=lstar(Math.max(lo,1e-4)),lstarHi=lstar(Math.max(hi,lo+1e-3));
        for(int i=0;i<n;i++){
            if(p.comp[i]<0){p.r[i]=0;continue;}
            if(cap[i]<rmin-1e-6)throw new IllegalStateException("Maze clearance violated at node "+i);
            double t=p.o.mode==Mode.HIDDEN?.42:f.meanLight(g.x[i],g.y[i],Math.max(f.tpx,.5*Math.sqrt(g.area[i])));
            double target=MazeImageField.luminanceOf(lstarLo+(lstarHi-lstarLo)*t);
            double Li=.5*(2*p.pitch)+.5*Math.max(L[i],p.pitch);
            double r=target*g.area[i]/Li*(p.angular?Math.sqrt(2):1); // drawn width is 2r/√2 for angular corridors
            p.r[i]=Math.max(rmin,Math.min(hiR[i],r));
        }
        if(cs!=null){cs.project(p.r,rmin);cs.verify(p.r,rmin);}
        if(Boolean.getBoolean("maze.prof")){double sc=0,sh=0,sr=0;int k=0,atMin=0,capMin=0;for(int i=0;i<n;i++)if(p.comp[i]>=0){sc+=cap[i];sh+=hiR[i];sr+=p.r[i];k++;if(p.r[i]<=rmin+1e-6)atMin++;if(hiR[i]<=rmin+1e-6)capMin++;}
            System.out.printf(Locale.ROOT,"  radii: cap %.3f hiR %.3f r %.3f rmin %.3f atMin %d hiAtMin %d n %d Llo %.2f Lhi %.2f cons %d%n",sc/k,sh/k,sr/k,rmin,atMin,capMin,k,lstarLo,lstarHi,cs==null?0:cs.n);}
        if(p.rooms)roomWalls(p);
        markersAndOpenings(p);
    }
    /** Largest passage half-width at (x,y) that keeps a full wall to the domain edge. Square (box) passages
     * reach diagonally, so the distance is divided by the L1 norm of the boundary normal (1 on axis-aligned
     * edges, √2 on diagonal ones). A small margin covers sampling between corridor samples. */
    private static double boundaryCap(Plan p,double x,double y){
        double sd=p.field.sdfAt(x,y);double c=-sd-p.wall-.08-p.fillet*.5;
        if(p.box&&!p.field.rectangular){double[] nrm=p.field.outward(x,y);c/=Math.abs(nrm[0])+Math.abs(nrm[1]);}
        return c;
    }
    private static double lstar(double y){return y>0.008856?(116*Math.cbrt(y)-16)/100:903.3*y/100;}
    private static double meanArea(Graph g){double s=0;for(int i=0;i<g.n;i++)s+=g.area[i];return g.n==0?1:s/g.n;}
    /** Linear clearance constraints Σ w·r ≤ D between radii of non-adjacent corridors (and openings). */
    static final class Constraints { int n;int[] v=new int[256];double[] w=new double[256],d=new double[64];
        void add(int a,double wa,int b,double wb,int c,double wc,int e,double we,double D){
            if(4*n+4>v.length){v=Arrays.copyOf(v,v.length*2);w=Arrays.copyOf(w,w.length*2);}if(n==d.length)d=Arrays.copyOf(d,n*2);
            int k=4*n;v[k]=a;w[k]=wa;v[k+1]=b;w[k+1]=wb;v[k+2]=c;w[k+2]=wc;v[k+3]=e;w[k+3]=we;d[n]=D;n++;}
        /** Cyclic projection onto each half-space, radii clamped at rmin (feasible: Σw = 2, D ≥ 2·rmin). */
        void project(double[] r,double rmin){
            for(int it=0;it<12;it++){boolean moved=false;
                for(int c=0;c<n;c++){int k=4*c;double lhs=0,ww=0;for(int j=0;j<4;j++){lhs+=w[k+j]*r[v[k+j]];if(r[v[k+j]]>rmin)ww+=w[k+j]*w[k+j];}
                    double ex=lhs-d[c];if(ex<=1e-9||ww<=0)continue;moved=true;
                    for(int j=0;j<4;j++){int q=v[k+j];if(r[q]>rmin)r[q]=Math.max(rmin,r[q]-ex*w[k+j]/ww);}}
                if(!moved)return;}
            // Guaranteed finish: any residual violation drops its radii to the minimum.
            for(int c=0;c<n;c++){int k=4*c;double lhs=0;for(int j=0;j<4;j++)lhs+=w[k+j]*r[v[k+j]];if(lhs>d[c]+1e-9)for(int j=0;j<4;j++)if(w[k+j]>0)r[v[k+j]]=rmin;}
        }
        void verify(double[] r,double rmin){for(int c=0;c<n;c++){int k=4*c;double lhs=0;for(int j=0;j<4;j++)lhs+=w[k+j]*r[v[k+j]];
            if(lhs>d[c]+1e-6)throw new IllegalStateException("Maze corridor clearance violated");}}
    }
    /** Closest approach of two polylines: distance and the fractional position along each. */
    private static void closest(Graph g,int e,int f,double[] out,double[] c){double best=Double.MAX_VALUE,te=0,tf=0;int se=(g.ps[e+1]-g.ps[e])/2-1,sf=(g.ps[f+1]-g.ps[f])/2-1;
        for(int a=0;a<se;a++)for(int b=0;b<sf;b++){int ka=g.ps[e]+2*a,kb=g.ps[f]+2*b;
            segClosest(g.poly[ka],g.poly[ka+1],g.poly[ka+2],g.poly[ka+3],g.poly[kb],g.poly[kb+1],g.poly[kb+2],g.poly[kb+3],c);
            if(c[0]<best){best=c[0];te=(a+c[1])/se;tf=(b+c[2])/sf;}}
        out[0]=best;out[1]=te;out[2]=tf;}
    /** Distance between segments AB and CD with the parameters of the closest points (sampled refinement). */
    static double[] segClosest(double ax,double ay,double bx,double by,double cx,double cy,double dx,double dy){double[] o=new double[3];segClosest(ax,ay,bx,by,cx,cy,dx,dy,o);return o;}
    /** Distance between segments AB and CD and the parameters of the closest points, into out[0..2] (no allocation). */
    static void segClosest(double ax,double ay,double bx,double by,double cx,double cy,double dx,double dy,double[] out){
        if(intersects(ax,ay,bx,by,cx,cy,dx,dy)){out[0]=0;out[1]=.5;out[2]=.5;return;}
        double best=Double.MAX_VALUE,s=0,t=0;
        double ux=dx-cx,uy=dy-cy,l=ux*ux+uy*uy;
        for(int k=0;k<2;k++){double qx=k==0?ax:bx,qy=k==0?ay:by;double tt=l<1e-18?0:Math.max(0,Math.min(1,((qx-cx)*ux+(qy-cy)*uy)/l));double ex=qx-cx-tt*ux,ey=qy-cy-tt*uy,d=Math.sqrt(ex*ex+ey*ey);if(d<best){best=d;s=k;t=tt;}}
        double vx=bx-ax,vy=by-ay,m=vx*vx+vy*vy;
        for(int k=0;k<2;k++){double qx=k==0?cx:dx,qy=k==0?cy:dy;double ss=m<1e-18?0:Math.max(0,Math.min(1,((qx-ax)*vx+(qy-ay)*vy)/m));double ex=qx-ax-ss*vx,ey=qy-ay-ss*vy,d=Math.sqrt(ex*ex+ey*ey);if(d<best){best=d;s=ss;t=k;}}
        out[0]=best;out[1]=s;out[2]=t;}
    private static void sampled(Graph g,Constraints cs,int e,int f,double reach,double extra){
        int k0=g.ps[e],segs=(g.ps[e+1]-k0)/2-1;int fs=(g.ps[f+1]-g.ps[f])/2-1;
        for(int h=0;h<=2*segs;h++){double t=h/(2.0*segs);int a=Math.min(segs-1,h/2);double local=h/2.0-a;
            int k=k0+2*a;double x=g.poly[k]+(g.poly[k+2]-g.poly[k])*local,y=g.poly[k+1]+(g.poly[k+3]-g.poly[k+1])*local;
            double best=Double.MAX_VALUE,u=0;
            for(int b=0;b<fs;b++){int q=g.ps[f]+2*b;double ax=g.poly[q],ay=g.poly[q+1],bx=g.poly[q+2],by=g.poly[q+3],dx=bx-ax,dy=by-ay,l=dx*dx+dy*dy;
                double tt=l<1e-18?0:Math.max(0,Math.min(1,((x-ax)*dx+(y-ay)*dy)/l));double ex=x-ax-tt*dx,ey=y-ay-tt*dy,d=Math.sqrt(ex*ex+ey*ey);if(d<best){best=d;u=(b+tt)/fs;}}
            if(best<=reach)cs.add(g.ea[e],1-t,g.eb[e],t,g.ea[f],1-u,g.eb[f],u,best-extra);}
    }
    private static Constraints constraints(Plan p){
        Graph g=p.g;Constraints cs=new Constraints();double reach=2*p.pitch+p.wall;double cell=Math.max(p.pitch*1.5,reach);int bw=(int)Math.ceil(p.field.widthMm/cell)+2,bh=(int)Math.ceil(p.field.heightMm/cell)+2;
        double extra=p.wall+p.fillet*.5;
        ArrayList<Integer>[] grid=bucketGrid(bw*bh);
        for(int e=0;e<g.m;e++){if(!p.tree[e])continue;double[] bb=bbox(g,e);for(int y=bi(bb[1],cell,bh);y<=bi(bb[3],cell,bh);y++)for(int x=bi(bb[0],cell,bw);x<=bi(bb[2],cell,bw);x++)grid[y*bw+x].add(e);}
        int[] stamp=new int[g.m];Arrays.fill(stamp,-1);double[] c=new double[3],scratch=new double[3];
        for(int e=0;e<g.m;e++){if(!p.tree[e])continue;if((e&1023)==0)cancel();double[] bb=bbox(g,e);
            for(int y=bi(bb[1]-reach,cell,bh);y<=bi(bb[3]+reach,cell,bh);y++)for(int x=bi(bb[0]-reach,cell,bw);x<=bi(bb[2]+reach,cell,bw);x++)
                for(int f2:grid[y*bw+x]){if(f2<=e||stamp[f2]==e)continue;stamp[f2]=e;if(g.ea[f2]==g.ea[e]||g.ea[f2]==g.eb[e]||g.eb[f2]==g.ea[e]||g.eb[f2]==g.eb[e])continue;
                    closest(g,e,f2,c,scratch);if(c[0]>reach)continue;
                    cs.add(g.ea[e],1-c[1],g.eb[e],c[1],g.ea[f2],1-c[2],g.eb[f2],c[2],c[0]-extra);
                    // Near-parallel corridors have no unique closest point: also constrain every vertex and
                    // segment midpoint of each corridor against the other (tapered radii bulge at nodes).
                    sampled(g,cs,e,f2,reach,extra);sampled(g,cs,f2,e,reach,extra);}}
        for(double[] op:p.openings){int v=(int)op[4];
            for(int e=0;e<g.m;e++){if(!p.tree[e]||g.ea[e]==v||g.eb[e]==v)continue;double best=1e9,te=0;int se=(g.ps[e+1]-g.ps[e])/2-1;
                for(int a=0;a<se;a++){int k=g.ps[e]+2*a;segClosest(op[0],op[1],op[2],op[3],g.poly[k],g.poly[k+1],g.poly[k+2],g.poly[k+3],c);if(c[0]<best){best=c[0];te=(a+c[2])/se;}}
                if(best<reach*2)cs.add(v,1,g.ea[e],1-te,g.eb[e],te,v,0,best-extra);}}
        return cs;
    }
    /** Tonal wall half-thickness of site i before doorway limits (darker photo → thicker walls). */
    private static double toneHw(Plan p,int i,double inr){
        Graph g=p.g;double hmin=p.wall/2;double hmax=Math.max(hmin,Math.min(inr-p.pass/2-.05,p.pitch*.42));
        double t=p.field.meanLight(g.x[i],g.y[i],.5*Math.sqrt(Math.max(g.area[i],1e-6)));
        return hmin+(hmax-hmin)*Math.pow(Math.min(1,Math.max(0,1-t)),.7);
    }
    private static boolean touch(float[] v,int q,int r){for(int a=0;a<2;a++)for(int b=0;b<2;b++)if(Math.hypot(v[4*q+2*a]-v[4*r+2*b],v[4*q+2*a+1]-v[4*r+2*b+1])<.02)return true;return false;}
    private static double[] inradii(Graph g){double[] inr=new double[g.n];Arrays.fill(inr,1e9);
        for(int q=0;q<g.vnA.length;q++){int a=g.vnA[q],b=g.vnB[q];double d=Math.hypot(g.x[a]-g.x[b],g.y[a]-g.y[b])/2;inr[a]=Math.min(inr[a],d);inr[b]=Math.min(inr[b],d);}return inr;}
    /** Voronoi walls: half-thickness per site from tone, per wall the mean of its two sites, capped so every
     * doorway (open Voronoi edge) keeps the full passage width between the walls meeting at its ends. */
    private static void roomWalls(Plan p){
        Graph g=p.g;int n=g.n,vn=g.vnA.length;p.hw=new double[n];Arrays.fill(p.hw,p.wall/2);double[] inr=new double[n];Arrays.fill(inr,1e9);
        for(int q=0;q<vn;q++){int a=g.vnA[q],b=g.vnB[q];double d=Math.hypot(g.x[a]-g.x[b],g.y[a]-g.y[b])/2;inr[a]=Math.min(inr[a],d);inr[b]=Math.min(inr[b],d);}
        double hmin=p.wall/2;
        for(int i=0;i<n;i++){if(p.comp[i]<0)continue;p.hw[i]=toneHw(p,i,inr[i]);}
        g.pairOpen=new boolean[vn];for(int e=0;e<g.m;e++)if(p.tree[e])g.pairOpen[g.edgePair[e]]=true;
        g.hwPair=new double[vn];for(int q=0;q<vn;q++)g.hwPair[q]=Math.max(hmin,(p.hw[g.vnA[q]]+p.hw[g.vnB[q]])/2);
        int[] st=new int[n+1];for(int q=0;q<vn;q++){st[g.vnA[q]+1]++;st[g.vnB[q]+1]++;}for(int i=0;i<n;i++)st[i+1]+=st[i];
        int[] lst=new int[st[n]];int[] fill=st.clone();for(int q=0;q<vn;q++){lst[fill[g.vnA[q]]++]=q;lst[fill[g.vnB[q]]++]=q;}
        for(int q0=0;q0<vn;q0++){if(!g.pairOpen[q0])continue;
            float[] v=g.vseg;double x1=v[4*q0],y1=v[4*q0+1],x2=v[4*q0+2],y2=v[4*q0+3],len=Math.hypot(x2-x1,y2-y1);double cap=Math.max(hmin,(len-p.pass-.3*p.pass)/2-.03);
            for(int site:new int[]{g.vnA[q0],g.vnB[q0]})for(int k=st[site];k<st[site+1];k++){int q=lst[k];if(q==q0||g.pairOpen[q])continue;
                double ax=v[4*q],ay=v[4*q+1],bx=v[4*q+2],by=v[4*q+3];double tol=.02;
                if(Math.hypot(ax-x1,ay-y1)<tol||Math.hypot(ax-x2,ay-y2)<tol||Math.hypot(bx-x1,by-y1)<tol||Math.hypot(bx-x2,by-y2)<tol)g.hwPair[q]=Math.min(g.hwPair[q],cap);}}
        // Walls that do not meet at a Voronoi vertex have passage between them: keep the full passage width.
        {double reach=p.pitch*3;double cellB=Math.max(1,reach);int bw=(int)Math.ceil(p.field.widthMm/cellB)+3,bh=(int)Math.ceil(p.field.heightMm/cellB)+3;
            ArrayList<Integer>[] grid=bucketGrid(bw*bh);float[] v=g.vseg;
            for(int q=0;q<vn;q++){if(g.pairOpen[q])continue;int bx=bi((v[4*q]+v[4*q+2])/2,cellB,bw),by=bi((v[4*q+1]+v[4*q+3])/2,cellB,bh);grid[by*bw+bx].add(q);}
            Constraints cw=new Constraints();double need=p.pass+.3*p.pass+.02;
            for(int q=0;q<vn;q++){if(g.pairOpen[q])continue;int bx=bi((v[4*q]+v[4*q+2])/2,cellB,bw),by=bi((v[4*q+1]+v[4*q+3])/2,cellB,bh);
                for(int yy=Math.max(0,by-1);yy<=Math.min(bh-1,by+1);yy++)for(int xx=Math.max(0,bx-1);xx<=Math.min(bw-1,bx+1);xx++)for(int r:grid[yy*bw+xx]){if(r<=q)continue;
                    if(touch(v,q,r))continue;double d=segSeg(v[4*q],v[4*q+1],v[4*q+2],v[4*q+3],v[4*r],v[4*r+1],v[4*r+2],v[4*r+3]);
                    if(d<reach)cw.add(q,1,r,1,q,0,r,0,d-need);}}
            cw.project(g.hwPair,hmin);}
    }
    private static void markersAndOpenings(Plan p){
        Graph g=p.g;double[] factor={1.0,1.55,2.1,2.7};double want=p.o.safety>=1?1:factor[p.o.markerSize];
        for(int c=0;c<p.routes.length;c++){int s=p.routes[c][0],fn=p.routes[c][p.routes[c].length-1];
            double[] so=null,fo=null;for(double[] op:p.openings){if((int)op[4]==s&&op[5]==1)so=op;else if((int)op[4]==fn&&op[5]==0)fo=op;}
            double rs=openingRadius(p,s),rf=openingRadius(p,fn);
            // Openings closer than two cells (Hidden's start/finish share one wall stub) stay plain: enlarged
            // markers would cut the edge band on both sides of that stub and leave it as a floating island.
            double wantS=want,wantF=want;
            for(double[] a:p.openings)for(double[] b:p.openings){if(a==b)continue;
                if(segSeg(a[0],a[1],a[2],a[3],b[0],b[1],b[2],b[3])<2*p.pitch){if(a==so||b==so)wantS=1;if(a==fo||b==fo)wantF=1;}}
            double startR=Math.max(rs,straightCap(p,so,Math.min(wantS*rs,markerCap(p,so,s,rs,!p.box))));
            double finishR=fo!=null?Math.max(rf,straightCap(p,fo,Math.min(wantF*rf,markerCap(p,fo,fn,rf,false)))):
                c==0?Math.max(rf,Math.min(want*rf*1.25,chamberCap(p,fn))):rf; // one centre chamber (main maze) only
            if(so!=null){so=Arrays.copyOf(so,10);so[8]=rs;so[9]=startR;replace(p,so);}
            if(fo!=null){fo=Arrays.copyOf(fo,10);fo[8]=rf;fo[9]=finishR;replace(p,fo);}
            else if(finishR>rf+1e-9)p.chambers.add(new double[]{g.x[fn],g.y[fn],finishR});
            float[] m=new float[10];
            if(so!=null){m[0]=(float)so[2];m[1]=(float)so[3];m[2]=(float)so[6];m[3]=(float)so[7];}
            if(fo!=null){m[4]=(float)fo[2];m[5]=(float)fo[3];m[6]=(float)fo[6];m[7]=(float)fo[7];}else{m[4]=(float)g.x[fn];m[5]=(float)g.y[fn];}
            m[8]=(float)startR;m[9]=(float)finishR;p.markers[c]=m;}
    }
    /** Largest marker radius (≤ want) for which the artwork edge under the marker is straight and crossed
     * within ~7° of its normal. An enlarged marker meeting a slanted or bending Snip edge obliquely would
     * leave a pointed vinyl corner; then the marker shrinks, down to the plain (certified) opening. */
    private static double straightCap(Plan p,double[] op,double want){
        if(op==null)return 0;if(p.field.rectangular)return want;
        double L=Math.hypot(op[2]-op[0],op[3]-op[1]),ux=(op[2]-op[0])/L,uy=(op[3]-op[1])/L;double t0=0,t1=1;
        for(int it=0;it<30;it++){double t=(t0+t1)/2;if(p.field.sdfAt(op[0]+(op[2]-op[0])*t,op[1]+(op[3]-op[1])*t)<0)t0=t;else t1=t;}
        double cx=op[0]+(op[2]-op[0])*t1,cy=op[1]+(op[3]-op[1])*t1,cos=Math.cos(Math.toRadians(7));
        double ok=0;
        for(double off=0;off<=want*1.42+p.wall;off+=.1){boolean good=true;
            for(int side=-1;side<=1;side+=2){double x=cx-uy*off*side,y=cy+ux*off*side;
                // project onto the boundary along the opening direction
                for(int it=0;it<20;it++){double sd=p.field.sdfAt(x,y);x-=ux*sd;y-=uy*sd;}
                double[] n=p.field.outward(x,y);if(ux*n[0]+uy*n[1]<cos){good=false;break;}}
            if(!good)break;ok=off;}
        return Math.min(want,Math.max(0,(ok-p.wall)/1.42));
    }
    private static void replace(Plan p,double[] op){for(int i=0;i<p.openings.size();i++){double[] o=p.openings.get(i);if(o[4]==op[4]&&o[5]==op[5]){p.openings.set(i,op);return;}}}
    private static double openingRadius(Plan p,int v){return p.rooms?Math.max(p.pass/2,Math.min(p.pitch*.3,p.pass*.7)):p.r[v];}
    /** Largest marker radius at the outer end of an opening that keeps a wall to every other corridor. */
    /** Largest outer radius r1 of an opening's marker that keeps a full wall to every other corridor and opening.
     * start=true: tapered funnel, radius r0 at the node growing linearly to r1 at the outer end;
     * start=false: square notch of half-width r1 reaching 1.5·r1 back from the outer end (corners √2·r1). */
    private static double markerCap(Plan p,double[] op,int v,double r0,boolean start){
        if(op==null)return 0;Graph g=p.g;double need=p.wall+p.fillet*.5;double cap=p.pitch*1.6;
        double L=Math.hypot(op[2]-op[0],op[3]-op[1]);int samples=24;
        // A flare may widen by at most half its length (flank ≤ ~27°), else it meets the edge in a sharp tip.
        if(start)cap=Math.min(cap,r0+(p.box?.3:.5)*L);
        double merge=2*(r0+need)+p.wall;
        for(int e=0;e<g.m;e++){if(!p.tree[e])continue;boolean incident=g.ea[e]==v||g.eb[e]==v;
            double re=Math.max(p.r[g.ea[e]],p.r[g.eb[e]]);
            double ex0=Math.min(op[0],op[2])-cap-re-need,ex1=Math.max(op[0],op[2])+cap+re+need,ey0=Math.min(op[1],op[3])-cap-re-need,ey1=Math.max(op[1],op[3])+cap+re+need;
            double[] bb=bbox(g,e);if(bb[2]<ex0||bb[0]>ex1||bb[3]<ey0||bb[1]>ey1)continue;
            for(int k=1;k<=samples;k++){double t=k/(double)samples,x=op[0]+(op[2]-op[0])*t,y=op[1]+(op[3]-op[1])*t;double d=1e9;
                for(int q=g.ps[e];q+3<g.ps[e+1];q+=2){
                    if(incident){ // the node's own corridors merge with the opening near the node: clearance applies beyond
                        double ax=g.poly[q],ay=g.poly[q+1],bx=g.poly[q+2],by=g.poly[q+3];
                        for(int k2=0;k2<=8;k2++){double sx=ax+(bx-ax)*k2/8,sy=ay+(by-ay)*k2/8;if(Math.hypot(sx-g.x[v],sy-g.y[v])<merge)continue;d=Math.min(d,Math.hypot(x-sx,y-sy));}}
                    else d=Math.min(d,ptSeg(x,y,g.poly[q],g.poly[q+1],g.poly[q+2],g.poly[q+3]));}
                if(d>=1e8)continue;
                double room=d-re-need;
                if(start)cap=Math.min(cap,r0+(room-r0)/t);
                else if((1-t)*L<=1.5*cap+1e-9)cap=Math.min(cap,room/1.42);}}
        for(double[] o:p.openings){if(o==op)continue;double d=segSeg(op[0],op[1],op[2],op[3],o[0],o[1],o[2],o[3]);cap=Math.min(cap,(d-need)/2);}
        // Beyond the mouth (forward half-plane) the marker must not reach other artwork.
        if(!p.field.rectangular){double ex=op[2],ey=op[3];for(int k=0;k<24;k++){double a=2*Math.PI*k/24,cx=Math.cos(a),cy=Math.sin(a);if(cx*op[6]+cy*op[7]<0)continue;
            for(double rr=.2;rr<=cap*1.42+p.wall;rr+=.2){double sd=p.field.sdfAt(ex+rr*cx,ey+rr*cy);if(sd<0){cap=Math.min(cap,(rr-p.wall)/1.42);break;}}}}
        return cap;
    }
    private static double chamberCap(Plan p,int v){Graph g=p.g;double cap=-p.field.sdfAt(g.x[v],g.y[v])-p.wall;double need=p.wall+p.fillet*.5;
        for(int e=0;e<g.m;e++){if(!p.tree[e]||g.ea[e]==v||g.eb[e]==v)continue;double d=1e9;
            for(int k=g.ps[e];k+3<g.ps[e+1];k+=2)d=Math.min(d,ptSeg(g.x[v],g.y[v],g.poly[k],g.poly[k+1],g.poly[k+2],g.poly[k+3]));
            cap=Math.min(cap,d-Math.max(p.r[g.ea[e]],p.r[g.eb[e]])-need);}
        return cap;}

    // ------------------------------------------------------------------ geometry

    static final int CAPSULE=0,BOX=1,WALL=2;
    /** Site tag of opening/marker primitives: joined to corridors by a hard union (a fillet would bevel the
     * end of the wall along the artwork edge into a sharp vinyl tip). */
    static final int OPENING=-2;
    /** Flat primitive list: type, a(x,y,r), b(x,y,r), plus site index for rooms. */
    private static final class Prims { int n;int[] type=new int[64],site=new int[64];double[] d=new double[64*6];double maxR;
        void add(int t,double ax,double ay,double ra,double bx,double by,double rb,int s){if(n==type.length){type=Arrays.copyOf(type,n*2);site=Arrays.copyOf(site,n*2);d=Arrays.copyOf(d,n*12);}
            type[n]=t;site[n]=s;int k=n*6;d[k]=ax;d[k+1]=ay;d[k+2]=ra;d[k+3]=bx;d[k+4]=by;d[k+5]=rb;maxR=Math.max(maxR,Math.max(ra,rb));n++;} }

    private static Prims primitives(Plan p){
        Graph g=p.g;Prims pr=new Prims();boolean round=!p.box;
        if(p.rooms){
            // Walls are drawn explicitly: every closed Voronoi edge is a capsule of its tonal half-width.
            float[] v=g.vseg;
            for(int q=0;q<g.vnA.length;q++){if(g.pairOpen[q])continue;if(p.comp[g.vnA[q]]<0&&p.comp[g.vnB[q]]<0)continue;
                pr.add(WALL,v[4*q],v[4*q+1],g.hwPair[q],v[4*q+2],v[4*q+3],g.hwPair[q],q);}
        }else{
            for(int e=0;e<g.m;e++){if(!p.tree[e])continue;int a=g.ea[e],b=g.eb[e];
                if(p.box){double re=Math.min(p.r[a],p.r[b]);pr.add(BOX,g.x[a],g.y[a],re,g.x[b],g.y[b],re,-1);continue;}
                if(p.angular){double re=Math.min(p.r[a],p.r[b])/Math.sqrt(2);pr.add(BOX,g.x[a],g.y[a],re,g.x[b],g.y[b],re,-1);continue;}
                int k0=g.ps[e],k1=g.ps[e+1];int segs=(k1-k0)/2-1;
                for(int s=0;s<segs;s++){int k=k0+2*s;double t0=(double)s/segs,t1=(double)(s+1)/segs;
                    pr.add(CAPSULE,g.poly[k],g.poly[k+1],p.r[a]+(p.r[b]-p.r[a])*t0,g.poly[k+2],g.poly[k+3],p.r[a]+(p.r[b]-p.r[a])*t1,-1);}}
        }
        if(p.box)for(int i=0;i<g.n;i++)if(p.comp[i]>=0)pr.add(BOX,g.x[i],g.y[i],p.r[i],g.x[i],g.y[i],p.r[i],-1);
        for(double[] op:p.openings){double r0=op.length>8?op[8]:openingRadius(p,(int)op[4]),r1=op.length>9?op[9]:r0;boolean start=op[5]==1;
            if(p.box&&!start){pr.add(BOX,op[0],op[1],r0,op[2],op[3],r0,OPENING);
                notch(p,pr,op,r1);}
            else if(!round&&start){ // square styles: square mouth (meets the edge band at right angles, no bevelled tip)
                pr.add(BOX,op[0],op[1],r0,op[2],op[3],r0,OPENING);notch(p,pr,op,r1);}
            else if(!start){pr.add(CAPSULE,op[0],op[1],r0,op[2],op[3],r0,OPENING);notch(p,pr,op,r1);}
            else pr.add(CAPSULE,op[0],op[1],r0,op[2],op[3],r1,OPENING);}
        for(double[] ch:p.chambers)pr.add(CAPSULE,ch[0],ch[1],ch[2],ch[0],ch[1],ch[2],OPENING);
        return pr;
    }
    /** Square marker notch of half-width r1 that only cuts through the edge band: its inner face stops one
     * wall (+ margin) inside the artwork edge, so it can never thin a wall against any corridor. */
    private static void notch(Plan p,Prims pr,double[] op,double r1){
        if(r1<=1e-9)return;double ux=op[6],uy=op[7];double t0=0,t1=1;
        for(int it=0;it<30;it++){double t=(t0+t1)/2;if(p.field.sdfAt(op[0]+(op[2]-op[0])*t,op[1]+(op[3]-op[1])*t)<0)t0=t;else t1=t;}
        double cx=op[0]+(op[2]-op[0])*t1,cy=op[1]+(op[3]-op[1])*t1,depth=p.wall+.1;
        double ax=cx-ux*depth+ux*r1,ay=cy-uy*depth+uy*r1,bx=Math.max(0,Math.hypot(op[2]-ax,op[3]-ay));
        if(((op[2]-ax)*ux+(op[3]-ay)*uy)<=0)pr.add(BOX,ax,ay,r1,ax+ux*1e-6,ay+uy*1e-6,r1,OPENING);
        else pr.add(BOX,ax,ay,r1,op[2],op[3],r1,OPENING);
    }
    private static double prim(Prims pr,int i,double x,double y,Plan p){
        int k=i*6;double ax=pr.d[k],ay=pr.d[k+1],ra=pr.d[k+2],bx=pr.d[k+3],by=pr.d[k+4],rb=pr.d[k+5];
        switch(pr.type[i]){
            case CAPSULE:{double dx=bx-ax,dy=by-ay,l=dx*dx+dy*dy;double t=l<1e-18?0:Math.max(0,Math.min(1,((x-ax)*dx+(y-ay)*dy)/l));double ex=x-ax-t*dx,ey=y-ay-t*dy;return Math.sqrt(ex*ex+ey*ey)-(ra+(rb-ra)*t);}
            case BOX:{double dx=bx-ax,dy=by-ay,l=Math.sqrt(dx*dx+dy*dy);double ux,uy;if(l<1e-12){ux=1;uy=0;}else{ux=dx/l;uy=dy/l;}
                double cx=(ax+bx)/2,cy=(ay+by)/2,qx=Math.abs((x-cx)*ux+(y-cy)*uy)-(l/2+ra),qy=Math.abs(-(x-cx)*uy+(y-cy)*ux)-ra;
                double mx=Math.max(qx,0),my=Math.max(qy,0);return Math.sqrt(mx*mx+my*my)+Math.min(Math.max(qx,qy),0);}
            default:{double dx=bx-ax,dy=by-ay,l=dx*dx+dy*dy;double t=l<1e-18?0:Math.max(0,Math.min(1,((x-ax)*dx+(y-ay)*dy)/l));double ex=x-ax-t*dx,ey=y-ay-t*dy;return Math.sqrt(ex*ex+ey*ey)-ra;}
        }
    }
    private static double smin(double a,double b,double k){if(k<=0)return Math.min(a,b);double h=Math.max(k-Math.abs(a-b),0)/k;return Math.min(a,b)-h*h*k*.25;}
    private static double smax(double a,double b,double k){return -smin(-a,-b,k);}

    private static List<float[]> trace(Plan p){
        final Prims pr=primitives(p);final Graph g=p.g;
        final MazeImageField f=p.field;
        double res=Math.max(.03,Math.min(.2,Math.min(p.wall,p.pass)/2.5));
        res=Math.max(res,Math.sqrt(f.widthMm*f.heightMm/(p.o.thumbnail?2.5e5:6e6)));
        if(p.o.thumbnail)res=Math.max(res,p.pitch/12);
        p.res=res;
        final double band=3*res+p.fillet+(p.rooms?1.2*p.pass:0);
        final double reach=pr.maxR+band;
        final double cell=Math.max(.5,Math.min(p.pitch*.5,2.5));
        final double ox=-3*res,oy=-3*res;final int bw=(int)Math.ceil((f.widthMm+6*res)/cell)+1,bh=(int)Math.ceil((f.heightMm+6*res)/cell)+1;
        int[] cnt=new int[bw*bh+1];
        for(int pass=0;pass<2;pass++){int[] fill=pass==1?cnt.clone():null;int[] list=pass==1?new int[cnt[bw*bh]]:null;
            for(int i=0;i<pr.n;i++){int k=i*6;double x0=Math.min(pr.d[k],pr.d[k+3])-reach,x1=Math.max(pr.d[k],pr.d[k+3])+reach,y0=Math.min(pr.d[k+1],pr.d[k+4])-reach,y1=Math.max(pr.d[k+1],pr.d[k+4])+reach;
                int gx0=Math.max(0,(int)((x0-ox)/cell)),gx1=Math.min(bw-1,(int)((x1-ox)/cell)),gy0=Math.max(0,(int)((y0-oy)/cell)),gy1=Math.min(bh-1,(int)((y1-oy)/cell));
                for(int yy=gy0;yy<=gy1;yy++)for(int xx=gx0;xx<=gx1;xx++){int b=yy*bw+xx;if(pass==0)cnt[b+1]++;else list[fill[b]++]=i;}}
            if(pass==0){for(int b=0;b<bw*bh;b++)cnt[b+1]+=cnt[b];}else{p.bucketList=list;}}
        final int[] start=cnt,list=p.bucketList;final double k=p.fillet;final boolean rooms=p.rooms;final double kv=.3*p.pass,kb=1.2*p.pass,bandW=p.wall+.1;
        // Rooms: nearest-site grid (only the nearest site's room can be below zero at a point).
        final double sc=Math.max(p.pitch,1);final int sw=(int)Math.ceil(f.widthMm/sc)+1,sh=(int)Math.ceil(f.heightMm/sc)+1;
        final int[] sStart=new int[sw*sh+1],sList;
        if(rooms){for(int i=0;i<g.n;i++){int b=sbin(g.x[i],g.y[i],sc,sw,sh);sStart[b+1]++;}for(int b=0;b<sw*sh;b++)sStart[b+1]+=sStart[b];
            sList=new int[g.n];int[] fill=sStart.clone();for(int i=0;i<g.n;i++)sList[fill[sbin(g.x[i],g.y[i],sc,sw,sh)]++]=i;}else sList=null;
        MazeContourTracer.Field field=(y,x0,dx,nx,out)->{
            int by=Math.max(0,Math.min(bh-1,(int)((y-oy)/cell)));
            for(int i=0;i<nx;i++){double x=x0+i*dx;double gd=f.sdfAt(x,y);
                if(gd>0){out[i]=(float)Math.min(gd,band);continue;}
                int bx=Math.max(0,Math.min(bw-1,(int)((x-ox)/cell)));int b=by*bw+bx;double gp=band;
                if(rooms){
                    // Solid = closed Voronoi walls ∪ boundary band ∪ cells of dropped components; openings carve.
                    int near=nearestSite(g,x,y,sc,sw,sh,sStart,sList);double gw;
                    // Constant boundary band (a tone-dependent band would step at every cell border).
                    double gb=near<0||p.comp[near]<0?-band:-gd-bandW;gw=band;
                    // Smooth unions fillet acute passage corners (no narrow waste wedges between walls or at the edge).
                    for(int q=start[b];q<start[b+1];q++){int id=list[q];double v=prim(pr,id,x,y,p);if(pr.type[id]==WALL)gw=smin(gw,v,kv);else gp=Math.min(gp,v);}
                    gw=smin(gw,gb,kb);
                    gp=Math.min(gp,band);gw=Math.max(-band,Math.min(gw,band));
                    out[i]=(float)Math.max(gd,Math.max(gw,-gp));continue;}
                double go=band;
                for(int q=start[b];q<start[b+1];q++){int id=list[q];double v=prim(pr,id,x,y,p);if(pr.site[id]==OPENING)go=Math.min(go,v);else gp=k>0?smin(gp,v,k):Math.min(gp,v);}
                gp=Math.min(Math.min(gp,go),band);
                out[i]=(float)Math.max(gd,-gp);}
        };
        int nx=(int)Math.ceil((f.widthMm+6*res)/res)+1,ny=(int)Math.ceil((f.heightMm+6*res)/res)+1;
        return MazeContourTracer.trace(field,new MazeContourTracer.Grid(ox,oy,res,nx,ny),res*.22,p.box||p.angular);
    }
    /** Drop closed loops smaller than a wall square: sub-minimum vinyl specks (or pin-holes in a wall).
     * Never touches a maze passage, so connectivity and the unique solution are unchanged. */
    private static List<float[]> removeSpecks(List<float[]> loops,double minArea,Plan p){
        ArrayList<float[]> out=new ArrayList<>(loops.size());
        for(float[] l:loops){double a=0;for(int i=0;i<l.length;i+=2){int j=(i+2)%l.length;a+=(double)l[i]*l[j+1]-(double)l[j]*l[i+1];}
            if(Math.abs(a/2)<minArea){p.specks++;continue;}out.add(l);}
        return out;
    }
    private static int sbin(double x,double y,double sc,int sw,int sh){return Math.max(0,Math.min(sh-1,(int)(y/sc)))*sw+Math.max(0,Math.min(sw-1,(int)(x/sc)));}
    private static int nearestSite(Graph g,double x,double y,double sc,int sw,int sh,int[] st,int[] list){
        int cx=Math.max(0,Math.min(sw-1,(int)(x/sc))),cy=Math.max(0,Math.min(sh-1,(int)(y/sc)));int best=-1;double bd=Double.MAX_VALUE;
        for(int r=1;r<=4;r++){for(int yy=Math.max(0,cy-r);yy<=Math.min(sh-1,cy+r);yy++)for(int xx=Math.max(0,cx-r);xx<=Math.min(sw-1,cx+r);xx++){int b=yy*sw+xx;
                for(int q=st[b];q<st[b+1];q++){int i=list[q];double d=sq(g.x[i]-x)+sq(g.y[i]-y);if(d<bd||d==bd&&i<best){bd=d;best=i;}}}
            if(best>=0&&Math.sqrt(bd)<=(r)*sc)break;}
        return best;}
    private static List<float[]> domainLoops(Plan p){
        MazeImageField f=p.field;
        if(f.rectangular){ArrayList<float[]> r=new ArrayList<>();float w=(float)f.widthMm,h=(float)f.heightMm;r.add(new float[]{0,0,w,0,w,h,0,h});return r;}
        double res=Math.max(p.res,.08);
        MazeContourTracer.Field field=(y,x0,dx,nx,out)->{for(int i=0;i<nx;i++)out[i]=(float)f.sdfAt(x0+i*dx,y);};
        int nx=(int)Math.ceil((f.widthMm+6*res)/res)+1,ny=(int)Math.ceil((f.heightMm+6*res)/res)+1;
        return MazeContourTracer.trace(field,new MazeContourTracer.Grid(-3*res,-3*res,res,nx,ny),res*.22);
    }
    private static float[] solutionPolyline(Plan p,int c){
        Graph g=p.g;int[] route=p.routes[c];ArrayList<Float> pts=new ArrayList<>();
        for(double[] op:p.openings)if((int)op[4]==route[0]&&op[5]==1){pts.add((float)op[2]);pts.add((float)op[3]);}
        pts.add((float)g.x[route[0]]);pts.add((float)g.y[route[0]]);
        for(int i=1;i<route.length;i++){int a=route[i-1],b=route[i];int e=-1;for(int k=g.adjStart[a];k<g.adjStart[a+1];k++)if(g.other(g.adj[k],a)==b){e=g.adj[k];break;}
            if(e<0)throw new IllegalStateException("Route leaves the tree");
            int k0=g.ps[e],k1=g.ps[e+1];boolean fwd=g.ea[e]==a;
            if(fwd)for(int k=k0+2;k<k1;k+=2){pts.add(g.poly[k]);pts.add(g.poly[k+1]);}
            else for(int k=k1-4;k>=k0;k-=2){pts.add(g.poly[k]);pts.add(g.poly[k+1]);}}
        int last=route[route.length-1];
        for(double[] op:p.openings)if((int)op[4]==last&&op[5]==0){pts.add((float)op[2]);pts.add((float)op[3]);}
        float[] a=new float[pts.size()];for(int i=0;i<a.length;i++)a[i]=pts.get(i);return a;
    }
    /** Fail closed unless every component is a tree with a complete, simple route between its endpoints. */
    private static void verifyTopology(Plan p){
        Graph g=p.g;int[] nodes=new int[p.routes.length],edges=new int[p.routes.length];
        for(int i=0;i<g.n;i++)if(p.comp[i]>=0)nodes[p.comp[i]]++;
        for(int e=0;e<g.m;e++)if(p.tree[e]){int a=p.comp[g.ea[e]],b=p.comp[g.eb[e]];if(a<0||a!=b)throw new IllegalStateException("Passage crosses components");edges[a]++;}
        for(int c=0;c<nodes.length;c++){if(edges[c]!=nodes[c]-1)throw new IllegalStateException("Maze component is not a tree");
            int[] r=p.routes[c];HashSet<Integer> seen=new HashSet<>();for(int v:r)if(!seen.add(v))throw new IllegalStateException("Repeated route cell");
            int starts=0,finishes=0;for(double[] op:p.openings){if((int)op[4]==r[0]&&op[5]==1)starts++;if((int)op[4]==r[r.length-1]&&op[5]==0)finishes++;}
            if(starts!=1||finishes!=(p.o.mode==Mode.VORTEX?0:1))throw new IllegalStateException("Missing maze opening");}
        int expected=0;for(int c=0;c<nodes.length;c++)expected+=p.o.mode==Mode.VORTEX?1:2;
        if(p.openings.size()!=expected)throw new IllegalStateException("Unexpected maze opening");
    }
}
