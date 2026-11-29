package com.halftonestudio;

import java.util.*;

/**
 * M10 CutMaskConditioner / BinaryMorphology.mergePinches on synthetic sheets whose traced geometry is then
 * judged by the SAME export inspector (StyleCutGeometryPreflight, classified mode):
 *  - an X-shaped corner pinch (two squares touching diagonally) traces with a finding before and none after;
 *  - a sub-gap sliver between two blocks: merged, no finding;
 *  - a sub-minimum neck between two blobs: thickened to a bridge, no finding;
 *  - a full-gap separation, a clean disk and a sharp convex corner are left exactly as they were;
 *  - the pinch pass only adds vinyl and never leaves the valid (Snip) region; deterministic;
 *  - separate mode widens a sub-gap channel to a full weed gap instead of merging.
 */
public final class CutMaskConditionerTest {
    static int failures;
    static void check(boolean ok,String m){System.out.println((ok?"PASS ":"FAIL ")+m);if(!ok)failures++;}
    static final int W=160,H=120;static final float MM=.17f,MIN=.254f,GAP=.508f;
    static boolean[] blank(){return new boolean[W*H];}
    static void rect(boolean[] m,int x0,int y0,int x1,int y1){for(int y=y0;y<y1;y++)for(int x=x0;x<x1;x++)m[y*W+x]=true;}
    static void disk(boolean[] m,double cx,double cy,double r){for(int y=0;y<H;y++)for(int x=0;x<W;x++)if(Math.hypot(x+.5-cx,y+.5-cy)<=r)m[y*W+x]=true;}
    static boolean[] full(){boolean[] v=new boolean[W*H];Arrays.fill(v,true);return v;}
    static int findings(boolean[] m){
        int pw=W+2,ph=H+2;float[] field=new float[pw*ph];Arrays.fill(field,-1f);
        for(int y=0;y<H;y++)for(int x=0;x<W;x++)if(m[y*W+x])field[(y+1)*pw+x+1]=1f;
        ArrayList<float[]> loops=TopographicLayersEngine.contours(field,pw,ph,0f,MM);
        StyleKit.Result r=new StyleKit.Result(W*MM,H*MM);StyleKit.Layer l=new StyleKit.Layer("t",0xff000000);
        for(float[] q:loops){q=StyleKit.removeCollinear(q,Math.max(.012f,MM*.1f));if(q.length>=6&&StyleKit.selfIntersections(q,1)==0)l.loops.add(q);}
        r.layers.add(l);
        return StyleCutGeometryPreflight.inspect(r,MIN,GAP,100000).size();
    }
    static boolean[] run(boolean[] in,boolean[] valid,boolean separate){
        boolean[] m=in.clone();
        int close=Math.max(1,(int)Math.ceil((GAP*.5f+.07f)/MM)),open=separate?0:Math.max(1,(int)Math.ceil((MIN*.5f+.08f)/MM));
        CutMaskConditioner.condition(m,valid,W,H,MM,close,open,false,MIN,GAP,new CutMaskConditioner.Work(W,H),separate);
        return m;
    }
    static boolean[] morph570(boolean[] in){
        boolean[] ta=new boolean[W*H],tb=new boolean[W*H];
        int close=Math.max(1,(int)Math.ceil((GAP*.5f+.07f)/MM)),open=Math.max(1,(int)Math.ceil((MIN*.5f+.08f)/MM));
        BinaryMorphology.apply(in,ta,W,H,close,false,true);BinaryMorphology.apply(ta,tb,W,H,close,false,false);
        BinaryMorphology.apply(tb,ta,W,H,open,false,false);BinaryMorphology.apply(ta,tb,W,H,open,false,true);
        return tb;
    }
    static int count(boolean[] m){int n=0;for(boolean b:m)if(b)n++;return n;}
    public static void main(String[] a){
        // 1. X pinch: two 20 px squares touching at one corner.
        boolean[] x=blank();rect(x,30,30,50,50);rect(x,50,50,70,70);
        int before=findings(x);boolean[] xo=run(x,full(),false);
        check(before>0,"X pinch traces with findings before conditioning ("+before+")");
        check(findings(xo)==0,"X pinch: no finding after conditioning (merged with a minimum-width bridge)");
        // 2. Sub-gap sliver (2 px = 0.34 mm) between two blocks.
        boolean[] s=blank();rect(s,20,20,60,60);rect(s,62,20,100,60);
        check(findings(s)>0,"2 px sliver flagged before");
        check(findings(run(s,full(),false))==0,"sliver merged: no finding");
        // 3. Sub-minimum neck (1 px) between two disks.
        boolean[] n=blank();disk(n,40,60,14);disk(n,80,60,14);rect(n,40,60,80,61);
        check(findings(n)>0,"1 px neck flagged before");
        boolean[] no=run(n,full(),false);
        check(findings(no)==0,"neck resolved: no finding");
        // 4. Clean inputs stay byte-identical.
        boolean[] g=blank();rect(g,20,20,60,60);rect(g,70,20,110,60); // 10 px = 1.7 mm gap
        check(Arrays.equals(morph570(g),run(g,full(),false)),"full weed gap: no pinch additions (identical to the 570 close->open result)");
        boolean[] d=blank();disk(d,80,60,30);
        check(Arrays.equals(d,run(d,full(),false)),"clean disk left unchanged");
        boolean[] t=blank();for(int y=20;y<100;y++)for(int xx=20;xx<20+(y-20);xx++)t[y*W+xx]=true; // 45 deg wedge with a sharp tip
        boolean[] to=run(t,full(),false);
        check(findings(t)==findings(to),"sharp convex corner not altered into a finding");
        // 5. Only adds vinyl after the 570 morphology; never outside valid.
        boolean[] valid=full();for(int y=0;y<H;y++)for(int xx=0;xx<W;xx++)if(xx>=120)valid[y*W+xx]=false;
        boolean[] big=blank();rect(big,30,30,50,50);rect(big,50,50,70,70);rect(big,100,20,119,100);rect(big,121,20,140,100);
        boolean[] bo=run(big,valid,false);
        boolean outside=false;for(int i=0;i<bo.length;i++)if(bo[i]&&!valid[i])outside=true;
        check(!outside,"no vinyl outside the valid region");
        // morphology-only reference: the conditioner's result contains close->open of the input
        boolean[] ref=big.clone(),ta=new boolean[W*H],tb=new boolean[W*H];
        int close=Math.max(1,(int)Math.ceil((GAP*.5f+.07f)/MM)),open=Math.max(1,(int)Math.ceil((MIN*.5f+.08f)/MM));
        BinaryMorphology.apply(ref,ta,W,H,close,false,true);BinaryMorphology.apply(ta,tb,W,H,close,false,false);
        BinaryMorphology.apply(tb,ta,W,H,open,false,false);BinaryMorphology.apply(ta,tb,W,H,open,false,true);
        boolean superset=true;for(int i=0;i<tb.length;i++)if(tb[i]&&valid[i]&&!bo[i])superset=false;
        check(superset,"pinch merging only adds vinyl to the 570 close->open result");
        check(Arrays.equals(bo,run(big,valid,false)),"deterministic");
        // 6. Separate mode keeps a separation as a full weed gap.
        boolean[] sp=run(s,full(),true);
        check(findings(sp)==0,"separate mode: sliver widened, no finding");
        boolean twoPieces=!sp[40*W+61]&&!sp[40*W+60]&&!sp[40*W+62];
        check(twoPieces&&count(sp)<count(s),"separate mode keeps the two blocks apart (trims, never merges)");
        // 7. Exact feature transform (used by the influence-zone gap test) equals brute force.
        Random rnd=new Random(571);boolean exact=true;
        for(int t2=0;t2<40&&exact;t2++){
            int w=5+rnd.nextInt(40),h=5+rnd.nextInt(40);boolean[] f=new boolean[w*h];
            double dens=rnd.nextDouble()*.2;for(int i=0;i<f.length;i++)f[i]=rnd.nextDouble()<dens;
            int[] near=BinaryMorphology.nearestFeature(w,h,i->f[i]);
            for(int i=0;i<w*h&&exact;i++){
                long best=Long.MAX_VALUE;for(int j=0;j<w*h;j++)if(f[j]){long dx=i%w-j%w,dy=i/w-j/w;best=Math.min(best,dx*dx+dy*dy);}
                if(best==Long.MAX_VALUE){exact&=near[i]==-1;continue;}
                if(near[i]<0||!f[near[i]]){exact=false;break;}
                long dx=i%w-near[i]%w,dy=i/w-near[i]/w;exact&=dx*dx+dy*dy==best;
            }
        }
        check(exact,"nearest-feature transform matches brute force on 40 random masks");
        // 8. Knight's-move gap between two pieces (no straight pixel chord crosses it) is merged.
        boolean[] km=blank();rect(km,30,30,50,50);rect(km,52,51,72,71);
        check(findings(km)>0,"knight's-move corner gap flagged before");
        check(findings(run(km,full(),false))==0,"knight's-move corner gap merged");
        // 9. Reused buffers (571 device performance): one Work / Scratch for many sheets and windows gives
        //    exactly what fresh buffers give, whatever the previous contents were.
        Random r9=new Random(5710);boolean same=true;CutMaskConditioner.Work shared=new CutMaskConditioner.Work(W,H);
        BinaryMorphology.Scratch scratch=new BinaryMorphology.Scratch();
        for(int t9=0;t9<12&&same;t9++){
            boolean[] m=blank();
            for(int k=0;k<6+r9.nextInt(10);k++){
                if(r9.nextBoolean())disk(m,10+r9.nextInt(W-20),10+r9.nextInt(H-20),2+r9.nextInt(9));
                else{int x9=r9.nextInt(W-30),y9=r9.nextInt(H-30);rect(m,x9,y9,x9+3+r9.nextInt(25),y9+3+r9.nextInt(25));}
            }
            boolean sep=(t9&1)==1;
            int close9=Math.max(1,(int)Math.ceil((GAP*.5f+.07f)/MM)),open9=sep?0:Math.max(1,(int)Math.ceil((MIN*.5f+.08f)/MM));
            boolean[] a1=m.clone(),a2=m.clone();
            CutMaskConditioner.condition(a1,full(),W,H,MM,close9,open9,false,MIN,GAP,new CutMaskConditioner.Work(W,H),sep);
            CutMaskConditioner.condition(a2,full(),W,H,MM,close9,open9,false,MIN,GAP,shared,sep);
            same&=Arrays.equals(a1,a2);
            // Window-sized calls into a larger reused Scratch.
            int ww=20+r9.nextInt(W-20),hh=20+r9.nextInt(H-20);
            boolean[] win=new boolean[ww*hh];for(int y=0;y<hh;y++)System.arraycopy(m,y*W,win,y*ww,ww);
            boolean[] b1=win.clone(),b2=win.clone();
            int n1=BinaryMorphology.mergePinches(b1,null,ww,hh,(MIN+.05)/MM,(GAP+.05)/MM,2,null,0,0,ww,hh,null);
            int n2=BinaryMorphology.mergePinches(b2,null,ww,hh,(MIN+.05)/MM,(GAP+.05)/MM,2,new byte[W*H],0,0,ww,hh,scratch);
            same&=n1==n2&&Arrays.equals(b1,b2);
        }
        check(same,"reused conditioner / pinch buffers give results identical to fresh buffers (12 random sheets and windows)");
        if(failures>0){System.out.println(failures+" conditioner check(s) FAILED");System.exit(1);}
        System.out.println("PASS M10 cut mask conditioner");
    }
}
