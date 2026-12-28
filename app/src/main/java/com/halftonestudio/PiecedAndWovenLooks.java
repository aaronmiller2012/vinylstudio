package com.halftonestudio;

/** Build 597: more kente, quilt, needlepoint, band weaving and folded looks. Original patterns in the manner of each craft. */
final class PiecedAndWovenLooks extends FlowPatternLooks {
    /** Colour of each role, bottom to top; the last is the ink. Pairs of like tone as in {@link MandalaLooks}. */
    static final int[][] COLORS={
        {0xfff6dc,0xffcf3a,0x9fdcc0,0xf58a2c,0x2a9c78,0xc4262e,0x1f5c46,0x14100f},
        {0xfff4d8,0xffc93c,0xa8d8ec,0xf0802c,0x2f90c0,0xb8243c,0x244a94,0x120f22},
        {0xfff6e0,0xffd23f,0xb8dca0,0xf77f2e,0x4fa050,0xc92a3a,0x1f6040,0x15100f},
        {0xfff6e8,0xffcf86,0xb4dcea,0xf28a5a,0x3f9cc0,0xbc2f4c,0x25508e,0x10183a},
        {0xfffaf0,0xffd45a,0xa8e4e0,0xff8656,0x2cacb0,0xd42c56,0x2a52a4,0x14123a},
        {0xfdf3de,0xf4c878,0xbcd8c0,0xe0884a,0x5a9c88,0xa4343c,0x2a5668,0x141422},
        {0xfff3e4,0xffc890,0xb8dcec,0xf4845c,0x4c9ccc,0xc02c5c,0x2c489c,0x130f36},
        {0xfff4dc,0xffcc6a,0xa8e0cc,0xf5854a,0x34a490,0xb82a58,0x2a5490,0x140f32},
        {0xfff2e2,0xffc49a,0xc4c8f4,0xf77e6c,0x7c80dc,0xb42c70,0x3c3ca0,0x180f38},
        {0xfff4d4,0xffcb38,0x98e0dc,0xff7f38,0x18a8ac,0xd8245c,0x2c50b0,0x170f30},
        {0xfcf6ea,0xf0d0a0,0xb4d4e4,0xdc7c54,0x5090b8,0xb02838,0x244878,0x0e152c},
        {0xfdf6e4,0xf8d070,0xb0dcd0,0xe88444,0x40a094,0xb42c3c,0x245c78,0x10182c},
        {0xfff6ea,0xffd09c,0xb0e0ec,0xf8906c,0x44a4c4,0xbc3860,0x2a5094,0x121838},
        {0xfff4e6,0xffcc7c,0xb4e4d4,0xfb8660,0x38a89c,0xc43064,0x2c5298,0x131638},
        {0xfff2ec,0xffc8c0,0xc0d4f4,0xf58a86,0x688cd4,0xa8347c,0x3c409c,0x160f36}};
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
    PiecedAndWovenLooks(int[] src,int sw,int sh,SignatureStylesEngine.Options o){super(src,sw,sh,o);}
    @Override void draw(){
        Pattern p;switch(look(o.kind)){
            case 0:p=this::kenteChecks;break;
            case 1:p=this::kenteLadders;break;
            case 2:p=this::kenteHourglass;break;
            case 3:p=this::drunkardsPath;break;
            case 4:p=this::pinwheel;break;
            case 5:p=this::bearPaw;break;
            case 6:p=this::bargelloRibbons;break;
            case 7:p=this::bargelloMedallion;break;
            case 8:p=this::bargelloSteps;break;
            case 9:p=this::serapeStripes;break;
            case 10:p=this::balticStars;break;
            case 11:p=this::finnishBands;break;
            case 12:p=this::twistFold;break;
            case 13:p=this::accordionFold;break;
            default:p=this::boxPleats;
        }
        paint(o.widthMm*.5,heightMm*.5,p);
    }

    private static final int[] YARN=OrnamentLooks.YARN;
    static int cellOf(double v,double c){return (int)Math.floor(v/c);}
    double stitch(double mm){return Math.max(mm*P,line+.45);}

    // ------------------------------------------------------------ kente
    int kenteChecks(double x,double y,int i){
        double c=stitch(2.6),W=12*c;int s=cellOf(x,W);if(x-s*W<line*.75)return EDGE;int a=Math.min(11,cellOf(x-s*W,c)),b=cellOf(y,c),r=cellOf(b,12);b=mod(b,12);int hue=(cellOf(r+s,2)&1)*COOL;
        if((r+s&1)==0)return (a/3+b/3&1)==0?(a/6+b/6&1)==0?ACCENT+hue:EDGE+hue:FIELD+hue;
        int v=Math.min(b,11-b);return v==0?LINE+hue:v==1?FIELD+COOL-hue:v<4?ACCENT+COOL-hue:v==4?LINE+hue:SECOND+hue;
    }
    int kenteLadders(double x,double y,int i){
        double c=stitch(2.6),W=12*c;int s=cellOf(x,W);if(x-s*W<line*.75)return EDGE;int a=Math.min(11,cellOf(x-s*W,c)),b=cellOf(y,c)+(s&1)*13,r=cellOf(b,26),q=mod(b,26),hue=(r+s&1)*COOL,e=Math.min(a,11-a);
        if(q<7){int v=Math.min(q,6-q);return v==0?LINE+hue:v==1?FIELD+hue:v==2?ACCENT+COOL-hue:(a/2&1)==0?FIELD+hue:LINE+hue;}
        if(e<2)return EDGE+hue;if(e==2)return FIELD+hue;return (q-7)%4<2?(q-7)%8<4?ACCENT+hue:SECOND+COOL-hue:LINE+COOL-hue;
    }
    int kenteHourglass(double x,double y,int i){
        double c=stitch(2.6),W=12*c;int s=cellOf(x,W);if(x-s*W<line*.75)return EDGE;double a=Math.min(11,cellOf(x-s*W,c))-5.5;int b=cellOf(y,c)+(s&1)*8,r=cellOf(b,16),q=mod(b,16),hue=(r+s&1)*COOL;
        if(q<4)return q==0||q==3?LINE+hue:ACCENT+COOL-hue;double v=q-9.5,d=Math.abs(v)-Math.abs(a);
        return d>=3?SECOND+hue:d>=1?ACCENT+hue:d>=0?FIELD+hue:d>=-1?FIELD+hue:d>=-3?EDGE+COOL-hue:LINE+COOL-hue;
    }

    // ------------------------------------------------------------ quilts
    int drunkardsPath(double x,double y,int i){
        double p=Math.max(23*P,7*(line+slit)),ed=wide(.75);int a=cellOf(x,p),b=cellOf(y,p),A=mod(a,4),B=mod(b,4);double X=x-a*p,Y=y-b*p;
        boolean rx=(A+(B>>1)&1)!=0,ry=(B+(A>>1)&1)!=0;if(rx)X=p-X;if(ry)Y=p-Y;double r=Math.hypot(X,Y)-p*.70;boolean dark=(a+b&1)==0;int hue=(cellOf(a,4)+cellOf(b,4)&1)*COOL;
        if(Math.abs(r)<ed*.5)return LINE;if(r<0){if(r>-p*.17)return dark?ACCENT+hue:FIELD+hue;if(r>-p*.17-ed)return dark?FIELD+hue:EDGE+COOL-hue;return dark?EDGE+hue:SECOND+COOL-hue;}
        return dark?FIELD+hue:ACCENT+COOL-hue;
    }
    int pinwheel(double x,double y,int i){
        double p=Math.max(42*P,13*(line+slit)),ed=wide(.75);int a=(int)Math.floor(x/p+.5),b=(int)Math.floor(y/p+.5);double X=x-a*p,Y=y-b*p;int hue=(a+b&1)*COOL,q=0;while(!(X>=0&&Y>=0)&&q<4){double t=X;X=-Y;Y=t;q++;}
        double h=p/2,rim=Math.min(h-X,h-Y);if(rim<ed*.5)return LINE;double d=(X-Y)*.70711;if(Math.abs(d)<ed*.5)return LINE;
        if(d>0){double e=Math.min(d,Math.min(h-X,Y));return e>p*.055?(q&1)==0?ACCENT+hue:EDGE+COOL-hue:(q&1)==0?EDGE+hue:ACCENT+COOL-hue;}
        double e=Math.min(-d,Math.min(X,h-Y));return e>p*.075?SECOND+COOL-hue:FIELD+hue;
    }
    int bearPaw(double x,double y,int i){
        double g=Math.max(10.5*P,3.2*(line+slit)),p=7.8*g;int a=(int)Math.floor(x/p+.5),b=(int)Math.floor(y/p+.5);double u=Math.abs(x-a*p)/g,v=Math.abs(y-b*p)/g;int hue=(a+b&1)*COOL;
        if(u>3.5||v>3.5)return u>3.5&&v>3.5?ACCENT+COOL:LINE+COOL;if(u<.5||v<.5)return u<.5&&v<.5?EDGE+hue:SECOND+COOL-hue;u-=.5;v-=.5;
        if(u<2&&v<2)return u+v<1.5?EDGE+hue:ACCENT+hue;if(u>=2&&v>=2)return EDGE+hue;if(v>=2){double t=u;u=v;v=t;}return u-2<1-frac(v)?ACCENT+hue:FIELD+hue;
    }

    // ------------------------------------------------------------ needlepoint
    int bargelloRibbons(double x,double y,int i){
        double c=stitch(2.6);int k=cellOf(x+c/2,c);double t=k*2*Math.PI/44,Y=y/c;int V=30,r0=(int)Math.floor(Y/V+.5),best=-1,at=0,hue=0;
        for(int r=r0-1;r<=r0+1;r++)for(int s=0;s<2;s++){double e=Math.abs(Y-r*V-Math.rint(9.4*Math.sin(t+s*Math.PI)));if(e>=6)continue;int over=((int)Math.floor(t/Math.PI+.5)+s&1);if(over>best){best=over;at=(int)e;hue=s*COOL;}}
        if(best>=0)return at<1?FIELD+hue:at<2?SECOND+hue:at<4?ACCENT+hue:at<5?EDGE+hue:LINE;
        double n=Math.abs(Y-r0*V);return n<2?FIELD+COOL:n<5?EDGE+COOL:LINE+COOL;
    }
    int bargelloMedallion(double x,double y,int i){
        double c=stitch(2.6);double u=Math.max(Math.abs(x),Math.abs(y)),t=Math.min(Math.abs(x),Math.abs(y));int k=cellOf(t+c/2,c);double h=Math.rint(tri(k/28.+.5)*13+tri(k/14.)*4);
        return YARN[mod((int)Math.floor((u/c+h)/3.4),8)];
    }
    int bargelloSteps(double x,double y,int i){
        double c=stitch(2.6),h=5*c,L=52*P,q=x/(4.2*c)+L/(4.2*c)*.62*Math.sin(x/L);int k=(int)Math.floor(q),z=Math.abs(mod(k,28)-14);
        return YARN[mod((int)Math.floor(y/h+z*.5),8)];
    }

    // ------------------------------------------------------------ woven
    private static final int[] SERAPE={LINE,EDGE,ACCENT,SECOND,FIELD,FIELD,SECOND+COOL,ACCENT+COOL,EDGE+COOL,LINE,FIELD,ACCENT,ACCENT,FIELD,LINE,EDGE+COOL,ACCENT+COOL,SECOND+COOL,FIELD+COOL,FIELD+COOL,SECOND,ACCENT,EDGE};
    int serapeStripes(double x,double y,int i){
        double c=stitch(2.7);int a=(int)Math.floor(Math.abs(x)/c),b=(int)Math.floor(Math.abs(y)/c/2)*2,R=(int)(o.widthMm*.36/c),d=a+b*3/5;
        // a serrated diamond in the middle, blended stripes to both sides
        if(d<R)return d>=R-2?LINE:d>=R-4?FIELD:YARN[mod((R-d)/3,8)];
        return SERAPE[mod(a/2,SERAPE.length)];
    }
    int balticStars(double x,double y,int i){
        double c=stitch(2.7);int A=28,a=cellOf(x,c),b=cellOf(y,c),s=cellOf(a,A),r=cellOf(b,A);double u=Math.abs(mod(a,A)-13.5),v=Math.abs(mod(b,A)-13.5),m=Math.min(u,v),M=Math.max(u,v);int hue=(s+r&1)*COOL;
        // eight long diamonds, each pieced from a light and a dark half
        if(m<6.6&&M-m<6.6){double X=Math.abs(x-(s*A+14)*c),Y=Math.abs(y-(r*A+14)*c),seam=wide(.95)*.6;if(Math.min(Math.min(X,Y),Math.abs(X-Y)*.70711)<seam)return FIELD+hue;return X>Y?ACCENT+hue:EDGE+COOL-hue;}
        double k=27-u-v;return k<2?ACCENT+COOL-hue:k<4?FIELD+hue:k<6?LINE+hue:k<8?FIELD+hue:SECOND+hue;
    }
    int finnishBands(double x,double y,int i){
        double c=stitch(2.7);int A=40,a=cellOf(x,c),s=cellOf(a,A);a=mod(a,A);int b=cellOf(y,c),hue=(s&1)*COOL;
        if(a<2)return LINE;if(a<4)return ACCENT+hue;if(a<5)return FIELD;
        if(a<22){int v=Math.abs(a-13),m=Math.abs(mod(b,24)-12),d=v+m;if(d<2)return ACCENT+hue;if(d<4)return FIELD+hue;if(d<7)return EDGE+hue;if(d<9)return FIELD+hue;if(d<12)return ACCENT+COOL-hue;return d<14?FIELD+hue:LINE+hue;}
        if(a<23)return FIELD;if(a<25)return ACCENT+hue;if(a<27)return LINE;if(a<28)return FIELD+COOL;
        if(a<39){int v=Math.abs(a-33),z=mod(b+v,10);return z<3?ACCENT+COOL-hue:z<5?FIELD+COOL:z<8?EDGE+COOL-hue:SECOND+COOL-hue;}
        return FIELD+COOL;
    }

    // ------------------------------------------------------------ folds
    int twistFold(double x,double y,int i){
        double A=Math.max(34*P,10*(line+slit)),B=A*.5,q=A*A+B*B,ed=wide(.75),w=A*.26;int m0=(int)Math.floor((x*A+y*B)/q),n0=(int)Math.floor((y*A-x*B)/q);
        for(int m=m0-1;m<=m0+1;m++)for(int n=n0-1;n<=n0+1;n++){double X=x-m*A+n*B,Y=y-m*B-n*A;int hue=(m+n&1)*COOL;
            if(X>=0&&X<A&&Y>=0&&Y<A){double e=Math.min(Math.min(X,A-X),Math.min(Y,A-Y));if(e<ed*.5)return LINE;
                // four pleats chase each other around the flat middle
                if(Y<w&&X<A-w)return SECOND+hue;if(X>=A-w&&Y<A-w)return EDGE+COOL-hue;if(Y>=A-w&&X>=w)return ACCENT+hue;if(X<w)return EDGE+hue;return FIELD+hue;}
            if(X>=A&&X<A+B&&Y>=0&&Y<B){double e=Math.min(Math.min(X-A,A+B-X),Math.min(Y,B-Y));return e<ed*.5?LINE:e<B*.24?FIELD+COOL:ACCENT+COOL;}}
        return LINE;
    }
    int accordionFold(double x,double y,int i){
        double p=Math.max(50*P,15*(line+slit)),ed=wide(.75);double[] c=hex(x,y,p);double r=Math.hypot(c[0],c[1]),t=turn(c[0],c[1])*18,z=frac(t);int hue=mod((int)c[3],2)*COOL;double R=p*(.475-.035*tri(t));
        if(r<p*.085)return FIELD+hue;if(r<p*.085+ed)return LINE;if(r>R)return r>R+p*.045?EDGE+COOL-hue:LINE;
        if(r>R-Math.max(line,2*P))return z<.5?FIELD+hue:SECOND+hue;double w=2*Math.PI*r/18;if(w<2.2*line)return ACCENT+hue;
        return z<.5?(r<p*.27?ACCENT+COOL-hue:FIELD+hue):r<p*.27?EDGE+COOL-hue:ACCENT+hue;
    }
    int boxPleats(double x,double y,int i){
        double p=Math.max(44*P,13*(line+slit)),H=p*1.25,t=tri(y/H),w=.06+.38*t;int k=(int)Math.floor(x/p+.5);double X=x-k*p;boolean front=Math.abs(X)<w*p;
        if(!front){k=(int)Math.floor(x/p);X=x-(k+.5)*p;w=.5-w;}double z=Math.abs(X)/(w*p);int hue=front?0:COOL;
        // straight folds drawn together at the stitches
        return w*p<5*line?FIELD+hue:z<.30?FIELD+hue:z<.62?(X<0?SECOND:ACCENT)+hue:(X<0?ACCENT:EDGE)+hue;
    }
}
