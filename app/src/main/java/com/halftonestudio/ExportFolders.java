package com.halftonestudio;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Build 572: where directly saved cutting files go — Download/VinylStudio/&lt;Project&gt;/&lt;run&gt;/.
 *  Every save gets its own run folder, so repeated exports and projects that share a name never
 *  overwrite or mix earlier files. */
final class ExportFolders {
    static final String APP_FOLDER="VinylStudio";
    private ExportFolders(){}

    /** A safe single folder name from the project label; never empty, never a path. */
    static String project(String label){
        String s=label==null?"":label.replaceAll("[^A-Za-z0-9 ._()+-]","_").replaceAll("\\s+"," ").trim();
        while(s.startsWith("."))s=s.substring(1);
        if(s.length()>60)s=s.substring(0,60).trim();
        return s.isEmpty()?"Untitled project":s;
    }
    /** Run folder: style and local time to the second, e.g. "Portrait Maze 2026-11-28 153012". */
    static String run(String style,long nowMs){
        String time=new SimpleDateFormat("yyyy-MM-dd HHmmss",Locale.US).format(new Date(nowMs));
        String s=style==null?"":style.replaceAll("[^A-Za-z0-9 ._()+-]","_").replaceAll("\\s+"," ").trim();
        if(s.length()>32)s=s.substring(0,32).trim();
        return (s.isEmpty()?"Export":s)+" "+time;
    }
    /** MediaStore RELATIVE_PATH (always '/'-separated, trailing slash). */
    static String relativePath(String project,String run){
        return "Download/"+APP_FOLDER+"/"+project+"/"+run+"/";
    }
    static String label(String project,String run){return "Download/"+APP_FOLDER+"/"+project+"/"+run;}
}
