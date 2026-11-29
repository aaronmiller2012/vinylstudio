package com.halftonestudio;

import java.util.Arrays;
import java.util.concurrent.CancellationException;

/**
 * Mask-aware photographic analysis for the maze engines. Android-free; all lengths in mm.
 *
 * <p>Two domains are kept apart (build 570):
 * <ul><li>the <b>analysis domain</b>: every opaque pixel of the prepared photograph. Filters are
 * normalised convolutions over this mask, so a Snip edge, a circle crop or a transparent background
 * never leaks false luminance or false edges into the photo;</li>
 * <li>the <b>geometry domain</b>: the pixels that may hold vinyl (crop ∧ Snip ∧ alpha ≥ 128),
 * cleaned by a morphological close/open at the cutter's gap and width floors and stored as a
 * signed distance field. Maze passages are generated inside it; nothing is clipped afterwards.</li></ul>
 */
final class MazeImageField {
    /** Geometry-domain grid (full prepared-photo resolution). */
    final int w,h;
    /** Millimetres per domain pixel. */
    final double px;
    /** Tone-analysis grid (about pitch/5 per pixel): every photographic field below lives on it. */
    final int tw,th;final double tpx;
    final double widthMm,heightMm;
    /** True when the geometry domain is the whole artwork rectangle (exact analytic SDF). */
    final boolean rectangular;
    /** Perceptual lightness 0..1 after mask-aware smoothing, local-contrast lift and auto levels. */
    final float[] light;
    /** Unsmoothed (pitch-anti-aliased) lightness used for edge strength. */
    final float[] base;
    /** Unit isophote tangent (direction of contours) and its coherence 0..1. */
    final float[] tx,ty,coherence;
    /** Edge / feature importance 0..1 (97th percentile → 1). */
    final float[] importance;
    /** Signed distance to the geometry domain in mm, negative inside. */
    final float[] sdf;
    /** Non-artwork pixels connected to the image border (null when the domain is the full rectangle). */
    final boolean[] outer;
    final double domainAreaMm2;
    final int domainPixels;

    private static void cancel(){if(Thread.currentThread().isInterrupted()||ParallelGeometry.cancelled())throw new CancellationException("Maze cancelled");}

    /**
     * @param pitchMm nominal lattice spacing; sets the anti-alias and local-contrast scales
     * @param contrast local contrast lift 0..1.5 (0 = none)
     * @param wallMm,gapMm physical floors used to clean the geometry domain
     */
    MazeImageField(int[] img,int w,int h,boolean[] allowed,double widthMm,double pitchMm,double contrast,double wallMm,double gapMm){
        this.w=w;this.h=h;this.widthMm=widthMm;this.heightMm=widthMm*h/w;px=widthMm/w;
        int n=w*h;boolean[] dom=new boolean[n];
        int domCount=0,opaque=0;
        for(int i=0;i<n;i++){
            if((i&16383)==0)cancel();
            int c=img[i];boolean visible=(c>>>24)>=128;
            boolean ok=visible&&(allowed==null||allowed[i]);
            dom[i]=ok;if(ok)domCount++;if(visible)opaque++;
        }
        // Tone grid: box-filtered (mask-weighted) down-sample to ~pitch/5, never finer than the photo.
        int f=Math.max(1,(int)Math.round(pitchMm/4/px));
        tw=Math.max(2,(w+f-1)/f);th=Math.max(2,(h+f-1)/f);tpx=px*f;int tn=tw*th;
        float[] lum=new float[tn],mask=new float[tn];boolean[] tdom=new boolean[tn];int tdomCount=0;
        {float[] acc=new float[tn];float[] cnt=new float[tn];int[] dc=new int[tn],all=new int[tn];
            for(int y=0;y<h;y++){if((y&63)==0)cancel();int ty=y/f;for(int x=0;x<w;x++){int i=y*w+x,t=ty*tw+x/f;all[t]++;
                int c=img[i];if((c>>>24)>=128||opaque==0){acc[t]+=opaque==0?1f:lightness(c);cnt[t]++;}if(dom[i])dc[t]++;}}
            for(int t=0;t<tn;t++){if(cnt[t]>0){lum[t]=acc[t]/cnt[t];mask[t]=Math.min(1f,cnt[t]/(float)all[t]*2f);}else lum[t]=1f;
                tdom[t]=dc[t]*2>=all[t];if(tdom[t])tdomCount++;}
            if(tdomCount==0){Arrays.fill(tdom,true);tdomCount=tn;}}
        int tdc=tdomCount;
        // Mask-aware filters: normalised convolution over the visible photo only.
        double aa=Math.max(.6,.42*pitchMm/tpx);
        float[] smooth=normalizedBlur(lum,mask,tw,th,(float)aa);
        float[] wide=normalizedBlur(lum,mask,tw,th,(float)Math.max(2,3.2*pitchMm/tpx));
        base=smooth;
        float[] lifted=new float[tn];
        for(int i=0;i<tn;i++)lifted[i]=(float)(smooth[i]+contrast*(smooth[i]-wide[i]));
        // Auto levels over the geometry domain (1st..99th percentile), so a dim or washed-out photo
        // uses the full physically achievable coverage range.
        float lo=percentile(lifted,tdom,tdc,.01f),hi=percentile(lifted,tdom,tdc,.99f);
        if(hi-lo<.08f){float mid=(hi+lo)/2;lo=mid-.04f;hi=mid+.04f;}
        light=new float[tn];for(int i=0;i<tn;i++)light[i]=clamp((lifted[i]-lo)/(hi-lo));
        // Gradients and structure tensor (orientation of contours, directional coherence).
        float[] gx=new float[tn],gy=new float[tn],mag=new float[tn];
        for(int y=0;y<th;y++){if((y&31)==0)cancel();for(int x=0;x<tw;x++){
            int i=y*tw+x;int xm=Math.max(0,x-1),xp=Math.min(tw-1,x+1),ym=Math.max(0,y-1),yp=Math.min(th-1,y+1);
            float dx=(smooth[y*tw+xp]-smooth[y*tw+xm])*.5f,dy=(smooth[yp*tw+x]-smooth[ym*tw+x])*.5f;
            if(mask[i]<.5f||mask[y*tw+xp]<.5f||mask[y*tw+xm]<.5f||mask[yp*tw+x]<.5f||mask[ym*tw+x]<.5f){dx=0;dy=0;}
            gx[i]=dx;gy[i]=dy;mag[i]=(float)Math.sqrt(dx*dx+dy*dy);
        }}
        float ts=(float)Math.max(1.5,2.2*pitchMm/tpx);
        float[] jxx=new float[tn],jxy=new float[tn],jyy=new float[tn];
        for(int i=0;i<tn;i++){jxx[i]=gx[i]*gx[i];jxy[i]=gx[i]*gy[i];jyy[i]=gy[i]*gy[i];}
        jxx=blur(jxx,tw,th,ts);jxy=blur(jxy,tw,th,ts);jyy=blur(jyy,tw,th,ts);
        tx=new float[tn];ty=new float[tn];coherence=new float[tn];
        for(int i=0;i<tn;i++){
            double a=jxx[i],b=jxy[i],d=jyy[i],tr=a+d,disc=Math.sqrt((a-d)*(a-d)+4*b*b);
            // Major eigenvector = gradient direction; contour tangent is perpendicular to it.
            double ang=.5*Math.atan2(2*b,a-d);
            tx[i]=(float)-Math.sin(ang);ty[i]=(float)Math.cos(ang);
            coherence[i]=tr>1e-9?(float)(disc/tr):0f;
        }
        float[] edge=blur(mag,tw,th,(float)Math.max(.8,.5*pitchMm/tpx));
        float top=percentile(edge,tdom,tdc,.97f);if(top<1e-5f)top=1e-5f;
        importance=new float[tn];for(int i=0;i<tn;i++)importance[i]=clamp(edge[i]/top);
        // Geometry domain: close tiny excluded specks (gap), open necks narrower than a wall.
        domainPixels=domCount;
        rectangular=domCount==n;
        if(rectangular){sdf=null;outer=null;domainAreaMm2=widthMm*heightMm;}
        else{
            // Radii of at least one analysis pixel: a sub-pixel opening would leave Snip/star tips that taper
            // below the cutter's minimum width.
            double close=Math.max(.5*gapMm,px)/px,open=Math.max(.75*wallMm,px)/px;
            float[] d=signedDistancePx(dom,w,h);
            boolean[] t=new boolean[n];
            for(int i=0;i<n;i++)t[i]=d[i]<=close;            // dilate
            d=signedDistancePx(t,w,h);for(int i=0;i<n;i++)t[i]=d[i]<=-close; // erode → closed
            d=signedDistancePx(t,w,h);for(int i=0;i<n;i++)t[i]=d[i]<=-open;  // erode
            d=signedDistancePx(t,w,h);for(int i=0;i<n;i++)t[i]=d[i]<=open;   // dilate → opened
            d=signedDistancePx(t,w,h);
            // A light blur removes the pixel staircase; the zero set moves by << one pixel.
            d=blur(d,w,h,.85f);
            // Cleaning may only REMOVE artwork: intersect with the raw mask (half-pixel tolerance), so the
            // close step can never put vinyl into an excluded Snip notch or transparent pixel.
            float[] raw=blur(signedDistancePx(dom,w,h),w,h,.85f);
            for(int i=0;i<n;i++)d[i]=Math.max(d[i],raw[i]-.5f);
            int kept=0;sdf=new float[n];for(int i=0;i<n;i++){sdf[i]=(float)(d[i]*px);if(d[i]<0)kept++;}
            domainAreaMm2=kept*px*px;
            // Outer exterior: non-artwork connected to the image border. Internal Snip holes are not "outside"
            // for an entrance; a maze is entered from the artwork's outer edge.
            outer=new boolean[n];int[] q=new int[n];int qt=0,qr=0;
            for(int x=0;x<w;x++){int a=x,b=(h-1)*w+x;if(sdf[a]>0&&!outer[a]){outer[a]=true;q[qt++]=a;}if(sdf[b]>0&&!outer[b]){outer[b]=true;q[qt++]=b;}}
            for(int y=0;y<h;y++){int a=y*w,b=y*w+w-1;if(sdf[a]>0&&!outer[a]){outer[a]=true;q[qt++]=a;}if(sdf[b]>0&&!outer[b]){outer[b]=true;q[qt++]=b;}}
            while(qr<qt){int v=q[qr++];int x=v%w,y=v/w;int[] nb={x>0?v-1:-1,x<w-1?v+1:-1,y>0?v-w:-1,y<h-1?v+w:-1};for(int u:nb)if(u>=0&&!outer[u]&&sdf[u]>0){outer[u]=true;q[qt++]=u;}}
        }
    }

    static float lightness(int c){
        double r=lin(((c>>16)&255)/255.),g=lin(((c>>8)&255)/255.),b=lin((c&255)/255.);
        double y=.2126*r+.7152*g+.0722*b;
        double l=y>0.008856?116*Math.cbrt(y)-16:903.3*y;
        return (float)(l/100.);
    }
    private static double lin(double v){return v<=.04045?v/12.92:Math.pow((v+.055)/1.055,2.4);}
    /** CIE L* (0..1) → relative luminance Y. */
    static double luminanceOf(double lstar){double l=lstar*100;return l>8?Math.pow((l+16)/116,3):l/903.3;}

    double sdfAt(double xMm,double yMm){
        if(rectangular){
            double dx=Math.max(-xMm,xMm-widthMm),dy=Math.max(-yMm,yMm-heightMm);
            double ox=Math.max(dx,0),oy=Math.max(dy,0);
            return Math.sqrt(ox*ox+oy*oy)+Math.min(Math.max(dx,dy),0);
        }
        double fx=xMm/px-.5,fy=yMm/px-.5;
        if(fx<-1||fy<-1||fx>w||fy>h){
            double cx=Math.max(0,Math.min(widthMm,xMm)),cy=Math.max(0,Math.min(heightMm,yMm));
            return Math.max(sample(sdf,cx/px-.5,cy/px-.5),0)+Math.hypot(xMm-cx,yMm-cy);
        }
        return sample(sdf,fx,fy);
    }
    /** True for points of the OUTER exterior (beyond the image, or non-artwork connected to its border). */
    boolean outerOutside(double x,double y){
        if(x<0||y<0||x>widthMm||y>heightMm)return true;
        if(rectangular)return false;
        int ix=Math.max(0,Math.min(w-1,(int)(x/px))),iy=Math.max(0,Math.min(h-1,(int)(y/px)));return outer[iy*w+ix];
    }
    /** Outward unit normal of the domain boundary near (x,y). */
    double[] outward(double x,double y){
        double e=Math.max(px,.05),dx=sdfAt(x+e,y)-sdfAt(x-e,y),dy=sdfAt(x,y+e)-sdfAt(x,y-e),l=Math.hypot(dx,dy);
        return l<1e-9?new double[]{-1,0}:new double[]{dx/l,dy/l};
    }
    double lightAt(double x,double y){return tsample(light,x/tpx-.5,y/tpx-.5);}
    double importanceAt(double x,double y){return tsample(importance,x/tpx-.5,y/tpx-.5);}
    double coherenceAt(double x,double y){return tsample(coherence,x/tpx-.5,y/tpx-.5);}
    double[] tangentAt(double x,double y){int i=tindex(x,y);return new double[]{tx[i],ty[i]};}
    int tindex(double x,double y){int ix=Math.max(0,Math.min(tw-1,(int)(x/tpx))),iy=Math.max(0,Math.min(th-1,(int)(y/tpx)));return iy*tw+ix;}
    private double tsample(float[] a,double fx,double fy){
        fx=Math.max(0,Math.min(tw-1,fx));fy=Math.max(0,Math.min(th-1,fy));
        int x0=(int)fx,y0=(int)fy,x1=Math.min(tw-1,x0+1),y1=Math.min(th-1,y0+1);double u=fx-x0,v=fy-y0;
        return (a[y0*tw+x0]*(1-u)+a[y0*tw+x1]*u)*(1-v)+(a[y1*tw+x0]*(1-u)+a[y1*tw+x1]*u)*v;
    }
    /** Mean lightness over a disc of radius r (mm), domain pixels only. */
    double meanLight(double cx,double cy,double r){
        int x0=Math.max(0,(int)((cx-r)/tpx)),x1=Math.min(tw-1,(int)((cx+r)/tpx)),y0=Math.max(0,(int)((cy-r)/tpx)),y1=Math.min(th-1,(int)((cy+r)/tpx));
        double s=0;int k=0;double r2=r*r;
        for(int y=y0;y<=y1;y++)for(int x=x0;x<=x1;x++){double dx=(x+.5)*tpx-cx,dy=(y+.5)*tpx-cy;if(dx*dx+dy*dy>r2)continue;s+=light[y*tw+x];k++;}
        return k==0?lightAt(cx,cy):s/k;
    }
    private double sample(float[] a,double fx,double fy){
        fx=Math.max(0,Math.min(w-1,fx));fy=Math.max(0,Math.min(h-1,fy));
        int x0=(int)fx,y0=(int)fy,x1=Math.min(w-1,x0+1),y1=Math.min(h-1,y0+1);double u=fx-x0,v=fy-y0;
        return (a[y0*w+x0]*(1-u)+a[y0*w+x1]*u)*(1-v)+(a[y1*w+x0]*(1-u)+a[y1*w+x1]*u)*v;
    }
    private static float clamp(double v){return (float)Math.max(0,Math.min(1,v));}
    private static float percentile(float[] v,boolean[] dom,int count,float q){
        if(count==0)return 0;float[] s=new float[count];int k=0;for(int i=0;i<v.length;i++)if(dom[i])s[k++]=v[i];
        Arrays.sort(s);return s[Math.max(0,Math.min(count-1,(int)(q*(count-1))))];
    }
    static float[] normalizedBlur(float[] v,float[] m,int w,int h,float sigma){
        float[] vm=new float[v.length];for(int i=0;i<v.length;i++)vm[i]=v[i]*m[i];
        float[] a=blur(vm,w,h,sigma),b=blur(m,w,h,sigma);
        for(int i=0;i<a.length;i++)a[i]=b[i]>1e-4f?a[i]/b[i]:v[i];
        return a;
    }
    /** Separable Gaussian with clamped edges (self-contained so the maze gate compiles alone). */
    static float[] blur(float[] a,int w,int h,float sigma){
        if(sigma<.3f)return a.clone();
        if(sigma>=2.5f)return boxBlur3(a,w,h,sigma);
        int r=Math.max(1,(int)Math.ceil(sigma*3));float[] k=new float[2*r+1];float sum=0;
        for(int i=-r;i<=r;i++){k[i+r]=(float)Math.exp(-(i*i)/(2*sigma*sigma));sum+=k[i+r];}
        for(int i=0;i<k.length;i++)k[i]/=sum;
        float[] t=new float[a.length],o=new float[a.length];
        for(int y=0;y<h;y++){if((y&31)==0)cancel();int row=y*w;for(int x=0;x<w;x++){float s=0;for(int j=-r;j<=r;j++){int xx=x+j;xx=xx<0?0:xx>=w?w-1:xx;s+=a[row+xx]*k[j+r];}t[row+x]=s;}}
        for(int y=0;y<h;y++){if((y&31)==0)cancel();int row=y*w;for(int j=-r;j<=r;j++){int yy=y+j;yy=yy<0?0:yy>=h?h-1:yy;float kw=k[j+r];int src=yy*w;for(int x=0;x<w;x++)o[row+x]+=t[src+x]*kw;}}
        return o;
    }
    /** Gaussian approximation by three box passes (O(1) per pixel; Wells 1986 radii). */
    static float[] boxBlur3(float[] a,int w,int h,float sigma){
        double wIdeal=Math.sqrt(12*sigma*sigma/3+1);int wl=(int)Math.floor(wIdeal);if(wl%2==0)wl--;int wu=wl+2;
        double mIdeal=(12*sigma*sigma-3*wl*wl-4*3*wl-3*3)/(-4*wl-4.0);int m=(int)Math.round(mIdeal);
        float[] cur=a.clone(),tmp=new float[a.length];
        for(int pass=0;pass<3;pass++){int r=((pass<m?wl:wu)-1)/2;boxH(cur,tmp,w,h,r);boxV(tmp,cur,w,h,r);}
        return cur;
    }
    private static void boxH(float[] src,float[] dst,int w,int h,int r){float inv=1f/(2*r+1);
        for(int y=0;y<h;y++){if((y&63)==0)cancel();int row=y*w;double acc=0;for(int k=-r;k<=r;k++)acc+=src[row+Math.max(0,Math.min(w-1,k))];
            for(int x=0;x<w;x++){dst[row+x]=(float)(acc*inv);acc+=src[row+Math.min(w-1,x+r+1)]-src[row+Math.max(0,x-r)];}}}
    private static void boxV(float[] src,float[] dst,int w,int h,int r){float inv=1f/(2*r+1);double[] acc=new double[w];
        for(int k=-r;k<=r;k++){int row=Math.max(0,Math.min(h-1,k))*w;for(int x=0;x<w;x++)acc[x]+=src[row+x];}
        for(int y=0;y<h;y++){if((y&63)==0)cancel();int row=y*w,add=Math.min(h-1,y+r+1)*w,sub=Math.max(0,y-r)*w;
            for(int x=0;x<w;x++){dst[row+x]=(float)(acc[x]*inv);acc[x]+=src[add+x]-src[sub+x];}}}
    /** Exact Euclidean signed distance in pixels (negative inside), Felzenszwalb–Huttenlocher. */
    static float[] signedDistancePx(boolean[] inside,int w,int h){
        float[] out=edt(inside,w,h,false),in=edt(inside,w,h,true),d=new float[w*h];
        for(int i=0;i<d.length;i++)d[i]=inside[i]?-(in[i]-.5f):(out[i]-.5f);
        return d;
    }
    /** Distance from each pixel to the nearest pixel whose inside flag != target (target pixels get >0). */
    private static float[] edt(boolean[] inside,int w,int h,boolean target){
        final double INF=1e20;int n=w*h;double[] f=new double[n];
        for(int i=0;i<n;i++)f[i]=inside[i]==target?INF:0;
        // Pixels outside the image count as outside the domain.
        double[] col=new double[h+2],d=new double[h+2];int[] v=new int[h+2];double[] z=new double[h+3];
        double[] tmp=new double[n];
        for(int x=0;x<w;x++){if((x&63)==0)cancel();
            int m=h+2;for(int y=0;y<h;y++)col[y+1]=f[y*w+x];col[0]=target?0:INF;col[m-1]=target?0:INF;
            dt1(col,m,d,v,z);for(int y=0;y<h;y++)tmp[y*w+x]=d[y+1];}
        double[] row=new double[w+2],dr=new double[w+2];int[] vr=new int[w+2];double[] zr=new double[w+3];
        float[] res=new float[n];
        for(int y=0;y<h;y++){if((y&63)==0)cancel();
            int m=w+2;for(int x=0;x<w;x++)row[x+1]=tmp[y*w+x];row[0]=target?0:INF;row[m-1]=target?0:INF;
            dt1(row,m,dr,vr,zr);for(int x=0;x<w;x++)res[y*w+x]=(float)Math.sqrt(dr[x+1]);}
        return res;
    }
    private static void dt1(double[] f,int n,double[] d,int[] v,double[] z){
        int k=0;v[0]=0;z[0]=-1e30;z[1]=1e30;
        for(int q=1;q<n;q++){
            double s=((f[q]+q*(double)q)-(f[v[k]]+v[k]*(double)v[k]))/(2.0*q-2.0*v[k]);
            while(s<=z[k]){k--;s=((f[q]+q*(double)q)-(f[v[k]]+v[k]*(double)v[k]))/(2.0*q-2.0*v[k]);}
            k++;v[k]=q;z[k]=s;z[k+1]=1e30;
        }
        k=0;for(int q=0;q<n;q++){while(z[k+1]<q)k++;d[q]=(q-v[k])*(double)(q-v[k])+f[v[k]];}
    }
}
