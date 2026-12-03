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
        // 582 audit 5 (legacy solid Snip base): the physical stack is [base, Y, C, M, accents…, K].
        // The acc indexes the accents behind the base; the 0-lead overloads are unchanged.
        for(int trial=0;trial<1000;trial++){
            int[] accents=new int[4];for(int i=0;i<4;i++)accents[i]=r.nextInt()|0xff000000;
            int y=r.nextInt()|0xff000000,c=r.nextInt()|0xff000000,m=r.nextInt()|0xff000000,k=r.nextInt()|0xff000000;
            int solid=r.nextInt()|0xff000000;
            int channels=4+r.nextInt(4);            // 4..7 CMYK sheets, so the base fits in eight
            int[] acc=accents.clone();
            int[] noBase=stack(y,c,m,accents,channels-4,k);
            int[] lead0=acc.clone();CmykAccentBank.syncActive(noBase,channels,lead0);
            int[] lead0b=acc.clone();CmykAccentBank.syncActive(noBase,channels,lead0b,0);
            check(Arrays.equals(lead0,lead0b)&&Arrays.equals(lead0,accents),"0-lead overload changed");
            // Adding the base: exact slot insert; syncing behind the base leaves the acc unchanged.
            int[] withBase=noBase.clone();
            CmykAccentBank.insertSlot(withBase,channels,0,solid);
            check(withBase[0]==solid,"base slot");
            for(int i=0;i<channels;i++)check(withBase[i+1]==noBase[i],"insert did not shift a CMYK base exactly");
            CmykAccentBank.syncActive(withBase,channels+1,acc,1);
            check(Arrays.equals(acc,accents),"sync behind a solid base rewrote the accent bank: "+Arrays.toString(acc));
            // The pre-582 convention (no lead) puts M's base into accent 0: this test would catch it.
            int[] wrong=accents.clone();CmykAccentBank.syncActive(withBase,channels+1,wrong);
            check(channels==4||!Arrays.equals(wrong,accents),"test does not distinguish the base offset");
            // Deleting an active accent behind the base keeps the base and every other accent exact.
            if(channels>4){
                int[] del=withBase.clone(),delBank=acc.clone();
                int victim=r.nextInt(channels-4);
                CmykAccentBank.removeActive(del,channels+1,delBank,1+3+victim,1);
                check(del[0]==solid,"accent delete moved the base");
                int[] expected=new int[4];int e=0;for(int i=0;i<4;i++)if(i!=victim)expected[e++]=accents[i];
                check(Arrays.equals(delBank,expected),"accent delete behind a base: "+Arrays.toString(delBank));
                check(Arrays.equals(Arrays.copyOfRange(del,1,channels),Arrays.copyOf(stack(y,c,m,expected,channels-5,k),channels-1)),"physical bases after delete behind a base");
                for(int bad:new int[]{0,1,2,3,channels}){
                    boolean threw=false;try{CmykAccentBank.removeActive(withBase.clone(),channels+1,acc.clone(),bad,1);}catch(IllegalArgumentException x){threw=true;}
                    check(threw,"base, anchor or K index "+bad+" must be refused behind a base");
                }
            }
            // Removing the base: exact slot removal restores the original stack; acc unchanged.
            int[] removed=withBase.clone();
            CmykAccentBank.removeSlot(removed,channels+1,0);
            check(Arrays.equals(Arrays.copyOf(removed,channels),Arrays.copyOf(noBase,channels)),"remove base did not restore the CMYK bases exactly");
            CmykAccentBank.syncActive(removed,channels,acc);
            check(Arrays.equals(acc,accents),"remove base lost an accent");
        }
        // A base needs four CMYK sheets behind it.
        {boolean threw=false;try{CmykAccentBank.syncActive(new int[8],4,new int[4],1);}catch(IllegalArgumentException x){threw=true;}
         check(threw,"lead 1 with four sheets must be refused");}
        // insertSlot at a full palette drops only slot 7's old value; elsewhere it is the exact inverse of removeSlot.
        for(int trial=0;trial<500;trial++){
            int slots=r.nextInt(9),index=r.nextInt(Math.min(slots,7)+1);
            int[] b=new int[8];for(int i=0;i<8;i++)b[i]=r.nextInt()|0xff000000;
            int[] before=b.clone();int v=r.nextInt()|0xff000000;
            CmykAccentBank.insertSlot(b,slots,index,v);
            check(b[index]==v,"inserted value");
            for(int i=0;i<index;i++)check(b[i]==before[i],"slot before the insert changed");
            for(int i=index+1;i<=Math.min(slots,7);i++)check(b[i]==before[i-1],"slot after the insert not shifted");
            if(slots<8){
                CmykAccentBank.removeSlot(b,slots+1,index);
                check(Arrays.equals(Arrays.copyOf(b,slots),Arrays.copyOf(before,slots)),"insert then remove not exact");
            }
        }
        System.out.println("PASS "+checks+" CMYK accent bank assertions (no base and legacy solid base)");
    }
}
