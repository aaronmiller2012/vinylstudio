package com.halftonestudio;

/** Build 597: more Japanese, tile, Celtic, glass and psychedelic looks. Original patterns in the manner of each craft. */
final class GlazeAndLineLooks extends FlowPatternLooks {
    /** Colour of each role, bottom to top; the last is the ink. Pairs of like tone as in {@link MandalaLooks}. */
    static final int[][] COLORS={
        {0xfbfae8,0xe4ec90,0xa0e4dc,0xa8c830,0x28b0b0,0xc86820,0x186c98,0x0c1c38},
        {0xfff8ec,0xffd0a4,0xb0dce8,0xf08a64,0x48a0c0,0xb4344c,0x24548c,0x0e1a38},
        {0xfcf6ea,0xecc8cc,0xb4d0e8,0xd8849c,0x6494c4,0x98345c,0x304c88,0x141430},
        {0xfbfaf2,0xffd25c,0xb8d8f0,0xf0a02c,0x5c98d8,0xa85c24,0x2454a8,0x0c1c4c},
        {0xfaf2e0,0xecc888,0xbcccc8,0xd08848,0x74988c,0x983c30,0x345460,0x17151c},
        {0xfdf6e2,0xf8cc58,0x98dcd0,0xe8843c,0x20a49c,0xb0343c,0x1c5c94,0x0d1a3c},
        {0xfbf4dc,0xf0cc70,0xb4dcac,0xdc9044,0x48a474,0xa43c34,0x1f6858,0x101c22},
        {0xfcf5e0,0xf4cc64,0xa8d8dc,0xe48c40,0x3c98a8,0xa83444,0x244c80,0x10182c},
        {0xfbf4e2,0xf4c86c,0xb8e0bc,0xe48848,0x40a47c,0xa4304c,0x28547c,0x121a2a},
        {0xfff8e4,0xffd444,0x9ce8e4,0xff8848,0x1cb0bc,0xdc2c68,0x2c54c0,0x130f40},
        {0xfff8ee,0xffcc74,0xa4e4ec,0xff7c5c,0x28acc4,0xcc2868,0x2c4cb0,0x120f3c},
        {0xfbe9b0,0xf2c24c,0xa0dccc,0xe87440,0x26a09c,0xb42440,0x1c5098,0x0c1744},
        {0xfff4c0,0xffd824,0xa0f0bc,0xff8424,0x20bcb4,0xec2470,0x5c2cbc,0x190a3a},
        {0xfffae0,0xffdc30,0x98ecdc,0xff8c34,0x28b4c8,0xe42c74,0x4834bc,0x140c3c},
        {0xfff6d0,0xffd02c,0xb4f090,0xff8030,0x24b8b0,0xe82468,0x5430c0,0x170a3a}};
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
    GlazeAndLineLooks(int[] src,int sw,int sh,SignatureStylesEngine.Options o){super(src,sw,sh,o);}
    @Override void draw(){
        Pattern p;switch(look(o.kind)){
            case 0:p=this::asanoha;break;
            case 1:p=this::shippoCircles;break;
            case 2:p=this::arrowFeather;break;
            case 3:p=this::azulejo;break;
            case 4:p=this::victorianFloor;break;
            case 5:p=this::moorishStar;break;
            case 6:p=this::keyPattern;break;
            case 7:p=this::tripleSpiral;break;
            case 8:p=this::celticLattice;break;
            case 9:p=this::fusedGlass;break;
            case 10:p=this::muranoTwist;break;
            case 11:p=this::enamelScrolls;break;
            case 12:p=this::lavaLamp;break;
            case 13:p=this::wavyChecker;break;
            default:p=this::echoBloom;
        }
        paint(o.widthMm*.5,heightMm*.5,p);
    }

    private static final int[] HOT={FIELD,ACCENT,EDGE+COOL,FIELD+COOL,EDGE,SECOND,LINE,ACCENT+COOL};
    static int cellOf(double v,double c){return (int)Math.floor(v/c);}

    // ------------------------------------------------------------ Japanese pattern
    int asanoha(double x,double y,int i){
        double p=Math.max(66*P,22*(line+slit));double[] c=hex(x,y,p);double r=Math.hypot(c[0],c[1]),t=turn(c[0],c[1])*6,f=Math.abs(frac(t)-.5);int k=(int)Math.floor(t),hue=mod((int)c[3],2)*COOL;
        double a=f*Math.PI/3,spoke=r*Math.sin(a),edge=r*Math.sin(Math.PI/6-a),rim=p/2-r*Math.cos(Math.PI/6-a),half=Math.max(line*.6,1.05*P);
        if(Math.min(spoke,Math.min(edge,rim))<half)return FIELD;return frac(t)<.5?((k&1)==0?ACCENT+hue:SECOND+COOL-hue):((k&1)==0?EDGE+COOL:LINE+hue);
    }
    int shippoCircles(double x,double y,int i){
        double p=Math.max(42*P,13*(line+slit)),R=p*.70711,ed=wide(.7);int a=(int)Math.floor(x/p+.5),b=(int)Math.floor(y/p+.5);double X=Math.abs(x-a*p),Y=Math.abs(y-b*p),d=Math.min(Math.hypot(X-p,Y),Math.hypot(X,Y-p));int hue=(a+b&1)*COOL;
        double e=R-d;if(Math.abs(e)<ed*.6)return FIELD;
        if(e>0){double m=Math.min(e,R-Math.hypot(X,Y));if(m<ed*.6)return FIELD;return m<p*.055?ACCENT+COOL-hue:m<p*.055+ed?LINE:X>Y==((a+b&1)==0)?SECOND+hue:EDGE+hue;}
        double r=Math.hypot(X,Y),q=p*(.12+.07*Math.cos(4*Math.atan2(Y,X)));if(-e<ed*1.5)return LINE+hue;return r<p*.045?FIELD+hue:r<q?ACCENT+hue:r<q+ed?FIELD+hue:LINE+hue;
    }
    int arrowFeather(double x,double y,int i){
        double w=Math.max(25*P,8*(line+slit)),L=w*2.1;int s=cellOf(x,w);double X=x-(s+.5)*w,u=Math.abs(X)/(w*.5);boolean down=(s&1)!=0;double Y=(down?-y:y)+u*w*.52,v=Y/L;int k=(int)Math.floor(v);double z=frac(v),ed=wide(.7);int hue=(k&1)*COOL;
        if(w*.5-Math.abs(X)<ed*.5)return LINE;if(Math.abs(X)<ed*.55)return FIELD+hue;double e=Math.min(z,1-z)*L*.69;if(e<ed*.6)return LINE;
        if(z<.16)return FIELD+COOL-hue;double b=frac((z-.16)*4.2);return b<.62?(k&1)==0?ACCENT:EDGE+COOL:X<0?SECOND+hue:FIELD+hue;
    }

    // ------------------------------------------------------------ tile
    int azulejo(double x,double y,int i){
        double p=Math.max(56*P,17*(line+slit)),ed=wide(.75);int a=(int)Math.floor(x/p+.5),b=(int)Math.floor(y/p+.5);double X=Math.abs(x-a*p),Y=Math.abs(y-b*p),r=Math.hypot(X,Y),t=Math.atan2(Y,X),cx=p/2-X,cy=p/2-Y,k=Math.hypot(cx,cy);
        if(Math.min(cx,cy)<line*.45)return LINE+COOL;
        // quarter rosettes meet at the corners, a leafy cross fills the tile
        double R=p*.235;if(k<R){double g=Math.abs(Math.sin(2*Math.atan2(cy,cx)*2));return k<p*.055?ACCENT:k<p*.055+ed?LINE:k<p*(.12+.05*g)?FIELD+COOL:k<R-ed*2.2?EDGE+COOL:FIELD;}if(k<R+ed)return LINE+COOL;
        double diag=Math.abs(Math.cos(2*t)),leaf=p*(.10+.33*Math.pow(diag,2.2)),bud=p*(.09+.13*Math.pow(1-diag,1.6));
        if(r<p*.05)return FIELD;if(r<p*.05+ed)return LINE;if(r<leaf){double m=Math.min(X,Y);return leaf-r<ed?LINE+COOL:m<line*.6&&r>p*.10?FIELD+COOL:r<p*.17?ACCENT:EDGE+COOL;}
        if(r<bud+p*.05)return bud+p*.05-r<ed?LINE:ACCENT;return FIELD+COOL;
    }
    int victorianFloor(double x,double y,int i){
        double p=Math.max(54*P,16*(line+slit)),h=p/2,ed=line*.6;int a=(int)Math.floor(x/p+.5),b=(int)Math.floor(y/p+.5);double X=Math.abs(x-a*p),Y=Math.abs(y-b*p),k=Math.max(X,Y),t=Math.min(X,Y),s=X+Y;int hue=(a+b&1)*COOL;
        double q=h*.24;if(k>h-q){if(Math.abs(k-(h-q))<ed)return LINE;if(t>h-q){return X+Y>2*h-q?ACCENT:FIELD;}int n=(int)Math.floor(t/(h-q)*2.5+.5);double g=Math.abs(t/(h-q)*2.5-n);return g*2>(k-(h-q))/q?FIELD:EDGE+COOL;}
        double H=h-q;if(Math.abs(s-H)<ed*1.4)return LINE;if(s>H){double e=(s-H)*.707;return e<H*.20?SECOND+COOL-hue:e<H*.20+ed*1.6?LINE:ACCENT+hue;}
        if(Math.abs(k-H*.5)<ed)return LINE;if(k>H*.5)return EDGE+COOL-hue;if(Math.abs(s-H*.5)<ed*1.4)return LINE;return s>H*.5?FIELD+hue:s<H*.24?FIELD+hue:ACCENT+COOL-hue;
    }
    int moorishStar(double x,double y,int i){
        double p=Math.max(64*P,20*(line+slit)),half=Math.max(1.1*P,slit*.55),ed=wide(.7);double[] c=hex(x,y,p);int hue=mod((int)c[3],2)*COOL;double r=Math.hypot(c[0],c[1]);
        double g=girih(c[0],c[1],12,p/2,Math.PI/12*0,1.12),d=Math.abs(g);if(d<half)return FIELD;if(d<half+ed)return LINE;
        if(g<0){double k=p*.577-r;return r>p*.5?(k<p*.05?ACCENT:EDGE+COOL):ACCENT+COOL-hue;}
        double in=girih(c[0],c[1],12,p*.27,Math.PI/12,1.05),m=Math.abs(in);if(m<ed*.6)return LINE;if(in>0)return r<p*.055?FIELD:r<p*.055+ed?LINE:ACCENT+hue;
        return g<half+ed+p*.045?SECOND+COOL:EDGE+COOL-hue;
    }

    // ------------------------------------------------------------ Celtic
    /** A square path walked from the corner to the middle. */
    private static final String[] KEY={"###########","..........#","#########.#","#.......#.#","#.#####.#.#","#.#...#.#.#","#.#.###.#.#","#.#.....#.#","#.#######.#","#.........#","###########"};
    int keyPattern(double x,double y,int i){
        double c=Math.max(3.1*P,line+.5),X=(x+y)*.70711,Y=(y-x)*.70711;final int A=12;int a=cellOf(X,c),b=cellOf(Y,c),s=cellOf(a,A),r=cellOf(b,A),hue=(s+r&1)*COOL;a=mod(a,A);b=mod(b,A);if(a==11||b==11)return LINE;if((s&1)!=0)a=10-a;if((r&1)!=0)b=10-b;
        return KEY[b].charAt(a)=='#'?FIELD+hue:Math.max(Math.abs(a-5),Math.abs(b-5))<3?EDGE+COOL-hue:ACCENT+hue;
    }
    int tripleSpiral(double x,double y,int i){
        double p=Math.max(66*P,20*(line+slit)),ed=wide(.75);double[] c=hex(x,y,p);double r=Math.hypot(c[0],c[1]);int hue=mod((int)c[3],2)*COOL,sg=mod((int)c[2],4)<2?1:-1;double R=p*.475;
        if(r>R){return r<R+ed?LINE:ACCENT+COOL;}if(r>R-p*.045)return FIELD+hue;if(r>R-p*.045-ed)return LINE;
        double Ri=R-p*.045-ed,b=Ri*.464,q=b/2.3;for(int k=0;k<3;k++){double t=k*2*Math.PI/3-Math.PI/2,X=c[0]-Math.cos(t)*(Ri-b),Y=c[1]-Math.sin(t)*(Ri-b),d=Math.hypot(X,Y);
            if(d<b){if(b-d<ed*.7)return LINE;double z=frac(d/q-sg*(turn(X,Y)-k/3.));if(d<q*.45)return ACCENT;return z<.46?FIELD+hue:z<.58?LINE:EDGE+hue;}}
        return r<Ri*.12?FIELD+hue:ACCENT+COOL-hue;
    }
    int celticLattice(double x,double y,int i){
        double p=Math.max(38*P,12*(line+slit)),u=(x+y)*.70711/p,v=(x-y)*.70711/p,half=p*.105,ed=wide(.75);int a=(int)Math.floor(u+.5),b=(int)Math.floor(v+.5);double U=(u-a)*p,V=(v-b)*p,eu=Math.abs(U),ev=Math.abs(V),er=Math.abs(Math.hypot(U,V)-p*.30);
        boolean flip=(a+b&1)==0;int[] order;double[] e={eu,ev,er};if(Math.hypot(U,V)<p*.16)order=flip?new int[]{0,1}:new int[]{1,0};else order=flip==(ev<eu)?new int[]{2,1,0}:new int[]{1,0,2};
        for(int k:order){int hue=k==0?0:COOL;if(k==2){if(e[2]<half*.85)return e[2]<half*.28?SECOND:ACCENT;if(e[2]<half*.85+ed)return LINE;}else{if(e[k]<half)return e[k]<half*.26?EDGE+hue:FIELD+hue;if(e[k]<half+ed)return LINE;}}
        return Math.hypot(U,V)<p*.3?EDGE+COOL:Math.min(p/2-eu,p/2-ev)<p*.10?ACCENT+COOL:EDGE+COOL;
    }

    // ------------------------------------------------------------ enamel and glass
    int fusedGlass(double x,double y,int i){
        // sheets of coloured glass laid across each other and melted soft
        double p=Math.max(31*P,9*(line+slit)),X=x+3.2*P*Math.sin(y/(19*P)),Y=y+3.2*P*Math.sin(x/(23*P)+1);int a=cellOf(X,p),b=cellOf(Y,p);double u=X-a*p,v=Y-b*p,wa=p*(.34+.30*hash(a,3,311)),wb=p*(.34+.30*hash(b,5,312)),oa=(p-wa)*hash(a,7,313),ob=(p-wb)*hash(b,9,314),ed=wide(.75);
        double du=Math.min(u-oa,oa+wa-u),dv=Math.min(v-ob,ob+wb-v);boolean A=du>0,B=dv>0;if(Math.abs(du)<ed*.5||Math.abs(dv)<ed*.5)return LINE;
        int ka=mod(a*3+(int)(hash(a,b/2,315)*3),4),kb=mod(b*3+1,4);int[] one={ACCENT,SECOND+COOL,EDGE+COOL,SECOND},two={ACCENT+COOL,EDGE,ACCENT,SECOND+COOL};
        if(A&&B)return ka==kb?FIELD:(ka+kb&1)==0?LINE+COOL:EDGE;if(A)return one[ka];if(B)return two[kb];return (a+b&1)==0?FIELD:FIELD+COOL;
    }
    int muranoTwist(double x,double y,int i){
        double w=Math.max(36*P,12*(line+slit)),ed=wide(.75);int s=cellOf(x,w);double X=x-(s+.5)*w,h=w*.5-ed*.6;int hue=(s&1)*COOL;if(Math.abs(X)>h)return LINE;
        double L=w*1.9,f=2*Math.PI*y/L*((s&1)==0?1:-1)+s*1.3,A=h*.56,bw=h*.30;int best=-1;double be=0;int hu=0;
        // two ropes of colour turn round each other inside every cane
        for(int k=0;k<2;k++){double g=f+k*Math.PI,cx=A*Math.sin(g),sl=A*2*Math.PI/L*Math.cos(g),e=Math.abs(X-cx)/Math.sqrt(1+sl*sl);if(e<bw+ed){int over=Math.cos(g)>0?1:0;if(over>best){best=over;be=e;hu=k;}}}
        if(best>=0)return be>bw?LINE:hu==0?(be<bw*.36?FIELD+hue:ACCENT+hue):(be<bw*.36?ACCENT+COOL-hue:FIELD+COOL-hue);
        return h-Math.abs(X)<w*.07?SECOND+hue:EDGE+COOL-hue;
    }
    int enamelScrolls(double x,double y,int i){
        double p=Math.max(44*P,14*(line+slit)),H=p*1.22,wire=Math.max(line*1.05,1.5*P),A=p*.40;int r=cellOf(y,H);double Y=y-(r+.5)*H,q=x/p+(r&1)*.5;int k=(int)Math.floor(q);double X=(q-k-.5)*p;int up=(k&1)==0?-1:1,hue=(r&1)*COOL;
        if(H/2-Math.abs(Y)<wire*.8)return STRAP;
        // one stem runs over and under; a tendril coils inside each bend
        double f=Math.PI*X/p,cy=up*A*Math.cos(f),sl=A*Math.PI/p*Math.sin(f),e=(Y-cy)/Math.sqrt(1+sl*sl);if(Math.abs(e)<wire)return FIELD+hue;if(Math.abs(e)<2*wire)return STRAP;
        int ground=e<0?EDGE+COOL-hue:ACCENT+hue;if(e*up<0){double V=Y-up*A*.02,R=p*.30,d=Math.hypot(X,V);if(d<R){if(d<R*.2)return ACCENT+COOL-hue;double g=frac(d/(R*.52)+up*turn(X,V*1.0)+.25)*R*.52;return g<wire*1.7?FIELD+hue:ground;}}
        return ground;
    }

    // ------------------------------------------------------------ psychedelic
    int lavaLamp(double x,double y,int i){
        double p=62*P,Y=y*.66;int a=cellOf(x,p),b=cellOf(Y,p);double f=0;for(int c=a-2;c<=a+2;c++)for(int d=b-2;d<=b+2;d++){double X=x-(c+.5+(hash(c,d,321)-.5)*.8)*p,V=Y-(d+.5+(hash(c,d,322)-.5)*.8)*p,R=p*(.14+.24*hash(c,d,323));f+=R*R/(X*X+V*V+p*p*.045);}
        double v=Math.log(f)*3.4+40;return HOT[mod((int)Math.floor(v),8)];
    }
    int wavyChecker(double x,double y,int i){
        double q=Math.max(12.5*P,4*(line+slit)),A=11*P,u=(x+A*Math.sin(y/(17*P))+A*.5*Math.sin(x/(31*P)))/q,v=(y+A*Math.sin(x/(17*P)+1.2))/q;int a=(int)Math.floor(u),b=(int)Math.floor(v);boolean on=(a+b&1)==0;int k=mod(cellOf(a+b,4)+cellOf(a-b,6),4);
        return on?new int[]{LINE,EDGE+COOL,EDGE,LINE}[k]:new int[]{FIELD,ACCENT,FIELD+COOL,ACCENT+COOL}[k];
    }
    int echoBloom(double x,double y,int i){
        double p=Math.max(70*P,20*(line+slit)),q=Math.max(4.6*P,line+slit+.3);double[] c=cells(x,y,p,.62,331);int a=(int)c[1],b=(int)c[2],n=5+(int)(hash(a,b,332)*3);double r=c[5],t=turn(c[3],c[4])+hash(a,b,333),amp=.26*Math.min(1,r/(p*.12)),d=r*(1-amp*(1-2*Math.pow(tri(t*n),1.4))*.8);
        if(c[0]<line*.55)return LINE;if(d<q*1.1)return FIELD;return HOT[mod((int)Math.floor((d-q*1.1)/q/1.25)+(int)(hash(a,b,334)*8)+1,8)];
    }
}
