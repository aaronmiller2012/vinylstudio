package com.halftonestudio;

/** Build 595: mosaic, dot, psychedelic, knotwork and iridescent looks. Original patterns in the manner of each craft. */
final class FlowPatternLooks extends CraftPatternLooks {
    /** Colour of each role, bottom to top; the last is the ink. Pairs of like tone as in {@link MandalaLooks}. */
    static final int[][] COLORS={
        {0xf8f1e2,0xf0c884,0xb9ccd4,0xdb9048,0x7699a8,0x9a4a38,0x3a566e,0x171620},
        {0xfffaf0,0xffd64a,0x9fe3dc,0xff8a3c,0x1fb0a6,0xe0344f,0x2458c4,0x141440},
        {0xfff6e2,0xf9cf62,0xa9dfcf,0xf0824c,0x35a89a,0xbf2c50,0x27509e,0x12142e},
        {0xfff4e8,0xffc9d8,0xa8e6dc,0xff7f8e,0x2fb4ac,0xa8246e,0x1f5a94,0x14103a},
        {0xfff4dc,0xffd05a,0xa3dfe2,0xf58a3a,0x2fa3b4,0xc23a30,0x215a8e,0x101634},
        {0xfff1d6,0xffca57,0xe6b9d2,0xf7803a,0xb868a8,0xb52e3c,0x57308a,0x1a0d2c},
        {0xfff2c4,0xffd21f,0xffa3d0,0xff7a1a,0x1fc0b0,0xe81e63,0x6a22b0,0x1c0a3a},
        {0xfff4cf,0xffe03a,0x8ff0d8,0xff8a2a,0xff4fa0,0xe0243c,0x2a48d0,0x180c40},
        {0xfff5c8,0xffd92a,0xa6f07a,0xff8420,0x18b8c8,0xf0246c,0x5a28c0,0x160a36},
        {0xfbf3dc,0xf0cd6c,0xb0d89a,0xdc9440,0x3fa26a,0xa8402c,0x1d6a50,0x0f1c22},
        {0xfdf5de,0xf6cc5e,0xa4d4e4,0xe88c3c,0x3a92b4,0xb23244,0x25488c,0x101730},
        {0xfbf4e0,0xf2c866,0xb6e0cc,0xe48a48,0x36a08c,0xa23450,0x2a4f7a,0x111a2c},
        {0xf6f4ea,0xffc9b8,0xa8ecd8,0xe08ac8,0x2fc0b4,0x7a4cc0,0x1f6fb8,0x101c46},
        {0xf4fbec,0xffd0a0,0x9cf0dc,0xf58ab0,0x22b8c4,0x9a3cc0,0x2458c0,0x0f1448},
        {0xf8faea,0xf8dd90,0xa4ecec,0xee9a78,0x38b8a0,0xa848a0,0x2a62b8,0x101838}};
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
    FlowPatternLooks(int[] src,int sw,int sh,SignatureStylesEngine.Options o){super(src,sw,sh,o);}
    @Override void draw(){
        Pattern p;switch(look(o.kind)){
            case 0:p=this::pebbles;break;
            case 1:p=this::brokenTile;break;
            case 2:p=this::microMosaic;break;
            case 3:p=this::dotRings;break;
            case 4:p=this::dotRivers;break;
            case 5:p=this::dotHills;break;
            case 6:p=this::meltingPoster;break;
            case 7:p=this::liquidSwirl;break;
            case 8:p=this::acidBloom;break;
            case 9:p=this::celticPlait;break;
            case 10:p=this::celticRings;break;
            case 11:p=this::celticWaves;break;
            case 12:p=this::abalone;break;
            case 13:p=this::mermaidScales;break;
            default:p=this::dragonflyWing;
        }
        paint(o.widthMm*.5,heightMm*.5,p);
    }

    // ------------------------------------------------------------ mosaics
    /** Nearest jittered cell centres: gap to the next cell, cell id x, y, offset x, y. */
    static double[] cells(double x,double y,double p,double jitter,int seed){
        int a=(int)Math.floor(x/p),b=(int)Math.floor(y/p);double n=1e18,m=1e18,nx=0,ny=0,mx=0,my=0;int ia=0,ib=0;
        for(int c=a-1;c<=a+2;c++)for(int d=b-1;d<=b+2;d++){double X=(c+(hash(c,d,seed)-.5)*jitter)*p-x,Y=(d+(hash(c,d,seed+1)-.5)*jitter)*p-y,e=X*X+Y*Y;
            if(e<n){m=n;mx=nx;my=ny;n=e;nx=X;ny=Y;ia=c;ib=d;}else if(e<m){m=e;mx=X;my=Y;}}
        return new double[]{(m-n)/(2*Math.max(1e-6,Math.hypot(mx-nx,my-ny))),ia,ib,nx,ny,Math.sqrt(n)};
    }
    int pebbles(double x,double y,int i){
        double p=Math.max(7.2*P,2.1*(line+slit));double[] c=cells(x,y,p,.62,71);if(c[0]<line*.5||c[5]>p*.62)return LINE;
        // stones sorted into swirling bands
        double X=c[1]*p,Y=c[2]*p,q=62*P;int a=(int)Math.floor(X/q+.5),b=(int)Math.floor(Y/q+.5);double U=X-a*q,V=Y-b*q,s=frac(Math.hypot(U,V)/(q*.36)+turn(U,V)*((a+b&1)==0?1:-1));int hue=(a+b&1)*COOL;
        return s<.26?FIELD+hue:s<.5?ACCENT+hue:s<.76?EDGE+COOL-hue:SECOND+COOL-hue;
    }
    int brokenTile(double x,double y,int i){
        double p=Math.max(12.5*P,3.2*(line+slit));double[] c=cells(x,y,p,.98,81);if(c[0]<Math.max(line*.66,.85*P))return FIELD;
        // plates of one glaze broken in place, each painted with rings or stripes
        double q=44*P;double[] g=cells(c[1]*p,c[2]*p,q,.8,91);int A=(int)g[1],B=(int)g[2];double X=x-c[3]*.12+g[3]*0,k=hash(A,B,95);int hue=hash(A,B,96)<.5?0:COOL;
        double cx=(A+(hash(A,B,91)-.5)*.8)*q,cy=(B+(hash(A,B,92)-.5)*.8)*q,r=Math.hypot(x-cx,y-cy)/q,s=k<.55?frac(r*4.2):frac(((x-cx)*Math.cos(k*9)+(y-cy)*Math.sin(k*9))/q*4);
        return s<.44?ACCENT+hue:s<.72?EDGE+hue:hash((int)c[1],(int)c[2],97)<.3?SECOND+COOL-hue:EDGE+COOL-hue;
    }
    int microMosaic(double x,double y,int i){
        double p=Math.max(5.2*P,line+slit*1.5+.4);double[] c=hex(x,y,p);double X=Math.abs(c[0]),Y=Math.abs(c[1]),e=p/2-Math.max(X,X*.5+Y*Q3/2);if(e<line*.42)return LINE;
        // six-point stars and hexagons counted out in tiles
        double[] g=hex(c[2]*p/2,c[3]*p*Q3/2,p*9);double U=Math.abs(g[0])/p,V=Math.abs(g[1])/p,k=Math.max(U,U*.5+V*Q3/2),s=Math.min(Math.max(V*2/Q3,U+V/Q3),1e9),h=Math.max(U*2/Q3,V+U/Q3);int hue=mod((int)g[3],2)*COOL;
        double star=Math.min(Math.max(U*Q3/2+V*.5,V),Math.max(V*Q3/2+U*.5,U));
        return k<.6?FIELD:star<1.7?ACCENT+COOL-hue:star<2.7?FIELD+hue:star<3.6?EDGE+hue:k>4.1?EDGE+COOL-hue:SECOND+hue;
    }

    // ------------------------------------------------------------ dots
    int dotRings(double x,double y,int i){
        double q=Math.max(5.2*P,2*(line+slit)*.8),p=58*P;double[] c=cells(x,y,p,.7,111);double r=Math.hypot(c[3],c[4]);int k=(int)Math.floor(r/q+.5),hue=(hash((int)c[1],(int)c[2],113)<.5)?0:COOL;
        if(c[0]<q*.42)return EDGE+COOL-hue;if(k==0)return r<q*.42?FIELD+hue:LINE;
        int m=Math.max(5,(int)Math.round(2*Math.PI*k*.86));double a=(frac(turn(c[3],c[4])*m+k*.5)-.5)*2*Math.PI*r/m,d=Math.hypot(a,r-k*q),w=Math.max(line*.62,q*.37);
        if(c[0]<q*.42+w)return LINE;if(d<w)switch(k%5){case 0:return FIELD+hue;case 1:return ACCENT+hue;case 2:return FIELD+COOL-hue;case 3:return SECOND+hue;default:return ACCENT+COOL-hue;}
        return (k/3&1)==0?LINE+hue:EDGE+hue;
    }
    int dotRivers(double x,double y,int i){
        double q=Math.max(5*P,1.6*(line+slit)),sl=Math.cos(x/(27*P)+y/(75*P))*.52,v=(y+14*P*Math.sin(x/(27*P)+y/(75*P)))/q;int k=(int)Math.floor(v+.5);double e=(v-k)*q/Math.sqrt(1+sl*sl),s=x/q+(k&1)*.5,a=(frac(s)-.5)*q*Math.sqrt(1+sl*sl*.6);
        int b=mod(k,12),hue=(mod(k,24)<12)?0:COOL;double w=Math.max(line*.62,q*.37);
        if(b==0||b==5)return Math.abs(e)<q*.33?FIELD+hue:LINE+hue;
        if(Math.hypot(a,e)<w)return b<5?(b%2==0?FIELD+COOL-hue:SECOND+hue):b%3==0?FIELD+hue:ACCENT+COOL-hue;
        return b<5?EDGE+hue:LINE+hue;
    }
    int dotHills(double x,double y,int i){
        double R=62*P,rise=R*.62,q=Math.max(5.1*P,1.6*(line+slit));int j0=(int)Math.floor(y/rise);
        for(int j=j0+3;j>=j0-1;j--){double off=hash(j,3,121)*2*R;int s=(int)Math.floor((x-off)/(1.7*R)+.5);double X=x-off-s*1.7*R,Y=y-j*rise,H=R*(.78+.22*hash(s,j,122)),d=Math.hypot(X,Y);if(d>=H||Y>0&&j<=j0)continue;
            int hue=(s+j&1)*COOL;double e=H-d;if(e<wide(.8))return LINE;if(e<q*.75)return FIELD+hue;e-=q*.75;int k=(int)Math.floor(e/q);double z=e-(k+.5)*q;
            int m=Math.max(6,(int)Math.round(2*Math.PI*(H-q*(1.25+k))/q*.9));double a=(frac(turn(X,Y)*m+k*.5)-.5)*2*Math.PI*d/m;
            if(k%4==3)return ACCENT+hue;if(Math.hypot(a,z)<Math.max(line*.62,q*.36))return k%4==1?ACCENT+COOL-hue:FIELD+COOL-hue;return k%4==1?LINE+hue:EDGE+hue;}
        return LINE;
    }

    // ------------------------------------------------------------ psychedelic poster
    private static final int[] HOT={FIELD,ACCENT,EDGE+COOL,FIELD+COOL,EDGE,SECOND,LINE,ACCENT+COOL};
    int meltingPoster(double x,double y,int i){
        double s=36*P,a=vn(x/s+9,y/(s*2.2)+4,131)*2-1,b=vn(x/(s*.55)+3,y/(s*1.9)+8,132)*2-1,v=(y+a*42*P+b*13*P+9*P*Math.sin(x/(9*P)))/(9.5*P);int k=(int)Math.floor(v);
        return HOT[mod(k,8)];
    }
    int liquidSwirl(double x,double y,int i){
        double X=x,Y=y;for(int k=0;k<4;k++){double cx=(hash(k,1,141)-.5)*o.widthMm*.95,cy=(hash(k,2,141)-.5)*heightMm*.95,dx=X-cx,dy=Y-cy,g=2.6*Math.exp(-(dx*dx+dy*dy)/(2*46*46*P*P))*((k&1)==0?1:-1),c=Math.cos(g),q=Math.sin(g);X=cx+dx*c-dy*q;Y=cy+dx*q+dy*c;}
        double v=(X*.62+Y*.78+7*P*Math.sin(X/(15*P)))/(9.5*P);return HOT[mod((int)Math.floor(v),8)];
    }
    int acidBloom(double x,double y,int i){
        // flower-shaped rings that ripple outwards, each ring turned a little further
        double r=Math.hypot(x,y),t=2*Math.PI*turn(x,y),q=r/(100*P),lobe=Math.sin(7*t+3.2*q+.6*Math.sin(5*q)),v=(r*(1+.17*lobe*Math.min(1,r/(25*P)))+3*P*Math.sin(14*t-6*q)*Math.min(1,q))/(9.2*P);
        return HOT[mod((int)Math.floor(v),8)];
    }

    // ------------------------------------------------------------ knotwork
    /** A strap with a line on both sides and a rib down the middle; e is the distance from its middle. */
    int strap(double e,double half,int hue){double ed=wide(.8);return e<half*.24?EDGE+hue:e<half-ed?(e>half*.62?STRAP:FIELD+hue):LINE;}
    int celticPlait(double x,double y,int i){
        double p=Math.max(21*P,6.4*(line+slit)),u=(x+y)*.70710678/p,v=(x-y)*.70710678/p;int a=(int)Math.floor(u+.5),b=(int)Math.floor(v+.5);double eu=Math.abs(u-a)*p,ev=Math.abs(v-b)*p,half=p*.31,gap=wide(.8);
        boolean first=(a+b&1)==0;double top=first?eu:ev,low=first?ev:eu;int ht=first?mod(a,2)*COOL:COOL-mod(b,2)*COOL,hl=first?COOL-mod(b,2)*COOL:mod(a,2)*COOL;
        if(top<half)return strap(top,half,ht);if(top<half+gap)return LINE;if(low<half)return strap(low,half,hl);
        double k=Math.max(Math.abs(frac(u)-.5),Math.abs(frac(v)-.5))*p;return k<p*.075?FIELD+COOL:ACCENT+COOL;
    }
    int celticRings(double x,double y,int i){
        double p=Math.max(40*P,12*(line+slit)),R=p*.64,half=p*.088;int a=(int)Math.floor(x/p+.5),b=(int)Math.floor(y/p+.5);int best=-1,hue=0;double be=0,near=1e9;int in=0;
        for(int c=a-1;c<=a+1;c++)for(int d=b-1;d<=b+1;d++){double X=x-c*p,Y=y-d*p,q=Math.hypot(X,Y)-R,e=Math.abs(q);if(q<0)in++;near=Math.min(near,e);if(e>=half+wide(.8))continue;
            boolean even=(c+d&1)==0,over=((int)Math.floor(turn(X,Y)*8+8)&1)==0;if(!even)over=!over;int rank=over?1:0;if(rank>best){best=rank;be=e;hue=even?0:COOL;}}
        if(best>=0)return be>=half?LINE:strap(be,half,hue);
        double X=x-a*p,Y=y-b*p,r=Math.hypot(X,Y);if(in==1){double g=.10+.07*Math.cos(2*Math.PI*4*turn(X,Y));return r<p*g?FIELD+COOL:r<p*g+wide(.8)?LINE:ACCENT;}
        return near-half-wide(.8)>p*.035?ACCENT+COOL:EDGE;
    }
    int celticWaves(double x,double y,int i){
        // cords on three-fold waves, plaited row by row
        double p=Math.max(44*P,13*(line+slit)),rise=p*.36,A=p*.20,half=p*.075,ed=wide(.8);int j0=(int)Math.floor(y/rise+.5),best=-9,hue=0;double be=0;
        for(int j=j0-1;j<=j0+1;j++)for(int s=0;s<2;s++){double f=2*Math.PI*x/p+(s==0?0:Math.PI)+(j&1)*Math.PI/2,cy=j*rise+A*Math.sin(f),sl=A*2*Math.PI/p*Math.cos(f),e=Math.abs(y-cy)/Math.sqrt(1+sl*sl);if(e>=half+ed)continue;
            int over=((int)Math.floor(f/Math.PI+.5)+s&1)*4-Math.abs(j-j0);if(over>best){best=over;be=e;hue=s==0?(j&1)*COOL:COOL-(j&1)*COOL;}}
        if(best>-9)return be>=half?LINE:strap(be,half,hue);
        return (j0&1)==0?ACCENT:EDGE+COOL;
    }

    // ------------------------------------------------------------ iridescent nature
    private static final int[] PEARL={FIELD,SECOND+COOL,ACCENT+COOL,FIELD+COOL,ACCENT,SECOND,EDGE+COOL,FIELD};
    int abalone(double x,double y,int i){
        double s=52*P,a=vn(x/s+2,y/s+5,151),b=vn(x/(s*.42)+7,y/(s*.42)+1,152),c=vn(x/(s*.2)+4,y/(s*.2)+6,153),d=Math.hypot(x*.8+y*.35,y*1.1-x*.2),v=d/(11*P)+a*13+b*3.6+c*.8;int k=(int)Math.floor(v);double z=frac(v);
        if(mod(k,3)==0&&z<.30)return LINE;if(mod(k,3)==1&&z>.45&&z<.75)return FIELD+((k&1)*COOL);return PEARL[mod(k+(int)(a*5),8)];
    }
    int mermaidScales(double x,double y,int i){
        double p=Math.max(25*P,8*(line+slit)),h=p*.62,ed=wide(.75);int j0=(int)Math.floor(y/h);
        for(int j=j0-1;j<=j0+2;j++){double off=(j&1)*p*.5;int s=(int)Math.floor((x-off)/p+.5);double X=x-off-s*p,Y=y-j*h;
            // pointed scale hanging from row j, upper rows on top
            double w=Math.abs(X)/(p*.5),len=h*1.62*Math.pow(Math.max(0,1-w*w),.62),e=(len-Y)*.8;if(Y<-h*.02||e<=0)continue;e=Math.min(e,(1-w)*p*.62);
            if(e<ed)return LINE;int k=(int)(e-ed<p*.10?0:e-ed<p*.21?1:e-ed<p*.36?2:e-ed<p*.50?3:4),sh=(int)Math.floor(vn(s*.32+j*.11,j*.27,161)*8);
            return PEARL[mod(k+sh,8)];}
        return LINE;
    }
    int dragonflyWing(double x,double y,int i){
        // panes between fanning veins, each with a pearly heart
        double X=x+o.widthMm*.56,Y=y+heightMm*.10,r=Math.hypot(X,Y),t=Math.atan2(Y,X),q=Math.max(15*P,4.4*(line+slit)),lr=r/q*.82,N=150*P/q*1.25;
        double u1=lr,v1=t*N+.18*Math.sin(lr*1.3);double[] c=cells(u1,v1,1,.55,171);double k=Math.min(q/.82,r/N),e=c[0]*k,ed=wide(1.1);if(e<ed*.55)return LINE;e-=ed*.55;
        int sh=(int)Math.floor(vn(c[1]*.23,c[2]*.31,173)*8+hash((int)c[1],(int)c[2],174)*1.6);double w=Math.max(line,k*.11);return PEARL[mod(sh+(e<w?0:e<2.1*w?1:e<3.4*w?2:4),8)];
    }
}
