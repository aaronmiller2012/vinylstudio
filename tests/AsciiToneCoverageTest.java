package com.halftonestudio;

import java.util.Arrays;
import java.util.List;

/** Physical coverage and complete-sheet regression, independent of Android fonts. */
public final class AsciiToneCoverageTest {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private static double area(VinylEngine.Shape s){
        if(s==null)return 0;
        double sum=0;
        for(float[] ring:s.contours==null?new float[][]{s.xy}:s.contours){
            double a=0;
            for(int i=0;i<ring.length;i+=2){int j=(i+2)%ring.length;
                a+=(double)ring[i]*ring[j+1]-(double)ring[j]*ring[i+1];
            }
            sum+=a*.5;
        }
        return Math.abs(sum);
    }
    private static void selector(){
        for(float min:new float[]{.254f,.4f,.8f})for(float footprint:new float[]{2.6f,4.5f,8f}){
            AsciiScreenMotif selector=new AsciiScreenMotif();
            double previous=-1;
            for(float desired:new float[]{.05f,.2f,.4f,.6f,.8f,1f}){
                double total=0;int letters=0;
                for(int i=0;i<120;i++){
                    VinylEngine.Shape shape=selector.choose(15,15,footprint,desired,min,0,0,i/12,i%12);
                    if(shape==null)continue;
                    float[] b=shape.bounds();
                    check(b[0]>=15-footprint/2-.002f&&b[1]>=15-footprint/2-.002f&&b[2]<=15+footprint/2+.002f&&b[3]<=15+footprint/2+.002f,"footprint escaped");
                    double actual=area(shape)/(footprint*footprint);
                    check(Math.abs(actual-selector.lastCoverage())<.002,"reported coverage differs from cut polygon: "+actual+" / "+selector.lastCoverage());
                    total+=actual;
                    if(shape.contours!=null)letters++;
                    selector.accepted(i/12);
                }
                double mean=total/120;
                check(mean+.015>=previous,"nonmonotonic tone response");
                check(Math.abs(mean-desired)<.065,"tone error "+min+" / "+footprint+" / "+desired+" : "+mean);
                if(desired>=.4f&&desired<=.6f)check(letters>=60,"midtones lost letterforms");
                previous=mean;
            }
        }
    }
    private static VinylEngine.Settings settings(float width,float spacing){
        VinylEngine.Settings s=VinylEngine.Settings.defaults();
        s.pattern=VinylEngine.ASCII;s.widthMm=width;s.masterSpacingMm=spacing;
        s.minimumMm=.254f;s.marginMm=2f;s.bridgeMm=.35f;s.shapeScale=.88f;
        s.registration=false;s.masterContrast=1f;
        return s;
    }
    private static void sheets(){
        int w=96,h=96;int[] px=new int[w*h];
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){
            int v=x<w/3?20:x<2*w/3?135:250;
            px[y*w+x]=0xff000000|v<<16|v<<8|v;
        }
        VinylEngine.Settings s=settings(279.4f,4.5f);
        VinylEngine.Result r=VinylEngine.generate(px,w,h,s),again=VinylEngine.generate(px,w,h,s);
        int black=-1;
        for(int i=0;i<r.settings.layers.size();i++){
            check(VinylEngine.svg(r,i).equals(VinylEngine.svg(again,i)),"non-deterministic glyph sheet");
            check(VinylEngine.svgElementsForLayer(r,i)<5000,"path budget");
            if(r.settings.layers.get(i).cmykChannel==3)black=i;
        }
        check(black>=0,"missing black layer");
        double[] fill=new double[3];double[] vertical=new double[2];
        for(VinylEngine.Shape shape:r.shapes.get(black)){
            float[] b=shape.bounds();double cx=(b[0]+b[2])*.5,cy=(b[1]+b[3])*.5;
            int band=Math.min(2,(int)(cx/s.widthMm*3));fill[band]+=area(shape);
            if(band==0)vertical[cy<r.heightMm/2?0:1]+=area(shape);
        }
        check(fill[0]>fill[1]*1.35&&fill[1]>fill[2]*2,"dark-to-light black separation lost: "+Arrays.toString(fill));
        check(vertical[0]>0&&vertical[1]/vertical[0]>.88&&vertical[1]/vertical[0]<1.12,"dark sheet truncated along rows");
        check(VinylEngine.validateExport(r)==null,"valid render not exportable");
        // Too-dense artwork must never return a partly populated sheet. 582 P1: it is either
        // refused explicitly or rendered WHOLE at a coarser, reported spacing (saved unchanged).
        Arrays.fill(px,0xff000000);s=settings(279.4f,2.5f);
        VinylEngine.Result dense=null;String refusal=null;
        try{dense=VinylEngine.generate(px,w,h,s);}catch(IllegalArgumentException expected){refusal=expected.getMessage();}
        if(dense==null){
            check(refusal!=null&&(refusal.contains("cut path budget")||refusal.contains("5,000-shape")),"unexplained refusal: "+refusal);
        }else{
            check(s.masterSpacingMm==2.5f,"saved spacing mutated by the budget fit");
            check(AsciiBudgetAdvice.fittedSummary(dense,-1)!=null,"over-budget screen returned without reporting the fitted spacing");
            int nonEmpty=0;
            for(int i=0;i<dense.settings.layers.size();i++){
                check(VinylEngine.svgElementsForLayer(dense,i)<5000,"fitted path budget");
                if(dense.shapes.get(i).isEmpty())continue;
                nonEmpty++;
                // A uniform black fixture covers every quadrant equally; a sheet truncated
                // part-way through the screen would leave the last rows or columns empty.
                double[] q=new double[4];
                for(VinylEngine.Shape shape:dense.shapes.get(i)){
                    float[] b=shape.bounds();double cx=(b[0]+b[2])*.5,cy=(b[1]+b[3])*.5;
                    q[(cy<dense.heightMm/2?0:2)+(cx<s.widthMm/2?0:1)]+=area(shape);
                }
                double lo=Math.min(Math.min(q[0],q[1]),Math.min(q[2],q[3])),hi=Math.max(Math.max(q[0],q[1]),Math.max(q[2],q[3]));
                check(lo>0&&lo/hi>.85,"fitted dense sheet "+(i+1)+" is incomplete: "+Arrays.toString(q));
            }
            check(nonEmpty>0,"fitted dense artwork is empty");
            check(VinylEngine.validateExport(dense)==null,"fitted dense render not exportable");
        }
        Arrays.fill(px,0x00000000);s=settings(152.4f,4.2f);
        for(List<VinylEngine.Shape> layer:VinylEngine.generate(px,w,h,s).shapes)check(layer.isEmpty(),"transparent crop gained marks");
    }
    public static void main(String[] args){selector();sheets();System.out.println("PASS "+checks+" ASCII tone and complete-sheet assertions");}
}
