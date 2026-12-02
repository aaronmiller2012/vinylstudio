package com.halftonestudio;

/** Immutable hue state for one specialty style; legacy colors remain exact. */
final class StyleHueMemory {
    private final int[] bases;
    final int degrees;
    private StyleHueMemory(int[] bases,int degrees){this.bases=bases.clone();this.degrees=degrees;}
    static StyleHueMemory restore(int[] displayed,int[] savedBases,int savedDegrees){
        if(displayed==null||displayed.length!=9)throw new IllegalArgumentException("Nine displayed swatches required");
        if(savedBases==null||savedBases.length!=9)return new StyleHueMemory(displayed,0);
        return new StyleHueMemory(savedBases,Math.max(-180,Math.min(180,savedDegrees)));
    }
    int[] baseColors(){return bases.clone();}
}
