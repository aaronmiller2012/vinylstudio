package com.halftonestudio;

import java.io.File;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;

/**
 * M10 before/after artwork benchmark (not a gate). Same metrics and composites as M4ArtBench
 * (opaque sheets stacked on the mounting surface, final cut-ready geometry), at the app's default
 * material (0.254 mm minimum, 0.508 mm weed gap) unless -Dm4.min / -Dm4.bridge are given.
 * java ... M10ArtCompare <styleIds,comma> <photos,comma> <inches,comma> <outDir> <label> [maxSide]
 */
public final class M10ArtCompare {
    public static void main(String[] a)throws Exception{
        VectorBooleanEngine.install((VectorBooleanEngine.Backend)Class.forName("com.halftonestudio.JtsVectorBooleanBackend").getDeclaredConstructor().newInstance());
        if(System.getProperty("m4.min")==null)System.setProperty("m4.min","0.254");
        M4ArtBench.SUITE_MARGIN_MM=Float.parseFloat(System.getProperty("margin","5")); // the editor mask by default
        float minMm=Float.parseFloat(System.getProperty("m4.min")),gapMm=Float.parseFloat(System.getProperty("m4.bridge","0.508"));
        Path out=Paths.get(a[3]);String label=a[4];int maxSide=a.length>5?Integer.parseInt(a[5]):850;
        Files.createDirectories(out.resolve("img"));
        List<String> rows=new ArrayList<>();rows.add("label\t"+M4ArtBench.HEADER);
        for(String photo:a[1].split(",")){
            M4ArtBench.Photo p=M4ArtBench.load(new File("tests/m4/photos/"+photo),maxSide);
            for(String in:a[2].split(",")){
                float size=Float.parseFloat(in)*25.4f;
                for(String sid:a[0].split(",")){
                    int id=Integer.parseInt(sid.trim());
                    M4ArtBench.Case k=new M4ArtBench.Case("suite",VinylStyleSuite.NAMES[id],M4ArtBench.SUITE,id);
                    String tag=String.format(Locale.US,"%s__%d__%sin",p.name,id,in);
                    try{
                        M4ArtBench.Render r=M4ArtBench.render(k,p,size,minMm,gapMm);
                        float ppmm=Math.min(6f,1400f/Math.max(r.widthMm,r.heightMm));
                        java.awt.image.BufferedImage comp=M4ArtBench.composite(r,ppmm);
                        String m=M4ArtBench.metrics(r,p,comp);
                        rows.add(label+"\t"+p.name+"\t"+k.name+"\tsuite\t"+in+"\t"+m);
                        ImageIO.write(M4ArtBench.fit(comp,900),"png",out.resolve("img/"+tag+"__"+label+".png").toFile());
                        System.out.println(label+"\t"+tag+"\t"+m);
                    }catch(Throwable t){
                        rows.add(label+"\t"+p.name+"\t"+k.name+"\tsuite\t"+in+"\tERROR "+t);
                        System.out.println(label+"\t"+tag+"\tERROR "+t);
                    }
                }
            }
        }
        Path f=out.resolve("metrics-"+label+".tsv");
        Files.write(f,rows);
    }
}
