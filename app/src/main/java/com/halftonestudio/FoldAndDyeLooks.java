package com.halftonestudio;

/** Build 596: folded paper, shibori, African pattern, band weaving and self-forming looks. Original patterns in the manner of each craft. */
final class FoldAndDyeLooks extends FlowPatternLooks {
    /** Colour of each role, bottom to top; the last is the ink. Pairs of like tone as in {@link MandalaLooks}. */
    static final int[][] COLORS={
        {0xfff4e4,0xffcfa0,0xa8dcec,0xf59470,0x48a0c8,0xb83c62,0x284c90,0x121838},
        {0xfff5e8,0xffc8a8,0xb4e4d0,0xf98460,0x3cac98,0xbc3468,0x28508c,0x111838},
        {0xfff2ea,0xffc6b8,0xb8d4f4,0xf7857c,0x5c8cd8,0xb0307c,0x38389c,0x140e36},
        {0xf6f8f4,0xc8e0ea,0xa8cce8,0x6cb0d4,0x4c8cc8,0x2c64a4,0x24408c,0x0c1640},
        {0xf8f6ee,0xe4d0ec,0xa8d4ec,0xb088d4,0x4c94cc,0x7c3c9c,0x24489c,0x0e1444},
        {0xfffbe8,0xffe03c,0x9cf0b4,0xff8c28,0x20c0b4,0xf02c6c,0x4c34c4,0x160c44},
        {0xfffaf0,0xffd23c,0xa4e0f0,0xf77f30,0x2c9ed0,0xd02c3c,0x2c48a8,0x0e0e20},
        {0xfbf1dc,0xf0c070,0xd8c4a4,0xe08a34,0xa08460,0x7c4428,0x4c382c,0x180f0c},
        {0xf8f7ee,0xd8e4ea,0xa8ccec,0x88b4dc,0x4c88cc,0x3468ac,0x203c90,0x0a1240},
        {0xfff4e0,0xf8cc80,0xe8c8a8,0xee7c34,0xb4805c,0xb81f28,0x5c2c2c,0x180c10},
        {0xfff6e8,0xffd048,0xa8e8d8,0xff7c4c,0x24acac,0xd8246c,0x3438a4,0x110c34},
        {0xfdf8ee,0xecd4c0,0xbcd8e8,0xe0785c,0x5c94bc,0xb0283c,0x244c7c,0x0e1830},
        {0xfbf8dc,0xf8dc6c,0xa4ecc4,0xf09448,0x28b49c,0xb8446c,0x20609c,0x0e1a3c},
        {0xfbfefc,0xdce4f8,0xa4e0f4,0xa4a8ec,0x48a4dc,0x6c54c0,0x2450a4,0x0c1444},
        {0xfbeed4,0xf0c88c,0xd4c8a8,0xdc8c50,0xa48c6c,0x9c482c,0x5c4438,0x1a100e}};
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
    FoldAndDyeLooks(int[] src,int sw,int sh,SignatureStylesEngine.Options o){super(src,sw,sh,o);}
    @Override void draw(){
        Pattern p;switch(look(o.kind)){
            case 0:p=this::miuraFold;break;
            case 1:p=this::origamiStars;break;
            case 2:p=this::knifePleats;break;
            case 3:p=this::stormStripes;break;
            case 4:p=this::spiderWebDye;break;
            case 5:p=this::spiralTieDye;break;
            case 6:p=this::ndebeleWalls;break;
            case 7:p=this::mudCloth;break;
            case 8:p=this::adireIndigo;break;
            case 9:p=this::saduBands;break;
            case 10:p=this::hmongSquares;break;
            case 11:p=this::nordicKnit;break;
            case 12:p=this::livingStripes;break;
            case 13:p=this::frostCrystals;break;
            default:p=this::crackedEarth;
        }
        paint(o.widthMm*.5,heightMm*.5,p);
    }

    // ------------------------------------------------------------ folded paper
    int miuraFold(double x,double y,int i){
        double a=Math.max(20*P,6*(line+slit)),b=a*.92,Y=y+tri(x/(2*a))*a*.62;int c=(int)Math.floor(x/a),r=(int)Math.floor(Y/b);double z=frac(Y/b),u=frac(x/a),e=Math.min(Math.min(z,1-z)*b*.85,Math.min(u,1-u)*a);if(e<line*.5)return LINE;
        boolean up=(c&1)==0,front=(r&1)==0;int hue=mod(r,4)<2?0:COOL;double w=Math.max(line+.2,1.7*P);
        if(up)return front?(z*b<w+line&&z>0?SECOND+hue:FIELD+hue):ACCENT+hue;return front?SECOND+COOL-hue:(1-z)*b<w+line?ACCENT:EDGE+COOL;
    }
    int origamiStars(double x,double y,int i){
        double p=Math.max(50*P,15*(line+slit));double[] c=hex(x,y,p);double r=Math.hypot(c[0],c[1]),t=turn(c[0],c[1])*6,f=frac(t+.5)-.5;int hue=mod((int)c[3],2)*COOL;boolean half=f>0;
        double g=girih(c[0],c[1],6,p/2,0,1.02),ed=line*.66;if(Math.abs(g)<ed)return LINE;double spoke=Math.abs(f)*2*Math.PI/6*r,rib=(.5-Math.abs(f))*2*Math.PI/6*r;
        if(g>0){double in=girih(c[0],c[1],6,p*.27,Math.PI/6,.95);if(Math.abs(in)<ed)return LINE;if(in>0)return half?FIELD+COOL-hue:ACCENT+COOL-hue;if(rib<ed||spoke<ed)return LINE;return half?EDGE+hue:SECOND+hue;}
        if(rib<ed)return LINE;return half?ACCENT+COOL:FIELD;
    }
    int knifePleats(double x,double y,int i){
        double p=Math.max(24*P,7*(line+slit)),s=Math.sin(2*Math.PI*y/(105*P)+Math.floor(x/p)*.0),z=frac(x/p),w=.52+.36*s,ed=wide(.75)/p;int k=(int)Math.floor(x/p),hue=(k&1)*COOL;
        if(z<ed*.5||z>1-ed*.5||Math.abs(z-w)<ed*.5)return LINE;
        if(z<w){double q=z/w;return q<.34?FIELD+hue:q<.58?SECOND+hue:q<.80?ACCENT+hue:FIELD+COOL-hue;}
        double q=(z-w)/(1-w);return q<.38?LINE:q<.72?EDGE+COOL-hue:ACCENT+COOL;
    }

    // ------------------------------------------------------------ shibori and tie-dye
    int stormStripes(double x,double y,int i){
        double u=(x+y)*.7071,v=(x-y)*.7071,q=Math.max(8.6*P,2.5*(line+slit)),wob=(vn(u/(30*P)+3,v/(30*P)+7,231)-.5)*2.4+(vn(u/(7*P),v/(9*P),232)-.5)*.5,s=v/q+wob;int k=(int)Math.floor(s);double z=Math.abs(frac(s)-.5)*2;
        double wide=.36+.75*(vn(u/(16*P)+k*3.7,k*1.9,233)-.35);int band=mod((int)Math.floor(k/4.),2)*COOL;return z<wide?(z<wide*.45?FIELD+band:SECOND+band):(vn(u/(40*P)+9,v/(40*P),234)<.5?EDGE+COOL:LINE);
    }
    int spiderWebDye(double x,double y,int i){
        double p=Math.max(56*P,17*(line+slit));double[] c=cells(x,y,p,.55,241);int a=(int)c[1],b=(int)c[2];double r=c[5],t=turn(c[3],c[4])+hash(a,b,242),jag=tri(t*17)*.42+(vn(t*17+a*9,r/(9*P)+b*7,243)-.5)*.75,v=r/(p*.088)+jag;int k=(int)Math.floor(v),hue=hash(a,b,244)<.5?0:COOL;
        if(c[0]<Math.max(line,1.6*P))return FIELD+COOL;if(k<=0)return FIELD+hue;double rad=(1-tri(t*17))*Math.PI*r/17;if(rad<line*.45&&r>p*.17)return LINE;
        switch(k%4){case 1:return EDGE+hue;case 2:return FIELD+hue;case 3:return ACCENT+COOL-hue;default:return LINE+hue;}
    }
    int spiralTieDye(double x,double y,int i){
        double r=Math.hypot(x,y),t=turn(x,y);if(r<4*P)return FIELD;double arm=16*t+9*Math.log(r/(10*P)),f=(vn(t*60+90,r/(26*P)+2,251)-.5)*1.3+.35*tri(t*36),v=arm+f;int k=(int)Math.floor(v);
        // undyed creases run along the spiral
        double crease=frac(v+.0);if(crease<.13)return FIELD+(k&1)*COOL;
        return new int[]{ACCENT,EDGE,EDGE+COOL,LINE,ACCENT+COOL,FIELD+COOL,SECOND,FIELD}[mod(k,8)];
    }

    // ------------------------------------------------------------ African painted and dyed pattern
    int ndebeleWalls(double x,double y,int i){
        double c=Math.max(2.9*P,line+.45);int A=52,B=44,s=cellOf(x+A*c/2,A*c),a=(int)Math.abs(Math.floor((x-s*A*c)/c+.5)),r=cellOf(y,B*c),b=mod(cellOf(y,c),B),hue=(s+r&1)*COOL;
        if(b<2)return LINE;if(b<4)return FIELD;if(b<5)return LINE;b-=5;
        if(a>=24)return a==24?LINE:FIELD;
        if(b<22){ // stepped gable
            int m=(a/2*2+(21-b)/2*2)/4;int[] g={ACCENT,ACCENT,LINE,FIELD,LINE,EDGE+COOL,LINE,FIELD+COOL,LINE,SECOND};return m<10?shade(g[m],hue):(m==10?LINE:FIELD);}
        b-=22;if(b<1)return LINE;if(b<3)return FIELD;if(b<4)return LINE;b-=4;int u=a%12,v=Math.min(u,11-u),t=Math.abs(b-6);if(b>12)return FIELD;
        if(u==0||u==11)return LINE;return t+(5-v)<4?FIELD:t+(5-v)<5?LINE:(a/12&1)==0?shade(EDGE+COOL,hue):shade(ACCENT,hue);
    }
    private static int shade(int part,int hue){return part==LINE||part==FIELD?part:part>=COOL?part-hue:part+hue;}
    private static int cellOf(double v,double c){return (int)Math.floor(v/c);}
    int mudCloth(double x,double y,int i){
        double H=Math.max(34*P,10*(line+slit)),w=Math.max(1.5*P,line*.62);int r=(int)Math.floor(y/H);double off=hash(r,1,261)*3*H,W=H*(1.3+.9*hash(r,2,261)),Y=y-r*H;int s=(int)Math.floor((x+off)/W);double X=x+off-s*W;int kind=(int)(hash(s,r,262)*5),hue=hash(s,r,263)<.35?COOL:0;
        double e=Math.min(Math.min(X,W-X),Math.min(Y,H-Y));if(e<w)return FIELD;int ground=hue==0?LINE:EDGE+COOL,mark=hue==0?FIELD:SECOND;if(e<w*2.4)return ground;
        double q=H/4;switch(kind){
            case 0:{double z=frac((Y+tri(X/(q*1.5))*q*.8)/q);return z*q<w*1.9?mark:ground;}
            case 1:{double a=(frac(X/q+((int)(Y/q)&1)*.5)-.5)*q,b=(frac(Y/q)-.5)*q;return Math.hypot(a,b)<w*1.35?mark:ground;}
            case 2:{double z=tri(X/(q*1.6))+tri(Y/(q*1.6));return z<.42?mark:z<.75?ground:z<1.05?ACCENT:ground;}
            case 3:return frac(Y/(q*.9))*q*.9<w*1.8&&frac(X/(q*1.7)+((int)(Y/(q*.9))&1)*.5)<.74?mark:ground;
            default:{double z=frac((X+Y)/(q*1.1));return z*q*.78<w*1.7?mark:frac((X+Y)/(q*3.3))<.33?EDGE:ground;}}
    }
    int adireIndigo(double x,double y,int i){
        double p=Math.max(45*P,14*(line+slit)),w=Math.max(1.35*P,line*.62);int a=(int)Math.floor(x/p),b=(int)Math.floor(y/p);double X=x-(a+.5)*p,Y=y-(b+.5)*p,r=Math.hypot(X,Y),t=turn(X,Y),k=Math.max(Math.abs(X),Math.abs(Y));int kind=mod(a+3*b,5),hue=(a+b&1)*COOL;
        if(k>p*.5-w)return FIELD;if(k>p*.5-3*w)return LINE;
        switch(kind){
            case 0:{double z=r/(p*.42);if(z>1)return EDGE+hue;int j=(int)(z*5);double m=6+j*7,d=(frac(t*m)-.5)*2*Math.PI*r/m,q=(z*5-j-.5)*p*.084;return (j&1)==0?FIELD+hue:Math.hypot(d,q)<w*1.1?FIELD+COOL-hue:LINE;}
            case 1:{double z=frac((Y+Math.sin(X/(p*.10))*p*.035)/(p*.15));return z*p*.15<w*2.1?FIELD+hue:z<.7?EDGE+COOL:LINE;}
            case 2:{double g=tri(t*4+.5),leaf=p*.44*Math.pow(1-g,.5);if(r<p*.07)return FIELD;if(r<leaf)return leaf-r<w*2?FIELD+COOL-hue:g>.86?LINE:frac(r/(p*.09))<.42?FIELD:EDGE;return LINE;}
            case 3:{double q=p*.125,u=(frac(X/q)-.5)*q,v=(frac(Y/q)-.5)*q;return Math.abs(u)+Math.abs(v)<w*1.7?FIELD:((int)Math.floor(X/q/2)+(int)Math.floor(Y/q/2)&1)==0?EDGE+hue:LINE;}
            default:{double z=tri(t*12);return r<p*.10?ACCENT:r<p*.10+w*1.4?FIELD:r>p*.43?EDGE+hue:z<.45?FIELD+hue:ACCENT+COOL;}}
    }

    // ------------------------------------------------------------ desert and northern weaving
    int saduBands(double x,double y,int i){
        double c=Math.max(2.7*P,line+.45);int a=cellOf(y,c),b=cellOf(x,c),A=48,s=cellOf(a,A);a=mod(a,A);int hue=(s&1)*COOL;
        if(a<2||a==22||a==23)return LINE;if(a<4||a==20||a==21)return ACCENT+hue;if(a==4||a==19)return FIELD;
        if(a<19){int m=Math.abs(mod(b,14)-7),v=Math.abs(a-12);int d=m+v;return d<2?FIELD:d<4?LINE:d<6?ACCENT+hue:d<7?FIELD:v>m?EDGE+COOL:EDGE;}
        if(a<26)return FIELD;if(a<28)return (cellOf(b,2)&1)==0?LINE:FIELD;if(a<30)return FIELD;if(a<32)return EDGE+hue;
        if(a<40){int v=a-32,m=Math.abs(mod(b,16)-8);return m<=v?((m+v&3)<1?FIELD:LINE):SECOND+hue;}
        if(a<42)return EDGE+hue;if(a<44)return FIELD;return (cellOf(b,3)+(a-44)/2&1)==0?ACCENT+COOL-hue:FIELD+COOL;
    }
    int hmongSquares(double x,double y,int i){
        double c=Math.max(2.7*P,line+.45);int A=30,a=cellOf(x,c),b=cellOf(y,c),s=cellOf(a,A),r=cellOf(b,A);a=mod(a,A);b=mod(b,A);int u=Math.min(a,A-1-a),v=Math.min(b,A-1-b),k=Math.min(u,v),t=Math.max(u,v),hue=(s+r&1)*COOL;
        if(k==0)return LINE;if(k==1)return FIELD;if(k<5){int g=mod(t,6);return Math.abs(g-3)<=k-2?ACCENT+hue:LINE;}if(k==5)return FIELD+COOL;if(k==6)return EDGE+COOL-hue;
        // spirals of applique in the four corners of the middle
        int X=u-7,Y=v-7;if(X==7||Y==7)return LINE;int d=Math.max(Math.abs(X-3),Math.abs(Y-3));if(d==3)return X==0&&Y==5?LINE:FIELD;if(d==2)return X==1&&Y==1?FIELD:ACCENT+COOL-hue;return d==1?(X==4&&Y==3?LINE:FIELD):EDGE+hue;
    }
    int nordicKnit(double x,double y,int i){
        double c=Math.max(2.9*P,line+.45);int a=cellOf(x,c);double Y=y+Math.abs(frac(x/c)-.5)*c*.7;int b=cellOf(Y,c),V=36,r=cellOf(b,V);b=mod(b,V);int hue=(r&1)*COOL;
        if(b<1)return LINE;if(b<3)return (mod(a,4)<2)==(b<2)?FIELD:ACCENT+hue;if(b<4)return LINE;
        if(b<25){int A=mod(a+(r&1)*11,22)-11,B=b-14,m=Math.min(Math.abs(A),Math.abs(B)),M=Math.max(Math.abs(A),Math.abs(B));boolean star=m>=1&&m<=4&&M-m>=1&&M-m<=4;if(star)return FIELD;if(Math.abs(A)==11||A==-11)return ((b&1)==0)?FIELD:EDGE+hue;return M==0?FIELD:M+m>=15?ACCENT+COOL-hue:EDGE+hue;}
        if(b<26)return LINE;if(b<28)return FIELD;int z=Math.abs(mod(a,8)-4),q=b-28;return q==0||q==7?LINE:Math.abs(z+1-q)<1||Math.abs(z+2-q)<1?FIELD+COOL:ACCENT;
    }

    // ------------------------------------------------------------ patterns that form by themselves
    int livingStripes(double x,double y,int i){
        double L=17*P,s=0;double wx=x+12*P*(vn(x/(45*P)+4,y/(45*P)+4,271)-.5),wy=y+12*P*(vn(x/(45*P)+14,y/(45*P)+9,272)-.5);
        for(int k=0;k<13;k++){double a=k*Math.PI/13+hash(k,1,273)*.12;s+=Math.cos((wx*Math.cos(a)+wy*Math.sin(a))*2*Math.PI/L+hash(k,2,273)*2*Math.PI);}
        s/=2.55;int hue=vn(x/(70*P)+2,y/(70*P)+6,274)<.5?0:COOL;return s>.62?FIELD+hue:s>.22?ACCENT+hue:s>-.12?LINE:s>-.75?EDGE+COOL-hue:SECOND+COOL-hue;
    }
    int frostCrystals(double x,double y,int i){
        double p=Math.max(70*P,22*(line+slit));double[] c=hex(x,y,p);double r=Math.hypot(c[0],c[1]),t=Math.atan2(c[1],c[0]),s=Math.PI/3;t-=Math.floor(t/s+.5)*s;double X=r*Math.cos(t),Y=Math.abs(r*Math.sin(t)),w=Math.max(line*.62,.95*P);int kind=mod((int)c[2]+(int)c[3],3),hue=(mod((int)c[3],2))*COOL;
        double R=p*.5;if(r<p*.055)return FIELD;if(Y<w&&X<R*.93)return FIELD;
        // side branches at 60 degrees, longest in the middle of the arm
        double q=p*(.095+.012*kind),k=(X-Y/Math.sqrt(3))/q,b=Math.floor(k+.5),at=b*q,e=Math.abs(k-b)*q*.866,len=q*(kind==1?.5+b*.42:b<3?.5+b*.5:3.1-b*.45);
        if(b>=1&&at<R*.86&&Y<len&&e<w)return FIELD;
        double h=X;if(h<R*.36)return SECOND+hue;if(h<R*.36+w*1.3)return LINE;double hx=Math.max(Math.abs(c[0]),Math.abs(c[0])*.5+Math.abs(c[1])*Math.sqrt(3)/2);if(R-hx<w)return LINE;return h<R*.72?EDGE+hue:ACCENT+COOL-hue;
    }
    int crackedEarth(double x,double y,int i){
        double wx=x+5*P*(vn(x/(12*P),y/(12*P),281)-.5),wy=y+5*P*(vn(x/(12*P)+7,y/(12*P)+3,282)-.5),p=Math.max(33*P,10*(line+slit));double[] c=cells(wx,wy,p,.95,283);double w=Math.max(line*.9,1.7*P)*(.7+.9*vn(x/(30*P),y/(30*P),285));if(c[0]<w)return LINE;
        int a=(int)c[1],b=(int)c[2];double[] d=cells(wx+a*17.3,wy+b*11.9,p*.52,.95,286);int hue=hash(a,b,287)<.5?0:COOL;double e=c[0]-w;if(d[0]<Math.max(line*.6,.7*P)&&e>p*.02)return EDGE+COOL-hue;
        if(e<p*.055)return FIELD+hue;double h=hash((int)d[1]+a*31,(int)d[2]+b*17,288);return e<p*.13?SECOND+hue:h<.38?ACCENT+hue:h<.7?SECOND+COOL-hue:EDGE+hue;
    }
}
