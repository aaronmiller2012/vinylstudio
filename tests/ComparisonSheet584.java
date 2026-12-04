package com.halftonestudio;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * Build 584 visual comparison sheet: full images side by side, then the same normalized
 * region of interest cropped from each (eyes, nose/mouth, beard ...), then optional sheet strips.
 * Usage: java ComparisonSheet584 out.png "title" rois label=path label=path ... [strip=path ...]
 * rois: name:x0,y0,x1,y1;... in normalized artwork coordinates. All inputs share one aspect ratio.
 */
public final class ComparisonSheet584 {
    public static void main(String[] a)throws Exception{
        File out=new File(a[0]);String title=a[1];
        List<String> names=new ArrayList<>();List<float[]> rois=new ArrayList<>();
        for(String r:a[2].split(";")){String[] p=r.split(":");names.add(p[0]);String[] v=p[1].split(",");
            rois.add(new float[]{Float.parseFloat(v[0]),Float.parseFloat(v[1]),Float.parseFloat(v[2]),Float.parseFloat(v[3])});}
        List<String> labels=new ArrayList<>();List<BufferedImage> imgs=new ArrayList<>();List<BufferedImage> strips=new ArrayList<>();
        for(int i=3;i<a.length;i++){int e=a[i].indexOf('=');String k=a[i].substring(0,e),v=a[i].substring(e+1);
            if(k.equals("strip"))strips.add(ImageIO.read(new File(v)));else{labels.add(k);imgs.add(ImageIO.read(new File(v)));}}
        int n=imgs.size(),col=Integer.getInteger("col",430),gap=8,head=30;
        int fullH=Math.round(col*imgs.get(0).getHeight()/(float)imgs.get(0).getWidth());
        int[] roiH=new int[rois.size()];int total=head+20+fullH+gap;
        for(int r=0;r<rois.size();r++){float[] q=rois.get(r);
            float aspect=(q[3]-q[1])*imgs.get(0).getHeight()/((q[2]-q[0])*imgs.get(0).getWidth());
            roiH[r]=Math.round(col*aspect);total+=20+roiH[r]+gap;}
        int width=n*(col+gap)+gap;
        for(BufferedImage s:strips)total+=Math.round(s.getHeight()*Math.min(1f,(width-2*gap)/(float)s.getWidth()))+gap;
        BufferedImage sheet=new BufferedImage(width,total,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=sheet.createGraphics();g.setColor(Color.WHITE);g.fillRect(0,0,width,total);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.BLACK);g.setFont(new Font(Font.SANS_SERIF,Font.BOLD,17));g.drawString(title,gap,21);
        int y=head;g.setFont(new Font(Font.SANS_SERIF,Font.PLAIN,13));
        for(int i=0;i<n;i++){g.setColor(Color.BLACK);g.drawString(labels.get(i),gap+i*(col+gap),y+14);
            g.drawImage(imgs.get(i),gap+i*(col+gap),y+20,col,fullH,null);}
        y+=20+fullH+gap;
        for(int r=0;r<rois.size();r++){float[] q=rois.get(r);
            for(int i=0;i<n;i++){BufferedImage im=imgs.get(i);
                int sx0=Math.round(q[0]*im.getWidth()),sy0=Math.round(q[1]*im.getHeight()),sx1=Math.round(q[2]*im.getWidth()),sy1=Math.round(q[3]*im.getHeight());
                g.setColor(Color.BLACK);g.drawString(names.get(r)+" · "+labels.get(i),gap+i*(col+gap),y+14);
                g.drawImage(im,gap+i*(col+gap),y+20,gap+i*(col+gap)+col,y+20+roiH[r],sx0,sy0,sx1,sy1,null);}
            y+=20+roiH[r]+gap;}
        for(BufferedImage s:strips){float f=Math.min(1f,(width-2*gap)/(float)s.getWidth());
            int sh=Math.round(s.getHeight()*f);g.drawImage(s,gap,y,Math.round(s.getWidth()*f),sh,null);y+=sh+gap;}
        g.dispose();out.getParentFile().mkdirs();ImageIO.write(sheet,out.getName().endsWith(".png")?"png":"jpg",out);
        System.out.println("sheet "+out+" "+width+"x"+total);
    }
}
