package com.halftonestudio;

/** Build 594: Twisted Cord, Moire Rings, Whirling Squares, Impossible Triangles, Billowing Folds. */
final class OpticalLooks extends SignatureLooks {
    /** Colour of each role, bottom to top; the last is the ink. */
    static final int[][] COLORS={
        {0xfff4d6,0xffcf4a,0xff9a5a,0x3fb8b0,0xe2455c,0x1f6f9e,0x5a2a78,0x1a1030},
        {0xffe9b8,0x62d6c0,0xff93b0,0x2fa6de,0xee3f74,0x2158b8,0x661f8c,0x14103a},
        {0xfafae0,0xd2ec62,0xffb46a,0x3fcc9c,0xf25a48,0x16858c,0x642a88,0x1a1238},
        {0xfdf5dc,0xb4dcf4,0xfac63a,0x58ace0,0xe86a34,0x2a66bc,0x7a2458,0x121838},
        {0xfff6ea,0xffd23e,0xa6dcf0,0xff8a4c,0x2fb0b4,0xd8325c,0x2f489e,0x1a1038}};
    /** Merges {role, into} for each sheet removed below the full count, in order. */
    static final int[][][] MERGE={
        {{6,7},{1,0},{3,5},{4,5},{5,7}},
        {{6,7},{1,0},{4,2},{3,5},{5,7}},
        {{6,7},{1,0},{4,2},{3,2},{5,7}},
        {{6,7},{1,0},{4,2},{5,3},{3,7}},
        {{6,7},{2,1},{4,5},{3,5},{5,7}}};
    OpticalLooks(int[] src,int sw,int sh,SignatureStylesEngine.Options o){super(src,sw,sh,o);}
    @Override void draw(){
        switch(look(o.kind)){
            case 0:cord();break;
            case 1:moire();break;
            case 2:whirl();break;
            case 3:impossible();break;
            default:folds();
        }
        for(int i=0;i<n;i++)if(role[i]==7)ink[i]=true;
    }
    /** Pattern scale halfway between the detail and the composition scale. */
    final double mid=Math.sqrt(u*Math.max(u,S));
    /** Tone with the local contrast raised, so eyes and mouth hold up inside a pattern. */
    float[] crisp(double k){
        float[] a=blur(T,.6*u),b=blur(T,9*u);for(int i=0;i<n;i++)a[i]=(float)Math.max(0,Math.min(1,a[i]+k*(a[i]-b[i])));return a;
    }
    /** Tone levels, 0 = lightest. */
    int[] levels(int k,double boost,double area){
        float[] t=crisp(boost);int[] l=new int[n];for(int i=0;i<n;i++)l[i]=k-1-step(t[i],k);return clean(l,k,area*u,Math.max(.35,min*.65));
    }
    /** Dark drawing of eyes, mouth and edges on top of the pattern; wide shadows keep their pattern. */
    void features(double mm,double thr,double area){
        boolean[] k=lines(mm,thr,area);float[] d=mmTo(drop(open(k,2.2*u),110*u*u,true));
        for(int i=0;i<n;i++)k[i]&=d[i]>1.1*u;k=tidy(k,area*u);for(int i=0;i<n;i++)if(k[i])role[i]=7;
    }
    static double frac(double v){return v-Math.floor(v);}

    // ------------------------------------------------------------ twisted cord
    /** Light strand, ground, dark strand of every tone level. */
    private static final int[][] CORD={{0,1,2},{1,2,4},{1,3,5},{2,4,6},{3,5,7},{4,6,7}};
    /** Concentric rings of twisted cord: every strand leans the same way, so the circles seem to spiral. */
    void cord(){
        int[] l=levels(6,.6,9);double cx=o.widthMm*.5,cy=heightMm*.42,ring=Math.max(12*mid,4.8*line),cw=.6;
        for(int y=0;y<h;y++){if((y&63)==0)StyleKit.checkCancelled();for(int x=0;x<w;x++){int i=y*w+x;double X=(x+.5)*px-cx,Y=(y+.5)*px-cy,r=Math.hypot(X,Y)/ring;
            int k=(int)Math.floor(r);double v=r-k;int count=Math.max(4,(int)Math.round(2*Math.PI*(k+.5)/1.75));
            double s=Math.atan2(Y,X)/(2*Math.PI)*count;
            if(v<cw){double q=v/cw-.5;role[i]=CORD[l[i]][frac(s+.8*q)<.5?0:2];}else role[i]=CORD[l[i]][1];}}
        features(.85,.41,9);
    }

    // ------------------------------------------------------------ moire
    /** Both rings, neither, only the first, only the second. */
    private static final int[][] CROSS={{0,0,1,2},{0,1,3,2},{1,2,4,3},{2,3,6,4},{3,4,6,5},{5,4,7,6}};
    /** Two sets of rings cross; the photo pushes one of them, so the shimmer bends around the subject. */
    void moire(){
        int[] l=levels(6,.6,9);float[] a=blur(T,5*u);double P=Math.max(8.6*mid,2.5*(line+slit)),W=o.widthMm,H=heightMm;
        for(int y=0;y<h;y++){if((y&63)==0)StyleKit.checkCancelled();for(int x=0;x<w;x++){int i=y*w+x;double X=(x+.5)*px,Y=(y+.5)*px,push=1.1*a[i];
            boolean p=frac(Math.hypot(X-W*.38,Y-H*.40)/P+push)<.5,q=frac(Math.hypot(X-W*.60,Y-H*.47)/P)<.5;
            role[i]=CROSS[l[i]][p==q?p?0:1:p?2:3];}}
        features(.85,.41,9);
    }

    // ------------------------------------------------------------ whirling squares
    /** Light, dark, and the dark of the neighbouring tile. */
    private static final int[][] SPIN={{0,2,3},{1,4,3},{1,5,4},{2,6,6},{3,6,7},{5,7,7}};
    /** Nested straight squares, each turned a little inside the last: the eye sees bulging spirals. */
    void whirl(){
        int[] l=levels(6,.6,9);double W=o.widthMm;int nx=Math.max(2,(int)Math.round(W/(60*mid)));double c=W/nx,th=Math.toRadians(10),cs=Math.cos(th),sn=Math.sin(th),f=1/(cs+sn),least=Math.max(12*u,9*slit);
        for(int y=0;y<h;y++){if((y&63)==0)StyleKit.checkCancelled();for(int x=0;x<w;x++){int i=y*w+x;double X=(x+.5)*px/c,Y=(y+.5)*px/c;int a=(int)X,b=(int)Y;X=(X-a-.5)*c;Y=(Y-b-.5)*c;
            boolean even=(a+b)%2==0;double s=even?sn:-sn,half=c/2;int k=0;
            while(half*f*2>least){double p=X*cs+Y*s,q=Y*cs-X*s;X=p;Y=q;half*=f;if(Math.abs(X)>half||Math.abs(Y)>half)break;k++;}
            role[i]=SPIN[l[i]][k%2==0?0:even?1:2];}}
        features(.85,.41,9);
    }

    // ------------------------------------------------------------ impossible triangles
    /** Three beams, then the ground between the triangles. */
    private static final int[][] BEAM={{0,1,2,3},{1,2,3,5},{2,3,4,6},{3,4,5,7},{4,5,6,7}};
    /** A lattice of three-beam triangles that cannot exist; every beam has its own shade. */
    void impossible(){
        int[] l=levels(5,.6,9);double H=Math.max(34*mid,10*(line+.3)),e=Math.max(.85*mid,line*.55),b=(H-3*e)/8,q=Math.sqrt(3)/2;double[] d=new double[3];
        for(int y=0;y<h;y++){if((y&63)==0)StyleKit.checkCancelled();for(int x=0;x<w;x++){int i=y*w+x;double X=(x+.5)*px-o.widthMm/2,Y=(y+.5)*px-heightMm*.45;
            d[0]=frac(Y/H)*H;d[1]=frac((X*q-Y*.5)/H)*H;d[2]=frac((-X*q-Y*.5)/H)*H;double sum=d[0]+d[1]+d[2];
            boolean down=sum>1.5*H;for(int j=0;j<3;j++)d[j]=(down?H-d[j]:d[j])-e;
            role[i]=BEAM[l[i]][beam(d,b,H-3*e)];}}
        features(.85,.41,9);
    }
    /** Beam 0..2 of an impossible triangle at distances d from its sides (their sum is H), 3 = outside. */
    static int beam(double[] d,double b,double H){
        for(double v:d)if(v<0||v>H-b)return 3;
        for(int e=1;e<3;e++)for(int j=0;j<3;j++)if(d[j]<e*b&&d[(j+1)%3]>=e*b)return (j+4-e)%3;
        return 3;
    }

    // ------------------------------------------------------------ billowing folds
    /** Light and dark band on the slope facing the light, then on the slope turned away. */
    private static final int[][] FOLD={{0,1,0,2},{0,3,2,4},{1,5,2,6},{3,5,4,6},{3,7,4,7},{5,7,6,7}};
    /** Straight-running bands shear back and forth and crowd together on every slope: flat colour billows like cloth. */
    void folds(){
        int[] l=levels(6,.6,9);float[] a=blur(T,5*u);double P=Math.max(11*mid,2.6*(line+slit)),wave=Math.max(52*mid,30*line),A=.30*wave;
        for(int y=0;y<h;y++){if((y&63)==0)StyleKit.checkCancelled();for(int x=0;x<w;x++){int i=y*w+x;double X=(x+.5)*px,Y=(y+.5)*px,
            t=2*Math.PI*(Y+.16*X+5*mid*Math.sin(X/(34*mid)))/wave;boolean lit=Math.cos(t)>0;
            role[i]=FOLD[l[i]][(lit?0:2)+(frac((X+A*Math.sin(t)+7*mid*a[i])/P)<.5?0:1)];}}
        features(.85,.41,9);
    }
}
