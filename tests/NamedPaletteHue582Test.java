package com.halftonestudio;

import java.util.Arrays;
import java.util.Random;

/**
 * 582 audit P1 #7: a specialty named palette keeps its exact visible swatches, its hue bases
 * and its reference angle (eight- and nine-slot editors, Poster included), stays readable by
 * builds that only know "colors" + "hue", and is applied to bases-and-angle editors without
 * ever changing a visible RGB value. Audit item 10: reversing permutes exact swatches.
 */
public final class NamedPaletteHue582Test {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private static void rejects(Runnable r,String why){
        try{r.run();}catch(IllegalArgumentException expected){checks++;return;}
        throw new AssertionError("accepted: "+why);
    }
    private static int[] random(Random r,int n){int[] c=new int[n];for(int i=0;i<n;i++)c[i]=r.nextInt()|0xff000000;return c;}
    /** A saturated color whose inverse-then-forward hue rotation is not bit-exact. */
    private static int lossyColor(Random r,int degrees){
        for(int i=0;i<100_000;i++){
            int c=r.nextInt()|0xff000000;
            if(PaletteHueShift.rotateOne(PaletteHueShift.rotateOne(c,-degrees),degrees)!=c)return c;
        }
        throw new AssertionError("no lossy color found: the exactness rule would be untested");
    }
    /** What storage keeps: older builds read only "colors" and "hue". */
    private static SavedVinylPaletteLibrary.Entry stored(SavedVinylPaletteLibrary.Entry e,boolean knowsHueBases){
        return knowsHueBases?new SavedVinylPaletteLibrary.Entry(e.id,e.name,e.baseColors,e.hueDegrees,
                e.cmykSource,e.cmykBlackBase,e.cmykAccentBases,e.hueBases,e.referenceDegrees):
            new SavedVinylPaletteLibrary.Entry(e.id,e.name,e.baseColors,e.hueDegrees,e.cmykSource,e.cmykBlackBase,e.cmykAccentBases);
    }

    public static void main(String[] args){
        Random r=new Random(582);
        // ---- Entry validation: hue bases are optional, matching, and imply exact swatches at 0.
        int[] nine=random(r,9),eight=random(r,8);
        rejects(()->new SavedVinylPaletteLibrary.Entry("a","A",nine,0,false,0,new int[4],eight,10),"length mismatch");
        rejects(()->new SavedVinylPaletteLibrary.Entry("a","A",nine,15,false,0,new int[4],nine,10),"hue with bases");
        rejects(()->new SavedVinylPaletteLibrary.Entry("a","A",nine,0,false,0,new int[4],nine,181),"reference range");
        rejects(()->new SavedVinylPaletteLibrary.Entry("a","A",nine,0,false,0,new int[4],null,40),"reference without bases");
        SavedVinylPaletteLibrary.Entry legacy=new SavedVinylPaletteLibrary.Entry("a","A",eight,25);
        check(legacy.hueBases==null&&legacy.displayDegrees()==25,"legacy entry");
        int[] mutable=nine.clone();
        SavedVinylPaletteLibrary.Entry owned=new SavedVinylPaletteLibrary.Entry("b","B",nine,0,false,0,new int[4],mutable,40);
        mutable[0]^=1;check(owned.hueBases[0]==nine[0]&&owned.displayDegrees()==40,"hue bases copied");

        int lossyChecked=0;
        for(int trial=0;trial<600;trial++){
            // Multiples of 4 degrees happen to round-trip every color exactly; other angles lose
            // about 1% of colors by one RGB step, so draw the hand-edit angle from those.
            int slots=trial%2==0?9:8,hue;do{hue=r.nextInt(361)-180;}while(hue%4==0);
            // ---- Editor state: bases, hue, visible = rotate(bases, hue), one hand-picked swatch.
            int[] bases=random(r,slots),visible=PaletteHueShift.rotate(bases,hue);
            int edited=r.nextInt(slots),chosen=lossyColor(r,hue);
            visible[edited]=chosen;bases[edited]=PaletteHueShift.rotateOne(chosen,-hue);
            check(PaletteHueShift.rotate(bases,hue)[edited]!=chosen,"edited swatch is not rotate(base, hue)");

            // ---- Manual capture keeps everything; automatic photo colors have no hue model.
            NamedPaletteHue.State manual=NamedPaletteHue.capture(visible,bases,hue,true);
            check(Arrays.equals(manual.visible,visible)&&Arrays.equals(manual.bases,bases)&&manual.degrees==hue,"manual capture");
            NamedPaletteHue.State auto=NamedPaletteHue.capture(visible,bases,hue,false);
            check(Arrays.equals(auto.visible,visible)&&Arrays.equals(auto.bases,visible)&&auto.degrees==0,"auto capture");

            // ---- Save, store, read back, apply to a specialty editor: exact swatches, bases and angle.
            SavedVinylPaletteLibrary.Entry entry=NamedPaletteHue.entry("id"+trial,"P"+trial,manual);
            check(entry.hueDegrees==0&&Arrays.equals(entry.baseColors,visible)&&entry.displayDegrees()==hue,"entry layout");
            NamedPaletteHue.State back=NamedPaletteHue.specialty(stored(entry,true));
            check(Arrays.equals(back.visible,visible),"visible swatches not restored exactly");
            check(Arrays.equals(back.bases,bases)&&back.degrees==hue,"hue bases / reference angle lost");
            // Moving the hue after the apply continues from the saved bases (the hue slider is live).
            int moved=PaletteHueShift.clampDegrees(hue+30);
            check(Arrays.equals(PaletteHueShift.rotate(back.bases,moved),PaletteHueShift.rotate(bases,moved)),"hue move after apply");

            // ---- A build without hue bases applies the exact visible swatches at 0 (unchanged behavior).
            NamedPaletteHue.State old=NamedPaletteHue.specialty(stored(entry,false));
            check(Arrays.equals(old.visible,visible)&&old.degrees==0,"older build no longer applies exact swatches");

            // ---- Reverse (audit 10): permute exact swatches and bases together; twice is identity.
            int count=Math.max(2,1+r.nextInt(slots));boolean keepLead=r.nextBoolean();
            int[] revVisible=PaletteOrientation.reverseActive(back.visible,count,true,keepLead);
            int[] revBases=PaletteOrientation.reverseActive(back.bases,count,true,keepLead);
            for(int i=0;i<slots;i++){
                int from=i<count&&!(keepLead&&i==0)?(keepLead?count-i:count-1-i):i;
                check(revVisible[i]==visible[from]&&revBases[i]==bases[from],"reverse moved a swatch away from its base");
            }
            check(Arrays.equals(PaletteOrientation.reverseActive(revVisible,count,true,keepLead),visible),"reverse twice not exact");
            if(edited<count&&!(keepLead&&edited==0)){
                // The pre-582 reverse re-derived swatches as rotate(bases, hue): the edited swatch drifted.
                int[] rederived=PaletteHueShift.rotate(revBases,hue);
                check(!Arrays.equals(rederived,revVisible),"test does not exercise the reverse fix");
                lossyChecked++;
            }

            // ---- Bases-and-angle editors (standard, tessellation, tonal): never change a visible RGB.
            SavedVinylPaletteLibrary.Entry asBases=NamedPaletteHue.forBaseAngleEditors(entry);
            int[] shown=PaletteHueShift.rotate(Arrays.copyOf(asBases.baseColors,8),asBases.hueDegrees);
            check(Arrays.equals(shown,Arrays.copyOf(visible,8)),"bases-and-angle editor changed a visible color");
            if(edited<8)check(asBases.hueDegrees==0,"inexact angle kept");
            // Without a hand edit in the eight physical slots the angle is exact and kept.
            int[] clean=random(r,slots),cleanVisible=PaletteHueShift.rotate(clean,hue);
            SavedVinylPaletteLibrary.Entry exact=NamedPaletteHue.entry("c"+trial,"C"+trial,NamedPaletteHue.capture(cleanVisible,clean,hue,true));
            SavedVinylPaletteLibrary.Entry exactBases=NamedPaletteHue.forBaseAngleEditors(exact);
            check(exactBases.hueDegrees==hue&&Arrays.equals(exactBases.baseColors,clean),"exact angle dropped for bases editors");
            check(Arrays.equals(PaletteHueShift.rotate(Arrays.copyOf(exactBases.baseColors,8),hue),Arrays.copyOf(cleanVisible,8)),"exact angle not exact");

            // ---- Entries saved by bases-and-angle editors keep their angle in specialty editors too.
            int[] stdBases=random(r,8);int stdHue=r.nextInt(361)-180;
            SavedVinylPaletteLibrary.Entry standard=new SavedVinylPaletteLibrary.Entry("s"+trial,"S"+trial,stdBases,stdHue);
            check(NamedPaletteHue.forBaseAngleEditors(standard)==standard,"standard entry changed");
            NamedPaletteHue.State cross=NamedPaletteHue.specialty(standard);
            check(Arrays.equals(cross.visible,PaletteHueShift.rotate(stdBases,stdHue))&&Arrays.equals(cross.bases,stdBases)&&cross.degrees==PaletteHueShift.clampDegrees(stdHue),
                "standard palette applied to a specialty style lost its hue");
        }
        check(lossyChecked>50,"reverse sensitivity exercised only "+lossyChecked+" times");
        System.out.println("PASS "+checks+" named palette hue assertions (exact swatches + hue bases + reference angle, 8/9 slots, legacy builds, reverse, cross-family)");
    }
}
