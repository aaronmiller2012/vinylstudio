package com.halftonestudio;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.zip.*;

/** Independent scrap test; never filters deliberately undersized specimens. */
public final class MaterialCalibrationSheet {
    private static final double[] SIZES={.254,.35,.5,.65,.8,1,1.25,1.5};
    private MaterialCalibrationSheet(){}
    private static String n(double v){return String.format(Locale.US,"%.4f",v);}
    private static String rect(double x,double y,double w,double h){return "<rect x='"+n(x)+"' y='"+n(y)+"' width='"+n(w)+"' height='"+n(h)+"'/>";}
    public static String svg(){
        StringBuilder b=new StringBuilder("<svg xmlns='http://www.w3.org/2000/svg' width='120mm' height='100mm' viewBox='0 0 120 100'><g fill='#000000'>");
        // Two opposite reference squares establish the actual import bounds.
        b.append(rect(0,0,10,10)).append(rect(110,90,10,10));
        for(int i=0;i<SIZES.length;i++){
            double s=SIZES[i],x=12+13*i;
            b.append("<circle cx='").append(n(x)).append("' cy='20' r='").append(n(s/2)).append("'/>");
            b.append(rect(x-s/2,30-s/2,s,s));
            b.append("<polygon points='").append(n(x)).append(",").append(n(40-s/2)).append(" ").append(n(x+s/2)).append(",40 ").append(n(x)).append(",").append(n(40+s/2)).append(" ").append(n(x-s/2)).append(",40'/>");
            b.append(rect(x-s/2,48,s,8));
            b.append(rect(x-4,63,4-s/2,6)).append(rect(x+s/2,63,4-s/2,6));
            b.append("<path fill-rule='evenodd' d='M ").append(n(x-4)).append(" 75 h 8 v 8 h -8 z M ").append(n(x-s/2)).append(" ").append(n(79-s/2)).append(" v ").append(n(s)).append(" h ").append(n(s)).append(" v -").append(n(s)).append(" z'/>");
        }
        return b.append("</g></svg>").toString();
    }
    /** Import scale reference, version 1: a 25.4 mm square in the middle and four 6 mm marks whose matching
     *  edges are 263.4 mm apart across and 187.2 mm apart down, the targets of tests/qualify-cutter-import.py.
     *  All geometry spans 269.4 x 193.2 mm, inside the 11 x 11 in sheet limit. */
    public static final String SCALE_NAME="scale-reference-v1";
    public static String scaleSvg(){
        final double mark=6,dx=263.4,dy=187.2,square=25.4;
        return "<svg xmlns='http://www.w3.org/2000/svg' width='"+n(dx+mark)+"mm' height='"+n(dy+mark)+"mm' viewBox='0 0 "+n(dx+mark)+" "+n(dy+mark)+"'><g fill='#000000'>"+
            rect(0,0,mark,mark)+rect(dx,0,mark,mark)+rect(0,dy,mark,mark)+rect(dx,dy,mark,mark)+
            rect((dx+mark-square)/2,(dy+mark-square)/2,square,square)+"</g></svg>";
    }
    private static void entry(ZipOutputStream z,String name,String content)throws IOException{
        z.putNextEntry(new ZipEntry(name));z.write(content.getBytes(StandardCharsets.UTF_8));z.closeEntry();
    }
    public static void write(OutputStream out,boolean dxf)throws IOException{
        String svg=svg();
        try(ZipOutputStream z=new ZipOutputStream(out)){
            entry(z,dxf?"calibration.dxf":"calibration.svg",dxf?SvgDxfR13Exporter.convert(svg).dxf:svg);
            String scale=scaleSvg();
            entry(z,SCALE_NAME+(dxf?".dxf":".svg"),dxf?SvgDxfR13Exporter.convert(scale).dxf:scale);
            entry(z,"SCALE-TEST.txt","Import scale test ("+SCALE_NAME+"). Import this file without resizing it, then cut it.\nIn the cutter software the whole drawing must measure 269.4 x 193.2 mm.\nOn the cut vinyl measure and record, in millimeters:\n  reference square, either side: 25.4\n  horizontal registration, left edge of a left mark to left edge of the right mark beside it: 263.4\n  vertical registration, top edge of an upper mark to top edge of the mark below it: 187.2\nEach may be off by at most 0.30 mm. Do not write down a value you have not measured.\nThe other drawing in this ZIP is the material test: it shows which small features your vinyl and blade can hold.\n");
            entry(z,"READ-FIRST.txt","Scrap test only: deliberately tiny features. Verify 120 x 100 mm geometry bounds and both 10 mm squares after import. Keep all shapes attached at original scale. Columns left to right increase in size. Rows top to bottom: dots, squares, diamonds (diagonal), ribbons, paired rectangles (gap), square holes. Record cut, weed and transfer separately. Repeat before choosing reliable limits. Do not treat a single successful cut as certification.\n");
            StringBuilder csv=new StringBuilder("row,size_mm,cut,weed,transfer\n");
            for(String row:new String[]{"dot","square","diamond_diagonal","ribbon","gap","hole"})for(double s:SIZES)csv.append(row).append(',').append(n(s)).append(",,,\n");
            entry(z,"results.csv",csv.toString());
        }
    }
}
