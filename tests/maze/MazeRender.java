package com.halftonestudio;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;

/** Host-only rendering helpers for maze qualification (Java2D, even-odd fill of the exact export loops). */
final class MazeRender {
    private MazeRender(){}
    static int[] load(File f,int maxSide,int[] dims)throws Exception{
        BufferedImage src=ImageIO.read(f);int w=src.getWidth(),h=src.getHeight();double s=Math.min(1,maxSide/(double)Math.max(w,h));
        int W=Math.max(2,(int)Math.round(w*s)),H=Math.max(2,(int)Math.round(h*s));
        BufferedImage b=new BufferedImage(W,H,BufferedImage.TYPE_INT_ARGB);Graphics2D g=b.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);g.drawImage(src,0,0,W,H,null);g.dispose();
        dims[0]=W;dims[1]=H;return b.getRGB(0,0,W,H,null,0,W);
    }
    static Path2D path(List<float[]> loops){Path2D.Double p=new Path2D.Double(Path2D.WIND_EVEN_ODD);
        for(float[] l:loops){p.moveTo(l[0],l[1]);for(int i=2;i<l.length;i+=2)p.lineTo(l[i],l[i+1]);p.closePath();}return p;}
    /** Walls (ink) over background, optionally inside a domain outline, at pxPerMm. */
    static BufferedImage draw(List<float[]> walls,List<float[]> domain,double wMm,double hMm,double pxPerMm,int ink,int paper,float[] solution,boolean labels,float[][] markers){
        int W=(int)Math.ceil(wMm*pxPerMm),H=(int)Math.ceil(hMm*pxPerMm);
        BufferedImage img=new BufferedImage(W,H,BufferedImage.TYPE_INT_RGB);Graphics2D g=img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(0xd8d8d8));g.fillRect(0,0,W,H);
        g.scale(pxPerMm,pxPerMm);
        g.setColor(new Color(paper));if(domain!=null)g.fill(path(domain));else g.fillRect(0,0,(int)Math.ceil(wMm),(int)Math.ceil(hMm));
        g.setColor(new Color(ink));g.fill(path(walls));
        if(solution!=null&&solution.length>=4){Path2D.Double s=new Path2D.Double();s.moveTo(solution[0],solution[1]);for(int i=2;i<solution.length;i+=2)s.lineTo(solution[i],solution[i+1]);
            g.setColor(new Color(0xE34C31));g.setStroke(new BasicStroke((float)Math.max(.35,wMm/400),BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.draw(s);}
        if(labels&&markers!=null){g.setFont(new Font("SansSerif",Font.BOLD,1).deriveFont((float)Math.max(2.5,wMm/32)));
            for(float[] m:markers){g.setColor(new Color(0x1f8a3b));g.fill(new java.awt.geom.Ellipse2D.Double(m[0]-1.2,m[1]-1.2,2.4,2.4));
                g.setColor(new Color(0xc0392b));g.fill(new java.awt.geom.Rectangle2D.Double(m[4]-1.2,m[5]-1.2,2.4,2.4));}}
        g.dispose();return img;
    }
    static void save(BufferedImage b,File f)throws Exception{f.getParentFile().mkdirs();ImageIO.write(b,"png",f);}
}
