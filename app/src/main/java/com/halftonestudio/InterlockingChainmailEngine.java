package com.halftonestudio;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;

/**
 * Flat-vinyl interpretation of a European 4-in-1 ring sheet.
 *
 * Each interior ring has two possible links in the course above and two below.
 * The rings genuinely overlap in the 2D projection, and course orientations
 * alternate to show a woven grain rather than a tiled grid. A separate filled
 * L1 silhouette anchors the sheet. Ring contours are unioned by physical vinyl
 * color, never exported as duplicate intersecting cuts on the same sheet.
 */
final class InterlockingChainmailEngine {
    private InterlockingChainmailEngine() {}
    static final class Ring {
        final float x,y,rx,ry,rotation,luminance;
        final int photoRgb,row,col,id;
        final double perceptualLight;
        int slot;
        Ring(float x,float y,float rx,float ry,float rotation,float lum,int rgb,int row,int col,int id){
            this.x=x;this.y=y;this.rx=rx;this.ry=ry;
            this.rotation=rotation;this.luminance=lum;
            this.photoRgb=rgb;this.perceptualLight=PerceptualLayerColorEngine.light(rgb);this.row=row;this.col=col;this.id=id;
        }
    }
    static final class Plan {
        final ArrayList<Ring> rings;
        final int[] occupancy;
        final float pitchX,pitchY,outerRx,outerRy;
        Plan(ArrayList<Ring> rings,int[] occupancy,float px,float py,float rx,float ry){
            this.rings=rings;this.occupancy=occupancy;
            pitchX=px;pitchY=py;outerRx=rx;outerRy=ry;
        }
    }
    static Plan plan(StyleKit.Source src,PatternPortraitTrioEngine.Options o,int[] colors){
        float diameter=Math.max(o.minCutMm*7.0f, 9.7f-4.5f*o.detail/100f);
        float pitchX=diameter*.75f + o.spacingMm*.22f;
        float pitchY=diameter*.43f + o.spacingMm*.09f;
        float rx=diameter*.54f,ry=diameter*.40f;
        // 587: rings two rows apart share column and tilt; at the default sizes their outer edges
        // stood 0.38-0.40 mm apart, a waste channel narrower than the weed gap at every such pair
        // (all of Chainmail's findings on the tablet). Open the row (or column) pitch just enough
        // that separated same-tilt neighbours clear the export weed gap, if the weave of adjacent
        // rows still overlaps; otherwise keep the original lattice.
        float weaveTilt=.26f*(0.84f+o.organic*.0031f),need=o.gapMm+.04f;
        pitchY=clearPitch(pitchY,0f,2f,rx,ry,weaveTilt,need,pitchX,pitchY);
        pitchX=clearPitch(pitchX,1f,0f,rx,ry,weaveTilt,need,pitchX,pitchY);
        ArrayList<Ring> rings=new ArrayList<>();
        int rows=(int)Math.ceil(src.heightMm/pitchY)+2;
        int cols=(int)Math.ceil(src.widthMm/pitchX)+3;
        for(int row=-1;row<=rows;row++){if(((row)&63)==0)CancellationCheckpoint.check();
            if((row&15)==0)StyleKit.checkCancelled();
            float y=row*pitchY;
            // Horizontal half-step creates four candidate links per ring:
            // two above and two below, and no links to same-row neighbors.
            float shift=(row&1)==0?0f:pitchX*.5f;
            for(int col=-1;col<=cols;col++){if(((col)&63)==0)CancellationCheckpoint.check();
                float x=col*pitchX+shift;
                if(!src.validAt(x,y))continue;
                float tilt=((row&1)==0?-.26f:.26f)*(0.84f+o.organic*.0031f);
                rings.add(new Ring(x,y,rx,ry,tilt,src.lumAt(x,y),src.colorAt(x,y),row,col,rings.size()));
            }
        }
        if(rings.isEmpty())return new Plan(rings,new int[colors.length],pitchX,pitchY,rx,ry);
        // Occupancy is assigned from the tones of ACTUAL ring sites, not the
        // source pixel histogram. Sorting exact ties deterministically means a
        // flat photo still fills every enabled overlay swatch when enough rings
        // exist. Physical swatch indices/colors are NEVER sorted or rewritten.
        Integer[] byTone=new Integer[colors.length-1];
        for(int i=0;i<byTone.length;i++)byTone[i]=i+1;
        Arrays.sort(byTone,(a,b)->{
            int comp=Double.compare(PerceptualLayerColorEngine.light(colors[a]),PerceptualLayerColorEngine.light(colors[b]));
            return comp!=0?comp:Integer.compare(a,b);
        });
        ArrayList<Ring> sorted=new ArrayList<>(rings);
        sorted.sort(Comparator.comparingDouble((Ring r)->r.perceptualLight).thenComparingInt(r->r.id));
        int[] occupied=new int[colors.length];
        occupied[0]=1; // Full silhouette base occupies L1.
        for(int i=0;i<sorted.size();i++){if(((i)&63)==0)CancellationCheckpoint.check();
            int rank=(int)((long)i*byTone.length/sorted.size());
            int slot=byTone[Math.min(byTone.length-1,rank)];
            sorted.get(i).slot=slot;
            occupied[slot]++;
        }
        // Retain the cuttable 4-in-1 weave and select the best physical roll.
        // Guard every overlay from becoming empty,
        // including flat photos with indistinguishable site luminance.
        if(byTone.length>1 && rings.size()>byTone.length*3){
            int[] overlays=Arrays.copyOfRange(colors,1,colors.length);
            int[] sites=new int[rings.size()];
            for(int i=0;i<rings.size();i++)sites[i]=rings.get(i).photoRgb;
            PhotoSwatchAssociation association=new PhotoSwatchAssociation(
                overlays,overlays.length,null,sites,null,PhotoSwatchAssociation.TEXTILES);
            
            int max=(int)Math.ceil(rings.size()/(double)byTone.length*1.25);
            for(Ring r:rings){
                CancellationCheckpoint.check();
                int old=r.slot;
                int candidate=association.choose(r.photoRgb)+1;
                if(candidate==old||occupied[old]<=4||occupied[candidate]>=max)continue;
                double oldDistance=PerceptualLayerColorEngine.error(r.photoRgb,colors[old]);
                double newDistance=PerceptualLayerColorEngine.error(r.photoRgb,colors[candidate]);
                if(newDistance<oldDistance*.74){r.slot=candidate;occupied[old]--;occupied[candidate]++;}
            }
        }
        return new Plan(rings,occupied,pitchX,pitchY,rx,ry);
    }


    /** Smallest pitch >= {@code pitch} at which two same-tilt rings offset by (kx, ky) * pitch are
     * either overlapping or at least {@code need} apart, provided adjacent rows (offset
     * (pitchX / 2, pitchY), opposite tilt) still overlap. Pitch unchanged when no change is needed. */
    static float clearPitch(float pitch,float kx,float ky,float rx,float ry,float tilt,float need,float pitchX,float pitchY){
        float c=clearance(kx*pitch,ky*pitch,rx,ry,-tilt,-tilt);
        if(c<=0f||c>=need)return pitch;
        float lo=pitch,hi=pitch+need;
        for(int i=0;i<24;i++){float mid=(lo+hi)*.5f;if(clearance(kx*mid,ky*mid,rx,ry,-tilt,-tilt)>=need)hi=mid;else lo=mid;}
        // The weave: adjacent rows (half a column across, one row down, opposite tilt) must still overlap.
        float px=kx>0?hi:pitchX,py=ky>0?hi:pitchY;
        return clearance(px*.5f,py,rx,ry,-tilt,tilt)>0f?pitch:hi;
    }
    /** Minimum distance between the outer outlines of two ellipse rings (rx, ry), the second offset by
     * (dx, dy), with rotations ta and tb; 0 if they overlap. 128 samples per outline: the vertex
     * sampling error is ~0.001 mm at Chainmail's sizes, far inside the 0.04 mm margin used. */
    static float clearance(float dx,float dy,float rx,float ry,float ta,float tb){
        final int n=128;float[] ax=new float[n],ay=new float[n],bx=new float[n],by=new float[n];
        float ca=(float)Math.cos(ta),sa=(float)Math.sin(ta),cb=(float)Math.cos(tb),sb=(float)Math.sin(tb);
        for(int k=0;k<n;k++){
            double u=2*Math.PI*k/n;float cu=(float)Math.cos(u)*rx,su=(float)Math.sin(u)*ry;
            ax[k]=cu*ca-su*sa;ay[k]=cu*sa+su*ca;bx[k]=dx+cu*cb-su*sb;by[k]=dy+cu*sb+su*cb;
        }
        for(int k=0;k<n;k++){
            if(insideEllipse(ax[k]-dx,ay[k]-dy,rx,ry,tb)||insideEllipse(bx[k],by[k],rx,ry,ta))return 0f;
        }
        float best=Float.MAX_VALUE;
        for(int i=0;i<n;i++)for(int j=0;j<n;j++){float ex=ax[i]-bx[j],ey=ay[i]-by[j];best=Math.min(best,ex*ex+ey*ey);}
        return (float)Math.sqrt(best);
    }
    private static boolean insideEllipse(float x,float y,float rx,float ry,float t){
        float c=(float)Math.cos(-t),s=(float)Math.sin(-t),u=x*c-y*s,v=x*s+y*c;
        return (u*u)/(rx*rx)+(v*v)/(ry*ry)<1f;
    }

    static int render(PatternPortraitTrioEngine.Surface surface,
                      PatternPortraitTrioEngine.Options opts,int[] colors){
        surface.fillValid(0);
        Plan plan=plan(surface.src,opts,colors);
        float[] edge=validBounds(surface);
        if(plan.rings.size()<opts.layers-1)
            throw new IllegalStateException("Not enough cuttable rings to populate all physical colors");
        // Odd/even courses have opposite elliptical grain. Their outlines
        // cross neighboring courses; individual rings are not isolated tiles.
        for(int i=0;i<plan.rings.size();i++){if(((i)&63)==0)CancellationCheckpoint.check();
            if((i&127)==0)StyleKit.checkCancelled();
            Ring ring=plan.rings.get(i);
            float wall=Math.max(Math.max(opts.minCutMm*1.5f,3f*surface.mm),
                plan.outerRy*(.27f+.13f*(1f-ring.luminance)));
            wall=Math.min(wall,ring.ry*.66f);
            wall=borderWall(wall,ring,edge,
                Math.max(opts.minCutMm*1.5f,3f*surface.mm),ring.ry*.66f,opts.minCutMm);
            // Full annulus is a closed cut path; each ring remains weedable.
            // The row-to-row overlap plus opposite tilt produces the weave.
            if(Float.isNaN(wall)){surface.solidEllipse(ring.slot,ring.x,ring.y,ring.rx,ring.ry,ring.rotation);}
            else surface.ellipseRing(ring.slot,ring.x,ring.y,ring.rx,ring.ry,ring.rotation,wall);
        }
        return plan.rings.size();
    }

    /** 587: the cut clip (the editor's no-cut inset, see validBounds) cuts rings wherever the lattice
     * puts them. When it runs nearly tangent to a ring's hole it leaves a hairline strip (hole just
     * inside) or knife-edge C tips (hole just across). Ring positions and outer outlines are kept;
     * only for a ring the clip reaches, the wall is moved to the nearest value at which the hole
     * either clears the clip by a cuttable strip or crosses it with cuttable tips at a steep angle
     * (see the tiers below). Interior rings, and border rings already clean, keep their luminance wall. */
    static final double STEEP=Math.PI/3,TIP=Math.PI/4;
    static float borderWall(float wall,Ring r,float[] edge,float wallMin,float wallMax,float minCut){
        float strip=minCut+.08f;
        if(borderClean(wall,r,edge,strip,STEEP))return wall;
        float c=nearestClean(wall,r,edge,wallMin,wallMax,strip,STEEP);
        if(Float.isNaN(c))c=nearestClean(wall,r,edge,wallMin,wallMax,strip,TIP);
        // A ring whose centre lies within about one hole radius of the border (the first course
        // under the editor's inset, a corner) may have no such wall: every hole in the normal range
        // crosses too shallowly or stops a hairline short. Then a 45 degree crossing is accepted (the
        // inspection allows a tapering dead-end tip; it flags strips and thin tips), and only after
        // that the wall is thickened further, down to a hole 2 x minCut across its short axis.
        if(Float.isNaN(c))c=nearestClean(wall,r,edge,wallMax+.01f,r.ry-2f*minCut,strip,TIP);
        // NaN: no hole of any cuttable size is clean (a corner hole that crosses one border while
        // grazing the other). The caller draws that ring without its hole, never with a sliver.
        return c;
    }
    static float nearestClean(float wall,Ring r,float[] edge,float lo,float hi,float strip,double angle){
        float best=Float.NaN,bestD=Float.MAX_VALUE;
        for(float c=lo;c<=hi+1e-4f;c+=.01f){
            float d=Math.abs(c-wall);
            if(d<bestD&&borderClean(c,r,edge,strip,angle)){best=c;bestD=d;}
        }
        return best;
    }
    /** edge = {left, top, right, bottom} of the cut clip in mm. */
    static boolean borderClean(float wall,Ring r,float[] edge,float strip){return borderClean(wall,r,edge,strip,STEEP);}
    static boolean borderClean(float wall,Ring r,float[] edge,float strip,double angle){
        float a=Math.max(.001f,r.rx-wall),b=Math.max(.001f,r.ry-wall);
        double th=r.rotation,ht=Math.PI*.5-th;
        return edgeClean(edge[0]-r.x,r.rx,r.ry,a,b,th,strip,angle)&&edgeClean(edge[2]-r.x,r.rx,r.ry,a,b,th,strip,angle)
            &&edgeClean(edge[1]-r.y,r.rx,r.ry,a,b,ht,strip,angle)&&edgeClean(edge[3]-r.y,r.rx,r.ry,a,b,ht,strip,angle);
    }
    /** The clip the sheets are cut to is slot 0's traced valid mask, whose straight sides lie on
     * Surface pixel edges. With the editor's no-cut inset (5 mm by default) that rectangle is
     * inset from the artboard (5.08..198.12 mm at 8 in on the tablet), so the border test uses the
     * valid mask's bounding box, not the artboard. */
    static float[] validBounds(PatternPortraitTrioEngine.Surface s){
        int c0=s.w,c1=-1,r0=s.h,r1=-1;
        for(int y=0;y<s.h;y++)for(int x=0;x<s.w;x++)if(s.valid[y*s.w+x]){
            if(x<c0)c0=x;if(x>c1)c1=x;if(y<r0)r0=y;if(y>r1)r1=y;}
        if(c1<0)return new float[]{0f,0f,s.src.widthMm,s.src.heightMm};
        return new float[]{c0*s.mm,r0*s.mm,Math.min(s.src.widthMm,(c1+1)*s.mm),Math.min(s.src.heightMm,(r1+1)*s.mm)};
    }
    /** Vertical cut line at signed offset d from the ring centre (horizontal borders are handled by
     * swapping axes, which maps rotation t to pi/2 - t). */
    static boolean edgeClean(double d,double ox,double oy,double a,double b,double th,double strip,double angle){
        double[] outer=chord(d,ox,oy,th);
        if(outer==null)return true; // the border misses the ring
        double[] hole=chord(d,a,b,th);
        if(hole==null){
            double c=Math.cos(th),s=Math.sin(th),reach=Math.sqrt(a*a*c*c+b*b*s*s);
            return Math.abs(d)-reach>=strip;
        }
        if(hole[0]-outer[0]<strip||outer[1]-hole[1]<strip)return false;
        return crossing(d,hole[0],a,b,th)>=angle&&crossing(d,hole[1],a,b,th)>=angle;
    }
    /** Interval of y where the vertical line x=d crosses the ellipse (semi-axes a, b, rotation th). */
    static double[] chord(double d,double a,double b,double th){
        double c=Math.cos(th),s=Math.sin(th),ia=1/(a*a),ib=1/(b*b);
        double A=s*s*ia+c*c*ib,B=2*c*s*d*(ia-ib),C=d*d*(c*c*ia+s*s*ib)-1,disc=B*B-4*A*C;
        if(disc<=0)return null;
        double q=Math.sqrt(disc);return new double[]{(-B-q)/(2*A),(-B+q)/(2*A)};
    }
    /** Angle between the ellipse outline and the vertical line at (d, y). */
    static double crossing(double d,double y,double a,double b,double th){
        double c=Math.cos(th),s=Math.sin(th),u=c*d+s*y,v=-s*d+c*y;
        double fx=u*c/(a*a)-v*s/(b*b),fy=u*s/(a*a)+v*c/(b*b);
        return Math.acos(Math.min(1,Math.abs(fx)/Math.hypot(fx,fy)));
    }
}
