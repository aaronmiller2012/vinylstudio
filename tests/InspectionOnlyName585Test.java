package com.halftonestudio;

/**
 * Build 585 (audit B7): an inspection-only cut ZIP is named as such. Build 584 offered the same
 * {@code ...-cut-layers.zip} name for a qualified export and for one that failed final-sheet
 * qualification; only NOT-CUT-QUALIFIED.txt inside the archive told them apart. The 3-argument
 * name does not exist on 584 (compile failure there).
 */
public final class InspectionOnlyName585Test {
    static int checks=0;
    static void check(boolean ok,String what){checks++;if(!ok)throw new AssertionError(what);System.out.println("ok - "+what);}
    public static void main(String[] args){
        check(ExportFileNames.cutZip("Grandma's 80th!","Tonal Stencil",true).equals("VinylStudio-Grandmas-80th-Tonal-Stencil-cut-layers.zip"),
            "qualified export keeps the 584 name");
        check(ExportFileNames.cutZip("Grandma's 80th!","Tonal Stencil",true).equals(ExportFileNames.cutZip("Grandma's 80th!","Tonal Stencil")),
            "2-argument name is the qualified name");
        String inspection=ExportFileNames.cutZip("Grandma's 80th!","Tonal Stencil",false);
        check(inspection.equals("VinylStudio-Grandmas-80th-Tonal-Stencil-cut-layers-INSPECTION-ONLY.zip"),"inspection-only name: "+inspection);
        for(String n:VinylStyleSuite.NAMES){
            String f=ExportFileNames.cutZip("New project",n,false);
            check(f.matches("VinylStudio(-[A-Za-z0-9-]+)?-cut-layers-INSPECTION-ONLY\\.zip")&&f.length()<140,"safe inspection-only name "+f);
        }
        String hostile=ExportFileNames.cutZip("../../etc/passwd","a/b\\c",false);
        check(!hostile.contains("/")&&!hostile.contains("\\")&&!hostile.contains(".."),"no path characters: "+hostile);
        System.out.println("PASS 585 inspection-only ZIP name ("+checks+" checks)");
    }
}
