package com.halftonestudio;

/** Edge-aware local RGB sampling for both prismatic ribbon engines. */
final class PrismaticLocalColor {
    private PrismaticLocalColor() {}

    private static int distance(int a,int b){
        return Math.max(Math.abs(((a>>>16)&255)-((b>>>16)&255)),
            Math.max(Math.abs(((a>>>8)&255)-((b>>>8)&255)),Math.abs((a&255)-(b&255))));
    }

    /** Center at index 0; only valid ring samples appear in indices 1..count-1.
     * An isolated center pixel must not trigger edge preservation. */
    static int average(int[] colors,int count,float feature){
        int center=colors[0], support=0;
        for(int i=1;i<count;i++)if(distance(center,colors[i])<=24)support++;
        float strength=support>=2?Math.max(0f,Math.min(1f,feature)):0f;
        float r=0,g=0,b=0,total=0;
        for(int i=0;i<count;i++){
            int c=colors[i];
            float w=i==0?2f:1f;
            if(i!=0&&strength>0){
                float edge=Math.max(0f,Math.min(1f,(distance(center,c)-24f)/72f));
                w*=1f-.75f*strength*edge;
            }
            r+=w*((c>>>16)&255);g+=w*((c>>>8)&255);b+=w*(c&255);total+=w;
        }
        return 0xff000000|(Math.round(r/total)<<16)|(Math.round(g/total)<<8)|Math.round(b/total);
    }
}
