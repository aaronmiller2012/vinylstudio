package com.halftonestudio;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.PrintWriter;
import java.util.*;
import java.util.List;

/**
 * Before/after photographic benchmark for the maze styles (host only).
 * java MazeBench photosDir outDir sizesIn(comma) modes(comma|ALL) [images]
 *
 * Metrics, computed on the exact exported wall loops rasterised at 4 px/mm (ink 3 %, paper 100 %):
 *  - tone_ms: mean Pearson correlation of L* between maze and photo after Gaussian viewing blur at
 *    σ = W/60, W/100 and W/160 (multiscale tonal similarity; blur scales with artwork width);
 *  - edge: Pearson correlation of gradient magnitude at σ = W/160 (edge preservation);
 *  - range: L* spread (p95−p5) of the viewed maze, i.e. usable tonal range;
 *  - lerr: mean |ΔL*| after the photo is linearly mapped into the maze's own L* range.
 * Old = frozen build-569 engine (LegacyPortraitMaze569) with identical photo, width and floors.
 */
public final class MazeBench {
    static final double PXMM=4;
    public static void main(String[] a)throws Exception{
        File photos=new File(a[0]);File out=new File(a[1]);out.mkdirs();
        double[] sizes=Arrays.stream(a[2].split(",")).mapToDouble(Double::parseDouble).toArray();
        Set<String> modes=new HashSet<>(Arrays.asList(a[3].split(",")));boolean images=a.length>4&&a[4].equals("images");
        File[] files=photos.listFiles((d,n)->n.endsWith(".png")||n.endsWith(".jpg"));Arrays.sort(files);
        try(PrintWriter tsv=new PrintWriter(new File(out,"maze-bench.tsv"),"UTF-8")){
            tsv.println("photo\tsize_in\tmode\tengine\tms\tcells\tloops\ttone_ms\tedge\trange\tlerr\tpitch_mm");
            for(File f:files){int[] d=new int[2];int[] px=MazeRender.load(f,850,d);String photo=f.getName().replaceAll("\\..*","");
                for(double in:sizes)for(PerfectPortraitMaze.Mode m:PerfectPortraitMaze.Mode.values()){
                    if(!modes.contains("ALL")&&!modes.contains(m.name()))continue;
                    double w=in*25.4;
                    for(int eng=0;eng<2;eng++){
                        long t=System.nanoTime();List<float[]> loops;double h;int cells;double pitch;
                        try{
                            if(eng==0){LegacyPortraitMaze569.Options o=new LegacyPortraitMaze569.Options();o.mode=LegacyPortraitMaze569.Mode.valueOf(m.name());o.widthMm=w;o.minWallMm=.254;o.minPassageMm=.8;o.detail=90;
                                LegacyPortraitMaze569.Result r=LegacyPortraitMaze569.generate(px,d[0],d[1],null,o);loops=r.wallLoops();h=r.heightMm;cells=r.columns*r.rows;pitch=w/r.columns;}
                            else{PerfectPortraitMaze.Options o=new PerfectPortraitMaze.Options();o.mode=m;o.widthMm=w;o.minWallMm=.254;o.minPassageMm=.8;o.detail=90;
                                PerfectPortraitMaze.Result r=PerfectPortraitMaze.generate(px,d[0],d[1],null,o);loops=r.wallLoops();h=r.heightMm;cells=r.nodeCount();pitch=r.pitchMm;}
                        }catch(RuntimeException e){tsv.printf(Locale.ROOT,"%s\t%.0f\t%s\t%s\tFAIL %s%n",photo,in,m,eng==0?"old":"new",e.getMessage());continue;}
                        long ms=(System.nanoTime()-t)/1_000_000;
                        double[] met=metrics(px,d[0],d[1],loops,w,h);
                        tsv.printf(Locale.ROOT,"%s\t%.0f\t%s\t%s\t%d\t%d\t%d\t%.4f\t%.4f\t%.1f\t%.2f\t%.2f%n",photo,in,m,eng==0?"old":"new",ms,cells,loops.size(),met[0],met[1],met[2],met[3],pitch);tsv.flush();
                        if(images)MazeRender.save(MazeRender.draw(loops,null,w,h,Math.min(8,1000/w),0x161616,0xf4efe6,null,false,null),new File(out,"img/"+photo+"__"+m.name().toLowerCase()+"__"+(int)in+"in__"+(eng==0?"old":"new")+".png"));
                    }
                }
                if(images)MazeRender.save(source(px,d[0],d[1]),new File(out,"img/"+photo+"__source.png"));
            }
        }
    }
    static BufferedImage source(int[] px,int w,int h){BufferedImage b=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);b.setRGB(0,0,w,h,px,0,w);return b;}
    static double[] metrics(int[] px,int pw,int ph,List<float[]> loops,double wMm,double hMm){
        int W=(int)Math.ceil(wMm*PXMM),H=(int)Math.ceil(hMm*PXMM);
        BufferedImage img=new BufferedImage(W,H,BufferedImage.TYPE_BYTE_GRAY);Graphics2D g=img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.setColor(Color.WHITE);g.fillRect(0,0,W,H);
        g.scale(PXMM,PXMM);g.setColor(Color.BLACK);g.fill(MazeRender.path(loops));g.dispose();
        float[] mazeY=new float[W*H],srcY=new float[W*H];byte[] buf=((java.awt.image.DataBufferByte)img.getRaster().getDataBuffer()).getData();
        for(int i=0;i<W*H;i++){double c=1-(buf[i]&255)/255.0;mazeY[i]=(float)(1-.97*c);}
        for(int y=0;y<H;y++)for(int x=0;x<W;x++){int sx=Math.min(pw-1,(int)((x+.5)/W*pw)),sy=Math.min(ph-1,(int)((y+.5)/H*ph));int c=px[sy*pw+sx];
            srcY[y*W+x]=(float)MazeImageField.luminanceOf(MazeImageField.lightness(c));}
        double tone=0;double[] sig={wMm/60,wMm/100,wMm/160};float[] mL=null,sL=null;
        for(double s:sig){float[] mb=MazeImageField.blur(mazeY,W,H,(float)(s*PXMM)),sb=MazeImageField.blur(srcY,W,H,(float)(s*PXMM));
            float[] ml=lstar(mb),sl=lstar(sb);tone+=pearson(ml,sl)/sig.length;if(s==sig[1]){mL=ml;sL=sl;}}
        float[] me=gradMag(lstar(MazeImageField.blur(mazeY,W,H,(float)(wMm/160*PXMM))),W,H),se=gradMag(lstar(MazeImageField.blur(srcY,W,H,(float)(wMm/160*PXMM))),W,H);
        double edge=pearson(me,se);
        float[] sorted=mL.clone();Arrays.sort(sorted);double lo=sorted[(int)(sorted.length*.05)],hi=sorted[(int)(sorted.length*.95)];
        float[] ss=sL.clone();Arrays.sort(ss);double slo=ss[(int)(ss.length*.05)],shi=ss[(int)(ss.length*.95)];
        double err=0;for(int i=0;i<mL.length;i++){double t=(sL[i]-slo)/Math.max(1e-6,shi-slo);double target=lo+(hi-lo)*Math.max(0,Math.min(1,t));err+=Math.abs(mL[i]-target);}
        return new double[]{tone,edge,hi-lo,err/mL.length};
    }
    static float[] lstar(float[] y){float[] o=new float[y.length];for(int i=0;i<y.length;i++){double v=y[i];o[i]=(float)(v>0.008856?116*Math.cbrt(v)-16:903.3*v);}return o;}
    static float[] gradMag(float[] a,int w,int h){float[] o=new float[a.length];for(int y=1;y<h-1;y++)for(int x=1;x<w-1;x++){int i=y*w+x;float dx=a[i+1]-a[i-1],dy=a[i+w]-a[i-w];o[i]=(float)Math.sqrt(dx*dx+dy*dy);}return o;}
    static double pearson(float[] a,float[] b){double ma=0,mb=0;int n=a.length;for(int i=0;i<n;i++){ma+=a[i];mb+=b[i];}ma/=n;mb/=n;double sab=0,saa=0,sbb=0;
        for(int i=0;i<n;i++){double x=a[i]-ma,y=b[i]-mb;sab+=x*y;saa+=x*x;sbb+=y*y;}return sab/Math.sqrt(Math.max(1e-12,saa*sbb));}
}
