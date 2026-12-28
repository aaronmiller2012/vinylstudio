package com.halftonestudio;

/** Build 597: Chinese, Korean, Egyptian, Greek and Ukrainian looks. Original patterns in the manner of each craft. */
final class SilkAndStoneLooks extends FlowPatternLooks {
    /** Colour of each role, bottom to top; the last is the ink. Pairs of like tone as in {@link MandalaLooks}. */
    static final int[][] COLORS={
        {0xfff6e4,0xffd070,0xa8e0dc,0xf08850,0x3ca4a8,0xc42c3c,0x285898,0x101638},
        {0xfff2d0,0xfcc850,0xa4d8c0,0xec7c38,0x349880,0xb81c34,0x1c5468,0x140f24},
        {0xfff6e0,0xffce5c,0xa0e0ec,0xf48448,0x2ca0c0,0xc82c50,0x2850a4,0x0f163c},
        {0xfffaf2,0xffd8b8,0xc0e4e4,0xf8a07c,0x6cb8b8,0xc84c6c,0x40689c,0x1c1c3c},
        {0xfff6dc,0xffcc58,0xa0e0c4,0xf87c48,0x2ca488,0xcc2c3c,0x20589c,0x10163a},
        {0xfff8e8,0xffd840,0xa8e8dc,0xff8454,0x28b0b4,0xdc2c5c,0x2c54b4,0x140f38},
        {0xfcf0d0,0xf4c860,0xa4d8d0,0xdc8840,0x2c9ca0,0xb03828,0x1c5490,0x101a34},
        {0xfdf2d4,0xf8cc54,0x98dce0,0xe8843c,0x1ca0b0,0xb43428,0x1c4c98,0x0d1638},
        {0xfcf2d8,0xf0c868,0xa8dce0,0xdc8444,0x34a0b4,0xa83c2c,0x204c8c,0x101830},
        {0xfcf4e0,0xecc47c,0xb8d4d8,0xd88448,0x5c98a4,0xa03c28,0x284c68,0x15131c},
        {0xfbf6e6,0xf0cc84,0xa8d8e4,0xdc8c50,0x3c98b8,0xa43c34,0x20508c,0x0e1834},
        {0xfdf2dc,0xf4c47c,0xb0d0c8,0xe07c40,0x589888,0xa83424,0x2c5060,0x17121a},
        {0xfffae8,0xffd438,0xb8e09c,0xff8c30,0x48a458,0xd02830,0x205c48,0x17100f},
        {0xfdf8f0,0xf0ccc4,0xd0d4dc,0xdc7068,0x8c98ac,0xb81c28,0x444c64,0x130f14},
        {0xfff8e0,0xffcc34,0xa8dce0,0xf88430,0x3498a8,0xc82434,0x284c88,0x150f1e}};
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
    SilkAndStoneLooks(int[] src,int sw,int sh,SignatureStylesEngine.Options o){super(src,sw,sh,o);}
    @Override void draw(){
        Pattern p;switch(look(o.kind)){
            case 0:p=this::ruyiClouds;break;
            case 1:p=this::silkMedallion;break;
            case 2:p=this::silkWaves;break;
            case 3:p=this::jogakbo;break;
            case 4:p=this::dancheong;break;
            case 5:p=this::saekdong;break;
            case 6:p=this::lotusBorder;break;
            case 7:p=this::faienceCollar;break;
            case 8:p=this::nileBorders;break;
            case 9:p=this::greekMeander;break;
            case 10:p=this::waveScroll;break;
            case 11:p=this::greekPalmette;break;
            case 12:p=this::pysankaStars;break;
            case 13:p=this::vyshyvanka;break;
            default:p=this::pysankaBands;
        }
        paint(o.widthMm*.5,heightMm*.5,p);
    }

    private static final int[] YARN=OrnamentLooks.YARN;
    static int cellOf(double v,double c){return (int)Math.floor(v/c);}
    double stitch(double mm){return Math.max(mm*P,line+.45);}
    /** Marks the cells of a path of straight steps: x, y of each corner. */
    static boolean[][] path(int w,int h,int... q){boolean[][] g=new boolean[h][w];for(int k=0;k+3<q.length;k+=2){int x=q[k],y=q[k+1],X=q[k+2],Y=q[k+3];while(true){g[y][x]=true;if(x==X&&y==Y)break;x+=Integer.signum(X-x);y+=Integer.signum(Y-y);}}return g;}

    // ------------------------------------------------------------ China
    int ruyiClouds(double x,double y,int i){
        double w=Math.max(72*P,22*(line+slit)),h=w*.40,b=Math.max(line+slit*.4,w*.052),k=w*.045;int j0=(int)Math.floor(y/h);
        for(int j=j0+2;j>=j0-1;j--){double off=(j&1)*w*.5;int s=(int)Math.floor((x-off)/w+.5);double X=Math.abs(x-off-s*w),Y=y-j*h;
            // a cloud head: one lobe above and two below, melted into one outline
            double e=k*Math.log(Math.exp((w*.215-Math.hypot(X,Y+w*.17))/k)+Math.exp((w*.225-Math.hypot(X-w*.255,Y-w*.06))/k)+Math.exp((w*.25-Math.hypot(X,Y-w*.01))/k));if(e<=0)continue;int hue=(j&1)*COOL;
            int n=(int)(e/b);if(n==0)return LINE;if(n==1)return FIELD+hue;
            // the outline rolls inwards as a pair of curls
            double U=X-w*.205,V=Y-w*.055,d=Math.hypot(U,V),R=w*.165,q=w*.125;if(d<R&&(d<w*.03||frac(d/q+Math.atan2(V,U)/(2*Math.PI)-.12)<.45))return FIELD+hue;return hue==0?ACCENT:EDGE+COOL;}
        return LINE+COOL;
    }
    int silkMedallion(double x,double y,int i){
        double p=Math.max(74*P,23*(line+slit)),ed=wide(.8);double[] c=hex(x,y,p);double r=Math.hypot(c[0],c[1])/p,t=turn(c[0],c[1]),e=ed/p;int hue=mod((int)c[3],2)*COOL;
        double lobe=.375+.030*Math.abs(Math.cos(4*Math.PI*t*2));if(r<lobe){if(lobe-r<e)return LINE;if(lobe-r<e+.040)return FIELD+hue;if(lobe-r<2*e+.040)return LINE;
            if(r>.225){double z=frac(t*8+(r-.225)*2.6);return z<.50?ACCENT+hue:z<.60?FIELD+hue:EDGE+hue;}if(r>.225-e)return LINE;
            double g=.075+.105*Math.pow(tri(t*6),.8);return r<.05?FIELD+hue:r<.05+e?LINE:r<g?ACCENT+COOL-hue:SECOND+hue;}
        // brocade ground of nested lozenges
        double q=p/6,u=frac((x+y*.577*1.7320508/1)/(2*q)),v=frac((x-y)/(2*q)),k=Math.max(Math.abs(u-.5),Math.abs(v-.5));return k<.17?ACCENT+COOL:k<.34?EDGE+COOL:LINE+COOL;
    }
    int silkWaves(double x,double y,int i){
        double H=78*P,w=Math.max(4.2*P,line+slit*.6+.3);int r=cellOf(y,H);double Y=y-r*H,R=Math.max(27*P,8*(line+slit));int hue=(r&1)*COOL;x+=(r&1)*R;
        // swelling hills over slanting ribbons of silk
        double top=H*.40;for(int j=1;j>=0;j--){double off=j*R;double X=x-off-Math.floor((x-off)/(2*R)+.5)*2*R,V=Y-top-j*R*.36;double d=Math.hypot(X,V);if(d<R&&V<=0||j==1&&d<R&&V<R*.0){int k=(int)((R-d)/w);return new int[]{LINE,FIELD,ACCENT,FIELD,EDGE,SECOND,LINE,FIELD}[mod(k,8)]+((j+r&1)*COOL);}}
        if(Y<top)return EDGE+COOL-hue;double s=(x*.94-(Y-top)*.62+5*P*Math.sin(Y/(9*P)))/(w*1.45);return YARN[mod((int)Math.floor(s),8)];
    }

    // ------------------------------------------------------------ Korea
    int jogakbo(double x,double y,int i){
        double p=Math.max(62*P,18*(line+slit)),seam=Math.max(line*.55,.8*P);int a=cellOf(x,p),b=cellOf(y,p),id=a*7+b*13;double x0=a*p,x1=x0+p,y0=b*p,y1=y0+p;
        // scraps: every piece is cut again until it is small
        for(int k=0;k<4;k++){double W=x1-x0,Hh=y1-y0,h=.30+.40*hash(id,k,411);if(Math.max(W,Hh)<p*.30)break;boolean v=W>Hh*1.15||W>Hh*.87&&hash(id,k,412)<.5;if(v){double m=x0+W*h;if(x<m){x1=m;id=id*2+1;}else{x0=m;id=id*2+2;}}else{double m=y0+Hh*h;if(y<m){y1=m;id=id*2+3;}else{y0=m;id=id*2+5;}}}
        if(Math.min(Math.min(x-x0,x1-x),Math.min(y-y0,y1-y))<seam)return LINE;double h=hash(id,3,413);return h<.16?ACCENT:h<.32?ACCENT+COOL:h<.50?FIELD:h<.64?FIELD+COOL:h<.76?EDGE+COOL:h<.88?SECOND:SECOND+COOL;
    }
    int dancheong(double x,double y,int i){
        double p=Math.max(70*P,21*(line+slit)),ed=wide(.75);int a=(int)Math.floor(x/p+.5),b=(int)Math.floor(y/p+.5);double X=x-a*p,Y=y-b*p,r=Math.hypot(X,Y)/p,e=ed/p,t=(Math.atan2(Y,X)/Math.PI+1)*4;int hue=(a+b&1)*COOL;
        // eight graded petals round a small flower
        double u=Math.abs(frac(t)-.5)*2,z=Math.sqrt(1-u*u*.94),R=.335+.135*z;if(r<R){if(r<.085)return ACCENT+COOL-hue;if(r<.085+e)return LINE;
            double side=r*Math.sin((1-u)*Math.PI/8);if(side<e*.55)return LINE;double q=Math.min(R-r,side*1.25);return q<.045?FIELD+hue:q<.085?SECOND+hue:ACCENT+hue;}
        double k=Math.hypot(p/2-Math.abs(X),p/2-Math.abs(Y))/p;return k<.06?FIELD:k<.115?ACCENT:k<.165?FIELD+COOL:EDGE+COOL;
    }
    int saekdong(double x,double y,int i){
        double p=Math.max(84*P,25*(line+slit)),w=p/14;int a=cellOf(x,p),b=cellOf(y,p);double X=x-a*p,Y=y-b*p;if((a+b&1)!=0)X=p-X;
        // rainbow sleeves: stripes bend round one corner of every square
        int k=(int)(Math.hypot(X,Y)/w);int[] s={LINE,ACCENT,FIELD,EDGE+COOL,SECOND,ACCENT+COOL,FIELD+COOL,EDGE,ACCENT,FIELD,ACCENT+COOL,SECOND,EDGE+COOL,LINE};
        return k<14?s[k]:k<15?FIELD:k<17?EDGE:ACCENT+COOL;
    }

    // ------------------------------------------------------------ ancient Egypt
    int lotusBorder(double x,double y,int i){
        double w=Math.max(42*P,13*(line+slit)),H=w*1.5,ed=wide(.75);int r=cellOf(y,H);double Y=y-r*H,X0=x+(r&1)*w*.5;int s=(int)Math.floor(X0/w+.5),hue=(r&1)*COOL;double X=X0-s*w;
        if(Y>H*.80){double v=(Y-H*.80)/(H*.20);if(v<.16||v>.84)return LINE;int k=mod(cellOf(X0,w/6),6);return k%2==0?FIELD:k==1?ACCENT:k==3?EDGE+COOL:ACCENT+COOL;}
        // open flower of pointed petals, a bud between two flowers
        double V=H*.74-Y,d=Math.hypot(X,V),t=Math.atan2(X,V)/(Math.PI*.40);if(V>0&&Math.abs(t)<1){double g=Math.abs(frac(t*2.5)-.5)*2,R=w*(1.06-.12*Math.abs(t))*(1-.42*Math.pow(g,1.5));
            if(d<R){if(d<w*.17)return EDGE+hue;if(d<w*.17+ed)return LINE;double z=(1-g)*d*.25*Math.PI*.4;if(z<ed*.7||R-d<ed)return LINE;return mod((int)Math.floor(t*2.5+.0),2)==0?FIELD+hue:ACCENT+COOL-hue;}}
        double U=w/2-Math.abs(X),B=H*.74-Y;if(B>0&&B<w*.72){double hw=w*.115*Math.sin(Math.PI*Math.min(1,B/(w*.72)));if(U<hw)return U>hw-ed?LINE:ACCENT+hue;}
        return Y>H*.74?ACCENT+hue:SECOND+COOL-hue;
    }
    int faienceCollar(double x,double y,int i){
        double Y=y+heightMm*.12,r=Math.hypot(x,Y),t=turn(x,Y),q=Math.max(12*P,3.8*(line+slit)),ed=wide(.75);double v=r/q;int k=(int)Math.floor(v);double z=frac(v)*q;if(k<1)return ACCENT;if(z<ed)return FIELD;
        int n=Math.max(8,(int)Math.round(2*Math.PI*(k+.5)*q/(k%3==0?q*.55:q*.86)));double f=frac(t*n+(k&1)*.5),w=2*Math.PI*r/n;int id=mod((int)Math.floor(t*n+(k&1)*.5),n);
        if(k%3==0){if(Math.min(f,1-f)*w<ed*.5)return LINE;return id%4==0?EDGE+COOL:id%4==2?ACCENT:SECOND+COOL;}
        // hanging petals between the rows of tube beads
        double g=Math.abs(f-.5)*2,h=(z-ed)/(q-ed);if(g<1-Math.pow(h,2.2)){return (1-Math.pow(h,2.2)-g)*w*.5<ed*.7?LINE:k%3==1?h<.35?FIELD+COOL:EDGE+COOL:h<.35?SECOND:ACCENT;}return k%3==1?LINE:LINE+COOL;
    }
    int nileBorders(double x,double y,int i){
        double c=Math.max(4.4*P,line+slit*.6+.4),H=30*c;int r=cellOf(y,H);double Y=(y-r*H)/c;int hue=(r&1)*COOL;
        if(Y<11){int k=(int)Math.floor((Y+tri(x/(9*c))*3.2)/1.55);if(Y<.9)return LINE;return new int[]{FIELD+COOL,EDGE+COOL,FIELD+COOL,ACCENT+COOL,LINE+COOL}[mod(k,5)];}
        if(Y<12)return LINE;if(Y<13)return FIELD;if(Y<17.5){double f=frac(x/(6*c));int k=mod(cellOf(x,6*c),3);return f<.13||f>.87?LINE:f<.30||f>.70?FIELD:k==0?ACCENT:k==1?EDGE+COOL:SECOND;}
        if(Y<18.5)return FIELD;if(Y<19.5)return LINE;
        if(Y<28.5){double g=tri(x/(5*c)),v=(Y-19.5)/9,e=1-v-g*.0;int k=mod(cellOf(x+2.5*c*0,5*c),2);double u=1-g;return u<Math.pow(1-v,.5)*.93?(u<Math.pow(1-v,.5)*.93-.22?(k==0?ACCENT+hue:EDGE+COOL-hue):FIELD):LINE+hue;}
        return FIELD;
    }

    // ------------------------------------------------------------ Greece
    private static final boolean[][] MEANDER=path(10,9,9,8,0,8,0,0,7,0,7,6,2,6,2,2,5,2,5,4,4,4);
    int greekMeander(double x,double y,int i){
        double c=stitch(3);int b=cellOf(y,c),A=24,r=cellOf(b,A),a=cellOf(x,c),hue=(r&1)*COOL;b=mod(b,A);a=mod(a,10);if((r&1)!=0)a=9-a;
        if(b==0||b==12)return LINE;if(b<12&&b>=2&&b<=10)return MEANDER[b-2][a]?EDGE+hue:FIELD+hue;if(b<12)return FIELD+hue;
        if(b==13||b==23)return ACCENT+COOL-hue;if(b==14||b==22)return FIELD+hue;double f=Math.min(1,Math.max(0,(y/c-Math.floor(y/c/A)*A-15)/7)),g=Math.abs(frac(x/(8*c))-.5)*2,w=Math.sqrt(1-f*f);return g<w*.36?FIELD+COOL-hue:g<w*.84?ACCENT+hue:LINE;
    }
    int waveScroll(double x,double y,int i){
        double p=Math.max(46*P,14*(line+slit)),H=p*.98;int r=cellOf(y,H);double Y=y-r*H;int hue=(r&1)*COOL;double X0=(r&1)==0?x:-x;int s=(int)Math.floor(X0/p+.5);double X=X0-s*p;
        if(Y<H*.07)return LINE;if(Y<H*.14)return FIELD+hue;
        // each wave climbs out of the sea and curls over
        double cy=H*.545,R=H*.355,V=Y-cy,d=Math.hypot(X,V),q=R*.66;boolean sea=Y>H*.80;if(d<R)sea|=d<R*.14||frac(d/q-Math.atan2(V,X)/(2*Math.PI)-R/q+.36)<.50;else if(!sea&&X<0&&V>0){double g=(X+p*.5)/(p*.5);sea=V>H*.255-g*g*H*.20;}
        return sea?Y>H*.90?ACCENT+hue:EDGE+hue:FIELD+COOL-hue;
    }
    int greekPalmette(double x,double y,int i){
        double w=Math.max(66*P,21*(line+slit)),H=w*.86,ed=wide(.8),B=w*.16,half=Math.atan(.5*w/H);int r=cellOf(y,H+B);double Y=y-r*(H+B);if(Y<B)return Y<B*.3||Y>B*.7?LINE:FIELD+COOL;Y-=B;
        // fans stand up and hang down in turn, each filling the gap of the other
        double X=x-Math.floor(x/w+.5)*w,V=H-Y;boolean up=Math.abs(X)<=V*.5*w/H;if(!up){X=x-(Math.floor(x/w)+.5)*w;V=Y;}int hue=up?0:COOL;double d=Math.hypot(X,V),t=Math.atan2(X,V)/half;
        if(d*Math.sin(half*(1-Math.abs(t)))<ed*.5)return LINE;if(d<w*.15)return ACCENT+COOL-hue;if(d<w*.15+ed)return LINE;
        double z=t*2.5+2.5,g=Math.abs(frac(z)-.5)*2;return g<.80&&d<H*(.95-.02*Math.abs(t))*(1-.14*g*g)?((int)Math.floor(z)&1)==0?FIELD+hue:SECOND+hue:hue==0?ACCENT:EDGE+COOL;
    }

    // ------------------------------------------------------------ Ukraine
    int pysankaStars(double x,double y,int i){
        double p=Math.max(64*P,19*(line+slit)),ed=wide(.75);int a=(int)Math.floor(x/p+.5),b=(int)Math.floor(y/p+.5);double X=x-a*p,Y=y-b*p,ax=Math.abs(X),ay=Math.abs(Y),k=Math.max(ax,ay),m=Math.min(ax,ay);int hue=(a+b&1)*COOL;double h=p/2,B=p*.085;
        if(k>h-B){if(m>h-B)return ACCENT;double f=m/(h-B)*3.5;return k<h-B+ed||frac(f)<.28?LINE:FIELD;}
        // an eight-rayed star, each ray half light and half dark
        double t=turn(X,Y)*8,f=frac(t+.5)-.5,g=girih(X,Y,8,p*.375,0,1.02);if(Math.abs(g)<ed*.6)return LINE;if(g>0){double q=Math.hypot(X,Y);return q<p*.06?FIELD:q<p*.06+ed?LINE:f>0?FIELD+hue:ACCENT+hue;}
        double u=h-B-ax,v=h-B-ay;if(u+v<p*.20){return u+v>p*.20-ed?LINE:u+v<p*.10?FIELD+COOL-hue:ACCENT+COOL-hue;}return EDGE+COOL-hue;
    }
    int vyshyvanka(double x,double y,int i){
        double c=stitch(3);int A=30,V=30,a=cellOf(x,c),b=cellOf(y,c),r=cellOf(b,V);a=Math.abs(mod(a+(r&1)*15,A)-15);b=Math.abs(mod(b,V)-15);int d=a+b,m=Math.min(a,b),hue=(r&1)*COOL;
        // a diamond with branching hooks and a cross-stitched heart
        if(d<3)return ACCENT+COOL;if(d<5)return FIELD;if(d<8)return ACCENT;if(d<10)return FIELD;if(d<13)return Math.abs(a-b)<4?LINE:ACCENT+hue;if(d<15)return FIELD;if(d<17)return LINE;
        int u=15-a,v=15-b,e=u+v;if(e<3)return ACCENT;if(e<6)return FIELD;if(e<9)return Math.min(u,v)<1?FIELD:LINE+COOL;return FIELD;
    }
    int pysankaBands(double x,double y,int i){
        double c=Math.max(3.4*P,line+slit*.4+.3),H=40*c;int r=cellOf(y,H);double Y=(y-r*H)/c,X=x/c;int hue=(r&1)*COOL;
        if(Y<9){double g=tri(X/9)*8;return Y<1?LINE:Y-1<g?(Y-1<g-3?FIELD:ACCENT+hue):LINE;}if(Y<10.5)return FIELD;if(Y<12)return LINE;
        if(Y<26){double u=frac((X+Y-12)/14),v=frac((X-Y+12)/14);double e=Math.min(Math.min(u,1-u),Math.min(v,1-v))*14;if(e<.9)return FIELD;return e>4.2?ACCENT:e>2.8?FIELD+COOL:(cellOf((X+Y-12),14)+cellOf(X-Y+12,14)&1)==0?EDGE+hue:EDGE+COOL-hue;}
        if(Y<27.5)return LINE;if(Y<29)return FIELD;double w=34.5+2.6*Math.sin(2*Math.PI*X/16),e=Math.abs(Y-w);if(e<1.1)return FIELD;if(e<2.2)return LINE;return Y>w?ACCENT+COOL-hue:ACCENT+hue;
    }
}
