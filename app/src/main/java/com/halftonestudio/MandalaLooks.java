package com.halftonestudio;

/** Build 594: five mandalas, each on its own skeleton: petals, star straps, squares in circles, curved blades, a thread web. */
class MandalaLooks extends SignatureLooks {
    /**
     * Colour of each role, bottom to top; the last is the ink. Roles 1+2, 3+4 and 5+6 are pairs of like tone, one
     * warm and one cool, so a pattern may change hue inside a tone of the photo without disturbing it.
     */
    static final int[][] COLORS={
        {0xfff4e6,0xffd35c,0xffb0c0,0x7cc47a,0xf0609a,0x158a78,0xa81c6e,0x2a0f3d},
        {0xfbf3e0,0xf2cf73,0x8fd6d2,0xe79a3a,0x2fa8b0,0xc4502e,0x1d56a5,0x101f4d},
        {0xfff8e6,0xffd21f,0xa5dbe8,0xff8c2a,0x35a865,0xd7263d,0x2448b0,0x1b1033},
        {0xfff6ea,0xffb8a0,0xb9b0f2,0x22bfc9,0xff5d6c,0x7a3fd0,0x1f5fa0,0x230b45},
        {0xfdf1dc,0xf6c98a,0x9fd3c7,0xe98b5b,0x4a9bb5,0xb8405e,0x4a3f8c,0x1c1636}};
    /** Merges {role, into} for each sheet removed below the full count, in order. */
    static final int[][][] MERGE={
        {{3,4},{5,6},{2,1},{6,7},{1,0}},
        {{3,4},{5,6},{2,1},{6,7},{1,0}},
        {{3,4},{5,6},{2,1},{6,7},{1,0}},
        {{3,4},{5,6},{2,1},{6,7},{1,0}},
        {{3,4},{5,6},{2,1},{6,7},{1,0}}};
    /** Pattern scale: half as sensitive to Detail as the photo's own lines. */
    final double P;
    MandalaLooks(int[] src,int sw,int sh,SignatureStylesEngine.Options o){super(src,sw,sh,o);P=Math.sqrt(u*Math.max(u,S));}

    /** Parts of a pattern. */
    static final int LINE=0,FIELD=1,SECOND=2,ACCENT=3,EDGE=4,STRAP=5;
    /** Role of each part by tone, dark to light; the warm half, then the cool half. */
    static final int[][] SET={
        {6,7,7,5,6,7}, {7,6,5,4,7,5}, {7,5,3,1,7,3}, {6,3,1,0,6,1}, {4,1,0,5,6,0}, {2,0,1,3,4,0},
        {5,7,7,6,6,7}, {7,5,6,3,7,5}, {7,6,4,2,7,3}, {5,4,2,0,6,1}, {3,2,0,6,6,0}, {1,0,2,4,4,0}};
    /** The same for the light tones of a detailed subject: gentle steps, so that a face stays whole. */
    static final int[][] SOFT={{6,3,1,4,6,1}, {4,1,0,2,4,0}, {2,0,1,1,2,0}, {5,4,2,3,6,1}, {3,2,0,1,4,0}, {1,0,2,2,2,0}};
    /** Part at a point (mm from the centre); add {@link #COOL} for the other hue. */
    interface Pattern{int at(double x,double y,int i);}
    static final int COOL=8;

    @Override void draw(){
        double W=o.widthMm,H=heightMm;
        switch(look(o.kind)){
            case 0:paint(W*.5,H*.56,this::lotus);break;
            case 1:paint(W*.5,H*.46,this::stars);break;
            case 2:paint(W*.5,H*.48,this::palace);break;
            case 3:paint(W*.5,H*.46,this::whirl);break;
            default:paint(W*.5,H*.48,this::web);
        }
    }
    /** Lays a pattern over the photo: the tone picks the colours, feature lines go on the ink sheet with calm ground beside them. */
    void paint(double cx,double cy,Pattern p){
        float[] busy=blur(flow(.8*u,3*u)[1],8*u);double hb=Math.max(1e-5,rank(busy,.5));
        // the backdrop follows only the broad tones, so no stains cross its pattern
        float[] t=blur(T,.7*u),far=blur(T,9*u);for(int i=0;i<n;i++)t[i]+=.5f*(t[i]-far[i]);
        far=blur(T,6*u);for(int i=0;i<n;i++){float k=(float)Math.max(0,Math.min(1,busy[i]/hb*2-.9));t[i]=far[i]+k*(t[i]-far[i]);}far=null;
        int[] l=new int[n];for(int i=0;i<n;i++)l[i]=step(Math.max(0,Math.min(.999,t[i])),6);
        t=null;l=clean(l,6,9*u,Math.max(.3,min*.6));
        features(.85,.40,4);float[] away=mmTo(ink);double calm=1.5*u;
        final int[] tone=l;
        ParallelGeometry.forRange(h,w*60L,(from,to)->{for(int y=from;y<to;y++){StyleKit.checkCancelled();for(int x=0;x<w;x++){int i=y*w+x;
            int v=p.at((x+.5)*px-cx,(y+.5)*px-cy,i),part=v&7,k=tone[i],cool=v>=COOL?1:0;if(away[i]<calm&&k>2)part=FIELD;
            role[i]=k>2&&busy[i]>hb*1.05?SOFT[k-3+3*cool][part]:SET[k+6*cool][part];}}});
        for(int i=0;i<n;i++)if(role[i]==7)ink[i]=true;
    }
    /** Feature lines of the photo; large shadows keep only an outline, so the pattern runs on inside. */
    void features(double mm,double thr,double area){
        boolean[] k=lines(mm,thr,area),not=new boolean[n];for(int i=0;i<n;i++)not[i]=!k[i];
        float[] e=mmTo(not);double rim=Math.max(1.15*u,line);boolean[] in=new boolean[n];for(int i=0;i<n;i++)in[i]=e[i]>rim;
        in=drop(open(in,Math.max(1.2*u,slit*.6)),30*u*u,true);for(int i=0;i<n;i++)ink[i]|=k[i]&&!in[i];
    }
    static double frac(double v){return v-Math.floor(v);}
    static double turn(double x,double y){return Math.atan2(y,x)/(2*Math.PI);}
    double wide(double mm){return Math.max(line,mm*P);}

    // ------------------------------------------------------------ lotus: broad petals, each ring larger than the one before
    static double petal(double v){return Math.pow(1-v,1.1)*(1+2.5*v)/1.2;}
    int lotus(double x,double y,int i){
        final int N=14;double r=Math.hypot(x,y),a=turn(x,y)*N,r0=Math.max(9*S,3.2*(line+slit)),q=1.42;
        if(r<r0){ // seed head
            double b=wide(.8);return r>r0-b?LINE:r>r0*.62?SECOND:r>r0*.62-b?LINE:r>r0*.25?FIELD+COOL:ACCENT;}
        int k=(int)(Math.log(r/r0)/Math.log(q));
        for(int j=Math.max(0,k-1);j<=k+1;j++){
            double base=r0*Math.pow(q,j-1)*.98,len=r0*Math.pow(q,j+1)-base,v=(r-base)/len;if(v<0||v>=1)continue;
            double g=Math.abs(frac(a+(j&1)*.5)-.5)*2,arc=Math.PI*r/N,hv=petal(v),s=(petal(Math.min(1,v+.01))-petal(Math.max(0,v-.01)))/.02/len*arc,e=(hv-g)*arc/Math.sqrt(1+s*s);
            if(e<0)continue;int cool=(j&1)*COOL;double size=Math.PI*r0*Math.pow(q,j)/N,b=Math.max(line+slit*.4,size*.15),ln=wide(.8);
            if(e<ln)return LINE+cool;e-=ln;
            if(e<b)return FIELD+cool;
            if(e<b*1.7)return SECOND+cool;
            if(e<b*2.7)return FIELD+COOL-cool;
            // the heart: veins fan out from the base between two leaves of colour
            if(size>9*(line+slit)*.5&&v>.2){double z=(e-b*2.7)/Math.max(1e-6,size);if(z<0)return ACCENT+cool;
                double m=g*arc,w0=Math.max(line*.55,size*.045);if(m<w0&&v<.74||Math.abs(m-size*.34*Math.sin(Math.PI*Math.min(1,v/.72)))<w0&&v<.66)return FIELD+COOL-cool;}
            return ACCENT+cool;
        }
        return LINE;
    }

    // ------------------------------------------------------------ stars: interlaced straps of star polygons {16/5}
    int stars(double x,double y,int i){
        final int N=16,M=5;double ratio=Math.cos(Math.PI*M/N),r=Math.hypot(x,y),ring=Math.max(5.2*P,2.4*line+2*slit),ed=wide(.9),half=Math.max(1.45*P,slit*.6);
        double R=Math.hypot(o.widthMm,heightMm)*.58;boolean first=true;int level=0;
        while(R*ratio-ring>r&&R>42*S){R=R*ratio-ring;first=false;level++;}
        double d=R*ratio,a0=(level&1)*.5;
        if(R<=42*S){ // heart: a plain eight-fold star
            double g=Math.abs(frac(turn(x,y)*N)-.5)*2,q=r/R;return q>1-ed/R?LINE:q>.62+.3*g?SECOND:q>.62+.3*g-ed/R?LINE:q>.30?ACCENT+COOL:q>.30-ed/R?LINE:FIELD;}
        if(r>R-ed&&!first)return EDGE;
        if(r<d-half-ed){if(r>d-half-2*ed)return EDGE;
            double z=d-half-2*ed-r,wd=ring-half-2*ed;int c=N*Math.max(1,(int)Math.round(2*Math.PI*r/N/(ring*1.05)));double g=Math.abs(frac(turn(x,y)*c)*2-1)*Math.PI*r/c;
            return g+Math.abs(z-wd*.5)<wd*.42?ACCENT:FIELD+COOL;}
        // the nearest straps; over and under alternate along each strap
        int top=-1;double best=0,near=1e9;int depth=0;
        for(int k=0;k<N;k++){double a=(k+a0)*2*Math.PI/N,c=Math.cos(a),q=Math.sin(a),v=x*c+y*q-d;if(v>0)depth++;double e=Math.abs(v);near=Math.min(near,e);
            if(e<half+ed){if(top<0){top=k;best=e;}else{int m=Math.floorMod(k-top,N);boolean over=m<N/2?m%2==0:(N-m)%2==1;if(over){top=k;best=e;}}}}
        if(top>=0)return best<half?STRAP:EDGE;
        double e=near-half-ed,b=Math.max(line+.2,2.2*P);int hue=(depth&1)*COOL;
        return e<b?FIELD+hue:e<b+ed?LINE+hue:e<2*b+ed?ACCENT+COOL-hue:e<2*b+2*ed?STRAP:e<3.4*b+2*ed?ACCENT+hue:SECOND+COOL-hue;
    }

    // ------------------------------------------------------------ palace: squares in circles in squares, with stepped gates
    int palace(double x,double y,int i){
        double ax=Math.abs(x),ay=Math.abs(y),k=Math.max(ax,ay),t=Math.min(ax,ay),r=Math.hypot(x,y),ed=wide(.75),b=Math.max(4.6*P,2.4*(line+slit));int hue=ax>ay?COOL:0;
        double s=Math.max(8*S,1.6*b);
        if(r<s*.98)return r>s*.98-ed?LINE:r<s*.42?ACCENT:r<s*.42+ed?LINE:SECOND;
        for(int j=0;j<7;j++){
            // square band around the circle, half side s to e
            double e=s+b*(1+j);
            if(k<=e){if(k<s)return corner(s-ax,s-ay,s,ed,hue);
                double z=(k-s)/b;int band=(int)z;z-=band;return band(z,t,b,ed,band+j,hue,s+band*b);}
            double R=e*1.4142+ed;
            if(r<R){ // the lune between square and circle holds a gate
                return stairs(k-e,t,b*.95,ed,hue);}
            double z=(r-R)/(b*1.25);if(z<1){ // ring of petals
                int c=Math.max(16,8*(int)Math.round(2*Math.PI*R/(b*1.1)/8));double g=Math.abs(frac(turn(x,y)*c)*2-1)*Math.PI*r/c;
                double p=Math.sqrt(Math.max(0,1-z*z))*Math.PI*r/c-g;return z*b*1.25<ed?EDGE:p<ed?LINE:p<b*.3?FIELD+(j&1)*COOL:ACCENT+(j&1)*COOL;}
            s=R+b*1.25;
        }
        return FIELD;
    }
    int corner(double x,double y,double s,double ed,int hue){return stairs(x,y,Math.max(5.2*P,1.8*(line+slit)),ed,hue);}
    /** Nested stepped terraces around a corner or a gate. */
    int stairs(double x,double y,double m,double ed,int hue){
        int a=(int)(x/m),b=(int)(y/m),k=(a+b)/2;if((a+b)%2==0&&k>0&&Math.min(x-a*m,y-b*m)<ed)return LINE+hue;
        switch(k%5){case 0:return ACCENT+hue;case 1:return FIELD+hue;case 2:return SECOND+COOL-hue;case 3:return ACCENT+COOL-hue;default:return FIELD+COOL-hue;}
    }
    /** Square bands: checks, triangles, keys and beads in turn. */
    int band(double z,double t,double b,double ed,int kind,int hue,double at){
        if(z*b<ed)return EDGE;double c=t/b;
        switch(kind%4){
            case 0:{double g=Math.abs(frac(c)-.5)*2;return z>g?FIELD+hue:ACCENT+hue;}
            case 1:{double g=frac(c)-.5;return Math.hypot(g,z-.58)<.27?SECOND+hue:FIELD+COOL-hue;}
            case 2:return ((int)(c*1.5)&1)==0?SECOND+hue:ACCENT+hue;
            default:{double g=Math.abs(frac(c*.5)-.5)*2;int st=(int)(z*3);return g<(st+1)/3.6?SECOND+COOL-hue:FIELD+hue;}
        }
    }

    // ------------------------------------------------------------ whirl: rings of curved, beaded blades that all sweep one way
    int whirl(double x,double y,int i){
        final int N=14;final double q=1.9,lq=Math.log(q),sweep=1.6,tilt=sweep/lq*2*Math.PI/N,norm=Math.sqrt(1+tilt*tilt);
        double r=Math.hypot(x,y),r0=Math.max(15*S,N*(line+slit)*2.4/(2*Math.PI)),ed=wide(.8);
        if(r<r0*.72){double z=r/r0/.72,k=ed/r0/.72;return z>1-k?EDGE:z>.62?SECOND+COOL:z>.62-k?LINE+COOL:z>.3?FIELD:ACCENT;}
        double lr=Math.log(r/r0)/lq;
        for(int j=Math.max(0,(int)Math.floor(lr)-1);j<=Math.floor(lr)+1;j++){
            double v=lr-j,A=turn(x,y)*N+(j&1)*.5+sweep*v,c=frac(A),arch=1+.42*Math.pow(Math.max(0,1-(2*c-1)*(2*c-1)),.6);
            if(v<0&&j>0||v>=arch)continue;
            // width across the slanted blade, and the distance to its rounded outer end
            double wd=2*Math.PI*r/N,across=wd/norm,left=c*across,right=(1-c)*across,end=(arch-v)*lq*r*.75,e=Math.min(Math.min(left,right),end);
            int cool=((Math.floorMod((int)Math.floor(A),N)+j)&1)==0?COOL:0;if(e<ed*.7)return EDGE;
            double b=Math.max(line+slit*.2,across*.12);if(e<ed*.7+b)return FIELD+cool;
            // beads along the leading side, a plain leaf of the other hue behind them
            double z=Math.min(left,end)-ed*.7-b,bw=across*.30;
            if(z<bw){double pitch=.27*2*Math.PI/N/norm,s=(norm*Math.log(r)-tilt*c*2*Math.PI/N/norm)/pitch,h=(frac(s)-.5)*pitch*r;
                // only beads that lie wholly inside the rounded end
                double c0=(ed*.7+b+bw*.5)/across,q0=1-(2*c0-1)*(2*c0-1),tip=(1+.42*Math.pow(Math.max(0,q0),.6)-v+h/(norm*r*lq))*lq*r*.75;
                return tip>ed*.7+b+bw*1.1&&Math.hypot(h,z-bw*.5)<Math.max(line*.6,bw*.36)?SECOND+cool:ACCENT+cool;}
            return z<bw+ed?LINE+cool:z<bw+ed+across*.16?SECOND+COOL-cool:ACCENT+COOL-cool;
        }
        return LINE;
    }

    // ------------------------------------------------------------ web: threads of equal circles around a hoop, beads where they cross
    int web(double x,double y,int i){
        final int N=24;double r=Math.hypot(x,y),R=Math.hypot(o.widthMm,heightMm)*.29,ed=wide(.8);double core=Math.max(15*S,N*(line+slit)*1.7/Math.PI/2);
        if(r<core){double g=Math.abs(frac(turn(x,y)*12)*2-1),q=r/core,k=ed/core;return q>1-k?LINE:q<.24?ACCENT:q<.24+k?LINE+COOL:q<.52+.32*Math.sqrt(1-g*g)?q>.52+.32*Math.sqrt(1-g*g)-k*1.3?LINE+COOL:SECOND:ACCENT+COOL;}
        int in=0;double near=1e9,next=1e9;
        for(int k=0;k<N;k++){double a=k*2*Math.PI/N,e=Math.hypot(x-R*Math.cos(a),y-R*Math.sin(a))-R;if(e<0)in++;e=Math.abs(e);if(e<near){next=near;near=e;}else if(e<next)next=e;}
        double cell=2*Math.PI*r/N*Math.sqrt(Math.max(0,1-r*r/(4*R*R))),bead=Math.max(1.9*P,line+slit*.4),knot=Math.hypot(near,next);
        if(cell>4.5*bead){if(knot<bead*.55)return FIELD;if(knot<bead+ed*.3)return EDGE;}
        if(near<ed*.6)return EDGE;
        double e=near-ed*.6,b=Math.max(line,1.35*P);int hue=(in&1)*COOL;
        return e<b?FIELD+hue:e<2*b?SECOND+hue:e<3.6*b?ACCENT+hue:e<4.6*b?FIELD+COOL-hue:ACCENT+COOL-hue;
    }
}
