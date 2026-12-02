package com.halftonestudio;
import java.util.Arrays;
import java.util.Random;
public final class StyleHueMemory582Test {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args){
        Random random=new Random(582);
        for(int trial=0;trial<1000;trial++){
            int[] visible=new int[9],base=new int[9];
            for(int i=0;i<9;i++){visible[i]=random.nextInt()|0xff000000;base[i]=random.nextInt()|0xff000000;}
            int hue=random.nextInt(361)-180;
            int[] exact=base.clone(),original=visible.clone();
            StyleHueMemory first=StyleHueMemory.restore(visible,base,hue);
            check(first.degrees==hue,"hue offset lost");
            check(Arrays.equals(first.baseColors(),exact),"base palette changed");
            base[0]^=1;int[] returned=first.baseColors();returned[1]^=1;
            check(Arrays.equals(first.baseColors(),exact),"memory aliases mutable palette");
            StyleHueMemory other=StyleHueMemory.restore(visible,null,0);
            check(other.degrees==0&&Arrays.equals(other.baseColors(),original),"legacy migration changed colors");
            check(first.degrees==hue&&Arrays.equals(first.baseColors(),exact),"second style overwrote first");
            check(Arrays.equals(visible,original),"restore modified visible swatches");
            StyleHueMemory roundTrip=StyleHueMemory.restore(visible,first.baseColors(),first.degrees);
            check(roundTrip.degrees==hue&&Arrays.equals(roundTrip.baseColors(),exact),"serialized state lost");
        }
        int[] colors=new int[9];Arrays.fill(colors,0xff123456);
        check(StyleHueMemory.restore(colors,colors,999).degrees==180,"upper clamp");
        check(StyleHueMemory.restore(colors,colors,-999).degrees==-180,"lower clamp");
        StyleHueMemory invalid=StyleHueMemory.restore(colors,new int[8],120);
        check(invalid.degrees==0&&Arrays.equals(invalid.baseColors(),colors),"invalid legacy bank fallback");
        System.out.println("PASS "+checks+" specialty hue memory assertions");
    }
}
