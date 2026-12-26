package com.halftonestudio;

import java.util.Arrays;

/** Build 592: Byzantine Mosaic, Talavera Tile, Mandala, Paisley. */
final class CraftLooks extends SignatureLooks {
    /** Colour of each role, bottom to top; the last is the ink. A null row is a look retired in 593. */
    static final int[][] COLORS={
        {0xf8edd0,0xf4c63c,0xc98a1c,0xdd6b3f,0x2f9a7c,0xa3202c,0x2050aa,0x1c1420},
        {0xfffaf0,0xffcf33,0x86c8ee,0xf28a22,0x2f9e62,0xc8402c,0x2b62cf,0x12256e},
        {0xfff3dc,0xffc23d,0xff7f5c,0x2bb5a8,0xd12c80,0x3b66d6,0x5b2a9c,0x1a0f3c},
        {0xf8e9cc,0xe6b04a,0xec9a94,0xd5653a,0x1f8c86,0xa3213b,0x5a1a45,0x14142e},
        null};
    /** Merges {role, into} for each sheet removed below the full count, in order. */
    static final int[][][] MERGE={
        {{2,1},{3,5},{4,6},{0,1},{6,7}},
        {{5,3},{2,0},{4,6},{3,1},{1,0}},
        {{5,6},{2,4},{3,6},{0,1},{6,7}},
        {{2,3},{6,7},{3,5},{0,1},{4,5}},
        null};
    /** Motif scale: reacts half as much to Detail as the photo's own lines ({@link #u}). */
    final double P;
    CraftLooks(int[] src,int sw,int sh,SignatureStylesEngine.Options o){super(src,sw,sh,o);P=Math.sqrt(u*Math.sqrt(S));}
    @Override void draw(){
        switch(look(o.kind)){
            case 0:mosaic();break;
            case 1:talavera();break;
            case 2:mandala();break;
            default:paisley();
        }
    }
    /** Feature lines of the photo go on the ink sheet; large shadows keep only an outline, so the pattern runs on inside. */
    void features(double mm,double thr,double area){
        boolean[] k=lines(mm,thr,area),not=new boolean[n];for(int i=0;i<n;i++)not[i]=!k[i];
        float[] e=mmTo(not);double rim=Math.max(1.15*u,line);boolean[] in=new boolean[n];for(int i=0;i<n;i++)in[i]=e[i]>rim;
        in=drop(open(in,Math.max(1.2*u,slit*.6)),30*u*u,true);for(int i=0;i<n;i++)ink[i]|=k[i]&&!in[i];
    }
    static double frac(double v){return v-Math.floor(v);}

    // ------------------------------------------------------------ mosaic
    /** Stones laid in rows parallel to the tone edges of the photo, wider rows further away. */
    void mosaic(){
        int[] l=tones(6,.9,0,9);float[] d=blur(edgeDistance(l),.5*u);
        double least=(line+slit)*1.55,p0=Math.max(Math.max(3.4*P,least),Math.sqrt(n*(double)px*px/3600)),p1=Math.max(6.8*P,p0*1.5);
        double[] at=new double[400],wd=new double[400];double p=p0,s=0;int rows=0;
        while(rows<399&&s<2000){at[rows]=s;wd[rows]=p;s+=p;rows++;p=Math.min(p1,p*1.13);}
        at[rows]=1e9;
        int[] band=new int[n];for(int i=0;i<n;i++){int b=0;while(b+1<rows&&d[i]>=at[b+1])b++;band[i]=b;}
        int[] comp=label(band);StyleKit.checkCancelled();
        // stones: seeds walk along the middle of each row, then two rounds of relaxation even them out
        double cell=p1*1.3/px;int gw=(int)(w/cell)+1,gh=(int)(h/cell)+1;
        int[] head=new int[gw*gh];Arrays.fill(head,-1);int cap=20000;int[] next=new int[cap],own=new int[cap];float[] sx=new float[cap],sy=new float[cap];
        int[] q=new int[n];boolean[] seen=new boolean[n];int c=0;
        for(int pass=0;pass<2;pass++)for(int s0=0;s0<n;s0++){
            if(seen[s0]||pass==0&&!middle(d[s0],at,wd,band[s0]))continue;
            if(pass==1){double len=wd[band[s0]]*1.12/px;if(near(s0%w,s0/w,comp[s0],len*.95,head,next,own,sx,sy,gw,gh,cell)<0&&c<cap){c=add(c,s0,comp,head,next,own,sx,sy,gw,cell);}continue;}
            int a=0,t=0;q[t++]=s0;seen[s0]=true;double len=wd[band[s0]]*1.12/px;
            while(a<t){int i=q[a++],x=i%w,y=i/w;
                if(c<cap&&near(x,y,comp[i],len,head,next,own,sx,sy,gw,gh,cell)<0)c=add(c,i,comp,head,next,own,sx,sy,gw,cell);
                for(int v=-1;v<=1;v++)for(int k=-1;k<=1;k++){int X=x+k,Y=y+v;if(X<0||Y<0||X>=w||Y>=h)continue;int j=Y*w+X;if(!seen[j]&&comp[j]==comp[i]&&middle(d[j],at,wd,band[j])){seen[j]=true;q[t++]=j;}}}
        }
        q=null;seen=null;int[] id=new int[n];double[] mx=new double[c],my=new double[c],mt=new double[c],ma=new double[c];int[] cnt=new int[c];
        for(int it=0;it<2;it++){StyleKit.checkCancelled();
            ParallelGeometry.forRange(h,w*30L,(from,to)->{for(int i=from*w;i<to*w;i++)id[i]=near(i%w,i/w,comp[i],1e9,head,next,own,sx,sy,gw,gh,cell);});
            Arrays.fill(mx,0);Arrays.fill(my,0);Arrays.fill(cnt,0);
            for(int i=0;i<n;i++)if(id[i]>=0){int k=id[i];mx[k]+=i%w;my[k]+=i/w;cnt[k]++;if(it==1){mt[k]+=T[i];ma[k]+=lab[1][i];}}
            if(it==1)break;
            Arrays.fill(head,-1);
            for(int k=0;k<c;k++){if(cnt[k]>0){sx[k]=(float)(mx[k]/cnt[k]);sy[k]=(float)(my[k]/cnt[k]);}int g=(int)(sy[k]/cell)*gw+(int)(sx[k]/cell);next[k]=head[g];head[g]=k;}
        }
        int[] col=new int[c];float[] busy=blur(flow(.8*u,3*u)[1],10*u);float hb=rank(busy,.5);
        for(int k=0;k<c;k++){double t=mt[k]/Math.max(1,cnt[k])+(rnd.nextDouble()-.5)*.13,a=ma[k]/Math.max(1,cnt[k]);
            boolean warm=a>9;
            // broad fields of one marble, with a few stones of the neighbouring colours mixed in
            double z=Math.max(0,Math.min(1,(vn(sx[k]*px/(15*S),sy[k]*px/(15*S),9)-.5)*1.5+.5+(rnd.nextDouble()-.5)*.35));
            boolean ground=busy[Math.min(h-1,(int)sy[k])*w+Math.min(w-1,(int)sx[k])]<hb;
            // calm light parts are the gold ground, ivory models the lit subject
            col[k]=t>.55&&ground?z<.13?2:z>.93?0:1:t>.76?z<.12?1:0:t>.56?z<.1?0:z<.24?2:1:t>.42?warm?z<.45?3:2:z<.38?3:2:t>.22?warm?z<.45?3:z<.8?5:4:z<.6?4:z<.86?5:6:warm&&t>.12?z<.7?5:6:z<.14?4:z<.32?5:6;}
        for(int i=0;i<n;i++)role[i]=id[i]<0?1:col[id[i]];
        grout(id,line);features(.9,.45,4);
    }
    static boolean middle(float d,double[] at,double[] wd,int b){return Math.abs(d-at[b]-wd[b]*.5)<.35;}
    int add(int c,int i,int[] comp,int[] head,int[] next,int[] own,float[] sx,float[] sy,int gw,double cell){
        sx[c]=i%w;sy[c]=i/w;own[c]=comp[i];int g=(int)(sy[c]/cell)*gw+(int)(sx[c]/cell);next[c]=head[g];head[g]=c;return c+1;}
    static int near(int x,int y,int comp,double within,int[] head,int[] next,int[] own,float[] sx,float[] sy,int gw,int gh,double cell){
        int gx=(int)(x/cell),gy=(int)(y/cell),best=-1;double m=within*within;
        for(int b=Math.max(0,gy-1);b<=Math.min(gh-1,gy+1);b++)for(int a=Math.max(0,gx-1);a<=Math.min(gw-1,gx+1);a++)for(int k=head[b*gw+a];k>=0;k=next[k])if(own[k]==comp){double e=(sx[k]-x)*(sx[k]-x)+(sy[k]-y)*(sy[k]-y);if(e<m){m=e;best=k;}}
        return best;
    }
    /** Connected areas of equal value. */
    int[] label(int[] v){
        int[] l=new int[n],q=new int[n];int c=0;
        for(int s=0;s<n;s++)if(l[s]==0){c++;int a=0,t=0;q[t++]=s;l[s]=c;while(a<t){int p=q[a++],x=p%w;
            if(x>0&&l[p-1]==0&&v[p-1]==v[p]){l[p-1]=c;q[t++]=p-1;}if(x<w-1&&l[p+1]==0&&v[p+1]==v[p]){l[p+1]=c;q[t++]=p+1;}
            if(p>=w&&l[p-w]==0&&v[p-w]==v[p]){l[p-w]=c;q[t++]=p-w;}if(p+w<n&&l[p+w]==0&&v[p+w]==v[p]){l[p+w]=c;q[t++]=p+w;}}}
        return l;
    }
    /** Ink lines of width {@code mm} between areas of different value. */
    void grout(int[] id,double mm){float[] e=edgeDistance(id);for(int i=0;i<n;i++)if(e[i]<mm/2)ink[i]=true;}

    // ------------------------------------------------------------ talavera
    void talavera(){
        features(.85,.40,5);float[] away=mmTo(ink);double calm=2.6*u; // plain glaze beside eyes, mouth and other lines
        double s=Math.max(19*P,7*(line+slit)),W=o.widthMm;int cols=Math.max(2,(int)Math.round(W/s));s=W/cols;double oy=(heightMm-Math.ceil(heightMm/s)*s)/2,edge=line/s;
        float[] t=blur(T,1.0*u);
        // lit parts of a detailed subject get the brightest glaze, so a face stands out from the tiled wall
        float[] busy=blur(flow(.8*u,3*u)[1],10*u);float hb=rank(busy,.5);if(hb>1e-5)for(int i=0;i<n;i++)t[i]+=(float)(.3*Math.max(0,Math.min(1,busy[i]/hb-.9))*Math.max(0,Math.min(1,(t[i]-.42)*6)));
        for(int y=0;y<h;y++){StyleKit.checkCancelled();for(int x=0;x<w;x++){int i=y*w+x;
            double X=(x+.5)*px/s,Y=((y+.5)*px-oy)/s;int cx=(int)Math.floor(X),cy=(int)Math.floor(Y);X=(X-cx)*2-1;Y=(Y-cy)*2-1;
            double ax=Math.abs(X),ay=Math.abs(Y),r=Math.hypot(X,Y),a=Math.atan2(Y,X),p,c=Math.hypot(1-ax,1-ay);int zone;
            double v0=t[i];
            if(((cx+cy)&1)==0){ // eight-petal flower with corner fans
                double R=.36+.42*Math.pow(Math.abs(Math.cos(4*a)),.7),e=R-r;
                if(r<.2){zone=5;p=.1;}else if(r<.29){zone=0;p=.95;}
                else if(e>0){zone=1;p=Math.max(1-e/.2,.35*(1-(r-.29)/.4));}
                else{zone=0;p=.85+e*1.1;}
                if(c<.52){zone=c<.2?3:c<.36?4:0;p=Math.max(c<.36?.2:0,1-Math.abs(c-.44)/.14);}
            }else{ // star in a ring
                double k=Math.max(ax,ay),dd=(ax+ay)*.7071,e=.46-Math.min(k,dd);
                if(r<.21){zone=5;p=.1;}
                else if(e>0){zone=r<.3?0:1;p=Math.max(1-e/.13,r<.3?.55:.25);}
                else if(r<.84){zone=2;p=.45+.5*(1-Math.abs(r-.6)/.24);}
                else{zone=c<.3?4:v0<.42?5:3;p=Math.max(1-Math.abs(r-.88)/.09,.3);}
            }
            double v=Math.max(0,Math.min(1,(t[i]-.06)/.86));if(v>.85)zone=zone==3&&r>.8?1:zone==2&&v>.93?0:zone;int id=p>.12+.86*v?6:zone;
            if(id==0&&v<.62)id=2;else if(v<.4&&id==1)id=3;else if(v<.4&&id==3)id=5;
            boolean plain=away[i]<calm&&v>.2;if(plain)id=v>.6?0:v>.42?2:6;
            role[i]=id;
            if(1-Math.max(ax,ay)<edge&&!(plain&&v>.42))ink[i]=true;
            if(v<.1&&p>.45)ink[i]=true;
        }}
    }

    // ------------------------------------------------------------ mandala
    /** Outline, rim, body and heart of a petal by tone, dark to light; every other ring takes the second half. */
    static final int[][] SET={{7,6,4,7},{6,4,3,7},{4,2,1,5},{2,1,0,3},{1,0,0,2},{7,5,6,4},{7,5,3,6},{5,3,1,4},{3,1,0,4},{2,0,0,5}};
    void mandala(){
        int[] l=tones(5,1.1,0,12);double cx=o.widthMm*.5,cy=heightMm*.46,W=Math.max(14*P,5*(line+slit));int beads=4;
        for(int y=0;y<h;y++){StyleKit.checkCancelled();for(int x=0;x<w;x++){int i=y*w+x;double X=(x+.5)*px-cx,Y=(y+.5)*px-cy,r=Math.hypot(X,Y),a=Math.atan2(Y,X)/(2*Math.PI);int odd=0;
            int k=(int)(r/W);double f=r/W-k;int part;
            if(r<W*.9)part=r<W*.28?2:r<W*.55?0:1;
            else if(k%beads==beads-1){ // bead band
                int N=count(r0(k,W),W*.55);double g=frac(a*N)*2-1,q=Math.hypot(g*Math.PI*(k+.5)*W/N,(f-.5)*W)/W;part=f<.1||f>.9?0:q<.13?2:q<.27?1:3;
            }else{part=-1;for(int j=Math.max(1,k-1);j<=k&&part<0;j++){if(j%beads==beads-1)continue;
                int N=count(r0(j,W),W*.95);double g=Math.abs(frac(a*N+(j&1)*.5)*2-1),v=(r-j*W)/W,len=(j+1)%beads==beads-1?1:1.75;v/=len;if(v<0||v>=1)continue;
                double e=(Math.sqrt(1-v*v)*(1-.25*v)-g)*Math.PI*r/N;if(e<0)continue;odd=j&1;
                part=e<Math.max(line,.8*P)*.9?0:e<W*.17?1:v>.16&&v<.62&&g*Math.PI*r/N<W*.17*Math.sin(Math.PI*Math.pow((v-.16)/.46,1.5))?3:2;}
                if(part<0)part=3;}
            role[i]=SET[l[i]+5*odd][part];}}
        features(.9,.40,5);
    }
    static double r0(int k,double W){return (k+.5)*W;}
    static int count(double r,double arc){return Math.max(8,8*(int)Math.round(2*Math.PI*r/arc/8));}

    // ------------------------------------------------------------ paisley
    /** Curled teardrop, belly centre at the origin, tip up and to the right. */
    static final double[] BOTEH=curve(.42,-.30, .38,-.50,.24,-.60,.06,-.58, -.22,-.54,-.42,-.20,-.42,.12, -.42,.36,-.22,.52,0,.52, .24,.52,.40,.36,.40,.16, .40,-.02,.28,-.12,.18,-.20, .10,-.28,.12,-.40,.22,-.40, .30,-.40,.36,-.36,.42,-.30);
    static double[] flip(double[] p){double[] q=p.clone();for(int i=0;i<q.length;i+=2)q[i]=-q[i];return q;}
    static final double[] HOTEB=flip(BOTEH),
        COMMA=curve(.40,-.52, .36,-.60,.24,-.60,.14,-.54, -.10,-.42,-.38,-.10,-.38,.16, -.38,.38,-.20,.52,0,.52, .22,.52,.38,.36,.38,.16, .38,-.08,.20,-.12,.22,-.30, .23,-.40,.42,-.42,.40,-.52),AMMOC=flip(COMMA);
    static double[] inner(double[] p,double k){double[] q=p.clone();for(int i=0;i<q.length;i+=2){q[i]=p[i]*k;q[i+1]=.16+(p[i+1]-.16)*k;}return q;}
    /** Drops of every size packed over the whole cloth, beaded and veined, with florets and dots in the gaps. */
    void paisley(){
        int[] l=tones(5,1.1,0,12);int[] ground={7,6,5,3,1};for(int i=0;i<n;i++)role[i]=ground[l[i]];
        int[][] sets={{1,5,7,4},{2,5,1,4},{0,4,1,5},{0,5,4,1},{4,0,5,1}, {2,6,1,5},{0,4,6,2},{2,4,0,6},{0,6,2,1},{5,2,0,4}};
        boolean[] used=new boolean[n];for(int i=0;i<n;i++)used[i]=!valid[i];
        // no motif crosses an eye, a mouth or another feature line
        features(.85,.42,5);float[] away=mmTo(ink);boolean any=false;for(boolean v:ink)any|=v;if(any)for(int i=0;i<n;i++)used[i]|=away[i]<.35*u;away=null;
        float[][] fl=flow(.8*u,3.5*u);float[] dir=fl[0],busy=blur(fl[1],2.2*u);fl=null;float hi=Math.max(1e-6f,rank(busy,.95));
        // Pupils and nostrils stay plain: small dark areas amid detail.
        for(int i=0;i<n;i++)if(busy[i]>.5f*hi&&l[i]<2)used[i]=true;busy=null;boolean[] cloth=used.clone();
        double[] size={42,30,21,15,11,8,6};double least=Math.max(4.6,(2*line+slit)*1.9),sep=Math.max(.42*u,slit*.55);
        int[] order=new int[n];for(int i=0;i<n;i++)order[i]=i;for(int i=n-1;i>0;i--){int j=rnd.nextInt(i+1),t=order[i];order[i]=order[j];order[j]=t;}
        double before=1e9;
        for(int pass=0;pass<size.length;pass++){double s0=Math.max(size[pass]*P,least);if(s0>before*.93)break;before=s0;
            int step=Math.max(1,(int)(n/(n*(double)px*px/(s0*s0)*160)));double odd=pass<2?.30:pass<4?.24:.20;
            for(int t=pass%step;t<n;t+=step){if((t/step&255)==0)StyleKit.checkCancelled();
                int i=order[t];if(used[i])continue;double s=s0*(.94+.12*rnd.nextDouble()),turn=dir[i]+Math.PI/2+rnd.nextGaussian()*.25+(rnd.nextBoolean()?Math.PI:0);
                boolean left=rnd.nextBoolean(),tiny=s<Math.max(12,8*line);double[] b=tiny?left?COMMA:AMMOC:left?BOTEH:HOTEB;
                double x=(i%w+.5)*px,y=(i/w+.5)*px,bead=Math.max(line,.026*s)/2,ring=s>Math.max(25,20*line)?2*bead+1.5*sep:0;
                float[] halo=place(inner(b,1+2.5*(sep+ring)/s),x,y,turn,s,s);int tone=l[i];int[] c={0,0};
                if(!scan(halo,(yy,p,q)->{for(int j=yy*w+p;j<yy*w+q;j++){if(used[j])return false;c[0]++;int e=Math.abs(l[j]-tone);if(e>0)c[1]+=e>1?3:1;}return true;})||c[1]>odd*c[0])continue;
                int[] v=sets[tone+rnd.nextInt(2)*5];drop(b,x,y,turn,s,tiny,v);
                if(ring>0)beads(inner(b,1+2.5*(sep+bead)/s),x,y,turn,s,bead,slit*1.15,v[0]);
                fillMask(halo,used);
            }}
        // An echo line follows every drop through the ground; florets and dots close what is left.
        boolean[] motif=new boolean[n];for(int i=0;i<n;i++)motif[i]=used[i]&&!cloth[i];float[] d=mmTo(motif);motif=null;int[] echo={6,5,3,1,2};double from=sep*.35+slit*.35,to=from+Math.max(line,.55*P);
        for(int i=0;i<n;i++)if(!used[i]&&d[i]>=from&&d[i]<to)role[i]=echo[l[i]];
        for(int i=0;i<n;i++)used[i]|=d[i]<to+slit*.6;
        double petal=Math.max(line*.62,.62*P),floret=petal*1.9;
        for(int pass=0;pass<2;pass++){double r=pass==0?floret+petal:Math.max(line*.62,.70*P),room=r+slit*.35;
            for(int t=0;t<n;t++){if((t&4095)==0)StyleKit.checkCancelled();int i=order[t];if(used[i])continue;double x=(i%w+.5)*px,y=(i/w+.5)*px;float[] halo=place(CIRCLE,x,y,0,room/.42,room/.42);final int tone=l[i];
                if(!scan(halo,(yy,p,q)->{for(int j=yy*w+p;j<yy*w+q;j++)if(used[j]||l[j]!=tone)return false;return true;}))continue;
                int[] v=sets[tone+rnd.nextInt(2)*5];
                if(pass==0){for(int e=0;e<5;e++){double a=e*Math.PI*.4+x;dot(x+floret*Math.cos(a),y+floret*Math.sin(a),petal*1.12,v[0]);}dot(x,y,petal*.95,v[1]);}else dot(x,y,r,v[0]);
                fillMask(place(CIRCLE,x,y,0,(room+slit*.9)/.42,(room+slit*.9)/.42),used);}}
    }
    /** One paisley: rim, field, a seeded eye with rays, and a veined tail. */
    void drop(double[] b,double x,double y,double turn,double s,boolean tiny,int[] v){
        fill(place(b,x,y,turn,s,s),role,v[0]);double rim=Math.max(line,.06*s),cx=x-Math.sin(turn)*.14*s,cy=y+Math.cos(turn)*.14*s,ca=Math.cos(turn),sa=Math.sin(turn);
        if(tiny){dot(cx,cy,Math.max(line*.6,.17*s),v[1]);return;}
        fill(place(inner(b,1-rim/(.4*s)),x,y,turn,s,s),role,v[1]);
        double rd=Math.max(line*.55,.024*s),R=.285*s;int N=(int)(2*Math.PI*R/(2*rd+slit*1.1));
        if(R-rd>.2*s+slit*.8)for(int e=0;e<N;e++){double a=e*2*Math.PI/N;dot(cx+R*Math.cos(a),cy+R*Math.sin(a),rd,v[0]);}
        if(s>18*line){double side=b==BOTEH?1:-1;double[] tail={-.17,-.27,-.03,-.33,.07,-.45};
            for(int e=0;e<6;e+=2){double X=tail[e]*side*s,Y=tail[e+1]*s;dot(x+X*ca-Y*sa,y+X*sa+Y*ca,Math.max(line*.62,.034*s)*(e==4?.9:1),v[2]);}}
        dot(cx,cy,.2*s,v[2]);double wd=Math.max(line,.04*s);
        if(.135*s>1.6*(wd+slit))for(int e=0;e<8;e++){double a=turn+e*Math.PI/4;stroke(cx,cy,cx+.14*s*Math.cos(a),cy+.14*s*Math.sin(a),wd,v[0]);}
        dot(cx,cy,Math.max(line*.6,s*.065),v[3]);
    }
    /** Round beads at even steps along an outline. */
    void beads(double[] p,double x,double y,double turn,double s,double r,double space,int id){
        float[] q=place(p,x,y,turn,s,s);int m=q.length/2;double all=0;for(int i=0;i<m;i++){int j=(i+1)%m;all+=Math.hypot(q[2*j]-q[2*i],q[2*j+1]-q[2*i+1])*px;}
        int k=Math.max(3,(int)(all/(2*r+space)));double gapAt=all/k,next=0,run=0;
        for(int i=0;i<m;i++){int j=(i+1)%m;double d=Math.hypot(q[2*j]-q[2*i],q[2*j+1]-q[2*i+1])*px;while(next<run+d&&next<all-gapAt*.5){double f=(next-run)/d;dot((q[2*i]+(q[2*j]-q[2*i])*f)*px,(q[2*i+1]+(q[2*j+1]-q[2*i+1])*f)*px,r,id);next+=gapAt;}run+=d;}
    }
}
