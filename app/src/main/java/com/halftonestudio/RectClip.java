package com.halftonestudio;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Build 586: exact clip of a simple, possibly concave polygon to an axis-aligned rectangle.
 *
 * Sutherland-Hodgman is exact only for convex subjects: a concave shape that leaves and re-enters
 * across one rectangle side (a bottle-cap rim arc across the top inset, a fish-scale scallop) comes
 * back as ONE polygon whose pieces are joined by zero-width bridges along the side, i.e. a
 * self-touching cut. Here each half-plane cut walks the polygon and, at every exit, continues from
 * the partner crossing on the cut line (crossings sorted along the line pair up into the intervals
 * where the polygon meets it), so the pieces come out as separate simple polygons.
 *
 * Returns the pieces (possibly none), or {@code null} when the result cannot be certified simple
 * (odd crossing count, mismatched pairing, a self-crossing piece). Callers keep a fallback.
 */
final class RectClip {
    private RectClip(){}
    private static final class Node {
        final double x,y,t;final int kind; // 0 vertex, 1 entry, 2 exit
        int partner=-1;boolean visited;
        Node(double x,double y,double t,int kind){this.x=x;this.y=y;this.t=t;this.kind=kind;}
    }

    static List<float[]> clip(float[] poly,double x0,double y0,double x1,double y1){
        if(poly==null||poly.length<6||(poly.length&1)!=0||!(x1>x0)||!(y1>y0))return null;
        double[] start=new double[poly.length];
        for(int i=0;i<poly.length;i++){if(!Float.isFinite(poly[i]))return null;start[i]=poly[i];}
        List<double[]> current=new ArrayList<>();current.add(start);
        for(int side=0;side<4;side++){
            List<double[]> next=new ArrayList<>();
            for(double[] p:current){
                List<double[]> parts=halfPlane(p,side,side==0?x0:side==1?x1:side==2?y0:y1);
                if(parts==null)return null;
                next.addAll(parts);
            }
            current=next;
            if(current.isEmpty())return Collections.emptyList();
        }
        List<float[]> out=new ArrayList<>();
        for(double[] p:current){
            float[] f=clean(p);
            if(f==null)continue;
            if(StyleKit.selfIntersections(f,1)!=0)return null;
            out.add(f);
        }
        return out;
    }

    /** side 0: x >= v, 1: x <= v, 2: y >= v, 3: y <= v. */
    private static List<double[]> halfPlane(double[] p,int side,double v){
        int n=p.length/2;
        double[] d=new double[n];boolean anyIn=false,anyOut=false;
        for(int i=0;i<n;i++){
            double c=side<2?p[2*i]:p[2*i+1];
            d[i]=(side==0||side==2)?c-v:v-c;
            if(d[i]>=0)anyIn=true;else anyOut=true;
        }
        List<double[]> result=new ArrayList<>();
        if(!anyOut){result.add(p);return result;}
        if(!anyIn)return result;
        ArrayList<Node> nodes=new ArrayList<>(n+8);
        ArrayList<Integer> crossings=new ArrayList<>();
        for(int i=0;i<n;i++){
            int j=(i+1)%n;
            boolean inA=d[i]>=0,inB=d[j]>=0;
            double ax=p[2*i],ay=p[2*i+1],bx=p[2*j],by=p[2*j+1];
            if(inA)nodes.add(new Node(ax,ay,side<2?ay:ax,0));
            if(inA!=inB){
                double s=d[i]/(d[i]-d[j]);
                double qx=side<2?v:ax+(bx-ax)*s,qy=side<2?ay+(by-ay)*s:v;
                crossings.add(nodes.size());
                nodes.add(new Node(qx,qy,side<2?qy:qx,inA?2:1));
            }
        }
        if((crossings.size()&1)!=0)return null;
        crossings.sort((a,b)->{int c=Double.compare(nodes.get(a).t,nodes.get(b).t);return c!=0?c:Integer.compare(a,b);});
        for(int k=0;k<crossings.size();k+=2){
            Node a=nodes.get(crossings.get(k)),b=nodes.get(crossings.get(k+1));
            if(a.kind==b.kind)return null;
            a.partner=crossings.get(k+1);b.partner=crossings.get(k);
        }
        final int size=nodes.size();
        for(int s=0;s<size;s++){
            Node first=nodes.get(s);
            if(first.kind!=1||first.visited)continue;
            ArrayList<double[]> ring=new ArrayList<>();
            int i=s,guard=0;
            do{
                Node node=nodes.get(i);
                if(node.visited)return null;
                node.visited=true;ring.add(new double[]{node.x,node.y});
                i=node.kind==2?node.partner:(i+1)%size;
                if(++guard>2*size+2)return null;
            }while(i!=s);
            double[] flat=new double[ring.size()*2];
            for(int k=0;k<ring.size();k++){flat[2*k]=ring.get(k)[0];flat[2*k+1]=ring.get(k)[1];}
            result.add(flat);
        }
        for(Node node:nodes)if(!node.visited)return null; // an inside run not reached from any entry
        return result;
    }

    /** Points this close (px) are one point. A source vertex a hair inside the cut line next to its
     *  computed crossing would otherwise survive, and the 0.001 mm SVG rounding can turn that pair into
     *  a reversal (a self-touching needle; one Bottle Caps contact at 4 in). 0.02 px is <= 0.007 mm
     *  at every supported size and resolution. */
    static final float MERGE_PX=.02f;
    private static boolean close(float[] q,float x,float y){return Math.abs(q[0]-x)<=MERGE_PX&&Math.abs(q[1]-y)<=MERGE_PX;}
    /** Float ring without near-repeated, collinear (within 1e-4) or needle vertices; null when degenerate. */
    private static float[] clean(double[] p){
        int n=p.length/2;
        ArrayList<float[]> pts=new ArrayList<>(n);
        for(int i=0;i<n;i++){
            float x=(float)p[2*i],y=(float)p[2*i+1];
            if(!pts.isEmpty()&&close(pts.get(pts.size()-1),x,y))continue;
            pts.add(new float[]{x,y});
        }
        while(pts.size()>1){float[] b=pts.get(pts.size()-1);if(close(pts.get(0),b[0],b[1]))pts.remove(pts.size()-1);else break;}
        boolean changed=true;
        while(changed&&pts.size()>=3){
            changed=false;
            for(int i=0;i<pts.size()&&pts.size()>=3;i++){
                float[] a=pts.get((i+pts.size()-1)%pts.size()),b=pts.get(i),c=pts.get((i+1)%pts.size());
                // Remove b when it lies within 1e-4 px of the line a-c: a collinear point, or the tip
                // of a needle where a source vertex sits a hair inside the cut line next to the
                // computed crossing (the walk then folds back along the line: a self-touching cut).
                double ux=c[0]-(double)a[0],uy=c[1]-(double)a[1],len=Math.hypot(ux,uy);
                double cr=(b[0]-(double)a[0])*uy-(b[1]-(double)a[1])*ux;
                if(len<1e-6||Math.abs(cr)<1e-4*len){pts.remove(i);changed=true;i--;}
            }
        }
        if(pts.size()<3)return null;
        float[] f=new float[pts.size()*2];
        for(int i=0;i<pts.size();i++){f[2*i]=pts.get(i)[0];f[2*i+1]=pts.get(i)[1];}
        if(Math.abs(StyleKit.signedArea(f))<1e-6)return null;
        return f;
    }
}
