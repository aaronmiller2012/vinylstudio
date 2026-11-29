package com.halftonestudio;

import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;
import java.util.Locale;

/**
 * M10 diagnostic (not a gate): where and what the residual cut findings of one style are.
 * Classifies every complete-inspection finding as a vinyl NECK (midpoint inside vinyl), a waste
 * GAP (midpoint outside), TINY contour or OTHER, per sheet, and writes an overlay PNG.
 * java ... M10FindingAnatomy <style> <photo> <widthIn> <outPng> [maxSide] [raw]
 */
public final class M10FindingAnatomy {
    public static void main(String[] a)throws Exception{
        VectorBooleanEngine.install((VectorBooleanEngine.Backend)Class.forName("com.halftonestudio.JtsVectorBooleanBackend").getDeclaredConstructor().newInstance());
        int id=Integer.parseInt(a[0]);float wmm=Float.parseFloat(a[2])*25.4f;
        int maxSide=a.length>4?Integer.parseInt(a[4]):512;boolean raw=a.length>5&&"raw".equals(a[5]);
        float min=.254f,bridge=.508f;
        M4ArtBench.Photo p=M4ArtBench.load(new File("tests/m4/photos/"+a[1]),maxSide);
        VinylStyleSuite.Config c=M4ArtBench.suiteConfig(id,p,wmm,min,bridge);
        c.allowed=M10Survey.appMask(p,wmm,id);
        StyleKit.Result g=VinylStyleSuite.generate(p.argb,p.w,p.h,c);
        StyleKit.Result cut=raw?g:VinylStyleSuite.prepareForCutting(g,id,min,bridge);
        float gap=VinylStyleSuite.generationGapMm(bridge,min);
        float s=Float.parseFloat(System.getProperty("scale","12"));
        int W=(int)(cut.widthMm*s),H=(int)(cut.heightMm*s);
        BufferedImage img=new BufferedImage(W,H,BufferedImage.TYPE_INT_RGB);
        Graphics2D gr=img.createGraphics();gr.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        gr.setColor(Color.WHITE);gr.fillRect(0,0,W,H);
        int only=Integer.getInteger("layer",-1);
        for(int li=0;li<cut.layers.size();li++){
            StyleKit.Layer l=cut.layers.get(li);
            if(only>=0&&li!=only)continue;
            Path2D.Float path=new Path2D.Float(Path2D.WIND_EVEN_ODD);
            for(float[] q:l.loops){path.moveTo(q[0]*s,q[1]*s);for(int i=2;i<q.length;i+=2)path.lineTo(q[i]*s,q[i+1]*s);path.closePath();}
            StyleKit.Result one=new StyleKit.Result(cut.widthMm,cut.heightMm);one.layers.add(l);
            List<StyleCutGeometryPreflight.Warning> f=StyleCutGeometryPreflight.inspect(one,min,gap,1<<28);
            int neck=0,gp=0,tiny=0,other=0;
            for(StyleCutGeometryPreflight.Warning w:f){
                if(w.reason.startsWith("Check narrow")){tiny++;continue;}
                if(w.category!=StyleCutGeometryPreflight.Category.CLEARANCE){other++;continue;}
                if(path.contains(w.midXMm*s,w.midYMm*s))neck++;else gp++;
            }
            System.out.printf(Locale.US,"L%d %s loops=%d findings=%d neck=%d gap=%d tiny=%d other=%d%n",li+1,l.name,l.loops.size(),f.size(),neck,gp,tiny,other);
            if(only>=0||cut.layers.size()==1||Boolean.getBoolean("all")){
                gr.setColor(new Color(l.color&0xffffff));gr.fill(path);
                gr.setColor(new Color(0,0,0,90));gr.draw(path);
            }
            int dump=Integer.getInteger("dump",0);
            for(StyleCutGeometryPreflight.Warning w:f)if(dump-->0)System.out.printf(Locale.US,"  %s at %.2f,%.2f mid %.2f,%.2f%n",w.reason,w.xMm,w.yMm,w.midXMm,w.midYMm);
            for(StyleCutGeometryPreflight.Warning w:f){
                boolean in=path.contains(w.midXMm*s,w.midYMm*s);
                gr.setColor(w.reason.startsWith("Check narrow")?Color.BLUE:in?Color.RED:Color.MAGENTA);
                gr.drawOval((int)(w.midXMm*s)-4,(int)(w.midYMm*s)-4,8,8);
            }
        }
        gr.dispose();javax.imageio.ImageIO.write(img,"png",new File(a[3]));
    }
}
