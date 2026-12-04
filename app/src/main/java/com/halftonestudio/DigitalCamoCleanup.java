package com.halftonestudio;

import java.util.Arrays;

/**
 * Build 584: removes the isolated "dots" from Digital Camouflage.
 *
 * Measured on a portrait (8 in, detail 94, 9 sheets; build 583), the dots have three sources:
 *  1. painted blocks leave pinholes where the solid L1 base shows (no cell is ever assigned
 *     to L1, so any visible base inside the artwork is an artifact): 143 exposures;
 *  2. the tone-rank occlusion re-labels the stack in 2 px steps, cutting blocks into
 *     sub-millimetre fragments: 3,354 visible pieces under 1.1 mm2;
 *  3. per-sheet conditioning and tracing then erase some of those fragments independently,
 *     exposing whatever lies below (264 pieces under 1.1 mm2 and 159 base exposures remain).
 *
 * This pass works on the VISIBLE label map (the top inked sheet of each pixel), with
 * 4-connected components and square (orthogonal) morphology so the digital look stays
 * pixel-square. It never blurs, never raises the minimum cut width and never moves a
 * block boundary except to dissolve a piece that is smaller than the physical camo unit.
 * Each change is one of two cut-safe edits: fill a hole in a sheet (extend the surrounding
 * visible sheet over the dot) or remove an island from the sheets above the surrounding
 * one. Lower, hidden vinyl is kept. A small block is kept when the photograph clearly
 * prefers its tone over its neighbor's (eye highlights, pupils, nostrils).
 */
final class DigitalCamoCleanup {
    private DigitalCamoCleanup(){}

    static final class Stats {
        int basePixelsFilled, piecesDissolved, slivers, piecesKeptByPhoto;
        @Override public String toString(){
            return basePixelsFilled+" base px filled, "+piecesDissolved+" dots dissolved, "+
                slivers+" sliver px, "+piecesKeptByPhoto+" small photo blocks kept";
        }
    }

    /**
     * @param toneRankOfSlot rank of each sheet in the photo tone order (L1 unused), as in the
     *        occlusion pass; @param thresholds photo luminance thresholds between ranks.
     * @param unitMm the physical camo unit (smallest designed block side).
     * @param sliverRadiusPx square opening radius used to find slivers; 0 disables.
     * @param strict after mask conditioning: only provably cut-safe edits. A dot is filled
     *        only when one sheet encloses it completely (a hole of that sheet), an upper piece
     *        is removed only when it is free-standing in every sheet it is cut from, and
     *        nothing on the artwork edge is touched (conditioning trimmed the stair-step rim).
     */
    static Stats clean(PatternPortraitTrioEngine.Surface s,int[] toneRankOfSlot,float[] thresholds,
                       float unitMm,int sliverRadiusPx,boolean strict,int rimPx){
        final int w=s.w,h=s.h,n=w*h,layers=s.ink.length;
        Stats st=new Stats();
        if(layers<2)return st;
        int[] top=new int[n];
        boolean anyOverlay=false;
        for(int i=0;i<n;i++){
            if(!s.valid[i]){top[i]=-1;continue;}
            int v=0;for(int l=layers-1;l>0;l--)if(s.ink[l][i]){v=l;break;}
            top[i]=v;if(v>0)anyOverlay=true;
        }
        if(!anyOverlay)return st;
        int[] queue=new int[n];
        // 1) Base exposures: give each visible-base pixel the nearest visible overlay
        //    (geodesic, 4-connected, inside the artwork). Fills holes only.
        int[] label=top.clone();
        // The artwork rim is left to mask conditioning: its stair-stepped silhouette teeth are
        // trimmed there for cut safety, and refilling them only recreates necks.
        boolean[] rim=rimPx>0?nearEdge(s.valid,w,h,rimPx):null;
        if(rim!=null)for(int i=0;i<n;i++)if(rim[i]&&label[i]==0)label[i]=-2;
        int head=0,tail=0;
        if(!strict)for(int i=0;i<n;i++)if(label[i]>0)queue[tail++]=i;
        while(head<tail){
            if((head&65535)==0)CancellationCheckpoint.check();
            int j=queue[head++],x=j%w,lab=label[j];
            if(x>0&&label[j-1]==0){label[j-1]=lab;queue[tail++]=j-1;}
            if(x<w-1&&label[j+1]==0){label[j+1]=lab;queue[tail++]=j+1;}
            if(j>=w&&label[j-w]==0){label[j-w]=lab;queue[tail++]=j-w;}
            if(j+w<n&&label[j+w]==0){label[j+w]=lab;queue[tail++]=j+w;}
        }
        for(int i=0;i<n;i++){if(label[i]==-2)label[i]=0;if(top[i]==0&&label[i]>0)st.basePixelsFilled++;}
        // 2) Small pieces (4-connected components below the physical camo unit) and slivers
        //    (parts thinner than the conditioning opening, which would otherwise be erased
        //    sheet by sheet and expose the stack below; square kernel) are dissolved in turn,
        //    since merging a piece can leave a new sliver and vice versa.
        final float px=s.mm*s.mm;
        final int hard=Math.max(2,Math.round(.75f*unitMm*unitMm/px));
        final int soft=Math.max(hard+1,Math.round(2.0f*unitMm*unitMm/px));
        int[] comp=new int[n];
        int[] boundary=new int[layers];
        for(int round=0;round<(sliverRadiusPx>0?3:1);round++){
            dissolveSmall(s,label,top,queue,comp,boundary,thresholds,toneRankOfSlot,hard,soft,strict,st,round==0);
            if(sliverRadiusPx<=0)break;
            int slivers=dissolveSlivers(label,w,h,layers,sliverRadiusPx,queue);
            st.slivers+=slivers;
            if(slivers==0)break;
        }
        if(sliverRadiusPx>0)dissolveSmall(s,label,top,queue,comp,boundary,thresholds,toneRankOfSlot,hard,soft,strict,st,false);
        // 3) Write the cleaned visible map back as cut-safe sheet edits.
        for(int i=0;i<n;i++){
            int k=top[i],m=label[i];
            if(k<0||m==k||m<=0)continue;
            if(m<k)for(int l=m+1;l<=k;l++)s.ink[l][i]=false; // remove an island from upper sheets
            s.ink[m][i]=true;                                  // fill a hole in the surrounding sheet
        }
        return st;
    }
    private static void dissolveSmall(PatternPortraitTrioEngine.Surface s,int[] label,int[] top,int[] queue,int[] comp,
            int[] boundary,float[] thresholds,int[] toneRankOfSlot,int hard,int soft,boolean strict,Stats st,boolean countKept){
        final int w=s.w,h=s.h,n=w*h,layers=s.ink.length;
        int head,tail;
        for(int pass=0;pass<3;pass++){
            Arrays.fill(comp,-1);int changed=0,id=0;
            for(int i=0;i<n;i++){
                if(label[i]<0||comp[i]>=0||(label[i]==0&&!strict))continue;
                if((id&255)==0)CancellationCheckpoint.check();
                int lab=label[i];head=0;tail=0;queue[tail++]=i;comp[i]=id;
                Arrays.fill(boundary,0);
                boolean edge=false;int outside=0;
                while(head<tail){
                    int j=queue[head++],x=j%w,y=j/w;
                    for(int k=0;k<4;k++){
                        int q=k==0?(x>0?j-1:-1):k==1?(x<w-1?j+1:-1):k==2?(y>0?j-w:-1):(y<h-1?j+w:-1);
                        if(q<0||label[q]<0){edge=true;continue;}
                        if(label[q]==lab){if(comp[q]<0){comp[q]=id;queue[tail++]=q;}}
                        else{outside++;if(label[q]>0)boundary[label[q]]++;}
                    }
                }
                id++;
                if(tail>=soft)continue;
                int m=-1,best=0;
                for(int l=1;l<layers;l++)if(boundary[l]>best){best=boundary[l];m=l;}
                if(m<0)continue; // isolated by the artwork edge only: nothing to merge into
                if(strict&&(edge||best!=outside||!freeStanding(s,queue,tail,lab,m,w,h,comp,id-1)))continue;
                if(tail>=hard&&lab>0){
                    // Photo tone of the piece, sampled only for the few pieces that need it.
                    double lum=0;
                    for(int z=0;z<tail;z++){int j=queue[z];lum+=s.src.lumAt((j%w+.5f)*s.mm,(j/w+.5f)*s.mm);}
                    int t=rank((float)(lum/tail),thresholds);
                    if(Math.abs(t-toneRankOfSlot[lab])+1<=Math.abs(t-toneRankOfSlot[m])){if(countKept&&pass==0)st.piecesKeptByPhoto++;continue;}
                }
                for(int z=0;z<tail;z++)label[queue[z]]=m;
                st.piecesDissolved++;changed++;
            }
            if(changed==0)break;
        }
    }
    /** Pixels within r (Chebyshev) of the artwork edge or the outside. */
    static boolean[] nearEdge(boolean[] valid,int w,int h,int r){
        int[] dx=new int[w*h];
        for(int y=0;y<h;y++){
            int last=-1_000_000;
            for(int x=0;x<w;x++){int i=y*w+x;if(!valid[i])last=x;dx[i]=x-last;}
            last=1_000_000;
            for(int x=w-1;x>=0;x--){int i=y*w+x;if(!valid[i])last=x;dx[i]=Math.min(dx[i],last-x);
                if(x<r||x>=w-r)dx[i]=0;}
        }
        boolean[] out=new boolean[w*h];
        for(int x=0;x<w;x++)for(int y=0;y<h;y++){
            boolean near=y<r||y>=h-r;
            for(int d=-r;d<=r&&!near;d++){int yy=y+d;if(yy<0||yy>=h||dx[yy*w+x]<=r)near=true;}
            out[y*w+x]=near;
        }
        return out;
    }
    /** Every sheet between the surrounding label m and the piece's label k must hold this
     * piece as an island: no 4-neighbor outside the piece is inked on that sheet. */
    private static boolean freeStanding(PatternPortraitTrioEngine.Surface s,int[] pixels,int count,int k,int m,
                                        int w,int h,int[] comp,int id){
        if(k<=m)return true; // hole fill of an upper sheet
        for(int z=0;z<count;z++){
            int j=pixels[z],x=j%w,y=j/w;
            for(int t=0;t<4;t++){
                int q=t==0?(x>0?j-1:-1):t==1?(x<w-1?j+1:-1):t==2?(y>0?j-w:-1):(y<h-1?j+w:-1);
                if(q<0||comp[q]==id)continue;
                for(int l=m+1;l<=k;l++)if(s.ink[l][j]&&s.ink[l][q])return false;
            }
        }
        return true;
    }
    static int rank(float tone,float[] thresholds){
        int r=0;while(r<thresholds.length&&tone>thresholds[r])r++;return r;
    }
    /** Pixels of a visible region removed by a square opening of the given radius are
     * re-labelled to their most common 4-neighbor label that survives the opening. */
    private static int dissolveSlivers(int[] label,int w,int h,int layers,int r,int[] scratch){
        final int n=w*h;
        boolean[] keep=new boolean[n];
        int[] run=new int[Math.max(w,h)];
        // keep[i] = i survives open(label==label[i]) with a (2r+1)^2 square: separable
        // erosion then dilation, evaluated per label via the run-length of equal labels.
        int[] er=new int[n];
        // horizontal erosion: distance to the label boundary along the row
        for(int y=0;y<h;y++){
            int x=0;
            while(x<w){
                int i=y*w+x,lab=label[i],x1=x;
                while(x1<w&&label[y*w+x1]==lab)x1++;
                for(int q=x;q<x1;q++)er[y*w+q]=Math.min(q-x,x1-1-q);
                x=x1;
            }
        }
        boolean[] ero=new boolean[n];
        // vertical: pixel is in the eroded set if, for every row offset in [-r,r], the pixel at
        // that offset has the same label and horizontal slack >= r.
        for(int x=0;x<w;x++){
            int y=0;
            while(y<h){
                int lab=label[y*w+x],y1=y;
                while(y1<h&&label[y1*w+x]==lab)y1++;
                if(lab>0){
                    // sliding window minimum of er over [y-r,y+r] restricted to the run
                    for(int q=y;q<y1;q++){
                        if(q-y<r||y1-1-q<r){continue;}
                        int mn=Integer.MAX_VALUE;
                        for(int d=-r;d<=r&&mn>=r;d++)mn=Math.min(mn,er[(q+d)*w+x]);
                        if(mn>=r)ero[q*w+x]=true;
                    }
                }
                y=y1;
            }
        }
        // dilation of the eroded set by the same square, restricted to the same label
        for(int y=0;y<h;y++){
            if((y&63)==0)CancellationCheckpoint.check();
            for(int x=0;x<w;x++){
                int i=y*w+x;if(!ero[i])continue;int lab=label[i];
                for(int dy=-r;dy<=r;dy++){int yy=y+dy;if(yy<0||yy>=h)continue;
                    for(int dx=-r;dx<=r;dx++){int xx=x+dx;if(xx<0||xx>=w)continue;
                        int j=yy*w+xx;if(label[j]==lab)keep[j]=true;}}
            }
        }
        int changed=0;
        int[] count=new int[layers];
        int[] next=label.clone();
        for(int i=0;i<n;i++){
            if(label[i]<=0||keep[i])continue;
            int x=i%w,y=i/w;Arrays.fill(count,0);
            int best=-1,bestCount=0;
            for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
                if((dx==0)==(dy==0))continue; // 4-neighbors
                int xx=x+dx,yy=y+dy;if(xx<0||yy<0||xx>=w||yy>=h)continue;
                int j=yy*w+xx;int l=label[j];
                if(l<=0||l==label[i]||!keep[j])continue;
                if(++count[l]>bestCount){bestCount=count[l];best=l;}
            }
            if(best>0){next[i]=best;changed++;}
        }
        System.arraycopy(next,0,label,0,n);
        return changed;
    }
}
