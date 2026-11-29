package com.halftonestudio;

import java.util.Arrays;
import java.nio.file.Files;
import java.nio.file.Paths;

/** Root cause of the "Maze needs a rectangular/opaque crop" refusal, reproduced through the editor's own mask
 * construction, and the 570 contract: inset ignored for mazes; crop, circle and Snips accepted; transparent
 * pixels are not artwork (never black or white tone). */
public final class MazeInputPolicyTest {
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    /** Same formula as StudioActivity.startNewStyleRender(). */
    static boolean[] editorMask(int[] p,int w,int h,float width,float savedInset,boolean maze,boolean circle){
        boolean[] allowed=new boolean[w*h];float height=width*h/w;float margin=MazeInputPolicy.effectiveInsetMm(maze,savedInset);
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){
            float mx=(x+.5f)*width/w,my=(y+.5f)*height/h;double nx=(x+.5)/w,ny=(y+.5)/h;
            boolean inCircle=!circle||4*((nx-.5)*(nx-.5)+(ny-.5)*(ny-.5))<=1;
            allowed[y*w+x]=inCircle&&MazeInputPolicy.allowsPixel(maze,p[y*w+x])&&mx>=margin&&my>=margin&&mx<=width-margin&&my<=height-margin;
        }
        return allowed;
    }
    public static void main(String[] args)throws Exception{
        int w=160,h=192;int[] p=new int[w*h];for(int i=0;i<p.length;i++){int v=60+(i%w)*150/w;p[i]=0xff000000|v*0x10101;}
        float savedInset=5f,width=152.4f;
        // 567 root cause: the default 5 mm inset made border pixels "not allowed" for a fresh, uncropped photo.
        check(!editorMask(p,w,h,width,savedInset,false,false)[0],"fixture must reproduce the inset footprint for other styles");
        check(editorMask(p,w,h,width,savedInset,true,false)[0],"maze must ignore the no-cut inset");
        check(MazeInputPolicy.effectiveInsetMm(false,savedInset)==savedInset,"other styles keep the inset");
        for(PerfectPortraitMaze.Mode mode:PerfectPortraitMaze.Mode.values()){
            PerfectPortraitMaze.Options o=new PerfectPortraitMaze.Options();o.widthMm=width;o.mode=mode;
            PerfectPortraitMaze.Result r=PerfectPortraitMaze.generate(p,w,h,editorMask(p,w,h,width,savedInset,true,false),o);
            check(r.rectangularDomain()&&r.components()==1,"fresh photo: full rectangular maze "+mode);
            // Circle crop: accepted, maze generated inside the circle (no refusal, no clipping).
            PerfectPortraitMaze.Result c=PerfectPortraitMaze.generate(p,w,h,editorMask(p,w,h,width,savedInset,true,true),o);
            check(!c.rectangularDomain()&&c.components()>=1,"circle crop accepted "+mode);
            for(float[] loop:c.wallLoops())for(int k=0;k<loop.length;k+=2){double dx=loop[k]/width-.5,dy=loop[k+1]/(width*h/w)-.5;
                check(4*(dx*dx+dy*dy)<=1.03,"circle: vinyl outside the crop "+mode);}
        }
        // Transparency is not artwork: a transparent band is outside the domain (not light tone, not dark tone).
        int[] t=p.clone();for(int y=0;y<h;y++)for(int x=0;x<40;x++)t[y*w+x]&=0x00ffffff;
        check(!MazeInputPolicy.allowsPixel(true,t[0])&&MazeInputPolicy.allowsPixel(true,0xff000000),"maze domain excludes alpha < 128");
        check(MazeInputPolicy.allowsPixel(false,0xff000000)&&!MazeInputPolicy.allowsPixel(false,0),"other styles unchanged");
        PerfectPortraitMaze.Options o=new PerfectPortraitMaze.Options();o.widthMm=width;
        PerfectPortraitMaze.Result tr=PerfectPortraitMaze.generate(t,w,h,editorMask(t,w,h,width,savedInset,true,false),o);
        double band=40.0/w*width;
        for(float[] loop:tr.wallLoops())for(int k=0;k<loop.length;k+=2)check(loop[k]>=band-.5,"vinyl placed on transparent pixels");
        // Editor wiring: no rectangle refusal remains; the mask uses the shared policy.
        String activity=new String(Files.readAllBytes(Paths.get("app/src/main/java/com/halftonestudio/StudioActivity.java")),"UTF-8");
        check(!activity.contains("requireRectangle"),"UI still refuses non-rectangular mazes");
        check(activity.contains("MazeInputPolicy.effectiveInsetMm(portraitMaze,adjustments.marginMm)"),"UI not using inset override");
        check(activity.contains("MazeInputPolicy.allowsPixel(portraitMaze,rgb[i])"),"UI mask not using maze pixel policy");
        System.out.println("PASS inset root cause, fresh photo (8 styles), circle crop accepted inside the circle (8 styles), transparency excluded from the domain, UI wiring");
    }
}
