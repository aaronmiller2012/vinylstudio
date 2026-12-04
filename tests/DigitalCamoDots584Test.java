package com.halftonestudio;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.util.*;

/**
 * Build 584 Digital Camouflage "dots" regression on a SYNTHETIC portrait-like fixture
 * (no personal photo): transparent background, face oval, hair band, textured beard,
 * dark eyes with bright highlights. Renders the production style (VinylStyleSuite
 * Digital Camo Portrait, 9 sheets, app cut values) and measures the TRACED cut sheets
 * stacked as they are mounted:
 *  - interior dots: visible pieces of 0.15..1.1 mm2 away from the artwork rim;
 *  - interior base exposures: the solid L1 showing through inside the artwork;
 *  - small photo features (eye highlights) still visible;
 *  - cut preflight findings no worse than build 583 on the same fixture.
 * Build 583 fails the dot and exposure limits (see the numbers printed by both builds in
 * tests/run-v3-digital-camo-dots-584-gate.sh); it compiles against both trees.
 */
public final class DigitalCamoDots584Test {
    static final float MIN=.254f,BRIDGE=.5f;
    static int failures=0;
    static void ok(boolean c,String m){if(!c){failures++;System.out.println("FAIL "+m);}}

    /** Deterministic synthetic head-and-shoulders: ARGB, alpha 0 outside the subject. */
    static int[] fixture(int w,int h){
        int[] p=new int[w*h];Random r=new Random(584);
        float[] noise=new float[w*h];for(int i=0;i<noise.length;i++)noise[i]=r.nextFloat();
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){
            float nx=(x+.5f)/w,ny=(y+.5f)/h;
            float hx=(nx-.5f)/.30f,hy=(ny-.42f)/.36f;boolean head=hx*hx+hy*hy<=1f;
            boolean shoulders=ny>.76f&&Math.abs(nx-.5f)<.47f-.25f*(1f-(ny-.76f)/.24f);
            if(!head&&!shoulders){p[y*w+x]=0;continue;}
            float lum;int rr,gg,bb;
            if(shoulders&&!head){lum=.82f-.08f*Math.abs(nx-.5f);}
            else{
                lum=.70f-.18f*Math.abs(nx-.5f)/.30f;                     // skin, darker at the sides
                if(ny<.16f)lum=.22f+.05f*noise[y*w+x];                   // hair band
                float bx=(nx-.5f)/.26f,by=(ny-.66f)/.17f;
                if(bx*bx+by*by<1f&&ny>.55f){                             // textured beard
                    float n=noise[y*w+x]*.6f+noise[y*w+Math.min(w-1,x+1)]*.4f;
                    lum=.18f+.42f*n*n;
                }
                for(int side=-1;side<=1;side+=2){                         // eyes, pupils, highlights
                    float ex=(nx-(.5f+side*.11f))/.055f,ey=(ny-.36f)/.028f;
                    if(ex*ex+ey*ey<1f)lum=.12f;
                    float hxl=(nx-(.5f+side*.11f+.012f))/.010f,hyl=(ny-.355f)/.010f;
                    if(hxl*hxl+hyl*hyl<1f)lum=.97f;
                }
                float mx=(nx-.5f)/.09f,my=(ny-.53f)/.014f;if(mx*mx+my*my<1f)lum=.16f; // mouth
            }
            int v=Math.max(0,Math.min(255,Math.round(lum*255)));
            rr=Math.min(255,v+18);gg=v;bb=Math.max(0,v-12);
            p[y*w+x]=0xff000000|rr<<16|gg<<8|bb;
        }
        return p;
    }
    static boolean[] allowed(int[] p,int w,int h,float widthMm){
        boolean[] a=new boolean[w*h];float hm=widthMm*h/(float)w;
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){int i=y*w+x;float mx=(x+.5f)*widthMm/w,my=(y+.5f)*hm/h;
            a[i]=(p[i]>>>24)>=128&&mx>=5&&my>=5&&mx<=widthMm-5&&my<=hm-5;}
        return a;
    }
    /** Top-of-stack sheet index per raster pixel of the traced result (-1 = no vinyl). */
    static int[] stack(StyleKit.Result r,float mm,int W,int H){
        int[] t=new int[W*H];Arrays.fill(t,-1);
        for(int l=0;l<r.layers.size();l++){
            BufferedImage im=new BufferedImage(W,H,BufferedImage.TYPE_BYTE_GRAY);
            Graphics2D g=im.createGraphics();g.setColor(Color.WHITE);
            Path2D.Float path=new Path2D.Float(Path2D.WIND_EVEN_ODD);
            for(float[] loop:r.layers.get(l).loops){path.moveTo(loop[0]/mm,loop[1]/mm);
                for(int i=2;i<loop.length;i+=2)path.lineTo(loop[i]/mm,loop[i+1]/mm);path.closePath();}
            g.fill(path);g.dispose();
            byte[] d=((DataBufferByte)im.getRaster().getDataBuffer()).getData();
            for(int i=0;i<t.length;i++)if((d[i]&255)>127)t[i]=l;
        }
        return t;
    }

    public static void main(String[] args){
        int w=520,h=600;float widthMm=8f*25.4f;
        int[] px=fixture(w,h);
        VinylStyleSuite.Config c=new VinylStyleSuite.Config();
        c.style=VinylStyleSuite.CAMO_DIGITAL;c.detail=94;c.colorCount=9;c.widthMm=widthMm;c.minimumMm=MIN;
        c.paper=0xffffffff;c.gapMm=VinylStyleSuite.generationGapMm(BRIDGE,MIN);c.draft=false;
        int[] nine={0xff24252c,0xff71485e,0xffb36e89,0xffe3aa9e,0xfff1d6ba,0xff7695b1,0xff694b9d,0xffd87b45,0xffd87b45};
        c.palette=NewStyleColorSlots.fixedPalette(c.style,0,9,CamouflagePalette.defaults(c.style,nine));
        c.allowed=allowed(px,w,h,widthMm);
        StyleKit.Result art=VinylStyleSuite.generate(px,w,h,c);
        StyleKit.Result cut=VinylStyleSuite.prepareForCutting(art,c.style,MIN,BRIDGE);
        int findings=StyleCutGeometryPreflight.inspect(cut,MIN,StyleCutGeometryPreflight.exportGapMm(BRIDGE,MIN),100000).size();

        final float mm=.2f;final int W=(int)Math.ceil(cut.widthMm/mm),H=(int)Math.ceil(cut.heightMm/mm);
        int[] top=stack(cut,mm,W,H);
        // Artwork interior: inside the subject mask and at least 1.5 mm from its rim.
        boolean[] inside=new boolean[W*H];
        for(int y=0;y<H;y++)for(int x=0;x<W;x++){
            int sx=Math.min(w-1,(int)((x+.5f)*mm*w/widthMm)),sy=Math.min(h-1,(int)((y+.5f)*mm*w/widthMm));
            inside[y*W+x]=sy<h&&c.allowed[sy*w+sx];
        }
        int rimPx=(int)Math.ceil(1.5f/mm);
        boolean[] interior=new boolean[W*H];
        for(int y=0;y<H;y++)for(int x=0;x<W;x++){
            boolean in=true;
            for(int dy=-rimPx;dy<=rimPx&&in;dy++)for(int dx=-rimPx;dx<=rimPx;dx++){
                int xx=x+dx,yy=y+dy;if(xx<0||yy<0||xx>=W||yy>=H||!inside[yy*W+xx]){in=false;break;}}
            interior[y*W+x]=in;
        }
        int[] comp=new int[W*H];Arrays.fill(comp,-1);int[] q=new int[W*H];
        int dots=0,baseExposures=0;float px2=mm*mm;
        for(int i=0;i<W*H;i++){
            if(!inside[i]||top[i]<0||comp[i]>=0)continue;
            int lab=top[i],head=0,tail=0;q[tail++]=i;comp[i]=i;boolean interiorOnly=true;
            while(head<tail){int j=q[head++],x=j%W,y=j/W;if(!interior[j])interiorOnly=false;
                int[] nb={x>0?j-1:-1,x<W-1?j+1:-1,y>0?j-W:-1,y<H-1?j+W:-1};
                for(int k:nb)if(k>=0&&inside[k]&&top[k]==lab&&comp[k]<0){comp[k]=i;q[tail++]=k;}}
            float area=tail*px2;
            if(!interiorOnly)continue;
            if(lab==0&&area>=.15f)baseExposures++;
            else if(lab>0&&area>=.15f&&area<1.1f)dots++;
        }
        // Eye highlights (bright photo features of ~1.5 mm) must remain visible as a light sheet.
        int highlightsKept=0;
        for(int side=-1;side<=1;side+=2){
            float hx=(.5f+side*.11f+.012f)*widthMm,hy=.355f*widthMm*h/(float)w;
            int x=(int)(hx/mm),y=(int)(hy/mm);int s=top[y*W+x];
            if(s>0){double L=PerceptualVinylColor.lab(cut.layers.get(s).color)[0];
                double eye=PerceptualVinylColor.lab(cut.layers.get(top[y*W+x-(int)(2.6f/mm)]).color)[0];
                if(L>eye+.08)highlightsKept++;} // CIELAB L in 0..1
        }
        int contours=0;for(StyleKit.Layer l:cut.layers)contours+=l.loops.size();
        System.out.printf(Locale.US,"digital camo synthetic 8 in: interior dots %d, interior base exposures %d, eye highlights kept %d/2, findings %d, contours %d%n",
            dots,baseExposures,highlightsKept,findings,contours);
        ok(dots<=DOT_LIMIT,"isolated dots inside the artwork: "+dots+" > "+DOT_LIMIT);
        ok(baseExposures<=BASE_LIMIT,"solid L1 base showing inside the artwork: "+baseExposures+" > "+BASE_LIMIT);
        ok(highlightsKept==2,"small photo-supported blocks (eye highlights) were dissolved");
        ok(findings<=FINDINGS_583,"cut preflight findings increased: "+findings+" > "+FINDINGS_583+" (583)");
        for(StyleKit.Layer l:cut.layers)ok(!l.loops.isEmpty(),"empty sheet "+l.name);
        if(failures>0)throw new AssertionError(failures+" Digital Camo dot failures");
        System.out.println("PASS 584 Digital Camo dots: interior dots and base exposures removed, photo blocks kept, cuts no worse than 583");
    }
    /** 583 on this fixture: 20 interior dots, 10 base exposures, 8 findings; 584: 4, 0, 8. */
    static final int DOT_LIMIT=8,BASE_LIMIT=2,FINDINGS_583=8;
}
