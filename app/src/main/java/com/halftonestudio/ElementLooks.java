package com.halftonestudio;

import java.util.Arrays;

/** Build 592: Wildfire, Lava Flow, Pixel Arcade. */
final class ElementLooks extends SignatureLooks {
    /** Colour of each role, bottom to top; the last is the ink. A null row is a look retired in 593. */
    static final int[][] COLORS={
        {0xfff3b8,0xffcf24,0xff9412,0xf4540e,0xc81a1c,0x74102a,0x35122e,0x120914},
        null,
        {0xfff0a2,0xffc31c,0xff7d0c,0xe0330f,0x851a22,0x6f8296,0x363b4b,0x101218},
        null,
        {0xfff4d2,0xffd33a,0x4fd3e6,0xff7058,0x31b366,0x3c5ee6,0x742aa6,0x150f30}};
    /** Merges {role, into} for each sheet removed below the full count, in order. */
    static final int[][][] MERGE={
        {{6,5},{1,2},{5,4},{3,2},{4,7}},
        null,
        {{5,6},{1,0},{4,3},{6,7},{2,3}},
        null,
        {{4,5},{2,1},{6,5},{1,0},{3,5}}};
    ElementLooks(int[] src,int sw,int sh,SignatureStylesEngine.Options o){super(src,sw,sh,o);}
    @Override void draw(){
        switch(look(o.kind)){
            case 0:wildfire();break;
            case 2:lava();break;
            default:arcade();
        }
    }

    // ------------------------------------------------------------ shared
    /** Edge direction and local detail 0..1. */
    float[] dir,busy;
    /** Scale of the showy motifs in calm areas: mostly the artwork size, a little the Detail setting. */
    final double C=.3*u+.7*S;
    void detail(){
        float[][] fl=flow(.8*u,3*u);dir=fl[0];float still=.06f*rank(fl[1],.95);busy=blur(fl[1],2.6*u);float hb=Math.max(1e-6f,rank(busy,.93));
        for(int i=0;i<n;i++){busy[i]=Math.min(1,busy[i]/hb);if(fl[1][i]<still)dir[i]=Float.NaN;}
    }
    /** Seeds (mm) no closer than their local spacing: {@code far} in calm, {@code near} in detailed areas. */
    double[] X,Y,R;int seeds;
    void scatter(double far,double near,int most){
        double floor=Math.sqrt(n*(double)px*px/(most*.8));near=Math.max(near,floor*.8);far=Math.max(far,near*1.15);
        int cap=(int)(n*(double)px*px/(near*near)*1.4)+16;X=new double[cap];Y=new double[cap];R=new double[cap];seeds=0;boolean[] used=new boolean[n];
        long at=rnd.nextInt(n),stride=611953;while(gcd(stride,n)!=1)stride+=2;
        for(int k=0;k<n&&seeds<cap;k++){at=(at+stride)%n;if((k&16383)==0)StyleKit.checkCancelled();int i=(int)at;if(used[i])continue;
            double r=far+(near-far)*Math.sqrt(busy[i]);X[seeds]=(i%w+.5)*px;Y[seeds]=(i/w+.5)*px;R[seeds++]=r;
            int x=i%w,y=i/w,q=(int)(r/px);for(int b=Math.max(0,y-q);b<=Math.min(h-1,y+q);b++){int s=(int)Math.sqrt(q*(double)q-(b-y)*(double)(b-y));Arrays.fill(used,b*w+Math.max(0,x-s),b*w+Math.min(w-1,x+s)+1,true);}}
    }
    static long gcd(long a,long b){return b==0?a:gcd(b,a%b);}
    /** Nearest seed of every cell; {@code wob} mm of organic wobble at scale {@code f} mm. */
    int[] cells(double wob,double f){
        double B=0;for(int i=0;i<seeds;i++)B+=R[i];final double b=B/Math.max(1,seeds);final int gw=(int)(o.widthMm/b)+1,gh=(int)(heightMm/b)+2;
        int[] head=new int[gw*gh],next=new int[seeds];Arrays.fill(head,-1);
        for(int i=0;i<seeds;i++){int c=Math.min(gh-1,(int)(Y[i]/b))*gw+Math.min(gw-1,(int)(X[i]/b));next[i]=head[c];head[c]=i;}
        int[] l=new int[n];
        ParallelGeometry.forRange(h,w*30L,(from,to)->{for(int yy=from;yy<to;yy++)for(int xx=0;xx<w;xx++){double x=(xx+.5)*px,y=(yy+.5)*px;
            if(wob>0){double p=x,q=y;x+=wob*2*(fbm(p/f,q/f,61)-.5);y+=wob*2*(fbm(p/f,q/f,67)-.5);}
            int cx=clamp((int)(x/b),gw),cy=clamp((int)(y/b),gh),best=0;double m=1e18;
            for(int r=0;r<gw+gh;r++){if(r>1&&(r-1)*b*(r-1)*b>m)break;
                for(int gy=Math.max(0,cy-r);gy<=Math.min(gh-1,cy+r);gy++)for(int gx=Math.max(0,cx-r);gx<=Math.min(gw-1,cx+r);gx+=gy==cy-r||gy==cy+r||r==0?1:Math.max(1,gx<cx?2*r:1)){
                    if(Math.max(Math.abs(gx-cx),Math.abs(gy-cy))!=r)continue;
                    for(int s=head[gy*gw+gx];s>=0;s=next[s]){double d=(X[s]-x)*(X[s]-x)+(Y[s]-y)*(Y[s]-y);if(d<m||d==m&&s<best){m=d;best=s;}}}}
            l[yy*w+xx]=best;}});
        StyleKit.checkCancelled();return l;
    }
    /** Moves the seeds to the middle of their cells for an even packing. */
    int[] relax(int rounds){
        int[] l=cells(0,1);for(int k=0;k<rounds;k++){double[] a=new double[seeds],b=new double[seeds];int[] c=new int[seeds];
            for(int i=0;i<n;i++){int s=l[i];a[s]+=i%w;b[s]+=i/w;c[s]++;}for(int s=0;s<seeds;s++)if(c[s]>0){X[s]=(a[s]/c[s]+.5)*px;Y[s]=(b[s]/c[s]+.5)*px;}l=cells(0,1);}
        return l;
    }
    /** Drawn features only: big dark areas are left to the pattern, apart from a rim. */
    boolean[] features(double mm,double thr,double area,double broad){
        boolean[] k=lines(mm,thr,area),big=open(k,broad*u);big=drop(big,16*u*u,true);big=morph(big,cells(.45*u),false);for(int i=0;i<n;i++)k[i]&=!big[i];return k;
    }
    int at(double x,double y){return clamp((int)(y/px),h)*w+clamp((int)(x/px),w);}

    // ------------------------------------------------------------ wildfire
    void wildfire(){
        detail();float[] t=blur(T,1.0*u);boolean[] k=features(.8,.46,2.5,1.5);for(int i=0;i<n;i++)role[i]=6-step(t[i],7);hold=t;
        double g=34*S;scatter(12*C,3.6*u,1300);Integer[] order=new Integer[seeds];for(int i=0;i<seeds;i++)order[i]=i;Arrays.sort(order,(a,b)->Double.compare(Y[a],Y[b]));
        // The upper tongues first, so every tip licks over the flame above it.
        for(int z=0;z<seeds;z++){int s=order[z];if((z&31)==0)StyleKit.checkCancelled();int i=at(X[s],Y[s]);if(busy[i]>.45)continue;double r=R[s],sway=1.7*(fbm(X[s]/g,Y[s]/g,71)-.5),a=sway;
            if(!Float.isNaN(dir[i])&&busy[i]>.2){double e=dir[i]+Math.PI/2;e=Math.atan2(Math.sin(e),Math.cos(e));if(e>Math.PI/2)e-=Math.PI;if(e<-Math.PI/2)e+=Math.PI;if(Math.abs(e)<.9)a=.3*sway+.7*e;}
            int id=6-step(t[i],7);double len=r*(2.7+.9*rnd.nextDouble()),wd=r*1.3,bend=(sway+rnd.nextGaussian()*.25>0?1:-1)*(.75+.45*rnd.nextDouble()),y=Y[s]+r*.8;boolean big=r>5*C;
            int out=Math.min(7,id+(big&&id<5&&id>0?2:1));
            held=t[i];tongue(X[s],y,a,len,wd,bend,out);
            if(big){tongue(X[s]-bend*wd*.36,y-r*.05,a-bend*.42,len*.62,wd*.55,-bend,out);tongue(X[s]+bend*wd*.30,y-r*.02,a+bend*.40,len*.5,wd*.5,bend,out);}
            double rim=Math.max(line*.85,.085*r),w1=wd-2*rim;if(w1<line*1.2)continue;
            tongue(X[s],y-rim,a,len*.8,w1,bend,id);
            double w2=w1*.62;if(big&&w2>line*2)tongue(X[s],y-rim*2,a,len*.56,w2,bend,Math.max(0,id-1));
            double w3=big?w1*.34:w1*.5;if(w3>line*1.2)tongue(X[s],y-rim*(big?3.2:2),a,len*(big?.33:.42),w3,bend,Math.max(0,id-(big?id>4?3:2:1)));
        }
        for(int i=0;i<n;i++)ink[i]=k[i];hold=null;
    }
    /** Photo tone and the seed tone of the current tongue: in detailed areas a flame only covers its own tone. */
    private float[] hold;private float held;
    /** One S-shaped flame, round foot at (x, y), rising along {@code turn} (0 = straight up). */
    void tongue(double x,double y,double turn,double len,double wd,double bend,int id){
        int k=17;float[] p=new float[4*k];double c=Math.cos(turn),q=Math.sin(turn);
        for(int i=0;i<k;i++){double f=i/(k-1.),s=f*f*(1.6-.6*f),half=wd/2*Math.sqrt(Math.max(0,1-Math.pow(1-Math.min(1,s/.26),2)))*Math.pow(Math.max(0,1-s),.95)*(1+.4*Math.sin(Math.PI*Math.min(1,s*1.8))),
                mid=bend*wd*(.5*Math.sin(s*Math.PI*1.7)*s-.08*s),up=-s*len;
            for(int e=0;e<2;e++){double a=mid+(e==0?-half:half);int j=e==0?i:2*k-1-i;p[2*j]=(float)((x+a*c-up*q)/px);p[2*j+1]=(float)((y+a*q+up*c)/px);}}
        scan(p,(yy,from,to)->{for(int i=yy*w+from;i<yy*w+to;i++)if(Math.abs(hold[i]-held)<.42-.36*Math.min(1,busy[i]*1.8))role[i]=id;return true;});
    }

    // ------------------------------------------------------------ lava
    void lava(){
        detail();float[] t=blur(T,1.0*u);scatter(14*C,4.6*u,1000);int[] l=cells(1.7*u,7*u);float[] e=blur(edgeDistance(l),.4*u);boolean[] k=features(.75,.38,2.5,1.5);
        for(int i=0;i<n;i++){int s=l[i];double x0=i%w*px,y0=i/w*px,r=R[s]*.6,v=t[i]+.10*(hash(s,8,1)-.5)*(1-busy[i]);
            boolean raft=v>=.62&&busy[i]<.35&&hash(s,9,4)<.20;if(raft)v=.5;double c=raft?r*.42:Math.max(slit*.55,r*(.10+.50*v)),x=e[i]/c;
            if(e[i]>c&&v<.62){ // crust: cold basalt, then a red skin
                double lx=(x0-X[s])/r,ly=(y0-Y[s])/r,z=.6*lx+.8*ly+.7*(fbm(x0/(5*u),y0/(5*u),91)-.5);
                if(v<.53){double edge=v<.18?-.62:-.20-(.53-v)*.6;role[i]=z<edge?5:6;ink[i]=busy[i]>.8||z>edge+.62;}else role[i]=z>-.1?4:3;
                continue;}
            if(v>=.62||raft&&e[i]<c*.45){ // molten: long folds that sag downhill
                double wx=x0+13*C*(fbm(x0/(22*C),y0/(22*C),93)-.5),q=8*fbm(wx/(20*C),y0/(56*C),95)+1.2*t[i],z=Math.abs(q-Math.floor(q)-.5)*2,hot=raft?.9:v;
                role[i]=z<.20+(.9-hot)*.9?2:z<.62+(.8-hot)*.8?1:0;if(z<(.72-hot)*1.6)role[i]=3;continue;}
            role[i]=raft?x<.7?2:3:v<.18?x<.55?3:4:v<.36?x<.45?2:3:x<.4?1:x<.75?2:3;}
        for(int i=0;i<n;i++)ink[i]|=k[i];
    }

    // ------------------------------------------------------------ arcade
    void arcade(){
        detail();int fine=Math.max((int)Math.ceil(Math.max(1.35*u,Math.max(slit,line)+px*.5)/px),2),W=(w+fine-1)/fine,H=(h+fine-1)/fine;float[] t=blur(T,.45*fine*px),warm=blur(lab[1],3*u),yel=blur(lab[2],3*u);
        int[] cool={0,2,5,6,7},hot={0,1,3,6,7};int[] r=new int[W*H];double[] bay={0,.5,.75,.25};final int B=4;
        for(int by=0;by<H;by+=B)for(int bx=0;bx<W;bx+=B){double m=0;float lo=9,hi=-9;for(int y=by;y<by+B;y++)for(int x=bx;x<bx+B;x++){int i=cell(x,y,fine);m=Math.max(m,busy[i]);lo=Math.min(lo,t[i]);hi=Math.max(hi,t[i]);}
            int size=m<.25&&hi-lo<.14?4:m<.5&&hi-lo<.3?2:1;
            for(int y=by;y<Math.min(H,by+B);y++)for(int x=bx;x<Math.min(W,bx+B);x++){int qx=x/size*size,qy=y/size*size,i=cell(qx+size/2,qy+size/2,fine);
                double v=(1-t[i])*4.7-.35;int k=(int)Math.floor(v);double f=v-k;f=size==1?f>.5?1:0:f>.72?1:f<.28?0:(x/2+y/2&1)==0?1:0;int q=Math.max(0,Math.min(4,k+(int)f));
                int c=(warm[i]>8||yel[i]>18?hot:cool)[q];r[y*W+x]=c==6&&size>1&&(x/2+y/2&1)==0?5:c;}}
        boolean[] taken=new boolean[W*H];final int g0=H-Math.max(6,Math.min(10,H/10));
        // The ground: grass over bricks, under a whole picture only.
        boolean whole=true;for(boolean v:valid)whole&=v;
        if(whole)for(int y=g0-1;y<H;y++)for(int x=0;x<W;x++){int d=y-g0,j=y*W+x,tuft=x*7%5;if(d<0&&tuft>1)continue;boolean seam=(d-3)%3==2||(x+((d-3)/3%2)*3)%6==0;r[j]=d<2||d==2&&tuft<3?4:d==2?7:seam?6:3;taken[j]=true;}
        // Scan bars glow through the big dark areas.
        for(int y=1;y<H-1;y+=3)for(int x=1;x<W-1;x++){boolean deep=true;for(int q=-2;q<=2&&deep;q++)for(int p=-2;p<=2&&deep;p++){int j=Math.max(0,Math.min(H-1,y+q))*W+Math.max(0,Math.min(W-1,x+p));deep=!taken[j]&&(r[j]==7||r[j]==-6);}if(deep)r[y*W+x]=-6;}
        for(int i=0;i<n;i++)role[i]=Math.abs(r[i/w/fine*W+i%w/fine]);
        for(int i=0;i<n;i++)if(role[i]==7){ink[i]=true;role[i]=6;}
    }
    int cell(int x,int y,int f){return clamp(y*f+f/2,h)*w+clamp(x*f+f/2,w);}
}
