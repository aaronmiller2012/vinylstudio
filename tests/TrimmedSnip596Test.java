package com.halftonestudio;

import java.util.Random;
import org.locationtech.jts.geom.Geometry;

/** 596: trimming only the edge pieces of a sheet gives a valid sheet even when pieces sit one grid
 *  step apart (the unpolished sheet kept when cut conditioning falls back). */
public final class TrimmedSnip596Test {
    private static final float G=1f/1024; // the backend's vertex grid
    private static float[] tri(double... v){float[] f=new float[v.length];for(int i=0;i<f.length;i++)f[i]=(float)(Math.rint(v[i]/G)*G);return f;}
    public static void main(String[] args){
        JtsVectorBooleanBackend b=new JtsVectorBooleanBackend();Random r=new Random(596);int tried=0,thrown=0;double worst=0;
        for(int k=0;k<20000;k++){
            // A long piece crosses the slanted Snip edge; a small one sits just below its long side.
            double dx=20+r.nextInt(60),dy=1+r.nextInt(12),t=.2+.6*r.nextDouble();
            double cx=dx*t,cy=dy*t;
            Object snip=b.path(new float[][]{tri(-500*G,-500*G,(cx+2)*G,-500*G,(cx-1+r.nextInt(3))*G,500*G,-500*G,500*G)});
            Object edge=b.path(new float[][]{tri(0,0,dx*G,dy*G,0,60*G)});
            double nx=Math.floor(cx)-r.nextInt(3),ny=Math.ceil(nx*dy/dx)-1;
            Object near=b.path(new float[][]{tri(nx*G,ny*G,(nx-6)*G,(ny-30)*G,(nx-1)*G,(ny-30)*G)});
            Geometry e=(Geometry)edge,n=(Geometry)near;
            if(e.isEmpty()||n.isEmpty()||e.intersects(n))continue;
            tried++;
            try{
                Object sheet=b.combine(edge,near,true);
                Geometry out=(Geometry)b.intersectTrimmed(sheet,snip),full=(Geometry)b.intersect(sheet,snip);
                // The same shape as trimming the whole sheet, up to grid rounding along its outline.
                double differs=out.symDifference(full).getArea(),room=G*(full.getLength()+out.getLength());
                if(differs>room)throw new AssertionError("trim lost or added "+differs+" mm2 (rounding explains "+room+"): "+sheet+" | "+snip);
                worst=Math.max(worst,differs/room);
                if(!out.isValid())throw new AssertionError("invalid sheet");
            }catch(IllegalStateException failed){thrown++;}
        }
        if(tried<1000)throw new AssertionError("fixture produced only "+tried+" sheets");
        if(thrown>0)throw new AssertionError(thrown+" of "+tried+" trimmed sheets failed");
        System.out.println("PASS trimmed Snip edge: "+tried+" near-touching sheets stay valid and match a full trim (largest difference "+Math.round(worst*100)+"% of grid rounding)");
    }
}
