package com.halftonestudio;

/** Build 597: rangoli, candy, carnival, sky and tropical leaf looks. Original patterns in the manner of each craft. */
final class FestivalLooks extends FlowPatternLooks {
    /** Colour of each role, bottom to top; the last is the ink. Pairs of like tone as in {@link MandalaLooks}. */
    static final int[][] COLORS={
        {0xfff8dc,0xffd21c,0x9cf0c8,0xff7a1c,0x10b8a0,0xe8186c,0x6c28b8,0x1c0838},
        {0xfff6d4,0xffc814,0xffa0d4,0xff6c20,0xe83ca0,0xd41840,0x5c20b0,0x180a38},
        {0xfffbe8,0xffdc28,0x8cecf0,0xff8428,0x0cb0c8,0xf01c5c,0x3c30c0,0x100c3c},
        {0xfffafc,0xffc0dc,0xb0f0e0,0xff70a8,0x28c8b8,0xf01860,0x5c38d0,0x200c40},
        {0xfffaf4,0xffd0e0,0xb8f4b4,0xff6c94,0x34c468,0xe0142c,0x0c8080,0x280824},
        {0xfffcf0,0xffe03c,0xa4ecff,0xff8838,0x1cb4f0,0xf0207c,0x6830d0,0x180c3c},
        {0xfff8e4,0xffd020,0xa8f0b0,0xff8420,0x18b870,0xe01c50,0x5024b0,0x160a30},
        {0xfff8e0,0xffd030,0xa0ecf0,0xff7c28,0x14b0c4,0xe41838,0x2838b8,0x100a34},
        {0xfffae0,0xffe020,0xa4f4c0,0xff8c1c,0x10bc9c,0xf41c80,0x7824c8,0x1c0838},
        {0xfff8d8,0xffd824,0x98f0ec,0xff7430,0x18b0e0,0xf01c74,0x5028c8,0x0c0830},
        {0xf4fff0,0xf0f47c,0x90f8d0,0xfc88c0,0x18ccb0,0xc42cc0,0x3444d0,0x0a0c3c},
        {0xfff4d0,0xffcc30,0xffb0c0,0xff7c2c,0xe05cb0,0xe02c50,0x6c30b4,0x1c0c40},
        {0xfcfce0,0xf4e838,0xa0f4c4,0xff9030,0x14c090,0xe81c70,0x0c6c98,0x081c38},
        {0xfff8d4,0xffd820,0xb4f078,0xff7c24,0x30b850,0xe01c4c,0x0c7470,0x180c2c},
        {0xfafcd8,0xfce040,0x98f0a0,0xff8848,0x10b884,0xe42880,0x1450b0,0x0a1238}};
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
    FestivalLooks(int[] src,int sw,int sh,SignatureStylesEngine.Options o){super(src,sw,sh,o);}
    @Override void draw(){
        Pattern p;switch(look(o.kind)){
            case 0:p=this::rangoliPetals;break;
            case 1:p=this::rangoliStars;break;
            case 2:p=this::kolamLoops;break;
            case 3:p=this::lollipopSwirl;break;
            case 4:p=this::ribbonCandy;break;
            case 5:p=this::candySticks;break;
            case 6:p=this::harlequin;break;
            case 7:p=this::bigTop;break;
            case 8:p=this::pinataFringe;break;
            case 9:p=this::fireworkBursts;break;
            case 10:p=this::auroraCurtains;break;
            case 11:p=this::sunsetDunes;break;
            case 12:p=this::fanPalm;break;
            case 13:p=this::crotonLeaves;break;
            default:p=this::bananaLeaf;
        }
        paint(o.widthMm*.5,heightMm*.5,p);
    }

    /** Eight clearly different colours in a lively order. */
    private static final int[] VIVID={ACCENT,FIELD,EDGE+COOL,SECOND,ACCENT+COOL,LINE,EDGE,FIELD+COOL};
    static int cellOf(double v,double c){return (int)Math.floor(v/c);}
    static int vivid(int k){return VIVID[mod(k,8)];}
    /** Outline of a ring of n round petals between two radii. */
    static double petals(double t,int n,double in,double out){double u=Math.abs(frac(t*n)-.5)*2;return in+(out-in)*Math.sqrt(1-u*u*.96);}

    // ------------------------------------------------------------ rangoli
    int rangoliPetals(double x,double y,int i){
        double p=Math.max(88*P,27*(line+slit));double[] c=hex(x,y,p);double r=Math.hypot(c[0],c[1])/p,t=turn(c[0],c[1]),e=wide(.8)/p;int hue=mod((int)c[3],2)*COOL;
        // three rings of petals, each peeping out behind the one before
        if(r<.055)return FIELD+hue;double a=petals(t,6,.10,.165),b=petals(t+1/12.,6,.19,.285),d=petals(t,12,.33,.415);if(r<a)return a-r<e?LINE:ACCENT+COOL-hue;
        if(r<b)return b-r<e?LINE:b-r<e+.05?FIELD+hue:ACCENT+hue;if(r<d)return d-r<e?LINE:d-r<e+.045?FIELD+COOL-hue:EDGE+COOL-hue;
        return r<.485?SECOND+hue:LINE+COOL-hue;
    }
    int rangoliStars(double x,double y,int i){
        double p=Math.max(84*P,26*(line+slit));int a=(int)Math.floor(x/p+.5),b=(int)Math.floor(y/p+.5);double X=Math.abs(x-a*p)/p,Y=Math.abs(y-b*p)/p,g=Math.max(X,Y),h=(X+Y)*.70711,s=Math.min(g,h);int o=(a+b&1)*4;
        // one eight-pointed star inside another, a new colour at every step
        if(s>.355){double k=Math.hypot(.5-X,.5-Y);return k<.075?FIELD:k<.135?ACCENT+COOL:LINE+o/4*COOL;}
        int k=(int)(s/.059);if(k<2)return Math.hypot(X,Y)<.07?FIELD:vivid(o+4);return vivid(o+k-2);
    }
    int kolamLoops(double x,double y,int i){
        double g=Math.max(30*P,9*(line+slit)),u=(x+y)*.70711/g,v=(y-x)*.70711/g,a=u-.21*Math.sin(Math.PI*v)*Math.cos(Math.PI*u),b=v-.21*Math.sin(Math.PI*u)*Math.cos(Math.PI*v),band=Math.max(line*.8,1.5*P)/g;int A=(int)Math.floor(a),B=(int)Math.floor(b);
        // one unbroken line loops around every dot
        double da=Math.min(frac(a),1-frac(a)),db=Math.min(frac(b),1-frac(b));if(Math.min(da,db)<band)return FIELD;int k=mod(A+2*B,5);double r=Math.hypot(frac(a)-.5,frac(b)-.5);
        int[] q={ACCENT,EDGE+COOL,SECOND,ACCENT+COOL,EDGE};return r<.13?FIELD:r<.26?q[mod(k+2,5)]:q[k];
    }

    // ------------------------------------------------------------ candy shop
    int lollipopSwirl(double x,double y,int i){
        double p=Math.max(66*P,20*(line+slit));double[] c=hex(x,y,p);double r=Math.hypot(c[0],c[1])/p,t=turn(c[0],c[1]),e=wide(.9)/p;int o=mod((int)c[2]*3+(int)c[3],4),hue=(o&1)*COOL;
        if(r<.475){if(r>.475-e)return LINE;if(r<.06)return FIELD;double s=frac(t*2+r*(o<2?3.1:-3.1))*4;int k=(int)s;return k==1||k==3?FIELD+hue:k==0?ACCENT+hue:EDGE+COOL-hue;}return SECOND+COOL-hue;
    }
    int ribbonCandy(double x,double y,int i){
        double w=Math.max(40*P,12*(line+slit)),s=Math.max(6.2*P,line+slit+.4);int a=cellOf(x,w);double f=frac(x/w),v=(y+(a&1)*0-w*.85*Math.sqrt(Math.max(0,1-Math.pow(2*f-1,2)*.97)))/s;
        // glossy folds stand side by side, striped along the ribbon
        if(Math.min(f,1-f)*w<line*.5)return LINE;int k=(int)Math.floor(v);return vivid(k+a*3);
    }
    int candySticks(double x,double y,int i){
        double w=Math.max(21*P,6.5*(line+slit)),e=line*.55;int a=cellOf(x,w);double X=2*frac(x/w)-1;if((1-Math.abs(X))*w*.5<e)return LINE;
        double s=w*(.62+.30*hash(a,1,511)),v=(y+((a&1)==0?1:-1)*Math.asin(X)*w*.62)/s+hash(a,2,511)*5;int n=(int)Math.floor(v*2),k=mod(n,6),o=mod(a*3,8);
        return (k&1)==1?FIELD+(a&1)*COOL:vivid(o+k)==LINE?EDGE:(vivid(o+k)&7)==FIELD?SECOND+COOL:vivid(o+k);
    }

    // ------------------------------------------------------------ carnival
    int harlequin(double x,double y,int i){
        double w=Math.max(34*P,11*(line+slit)),h=w*1.75,u=x/w+y/h,v=x/w-y/h,e=wide(1.1)/w;int a=(int)Math.floor(u),b=(int)Math.floor(v);double d=Math.min(Math.min(frac(u),1-frac(u)),Math.min(frac(v),1-frac(v)));int k=mod(a+3*b,7);
        // long diamonds in costume colours, each with a second one inside
        if(d<e)return FIELD;int[] q={ACCENT,EDGE+COOL,SECOND,LINE,ACCENT+COOL,EDGE,SECOND+COOL};return d>.30?q[mod(k+3,7)]:q[k];
    }
    int bigTop(double x,double y,int i){
        double w=Math.max(82*P,25*(line+slit)),H=w*.80;int r=cellOf(y,H);double Y=(y-r*H)/H,x0=x+(r&1)*w*.5;int s=(int)Math.floor(x0/w+.5),hue=(r&1)*COOL;double X=(x0-s*w)/w,e=wide(.8)/w;
        // striped canvas falls from the peak to a scalloped edge
        double roof=.5*Math.pow(Math.max(0,(Y-.05)/.67),.72);if(Y<.72){if(Math.abs(X)>roof||Y<.05)return Math.abs(X)<roof+e*1.4&&Y>.03?FIELD+hue:EDGE+COOL-hue;double t=X/Math.max(.02,roof);int k=(int)Math.floor(t*3.5+.5);return Math.abs(t)>1-e/Math.max(.03,roof)?LINE:(k&1)==0?ACCENT+hue:FIELD+hue;}
        double f=X*8,u=Math.abs(frac(f)-.5)*2;int k=(int)Math.floor(f);if(Y<.76)return LINE;return Y<.80+.13*Math.sqrt(1-u*u*.96)?(k&1)==0?SECOND+hue:ACCENT+COOL-hue:LINE+COOL-hue;
    }
    int pinataFringe(double x,double y,int i){
        double h=Math.max(20*P,6.2*(line+slit)),w=Math.max(8.6*P,2.5*(line+slit)),ed=line*.55;int j0=cellOf(y,h);
        // each row of cut paper hangs over the row below
        for(int j=j0-1;j<=j0;j++){double Y=y-j*h,sway=2.2*P*Math.sin(Y/h*2.4+j),f=frac((x+sway)/w+(j&1)*.5),u=Math.abs(f-.5)*2,end=h*(1+.34*Math.sqrt(1-u*u*.96));if(Y>=end)continue;
            if(end-Y<ed*1.3||Y>h*.50&&(1-u)*w*.5<ed)return LINE;return vivid(j*3+(j>>2))==LINE?SECOND:vivid(j*3+(j>>2));}
        return LINE;
    }

    // ------------------------------------------------------------ bright skies
    int fireworkBursts(double x,double y,int i){
        double p=Math.max(92*P,28*(line+slit));double[] c=hex(x,y,p);double r=Math.hypot(c[0],c[1])/p,t=turn(c[0],c[1]);int o=mod((int)c[2]*2+(int)c[3],3);int[][] q={{FIELD,ACCENT,EDGE},{FIELD+COOL,ACCENT+COOL,EDGE+COOL},{FIELD,SECOND+COOL,ACCENT}};
        // rays widen outwards and end in sparks; short rays fill the gaps
        if(r<.05)return FIELD;double u=Math.abs(frac(t*12)-.5)*2,v=1-u,side=r*Math.sin(Math.min(1.5,u*Math.PI/12)),gap=r*Math.sin(v*Math.PI/12);
        if(Math.hypot(r-.435,side)<.036)return q[o][0];if(r<.375&&side<.006+r*.085)return r<.16?q[o][0]:r<.27?q[o][1]:q[o][2];if(r>.20&&r<.50&&gap<.040*Math.sin(Math.PI*(r-.20)/.30))return q[mod(o+1,3)][1];return LINE+(o==1?0:COOL);
    }
    int auroraCurtains(double x,double y,int i){
        double w=Math.max(15*P,4.6*(line+slit)),L=84*P,s=(x+20*P*Math.sin(y/(46*P))+9*P*Math.sin(y/(21*P)+1.3))/w;int k=(int)Math.floor(s);double f=Math.abs(frac(s)-.5)*2;
        // hanging folds of light change colour in long points
        double v=(y+hash(k,3,521)*L-f*w*1.5)/(L*.36);return vivid((int)Math.floor(v)+k*3);
    }
    int sunsetDunes(double x,double y,int i){
        double h=Math.max(19*P,6*(line+slit)),b=Math.max(line+slit*.5,3.2*P);int j0=cellOf(y,h);
        // near ridges cover the far ones; every ridge carries a lit crest
        for(int j=j0+2;j>=j0-2;j--){double top=j*h+h*.95*Math.sin(x/((34+22*hash(j,1,531))*P)+hash(j,2,531)*6.3)+h*.30*Math.sin(x/(15*P)+j*2.1),Y=y-top;if(Y<0)continue;return Y<b?FIELD+(j&1)*COOL:Y<2*b?vivid(j*3+1)==FIELD?SECOND:vivid(j*3+1):vivid(j*3)==FIELD?ACCENT:vivid(j*3);}
        return LINE;
    }

    // ------------------------------------------------------------ tropical leaves
    int fanPalm(double x,double y,int i){
        double w=Math.max(74*P,23*(line+slit)),h=w*.46,ed=wide(.8);int j0=(int)Math.floor(y/h);
        for(int j=j0+3;j>=j0-1;j--){double off=(j&1)*w*.5;int s=(int)Math.floor((x-off)/w+.5);double X=x-off-s*w,V=j*h-y,d=Math.hypot(X,V),t=Math.atan2(X,V)/2.0;if(Math.abs(t)>=1)continue;double z=t*5.5+5.5,u=Math.abs(frac(z)-.5)*2,R=w*(.60-.10*t*t)*(1-.20*u);if(d>R)continue;
            // pleated fans of pointed blades
            int k=(int)Math.floor(z),hue=mod(j,2)*COOL;if(d<w*.075)return FIELD+hue;if(R-d<ed||d*(1-u)*.18<ed*.42&&d>w*.2)return LINE;return (k&1)==0?mod(j,4)<2?ACCENT+hue:EDGE+hue:frac(z)<.5?SECOND+hue:FIELD+hue;}
        return LINE+COOL;
    }
    int crotonLeaves(double x,double y,int i){
        double w=Math.max(60*P,19*(line+slit)),H=w*1.55,S=Math.cos(2*Math.PI*x/w)+Math.cos(2*Math.PI*y/H),e=wide(.9);int hue=0;double X=x,Y=y;if(S<0){X+=w*.5;S=-S;hue=COOL;}
        int a=(int)Math.floor(X/w+.5),b=(int)Math.floor(Y/H+.5);double U=X-a*w,V=Y-b*H;if(Math.abs(U)>w*.25+(.25-Math.abs(V)/H)*w||false){a=(int)Math.floor(X/w);b=(int)Math.floor(Y/H);U=X-(a+.5)*w;V=Y-(b+.5)*H;}
        // painted leaves with a pale midrib and slanting veins
        double g=S*w*.16;if(g<e)return LINE;if(Math.abs(U)<e*.75&&V>-H*.33)return FIELD+hue;double v=(V+Math.abs(U)*1.05)/(w*.20);int k=(int)Math.floor(v),o=mod(a+b*2,3);if(frac(v)<.30)return FIELD+hue;
        return o==0?U<0?ACCENT+hue:EDGE+hue:o==1?U<0?SECOND+COOL-hue:ACCENT+COOL-hue:(k&1)==0?EDGE+hue:ACCENT+hue;
    }
    int bananaLeaf(double x,double y,int i){
        double w=Math.max(72*P,22*(line+slit)),s=Math.max(8.4*P,2.4*(line+slit)),x0=x+9*P*Math.sin(y/(40*P));int a=cellOf(x0,w);double X=x0-(a+.5)*w,m=Math.abs(X),e=wide(1);int d=(a&1)==0?1:-1,hue=(a&1)*COOL;
        // broad blades sweep up from a thick midrib
        if(m<e)return FIELD+hue;if(m>w*.5-e*.6)return LINE;double v=(d*y+m*1.15-m*m/w*.9)/s;int k=mod((int)Math.floor(v)+(X<0?3:0),6);return k==0?FIELD+hue:k==1?ACCENT+hue:k==2?EDGE+hue:k==3?SECOND+COOL-hue:k==4?ACCENT+COOL-hue:LINE+hue;
    }
}
