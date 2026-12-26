package com.halftonestudio;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.*;
import java.io.*;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * Regenerates every picker thumbnail from the real style engines: one CC0 photo (tests/m4/photos/chelsea.png),
 * vivid vinyl colours, black background. Run: bash tests/run-style-thumbnails.sh [key ...]
 *
 * The photo is reduced to light and dark, then coloured with a vivid theme, so the engines see (and pick) strong
 * colours. One-colour styles get the negative photo: their vinyl is the light part of a picture on black.
 */
public final class StyleThumbnailGen {
    static final int W=320,H=180,SW=640,SH=360;
    /** Fur ramp dark to light, then dark and light eye colour. */
    static final int[][] THEMES={
        {0xff000000,0xff4a0fa8,0xffe0187f,0xffff6a13,0xffffc21a,0xfffff3b0, 0xff00a37a,0xff2dffc0}, // sunset
        {0xff000000,0xff0a3bc4,0xff009bff,0xff00dfd8,0xff8dffb0,0xfff4ffe0, 0xffff2f92,0xffffd21f}, // lagoon
        {0xff000000,0xff7a00c8,0xffff1fa8,0xffff6f9f,0xff5fe0ff,0xfff0fbff, 0xff13c24a,0xffd8ff2a}, // neon
        {0xff000000,0xff00703c,0xff17c93f,0xffa6ee1f,0xffffe92b,0xfffffbd0, 0xffe0187f,0xffff8f1f}, // citrus
        {0xff000000,0xffb0101c,0xffff3b1f,0xffff9500,0xffffdd22,0xfffff8d8, 0xff0a7bff,0xff3fe6ff}, // fire
        {0xff000000,0xff2b2bd6,0xff8a35ff,0xffff45c8,0xffffa03a,0xffffeb8a, 0xff00b38f,0xff5cffd0}, // candy
    };
    static float[] light;static boolean[] cat,eye;

    // ------------------------------------------------------------------ photo
    static void photo(File f)throws Exception{
        BufferedImage s=ImageIO.read(f),b=new BufferedImage(SW,SH,1);Graphics2D g=b.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.translate(px(0),py(0));g.scale(K,K);g.drawImage(s,0,0,null);g.drawImage(s,0,0,451,-100,0,0,451,100,null);
        int n=SW*SH;light=new float[n];cat=new boolean[n];eye=new boolean[n];
        for(int i=0;i<n;i++){int c=b.getRGB(i%SW,i/SW);light[i]=(.3f*(c>>16&255)+.59f*(c>>8&255)+.11f*(c&255))/255f;}
        // Outline of the head and the two irises, in photo pixels (stands in for a Snip).
        Area head=shape(36,60,30,100,25,140,32,178,52,212,88,244,140,270,196,286,246,291,290,279,318,248,334,208,350,168,363,130,367,96,364,66,330,0,290,-14,210,-22,140,-14,90,0);
        // The photo ends at the forehead: the ears are completed above it.
        Area left=ear(36,74,42,-66,142,-8),right=ear(272,-10,392,-66,366,84);head.add(left);head.add(right);
        Area inner=ear(52,44,54,-34,106,-4);inner.add(ear(306,-4,376,-36,360,52));
        Area rim=new Area(left);rim.add(right);rim.intersect(new Area(new Rectangle2D.Double(0,0,SW,py(26))));
        Area e=new Area(new Ellipse2D.Double(px(172-36),py(115-31),72*K,62*K));e.add(new Area(new Ellipse2D.Double(px(319-24),py(136-28),46*K,55*K)));
        for(int i=0;i<n;i++){double x=i%SW+.5,y=i/SW+.5;cat[i]=head.contains(x,y);eye[i]=e.contains(x,y);}
        float[] wide=blur(light,40),near=blur(light,1.2f);
        for(int i=0;i<n;i++)light[i]=near[i]+.9f*(near[i]-wide[i])*(eye[i]?.6f:1);
        // Equal share of every tone inside the subject.
        float[] v=new float[n];int k=0;for(int i=0;i<n;i++)if(cat[i])v[k++]=light[i];v=Arrays.copyOf(v,k);Arrays.sort(v);
        for(int i=0;i<n;i++){int p=Arrays.binarySearch(v,light[i]);if(p<0)p=-p-1;light[i]=Math.min(1,p/(float)k);}
        for(int i=0;i<n;i++){double x=i%SW+.5,y=i/SW+.5;if(inner.contains(x,y))light[i]=.84f;else if(rim.contains(x,y)&&y<py(8))light[i]=Math.min(light[i],.34f);}
    }
    static final double K=SH/368.,X0=-131,Y0=-71;
    static double px(double x){return (x-X0)*K;}static double py(double y){return (y-Y0)*K;}
    /** Pointed ear: slightly curved sides, sharp tip. */
    static Area ear(double ax,double ay,double tx,double ty,double bx,double by){Path2D q=new Path2D.Double();double mx=(ax+bx)/2,my=(ay+by)/2;q.moveTo(px(ax),py(ay));
        q.quadTo(px((ax+tx)/2+((ax+tx)/2-mx)*.18),py((ay+ty)/2+((ay+ty)/2-my)*.18),px(tx),py(ty));q.quadTo(px((bx+tx)/2+((bx+tx)/2-mx)*.18),py((by+ty)/2+((by+ty)/2-my)*.18),px(bx),py(by));q.lineTo(px(2*mx-tx),py(Math.min(150,2*my-ty)));q.closePath();return new Area(q);}
    /** Smooth closed outline through the points. */
    static Area shape(double... p){Path2D q=new Path2D.Double();int n=p.length/2;for(int i=0;i<n;i++){double[] a=new double[8];for(int j=0;j<4;j++){int k=(i+j-1+n)%n;a[2*j]=px(p[2*k]);a[2*j+1]=py(p[2*k+1]);}
        if(i==0)q.moveTo(a[2],a[3]);q.curveTo(a[2]+(a[4]-a[0])/6,a[3]+(a[5]-a[1])/6,a[4]-(a[6]-a[2])/6,a[5]-(a[7]-a[3])/6,a[4],a[5]);}q.closePath();return new Area(q);}
    static float[] blur(float[] a,float s){int r=Math.max(1,Math.round(s));float[] c=a.clone(),t=new float[a.length];
        for(int k=0;k<3;k++){for(int y=0;y<SH;y++)for(int x=0;x<SW;x++){float v=0;int m=0;for(int d=-r;d<=r;d+=Math.max(1,r/6)){v+=c[y*SW+Math.max(0,Math.min(SW-1,x+d))];m++;}t[y*SW+x]=v/m;}
            for(int y=0;y<SH;y++)for(int x=0;x<SW;x++){float v=0;int m=0;for(int d=-r;d<=r;d+=Math.max(1,r/6)){v+=t[Math.max(0,Math.min(SH-1,y+d))*SW+x];m++;}c[y*SW+x]=v/m;}}
        return c;}
    static int mix(int a,int b,float t){int o=0xff000000;for(int s=16;s>=0;s-=8)o|=Math.round((a>>s&255)*(1-t)+(b>>s&255)*t)<<s;return o;}
    static int[] themed(int[] th,boolean outside){
        int[] p=new int[SW*SH];for(int i=0;i<p.length;i++){float v=light[i];
            if(!cat[i]&&!outside){p[i]=0xff000000;continue;}
            if(eye[i])p[i]=v<.30f?mix(0xff000000,th[6],v/.30f*.6f):v<.55f?mix(th[6],th[7],(v-.3f)/.25f):mix(th[7],0xffffffff,(v-.55f)*.9f);
            else{float z=Math.min(4.999f,v*5);p[i]=mix(th[(int)z],th[(int)z+1],z-(int)z);}}
        return p;}
    /** Grey picture; negative = light areas ask for vinyl. Outside the subject it asks for none. */
    static int[] grey(boolean negative,float gamma){int[] p=new int[SW*SH];for(int i=0;i<p.length;i++){float v=(float)Math.pow(light[i],gamma);int g=cat[i]?Math.round(255*(negative?1-v:v)):negative?255:0;p[i]=0xff000000|g*0x10101;}return p;}

    // ------------------------------------------------------------------ drawing
    static final class Art{double mm,hmm;final List<Object[]> layers=new ArrayList<>();
        void add(int color,List<float[]> loops,List<double[]> circles,List<float[]> lines,double stroke,double pad){
            Path2D q=new Path2D.Double(Path2D.WIND_EVEN_ODD);
            for(float[] v:loops){if(v.length<6)continue;q.moveTo(v[0]-pad,v[1]-pad);for(int i=2;i<v.length;i+=2)q.lineTo(v[i]-pad,v[i+1]-pad);q.closePath();}
            if(circles!=null)for(double[] c:circles)q.append(new Ellipse2D.Double(c[0]-c[2]-pad,c[1]-c[2]-pad,2*c[2],2*c[2]),false);
            Shape s=q;if(lines!=null&&!lines.isEmpty()){Path2D l=new Path2D.Double();for(float[] v:lines){l.moveTo(v[0]-pad,v[1]-pad);for(int i=2;i<v.length;i+=2)l.lineTo(v[i]-pad,v[i+1]-pad);}
                Path2D all=new Path2D.Double(Path2D.WIND_NON_ZERO);all.append(new BasicStroke((float)stroke,1,1).createStrokedShape(l),false);all.append(q,false);s=all;}
            layers.add(new Object[]{color,s});}
        void svg(int color,String svg)throws IOException{SvgDxfR13Exporter.SafetyGeometry g=SvgDxfR13Exporter.safetyGeometry(svg);// The reader uses the DXF convention: y grows upwards.
            List<float[]> loops=new ArrayList<>();for(float[] v:g.closedLoops){float[] c=v.clone();for(int i=1;i<c.length;i+=2)c[i]=(float)g.heightMm-c[i];loops.add(c);}
            List<double[]> circles=new ArrayList<>();for(double[] c:g.circles)circles.add(new double[]{c[0],g.heightMm-c[1],c[2]});
            add(color,loops,circles,null,0,0);}
        BufferedImage draw(int bg){
            BufferedImage big=new BufferedImage(W*3,H*3,1);Graphics2D g=big.createGraphics();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(bg));g.fillRect(0,0,W*3,H*3);g.scale(W*3/mm,W*3/mm);
            for(Object[] l:layers){g.setColor(new Color((Integer)l[0]));g.fill((Shape)l[1]);}
            BufferedImage o=new BufferedImage(W,H,1);for(int y=0;y<H;y++)for(int x=0;x<W;x++){int r=0,gg=0,b=0;for(int j=0;j<9;j++){int c=big.getRGB(x*3+j%3,y*3+j/3);r+=c>>16&255;gg+=c>>8&255;b+=c&255;}r/=9;gg/=9;b/=9;o.setRGB(x,y,Math.max(r,Math.max(gg,b))<6?0:r<<16|gg<<8|b);}
            return o;}
    }
    static Art art(double mm){Art a=new Art();a.mm=mm;a.hmm=mm*SH/SW;return a;}

    // ------------------------------------------------------------------ styles
    static final Map<String,Callable> ALL=new LinkedHashMap<>();
    interface Callable{BufferedImage run()throws Exception;}
    interface Tune{void on(VinylStyleSuite.Config c);}
    static int next;
    /** Several colours: the vivid photo itself; {@code recolor} null keeps the engine's own photo colours. */
    static void suite(String key,int style,int theme,float mm,int detail,int count,int[] recolor,Tune t){
        ALL.put(key,()->{VinylStyleSuite.Config c=new VinylStyleSuite.Config();c.style=style;c.widthMm=mm;c.detail=detail;c.colorCount=count;c.minimumMm=.3f;c.gapMm=.4f;c.allowed=cat.clone();c.paper=0xff000000;c.leadColor=0xff000000;if(t!=null)t.on(c);
            return paint(VinylStyleSuite.generate(themed(THEMES[theme],false),SW,SH,c),recolor,mm);});}
    static BufferedImage paint(StyleKit.Result r,int[] recolor,double mm){Art a=art(mm);int i=0;
        for(StyleKit.Layer l:r.layers){int v=recolor==null?0:recolor[Math.min(i,recolor.length-1)];a.add(v==0?l.color:v,l.loops,null,l.lines,l.strokeMm,0);i++;}return a.draw(0);}
    /** The 592 looks draw much of their pattern around the subject: a smaller head on a plain light ground, in a round-cornered panel. */
    static void panel(String key,int style,float mm,int detail){
        ALL.put(key,()->{final double k=.76,cx=SW/2.,cy=SH*.545;int[] p=themed(THEMES[1],false),q=new int[p.length];boolean[] in=new boolean[p.length];
            double hw=SH*.60,hh=SH*.485,R=SH*.07;
            for(int y=0;y<SH;y++)for(int x=0;x<SW;x++){int i=y*SW+x;double a=Math.max(0,Math.abs(x+.5-cx)-hw+R),b=Math.max(0,Math.abs(y+.5-SH/2.)-hh+R);in[i]=a*a+b*b<R*R;
                int X=(int)Math.round(cx+(x-cx)/k),Y=(int)Math.round(SH/2.+(y-cy)/k),j=Y*SW+X;boolean on=X>=0&&Y>=0&&X<SW&&Y<SH&&cat[j];
                q[i]=on?p[j]:mix(0xff9fe6dc,0xffe8f7e4,(float)y/SH);}
            VinylStyleSuite.Config c=new VinylStyleSuite.Config();c.style=style;c.widthMm=mm;c.detail=detail;c.colorCount=8;c.minimumMm=.3f;c.gapMm=.4f;c.allowed=in;c.paper=0xff000000;
            return paint(VinylStyleSuite.generate(q,SW,SH,c),null,mm);});}
    /** One colour: light parts of the picture are vinyl. */
    static void ink(String key,int style,int color,float mm,int detail,float gamma,Tune t){
        ALL.put(key,()->{VinylStyleSuite.Config c=new VinylStyleSuite.Config();c.style=style;c.widthMm=mm;c.detail=detail;c.colorCount=2;c.minimumMm=.3f;c.gapMm=.4f;c.allowed=cat.clone();if(t!=null)t.on(c);
            return paint(VinylStyleSuite.generate(grey(true,gamma),SW,SH,c),new int[]{color},mm);});}
    static int[] ramp(int theme,int n){int[] th=THEMES[theme],o=new int[n];for(int i=0;i<n;i++){float z=1+4f*i/(n-1);int k=Math.min(4,(int)z);o[i]=mix(th[k],th[k+1],z-k);}return o;}
    /** Dark-to-light ramp plus the eye colours, as eight swatches. */
    static int[] eight(int theme){int[] r=ramp(theme,5);return new int[]{0xff000000,r[0],r[1],r[2],r[3],r[4],THEMES[theme][6],THEMES[theme][7]};}
    static void cells(String key,int theme,double mm,int kind,int cols,int over){
        ALL.put(key,()->{LayeredCellPortraitEngine.Options o=new LayeredCellPortraitEngine.Options();o.columns=cols;o.colors=eight(theme);o.layerCount=8;o.widthMm=(float)mm;o.registration=false;o.outerSpacingMm=0;o.minimumCutMm=.3f;o.minFeatureMm=.5f;
            o.allowedPixels=cat.clone();o.overprintKind=over;int[] p=themed(THEMES[theme],false);
            LayeredCellPortraitEngine.Result r=kind==3?FishScaleMosaicEngine.generate(p,SW,SH,o):kind==2?BottleCapMosaicEngine.generate(p,SW,SH,o):kind==1?OffsetCellPortraitEngine.generate(p,SW,SH,o):LayeredCellPortraitEngine.generate(p,SW,SH,o);
            Art a=art(mm);for(int i=0;i<8;i++)if(r.pieceCounts[i]>0)a.svg(r.options.colors[i],r.svg(i));return a.draw(0);});}
    static void mosaic(String key,int theme,double mm,int style,int detail){
        ALL.put(key,()->{TessellationEngine.Options o=new TessellationEngine.Options();o.style=style;o.layerCount=8;o.detail=detail;o.gapMm=.45f;o.colors=eight(theme);o.widthMm=(float)mm;o.registration=false;o.outerSpacingMm=0;o.minimumCutMm=.3f;o.allowedPixels=cat.clone();
            int w=SW,h=SH;int[] p=themed(THEMES[theme],false);
            if(style==TessellationEngine.STIPPLE){o.stippleOptions=new MultiColorStippleEngine.Options();o.stippleOptions.draft=false;o.stippleOptions.mask=cat.clone();o.stippleOptions.paper=0xff000000;o.stippleOptions.detail=detail;}
            TessellationEngine.Result r=TessellationEngine.generate(p,w,h,o);
            Art a=art(mm);for(int i=0;i<8;i++)if(r.counts[i]>0)a.svg(o.colors[i],r.svg(i));return a.draw(0);});}
    /** Halftone and line screens: cyan, magenta and yellow plates, with white in place of black ink on a black ground. */
    static void screen(String key,int pattern,double mm,float spacing,int[] plates,float[] angles){
        ALL.put(key,()->{VinylEngine.Settings s=VinylEngine.Settings.defaults();s.pattern=pattern;s.widthMm=(float)mm;s.marginMm=0;s.outerSpacingMm=0;s.minimumMm=.3f;s.registration=false;s.masterSpacingMm=spacing;s.portraitBackgroundGuard=0;
            s.waveAmplitude=.23f;s.hatchThreshold=.45f;s.waveCyclesPerInch=2.2f;
            if(angles!=null)s.anglePreset=VinylEngine.ANGLES_CUSTOM;
            for(VinylEngine.Layer l:s.layers){l.spacing=spacing;if(angles!=null)l.angle=angles[l.cmykChannel];l.enabled=plates[l.cmykChannel]!=0;}
            int[] p=themed(THEMES[0],false);for(int i=0;i<p.length;i++)p[i]=cat[i]?p[i]^0xffffff:0xffffffff;
            VinylEngine.Result r=VinylEngine.generate(p,SW,SH,s);Art a=art(mm);
            for(int i=0;i<r.shapes.size();i++){List<float[]> loops=new ArrayList<>();List<double[]> circles=new ArrayList<>();
                for(VinylEngine.Shape q:r.shapes.get(i))if(q.circle)circles.add(new double[]{q.x,q.y,q.r});else if(q.contours!=null)loops.addAll(Arrays.asList(q.contours));else loops.add(q.xy);
                a.add(plates[r.settings.layers.get(i).cmykChannel],loops,circles,null,0,0);}
            return a.draw(0);});}
    static final int CYAN=0xff00c8ff,MAGENTA=0xffff1f9b,YELLOW=0xffffe21a,WHITE=0xffffffff,LIME=0xff9dff2a,ORANGE=0xffff8a1a,MINT=0xff2dffc0,VIOLET=0xffa45cff,RED=0xffff3b3b,GOLD=0xffffc21a;
    static final int[] CMYW={CYAN,MAGENTA,YELLOW,WHITE};

    static int[] reverse(int[] a){int[] b=new int[a.length];for(int i=0;i<a.length;i++)b[i]=a[a.length-1-i];return b;}
    static int[] dark(int theme,int n){int[] r=ramp(theme,n-1),o=new int[n];o[0]=0xff000000;System.arraycopy(r,0,o,1,n-1);return o;}
    static void define(){
        final Tune none=null;final int[] BASE={0xff000000,0};
        ALL.put("multilayer.tonal",()->{MultilayerStencilEngine.Options o=new MultilayerStencilEngine.Options();o.layerCount=6;o.sourceColorMode=true;o.widthMm=130;o.registration=false;o.outerSpacingMm=0;o.autoWhiteBackground=false;o.conditionForCut=true;o.minimumCutMm=.3f;o.detail=.4f;
            MultilayerStencilEngine.Result r=MultilayerStencilEngine.generate(themed(THEMES[0],false),SW,SH,o);Art a=art(130);for(int i=0;i<r.layers.size();i++)a.svg(r.layers.get(i).color,r.svg(i));return a.draw(0);});
        mosaic("multilayer.voronoi",1,110,TessellationEngine.VORONOI,45);
        mosaic("multilayer.grid",2,110,TessellationEngine.GRID_MOTIF,45);
        cells("multilayer.layered_cells",5,110,0,20,0);
        cells("multilayer.offset_cells",4,110,1,18,0);
        cells("multilayer.bottle_caps",3,110,2,18,0);
        cells("multilayer.fish_scales",1,110,3,18,0);
        mosaic("multilayer.weighted_stipple",2,110,TessellationEngine.STIPPLE,60);
        suite("multilayer.low_poly",VinylStyleSuite.LOW_POLY,4,120,45,8,null,c->c.palette=eight(4));
        suite("multilayer.stained_glass",VinylStyleSuite.GLASS,1,170,80,8,null,c->c.palette=null);
        suite("multilayer.topographic",VinylStyleSuite.TOPOGRAPHIC,3,130,50,6,null,c->c.palette=reverse(ramp(3,6)));
        suite("multilayer.tessellation",VinylStyleSuite.TESSELLATION_MOTIF,0,100,45,8,null,c->{c.variant=4;c.palette=eight(0);});
        int[] px={VinylStyleSuite.PRISMATIC_DIAGONAL,VinylStyleSuite.PRISMATIC_CONTOUR_FLOW,VinylStyleSuite.PRISMATIC_TWILL,VinylStyleSuite.PRISMATIC_SILK,VinylStyleSuite.PRISMATIC_BRAIDED_FLOW,VinylStyleSuite.PRISMATIC_CHEVRON};
        String[] pn={"diagonal","contour_flow","twill","silk","braided_flow","chevron"};for(int i=0;i<6;i++)suite("multilayer.prismatic_"+pn[i],px[i],(i+5)%6,115,50,7,null,null);
        suite("multilayer.confetti_mixed",VinylStyleSuite.CONFETTI,2,125,60,8,BASE,none);
        suite("multilayer.confetti_round",VinylStyleSuite.CONFETTI_ROUND,0,125,60,8,BASE,none);
        suite("multilayer.confetti_square",VinylStyleSuite.CONFETTI_SQUARE,1,125,60,8,BASE,none);
        suite("multilayer.confetti_paper",VinylStyleSuite.CONFETTI_PAPER,4,125,60,8,BASE,none);
        suite("multilayer.confetti_streamer",VinylStyleSuite.CONFETTI_STREAMER,5,125,60,8,BASE,none);
        suite("multilayer.confetti_fallen",VinylStyleSuite.CONFETTI_FALLEN,3,125,60,8,BASE,none);
        suite("multilayer.chainmail_linked",VinylStyleSuite.CHAINMAIL,1,115,60,8,BASE,null);
        suite("multilayer.camouflage",VinylStyleSuite.CAMOUFLAGE,3,120,45,6,null,c->c.palette=new int[]{0xff06120a,0xff0f5a26,0xff1fa03a,0xff8a5a1c,0xffa8d62e,0xfff0e38a});
        suite("multilayer.camo_desert",VinylStyleSuite.CAMO_DESERT,4,120,45,6,null,c->c.palette=new int[]{0xff1a0c04,0xff8a3d0c,0xffd9741a,0xffc79a4a,0xffffc163,0xffffedb8});
        suite("multilayer.camo_urban",VinylStyleSuite.CAMO_URBAN,1,120,45,6,null,c->c.palette=new int[]{0xff05080f,0xff243a66,0xff4a78b8,0xff7fa8c9,0xff9fdcff,0xffffffff});
        suite("multilayer.camo_digital",VinylStyleSuite.CAMO_DIGITAL,2,100,40,6,null,c->c.palette=new int[]{0xff03100c,0xff046b4e,0xff00b87a,0xff2f7bff,0xff7dffb0,0xfff2ffd8});
        suite("multilayer.fishnet",VinylStyleSuite.FISHNET,1,100,60,8,BASE,none);
        suite("multilayer.crochet",VinylStyleSuite.CROCHET,2,110,70,8,BASE,none);
        suite("multilayer.quilling_ribbons",VinylStyleSuite.QUILLING_RIBBONS,5,85,45,7,null,c->c.palette=dark(5,7));
        suite("multilayer.marbled_ink",VinylStyleSuite.MARBLED_INK,1,85,45,7,null,c->c.palette=dark(1,7));
        suite("multilayer.quilled_marbling",VinylStyleSuite.QUILLED_MARBLING,0,85,45,7,null,c->c.palette=dark(0,7));
        suite("multilayer.poster_stencil",VinylStyleSuite.POSTER_STENCIL,4,130,55,7,null,null);
        String[] on={"orbits","lozenge","diamonds","mixed"};for(int i=0;i<4;i++)cells("multilayer.overprint_"+on[i],new int[]{0,1,5,2}[i],110,0,18,i+1);
        String[] sh={"round","square","ellipse","diamond","hexagon","star","cross","triangle","octagon","rounded_square","teardrop","heart","capsule","dash","ascii"};
        int[] si={VinylEngine.ROUND,VinylEngine.SQUARE,VinylEngine.ELLIPSE,VinylEngine.DIAMOND,VinylEngine.HEX,VinylEngine.STAR,VinylEngine.CROSS,VinylEngine.TRIANGLE,VinylEngine.OCTAGON,VinylEngine.ROUNDED_SQUARE,VinylEngine.TEARDROP,VinylEngine.HEART,VinylEngine.CAPSULE,VinylEngine.DASH,VinylEngine.ASCII};
        for(int i=0;i<15;i++)screen("shape."+sh[i],si[i],i==14?92:100,i==14?6f:4.1f,CMYW,new float[4]);
        int[][] lp={{CYAN,MAGENTA,0,0},{0,MAGENTA,YELLOW,0},{CYAN,0,YELLOW,0},{CYAN,MAGENTA,0,0},{0,MAGENTA,YELLOW,0},{CYAN,MAGENTA,0,0},{CYAN,MAGENTA,0,0},{0,MAGENTA,YELLOW,0}};
        String[] ln={"variable_width","straight","contour","wavy","engraving_hatches","crosshatch","zigzag","broken"};
        int[] li={VinylEngine.LINE,VinylEngine.STRAIGHT,VinylEngine.CONTOUR,VinylEngine.WAVE,VinylEngine.HATCH,VinylEngine.CROSSHATCH,VinylEngine.ZIGZAG,VinylEngine.BROKEN};
        for(int i=0;i<8;i++)screen("line."+ln[i],li[i],100,3.4f,lp[i],null);
        ALL.put("single.spiral",()->{SpiralPortraitRibbon.Options o=new SpiralPortraitRibbon.Options();o.widthMm=Float.parseFloat(System.getProperty("sw","120"));o.detail=Integer.getInteger("sd",20);o.minCutMm=.3f;o.minGapMm=.4f;SpiralPortraitRibbon.Result r=SpiralPortraitRibbon.generate(grey(true,1),SW,SH,o);
            Art a=art(o.widthMm);a.svg(MINT,r.svg());return a.draw(0);});
        ink("art.tsp",VinylStyleSuite.TSP,LIME,100,55,1.4f,null);
        ink("art.linocut",VinylStyleSuite.LINOCUT,ORANGE,110,55,1,null);
        ink("art.truchet",VinylStyleSuite.TRUCHET,CYAN,110,90,1,null);
        ink("art.banknote",VinylStyleSuite.BANKNOTE,0xff3dff7a,65,55,1,null);
        ink("art.fingerprint",VinylStyleSuite.FINGERPRINT,MAGENTA,90,55,1,null);
        ink("art.woodgrain",VinylStyleSuite.WOODGRAIN,GOLD,90,55,1,null);
        ink("art.woven_ribbon",VinylStyleSuite.WOVEN_RIBBON,VIOLET,90,55,1,null);
        suite("art.marquetry",VinylStyleSuite.MARQUETRY,4,120,50,8,null,null);
        suite("art.reduction_woodcut",VinylStyleSuite.REDUCTION_WOODCUT,0,120,50,6,null,null);
        suite("art.torn_collage",VinylStyleSuite.TORN_COLLAGE,5,120,50,8,null,null);
        String[] mz={"portrait","organic","hidden","geometric","contour","voronoi","vortex"};int[] mc={CYAN,LIME,VIOLET,ORANGE,MAGENTA,MINT,YELLOW};
        for(int i=0;i<7;i++)ink("maze."+mz[i],VinylStyleSuite.PORTRAIT_MAZE+i,mc[i],115,100,1,c->{c.weightMm=.8f;c.mazeContrast=90;});
        ALL.put("maze.multilayer",()->{VinylStyleSuite.Config c=new VinylStyleSuite.Config();c.style=VinylStyleSuite.MULTILAYER_MAZE;c.widthMm=115;c.detail=100;c.colorCount=2;c.minimumMm=.3f;c.gapMm=.4f;c.weightMm=.8f;c.mazeContrast=90;c.allowed=cat.clone();
            return paint(VinylStyleSuite.generate(grey(true,1),SW,SH,c),new int[]{0xff5a12d8,YELLOW},115);});
        String[] sg={"comic_ink","pop_art","brush","knife","swirl","meadow","blossom"};int[] st={0,1,5,4,1,3,2},sc={6,7,8,8,8,8,8};
        for(int i=0;i<7;i++)suite("signature."+sg[i],VinylStyleSuite.SIGNATURE_STYLES[i],st[i],i<5?150:165,i<5?50:70,sc[i],i<5?null:BASE,none);
        String[] lk={"wash","splash","plumage","peacock","stripes","echo","sunburst","drip","stencil","papel"};int[] lm={170,170,140,190,130,170,140,260,180,170},ld={60,60,50,65,60,70,60,70,60,60};
        for(int i=0;i<10;i++){final int id=VinylStyleSuite.WASH_BLOOM+i;suite("signature."+lk[i],id,1,lm[i],ld[i],SignatureStylesEngine.preferredSheets(VinylStyleSuite.signatureKind(id)),null,none);}
        for(int id=VinylStyleSuite.DRAGON_SCALE;id<=VinylStyleSuite.PIXEL_ARCADE;id++)panel("signature."+VinylStyleSuite.NAMES[id].toLowerCase(Locale.ROOT).replace(' ','_'),id,190,60);
        for(int v=0;v<TessellationMotifEngine.PATTERN_SLOT_COUNT;v++){if(!TessellationMotifEngine.selectablePattern(v))continue;final int id=v,th=v%6;final float mm=v==1||v==11||v==12||v==14||v==15?80:100;
            suite("tess.variant."+(v<10?"0":"")+v,VinylStyleSuite.TESSELLATION_MOTIF,th,mm,45,8,null,c->{c.variant=id;c.palette=eight(th);});}
    }

    // ------------------------------------------------------------------ files
    /** Indexed PNG: these are flat vinyl colours and their edges, so 128 entries lose nothing visible. */
    static BufferedImage indexed(BufferedImage in,int max){
        Map<Integer,Integer> hist=new HashMap<>();for(int c:in.getRGB(0,0,W,H,null,0,W))hist.merge(c&0xffffff,1,Integer::sum);
        List<List<int[]>> boxes=new ArrayList<>();List<int[]> all=new ArrayList<>();for(Map.Entry<Integer,Integer> e:hist.entrySet())all.add(new int[]{e.getKey()>>16,e.getKey()>>8&255,e.getKey()&255,e.getValue()});
        all.sort((a,b)->a[0]!=b[0]?a[0]-b[0]:a[1]!=b[1]?a[1]-b[1]:a[2]-b[2]);boxes.add(all);
        while(boxes.size()<max){int at=-1,ch=0;double best=0;for(int i=0;i<boxes.size();i++)for(int c=0;c<3;c++){double s=0,q=0,m=0;for(int[] p:boxes.get(i)){s+=p[c]*(double)p[3];q+=p[c]*(double)p[c]*p[3];m+=p[3];}double v=q-s*s/m;if(v>best){best=v;at=i;ch=c;}}
            if(at<0||best<1)break;List<int[]> b=boxes.remove(at);final int c=ch;b.sort((x,y)->x[c]!=y[c]?x[c]-y[c]:x[(c+1)%3]!=y[(c+1)%3]?x[(c+1)%3]-y[(c+1)%3]:x[(c+2)%3]-y[(c+2)%3]);
            double s=0,m=0;for(int[] p:b){s+=p[c]*(double)p[3];m+=p[3];}double mean=s/m;int k=1;while(k<b.size()-1&&b.get(k)[c]<=mean)k++;boxes.add(new ArrayList<>(b.subList(0,k)));boxes.add(new ArrayList<>(b.subList(k,b.size())));}
        int n=boxes.size();byte[] r=new byte[n],g=new byte[n],b=new byte[n];Map<Integer,Integer> to=new HashMap<>();
        for(int i=0;i<n;i++){double[] s=new double[4];for(int[] p:boxes.get(i)){for(int c=0;c<3;c++)s[c]+=p[c]*(double)p[3];s[3]+=p[3];to.put(p[0]<<16|p[1]<<8|p[2],i);}r[i]=(byte)Math.round(s[0]/s[3]);g[i]=(byte)Math.round(s[1]/s[3]);b[i]=(byte)Math.round(s[2]/s[3]);}
        BufferedImage o=new BufferedImage(W,H,BufferedImage.TYPE_BYTE_INDEXED,new IndexColorModel(8,n,r,g,b));WritableRaster w=o.getRaster();
        for(int y=0;y<H;y++)for(int x=0;x<W;x++)w.setSample(x,y,0,to.get(in.getRGB(x,y)&0xffffff));return o;}
    static void png(BufferedImage o,File f)throws IOException{
        javax.imageio.ImageWriter w=ImageIO.getImageWritersByFormatName("png").next();javax.imageio.ImageWriteParam p=w.getDefaultWriteParam();p.setCompressionMode(javax.imageio.ImageWriteParam.MODE_EXPLICIT);p.setCompressionQuality(0);
        f.delete();try(javax.imageio.stream.ImageOutputStream s=ImageIO.createImageOutputStream(f)){w.setOutput(s);w.write(null,new javax.imageio.IIOImage(o,null,null),p);}w.dispose();}
    /** Args: photo, output folder, contact sheet folder or "-", key prefixes (none = all). */
    public static void main(String[] a)throws Exception{
        try{VectorBooleanEngine.install(new JtsVectorBooleanBackend());}catch(Throwable t){System.out.println("JTS unavailable: "+t);}
        photo(new File(a[0]));define();File out=new File(a[1]);out.mkdirs();
        List<String> keys=new ArrayList<>();for(String k:ALL.keySet()){boolean take=a.length<4;for(int i=3;i<a.length;i++)take|=k.startsWith(a[i]);if(take)keys.add(k);}
        int bad=0;List<BufferedImage> done=new ArrayList<>();
        for(String k:keys){long t=System.nanoTime();try{BufferedImage o=ALL.get(k).run();png(indexed(o,128),new File(out,k+".png"));done.add(o);System.out.println(k+" "+(System.nanoTime()-t)/1_000_000+" ms "+new File(out,k+".png").length()/1024+" KB");}
            catch(Throwable x){bad++;done.add(null);System.out.println("FAILED "+k+": "+x);if(!(x instanceof IllegalArgumentException))x.printStackTrace(System.out);}}
        if(!a[2].equals("-"))for(int page=0;page*20<keys.size();page++){BufferedImage c=new BufferedImage(4*(W+8),5*(H+24),1);Graphics2D g=c.createGraphics();g.setColor(new Color(0x50545c));g.fillRect(0,0,c.getWidth(),c.getHeight());g.setFont(new Font("SansSerif",0,14));
            for(int i=0;i<20&&page*20+i<keys.size();i++){int x=i%4*(W+8)+4,y=i/4*(H+24)+4;if(done.get(page*20+i)!=null)g.drawImage(done.get(page*20+i),x,y,null);g.setColor(Color.WHITE);g.drawString(keys.get(page*20+i),x,y+H+15);}
            ImageIO.write(c,"png",new File(a[2],"sheet-"+page+".png"));}
        System.out.println("Wrote "+(keys.size()-bad)+" of "+keys.size()+" thumbnails");if(bad>0)System.exit(1);
    }
}
