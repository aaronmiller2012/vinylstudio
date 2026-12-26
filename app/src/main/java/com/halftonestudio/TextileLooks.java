package com.halftonestudio;

/** Build 594: kente, ikat, Andean, suzani and carpet looks. Original patterns in the manner of each tradition, never a copy of one cloth. */
final class TextileLooks extends MandalaLooks {
    /** Colour of each role, bottom to top; the last is the ink. Pairs of like tone as in {@link MandalaLooks}. */
    static final int[][] COLORS={
        {0xfff2cc,0xffc91f,0x8fd16a,0xf47a1c,0x1fa05a,0xc91f2e,0x1c4fa8,0x14101a},
        {0xfff6d8,0xffd23a,0xf2b6d0,0xf0862a,0xe0559a,0x1d7a4c,0x7a1f8c,0x1a0d26},
        {0xfdf3d6,0xf8c63c,0x7fd3e0,0xee6b2d,0x2c98a8,0xa81e3c,0x28347f,0x120e22},
        {0xfff3dd,0xffc845,0x9adcd6,0xf2742c,0x2f9fc0,0xc2185b,0x1f3f9c,0x190f33},
        {0xfcefdc,0xf7b56e,0xa9cdee,0xea5a30,0x4a86cc,0xa01c3c,0x243a8c,0x150f28},
        {0xfff5e2,0xffce5a,0xffb3b0,0xe98a1e,0x5aa883,0xb3142c,0x1c5c50,0x200c14},
        {0xfff4df,0xffcf33,0xffa9c6,0xff7a2e,0x17a9a4,0xd61c6b,0x4a2a94,0x1b0c24},
        {0xfff0e4,0xffb74a,0x9be0b8,0xff5f5f,0x2fa66f,0xc2157c,0x243f9e,0x160e28},
        {0xf7ecd6,0xf0c06a,0xa7cfe0,0xd9702f,0x4b8fb8,0x98283a,0x2b3b78,0x17101c},
        {0xfdf2e2,0xf9bf6b,0xf5a8b5,0xe8622f,0xd2497f,0x9c1b34,0x1f5f6b,0x1a0d18},
        {0xfbf4e0,0xf3d06c,0xa9dcc0,0xec7f63,0x45a58c,0xb3284f,0x20567a,0x140f22},
        {0xfff1dc,0xffc27a,0xbcd0f0,0xf0743a,0x6c8fd0,0xb81f45,0x3c2f86,0x150c26},
        {0xf9ebcd,0xe9bd62,0xa9cdbf,0xd9803a,0x4f8fa0,0xa5202f,0x1f3b73,0x150d1f},
        {0xfbeed6,0xf2c35c,0x9fd4c8,0xe2653a,0x3b9a94,0xa3213f,0x2a4a86,0x180f1e},
        {0xfaf0d4,0xf0cb70,0xb7d79a,0xdc8a48,0x5f9f62,0x96263a,0x1d5560,0x160e1a}};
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
    TextileLooks(int[] src,int sw,int sh,SignatureStylesEngine.Options o){super(src,sw,sh,o);}
    @Override void draw(){
        Pattern p;switch(look(o.kind)){
            case 0:p=this::kente;break;
            case 1:p=this::kenteDiamonds;break;
            case 2:p=this::kenteZigzag;break;
            case 3:p=this::ikat;break;
            case 4:p=this::ikatBands;break;
            case 5:p=this::patola;break;
            case 6:p=this::andeanSteps;break;
            case 7:p=this::andeanStripes;break;
            case 8:p=this::andeanWaves;break;
            case 9:p=this::suzaniRounds;break;
            case 10:p=this::suzaniVines;break;
            case 11:p=this::suzaniMoons;break;
            case 12:p=this::carpet;break;
            case 13:p=this::kilim;break;
            default:p=this::garden;
        }
        paint(o.widthMm*.5,heightMm*.5,p);
    }

    // ------------------------------------------------------------ ikat: medallions whose edges are drawn out along the threads
    int ikat(double x,double y,int i){
        double th=Math.max(2.1*P,line+.4),bx=62*P,by=88*P;
        int k=(int)Math.floor(x/th);x=(k+.5)*th;
        y+=((k&1)==0?1:-1)*(1.4+2.2*hash(k,0,7))*P+2.4*P*(hash(k,1,7)-.5)-6*P*T[i];
        int col=(int)Math.floor(x/bx+.5);double X=Math.abs(x-col*bx)/bx,Y=y/by+(col&1)*.5;int row=(int)Math.floor(Y+.5);Y=Math.abs(Y-row);
        int hue=(row+col&1)*COOL;double d=Math.pow(X/.49,1.6)+Math.pow(Y/.44,1.4);
        if(d<.06)return EDGE+COOL-hue;
        if(d<.22)return FIELD+hue;
        if(d<.52)return EDGE+hue;
        if(d<.68)return SECOND+COOL-hue;
        if(d<1)return ACCENT+COOL-hue;
        // small almonds fill the gaps between the medallions
        double e=Math.pow((.5-X)/.20,1.5)+Math.pow(Math.abs(.5-Y)/.22,1.3);
        if(e<.30)return FIELD+hue;
        if(e<1)return EDGE+hue;
        return FIELD+COOL-hue;
    }

    // ------------------------------------------------------------ kente: narrow strips, woven blocks beside plain striped cloth
    int kente(double x,double y,int i){
        double c=Math.max(2.5*P,line+.5);final int K=11;double W=K*c,H=9*c;
        x+=W/2;int s=(int)Math.floor(x/W);double X=x-s*W;int a=Math.min(K-1,(int)(X/c)),m=Math.abs(a-5);
        double Y=y+1000*H;int r=(int)Math.floor(Y/H),b=(int)((Y-r*H)/c),v=Math.abs(b-4);r-=1000;
        if(X<line*.75)return EDGE;
        int hue=(Math.floorMod(r,4)<2)==((s&1)==0)?COOL:0;
        if((r+s&1)!=0){ // warp-striped cloth with one woven bar across the middle
            if(v<=1)return v==0?(a&1)==0?SECOND+COOL-hue:LINE+hue:FIELD+hue;
            return m==5?SECOND+hue:m==4?LINE+hue:m==3?ACCENT+COOL-hue:m==2?FIELD+hue:m==1?ACCENT+hue:SECOND+hue;
        }
        if(b==0||b==8)return (b==0)==((r&2)==0)?FIELD+hue:LINE+hue;
        switch(Math.floorMod(r*5+s*3,8)/2){
            case 0:{int d=m+v;return d<=1?FIELD+COOL-hue:d<=2?LINE+hue:d<=4?ACCENT+hue:d<=5?FIELD+hue:d<=6?SECOND+COOL-hue:ACCENT+COOL-hue;} // stepped diamond
            case 1:{int z=Math.floorMod(b+Math.abs(Math.floorMod(a+1,6)-3),6);return z<2?ACCENT+hue:z<3?LINE+hue:z<5?FIELD+COOL-hue:SECOND+COOL-hue;} // zigzag
            case 2:return (a/2+(b-1)/2&1)==0?ACCENT+COOL-hue:(b&1)==0?FIELD+hue:SECOND+hue; // checks
            default:{int d=Math.max(m,0)-v;return m<=1&&v<=1?FIELD+hue:d>1?ACCENT+hue:d>0?LINE+hue:d>-2?SECOND+COOL-hue:FIELD+COOL-hue;} // hourglass
        }
    }

    // ------------------------------------------------------------ shared by the woven looks
    static int mod(int a,int k){a%=k;return a<0?a+k:a;}
    static int cellOf(double v,double c){return (int)Math.floor(v/c);}
    /** Distance of v from the middle of its period, 0 in the middle to 1 at the ends. */
    static double tri(double v){return Math.abs(frac(v)-.5)*2;}
    double weave(double mm){return Math.max(mm*P,line+.45);}

    int kenteDiamonds(double x,double y,int i){
        double c=weave(2.6);int a=cellOf(x,c),b=cellOf(y,c),A=36,V=34,p=cellOf(a+18,A);double e=x+6*c-Math.floor((x+6*c)/(12*c))*12*c;if(e<line*.7)return EDGE;
        int m=Math.abs(mod(a+18,A)-18),v=Math.abs(mod(b+17+(p&1)*17,V)-17),d=m+v,strip=cellOf(a+6,12),hue=(strip&1)*COOL;
        if(d<3)return FIELD+hue;if(d<5)return EDGE+hue;if(d<9)return ACCENT+COOL-hue;if(d<11)return FIELD+hue;if(d<14)return SECOND+hue;if(d<16)return EDGE+COOL-hue;
        if(d<18)return FIELD+COOL-hue;
        int w=mod(b,8);return w<2?ACCENT+hue:w==3?SECOND+COOL-hue:w==5?LINE+hue:FIELD+COOL-hue;
    }
    int kenteZigzag(double x,double y,int i){
        double c=weave(2.6);final int K=12;double W=K*c;int s=(int)Math.floor(x/W+.5);double X=x+W/2-s*W;if(X<line*.75)return EDGE;
        int a=Math.min(K-1,(int)(X/c)),b=cellOf(y,c)+(s&1)*11,q=mod(b,22),hue=(s&1)*COOL;
        if(q<4)return q==0||q==3?LINE+hue:(a/2+q&1)==0?FIELD+hue:EDGE+hue;
        int m=Math.abs(mod(a,12)-6),z=mod(q-4+m,18)/2;
        switch(z%6){case 0:return ACCENT+hue;case 1:return FIELD+hue;case 2:return EDGE+COOL-hue;case 3:return SECOND+hue;case 4:return FIELD+COOL-hue;default:return ACCENT+COOL-hue;}
    }

    int ikatBands(double x,double y,int i){
        double th=Math.max(2.3*P,line+.45),bx=50*P,by=70*P;int k=(int)Math.floor(x/th);x=(k+.5)*th;
        y+=((k&1)==0?1:-1)*(.8+.9*hash(k,0,9))*P+1.2*P*(hash(k,1,9)-.5)-4*P*T[i];
        double v=y/by;int r=(int)Math.floor(v);v-=r;int hue=(r&1)*COOL;
        if(v<.09)return EDGE+COOL-hue;if(v<.15)return SECOND+hue;if(v<.24)return ACCENT+hue;
        double t=Math.abs(v-.62)/.38,X=tri(x/bx+(r&1)*.5),d=X+t*.95;
        if(d<.24)return FIELD+hue;if(d<.52)return EDGE+COOL-hue;if(d<.66)return FIELD+hue;if(d<.98)return ACCENT+hue;
        return d<1.22?FIELD+COOL-hue:d<1.5?SECOND+COOL-hue:EDGE+COOL-hue;
    }
    int patola(double x,double y,int i){
        double c=weave(2.3);int K=22;int b=cellOf(y,c),a=cellOf(x,c);x+=c*.55*(hash(b,3,11)-.5);y+=c*1.0*(hash(a,4,11)-.5);a=cellOf(x,c)+K/2;b=cellOf(y,c)+K/2;
        int s=cellOf(a,K),t=cellOf(b,K),A=mod(a,K),V=mod(b,K),hue=(s+t&1)*COOL;
        if(A<3||V<3)return A<3&&V<3?ACCENT+COOL:(A==1||V==1)&&(A+V&1)==0?EDGE:FIELD+COOL;
        int m=Math.abs(A-12),v=Math.abs(V-12),d=m+v;
        if(d<=1)return FIELD+hue;if(Math.max(m,v)<=6&&Math.abs(m-v)>=2&&Math.min(m,v)<=2)return d<=6?ACCENT+hue:EDGE+hue;
        if(Math.abs(m-v)<=1&&d<=9&&d>2)return SECOND+COOL-hue;
        return d>=15?ACCENT+COOL-hue:d>=13?LINE+hue:FIELD+hue;
    }

    /** Ring number of a stepped cross around (m, v), counted in cells from the middle. */
    static double steps(int m,int v){return Math.min(Math.max(3*m,v),Math.min(Math.max(3*v,m),Math.max(1.5*m,1.5*v)));}
    int andeanSteps(double x,double y,int i){
        double c=weave(3.1);int K=22,a=cellOf(x,c)+K/2,b=cellOf(y,c)+K/2,t=cellOf(b,K);a+=(t&1)*K/2;int s=cellOf(a,K),A=Math.abs(mod(a,K)-K/2),V=Math.abs(mod(b,K)-K/2),hue=(s+t&1)*COOL;
        double d=steps(A,V);if(d<1.6)return FIELD+hue;if(d<=3)return EDGE+COOL-hue;if(d<=4.5)return FIELD+COOL-hue;if(d<=7)return ACCENT+hue;if(d<=8.5)return SECOND+COOL-hue;if(d<=10)return EDGE+hue;
        return (A+V&3)<2?FIELD+COOL-hue:ACCENT+COOL-hue;
    }
    private static final int[] SASH={9,2,1,2,3,1,2,11,2,3,1,2,1};
    int andeanStripes(double x,double y,int i){
        double c=weave(2.4);int a=cellOf(x,c)+4,b=cellOf(y,c),r=cellOf(a,40);a=mod(a,40);int k=0;while(a>=SASH[k])a-=SASH[k++];int hue=(r+k&1)*COOL;
        if(k==0){int d=Math.abs(a-4)+Math.abs(mod(b,12)-6);return d<2?FIELD+hue:d<4?EDGE+hue:d<6?FIELD+hue:d<7?ACCENT+COOL-hue:EDGE+COOL-hue;}
        if(k==7){int m=Math.abs(a-5),z=mod(b+m,10);return z<3?ACCENT+hue:z<5?FIELD+hue:z<8?EDGE+COOL-hue:FIELD+COOL-hue;}
        switch(k%6){case 1:return ACCENT+hue;case 2:return FIELD+hue;case 3:return EDGE+hue;case 4:return SECOND+COOL-hue;case 5:return EDGE+COOL-hue;default:return ACCENT+COOL-hue;}
    }
    private static final String[] HOOK={"#.............","##............","###..######...","####.#....#...","####.#.##.#...","####.#.##.#...","####.#..#.#...","####.####.#...","####......#...","###########...","############..","#############."};
    int andeanWaves(double x,double y,int i){
        double c=weave(2.5);int b=cellOf(y,c),r=cellOf(b,15),v=mod(b,15),a=cellOf(x,c)+(r&1)*7;int hue=(r&1)*COOL;
        if(v>=12)return v==13?(mod(a,4)<2?EDGE:FIELD+COOL):LINE+COOL-hue;
        int A=mod(a,14),s=cellOf(a,14);if((r&1)!=0)A=13-A;
        boolean on=HOOK[v].charAt(A)=='#';return on?((s&1)==0?EDGE+hue:ACCENT+COOL-hue):((s&1)==0?FIELD+hue:FIELD+COOL-hue);
    }

    int suzaniRounds(double x,double y,int i){
        double p=72*P,q=p*.866;int r=(int)Math.floor(y/q+.5);double X=x-(r&1)*p*.5;int s=(int)Math.floor(X/p+.5);X-=s*p;double Y=y-r*q,d=Math.hypot(X,Y)/(p*.5),t=turn(X,Y);int hue=(mod(r,2)+mod(s,3)&1)*COOL;
        double k=wide(.8)/(p*.5),lobe=.90-.09*Math.pow(tri(t*16),1.5);
        if(d<lobe){
            if(d>lobe-k)return LINE+hue;
            if(d>.60)return ((int)Math.floor(t*16+16)&1)==0?ACCENT+hue:SECOND+hue;
            if(d>.60-k)return LINE;if(d>.47)return FIELD+hue;if(d>.47-k)return LINE+COOL;
            double star=.20+.17*tri(t*8);if(d<.10)return FIELD+hue;return d<star?SECOND+COOL-hue:EDGE+COOL-hue;}
        // a small bud in every gap
        return d>1.07?EDGE+COOL:FIELD+COOL;
    }
    int suzaniVines(double x,double y,int i){
        double p=46*P,h=62*P;int s=(int)Math.floor(x/p+.5);double Y=y+(s&1)*h*.5,X=x-s*p,sway=.20*p*Math.sin(2*Math.PI*Y/h),ln=wide(1.1);int hue=(s&1)*COOL;
        // three-lobed bloom on every bend, leaves between them
        for(int j=-1;j<=1;j++){double c=(Math.floor(Y/h*2)+.5+j)*h/2,side=Math.sin(2*Math.PI*c/h)>0?-1:1,ex=X-side*.13*p,ey=Y-c,d=Math.hypot(ex,ey)/(.25*p),t=turn(ex,ey),lobe=.80+.20*Math.cos(2*Math.PI*6*t);
            if(d<lobe){int z=((int)Math.floor(c/h*2)&1)*COOL;return d>lobe-ln/(.25*p)*.8?LINE+z:d>.52?ACCENT+COOL-hue:d>.30?FIELD+z:EDGE+hue;}}
        for(int j=-1;j<=1;j++){double c=(Math.floor(Y/h*4)+j)*h/4;int side=mod((int)Math.floor(c/h*4+.5),2)==0?1:-1;double bx=.20*p*Math.sin(2*Math.PI*c/h),ex=(X-bx)*side,ey=Y-c;double u1=(ex*.8-ey*.6)/(.30*p),v1=(ex*.6+ey*.8)/(.095*p);
            if(u1>0&&u1<1&&Math.abs(v1)<Math.sin(Math.PI*Math.pow(u1,.8))*1.05)return Math.abs(v1)<.28?FIELD+hue:EDGE+COOL-hue;}
        return Math.abs(X-sway)<ln?EDGE+COOL:FIELD+hue;
    }
    int suzaniMoons(double x,double y,int i){
        double p=62*P;int s=(int)Math.floor(x/p+.5),r=(int)Math.floor(y/p+.5);double X=x-s*p,Y=y-r*p,k=p*.5,d=Math.hypot(X,Y)/k,t=turn(X,Y),e=wide(.8)/k;int hue=(s+r&1)*COOL,flip=(s+r&1)==0?1:-1;
        if(d<.93){
            if(d>.76)return tri(t*24)>(d-.76)/.17?EDGE+hue:FIELD+hue;
            if(d>.76-e)return LINE+hue;
            if(d>.64)return SECOND+COOL-hue;if(d>.64-e)return LINE;
            double in=Math.hypot(X/k-.17*flip,Y/k+.08);if(in>.43)return ACCENT+COOL-hue;if(in>.43-e)return LINE;if(in>.27)return FIELD+COOL-hue;if(in>.13)return EDGE+hue;return FIELD+hue;}
        double g=(Math.abs(X)+Math.abs(Y))/k;return g>1.68?EDGE:g>1.68-e*1.5?FIELD:ACCENT+COOL;
    }

    int kilim(double x,double y,int i){
        double W=50*P,H=74*P,c=weave(2.6);int s=(int)Math.floor(x/W);double X=x-s*W,bw=5*c;int hue=(s&1)*COOL;
        if(X<bw){if(X<line*.75||X>bw-line*.75)return EDGE;return tri(y/(5.2*c))>X/bw?ACCENT+COOL-hue:FIELD+hue;}
        X=Math.abs((X-bw)/(W-bw)-.5)*2;double Y=y/H+(s&1)*.5;int r=(int)Math.floor(Y);Y=Math.abs(Y-r-.5)*2;int z=((r&1)*COOL+hue)%16;
        double saw=.085*tri(y/(3.2*c)),d=X*.95+Y-saw;
        if(d<.16)return FIELD+z;if(d<.34)return EDGE+COOL-z;if(d<.46)return SECOND+z;if(d<.68)return ACCENT+z;if(d<.76)return LINE+z;if(d<.90)return FIELD+COOL-z;
        double g=(1-X)*.95+(1-Y)-saw;return g<.34?SECOND+z:g<.52?EDGE+z:ACCENT+COOL-z;
    }
    int garden(double x,double y,int i){
        double p=58*P,f=9*P,e=wide(.8);int s=(int)Math.floor(x/p+.5),r=(int)Math.floor(y/p+.5);double X=x-s*p,Y=y-r*p,ax=Math.abs(X),ay=Math.abs(Y),in=p*.5-Math.max(ax,ay),k=p*.5-f;int n0=mod(s+2*r,5),hue=(s+r&1)*COOL;
        if(in<f){double cx=p*.5-ax,cy=p*.5-ay;if(in>f-e)return EDGE+COOL;double g=cx+cy;if(g<f*.95)return FIELD;if(g<f*1.35)return EDGE;
            double t=(ax>ay?Y:X)/(p/5);return Math.hypot((frac(t+.5)-.5)*p/5,in)<f*.42?FIELD+COOL:ACCENT+COOL;}
        X/=k;Y/=k;ax/=k;ay/=k;double d=Math.hypot(X,Y),t=turn(X,Y),q=e/k;
        switch(n0){
            case 0:{double v=(Y+.86)/1.5,w=v>0&&v<1?.46*Math.pow(v,.8)*Math.pow(1-v,.35)*1.6:0; // cypress
                if(w>0&&ax<w){double z=frac(v*5-ax*1.4);return ax>w-q?LINE+COOL:z<.5?EDGE+COOL:SECOND+COOL;}
                return ax<.07&&Y>.6&&Y<.9?EDGE:FIELD+hue;}
            case 1:{double lobe=.74+.13*Math.cos(2*Math.PI*8*t);return d<.16?FIELD:d<.36?EDGE:d<.36+q?LINE+COOL:d<lobe-q?((int)Math.floor(t*8+8.5)&1)==0?ACCENT:SECOND:d<lobe?LINE:FIELD+COOL-hue;}
            case 2:{int g=(int)Math.floor((X+Y)*2+40)+(int)Math.floor((X-Y)*2+40);double z=Math.max(tri((X+Y)*2),tri((X-Y)*2));return z>1-q*3?LINE+COOL:z<.42?FIELD+COOL:(g&1)==0?ACCENT+COOL:SECOND;}
            case 3:{double g=Math.min(Math.max(ax,ay),(ax+ay)*.7071);return g<.16?FIELD:g<.34?ACCENT+COOL:g<.34+q?LINE:g<.58?SECOND+COOL:g<.68?EDGE:FIELD+hue;}
            default:{double g=ax*1.05+ay;return g<.22?EDGE+COOL:g<.42?FIELD+COOL:g<.70?ACCENT:g<.70+q*1.3?LINE:g<.95?SECOND+COOL:g<1.05?LINE+COOL:FIELD+COOL-hue;}
        }
    }

    // ------------------------------------------------------------ Persian carpet: medallion, corner pieces, vine field, borders
    int carpet(double x,double y,int i){
        double W=o.widthMm/2,H=heightMm/2,ax=Math.abs(x),ay=Math.abs(y),D=Math.min(W,H),ed=wide(.8),edge=Math.min(W-ax,H-ay);
        double g=Math.max(D*.035,1.4*(line+slit)),B=Math.max(D*.13,4*g*.8);
        if(edge<g)return edge>g-ed?LINE:tooth(W-ax<H-ay?ay:ax,edge/g,g)?ACCENT:FIELD;
        if(edge<g+B){ // main border: rosettes joined by a waving vine
            boolean side=W-ax<H-ay;double len=(side?H:W)-g-B*.5,t=side?y:x;int k=Math.max(2,2*(int)Math.round(len/B/1.3));double p=2*len/k,q=(edge-g)/B-.5,z=t/p;int j=(int)Math.floor(z+.5);
            double e=(z-j)*p,r=Math.hypot(e,q*B)/B,an=Math.atan2(q*B,e);
            double lobe=.36+.05*Math.cos(8*an);if(r<.10)return FIELD+COOL;if(r<lobe*.62)return SECOND+COOL;if(r<lobe)return FIELD;if(r<lobe+ed/B)return LINE+COOL;
            double gap=Math.abs(z-Math.floor(z)-.5)*p/B;return gap/.11+Math.abs(q)/.30<1?SECOND:gap/.11+Math.abs(q)/.30<1+ed/B/.11*.7?LINE+COOL:ACCENT+COOL;
        }
        if(edge<2*g+B){double z=edge-g-B;return z<ed||z>g-ed?LINE:tooth(W-ax<H-ay?ay:ax,z/g,g)?SECOND:FIELD;}
        double w=W-2*g-B,v=H-2*g-B,nx=x/w,ny=y/v;
        // corner pieces repeat a quarter of the medallion
        double cx=w-ax,cy=v-ay,cr=med(cx/(w*.62),cy/(v*.46));
        double r=med(ax/(w*.72),ay/(v*.62)),k=ed/(D*.6);
        // pendants above and below
        double pd=Math.hypot(ax/(w*.17),(ay-v*.72)/(v*.10));
        if(r<1){
            if(r>1-k)return LINE;if(r>.90)return FIELD;if(r>.90-k)return LINE+COOL;
            if(r>.62)return sprig(x,y,ACCENT+COOL,SECOND,FIELD+COOL);
            if(r>.62-k)return LINE;if(r>.52)return SECOND;if(r>.52-k)return LINE;
            if(r>.27)return sprig(x,y,ACCENT,FIELD+COOL,SECOND+COOL);
            if(r>.27-k)return LINE;if(r>.14)return FIELD;return ACCENT+COOL;
        }
        if(pd<1)return pd>.82?LINE:pd>.5?FIELD:ACCENT+COOL;
        if(cr<1)return cr>1-k?LINE+COOL:cr>.88?FIELD:cr>.88-k?LINE+COOL:sprig(x,y,ACCENT+COOL,SECOND,FIELD+COOL);
        return sprig(x,y,ACCENT,FIELD,SECOND+COOL);
    }
    /** Lobed oval: below 1 inside. */
    static double med(double a,double b){double t=Math.atan2(b,a);return Math.hypot(a,b)/(.90+.10*Math.abs(Math.cos(6*t)));}
    static boolean tooth(double t,double z,double g){return Math.abs(frac(t/(g*1.7))-.5)*2>z;}
    /** Vines crossing in a curved lattice, with a palmette in every mesh and a bud on every crossing. */
    int sprig(double x,double y,int ground,int leaf,int bloom){
        double p=Math.max(26*P,9*(line+slit)),ln=Math.max(line*.6,.55*P)*1.414/p,a=x/p,b=y/p,c=a+b,d=a-b;
        c+=.07*Math.sin(2*Math.PI*d);d+=.07*Math.sin(2*Math.PI*(a+b));
        double fc=frac(c)-.5,fd=frac(d)-.5,near=Math.min(.5-Math.abs(fc),.5-Math.abs(fd)),knot=Math.hypot(.5-Math.abs(fc),.5-Math.abs(fd)),r=Math.hypot(fc,fd),lobe=.30+.055*Math.cos(8*Math.atan2(fd,fc));
        boolean odd=(((int)Math.floor(c)+(int)Math.floor(d))&1)!=0;
        if(r<.10)return ground;if(r<lobe)return odd?leaf:bloom;
        if(knot<.13)return odd?bloom:leaf;
        return near<ln?leaf:ground;
    }
}
