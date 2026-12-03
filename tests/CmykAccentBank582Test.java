package com.halftonestudio;
import java.util.Arrays;
import java.util.Random;
public final class CmykAccentBank582Test {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    /** Y,C,M, the first {@code active} accents, K; unused tail slots zero. */
    static int[] stack(int y,int c,int m,int[] accents,int active,int k){
        int[] p=new int[8];p[0]=y;p[1]=c;p[2]=m;
        for(int i=0;i<active;i++)p[3+i]=accents[i];
        p[3+active]=k;return p;
    }
    public static void main(String[] args){
        Random r=new Random(582);
        for(int trial=0;trial<1000;trial++){
            int[] bank=new int[4],physical=new int[8];
            for(int i=0;i<4;i++)bank[i]=r.nextInt()|0xff000000;
            for(int count=4;count<=8;count++){
                for(int i=0;i<8;i++)physical[i]=r.nextInt()|0xff000000;
                int[] original=physical.clone(),before=bank.clone();
                CmykAccentBank.syncActive(physical,count,bank);
                for(int i=0;i<4;i++)check(bank[i]==(i<count-4?physical[i+3]:before[i]),"active sync or parked preservation");
                check(Arrays.equals(original,physical),"physical palette modified");
            }
            int[] full=bank.clone();
            CmykAccentBank.syncActive(physical,4,bank);
            check(Arrays.equals(full,bank),"four-channel mode lost parked accents");
        }
        // 582 audit 5: explicit deletion of one active accent. Model the physical
        // Y,C,M,accents,K stack and the four-slot bank through 8 -> 6 -> delete -> grow.
        for(int trial=0;trial<1000;trial++){
            int[] accents=new int[4];for(int i=0;i<4;i++)accents[i]=r.nextInt()|0xff000000;
            int y=r.nextInt()|0xff000000,c=r.nextInt()|0xff000000,m=r.nextInt()|0xff000000,k=r.nextInt()|0xff000000;
            int[] bank=new int[4];
            int count=8;int[] physical=stack(y,c,m,accents,4,k);
            CmykAccentBank.syncActive(physical,count,bank);
            check(Arrays.equals(bank,accents),"8-layer bank");
            int shrink=4+r.nextInt(4);               // 8 -> 4..7 parks the tail accents
            physical=stack(y,c,m,accents,shrink-4,k);count=shrink;
            CmykAccentBank.syncActive(physical,count,bank);
            check(Arrays.equals(bank,accents),"shrink lost a parked accent");
            if(count<=4){
                boolean threw=false;try{CmykAccentBank.removeActive(physical,count,bank,3);}catch(IllegalArgumentException e){threw=true;}
                check(threw,"four-channel CMYK has no accent to delete");continue;
            }
            int active=count-4,victim=r.nextInt(active),index=3+victim;
            int[] parkedBefore=Arrays.copyOfRange(bank,active,4);
            CmykAccentBank.removeActive(physical,count,bank,index);
            count--;
            // Physical stack is exactly the old one minus the victim; K moved down one slot.
            int[] expectedAccents=new int[4];int e=0;
            for(int i=0;i<4;i++)if(i!=victim)expectedAccents[e++]=accents[i];
            check(Arrays.equals(Arrays.copyOf(physical,count),Arrays.copyOf(stack(y,c,m,expectedAccents,active-1,k),count)),"physical bases after delete");
            check(physical[count]==0,"slot beyond the stack must be empty");
            check(Arrays.equals(bank,expectedAccents),"bank must drop only the deleted accent: "+Arrays.toString(bank));
            check(Arrays.equals(Arrays.copyOfRange(bank,active-1,3),parkedBefore),"a dormant accent was lost or reordered");
            for(int i=0;i<4;i++)check(bank[i]!=accents[victim]||accents[victim]==expectedAccents[i],"deleted accent survived");
            // Growing back re-activates the first previously dormant accent, exactly.
            if(active<4){
                CmykAccentBank.syncActive(physical,count,bank);
                check(bank[active-1]==parkedBefore[0],"grow would not restore the first dormant accent");
            }
        }
        // Anchors and out-of-range indices are refused.
        int[] base={1,2,3,4,5,6,7,8},bank={4,5,6,7};
        for(int bad:new int[]{-1,0,1,2,7,8}){
            boolean threw=false;try{CmykAccentBank.removeActive(base.clone(),8,bank.clone(),bad);}catch(IllegalArgumentException x){threw=true;}
            check(threw,"index "+bad+" must be refused");
        }
        // Spot slots: remove one slot from active+parked bases; later slots move down exactly.
        for(int trial=0;trial<500;trial++){
            int slots=2+r.nextInt(7),index=r.nextInt(slots);
            int[] b=new int[8];for(int i=0;i<8;i++)b[i]=r.nextInt()|0xff000000;
            int[] before=b.clone();
            CmykAccentBank.removeSlot(b,slots,index);
            for(int i=0;i<index;i++)check(b[i]==before[i],"slot before the deletion changed");
            for(int i=index;i<slots-1;i++)check(b[i]==before[i+1],"slot after the deletion not shifted");
            check(b[slots-1]==0,"vacated slot not cleared");
            for(int i=slots;i<8;i++)check(b[i]==before[i],"slot outside the palette changed");
        }
        System.out.println("PASS "+checks+" CMYK accent bank assertions");
    }
}
