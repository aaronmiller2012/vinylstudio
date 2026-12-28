package com.halftonestudio;

/** Build 597: Palestinian, Rajasthani, Guatemalan, Filipino and East and southern African looks. Original patterns in the manner of each craft. */
final class StitchAndBeadLooks extends FlowPatternLooks {
    /** Colour of each role, bottom to top; the last is the ink. Pairs of like tone as in {@link MandalaLooks}. */
    static final int[][] COLORS={
        {0xfcf4e8,0xf0c8b0,0xb8d8c8,0xd8705c,0x5c9c88,0xa81c34,0x28585c,0x160e18},
        {0xfdf4e8,0xfcc4b0,0xbcc8f4,0xf06c60,0x6878dc,0xc81444,0x303c9c,0x170e24},
        {0xfdf4e4,0xf8cc88,0xb4dcd0,0xe87c4c,0x409c90,0xb41c38,0x245460,0x160f1c},
        {0xfffaf0,0xffd84c,0xa0e8d8,0xff8848,0x24b0b0,0xe4246c,0x4038b0,0x180d38},
        {0xfbf2e2,0xf0c890,0xb8d0e8,0xdc7c50,0x5488c0,0xa42828,0x203c80,0x0c1430},
        {0xfff6e8,0xffcc50,0xb0ecec,0xff7c50,0x28b0bc,0xd81c68,0x4434a8,0x180c34},
        {0xfff6e4,0xffcc3c,0x9ce4dc,0xff7c40,0x20a4ac,0xd81c58,0x3044ac,0x140d30},
        {0xfff6e0,0xffd034,0xb0e898,0xff8038,0x30a870,0xd81c4c,0x482c9c,0x180c2c},
        {0xfbf6ec,0xf4c8a0,0xacd4ec,0xe87c60,0x4c94c4,0xb42454,0x283c84,0x0e1028},
        {0xfffaf0,0xffcc98,0xb0dcf0,0xf88060,0x4898cc,0xc42448,0x283c94,0x0f0f30},
        {0xfff6e4,0xffd038,0xa4e4c4,0xff8038,0x28a88c,0xd42060,0x3c38a4,0x160c30},
        {0xfff4d8,0xfcd060,0xa8e4bc,0xf48048,0x34a884,0xd02c5c,0x3450a0,0x15122c},
        {0xfffcf4,0xffd43c,0xa4dcf4,0xff8434,0x2c9cd8,0xd82028,0x2440a8,0x0f0d1c},
        {0xfffcf0,0xffd03c,0xa8e4d4,0xff8040,0x28a894,0xd02030,0x2044a0,0x100e1c},
        {0xfbf8ee,0xecccac,0xb8d0ec,0xcc8c64,0x6890cc,0x8c3c30,0x24429c,0x0c1238}};
    /** Merges {role, into} for each sheet removed below the full count, in order. */
    static final int[][][] MERGE={
        {{3,4},{5,6},{2,1},{6,7},{1,0}},
        {{3,4},{5,6},{2,1},{6,7},{1,0}},
        {{3,4},{5,6},{2,1},{6,7},{1,0}},
        {{3,4},{5,6},{2,1},{6,7},{1,0}},
        {{3,4},{5,6},{2,1},{6,7},{1,0}},
        {{3,4},{5,6},{2,1},{6,7},{1,0}},
        {{3,4},{5,6},{2,1},{6,7},{1,0}},
        {{3,4},{5,6},{2,1},{6,7},{1,0}},
        {{3,4},{5,6},{2,1},{6,7},{1,0}},
        {{3,4},{5,6},{2,1},{6,7},{1,0}},
        {{3,4},{5,6},{2,1},{6,7},{1,0}},
        {{3,4},{5,6},{2,1},{6,7},{1,0}},
        {{3,4},{5,6},{2,1},{6,7},{1,0}},
        {{3,4},{5,6},{2,1},{6,7},{1,0}},
        {{3,4},{5,6},{2,1},{6,7},{1,0}}};
    StitchAndBeadLooks(int[] src,int sw,int sh,SignatureStylesEngine.Options o){super(src,sw,sh,o);}
    @Override void draw(){
        Pattern p;switch(look(o.kind)){
            case 0:p=this::tatreezCypress;break;
            case 1:p=this::tatreezStars;break;
            case 2:p=this::tatreezTents;break;
            case 3:p=this::leheriya;break;
            case 4:p=this::ajrakh;break;
            case 5:p=this::mirrorWork;break;
            case 6:p=this::huipilBands;break;
            case 7:p=this::huipilDiamonds;break;
            case 8:p=this::corteStripes;break;
            case 9:p=this::binakul;break;
            case 10:p=this::yakanDiamonds;break;
            case 11:p=this::banigMat;break;
            case 12:p=this::maasaiCollar;break;
            case 13:p=this::zuluTriangles;break;
            default:p=this::shweshwe;
        }
        paint(o.widthMm*.5,heightMm*.5,p);
    }

    private static final int[] YARN=OrnamentLooks.YARN;
    static int cellOf(double v,double c){return (int)Math.floor(v/c);}
    double stitch(double mm){return Math.max(mm*P,line+.45);}

    // ------------------------------------------------------------ Palestine
    int tatreezCypress(double x,double y,int i){
        double c=stitch(2.9);int A=26,a=cellOf(x,c),s=cellOf(a,A);a=mod(a,A);int b=cellOf(y,c)+(s&1)*20,V=40,r=cellOf(b,V),hue=(s&1)*COOL;b=mod(b,V);
        if(a==0||a==3)return LINE;if(a<3)return ACCENT+COOL-hue;if(a==4||a==25)return FIELD;int m=Math.abs(a-14)+(a>14?0:0);
        // a tall tree in four stepped tiers
        if(b<32){int tier=b/8,z=b%8,w=2+tier+z*3/4;if(m<=w)return m==0?FIELD+hue:m==w||z==7?LINE+hue:(m+z)%6<3?ACCENT+hue:EDGE+hue;return FIELD+hue;}
        if(b<35)return m<=1?LINE:FIELD+hue;return b==35||b==39?ACCENT+hue:m%4<2?LINE:FIELD+hue;
    }
    int tatreezStars(double x,double y,int i){
        double c=stitch(2.9);int A=32,a=cellOf(x,c),b=cellOf(y,c),r=cellOf(b,A/2),s;a+=(r&1)*16;s=cellOf(a,A);
        // stars in a slanting lattice of small teeth
        int u=Math.abs(mod(a,A)-16),v=Math.abs(mod(cellOf(y,c),A)-16),d=u+v;boolean in=true;if((cellOf(b,A)&0)!=0)in=false;
        a=cellOf(x,c);int p=mod(a,A)-16,q=mod(b,A)-16;u=Math.abs(p);v=Math.abs(q);d=u+v;int hue=0;double X=Math.abs(frac(x/(A*c))*A-16.5),Y=Math.abs(frac(y/(A*c))*A-16.5);if(d>16){u=16-u;v=16-v;d=u+v;hue=COOL;X=16-X;Y=16-Y;}
        if(d==16||d==15)return LINE;if(d==14||d==13)return (u&3)<2?ACCENT+COOL-hue:FIELD+hue;int m=Math.min(u,v),M=Math.max(u,v);if(m<=4&&M-m<=4){double seam=wide(.95)*.6/c;if(Math.min(Math.abs(X-Y)*.70711,Math.min(Math.abs(X),Math.abs(Y)))<seam)return FIELD+hue;}if(m<=4&&M-m<=4)return X>Y?ACCENT+hue:EDGE+hue;return FIELD+hue;
    }
    int tatreezTents(double x,double y,int i){
        double c=stitch(2.9);int V=22,b=cellOf(y,c),r=cellOf(b,V),a=cellOf(x,c)+(r&1)*15,A=30,hue=(r&1)*COOL;b=mod(b,V);if(b<2)return LINE;if(b==2||b==21)return FIELD;
        // nested tents, upright and hanging in turn
        int m=Math.abs(mod(a,A)-15),z=b-3,k=z*15/18-m;boolean up=k>=0;if(!up)k=-k-1;int n=k/2;int[] q=up?new int[]{LINE,FIELD,ACCENT,ACCENT,FIELD,LINE,EDGE,EDGE}:new int[]{LINE,FIELD,ACCENT+COOL,ACCENT+COOL,FIELD,LINE,EDGE+COOL,EDGE+COOL};return q[Math.min(n,7)]+(q[Math.min(n,7)]<COOL?hue*0:0);
    }

    // ------------------------------------------------------------ Rajasthan
    int leheriya(double x,double y,int i){
        double w=Math.max(4.6*P,line+slit*.5+.3),L=120*P,v=(y+tri(x/L)*L*.62)/w;int k=(int)Math.floor(v),g=cellOf(k,6),z=mod(k,6);
        // tied stripes: a broad colour, a white thread, a second colour
        return z==0||z==4?FIELD:z<4?new int[]{ACCENT,EDGE+COOL,EDGE,ACCENT+COOL}[mod(g,4)]:LINE;
    }
    int ajrakh(double x,double y,int i){
        double p=Math.max(68*P,21*(line+slit)),ed=wide(.75);int a=(int)Math.floor(x/p+.5),b=(int)Math.floor(y/p+.5);double X=x-a*p,Y=y-b*p,r=Math.hypot(X,Y)/p,t=turn(X,Y),e=ed/p;int hue=(a+b&1)*COOL;
        if(r<.47){if(r>.47-e)return LINE;if(r>.425)return FIELD;if(r>.425-e)return LINE;if(r>.33){double g=tri(t*16),q=(r-.33)/(.095-e);return g>q?ACCENT+COOL:FIELD+COOL;}if(r>.33-e)return LINE;
            double g=.13+.155*Math.pow(tri(t*8),.75);if(r<.055)return ACCENT;if(r<.055+e)return LINE;if(r<.12)return FIELD;if(r<g)return ACCENT+hue;return EDGE+COOL;}
        double U=.5-Math.abs(X)/p,V=.5-Math.abs(Y)/p,k=Math.hypot(U,V),f=tri(Math.atan2(V,U)*4/Math.PI);return k<.045?FIELD:k<.045+e?LINE:k<.10+.075*f?ACCENT:LINE+COOL;
    }
    int mirrorWork(double x,double y,int i){
        double p=Math.max(50*P,15*(line+slit)),ed=wide(.75);double[] c=hex(x,y,p);double r=Math.hypot(c[0],c[1])/p,t=turn(c[0],c[1]),e=ed/p;int hue=mod((int)c[3],2)*COOL;
        // a round mirror held by a stitched ring and a wreath of petals
        if(r<.135)return c[0]+c[1]<0?FIELD+COOL:SECOND+COOL;if(r<.135+e)return LINE;if(r<.205)return ACCENT+COOL-hue;if(r<.205+e)return FIELD+hue;double u=Math.abs(frac(t*8)-.5)*2,R=.285+.125*Math.sqrt(1-u*u*.94);if(r<R)return R-r<e||r*Math.sin((1-u)*Math.PI/8)<e*.55?LINE:r<.275?FIELD+COOL-hue:ACCENT+hue;
        double k=.577-r;return k<.075?FIELD:k<.075+e?LINE:EDGE+COOL-hue;
    }

    // ------------------------------------------------------------ Guatemala
    int huipilBands(double x,double y,int i){
        double c=stitch(2.9);int b=cellOf(y,c),V=58,r=cellOf(b,V),a=cellOf(x,c),hue=(r&1)*COOL;b=mod(b,V);
        if(b<16){int m=Math.abs(mod(a,16)-8),z=mod(b+m,24);if(b==0||b==15)return LINE;return z<4?FIELD:z<8?ACCENT+hue:z<11?LINE:z<15?EDGE+COOL-hue:z<18?FIELD+COOL-hue:SECOND+hue;}
        if(b<18)return ACCENT+COOL;if(b<20)return FIELD;if(b<22)return ACCENT;
        if(b<41){int m=Math.abs(mod(a,20)-10),v=Math.abs(b-31),d=m+v,k=mod(cellOf(a,20),3);return d<2?FIELD:d<5?k==0?ACCENT:k==1?ACCENT+COOL:EDGE:d<7?FIELD:d<9?k==0?EDGE+COOL:k==1?ACCENT:ACCENT+COOL:LINE;}
        if(b<43)return EDGE;if(b<45)return FIELD;if(b<47)return EDGE+COOL;int m=mod(a+(b<52?b-47:57-b),12);return m<4?ACCENT+hue:m<6?FIELD:m<10?EDGE+COOL-hue:LINE;
    }
    int huipilDiamonds(double x,double y,int i){
        double c=stitch(2.9);int A=44,V=52,a=cellOf(x,c),b=cellOf(y,c),s=cellOf(a+A/2,A),q=b+(s&1)*V/2,r=cellOf(q+V/2,V),m=Math.abs(mod(a+A/2,A)-A/2),v=Math.abs(mod(q+V/2,V)-V/2);
        // toothed diamonds, one inside the other
        int d=(m*V/A+v),tooth=mod(m-v,4)<2?1:0,k=(d+tooth)/4;return k==0?FIELD:k==6?LINE:YARN[mod(k*3+(s+r&1)*4+1,8)];
    }
    int corteStripes(double x,double y,int i){
        double c=stitch(2.9);int A=36,a=cellOf(x,c),s=cellOf(a,A);a=mod(a,A);int b=cellOf(y,c),hue=(s&1)*COOL;
        if(a<2)return ACCENT+hue;if(a<3)return FIELD;if(a<6)return LINE;if(a<8)return EDGE+COOL-hue;
        // tie-dyed figures between the stripes
        if(a<23){int m=Math.abs(a-15),z=mod(b,26),v=Math.abs(z-13),d=m+v;return d<3?ACCENT+hue:d<6?FIELD+hue:d<8?LINE:d<11&&m<6?FIELD+hue:v>10&&m<3?SECOND+hue:LINE+hue;}
        if(a<25)return EDGE+COOL-hue;if(a<28)return LINE;if(a<29)return FIELD;if(a<31)return ACCENT+COOL-hue;return mod(b+Math.abs(a-33),12)<6?FIELD+COOL-hue:LINE+hue;
    }

    // ------------------------------------------------------------ Philippines
    int binakul(double x,double y,int i){
        double q=Math.max(11*P,3.4*(line+.35)),L=8*q;int A=cellOf(x,L),B=cellOf(y,L);double X=x-(A+.5)*L,Y=y-(B+.5)*L,r=Math.hypot(X,Y)/(L*.5);int hue=(A+B&1)*COOL;boolean in=r<1;
        // round swellings push the checks outward
        if(in){double s=.42+.58*r*r;X*=s;Y*=s;}int k=cellOf(X,q)+cellOf(Y,q)&1;
        return in?k==0?hue==0?ACCENT:EDGE+COOL:FIELD+hue:k==0?LINE:FIELD+COOL-hue;
    }
    int yakanDiamonds(double x,double y,int i){
        double c=stitch(2.9);int A=36,a=cellOf(x,c),b=cellOf(y,c),m=Math.abs(mod(a,A)-18),v=Math.abs(mod(b,A)-18),d=m+v;int hue=0;if(d>18){m=18-m;v=18-v;d=m+v;hue=COOL;}
        if(d>=17)return LINE;if(d>=15)return FIELD+hue;if(d>=13)return LINE+hue;int k=mod(hue==0?b:a,8);
        if(d<3)return FIELD;if(d<5)return LINE;if(d<7)return ACCENT+COOL-hue;return k<2?ACCENT+hue:k<4?SECOND+hue:k<6?EDGE+COOL-hue:FIELD+hue;
    }
    int banigMat(double x,double y,int i){
        double c=Math.max(5.6*P,line+slit+.5),u=(x+y)*.70711/c,v=(y-x)*.70711/c;int a=(int)Math.floor(u),b=(int)Math.floor(v);boolean over=mod(a+b,4)<2;int k=mod(over?a:b,16);
        // dyed leaf strips cross two over, two under
        double z=over?frac(u):frac(v);if(Math.min(z,1-z)*c<line*.42)return LINE;return over?k<4?ACCENT:k<8?FIELD:k<12?EDGE+COOL:FIELD+COOL:k<4?EDGE:k<8?SECOND:k<12?ACCENT+COOL:SECOND+COOL;
    }

    // ------------------------------------------------------------ East and southern Africa
    int maasaiCollar(double x,double y,int i){
        double p=Math.max(86*P,26*(line+slit)),q=p*.056,ed=line*.5;double[] c=hex(x,y,p);double r=Math.hypot(c[0],c[1]),t=turn(c[0],c[1]);int hue=mod((int)c[3],2)*COOL,k=(int)Math.floor(r/q);
        // flat collars of beaded rings, crossed by bars of other colours
        if(k>=9){return r>p*.54?ACCENT+COOL:LINE;}if(k==0)return LINE;double f=frac(t*8+.5);boolean bar=Math.abs(f-.5)*2*Math.PI*r/8<q*.75&&k>2;if(r/q-k<ed/q&&k%2==1)return LINE;
        if(bar)return k%2==0?LINE:FIELD;return new int[]{LINE,FIELD,ACCENT,ACCENT,FIELD,EDGE+COOL,EDGE+COOL,FIELD,EDGE}[k]+0*hue;
    }
    int zuluTriangles(double x,double y,int i){
        double c=stitch(3.1);int V=16,A=32,b=cellOf(y,c),r=cellOf(b,V),a=cellOf(x,c)+(r>>1&1)*16;b=mod(b,V);if((r&1)!=0)b=V-1-b;int s=cellOf(a,A),m=Math.abs(mod(a,A)-16),k=b-m;int hue=(s+(r>>1)&1)*COOL;
        // points meet to form diamonds, split into nested colours
        if(k>=0)return k<2?LINE:k<5?FIELD+hue:k<9?ACCENT+hue:k<11?LINE:EDGE+COOL-hue;k=-k-1;return k<2?FIELD:k<5?ACCENT+COOL-hue:k<7?LINE:k<11?SECOND+COOL-hue:EDGE+hue;
    }
    int shweshwe(double x,double y,int i){
        double p=Math.max(58*P,18*(line+slit)),ed=wide(.8);int a=(int)Math.floor(x/p+.5),b=(int)Math.floor(y/p+.5);double X=x-a*p,Y=y-b*p,r=Math.hypot(X,Y)/p,t=turn(X,Y),e=ed/p;int hue=(a+b&1)*COOL;
        // printed wheels of slim petals inside pointed frames
        double g=tri(t*12),R=.36;if(r<.06)return FIELD;if(r<.11)return LINE;if(r<R)return g>.30+.28*Math.abs(r-.24)/.13?EDGE+hue:FIELD+hue;if(r<R+.035)return LINE+hue;if(r<R+.035+e*1.7)return FIELD;
        double k=Math.max(Math.abs(X),Math.abs(Y))/p,U=.5-Math.abs(X)/p,V=.5-Math.abs(Y)/p,d=U+V;if(d<.10)return FIELD+hue;if(d<.10+e)return LINE;if(d<.20)return ACCENT+COOL-hue;return .5-k<e*.55?FIELD:LINE+hue;
    }
}
