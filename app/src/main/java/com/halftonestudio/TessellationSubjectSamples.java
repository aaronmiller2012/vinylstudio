package com.halftonestudio;

/** Evenly stratified samples over the valid subject, not the full artboard. */
final class TessellationSubjectSamples {
    private TessellationSubjectSamples() {}

    static int[] indices(boolean[] valid,int limit,Runnable checkpoint){
        if(limit<=0)throw new IllegalArgumentException("Invalid sample budget");
        int population=0;
        for(int i=0;i<valid.length;i++){
            if((i&4095)==0)checkpoint.run();
            if(valid[i])population++;
        }
        int count=Math.min(limit,population);
        int[] result=new int[count];
        if(count==0)return result;
        int rank=0,slot=0;
        // Midpoint of each equal-population stratum. Long arithmetic avoids
        // overflow for large sources and prevents stride/mask phase aliasing.
        long target=population/(2L*count);
        for(int i=0;i<valid.length&&slot<count;i++){
            if((i&4095)==0)checkpoint.run();
            if(!valid[i])continue;
            if(rank==target){
                result[slot++]=i;
                target=((2L*slot+1)*population)/(2L*count);
            }
            rank++;
        }
        return result;
    }
}
