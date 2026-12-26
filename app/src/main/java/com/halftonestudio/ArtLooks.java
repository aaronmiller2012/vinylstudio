package com.halftonestudio;

import java.util.ArrayList;
import java.util.Arrays;

/** Build 592: Art Deco Fans, Cubist Shards, Bauhaus Blocks, Op Art Bulge, Memphis Party, Paper Cutouts. */
final class ArtLooks extends SignatureLooks {
    /** Colour of each role, bottom to top; the last is the ink. */
    static final int[][] COLORS={
        {0xf8efd8,0xedcf86,0xd29a2c,0x3dada0,0xc4513c,0x0f7074,0x0b3d49,0x0b0d12},
        {0xf6ead0,0xe9bd62,0x9dbfc0,0xe07a35,0x4f86a0,0x9c3d2a,0x2d4059,0x17131a},
        {0xf7f0de,0xf9c81e,0x8fc1d8,0xf58220,0xe0322a,0x1c8467,0x1f4fa8,0x14151a},
        {0xfff6dc,0xffcf3a,0xff8a3c,0x2fc4c0,0xe23a5e,0x1766b8,0x6a2fb0,0x1a1147},
        {0xfff4e2,0xffd84a,0xffb0c4,0x7fdcc4,0xff6f61,0x2fa8c8,0x7a4fc0,0x15131c},
        {0xfdf3de,0xffc93c,0xdcb98c,0xf4735a,0xb23f45,0x1f9e95,0x0f5f6b,0x142250}};
    /** Merges {role, into} for each sheet removed below the full count, in order. */
    static final int[][][] MERGE={
        {{4,5},{1,0},{6,7},{3,5},{5,2}},
        {{4,6},{1,0},{5,6},{2,3},{6,7}},
        {{3,4},{5,6},{2,1},{6,7},{1,0}},
        {{6,5},{2,1},{5,7},{4,3},{1,0}},
        {{3,1},{5,6},{2,0},{4,6},{1,0}},
        {{2,0},{4,3},{6,5},{1,0},{5,7}}};
    ArtLooks(int[] src,int sw,int sh,SignatureStylesEngine.Options o){super(src,sw,sh,o);}
    @Override void draw(){
        switch(look(o.kind)){
            case 0:deco();break;
            case 1:cubist();break;
            case 2:bauhaus();break;
            case 3:opArt();break;
            case 4:memphis();break;
            default:cutouts();
        }
    }
    /** Motif scale halfway between the detail and the composition scale. */
    final double mid=Math.sqrt(u*Math.max(u,S));
    /** Local detail 0..1, spread wide enough to keep loose motifs off a face. */
    float[] calm(){return busy(6*Math.max(u,.9*S)/u);}
    /** Local detail 0..1. */
    float[] busy(double mm){
        float[] b=blur(flow(.8*u,1.5*u)[1],mm*u);float hi=Math.max(1e-6f,rank(b,.93));
        for(int i=0;i<n;i++)b[i]=Math.min(1,b[i]/hi);return b;
    }
    /** Tone with the local contrast raised, so eyes and mouth hold up inside a pattern. */
    float[] crisp(double k){
        float[] a=blur(T,.5*u),b=blur(T,9*u);for(int i=0;i<n;i++)a[i]=(float)Math.max(0,Math.min(1,a[i]+k*(a[i]-b[i])));return a;
    }
    static int[] bands(float[] t,int k){int[] l=new int[t.length];for(int i=0;i<l.length;i++)l[i]=step(t[i],k);return l;}
    int at(double x,double y){return clamp((int)(y/px),h)*w+clamp((int)(x/px),w);}

    // ------------------------------------------------------------ art deco
    /** Fans standing on their points: arched rim, stepped sunrays, two sizes. Busy parts lose the black outline, not the fan. */
    void deco(){
        float[] t=blur(crisp(.8),.6*u),b=busy(2.6);double R0=Math.max(17*mid,8*line);int levels=2;double[] thr={-1,.42};
        int[] key=new int[n];int[] base=new int[levels],cols=new int[levels];int total=0;
        for(int v=0;v<levels;v++){double R=R0/(1<<v);cols[v]=(int)(o.widthMm/R/2)+4;base[v]=total;total+=cols[v]*((int)(heightMm/R)+4)*32;}
        float[] sum=new float[total],cnt=new float[total];double cut=line*.56;final int OUT=1<<28,RIM=1<<29,LOUD=1<<30;
        for(int i=0;i<n;i++){
            double x=(i%w+.5)*px-o.widthMm/2,y=(i/w+.5)*px+R0*.35;
            for(int v=levels-1;v>=0;v--){double R=R0/(1<<v);if(v>0&&R<5*line)continue;int r=(int)Math.ceil(y/R),c=0;double cx=0,cy=0,d=0;
                for(int e=0;e<2;e++,r--){double off=(r&1)==0?0:R;c=(int)Math.round((x-off)/(2*R));cx=c*2*R+off;cy=r*R;d=R-Math.hypot(x-cx,y-cy);if(d>=0)break;}
                double fan=b[at(cx+o.widthMm/2,cy-R0*.35)];if(v>0&&fan<thr[v])continue;
                d=Math.max(0,d);boolean loud=v==0;
                double side=Math.min(Math.hypot(x-cx-R,y-cy-R),Math.hypot(x-cx+R,y-cy-R))-R;
                int rays=v==0?9:5;double ax=x-cx,ay=cy+R-y,rho=Math.hypot(ax,ay),a=Math.atan2(ax,ay)/(Math.PI/2)+.5;
                int ray=Math.max(0,Math.min(rays-1,(int)(a*rays))),mids=Math.abs(ray-rays/2),f;
                double wide=Math.max(line*1.1,R*.085),second=cut+wide+Math.max(line*.9,R*.05),step=v==1?0:mids*R*.07;boolean out=Math.min(d,side)<cut,rim=false;
                if(out)f=29;else if(d<cut+wide){rim=true;f=30;}else if(v==0&&d<second){out=true;f=29;}
                else if(rho*Math.PI/2/rays<line*1.05)f=28;else if(v==0&&d<second+wide+step)f=26+ray%2;
                else f=ray*2+(rho>R*1.25?1:0);
                int row=Math.max(0,(int)Math.round(cy/R)+1),col=Math.max(0,Math.min(cols[v]-1,c+cols[v]/2)),k=Math.min(total-1,base[v]+(row*cols[v]+col)*32+f);
                float g=(float)Math.max(.002,1-(b[i]-.05)*5);sum[k]+=g*t[i];cnt[k]+=g;key[i]=k|(out?OUT:0)|(rim?RIM:0)|(loud?LOUD:0);break;}
        }
        int[] odd={6,6,5,3,2,1},even={7,5,3,2,1,0};
        for(int i=0;i<n;i++){int k=key[i];boolean out=(k&OUT)!=0,rim=(k&RIM)!=0,loud=(k&LOUD)!=0;k&=OUT-1;double m=sum[k]/cnt[k],q=Math.max(0,Math.min(1,(b[i]-.05)*5));int s=step(m+(t[i]-m)*q,6),f=k%32;
            if(out)role[i]=loud&&s>0?7:s==0?5:s==1?5:s==2?6:s<5?s==3?5:3:2;
            else if(rim)role[i]=s==5?1:s==0?2:s==1?2:s==2?2:s==3?1:0;
            else if(loud&&(f==28||f==27))role[i]=4;
            else role[i]=f<26&&f/2%2==1?odd[s]:even[s];
            if(role[i]==7)ink[i]=true;}
        boolean[] l=lines(.85,.40,4.5);for(int i=0;i<n;i++)if(l[i]&&b[i]>.3)ink[i]=true;
    }

    // ------------------------------------------------------------ cubism
    /** One straight cut (a, b, c) with two children, or a flat plane. */
    static final class Plane{double a,b,c,mean,x,y,area,turn,dx,dy,ca,sa,zoom;int id,family;Plane in,out,sheet;}
    private float[] tone;private int[] pts;private double pitch;private int across,planes;
    /** Tone of the photo as this large sheet sees it: shifted, turned and scaled about its middle. */
    int seen(Plane s,double x,double y){double X=x-s.x,Y=y-s.y;return at(s.x+s.dx+s.zoom*(X*s.ca-Y*s.sa),s.y+s.dy+s.zoom*(X*s.sa+Y*s.ca));}
    /** Cuts a plane along the line that best separates light and dark; the first cuts are free and become the shifted sheets. */
    Plane cut(int from,int to,int level,Plane sheet,double least){
        StyleKit.checkCancelled();Plane p=new Plane();int cnt=to-from;p.id=planes++;p.area=cnt*pitch*pitch;double sx=0,sy=0;
        for(int i=from;i<to;i++){sx+=pts[i]%across;sy+=pts[i]/across;}p.x=sx/Math.max(1,cnt)*pitch;p.y=sy/Math.max(1,cnt)*pitch;
        if(level==4){double a=(rnd.nextDouble()-.5)*.20,d=(1.8+1.8*rnd.nextDouble())*u,q=rnd.nextDouble()*6.283;p.ca=Math.cos(a);p.sa=Math.sin(a);p.dx=d*Math.cos(q);p.dy=d*Math.sin(q);p.zoom=.90+.14*rnd.nextDouble();p.turn=rnd.nextDouble()*3.1416;p.family=rnd.nextInt(3);sheet=p;}
        p.sheet=sheet;double s=0,q=0;float[] v=new float[cnt];
        if(sheet!=null)for(int i=0;i<cnt;i++){int j=pts[from+i];v[i]=tone[seen(sheet,j%across*pitch,j/across*pitch)];s+=v[i];q+=v[i]*v[i];}
        p.mean=cnt==0?.5:s/cnt;double err=(q-s*p.mean)*pitch*pitch;p.turn=rnd.nextDouble()*6.283;
        if(cnt<8||p.area<least*2||level>=4&&err<1.1*u*u*(p.area>450*u*u?.25:1)||level>13)return p;
        double best=-1;int tries=level<4?1:26;
        for(int k=0;k<tries;k++){double r=rnd.nextDouble(),e=rnd.nextGaussian();int j=pts[from+rnd.nextInt(cnt)];
            double a=level<4?(level%2==0?.45:1.95)+(r-.5)*1.3:sheet.turn+(int)(r*7)*Math.PI/7,X=j%across*pitch,Y=j/across*pitch;if(level<4){X=p.x+e*Math.sqrt(p.area)*.08;Y=p.y;}
            double ca=Math.cos(a),sa=Math.sin(a),c=X*ca+Y*sa,m=0;int z=0;
            for(int i=0;i<cnt;i++){int g=pts[from+i];if(g%across*pitch*ca+g/across*pitch*sa>c){z++;m+=v[i];}}
            double share=Math.min(z,cnt-z)*pitch*pitch;if(share<least)continue;double gain=level<4?1:m*m/z+(s-m)*(s-m)/(cnt-z)-s*s/cnt+1e-6;
            if(gain>best){best=gain;p.a=ca;p.b=sa;p.c=c;}}
        if(best<0)return p;
        int lo=from,hi=to-1;while(lo<=hi){int g=pts[lo];if(g%across*pitch*p.a+g/across*pitch*p.b>p.c)lo++;else{pts[lo]=pts[hi];pts[hi--]=g;}}
        p.in=cut(from,lo,level+1,sheet,least);p.out=cut(lo,to,level+1,sheet,least);return p;
    }
    void cubist(){
        tone=crisp(.5);float[] b=busy(2.6);pitch=Math.max(1.1*u,Math.sqrt(n*(double)px*px/40000));across=(int)(o.widthMm/pitch)+1;int down=(int)(heightMm/pitch)+1;
        pts=new int[across*down];for(int i=0;i<pts.length;i++)pts[i]=i;planes=0;Plane root=cut(0,pts.length,0,null,Math.max(6.5*u*u,9*line*line));
        boolean[] art=lines(1,.47,5.5);int[][] ramp={{7,5,3,1,0},{7,6,4,2,0},{7,5,3,2,1}};
        int[] id=new int[n],big=new int[n],l=new int[n];float[] mean=new float[n];boolean[] mark=new boolean[n];
        for(int i=0;i<n;i++){double x=i%w*px,y=i/w*px;Plane p=root;while(p.in!=null)p=p.a*x+p.b*y>p.c?p.in:p.out;Plane s=p.sheet==null?p:p.sheet;
            int j=p.sheet==null?i:seen(s,x,y);id[i]=p.id;big[i]=s.id;mean[i]=(float)p.mean;
            // Each plane is shaded as a folded card: one half lighter, one darker.
            double f=(x-p.x)*Math.cos(p.turn)+(y-p.y)*Math.sin(p.turn),v=p.mean+(p.area>55*u*u?f>0?.09:-.09:0)+.07*((p.id*7%5)/2.-1);
            l[i]=step(v,5);mark[i]=art[j]&&b[j]>.3;role[i]=l[i]==0&&v>.09?6:ramp[s.family][l[i]];ink[i]=role[i]==7||mark[i];}
        // Bold straight contours where light planes meet dark ones, and broken sheet edges.
        boolean[] e=new boolean[n],g=new boolean[n];double f=20*u;
        for(int y=0;y<h-1;y++)for(int x=0;x<w-1;x++){int i=y*w+x;for(int j=i+1;j<=i+w;j+=w-1){if(id[i]==id[j])continue;double z=vn(x*px/f,y*px/f,17);if(Math.abs(mean[i]-mean[j])>.26&&z>.3)e[i]=true;else if(big[i]!=big[j]&&z>.45)g[i]=true;}}
        float[] d=mmTo(e),c=mmTo(g);double wd=Math.max(line*.55,.7*u),thin=line*.55;for(int i=0;i<n;i++)if(d[i]<wd||c[i]<thin)ink[i]=true;
        tone=null;pts=null;
    }

    // ------------------------------------------------------------ bauhaus
    static final int SHAPES=11;
    /** Whether a point of the unit cell lies in the figure (turned in quarter steps). */
    static boolean figure(int s,int turn,double x,double y){
        for(int k=0;k<turn;k++){double t=x;x=y;y=1-t;}
        switch(s){
            case 0:return false;
            case 1:return Math.hypot(x-.5,y-.5)<.41;
            case 2:return x*x+y*y<1;
            case 3:return Math.hypot(x,y-.5)<.5;
            case 4:return x<.5;
            case 5:return x+y<1;
            case 6:{double r=x*x+y*y;return r<1&&r>.3;}
            case 7:return x*x+y*y<1&&(1-x)*(1-x)+(1-y)*(1-y)<1;
            case 8:return x*x+y*y<.36;
            case 9:return (int)(x*5)%2==0;
            default:{double r=Math.hypot(x-.5,y-.5);return r<.46&&r>.24||r<.1;}
        }
    }
    void bauhaus(){
        float[] t=blur(crisp(1),.45*u);double[] tone={1,.80,.62,.56,.43,.34,.20,.03};
        double big=8*Math.max(3*u,3.05*line);int depth=3;
        int nx=Math.max(1,(int)Math.round(o.widthMm/big));big=o.widthMm/nx;int ny=(int)Math.ceil(heightMm/big);
        int[] used=new int[SHAPES];double[] last=new double[6];
        for(int y=0;y<ny;y++)for(int x=0;x<nx;x++){StyleKit.checkCancelled();block(t,tone,x*big,y*big,big,0,depth,used);}
    }
    void block(float[] t,double[] tone,double x0,double y0,double s,int level,int depth,int[] used){
        if(y0>=heightMm)return;
        int g=16;double[] v=new double[g*g];double m=0,q=0;for(int k=0;k<g*g;k++){v[k]=t[at(x0+(k%g+.5)*s/g,y0+(k/g+.5)*s/g)];m+=v[k];q+=v[k]*v[k];}
        m/=g*g;double var=q/(g*g)-m*m;double chance=rnd.nextDouble();
        if(level<depth&&(var>new double[]{.007,.012,.018}[level]||level==0&&chance<.35)){double k=s/2;block(t,tone,x0,y0,k,level+1,depth,used);block(t,tone,x0+k,y0,k,level+1,depth,used);block(t,tone,x0,y0+k,k,level+1,depth,used);block(t,tone,x0+k,y0+k,k,level+1,depth,used);return;}
        double best=1e9;int bs=0,bt=0,bf=0,bb=0,total=1;for(int z:used)total+=z;boolean small=s<Math.max(5.2*line,4.4*u);
        for(int f=1;f<SHAPES;f++){if(f>=8&&s<9*line||small&&(f==6||f==7&&s<4*line||f==1&&s<3.4*line))continue;
            for(int r=0;r<(f==1||f==10?1:f==7||f==9?2:4);r++){double a=0;int c=0;for(int k=0;k<g*g;k++)if(figure(f,r,(k%g+.5)/g,(k/g+.5)/g)){a+=v[k];c++;}
                double in=a/c,out=(m*g*g-a)/(g*g-c),p=c/(double)(g*g),usage=used[f]/(double)total;
                double base=-p*(in-m)*(in-m)-(1-p)*(out-m)*(out-m)+usage*(small?.006:.05)+rnd.nextDouble()*(small?.002:.02);
                for(int i=0;i<8;i++)for(int j=0;j<8;j++){if(i==j)continue;double mean=p*tone[i]+(1-p)*tone[j];
                    double e=base+p*(in-tone[i])*(in-tone[i])+(1-p)*(out-tone[j])*(out-tone[j])+2.2*(mean-m)*(mean-m)*(small?.6:1);
                    if(!small)e-=.55*(p*(in-tone[i])*(in-tone[i])+(1-p)*(out-tone[j])*(out-tone[j]));if(i==2||j==2)e+=.006;if(i==3||j==3)e+=.004;if(e<best){best=e;bs=f;bt=r;bf=i;bb=j;}}}}
        // A calm small block may stay plain.
        if(small)for(int i=0;i<8;i++){double e=(m-tone[i])*(m-tone[i])+.002;if(e<best){best=e;bs=0;bf=bb=i;}}
        used[bs]++;int c0=(int)Math.floor(x0/px+.5),c1=(int)Math.floor((x0+s)/px+.5),r0=(int)Math.floor(y0/px+.5),r1=(int)Math.floor((y0+s)/px+.5);
        for(int y=Math.max(0,r0);y<Math.min(h,r1);y++)for(int x=c0;x<Math.min(w,c1);x++){int i=y*w+x;role[i]=figure(bs,bt,(x+.5-c0)/(c1-c0),(y+.5-r0)/(r1-r0))?bf:bb;ink[i]=role[i]==7;}
    }

    // ------------------------------------------------------------ op art
    void opArt(){
        int[] l=clean(bands(crisp(.6),4),4,4*u,Math.max(.4,min*.7));float[] a=blur(T,6*u),c=blur(T,2.2*u);double W=o.widthMm,H=heightMm,cell=Math.max(6.2*mid,2.6*(min+gap)+1),R=.62*Math.min(W,H),lift=9*u;
        for(int i=0;i<n;i++){double x=(i%w+.5)*px-W/2,y=(i/w+.5)*px-H*.46,r=Math.hypot(x,y)/R,z=r<1?Math.asin(Math.min(1,r*.93))/(Math.PI/2)/Math.max(1e-6,r)/.766:1;
            z=r<1?.62+.38*r*r*r*r:1;double k=lift*(.7*a[i]+.3*c[i]);
            double p=x*z+k*.8,q=y*z+k;boolean odd=(((int)Math.floor(p/cell)+(int)Math.floor(q/cell))&1)==0;
            int s=l[i];role[i]=odd?new int[]{4,2,1,0}[s]:new int[]{7,6,5,3}[s];if(role[i]==7)ink[i]=true;}
    }

    // ------------------------------------------------------------ memphis
    /** Closed band of the given width along a polyline. */
    static double[] ribbon(double[] p,double wd){
        int k=p.length/2;double[] o=new double[4*k];for(int i=0;i<k;i++){int a=Math.max(0,i-1),b=Math.min(k-1,i+1);double x=p[2*b]-p[2*a],y=p[2*b+1]-p[2*a+1],l=Math.hypot(x,y),f=1;
            if(i>0&&i<k-1){double x1=p[2*i]-p[2*a],y1=p[2*i+1]-p[2*a+1],l1=Math.hypot(x1,y1);f=Math.min(1.8,1/Math.max(.4,(x1*x+y1*y)/l1/l));}
            double nx=-y/l*wd/2*f,ny=x/l*wd/2*f;o[2*i]=p[2*i]+nx;o[2*i+1]=p[2*i+1]+ny;int j=2*k-1-i;o[2*j]=p[2*i]-nx;o[2*j+1]=p[2*i+1]-ny;}
        return o;
    }
    static double[] zigzag(double wd){double[] p=new double[12];for(int i=0;i<6;i++){p[2*i]=-.5+i*.2;p[2*i+1]=i%2==0?.13:-.13;}return ribbon(p,wd);}
    static double[] squiggle(double wd){double[] p=new double[82];for(int i=0;i<=40;i++){p[2*i]=-.5+i/40.;p[2*i+1]=.15*Math.sin(i/40.*2.5*2*Math.PI);}return ribbon(p,wd);}
    static double[] half(){double[] p=new double[42];for(int i=0;i<=20;i++){p[2*i]=.42*Math.cos(i*Math.PI/20);p[2*i+1]=.2-.42*Math.sin(i*Math.PI/20);}return p;}
    static final double[] TRI={0,-.4,.42,.33,-.42,.33},PLUS={-.12,-.4,.12,-.4,.12,-.12,.4,-.12,.4,.12,.12,.12,.12,.4,-.12,.4,-.12,.12,-.4,.12,-.4,-.12,-.12,-.12},
        BAR={-.5,-.1,.5,-.1,.5,.1,-.5,.1};
    void memphis(){
        int[] l=tones(5,1,0,14);float[] d=edgeDistance(l),b=calm();boolean[] k=lines(1.0,.46,3),used=new boolean[n];
        int[][] ground={{7,6,4,2,0},{7,6,4,2,1},{7,6,4,1,3},{7,6,5,3,0},{7,6,4,0,2}};double W=o.widthMm,H=heightMm;
        // Colour blocks: two slanted cuts and a disc.
        for(int i=0;i<n;i++){double x=i%w*px,y=i/w*px;int c=(x*.95+y*.3>W*.74?1:0)+(y*.96-x*.28>H*.36?2:0);if(Math.hypot(x-W*.10,y-H*.16)<W*.24)c=4;role[i]=ground[c][l[i]];ink[i]=l[i]==0||k[i];used[i]=!valid[i]||ink[i];}
        float[] kd=mmTo(ink);double sep=Math.max(.9*u,gap+.3);for(int i=0;i<n;i++)if(kd[i]<sep||d[i]<sep*.7)used[i]=true;
        int[][] marks={{},{1,5,2},{1,0,3},{3,1,5,0},{4,5,1,3}};patterns(used,b,l,sep);
        double[] size={30,21,14,9};double least=5*line;
        for(int pass=0;pass<size.length;pass++){double s0=Math.max(size[pass]*mid,least+(size.length-1-pass)*.6);int tries=(int)(n*(double)px*px/(s0*s0)*(pass==0?5:9));
            for(int z=0;z<tries;z++){if((z&511)==0)StyleKit.checkCancelled();
                int x=rnd.nextInt(w),y=rnd.nextInt(h),i=y*w+x,kind=rnd.nextInt(7),pick=rnd.nextInt(12);double s=s0*(.85+.3*rnd.nextDouble()),turn=rnd.nextInt(8)*Math.PI/4+.2;if(used[i]||l[i]==0||b[i]>(pass<3?.36:.42))continue;
                double wd=Math.max(.12,line*1.25/s);if(wd>.2&&(kind==0||kind==1))kind=3;
                double[] q=kind==0?squiggle(wd):kind==1?zigzag(wd):kind==2?TRI:kind==3?CIRCLE:kind==4?half():kind==5?PLUS:BAR;if(kind==5&&s*.24<line*1.1)q=TRI;if(kind>=2)s*=kind==6?.8:.62;if(s<least*.8)continue;
                double X=(x+.5)*px,Y=(y+.5)*px,sh=pass<3&&kind>=2?Math.max(line*1.1,s*.10):0;float[] p=place(q,X,Y,turn,s,s),p2=place(q,X+sh,Y+sh,turn,s,s);int tone=l[i];
                if(!free(p,used,l,tone)||sh>0&&!free(p2,used,l,tone))continue;
                int id=marks[tone][pick%marks[tone].length];boolean dark=sh==0&&pick>8&&tone>1;
                if(sh>0)fillMask(p2,ink);if(dark)fillMask(p,ink);else{scan(p,(yy,e,f)->{Arrays.fill(ink,yy*w+e,yy*w+f,false);return true;});fill(p,role,id==role[i]?(id==1?5:1):id);}
                block(p,used,sep);if(sh>0)block(p2,used,sep);}
        }
    }
    /** Big discs, slabs and triangles filled with checks, stripes, dots and grids, tucked behind the subject. */
    void patterns(boolean[] used,float[] b,int[] l,double sep){
        boolean[] m=new boolean[n],all=new boolean[n];double p=Math.max(3.2*u,line+slit+.3);
        for(int k=0;k<12;k++){StyleKit.checkCancelled();double s=(k<3?50:k<7?38:28)*S;int kind=k%4;double[] shape=k%3==0?CIRCLE:k%3==1?SQUARE:TRI;float[] best=null;double bx=0,by=0,most=.86;if(s<9*line)break;
            // The place where most of the shape shows.
            for(int z=0;z<160;z++){double x=rnd.nextDouble()*o.widthMm,y=rnd.nextDouble()*heightMm;float[] q=place(shape,x,y,.35+k*.9,s,s);int[] c=new int[2];
                scan(q,(yy,a,e)->{for(int i=yy*w+a;i<yy*w+e;i+=2){c[0]++;if(!used[i]&&!all[i]&&b[i]<.4&&l[i]>=2)c[1]++;}return true;});
                double v=c[1]/(double)Math.max(1,c[0]);if(v>most&&c[0]*2.*px*px>s*s*.22){most=v;best=q;bx=x;by=y;if(v>.97)break;}}
            if(best==null)continue;Arrays.fill(m,false);fillMask(best,m);for(int i=0;i<n;i++)m[i]=m[i]&&!all[i]&&(!used[i]||b[i]<.3&&l[i]>=2&&!ink[i]);
            m=drop(open(m,2*u),60*u*u,true);float[] e=mmTo(not(m));
            for(int i=0;i<n;i++)if(m[i]){double X=i%w*px-bx,Y=i/w*px-by,q=.7*(X+Y),r=.7*(X-Y);boolean v=kind==0?mod(q,2*p)<p:kind==1?Math.min(mod(X,2.2*p),mod(Y,2.2*p))<line*1.05:kind==2?Math.hypot(mod(q,2*p)-p,mod(r,2*p)-p)<p*.62:mod(Y+1.1*Math.abs(mod(X,4*p)-2*p),2*p)<p*.9;
                role[i]=new int[]{0,1,2,3,5}[(k*2+k/4)%5];ink[i]=e[i]<line*1.1||v;}
            for(int i=0;i<n;i++)all[i]|=m[i];
        }
        boolean any=false;for(boolean v:all)any|=v;if(any){float[] d=mmTo(all);for(int i=0;i<n;i++)if(d[i]<sep)used[i]=true;}
    }
    static final double[] SQUARE={-.4,-.4,.4,-.4,.4,.4,-.4,.4};
    static double mod(double a,double b){return a-b*Math.floor(a/b);}
    static boolean[] not(boolean[] m){boolean[] r=new boolean[m.length];for(int i=0;i<r.length;i++)r[i]=!m[i];return r;}
    boolean free(float[] p,boolean[] used,int[] l,int tone){
        for(int e=0;e<p.length;e+=2)if(p[e]<2||p[e+1]<2||p[e]>w-2||p[e+1]>h-2)return false;
        return scan(p,(yy,a,c)->{for(int j=yy*w+a;j<yy*w+c;j++)if(used[j]||l[j]!=tone)return false;return true;});
    }
    /** Marks a shape and a margin around it as taken. */
    void block(float[] p,boolean[] used,double mm){
        fillMask(p,used);double r=mm/px;for(int e=0,q=p.length-2;e<p.length;q=e,e+=2){int c=(int)(Math.hypot(p[e]-p[q],p[e+1]-p[q+1])/r)+1;
            for(int k=0;k<c;k++){double x=p[q]+(p[e]-p[q])*k/c,y=p[q+1]+(p[e+1]-p[q+1])*k/c;for(int yy=Math.max(0,(int)(y-r));yy<=Math.min(h-1,(int)(y+r));yy++)for(int xx=Math.max(0,(int)(x-r));xx<=Math.min(w-1,(int)(x+r));xx++)if(Math.hypot(xx+.5-x,yy+.5-y)<=r)used[yy*w+xx]=true;}}
    }

    // ------------------------------------------------------------ cut paper
    /** Seaweed of fat round lobes on a bent stem, drawn into a mask (mm). */
    void weed(double x,double y,double turn,double len,double bend,int lobes,boolean[] m){
        double X=x-Math.cos(turn)*len/2,Y=y-Math.sin(turn)*len/2,a=turn-bend/2;int k=lobes*2;double ds=len*.86/k;
        for(int i=0;i<=k;i++){double f=i/(double)k,wd=len*(.075-.02*f);fillMask(place(CIRCLE,X,Y,0,wd/.84,wd/.84),m);
            double nx=X+Math.cos(a)*ds,ny=Y+Math.sin(a)*ds;if(i<k)fillMask(place(ribbon(new double[]{X,Y,nx,ny},wd),0,0,0,1,1),m);
            if(i%2==1||i==k)for(int s=-1;s<=1;s+=2){double L=len*(i==k?.2:.18+.17*Math.sin(Math.PI*(.15+.75*f))),q=a+(i==k?0:s*(1.02-.2*f)),lw=Math.max(len*.145*(1-.2*f),line*1.6);
                fillMask(place(PETAL,X+Math.cos(q)*L*.5,Y+Math.sin(q)*L*.5,q+Math.PI/2,lw,L),m);if(i==k)break;}
            X=nx;Y=ny;a+=bend/k;}
    }
    static final double[] PETAL=curve(0,-.5,.36,-.5,.56,-.28,.46,.0,.38,.2,.3,.3,.3,.5,.1,.5,-.1,.5,-.3,.5,-.3,.3,-.38,.2,-.46,0,-.56,-.28,-.36,-.5,0,-.5);
    void cutouts(){
        // papers: cream, coral, teal, navy, then yellow for the leaves alone; each has its own shadow
        int[] paper={0,3,5,6,7,1},shade={2,4,6,7,7,2},l=new int[n];float[] soft=blur(T,1.3*u);
        double[] limit={.72,.46,.31,.11};for(int i=0;i<n;i++){double v=soft[i]+.05*(fbm(i%w*px/(9*u),i/w*px/(9*u),3)-.5);for(double q:limit)if(v<q)l[i]++;}l=clean(l,5,18*u,Math.max(.4,min*.7));
        float[] b=calm();int[] lev=new int[n];boolean[] taken=new boolean[n];
        double sh=Math.max(2*u,line*1.25);int dx=(int)Math.round(sh*.75/px),dy=(int)Math.round(sh/px);
        for(int i=0;i<n;i++){lev[i]=l[i];role[i]=paper[lev[i]];taken[i]=!valid[i]||b[i]>.4;}
        // Every darker sheet is a layer above and throws its shadow down and right.
        for(int y=dy;y<h;y++)for(int x=dx;x<w;x++){int i=y*w+x;if(lev[i-dy*w-dx]>lev[i])role[i]=shade[lev[i]];}
        boolean[] m=new boolean[n];double[] size={64,48,36,27,20};int[][] to={{1,5,2,1},{5,0,2,5},{5,0,1,3},{2,5,1,2},{3,1,2,5}};int turnOf=0;
        for(int pass=0;pass<size.length;pass++){double s=Math.max(size[pass]*mid,(14-pass)*line);int tries=(int)(n*(double)px*px/(s*s)*60);
            for(int z=0;z<tries;z++){if((z&63)==0)StyleKit.checkCancelled();int x=rnd.nextInt(w),y=rnd.nextInt(h),i=y*w+x;double a=-Math.PI/2+rnd.nextGaussian()*.6,bend=rnd.nextGaussian()*.7,len=s*(.9+.2*rnd.nextDouble());
                if(taken[i])continue;double X=(x+.5)*px,Y=(y+.5)*px;int bad=0;
                for(int e=-4;e<=4;e++)for(int f=-1;f<=1;f++){double U=X+Math.cos(a)*e*len/8-Math.sin(a)*f*len*.2,V=Y+Math.sin(a)*e*len/8+Math.cos(a)*f*len*.2;if(U<0||V<0||U>o.widthMm||V>heightMm)continue;int j=at(U,V);if(taken[j])bad+=4;else if(lev[j]!=lev[i])bad++;}
                if(bad>7)continue;int c=to[lev[i]][turnOf++%4],from=lev[i],j0=Math.max(0,(int)((Y-len)/px))*w,j1=Math.min(h,(int)((Y+len)/px))*w;
                Arrays.fill(m,false);weed(X,Y,a,len,bend,pass<2?4:3,m);
                for(int j=j0;j<j1;j++)if(m[j]&&(lev[j]!=from||b[j]>.55))m[j]=false;
                for(int j=j0;j<j1;j++)if(m[j]&&j%w+dx<w&&j+dy*w+dx<n){int t=j+dy*w+dx;if(!m[t]&&lev[t]==from&&role[t]==paper[from])role[t]=shade[from];}
                for(int j=j0;j<j1;j++)if(m[j]){role[j]=paper[c];taken[j]=true;}}
        }
        boolean[] k=lines(.85,.42,5);for(int i=0;i<n;i++)if(role[i]==7||k[i]&&b[i]>.35)ink[i]=true;
    }
}
