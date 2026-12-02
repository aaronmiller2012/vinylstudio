package com.halftonestudio;

/** Quarter-turn geometry in oriented-photo coordinates, without bitmap copies. */
final class PhotoCropRotation {
    private PhotoCropRotation() {}
    static int normalize(int turns){return Math.floorMod(turns,4);}
    static int width(int w,int h,int turns){return (normalize(turns)&1)==0?w:h;}
    static int height(int w,int h,int turns){return (normalize(turns)&1)==0?h:w;}
    static float[] turn(float[] b,boolean clockwise){
        if(!valid(b))throw new IllegalArgumentException("Invalid crop bounds");
        return clockwise?new float[]{1-b[3],b[0],1-b[1],b[2]}:
                         new float[]{b[1],1-b[2],b[3],1-b[0]};
    }
    /** Reframe from a stable anchor rather than shrinking an already fitted rectangle. */
    static float[] frame(float[] anchor,int from,int to,int w,int h,float aspect){
        if(!valid(anchor)||w<1||h<1||!Float.isFinite(aspect)||aspect<0)
            throw new IllegalArgumentException("Invalid rotation frame");
        int delta=normalize(normalize(to)-normalize(from));
        float[] result=anchor.clone();
        for(int i=0;i<delta;i++)result=turn(result,true);
        // Even turns retain the physical aspect. Odd turns may require fitting.
        if(aspect>0&&(delta&1)!=0)
            result=PhotoCropMath.fitAspect(result,width(w,h,to),height(w,h,to),aspect);
        return result;
    }
    static boolean valid(float[] b){
        return b!=null&&b.length==4&&Float.isFinite(b[0])&&Float.isFinite(b[1])&&
            Float.isFinite(b[2])&&Float.isFinite(b[3])&&b[0]>=0&&b[1]>=0&&
            b[2]<=1&&b[3]<=1&&b[0]<b[2]&&b[1]<b[3];
    }
    /** Inverse map of a half-open oriented pixel rectangle to original pixels. */
    static int[] sourceRect(int[] r,int w,int h,int turns){
        int t=normalize(turns),ow=width(w,h,t),oh=height(w,h,t);
        if(w<1||h<1||r==null||r.length!=4||r[0]<0||r[1]<0||r[2]<1||r[3]<1||
            r[0]>ow-r[2]||r[1]>oh-r[3])throw new IllegalArgumentException("Invalid oriented pixel rectangle");
        int x=r[0],y=r[1],rw=r[2],rh=r[3];
        switch(t){
            case 1:return new int[]{y,h-x-rw,rh,rw};
            case 2:return new int[]{w-x-rw,h-y-rh,rw,rh};
            case 3:return new int[]{w-y-rh,x,rh,rw};
            default:return r.clone();
        }
    }
}
