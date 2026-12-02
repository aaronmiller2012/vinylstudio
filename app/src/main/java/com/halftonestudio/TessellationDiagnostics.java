package com.halftonestudio;

/** Optional per-render counters. Tile counts and emitted polygon counts are distinct. */
final class TessellationDiagnostics {
    enum Outcome { DUPLICATE, PAGE_REJECTED, NO_SAMPLE, BASE, INSET_REJECTED, CLIP_EMPTY, EMITTED }
    private final int[] counts=new int[Outcome.values().length];
    private int contours;
    void reset(){java.util.Arrays.fill(counts,0);contours=0;}
    void record(Outcome outcome,int pieces){
        if(outcome==null||pieces<0||(outcome==Outcome.EMITTED)!=(pieces>0))
            throw new IllegalArgumentException("Invalid tile outcome");
        counts[outcome.ordinal()]++;contours+=pieces;
    }
    int count(Outcome outcome){return counts[outcome.ordinal()];}
    int candidates(){int n=0;for(int count:counts)n+=count;return n;}
    int contours(){return contours;}
    int attemptedOverlays(){return count(Outcome.CLIP_EMPTY)+count(Outcome.EMITTED);}
    @Override public String toString(){
        StringBuilder s=new StringBuilder();
        for(Outcome outcome:Outcome.values())s.append(outcome.name()).append('=').append(count(outcome)).append(' ');
        return s.append("contours=").append(contours).toString();
    }
}
