package com.halftonestudio;

import java.util.*;

/**
 * 592: lays out Stained Glass the way a glazier leads a window. The photo segmentation of
 * {@link StainedGlassEngine} gives the drawing; this class turns it into panes that could be cut
 * from sheet glass: outlines are rounded, every large or long shape is divided by lead lines at its
 * narrowest place, plain background becomes diamond quarries, and a rectangular picture gets a
 * border of coloured blocks. Pane detail joins panes of one finest layout, so coarser lead lines
 * are always a subset of the finer ones.
 */
final class GlassGlazing {
    static final int DRAWING=0,QUARRY=1,BORDER=2;
    final StainedGlassEngine.Pixels q;
    /** Finest layout: pane of every cell, -1 outside the picture. */
    final int[] pane;final int count;final int[] kind,step;
    /** Distance in mm from every cell to the painted features (eyes, mouth, folds); negative inside. */
    float[] paint;
    private final int[] into,from;private final int merges;

    private GlassGlazing(StainedGlassEngine.Pixels q,int[] pane,int count,int[] kind,int[] step,int[] into,int[] from,int merges){
        this.q=q;this.pane=pane;this.count=count;this.kind=kind;this.step=step;this.into=into;this.from=from;this.merges=merges;}

    /** Pane of every cell at Pane detail 0..1, still numbered 0..count-1 (joined panes keep the larger one's number). */
    int[] level(float detail){return levelAt((int)Math.round((1-Math.max(0,Math.min(1,detail)))*merges));}
    int[] levelAt(int apply){
        apply=Math.max(0,Math.min(merges,apply));
        int[] up=new int[count];for(int i=0;i<count;i++)up[i]=i;
        for(int k=0;k<apply;k++)up[from[k]]=into[k];
        for(int i=0;i<count;i++){int x=i;while(up[x]!=x)x=up[x];up[i]=x;}
        int[] out=new int[pane.length];for(int i=0;i<out.length;i++)out[i]=pane[i]<0?-1:up[pane[i]];
        return out;
    }
    int merges(){return merges;}

    static GlassGlazing build(StyleKit.Source src,StainedGlassEngine.Pixels p,int[] drawing,StainedGlassEngine.Options o){
        final double longSide=Math.max(src.widthMm,src.heightMm);
        final StainedGlassEngine.Pixels q=new StainedGlassEngine.Pixels(src,(float)Math.max(200,Math.min(560,longSide/.30)));
        final int w=q.w,h=q.h,n=w*h;final double py=q.px*q.yScale,cell=q.px*py,shortMm=Math.min(src.widthMm,src.heightMm);
        int[] lab=new int[n];
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){int i=y*w+x;
            lab[i]=!q.valid[i]?-1:drawing[Math.min(p.h-1,(int)((y+.5)*p.h/h))*p.w+Math.min(p.w-1,(int)((x+.5)*p.w/w))];
            if(q.valid[i]&&lab[i]<0)lab[i]=-2;}
        fillUnknown(lab,w,h);
        for(int k=0;k<4;k++)lab=round(lab,w,h,Math.max(2,(int)Math.round(Math.min(2.0,.0085*shortMm)/q.px)));
        Work s=new Work(q,lab,o,cell);
        s.absorb();
        s.divide(Math.max(30+14*o.leadMm,q.validCount*cell/300),shortMm);
        s.border(shortMm);
        s.absorb();
        GlassGlazing g=s.finish(o);g.paint=paint(q,g,o);return g;
    }
    /**
     * Glass painters draw what lead cannot: dark strokes fired onto the pane. Here they are openings
     * that show the lead sheet. A stroke is a place clearly darker than its surroundings.
     */
    private static float[] paint(StainedGlassEngine.Pixels q,GlassGlazing g,StainedGlassEngine.Options o){
        int w=q.w,h=q.h,n=w*h;float[] a=StainedGlassEngine.boxBlur(q.l,q.valid,w,h,Math.max(1,Math.round(.45f/q.px)));a=StainedGlassEngine.boxBlur(a,q.valid,w,h,1);
        float[] b=StainedGlassEngine.boxBlur(q.l,q.valid,w,h,Math.max(3,Math.round(.028f*Math.min(w,h))));b=StainedGlassEngine.boxBlur(b,q.valid,w,h,Math.max(3,Math.round(.02f*Math.min(w,h))));
        float[] v=new float[n];for(int i=0;i<n;i++)v[i]=q.valid[i]?b[i]-a[i]:0;
        float limit=(float)Math.max(7,StainedGlassEngine.percentile(v,q.valid,.885));
        boolean[] on=new boolean[n];for(int i=0;i<n;i++)on[i]=q.valid[i]&&v[i]>limit&&b[i]>30&&g.kind[g.pane[i]]==DRAWING;
        int[] seen=new int[n],queue=new int[n];double cell=q.px*q.px*q.yScale;
        for(int i0=0;i0<n;i0++)if(on[i0]&&seen[i0]==0){int s=0,e=0;queue[e++]=i0;seen[i0]=1;
            while(s<e){int i=queue[s++],x=i%w,y=i/w;for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){int xx=x+dx,yy=y+dy;if(xx<0||yy<0||xx>=w||yy>=h)continue;int j=yy*w+xx;if(on[j]&&seen[j]==0){seen[j]=1;queue[e++]=j;}}}
            if(e*cell<1.6)for(int k=0;k<e;k++)on[queue[k]]=false;}
        float[] d=new float[n];float far=4;for(int i=0;i<n;i++)d[i]=on[i]?0:far;chamfer(d,w,h,q.px,(float)(q.px*q.yScale));
        float[] in=new float[n];for(int i=0;i<n;i++)in[i]=on[i]?far:0;chamfer(in,w,h,q.px,(float)(q.px*q.yScale));
        for(int i=0;i<n;i++)d[i]=on[i]?q.px*.5f-in[i]:d[i]-q.px*.5f;
        return d;
    }
    private static void chamfer(float[] d,int w,int h,float a,float b){float c=(float)Math.hypot(a,b);
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){int i=y*w+x;float m=d[i];if(x>0)m=Math.min(m,d[i-1]+a);if(y>0){m=Math.min(m,d[i-w]+b);if(x>0)m=Math.min(m,d[i-w-1]+c);if(x+1<w)m=Math.min(m,d[i-w+1]+c);}d[i]=m;}
        for(int y=h-1;y>=0;y--)for(int x=w-1;x>=0;x--){int i=y*w+x;float m=d[i];if(x+1<w)m=Math.min(m,d[i+1]+a);if(y+1<h){m=Math.min(m,d[i+w]+b);if(x>0)m=Math.min(m,d[i+w-1]+c);if(x+1<w)m=Math.min(m,d[i+w+1]+c);}d[i]=m;}
    }

    /** Valid cells that the coarse drawing left out take the label of the nearest labelled cell. */
    private static void fillUnknown(int[] lab,int w,int h){
        int n=w*h;int[] queue=new int[n];int a=0,b=0;
        for(int i=0;i<n;i++)if(lab[i]>=0)queue[b++]=i;
        while(a<b){int i=queue[a++],x=i%w,y=i/w;
            if(x>0&&lab[i-1]==-2){lab[i-1]=lab[i];queue[b++]=i-1;}if(x+1<w&&lab[i+1]==-2){lab[i+1]=lab[i];queue[b++]=i+1;}
            if(y>0&&lab[i-w]==-2){lab[i-w]=lab[i];queue[b++]=i-w;}if(y+1<h&&lab[i+w]==-2){lab[i+w]=lab[i];queue[b++]=i+w;}}
        int next=0;for(int l:lab)next=Math.max(next,l+1);
        for(int i=0;i<n;i++)if(lab[i]==-2)lab[i]=next;
    }
    /** Majority vote in a disc: pixel steps and thin spikes go, long curves stay. */
    private static int[] round(int[] lab,int w,int h,int r){
        int[] out=lab.clone();int max=0;for(int l:lab)max=Math.max(max,l);int[] votes=new int[max+1],seen=new int[(2*r+1)*(2*r+1)];
        int[] span=new int[2*r+1];for(int d=-r;d<=r;d++)span[d+r]=(int)Math.sqrt(r*r-d*d+.5);
        for(int y=0;y<h;y++){if((y&31)==0)StyleKit.checkCancelled();for(int x=0;x<w;x++){int i=y*w+x,own=lab[i];if(own<0)continue;
            boolean edge=false;
            for(int d=-r;d<=r&&!edge;d+=r){int yy=y+d;if(yy<0||yy>=h)continue;for(int e=-r;e<=r;e+=r){int xx=x+e;if(xx>=0&&xx<w&&lab[yy*w+xx]!=own){edge=true;break;}}}
            if(!edge)for(int e=-r;e<=r&&!edge;e++)edge=x+e>=0&&x+e<w&&lab[i+e]!=own||y+e>=0&&y+e<h&&lab[i+e*w]!=own;
            if(!edge)continue;
            int k=0;
            for(int d=-r;d<=r;d++){int yy=y+d;if(yy<0||yy>=h)continue;int s=span[d+r];
                for(int xx=Math.max(0,x-s),to=Math.min(w-1,x+s);xx<=to;xx++){int l=lab[yy*w+xx];if(l<0)continue;if(votes[l]++==0)seen[k++]=l;}}
            int best=own;for(int j=0;j<k;j++)if(votes[seen[j]]>votes[best]||votes[seen[j]]==votes[best]&&seen[j]<best&&best!=own)best=seen[j];
            for(int j=0;j<k;j++)votes[seen[j]]=0;out[i]=best;}}
        return out;
    }

    private static final class Work{
        final StainedGlassEngine.Pixels q;final int w,h,n;final double cell,py;final StainedGlassEngine.Options o;
        int[] lab,kind,step;int count;final int[] queue;
        Work(StainedGlassEngine.Pixels q,int[] lab,StainedGlassEngine.Options o,double cell){this.q=q;this.lab=lab;this.o=o;this.cell=cell;w=q.w;h=q.h;n=w*h;py=q.px*q.yScale;queue=new int[n];
            int max=0;for(int l:lab)max=Math.max(max,l+1);kind=new int[max];step=new int[max];count=max;split();}
        /** Gives every connected part its own number. */
        void split(){
            int[] out=new int[n];Arrays.fill(out,-1);int[] k=new int[64],s=new int[64];int c=0;
            for(int i0=0;i0<n;i0++){if(lab[i0]<0||out[i0]>=0)continue;if((c&15)==0)StyleKit.checkCancelled();
                if(c==k.length){k=Arrays.copyOf(k,c*2);s=Arrays.copyOf(s,c*2);}
                int l=lab[i0],a=0,b=0;k[c]=kind[l];s[c]=step[l];queue[b++]=i0;out[i0]=c;
                while(a<b){int i=queue[a++],x=i%w;
                    if(x>0&&out[i-1]<0&&lab[i-1]==l){out[i-1]=c;queue[b++]=i-1;}if(x+1<w&&out[i+1]<0&&lab[i+1]==l){out[i+1]=c;queue[b++]=i+1;}
                    if(i>=w&&out[i-w]<0&&lab[i-w]==l){out[i-w]=c;queue[b++]=i-w;}if(i+w<n&&out[i+w]<0&&lab[i+w]==l){out[i+w]=c;queue[b++]=i+w;}}
                c++;}
            lab=out;kind=Arrays.copyOf(k,Math.max(1,c));step=Arrays.copyOf(s,Math.max(1,c));count=c;
        }
        /** Largest distance from a pane's cells to its outline, in mm: the glass that survives the lead. */
        double[] cores(){
            float[] d=new float[n];float big=1e6f,a=q.px,b=(float)py,c=(float)Math.hypot(a,b);
            for(int y=0;y<h;y++)for(int x=0;x<w;x++){int i=y*w+x,l=lab[i];
                boolean edge=x==0||y==0||x+1==w||y+1==h||lab[i-1]!=l||lab[i+1]!=l||lab[i-w]!=l||lab[i+w]!=l;d[i]=edge?.5f*Math.min(a,b):big;}
            for(int y=1;y<h;y++)for(int x=1;x+1<w;x++){int i=y*w+x;d[i]=Math.min(d[i],Math.min(Math.min(d[i-1]+a,d[i-w]+b),Math.min(d[i-w-1],d[i-w+1])+c));}
            double[] core=new double[count];
            for(int y=h-2;y>=0;y--)for(int x=w-2;x>0;x--){int i=y*w+x;d[i]=Math.min(d[i],Math.min(Math.min(d[i+1]+a,d[i+w]+b),Math.min(d[i+w-1],d[i+w+1])+c));
                if(lab[i]>=0&&d[i]>core[lab[i]])core[lab[i]]=d[i];}
            return core;
        }
        /** Panes too small or too thin to cut join the neighbour with the longest common lead of the same kind. */
        void absorb(){
            final double need=o.leadMm*.5+Math.max(.55,o.minNeckMm*1.6),least=Math.max(o.minPieceAreaMm2*1.4,Math.pow(2.6+o.leadMm,2));
            for(int pass=0;pass<8;pass++){StyleKit.checkCancelled();
                double[] core=cores();int[] size=new int[count];for(int l:lab)if(l>=0)size[l]++;
                HashMap<Long,Integer> edge=edges();
                int[] to=new int[count];double[] best=new double[count];Arrays.fill(to,-1);
                for(Map.Entry<Long,Integer> e:edge.entrySet()){int a=(int)(e.getKey()>>32),b=(int)(long)e.getKey();
                    for(int t=0;t<2;t++){int x=t==0?a:b,y=t==0?b:a;
                        if(size[x]*cell>=least&&core[x]>=need)continue;
                        double v=e.getValue()*(kind[x]==kind[y]?1000:kind[x]==BORDER||kind[y]==BORDER?.001:1)+size[y]*1e-7-y*1e-12;
                        if(v>best[x]){best[x]=v;to[x]=y;}}}
                int changed=0;int[] up=new int[count];for(int i=0;i<count;i++)up[i]=i;
                Integer[] order=new Integer[count];for(int i=0;i<count;i++)order[i]=i;Arrays.sort(order,(x,y)->size[x]!=size[y]?Integer.compare(size[x],size[y]):Integer.compare(x,y));
                boolean[] used=new boolean[count];
                for(int x:order)if(to[x]>=0&&!used[x]&&up[to[x]]==to[x]){up[x]=to[x];used[to[x]]=true;changed++;}
                if(changed==0)break;
                for(int i=0;i<n;i++)if(lab[i]>=0)lab[i]=up[lab[i]];
                split();
            }
        }
        HashMap<Long,Integer> edges(){
            HashMap<Long,Integer> e=new HashMap<>();
            for(int y=0;y<h;y++)for(int x=0;x<w;x++){int i=y*w+x,a=lab[i];if(a<0)continue;
                for(int t=0;t<2;t++){if(t==0?x+1>=w:y+1>=h)continue;int b=lab[t==0?i+1:i+w];if(b<0||b==a)continue;
                    e.merge(((long)Math.min(a,b)<<32)|Math.max(a,b),1,Integer::sum);}}
            return e;
        }
        void divide(double target,double shortMm){
            int regions=count;int[] size=new int[count],rim=new int[count];double[] sum=new double[count],sq=new double[count];
            for(int i=0;i<n;i++){int l=lab[i];if(l<0)continue;size[l]++;sum[l]+=q.l[i];sq[l]+=q.l[i]*q.l[i];int x=i%w,y=i/w;
                if(x==0||y==0||x+1==w||y+1==h||lab[i-1]<0||lab[i+1]<0||lab[i-w]<0||lab[i+w]<0)rim[l]++;}
            int[] start=new int[count+1];for(int l:lab)if(l>=0)start[l+1]++;for(int i=0;i<count;i++)start[i+1]+=start[i];
            int[] cells=new int[start[count]],at=start.clone();for(int i=0;i<n;i++)if(lab[i]>=0)cells[at[lab[i]]++]=i;
            next=count;
            double pitch=Math.max(6+2*o.leadMm,.095*shortMm);
            for(int r=0;r<regions;r++){
                double sd=Math.sqrt(Math.max(0,sq[r]/size[r]-Math.pow(sum[r]/size[r],2)));
                boolean plain=size[r]>.055*q.validCount&&sd<8&&rim[r]>.10*Math.sqrt(size[r]);
                if(plain)quarries(cells,start[r],start[r+1],pitch);
                else cut(cells,start[r],start[r+1],target,0);
            }
            split();
        }
        int next;
        int fresh(int k,int s){if(next>=kind.length){kind=Arrays.copyOf(kind,next*2+16);step=Arrays.copyOf(step,kind.length);}kind[next]=k;step[next]=s;return next++;}
        void quarries(int[] cells,int a,int b,double pitch){
            HashMap<Long,Integer> id=new HashMap<>();
            for(int c=a;c<b;c++){int i=cells[c];double x=(i%w+.5)*q.px-w*q.px*.5,y=((i/w)+.5)*py-h*py*.5;
                long u=(long)Math.floor((x+y/1.45)/pitch),v=(long)Math.floor((x-y/1.45)/pitch),key=(u<<32)^(v&0xffffffffL);
                Integer l=id.get(key);if(l==null){l=fresh(QUARRY,(int)Math.floorMod(u*2+v*3,7));id.put(key,l);}lab[i]=l;}
        }
        /** Divides cells[a..b) along its shortest balanced straight cut until the pieces are pane sized. */
        void cut(int[] cells,int a,int b,double target,int depth){
            int m=b-a;double area=m*cell;double mx=0,my=0;for(int c=a;c<b;c++){mx+=cells[c]%w;my+=cells[c]/w;}mx/=m;my/=m;
            double xx=0,yy=0,xy=0;for(int c=a;c<b;c++){double x=(cells[c]%w-mx)*q.px,y=(cells[c]/w-my)*py;xx+=x*x;yy+=y*y;xy+=x*y;}
            xx/=m;yy/=m;xy/=m;double root=Math.sqrt(Math.max(0,(xx-yy)*(xx-yy)/4+xy*xy)),major=Math.sqrt(12*((xx+yy)/2+root));
            // A long or winding shape cannot be cut from glass in one piece, whatever its area.
            double spread=(xx+yy)*2*Math.PI/area;boolean awkward=spread>2.1&&area>target*.45;
            if(depth>10||area<target*.42||area<=target&&!awkward&&major<2.4*Math.sqrt(target)){return;}
            if((++calls&7)==0)StyleKit.checkCancelled();
            int jump=Math.max(1,m/6000);double best=1e18,bc=0,bs=0,bo=0;double reach=major*.22;
            for(int k=0;k<16;k++){double t=Math.PI*k/16,c=Math.cos(t),s=Math.sin(t);
                for(int f=-3;f<=3;f++){double off=f*reach/3;int near=0,left=0,total=0;
                    for(int e=a;e<b;e+=jump){double d=(cells[e]%w-mx)*q.px*c+(cells[e]/w-my)*py*s-off;total++;if(d<0)left++;if(Math.abs(d)<q.px)near++;}
                    double balance=Math.min(left,total-left)/(double)total;if(balance<.16)continue;
                    double length=near*(double)jump*cell/(2*q.px),v=length/Math.pow(balance,.75)*(1+.02*Math.abs(f));
                    if(v<best){best=v;bc=c;bs=s;bo=off;}}}
            if(best>1e17)return;
            int i=a,j=b-1;while(i<=j){double d=(cells[i]%w-mx)*q.px*bc+(cells[i]/w-my)*py*bs-bo;if(d<0)i++;else{int t=cells[i];cells[i]=cells[j];cells[j--]=t;}}
            int l=fresh(DRAWING,0);for(int c=i;c<b;c++)lab[cells[c]]=l;
            cut(cells,a,i,target,depth+1);cut(cells,i,b,target,depth+1);
        }
        int calls;
        /** Coloured blocks with square corners around a rectangular picture. A Snip or circle has none. */
        void border(double shortMm){
            int x0=w,y0=h,x1=-1,y1=-1;for(int i=0;i<n;i++)if(lab[i]>=0){int x=i%w,y=i/w;x0=Math.min(x0,x);x1=Math.max(x1,x);y0=Math.min(y0,y);y1=Math.max(y1,y);}
            if(x1<0||q.validCount<(x1-x0+1)*(y1-y0+1))return;
            double W=(x1-x0+1)*q.px,H=(y1-y0+1)*py,band=Math.max(3.4+o.leadMm,.058*Math.min(W,H));if(Math.min(W,H)<9*band)return;
            int nx=Math.max(3,(int)Math.round((W-2*band)/(band*1.9))|1),ny=Math.max(3,(int)Math.round((H-2*band)/(band*1.9))|1);
            next=count;int[] ids=new int[2*(nx+ny)+4];Arrays.fill(ids,-1);
            for(int y=y0;y<=y1;y++)for(int x=x0;x<=x1;x++){double X=(x-x0+.5)*q.px,Y=(y-y0+.5)*py;boolean l=X<band,r=X>W-band,t=Y<band,b=Y>H-band;if(!(l||r||t||b))continue;
                int id,s;
                if((l||r)&&(t||b)){id=(l?0:1)+(t?0:2);s=0;}
                else if(t||b){int k=Math.min(nx-1,(int)((X-band)/(W-2*band)*nx));id=4+k+(t?0:nx);s=1+Math.min(k,nx-1-k);}
                else{int k=Math.min(ny-1,(int)((Y-band)/(H-2*band)*ny));id=4+2*nx+k+(l?0:ny);s=1+Math.min(k,ny-1-k)+(nx+1)/2;}
                if(ids[id]<0)ids[id]=fresh(BORDER,s);lab[y*w+x]=ids[id];}
            split();
        }
        GlassGlazing finish(StainedGlassEngine.Options o){
            double[] m=new double[count],L=new double[count],A=new double[count],B=new double[count];
            for(int i=0;i<n;i++){int l=lab[i];if(l<0)continue;m[l]++;L[l]+=q.l[i];A[l]+=q.a[i];B[l]+=q.b[i];}
            ArrayList<HashMap<Integer,Integer>> adj=new ArrayList<>();for(int i=0;i<count;i++)adj.add(new HashMap<>());
            int[] per=new int[count];int free=0;for(int i=0;i<count;i++)if(kind[i]==DRAWING)free++;
            for(Map.Entry<Long,Integer> e:edges().entrySet()){int a=(int)(e.getKey()>>32),b=(int)(long)e.getKey();adj.get(a).put(b,e.getValue());adj.get(b).put(a,e.getValue());per[a]+=e.getValue();per[b]+=e.getValue();}
            int floor=Math.max(4,(int)Math.round(free*.34)),k=0;int[] into=new int[count],from=new int[count];
            while(free>floor){if((k&15)==0)StyleKit.checkCancelled();double best=1e30;int ba=-1,bb=-1;
                for(int a=0;a<count;a++){if(kind[a]!=DRAWING)continue;for(Map.Entry<Integer,Integer> e:adj.get(a).entrySet()){int b=e.getKey();if(b<=a||kind[b]!=DRAWING)continue;
                    double dl=L[a]/m[a]-L[b]/m[b],da=A[a]/m[a]-A[b]/m[b],db=B[a]/m[a]-B[b]/m[b],p=per[a]+per[b]-2.0*e.getValue(),round=p*p/(4*Math.PI*(m[a]+m[b]));
                    double v=(12+dl*dl+da*da+db*db)*m[a]*m[b]/(m[a]+m[b])*(.5+round);
                    if(v<best||v==best&&(a<ba||a==ba&&b<bb)){best=v;ba=a;bb=b;}}}
                if(ba<0)break;
                int a=m[ba]>=m[bb]?ba:bb,b=a==ba?bb:ba,shared=adj.get(a).get(b);
                into[k]=a;from[k++]=b;m[a]+=m[b];L[a]+=L[b];A[a]+=A[b];B[a]+=B[b];per[a]+=per[b]-2*shared;
                for(Map.Entry<Integer,Integer> e:adj.get(b).entrySet()){int c=e.getKey();adj.get(c).remove(b);if(c==a)continue;adj.get(a).merge(c,e.getValue(),Integer::sum);adj.get(c).merge(a,e.getValue(),Integer::sum);}
                adj.get(b).clear();kind[b]=DRAWING-1;free--;}
            for(int i=0;i<k;i++)kind[from[i]]=DRAWING;
            return new GlassGlazing(q,lab,count,kind,step,into,from,k);
        }
    }

    /**
     * Glass colour of every pane in {@code owner}. Tone decides first, stretched over the lightness of
     * the chosen sheets; hue decides among sheets of similar tone, and counts less the greyer the photo
     * is, so a grey or brown photo still becomes coloured glass.
     */
    int[] colours(int[] owner,int[] palette,boolean chosen){
        double[] m=new double[count],L=new double[count],A=new double[count],B=new double[count];
        for(int i=0;i<owner.length;i++){int l=owner[i];if(l<0)continue;m[l]++;L[l]+=q.l[i];A[l]+=q.a[i];B[l]+=q.b[i];}
        int k=palette.length;float[][] g=new float[k][];double lo=1e9,hi=-1e9;for(int c=0;c<k;c++){g[c]=StyleKit.toLab(palette[c]);lo=Math.min(lo,g[c][0]);hi=Math.max(hi,g[c][0]);}
        float[] all=new float[q.validCount];int t=0;for(int i=0;i<owner.length;i++)if(q.valid[i]&&t<all.length)all[t++]=q.l[i];Arrays.sort(all);
        double p0=all[(int)(all.length*.04)],p1=Math.max(p0+18,all[(int)(all.length*.96)]);
        Integer[] vivid=new Integer[k];double[] sat=new double[k];for(int c=0;c<k;c++){vivid[c]=c;sat[c]=Math.hypot(g[c][1],g[c][2]);}
        Arrays.sort(vivid,(x,y)->sat[x]!=sat[y]?Double.compare(sat[y],sat[x]):Integer.compare(x,y));
        int[] out=new int[count];
        for(int l=0;l<count;l++){if(m[l]==0)continue;
            if(kind[l]==BORDER){out[l]=vivid[step[l]%k];continue;}
            double tone=L[l]/m[l],a=A[l]/m[l],b=B[l]/m[l],chroma=Math.hypot(a,b),w=chosen?chroma/(chroma+14):1;
            if(chosen){tone=lo+(hi-lo)*Math.max(0,Math.min(1,(tone-p0)/(p1-p0)));double up=Math.min(3,Math.max(1,55/(chroma+8)));a*=up;b*=up;}
            int first=0,second=0;double d1=1e18,d2=1e18;
            for(int c=0;c<k;c++){double dl=tone-g[c][0],da=a-g[c][1],db=b-g[c][2],d=1.5*dl*dl+(chosen?.45:1)*w*(da*da+db*db);
                if(d<d1){d2=d1;second=first;d1=d;first=c;}else if(d<d2){d2=d;second=c;}}
            out[l]=kind[l]==QUARRY&&step[l]%3==0&&k>2&&Math.abs(g[first][0]-g[second][0])<30?second:first;}
        return out;
    }
}
