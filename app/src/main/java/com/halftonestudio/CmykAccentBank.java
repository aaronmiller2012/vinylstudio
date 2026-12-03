package com.halftonestudio;

/** Active CMYK accent bases are authoritative; keep inactive accent slots parked. */
final class CmykAccentBank {
    private CmykAccentBank(){}
    static void syncActive(int[] physicalBases,int count,int[] accents){
        if(physicalBases==null||physicalBases.length<8||accents==null||accents.length!=4||count<4||count>8)
            throw new IllegalArgumentException("Invalid CMYK palette bank");
        for(int i=3;i<count-1;i++)accents[i-3]=physicalBases[i];
    }
    /** 582: explicit deletion of the active accent at physical index {@code index} of a
     * Y,C,M,accents…,K stack of {@code count} layers. Exactly that color leaves: the physical
     * bases shift like the layers do (K moves down one slot), and the bank shifts so every
     * other active and dormant accent keeps its exact base and order. Nothing is re-derived
     * from displayed colors, so no inverse-hue rounding is introduced. */
    static void removeActive(int[] physicalBases,int count,int[] accents,int index){
        syncActive(physicalBases,count,accents);
        if(count<=4||index<3||index>count-2)throw new IllegalArgumentException("Only an added CMYK accent can be deleted");
        for(int i=index;i<count-1;i++)physicalBases[i]=physicalBases[i+1];
        physicalBases[count-1]=0;
        for(int a=index-3;a<accents.length-1;a++)accents[a]=accents[a+1];
        accents[accents.length-1]=0;
    }
    /** Spot/line styles: remove the base of physical slot {@code index} from the first
     * {@code slots} entries (active then parked); later slots move down exactly. */
    static void removeSlot(int[] bases,int slots,int index){
        if(bases==null||slots<1||slots>bases.length||index<0||index>=slots)
            throw new IllegalArgumentException("Invalid palette slot");
        System.arraycopy(bases,index+1,bases,index,slots-index-1);
        bases[slots-1]=0;
    }
}
