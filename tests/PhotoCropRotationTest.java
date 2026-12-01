package com.halftonestudio;

import java.util.Arrays;
import java.util.Random;

public final class PhotoCropRotationTest {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private static int[] forward(int x,int y,int w,int h,int t){
        switch(t){
            case 1:return new int[]{h-1-y,x};
            case 2:return new int[]{w-1-x,h-1-y};
            case 3:return new int[]{y,w-1-x};
            default:return new int[]{x,y};
        }
    }
    public static void main(String[] args){
        Random random=new Random(580);
        for(int i=0;i<1000;i++){
            int w=1+random.nextInt(31),h=1+random.nextInt(31);
            for(int t=0;t<4;t++){
                int ow=PhotoCropRotation.width(w,h,t),oh=PhotoCropRotation.height(w,h,t);
                int x=random.nextInt(ow),y=random.nextInt(oh),rw=1+random.nextInt(ow-x),rh=1+random.nextInt(oh-y);
                int[] rect=PhotoCropRotation.sourceRect(new int[]{x,y,rw,rh},w,h,t);
                check(rect[0]>=0&&rect[1]>=0&&rect[0]+rect[2]<=w&&rect[1]+rect[3]<=h,"source bounds");
                check(rect[2]*rect[3]==rw*rh,"area changed");
                for(int sy=0;sy<h;sy++)for(int sx=0;sx<w;sx++){
                    int[] q=forward(sx,sy,w,h,t);
                    boolean source=sx>=rect[0]&&sx<rect[0]+rect[2]&&sy>=rect[1]&&sy<rect[1]+rect[3];
                    boolean oriented=q[0]>=x&&q[0]<x+rw&&q[1]>=y&&q[1]<y+rh;
                    check(source==oriented,"pixel membership changed");
                }
                check(Arrays.equals(PhotoCropRotation.sourceRect(new int[]{0,0,ow,oh},w,h,t),new int[]{0,0,w,h}),"full source");
            }
            float[] b={.1f,.2f,.6f,.8f},current=b;
            for(int t=0;t<4;t++)current=PhotoCropRotation.turn(current,true);
            for(int j=0;j<4;j++)check(Math.abs(b[j]-current[j])<1e-6f,"four-turn identity");
            current=PhotoCropRotation.turn(PhotoCropRotation.turn(b,true),false);
            for(int j=0;j<4;j++)check(Math.abs(b[j]-current[j])<1e-6f,"inverse identity");
        }
        check(PhotoCropRotation.normalize(-1)==3,"negative quarter turn");
        check(!PhotoCropRotation.valid(new float[]{0,0,Float.NaN,1}),"reject NaN");
        check(!PhotoCropRotation.valid(new float[]{0,0,0,1}),"reject empty");
        System.out.println("PASS "+checks+" rotation geometry checks");
    }
}
