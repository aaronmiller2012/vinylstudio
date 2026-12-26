package com.halftonestudio;

/** Build 595: tile, Japanese pattern, quilt, inlay and basket looks. Original patterns in the manner of each craft. */
class CraftPatternLooks extends MandalaLooks {
    /** Colour of each role, bottom to top; the last is the ink. Pairs of like tone as in {@link MandalaLooks}. */
    static final int[][] COLORS={
        {0xfdf6e6,0xf4c95d,0x8fd8cf,0xe0823d,0x1fa5a0,0xb5402f,0x1b5fa8,0x0d1b3e},
        {0xfbf4e2,0xf0d08a,0x7fd4d8,0xd98b3a,0x1e9ab0,0x8f3a2a,0x1c4fa0,0x0f1a3a},
        {0xfffaf0,0xffd9b0,0xa9e2e6,0xf0633c,0x25a9b8,0xc22a2a,0x1d4fb4,0x0c1b4a},
        {0xfbf7ec,0xe8d5a8,0xa9c8e6,0xd98a5a,0x4f86c0,0x9c3b46,0x254a8c,0x0e1838},
        {0xfff8ea,0xf8d08a,0x9fdce0,0xf28a5c,0x2f9fb8,0xc23b4e,0x1f5597,0x0e1a3c},
        {0xfff3dc,0xf3cd86,0xbcdcae,0xe39a4c,0x5fa884,0xa4502c,0x1f6a68,0x1c1220},
        {0xfff3dc,0xffce62,0xb4dccb,0xf2803c,0x3f9f98,0xb2283a,0x274f8c,0x17112a},
        {0xfff7ea,0xffd76e,0xb6e3e8,0xff8f73,0x4fb3c8,0xd02f6a,0x3a4ba6,0x1a1238},
        {0xfdf4e2,0xf9c859,0xa8d8e4,0xec7a34,0x3590b8,0xb4263c,0x26437f,0x131329},
        {0xfbeccd,0xefc27a,0xcbb79a,0xd58a45,0x9a7f63,0x8f4526,0x5b3d35,0x1b100c},
        {0xfdf0d4,0xf2c67c,0xd9c4a4,0xdd8d40,0xa98a63,0x9a431f,0x58453a,0x1a110d},
        {0xfaf3e4,0xeccb84,0xbcd6c4,0xd6893f,0x5f9f86,0x9c2a30,0x1f5a50,0x1a1218},
        {0xfcefd2,0xf1c878,0xdcb98c,0xdc8440,0xb4824f,0x9c3524,0x5a3a2c,0x1a0f0b},
        {0xfdf0cf,0xf3c768,0xc9cf9a,0xe0893a,0x88a05c,0xa03a22,0x3f5a3c,0x1a130d},
        {0xfffaf0,0xffd23f,0xa8e2f0,0xff8238,0x25a8c8,0xd4213f,0x2b46b0,0x120f2e}};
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
    CraftPatternLooks(int[] src,int sw,int sh,SignatureStylesEngine.Options o){super(src,sw,sh,o);}
    @Override void draw(){
        Pattern p;switch(look(o.kind)){
            case 0:p=this::zellige;break;
            case 1:p=this::starCross;break;
            case 2:p=this::iznik;break;
            case 3:p=this::sashiko;break;
            case 4:p=this::seigaiha;break;
            case 5:p=this::kumiko;break;
            case 6:p=this::logCabin;break;
            case 7:p=this::weddingRing;break;
            case 8:p=this::flyingGeese;break;
            case 9:p=this::herringbone;break;
            case 10:p=this::cubeParquet;break;
            case 11:p=this::stoneInlay;break;
            case 12:p=this::coiledBasket;break;
            case 13:p=this::twillBasket;break;
            default:p=this::beadwork;
        }
        paint(o.widthMm*.5,heightMm*.5,p);
    }

    // ------------------------------------------------------------ shared
    static int mod(int a,int k){a%=k;return a<0?a+k:a;}
    static double tri(double v){return Math.abs(frac(v)-.5)*2;}
    static final double Q3=Math.sqrt(3);
    /** Centre of the hexagon of width p that holds a point: x, y from the centre, column, row. */
    static double[] hex(double x,double y,double p){
        double ry=p*Q3;double a=Math.floor(x/p+.5),b=Math.floor(y/ry+.5),X=x-a*p,Y=y-b*ry,c=Math.floor(x/p),d=Math.floor(y/ry),U=x-(c+.5)*p,V=y-(d+.5)*ry;
        return X*X+Y*Y<=U*U+V*V?new double[]{X,Y,a*2,b*2}:new double[]{U,V,c*2+1,d*2+1};
    }
    /** Star made by two rays from the middle of every side of a regular polygon; above 0 inside the star. */
    static double girih(double x,double y,int sides,double apothem,double shift,double lean){
        double s=2*Math.PI/sides,f=Math.atan2(y,x)-shift;f-=Math.floor(f/s+.5)*s;double r=Math.hypot(x,y);
        return (apothem-r*Math.cos(f))*Math.cos(lean)-r*Math.abs(Math.sin(f))*Math.sin(lean);
    }

    // ------------------------------------------------------------ tile
    int zellige(double x,double y,int i){
        double p=Math.max(46*P,14*(line+slit)),s=p/(1+Math.sqrt(2)),X=x-Math.floor(x/p+.5)*p,Y=y-Math.floor(y/p+.5)*p,ax=Math.abs(X),ay=Math.abs(Y),ed=wide(.75),half=Math.max(1.15*P,slit*.55);
        boolean oct=(ax+ay)/Math.sqrt(2)<p/2;double e=oct?girih(X,Y,8,p/2,0,1.18):girih(ax-p/2,ay-p/2,4,s/2,Math.PI/4,1.18);
        double d=Math.abs(e);if(d<half)return STRAP;if(d<half+ed)return EDGE;
        if(!oct)return e>0?ACCENT+COOL:SECOND;
        if(e<0)return ACCENT+COOL;
        double q=e-half-ed,b=Math.max(line+slit*.3,2.6*P);return q<b?FIELD+COOL:q<b+ed?LINE+COOL:q<2.2*b+ed?ACCENT:q<2.2*b+2*ed?LINE:q<3.6*b?SECOND+COOL:FIELD;
    }
    int starCross(double x,double y,int i){
        double p=Math.max(40*P,12*(line+slit));int a=(int)Math.floor(x/p+.5),b=(int)Math.floor(y/p+.5);double X=Math.abs(x-a*p),Y=Math.abs(y-b*p),side=p/(2*Math.sqrt(2)),ed=wide(.8);
        double e=side-Math.min(Math.max(X,Y),(X+Y)/Math.sqrt(2)),w=Math.max(line+slit*.2,2.1*P);
        if(Math.abs(e)<ed*.6)return LINE;
        if(e>0){int hue=(a+b&1)*COOL;if(e<w)return FIELD+hue;if(e<w+ed)return EDGE+hue;double r=Math.hypot(X,Y),g=Math.cos(8*Math.atan2(Y,X));
            double q=side*(.42+.16*g);return r<side*.17?FIELD+COOL-hue:r<q?SECOND+hue:r<q+ed?LINE+hue:ACCENT+hue;}
        e=-e;double cx=p/2-X,cy=p/2-Y,k=Math.max(cx,cy),t=Math.min(cx,cy);
        if(e<w)return SECOND+COOL;if(e<w+ed)return LINE;return k+t<side*.32?FIELD:k+t<side*.32+ed?LINE:EDGE+COOL;
    }
    int iznik(double x,double y,int i){
        double p=Math.max(50*P,16*(line+slit));double[] c=hex(x,y,p);double r=Math.hypot(c[0],c[1])/p,t=turn(c[0],c[1]),ed=wide(.75)/p;int hue=mod((int)c[3],2)*COOL;
        // the flower: six broad petals, a tulip tongue in each, six leaves reaching to the neighbours
        double g=tri(t*6+.5),f=tri(t*6),petal=.15+.17*Math.pow(1-g,.55),leaf=.30+.27*Math.pow(Math.max(0,1-f*2.1),.8);
        if(r<.06)return FIELD+hue;if(r<.06+ed)return LINE;if(r<.115)return ACCENT+hue;if(r<.115+ed)return LINE+hue;
        if(r<petal){double z=(1-g)*r;return petal-r<ed*1.1?LINE+hue:r<.15+.10*(1-g*2.2)&&g<.42?EDGE+COOL-hue:ACCENT+hue;}
        if(r<petal+Math.max(line,1.5*P)/p)return FIELD+hue;
        if(f<.48&&r<leaf&&r>.2)return leaf-r<ed||f>.38?LINE+COOL:f<.07?FIELD:EDGE+COOL-hue;
        double far=1-r/.577;return far<.13?ACCENT+COOL-hue:far<.13+ed*1.7?LINE:FIELD+COOL;
    }

    // ------------------------------------------------------------ Japanese pattern
    int sashiko(double x,double y,int i){
        double p=Math.max(30*P,9*(line+slit)),R=p/Math.sqrt(2),st=wide(1.05);int in=0;double near=1e9,at=0;int a=(int)Math.floor(x/p+.5),b=(int)Math.floor(y/p+.5),lens=0;
        for(int c=a-1;c<=a+1;c++)for(int d=b-1;d<=b+1;d++){double X=x-c*p,Y=y-d*p,e=Math.hypot(X,Y)-R;if(e<0){in++;}if(Math.abs(e)<near){near=Math.abs(e);at=turn(X,Y);}}
        int hue=(a+b&1)*COOL;
        if(near<st*.8)return frac(at*24)<.64?FIELD+hue:EDGE+hue;
        if(in>1)return near>p*.075?ACCENT+hue:EDGE+hue;
        double X=Math.abs(x-a*p),Y=Math.abs(y-b*p),k=X+Y;return k<p*.10?FIELD+hue:k<p*.10+st?LINE:k<p*.25?SECOND+hue:LINE+hue;
    }
    int seigaiha(double x,double y,int i){
        double R=Math.max(25*P,7.2*(line+slit)),rise=R*.5,ed=wide(.75);int j0=(int)Math.floor(y/rise);
        for(int j=j0+3;j>=j0-1;j--){double off=(j&1)*R;int s=(int)Math.floor((x-off)/(2*R)+.5);double d=Math.hypot(x-off-s*2*R,y-j*rise);if(d>=R)continue;
            int hue=((mod(j,4)<2)?0:COOL);double e=R-d;if(e<ed)return LINE+hue;double z=(e-ed)/(R-ed);
            return z<.17?FIELD+hue:z<.30?EDGE+hue:z<.47?ACCENT+COOL-hue:z<.60?FIELD+hue:z<.74?EDGE+COOL-hue:SECOND+hue;}
        return LINE;
    }
    int kumiko(double x,double y,int i){
        double L=Math.max(34*P,11*(line+slit)),H=L*Q3/2,b0=y/H,b1=(x*Q3/2-y/2)/H,b2=(-x*Q3/2-y/2)/H;int up=mod((int)(Math.floor(b0)+Math.floor(b1)+Math.floor(b2)),2);
        double u0=frac(b0),u1=frac(b1),u2=frac(b2);if(u0+u1+u2>1.5){u0=1-u0;u1=1-u1;u2=1-u2;up=1;}else up=0;
        double m=Math.min(u0,Math.min(u1,u2)),M=Math.max(u0,Math.max(u1,u2)),mid=u0+u1+u2-m-M;int k=m==u0?0:m==u1?1:2;
        double half=Math.max(line*.5,.62*P),near=Math.min(m*H,(mid-m)*H/Q3);if(near<half)return FIELD;if(near<half+wide(.7))return LINE;
        double in=near-half-wide(.7);int hue=(up^(k&1))*COOL;if(in>Math.max(line*.7,1.5*P))return k==0?FIELD+COOL-hue:SECOND+hue;
        return k==0?SECOND+hue:k==1?ACCENT+hue:EDGE+hue;
    }

    // ------------------------------------------------------------ quilts
    int logCabin(double x,double y,int i){
        double c=Math.max(2.9*P,line+.45),p=13*c;int s=(int)Math.floor(x/p+.5),r=(int)Math.floor(y/p+.5);double X=x-s*p,Y=y-r*p;if((s+r&1)!=0){X=-X;Y=-Y;}
        double k=Math.max(Math.abs(X),Math.abs(Y));int ring=(int)Math.floor((k+c*.5)/c),hue=(mod(s,4)/2+mod(r,4)/2&1)*COOL;
        if(ring<=1)return ring==0?FIELD:ACCENT+COOL;
        boolean light=X>Y&&X>-Y||Y<=X&&Y<=-X; // right and top logs light, left and bottom dark
        return light?((ring&1)==0?FIELD+hue:SECOND+hue):((ring&1)==0?EDGE+COOL:ACCENT);
    }
    int weddingRing(double x,double y,int i){
        double p=Math.max(46*P,13*(line+slit)),R=p*.635,w=p*.155,ed=wide(.65);int a=(int)Math.floor(x/p+.5),b=(int)Math.floor(y/p+.5),hits=0,part=0,in=0;double edge=1e9;
        for(int c=a-1;c<=a+1;c++)for(int d=b-1;d<=b+1;d++){double X=x-c*p,Y=y-d*p,e=Math.hypot(X,Y)-R;if(e<0)in++;edge=Math.min(edge,Math.abs(Math.abs(e)-w/2));if(Math.abs(e)<w/2){hits++;
            double z=turn(X,Y)*24+.5;int q=(int)Math.floor(z);double g=(.5-Math.abs(frac(z)-.5))*2*Math.PI*R/24;part=g<ed*.45?LINE:new int[]{ACCENT,FIELD+COOL,EDGE+COOL,SECOND,EDGE,ACCENT+COOL}[mod(q+(c+d&1)*3,6)];}}
        if(edge<ed*.5)return LINE;if(hits>1)return (a+b&1)==0?EDGE:EDGE+COOL;if(hits==1)return part;
        double X=x-a*p,Y=y-b*p,r=Math.hypot(X,Y);if(in>1)return SECOND+COOL;
        double z=tri(turn(X,Y)*4);return r<p*(.10+.09*z)?ACCENT+COOL:r<p*(.10+.09*z)+ed?FIELD+COOL:FIELD;
    }
    int flyingGeese(double x,double y,int i){
        double W=Math.max(23*P,7*(line+slit)),band=W*1.32,h=W/2;int s=(int)Math.floor(x/band+.5);double X=x-s*band,ed=wide(.6);boolean down=(s&1)!=0;double Y=down?-y:y;
        if(Math.abs(X)>W/2){double e=(Math.abs(X)-W/2)/(band-W)*2;return e<.36?LINE:EDGE+COOL;}
        double v=Y/h+(s&3)*.5;int r=(int)Math.floor(v);v-=r;double g=Math.abs(X)/(W/2),e=(v-g)*h/Math.sqrt(2);int hue=(mod(r,6)<3?0:COOL)^(down?COOL:0);
        if(v*h<ed||Math.abs(e)<ed*.5)return LINE;if(e<0)return mod(r,2)==0?FIELD+hue:SECOND+COOL-hue;
        return e>W*.10&&v<.86?(mod(r,3)==0?FIELD+COOL-hue:ACCENT+COOL-hue):EDGE+hue;
    }

    // ------------------------------------------------------------ inlay
    int herringbone(double x,double y,int i){
        final int N=5;double w=Math.max(7.4*P,2.6*(line+slit)),u=(x+y)*.70710678/w,v=(y-x)*.70710678/w;int a=(int)Math.floor(u),b=(int)Math.floor(v),m=mod(a-b,2*N);boolean flat=m<N;
        double along=flat?m+frac(u):m-N+1-frac(v),across=flat?frac(v):frac(u);int id=flat?a-m:a,id2=flat?b:b+m-N;double h=hash(id,id2,flat?61:62);int hue=flat?0:COOL;
        double e=Math.min(Math.min(across,1-across),Math.min(along,N-along))*w;if(e<line*.5)return LINE;
        double k=line*.5/w+.02,z=Math.abs(across-.5);if(z<Math.max(line*.5/w,.075)&&along>.8&&along<N-.8)return h<.5?FIELD+hue:EDGE+hue;
        return h<.34?ACCENT+hue:h<.66?SECOND+hue:h<.86?EDGE+COOL-hue:FIELD+hue;
    }
    int cubeParquet(double x,double y,int i){
        double p=Math.max(33*P,10*(line+slit));double[] c=hex(x,y,p);double t=frac(turn(c[0],c[1])+.25+1/6.);int f=(int)(t*3);double g=(f*120-150)*Math.PI/180,L=p/Q3;
        // coordinates along the two edges of the rhombus that leaves the centre
        double A=g,B=g+2*Math.PI/3,ax=Math.cos(A),ay=Math.sin(A),bx=Math.cos(B),by=Math.sin(B),D=ax*by-ay*bx,m=(c[0]*by-c[1]*bx)/D/L,n=(ax*c[1]-ay*c[0])/D/L;
        double e=Math.min(Math.min(m,1-m),Math.min(n,1-n))*L*Q3/2,w=Math.max(line+slit*.2,2.0*P);int hue=mod((int)c[3],2)*COOL;
        if(e<line*.5)return LINE;int face=f==0?FIELD:f==1?ACCENT:EDGE;
        if(e<w+line*.5)return face+hue;if(e<w+line*.5+wide(.8))return f==2?SECOND+hue:LINE+hue;
        return f==0?SECOND+COOL-hue:f==1?EDGE+COOL-hue:ACCENT+COOL-hue;
    }
    int stoneInlay(double x,double y,int i){
        double p=Math.max(58*P,18*(line+slit)),ed=wide(.7);int a=(int)Math.floor(x/p+.5),b=(int)Math.floor(y/p+.5);double X=x-a*p,Y=y-b*p,r=Math.hypot(X,Y),R=p*.5,t=turn(X,Y);int hue=(a+b&1)*COOL;
        double z=r/R;if(r>R-ed*.5&&r<R+ed*.5)return LINE;
        if(z<1){if(z>.86)return FIELD;if(z>.86-ed/R)return LINE;
            if(z>.58){int c=20;double q=(z-.58)/(.28-ed/R),g=tri(t*c);return q>g?EDGE+hue:FIELD+COOL;}
            if(z>.58-ed/R)return LINE;if(z>.47)return SECOND;if(z>.47-ed/R)return LINE;
            double star=.20+.24*Math.pow(tri(t*8),1.2);return z<.10?FIELD+hue:z<star?ACCENT+COOL-hue:z<star+ed/R?LINE:SECOND+COOL-hue;}
        double cx=p/2-Math.abs(X),cy=p/2-Math.abs(Y),k=Math.hypot(cx,cy);double small=p*.15;
        if(k<small)return k<small*.55?EDGE+COOL:FIELD;if(k<small+ed)return LINE;
        return (((int)Math.floor((x+y)/(p*.09))+(int)Math.floor((x-y)/(p*.09)))&1)==0?ACCENT:FIELD+COOL;
    }

    // ------------------------------------------------------------ baskets and beads
    int coiledBasket(double x,double y,int i){
        double c=Math.max(4.1*P,line+slit+.2),r=Math.hypot(x,y),t=turn(x,y);double q=r/c+t;int k=(int)Math.floor(q);double z=frac(q)*c;if(k<1)return EDGE;
        if(z<line*.55)return LINE;
        // stepped blades that lean one way, then the other
        int N=10,leg=mod(k/7,2)==0?mod(k,7):7-mod(k,7);double s=frac(t*N+leg*.075+(k/7)*.13);int hue=(k/14&1)*COOL;double step=c/(2*Math.PI*r/N);
        if(mod(k,14)==13)return ACCENT+COOL;if(mod(k,14)==0)return EDGE;
        return s<.15?EDGE+hue:s<.34?ACCENT+hue:s<.50?SECOND+hue:s<.66?EDGE+COOL-hue:FIELD+hue;
    }
    int twillBasket(double x,double y,int i){
        double c=Math.max(3.3*P,line+.5);int a=(int)Math.floor(x/c+.5),b=(int)Math.floor(y/c+.5),V=36,m=Math.abs(mod(a+V/2,V)-V/2),n=Math.abs(mod(b+V/2,V)-V/2);
        boolean over=mod(m+n,6)<3;int ring=(m+n)/12;double z=over?frac(y/c+.5):frac(x/c+.5);if(Math.min(z,1-z)*c<line*.36&&(over?(b&1):(a&1))==0)return LINE;
        if(over)return ring==0?ACCENT:ring==1?EDGE+COOL:ACCENT+COOL;return ring==1?SECOND+COOL:FIELD;
    }
    int beadwork(double x,double y,int i){
        double c=Math.max(4.7*P,line+slit*1.6+.5);int a=(int)Math.floor(x/c+.5),b=(int)Math.floor(y/c+.5);double X=Math.abs(x-a*c)/c,Y=Math.abs(y-b*c)/c;
        // barrel beads: rounded corners, thread between the rows
        double k=Math.pow(Math.pow(X/.47,3.2)+Math.pow(Y/.40,3.2),1/3.2);if(k>1)return LINE;
        int R=mod(b,18),m=Math.abs(mod(a+8,16)-8),band=(int)Math.floor((double)b/18),hue=(band&1)*COOL;
        if(R<2)return EDGE+hue;if(R==2||R==15)return FIELD+hue;if(R>15)return ACCENT+COOL-hue;
        int d=m+Math.abs(R*2-17)/2;return d<2?FIELD+COOL-hue:d<4?EDGE+COOL-hue:d<5?FIELD+hue:d<7?ACCENT+hue:d<8?FIELD+hue:SECOND+COOL-hue;
    }
}
