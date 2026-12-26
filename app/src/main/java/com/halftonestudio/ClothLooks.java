package com.halftonestudio;

/** Build 594: batik, Kuba, phulkari, tartan and Native American looks. Original patterns in the manner of each tradition, never a copy of one cloth. */
final class ClothLooks extends MandalaLooks {
    /** Colour of each role, bottom to top; the last is the ink. Pairs of like tone as in {@link MandalaLooks}. */
    static final int[][] COLORS={
        {0xf4f3ea,0xf6c98c,0x9cd0ea,0xea8250,0x4796cf,0xa62f56,0x21439a,0x120d2a},
        {0xfbefd9,0xeec27a,0xc9d3a4,0xcf8238,0x7f9a58,0x7d3420,0x2f4c4a,0x1a100c},
        {0xfff4e6,0xffcb66,0xb6e0d4,0xf58f7a,0x3fb0a8,0xb0386a,0x23608a,0x1a1030},
        {0xfdf0d0,0xf9bd45,0xe9cf9c,0xea7426,0xb9883f,0xa32c18,0x5e3a22,0x1a0e09},
        {0xf8ead0,0xf0b95a,0xe3bfa8,0xd9692a,0xb07a72,0x8a2a1e,0x5a2f4a,0x180d10},
        {0xfdf0d8,0xf4c98a,0xc8d0b8,0xe07a34,0x7f9c8c,0x9a2f22,0x2f4f52,0x170f10},
        {0xfff1d6,0xffc93c,0xffb0cc,0xff8420,0xea4f9c,0xc4164a,0x7a1c80,0x240a20},
        {0xfff4dc,0xffd95e,0xa6e3c4,0xff9a4a,0x2fae7e,0xd31f5c,0x14606e,0x1c0c22},
        {0xfff6e0,0xffd02e,0xa8dcf5,0xff7043,0x3f9fe0,0xcf1f63,0x4a2ea0,0x1a0b2c},
        {0xf6efdc,0xeccb62,0xa9cfae,0xd9673c,0x3f9468,0xa81e2c,0x1c4a3c,0x0f1420},
        {0xf8f2ea,0xf4c2b4,0xb4cdea,0xe27a6a,0x5b8ccc,0x9c2550,0x263f8c,0x120f24},
        {0xfbf3e2,0xf2cc80,0xb2dcd8,0xe0884e,0x4c9ea8,0x8f2d4e,0x27506e,0x14101e},
        {0xfff2dc,0xffc53d,0xf7b2a0,0xff7424,0xd9594f,0xb5122a,0x4b2a5e,0x160b14},
        {0xfff6e6,0xffd451,0xa8dff0,0xff8a3a,0x2f9fd6,0xd4213f,0x3a2f9a,0x130c28},
        {0xfdf5e4,0xffd23f,0xa5e4d2,0xfb6f4a,0x1fa3a3,0xc21d58,0x24479c,0x150e24}};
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
    ClothLooks(int[] src,int sw,int sh,SignatureStylesEngine.Options o){super(src,sw,sh,o);}
    @Override void draw(){
        Pattern p;switch(look(o.kind)){
            case 0:p=this::clouds;break;
            case 1:p=this::crackle;break;
            case 2:p=this::dots;break;
            case 3:p=this::kuba;break;
            case 4:p=this::kubaMaze;break;
            case 5:p=this::kubaPatches;break;
            case 6:p=this::phulkari;break;
            case 7:p=this::phulkariStars;break;
            case 8:p=this::phulkariWaves;break;
            case 9:p=this::tartan;break;
            case 10:p=this::biasPlaid;break;
            case 11:p=this::argyle;break;
            case 12:p=this::eyeDazzler;break;
            case 13:p=this::starQuilt;break;
            default:p=this::patchwork;
        }
        paint(o.widthMm*.5,heightMm*.5,p);
    }

    static int mod(int a,int k){a%=k;return a<0?a+k:a;}
    static int cellOf(double v,double c){return (int)Math.floor(v/c);}
    static double tri(double v){return Math.abs(frac(v)-.5)*2;}
    double weave(double mm){return Math.max(mm*P,line+.45);}

    // ------------------------------------------------------------ batik
    private static final double[][] PUFF={{0,0,.30},{-.27,.06,.22},{.27,.06,.22},{-.46,.10,.13},{.46,.10,.13},{-.13,-.13,.20},{.15,-.11,.19}};
    int clouds(double x,double y,int i){
        double p=86*P,h=30*P,near=9;int z=0;
        for(int r=(int)Math.floor(y/h)+2;r>=(int)Math.floor(y/h)-1;r--){int s=(int)Math.floor(x/p-(r&1)*.5+.5);double X=x/p-(r&1)*.5-s,Y=(y-r*h)/p,d=9;
            for(double[] c:PUFF)d=Math.min(d,Math.hypot(X-c[0],(Y-c[1])*1.25)-c[2]);
            if(Y>.13)d=Math.max(d,(Y-.13)*1.25);
            if(d<0){near=-d;z=(r+2*s&1)*COOL;double b=Math.max(line+slit*.3,3.1*P)/p;int k=(int)(near/b);
                switch(k){case 0:return FIELD+z;case 1:return EDGE+z;case 2:return ACCENT+z;case 3:return SECOND+z;case 4:return FIELD+COOL-z;case 5:return EDGE+COOL-z;default:return SECOND+COOL-z;}}}
        return LINE+COOL;
    }
    int crackle(double x,double y,int i){
        double p=40*P,a=(x+y)/p*.7071,b=(x-y)/p*.7071;int s=(int)Math.floor(a),t=(int)Math.floor(b);double A=a-s-.5,V=b-t-.5;int hue=(s+t&1)*COOL;if((s+t&1)!=0){double q=A;A=V;V=q;}
        // one pointed leaf in every mesh, turned by a quarter from its neighbours
        double u1=A+.5,w=.36*Math.pow(Math.sin(Math.PI*Math.min(1,Math.max(0,u1*1.04-.02))),.85),e=wide(.8)/p,av=Math.abs(V);
        double c1=vn(x/(9*P),y/(9*P),21)-.5,c2=vn(x/(13*P)+7,y/(13*P),22)-.5,g=Math.min(Math.abs(c1)/.055,Math.abs(c2)/.045)*P;
        if(av<w){if(g<.62*P&&av<w-e)return FIELD+hue;if(av>w-e)return EDGE+hue;if(av<e*.75)return FIELD+hue;double z=frac(u1*5-av*3.2);return z<.36?SECOND+COOL-hue:ACCENT+hue;}
        double d=Math.hypot(Math.abs(A)-.5,av-.5);if(d<.10)return EDGE+COOL-hue;
        return g<.8*P?ACCENT+COOL-hue:FIELD+COOL-hue;
    }
    int dots(double x,double y,int i){
        double p=52*P,q=Math.max(1.25*P,line*.62);int r=(int)Math.floor(y/p+.5),s=(int)Math.floor(x/p+.5);double X=x-s*p,Y=y-r*p,d=Math.hypot(X,Y)/p,t=turn(X,Y);int hue=(s+r&1)*COOL;
        double star=.17+.09*Math.cos(2*Math.PI*8*t);
        if(d<.055)return FIELD+hue;if(d<star)return d<star-wide(.8)/p?ACCENT+hue:LINE+hue;
        double a=(frac(t*16+.5)-.5)*2*Math.PI*.33*p/16;if(Math.hypot(a,(d-.33)*p)<q*1.35)return EDGE+COOL-hue;
        a=(frac(t*24)-.5)*2*Math.PI*.425*p/24;if(Math.hypot(a,(d-.425)*p)<q*1.15)return ACCENT+hue;
        if(d>.29&&d<.465)return FIELD+hue;
        double cx=p*.5-Math.abs(X),cy=p*.5-Math.abs(Y),g=Math.hypot(cx,cy)/p;
        if(g<.06)return FIELD+COOL;if(g<.14)return EDGE;if(g<.17)return LINE+COOL;
        return d<.29?SECOND+COOL-hue:ACCENT+COOL;
    }

    // ------------------------------------------------------------ Kuba
    int kuba(double x,double y,int i){
        double p=30*P,a=(x*.8+y)/p,b=(x*.8-y)/p;int s=(int)Math.floor(a),t=(int)Math.floor(b);double A=frac(a),V=frac(b);boolean ina=A<.66,inb=V<.66;int over=s+t&1;
        if(!ina&&!inb)return (s&1)==0?EDGE+COOL:ACCENT+COOL;
        boolean first=ina&&(!inb||over==0);double z=(first?A:V)/.66,e=wide(.7)/(.66*p);int hue=first?0:COOL;
        if(z<e||z>1-e)return LINE+COOL;double k=Math.abs(z-.5)*2;return k<.30?FIELD+hue:k<.72?ACCENT+hue:SECOND+hue;
    }
    int kubaMaze(double x,double y,int i){
        double c=weave(3),p=12*c;int r=(int)Math.floor(y/p);double off=hash(r,0,31)*p;int s=(int)Math.floor((x+off)/p);double X=x+off-s*p,Y=y-r*p;int turn=(int)(hash(s,r,33)*4),hue=(hash(s,r,34)<.5)?0:COOL;
        if((turn&1)!=0)X=p-X;if((turn&2)!=0)Y=p-Y;
        int k=Math.min(11,(int)(Math.max(X,Y)/c));if(hash(s,r,35)<.35)k=(int)(Math.abs(X-Y)/c*.72);
        switch(k%6){case 0:return EDGE+hue;case 1:return FIELD+hue;case 2:return ACCENT+hue;case 3:return FIELD+COOL-hue;case 4:return EDGE+COOL-hue;default:return SECOND+hue;}
    }
    int kubaPatches(double x,double y,int i){
        double p=38*P,e=wide(.85)/p;int r=(int)Math.floor(y/p),s=(int)Math.floor(x/p+(r&1)*.5);double X=x/p+(r&1)*.5-s-.5,Y=y/p-r-.5;int k=(int)(hash(s,r,41)*5),turn=(int)(hash(s,r,42)*4),hue=hash(s,r,43)<.5?0:COOL;
        for(int j=0;j<turn;j++){double q=X;X=-Y;Y=q;}double ax=Math.abs(X),ay=Math.abs(Y),d;
        switch(k){
            case 0:d=Math.abs(Math.hypot(X,Y)-.27)-.12;break;                                               // ring
            case 1:d=Math.min(Math.max(ax-.40,Math.abs(Y+.25)-.13),Math.max(Math.abs(X+.27)-.13,ay-.38));break; // corner
            case 2:d=Math.min(Math.max(ax-.40,ay-.12),Math.max(ax-.12,ay-.40));break;                        // cross
            case 3:d=Math.max(Math.abs(ax-.22)-.11,ay-.39);break;                                             // two bars
            default:d=Math.max((ax+ay)*.72-.33,.10-(ax+ay)*.72);                                              // open diamond
        }
        if(d<-e)return d<-e*2.6&&d>-e*3.9?FIELD+hue:ACCENT+hue;if(d<0)return EDGE+hue;if(d<e*1.4)return FIELD+COOL-hue;
        return ((int)Math.floor((X+Y)*4+40)&1)==0?SECOND+COOL-hue:FIELD+COOL-hue;
    }

    // ------------------------------------------------------------ phulkari: satin stitches lie upright in one half, flat in the other
    int stitch(double x,double y,boolean upright,int a,int b){return frac((upright?x:y)/Math.max(4.6*P,2.1*(line+.2)))<.55?a:b;}
    int phulkari(double x,double y,int i){
        double w=36*P,h=48*P,a=x/w+y/h,b=x/w-y/h;int s=(int)Math.floor(a),t=(int)Math.floor(b);double A=frac(a)-.5,V=frac(b)-.5,d=Math.max(Math.abs(A),Math.abs(V)),e=wide(.9)/w;int hue=mod(s+t,2)*COOL,tone=mod(s-t,3);
        if(d>.5-e)return FIELD+COOL-hue;boolean up=(A>0)==(V>0);
        if(d<.10)return FIELD+hue;if(d<.21)return EDGE+COOL-hue;if(d<.21+e)return FIELD+hue;
        return tone==0?stitch(x,y,up,ACCENT+hue,SECOND+hue):tone==1?stitch(x,y,up,EDGE+hue,ACCENT+hue):stitch(x,y,up,SECOND+COOL-hue,ACCENT+COOL-hue);
    }
    int phulkariStars(double x,double y,int i){
        double p=50*P;int s=(int)Math.floor(x/p+.5),r=(int)Math.floor(y/p+.5);double X=(x-s*p)/p,Y=(y-r*p)/p,ax=Math.abs(X),ay=Math.abs(Y),g=Math.min(Math.max(ax,ay),(ax+ay)*.7071),e=wide(.85)/p;int hue=(s+r&1)*COOL;
        if(g<.07)return FIELD+hue;if(g<.17)return EDGE+COOL-hue;if(g<.17+e)return FIELD+hue;
        if(g<.32)return stitch(x,y,ax>ay,ACCENT+hue,SECOND+hue);if(g<.32+e)return LINE+hue;if(g<.38+e)return FIELD+COOL-hue;
        double c=(1-ax-ay);if(c<.13)return EDGE;if(c<.13+e)return FIELD;return stitch(x,y,ax<ay,EDGE+COOL-hue,ACCENT+COOL-hue);
    }
    int phulkariWaves(double x,double y,int i){
        double w=34*P,b=Math.max(6.2*P,line+slit),z=(y+15*P*tri(x/w)-5*P*T[i])/b;int k=(int)Math.floor(z),q=mod(k,9);boolean up=frac(x/w)<.5;
        double slitW=frac((up?x:x+w)/Math.max(5*P,2.2*(line+.2)));
        int a,c;switch(q){case 0:a=EDGE;c=ACCENT;break;case 1:a=ACCENT;c=SECOND;break;case 2:return FIELD;case 3:a=ACCENT+COOL;c=SECOND+COOL;break;case 4:a=EDGE+COOL;c=ACCENT+COOL;break;case 5:return FIELD+COOL;
            case 6:a=SECOND;c=FIELD;break;case 7:a=EDGE;c=EDGE+COOL;break;default:return LINE;}
        return slitW<.58?a:c;
    }

    // ------------------------------------------------------------ plaids
    private static final int[] SETT={14,3,3,3,10,2,4,2,10,3,3,3},SHADE={0,1,2,1,3,1,4,1,3,1,2,1};
    static int sett(double v,double c){int a=mod((int)Math.floor(v/c),60),k=0;while(a>=SETT[k])a-=SETT[k++];return SHADE[k];}
    private static final int[] WOOL={ACCENT,FIELD,EDGE+COOL,ACCENT+COOL,SECOND};
    int tartan(double x,double y,int i){
        double c=Math.max(1.75*P,(line+.2)*.5);int a=sett(x,c),b=sett(y+7*c,c);if(a==b)return a==3?EDGE+COOL:a==0?EDGE:WOOL[a];
        // twill: warp and weft show in turn along the diagonal
        return WOOL[frac((x+y)/Math.max(7*P,3*(line+slit)))<.5?a:b];
    }
    int biasPlaid(double x,double y,int i){
        double c=2.4*P,a=(x+y)*.7071/c,b=(x-y)*.7071/c;int A=mod((int)Math.floor(a),30),V=mod((int)Math.floor(b),30);
        if(A==21||A==22)return FIELD;if(V==21||V==22)return FIELD+COOL;
        if(A>=25&&A<27)return EDGE;if(V>=25&&V<27)return EDGE+COOL;
        int k=(A<16?1:0)+(V<16?2:0);boolean fine=A<16&&A>=6&&A<10||V<16&&V>=6&&V<10;
        return k==3?fine?ACCENT:EDGE+COOL:k==2?fine?SECOND+COOL:ACCENT+COOL:k==1?fine?SECOND:ACCENT:SECOND+COOL-COOL*((A+V)/8&1);
    }
    int argyle(double x,double y,int i){
        double w=38*P,h=58*P,a=x/w+y/h,b=x/w-y/h;int s=(int)Math.floor(a),t=(int)Math.floor(b),k=mod(s+t,2),row=mod(s-t,4)/2;double e=Math.max(line*.6,.75*P)/w;
        if(Math.abs(frac(a+.5)-.5)<0)return LINE;
        double A=Math.abs(frac(a)-.5),V=Math.abs(frac(b)-.5);
        if(A<e||V<e){boolean dash=frac((A<e?b:a)*5)<.62;return dash?(k==0?FIELD:EDGE):k==0?EDGE+COOL:FIELD;}
        double d=Math.max(A,V);int hue=row*COOL;if(k==0)return d>.5-e*1.3?LINE+hue:d<.23?SECOND+hue:d<.30?ACCENT+COOL-hue:EDGE+hue;
        return d<.17?ACCENT+COOL-hue:d>.40?FIELD+hue:SECOND+COOL-hue;
    }

    // ------------------------------------------------------------ Native American weaving, star quilts and patchwork
    private static final int[] DAZZLE={EDGE,FIELD,ACCENT+COOL,SECOND,EDGE+COOL,FIELD+COOL,ACCENT,LINE+COOL};
    int eyeDazzler(double x,double y,int i){
        // stepped edges: every ring climbs one cell for two cells across
        double c=weave(2.7);int A=52,V=32,a=cellOf(x,c)+A/2,b=cellOf(y,c)+V/2,s=cellOf(a,A);b+=mod(s,2)*V/2;int r=cellOf(b,V),m=Math.abs(mod(a,A)-A/2),v=Math.abs(mod(b,V)-V/2),k=(m/2+v)/2;
        return k<8?DAZZLE[(k+mod(r+s,2)*4)&7]:k<9?FIELD+COOL:((k&1)==0?EDGE+COOL:SECOND);
    }
    private static final int[] BLAZE={ACCENT+COOL,FIELD+COOL,EDGE,SECOND,ACCENT,FIELD,EDGE+COOL,SECOND+COOL,ACCENT,SECOND,EDGE,FIELD,ACCENT+COOL};
    int starQuilt(double x,double y,int i){
        double R=Math.min(o.widthMm*.60,heightMm*.60),cell=Math.max(R/1.848/7,2.4*(line+slit));int N=Math.max(3,(int)Math.round(R/1.848/cell));cell=R/1.848/N;double t=turn(x,y)*8+16;int s=(int)Math.floor(t);double g=(t-s)*Math.PI/4,r=Math.hypot(x,y),q=r*Math.sin(g)/Math.sin(Math.PI/4),p=r*Math.cos(g)-q*Math.cos(Math.PI/4);
        int a=(int)(p/cell),b=(int)(q/cell);double e=Math.max(line*.5,.42*P),fa=p-a*cell,fb=q-b*cell,near=Math.min(Math.min(fa,cell-fa),Math.min(fb,cell-fb))*.7071;
        if(a<N&&b<N)return near<e*.8?LINE:BLAZE[(a+b)%BLAZE.length];
        // plain ground, quilted with the outline of the star
        double out=(Math.max(p,q)-N*cell)*.7071;if(out<Math.max(line,1.6*P))return EDGE+COOL;
        double ring=frac((out-1.6*P)/(9*P));return ring<.30?SECOND+COOL:FIELD+COOL;
    }
    int patchwork(double x,double y,int i){
        double c=weave(2.7),H=13*c;int r=(int)Math.floor(y/H+.5);double Y=y+H/2-r*H;int hue=(r&1)*COOL;
        if(Y<c)return EDGE+hue;if(Y<2*c)return FIELD+hue;if(Y<3*c)return ACCENT+COOL-hue;Y-=3*c;double h=10*c,v=Y/h,u1=x/h;int k=(int)Math.floor(u1);double e=wide(.75)/h;
        switch(mod(r*2+1,5)){
            case 0:{double z=frac(u1*1.0+v*.9);return z<.22?EDGE+hue:z<.42?FIELD+hue:z<.64?ACCENT+hue:z<.80?SECOND+COOL-hue:EDGE+COOL-hue;}      // slanted bars
            case 1:{double d=tri(u1)+Math.abs(v-.5)*2;return d<.24?FIELD+hue:d<.52?EDGE+COOL-hue:d<.62?FIELD+hue:d<1?ACCENT+hue:v<.5?EDGE+hue:SECOND+hue;} // diamonds
            case 2:{int a=(int)Math.floor(x/(2.5*c)),b=(int)(Y/(2.5*c));return (a+b&1)==0?((a&3)<2?EDGE+hue:ACCENT+COOL-hue):FIELD+hue;}            // checks
            case 3:{int a=mod((int)Math.floor(x/c),12),b=(int)(Y/c);int z=Math.min(a,11-a);return b/2<z-0&&b/2>=z-2?EDGE+hue:b/2<z?ACCENT+COOL-hue:FIELD+COOL-hue;}   // steps
            default:{double g=tri(u1*1.4);return v>g+.0?(v>g+.34?EDGE+COOL-hue:ACCENT+hue):FIELD+hue;}                                             // flames
        }
    }
}
