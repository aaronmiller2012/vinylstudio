package com.halftonestudio;

/** Build 596: needlepoint, enamel, Art Nouveau, Vienna 1900 and tiling looks. Original patterns in the manner of each craft. */
final class OrnamentLooks extends FlowPatternLooks {
    /** Colour of each role, bottom to top; the last is the ink. Pairs of like tone as in {@link MandalaLooks}. */
    static final int[][] COLORS={
        {0xfff1d8,0xffc766,0xf4b6a6,0xf0803a,0xc9708a,0xb02a36,0x5c2a6a,0x1c0d28},
        {0xfdf3dc,0xf4cd72,0xa8dccb,0xe58d42,0x4aa392,0xa83248,0x22587c,0x101a34},
        {0xfff2e0,0xffcf80,0xb9d4ee,0xf08a5c,0x5f8fd0,0xb52c58,0x33409a,0x140f34},
        {0xfbe7a6,0xf3c14a,0x9fe0d6,0xe8683c,0x22a4a8,0xb81f3a,0x1a4da6,0x0c1846},
        {0xfff7e8,0xffd23c,0x9ee6ee,0xff7a4a,0x24b0c4,0xd61f5c,0x3040b8,0x120e3c},
        {0xfff6ea,0xffc37a,0xa6ecdf,0xff7f66,0x2bb3ac,0xc42a7a,0x2a4fb6,0x130f3e},
        {0xfbf1d6,0xeec873,0xb8d8b4,0xdc8a48,0x5c9f82,0x9c3a42,0x1f5a5c,0x121c26},
        {0xfdf2da,0xf5c468,0xa9d8d0,0xe5823e,0x3f9c98,0xa5303a,0x1f4f72,0x11131f},
        {0xfcf2d8,0xf2cc78,0xa4dcc8,0xde8a50,0x3a9c8c,0x98385a,0x22507a,0x121a30},
        {0xfbf5e4,0xf1cf7a,0xc4d4cc,0xd99a3c,0x7c9c94,0xa23a2c,0x2f4a5c,0x14141c},
        {0xfff3c8,0xffd257,0xd8c58a,0xe8a22c,0xa08a50,0x9c4a22,0x4a4a6a,0x1c1420},
        {0xfdf5e2,0xf6cc66,0xb4dcd8,0xe8823a,0x3c9ca4,0xb02c3c,0x24507c,0x121424},
        {0xfff5e0,0xffce58,0xa4e0e0,0xf78644,0x2ea4b0,0xc42850,0x2c479c,0x12103a},
        {0xfff4dc,0xffc94c,0xa8e4d4,0xfb7d4c,0x2ca89c,0xc8285c,0x30449c,0x120e36},
        {0xfff6e4,0xffcb5c,0xb0dcf4,0xf5824c,0x3c94cc,0xbc2a54,0x2c3c98,0x100e34}};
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
    OrnamentLooks(int[] src,int sw,int sh,SignatureStylesEngine.Options o){super(src,sw,sh,o);}
    @Override void draw(){
        Pattern p;switch(look(o.kind)){
            case 0:p=this::flameStitch;break;
            case 1:p=this::florentineWaves;break;
            case 2:p=this::needlepointDiamonds;break;
            case 3:p=this::cloisonne;break;
            case 4:p=this::millefiori;break;
            case 5:p=this::glassRibbons;break;
            case 6:p=this::whiplash;break;
            case 7:p=this::ironScrolls;break;
            case 8:p=this::nouveauArches;break;
            case 9:p=this::secessionSquares;break;
            case 10:p=this::goldSpirals;break;
            case 11:p=this::viennaChecks;break;
            case 12:p=this::penrose;break;
            case 13:pack();p=this::shrinkingCircles;break;
            default:p=this::curvedSpace;
        }
        paint(o.widthMm*.5,heightMm*.5,p);
    }

    static final int[] YARN={LINE,EDGE+COOL,ACCENT+COOL,FIELD+COOL,SECOND,ACCENT,EDGE,FIELD};

    // ------------------------------------------------------------ needlepoint
    int flameStitch(double x,double y,int i){
        double c=Math.max(2.6*P,line+.45);int k=cellOf(x+c/2,c);double h=tri(k/26.)*30+tri(k/13.+.25)*9;return YARN[mod((int)Math.floor((y/c*1.0+Math.rint(h))/4.2),8)];
    }
    int florentineWaves(double x,double y,int i){
        double c=Math.max(2.6*P,line+.45);int k=cellOf(x+c/2,c);double h=Math.rint(6.5*Math.sin(k*2*Math.PI/30)+3*Math.sin(k*4*Math.PI/30)),v=y/c+h;int b=(int)Math.floor(v/3.6);
        // every second group of waves is mirrored, which opens ovals between them
        double m=y/c-h;int g=mod((int)Math.floor(y/(c*29)),2);return YARN[mod(g==0?b:(int)Math.floor(m/3.6),8)];
    }
    int needlepointDiamonds(double x,double y,int i){
        double c=Math.max(2.6*P,line+.45);int k=cellOf(x+c/2,c),H=40,V=44;int s=cellOf(k+H/2,H);int m=Math.abs(mod(k+H/2,H)-H/2);double v=y/c+(s&1)*V/2.;int r=(int)Math.floor(v/V+.5);double n=Math.abs(Math.rint(v-r*V));
        int d=(int)((m+n)/3);int hue=mod(r+(s&1),2)*4;return d>=9?LINE:d==8?FIELD:YARN[mod(d+hue+1,8)];
    }
    static int cellOf(double v,double c){return (int)Math.floor(v/c);}

    // ------------------------------------------------------------ enamel and glass
    int cloisonne(double x,double y,int i){
        double p=Math.max(54*P,17*(line+slit)),wire=Math.max(line*.95,1.05*P);double[] c=hex(x,y,p);double r=Math.hypot(c[0],c[1]),t=turn(c[0],c[1]),g=tri(t*8+.5),R=p*(.27+.15*Math.pow(1-g,.6));int hue=mod((int)c[3],2)*COOL;
        if(r<p*.075)return FIELD+hue;if(r<p*.075+wire)return STRAP;if(r<p*.15)return EDGE+COOL-hue;if(r<p*.15+wire)return STRAP;
        if(r<R){double e=(R-r)*.85;if(e<wire)return STRAP;double side=g>.5?0:1,sp=(g)*Math.PI*r/8;if((1-g)*0+Math.abs(frac(t*8)-.0)<0)return LINE;
            double seam=Math.min(frac(t*8),1-frac(t*8))*2*Math.PI*r/8;if(seam<wire*.5)return STRAP;return e<wire+p*.05?SECOND+hue:e<wire+p*.10?ACCENT+hue:EDGE+hue;}
        // ground of small wire scrolls
        double q=Math.max(12.5*P,3.6*(line+slit));int b=(int)Math.floor(y/(q*.5)),best=0;for(int j=b+2;j>=b-1;j--){double off=(j&1)*q*.5,X=x-off-Math.floor((x-off)/q+.5)*q,d=Math.hypot(X,y-j*q*.5);if(d<q*.5)return d>q*.5-wire?STRAP:d>q*.5-wire-q*.17?ACCENT+COOL:LINE+COOL;}
        return LINE+COOL;
    }
    int millefiori(double x,double y,int i){
        double p=Math.max(27*P,8.5*(line+slit));double[] c=cells(x,y,p,.42,211);int a=(int)c[1],b=(int)c[2];double e=c[0];if(e<Math.max(line*.55,.6*P))return LINE;
        double r=c[5]/p,t=turn(c[3],c[4])+hash(a,b,212);int n=6+(int)(hash(a,b,213)*4),k=(int)(hash(a,b,214)*8);double w=tri(t*n);
        if(e<p*.075)return YARN[mod(k,8)]==LINE?FIELD:YARN[mod(k,8)];
        double z=r-.045*w;if(z<.085)return FIELD+(k&1)*COOL;if(z<.15)return LINE;
        double petals=.21+.13*w;if(r<petals)return YARN[mod(k+3,8)]==LINE?ACCENT:YARN[mod(k+3,8)];if(r<petals+Math.max(line,1.4*P)/p)return FIELD+((k>>1)&1)*COOL;
        return YARN[mod(k+5,8)]==FIELD?EDGE:YARN[mod(k+5,8)];
    }
    int glassRibbons(double x,double y,int i){
        double L=38*P,a=x/L+y/(95*P),v=(y+17*P*Math.sin(a)+6*P*Math.sin(a*2.3))/(19*P);int k=(int)Math.floor(v);double z=frac(v),ed=wide(.8)/(19*P);int hue=(k&1)*COOL;
        if(z<ed*1.3)return LINE;if(z<.17)return FIELD+hue;if(z>.86)return EDGE+hue;
        // canes twist inside every ribbon
        double w=(z-.17)/.69,s=frac(x/(26*P)+k*.37+.42*Math.asin(2*w-1)*((k&1)==0?1:-1)/1.5708);
        return s<.2?FIELD+hue:s<.46?ACCENT+hue:s<.6?SECOND+COOL-hue:EDGE+COOL-hue;
    }

    // ------------------------------------------------------------ Art Nouveau
    private static final int[] VINE={LINE,FIELD,SECOND,ACCENT,EDGE+COOL,FIELD+COOL,SECOND+COOL,ACCENT+COOL};
    int whiplash(double x,double y,int i){
        double W=o.widthMm,H=heightMm,v=(y+.35*x)/(12*P);
        for(int k=0;k<5;k++){double cx=(new double[]{-.36,.38,-.40,.36,.02}[k])*W,cy=(new double[]{-.36,-.24,.22,.40,-.52}[k])*H,X=x-cx,Y=y-cy,r=Math.hypot(X,Y),s=(k&1)==0?1:-1;
            if(r<7*P)return FIELD;if(r<7*P+wide(1))return LINE;if(r<13*P)return ACCENT;v+=s*16*turn(X,Y)+6.5*Math.log(r/(40*P));}
        return VINE[mod((int)Math.floor(v),8)];
    }
    int ironScrolls(double x,double y,int i){
        double p=Math.max(70*P,21*(line+slit)),q=p*.107,bar=Math.max(line*1.1,q*.40);int a=(int)Math.floor(x/p+.5),b=(int)Math.floor(y/p+.5);double X=Math.abs(x-a*p),Y=Math.abs(y-b*p);int hue=(a+b&1)*COOL;
        // four spirals mirrored about the middle, a collar where they meet
        double U=X-p*.25,V=Y-p*.25,r=Math.hypot(U,V),R=p*.235;
        if(r<R){double s=frac(r/q-turn(U,V)-.25);if(r<q*.62)return LINE;return s*q<bar?LINE:r<R*.55?ACCENT+hue:FIELD+hue;}
        if(r<R+bar*.55)return LINE;
        double d=X+Y;if(d<p*.13)return d<p*.13-bar?ACCENT+COOL-hue:LINE;
        double cx=p/2-X,cy=p/2-Y;if(cx+cy<p*.13)return cx+cy<p*.13-bar?SECOND+COOL:LINE;
        if(Math.min(X,Y)<bar*.5||Math.min(cx,cy)<bar*.5)return LINE;return EDGE+COOL-hue;
    }
    int nouveauArches(double x,double y,int i){
        double w=Math.max(41*P,12*(line+slit)),h=w*1.08,ed=wide(.85);int j0=(int)Math.floor(y/h);
        for(int j=j0+2;j>=j0-1;j--){double off=(j&1)*w*.5;int s=(int)Math.floor((x-off)/w+.5);double X=Math.abs(x-off-s*w)/(w*.5),Y=(y-j*h)/h+.62;
            // ogee arch: broad shoulders under a drawn-out tip
            if(Y<-.55)continue;double z=Math.min(1,(Y+.55)/1.15),half=Y>.6?1:Math.pow(Math.sin(z*Math.PI/2),.8)*(.86+.14*z)+0;double e=(half-X)*w*.5*.8;if(e<=0)continue;int hue=(j&1)*COOL;
            if(e<ed)return LINE;if(e<w*.055+ed)return FIELD+hue;if(e<w*.055+2*ed)return LINE;if(e<w*.13+ed)return ACCENT+hue;
            // an eye on a stem, with veins sweeping up to it
            double dx=X*w*.5,dy=(Y+.02)*h,d=Math.hypot(dx,dy*.72);if(d<w*.055)return LINE;if(d<w*.105)return FIELD+COOL-hue;if(d<w*.165)return EDGE+COOL-hue;if(d<w*.165+ed)return FIELD+hue;
            if(dy>0){double vv=dx/(w*.5)/(.25+.75*Math.min(1,dy/(h*.7)));return frac(vv*3.1+.18)<.36?FIELD+hue:SECOND+COOL-hue;}
            return SECOND+COOL-hue;}
        return LINE;
    }

    // ------------------------------------------------------------ Vienna 1900
    int secessionSquares(double x,double y,int i){
        double c=Math.max(2.9*P,line+.45);int A=16,a=cellOf(x,c),b=cellOf(y,c),s=cellOf(a,A),r=cellOf(b,A);a=mod(a,A);b=mod(b,A);int k=Math.min(Math.min(a,A-1-a),Math.min(b,A-1-b)),kind=mod(s+2*r,4),hue=(kind&1)*COOL;
        if(k==0)return LINE;if(k==1)return FIELD;
        switch(kind){
            case 0:return k==2?LINE:k==3?ACCENT:k==4?FIELD:k==5?LINE:ACCENT+COOL;
            case 1:return ((a-2)/2+(b-2)/2&1)==0?EDGE+COOL:FIELD+COOL;
            case 2:{int u=(a-2)%4,v=(b-2)%4;return u<3&&v<3?(u==1&&v==1?FIELD:EDGE):FIELD+COOL;}
            default:return k==2?SECOND+COOL:a==7||a==8||b==7||b==8?LINE:(a<8)==(b<8)?ACCENT:EDGE+COOL;}
    }
    int goldSpirals(double x,double y,int i){
        double p=Math.max(47*P,14*(line+slit));double[] c=cells(x,y,p,.5,221);int a=(int)c[1],b=(int)c[2];double r=c[5],R=p*.44,q=p*.128,s=hash(a,b,223)<.5?1:-1;int hue=hash(a,b,224)<.5?0:COOL;
        if(r<R&&c[0]>line*.6){double z=frac(r/q-s*turn(c[3],c[4]));if(r<q*.55)return LINE;return z<.5?FIELD:z<.78?ACCENT+hue:EDGE+hue;}
        // little gilded blocks fill the ground
        double m=Math.max(4.6*P,line+slit*1.2+.3);int u=cellOf(x,m),v=cellOf(y,m*1.6);double h=hash(u,v,225);return h<.24?ACCENT:h<.42?FIELD+COOL:h<.62?SECOND:h<.82?LINE:EDGE+COOL;
    }
    int viennaChecks(double x,double y,int i){
        double c=Math.max(3*P,line+.45);int A=34,a=cellOf(x,c),s=cellOf(a,A);a=mod(a,A);double Y=y+(s&1)*9*c;int b=cellOf(Y,c),hue=(s&1)*COOL;
        if(a<8)return (a/2+cellOf(b,2)&1)==0?LINE:FIELD;
        if(a<9)return ACCENT+hue;if(a<10)return FIELD+hue;
        if(a<20){double h=11*c,v=frac(Y/h),X=Math.abs(x/c-(cellOf(x,c)-a)-15)/5;double e=Math.sqrt(Math.max(0,1-Math.pow(2*v-1,2)))*.86;return X<e*.42?FIELD+hue:X<e?EDGE+COOL-hue:SECOND+hue;}
        if(a<21)return FIELD+hue;if(a<22)return LINE;
        if(a<30){double h=8*c,v=frac(Y/h),X=Math.abs(x/c-(cellOf(x,c)-a)-26)/4;return X<v?(((int)Math.floor(Y/h)&1)==0?ACCENT:EDGE+COOL):FIELD+COOL;}
        return a<31?LINE:a<33?ACCENT+COOL:FIELD;
    }

    // ------------------------------------------------------------ infinite tilings
    static final double PHI=(1+Math.sqrt(5))/2;
    int penrose(double x,double y,int i){
        double edge=Math.max(17*P,5.5*(line+slit)),need=Math.hypot(o.widthMm,heightMm)*.56,R=edge;int n=0;while(R<need){R*=PHI;n++;}
        double s=turn(x,y)*10;int k=(int)Math.floor(s);double a0=(k)*Math.PI/5,a1=(k+1)*Math.PI/5;if((k&1)!=0){double q=a0;a0=a1;a1=q;}
        double ax=0,ay=0,bx=R*Math.cos(a0),by=R*Math.sin(a0),cx=R*Math.cos(a1),cy=R*Math.sin(a1);int kind=0;
        for(int j=0;j<n;j++){
            if(kind==0){double px=ax+(bx-ax)/PHI,py=ay+(by-ay)/PHI;
                if(side(px,py,cx,cy,x,y)*side(px,py,cx,cy,bx,by)>=0){double tx=cx,ty=cy,ux=bx,uy=by;ax=tx;ay=ty;cx=ux;cy=uy;bx=px;by=py;}
                else{kind=1;double tx=ax,ty=ay;ax=px;ay=py;bx=cx;by=cy;cx=tx;cy=ty;}
            }else{double qx=bx+(ax-bx)/PHI,qy=by+(ay-by)/PHI,rx=bx+(cx-bx)/PHI,ry=by+(cy-by)/PHI;
                if(side(rx,ry,ax,ay,x,y)*side(rx,ry,ax,ay,cx,cy)>=0){double tx=cx,ty=cy,ux=ax,uy=ay;ax=rx;ay=ry;bx=tx;by=ty;cx=ux;cy=uy;}
                else if(side(qx,qy,rx,ry,x,y)*side(qx,qy,rx,ry,bx,by)>=0){double tx=bx,ty=by;ax=qx;ay=qy;bx=rx;by=ry;cx=tx;cy=ty;}
                else{kind=0;double tx=ax,ty=ay;ax=rx;ay=ry;bx=qx;by=qy;cx=tx;cy=ty;}}
        }
        double e=Math.min(Math.abs(side(ax,ay,bx,by,x,y))/Math.hypot(bx-ax,by-ay),Math.abs(side(ax,ay,cx,cy,x,y))/Math.hypot(cx-ax,cy-ay)),w=Math.max(line*.55,.6*P);if(e<w)return LINE;
        int dir=mod((int)Math.round(Math.atan2(cy-by,cx-bx)/(Math.PI/5)),5);double in=e-w,rim=Math.max(line,1.9*P);
        if(kind==0)return in<rim?FIELD+(dir&1)*COOL:dir<2?EDGE:dir<4?EDGE+COOL:ACCENT;
        return in<rim?SECOND+(dir&1)*COOL:in<2*rim?FIELD:dir<2?ACCENT+COOL:dir<4?ACCENT:EDGE+COOL;
    }
    static double side(double ax,double ay,double bx,double by,double x,double y){return (bx-ax)*(y-ay)-(by-ay)*(x-ax);}
    /** Nested circle packing: x, y, radius, depth; large first. */
    private double[][] circles;
    private void pack(){
        java.util.ArrayList<double[]> l=new java.util.ArrayList<>();fill(l,0,0,Math.hypot(o.widthMm,heightMm)*.53,.3,0);l.sort((a,b)->Double.compare(b[2],a[2]));circles=l.toArray(new double[0][]);
    }
    private void fill(java.util.ArrayList<double[]> l,double x,double y,double R,double a,int depth){
        l.add(new double[]{x,y,R,depth});if(R<30*P||R<9*(line+slit))return;double r=R*(2*Math.sqrt(3)-3),d=R-r;double[][] t=new double[4][];t[0]=new double[]{-1/R,-x/R,-y/R};
        for(int k=0;k<3;k++){double u=x+d*Math.cos(a+k*2*Math.PI/3),v=y+d*Math.sin(a+k*2*Math.PI/3);t[k+1]=new double[]{1/r,u/r,v/r};fill(l,u,v,r,a+.5,depth+1);}
        for(int k=0;k<4;k++)gap(l,t[(k+1)&3],t[(k+2)&3],t[(k+3)&3],t[k],depth+1);
    }
    private void gap(java.util.ArrayList<double[]> l,double[] a,double[] b,double[] c,double[] d,int depth){
        double[] n=new double[3];for(int k=0;k<3;k++)n[k]=2*(a[k]+b[k]+c[k])-d[k];double r=1/n[0];if(r<Math.max(2.6*P,line+slit*.5)||l.size()>2500)return;fill(l,n[1]*r,n[2]*r,r,depth*.7,depth);
        gap(l,a,b,n,c,depth+1);gap(l,a,c,n,b,depth+1);gap(l,b,c,n,a,depth+1);
    }
    int shrinkingCircles(double x,double y,int i){
        double[] in=null;for(double[] c:circles){double X=x-c[0],Y=y-c[1];if(X*X+Y*Y<c[2]*c[2])in=c;}
        if(in==null)return LINE;double e=in[2]-Math.hypot(x-in[0],y-in[1]),b=Math.max(line*.8,1.1*P);int d=(int)in[3];if(e<b)return LINE;
        if(in[2]>=30*P&&in[2]>=9*(line+slit))return e<b*2.4?FIELD+(d&1)*COOL:(d&1)==0?EDGE+COOL:LINE;
        int k=(int)Math.floor(Math.log(in[2]/P)*4.2);double z=e/in[2];return in[2]<5*P?FIELD+(k&1)*COOL:z<.28?FIELD+(k&1)*COOL:z<.55?YARN[mod(k,3)+4]:in[2]<11*P?EDGE:z<.78?LINE:ACCENT+COOL;
    }
    int curvedSpace(double x,double y,int i){
        double R=Math.hypot(o.widthMm,heightMm)*.31,X=x/R,Y=y/R,out=X*X+Y*Y,sp=Math.sin(Math.PI/6),cq=Math.cos(Math.PI/4),m=Math.sqrt(cq*cq-sp*sp),d=cq/m,r=sp/m,scale=1;int flips=0;if(out>1){X/=out;Y/=out;scale=1/out;}if(Math.abs(Math.sqrt(out)-1)*R<Math.max(line,1.4*P))return FIELD;
        for(int k=0;k<40;k++){double t=Math.atan2(Y,X),w=Math.PI/3,q=t-Math.floor(t/w+.5)*w,h=Math.hypot(X,Y);if(Math.floor(t/w+.5)!=0){}X=h*Math.cos(q);Y=h*Math.sin(q);
            double u=X-d,g=u*u+Y*Y;if(g>=r*r)break;double z=r*r/g;X=d+u*z;Y=Y*z;scale*=z;flips++;}
        // now inside one curved hexagon; sizes shrink with distance from the middle
        double e=(Math.hypot(X-d,Y)-r),mm=R/scale,edge=e*mm;boolean odd=(flips&1)!=0;double w=Math.max(line*.5,.55*P);if(edge<w)return LINE;
        double h=Math.hypot(X,Y),full=d-r,q=1-e/full,star=Math.cos(6*Math.atan2(Y,X));int hue=odd?COOL:0;if(full*mm<2.6*(line+slit))return ((flips/2)&1)==0?EDGE+COOL:ACCENT;if(full*mm<6*(line+slit))return e<full*.45?FIELD+hue:EDGE+COOL-hue;
        if(e<full*.17)return FIELD+hue;if(e<full*.36)return EDGE+hue;return h<full*(.40+.17*star)?FIELD+COOL-hue:h<full*(.40+.17*star)+wide(.9)/mm?LINE:ACCENT+COOL-hue;
    }
}
