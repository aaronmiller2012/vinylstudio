package com.halftonestudio;

import java.util.Arrays;
import java.util.Random;

public final class RegistrationPlacementStateTest {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args){
        Random random=new Random(581);
        for(int i=0;i<1000;i++){
            float w=80+random.nextFloat()*200,h=80+random.nextFloat()*200;
            VinylEngine.Settings s=VinylEngine.Settings.defaults();
            s.markLayout=RegistrationMarks.PLACEMENT_ABOVE_BELOW;
            RegistrationPlacementState.refresh(s,w,h);
            check(s.marksAutoCompact,"automatic placement not tracked");
            check(Arrays.deepEquals(s.marks,RegistrationMarks.aboveBelowPositions(w,h,s.markSizeMm,s.registrationClearanceMm)),"compact centers");
            VinylEngine.Settings snapshot=s.copy();
            check(snapshot.marksAutoCompact&&snapshot.marks!=s.marks,"snapshot ownership");
            check(!RegistrationPlacementState.move(s,2,s.marks[2][0],s.marks[2][1],w,h)&&s.marksAutoCompact,"no-op movement changed ownership");
            // Even a near-default manual movement must not be reclassified as automatic.
            check(RegistrationPlacementState.move(s,2,s.marks[2][0],s.marks[2][1]+.0005f,w,h),"manual move not registered");
            check(!s.marksAutoCompact,"manual ownership lost");
            float[][] manual=RegistrationMarks.copyPositions(s.marks);
            s.markSizeMm=4;s.registrationClearanceMm=2;
            RegistrationPlacementState.refresh(s,w,h);
            check(Arrays.deepEquals(manual,s.marks),"manual marks moved on size/clearance edit");
            check(!s.copy().marksAutoCompact,"manual snapshot became automatic");
            check(!RegistrationPlacementState.restoredAutomatic(false,s.markLayout,s.marks),"legacy coordinates inferred automatic");
            check(RegistrationPlacementState.restoredAutomatic(true,snapshot.markLayout,snapshot.marks),"saved automatic state lost");
            snapshot.markSizeMm=5;RegistrationPlacementState.refresh(snapshot,w,h);
            check(Arrays.deepEquals(snapshot.marks,RegistrationMarks.aboveBelowPositions(w,h,5,snapshot.registrationClearanceMm)),"automatic refresh failed");
            s.marks=null;s.marksAutoCompact=false;RegistrationPlacementState.refresh(s,w,h);
            check(s.marksAutoCompact&&Arrays.deepEquals(s.marks,RegistrationMarks.aboveBelowPositions(w,h,4,2)),"explicit reset failed");
            s.markLayout=RegistrationMarks.PLACEMENT_CORNERS;s.marks=null;RegistrationPlacementState.refresh(s,w,h);
            check(s.marks==null&&!s.marksAutoCompact,"corner layout changed");
            float[][] expected=RegistrationMarks.automaticPositions(w,h,4,2,s.circleCrop);
            check(RegistrationPlacementState.move(s,0,expected[0][0]-.5f,expected[0][1],w,h),"corner drag failed");
            check(!s.marksAutoCompact&&s.marks!=null,"corner manual ownership");
            check(Arrays.equals(s.marks[1],expected[1]),"unselected mark moved");
        }
        System.out.println("PASS "+checks+" registration placement ownership checks");
    }
}
