package com.halftonestudio;
import java.lang.reflect.*;
import java.util.*;

/** Ensure all suite configuration fields affect an exact geometry cache key, unless the
 * style is intentionally uncacheable. Verify the UI-only group filters preserve identities. */
public final class M6StyleContractTest {
    static void check(boolean b,String msg){if(!b)throw new AssertionError(msg);}
    static Object different(Field f,Object v)throws Exception{
        Class<?> t=f.getType();
        if(t==int.class)return ((Integer)v)+1;
        if(t==float.class)return Float.isNaN((Float)v)?.25f:((Float)v)+.123f; // NaN = automatic (clear area)
        if(t==double.class)return Double.isNaN((Double)v)?.25:((Double)v)+.123; // NaN = automatic (maze endpoints)
        if(t==boolean.class)return !(Boolean)v;
        if(t==String.class)return v+" different";
        if(t==int[].class)return new int[]{1,2,3};
        if(t==boolean[].class)return new boolean[]{true,false};
        if(t==PopPosterEngine.Options.class)return new PopPosterEngine.Options();
        throw new AssertionError("Unknown config field type: "+f);
    }
    static void cacheKey()throws Exception{
        VinylStyleSuite.Config baseline=new VinylStyleSuite.Config();
        check(NewStyleGeometryMemo.same(baseline,baseline.copy()),"copy cache miss");
        int n=0;
        for(Field f:VinylStyleSuite.Config.class.getFields()){
            if(Modifier.isStatic(f.getModifiers()))continue;
            VinylStyleSuite.Config copy=baseline.copy();
            f.set(copy,different(f,f.get(copy)));
            check(!NewStyleGeometryMemo.same(baseline,copy),"Config field missing from exact key: "+f.getName());n++;
        }
        check(n>=20,"configuration field coverage unexpectedly small");
        VinylStyleSuite.Config c=baseline.copy();c.palette=new int[]{1,2};c.allowed=new boolean[]{true,false};
        VinylStyleSuite.Config d=c.copy();check(NewStyleGeometryMemo.same(c,d),"equal cloned arrays miss cache");
        d.palette[1]=3;check(!NewStyleGeometryMemo.same(c,d),"palette content ignored");d=c.copy();d.allowed[1]=true;check(!NewStyleGeometryMemo.same(c,d),"mask content ignored");
        System.out.println("PASS exact geometry cache key covers "+n+" public Config fields");
    }
    /** The A/B switch changes geometry identity in both directions, even when
     * all other settings and the input pixels are identical. */
    static void adaptiveCacheIsolation(){
        VinylStyleSuite.Config legacy=new VinylStyleSuite.Config();
        legacy.style=VinylStyleSuite.PRISMATIC_DIAGONAL;
        check(!legacy.prismaticAdaptivePhotoDetail,"Experimental rendering enabled by default");
        VinylStyleSuite.Config adaptive=legacy.copy();
        adaptive.prismaticAdaptivePhotoDetail=true;
        check(adaptive.copy().prismaticAdaptivePhotoDetail,"Enabled experiment lost in config copy");
        check(!NewStyleGeometryMemo.same(legacy,adaptive)&&!NewStyleGeometryMemo.same(adaptive,legacy),
            "Adaptive and legacy geometry keys must differ symmetrically");
        NewStyleGeometryMemo memo=new NewStyleGeometryMemo();
        int[] pixels={0xffb08064};
        int[] renders={0};
        java.util.function.Supplier<StyleKit.Result> render=()->{
            StyleKit.Result result=new StyleKit.Result(10,10);
            result.summary="render "+(++renders[0]);
            return result;
        };
        check("render 1".equals(memo.generate(pixels,1,1,legacy,render).summary),"Initial legacy render");
        check("render 1".equals(memo.generate(pixels,1,1,legacy.copy(),render).summary),"Legacy cache hit");
        check("render 2".equals(memo.generate(pixels,1,1,adaptive,render).summary),"Adaptive must miss legacy cache");
        check("render 2".equals(memo.generate(pixels,1,1,adaptive.copy(),render).summary),"Adaptive cache hit");
        check("render 3".equals(memo.generate(pixels,1,1,legacy,render).summary),"Returning to legacy must miss adaptive cache");
        check(renders[0]==3&&memo.hits.get()==2&&memo.misses.get()==3,"Cache hit/miss accounting");
        System.out.println("PASS adaptive/legacy prismatic cache isolation");
    }
    static void families(){
        Set<String> tabs=new HashSet<>(Arrays.asList(StylePickerFamilies.tabs()));
        check(tabs.size()==StylePickerFamilies.tabs().length,"duplicate tab");
        Map<String,Integer> counts=new HashMap<>();
        for(String key:StudioThumbnailRegistry.allKeys()){
            String family=StylePickerFamilies.family(key);
            if(!family.isEmpty()){check(tabs.contains(family),"inaccessible family "+family);counts.merge(family,1,Integer::sum);}
            check(StylePickerFamilies.matches("All","Art techniques",key),"All excluded "+key);
        }
        check(counts.get(StylePickerFamilies.PRISMATIC)==6,"Prismatic group incomplete");
        check(counts.get(StylePickerFamilies.TEXTILE)==92,"Textile group incomplete");
        check(counts.get(StylePickerFamilies.CAMO)==4,"Camo group incomplete");
        check(counts.get(StylePickerFamilies.CRAFT)==16,"Craft group incomplete");
        String key=StudioThumbnailRegistry.newStyle(VinylStyleSuite.PRISMATIC_DIAGONAL);
        check(StylePickerFamilies.matches("Multilayer","Multilayer",key),"legacy category lost");
        check(!StylePickerFamilies.matches(StylePickerFamilies.CAMO,"Multilayer",key),"unrelated filter leak");
        check(StyleDiscovery.decode(key+"\nart.woven_ribbon",StyleDiscovery.LIMIT).equals(Arrays.asList(key,"art.woven_ribbon")),"favorite identity migration");
    }
    public static void main(String[] args)throws Exception{cacheKey();adaptiveCacheIsolation();families();System.out.println("PASS stable style family filters and favorite identities");}
}
