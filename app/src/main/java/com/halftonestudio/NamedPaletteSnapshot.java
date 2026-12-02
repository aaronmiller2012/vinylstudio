package com.halftonestudio;

/** Read-only capture of a physical swatch bank; auto mode requires a final render. */
final class NamedPaletteSnapshot {
    private NamedPaletteSnapshot(){}
    static int[] capture(int[] current,boolean automatic,boolean ready,int[] slots,int[] rendered){
        if(current==null||(current.length!=8&&current.length!=9))throw new IllegalArgumentException("Invalid swatch bank");
        if(!automatic)return current.clone();
        if(!ready)return null;
        if(slots==null||rendered==null||slots.length!=rendered.length)throw new IllegalArgumentException("Invalid rendered palette");
        int[] copy=current.clone();
        for(int i=0;i<slots.length;i++)if(slots[i]>=0&&slots[i]<copy.length)copy[slots[i]]=rendered[i];
        return copy;
    }
}
