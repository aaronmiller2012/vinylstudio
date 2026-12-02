package com.halftonestudio;

import java.util.HashSet;

/** Fixed baseline from the angle-aware ASCII selector, before the cut-count preference. */
public final class AsciiWeedabilityTest {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args){
        int glyphs=0,extra=0;double coverage=0;
        for(float min:new float[]{.254f,.4f,.8f})for(float footprint:new float[]{2.6f,4.5f,8f}){
            AsciiScreenMotif selector=new AsciiScreenMotif();
            HashSet<Character> symbols=new HashSet<>();
            for(int i=0;i<900;i++){
                float target=.08f+.86f*(i%30)/29;
                VinylEngine.Shape shape=selector.choose(15,15,footprint,target,min,
                    (i%7-3)*.035f,(i%5-2)*.03f,i/30,i%30);
                check(shape!=null,"tone sample disappeared");
                glyphs++;extra+=(shape.contours==null?1:shape.contours.length)-1;
                coverage+=selector.lastCoverage();symbols.add(selector.lastSymbol());selector.accepted(i/30);
            }
            // Keep the same observed character diversity, including at small physical sizes.
            check(symbols.size()>=(min==.8f&&footprint==2.6f?19:41),"glyph diversity regressed");
        }
        check(glyphs==8100,"missing samples");
        check(extra<=814,"less than 30 percent reduction from 1163 baseline extra contours: "+extra);
        check(extra>0,"all multi-contour characters removed");
        check(Math.abs(coverage-4108.8735225871205)<.5,"physical filled area changed materially");
        System.out.printf(java.util.Locale.ROOT,"PASS %d weedability assertions: %d glyphs, extra contours 1163 -> %d, coverage %.6f%n",checks,glyphs,extra,coverage);
    }
}
