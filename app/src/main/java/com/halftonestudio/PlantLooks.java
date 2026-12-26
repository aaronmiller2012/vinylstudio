package com.halftonestudio;

import java.util.Arrays;

/** Build 592: Sunflower Spiral, Tree Rings. */
final class PlantLooks extends SignatureLooks {
    /** Colour of each role, bottom to top; the last is the ink. */
    static final int[][] COLORS={
        {0xfff3b8,0xffd021,0xffa013,0xe86a17,0xb8361c,0x4f9a3a,0x6e2c1a,0x24100b},
        {0xffeccb,0xf8c67c,0xe8954a,0xcb6234,0xa03a30,0x5f9a7a,0x5e2430,0x210d14}};
    /** Merges {role, into} for each sheet removed below the full count, in order. */
    static final int[][][] MERGE={
        {{5,6},{0,1},{4,6},{2,3},{3,6}},
        {{5,4},{1,0},{6,4},{2,3},{3,4}}};
    private static final double GOLD=Math.PI*(3-Math.sqrt(5));
    PlantLooks(int[] src,int sw,int sh,SignatureStylesEngine.Options o){super(src,sw,sh,o);}
    @Override void draw(){
        net=Math.max(line,.62*Math.sqrt(u));motif=Math.max(Math.max(u,.92*S),.88*Math.sqrt(o.widthMm*(double)heightMm/49500));
        switch(look(o.kind)){
            case 0:sunflower();break;
            default:rings();
        }
    }

    // ------------------------------------------------------------ shared
    /** Width of the ink line around a leaf (mm). */
    private double net;
    /** Motif scale: Detail sharpens the photo, but the leaves stay large enough to be recognised. */
    private double motif;
    /** Local detail 0..1, and the smoothed edge direction and strength. */
    private float[] busy,dir,mag;private float still;
    private void detail(double mm){
        float[][] f=flow(.8*u,3*u);dir=f[0];mag=f[1];busy=blur(mag,mm*u);float hb=Math.max(1e-6f,rank(busy,.93));still=.06f*rank(mag,.95);
        for(int i=0;i<n;i++)busy[i]=Math.min(1,busy[i]/hb);
    }
    private int at(double x,double y){return clamp((int)(y/px),h)*w+clamp((int)(x/px),w);}
    /** The most detailed place near the middle of the picture (mm). */
    private double[] focus(){
        float[] b=blur(mag,11*S);double best=-1;double[] c={o.widthMm*.5,heightMm*.45};
        for(int y=0;y<h;y+=3)for(int x=0;x<w;x+=3){int i=y*w+x;if(!valid[i])continue;double a=(x/(double)w-.5)/.26,d=(y/(double)h-.42)/.26,v=b[i]*Math.exp(-.5*(a*a+d*d));if(v>best*1.0001){best=v;c[0]=(x+.5)*px;c[1]=(y+.5)*px;}}
        return c;
    }
    /** Points {x, y, r} at least {@code pack} x (sum of radii) apart; r runs from big (calm) to small (detail). */
    private double[][] scatter(double big,double small,double pack,int most){
        double[][] p=new double[most][];int k=0;int tries=most*45;
        for(int t=0;t<tries&&k<most;t++){if((t&1023)==0)StyleKit.checkCancelled();
            double x=(rnd.nextDouble()*1.08-.04)*o.widthMm,y=(rnd.nextDouble()*1.08-.04)*heightMm,r=big+(small-big)*Math.pow(busy[at(x,y)],.75);
            // big ones first
            if(t<tries/3&&r<small+(big-small)*.55)continue;
            // at last, others fill the gaps from behind
            boolean back=t>tries*2/3;if(back){for(int j=0;j<k;j++)r=Math.min(r,Math.hypot(x-p[j][0],y-p[j][1])/pack-p[j][2]);if(r<small*.9)continue;r-=1e-6;}
            boolean ok=true;for(int j=0;j<k&&ok;j++){double d=(r+p[j][2])*pack,a=x-p[j][0],b=y-p[j][1];ok=a*a+b*b>=d*d;}
            if(ok)p[k++]=new double[]{x,y,r,back?1:0};}
        for(int j=0;j<k;j++)if(p[j][3]>0)p[j][2]=Math.max(p[j][2],small+(big-small)*.35*(1-busy[at(p[j][0],p[j][1])]));
        double[][] q=Arrays.copyOf(p,k);Arrays.sort(q,(a,b)->a[3]!=b[3]?Double.compare(b[3],a[3]):Double.compare(b[2],a[2]));return q;
    }
    interface Profile{double at(double t);}
    interface Tint{int at(int i);}
    /** Leaf outline (grid units): base x,y, heading a, length and full width in mm, total bend, grown by g mm. */
    private float[] blade(double x,double y,double a,double len,double wide,double bend,Profile f,double g){
        final int N=16;float[] p=new float[4*N+4];double ds=(len+2*g)/N,X=x-g*Math.cos(a-bend/2),Y=y-g*Math.sin(a-bend/2);
        for(int k=0;k<=N;k++){double t=k/(double)N,q=a+bend*(t-.5),b=wide*.5*f.at(t)+g*Math.min(1,Math.min(t,1-t)*7);
            p[2*k]=(float)((X-Math.sin(q)*b)/px);p[2*k+1]=(float)((Y+Math.cos(q)*b)/px);
            int e=2*(2*N+1-k);p[e]=(float)((X+Math.sin(q)*b)/px);p[e+1]=(float)((Y-Math.cos(q)*b)/px);
            X+=Math.cos(q)*ds;Y+=Math.sin(q)*ds;}
        return p;
    }
    private void paint(float[] halo,float[] body,Tint c){
        if(halo!=null)fillMask(halo,ink);
        scan(body,(y,a,b)->{for(int i=y*w+a;i<y*w+b;i++){role[i]=c.at(i);ink[i]=false;}return true;});
    }
    private void tint(float[] body,Tint c){scan(body,(y,a,b)->{for(int i=y*w+a;i<y*w+b;i++)role[i]=c.at(i);return true;});}
    private static int cap(int v,int lo,int hi){return v<lo?lo:v>hi?hi:v;}
    /** Ink for the finest features of the photo (darker than their surroundings), only in its detailed parts. */
    private void features(double mm,double thr,double from){
        float[] x=lineArt(mm*u,48,.12),b=blur(T,3.2*u);boolean[] k=new boolean[n];for(int i=0;i<n;i++)k[i]=valid[i]&&x[i]<thr&&busy[i]>from&&T[i]<b[i]-.05;
        k=tidy(k,2.6*u);for(int i=0;i<n;i++)if(k[i])ink[i]=true;
    }
    /** Ground between the leaves, by tone. */
    private void ground(int[] l,int... r){for(int i=0;i<n;i++)role[i]=r[l[i]];}
    private void dark(){Arrays.fill(ink,true);}

    private static double petal(double t){return Math.pow(Math.max(0,Math.sin(Math.PI*Math.pow(t,1.25))),.62);}
    private void inkBlade(double x,double y,double a,double L,double W,double bend,Profile f){fillMask(blade(x,y,a,L,W,bend,f,0),ink);}

    // ------------------------------------------------------------ sunflower
    private static double seed(double t){return Math.pow(Math.max(0,Math.sin(Math.PI*Math.pow(t,.72))),.7);}
    private void sunflower(){
        detail(2.6);int[] l=tones(5,.6,0,2),big=tones(5,2.4,0,14);dark();double[] f=focus();double W=o.widthMm,H=heightMm,ax=.465*W,ay=.465*H;
        int[] col={6,4,3,2,1},pet={4,3,2,1,0};
        Arrays.fill(role,5);
        // petals, outermost row first
        for(int row=4;row>=0;row--){final boolean leaf=row>2;double e=leaf?.98+(row-3)*.16:.93+row*.07;int N=(int)Math.round(Math.PI*(ax+ay)*e/Math.max(11*Math.sqrt(S*u),3*(net+gap)));
            for(int k=0;k<N;k++){double t=(k+(row%2)*.5+.25*(rnd.nextDouble()-.5))*2*Math.PI/N,x=W/2+ax*e*Math.cos(t),y=H/2+ay*e*Math.sin(t),a=Math.atan2(Math.sin(t)/ay,Math.cos(t)/ax)+(rnd.nextDouble()-.5)*.25,L=(leaf?.27:.135)*Math.sqrt(W*H),wd=Math.max((leaf?17:13)*Math.sqrt(S*u),3*(net+gap));
                paint(blade(x,y,a,L,wd,.2,PlantLooks::petal,net),blade(x,y,a,L,wd,.2,PlantLooks::petal,0),i->leaf?big[i]==0?6:5:pet[big[i]]);
                if(!leaf)tint(blade(x,y,a,L*.75,wd*.3,.15,PlantLooks::petal,0),i->cap(pet[big[i]]+1,1,6)==5?6:pet[big[i]]+1);}}
        for(int i=0;i<n;i++){double x=(i%w*px-W/2)/ax,y=(i/w*px-H/2)/ay;if(x*x+y*y<1)ink[i]=true;}
        double far=Math.max(Math.hypot(Math.max(f[0],W-f[0]),Math.max(f[1],H-f[1])),1);final double p=.72;int N=(int)Math.min(2700,2500/(Math.max(u,.8*S)*Math.max(u,.8*S))*S*S);double q=far/Math.pow(N,p);
        for(int k=N;k>=1;k--){if((k&63)==0)StyleKit.checkCancelled();
            double r=q*Math.pow(k,p),s=Math.sqrt(2*Math.PI*r*p*q*Math.pow(k,p-1)),a=k*GOLD,x=f[0]+r*Math.cos(a),y=f[1]+r*Math.sin(a),ex=(x-W/2)/ax,ey=(y-H/2)/ay;if(ex*ex+ey*ey>.96)continue;
            int i0=at(x,y);double t=T[i0],wd=Math.min(s*(.78+.2*t),s*1.04-net),L=s*1.55-net*.6;if(wd<min*1.5)continue;
            paint(null,blade(x-Math.cos(a)*L/2,y-Math.sin(a)*L/2,a,L,wd,0,PlantLooks::seed,0),i->l[i]==0&&T[i]<.03?7:col[l[i]]);
            if(t>.5&&wd>2.6)tint(blade(x-Math.cos(a)*L*.4,y-Math.sin(a)*L*.4,a,L*.75,wd*.32,0,PlantLooks::seed,0),i->0);}
        features(.8,.5,.4);
    }

    // ------------------------------------------------------------ tree rings
    private void rings(){
        detail(2.6);int[] l=tones(6,.8,0,4);float[] t=blur(T,1.1*u);double[] f=focus();double W=o.widthMm,H=heightMm,f1=45*S,f2=9*S,ax=W*.5,ay=H*.5;
        double[][] kn=scatter(34*S,22*S,1.2,4);double pitch=Math.max(4.2*u,1.5*(net+gap)+.4);
        int[] body={6,4,3,2,1,0},late={6,6,4,3,2,1};double fx=(f[0]-W/2)/ax*.9,fy=(f[1]-H/2)/ay*.9,size=Math.min(W,H)*.60;
        for(int y0=0;y0<h;y0++){if((y0&31)==0)StyleKit.checkCancelled();for(int x0=0;x0<w;x0++){int i=y0*w+x0;double x=(x0+.5)*px,y=(y0+.5)*px,X=(x-W/2)/ax,Y=(y-H/2)/ay;
            // share of the way from the pith to the bark: s(P - pith (1-q)) = q for the rounded outline s
            double a=0,b=1.6;for(int z=0;z<13;z++){double q=(a+b)/2,u0=X-fx*(1-q),v0=Y-fy*(1-q);u0*=u0;v0*=v0;if(u0*u0+v0*v0>q*q*q*q)a=q;else b=q;}
            double q=(a+b)/2,r=Math.hypot(x-f[0],(y-f[1])*.92)/size,g=Math.min(1,q*1.3);g=g*g*(3-2*g);
            double m=((1-g)*r+g*q)*size+(fbm(x/f1,y/f1,7)-.5)*20*S*Math.min(1,q*3)+(fbm(x/f2,y/f2,9)-.5)*1.6*S;
            for(double[] k:kn){double d=Math.hypot(x-k[0],(y-k[1])*1.2)/(k[2]*.42);m+=Math.exp(-d*d)*k[2]*.8;}
            double vv=m/pitch,e=vv-Math.floor(vv);int ring=(int)Math.floor(vv);double duty=(.62-.58*t[i])*(.8+.4*hash(ring,3,5));if(duty*pitch<line)duty=0;
            double rim=q+(fbm(x/f2,y/f2,11)-.5)*.05;
            if(rim>.93){double th=Math.atan2(Y,X);ink[i]=rim<.945;
                double tt=(th+Math.PI)*8.5+(vn(q*30,th*3+20,23)-.5)*.5,c=Math.floor(tt),z=tt-c,cut=.10+.10*hash((int)c,2,24);
                if(q>1.045+.03*vn(th*12+50,3,25)){role[i]=5;}else{role[i]=vn(x/(8*S),y/(8*S),14)>.71?5:z>cut&&z<cut+.4?4:6;if(z<cut||q>1.03+.03*vn(th*12+50,3,25))ink[i]=true;}}
            else{role[i]=e<.55?body[l[i]]:late[l[i]];ink[i]=e<duty;}
        }}
        // drying cracks run in from the bark, through calm wood only
        int made=0;for(int k=0;k<40&&made<5;k++){double an=k*GOLD+.4,cx=Math.cos(an),cy=Math.sin(an),z=.945/Math.pow(cx*cx*cx*cx+cy*cy*cy*cy,.25),x=W/2+ax*z*cx,y=H/2+ay*z*cy,a=Math.atan2(f[1]-y,f[0]-x),L=(20+14*rnd.nextDouble())*S;
            boolean calm=true;for(int e=0;e<=10;e++){int i=at(x+Math.cos(a)*L*e/10,y+Math.sin(a)*L*e/10);calm&=busy[i]<.3&&T[i]>.25;}if(!calm)continue;
            made++;inkBlade(x,y,a,L,4.6*S,.12,e->1-e*.95);}
        // the photo's lines stay off the ground outside the bark
        for(int i=0;i<n;i++)if(role[i]==5)busy[i]=0;
        features(.8,.5,.4);
    }
}
