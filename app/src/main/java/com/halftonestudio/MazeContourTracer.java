package com.halftonestudio;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CancellationException;

/**
 * Iso-contour (value 0) of a signed field sampled on a regular grid, by oriented marching squares.
 * The region {@code value < 0} is the solid (vinyl) side and always lies to the LEFT of each
 * returned loop in y-down coordinates, so outer boundaries and holes have opposite orientation and
 * the even-odd fill used by preview and export is unambiguous.
 *
 * <p>Rows are evaluated in independent bands ({@link ParallelGeometry#forRange}); only two sample
 * rows per band are held, so memory is proportional to the contour length, not the sheet area.
 * Every crossing point lies on a grid edge and is computed from the same two samples by whichever
 * band sees it, so the linked loops are identical for any scheduling. Iso-contours of a continuous
 * field never cross, so the loops are simple and mutually disjoint before simplification.
 */
final class MazeContourTracer {
    private MazeContourTracer(){}
    interface Field { void row(double y,double x0,double dx,int n,float[] out); }

    static final class Grid { final double x0,y0,res;final int nx,ny;
        Grid(double x0,double y0,double res,int nx,int ny){this.x0=x0;this.y0=y0;this.res=res;this.nx=nx;this.ny=ny;} }

    private static final class Band { long[] from=new long[256],to=new long[256];int n;
        long[] keys=new long[256];float[] kx=new float[256],ky=new float[256];int k;final double[] xy=new double[2];final boolean[] in=new boolean[4];final float[] v=new float[4];
        void seg(long a,long b){if(n==from.length){from=Arrays.copyOf(from,n*2);to=Arrays.copyOf(to,n*2);}from[n]=a;to[n]=b;n++;}
        void pt(long key,float x,float y){if(k==keys.length){keys=Arrays.copyOf(keys,k*2);kx=Arrays.copyOf(kx,k*2);ky=Arrays.copyOf(ky,k*2);}keys[k]=key;kx[k]=x;ky[k]=y;k++;}
    }

    static List<float[]> trace(Field f,Grid g,double simplifyTol){return trace(f,g,simplifyTol,false);}
    /** @param squareCorners restore right-angle corners that marching squares chamfered (square-passage styles) */
    static List<float[]> trace(Field f,Grid g,double simplifyTol,boolean squareCorners){
        final int nx=g.nx,ny=g.ny;
        final int cellsY=ny-1,bandRows=Math.max(8,Math.min(96,cellsY/(4*ParallelGeometry.PARALLELISM)+1));
        final int bands=(cellsY+bandRows-1)/bandRows;
        final Band[] out=new Band[bands];
        final Thread caller=Thread.currentThread();
        ParallelGeometry.forRange(bands,(long)bandRows*nx*12,(from,to)->{
            float[] a=new float[nx],b=new float[nx];
            for(int bi=from;bi<to;bi++){
                Band band=new Band();out[bi]=band;
                int j0=bi*bandRows,j1=Math.min(cellsY,j0+bandRows);
                f.row(g.y0+j0*g.res,g.x0,g.res,nx,a);fix(a);
                for(int j=j0;j<j1;j++){
                    if(caller.isInterrupted()||ParallelGeometry.cancelled()||Thread.currentThread().isInterrupted())throw new CancellationException("Maze cancelled");
                    f.row(g.y0+(j+1)*g.res,g.x0,g.res,nx,b);fix(b);
                    cells(g,j,a,b,band);
                    float[] t=a;a=b;b=t;
                }
            }
        });
        // Global link: crossing point per grid edge, successor per point.
        int total=0;for(Band b:out)total+=b.k;
        LongIntMap index=new LongIntMap(Math.max(16,total));
        float[] px=new float[total],py=new float[total];int points=0;
        for(Band b:out)for(int i=0;i<b.k;i++){if(index.get(b.keys[i])<0){index.put(b.keys[i],points);px[points]=b.kx[i];py[points]=b.ky[i];points++;}}
        int[] next=new int[points];Arrays.fill(next,-1);
        for(Band b:out)for(int i=0;i<b.n;i++){int s=index.get(b.from[i]),e=index.get(b.to[i]);
            if(s<0||e<0||next[s]>=0)throw new IllegalStateException("Ambiguous maze contour");next[s]=e;}
        ArrayList<float[]> loops=new ArrayList<>();boolean[] used=new boolean[points];
        float[] buf=new float[1024];
        for(int s=0;s<points;s++){
            if(used[s])continue;if((s&4095)==0&&caller.isInterrupted())throw new CancellationException("Maze cancelled");
            int v=s,len=0;
            do{if(next[v]<0)throw new IllegalStateException("Open maze contour");used[v]=true;
                if(len+2>buf.length)buf=Arrays.copyOf(buf,buf.length*2);buf[len++]=px[v];buf[len++]=py[v];v=next[v];}while(v!=s);
            if(len<6)continue;
            float[] loop=Arrays.copyOf(buf,len);
            float[] simple=simplifyTol>0?simplifyClosed(loop,simplifyTol):loop;
            loops.add(squareCorners?snapCorners(simple,1.6*g.res):simple);
        }
        return loops;
    }
    private static void fix(float[] r){for(int i=0;i<r.length;i++){float v=r[i];if(v==0f||v!=v)r[i]=v!=v?1f:1e-7f;}}
    private static long hEdge(int i,int j,int nx){return 2L*((long)j*nx+i);}
    private static long vEdge(int i,int j,int nx){return 2L*((long)j*nx+i)+1;}
    /** Corners c0=(i,j) c1=(i+1,j) c2=(i+1,j+1) c3=(i,j+1) (clockwise on screen); edge ek joins ck→c(k+1).
     * A segment always runs from the edge where the clockwise walk ENTERS the solid to the edge where it
     * LEAVES it, which puts the solid on the left (y-down) purely from the sign pattern. */
    private static void cells(Grid g,int j,float[] a,float[] b,Band band){
        int nx=g.nx;boolean[] in=band.in;float[] v=band.v;
        for(int i=0;i<nx-1;i++){
            v[0]=a[i];v[1]=a[i+1];v[2]=b[i+1];v[3]=b[i];
            int c=0;for(int k=0;k<4;k++){in[k]=v[k]<0;if(in[k])c|=1<<k;}
            if(c==0||c==15)continue;
            if(c==5||c==10){
                boolean centreIn=(v[0]+v[1]+v[2]+v[3])<0;
                // c==5: c0,c2 solid. Connected → cut off c1 and c3; else cut off c0 and c2.
                if(c==5){if(centreIn){emit(g,i,j,1,0,v,band);emit(g,i,j,3,2,v,band);}else{emit(g,i,j,3,0,v,band);emit(g,i,j,1,2,v,band);}}
                else{if(centreIn){emit(g,i,j,0,3,v,band);emit(g,i,j,2,1,v,band);}else{emit(g,i,j,0,1,v,band);emit(g,i,j,2,3,v,band);}}
                continue;
            }
            int enter=-1,exit=-1;
            for(int k=0;k<4;k++){boolean p=in[k],q=in[(k+1)&3];if(!p&&q)enter=k;else if(p&&!q)exit=k;}
            emit(g,i,j,enter,exit,v,band);
        }
    }
    private static void emit(Grid g,int i,int j,int from,int to,float[] v,Band band){
        int nx=g.nx;long ka=edgeKey(i,j,from,nx),kb=edgeKey(i,j,to,nx);double[] q=band.xy;
        cross(g,i,j,from,v[0],v[1],v[2],v[3],q);band.pt(ka,(float)q[0],(float)q[1]);
        cross(g,i,j,to,v[0],v[1],v[2],v[3],q);band.pt(kb,(float)q[0],(float)q[1]);band.seg(ka,kb);
    }
    private static long edgeKey(int i,int j,int e,int nx){
        switch(e){case 0:return hEdge(i,j,nx);case 1:return vEdge(i+1,j,nx);case 2:return hEdge(i,j+1,nx);default:return vEdge(i,j,nx);}
    }
    private static void cross(Grid g,int i,int j,int e,float v0,float v1,float v2,float v3,double[] out){
        double x=g.x0+i*g.res,y=g.y0+j*g.res,r=g.res,t;
        switch(e){
            case 0:t=v0/(double)(v0-v1);out[0]=x+t*r;out[1]=y;break;
            case 1:t=v1/(double)(v1-v2);out[0]=x+r;out[1]=y+t*r;break;
            case 2:t=v3/(double)(v3-v2);out[0]=x+t*r;out[1]=y+r;break;
            default:t=v0/(double)(v0-v3);out[0]=x;out[1]=y+t*r;break;
        }
    }
    /** Replace a short chamfer (≤ maxLen) between two long straight edges meeting at 60–120° by their
     * intersection: marching squares cuts every convex/concave grid corner by up to one cell, which on a
     * square passage or at an opening leaves an acute vinyl micro-tip. Moves vertices by ≤ 2·maxLen. */
    static float[] snapCorners(float[] p,double maxLen){
        int n=p.length/2;if(n<5)return p;
        float[] x=new float[n],y=new float[n];for(int i=0;i<n;i++){x[i]=p[2*i];y[i]=p[2*i+1];}
        boolean[] drop=new boolean[n];boolean changed=false;
        for(int i=0;i<n;i++){int a=(i-1+n)%n,b=i,c=(i+1)%n,d=(i+2)%n;
            if(drop[a]||drop[b]||drop[c]||drop[d])continue;
            double chamfer=Math.hypot(x[c]-x[b],y[c]-y[b]);if(chamfer>maxLen||chamfer<1e-9)continue;
            double ux=x[b]-x[a],uy=y[b]-y[a],vx=x[d]-x[c],vy=y[d]-y[c],lu=Math.hypot(ux,uy),lv=Math.hypot(vx,vy);
            if(lu<2*maxLen||lv<2*maxLen)continue;
            double cos=(ux*vx+uy*vy)/(lu*lv);if(Math.abs(cos)>.5)continue; // 60°–120°
            double den=ux*vy-uy*vx;if(Math.abs(den)<1e-12)continue;
            double t=((x[c]-x[a])*vy-(y[c]-y[a])*vx)/den;double qx=x[a]+ux*t,qy=y[a]+uy*t;
            if(Math.hypot(qx-x[b],qy-y[b])>2*maxLen||Math.hypot(qx-x[c],qy-y[c])>2*maxLen)continue;
            x[b]=(float)qx;y[b]=(float)qy;drop[c]=true;changed=true;}
        if(!changed)return p;
        int k=0;for(boolean v:drop)if(!v)k++;if(k<4)return p;
        float[] o=new float[2*k];int m=0;for(int i=0;i<n;i++)if(!drop[i]){o[m++]=x[i];o[m++]=y[i];}
        return o;
    }
    /** Douglas–Peucker on a closed ring, anchored at two mutually distant vertices. */
    static float[] simplifyClosed(float[] p,double tol){
        int n=p.length/2;if(n<8)return p;
        int a=0,b=0;double best=-1;for(int i=0;i<n;i++){double d=sq(p[2*i]-p[0])+sq(p[2*i+1]-p[1]);if(d>best){best=d;b=i;}}
        boolean[] keep=new boolean[n];keep[a]=true;keep[b]=true;
        dp(p,n,a,b,tol*tol,keep);dp(p,n,b,a+n,tol*tol,keep);
        int k=0;for(boolean v:keep)if(v)k++;
        if(k<4)return p;
        float[] o=new float[2*k];int m=0;for(int i=0;i<n;i++)if(keep[i]){o[m++]=p[2*i];o[m++]=p[2*i+1];}
        return o;
    }
    private static void dp(float[] p,int n,int s,int e,double tol2,boolean[] keep){
        int[] stack=new int[64];int sp=0;stack[sp++]=s;stack[sp++]=e;
        while(sp>0){int ee=stack[--sp],ss=stack[--sp];if(ee-ss<2)continue;
            int si=ss%n,ei=ee%n;double ax=p[2*si],ay=p[2*si+1],bx=p[2*ei],by=p[2*ei+1];
            double dx=bx-ax,dy=by-ay,l2=dx*dx+dy*dy;int far=-1;double fd=tol2;
            for(int k=ss+1;k<ee;k++){int ki=k%n;double qx=p[2*ki]-ax,qy=p[2*ki+1]-ay,d;
                if(l2<1e-18)d=qx*qx+qy*qy;else{double t=Math.max(0,Math.min(1,(qx*dx+qy*dy)/l2));double ex=qx-t*dx,ey=qy-t*dy;d=ex*ex+ey*ey;}
                if(d>fd){fd=d;far=k;}}
            if(far<0)continue;keep[far%n]=true;
            if(sp+4>stack.length)stack=Arrays.copyOf(stack,stack.length*2);
            stack[sp++]=ss;stack[sp++]=far;stack[sp++]=far;stack[sp++]=ee;}
    }
    private static double sq(double v){return v*v;}

    /** Open-addressing long → int map (keys are non-negative). */
    static final class LongIntMap { long[] k;int[] v;int mask;
        LongIntMap(int expected){int cap=Integer.highestOneBit(Math.max(4,expected*2-1))<<1;k=new long[cap];v=new int[cap];Arrays.fill(k,-1);mask=cap-1;}
        private int slot(long key){long h=key*0x9E3779B97F4A7C15L;return (int)(h>>>40)&mask;}
        int get(long key){int s=slot(key);while(k[s]!=-1){if(k[s]==key)return v[s];s=(s+1)&mask;}return -1;}
        void put(long key,int val){int s=slot(key);while(k[s]!=-1&&k[s]!=key)s=(s+1)&mask;k[s]=key;v[s]=val;}
    }
}
