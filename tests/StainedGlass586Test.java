package com.halftonestudio;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;

/**
 * Build 586 regressions for Stained Glass (device census 585: 8 in astronaut, 11 "Intersecting cut
 * contours" inside single glass-colour sheets; 11 in: 97 panes instead of ~940).
 *
 * 1. StyleKit.simplifyClosedKeepingSimple is bounded: every vertex of the original ring lies within
 *    eps of the simplified ring (seeded random rings), the result is simple, and it never grows.
 *    The legacy removeCollinear can drift by many times eps on the same rings (documented, asserted
 *    so the reason for the new simplifier stays visible).
 * 2. Production path (VinylStyleSuite.generate + SuiteCutStage, app defaults from PhotoStyleDefaults
 *    at 850 px): at 8 in no glass sheet has an intersecting, touching or overlapping contour.
 *    Fails on 585 (16 intersections on the host, 11 on the device).
 * 3. No detail cliff: the 11 in pane count is at least 70% of the 8 in count (585: 97 vs 942).
 */
public final class StainedGlass586Test {
    public static void main(String[] a) throws Exception {
        boundedSimplifier();
        File photos=new File(a.length>0?a[0]:"tests/m4/photos");
        int panes8=production(photos,"astronaut.png",8f);
        int panes11=production(photos,"astronaut.png",11f);
        if(panes11<panes8*.7)throw new AssertionError("Stained Glass detail cliff: "+panes8+" panes at 8 in, "+panes11+" at 11 in");
        production(photos,"coffee.png",8f);
        System.out.println("PASS StainedGlass586Test: bounded simplifier, no same-sheet contacts at 8 in, 11 in keeps "+panes11+" of "+panes8+" panes");
    }

    static void boundedSimplifier(){
        Random r=new Random(586);
        double worstLegacy=0;
        for(int t=0;t<400;t++){
            // A wobbly star-convex ring sampled on a fine staircase: the Stained Glass trace shape.
            int n=40+r.nextInt(160);float eps=.02f+r.nextFloat()*.1f;
            float[] p=new float[2*n];double base=3+r.nextDouble()*6,ph=r.nextDouble()*7;
            for(int i=0;i<n;i++){
                double th=2*Math.PI*i/n,rad=base*(1+.25*Math.sin(3*th+ph)+.1*Math.sin(7*th));
                p[2*i]=(float)(Math.round(rad*Math.cos(th)/.42)*.42+r.nextGaussian()*.01);
                p[2*i+1]=(float)(Math.round(rad*Math.sin(th)/.42)*.42+r.nextGaussian()*.01);
            }
            p=dedupe(p);
            if(p.length<8||StyleKit.selfIntersections(p,1)!=0)continue;
            float[] q=StyleKit.simplifyClosedKeepingSimple(p,eps);
            if(q.length>p.length)throw new AssertionError("simplifier grew the ring");
            if(StyleKit.selfIntersections(q,1)!=0)throw new AssertionError("simplified ring crosses itself");
            double d=hausdorffVerticesToRing(p,q);
            if(d>eps+1e-4)throw new AssertionError(String.format(Locale.US,"bounded simplifier moved a vertex %.4f mm (eps %.4f)",d,eps));
            float[] legacy=StyleKit.removeCollinear(p,eps);
            worstLegacy=Math.max(worstLegacy,hausdorffVerticesToRing(p,legacy)/eps);
        }
        if(worstLegacy<2)throw new AssertionError("expected the legacy removeCollinear to drift beyond eps on staircase rings");
        System.out.printf(Locale.US,"  simplifier bound holds on 400 rings; legacy removeCollinear drifts up to %.1f x eps%n",worstLegacy);
    }
    static float[] dedupe(float[] p){
        ArrayList<Float> o=new ArrayList<>();int n=p.length/2;
        for(int i=0;i<n;i++){int j=(i+1)%n;if(p[2*i]==p[2*j]&&p[2*i+1]==p[2*j+1])continue;o.add(p[2*i]);o.add(p[2*i+1]);}
        float[] q=new float[o.size()];for(int i=0;i<q.length;i++)q[i]=o.get(i);return q;
    }
    static double hausdorffVerticesToRing(float[] p,float[] q){
        double worst=0;int m=q.length/2;
        for(int i=0;i<p.length;i+=2){
            double best=Double.MAX_VALUE;
            for(int k=0;k<m;k++){
                int l=(k+1)%m;double ax=q[2*k],ay=q[2*k+1],dx=q[2*l]-ax,dy=q[2*l+1]-ay,den=dx*dx+dy*dy;
                double t=den==0?0:Math.max(0,Math.min(1,((p[i]-ax)*dx+(p[i+1]-ay)*dy)/den));
                best=Math.min(best,Math.hypot(ax+t*dx-p[i],ay+t*dy-p[i+1]));
            }
            worst=Math.max(worst,best);
        }
        return worst;
    }

    static int production(File photos,String name,float inches) throws Exception {
        float widthMm=inches*25.4f;
        int[] d=new int[2];int[] px=load(new File(photos,name),850,d);
        int[] sd=new int[2];int[] sample=load(new File(photos,name),96,sd);
        PhotoStyleDefaults.Initial init=PhotoStyleDefaults.forNewStyle(VinylStyleSuite.GLASS,
            AutoPhotoTuner.analyze(sample,sd[0],sd[1],null,false),.254f,widthMm);
        VinylStyleSuite.Config c=new VinylStyleSuite.Config();
        c.style=VinylStyleSuite.GLASS;c.widthMm=widthMm;c.detail=init.detail;c.minimumMm=.254f;c.draft=false;
        c.weightMm=init.weightMm;c.leadMm=init.leadMm;c.gapMm=VinylStyleSuite.generationGapMm(.5f,.254f);c.colorCount=6;
        c.palette=NewStyleColorSlots.fixedPalette(c.style,0,6,new int[]{0xfff2dfb8,0xff161616,0xffc0392b,0xff2e86c1,0xff27ae60,0xfff1c40f,0xff8e44ad,0xffe67e22,0xff7f8c8d});
        StyleKit.Result r=VinylStyleSuite.generate(px,d[0],d[1],c);
        StyleKit.Result cut=SuiteCutStage.prepare(r,c.style,.254f,.5f).cut;
        int panes=0;
        for(StyleKit.Layer layer:cut.layers){
            if("lead".equals(layer.name))continue;
            panes+=layer.loops.size();
            StyleKit.Result one=new StyleKit.Result(cut.widthMm,cut.heightMm);one.layers.add(layer);
            for(StyleCutGeometryPreflight.Warning w:StyleCutGeometryPreflight.inspect(one,.254f,.508f,100000)){
                if(w.category==StyleCutGeometryPreflight.Category.INTERSECTION||w.category==StyleCutGeometryPreflight.Category.CONTACT
                        ||w.category==StyleCutGeometryPreflight.Category.OVERLAP)
                    throw new AssertionError(String.format(Locale.US,"%s %.0f in %s: %s at %.2f,%.2f mm",name,inches,layer.name,w.reason,w.xMm,w.yMm));
            }
        }
        System.out.printf(Locale.US,"  %s %.0f in: %d glass panes, no same-sheet contacts%n",name,inches,panes);
        return panes;
    }
    static int[] load(File f,int maxSide,int[] dims) throws Exception {
        BufferedImage src=javax.imageio.ImageIO.read(f);int w=src.getWidth(),h=src.getHeight();double s=Math.min(1,maxSide/(double)Math.max(w,h));
        int W=Math.max(2,(int)Math.round(w*s)),H=Math.max(2,(int)Math.round(h*s));
        BufferedImage b=new BufferedImage(W,H,BufferedImage.TYPE_INT_ARGB);Graphics2D g=b.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);g.drawImage(src,0,0,W,H,null);g.dispose();
        dims[0]=W;dims[1]=H;return b.getRGB(0,0,W,H,null,0,W);
    }
}
