package com.halftonestudio;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.io.File;
import java.util.*;
import java.util.List;

/**
 * Build 570 maze-engine quality gate (host). Runs the real VinylStyleSuite path for all eight maze styles
 * on real photographs and on every artwork-preparation case, and checks:
 *  topology  – each component is solvable start→finish through the CUT GEOMETRY (raster flood fill),
 *              every passage region is reachable (no inaccessible pockets), no wall island is enclosed
 *              by passages (which would create a second route), engine tree/route certificate;
 *  domain    – no vinyl outside the artwork domain; transparent pixels are not artwork;
 *  geometry  – shared StyleCutGeometryPreflight (export mode) finds no intersection/overlap/contact and
 *              no clearance finding; no specks below a wall square; no zero-length segments;
 *  export    – NewStyleExport layer SVGs carry exactly the certified loops (no solution, no pen paths);
 *  determinism and adapter certification.
 * Usage: java MazeEngineGateTest photosDir [outDirForImages]
 */
public final class MazeEngineGateTest {
    static int checks=0;static final List<String> failures=new ArrayList<>();
    static void check(boolean ok,String what){checks++;if(!ok)failures.add(what);}

    interface Mask{boolean allows(double nx,double ny);}
    static final class Case{final String name;final Mask mask;final boolean alpha;final boolean expectDisconnected;
        Case(String n,Mask m,boolean a,boolean d){name=n;mask=m;alpha=a;expectDisconnected=d;}}

    static SnipMask snip(int kind,float... xy){SnipMask s=new SnipMask();s.add(new SnipMask.Operation(kind,xy));return s;}
    static float[] star(double cx,double cy,double r0,double r1,int k){float[] p=new float[4*k];for(int i=0;i<2*k;i++){double a=Math.PI*i/k-Math.PI/2,r=i%2==0?r1:r0;p[2*i]=(float)(cx+r*Math.cos(a));p[2*i+1]=(float)(cy+r*Math.sin(a));}return p;}
    static float[] circlePoly(double cx,double cy,double r,int k){float[] p=new float[2*k];for(int i=0;i<k;i++){double a=2*Math.PI*i/k;p[2*i]=(float)(cx+r*Math.cos(a));p[2*i+1]=(float)(cy+r*Math.sin(a));}return p;}

    static List<Case> cases(){
        List<Case> c=new ArrayList<>();
        c.add(new Case("unmodified",null,false,false));
        c.add(new Case("circle",(x,y)->4*((x-.5)*(x-.5)+(y-.5)*(y-.5))<=1,false,false));
        SnipMask st=snip(SnipMask.KEEP_INSIDE,star(.5f,.52f,.22f,.48f,6));
        c.add(new Case("star-snip",(x,y)->st.allows((float)x,(float)y),false,false));
        SnipMask hole=snip(SnipMask.REMOVE_INSIDE,circlePoly(.5,.5,.16,40));
        c.add(new Case("internal-hole",(x,y)->hole.allows((float)x,(float)y),false,false));
        SnipMask multi=new SnipMask();multi.add(new SnipMask.Operation(SnipMask.KEEP_INSIDE,star(.5f,.5f,.3f,.49f,5)));
        multi.add(new SnipMask.Operation(SnipMask.REMOVE_INSIDE,circlePoly(.5,.55,.1,30)));multi.add(new SnipMask.Operation(SnipMask.REMOVE_INSIDE,0f,0f,.25f,0f,0f,.25f));
        c.add(new Case("multiple-snips",(x,y)->multi.allows((float)x,(float)y),false,false));
        c.add(new Case("disconnected",(x,y)->Math.hypot(x-.27,y-.5)<.22||Math.hypot(x-.74,y-.5)<.2,false,true));
        c.add(new Case("narrow-neck",(x,y)->Math.hypot(x-.25,y-.5)<.22||Math.hypot(x-.75,y-.5)<.22||(Math.abs(y-.5)<.035&&x>.2&&x<.8),false,false));
        c.add(new Case("concave-C",(x,y)->{double r=Math.hypot(x-.5,y-.5);return r<.47&&r>.2&&!(x>.5&&Math.abs(y-.5)<.12);},false,false));
        c.add(new Case("narrow-strip",(x,y)->Math.abs(y-.5)<.06,false,false));
        c.add(new Case("transparent-silhouette",(x,y)->((x-.5)*(x-.5))/.16+((y-.55)*(y-.55))/.2<=1,true,false));
        return c;
    }

    public static void main(String[] a)throws Exception{
        File photos=new File(a[0]);File out=a.length>1?new File(a[1]):null;
        int[] d=new int[2];int[] base=MazeRender.load(new File(photos,"astronaut.png"),420,d);int w=d[0],h=d[1];
        long t0=System.nanoTime();int runs=0;
        for(Case cs:cases()){
            int[] px=base.clone();boolean[] allowed=null;
            if(cs.mask!=null){allowed=new boolean[w*h];
                for(int y=0;y<h;y++)for(int x=0;x<w;x++){double nx=(x+.5)/w,ny=(y+.5)/h;boolean in=cs.mask.allows(nx,ny);
                    if(cs.alpha){if(!in)px[y*w+x]&=0x00ffffff;allowed[y*w+x]=true;}else allowed[y*w+x]=in;}
                if(cs.alpha)allowed=null;}
            // The editor's mask: crop/Snip ∧ alpha >= 128 (MazeInputPolicy).
            boolean[] effective=new boolean[w*h];for(int i=0;i<w*h;i++)effective[i]=(allowed==null||allowed[i])&&MazeInputPolicy.allowsPixel(true,px[i]);
            for(int style=VinylStyleSuite.PORTRAIT_MAZE;style<=VinylStyleSuite.MULTILAYER_MAZE;style++){
                double width=cs.name.equals("unmodified")?152.4:101.6;
                VinylStyleSuite.Config c=new VinylStyleSuite.Config();c.style=style;c.widthMm=(float)width;c.detail=90;c.colorCount=2;c.minimumMm=.254f;
                c.gapMm=VinylStyleSuite.generationGapMm(.5f,.254f);c.weightMm=.8f;c.allowed=effective;c.variant=2;
                c.palette=NewStyleColorSlots.fixedPalette(style,0,2,new int[]{0xfff2dfb8,0xff161616,0,0,0,0,0,0,0});
                String id=cs.name+"/"+VinylStyleSuite.NAMES[style];
                StyleKit.Result r;
                try{r=VinylStyleSuite.generate(px,w,h,c);}catch(RuntimeException e){check(false,id+": generate failed "+e);continue;}
                runs++;
                verifyResult(id,r,c,effective,w,h,cs,out);
                if(cs.name.equals("unmodified")||cs.name.equals("star-snip")){
                    StyleKit.Result again=VinylStyleSuite.generate(px,w,h,c);
                    check(sameLoops(r,again),id+": not deterministic");
                }
            }
        }
        // Inputs that must be refused with an actionable message (never a silent cut-through).
        int[] px=base.clone();boolean[] tiny=new boolean[w*h];for(int y=h/2-2;y<h/2+2;y++)for(int x=w/2-2;x<w/2+2;x++)tiny[y*w+x]=true;
        VinylStyleSuite.Config c=new VinylStyleSuite.Config();c.style=VinylStyleSuite.PORTRAIT_MAZE;c.widthMm=101.6f;c.colorCount=2;c.allowed=tiny;
        try{VinylStyleSuite.generate(px,w,h,c);check(false,"tiny domain accepted");}catch(IllegalArgumentException e){check(e.getMessage().contains("enlarge")||e.getMessage().contains("small"),"tiny domain message not actionable: "+e.getMessage());}
        System.out.printf(Locale.ROOT,"%d maze runs, %d checks, %.1f s%n",runs,checks,(System.nanoTime()-t0)/1e9);
        if(!failures.isEmpty()){for(String f:failures.subList(0,Math.min(60,failures.size())))System.out.println("FAIL "+f);throw new AssertionError(failures.size()+" maze gate failures");}
        System.out.println("PASS maze engine gate: 8 styles x "+cases().size()+" artwork-preparation cases (topology, domain, cut safety, export, determinism)");
    }

    static boolean sameLoops(StyleKit.Result a,StyleKit.Result b){if(a.layers.size()!=b.layers.size())return false;
        for(int i=0;i<a.layers.size();i++){List<float[]> x=a.layers.get(i).loops,y=b.layers.get(i).loops;if(x.size()!=y.size())return false;for(int k=0;k<x.size();k++)if(!Arrays.equals(x.get(k),y.get(k)))return false;}return true;}

    static void verifyResult(String id,StyleKit.Result r,VinylStyleSuite.Config c,boolean[] dom,int w,int h,Case cs,File out)throws Exception{
        PerfectPortraitMaze.Result m=r.maze;check(m!=null,id+": no certificate");if(m==null)return;
        boolean multi=c.style==VinylStyleSuite.MULTILAYER_MAZE;
        try{PortraitMazeSuiteAdapter.verify(r,c.style,.254f,c.gapMm);}catch(RuntimeException e){check(false,id+": adapter verify "+e.getMessage());}
        List<float[]> walls=r.layers.get(r.layers.size()-1).loops;
        check(m.components()>=1,id+": no maze component");
        if(cs.expectDisconnected)check(m.components()>=2,id+": disconnected artwork should yield one maze per region, got "+m.components());
        // Specks and degenerate segments.
        for(float[] l:walls){double ar=0;for(int i=0;i<l.length;i+=2){int j=(i+2)%l.length;ar+=l[i]*l[j+1]-l[j]*l[i+1];
                if(Math.hypot(l[j]-l[i],l[j+1]-l[i+1])<1e-5){check(false,id+": zero-length segment");break;}}
            check(Math.abs(ar/2)>=.254*.254,id+": sub-minimum speck "+Math.abs(ar/2));}
        // Raster topology at 10 px/mm.
        double s=10;int W=(int)Math.ceil(m.widthMm*s),H=(int)Math.ceil(m.heightMm*s);
        BufferedImage img=new BufferedImage(W,H,BufferedImage.TYPE_BYTE_GRAY);Graphics2D g=img.createGraphics();
        g.setColor(Color.WHITE);g.fillRect(0,0,W,H);g.scale(s,s);g.setColor(Color.BLACK);g.fill(MazeRender.path(walls));g.dispose();
        byte[] wall=((DataBufferByte)img.getRaster().getDataBuffer()).getData();
        // Free space is measured inside the engine's certified (cleaned) domain outline; vinyl must never leave the raw mask.
        BufferedImage di=new BufferedImage(W,H,BufferedImage.TYPE_BYTE_GRAY);Graphics2D dg=di.createGraphics();
        dg.setColor(Color.BLACK);dg.fillRect(0,0,W,H);dg.scale(s,s);dg.setColor(Color.WHITE);dg.fill(MazeRender.path(m.domainLoops()));dg.dispose();
        byte[] dpx=((DataBufferByte)di.getRaster().getDataBuffer()).getData();
        boolean[] inDom=new boolean[W*H],free=new boolean[W*H];int outside=0;
        for(int y=0;y<H;y++)for(int x=0;x<W;x++){int i=y*W+x;int sx=Math.min(w-1,(int)((x+.5)/W*w)),sy=Math.min(h-1,(int)((y+.5)/H*h));
            inDom[i]=(dpx[i]&255)>=128;boolean isWall=(wall[i]&255)<128;
            if(isWall&&!near(dom,w,h,sx,sy)){outside++;if(outside==1&&System.getProperty("maze.where")!=null)System.out.printf(Locale.ROOT,"outside vinyl at %.2f,%.2f mm%n",x/s,y/s);}
            free[i]=inDom[i]&&!isWall;}
        check(outside==0,id+": "+outside+" vinyl pixels outside the artwork domain");
        double[] xy=m.nodeXY();int[] label=new int[W*H];Arrays.fill(label,-1);int regions=0;int[] regionSize=new int[64];
        for(int comp=0;comp<m.components();comp++){int[] route=m.route(comp);
            int sIdx=pix(xy[2*route[0]],xy[2*route[0]+1],s,W,H),fIdx=pix(xy[2*route[route.length-1]],xy[2*route[route.length-1]+1],s,W,H);
            check(free[sIdx]&&free[fIdx],id+": start/finish cell not open in cut geometry");
            if(!free[sIdx])continue;
            if(label[sIdx]<0){int n=flood(free,label,W,H,sIdx,regions);if(regions<regionSize.length)regionSize[regions]=n;regions++;}
            check(label[fIdx]==label[sIdx],id+": finish not reachable from start through the cut geometry (component "+comp+")");
            float[] mk=m.markers(comp);
            if(m.mode!=PerfectPortraitMaze.Mode.VORTEX)check(!insideDomain(dom,w,h,mk[4]/m.widthMm,mk[5]/m.heightMm),id+": finish opening does not leave the artwork");
            check(!insideDomain(dom,w,h,mk[0]/m.widthMm,mk[1]/m.heightMm),id+": start opening does not leave the artwork");
        }
        // Inaccessible passage pockets: any free region not reached from a start (ignore anti-alias specks).
        int pockets=0;for(int i=0;i<W*H;i++)if(free[i]&&label[i]<0){int n=flood(free,label,W,H,i,regions+100);if(n>(int)(s*s*.4))pockets++;}
        check(pockets==0,id+": "+pockets+" inaccessible passage region(s)");
        // Enclosed wall islands → a cycle in the passages → second solution.
        boolean[] solid=new boolean[W*H];for(int i=0;i<W*H;i++)solid[i]=!free[i];
        int[] lab2=new int[W*H];Arrays.fill(lab2,-1);
        for(int x=0;x<W;x++){if(solid[x]&&lab2[x]<0)flood(solid,lab2,W,H,x,0);int b=(H-1)*W+x;if(solid[b]&&lab2[b]<0)flood(solid,lab2,W,H,b,0);}
        for(int y=0;y<H;y++){int l=y*W,rr=y*W+W-1;if(solid[l]&&lab2[l]<0)flood(solid,lab2,W,H,l,0);if(solid[rr]&&lab2[rr]<0)flood(solid,lab2,W,H,rr,0);}
        for(int i=0;i<W*H;i++)if(solid[i]&&lab2[i]<0&&!inDomHole(inDom,i)){int n=flood(solid,lab2,W,H,i,1);if(n>(int)(s*s*.4)){check(false,id+": wall island enclosed by passages (would create a second route)");break;}}
        // Shared cut-safety validator, export mode.
        List<StyleCutGeometryPreflight.Warning> warn=StyleCutGeometryPreflight.inspect(r,.254f,c.gapMm,500);
        int bad=0;StringBuilder why=new StringBuilder();for(StyleCutGeometryPreflight.Warning x:warn){bad++;if(why.length()<160)why.append(x.reason).append(" @").append((int)x.xMm).append(',').append((int)x.yMm).append("; ");}
        check(bad==0,id+": "+bad+" cut-safety findings: "+why);
        if(bad>0&&out!=null){StyleCutGeometryPreflight.Warning x0=warn.get(0);int N=600;double win=5;BufferedImage z=new BufferedImage(N,N,BufferedImage.TYPE_INT_RGB);Graphics2D zg=z.createGraphics();
            zg.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);zg.setColor(new Color(0xd0d0d0));zg.fillRect(0,0,N,N);zg.scale(N/win,N/win);zg.translate(-(x0.xMm-win/2),-(x0.yMm-win/2));
            zg.setColor(new Color(0xf4efe6));zg.fill(MazeRender.path(m.domainLoops()));zg.setColor(new Color(0x161616));zg.fill(MazeRender.path(walls));zg.setColor(Color.RED);zg.fill(new java.awt.geom.Ellipse2D.Double(x0.xMm-.05,x0.yMm-.05,.1,.1));zg.dispose();
            MazeRender.save(z,new File(out,"finding_"+id.replace('/','_').replace(' ','-')+".png"));}
        // Export equivalence: layer SVGs contain exactly the certified closed loops, no strokes, no solution.
        for(int i=0;i<r.layers.size();i++){String svg=NewStyleExport.layerSvg(r,i,false,0,3f,2f,null,.254f);
            SvgDxfR13Exporter.SafetyGeometry sg=SvgDxfR13Exporter.safetyGeometry(svg);
            check(sg.closedLoops.size()==r.layers.get(i).loops.size()&&sg.openPaths==0,id+": layer "+i+" export loops "+sg.closedLoops.size()+"/"+r.layers.get(i).loops.size()+" open "+sg.openPaths);
            check(!svg.contains("E34C31")&&!svg.contains("stroke=\"#"),id+": solution or pen stroke in cut layer");}
        if(multi)check(r.layers.get(0).loops.size()==m.domainLoops().size(),id+": base sheet is not the artwork domain");
        if(out!=null){float[][] mk=new float[m.components()][];for(int k=0;k<mk.length;k++)mk[k]=m.markers(k);
            float[] sol=m.solutionMm();
            MazeRender.save(MazeRender.draw(walls,m.domainLoops(),m.widthMm,m.heightMm,Math.min(6,700/m.widthMm),0x161616,0xf4efe6,sol,true,mk),
                new File(out,id.replace('/','_').replace(' ','-')+".png"));}
    }
    static boolean inDomHole(boolean[] inDom,int i){return !inDom[i];}
    static boolean near(boolean[] dom,int w,int h,int x,int y){for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){int xx=x+dx,yy=y+dy;if(xx>=0&&yy>=0&&xx<w&&yy<h&&dom[yy*w+xx])return true;}return false;}
    static boolean insideDomain(boolean[] dom,int w,int h,double nx,double ny){int x=(int)(nx*w),y=(int)(ny*h);if(x<0||y<0||x>=w||y>=h)return false;return dom[y*w+x];}
    static int pix(double x,double y,double s,int W,int H){return Math.max(0,Math.min(H-1,(int)(y*s)))*W+Math.max(0,Math.min(W-1,(int)(x*s)));}
    static int flood(boolean[] ok,int[] label,int W,int H,int start,int id){int[] q=new int[W*H];int t=0,r=0,n=0;q[t++]=start;label[start]=id;
        while(r<t){int v=q[r++];n++;int x=v%W,y=v/W;int[] nb={x>0?v-1:-1,x<W-1?v+1:-1,y>0?v-W:-1,y<H-1?v+W:-1};for(int u:nb)if(u>=0&&ok[u]&&label[u]<0){label[u]=id;q[t++]=u;}}
        return n;}
}
