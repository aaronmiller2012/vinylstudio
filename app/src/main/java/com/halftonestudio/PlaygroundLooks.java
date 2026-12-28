package com.halftonestudio;

/** Build 597: bracelet, kaleidoscope, paint, disco and playground looks. Original patterns in the manner of each craft. */
final class PlaygroundLooks extends FlowPatternLooks {
    /** Colour of each role, bottom to top; the last is the ink. Pairs of like tone as in {@link MandalaLooks}. */
    static final int[][] COLORS={
        {0xfffaf0,0xffd82c,0x98ecf4,0xff803c,0x18b4d8,0xec2070,0x5c30c4,0x180a3c},
        {0xfffae8,0xffdc34,0xb0f49c,0xff7844,0x2cc070,0xe41c60,0x3038c0,0x120c38},
        {0xfff8f0,0xffcc50,0xa8f0e4,0xff7090,0x1cbcb8,0xd81c90,0x4038cc,0x160a3c},
        {0xfffbe4,0xffdc20,0x90f0e8,0xff7c30,0x10b4c8,0xf01864,0x5c24c0,0x100830},
        {0xfff8e8,0xffd434,0xa4f0b8,0xff6c44,0x14b894,0xd81878,0x4030c4,0x140a38},
        {0xfffaf0,0xffc83c,0xb0e8ff,0xff7070,0x2ca8f0,0xe01c84,0x5c28c0,0x180a40},
        {0xfffcf4,0xffd83c,0x98f0ec,0xff7c50,0x14b0d0,0xe82478,0x4430c0,0x100c3c},
        {0xfffce8,0xffe424,0xa0f4b4,0xff8424,0x14bc8c,0xf01c58,0x3838d4,0x140a38},
        {0xfffaf0,0xffd430,0xa8ecf4,0xff7840,0x20a8e0,0xe41c5c,0x5c2cb8,0x140c38},
        {0xfffcec,0xffe030,0x9cf4f0,0xff7c3c,0x0cb8dc,0xf41c94,0x6024d4,0x100830},
        {0xfff8f4,0xffd848,0xa8e8ff,0xff78b0,0x30a8f4,0xd420a0,0x5030d0,0x120838},
        {0xfff8dc,0xffcc28,0x98ece0,0xff7424,0x14b4b0,0xe81c5c,0x5428b0,0x180a34},
        {0xfffaec,0xffd440,0xa4f0d0,0xff7c48,0x18b8a8,0xe82464,0x3c40c8,0x120e3c},
        {0xfffbe8,0xffdc2c,0xb0f4a8,0xff7834,0x28bc78,0xec1c6c,0x3834c4,0x100c38},
        {0xfffae8,0xffd824,0xa0ecf8,0xff7c2c,0x18a8e4,0xe81c4c,0x3c2cb8,0x100a34}};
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
    PlaygroundLooks(int[] src,int sw,int sh,SignatureStylesEngine.Options o){super(src,sw,sh,o);}
    @Override void draw(){
        Pattern p;switch(look(o.kind)){
            case 0:p=this::braceletChevrons;break;
            case 1:p=this::braceletDiamonds;break;
            case 2:p=this::braceletWaves;break;
            case 3:p=this::kaleidoscopeGlass;break;
            case 4:p=this::kaleidoscopeStars;break;
            case 5:p=this::kaleidoscopeBloom;break;
            case 6:p=this::paintPour;break;
            case 7:p=this::spinArt;break;
            case 8:p=this::squeegeePull;break;
            case 9:p=this::discoFloor;break;
            case 10:p=this::discoBall;break;
            case 11:p=this::rollerRink;break;
            case 12:p=this::stackedArches;break;
            case 13:p=this::rainbowTracks;break;
            default:p=this::tangram;
        }
        paint(o.widthMm*.5,heightMm*.5,p);
    }

    /** Eight clearly different colours in a lively order. */
    private static final int[] VIVID={ACCENT,FIELD,EDGE+COOL,SECOND,ACCENT+COOL,LINE,EDGE,FIELD+COOL};
    static int cellOf(double v,double c){return (int)Math.floor(v/c);}
    static int vivid(int k){return VIVID[mod(k,8)];}
    /** Outline of a ring of n round petals between two radii. */
    static double petals(double t,int n,double in,double out){double u=Math.abs(frac(t*n)-.5)*2;return in+(out-in)*Math.sqrt(1-u*u*.96);}

    // ------------------------------------------------------------ friendship bracelets
    /** Knots along a slanting thread: a scalloped offset. */
    double knot(double X,double c){return c*.42*Math.abs(Math.sin(Math.PI*X/c));}
    int braceletChevrons(double x,double y,int i){
        double c=Math.max(5.4*P,1.7*(line+slit)),w=9*c,g=Math.max(line*1.2,1.6*P);int a=cellOf(x,w);double X=x-(a+.5)*w;if(w*.5-Math.abs(X)<g*.5)return LINE;
        double v=(((a&1)==0?y:-y)+Math.abs(X)*1.05+knot(X,c))/(c*1.5);return vivid((int)Math.floor(v)+a*3);
    }
    int braceletDiamonds(double x,double y,int i){
        double c=Math.max(5.4*P,1.7*(line+slit)),w=10*c,H=w*1.05,g=Math.max(line*1.2,1.6*P);int a=cellOf(x,w);double X=Math.abs(x-(a+.5)*w);if(w*.5-X<g*.5)return LINE;double y0=y+(a&1)*H*.5;int b=cellOf(y0,H);double Y=Math.abs(y0-(b+.5)*H),d=(X+Y+knot(X,c)*.8)/(c*1.35);
        return vivid((int)Math.floor(d)*3+(a&1)*4+1);
    }
    int braceletWaves(double x,double y,int i){
        double c=Math.max(5.4*P,1.7*(line+slit)),w=11*c,g=Math.max(line*1.2,1.6*P),L=w*1.9;int a=cellOf(x,w);double X=x-(a+.5)*w;if(w*.5-Math.abs(X)<g*.5)return LINE;
        // threads snake from side to side
        double v=(X+w*.30*Math.sin(2*Math.PI*y/L+a*1.7)+knot(y,c)*.7)/(c*1.45);return vivid((int)Math.floor(v)+a*2+16);
    }

    // ------------------------------------------------------------ kaleidoscopes
    /** Folds the plane into one wedge of a mirror tube with n mirrors. */
    static double[] fold(double x,double y,int n){double r=Math.hypot(x,y),s=Math.PI/n,t=Math.abs(Math.atan2(y,x)),k=Math.floor(t/s);t-=k*s;if(((int)k&1)!=0)t=s-t;return new double[]{r*Math.cos(t),r*Math.sin(t)};}
    int kaleidoscopeGlass(double x,double y,int i){
        double T=Math.max(118*P,36*(line+slit));double[] h=hex(x,y,T),f=fold(h[0],h[1],6);double p=Math.max(18.5*P,5.6*(line+slit));double[] c=cells(f[0]+p*.3,f[1]+p*.35,p,.95,541);if(c[0]<Math.max(line*.55,.8*P))return LINE;return vivid((int)(hash((int)c[1],(int)c[2],543)*8)+((int)c[1]))==LINE?SECOND:vivid((int)(hash((int)c[1],(int)c[2],543)*8)+((int)c[1]));
    }
    int kaleidoscopeStars(double x,double y,int i){
        double p=Math.max(98*P,30*(line+slit));double[] h=hex(x,y,p),f=fold(h[0],h[1],6);double X=f[0]/p,Y=f[1]/p;int o=mod((int)h[3],2)*3;
        // two sets of straight cuts cross in the wedge
        int a=(int)Math.floor((X*.80+Y*1.25)*7.6),b=(int)Math.floor((X*1.02-Y*1.15)*5.4);return vivid(a*3+b*5+o);
    }
    int kaleidoscopeBloom(double x,double y,int i){
        double[] f=fold(x,y,6);double q=Math.max(58*P,18*(line+slit)),X=f[0],Y=f[1];int k=0;
        // rings of circles grow out of the middle and mix where they meet
        for(int j=0;j<7;j++){double d=Math.hypot(X-j*q*.62,Y-((j&1)==0?0:q*.36))/(q*.52);if(d<1)k+=d<.36?5:d<.68?2:1;}return vivid(k+(int)(Math.hypot(X,Y)/(q*1.24))*2);
    }

    // ------------------------------------------------------------ splashed paint
    int paintPour(double x,double y,int i){
        double p=Math.max(44*P,14*(line+slit)),X=x+8*P*Math.sin(y/(17*P))+5*P*Math.sin(x/(23*P)+2),Y=y+8*P*Math.sin(x/(19*P)+1)+4*P*Math.sin(y/(13*P));double[] c=cells(X,Y,p,.95,551);double b=Math.max(line+slit*.3,2.7*P),e=c[0];int o=(int)(hash((int)c[1],(int)c[2],553)*8);
        // cells of colour push the pale paint into lacing
        if(e<b*.6)return FIELD;double R=p*(.17+.20*hash((int)c[1],(int)c[2],554)),d=c[5];int v=d<R*.45?vivid(o+5):d<R?vivid(o+2):vivid(o);if(d>=R&&d<R+b*.8)return FIELD+COOL;return v==FIELD?LINE:v;
    }
    int spinArt(double x,double y,int i){
        double Y=y+heightMm*.04,r=Math.hypot(x,Y),t=turn(x,Y)+r/(900*P)+.5;int n=30;double R=31*P;
        // paint thrown outwards in pointed streaks
        double z=frac(t)*n;int k=(int)z;double u=1-Math.abs(frac(z)-.5)*2;int c=0;for(int j=1;j<9;j++){double len=R*j*(.62+.50*hash(k,j,561))+R*.85*u;if(r>len)c=j;}return vivid(c*3+1);
    }
    int squeegeePull(double x,double y,int i){
        double h=Math.max(8.5*P,2.6*(line+slit)),Y=y+3*P*Math.sin(x/(30*P));int b=cellOf(Y,h);double L=(46+50*hash(b,1,571))*P,v=(x+hash(b,2,571)*L*3+4*P*Math.sin(Y/(2.6*P)))/L;int k=(int)Math.floor(v);
        // wet colours dragged sideways in long slabs; broad areas share a colour
        double s=(x+hash(b,2,571)*60*P)/(95*P)+b*.13;return hash(b,k,573)<.45?vivid((int)Math.floor(s)*3+(b>>2)):vivid((int)(hash(b,k,574)*8));
    }

    // ------------------------------------------------------------ disco
    int discoFloor(double x,double y,int i){
        double p=Math.max(33*P,10*(line+slit));int a=cellOf(x,p),b=cellOf(y,p);double d=Math.max(Math.abs(x/p-a-.5),Math.abs(y/p-b-.5)),e=wide(1)/p;int k=mod(a*3+b*5+(a*b&1)*2,8);
        // lit squares set in squares
        if(d>.5-e*.55)return LINE;return d<.13?FIELD:d<.27?vivid(k+3)==LINE?ACCENT:vivid(k+3):vivid(k)==LINE?SECOND+COOL:vivid(k);
    }
    int discoBall(double x,double y,int i){
        double R=Math.min(o.widthMm,heightMm)*.47,X=x/R,Y=y/R,r=Math.hypot(X,Y),e=line*.5/R;
        if(r<1){double la=Math.asin(Y),lo=Math.asin(Math.max(-1,Math.min(1,X/Math.max(1e-6,Math.cos(la))))),q=.225;int b=(int)Math.floor(la/q+.5);double w=q/Math.max(.35,Math.cos(b*q)),f=lo/w+(b&1)*.5,g=la/q+.5;int a=(int)Math.floor(f);
            // mirrors turn away towards the rim of the ball
            if(1-r<e*2.4)return LINE;double dx=Math.min(frac(f),1-frac(f))*w*Math.cos(la)*Math.cos(lo),dy=Math.min(frac(g),1-frac(g))*q*Math.cos(la);if(Math.min(dx,dy)<e)return LINE;int v=vivid((int)(hash(a,b,581)*8));return v==LINE?FIELD:v;}
        double z=turn(X,Y)*20;int k=(int)Math.floor(z);if(r>1.16&&r<1.24)return FIELD;return vivid(mod(k,20)*(r<1.2?3:5)+1);
    }
    int rollerRink(double x,double y,int i){
        double s=Math.max(5.2*P,line+slit+.3),L=150*P,H=92*P;int[][] q={{LINE,ACCENT,FIELD,SECOND,EDGE,LINE},{LINE,ACCENT+COOL,FIELD+COOL,EDGE+COOL,SECOND+COOL,LINE}};
        // two families of striped ribbons swoop over each other
        for(int j=0;j<2;j++){double f=2*Math.PI*x/L*(j==0?1:.8)+j*2.4,am=H*(j==0?.34:.42),sl=am*2*Math.PI/L*(j==0?1:.8)*Math.cos(f),v=(y+(j==0?1:-1)*(am*Math.sin(f))+(j*.5+.1)*H),c=(v-Math.floor(v/H)*H)/Math.sqrt(1+sl*sl);if(c<6*s)return q[j][(int)(c/s)];}
        return EDGE+COOL;
    }

    // ------------------------------------------------------------ playground
    int stackedArches(double x,double y,int i){
        double w=Math.max(50*P,15*(line+slit)),H=w*.92;int r=cellOf(y,H);double x0=x+(r&1)*w*.5;int a=cellOf(x0,w);double X=x0-(a+.5)*w,Y=y-r*H-w*.5,d=Y<0?Math.hypot(X,Y):Math.abs(X);int o=mod(a*3+r*5,8);
        // arch within arch, like stacking toys
        double b=w*.5/4.6,k=(w*.5-d)/b;if(k<0)return LINE+(r&1)*COOL;int n=(int)k;return n>=4?FIELD:n==1?FIELD+(o&1)*COOL:vivid(o+n*3)==LINE?EDGE:vivid(o+n*3);
    }
    int rainbowTracks(double x,double y,int i){
        double p=Math.max(50*P,15*(line+slit));int a=cellOf(x,p),b=cellOf(y,p);double X=x/p-a,Y=y/p-b;if(hash(a,b,591)<.5)X=1-X;boolean near=X+Y<1;double r=near?Math.hypot(X,Y):Math.hypot(1-X,1-Y),z=Math.abs(r-.5);
        // broad striped tracks curve from tile to tile
        int[] q={ACCENT,FIELD,EDGE+COOL,LINE};int k=(int)((z+.034)/.082);return k<4?q[k]:SECOND+COOL;
    }
    int tangram(double x,double y,int i){
        double p=Math.max(70*P,21*(line+slit)),e=wide(1)*.55/p;int a=cellOf(x,p),b=cellOf(y,p),t=(int)(hash(a,b,601)*4),o=(int)(hash(a,b,602)*8);double X=x/p-a,Y=y/p-b;for(int k=0;k<t;k++){double q=X;X=1-Y;Y=q;}
        // the seven pieces of the old puzzle, turned from square to square
        double s=X+Y,d=X-Y,m=Math.min(Math.min(X,1-X),Math.min(Y,1-Y)),z=.70711;int n;m=Math.min(m,Math.abs(s-1)*z);if(s<1){m=Math.min(m,Math.abs(d)*z);n=d<0?0:1;}else{m=Math.min(m,Math.abs(s-1.5)*z);if(s>1.5)n=2;else if(d>0){m=Math.min(m,Math.min(d,Math.abs(d-.5))*z);n=d<.5?3:4;}else{double l=d+.5-(s-1);m=Math.min(m,Math.min(-d*z,Math.abs(l)*.5));n=l<0?5:6;}}
        if(m<e)return LINE;int v=vivid(o+n);return v==LINE?SECOND:v;
    }
}
