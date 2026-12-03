package com.halftonestudio;

/** Active CMYK accent bases are authoritative; keep inactive accent slots parked. */
final class CmykAccentBank {
    private CmykAccentBank(){}
    static void syncActive(int[] physicalBases,int count,int[] accents){syncActive(physicalBases,count,accents,0);}
    /** 582 audit 5: {@code lead} legacy solid Snip base sheets precede the CMYK stack, so the
     * physical layout is [base…, Y, C, M, accents…, K]; the bank indexes the accents only. */
    static void syncActive(int[] physicalBases,int count,int[] accents,int lead){
        if(physicalBases==null||physicalBases.length<8||accents==null||accents.length!=4||
           lead<0||count-lead<4||count>8)
            throw new IllegalArgumentException("Invalid CMYK palette bank");
        for(int i=lead+3;i<count-1;i++)accents[i-lead-3]=physicalBases[i];
    }
    /** 582: explicit deletion of the active accent at physical index {@code index} of a
     * Y,C,M,accents…,K stack of {@code count} layers. Exactly that color leaves: the physical
     * bases shift like the layers do (K moves down one slot), and the bank shifts so every
     * other active and dormant accent keeps its exact base and order. Nothing is re-derived
     * from displayed colors, so no inverse-hue rounding is introduced. */
    static void removeActive(int[] physicalBases,int count,int[] accents,int index){removeActive(physicalBases,count,accents,index,0);}
    /** {@link #removeActive(int[],int,int[],int)} behind {@code lead} solid base sheets. */
    static void removeActive(int[] physicalBases,int count,int[] accents,int index,int lead){
        syncActive(physicalBases,count,accents,lead);
        if(count-lead<=4||index<lead+3||index>count-2)throw new IllegalArgumentException("Only an added CMYK accent can be deleted");
        for(int i=index;i<count-1;i++)physicalBases[i]=physicalBases[i+1];
        physicalBases[count-1]=0;
        for(int a=index-lead-3;a<accents.length-1;a++)accents[a]=accents[a+1];
        accents[accents.length-1]=0;
    }
    /** 582 audit 5: a sheet inserted at physical slot {@code index} of the first {@code slots}
     * entries; later slots move up one exactly and an entry pushed past slot 7 is dropped. */
    static void insertSlot(int[] bases,int slots,int index,int base){
        if(bases==null||bases.length<8||slots<0||slots>8||index<0||index>slots||index>7)
            throw new IllegalArgumentException("Invalid palette slot");
        int end=Math.min(slots,7);
        System.arraycopy(bases,index,bases,index+1,end-index);
        bases[index]=base;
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
