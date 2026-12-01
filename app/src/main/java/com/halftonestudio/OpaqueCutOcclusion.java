package com.halftonestudio;

/** Conservative whole-piece occlusion proof. Never trims or splits a cut. */
final class OpaqueCutOcclusion {
    private OpaqueCutOcclusion() {}

    private static boolean finitePolygon(float[] p) {
        if(p==null||p.length<6||p.length>512||(p.length&1)!=0)return false;
        for(float v:p)if(!Float.isFinite(v))return false;
        return true;
    }

    static boolean fullyCovered(float[] lower,float[] upper,double marginPx) {
        if(!finitePolygon(lower)||!finitePolygon(upper)||
           !Double.isFinite(marginPx)||marginPx<=0)return false;
        // Establish orientation using coordinates relative to the first vertex.
        // Repeated vertices can encode a multiply wound ring; reject them.
        for(int i=0;i<upper.length;i+=2)for(int j=i+2;j<upper.length;j+=2)
            if(upper[i]==upper[j]&&upper[i+1]==upper[j+1])return false;
        double area=0,ox=upper[0],oy=upper[1];
        for(int i=2;i<upper.length-2;i+=2)
            area+=((double)upper[i]-ox)*(upper[i+3]-oy)-
                  ((double)upper[i+1]-oy)*(upper[i+2]-ox);
        if(!Double.isFinite(area)||area==0)return false;
        double sign=area>0?1:-1;
        for(int i=0;i<upper.length;i+=2){
            int k=(i+2)%upper.length;
            double ax=upper[i],ay=upper[i+1],dx=upper[k]-ax,dy=upper[k+1]-ay;
            double length=Math.hypot(dx,dy);
            if(length<=0||!Double.isFinite(length))return false;
            // Every upper vertex must lie in every inward half-plane. Reject
            // concavity and crossing polygons rather than guessing containment.
            for(int j=0;j<upper.length;j+=2){
                double side=sign*(dx*(upper[j+1]-ay)-dy*(upper[j]-ax));
                if(side<0)return false;
            }
            double required=marginPx*length;
            for(int j=0;j<lower.length;j+=2){
                double side=sign*(dx*(lower[j+1]-ay)-dy*(lower[j]-ax));
                if(side<required)return false;
            }
        }
        return true;
    }
}
