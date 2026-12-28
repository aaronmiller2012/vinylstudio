package com.halftonestudio;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import javax.imageio.ImageIO;

/** Every style offered in the picker has its own picture: 16:9, on black, with vivid color. No picture is left over. */
public final class StyleThumbnailAssetTest {
    /** Registry entries that stay for old projects but are never offered. */
    static final Set<String> NOT_OFFERED=new HashSet<>(Arrays.asList("line.spider_web","multilayer.pop_panels"));
    static void ok(boolean b,String m){if(!b)throw new AssertionError(m);}
    public static void main(String[] a)throws Exception{
        File dir=new File(a[0]);Set<String> expected=new TreeSet<>(),files=new TreeSet<>();
        for(String key:StudioThumbnailRegistry.allKeys())if(!NOT_OFFERED.contains(key))expected.add(key+".png");
        for(File f:Objects.requireNonNull(dir.listFiles()))files.add(f.getName());
        Set<String> missing=new TreeSet<>(expected),extra=new TreeSet<>(files);missing.removeAll(files);extra.removeAll(expected);
        ok(missing.isEmpty(),"no picture for "+missing);ok(extra.isEmpty(),"picture without a style "+extra);
        Map<Integer,String> seen=new HashMap<>();long bytes=0;
        for(String name:expected){
            File f=new File(dir,name);bytes+=f.length();BufferedImage b=ImageIO.read(f);
            ok(b!=null&&b.getWidth()==320&&b.getHeight()==180,name+": size");
            int[] p=b.getRGB(0,0,320,180,null,0,320);int black=0,vivid=0;
            for(int c:p){int r=c>>16&255,g=c>>8&255,l=c&255,hi=Math.max(r,Math.max(g,l)),lo=Math.min(r,Math.min(g,l));if(hi<12)black++;else if(hi>150&&hi-lo>90)vivid++;}
            for(int i:new int[]{0,319,179*320,179*320+319})ok((p[i]&0xffffff)==0,name+": corner is not black");
            ok(black>.3*p.length,name+": background is not black ("+black*100/p.length+"%)");
            ok(vivid>.04*p.length,name+": no vivid color ("+vivid*100/p.length+"%)");
            String other=seen.put(Arrays.hashCode(p),name);ok(other==null,name+" is the same picture as "+other);
        }
        ok(bytes<15_000L*expected.size(),"pictures take "+bytes+" bytes");
        System.out.println("PASS "+expected.size()+" style pictures, "+bytes/1024+" KB");
    }
}
