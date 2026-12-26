package com.halftonestudio;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * Build 590: Comic, Painted Strokes and Botanical, seven looks in all.
 *
 * Physical model
 *  - Comic and Painted sheets are nested (light to dark): sheet j carries every region of tone rank j or
 *    darker, so neighbouring colours overlap and a small registration error never opens a gap.
 *  - Botanical motifs are separate pieces on their own colour sheet over a solid dark base. Leaves and
 *    flowers are emitted as vector outlines, spaced by the weed gap; nothing is traced from pixels.
 *
 * The photograph alone decides the shapes. A palette only recolours the slots, so editing a swatch
 * never moves a cut line. Work happens on a bounded raster (never above {@link #MAX_CELLS}) and is
 * deterministic for a given input. Android-free; long loops honour cancellation.
 */
final class SignatureStylesEngine {
    private SignatureStylesEngine(){}
    /** Kind = style ID - 61. The missing numbers belong to looks that were never released. */
    static final int COMIC_CLASSIC=0,COMIC_POP=1,PAINT_BRUSH=4,PAINT_KNIFE=5,PAINT_SWIRL=6,BOT_MEADOW=11,BOT_BLOSSOM=13;
    static final int MIN_SHEETS=3,MAX_SHEETS=8;
    static final int INK=0xff17181d;
    static final int MAX_CELLS=900_000,DRAFT_CELLS=110_000;

    static final class Options {
        int kind,detail=60,colorCount=6,paperArgb=0xfffaf9f5;
        float widthMm=152.4f,minCutMm=.4f,gapMm=.5f;
        boolean draft;
        /** 592: swatches are a designed theme, so comic tones share out the picture that the ink leaves visible. */
        boolean even;
        /** Slot colours, or null for colours taken from the photograph (Pop Art has designed ones). */
        int[] palette;
        /** Pixels that belong to the subject (crop and Snip). */
        boolean[] allowed;
        /** Area a backdrop may cover (the crop shape); null = the allowed pixels only. */
        boolean[] frame;
    }
    static boolean botanical(int kind){return kind>=BOT_MEADOW&&kind<=BOT_BLOSSOM;}
    /** Styles that place a designed backdrop around a cut-out subject. */
    static boolean usesFrame(int kind){return kind==COMIC_POP;}
    static int preferredSheets(int kind){return SignatureLooks.owns(kind)?SignatureLooks.sheets(kind):kind==COMIC_POP||kind==PAINT_SWIRL?7:6;}
    static int maxSheets(int kind){return SignatureLooks.owns(kind)?SignatureLooks.sheets(kind):MAX_SHEETS;}
    static int sheets(int kind,int requested){return Math.max(MIN_SHEETS,Math.min(maxSheets(kind),requested));}

    /** Designed colours (last = ink) for Pop Art and the 591 looks; else null. */
    static int[] designPalette(int kind,int count){
        if(SignatureLooks.owns(kind))return SignatureLooks.palette(kind,sheets(kind,count));
        if(kind!=COMIC_POP)return null;
        int[] tones={0xfffff4dc,0xffffd92e,0xffff9a1f,0xffe8283f,0xff2f2a86,0xff1b1750};
        int[] out=new int[count];out[0]=0xff19b8c4;out[count-1]=INK;int n=count-2;
        // Always keep the lightest and a strong dark; fill between them.
        int last=n>=6?5:4;
        for(int i=0;i<n;i++)out[1+i]=tones[n==1?1:Math.round(i*(float)last/(n-1))];
        return out;
    }

    static StyleKit.Result generate(int[] pixels,int width,int height,Options o){
        if(pixels==null||width<2||height<2||pixels.length!=(long)width*height)throw new IllegalArgumentException("Invalid image");
        if(!VinylStyleSuite.isSignature(VinylStyleSuite.COMIC_INK+o.kind))throw new IllegalArgumentException("Unknown signature style");
        return (SignatureLooks.owns(o.kind)?SignatureLooks.create(pixels,width,height,o):new Run(pixels,width,height,o)).go();
    }

    /** One render: the working grid and its fields. */
    static class Run {
        final Options o;final int w,h,n;final float px,heightMm;final float min,gap;
        /** Feature scale: 1 at 8 in and Detail 60; grows gently with artwork size, shrinks with Detail. */
        final double u;
        final float[][] lab;final boolean[] valid,frame;final boolean cutOut;
        final StyleKit.Result out;final int slots;final Random rnd;
        final CutMaskConditioner.Work work;
        int pieces;

        Run(int[] src,int sw,int sh,Options o){
            this.o=o;final int cap=o.draft?DRAFT_CELLS:MAX_CELLS;
            heightMm=o.widthMm*sh/(float)sw;
            min=Math.max(.254f,o.minCutMm);gap=Math.max(.254f,o.gapMm);
            float cell=Math.max(o.draft?.3f:.2f,(float)Math.sqrt(o.widthMm*(double)heightMm/cap));
            w=Math.max(24,(int)Math.floor(o.widthMm/cell));px=o.widthMm/w;h=Math.max(8,Math.round(heightMm/px));n=w*h;
            float d=StyleKit.clampF(o.detail/100f,0,1);
            double size=Math.sqrt(o.widthMm/200.0);
            u=Math.max(.45,size*(botanical(o.kind)?Math.pow(size,.6):1)*(1.45-.75*d));
            slots=sheets(o.kind,o.colorCount);rnd=new Random(590+SignatureLooks.seed(o.kind));
            out=new StyleKit.Result(o.widthMm,h*px);out.paperArgb=o.paperArgb;
            work=new CutMaskConditioner.Work(w,h);
            valid=new boolean[n];boolean[] f=new boolean[n];lab=new float[3][n];
            boolean sameFrame=true;
            for(int y=0;y<h;y++){
                StyleKit.checkCancelled();
                double y0=y*(double)sh/h,y1=(y+1)*(double)sh/h;
                for(int x=0;x<w;x++){
                    double x0=x*(double)sw/w,x1=(x+1)*(double)sw/w;
                    int i=y*w+x,c=sample(src,sw,sh,x0,y0,x1,y1);
                    int si=Math.min(sh-1,(int)((y0+y1)/2))*sw+Math.min(sw-1,(int)((x0+x1)/2));
                    valid[i]=(src[si]>>>24)>=128&&(o.allowed==null||o.allowed[si]);
                    f[i]=o.frame==null?valid[i]:o.frame[si]||valid[i];if(f[i]!=valid[i])sameFrame=false;
                    lab(c,lab,i);
                }
            }
            smoothEdge(valid);if(!sameFrame)smoothEdge(f);
            // Rounding along a circular crop is not a cut-out subject: ask for a visible share of backdrop.
            int extra=0;for(int i=0;i<n;i++)if(f[i]&&!valid[i])extra++;
            cutOut=!sameFrame&&extra>n*.015;frame=cutOut?f:valid;
            fillOutside();levels();
        }
        /** Area average when shrinking, bilinear when enlarging. */
        static int sample(int[] s,int sw,int sh,double x0,double y0,double x1,double y1){
            if(x1-x0>1.01||y1-y0>1.01){
                long r=0,g=0,b=0;int k=0;
                for(int y=(int)y0;y<Math.min(sh,Math.max((int)y0+1,(int)Math.ceil(y1)));y++)for(int x=(int)x0;x<Math.min(sw,Math.max((int)x0+1,(int)Math.ceil(x1)));x++){
                    int c=s[y*sw+x];r+=c>>16&255;g+=c>>8&255;b+=c&255;k++;}
                return 0xff000000|(int)(r/k)<<16|(int)(g/k)<<8|(int)(b/k);
            }
            double cx=Math.max(0,Math.min(sw-1,(x0+x1)/2-.5)),cy=Math.max(0,Math.min(sh-1,(y0+y1)/2-.5));
            int xa=(int)cx,ya=(int)cy,xb=Math.min(sw-1,xa+1),yb=Math.min(sh-1,ya+1);double tx=cx-xa,ty=cy-ya;
            int a=s[ya*sw+xa],b=s[ya*sw+xb],c=s[yb*sw+xa],d=s[yb*sw+xb],q=0xff000000;
            for(int k=16;k>=0;k-=8){double v=((a>>k&255)*(1-tx)+(b>>k&255)*tx)*(1-ty)+((c>>k&255)*(1-tx)+(d>>k&255)*tx)*ty;q|=(int)Math.round(v)<<k;}
            return q;
        }
        /** Rounds the pixel steps of a Snip or crop outline (straight artwork edges stay exact). */
        void smoothEdge(boolean[] m){
            boolean full=true;for(boolean v:m)if(!v){full=false;break;}if(full)return;
            float[] f=new float[n];for(int i=0;i<n;i++)f[i]=m[i]?1:0;f=blur(f,.7);for(int i=0;i<n;i++)m[i]=f[i]>=.5f;
        }
        /** Excluded pixels take the average colour of nearby subject pixels, so cut-out edges stay clean. */
        void fillOutside(){
            int in=0;for(boolean v:valid)if(v)in++;
            if(in==0)throw new IllegalArgumentException("The Snip or crop leaves nothing to draw");
            if(in==n)return;
            float[] m=new float[n];for(int i=0;i<n;i++)m[i]=valid[i]?1:0;m=blur(m,2.5);
            for(int k=0;k<3;k++){
                double s=0;float[] v=lab[k],t=new float[n];for(int i=0;i<n;i++)if(valid[i]){s+=v[i];t[i]=v[i];}
                float mean=(float)(s/in);t=blur(t,2.5);
                for(int i=0;i<n;i++)if(!valid[i])v[i]=m[i]>.01f?t[i]/m[i]:mean;
            }
        }
        void levels(){
            float[] L=lab[0];int[] hist=new int[1001];int in=0;
            for(int i=0;i<n;i++)if(valid[i]){hist[(int)Math.max(0,Math.min(1000,L[i]*10))]++;in++;}
            float lo=quantile(hist,in,.02)/10f,hi=quantile(hist,in,.98)/10f;float span=Math.max(20,hi-lo);
            for(int i=0;i<n;i++)L[i]=Math.max(0,Math.min(100,6+(L[i]-lo)*90/span));
        }
        static int quantile(int[] hist,int total,double q){long t=(long)(total*q);int a=0;for(int i=0;i<hist.length;i++){a+=hist[i];if(a>t)return i;}return hist.length-1;}
        /** Value below which the share q of subject pixels lies. */
        float rank(float[] v,double q){
            float hi=1e-6f;for(int i=0;i<n;i++)if(valid[i])hi=Math.max(hi,v[i]);
            int[] hist=new int[4096];int in=0;for(int i=0;i<n;i++)if(valid[i]){hist[(int)Math.max(0,Math.min(4095,v[i]/hi*4095))]++;in++;}
            return quantile(hist,in,q)*hi/4095;
        }

        StyleKit.Result go(){
            if(o.kind<=COMIC_POP)comic();else if(o.kind<=PAINT_SWIRL)paint();else if(botanical(o.kind))botanicalSheets();else looks();
            out.summary=VinylStyleSuite.NAMES[VinylStyleSuite.COMIC_INK+o.kind]+" · "+out.layers.size()+(out.layers.size()==1?" sheet · ":" sheets · ")+
                pieces+" pieces · "+String.format(java.util.Locale.US,"%.1f",out.widthMm)+" mm";
            return out;
        }

        /** Build 591 looks (SignatureLooks). */
        void looks(){throw new IllegalStateException();}

        // ------------------------------------------------------------ comic ink
        void comic(){
            final int kind=o.kind;
            float[] x=lineArt(.75*u,48,.12),s=blur(lab[0],.9*u);
            boolean[] ink=new boolean[n];
            for(int i=0;i<n;i++)ink[i]=valid[i]&&(x[i]<.42f||s[i]<17);
            x=null;ink=finish(ink,valid,3*u);
            float[][] q=flat(2.2*u,30);q[0]=blur(q[0],.5);q[1]=blur(q[1],1.2);q[2]=blur(q[2],1.2);
            final int first=kind==COMIC_CLASSIC?0:1,tones=slots-1-first;int[] l=new int[n];float[][] c=null;
            if(o.even)shared(q[0],ink,tones,l);
            else if(kind==COMIC_CLASSIC){c=clusters(q,tones,1.6);assign(q,c,1.6,l);lighten(c);}
            else{float[] cut=new float[tones-1];for(int j=0;j<cut.length;j++)cut[j]=rank(q[0],.20+.62*(tones==2?.45:j/(double)Math.max(1,tones-2)));
                // cut[] ascends in lightness; label 0 is the lightest tone.
                for(int i=0;i<n;i++){int j=0;while(j<cut.length&&q[0][i]>cut[j])j++;l[i]=cut.length-j;}}
            q=null;l=clean(l,tones,9*u,.85*Math.max(.8,u));
            int[] col=colors(c);
            if(first==1&&cutOut)region(0,frame,col[0]);
            nested(l,tones,first,valid,col,null);
            ArrayList<float[]> dots=dots(ink,17,kind==COMIC_POP?56:44,(kind==COMIC_POP?3.1:2.5)*Math.max(.8,u),.2,.36);
            sheet(slots-1,ink,col[slots-1],dots);
        }
        /** Labels 0 (lightest) .. k-1: part equal shares, part equal steps, of the lightness outside the ink. */
        void shared(float[] t,boolean[] ink,int k,int[] l){
            float[] s=new float[n];int c=0;for(int i=0;i<n;i++)if(valid[i]&&!ink[i])s[c++]=t[i];
            if(c==0||k<2)return;Arrays.sort(s,0,c);float lo=s[c/50],hi=s[c-1-c/50];
            // A flat photo keeps equal steps: sharing it out would only amplify noise.
            double even=Math.min(.7,(hi-lo)/40.);float[] cut=new float[k-1];
            for(int j=1;j<k;j++)cut[j-1]=(float)(even*s[(int)((long)j*c/k)]+(1-even)*(hi-lo<4?lo-1:lo+(hi-lo)*j/k));
            for(int i=0;i<n;i++){int j=0;while(j<cut.length&&t[i]>cut[j])j++;l[i]=cut.length-j;}
        }
        void lighten(float[][] c){for(float[] v:c)v[0]=Math.min(96,v[0]*.86f+17);}
        /** Halftone dots on a 45 degree grid; every dot keeps a full weed gap to the ink and the edge. */
        ArrayList<float[]> dots(boolean[] ink,double lo,double hi,double pitchMm,double r0,double r1){
            ArrayList<float[]> list=new ArrayList<>();float[] t=blur(lab[0],1.2*u);
            double minR=Math.max(.36,min*.55),clear=gap+px;pitchMm=Math.max(pitchMm,2*minR+clear+.2);
            // Bounded sheet: at most ~4,000 dots at any size.
            pitchMm=Math.max(pitchMm,Math.sqrt(n*(double)px*px/4000));
            float[] d=distance(ink,true),e=distance(valid,false);
            double p=pitchMm/px,cs=Math.sqrt(.5);int R=(int)Math.ceil((w+h)/p);
            for(int a=-R;a<=R;a++){StyleKit.checkCancelled();for(int b=-R;b<=R;b++){
                double cx=w/2.+(a-b)*p*cs,cy=h/2.+(a+b)*p*cs;if(cx<3||cy<3||cx>w-4||cy>h-4)continue;
                int i=(int)cy*w+(int)cx;float T=t[i];if(!valid[i]||T>hi||T<lo)continue;
                double r=Math.max(minR,Math.min((pitchMm-clear)/2,pitchMm*(r0+(r1-r0)*(hi-T)/(hi-lo))))/px;
                if(Math.sqrt(d[i])<r+clear/px+1||Math.sqrt(e[i])<r+2||cx<r+2||cy<r+2||cx>w-r-2||cy>h-r-2)continue;
                float[] c=new float[40];for(int k=0;k<20;k++){double z=k*Math.PI/10;c[2*k]=(float)((cx+r*Math.cos(z))*px);c[2*k+1]=(float)((cy+r*Math.sin(z))*px);}
                list.add(c);}}
            return list;
        }

        // ------------------------------------------------------------ painted strokes
        void paint(){
            final boolean knife=o.kind==PAINT_KNIFE,swirl=o.kind==PAINT_SWIRL;final int k=slots;
            float[][] q=flat(1.2*u,20),c=clusters(q,k,.9),fl=flow(.8*u,2.6*u);float[] mag=fl[1],dir=fl[0];
            if(swirl){
                float mid=rank(mag,.5),hi=rank(mag,.85);double S=px/(24*u);
                for(int y=0;y<h;y++)for(int x=0;x<w;x++){int i=y*w+x;double X=x*S,Y=y*S;
                    double gx=Math.cos(X+.6*Math.sin(Y*1.3))+.6*Math.cos(X*.53+Y*.9+1),gy=-Math.sin(Y*1.1+.8*Math.cos(X*.8))+.6*Math.cos(X*.7-Y*.6);
                    double th=Math.atan2(gx,-gy),t=Math.max(0,Math.min(1,(mag[i]-mid*.6)/Math.max(1e-6,hi-mid*.6)));
                    dir[i]=(float)(.5*Math.atan2((1-t)*Math.sin(2*th)+t*Math.sin(2*dir[i]),(1-t)*Math.cos(2*th)+t*Math.cos(2*dir[i])));}
            }
            int[] l=new int[n];{float[][] b={blur(q[0],6*u),blur(q[1],6*u),blur(q[2],6*u)};assign(b,c,.9,l);}
            double[] W=knife?new double[]{12,7.5,3.6,2}:swirl?new double[]{5,3.6,2.4,1.6}:new double[]{8,4.6,2.7,1.6},
                LN=knife?new double[]{24,15,8,5}:swirl?new double[]{44,30,16,9}:new double[]{30,19,11,7},
                Q=knife?new double[]{0,.35,.72,.9}:new double[]{0,.25,.6,.86},J=swirl?new double[]{12,11,6,2}:new double[]{11,9,4,1.5};
            float[] sx=new float[61],sy=new float[61];
            for(int pass=0;pass<4;pass++){
                double wd=Math.max(W[pass]*u,Math.max(1.1,min*2))/px,ln=LN[pass]*u/px,step=wd*(pass==0?.62:.68),ds=ln/60;
                float[][] s={blur(q[0],wd*.26*px),blur(q[1],wd*.28*px),blur(q[2],wd*.28*px)};float thr=pass==0?-1:rank(mag,Q[pass]);
                int nx=(int)Math.ceil(w/step),ny=(int)Math.ceil(h/step);int[] order=new int[nx*ny];for(int i=0;i<order.length;i++)order[i]=i;
                for(int i=order.length-1;i>0;i--){int j=rnd.nextInt(i+1),t=order[i];order[i]=order[j];order[j]=t;}
                for(int z=0;z<order.length;z++){
                    if((z&255)==0)StyleKit.checkCancelled();
                    int x0=clamp((int)((order[z]%nx)*step+rnd.nextGaussian()*step*.35),w),y0=clamp((int)((order[z]/nx)*step+rnd.nextGaussian()*step*.35),h),i0=y0*w+x0;
                    double jitter=rnd.nextGaussian()*J[pass],seed=rnd.nextDouble()*9;
                    if(!valid[i0]||mag[i0]<thr)continue;
                    float L0=s[0][i0],A0=s[1][i0],B0=s[2][i0];int id=near(L0+(float)jitter,A0,B0,c,.9);
                    int lo=30,hh=30;sx[30]=x0;sy[30]=y0;
                    for(int sign=-1;sign<=1;sign+=2){double x=x0,y=y0,pa=dir[i0]+(sign<0?Math.PI:0);
                        for(int st=1;st<=30;st++){int xi=(int)x,yi=(int)y;if(x<0||y<0||xi>=w||yi>=h)break;int i=yi*w+xi;
                            if(st>1&&(!valid[i]||Math.abs(s[0][i]-L0)+.7*Math.hypot(s[1][i]-A0,s[2][i]-B0)>(pass==0?14:9)))break;
                            if(!knife){double t=dir[i]-pa;if(Math.cos(t)<0)t+=Math.PI;pa+=Math.atan2(Math.sin(t),Math.cos(t))*.4;}
                            x+=Math.cos(pa)*ds;y+=Math.sin(pa)*ds;sx[30+sign*st]=(float)x;sy[30+sign*st]=(float)y;if(sign<0)lo=30-st;else hh=30+st;}}
                    if(knife){
                        double a=dir[i0],hw=wd/2,ca=Math.cos(a),sa=Math.sin(a);float[] p=new float[24];
                        for(int e=0;e<6;e++){double f=e/5.,bx=sx[lo]+(sx[hh]-sx[lo])*f,by=sy[lo]+(sy[hh]-sy[lo])*f,m=hw*(1-.12*Math.sin(seed+f*5));
                            p[2*e]=(float)(bx-sa*m);p[2*e+1]=(float)(by+ca*m);p[22-2*e]=(float)(bx+sa*m);p[23-2*e]=(float)(by-ca*m);}
                        fill(p,l,id);
                    }else{
                        int N=Math.max(1,hh-lo);double skip=0;
                        for(int e=lo;e<=hh;e++){double tt=(e-lo)/(double)N,r=wd/2*Math.min(1,Math.min(.5+tt*3,.2+(1-tt)*2.4))*(1+.1*Math.sin(seed+tt*17));
                            if(e<hh&&skip>0){skip-=ds;continue;}disc(l,sx[e],sy[e],r,id);skip=Math.max(0,r*.3-ds);}
                    }
                }
            }
            q=null;fl=null;mag=null;dir=null;
            l=clean(l,k,(knife?7:4)*u,.4);
            if(!knife){ // round the stroke edges, then restore the cut limits
                float[] best=new float[n];Arrays.fill(best,-1);int[] sm=new int[n];
                for(int j=0;j<k;j++){float[] t=new float[n];for(int i=0;i<n;i++)t[i]=l[i]==j?1:0;t=blur(t,.4);for(int i=0;i<n;i++)if(t[i]>best[i]){best[i]=t[i];sm[i]=j;}}
                l=clean(sm,k,4*u,Math.max(.3,min*.5));
            }
            // The finest dark accents (eyes, lips, nostrils) are placed last, as a painter would.
            float[] x=lineArt(.8*u,46,.12),t=blur(lab[0],.6*u),a=blur(lab[1],.9*u),b=blur(lab[2],.9*u);boolean[] m=new boolean[n];
            for(int i=0;i<n;i++)m[i]=valid[i]&&x[i]<.36f;m=tidy(m,2.4*u);
            for(int i=0;i<n;i++)if(m[i])l[i]=Math.max(l[i],near(Math.min(t[i]-10,44),a[i],b[i],c,.35));
            nested(l,k,0,valid,colors(c),null);
        }


        // ------------------------------------------------------------ botanical
        boolean[] occupied,darkArea;private float[][] tb;private float[] stamp;
        void botanicalSheets(){
            final int k=slots;float[][] q=flat(1.0*u,16),c=clusters(q,k,1.2),fl=flow(.8*u,2*u);tb=new float[][]{blur(q[0],u),blur(q[1],u),blur(q[2],u)};
            float[] fine=blur(q[0],.7*u),wide=blur(q[0],6*u);darkArea=new boolean[n];
            for(int i=0;i<n;i++)darkArea[i]=!valid[i]||fine[i]<wide[i]-11||fine[i]<20;wide=null;
            darkArea=drop(open(darkArea,.35),2.5*u,true);for(int i=0;i<n;i++)darkArea[i]|=!valid[i];
            occupied=new boolean[n];float hi=rank(fl[1],.93),lo=rank(fl[1],.3);
            int[] col=colors(c);
            region(0,valid,col[0]);
            @SuppressWarnings("unchecked") ArrayList<float[]>[] loops=new ArrayList[k];for(int j=0;j<k;j++)loops[j]=new ArrayList<>();
            motifs(c,fl,hi,lo,loops);
            for(int j=1;j<k;j++)sheet(j,null,col[j],loops[j]);
        }
        void motifs(float[][] c,float[][] fl,float hi,float lo,ArrayList<float[]>[] loops){
            final boolean blossom=o.kind==BOT_BLOSSOM;final double least=Math.max(2.6,min*5);
            double[] len=blossom?new double[]{17,13,10,7.4,5.4,3.8}:new double[]{14,10,7.4,5.6,4.3,3.3};
            final double g=gap+1.3*px;
            for(int pass=0;pass<len.length;pass++){
                double L=Math.max(len[pass]*u,least+.2*(len.length-1-pass));int tries=(int)(n*(double)px*px/(L*L)*(pass<2?16:22));
                for(int t=0;t<tries;t++){
                    if((t&1023)==0)StyleKit.checkCancelled();
                    int x=rnd.nextInt(w),y=rnd.nextInt(h),i=y*w+x;double turn=rnd.nextGaussian()*.22,fat=rnd.nextDouble();int pick=rnd.nextInt(6);
                    if(occupied[i]||darkArea[i])continue;
                    double e=Math.max(0,Math.min(1,(fl[1][i]-lo)/Math.max(1e-6f,hi-lo)));if(pass<3&&e>.5-.16*pass)continue;
                    int id=near(tb[0][i],tb[1][i],tb[2][i],c,1.2);if(id==0)continue;
                    boolean flower=blossom?pass<5||pick>1:pass<3&&tb[0][i]>58&&pick<2;double th=fl[0][i]+turn;
                    int petals=flower?blossom?new int[]{5,6,8,5,6,5}[pass<2?pick:pick%2]:5:0;
                    float[] body=flower?flower(x,y,th,L/2,petals,0):leaf(x,y,th,L,L*(.2+.05*fat),0),
                        halo=flower?flower(x,y,th,L/2,petals,g):leaf(x,y,th,L,L*(.2+.05*fat),g);
                    if(!free(body,halo,tb[0][i],pass<2?18:14))continue;
                    fillMask(body,occupied);loops[id].add(mm(body));
                    double r=L*(blossom?.085:.08);if(flower&&r>=Math.max(.45,gap*.6))loops[id].add(mm(circle(x,y,r/px)));
                    pieces++;
                }
            }
        }
        float[] circle(double x,double y,double r){float[] p=new float[24];for(int i=0;i<12;i++){double a=-i*Math.PI/6;p[2*i]=(float)(x+r*Math.cos(a));p[2*i+1]=(float)(y+r*Math.sin(a));}return p;}
        /** Leaf outline in grid units; blunt tips keep the cut minimum. {@code grow} offsets the outline (mm). */
        float[] leaf(double x,double y,double th,double L,double hw,double grow){
            final int k=11;float[] p=new float[4*k];double tip=min*.55,ca=Math.cos(th),sa=Math.sin(th);
            for(int i=0;i<k;i++){double f=i/(k-1.),z=.5-.5*Math.cos(Math.PI*f),s=Math.max(tip*(i==0||i==k-1?.55:1),hw*Math.pow(Math.sin(Math.PI*Math.pow(z,.8)),.85))+grow,
                    a=(z-.5)*(L+2*grow);
                p[2*i]=(float)(x+(a*ca-s*sa)/px);p[2*i+1]=(float)(y+(a*sa+s*ca)/px);int j=2*k-1-i;p[2*j]=(float)(x+(a*ca+s*sa)/px);p[2*j+1]=(float)(y+(a*sa-s*ca)/px);}
            return p;
        }
        float[] flower(double x,double y,double th,double R,int petals,double grow){
            // The notch between two petals gets a floor wider than the weed gap, so no blade has to turn inside it.
            double half=.68*gap/(R*.583);while(petals>4&&petals*.5*half>.62)petals--;
            final double floor=Math.sin(Math.min(1.1,petals*.5*half));
            int k=petals*12;float[] p=new float[2*k];double[] r=new double[k];
            for(int i=0;i<k;i++){double c=Math.max(floor,Math.abs(Math.cos(petals*Math.PI*i/k))),z=(c-floor)/(1-floor);r[i]=R*.94*(.62+.38*Math.pow(z,.75));}
            if(grow>0){ // exact distance from the outline, also beside steep petal sides (a radial offset is too small there)
                double[] q=new double[k];
                for(int i=0;i<k;i++)for(int d=-9;d<=9;d++){double rj=r[(i+d+k)%k],a=d*2*Math.PI/k,s=rj*Math.sin(a);if(Math.abs(s)<=grow)q[i]=Math.max(q[i],rj*Math.cos(a)+Math.sqrt(grow*grow-s*s));}
                r=q;
            }
            for(int i=0;i<k;i++){double a=i*2*Math.PI/k+th;p[2*i]=(float)(x+r[i]/px*Math.cos(a));p[2*i+1]=(float)(y+r[i]/px*Math.sin(a));}
            return p;
        }
        float[] mm(float[] p){float[] q=new float[p.length];for(int i=0;i<p.length;i++)q[i]=p[i]*px;return q;}
        boolean free(float[] body,float[] halo,float L0,double tol){
            for(int i=0;i<body.length;i+=2)if(body[i]<1.5f||body[i+1]<1.5f||body[i]>w-1.5f||body[i+1]>h-1.5f)return false;
            return scan(body,(y,a,b)->{int s=y*w;for(int x=a;x<b;x++){int j=s+x;if(darkArea[j]||occupied[j]||Math.abs(tb[0][j]-L0)>tol)return false;}return true;})&&
                scan(halo,(y,a,b)->{int s=y*w;for(int x=a;x<b;x++)if(occupied[s+x])return false;return true;});
        }
        // ------------------------------------------------------------ sheets
        int[] colors(float[][] c){
            int[] out=new int[slots];
            if(o.palette!=null&&o.palette.length>0){for(int i=0;i<slots;i++)out[i]=o.palette[Math.min(i,o.palette.length-1)];return out;}
            int[] design=designPalette(o.kind,slots);if(design!=null)return design;
            boolean bot=botanical(o.kind);double sat=o.kind==PAINT_SWIRL?1.45:o.kind==PAINT_BRUSH||o.kind==PAINT_KNIFE?1.25:1.35;
            Arrays.fill(out,INK);if(bot)c[0][0]=Math.min(c[0][0],14);
            for(int j=0;j<c.length;j++)out[j]=rgb(c[j][0],(float)(c[j][1]*sat),(float)(c[j][2]*sat));return out;
        }
        /** Sheets first..first+k-1: sheet j covers every label of rank j or higher. */
        void nested(int[] l,int k,int first,boolean[] area,int[] col,ArrayList<float[]> extra){
            for(int j=0;j<k;j++){StyleKit.checkCancelled();
                if(j==0){region(first,area,col[first]);continue;}
                boolean[] m=new boolean[n];boolean any=false;for(int i=0;i<n;i++)if(area[i]&&l[i]>=j)any=m[i]=true;
                if(any)sheet(first+j,finish(m,area,3*u),col[first+j],extra);}
        }
        void region(int slot,boolean[] m,int color){
            boolean full=true;for(boolean v:m)if(!v){full=false;break;}
            if(!full){sheet(slot,condition(m.clone(),m),color,null);return;}
            StyleKit.Layer layer=new StyleKit.Layer("signature-vinyl-"+(slot+1),color);
            layer.loops.add(new float[]{0,0,out.widthMm,0,out.widthMm,out.heightMm,0,out.heightMm});out.layers.add(layer);pieces++;
        }
        void sheet(int slot,boolean[] m,int color,List<float[]> extra){
            StyleKit.Layer layer=new StyleKit.Layer("signature-vinyl-"+(slot+1),color);
            if(m!=null){byte[] b=new byte[n];for(int i=0;i<n;i++)b[i]=(byte)(m[i]?1:0);
                for(float[] p:PopPosterEngine.vectorize(b,w,h)){for(int i=0;i<p.length;i++)p[i]*=px;layer.loops.add(p);if(PopPosterEngine.area(p)>0)pieces++;}}
            if(extra!=null&&!extra.isEmpty()){layer.loops.addAll(extra);if(!botanical(o.kind))pieces+=extra.size();}
            if(!layer.loops.isEmpty())out.layers.add(layer);
        }
        boolean[] condition(boolean[] m,boolean[] area){return condition(m,area,true);}
        /** One traced sheet: the physical limits first, then whole specks and pinholes below {@code area} mm2. */
        boolean[] finish(boolean[] m,boolean[] region,double area){
            m=o.draft?tidy(m,area):drop(condition(m,region),area,true);
            // Fill only holes that lie inside the region (never the excluded outside).
            int[] l=components(m,false),a=areas(l);double lim=area*.6/px/px;boolean[] out=new boolean[a.length];
            if(region!=null)for(int i=0;i<n;i++)if(!region[i]&&l[i]>0)out[l[i]]=true;
            for(int i=0;i<n;i++)if(l[i]>0&&a[l[i]]<lim&&!out[l[i]])m[i]=true;
            return m;
        }
        /** Final physical limits: weed gap, then cut minimum, then pinches (see CutMaskConditioner). */
        boolean[] condition(boolean[] m,boolean[] area,boolean opening){
            if(o.draft)return m;
            int close=Math.max(1,(int)Math.ceil((gap*.5f+.07f)/px)),open=Math.max(1,(int)Math.ceil((min*.5f+.08f)/px));
            CutMaskConditioner.condition(m,area,w,h,px,close,opening?open:0,false,min,gap,work);return m;
        }

        // ------------------------------------------------------------ masks
        boolean[] tidy(boolean[] m,double area){m=close(m,Math.max(.25,gap*.5));m=open(m,Math.max(.3,min*.5));m=drop(m,area,true);return drop(m,area*.6,false);}
        int cells(double mm){return Math.max(1,(int)Math.round(mm/px));}
        boolean[] morph(boolean[] m,int r,boolean grow){boolean[] d=new boolean[n];BinaryMorphology.apply(m,d,w,h,r,false,grow);return d;}
        boolean[] open(boolean[] m,double mm){int r=cells(mm);return morph(morph(m,r,false),r,true);}
        boolean[] close(boolean[] m,double mm){int r=cells(mm);return morph(morph(m,r,true),r,false);}
        int count;
        int[] components(boolean[] m,boolean value){
            int[] l=new int[n],st=new int[256];int c=0;
            for(int s=0;s<n;s++)if(m[s]==value&&l[s]==0){c++;int t=0;st[t++]=s;l[s]=c;
                while(t>0){int p=st[--t],x=p%w;if(t+4>st.length)st=Arrays.copyOf(st,st.length*2);
                    if(x>0&&m[p-1]==value&&l[p-1]==0){l[p-1]=c;st[t++]=p-1;}if(x<w-1&&m[p+1]==value&&l[p+1]==0){l[p+1]=c;st[t++]=p+1;}
                    if(p>=w&&m[p-w]==value&&l[p-w]==0){l[p-w]=c;st[t++]=p-w;}if(p+w<n&&m[p+w]==value&&l[p+w]==0){l[p+w]=c;st[t++]=p+w;}}}
            count=c;StyleKit.checkCancelled();return l;
        }
        int[] areas(int[] l){int[] a=new int[count+1];for(int v:l)if(v>0)a[v]++;return a;}
        boolean[] drop(boolean[] m,double mm2,boolean value){int[] l=components(m,value),a=areas(l);double lim=mm2/px/px;for(int i=0;i<n;i++)if(l[i]>0&&a[l[i]]<lim)m[i]=!value;return m;}
        /** Label map with every region at least 2 x radius wide; removed cells join the nearest survivor. */
        int[] clean(int[] l,int k,double area,double radius){
            int[] r=new int[n];Arrays.fill(r,-1);boolean[] m=new boolean[n];int[] queue=new int[n];int tail=0;
            for(int c=0;c<k;c++){int cnt=0;for(int i=0;i<n;i++)if(m[i]=l[i]==c)cnt++;if(cnt==0)continue;boolean[] s=drop(open(m,radius),area,true);for(int i=0;i<n;i++)if(s[i])r[i]=c;}
            for(int i=0;i<n;i++)if(r[i]>=0)queue[tail++]=i;if(tail==0)return l;
            for(int head=0;head<tail;head++){int p=queue[head],x=p%w,c=r[p];
                if(x>0&&r[p-1]<0){r[p-1]=c;queue[tail++]=p-1;}if(x<w-1&&r[p+1]<0){r[p+1]=c;queue[tail++]=p+1;}
                if(p>=w&&r[p-w]<0){r[p-w]=c;queue[tail++]=p-w;}if(p+w<n&&r[p+w]<0){r[p+w]=c;queue[tail++]=p+w;}}
            return r;
        }
        /** Squared distance in cells to the nearest cell equal to {@code value} (exact, two passes). */
        float[] distance(boolean[] m,boolean value){
            float[] d=new float[n];
            ParallelGeometry.forRange(w,h,(a,b)->{for(int x=a;x<b;x++){float g=1e5f;for(int y=0;y<h;y++){g=m[y*w+x]==value?0:g+1;d[y*w+x]=g;}g=1e5f;for(int y=h-1;y>=0;y--){g=m[y*w+x]==value?0:g+1;if(g<d[y*w+x])d[y*w+x]=g;}}});
            ParallelGeometry.forRange(h,w*4L,(from,to)->{double[] g=new double[w],z=new double[w+1];int[] q=new int[w];
                for(int y=from;y<to;y++){int s=y*w;for(int x=0;x<w;x++){double t=d[s+x];g[x]=t*t;}int k=0;q[0]=0;z[0]=-1e20;z[1]=1e20;
                    for(int i=1;i<w;i++){double v;while(true){int p=q[k];v=(g[i]+(double)i*i-g[p]-(double)p*p)/(2.*(i-p));if(v<=z[k]&&k>0)k--;else break;}
                        if(v<=z[k]){q[k]=i;z[k+1]=1e20;}else{k++;q[k]=i;z[k]=v;z[k+1]=1e20;}}
                    k=0;for(int x=0;x<w;x++){while(z[k+1]<x)k++;d[s+x]=(float)((double)(x-q[k])*(x-q[k])+g[q[k]]);}}});
            StyleKit.checkCancelled();return d;
        }

        // ------------------------------------------------------------ drawing on the grid
        interface Span{boolean row(int y,int from,int to);}
        /** Even-odd scan of a simple polygon; stops early (false) when the span callback does. */
        boolean scan(float[] p,Span span){
            float lo=Float.MAX_VALUE,hi=-Float.MAX_VALUE;for(int i=1;i<p.length;i+=2){lo=Math.min(lo,p[i]);hi=Math.max(hi,p[i]);}
            float[] xs=stamp==null||stamp.length<p.length?stamp=new float[Math.max(64,p.length)]:stamp;
            for(int y=Math.max(0,(int)Math.ceil(lo-.5f));y<=Math.min(h-1,(int)Math.floor(hi-.5f));y++){float c=y+.5f;int k=0;
                for(int i=0,j=p.length-2;i<p.length;j=i,i+=2){float a=p[j+1],b=p[i+1];if((a<=c)!=(b<=c))xs[k++]=p[j]+(c-a)*(p[i]-p[j])/(b-a);}
                Arrays.sort(xs,0,k);for(int i=0;i+1<k;i+=2){int a=Math.max(0,(int)Math.ceil(xs[i]-.5f)),b=Math.min(w,(int)Math.floor(xs[i+1]-.5f)+1);if(a<b&&!span.row(y,a,b))return false;}}
            return true;
        }
        void fill(float[] p,int[] l,int id){scan(p,(y,a,b)->{Arrays.fill(l,y*w+a,y*w+b,id);return true;});}
        void fillMask(float[] p,boolean[] m){scan(p,(y,a,b)->{Arrays.fill(m,y*w+a,y*w+b,true);return true;});}
        void disc(int[] l,double x,double y,double r,int id){for(int yy=Math.max(0,(int)Math.ceil(y-r-.5));yy<=Math.min(h-1,(int)Math.floor(y+r-.5));yy++){double d=yy+.5-y,s=Math.sqrt(Math.max(0,r*r-d*d));int a=Math.max(0,(int)Math.ceil(x-s-.5)),b=Math.min(w,(int)Math.floor(x+s-.5)+1);if(a<b)Arrays.fill(l,yy*w+a,yy*w+b,id);}}
        static int clamp(int i,int n){return i<0?0:i>=n?n-1:i;}

        // ------------------------------------------------------------ image fields
        /** Three box passes approximating a Gaussian of the given sigma (mm). */
        float[] blur(float[] a,double mm){
            double s=mm/px;if(s<.35)return a.clone();int r=Math.max(1,(int)Math.round((Math.sqrt(4*s*s+1)-1)/2));float[] c=a,t=new float[n],d=new float[n];
            for(int k=0;k<3;k++){final float[] in=c,mid=t,to=d;
                ParallelGeometry.forRange(h,w,(from,end)->{for(int y=from;y<end;y++){int o0=y*w;double v=0;for(int i=-r;i<=r;i++)v+=in[o0+clamp(i,w)];for(int x=0;x<w;x++){mid[o0+x]=(float)(v/(2*r+1));v+=in[o0+clamp(x+r+1,w)]-in[o0+clamp(x-r,w)];}}});
                // Column pass by rows of running sums: cache friendly.
                ParallelGeometry.forRange(w,h,(from,end)->{double[] v=new double[end-from];for(int i=-r;i<=r;i++){int s0=clamp(i,h)*w;for(int x=from;x<end;x++)v[x-from]+=mid[s0+x];}
                    for(int y=0;y<h;y++){int o0=y*w,p=clamp(y+r+1,h)*w,q=clamp(y-r,h)*w;for(int x=from;x<end;x++){to[o0+x]=(float)(v[x-from]/(2*r+1));v[x-from]+=mid[p+x]-mid[q+x];}}});
                c=d;if(k==0)d=new float[n];else{float[] z=in;d=z;}
            }
            StyleKit.checkCancelled();return c;
        }
        /** Guided filter steered by lightness: flat areas, kept edges. */
        float[][] flat(double mm,double eps){
            float[] I=lab[0],mi=blur(I,mm),t=new float[n];for(int i=0;i<n;i++)t[i]=I[i]*I[i];float[] v=blur(t,mm);for(int i=0;i<n;i++)v[i]-=mi[i]*mi[i];float[][] r=new float[3][];
            for(int k=0;k<3;k++){float[] p=lab[k],mp=k==0?mi:blur(p,mm);for(int i=0;i<n;i++)t[i]=I[i]*p[i];float[] a=blur(t,mm),b=new float[n];
                for(int i=0;i<n;i++){float s=(float)((a[i]-mi[i]*mp[i])/(v[i]+eps));a[i]=s;b[i]=mp[i]-s*mi[i];}a=blur(a,mm);b=blur(b,mm);for(int i=0;i<n;i++)b[i]+=a[i]*I[i];r[k]=b;}
            return r;
        }
        float[] lineArt(double mm,double eps,double phi){
            float[] I=lab[0],m=blur(I,.7*u),t=new float[n];for(int i=0;i<n;i++)t[i]=I[i]*I[i];float[] v=blur(t,.7*u),b=t;
            for(int i=0;i<n;i++){float var=v[i]-m[i]*m[i],a=var/(var+12);v[i]=a;b[i]=m[i]*(1-a);}v=blur(v,.7*u);b=blur(b,.7*u);for(int i=0;i<n;i++)b[i]+=v[i]*I[i];
            return ink(b,mm,17,eps,phi);
        }
        /** Extended difference of Gaussians: below 1 on lines and in deep shadow. */
        float[] ink(float[] L,double mm,double p,double eps,double phi){float[] a=blur(L,mm),b=blur(L,1.6*mm);for(int i=0;i<n;i++){double d=(1+p)*a[i]-p*b[i];a[i]=(float)(d>=eps?1:1+Math.tanh(phi*(d-eps)));}return a;}
        /** Direction along the edges and edge strength (smoothed structure tensor). */
        float[][] flow(double s1,double s2){
            float[] g=blur(lab[0],s1),a=new float[n],b=new float[n],c=new float[n];
            for(int y=1;y<h-1;y++)for(int x=1;x<w-1;x++){int i=y*w+x;float gx=g[i+1]-g[i-1],gy=g[i+w]-g[i-w];a[i]=gx*gx;b[i]=gx*gy;c[i]=gy*gy;}
            a=blur(a,s2);b=blur(b,s2);c=blur(c,s2);
            for(int i=0;i<n;i++){float th=(float)(.5*Math.atan2(2*b[i],a[i]-c[i])+Math.PI/2),m=(float)Math.sqrt(Math.max(0,a[i]+c[i]));a[i]=th;b[i]=m;}
            return new float[][]{a,b};
        }
        /** Photo colours in Lab. Comic and Painted run light to dark, Botanical dark to light (slot order). */
        float[][] clusters(float[][] q,int k,double chroma){
            int N=6000;Random r=new Random(7);float[][] s=new float[N][3];for(int i=0;i<N;i++){int j=r.nextInt(n);for(int t=0;t<64&&!valid[j];t++)j=r.nextInt(n);for(int c=0;c<3;c++)s[i][c]=q[c][j];}
            Arrays.sort(s,(a,b)->Float.compare(a[0],b[0]));float[][] c=new float[k][];for(int i=0;i<k;i++)c[i]=s[(2*i+1)*N/(2*k)].clone();
            for(int it=0;it<25;it++){double[][] a=new double[k][4];for(float[] p:s){int b=near(p[0],p[1],p[2],c,chroma);for(int j=0;j<3;j++)a[b][j]+=p[j];a[b][3]++;}
                for(int i=0;i<k;i++)if(a[i][3]>0)for(int j=0;j<3;j++)c[i][j]=(float)(a[i][j]/a[i][3]);}
            boolean dark=botanical(o.kind);Arrays.sort(c,(a,b)->dark?Float.compare(a[0],b[0]):Float.compare(b[0],a[0]));return c;
        }
        void assign(float[][] q,float[][] c,double chroma,int[] l){ParallelGeometry.forRange(h,w*(long)c.length,(from,to)->{for(int i=from*w;i<to*w;i++)l[i]=near(q[0][i],q[1][i],q[2][i],c,chroma);});}
        static int near(float L,float a,float b,float[][] c,double chroma){int k=0;double m=1e18;for(int i=0;i<c.length;i++){double x=L-c[i][0],y=a-c[i][1],z=b-c[i][2],d=x*x+chroma*(y*y+z*z);if(d<m){m=d;k=i;}}return k;}
    }

    // ---------------------------------------------------------------- colour (CIE Lab, 0..100)
    private static final float[] LIN=new float[256];
    static{for(int i=0;i<256;i++){double c=i/255.;LIN[i]=(float)(c<=.04045?c/12.92:Math.pow((c+.055)/1.055,2.4));}}
    private static double f(double t){return t>.008856?Math.cbrt(t):7.787*t+16/116.;}
    private static void lab(int p,float[][] out,int i){
        double r=LIN[p>>16&255],g=LIN[p>>8&255],b=LIN[p&255],x=f((.4124*r+.3576*g+.1805*b)/.95047),y=f(.2126*r+.7152*g+.0722*b),z=f((.0193*r+.1192*g+.9505*b)/1.08883);
        out[0][i]=(float)(116*y-16);out[1][i]=(float)(500*(x-y));out[2][i]=(float)(200*(y-z));
    }
    private static double inv(double t){return t*t*t>.008856?t*t*t:(t-16/116.)/7.787;}
    private static int channel(double c){c=c<=.0031308?12.92*c:1.055*Math.pow(c,1/2.4)-.055;return (int)Math.max(0,Math.min(255,Math.round(c*255)));}
    static int rgb(float L,float a,float b){double y=(L+16)/116,x=inv(y+a/500)*.95047,z=inv(y-b/200)*1.08883;y=inv(y);
        return 0xff000000|channel(3.2406*x-1.5372*y-.4986*z)<<16|channel(-.9689*x+1.8758*y+.0415*z)<<8|channel(.0557*x-.204*y+1.057*z);}
}
