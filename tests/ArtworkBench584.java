package com.halftonestudio;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryPoolMXBean;
import java.lang.management.MemoryType;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.imageio.ImageIO;

/**
 * Build 584 artwork benchmark. Renders one photograph through the production engines with the
 * editor's own preparation (850 px specialty source, alpha kept, 5 mm no-cut inset, alpha >= 128
 * subject mask, 0.254 mm cut floor, 0.5 mm bridge) and writes an opaque bottom-to-top vinyl
 * composite on the chosen mounting surface, plus geometry, cut and image-agreement metrics.
 *
 * It compiles unchanged against the 583 tree and the 584 tree, so the same command produces the
 * baseline and the candidate. Numbers support visual review; they never replace it.
 *
 * Usage: java ... ArtworkBench584 photo.png outDir label key=value...
 *   cases=tess:25,grid,voronoi,suite:42   sizes=4,8   details=50,100 (or "app")   layers=8
 *   palette=default|photo|manual|contrast  surface=white|cream|black  mask=none|circle|rect|poly
 *   rois=name:x0,y0,x1,y1;...   (normalized ROIs for local metrics, evaluation only)
 *   sheets=1 (write each physical sheet)   ppmm=5
 */
public final class ArtworkBench584 {
    static final int WHITE=0xffffffff, CREAM=0xfff4ead5, BLACK=0xff161616;
    static final int[] TESS_DEFAULT={0xff24252c,0xff71485e,0xffb36e89,0xffe3aa9e,0xfff1d6ba,0xff7695b1,0xff694b9d,0xffd87b45};
    static final int[] MANUAL={0xff1b1714,0xff4a2e1f,0xff8a4b26,0xffc27a45,0xffe2b48c,0xfff5e6cf,0xff5d6470,0xff8f9a6b};
    static final int[] CONTRAST={0xff0d0d0d,0xfff7f7f2,0xffc0262d,0xfff2c12e,0xff1f4e9c,0xff7a7a7a,0xff6b3a1f,0xffe9a27c};

    static final class Photo{final int[] argb;final int w,h;Photo(int[] a,int w,int h){argb=a;this.w=w;this.h=h;}}
    static final class Sheet{final int color;final List<float[]> loops=new ArrayList<>();Sheet(int c){color=c;}}
    static final class Render{final List<Sheet> sheets=new ArrayList<>();float widthMm,heightMm;
        long renderMs,prepMs;int findings=-1,detail;String summary="";long peakMb;}

    /** -Dtess.field=value sets a TessellationTuning experiment field (584 tree only). */
    static void applyTuning()throws Exception{
        if(System.getProperty("grid.block")!=null){
            try{java.lang.reflect.Field f=Class.forName("com.halftonestudio.GridMosaicEngine").getDeclaredField("block");
                f.setAccessible(true);f.setInt(null,Integer.parseInt(System.getProperty("grid.block")));
                System.err.println("grid block="+System.getProperty("grid.block"));}catch(ReflectiveOperationException old){}
        }
        Class<?> t;try{t=Class.forName("com.halftonestudio.TessellationTuning");}catch(ClassNotFoundException old){return;}
        for(String k:System.getProperties().stringPropertyNames()){
            if(!k.startsWith("tess."))continue;
            java.lang.reflect.Field f=t.getDeclaredField(k.substring(5));f.setAccessible(true);String v=System.getProperty(k);
            if(f.getType()==boolean.class)f.setBoolean(null,Boolean.parseBoolean(v));
            else if(f.getType()==int.class)f.setInt(null,Integer.parseInt(v));
            else f.setFloat(null,Float.parseFloat(v));
            System.err.println("tuning "+f.getName()+"="+v);
        }
    }
    public static void main(String[] a)throws Exception{
        applyTuning();
        try{VectorBooleanEngine.install(new JtsVectorBooleanBackend());}catch(Throwable t){System.out.println("JTS unavailable: "+t);}
        File photoFile=new File(a[0]);Path out=Paths.get(a[1]);String label=a[2];
        Map<String,String> o=new LinkedHashMap<>();
        for(int i=3;i<a.length;i++){int e=a[i].indexOf('=');o.put(a[i].substring(0,e),a[i].substring(e+1));}
        String[] cases=o.getOrDefault("cases","tess:3").split(",");
        String[] sizes=o.getOrDefault("sizes","8").split(",");
        String[] details=o.getOrDefault("details","app").split(",");
        int layers=Integer.parseInt(o.getOrDefault("layers","8"));
        String palette=o.getOrDefault("palette","default"),surfaceName=o.getOrDefault("surface","white");
        String maskName=o.getOrDefault("mask","none");
        boolean writeSheets="1".equals(o.get("sheets"));
        float ppmm=Float.parseFloat(o.getOrDefault("ppmm","5"));
        int surface="black".equals(surfaceName)?BLACK:"cream".equals(surfaceName)?CREAM:WHITE;
        List<float[]> rois=new ArrayList<>();List<String> roiNames=new ArrayList<>();
        if(o.containsKey("rois"))for(String r:o.get("rois").split(";")){
            String[] p=r.split(":");roiNames.add(p[0]);String[] v=p[1].split(",");
            rois.add(new float[]{Float.parseFloat(v[0]),Float.parseFloat(v[1]),Float.parseFloat(v[2]),Float.parseFloat(v[3])});
        }
        Files.createDirectories(out.resolve("img"));
        if(writeSheets)Files.createDirectories(out.resolve("sheets"));
        Photo full=load(photoFile,Integer.parseInt(o.getOrDefault("maxSide","850")),maskName);
        ImageIO.write(flatten(full,surface),"png",out.resolve("img/source__"+maskName+"__"+surfaceName+".png").toFile());
        List<String> rows=new ArrayList<>();
        StringBuilder head=new StringBuilder("label\tcase\tsize_in\tdetail\tlayers\tpalette\tsurface\tmask\trender_ms\tprep_ms\tpeak_mb\t"+
            "contours\tmax_layer\tislands\tmicro_lt1mm2\tcut_m\tfindings\tsubject_cov\ttone_corr\tssim\tedge_corr\tdE");
        for(String n:roiNames)head.append('\t').append(n).append("_ssim\t").append(n).append("_edge\t").append(n).append("_tone");
        head.append("\tstatus");rows.add(head.toString());
        for(String k:cases)for(String s:sizes)for(String d:details){
            float inches=Float.parseFloat(s);
            String key=String.format(Locale.US,"%s__%sin__d%s__L%d__%s__%s__%s",k.replace(':','-'),s,d,layers,palette,surfaceName,maskName);
            StringBuilder row=new StringBuilder(label+"\t"+k+"\t"+s+"\t"+d+"\t"+layers+"\t"+palette+"\t"+surfaceName+"\t"+maskName);
            try{
                Render r=render(k,full,inches*25.4f,d,layers,palette);
                BufferedImage comp=composite(r,ppmm,surface);
                ImageIO.write(comp,"png",out.resolve("img/"+key+".png").toFile());
                if(writeSheets)writeSheets(r,out.resolve("sheets"),key);
                int contours=0,maxLayer=0,micro=0,islands=0;double cut=0;
                for(Sheet sh:r.sheets){contours+=sh.loops.size();maxLayer=Math.max(maxLayer,sh.loops.size());
                    int[] t=M4ArtBench.topology(sh.loops);islands+=t[0];
                    for(float[] l:sh.loops){cut+=M4ArtBench.perimeter(l,true);if(Math.abs(StyleKit.signedArea(l))<1.0)micro++;}}
                double[] m=metrics(full,comp,surface,rois);
                row.append(String.format(Locale.US,"\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%.2f\t%d",r.renderMs,r.prepMs,r.peakMb,contours,maxLayer,islands,micro,cut/1000.0,r.findings));
                for(double v:m)row.append(String.format(Locale.US,"\t%.4f",v));
                row.append("\tOK ").append(r.summary.replace('\t',' '));
                System.out.println(label+" "+key+" "+r.renderMs+"ms contours="+contours+" ssim="+String.format(Locale.US,"%.4f",m[2])+" edge="+String.format(Locale.US,"%.4f",m[3]));
            }catch(Throwable t){
                row.append("\tERROR ").append(String.valueOf(t).replace('\t',' ').replace('\n',' '));
                System.out.println(label+" "+key+" ERROR "+t);
            }
            rows.add(row.toString());
        }
        Path tsv=out.resolve("metrics.tsv");
        if(Files.exists(tsv)){List<String> old=new ArrayList<>(Files.readAllLines(tsv));rows.remove(0);old.addAll(rows);rows=old;}
        Files.write(tsv,rows,StandardCharsets.UTF_8);
    }

    // ---------------------------------------------------------------- input
    /** Editor-equivalent source: crop/Snip pixels become transparent, alpha is never flattened. */
    static Photo load(File f,int maxSide,String mask)throws Exception{
        BufferedImage in=ImageIO.read(f);
        int sx=0,sy=0,sw=in.getWidth(),sh=in.getHeight();
        if("rect".equals(mask)){sx=Math.round(sw*.18f);sy=Math.round(sh*.02f);sw=Math.round(sw*.64f);sh=Math.round(sh*.70f);}
        float s=Math.min(1f,maxSide/(float)Math.max(sw,sh));
        int w=Math.max(24,Math.round(sw*s)),h=Math.max(24,Math.round(sh*s));
        BufferedImage pre=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g=pre.createGraphics();g.setComposite(AlphaComposite.Src);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(in,0,0,w,h,sx,sy,sx+sw,sy+sh,null);g.dispose();
        int[] p=pre.getRGB(0,0,w,h,null,0,w); // un-premultiplied ARGB, as Bitmap.getPixels returns
        SnipMask snips=null;
        if("poly".equals(mask)){snips=new SnipMask();snips.add(new SnipMask.Operation(SnipMask.KEEP_INSIDE,
            .30f,.04f,.70f,.04f,.80f,.40f,.70f,.86f,.50f,.96f,.30f,.86f,.20f,.40f));}
        boolean circle="circle".equals(mask);
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){
            float nx=(x+.5f)/w,ny=(y+.5f)/h;
            boolean ok=!circle||4f*((nx-.5f)*(nx-.5f)+(ny-.5f)*(ny-.5f))<=1f;
            if(ok&&snips!=null)ok=snips.allows(nx,ny);
            if(!ok)p[y*w+x]=0;
        }
        return new Photo(p,w,h);
    }
    static boolean[] appMask(Photo p,float widthMm,float marginMm){
        boolean[] a=new boolean[p.w*p.h];float hm=widthMm*p.h/(float)p.w;
        for(int y=0;y<p.h;y++)for(int x=0;x<p.w;x++){int i=y*p.w+x;float mx=(x+.5f)*widthMm/p.w,my=(y+.5f)*hm/p.h;
            a[i]=(p.argb[i]>>>24)>=128&&mx>=marginMm&&my>=marginMm&&mx<=widthMm-marginMm&&my<=hm-marginMm;}
        return a;
    }
    static int[] palette(String name,Photo p,int count){
        int[] base;
        if("photo".equals(name)){
            float f=Math.min(1f,320f/Math.max(p.w,p.h));int w=Math.max(12,Math.round(p.w*f)),h=Math.max(12,Math.round(p.h*f));
            int[] t=new int[w*h];for(int y=0;y<h;y++)for(int x=0;x<w;x++)t[y*w+x]=p.argb[Math.min(p.h-1,(int)(y/f))*p.w+Math.min(p.w-1,(int)(x/f))];
            base=StipplePhotoPalette.derive(t,w,h,8,WHITE);
        }else base="manual".equals(name)?MANUAL:"contrast".equals(name)?CONTRAST:TESS_DEFAULT;
        return Arrays.copyOf(base,count);
    }

    // ---------------------------------------------------------------- render
    static Render render(String k,Photo p,float widthMm,String detailArg,int layers,String paletteName)throws Exception{
        Render out=new Render();out.widthMm=widthMm;out.heightMm=widthMm*p.h/(float)p.w;
        final float min=.254f,bridge=.5f;
        resetPeaks();long t0=System.nanoTime();
        if(k.equals("grid")||k.equals("voronoi")){
            TessellationEngine.Options opts=new TessellationEngine.Options();
            opts.style=k.equals("grid")?TessellationEngine.GRID_MOTIF:TessellationEngine.VORONOI;
            opts.layerCount=Math.min(8,layers);
            opts.detail="app".equals(detailArg)?70:Integer.parseInt(detailArg);out.detail=opts.detail;
            opts.gapMm=Math.max(.36f,StyleCutGeometryPreflight.exportGapMm(bridge,min)+.06f);
            opts.colors=Arrays.copyOf(palette(paletteName,p,8),8);
            opts.widthMm=widthMm;opts.registration=false;opts.minimumCutMm=min;
            TessellationEngine.Result r=TessellationEngine.generate(p.argb,p.w,p.h,opts);
            out.renderMs=ms(t0);
            float s=widthMm/r.width;out.heightMm=r.height*s;
            Sheet[] sheets=new Sheet[opts.layerCount];
            for(int i=0;i<sheets.length;i++)sheets[i]=new Sheet(opts.colors[i]);
            for(TessellationEngine.Tile t:r.tiles){sheets[t.layer].loops.add(M4ArtBench.scale(t.xy,s));
                for(float[] h:t.holes)sheets[t.layer].loops.add(M4ArtBench.scale(h,s));}
            out.sheets.addAll(Arrays.asList(sheets));
            int f=0;long t1=System.nanoTime();
            for(int i=0;i<opts.layerCount;i++){if(r.counts[i]==0)continue;
                FinalCutSheetSafety.Report rep=FinalCutSheetSafety.inspect("L"+i,r.svg(i),min,StyleCutGeometryPreflight.exportGapMm(bridge,min));
                f+=rep.critical+rep.narrow+rep.unverified;}
            out.prepMs=ms(t1);out.findings=f;out.summary=r.summary();
        }else{
            int style;int variant=0;
            if(k.startsWith("tess:")){style=VinylStyleSuite.TESSELLATION_MOTIF;variant=Integer.parseInt(k.substring(5));}
            else style=Integer.parseInt(k.substring(k.indexOf(':')+1));
            VinylStyleSuite.Config c=new VinylStyleSuite.Config();
            c.style=style;c.variant=variant;
            int[] thumbSize=new int[2];
            AutoPhotoTuner.Stats stats=AutoPhotoTuner.analyze(thumb(p,96,thumbSize),thumbSize[0],thumbSize[1],null,false);
            PhotoStyleDefaults.Initial init=PhotoStyleDefaults.forNewStyle(style,stats,min,widthMm);
            c.detail="app".equals(detailArg)?init.detail:Integer.parseInt(detailArg);out.detail=c.detail;
            c.weightMm=init.weightMm;c.leadMm=init.leadMm;c.draft=false;c.widthMm=widthMm;c.minimumMm=min;
            c.paper=WHITE;c.gapMm=VinylStyleSuite.generationGapMm(bridge,min);
            c.flowStrength=VinylStyleSuite.isOrganicFlow(style)?init.weightMm:1f;
            c.colorCount=Math.max(NewStyleColorSlots.minimumSelectable(style),Math.min(NewStyleColorSlots.maximumSelectable(style),layers));
            int[] nine=Arrays.copyOf(palette(paletteName,p,8),9);nine[8]=nine[7];
            int[] colors=CamouflagePalette.defaults(style,nine);
            boolean match=CamouflagePalette.useFamilyDefault(style,false,false,false)||!"default".equals(paletteName);
            if(!"default".equals(paletteName))colors=nine;
            if(style==VinylStyleSuite.TESSELLATION_MOTIF||!NewStyleColorSlots.multi(style)||match)
                c.palette=NewStyleColorSlots.fixedPalette(style,variant,c.colorCount,colors);
            c.allowed=appMask(p,widthMm,5f);
            StyleKit.Result r=VinylStyleSuite.generate(p.argb,p.w,p.h,c);
            out.renderMs=ms(t0);out.summary=r.summary;
            long t1=System.nanoTime();
            StyleKit.Result cut=VinylStyleSuite.prepareForCutting(r,style,min,bridge);
            out.prepMs=ms(t1);
            out.findings=StyleCutGeometryPreflight.inspect(cut,min,StyleCutGeometryPreflight.exportGapMm(bridge,min),100000).size();
            out.heightMm=cut.heightMm;
            for(StyleKit.Layer l:cut.layers){Sheet sh=new Sheet(l.color);sh.loops.addAll(l.loops);out.sheets.add(sh);}
        }
        out.peakMb=peakHeapMb();
        return out;
    }
    static int[] thumb(Photo p,int max,int[] size){
        float r=Math.min(1f,max/(float)Math.max(p.w,p.h));
        int tw=Math.max(2,Math.round(p.w*r)),th=Math.max(2,Math.round(p.h*r));size[0]=tw;size[1]=th;
        int[] o=new int[tw*th];
        for(int y=0;y<th;y++)for(int x=0;x<tw;x++)o[y*tw+x]=p.argb[Math.min(p.h-1,(int)(y/r))*p.w+Math.min(p.w-1,(int)(x/r))];
        return o;
    }

    // ---------------------------------------------------------------- raster
    static BufferedImage composite(Render r,float ppmm,int surface){
        int w=Math.max(8,Math.round(r.widthMm*ppmm)),h=Math.max(8,Math.round(r.heightMm*ppmm));
        BufferedImage img=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(surface,false));g.fillRect(0,0,w,h);
        g.transform(AffineTransform.getScaleInstance(w/r.widthMm,h/r.heightMm));
        for(Sheet s:r.sheets){g.setColor(new Color(s.color,false));fill(g,s.loops);}
        g.dispose();return img;
    }
    static void fill(Graphics2D g,List<float[]> loops){
        Path2D.Float path=new Path2D.Float(Path2D.WIND_EVEN_ODD);
        for(float[] xy:loops){if(xy.length<6)continue;path.moveTo(xy[0],xy[1]);
            for(int i=2;i+1<xy.length;i+=2)path.lineTo(xy[i],xy[i+1]);path.closePath();}
        g.fill(path);
    }
    /** Every physical sheet alone, in its vinyl color on white, as one contact strip. */
    static void writeSheets(Render r,Path dir,String key)throws Exception{
        int n=r.sheets.size(),cell=260;int ch=Math.round(cell*r.heightMm/r.widthMm);
        BufferedImage img=new BufferedImage(n*(cell+6),ch+22,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=img.createGraphics();g.setColor(Color.WHITE);g.fillRect(0,0,img.getWidth(),img.getHeight());
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        for(int i=0;i<n;i++){
            Sheet s=r.sheets.get(i);Graphics2D q=(Graphics2D)g.create();
            q.translate(i*(cell+6),22);q.setColor(new Color(0xffdddddd,false));q.drawRect(0,0,cell-1,ch-1);
            q.scale(cell/r.widthMm,ch/r.heightMm);int c=s.color;
            if((((c>>16)&255)+((c>>8)&255)+(c&255))>690)c=0xffb0b0b0;
            q.setColor(new Color(c,false));fill(q,s.loops);q.dispose();
            g.setColor(Color.BLACK);g.drawString("L"+(i+1)+" "+s.loops.size(),i*(cell+6)+4,15);
        }
        g.dispose();ImageIO.write(img,"png",dir.resolve(key+"__sheets.png").toFile());
    }
    static BufferedImage flatten(Photo p,int surface){
        BufferedImage o=new BufferedImage(p.w,p.h,BufferedImage.TYPE_INT_RGB);
        for(int i=0;i<p.argb.length;i++){int c=p.argb[i],a=c>>>24;
            int r=(((c>>16)&255)*a+((surface>>16)&255)*(255-a))/255,gg=(((c>>8)&255)*a+((surface>>8)&255)*(255-a))/255,b=((c&255)*a+(surface&255)*(255-a))/255;
            o.setRGB(i%p.w,i/p.w,(r<<16)|(gg<<8)|b);}
        return o;
    }

    // ---------------------------------------------------------------- metrics
    /** [subject coverage, tone corr, SSIM, edge corr, dE OKLab, then per ROI: SSIM, edge corr, tone corr].
     *  Analysis grid 420 px wide; both images are Gaussian-blurred (sigma 1.2 px) as a fixed viewing distance. */
    static double[] metrics(Photo p,BufferedImage comp,int surface,List<float[]> rois){
        int W=420,H=Math.max(8,Math.round(W*p.h/(float)p.w));
        BufferedImage src=scaleTo(flatten(p,surface),W,H),art=scaleTo(comp,W,H);
        boolean[] subject=new boolean[W*H];
        for(int y=0;y<H;y++)for(int x=0;x<W;x++){int sx=Math.min(p.w-1,(int)((x+.5f)*p.w/W)),sy=Math.min(p.h-1,(int)((y+.5f)*p.h/H));
            subject[y*W+x]=(p.argb[sy*p.w+sx]>>>24)>=128;}
        float[][] a=M4ArtBench.oklab(src),b=M4ArtBench.oklab(art);
        float[] la=M4ArtBench.blur(a[0],W,H,1.2f),lb=M4ArtBench.blur(b[0],W,H,1.2f);
        float[] ga=M4ArtBench.gradient(la,W,H),gb=M4ArtBench.gradient(lb,W,H);
        int cov=0,n=0;int[] artPx=art.getRGB(0,0,W,H,null,0,W);
        double de=0;
        for(int i=0;i<W*H;i++)if(subject[i]){n++;if((artPx[i]&0xffffff)!=(surface&0xffffff))cov++;
            double d0=a[0][i]-b[0][i],d1=a[1][i]-b[1][i],d2=a[2][i]-b[2][i];de+=Math.sqrt(d0*d0+d1*d1+d2*d2);}
        double[] full=region(la,lb,ga,gb,W,H,subject,0,0,W,H);
        double[] out=new double[5+rois.size()*3];
        out[0]=n==0?0:cov/(double)n;out[1]=full[2];out[2]=full[0];out[3]=full[1];out[4]=n==0?0:de/n;
        for(int r=0;r<rois.size();r++){float[] q=rois.get(r);
            double[] m=region(la,lb,ga,gb,W,H,subject,Math.round(q[0]*W),Math.round(q[1]*H),Math.round(q[2]*W),Math.round(q[3]*H));
            out[5+3*r]=m[0];out[6+3*r]=m[1];out[7+3*r]=m[2];}
        return out;
    }
    /** [local SSIM (7x7 windows), gradient correlation, tone correlation] inside the box and subject. */
    static double[] region(float[] a,float[] b,float[] ga,float[] gb,int W,int H,boolean[] subject,int x0,int y0,int x1,int y1){
        double ssim=0;int windows=0;final double c1=.0001,c2=.0009;
        for(int y=y0;y+7<=y1;y+=3)for(int x=x0;x+7<=x1;x+=3){
            double ma=0,mb=0;int k=0,inside=0;
            for(int yy=y;yy<y+7;yy++)for(int xx=x;xx<x+7;xx++){int i=yy*W+xx;if(subject[i])inside++;ma+=a[i];mb+=b[i];k++;}
            if(inside<k*.8)continue;ma/=k;mb/=k;double va=0,vb=0,cv=0;
            for(int yy=y;yy<y+7;yy++)for(int xx=x;xx<x+7;xx++){int i=yy*W+xx;va+=(a[i]-ma)*(a[i]-ma);vb+=(b[i]-mb)*(b[i]-mb);cv+=(a[i]-ma)*(b[i]-mb);}
            va/=k-1;vb/=k-1;cv/=k-1;
            ssim+=((2*ma*mb+c1)*(2*cv+c2))/((ma*ma+mb*mb+c1)*(va+vb+c2));windows++;
        }
        return new double[]{windows==0?0:ssim/windows,corr(ga,gb,W,subject,x0,y0,x1,y1),corr(a,b,W,subject,x0,y0,x1,y1)};
    }
    static double corr(float[] a,float[] b,int W,boolean[] subject,int x0,int y0,int x1,int y1){
        double sa=0,sb=0,saa=0,sbb=0,sab=0;int n=0;
        for(int y=y0;y<y1;y++)for(int x=x0;x<x1;x++){int i=y*W+x;if(!subject[i])continue;
            sa+=a[i];sb+=b[i];saa+=a[i]*a[i];sbb+=b[i]*b[i];sab+=a[i]*b[i];n++;}
        if(n<2)return 0;double va=saa-sa*sa/n,vb=sbb-sb*sb/n;
        return va<=1e-12||vb<=1e-12?0:(sab-sa*sb/n)/Math.sqrt(va*vb);
    }
    static BufferedImage scaleTo(BufferedImage in,int w,int h){
        BufferedImage o=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);Graphics2D g=o.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING,RenderingHints.VALUE_RENDER_QUALITY);
        // Area-average first so a large composite is not aliased by a one-step bilinear reduction.
        java.awt.Image smooth=in.getScaledInstance(w,h,java.awt.Image.SCALE_AREA_AVERAGING);
        g.drawImage(smooth,0,0,null);g.dispose();return o;
    }
    static void resetPeaks(){System.gc();for(MemoryPoolMXBean m:ManagementFactory.getMemoryPoolMXBeans())if(m.getType()==MemoryType.HEAP)m.resetPeakUsage();}
    static long peakHeapMb(){long s=0;for(MemoryPoolMXBean m:ManagementFactory.getMemoryPoolMXBeans())if(m.getType()==MemoryType.HEAP)s+=m.getPeakUsage().getUsed();return s>>20;}
    static long ms(long t){return (System.nanoTime()-t)/1_000_000L;}
}
