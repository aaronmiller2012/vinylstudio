package com.halftonestudio;

import java.util.Arrays;

/** Build 594: five Bauhaus looks. */
final class BauhausLooks extends SignatureLooks {
    /** Colour of each role, bottom to top; the last is the ink. */
    static final int[][] COLORS={
        {0xfdf3dc,0x7ecbd0,0xffc93a,0xf4703f,0x2492a0,0xc22548,0x2352a6,0x14172c},
        {0xfbeed3,0xf7c08c,0xeba81c,0x93bb8b,0xda532b,0x2a7a63,0x74274b,0x1f1426},
        {0xf6ead2,0xdccaa4,0xf0ae24,0x86a9b8,0xe6321f,0x9c1622,0x46505e,0x120f10},
        {0xfdf1dc,0xf7b9c6,0xf5c63a,0x55bccb,0xe8592c,0x2c8c5c,0x6b3a92,0x1d1633},
        {0xf3f6e6,0xffd94a,0x8ed6c4,0xff8352,0xdb1f5c,0x3159d6,0x3f1d74,0x120b24}};
    /** Merges {role, into} for each sheet removed below the full count, in order. */
    static final int[][][] MERGE={
        {{1,3},{4,5},{6,7},{5,3},{2,0}},
        {{1,0},{6,7},{3,2},{5,4},{2,0}},
        {{1,0},{5,4},{6,7},{3,2},{2,0}},
        {{1,0},{6,7},{3,2},{5,4},{2,0}},
        {{2,0},{6,7},{4,5},{3,1},{1,0}}};
    BauhausLooks(int[] src,int sw,int sh,SignatureStylesEngine.Options o){super(src,sw,sh,o);}
    @Override void draw(){
        switch(look(o.kind)){
            case 0:overlap();break;
            case 1:halves();break;
            case 2:beams();break;
            case 3:textile();break;
            default:poster();
        }
        for(int i=0;i<n;i++)if(role[i]==7)ink[i]=true;
    }
    /** Motif scale halfway between the detail and the composition scale. */
    final double mid=Math.sqrt(u*Math.max(u,S));
    /** Narrowest stripe that can stand between two others. */
    final double thin=Math.max(line,min+gap*.5);
    /** Tone with the local contrast raised, so eyes and mouth hold up inside a pattern. */
    float[] crisp(double k){
        float[] a=blur(T,.5*u),b=blur(T,9*u);for(int i=0;i<n;i++)a[i]=(float)Math.max(0,Math.min(1,a[i]+k*(a[i]-b[i])));return a;
    }
    int[] four(double k,double area){return clean(ArtLooks.bands(crisp(k),4),4,area*u,Math.max(.4,min*.7));}
    int at(double x,double y){return clamp((int)(y/px),h)*w+clamp((int)(x/px),w);}
    static int mod(int a,int k){a%=k;return a<0?a+k:a;}

    // ------------------------------------------------------------ see-through circles and bars
    void overlap(){
        int[] l=four(.7,4);double W=o.widthMm,H=heightMm,D=Math.min(W,H);
        // {x, y, radius, inner radius}: discs and rings; every overlap flips warm and cool
        double[][] s={{.50,.36,.42,0},{.08,.12,.28,0},{.95,.16,.32,0},{.08,.64,.34,0},{.94,.62,.34,0},{.50,.94,.36,0},
            {.08,.12,.19,.10},{.95,.16,.22,.12},{.08,.64,.23,.12},{.94,.62,.23,.12},{.50,.94,.25,.13},
            {.73,.42,.18,0},{.28,.40,.15,0},{.30,.82,.16,0},{.72,.80,.17,0}};
        // {x, y, half width, half length, turn}
        double[][] b={{.78,.10,.05,.60,.52},{.16,.80,.055,.60,.52},{.60,.70,.045,.55,2.09}};
        int[][] c={{7,5,3,0},{6,4,1,2}};
        for(int i=0;i<n;i++){double x=(i%w+.5)*px,y=(i/w+.5)*px;int k=0;
            for(double[] e:s){double r=Math.hypot(x-e[0]*W,y-e[1]*H)/D;if(r<e[2]&&r>=e[3])k++;}
            for(double[] e:b){double p=x-e[0]*W,q=y-e[1]*H,g=Math.cos(e[4]),v=Math.sin(e[4]);if(Math.abs(q*g-p*v)<e[2]*D&&Math.abs(p*g+q*v)<e[3]*D)k++;}
            role[i]=c[k&1][l[i]];}
    }

    // ------------------------------------------------------------ half-circle targets
    void halves(){
        int[] l=four(.6,4);float[] t=blur(T,.6*u);double big=Math.max(34*S,Math.max(20*mid,16*thin));
        int nx=Math.max(1,(int)Math.round(o.widthMm/big));big=o.widthMm/nx;
        for(int y=0;y*big<heightMm;y++)for(int x=0;x<nx;x++){StyleKit.checkCancelled();half(l,t,x*big,y*big,big,0);}
    }
    void half(int[] l,float[] t,double x0,double y0,double s,int level){
        double m=0,q=0;int g=12;for(int k=0;k<g*g;k++){double v=t[at(x0+(k%g+.5)*s/g,y0+(k/g+.5)*s/g)];m+=v;q+=v*v;}
        m/=g*g;double var=q/(g*g)-m*m,luck=rnd.nextDouble();
        if(s/2>8*thin&&(var>.042||luck<(level==0?.34:.12))){double k=s/2;for(int e=0;e<4;e++)half(l,t,x0+(e&1)*k,y0+(e>>1)*k,k,level+1);return;}
        int rings=s/2>=7*Math.max(thin,1.6*mid)?4:s/2>=5*thin?3:2,turn=rnd.nextInt(2),flip=rnd.nextInt(2)*3,f0=level==0&&var<.006?3+rnd.nextInt(2):rnd.nextInt(3),f1=f0>2?7-f0:(f0+1+rnd.nextInt(2))%3;double ring=s/2/rings;
        // each family: two alternating colours for every tone, dark to light; the last two are for calm parts
        int[][][] c={{{7,5,3,0},{6,4,2,1}},{{7,6,4,1},{6,5,2,0}},{{7,6,3,0},{5,4,2,1}},{{7,5,4,2},{6,4,3,0}},{{7,6,3,1},{5,4,2,2}}};
        for(int y=Math.max(0,(int)(y0/px));y<Math.min(h,(int)((y0+s)/px+1));y++)for(int x=Math.max(0,(int)(x0/px));x<Math.min(w,(int)((x0+s)/px+1));x++){
            double a=(x+.5)*px-x0,b=(y+.5)*px-y0;if(a<0||b<0||a>=s||b>=s)continue;
            if(turn==1){double z=a;a=b;b=z;}
            boolean second=a>=s/2;if(second)a-=s/2;
            // the flat side of each half disc lies at one or the other side of its half cell
            if((flip>>(second?1:0)&1)==1)a=s/2-a;
            int k=(int)(Math.hypot(a,b-s/2)/ring),i=y*w+x;
            role[i]=c[second?f1:f0][k>=rings?1:k&1][l[i]];}
    }

    // ------------------------------------------------------------ diagonal beams
    void beams(){
        int[] l=four(.6,4);double r2=Math.sqrt(.5),W=o.widthMm,H=heightMm,a=Math.max(2.6*mid,thin);
        int[][] c={{7,5,3,0},{6,4,2,1},{7,6,3,0},{5,4,3,1},{7,5,2,0}},over={{6,5,4,2},{5,6,3,1},{7,5,4,2}};int[] wide={3,1,6,1,3,8,2,1,5,1,7,2};
        // parallel beams of many widths, each cut square into long pieces
        double q=-H*r2;for(int k=0;q<W*r2;k++){StyleKit.checkCancelled();double wd=wide[k%12]*a,p=-rnd.nextDouble()*80*S;int f=rnd.nextInt(5);
            while(p<(W+H)*r2){double len=(35+rnd.nextDouble()*80)*S;bar(l,p,q,len,wd,true,c[f]);p+=len;f=(f+1+rnd.nextInt(4))%5;}
            q+=wd;}
        // a few long beams lie across them
        double[][] x={{.10,.24,.60,5},{.66,.10,.62,3},{.40,.70,.80,6},{.86,.46,.55,2},{.10,.90,.5,3},{.88,.84,.5,5}};
        for(int k=0;k<x.length;k++){double X=x[k][0]*W,Y=x[k][1]*H;bar(l,(X+Y)*r2-x[k][3]*a/2,(X-Y)*r2-x[k][2]*W/2,x[k][3]*a,x[k][2]*W,true,over[k%3]);}
    }
    /** Fills the diagonal rectangle p..p+len along, q..q+wd across. */
    void bar(int[] l,double p,double q,double len,double wd,boolean all,int[] c){
        double r2=Math.sqrt(.5),x0=(p+q)*r2,x1=(p+len+q+wd)*r2,y0=(p-q-wd)*r2,y1=(p+len-q)*r2;
        for(int y=Math.max(0,(int)(y0/px));y<=Math.min(h-1,(int)(y1/px));y++)for(int x=Math.max(0,(int)(x0/px));x<=Math.min(w-1,(int)(x1/px));x++){
            double X=(x+.5)*px,Y=(y+.5)*px,e=(X+Y)*r2-p,f=(X-Y)*r2-q;if(e>=0&&e<len&&f>=0&&f<wd)role[y*w+x]=c[l[y*w+x]];}
    }

    // ------------------------------------------------------------ textile workshop
    void textile(){
        int[] l=four(.6,4);double a=Math.max(2.5*mid,thin),W=o.widthMm;
        int[][][] c={{{7,5,3,0},{6,4,2,1}},{{7,4,3,2},{6,5,4,0}},{{6,5,2,0},{7,4,3,1}},{{7,4,3,1},{6,5,4,2}}};
        // columns and patterns mirror about the middle, as on a wall hanging
        int[] wide={10,4,12,6,8,4},high={8,4,12,4,10,6};
        for(int i=0;i<n;i++){double x=Math.abs((i%w+.5)*px-W/2),y=(i/w+.5)*px;int P=(int)(x/a),Q=(int)(y/a),col=0,row=0,k;
            if((i&65535)==0)StyleKit.checkCancelled();
            while(P>=wide[col%6]/(col==0?2:1)){P-=wide[col%6]/(col==0?2:1);col++;}
            while(Q>=high[row%6]){Q-=high[row%6];row++;}
            int[][] f=c[(row+col*3)%4];
            switch((row*3+col*2+row/6)%7){
                case 0:k=P&1;break;                                   // upright stripes
                case 1:k=Q&1;break;                                   // cross stripes
                case 2:k=P/2+Q/2&1;break;                             // checks
                case 3:k=Q/2&1;break;                                 // broad bars
                case 4:k=P/2>Q/2?1:0;break;                           // staircase
                case 5:k=0;break;                                     // plain
                default:k=P/2&1;                                      // broad upright bars
            }
            role[i]=f[k][l[i]];}
    }

    // ------------------------------------------------------------ poster: one circle, one triangle, one square
    void poster(){
        int[] l=four(.6,4);double W=o.widthMm,H=heightMm,D=Math.min(W,H),a=Math.max(2.7*mid,thin),cx=.46*W,cy=.34*H,R=.41*D,rim=1.6*a;
        int[][] ring={{7,4,3,1},{6,5,1,0}},square={{7,5,2,0},{6,4,0,2}},wedge={{7,4,3,3},{6,5,3,1}},ground={{7,5,2,0},{7,6,2,0}};int[] edge={6,4,4,3};
        double tx=.32*W,t0=.40*H,t1=.97*H,half=.46*W,sx=.47*W,sy=.97*H-.5*D,side=.5*D,slope=Math.hypot(half,t1-t0);
        for(int i=0;i<n;i++){double x=(i%w+.5)*px,y=(i/w+.5)*px,r=Math.hypot(x-cx,y-cy);int[] f;
            double in=Math.min(t1-y,((y-t0)*half-Math.abs(x-tx)*(t1-t0))/slope),sq=Math.min(Math.min(x-sx,sx+side-x),Math.min(y-sy,sy+side-y));
            if(r<R)f=R-r<rim?edge:ring[(int)(r/a)&1];
            else if(in>0)f=in<rim?new int[]{6,5,5,4}:wedge[(int)(y/a)&1];
            else if(sq>0)f=sq<rim?new int[]{6,5,5,5}:square[(int)((x-sx)/(2*a))+(int)((y-sy)/(2*a))&1];
            else f=ground[mod((int)Math.floor((x-y)/(a*2.8)),2)];
            role[i]=f[l[i]];}
    }
}
