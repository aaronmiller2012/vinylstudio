package com.halftonestudio;

/** Build 592: Bauhaus Blocks, Op Art Bulge. */
final class ArtLooks extends SignatureLooks {
    /** Colour of each role, bottom to top; the last is the ink. A null row is a look retired in 593. */
    static final int[][] COLORS={
        null,
        null,
        {0xf7f0de,0xf9c81e,0x8fc1d8,0xf58220,0xe0322a,0x1c8467,0x1f4fa8,0x14151a},
        {0xfff6dc,0xffcf3a,0xff8a3c,0x2fc4c0,0xe23a5e,0x1766b8,0x6a2fb0,0x1a1147},
        null,
        null};
    /** Merges {role, into} for each sheet removed below the full count, in order. */
    static final int[][][] MERGE={
        null,
        null,
        {{3,4},{5,6},{2,1},{6,7},{1,0}},
        {{6,5},{2,1},{5,7},{4,3},{1,0}},
        null,
        null};
    ArtLooks(int[] src,int sw,int sh,SignatureStylesEngine.Options o){super(src,sw,sh,o);}
    @Override void draw(){
        switch(look(o.kind)){
            case 2:bauhaus();break;
            default:opArt();
        }
    }
    /** Motif scale halfway between the detail and the composition scale. */
    final double mid=Math.sqrt(u*Math.max(u,S));
    /** Tone with the local contrast raised, so eyes and mouth hold up inside a pattern. */
    float[] crisp(double k){
        float[] a=blur(T,.5*u),b=blur(T,9*u);for(int i=0;i<n;i++)a[i]=(float)Math.max(0,Math.min(1,a[i]+k*(a[i]-b[i])));return a;
    }
    static int[] bands(float[] t,int k){int[] l=new int[t.length];for(int i=0;i<l.length;i++)l[i]=step(t[i],k);return l;}
    int at(double x,double y){return clamp((int)(y/px),h)*w+clamp((int)(x/px),w);}

    // ------------------------------------------------------------ bauhaus
    static final int SHAPES=11;
    /** Whether a point of the unit cell lies in the figure (turned in quarter steps). */
    static boolean figure(int s,int turn,double x,double y){
        for(int k=0;k<turn;k++){double t=x;x=y;y=1-t;}
        switch(s){
            case 0:return false;
            case 1:return Math.hypot(x-.5,y-.5)<.41;
            case 2:return x*x+y*y<1;
            case 3:return Math.hypot(x,y-.5)<.5;
            case 4:return x<.5;
            case 5:return x+y<1;
            case 6:{double r=x*x+y*y;return r<1&&r>.3;}
            case 7:return x*x+y*y<1&&(1-x)*(1-x)+(1-y)*(1-y)<1;
            case 8:return x*x+y*y<.36;
            case 9:return (int)(x*5)%2==0;
            default:{double r=Math.hypot(x-.5,y-.5);return r<.46&&r>.24||r<.1;}
        }
    }
    void bauhaus(){
        float[] t=blur(crisp(1),.45*u);double[] tone={1,.80,.62,.56,.43,.34,.20,.03};
        double big=8*Math.max(3*u,3.05*line);int depth=3;
        int nx=Math.max(1,(int)Math.round(o.widthMm/big));big=o.widthMm/nx;int ny=(int)Math.ceil(heightMm/big);
        int[] used=new int[SHAPES];double[] last=new double[6];
        for(int y=0;y<ny;y++)for(int x=0;x<nx;x++){StyleKit.checkCancelled();block(t,tone,x*big,y*big,big,0,depth,used);}
    }
    void block(float[] t,double[] tone,double x0,double y0,double s,int level,int depth,int[] used){
        if(y0>=heightMm)return;
        int g=16;double[] v=new double[g*g];double m=0,q=0;for(int k=0;k<g*g;k++){v[k]=t[at(x0+(k%g+.5)*s/g,y0+(k/g+.5)*s/g)];m+=v[k];q+=v[k]*v[k];}
        m/=g*g;double var=q/(g*g)-m*m;double chance=rnd.nextDouble();
        if(level<depth&&(var>new double[]{.007,.012,.018}[level]||level==0&&chance<.35)){double k=s/2;block(t,tone,x0,y0,k,level+1,depth,used);block(t,tone,x0+k,y0,k,level+1,depth,used);block(t,tone,x0,y0+k,k,level+1,depth,used);block(t,tone,x0+k,y0+k,k,level+1,depth,used);return;}
        double best=1e9;int bs=0,bt=0,bf=0,bb=0,total=1;for(int z:used)total+=z;boolean small=s<Math.max(5.2*line,4.4*u);
        for(int f=1;f<SHAPES;f++){if(f>=8&&s<9*line||small&&(f==6||f==7&&s<4*line||f==1&&s<3.4*line))continue;
            for(int r=0;r<(f==1||f==10?1:f==7||f==9?2:4);r++){double a=0;int c=0;for(int k=0;k<g*g;k++)if(figure(f,r,(k%g+.5)/g,(k/g+.5)/g)){a+=v[k];c++;}
                double in=a/c,out=(m*g*g-a)/(g*g-c),p=c/(double)(g*g),usage=used[f]/(double)total;
                double base=-p*(in-m)*(in-m)-(1-p)*(out-m)*(out-m)+usage*(small?.006:.05)+rnd.nextDouble()*(small?.002:.02);
                for(int i=0;i<8;i++)for(int j=0;j<8;j++){if(i==j)continue;double mean=p*tone[i]+(1-p)*tone[j];
                    double e=base+p*(in-tone[i])*(in-tone[i])+(1-p)*(out-tone[j])*(out-tone[j])+2.2*(mean-m)*(mean-m)*(small?.6:1);
                    if(!small)e-=.55*(p*(in-tone[i])*(in-tone[i])+(1-p)*(out-tone[j])*(out-tone[j]));if(i==2||j==2)e+=.006;if(i==3||j==3)e+=.004;if(e<best){best=e;bs=f;bt=r;bf=i;bb=j;}}}}
        // A calm small block may stay plain.
        if(small)for(int i=0;i<8;i++){double e=(m-tone[i])*(m-tone[i])+.002;if(e<best){best=e;bs=0;bf=bb=i;}}
        used[bs]++;int c0=(int)Math.floor(x0/px+.5),c1=(int)Math.floor((x0+s)/px+.5),r0=(int)Math.floor(y0/px+.5),r1=(int)Math.floor((y0+s)/px+.5);
        for(int y=Math.max(0,r0);y<Math.min(h,r1);y++)for(int x=c0;x<Math.min(w,c1);x++){int i=y*w+x;role[i]=figure(bs,bt,(x+.5-c0)/(c1-c0),(y+.5-r0)/(r1-r0))?bf:bb;ink[i]=role[i]==7;}
    }

    // ------------------------------------------------------------ op art
    void opArt(){
        int[] l=clean(bands(crisp(.6),4),4,4*u,Math.max(.4,min*.7));float[] a=blur(T,6*u),c=blur(T,2.2*u);double W=o.widthMm,H=heightMm,cell=Math.max(6.2*mid,2.6*(min+gap)+1),R=.62*Math.min(W,H),lift=9*u;
        for(int i=0;i<n;i++){double x=(i%w+.5)*px-W/2,y=(i/w+.5)*px-H*.46,r=Math.hypot(x,y)/R,z=r<1?Math.asin(Math.min(1,r*.93))/(Math.PI/2)/Math.max(1e-6,r)/.766:1;
            z=r<1?.62+.38*r*r*r*r:1;double k=lift*(.7*a[i]+.3*c[i]);
            double p=x*z+k*.8,q=y*z+k;boolean odd=(((int)Math.floor(p/cell)+(int)Math.floor(q/cell))&1)==0;
            int s=l[i];role[i]=odd?new int[]{4,2,1,0}[s]:new int[]{7,6,5,3}[s];if(role[i]==7)ink[i]=true;}
    }
}
