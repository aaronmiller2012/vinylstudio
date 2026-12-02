package com.halftonestudio;

/** Active CMYK accent bases are authoritative; keep inactive accent slots parked. */
final class CmykAccentBank {
    private CmykAccentBank(){}
    static void syncActive(int[] physicalBases,int count,int[] accents){
        if(physicalBases==null||physicalBases.length<8||accents==null||accents.length!=4||count<4||count>8)
            throw new IllegalArgumentException("Invalid CMYK palette bank");
        for(int i=3;i<count-1;i++)accents[i-3]=physicalBases[i];
    }
}
