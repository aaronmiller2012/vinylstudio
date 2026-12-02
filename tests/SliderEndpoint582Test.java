package com.halftonestudio;
import java.util.Random;
public final class SliderEndpoint582Test {
    private static int checks;
    private static void check(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
    private static void range(float min,float max,float step){
        int n=SliderRangePolicy.steps(min,max,step);
        check(SliderRangePolicy.value(n,min,max,step)==max,"exact maximum");
        check(SliderRangePolicy.progress(max,min,max,step)==n,"maximum restoration");
        check(SliderRangePolicy.progress(max+100,min,max,step)==n,"upper clamp");
        for(int i=0;i<=n;i++){
            float v=SliderRangePolicy.value(i,min,max,step);
            check(SliderRangePolicy.progress(v,min,max,step)==i,"thumb round trip: "+min+", "+max+", "+step+", "+i);
            if(i==0)continue;
            float lo=SliderRangePolicy.value(i-1,min,max,step);
            float a=lo+(v-lo)*.25f,b=lo+(v-lo)*.75f;
            check(SliderRangePolicy.progress(a,min,max,step)==i-1,"nearest lower");
            check(SliderRangePolicy.progress(b,min,max,step)==i,"nearest upper");
        }
    }
    public static void main(String[] args){
        range(0,.21f,.1f);range(-1,-.79f,.1f);range(.065f,.066f,.005f);range(.1f,.1f,.02f);range(0,100,5);range(0,.95f,.1f);
        Random random=new Random(582);
        for(int i=0;i<5000;i++){
            float min=(random.nextInt(2001)-1000)/100f;
            float step=(1+random.nextInt(100))/1000f;
            int full=random.nextInt(40);
            float fraction=(1+random.nextInt(9))/10f;
            range(min,min+step*(full+fraction),step);
        }
        System.out.println("PASS "+checks+" slider endpoint and nearest-position assertions");
    }
}
