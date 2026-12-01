package com.halftonestudio;

/**
 * Reorder candidates on an EXPLICIT Overprint palette tap, not on renders or
 * material/paper changes. The photo's available colours, rather than the
 * input ordering, determine which physical L1..LN rolls are useful.
 *
 * No new RGB values are synthesized. Every original swatch is retained once
 * in the returned eight physical slots, including parked inactive colours.
 */
public final class OpaqueOverlayPhotoPalette {
    private OpaqueOverlayPhotoPalette() {}
    private static final int MAX_SAMPLES=768;

    public static int[] arrange(int[] source,int count,int[] photo){
        if(source==null||source.length!=8||count<2||count>8)
            throw new IllegalArgumentException("Expected eight opaque vinyl swatches and 2–8 active layers");
        if(photo==null||photo.length==0)return tonalFallback(source,count);
        // Deterministic reservoir over VALID subject pixels, not fixed source
        // positions. A tiny opaque Snip region must always contribute samples.
        // Work is O(pixels); expensive Lab conversion stays bounded to 768.
        final int[] reservoir=new int[Math.min(MAX_SAMPLES,photo.length)];
        int seen=0;
        for(int i=0;i<photo.length;i++){
            if((i&4095)==0)CancellationCheckpoint.check();
            if((photo[i]>>>24)<128)continue;
            seen++;
            if(seen<=reservoir.length){reservoir[seen-1]=photo[i];continue;}
            int hash=i*0x9e3779b9;
            hash^=hash>>>16;hash*=0x85ebca6b;
            hash^=hash>>>13;hash*=0xc2b2ae35;
            hash^=hash>>>16;
            int slot=(int)((hash&0xffffffffL)%seen);
            if(slot<reservoir.length)reservoir[slot]=photo[i];
        }
        int valid=Math.min(seen,reservoir.length);
        if(valid==0)return tonalFallback(source,count);
        double[][] samples=new double[valid][];
        for(int j=0;j<valid;j++)samples[j]=PerceptualVinylColor.lab(reservoir[j]);
        double[][] chips=new double[8][];
        for(int i=0;i<8;i++)chips[i]=PerceptualVinylColor.lab(source[i]);
        int foundation=OpaqueFoundationSelector.choose(samples,chips);
        int[] order=OpaqueActiveSwatchSelector.select(samples,chips,foundation,count);
        int[] arranged=new int[8];
        for(int i=0;i<8;i++)arranged[i]=source[order[i]];
        return arranged;
    }

    private static int[] tonalFallback(int[] source,int count){
        return PaletteStylePolicy.arrange(PaletteStylePolicy.CONFETTI_STACK,
            source,count,0xffffffff);
    }
}
