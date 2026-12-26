package com.halftonestudio;

import java.util.ArrayList;
import java.util.Arrays;

/** Build 592: Macaw, Hummingbird, Jewel Beetle, Coral Reef, Water Ripples. */
final class WaterLooks extends SignatureLooks {
    /** Colour of each role, bottom to top; the last is the ink. A null row is a look retired in 593. */
    static final int[][] COLORS={
        {0xfff2c2,0xffce1f,0x45c4e6,0x35a845,0xee3322,0x1b57c9,0x8c1230,0x0f1230},
        {0xffe3ee,0xf2d64a,0x25c995,0xf5459f,0xd3123f,0x087060,0x681060,0x160a22},
        {0xfbf0cf,0xe9c64e,0x9ccf3f,0xe8752c,0x12a07c,0x7a35b5,0x0f4a7a,0x0c1a1e},
        {0xfff0dc,0x8fe0d6,0xffc04d,0xff7f6b,0x1fa7b0,0xd93a7c,0x1b4f86,0x141b3d},
        null,
        {0xf6fff6,0xa9f0e6,0xffc9a6,0x3fd0d4,0xf5846a,0x1497bd,0x1360a0,0x0b2350}};
    /** Merges {role, into} for each sheet removed below the full count, in order. */
    static final int[][][] MERGE={
        {{6,7},{2,3},{0,1},{3,5},{5,7}},
        {{1,0},{5,6},{4,3},{2,3},{6,7}},
        {{2,1},{6,5},{3,4},{1,0},{5,7}},
        {{2,1},{6,7},{3,5},{1,0},{4,5}},
        null,
        {{2,1},{6,7},{4,3},{1,0},{3,5}}};
    WaterLooks(int[] src,int sw,int sh,SignatureStylesEngine.Options o){super(src,sw,sh,o);}
    /** Local detail 0..1 of every cell, and the direction (radians) that marks should follow. */
    float[] busy,dir;double net,W,H;
    /** Motif scale: high Detail sharpens the photo, but birds, shells and quills keep a showy size. */
    double M;
    @Override void draw(){
        W=o.widthMm;H=heightMm;net=Math.max(line,.62*Math.sqrt(u));M=Math.max(u,.95*S);
        switch(look(o.kind)){
            case 0:macaw();break;
            case 1:hummingbird();break;
            case 2:beetles();break;
            case 3:reef();break;
            default:ripples();
        }
    }
    /** Line art of the photo where it has detail. */
    void features(double mm,double thr,double from){boolean[] l=lines(mm,thr,3);for(int i=0;i<n;i++)if(l[i]&&busy[i]>from)ink[i]=true;}
    /** How strongly a place must stay free of motifs: detail nearby, and a little more in the middle, where faces are. */
    float[] crowd(double mm){float[] b=blur(busy,mm);for(int i=0;i<n;i++)b[i]+=(float)(.27*Math.max(0,Math.min(1,2.2-Math.hypot((i%w*px-W*.48)/W,(i/w*px-H*.38)/H)/.13)));return b;}
    int at(double x,double y){return clamp((int)(y/px),h)*w+clamp((int)(x/px),w);}
    static double smooth(double a,double b,double t){t=Math.max(0,Math.min(1,(t-a)/(b-a)));return t*t*(3-2*t);}
    /** Edge directions where the photo has them, long sweeping curves of heading {@code base} elsewhere. */
    void sweep(double base,double bend){
        float[][] f=flow(.8*u,3*u);dir=f[0];busy=blur(f[1],2.4*u);float hb=Math.max(1e-6f,rank(busy,.93)),mid=Math.max(1e-6f,rank(f[1],.8));
        double k=1/(62*S);float[] c=new float[n],s=new float[n];
        for(int i=0;i<n;i++){double x=i%w*px*k,y=i/w*px*k,a=base+bend*Math.sin(1.7*x+1.1*Math.sin(1.3*y)+.6)+.5*bend*Math.cos(2.1*y-.8*x),t=smooth(.12,.8,f[1][i]/mid);
            c[i]=(float)((1-t)*Math.cos(2*a)+t*Math.cos(2*dir[i]));s[i]=(float)((1-t)*Math.sin(2*a)+t*Math.sin(2*dir[i]));busy[i]=Math.min(1,busy[i]/hb);}
        c=blur(c,2.2*u);s=blur(s,2.2*u);
        for(int i=0;i<n;i++){double a=.5*Math.atan2(s[i],c[i]);if(Math.cos(a-base)<0)a+=Math.PI;dir[i]=(float)a;}
    }
    /** Random sites whose distance follows {@code r} (mm between a site and the next one placed). */
    interface Radius{double mm(int cell);}
    ArrayList<double[]> scatter(Radius r,double least,int most){
        ArrayList<double[]> out=new ArrayList<>();boolean[] used=new boolean[n];int tries=(int)Math.min(400000,n*(double)px*px/(least*least)*30);
        for(int t=0;t<tries&&out.size()<most;t++){if((t&1023)==0)StyleKit.checkCancelled();
            int i=rnd.nextInt(n);if(used[i])continue;double x=(i%w+.5)*px,y=(i/w+.5)*px,d=r.mm(i);out.add(new double[]{x,y,d});mark(used,x,y,d);}
        return out;
    }
    void mark(boolean[] m,double x,double y,double r){
        x/=px;y/=px;r/=px;for(int b=Math.max(0,(int)(y-r));b<=Math.min(h-1,(int)(y+r));b++){double e=b+.5-y,s=Math.sqrt(Math.max(0,r*r-e*e));int p=Math.max(0,(int)(x-s)),q=Math.min(w,(int)(x+s)+1);if(p<q)Arrays.fill(m,b*w+p,b*w+q,true);}
    }
    void paint(float[] p,int id){scan(p,(y,a,b)->{Arrays.fill(role,y*w+a,y*w+b,id);Arrays.fill(ink,y*w+a,y*w+b,false);return true;});}
    void inked(float[] p){fillMask(p,ink);}
    void inkLine(double x,double y,double a,double sx,double sy,double wd,double... p){double c=Math.cos(a),s=Math.sin(a);for(int i=0;i+3<p.length;i+=2){double u0=p[i]*sx,v0=p[i+1]*sy,u1=p[i+2]*sx,v1=p[i+3]*sy;inkStroke(x+u0*c-v0*s,y+u0*s+v0*c,x+u1*c-v1*s,y+u1*s+v1*c,wd);}}
    /** The calmest places of the photo, at least {@code sep} mm apart. */
    ArrayList<double[]> calm(int count,double sep,double edge){
        ArrayList<double[]> out=new ArrayList<>();float[] b=blur(busy,sep*.3);
        while(out.size()<count){double best=1e9;double[] p=null;double g=Math.max(2,sep*.2);
            for(double y=edge;y<=H-edge;y+=g)for(double x=edge;x<=W-edge;x+=g){int i=at(x,y);if(!valid[i])continue;boolean far=true;for(double[] q:out)far&=Math.hypot(q[0]-x,q[1]-y)>=sep;double v=b[i]+.22*Math.max(0,1-Math.hypot((x-W/2)/W,(y-H*.45)/H)/.33)+.02*hash((int)(x/g),(int)(y/g),9);if(far&&v<best){best=v;p=new double[]{x,y,v};}}
            if(p==null)break;out.add(p);}
        return out;
    }

    // ------------------------------------------------------------ macaw
    /** Scarlet, green and blue plumage, light to dark. */
    static final int[][] MACAW={{0,1,4,4,6,6},{0,1,3,3,5,7},{0,2,2,5,5,7}};
    void macaw(){
        final double base=2.0;sweep(base,.75);float[] t=blur(T,.8*u),warm=blur(lab[1],5*M),wide=crowd(3.4*M);zone=new byte[n];double g=46*S,gx=Math.cos(base),gy=Math.sin(base);
        for(int i=0;i<n;i++){double x=i%w*px,y=i/w*px,z=x/W*.45+y/H*.75+.36*(fbm(x/g,y/g,31)-.5)+.24*smooth(6,20,warm[i]);zone[i]=(byte)(z<.44?2:z<.60?1:0);role[i]=macawRole(i,t[i]);if(role[i]==7)ink[i]=true;}
        final double big=Math.max(14*M,3*line+2.4*slit),small=Math.max(6.4*M,2*line+slit);boolean[] used=new boolean[n];ArrayList<double[]> s=new ArrayList<>();
        // Long quills in calm areas, short coverts nearer the features; the busiest spots keep plain tones.
        for(int pass=0;pass<2;pass++){int tries=(int)Math.min(200000,n*(double)px*px/(small*small)*25);
            for(int k=0;k<tries&&s.size()<1300;k++){if((k&1023)==0)StyleKit.checkCancelled();
                int i=rnd.nextInt(n);double b=wide[i],q=rnd.nextDouble();if(used[i]||b>(pass==0?.36:.47))continue;
                double wd=pass==0?big*(1.05-.9*b)*(.9+.2*q):Math.max(small,big*(.62-.55*b)),L=wd*(pass==0?6.2:4.2),x=(i%w+.5)*px,y=(i/w+.5)*px,a=dir[i];
                for(int e=-2;e<=2;e++)mark(used,x+e*.085*L*Math.cos(a),y+e*.085*L*Math.sin(a),wd*.60);
                s.add(new double[]{x,y,wd,L});}}
        s.sort((p,q)->Double.compare(q[0]*gx+q[1]*gy,p[0]*gx+p[1]*gy));
        final int N=30,K=4;double[] X=new double[N+1],Y=new double[N+1],A=new double[N+1],R=new double[N+1];int z=0;
        for(double[] q:s){if((z++&31)==0)StyleKit.checkCancelled();
            double wd=q[2],L=q[3],ds=L/N,x=q[0],y=q[1],a=dir[at(x,y)];
            for(int i=0;i<N*.45;i++){x-=Math.cos(a)*ds;y-=Math.sin(a)*ds;double d=dir[at(x,y)]-a;a+=Math.atan2(Math.sin(d),Math.cos(d))*.2;}
            for(int i=0;i<=N;i++){X[i]=x;Y[i]=y;double d=dir[at(x,y)]-a;a+=Math.atan2(Math.sin(d),Math.cos(d))*.2;A[i]=a;double e=i/(double)N;R[i]=wd/2*Math.pow(Math.min(1,e*3+.02),.5)*Math.pow(Math.min(1,(1-e)*2.7+.012),.6);x+=Math.cos(a)*ds;y+=Math.sin(a)*ds;}
            int m=at(X[N/2],Y[N/2]);inked(quill(X,Y,A,R,N,net));paint(quill(X,Y,A,R,N,0),macawRole(m,t[m]));
            boolean rich=wd>Math.max(big*.62,3*line+2*slit);int hue=rnd.nextInt(5);if(!rich||hue>2)hue=-1;
            for(int side=-1;side<=1;side+=2)for(int i=-K;i<N;i+=2){
                int c=Math.max(0,Math.min(N,i+1+K/2)),cell=at(X[c]-side*Math.sin(A[c])*R[c]*.5,Y[c]+side*Math.cos(A[c])*R[c]*.5);
                int p0=Math.max(0,i),p1=Math.max(0,Math.min(N,i+2)),e0=Math.min(N,i+K),e1=Math.min(N,i+K+2);
                paint(new float[]{f(X[p0]),f(Y[p0]),f(X[p1]),f(Y[p1]),f(X[e1]-side*Math.sin(A[e1])*R[e1]),f(Y[e1]+side*Math.cos(A[e1])*R[e1]),f(X[e0]-side*Math.sin(A[e0])*R[e0]),f(Y[e0]+side*Math.cos(A[e0])*R[e0])},hue<0?macawRole(cell,t[cell]+side*.07):MACAW[hue][5-step(t[cell]+side*.07,6)]);
            }
            if(rich){ // the quill and splits between the barbs
                for(int i=0;i<N*.86;i++)inkStroke(X[i],Y[i],X[i+1],Y[i+1],line);
                for(int side=-1;side<=1;side+=2)for(int i=4+rnd.nextInt(4);i<N-3;i+=Math.max(3,(int)Math.ceil((line+slit)*1.5/ds))+rnd.nextInt(4)){int j=Math.max(0,i-3);double o1=R[i]+net*.4,v=R[j]*(.40+.15*rnd.nextDouble());
                    inkStroke(X[i]-side*Math.sin(A[i])*o1,Y[i]+side*Math.cos(A[i])*o1,X[j]-side*Math.sin(A[j])*v,Y[j]+side*Math.cos(A[j])*v,line);}}
        }
        features(.8,.42,.5);
    }
    byte[] zone;
    int macawRole(int cell,double t){return MACAW[zone[cell]][5-step(t,6)];}
    float f(double mm){return (float)(mm/px);}
    float[] quill(double[] X,double[] Y,double[] A,double[] R,int N,double grow){
        float[] p=new float[4*(N+1)];for(int i=0;i<=N;i++){double r=R[i]+grow,e=i==N?grow:i==0?-grow:0,x=X[i]+e*Math.cos(A[i]),y=Y[i]+e*Math.sin(A[i]);int j=2*N+1-i;
            p[2*i]=f(x-Math.sin(A[i])*r);p[2*i+1]=f(y+Math.cos(A[i])*r);p[2*j]=f(x+Math.sin(A[i])*r);p[2*j+1]=f(y-Math.cos(A[i])*r);}return p;
    }

    // ------------------------------------------------------------ hummingbird
    static final double[] SCALE=curve(0,-.5,.16,-.46,.5,-.24,.5,.06,.5,.36,.24,.5,0,.5,-.24,.5,-.5,.36,-.5,.06,-.5,-.24,-.16,-.46,0,-.5);
    /** {bright, dark} facet by hue (emerald, magenta, ruby) and tone, light to dark. */
    static final int[][][] FACET={{{0,2},{1,2},{2,5},{2,5},{5,7}},{{0,3},{0,3},{3,6},{3,6},{6,7}},{{0,1},{1,4},{3,4},{4,6},{6,7}}};
    static final int[][] ONE={{0,1,2,2,5,7},{0,1,3,3,6,7},{0,1,3,4,6,7}};
    void hummingbird(){
        sweep(1.9,.9);final double big=Math.max(8.8*M,2.2*(line+slit));double gx=Math.cos(1.9),gy=Math.sin(1.9);
        ArrayList<double[]> s=scatter(i->Math.max(big*(.80-.56*busy[i])*(.8+.4*vn(i%w*px/(20*S),i/w*px/(20*S),4)),1.5*(line+gap)),big*.2,1700);
        s.sort((a,b)->Double.compare(b[0]*gx+b[1]*gy,a[0]*gx+a[1]*gy));int z=0;float[] t=blur(T,.7*u),wide=crowd(3.4*M);
        for(int i=0;i<n;i++){role[i]=ONE[gorget(i%w*px,i/w*px,i)][5-step(t[i],6)];if(role[i]==7)ink[i]=true;}
        for(double[] q:s){if((z++&63)==0)StyleKit.checkCancelled();
            int i=at(q[0],q[1]);if(wide[i]>.44)continue;double a=dir[i]+Math.PI/2+Math.PI,sx=q[2]*1.42,sy=q[2]*1.75;
            inked(place(SCALE,q[0],q[1],a,sx+2*net,sy+2*net));
            int[] c=FACET[gorget(q[0],q[1],i)][4-step(T[i],5)];
            paint(place(SCALE,q[0],q[1],a,sx,sy),c[0]);
            if(c[0]!=c[1]&&sx>2.4*slit||c[1]==7){double[] half={0,-.5,.16,-.46,.34,-.36,.47,-.17,.5,.06,.44,.30,.24,.46,0,.5,-.12,.1};
                float[] p=place(half,q[0],q[1],a,sx,sy);if(c[1]==7)inked(p);else fill(p,role,c[1]);}
        }
        features(.8,.40,.45);
    }
    /** Hue of the throat at this place; it turns with the direction of the scales. */
    int gorget(double x,double y,int i){double g=70*S,v=(x/W+y/H)*.75+.12*Math.sin(2*dir[i])+.8*(fbm(x/g,y/g,12)-.5);return (int)Math.floor((v-Math.floor(v))*3);}
    /** Ink band of width {@code wd} around an outline, over everything below. */
    void thick(float[] p,double wd){inked(p);for(int i=0,j=p.length-2;i<p.length;j=i,i+=2)inkStroke(p[j]*px,p[j+1]*px,p[i]*px,p[i+1]*px,2*wd);}

    // ------------------------------------------------------------ jewel beetle
    /** One polished wing case, as sewn on beetle-wing embroidery: blunt top, pointed tip. */
    static final double[] SHELL=curve(0,-.5,.3,-.5,.5,-.32,.5,-.06,.5,.2,.22,.42,.04,.5,-.24,.42,-.5,.2,-.5,-.08,-.5,-.34,-.28,-.5,0,-.5);
    void beetles(){
        sweep(-1.2,.9);float[] t=blur(T,.7*u),wide=crowd(4*M);boolean[] used=new boolean[n];
        int[] ground={0,1,3,4,6,7};for(int i=0;i<n;i++){int k=5-step(t[i],6);role[i]=ground[k];if(k==5)ink[i]=true;}
        double[] size={25,19,14,10.5,7.8,6};int total=0;double[] tol={.30,.25,.21,.18,.16,.15};
        for(int pass=0;pass<size.length;pass++){double s0=Math.max(size[pass]*M,3.2*(line+slit)*.62+.3*(size.length-pass));int tries=(int)Math.min(60000,n*(double)px*px/(s0*s0)*40);
            double lim=pass==0?.17:pass==1?.27:pass==2?.36:pass==3?.40:.42;
            for(int k=0;k<tries&&total<1100;k++){if((k&255)==0)StyleKit.checkCancelled();
                int i=rnd.nextInt(n);double L=s0*(.92+.16*rnd.nextDouble()),j=rnd.nextGaussian()*(pass<3?.22:.1);int kind=rnd.nextInt(4);if(used[i]||wide[i]>lim)continue;
                double x=(i%w+.5)*px,y=(i/w+.5)*px,a=dir[i]+Math.PI/2+j;float[] halo=place(SHELL,x,y,a,L*WIDE+gap,L+gap);final float t0=t[i];final double most=tol[pass]*(1-.5*busy[i]);
                if(!scan(halo,(yy,p,q)->{for(int c=yy*w+p;c<yy*w+q;c++)if(used[c]||Math.abs(t[c]-t0)>most)return false;return true;}))continue;
                fillMask(halo,used);beetle(x,y,a,L,kind,t[i]);total++;
            }}
        boolean[] l=lines(.8,.4,3.5);for(int i=0;i<n;i++)if(l[i]&&(!used[i]||busy[i]>.6))ink[i]=true;
    }
    /** {wing, second colour, highlight} by hue and tone. */
    static final int[][][] SHEEN={{{1,3,0},{2,4,0},{4,6,2},{6,5,4},{6,4,2}},{{1,2,0},{3,5,1},{3,5,1},{5,6,3},{5,6,3}}};
    static final double WIDE=.50;
    void beetle(double x,double y,double a,double L,int kind,double tone){
        double sx=L*WIDE,g=60*S;int[] c=SHEEN[fbm(x/g,y/g,77)+.25*(hash((int)(x*9),(int)(y*9),3)-.5)>.5?1:0][4-step(tone,5)];
        boolean rich=sx>2*line+3*slit;
        inked(place(SHELL,x,y,a,sx+2*net*.8,L+2*net*.8));float[] shell=place(SHELL,x,y,a,sx,L);paint(shell,c[0]);
        double cs=Math.cos(a),sn=Math.sin(a);
        scan(shell,(yy,p,q)->{for(int e=p;e<q;e++){double X=(e+.5)*px-x,Y=(yy+.5)*px-y,r=(X*cs+Y*sn)/sx,v=(-X*sn+Y*cs)/L;int i=yy*w+e;
            // The sheen changes colour across the case; larger ones also get a ridge and a highlight.
            if(kind==0?v>.10+.5*r*r:kind==1?v<-.20+.5*r*r:kind==2?r>.10+.25*v:v>.24-.4*r)role[i]=c[1];
            if(!rich)continue;
            if(Math.hypot((r+.23+.12*v)/.075,(v+.10)/.24)<1)role[i]=c[2];
            if(v>-.36&&v<.30&&Math.abs(r-.20*(1-.9*(v+.36)))*sx<line*.5)ink[i]=true;
        }return true;});
    }

    // ------------------------------------------------------------ coral reef
    /** Pink, teal and golden colonies, light to dark. */
    static final int[][] REEF={{0,3,3,5,6,7},{0,1,4,4,6,7},{0,2,3,5,6,7}};
    void reef(){
        sweep(.3,.6);double P=Math.max(9.6*M,1.8*(line+slit));int cw=Math.max(16,(int)(W/P*9)),ch=Math.max(16,(int)(cw*H/W));double cx=w/(double)cw,cy=h/(double)ch;
        float[] v=new float[cw*ch],bias=new float[cw*ch],t=blur(T,.7*u),tb=blur(T,2.5*M),wide=blur(busy,3*M);
        for(int y=0;y<ch;y++)for(int x=0;x<cw;x++){int i=(int)((y+.5)*cy)*w+(int)((x+.5)*cx);v[y*cw+x]=(float)(rnd.nextDouble()-.5);bias[y*cw+x]=(float)((.5-tb[i])*.30);}
        for(int k=0;k<46;k++){StyleKit.checkCancelled();float[] a=gauss(v,cw,ch,1.4),b=gauss(v,cw,ch,2.8);for(int i=0;i<v.length;i++)v[i]=Math.max(-1,Math.min(1,(a[i]-b[i])*4.2f+bias[i]));}
        v=gauss(v,cw,ch,.8);float[] f=new float[n];
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){double X=Math.max(0,Math.min(cw-1.001,(x+.5)/cx-.5)),Y=Math.max(0,Math.min(ch-1.001,(y+.5)/cy-.5));int a=(int)X,b=(int)Y,i=b*cw+a;double p=X-a,q=Y-b;
            f[y*w+x]=(float)((v[i]*(1-p)+v[i+1]*p)*(1-q)+(v[i+cw]*(1-p)+v[i+cw+1]*p)*q);}
        boolean[] ridge=new boolean[n];for(int i=0;i<n;i++)ridge[i]=f[i]>0;
        // Short walls (septa) reach from the ridges into the valleys.
        double tick=line+slit+.1;boolean[] used=new boolean[n],comb=ridge.clone();float[] in;{boolean[] not=new boolean[n];for(int i=0;i<n;i++)not[i]=!ridge[i];in=mmTo(not);}
        for(int y=2;y<h-2;y++)for(int x=2;x<w-2;x++){int i=y*w+x;if(used[i]||ridge[i]||!(ridge[i-1]||ridge[i+1]||ridge[i-w]||ridge[i+w]))continue;
            double gx=f[i+2]-f[i-2],gy=f[i+2*w]-f[i-2*w],m=Math.hypot(gx,gy)+1e-9;double X=x+.5,Y=y+.5;mark(used,X*px,Y*px,tick);
            double len=P*.13;for(double e=0;e<=len;e+=px*.5){mark(comb,X*px-gx/m*e,Y*px-gy/m*e,line/2);}}
        double groove=Math.max(line*1.1,P*.17);
        for(int i=0;i<n;i++){int k=5-step(t[i],6);int[] c=colony(i%w*px,i/w*px);
            // valley, ridge wall, and the groove along the crest
            int m=!comb[i]?k-1:in[i]>groove?k:k+1;if(wide[i]>.46)m=k;
            role[i]=c[Math.max(0,Math.min(5,m))];if(k==5&&(comb[i]||wide[i]>.4))ink[i]=true;}
        boolean[] l=lines(.8,.45,3);for(int i=0;i<n;i++)if(l[i])ink[i]=true;
        double sep=36*S;int z=0;
        for(double[] q:calm(16,sep,sep*.25)){if(q[2]>.34)continue;if(z++%2==0)antler(q[0],q[1]+sep*.42,sep*(z%4==1?1.25:.95));else for(int e=0;e<5;e++){double a=e*1.2566+z,d=e==4?0:sep*.29,r=Math.max(sep*(.13+.05*rnd.nextDouble()),3.4*(line+slit)*.6);polyp(q[0]+d*Math.cos(a*1.25),q[1]+d*Math.sin(a*1.25),r);}}
    }
    int[] colony(double x,double y){double g=44*S,z=fbm(x/g,y/g,51);return REEF[z<.46?1:z<.55?2:0];}
    /** Accent that stands out from the reef at this tone. */
    int accent(double x,double y,boolean second){double t=T[at(x,y)];boolean pink=colony(x,y)!=REEF[1];return t>.66?second?0:pink?4:3:t>.33?second?0:pink?1:2:second?1:pink?4:3;}
    void antler(double x,double y,double L){
        ArrayList<double[]> b=new ArrayList<>();double wd=Math.max(L*.10,line+slit*.6);int id=accent(x,y-L*.5,false),tip=accent(x,y-L*.5,true);
        for(int k=-1;k<=1;k++)grow(b,x+k*wd*.4,y,-Math.PI/2+k*.55+(rnd.nextDouble()-.5)*.2,L*.34,wd,0);
        for(double[] e:b)inkStroke(e[0],e[1],e[2],e[3],e[4]+2*net);
        for(double[] e:b){int k=Math.max(1,(int)(Math.hypot(e[2]-e[0],e[3]-e[1])/px*1.5));for(int i=0;i<=k;i++){double q=i/(double)k;clear(e[0]+(e[2]-e[0])*q,e[1]+(e[3]-e[1])*q,e[4]/2,id);}}
        for(double[] e:b)if(e[5]>0)clear(e[2],e[3],Math.max(e[4]*.42,slit*.62),tip);
    }
    void grow(ArrayList<double[]> b,double x,double y,double a,double L,double wd,int depth){
        double x1=x+L*Math.cos(a),y1=y+L*Math.sin(a);b.add(new double[]{x,y,x1,y1,wd,depth>=2?1:0});if(depth>=2)return;
        double s=.34+.16*rnd.nextDouble();grow(b,x1,y1,a-s,L*.74,wd*.9,depth+1);grow(b,x1,y1,a+s,L*.74,wd*.9,depth+1);
    }
    void clear(double x,double y,double r,int id){double X=x/px,Y=y/px,R=r/px;for(int b=Math.max(0,(int)(Y-R));b<=Math.min(h-1,(int)(Y+R));b++)for(int a=Math.max(0,(int)(X-R));a<=Math.min(w-1,(int)(X+R));a++)if(Math.hypot(a+.5-X,b+.5-Y)<=R){role[b*w+a]=id;ink[b*w+a]=false;}}
    /** Sea anemone: round-tipped tentacles about a small mouth. */
    void polyp(double x,double y,double r){
        int k=(int)Math.max(6,Math.min(12,6.283*r*.86/(line*1.2+slit)));double wd=Math.max(line*1.15,r*.2),a0=rnd.nextDouble();int id=accent(x,y,false),tip=accent(x,y,true);
        for(int i=0;i<k;i++){double a=a0+i*6.283/k;inkStroke(x,y,x+r*Math.cos(a),y+r*Math.sin(a),wd+2*net);}
        for(int i=0;i<k;i++){double a=a0+i*6.283/k;for(double d=0;d<=r;d+=px)clear(x+d*Math.cos(a),y+d*Math.sin(a),wd/2,id);clear(x+r*Math.cos(a),y+r*Math.sin(a),wd*.62,id);}
        clear(x,y,r*.5,id);clear(x,y,Math.max(r*.28,slit*.6),tip);if(r*.28>slit+line)inkDisc(x/px,y/px,line*.6/px);
    }
    static float[] gauss(float[] a,int w,int h,double s){
        int r=(int)Math.ceil(2.6*s);float[] k=new float[r+1],t=new float[a.length],o=new float[a.length];float sum=0;for(int i=0;i<=r;i++){k[i]=(float)Math.exp(-i*i/(2*s*s));sum+=i==0?k[i]:2*k[i];}for(int i=0;i<=r;i++)k[i]/=sum;
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){float v=a[y*w+x]*k[0];for(int i=1;i<=r;i++)v+=k[i]*(a[y*w+Math.max(0,x-i)]+a[y*w+Math.min(w-1,x+i)]);t[y*w+x]=v;}
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){float v=t[y*w+x]*k[0];for(int i=1;i<=r;i++)v+=k[i]*(t[Math.max(0,y-i)*w+x]+t[Math.min(h-1,y+i)*w+x]);o[y*w+x]=v;}
        return o;
    }

    // ------------------------------------------------------------ water ripples
    void ripples(){
        sweep(0,.5);double lam=Math.max(11*M,2.6*(line+slit));ArrayList<double[]> src=calm(4,W*.36,W*.08);
        float[] hgt=new float[n];double[] size={1.35,1.1,.95,.8};
        for(int i=0;i<n;i++){double x=i%w*px,y=i/w*px,v=.35*Math.sin(2*Math.PI*(y+.22*x)/(lam*2.2)+3*fbm(x/(40*S),y/(40*S),17));int k=0;
            for(double[] s:src){double r=Math.hypot(x-s[0],(y-s[1])*1.55),e=46*S*size[k++];v+=1.15*Math.exp(-r*r/(e*e))*Math.cos(2*Math.PI*r/lam);}hgt[i]=(float)v;}
        float[] warm=blur(lab[1],1.5*u),t=blur(T,.6*u);int[] cool={1,1,3,5,6,7},hot={2,2,4,4,6,7};double cell=20*M,amp=lam*.30;
        for(int y=0;y<h;y++){StyleKit.checkCancelled();for(int x=0;x<w;x++){int i=y*w+x;double gx=(hgt[i+(x<w-1?1:0)]-hgt[i-(x>0?1:0)])/(2*px)*lam/6.28,gy=(hgt[y<h-1?i+w:i]-hgt[y>0?i-w:i])/(2*px)*lam/6.28,q=1-.72*busy[i];
            double X=x*px+gx*amp*q,Y=y*px+gy*amp*q;int j=at(X,Y);double v=t[j]*.94+.21*hgt[i]*q-.02;int k=5-step(v,6);
            double nx=X/cell+1.9*(fbm(X/(cell*1.6),Y/(cell*1.6),5)-.5),ny=Y/cell*1.35+1.9*(fbm(X/(cell*1.6)+7,Y/(cell*1.6)+3,6)-.5),web=web(nx,ny)*cell;
            double wide=Math.max(slit*.95,(.2+3.4*fbm(X/cell*.7,Y/cell*.7,8))*u)*(1-.35*busy[i]);boolean lit=web<wide&&busy[i]<.72;
            int[] c=warm[j]>13?hot:cool;role[i]=lit?k<2?0:k==2?c[1]:c[k-2]:k==0&&hgt[i]>.55?0:c[k];if(k==5&&!lit)ink[i]=true;}}
        boolean[] l=lines(.8,.42,3);for(int i=0;i<n;i++)if(l[i]&&busy[i]>.3)ink[i]=true;
    }
    /** Distance measure to the borders of irregular cells: the bright net sunlight throws on a pool floor. */
    static double web(double x,double y){
        int a=(int)Math.floor(x),b=(int)Math.floor(y);double f1=9,f2=9,f3=9;
        for(int j=b-1;j<=b+1;j++)for(int i=a-1;i<=a+1;i++){double d=Math.hypot(i+.1+.8*hash(i,j,71)-x,j+.1+.8*hash(i,j,72)-y);if(d<f1){f3=f2;f2=f1;f1=d;}else if(d<f2){f3=f2;f2=d;}else if(d<f3)f3=d;}
        // The light gathers where three cells meet.
        return (f2-f1)-.16*Math.max(0,1-(f3-f1)/.42);
    }

}
