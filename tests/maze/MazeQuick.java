package com.halftonestudio;

import java.io.File;

/** Quick visual + timing check: java MazeQuick photo outDir widthMm [modes...] */
public final class MazeQuick {
    public static void main(String[] a)throws Exception{
        int[] d=new int[2];int[] px=MazeRender.load(new File(a[0]),850,d);double width=Double.parseDouble(a[2]);
        for(PerfectPortraitMaze.Mode m:PerfectPortraitMaze.Mode.values()){
            if(a.length>3&&!java.util.Arrays.asList(a).subList(3,a.length).contains(m.name()))continue;
            PerfectPortraitMaze.Options o=new PerfectPortraitMaze.Options();o.mode=m;o.widthMm=width;o.minWallMm=.254;o.minPassageMm=.8;o.detail=90;
            long t=System.nanoTime();PerfectPortraitMaze.Result r;
            try{r=PerfectPortraitMaze.generate(px,d[0],d[1],null,o);}catch(RuntimeException e){System.out.println(m+" FAILED "+e);e.printStackTrace();continue;}
            long ms=(System.nanoTime()-t)/1000000;
            int pts=0,pos=0,neg=0,tiny=0;for(float[] l:r.wallLoops()){pts+=l.length/2;double ar=0;for(int i=0;i<l.length;i+=2){int j=(i+2)%l.length;ar+=l[i]*l[j+1]-l[j]*l[i+1];}ar/=2;if(ar>0)pos++;else neg++;if(Math.abs(ar)<1)tiny++;}
            System.out.printf("   loops +%d -%d tiny(<1mm2)=%d%n",pos,neg,tiny);
            System.out.printf("%-16s %6d ms nodes=%d loops=%d pts=%d comps=%d pitch=%.2f%n",m,ms,r.nodeCount(),r.wallLoops().size(),pts,r.components(),r.pitchMm);
            float[][] mk=new float[r.components()][];for(int c=0;c<mk.length;c++)mk[c]=r.markers(c);
            MazeRender.save(MazeRender.draw(r.wallLoops(),r.domainLoops(),r.widthMm,r.heightMm,1200/r.widthMm,0x161616,0xf4efe6,null,false,null),new File(a[1],m.name().toLowerCase()+".png"));
            MazeRender.save(MazeRender.draw(r.wallLoops(),r.domainLoops(),r.widthMm,r.heightMm,1200/r.widthMm,0x161616,0xf4efe6,r.solutionMm(),true,mk),new File(a[1],m.name().toLowerCase()+"-solved.png"));
        }
    }
}
