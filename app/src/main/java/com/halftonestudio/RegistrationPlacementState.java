package com.halftonestudio;

/** Explicit editor ownership of automatic compact coordinates. Never infer a
 * manual/automatic transition from a tolerance or a previous project's points. */
final class RegistrationPlacementState {
    private RegistrationPlacementState() {}
    static boolean restoredAutomatic(boolean savedAutomatic,int placement,float[][] marks){
        return savedAutomatic&&marks!=null&&placement==RegistrationMarks.PLACEMENT_ABOVE_BELOW;
    }
    static void refresh(VinylEngine.Settings s,float w,float h){
        if(s.markLayout!=RegistrationMarks.PLACEMENT_ABOVE_BELOW){s.marksAutoCompact=false;return;}
        if(s.marks!=null&&!s.marksAutoCompact)return;
        s.marks=RegistrationMarks.positionsFor(s.markLayout,w,h,s.markSizeMm,s.registrationClearanceMm,s.circleCrop);
        s.marksAutoCompact=true;
    }
    static boolean move(VinylEngine.Settings s,int index,float x,float y,float w,float h){
        float[][] marks=s.marks==null?RegistrationMarks.positionsFor(s.markLayout,w,h,s.markSizeMm,
            s.registrationClearanceMm,s.circleCrop):s.marks;
        float nx=RegistrationCutGeometry.clampManual(x,w,s.markSizeMm,s.registrationClearanceMm);
        float ny=RegistrationCutGeometry.clampManual(y,h,s.markSizeMm,s.registrationClearanceMm);
        if(nx==marks[index][0]&&ny==marks[index][1])return false;
        marks[index][0]=nx;marks[index][1]=ny;
        s.marks=marks;s.marksAutoCompact=false;
        return true;
    }
}
