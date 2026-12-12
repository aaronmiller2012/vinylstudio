package com.halftonestudio;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;

/**
 * Build 588 regressions for Stained Glass Pane detail (docs/engineering/ENGINEERING-588.md).
 *
 * 587 re-seeded a uniform lattice and re-fitted the auto palette at every slider step: the face was a
 * pale blob at low detail, 26 % of glass pixels changed colour between adjacent steps, pane
 * boundaries were re-laid (nesting 0.66..0.93) and lead grew to 41 % at 8 in (80 % at 3 in).
 * 588 cuts one image-aware hierarchy. Production path (VinylStyleSuite.generate with the automatic
 * palette, then SuiteCutStage, then the export inspector), astronaut head-and-shoulders crop:
 *
 * 1. 8 in, detail 0..100: the glass colours are the same at every setting; pane counts never fall;
 *    coarser pane boundaries lie on finer ones (lead nesting >= 0.90); lead covers <= 36 % at 100.
 * 2. Every setting is cut-ready as generated: cut preparation changes nothing (what the preview
 *    shows is what is cut) and the inspector finds no neck, gap, contact or crossing, at 8 in and
 *    at 3 in, where 587 produced necks and 80 % lead.
 * 3. The cached hierarchy gives byte-identical geometry to a cold run (reopen, process death).
 * 4. Artwork too small for any useful glass gets an honest, actionable message, not a lead sheet.
 * 5. A transparent PNG (alpha ellipse, chelsea 8 in): cut-ready, and no glass over an excluded pixel.
 *    587 re-traced every pane that met the mask on the photo grid: 10 sub-gap findings.
 * 6. The thinnest Lead thickness (0.6 mm) at 8 and 11 in: 587 and the first 588 engine left same-colour
 *    panes 0.42 mm apart at three-pane junctions (hundreds of sub-gap findings). The lead is widened
 *    to the size's cuttable floor, the status summary says so, and every setting is cut-ready.
 * 7. The written sheet, not only the engine output: chelsea 3 in at Pane detail 50 with the census
 *    palette and the editor's 5 mm inset left two pieces of one pane 0.4972 mm apart. The export
 *    inspector accepts that (0.003 mm allowance under 0.5 mm), but the SVG writes 0.001 mm and the
 *    written sheet measured 0.4967 mm, which the final sheet check reported. The engine now keeps one
 *    pane's pieces 0.01 mm clear of the limits; the geometry rounded exactly as the SVG writer rounds
 *    it must pass the export inspector at 0, 50 and 100. The lead joint that keeps that clearance first
 *    left a 0.15 mm L-shaped sliver, which the inspector's caliper width passed: every glass piece must
 *    also survive erosion by half the cut minimum (JTS, as the 586 independent sheet check does).
 * Fails on 587 (behaviour, and Options.detail / the hierarchy cache do not exist there).
 */
public final class StainedGlass588Test {
    static final float MIN=.254f,BRIDGE=.5f;

    public static void main(String[] a) throws Exception {
        File photos=new File(a.length>0?a[0]:"tests/m4/photos");
        int[] d=new int[2];int[] px=crop(new File(photos,"astronaut.png"),.27f,.03f,.73f,.57f,850,d);
        sliderSweep(px,d,8f,new int[]{0,20,40,60,80,100},true);
        sliderSweep(px,d,3f,new int[]{0,50,100},false);
        cacheParity(px,d);
        maskedTransparency(photos);
        tooSmall(px,d);
        thinLead(px,d);
        sheetRounding(photos);
        System.out.println("PASS StainedGlass588Test: stable palette, nested monotonic detail, cut-ready at every setting, cache parity, honest size limit, written-sheet clearance");
    }

    static VinylStyleSuite.Config config(float inches,int detail,float leadMm){
        VinylStyleSuite.Config c=new VinylStyleSuite.Config();
        c.style=VinylStyleSuite.GLASS;c.widthMm=inches*25.4f;c.detail=detail;c.minimumMm=MIN;c.draft=false;
        c.leadMm=leadMm;c.colorCount=6;c.palette=null;c.leadColor=0xff24252c;c.paper=0xffffffff;
        c.gapMm=VinylStyleSuite.generationGapMm(BRIDGE,MIN);
        return c;
    }

    static void sliderSweep(int[] px,int[] d,float inches,int[] details,boolean strict){
        Set<Integer> palette=null;int lastPanes=-1;boolean[] lastLead=null;double leadAtMax=0;
        for(int detail:details){
            String at=String.format(Locale.US,"%.0f in detail %d",inches,detail);
            StyleKit.Result gen=VinylStyleSuite.generate(px,d[0],d[1],config(inches,detail,1.05f));
            SuiteCutStage stage=SuiteCutStage.prepare(gen,VinylStyleSuite.GLASS,MIN,BRIDGE);
            if(!sameGeometry(gen,stage.cut))
                throw new AssertionError(at+": cut preparation changed the generated panes ("+stage.repairSentence()+")");
            List<StyleCutGeometryPreflight.Warning> found=StyleCutGeometryPreflight.inspect(stage.cut,MIN,
                StyleCutGeometryPreflight.exportGapMm(BRIDGE,MIN),20);
            if(!found.isEmpty()){StyleCutGeometryPreflight.Warning w=found.get(0);
                throw new AssertionError(String.format(Locale.US,"%s: %d cut findings, first %s at %.2f,%.2f mm",at,found.size(),w.reason,w.xMm,w.yMm));}
            Set<Integer> colours=new TreeSet<>();int panes=0;
            for(StyleKit.Layer l:gen.layers)if(!"lead".equals(l.name)){colours.add(l.color);panes+=l.loops.size();}
            if(palette==null)palette=colours;
            else if(!palette.containsAll(colours))
                throw new AssertionError(at+": glass colours changed with Pane detail: "+hex(palette)+" -> "+hex(colours));
            if(panes<lastPanes)throw new AssertionError(at+": pane count fell from "+lastPanes+" to "+panes);
            float scale=inches>5?2f:4f;
            boolean[] lead=leadMask(gen,scale);
            if(strict&&lastLead!=null){
                double nest=nesting(lastLead,lead,(int)Math.ceil(gen.widthMm*scale));
                if(nest<.90)throw new AssertionError(String.format(Locale.US,"%s: pane boundaries re-laid (lead nesting %.2f < 0.90)",at,nest));
            }
            leadAtMax=fraction(lead);
            System.out.printf(Locale.US,"  %s: %d panes, %d colours, lead %.0f %%, cut-ready%n",at,panes,colours.size(),100*leadAtMax);
            lastPanes=panes;lastLead=lead;
        }
        if(strict&&leadAtMax>.36)throw new AssertionError(String.format(Locale.US,"%.0f in: lead covers %.0f %% at maximum detail",inches,100*leadAtMax));
        if(lastPanes<=0)throw new AssertionError("no panes");
    }

    static void cacheParity(int[] px,int[] d){
        StyleKit.Result warm=VinylStyleSuite.generate(px,d[0],d[1],config(8f,50,1.05f));
        StainedGlassEngine.clearCacheForTest();
        StyleKit.Result cold=VinylStyleSuite.generate(px,d[0],d[1],config(8f,50,1.05f));
        if(!sameGeometry(warm,cold))throw new AssertionError("cached hierarchy and a cold run disagree");
        StyleKit.Result again=VinylStyleSuite.generate(px,d[0],d[1],config(8f,50,1.05f));
        if(!sameGeometry(cold,again))throw new AssertionError("Stained Glass is not deterministic");
        System.out.println("  cache parity and determinism at 8 in detail 50");
    }

    static void tooSmall(int[] px,int[] d){
        try{
            StyleKit.Result r=VinylStyleSuite.generate(px,d[0],d[1],config(.75f,0,3f));
            int panes=0;for(StyleKit.Layer l:r.layers)if(!"lead".equals(l.name))panes+=l.loops.size();
            throw new AssertionError("0.75 in with 3 mm lead produced "+panes+" panes without a size message");
        }catch(IllegalArgumentException expected){
            String m=String.valueOf(expected.getMessage());
            if(!m.contains("too small")||!m.contains("Lead thickness"))
                throw new AssertionError("size limit message is not actionable: "+m);
            System.out.println("  0.75 in, 3 mm lead: \""+m+"\"");
        }
    }

    static void thinLead(int[] px,int[] d){
        for(float inches:new float[]{8f,11f})for(int detail:new int[]{0,50,100}){
            String at=String.format(Locale.US,"%.0f in detail %d, 0.6 mm lead",inches,detail);
            StyleKit.Result gen=VinylStyleSuite.generate(px,d[0],d[1],config(inches,detail,.6f));
            SuiteCutStage stage=SuiteCutStage.prepare(gen,VinylStyleSuite.GLASS,MIN,BRIDGE);
            if(!sameGeometry(gen,stage.cut))throw new AssertionError(at+": cut preparation changed the panes ("+stage.repairSentence()+")");
            List<StyleCutGeometryPreflight.Warning> found=StyleCutGeometryPreflight.inspect(stage.cut,MIN,StyleCutGeometryPreflight.exportGapMm(BRIDGE,MIN),20);
            if(!found.isEmpty())throw new AssertionError(at+": "+found.size()+" cut findings, first "+found.get(0).reason+" at "+found.get(0).xMm+","+found.get(0).yMm);
            if(!gen.summary.contains("lead widened from 0.60"))throw new AssertionError(at+": widened lead not reported: "+gen.summary);
            if(detail==0)System.out.println("  "+at+": cut-ready; "+gen.summary.substring(gen.summary.indexOf("lead widened")));
        }
        // Default lead is never touched.
        StyleKit.Result def=VinylStyleSuite.generate(px,d[0],d[1],config(11f,50,1.05f));
        if(def.summary.contains("widened"))throw new AssertionError("1.05 mm lead was widened at 11 in: "+def.summary);
    }

    static void maskedTransparency(File photos) throws Exception {
        int[] d=new int[2];int[] px=crop(new File(photos,"chelsea.png"),0f,0f,1f,1f,850,d);
        int w=d[0],h=d[1];float widthMm=8*25.4f,mm=widthMm/w;boolean[] ok=new boolean[w*h];
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){double u=(x+.5)/w-.5,v=(y+.5)/h-.47;
            if(u*u/(.42*.42)+v*v/(.46*.46)>1)px[y*w+x]&=0x00ffffff;
            float mx=(x+.5f)*mm,my=(y+.5f)*mm;
            ok[y*w+x]=(px[y*w+x]>>>24)>=128&&mx>=5&&my>=5&&mx<=widthMm-5&&my<=h*mm-5;}
        for(int detail:new int[]{25,45}){
            VinylStyleSuite.Config c=config(8f,detail,1.05f);c.allowed=ok;
            StyleKit.Result gen=VinylStyleSuite.generate(px,w,h,c);
            SuiteCutStage stage=SuiteCutStage.prepare(gen,VinylStyleSuite.GLASS,MIN,BRIDGE);
            String at="transparent PNG 8 in detail "+detail;
            if(!sameGeometry(gen,stage.cut))throw new AssertionError(at+": cut preparation changed the panes ("+stage.repairSentence()+")");
            List<StyleCutGeometryPreflight.Warning> found=StyleCutGeometryPreflight.inspect(stage.cut,MIN,StyleCutGeometryPreflight.exportGapMm(BRIDGE,MIN),20);
            if(!found.isEmpty())throw new AssertionError(at+": "+found.size()+" cut findings, first "+found.get(0).reason+" at "+found.get(0).xMm+","+found.get(0).yMm);
            // Glass sampled at every photo pixel centre: none may lie on an excluded pixel.
            float scale=1f/mm;boolean[] lead=leadMask(gen,scale);int W=(int)Math.ceil(gen.widthMm*scale),over=0;
            for(int y=0;y<h&&y<lead.length/W;y++)for(int x=0;x<w&&x<W;x++)if(!ok[y*w+x]&&!lead[y*W+x])over++;
            if(over>0)throw new AssertionError(at+": glass covers "+over+" excluded photo pixels");
            System.out.println("  "+at+": cut-ready, no glass outside the allowed silhouette");
        }
    }

    static void sheetRounding(File photos) throws Exception {
        int[] d=new int[2];int[] px=crop(new File(photos,"chelsea.png"),0f,0f,1f,1f,850,d);
        int w=d[0],h=d[1];float widthMm=3*25.4f,hm=widthMm*h/(float)w;boolean[] ok=new boolean[w*h];
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){float mx=(x+.5f)*widthMm/w,my=(y+.5f)*hm/h;
            ok[y*w+x]=(px[y*w+x]>>>24)>=128&&mx>=5&&my>=5&&mx<=widthMm-5&&my<=hm-5;}
        for(int detail:new int[]{0,50,100}){
            // SuiteCensus configuration (tests/census): fixed six-colour palette, editor inset, 1.05 mm lead.
            VinylStyleSuite.Config c=new VinylStyleSuite.Config();
            c.style=VinylStyleSuite.GLASS;c.widthMm=widthMm;c.detail=detail;c.minimumMm=MIN;c.draft=false;c.leadMm=1.05f;c.variant=0;
            c.gapMm=VinylStyleSuite.generationGapMm(BRIDGE,MIN);c.colorCount=6;c.allowed=ok;
            c.palette=NewStyleColorSlots.fixedPalette(VinylStyleSuite.GLASS,0,6,
                new int[]{0xfff2dfb8,0xff161616,0xffc0392b,0xff2e86c1,0xff27ae60,0xfff1c40f,0xff8e44ad,0xffe67e22,0xff7f8c8d});
            StyleKit.Result gen=VinylStyleSuite.generate(px,w,h,c);
            SuiteCutStage stage=SuiteCutStage.prepare(gen,VinylStyleSuite.GLASS,MIN,BRIDGE);
            String at="chelsea 3 in detail "+detail+", census palette, as written";
            StyleKit.Result written=new StyleKit.Result(stage.cut.widthMm,stage.cut.heightMm);
            StringBuilder b=new StringBuilder(16);
            for(StyleKit.Layer l:stage.cut.layers){StyleKit.Layer r=new StyleKit.Layer(l.name,l.color);
                for(float[] q:l.loops){float[] o=new float[q.length];
                    for(int i=0;i<q.length;i++){b.setLength(0);o[i]=Float.parseFloat(SvgNumberWriter.append(b,q[i],3).toString());}
                    r.loops.add(o);}
                written.layers.add(r);}
            List<StyleCutGeometryPreflight.Warning> found=StyleCutGeometryPreflight.inspect(written,MIN,StyleCutGeometryPreflight.exportGapMm(BRIDGE,MIN),20);
            if(!found.isEmpty())throw new AssertionError(String.format(Locale.US,"%s: %d cut findings, first %s at %.3f,%.3f mm",at,found.size(),found.get(0).reason,found.get(0).xMm,found.get(0).yMm));
            String sliver=narrowPiece(written,MIN);
            if(sliver!=null)throw new AssertionError(at+": glass piece narrower than the cut minimum: "+sliver);
            System.out.println("  "+at+": cut-ready after 0.001 mm rounding; every piece survives erosion by "+MIN/2+" mm");
        }
    }

    /** Even-odd pieces of each glass layer; null if every piece survives erosion by minW/2 - 2 um in one
     *  part, else the first piece that vanishes or splits (the 586 IndependentSheetCheck NECK rule). */
    static String narrowPiece(StyleKit.Result r,float minW){
        org.locationtech.jts.geom.GeometryFactory gf=new org.locationtech.jts.geom.GeometryFactory();
        for(StyleKit.Layer l:r.layers){if("lead".equals(l.name))continue;
            int n=l.loops.size();
            org.locationtech.jts.geom.LinearRing[] ring=new org.locationtech.jts.geom.LinearRing[n];
            org.locationtech.jts.geom.Polygon[] poly=new org.locationtech.jts.geom.Polygon[n];double[] area=new double[n];
            for(int i=0;i<n;i++){float[] q=l.loops.get(i);
                org.locationtech.jts.geom.Coordinate[] c=new org.locationtech.jts.geom.Coordinate[q.length/2+1];
                for(int k=0;k<q.length/2;k++)c[k]=new org.locationtech.jts.geom.Coordinate(q[2*k],q[2*k+1]);
                c[c.length-1]=c[0];ring[i]=gf.createLinearRing(c);poly[i]=gf.createPolygon(ring[i]);area[i]=poly[i].getArea();}
            int[] depth=new int[n],parent=new int[n];Arrays.fill(parent,-1);
            for(int i=0;i<n;i++){org.locationtech.jts.geom.Point p0=gf.createPoint(ring[i].getCoordinateN(0));double best=Double.MAX_VALUE;
                for(int j=0;j<n;j++)if(j!=i&&area[j]>area[i]&&poly[j].contains(p0)){depth[i]++;if(area[j]<best){best=area[j];parent[i]=j;}}}
            for(int i=0;i<n;i++){if(depth[i]%2!=0)continue;
                List<org.locationtech.jts.geom.LinearRing> holes=new ArrayList<>();
                for(int j=0;j<n;j++)if(parent[j]==i&&depth[j]%2==1)holes.add(ring[j]);
                org.locationtech.jts.geom.Geometry er=gf.createPolygon(ring[i],holes.toArray(new org.locationtech.jts.geom.LinearRing[0])).buffer(-(minW/2-.002),8);
                if(er.isEmpty()||er.getNumGeometries()>1){org.locationtech.jts.geom.Envelope e=ring[i].getEnvelopeInternal();
                    return String.format(Locale.US,"%s, %.3f mm2 at %.2f-%.2f x %.2f-%.2f mm (%s)",l.name,area[i],e.getMinX(),e.getMaxX(),e.getMinY(),e.getMaxY(),er.isEmpty()?"vanishes":"splits");}}
        }
        return null;
    }

    static boolean sameGeometry(StyleKit.Result a,StyleKit.Result b){
        if(a.layers.size()!=b.layers.size())return false;
        for(int i=0;i<a.layers.size();i++){
            StyleKit.Layer x=a.layers.get(i),y=b.layers.get(i);
            if(x.color!=y.color||x.loops.size()!=y.loops.size())return false;
            for(int k=0;k<x.loops.size();k++)if(!Arrays.equals(x.loops.get(k),y.loops.get(k)))return false;
        }
        return true;
    }
    /** Pixels not covered by any glass sheet (even-odd per sheet): the visible lead. */
    static boolean[] leadMask(StyleKit.Result r,float scale){
        int w=(int)Math.ceil(r.widthMm*scale),h=(int)Math.ceil(r.heightMm*scale);
        BufferedImage im=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);Graphics2D g=im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_OFF);
        g.setTransform(AffineTransform.getScaleInstance(scale,scale));g.setColor(java.awt.Color.WHITE);
        for(StyleKit.Layer l:r.layers){if("lead".equals(l.name))continue;
            Path2D.Float p=new Path2D.Float(Path2D.WIND_EVEN_ODD);
            for(float[] q:l.loops){p.moveTo(q[0],q[1]);for(int i=2;i<q.length;i+=2)p.lineTo(q[i],q[i+1]);p.closePath();}
            g.fill(p);}
        g.dispose();
        boolean[] lead=new boolean[w*h];
        for(int i=0;i<lead.length;i++)lead[i]=(im.getRGB(i%w,i/w)&0xffffff)==0;
        return lead;
    }
    static double fraction(boolean[] m){int n=0;for(boolean b:m)if(b)n++;return n/(double)m.length;}
    /** Share of the coarser lead that lies within 2 px of the finer lead. */
    static double nesting(boolean[] coarse,boolean[] fine,int w){
        int h=coarse.length/w,hit=0,all=0;
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){if(!coarse[y*w+x])continue;all++;
            boolean near=false;
            for(int dy=-2;dy<=2&&!near;dy++)for(int dx=-2;dx<=2&&!near;dx++){
                int xx=x+dx,yy=y+dy;near=xx>=0&&yy>=0&&xx<w&&yy<h&&fine[yy*w+xx];}
            if(near)hit++;}
        return all==0?1:hit/(double)all;
    }
    static String hex(Set<Integer> s){StringBuilder b=new StringBuilder();for(int c:s)b.append(String.format("%06x ",c&0xffffff));return b.toString().trim();}
    static int[] crop(File f,float x0,float y0,float x1,float y1,int maxSide,int[] dims) throws Exception {
        BufferedImage src=javax.imageio.ImageIO.read(f);
        int sx=Math.round(x0*src.getWidth()),sy=Math.round(y0*src.getHeight());
        int sw=Math.round((x1-x0)*src.getWidth()),sh=Math.round((y1-y0)*src.getHeight());
        double s=Math.min(1,maxSide/(double)Math.max(sw,sh));
        int W=Math.max(2,(int)Math.round(sw*s)),H=Math.max(2,(int)Math.round(sh*s));
        BufferedImage b=new BufferedImage(W,H,BufferedImage.TYPE_INT_ARGB);Graphics2D g=b.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(src.getSubimage(sx,sy,sw,sh),0,0,W,H,null);g.dispose();
        dims[0]=W;dims[1]=H;return b.getRGB(0,0,W,H,null,0,W);
    }
}
