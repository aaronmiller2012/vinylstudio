package com.halftonestudio;

import java.util.ArrayList;
import java.util.Arrays;

/**
 * Build 591: ten Watercolor, Feather, Retro, Graffiti and Folk Art looks.
 *
 * Every look paints a map of colour roles (role 0 = the solid bottom sheet) plus one ink mask, the topmost
 * sheet. Sheet j carries every role of rank j or higher and all colours continue beneath the ink, so a small
 * registration error never opens a gap. Fewer sheets merge the least important roles into a neighbour.
 */
class SignatureLooks extends SignatureStylesEngine.Run {
    static final int WASH=15,SPLASH=16,PLUMAGE=17,PEACOCK=18,STRIPES=19,ECHO=20,SUNBURST=21,DRIP=22,STENCIL=23,PAPEL=24;
    /** Colour of each role, bottom to top; the last is the ink. */
    private static final int[][] COLORS={
        {0xfdfaf2,0xb5e2dc,0xf7b0b4,0x62c4d8,0xe8688a,0x2f8fd0,0x2456a8,0x182a5c},
        {0xffffff,0xffcf2e,0x5cc4f2,0xff86b0,0x18a05c,0xf0482e,0x5a2fc0,0x1a1230},
        {0xfdf0c8,0xf7c25e,0xf08c3c,0xd4553a,0x8e2f4a,0x4a1f3d,0x14100f},
        {0xd6d94a,0x5cc04a,0x149a6a,0x0a6e70,0x0b3b4a,0x18c4d8,0x1b2fae,0x07140f},
        {0xfdf2dc,0xf8d79a,0xf2a02e,0xe0612a,0x1f6f6a,0xa8321e,0x3a1a12},
        {0x7a2fb0,0x1f6fc4,0x2fae8a,0xf6e27a,0xffb81f,0xff6a2a,0xe0245e,0x2a0f3a},
        {0xfdf1d2,0xfac748,0xf58a2a,0xe8472e,0x23a89a,0x0f6f78,0x2b1a3a},
        {0xffe23a,0xff8a1f,0xff2e93,0x5b2bd6,0x19d3e6,0xffffff,0x0d0d12},
        {0xf3efe6,0xffd21f,0x16b8c9,0xff2d55,0x6d6f78,0x111114},
        {0xffd21f,0xff7a1f,0xe0187a,0x18b890,0x2a0f4a}};
    /** Merges {role, into} for each sheet removed below the full count, in order. */
    private static final int[][][] MERGE={
        {{2,1},{6,5},{4,3},{1,0},{3,5}},
        {{2,3},{4,6},{1,3},{5,6},{6,3}},
        {{1,0},{4,5},{2,3},{3,5}},
        {{5,0},{1,0},{3,4},{6,4},{2,4}},
        {{1,0},{4,5},{3,2},{2,5}},
        {{0,1},{4,3},{2,1},{5,6},{1,3}},
        {{2,3},{4,5},{1,0},{3,5}},
        {{5,0},{4,3},{1,0},{3,2}},
        {{1,3},{2,3},{4,5}},
        {{3,2},{1,0}}};
    /** Build 592 and 594 looks live in their own classes, in this order, from kind NEW on. */
    static final int NEW=25,LAST=249,NEW594=55,NEW597=160;
    static boolean owns(int kind){return kind>=WASH&&kind<=LAST;}
    private static final int[][][] NEW_COLORS={WildLooks.COLORS,WaterLooks.COLORS,PlantLooks.COLORS,CraftLooks.COLORS,ArtLooks.COLORS,ElementLooks.COLORS,OpticalLooks.COLORS,MandalaLooks.COLORS,BauhausLooks.COLORS,TextileLooks.COLORS,ClothLooks.COLORS,CraftPatternLooks.COLORS,FlowPatternLooks.COLORS,OrnamentLooks.COLORS,FoldAndDyeLooks.COLORS,PiecedAndWovenLooks.COLORS,GlazeAndLineLooks.COLORS,SilkAndStoneLooks.COLORS,StitchAndBeadLooks.COLORS,FestivalLooks.COLORS,PlaygroundLooks.COLORS};
    private static final int[][][][] NEW_MERGE={WildLooks.MERGE,WaterLooks.MERGE,PlantLooks.MERGE,CraftLooks.MERGE,ArtLooks.MERGE,ElementLooks.MERGE,OpticalLooks.MERGE,MandalaLooks.MERGE,BauhausLooks.MERGE,TextileLooks.MERGE,ClothLooks.MERGE,CraftPatternLooks.MERGE,FlowPatternLooks.MERGE,OrnamentLooks.MERGE,FoldAndDyeLooks.MERGE,PiecedAndWovenLooks.MERGE,GlazeAndLineLooks.MERGE,SilkAndStoneLooks.MERGE,StitchAndBeadLooks.MERGE,FestivalLooks.MERGE,PlaygroundLooks.MERGE};
    /** Class of a 592 kind, and its place within that class. */
    private static int family(int kind){int k=kind-NEW,c=0;while(k>=NEW_COLORS[c].length)k-=NEW_COLORS[c++].length;return c;}
    static int look(int kind){int k=kind-NEW,c=0;while(k>=NEW_COLORS[c].length)k-=NEW_COLORS[c++].length;return k;}
    /** Seeds the 592 looks were designed and approved with, among 36 candidates; six of those were dropped. */
    private static final int[] DROPPED_BEFORE={0,0,0,0,0,0, 0,0,0,0,0,0, 3,4, 4,4,4,4,4, 5,5,5,5,5,5, 5,5,6,6,6, 6,6,6,6,6, 6,6,6,6,6, 6,6,6,6,6,
        6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,
        6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,
        6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,
        6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,
        6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,
        6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6,6};
    static int seed(int kind){return kind<NEW?kind:kind+DROPPED_BEFORE[kind-NEW];}
    static SignatureLooks create(int[] src,int sw,int sh,SignatureStylesEngine.Options o){
        if(o.kind<NEW)return new SignatureLooks(src,sw,sh,o);
        switch(family(o.kind)){
            case 0:return new WildLooks(src,sw,sh,o);
            case 1:return new WaterLooks(src,sw,sh,o);
            case 2:return new PlantLooks(src,sw,sh,o);
            case 3:return new CraftLooks(src,sw,sh,o);
            case 4:return new ArtLooks(src,sw,sh,o);
            case 5:return new ElementLooks(src,sw,sh,o);
            case 6:return new OpticalLooks(src,sw,sh,o);
            case 7:return new MandalaLooks(src,sw,sh,o);
            case 8:return new BauhausLooks(src,sw,sh,o);
            case 9:return new TextileLooks(src,sw,sh,o);
            case 10:return new ClothLooks(src,sw,sh,o);
            case 11:return new CraftPatternLooks(src,sw,sh,o);
            case 12:return new FlowPatternLooks(src,sw,sh,o);
            case 13:return new OrnamentLooks(src,sw,sh,o);
            case 14:return new FoldAndDyeLooks(src,sw,sh,o);
            case 15:return new PiecedAndWovenLooks(src,sw,sh,o);
            case 16:return new GlazeAndLineLooks(src,sw,sh,o);
            case 17:return new SilkAndStoneLooks(src,sw,sh,o);
            case 18:return new StitchAndBeadLooks(src,sw,sh,o);
            case 19:return new FestivalLooks(src,sw,sh,o);
            default:return new PlaygroundLooks(src,sw,sh,o);
        }
    }
    private static int[] roles(int kind){return kind<NEW?COLORS[kind-WASH]:NEW_COLORS[family(kind)][look(kind)];}
    private static int[][] merges(int kind){return kind<NEW?MERGE[kind-WASH]:NEW_MERGE[family(kind)][look(kind)];}
    static int sheets(int kind){return roles(kind).length;}
    /** Slot of each role when {@code count} sheets are used. */
    private static int[] slotsFor(int kind,int count){
        int n=sheets(kind);int[] to=new int[n],out=new int[n];for(int i=0;i<n;i++)to[i]=i;
        for(int m=0;m<n-count;m++){int[] e=merges(kind)[m];for(int i=0;i<n;i++)if(to[i]==e[0])to[i]=e[1];}
        // The topmost role stays the ink even when colours merge into it.
        int k=0;int[] rank=new int[n];for(int i=0;i<n;i++)if(to[i]==i)rank[i]=k++;
        for(int i=0;i<n;i++)out[i]=rank[to[i]];return out;
    }
    static int[] palette(int kind,int count){
        int[] s=slotsFor(kind,count),out=new int[count];boolean[] set=new boolean[count];int n=s.length;
        int[] to=new int[n];for(int i=0;i<n;i++)to[i]=i;
        for(int m=0;m<n-count;m++){int[] e=merges(kind)[m];for(int i=0;i<n;i++)if(to[i]==e[0])to[i]=e[1];}
        for(int i=0;i<n;i++)if(to[i]==i&&!set[s[i]]){out[s[i]]=0xff000000|roles(kind)[i];set[s[i]]=true;}
        return out;
    }

    /** Painted by draw(): colour role of every cell, and the topmost dark sheet. */
    final int[] role;final boolean[] ink;final int top;
    /** Tone 0..1 (half rank, half lightness), and overall artwork scale (1 at 8 in). */
    float[] T;final double S;
    /** Narrowest line that survives the cut limits. */
    final double line,slit;final int openR,closeR;
    /** Radius of the smallest grid disc at least {@code mm} wide. */
    int cellsFor(double mm){return Math.max(1,(int)Math.ceil((mm/px-1)/2));}
    /** The physical limits with the smallest sufficient radii, so that fine outlines survive. */
    /**
     * The shared pinch repair now and then grows a straight whisker, many mm long, out of a hairline cusp.
     * Round off the shape around such a whisker and condition it again, so every sheet still ends conditioned.
     */
    @Override boolean[] condition(boolean[] m,boolean[] area,boolean opening){
        if(o.draft)return m;
        if(o.kind<NEW594)return repair(m,area);
        for(int t=1;;t++){
            boolean[] in=m.clone();repair(m,area);if(t>5)return m;
            boolean[] far=morph(in,cells(.9),true);boolean any=false;for(int i=0;i<n;i++)any|=far[i]=m[i]&&!far[i];if(!any)return m;
            far=morph(far,cells(1.2+.5*t),true);float[] f=new float[n];for(int i=0;i<n;i++)f[i]=in[i]?1:0;f=blur(f,.3+.25*t);
            for(int i=0;i<n;i++)m[i]=far[i]?f[i]>=.5f:in[i];
        }
    }
    /**
     * 597: a shaped sheet is measured by the inspector that judges the export. Each spot it still flags is filled
     * with a disc wider than both limits, later cleared instead, until the sheet has no finding.
     */
    @Override boolean[] finish(boolean[] m,boolean[] region,double area){
        m=super.finish(m,region,area);if(o.draft||o.kind<NEW597)return m;
        for(int t=0;t<8;t++){
            StyleKit.checkCancelled();byte[] b=new byte[n];for(int i=0;i<n;i++)b[i]=(byte)(m[i]?1:0);
            StyleKit.Result one=new StyleKit.Result(w*px,h*px);StyleKit.Layer l=new StyleKit.Layer("sheet",0);one.layers.add(l);
            for(float[] p:PopPosterEngine.vectorize(b,w,h)){for(int i=0;i<p.length;i++)p[i]*=px;l.loops.add(p);}
            if(l.loops.isEmpty())return m;
            java.util.List<StyleCutGeometryPreflight.Warning> found=StyleCutGeometryPreflight.inspect(one,min,gap,64);
            boolean flip=found.isEmpty();double tall=Math.round(heightMm*1000d)/1000d;
            if(flip){ // the export is read back in thousandths of a millimetre with y upwards; either can tip a borderline spot
                StyleKit.Layer file=new StyleKit.Layer("sheet",0);for(float[] p:l.loops){float[] q=p.clone();for(int i=0;i<q.length;i++){double v=Math.round(q[i]*1000d)/1000d;q[i]=(float)((i&1)==0?v:tall-v);}file.loops.add(q);}
                one.layers.set(0,file);found=StyleCutGeometryPreflight.inspect(one,min,gap,64);
            }
            if(found.isEmpty())return m;
            boolean fill=t<5;double r=Math.max(min,gap)*(fill?.9+.3*t:.8+.4*(t-5))/px;
            for(StyleCutGeometryPreflight.Warning f:found){double cx=f.midXMm/px-.5,cy=(flip?tall-f.midYMm:f.midYMm)/px-.5;
                for(int y=Math.max(0,(int)(cy-r));y<=Math.min(h-1,(int)(cy+r+1));y++)for(int x=Math.max(0,(int)(cx-r));x<=Math.min(w-1,(int)(cx+r+1));x++){
                    int i=y*w+x;if((x-cx)*(x-cx)+(y-cy)*(y-cy)<=r*r)m[i]=fill&&(region==null||region[i]);}}
        }
        return m;
    }
    private boolean[] repair(boolean[] m,boolean[] area){
        CutMaskConditioner.condition(m,area,w,h,px,closeR,openR,false,min,gap,work);return m;
    }
    SignatureLooks(int[] src,int sw,int sh,SignatureStylesEngine.Options o){
        super(src,sw,sh,o);role=new int[n];ink=new boolean[n];top=sheets(o.kind)-1;S=o.widthMm/203.;openR=cellsFor(min+.12);closeR=Math.max(1,(int)Math.ceil((gap*.5+.07)/px));line=(2*openR+1.7)*px;slit=(2*closeR+1.7)*px;
    }
    @Override void looks(){tone();draw();stack();}
    /** Paints {@link #role} and {@link #ink}. */
    void draw(){
        switch(o.kind){
            case WASH:wash();break; case SPLASH:splash();break;
            case PLUMAGE:case PEACOCK:feathers(o.kind==PEACOCK);break;
            case STRIPES:stripes();break; case ECHO:echo();break; case SUNBURST:sunburst();break;
            case DRIP:drip();break; case STENCIL:stencil();break; default:papel();
        }
    }
    void stack(){
        int[] to=slotsFor(o.kind,slots),col=colors(null);int k=slots-1;
        boolean[] m=new boolean[n];for(int i=0;i<n;i++){int s=to[role[i]];m[i]=ink[i]||s==k;role[i]=m[i]?-1:s;}
        spread(role);
        double area=(o.kind==STENCIL||o.kind==DRIP||o.kind==SPLASH||o.kind==WASH?1.3:2.4)*u;
        region(0,valid,col[0]);
        for(int j=1;j<k;j++){boolean[] c=new boolean[n];boolean any=false;for(int i=0;i<n;i++)if(valid[i]&&role[i]>=j)any=c[i]=true;
            if(any)sheet(j,finish(c,valid,area),col[j],null);}
        boolean any=false;for(int i=0;i<n;i++)any|=m[i]&=valid[i];
        if(any)sheet(k,finish(m,valid,area),col[k],null);
    }
    /** Cells of -1 take the value of the nearest labelled cell. */
    void spread(int[] r){
        int[] q=new int[n];int t=0;for(int i=0;i<n;i++)if(r[i]>=0)q[t++]=i;
        if(t==0){Arrays.fill(r,0);return;}
        for(int a=0;a<t;a++){int p=q[a],x=p%w,c=r[p];
            if(x>0&&r[p-1]<0){r[p-1]=c;q[t++]=p-1;}if(x<w-1&&r[p+1]<0){r[p+1]=c;q[t++]=p+1;}
            if(p>=w&&r[p-w]<0){r[p-w]=c;q[t++]=p-w;}if(p+w<n&&r[p+w]<0){r[p+w]=c;q[t++]=p+w;}}
    }

    // ------------------------------------------------------------ fields
    /** Scale of the ragged watercolor edge; much narrower on a Snip or circle, where it would eat the subject. */
    double fray(){for(boolean v:valid)if(!v)return .2*S;return S;}
    void tone(){
        float[] L=flat(1.1*u,14)[0];int[] c=new int[2049];int in=0;
        for(int i=0;i<n;i++)if(valid[i]){c[bin(L[i])+1]++;in++;}
        for(int i=1;i<c.length;i++)c[i]+=c[i-1];
        T=L;for(int i=0;i<n;i++){int b=bin(L[i]);double rank=(c[b]+c[b+1])*.5/in;T[i]=(float)(.5*rank+.5*Math.max(0,Math.min(1,(L[i]-8)/84)));}
    }
    static int bin(float v){return Math.max(0,Math.min(2047,(int)(v*20.48f)));}
    static double hash(int x,int y,int s){int v=x*374761393+y*668265263+s*1274126177;v=(v^v>>>13)*1274126177;return ((v^v>>>16)&0xffffff)/16777215.;}
    static double vn(double x,double y,int s){int a=(int)Math.floor(x),b=(int)Math.floor(y);double u=x-a,v=y-b;u=u*u*(3-2*u);v=v*v*(3-2*v);
        return (hash(a,b,s)*(1-u)+hash(a+1,b,s)*u)*(1-v)+(hash(a,b+1,s)*(1-u)+hash(a+1,b+1,s)*u)*v;}
    static double fbm(double x,double y,int s){return .5*vn(x,y,s)+.28*vn(x*2.1,y*2.1,s+1)+.15*vn(x*4.3,y*4.3,s+2)+.07*vn(x*8.7,y*8.7,s+3);}
    static int step(double t,int k){return Math.max(0,Math.min(k-1,(int)(t*k)));}
    /** Clean tone bands: 0 = darkest. */
    int[] tones(int k,double smooth,double warp,double area){
        float[] b=blur(T,smooth*u);int[] l=new int[n];double f=9*u;
        for(int i=0;i<n;i++){double x=i%w*px,y=i/w*px;l[i]=step(b[i]+(warp==0?0:warp*(fbm(x/f,y/f,3)-.5)),k);}
        return clean(l,k,area*u,Math.max(.3,min*.6));
    }
    /** Lines and deep shadow of the photo. */
    boolean[] lines(double mm,double thr,double area){
        float[] x=lineArt(mm*u,48,.12);boolean[] m=new boolean[n];for(int i=0;i<n;i++)m[i]=valid[i]&&x[i]<thr;return tidy(m,area*u);
    }
    float[] mmTo(boolean[] m){float[] d=distance(m,true);for(int i=0;i<n;i++)d[i]=(float)(Math.sqrt(d[i])*px);return d;}
    float[] edgeDistance(int[] l){
        boolean[] e=new boolean[n];for(int y=0;y<h-1;y++)for(int x=0;x<w-1;x++){int i=y*w+x;e[i]=l[i]!=l[i+1]||l[i]!=l[i+w];}return mmTo(e);
    }
    /** Millimetres to the nearest edge of the artwork or Snip. */
    float[] border(){
        float[] d=distance(valid,false);for(int y=0;y<h;y++)for(int x=0;x<w;x++){int i=y*w+x;d[i]=(float)(Math.min(Math.sqrt(d[i]),Math.min(Math.min(x,w-1-x),Math.min(y,h-1-y)))*px);}return d;
    }

    // ------------------------------------------------------------ marks (mm)
    static final double[] DROP_LET=curve(0,-.5,.12,-.2,.26,0,.26,.22,.26,.4,.14,.5,0,.5,-.14,.5,-.26,.4,-.26,.22,-.26,0,-.12,-.2,0,-.5),
        HEART=curve(0,.42,-.6,.02,-.42,-.46,0,-.18,.42,-.46,.6,.02,0,.42),
        FEATHER=curve(0,-.5,.15,-.36,.20,-.10,.15,.18,.11,.34,.05,.40,0,.42,-.05,.40,-.11,.34,-.15,.18,-.20,-.10,-.15,-.36,0,-.5),
        CIRCLE=ellipse(0,0,.42,.42),STAR=wave(4,.36),FLOWER=wave(5,.55),SNOW=wave(6,.5);
    static double[] curve(double... p){
        int seg=(p.length-2)/6,c=8;double[] o=new double[seg*c*2];double x=p[0],y=p[1];
        for(int s=0;s<seg;s++){int b=2+s*6;for(int i=0;i<c;i++){double t=i/(double)c,q=1-t;for(int e=0;e<2;e++)o[2*(s*c+i)+e]=q*q*q*(e==0?x:y)+3*q*q*t*p[b+e]+3*q*t*t*p[b+2+e]+t*t*t*p[b+4+e];}x=p[b+4];y=p[b+5];}
        return o;
    }
    static double[] ellipse(double x,double y,double a,double b){double[] p=new double[48];for(int i=0;i<24;i++){double t=i*Math.PI/12;p[2*i]=x+a*Math.cos(t);p[2*i+1]=y+b*Math.sin(t);}return p;}
    /** Rounded star with {@code k} points; {@code in} = inner radius share. */
    static double[] wave(int k,double in){int c=k*10;double[] p=new double[2*c];for(int i=0;i<c;i++){double a=i*2*Math.PI/c,z=Math.pow(.5+.5*Math.cos(k*a),1.3),r=.5*(in+(1-in)*z);p[2*i]=r*Math.sin(a);p[2*i+1]=-r*Math.cos(a);}return p;}
    /** Unit shape turned and scaled (mm) into grid units; {@code grow} (mm) widens it about its centre line. */
    float[] place(double[] s,double x,double y,double turn,double sx,double sy){
        float[] p=new float[s.length];double c=Math.cos(turn),q=Math.sin(turn);
        for(int i=0;i<s.length;i+=2){double a=s[i]*sx,b=s[i+1]*sy;p[i]=(float)((x+a*c-b*q)/px);p[i+1]=(float)((y+a*q+b*c)/px);}return p;
    }
    void dot(double x,double y,double r,int id){disc(role,x/px,y/px,r/px,id);}
    void stroke(double x0,double y0,double x1,double y1,double wd,int id){int k=Math.max(1,(int)(Math.hypot(x1-x0,y1-y0)/px*1.5));for(int i=0;i<=k;i++){double t=i/(double)k;dot(x0+(x1-x0)*t,y0+(y1-y0)*t,wd/2,id);}}
    void inkStroke(double x0,double y0,double x1,double y1,double wd){
        int k=Math.max(1,(int)(Math.hypot(x1-x0,y1-y0)/px*1.5));double r=wd/2/px;
        for(int i=0;i<=k;i++){double t=i/(double)k;inkDisc((x0+(x1-x0)*t)/px,(y0+(y1-y0)*t)/px,r);}
    }
    void inkDisc(double x,double y,double r){for(int b=Math.max(0,(int)(y-r));b<=Math.min(h-1,(int)(y+r));b++)for(int a=Math.max(0,(int)(x-r));a<=Math.min(w-1,(int)(x+r));a++)if(Math.hypot(a+.5-x,b+.5-y)<=r)ink[b*w+a]=true;}
    void splat(double x,double y,double R,int count,int id){
        R=Math.max(R,min*3+1);double small=Math.max(.7*Math.sqrt(u),line*.7);
        for(int i=0;i<5;i++){double a=i*1.2566+rnd.nextDouble()*.7,d=R*.24;dot(x+d*Math.cos(a),y+d*Math.sin(a),R*(.16+.12*rnd.nextDouble()),id);}
        for(int i=0;i<count;i++){double a=rnd.nextDouble()*6.283,d=R*(.45+.8*Math.pow(rnd.nextDouble(),.7)),s=Math.max(small,R*.13*(.6+rnd.nextDouble()));dot(x+d*Math.cos(a),y+d*Math.sin(a),s,id);
            if(i%4==0)stroke(x,y,x+d*Math.cos(a),y+d*Math.sin(a),Math.max(line,R*.09),id);}
    }
    /** Paint runs from the lower edges of a mask; id below 0 = ink. */
    void drips(boolean[] src,int id,double pitch,double longest){
        pitch=Math.max(pitch*u,4*(min+gap));int[] ys=new int[h];
        for(double x=pitch/2;x<o.widthMm;x+=pitch*(.6+.9*rnd.nextDouble())){
            int X=(int)(x/px),k=0;if(X>=w)break;for(int y=2;y<h-(int)(3*u/px)-2;y++)if(src[y*w+X]&&!src[(y+1)*w+X])ys[k++]=y;
            double a=rnd.nextDouble(),b=rnd.nextDouble(),c=rnd.nextDouble();if(k==0)continue;
            double y=ys[(int)(a*k)]*px,L=longest*u*(.35+.65*b),wd=Math.max(line+.15,(1.1+c)*u);
            if(id<0){inkStroke(x,y-wd,x,y+L,wd);inkDisc(x/px,(y+L)/px,wd*.8/px);}else{stroke(x,y-wd,x,y+L,wd,id);dot(x,y+L,wd*.8,id);}
        }
    }

    // ------------------------------------------------------------ watercolor
    void wash(){
        int[] l=tones(6,.9,.16,5);float[] d=edgeDistance(l),warm=blur(lab[1],1.2*u),b=border();double rim=Math.max(.9*u,line),pool=Math.max(.8*u,line*.6),f=16*S,fray=fray();
        for(int i=0;i<n;i++){double x=i%w*px,y=i/w*px,e=b[i]-(1.5+17*fbm(x/f,y/f,40))*fray;int v=l[i];
            if(e<0){role[i]=0;continue;}
            if(e<rim)v=Math.max(0,Math.min(v,4)-1);else if(v<5&&d[i]<pool&&fbm(x/(12*u),y/(12*u),8)>.47)v=Math.max(0,v-1);
            // tones, dark to light: ink, deep, blue, cyan, pale, paper; reddish parts take the pinks
            role[i]=warm[i]>17&&v>=1&&v<=4?v>=4?2:4:new int[]{7,6,5,3,1,0}[v];}
        splashes(new int[]{5,3,4,2},16,3,3);
    }
    void splash(){
        int[] l=tones(4,.7,.1,4);float[] b=border();double H=heightMm,W=o.widthMm,f=13*S,g=34*S,fray=fray();
        for(int i=0;i<n;i++){double x=i%w*px,y=i/w*px,e=b[i]-(.5+20*fbm(x/f,y/f,21))*fray;if(e<0||l[i]==3){role[i]=0;continue;}
            role[i]=l[i]==0?7:hue((x*.8+y*.6)/(W*.8+H*.6)+.35*(fbm(x/g,y/g,5)-.5),l[i]==1);}
        for(int i=0;i<26;i++){double a=i*2.39996,x=W/2+W*.46*Math.cos(a),y=H/2+H*.46*Math.sin(a);splat(x,y,(4+4*rnd.nextDouble())*S,9,hue((x*.8+y*.6)/(W*.8+H*.6),i%2==0));}
    }
    /** Light tones run sky, yellow, pink; deep tones violet, green, red, half a zone apart. */
    static int hue(double t,boolean deep){return deep?t<.30?6:t<.56?4:5:t<.40?2:t<.72?1:3;}
    void splashes(int[] ids,int count,double r0,double r1){for(int i=0;i<count;i++){double x=rnd.nextDouble()*o.widthMm,e=(3+rnd.nextDouble()*11)*S;splat(x,rnd.nextBoolean()?e:heightMm-e,(r0+r1*rnd.nextDouble())*S,7,ids[i%ids.length]);}}

    // ------------------------------------------------------------ feathers
    /** One tile of a {@link #roof}: centre and size in mm, turn, photo tone 0..1 and local detail 0..1. */
    static final class Tile{double x,y,turn,sx,sy,busy;float tone;int cell,row,col;}
    interface Pick{int role(Tile t);}
    interface Mark{void on(Tile t);}
    /**
     * Overlapping tiles in roof order that follow the edges of the photo; the ink is left as one net between them.
     * {@code shape} is a closed unit outline, tip at the top (y -.5), {@code bw} x {@code bh} its real extent;
     * {@code spacing} and {@code size} are mm at 8 in; {@code most} bounds the tile count (weeding and the
     * export inspector's full check: keep loops x points of the net below 100,000).
     */
    void roof(double[] shape,double bw,double bh,double spacing,double size,double rowStep,int most,Pick pick,Mark mark){
        float[][] fl=flow(.8*u,3*u);float[] dir=fl[0],mag=fl[1],busy=blur(mag,2.6*u);float hb=rank(busy,.93),still=.06f*rank(mag,.95);
        double net=Math.max(line,.62*Math.sqrt(u)),room=net+gap,
            sp=Math.max(Math.max(spacing*u,2.4*room),Math.sqrt(n*(double)px*px/(rowStep*most))),full=size*u*Math.max(1,sp/(spacing*u)),row=sp*rowStep;
        int rows=(int)((heightMm+14*u+8)/row),cols=(int)((o.widthMm+6)/sp)+1;Tile t=new Tile();
        // The lowest row first, so every tile overlaps the ones below it.
        for(int r=rows;r>=0;r--){StyleKit.checkCancelled();for(int c=0;c<cols;c++){
            double x=-2+c*sp+(r%2)*sp/2+(rnd.nextDouble()-.5)*sp*.5,y=-4+r*row+(rnd.nextDouble()-.5)*sp*.4,z=.85+.3*rnd.nextDouble();
            int i=clamp((int)(y/px),h)*w+clamp((int)(x/px),w);double a=dir[i];if(Math.sin(a)<0)a+=Math.PI;a=mag[i]<still?Math.PI:a+Math.PI/2;
            double b=Math.min(1,busy[i]/Math.max(1e-6,hb)),s=full*(1-.55*b)*z,wd=Math.max(1,3.2*room/(bw*s));
            t.x=x;t.y=y;t.turn=a;t.sx=s*wd;t.sy=s;t.busy=b;t.tone=T[i];t.cell=i;t.row=r;t.col=c;
            float[] body=place(shape,x,y,a,s*wd,s),halo=place(shape,x,y,a,s*wd+2*net/bw,s+2*net/bh);
            fillMask(halo,ink);int id=pick.role(t);
            scan(body,(yy,p,q)->{Arrays.fill(role,yy*w+p,yy*w+q,id);Arrays.fill(ink,yy*w+p,yy*w+q,false);return true;});
            if(mark!=null)mark.on(t);
        }}
    }
    void feathers(boolean peacock){
        roof(FEATHER,.4,.92,peacock?6.6:5.8,peacock?21:18,.72,1800,t->peacock?t.tone<.12?4:4-step(t.tone,5):5-step(t.tone,6),!peacock?null:t->{
            if(t.tone>.16&&t.busy<.6&&t.sy*.27*(t.sx/t.sy)>4*min+1){
                eye(t.x,t.y,t.turn,t.sx,t.sy,.15,.17,4-step(t.tone,5)==0?1:0);eye(t.x,t.y,t.turn,t.sx,t.sy,.10,.12,5);eye(t.x,t.y,t.turn,t.sx,t.sy,Math.max(.055,(min*.6+.1)/t.sx),.07,6);
            }});
    }
    void eye(double x,double y,double a,double sx,double sy,double rx,double ry,int id){fill(place(ellipse(0,-.24,rx,ry),x,y,a,sx,sy),role,id);}

    // ------------------------------------------------------------ retro
    void stripes(){
        int[] l=tones(4,1,0,8);float[] b=blur(T,3.5*u);double cx=o.widthMm*.5,cy=heightMm*1.04,wd=Math.max(3.6*u,2*(min+gap));
        int[] dark={5,6,4,6},mid={2,3,5,3},light={0,1,0,2,1};
        for(int i=0;i<n;i++){double x=i%w*px,y=i/w*px;int s=(int)((Math.hypot(x-cx,y-cy)+9*u*b[i])/wd);
            role[i]=l[i]==0?6:l[i]==1?dark[s%4]:l[i]==2?mid[s%4]:light[s%5];}
    }
    void echo(){
        float[] b=blur(T,.8*u);boolean[] k=lines(.95,.5,3.5);int[] l=new int[n];for(int i=0;i<n;i++)l[i]=b[i]<.30f||k[i]?1:0;l=clean(l,2,3.5*u,Math.max(.3,min*.6));
        for(int i=0;i<n;i++)ink[i]=valid[i]&&l[i]==1;boolean any=false;for(boolean v:ink)any|=v;
        if(!any)ink[(h/2)*w+w/2]=true;
        float[] d=blur(mmTo(ink),.6*u);double wd=Math.max(1.75*u,1.3*(min+gap));for(int i=0;i<n;i++)role[i]=6-(int)(d[i]/wd)%7;
    }
    void sunburst(){
        int[] l=tones(4,.9,0,7);double cx=o.widthMm*.5,cy=heightMm*.44,core=36*Math.max(1.2*u,min+gap)/(2*Math.PI),ring=Math.max(15*S,2*core);
        for(int i=0;i<n;i++){double x=i%w*px-cx,y=i/w*px-cy,r=Math.hypot(x,y);boolean a=r<core||((int)Math.floor(Math.atan2(y,x)/(2*Math.PI)*36+100))%2==0,b=(int)(r/ring)%2==0;
            role[i]=l[i]==0?6:l[i]==1?a?5:6:l[i]==2?a?b?3:2:4:a?0:1;}
    }

    // ------------------------------------------------------------ graffiti
    void drip(){
        int[] l=tones(5,1.5,0,26);for(int i=0;i<n;i++)role[i]=l[i]==0?3:4-l[i];
        for(int k=1;k<4;k++){boolean[] m=new boolean[n];for(int i=0;i<n;i++)m[i]=l[i]==k;drips(drop(open(m,3*u),80*u*u,true),4-k,13,16);}
        float[] d=edgeDistance(role);boolean[] k=lines(.85,.46,2.5),dark=new boolean[n];
        for(int i=0;i<n;i++){dark[i]=l[i]==0;ink[i]=dark[i]||k[i]||d[i]<line*.55;}
        drips(drop(open(dark,2.2*u),40*u*u,true),-1,9,24);
        // A bright outline shows through the big dark areas.
        double in=Math.max(1.6*u,line+.3),wide=Math.max(.9*u,slit);boolean[] big=drop(open(dark,in+wide),60*u*u,true),not=new boolean[n];for(int i=0;i<n;i++)not[i]=!big[i];
        float[] e=mmTo(not);for(int i=0;i<n;i++)if(big[i]&&e[i]>in&&e[i]<in+wide){ink[i]=false;role[i]=4;}
        int[] below=role.clone();Arrays.fill(role,-1);
        for(int z=0;z<14;z++)splat(rnd.nextDouble()*o.widthMm,(.03+.2*rnd.nextDouble())*heightMm,(3+3*rnd.nextDouble())*S,8,z%2==0?5:4);
        for(int i=0;i<n;i++)if(role[i]>=0)ink[i]=false;else role[i]=below[i];
    }
    void stencil(){
        double W=o.widthMm,H=heightMm,f=15*S;double[][] c={{.3,.34,.42,2},{.72,.3,.36,1},{.58,.72,.46,3}};
        for(int i=0;i<n;i++){double x=i%w*px,y=i/w*px;role[i]=0;for(double[] k:c)if(Math.hypot(x-k[0]*W,(y-k[1]*H)*1.05)/(k[2]*W)+.5*(fbm(x/f,y/f,(int)k[3])-.5)<.86)role[i]=(int)k[3];}
        double small=Math.max(.7*Math.sqrt(u),line*.7);
        for(double[] k:c)for(int i=0;i<60;i++){double a=rnd.nextDouble()*6.283,d=k[2]*W*(.84+.35*Math.pow(rnd.nextDouble(),1.6));dot(k[0]*W+d*Math.cos(a),k[1]*H+d*Math.sin(a),small+1.1*S*Math.pow(rnd.nextDouble(),3),(int)k[3]);}
        boolean[] red=new boolean[n];for(int i=0;i<n;i++)red[i]=role[i]==3;drips(red,3,16,22);
        int[] l=tones(4,.7,0,4);boolean[] k=lines(.7,.4,2),dark=new boolean[n];
        for(int i=0;i<n;i++){if(l[i]==1)role[i]=4;else if(l[i]==3)role[i]=0;dark[i]=l[i]==0;ink[i]=dark[i]||k[i];}
        drips(dark,-1,16,16);
    }

    // ------------------------------------------------------------ folk art
    void papel(){
        int[] l=tones(4,.9,0,8);float[] d=edgeDistance(l),b=border();boolean[] used=new boolean[n];
        for(int i=0;i<n;i++){role[i]=3-l[i];if(l[i]==0){role[i]=2;ink[i]=true;}used[i]=!valid[i]||l[i]==0||d[i]<Math.max(.9*u,line)||b[i]<line+.3;}
        // paper fringe along the lower edge
        double sc=o.widthMm/12,y0=heightMm-sc*.9;
        for(int i=0;i<n;i++){double x=i%w*px,y=i/w*px;if(y<y0-sc*.5)continue;double q=x%sc-sc/2,v=y-(heightMm-sc*.95);boolean f=y>y0&&Math.hypot(q,v)>sc*.45;if(f)ink[i]=true;if(y>y0-sc*.2)used[i]=true;}
        double[][] shape={DROP_LET,STAR,HEART,FLOWER,CIRCLE,SNOW};float[][] fl=flow(.8*u,3*u);
        double[] size={11,8,6,4.6,3.6};double least=3.2*min+1.4*gap+.6,sep=Math.max(.75*Math.sqrt(u),gap+.15);
        for(int pass=0;pass<size.length;pass++){double s0=Math.max(size[pass]*u,least+.3*(size.length-1-pass));int tries=(int)(n*(double)px*px/(s0*s0)*16);
            for(int t=0;t<tries;t++){if((t&1023)==0)StyleKit.checkCancelled();
                int x=rnd.nextInt(w),y=rnd.nextInt(h),i=y*w+x,kind=rnd.nextInt(6);double s=s0*(.9+.2*rnd.nextDouble()),turn=fl[0][i]+Math.PI/2+rnd.nextGaussian()*.15;if(used[i])continue;
                float[] p=place(shape[kind],(x+.5)*px,(y+.5)*px,turn,s,s);final int tone=l[i];
                boolean in=true;for(int e=0;e<p.length&&in;e+=2)in=p[e]>2&&p[e+1]>2&&p[e]<w-2&&p[e+1]<h-2;
                if(!in||!scan(p,(yy,a,c)->{for(int j=yy*w+a;j<yy*w+c;j++)if(used[j]||l[j]!=tone)return false;return true;}))continue;
                if(tone==1)fillMask(p,ink);else fill(p,role,tone==2?2:3);
                fillMask(p,used);double r=sep/px;
                for(int e=0;e<p.length;e+=2)for(int yy=Math.max(0,(int)(p[e+1]-r));yy<=Math.min(h-1,(int)(p[e+1]+r));yy++)for(int xx=Math.max(0,(int)(p[e]-r));xx<=Math.min(w-1,(int)(p[e]+r));xx++)if(Math.hypot(xx+.5-p[e],yy+.5-p[e+1])<=r)used[yy*w+xx]=true;
            }}
    }
}
