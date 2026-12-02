package com.halftonestudio;

import java.util.Random;

public final class AsciiScreenFootprintTest {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private static double distance(double dx,double dy,double f){
        return Math.hypot(Math.max(0,Math.abs(dx)-f),Math.max(0,Math.abs(dy)-f));
    }
    public static void main(String[] args){
        check(Math.abs(AsciiScreenFootprint.size(4,.5f,1,1,0)-3.5)<1e-6,"axis aligned");
        double c=Math.sqrt(.5);
        check(Math.abs(AsciiScreenFootprint.size(4,.5f,1,c,c)-3.5*c)<1e-6,"45 degree bound");
        check(AsciiScreenFootprint.size(4,.5f,1,1,0)>4*c,"recover unused aligned space");
        check(AsciiScreenFootprint.size(4,4,1,1,0)==0,"impossible gap");
        check(AsciiScreenFootprint.size(4,-1,1,1,0)==0,"negative gap");
        check(AsciiScreenFootprint.size(Float.NaN,.5f,1,1,0)==0,"invalid spacing");
        Random r=new Random(581);
        for(int i=0;i<4000;i++){
            float sp=.5f+r.nextFloat()*12,gap=r.nextFloat()*sp*.99f,scale=.3f+r.nextFloat()*.7f;
            double a=r.nextDouble()*Math.PI*2,ca=Math.cos(a),sa=Math.sin(a);
            float f=AsciiScreenFootprint.size(sp,gap,scale,ca,sa);
            check(f>=0&&f<=sp-gap+1e-5,"footprint range");
            check(Math.abs(f-AsciiScreenFootprint.size(sp,gap,scale,-sa,ca))<1e-5,"quarter-turn symmetry");
            for(int x=-3;x<=3;x++)for(int y=-3;y<=3;y++)if(x!=0||y!=0){
                double dx=sp*(x*ca-y*sa),dy=sp*(x*sa+y*ca);
                check(distance(dx,dy,f)+1e-5>=gap,"neighbor gap violated");
            }
        }
        System.out.println("PASS "+checks+" ASCII screen gap assertions");
    }
}
