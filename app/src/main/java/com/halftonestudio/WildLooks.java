package com.halftonestudio;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Build 592: Dragon Scale, Leopard, Snakeskin, Sea Turtle, Tiger Stripe, Honeycomb. */
final class WildLooks extends SignatureLooks {
    /** Colour of each role, bottom to top; the last is the ink. */
    static final int[][] COLORS={
        {0xffeeb0,0xffb52e,0x7fdc9e,0xee5429,0x12986a,0x9a1c34,0x0b4d42,0x140c12},
        {0xfff0d0,0xffc94f,0xf59a3c,0xf4709a,0xb8433c,0xa81f5c,0x54204a,0x1a0d1a},
        {0xf6ecd2,0xf2c84b,0x35c1b4,0xef5a47,0x137a86,0xa01f3f,0x12405a,0x0d1218},
        {0xf4f0cf,0x9fe0cd,0xe3b04a,0x35a7a4,0xa8692a,0x176a7c,0x173f6b,0x0a1c2c},
        {0xfff6e4,0xffd592,0xc9b8f0,0xff9a2e,0x7d5bc4,0xe8551c,0x7a1c3e,0x130d16},
        {0xfff3c4,0xa9dcec,0xffd23c,0xffa51a,0xdc6d0c,0x9a4710,0x5c2608,0x1f0e06}};
    /** Merges {role, into} for each sheet removed below the full count, in order. */
    static final int[][][] MERGE={
        {{2,0},{5,6},{4,3},{1,0},{3,6}},
        {{5,6},{3,2},{1,0},{4,6},{2,6}},
        {{1,0},{5,6},{4,6},{2,3},{3,6}},
        {{1,0},{4,5},{6,5},{2,3},{3,5}},
        {{1,0},{5,3},{6,4},{2,0},{4,3}},
        {{1,0},{5,6},{4,3},{2,0},{3,6}}};
    WildLooks(int[] src,int sw,int sh,SignatureStylesEngine.Options o){super(src,sw,sh,o);}
    @Override void draw(){
        float[][] fl=flow(.8*u,3*u);dir=fl[0];float hi=rank(fl[1],.95);still=.06f*hi;mag=fl[1];
        det=blur(mag,2.2*u);float top=Math.max(1e-4f,rank(det,.95));for(int i=0;i<n;i++)det[i]=Math.min(1,det[i]/top);
        switch(look(o.kind)){
            case 0:dragon();break;
            case 1:leopard();break;
            case 2:snake();break;
            case 3:turtle();break;
            case 4:tiger();break;
            default:honey();
        }
    }

    // ------------------------------------------------------------ shared fields
    /** Edge direction and strength, and local detail 0 (calm) .. 1 (eyes, mouth, outlines). */
    private float[] dir,mag,det;private float still;
    static double ramp(double a,double b,double v){double t=Math.max(0,Math.min(1,(v-a)/(b-a)));return t*t*(3-2*t);}
    int at(double x,double y){return clamp((int)(y/px),h)*w+clamp((int)(x/px),w);}
    /**
     * Evenly packed seeds {x, y, r} in mm: wide apart in calm areas, close together near detail,
     * never more than about {@code most}.
     */
    double[][] seeds(double calm,double busy,int most,int relax){return seeds(calm,busy,most,relax,.12,.75);}
    double[][] seeds(double calm,double busy,int most,int relax,double lo,double hi){
        float[] r=new float[n];double want=0;
        for(int i=0;i<n;i++){r[i]=(float)(calm+(busy-calm)*ramp(lo,hi,det[i]));want+=.72*px*px/(r[i]*r[i]);}
        if(want>most){float k=(float)Math.sqrt(want/most);for(int i=0;i<n;i++)r[i]*=k;}
        int[] order=new int[n];for(int i=0;i<n;i++)order[i]=i;for(int i=n-1;i>0;i--){int j=rnd.nextInt(i+1),t=order[i];order[i]=order[j];order[j]=t;}
        boolean[] used=new boolean[n];List<double[]> l=new ArrayList<>();
        for(int i:order)if(!used[i]){double x=(i%w+.5)*px,y=(i/w+.5)*px;l.add(new double[]{x,y,r[i]});fillMask(place(CIRCLE,x,y,0,r[i]/.42,r[i]/.42),used);used[i]=true;if((l.size()&63)==0)StyleKit.checkCancelled();}
        double[][] s=l.toArray(new double[0][]);
        for(int q=0;q<relax;q++){int[] v=nearest(s);double[][] a=new double[s.length][3];
            for(int i=0;i<n;i++){double m=1/(r[i]*r[i]);double[] b=a[v[i]];b[0]+=m*(i%w+.5);b[1]+=m*(i/w+.5);b[2]+=m;}
            for(int k=0;k<s.length;k++)if(a[k][2]>0){s[k][0]=a[k][0]/a[k][2]*px;s[k][1]=a[k][1]/a[k][2]*px;s[k][2]=r[at(s[k][0],s[k][1])];}}
        return s;
    }
    /** Index of the nearest seed for every cell (two sweeps of vector propagation). */
    int[] nearest(double[][] s){
        int[] v=new int[n];Arrays.fill(v,-1);for(int k=0;k<s.length;k++)v[at(s[k][0],s[k][1])]=k;
        for(int pass=0;pass<2;pass++){StyleKit.checkCancelled();
            for(int y=0;y<h;y++){for(int x=0;x<w;x++){near(v,s,x,y,-1,0);near(v,s,x,y,-1,-1);near(v,s,x,y,0,-1);near(v,s,x,y,1,-1);}for(int x=w-1;x>=0;x--)near(v,s,x,y,1,0);}
            for(int y=h-1;y>=0;y--){for(int x=w-1;x>=0;x--){near(v,s,x,y,1,0);near(v,s,x,y,1,1);near(v,s,x,y,0,1);near(v,s,x,y,-1,1);}for(int x=0;x<w;x++)near(v,s,x,y,-1,0);}}
        return v;
    }
    private void near(int[] v,double[][] s,int x,int y,int dx,int dy){
        int X=x+dx,Y=y+dy;if(X<0||Y<0||X>=w||Y>=h)return;int i=y*w+x,b=v[Y*w+X],a=v[i];if(b<0||a==b)return;
        if(a<0||far(s[b],x,y)<far(s[a],x,y))v[i]=b;
    }
    private double far(double[] s,int x,int y){double a=(x+.5)*px-s[0],b=(y+.5)*px-s[1];return a*a+b*b;}
    /** Noise smeared along the edges of the photo, -.5 .. .5: a coat of short hair. */
    float[] fur(double lengthMm,double widthMm){
        float[] a=new float[n],b=new float[n];for(int y=0;y<h;y++)for(int x=0;x<w;x++)a[y*w+x]=(float)vn(x*px/widthMm,y*px/widthMm,77);
        final int k=8;final double st=lengthMm/k/2/px;
        ParallelGeometry.forRange(h,w*16L,(from,to)->{for(int y=from;y<to;y++)for(int x=0;x<w;x++){double sum=a[y*w+x];
            for(int sg=-1;sg<=1;sg+=2){double X=x,Y=y,p=dir[y*w+x]+(sg<0?Math.PI:0);for(int e=0;e<k;e++){X+=Math.cos(p)*st;Y+=Math.sin(p)*st;int i=clamp((int)Y,h)*w+clamp((int)X,w);sum+=a[i];double d=dir[i];if(Math.cos(d-p)<0)d+=Math.PI;p=d;}}
            b[y*w+x]=(float)((sum/(2*k+1)-.5)*2.2);}});
        StyleKit.checkCancelled();return b;
    }
    /** Drawn lines of the photo; broad shadows are hollowed out, so the pattern stays visible there. */
    boolean[] strokes(double mm,double thr,double area){
        boolean[] m=lines(mm,thr,area),in=drop(morph(m,cells(Math.max(1.5*u,line*1.2)),false),22*u*u,true);for(int i=0;i<n;i++)m[i]&=!in[i];return m;
    }
    /** The parts of the photo that carry its features, as a few large areas. */
    boolean[] zone(double from){float[] d=blur(det,3*u);boolean[] m=new boolean[n];for(int i=0;i<n;i++)m[i]=d[i]>from;boolean[] c=close(m,3.2*S);for(int i=0;i<n;i++)m[i]|=c[i];return drop(drop(m,900*S*S,false),120*S*S,true);}
    void poly(int id,double x,double y,double turn,double sx,double sy,double... p){fill(place(p,x,y,turn,sx,sy),role,id);}
    void inkPoly(double x,double y,double turn,double sx,double sy,double... p){fillMask(place(p,x,y,turn,sx,sy),ink);}
    void smudge(double[] s,double x,double y,double a,double sx,double sy,int id){scan(place(s,x,y,a,sx,sy),(yy,p,q)->{Arrays.fill(role,yy*w+p,yy*w+q,id);Arrays.fill(ink,yy*w+p,yy*w+q,false);return true;});}

    // ------------------------------------------------------------ dragon scale
    private static final double[] SCALE=curve(0,-.5,.05,-.36,.27,-.24,.29,.02,.30,.24,.18,.42,0,.42,-.18,.42,-.30,.24,-.29,.02,-.27,-.24,-.05,-.36,0,-.5);
    private static final double[] SHADE=curve(0,-.5,.05,-.36,.27,-.24,.29,.02,.30,.24,.18,.42,0,.42,0,.2,0,-.3,0,-.5);
    void dragon(){
        // Warm parts of the photo glow like embers, cool parts turn emerald.
        float[] warm=blur(lab[1],2.5*u),b=blur(lab[2],2.5*u),f=blur(T,.7*u);for(int i=0;i<n;i++)warm[i]=warm[i]+.6f*b[i]+200;float mid=rank(warm,.5);
        int[][] ember={{0,1},{1,3},{3,5},{5,6}},jade={{0,2},{2,4},{4,6},{6,7}};
        double net=line;double[][] s=seeds(Math.max(8.6*u,3.4*net),Math.max(3.6*u,3.3*net),1500,2);
        Arrays.sort(s,(p,q)->Double.compare(q[1],p[1]));Arrays.fill(role,0);
        // Codes while painting: hue * 8 + level * 2 + shaded half; 16 and 17 are the gems.
        for(double[] t:s){int i=at(t[0],t[1]);double a=dir[i];if(Math.sin(a)<0)a+=Math.PI;a=mag[i]<still?Math.PI:a+Math.PI/2;
            double wd=t[2]*2.15,ln=t[2]*2.55;boolean hot=warm[i]>mid;int c=(hot?0:8)+2*(3-step(T[i],4));
            fillMask(place(SCALE,t[0],t[1],a,wd+2*net/.58,ln+2*net/.92),ink);
            smudge(SCALE,t[0],t[1],a,wd,ln,c);fill(place(SHADE,t[0],t[1],a,wd,ln),role,c+1);
            if(t[2]>5.6*u)poly(hot?17:16,t[0],t[1],a,wd,ln,0,-.32,.075,-.17,0,-.02,-.075,-.17);
        }
        boolean[] k=strokes(.75,.3,5);
        for(int i=0;i<n;i++){int c=role[i];if(c>15){role[i]=c==16?1:2;continue;}
            int[] r=(c<8?ember:jade)[det[i]>.3?3-step(f[i],4):(c&7)/2];role[i]=r[c&1];if(role[i]==7){role[i]=6;}if(k[i]&&det[i]>.42)ink[i]=true;}
    }

    // ------------------------------------------------------------ leopard
    void leopard(){
        float[] fur=fur(8*u,1.1*u),t=blur(T,.7*u);boolean[] k=strokes(.8,.42,4);
        for(int i=0;i<n;i++){double v=t[i]+.24*fur[i];role[i]=v>.8?0:v>.55?1:v>.39?2:v>.33?3:v>.235?4:v>.14?5:6;ink[i]=k[i]||v<.03;}
        // Rosettes keep off eyes and the light parts of a face, where they would read as blemishes.
        boolean[] face=zone(.33),whole=zone(.24),used=new boolean[n];{float[] a=blur(T,2.5*u),b=blur(det,2*u);for(int i=0;i<n;i++)face[i]&=a[i]>.52||b[i]>.62;}
        double[][] s=seeds(Math.max(16.5*Math.sqrt(u),6*(min+gap)),Math.max(9.5*Math.sqrt(u),6*(min+gap)),600,3,.1,.7);
        for(double[] q:s){int i=at(q[0],q[1]);double tone=T[i],R=q[2]*(.44-.04*tone)*(.84+.26*rnd.nextDouble()),wd=Math.max(line,R*.4),a0=dir[i];int seed=(int)(q[0]*7+q[1]*131);
            boolean off=face[i];for(int e=0;e<8;e++)off|=face[at(q[0]+1.2*R*Math.cos(e*.7854),q[1]+1.2*R*Math.sin(e*.7854))];if(off)continue;fillMask(blob(q[0],q[1],R+wd*.6+slit,a0,seed),used);
            if(2*Math.PI*R<3*(slit+2.2*wd)){fillMask(blob(q[0],q[1],Math.max(line,R*.7),a0,seed),ink);continue;}
            fill(blob(q[0],q[1],R*.92,a0,seed),role,tone>.8?2:tone>.52?3:tone>.2?5:4);
            // A ring of three to five uneven dark patches around a warm heart.
            float[] ring=blob(q[0],q[1],R,a0,seed);int m=ring.length/2,cuts=Math.max(3,Math.min(5,(int)(2*Math.PI*R/(slit+3.2*wd))));double half=(slit+wd)/2,phase=hash(seed,1,5);
            for(int e=0;e<m;e++){double f=e/(double)m,near=9e9;for(int g=0;g<cuts;g++){double d=f-(g+phase+.4*(hash(seed,g,6)-.5))/cuts;d-=Math.rint(d);near=Math.min(near,Math.abs(d)*2*Math.PI*R);}
                if(near>half)inkDisc(ring[2*e],ring[2*e+1],Math.max(line,wd*(.7+.7*vn(f*7,seed%97,11)))/2/px);}
        }
        // Small solid spots between them.
        for(int z=0;z<9000;z++){if((z&1023)==0)StyleKit.checkCancelled();double x=rnd.nextDouble()*o.widthMm,y=rnd.nextDouble()*heightMm,R=Math.max(line*.8,(1.1+.8*rnd.nextDouble())*Math.sqrt(u));int i=at(x,y);
            if(used[i]||whole[i]||T[i]<.2||det[i]>.5)continue;boolean free=true;for(int e=0;e<8;e++){int j=at(x+R*Math.cos(e*.7854),y+R*Math.sin(e*.7854));free&=!used[j]&&!ink[j];}if(!free)continue;
            fillMask(blob(x,y,R,dir[i],z),ink);fillMask(blob(x,y,R+2.2*slit,dir[i],z),used);}
    }
    float[] blob(double x,double y,double r,double turn,int seed){
        int c=96;double[] p=new double[2*c];for(int i=0;i<c;i++){double a=i*2*Math.PI/c,z=r*(1+.5*(vn(2+1.5*Math.cos(a),2+1.5*Math.sin(a),seed)-.5));p[2*i]=z*1.08*Math.cos(a);p[2*i+1]=z*.93*Math.sin(a);}
        return place(p,x,y,turn,1,1);
    }

    // ------------------------------------------------------------ snakeskin
    void snake(){
        float[] t=blur(T,8*u),f=blur(T,.8*u);boolean[] zone=zone(.33);double a=Math.max(6*u,3.2*(line+slit*.6)),b=a*1.3,A=Math.max(6,Math.round(66*S/a))*a,B=A*1.3,cx=o.widthMm/2,cy=heightMm/2;
        boolean[] k=strokes(.8,.42,3);
        int[][] ground={{0,1,2,4,6},{0,0,2,4,4}},saddle={{1,3,3,5,5},{3,5,5,5,5}};int[] rim={0,0,1,1,2};
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){int i=y*w+x;double X=x*px-cx+10*S*(t[i]-.5),Y=y*px-cy+30*S*(t[i]-.5);
            double p=X/a+Y/b,q=X/a-Y/b;int m=(int)Math.floor(p),l=(int)Math.floor(q);double fp=p-m-.5,fq=q-l-.5;
            double gx=(m+l+1)*a/2,gy=(m-l)*b/2,U=gx/A+gy/B,V=gx/A-gy/B;U-=Math.floor(U)+.5;V-=Math.floor(V)+.5;double z=Math.max(Math.abs(U),Math.abs(V));
            boolean face=zone[i];int v=4-step(f[i]*1.05,5);int[] c=face||z>=.45?ground[m+l&1]:z<.26?saddle[m+l&1]:rim;
            double e=Math.pow(Math.pow(Math.abs(fp)*2,4)+Math.pow(Math.abs(fq)*2,4),.25);
            boolean net=(1-e)*a*.36<line*.42;
            // Near eyes and mouth the seams take the next darker colour, so the drawn lines stay legible; red seams carry the diamonds on.
            role[i]=face?net&&z<.26&&v<4?v<2?3:5:new int[]{0,1,2,4,6,6}[v+(net?1:0)]:c[v];
            ink[i]=!face&&(net||z>=.26&&z<.33)||face&&f[i]<.02||k[i];
        }
    }

    // ------------------------------------------------------------ sea turtle
    void turtle(){
        double[][] s=seeds(Math.max(17*u,5*(slit+min)),Math.max(4*u,2.3*(slit+min)),750,3,.08,.42);int[] v=nearest(s);float[] d=edgeDistance(v),f=blur(T,.8*u);boolean[] line1=strokes(.8,.42,3);
        for(int i=0;i<n;i++){double[] q=s[v[i]];double x=(i%w+.5)*px-q[0],y=(i/w+.5)*px-q[1]-.25*q[2],r=Math.hypot(x,y),a=Math.atan2(y,x);int seed=v[i],k=4-step(f[i],5);
            ink[i]=line1[i]&&det[i]>.3;if(d[i]<slit*.5){role[i]=0;continue;}
            boolean big=q[2]>9.5*u;int rays=big?13:0;double ph=a/(2*Math.PI)*rays+.5*vn(r/(3*u),seed,9)+hash(seed,3,3);ph-=Math.floor(ph);
            boolean ray=big&&r>q[2]*.16&&ph<.25+.3*r/q[2]*.8;
            role[i]=new int[]{1,2,3,5,6}[k];if(ray)role[i]=new int[]{2,4,5,4,4}[k];
            ink[i]|=f[i]<.05&&!ray||d[i]<slit*.5+line&&big;
        }
    }

    // ------------------------------------------------------------ tiger stripe
    void tiger(){
        // The animal is orange; cool parts of the photo turn to dusk.
        float[] warm=blur(lab[1],7*u),b=blur(lab[2],7*u);for(int i=0;i<n;i++)warm[i]=Math.max(0,warm[i]+.8f*b[i]+100);float cool=Math.max(rank(warm,.12),Math.min(107,rank(warm,.45)));b=null;
        float[] f=stripes(14.5*Math.sqrt(u),Math.max(4.6*u,3.7)),fur=fur(9*u,1.1*u),t=blur(T,.7*u);boolean[] k=lines(.8,.42,4);
        for(int i=0;i<n;i++){double v=t[i]+.24*fur[i];boolean dusk=warm[i]<cool;role[i]=dusk?v>.72?2:v>.2?4:6:v>.8?t[i]>.8&&fur[i]<-.05?2:0:v>.62?1:v>.4?3:v>.19?5:v>.09?6:4;
            double x=i%w*px,y=i/w*px,th=Math.max(-.55,1.25*(Math.min(t[i],.8)-.42)+.8*(vn(x/(15*u),y/(15*u),31)-.5));ink[i]=f[i]+.2*fur[i]>th||k[i]&&f[i]>-.6;}
    }
    /** Turing-type stripes that run along the photo, fork and end by themselves; about -1 .. 1. */
    float[] stripes(double calm,double busy){
        double c=Math.max(calm/9,.5);int W=(int)Math.ceil(o.widthMm/c)+1,H=(int)Math.ceil(heightMm/c)+1,R=9,D=32;
        float[][] ker=new float[D][(2*R+1)*(2*R+1)];double la=calm/c;
        for(int d=0;d<D;d++){double a=d*Math.PI/D,ca=Math.cos(a),sa=Math.sin(a),sum=0,abs=0;int e=0;
            for(int y=-R;y<=R;y++)for(int x=-R;x<=R;x++){double l=x*ca+y*sa,q=-x*sa+y*ca;double g=Math.exp(-l*l/(2*.2*la*la)-q*q/(2*.13*la*la));ker[d][e++]=(float)(g*Math.cos(2*Math.PI*q/la));}
            float mean=0;for(float z:ker[d])mean+=z;mean/=e;for(int j=0;j<e;j++){ker[d][j]-=mean;abs+=Math.abs(ker[d][j]);}for(int j=0;j<e;j++)ker[d][j]/=abs;}
        float[][] wide=flow(1.2*u,6*u);int[] dd=new int[W*H];
        // Calm backgrounds have no direction of their own: there the stripes sweep around the centre.
        double calmMag=Math.max(1e-6,.22*rank(wide[1],.95));float[] sc=new float[W*H];float[][] z={new float[W*H],new float[W*H]};
        for(int y=0;y<H;y++)for(int x=0;x<W;x++){int i=at(x*c,y*c),j=y*W+x;
            double g=wide[1][i],to=Math.atan2(y*c-heightMm*.45,x*c-o.widthMm*.5)+Math.PI/2+1.1*(vn(x*c/(45*S),y*c/(45*S),6)-.5),keep=calmMag*Math.max(0,1-g/(2*calmMag));
            double a0=.5*Math.atan2(g*Math.sin(2*wide[0][i])+keep*Math.sin(2*to),g*Math.cos(2*wide[0][i])+keep*Math.cos(2*to));dd[j]=((int)Math.round(a0/Math.PI*D)%D+D)%D;sc[j]=(float)(1+(busy/calm-1)*ramp(.15,.8,det[i]));z[0][j]=(float)(hash(x,y,5)*2-1);}
        for(int it=0;it<14;it++){StyleKit.checkCancelled();final float[] a=z[it&1],b=z[1-(it&1)];final boolean last=it==13;
            ParallelGeometry.forRange(H,W*361L,(from,to)->{for(int y=from;y<to;y++)for(int x=0;x<W;x++){int j=y*W+x;float[] q=ker[dd[j]];float s=sc[j];double v=0;int e=0;
                for(int dy=-R;dy<=R;dy++){int row=clamp(Math.round(y+dy*s),H)*W;for(int dx=-R;dx<=R;dx++)v+=q[e++]*a[row+clamp(Math.round(x+dx*s),W)];}
                b[j]=(float)(last?v*1.5:Math.tanh(v*6));}});}
        float[] g=z[0],r=new float[n];
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){double X=x*px/c,Y=y*px/c;int i=Math.min(W-2,(int)X),j=Math.min(H-2,(int)Y);double p=X-i,q=Y-j;r[y*w+x]=(float)((g[j*W+i]*(1-p)+g[j*W+i+1]*p)*(1-q)+(g[j*W+W+i]*(1-p)+g[j*W+W+i+1]*p)*q);}
        return r;
    }

    // ------------------------------------------------------------ honeycomb
    void honey(){
        double D=Math.max(9.8*Math.sqrt(u),line+2*slit+2.2),R=D/Math.sqrt(3);float[] f=blur(T,.8*u),soft=blur(T,2.4*u);boolean[] k=strokes(.8,.4,8),zone=zone(.4);
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){int i=y*w+x;double X=x*px+1,Y=y*px+1;
            int row=(int)Math.round(Y/(1.5*R));double best=1e9,bx=0,by=0;for(int r=row-1;r<=row+1;r++){double ox=(r&1)*D/2,cx=Math.round((X-ox)/D)*D+ox,cy=r*1.5*R,q=(X-cx)*(X-cx)+(Y-cy)*(Y-cy);if(q<best){best=q;bx=cx;by=cy;}}
            double dx=X-bx,dy=Y-by,e=D/2-Math.max(Math.abs(dx),Math.abs(dx)*.5+Math.abs(dy)*.8660254);int c=at(bx-1,by-1);double z=hash((int)Math.round(bx/D*2),(int)Math.round(by/R),4);
            boolean face=det[i]>.3;double t=face?f[i]:soft[c]+.16*(z-.5);
            if(e<line*.5){
                // Near eyes and mouth the walls are wax, not ink, so the drawn lines stay legible.
                ink[i]=!zone[i]||k[i];role[i]=!zone[i]||t<.41&&t>.25?5:4;continue;}
            boolean rim=e<line*.5+slit*.7;
            // wax cap, then ever deeper honey, then an empty dark cell
            int hon=t>.8?0:t>.6?2:t>.41?3:t>.25?4:t>.13?5:6;boolean sky=hon==0&&!face&&vn(bx/(26*S),by/(26*S),12)+.25*(z-.5)>.5;double fillTo=-.55+.9*z+.12*Math.sin(dx*1.6/u+z*9);
            if(rim)role[i]=hon==0?2:hon>4?4:dy<0?0:2;
            else{role[i]=sky?1:hon;if(hon>0&&hon<6&&!face&&dy/R<fillTo)role[i]=hon+1;}
            if(t<.045&&!rim||k[i])ink[i]=true;
        }
        drips();bees();for(int i=0;i<n;i++)if(role[i]>7)role[i]=role[i]==9?3:0;
    }
    /** Glossy honey running down from the top edge; it stops above the detail of the photo. */
    void drips(){
        double pitch=15*S;int m=(int)Math.ceil(o.widthMm/pitch)+1;double[] len=new double[m],wd=new double[m],xs=new double[m];
        for(int j=0;j<m;j++){double x=(j+.2+.5*rnd.nextDouble())*pitch,want=(12+44*Math.pow(rnd.nextDouble(),1.5))*S,y=4*S;while(y<want&&det[at(x,y+9*S)]<.35)y+=S;len[j]=y;xs[j]=x;wd[j]=(5.2+2.5*rnd.nextDouble())*S;pool(x,y,wd[j]);}
        for(int j=0;j<m;j++)if(len[j]>12*S){double x=(xs[j]-wd[j]*.3);stroke(x,5*S,x,len[j]*.55,Math.max(line,1.3*S),8);dot(x-wd[j]*.12,len[j]+wd[j]*.1,Math.max(line*.8,wd[j]*.2),8);}
    }
    private void pool(double x,double y,double r){
        double g=line;
        for(int pass=0;pass<2;pass++){double e=pass==0?g:0;int cx=(int)(x/px);
            for(int yy=0;yy<h&&yy*px<y+r*1.3+e;yy++)for(int xx=Math.max(0,(int)(cx-(r*3+e)/px));xx<Math.min(w,cx+(r*3+e)/px);xx++){double X=(xx+.5)*px-x,Y=(yy+.5)*px;
                double half=r*(.62+1.6*Math.exp(-Y/(4*S)));boolean in=Y<y&&Math.abs(X)<half+e||Math.hypot(X,(Y-y)*.9)<r+e;if(!in)continue;int i=yy*w+xx;
                if(pass==0){if(role[i]!=9)ink[i]=true;}else{ink[i]=false;role[i]=9;}}}
    }
    void bees(){
        double z=21*S;float[] e=blur(det,z*.4);List<double[]> done=new ArrayList<>();
        for(int t=0;t<400&&done.size()<3;t++){double x=z*.8+rnd.nextDouble()*(o.widthMm-1.6*z),y=z*.8+rnd.nextDouble()*(heightMm-1.6*z),a=rnd.nextDouble()*6.283;int i=at(x,y);
            if(!valid[i]||e[i]>.16||T[i]<.3||y<z*2.2)continue;boolean ok=true;for(double[] q:done)ok&=Math.hypot(x-q[0],y-q[1])>z*2.4;for(int c=0;c<12;c++)ok&=role[at(x+z*.75*Math.cos(c*.5236),y+z*.75*Math.sin(c*.5236))]<8;if(!ok)continue;done.add(new double[]{x,y});bee(x,y,a,z);}
    }
    void bee(double x,double y,double a,double z){
        double g=line/z;double[][] wing={ellipse(.30,-.02,.30,.14),ellipse(-.30,-.02,.30,.14)};
        for(double[] q:wing)fillMask(place(grown(q,g),x,y,a,z,z),ink);for(double[] q:wing)smudge(q,x,y,a,z,z,1);
        fillMask(place(ellipse(0,.14,.17+g,.36+g),x,y,a,z,z),ink);smudge(ellipse(0,.14,.17,.36),x,y,a,z,z,2);
        for(int s=0;s<3;s++)inkPoly(x,y,a,z,z,-.17,.12+s*.14,.17,.12+s*.14,.17,.19+s*.14,-.17,.19+s*.14);
        fillMask(place(ellipse(0,-.30,.12,.1),x,y,a,z,z),ink);
        double c=Math.cos(a),q=Math.sin(a);for(int s=-1;s<=1;s+=2){double x0=s*.05*z,y0=-.34*z,x1=s*.13*z,y1=-.5*z;inkStroke(x+x0*c-y0*q,y+x0*q+y0*c,x+x1*c-y1*q,y+x1*q+y1*c,line);}
    }
    static double[] grown(double[] e,double g){double cx=0,cy=0;for(int i=0;i<e.length;i+=2){cx+=e[i];cy+=e[i+1];}cx/=e.length/2;cy/=e.length/2;double[] p=new double[e.length];for(int i=0;i<e.length;i+=2){double dx=e[i]-cx,dy=e[i+1]-cy,l=Math.hypot(dx,dy);p[i]=e[i]+g*dx/l;p[i+1]=e[i+1]+g*dy/l;}return p;}
}
