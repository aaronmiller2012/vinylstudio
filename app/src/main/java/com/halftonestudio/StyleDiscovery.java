package com.halftonestudio;

import java.util.*;

/** UI-only preferences; never used to select a saved project's renderer. */
final class StyleDiscovery {
    static final int LIMIT=128, RECENT_LIMIT=12;
    private StyleDiscovery() {}
    static List<String> decode(String raw,int limit) {
        LinkedHashSet<String> keys=new LinkedHashSet<>();
        if(raw!=null&&raw.length()<=16384) for(String key:raw.split("\\n")) {
            if(key.matches("[a-z0-9_.]{1,80}")) keys.add(key);
            if(keys.size()>=limit) break;
        }
        return new ArrayList<>(keys);
    }
    /** Build 584: picker identities of the retired Single Line styles (Hilbert, Gosper, Peano,
     * Wunderlich, Moore, Coil). Never offered again and never reused for another style. */
    static final Set<String> RETIRED_KEYS=Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
        "single.hilbert","single.gosper","single.peano","single.wunderlich","single.moore","single.coil")));
    /** Build 593: nine looks of build 592, likewise never offered again. */
    static final Set<String> RETIRED_LOOKS=Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
        "signature.tiger_stripe","signature.ammonite","signature.mola","signature.art_deco_fans","signature.cubist_shards",
        "signature.memphis_party","signature.paper_cutouts","signature.agate_slice","signature.gemstone")));
    /** 584: retired styles never reappear as favorites or recents, and never use up a slot. */
    static List<String> withoutRetired(List<String> keys,int limit){
        ArrayList<String> kept=new ArrayList<>();
        for(String key:keys){
            if(RETIRED_KEYS.contains(key)||RETIRED_LOOKS.contains(key))continue;
            kept.add(key);
            if(kept.size()>=limit)break;
        }
        return kept;
    }
    static void touch(List<String> keys,String key,int limit){
        keys.remove(key); keys.add(0,key);
        while(keys.size()>limit)keys.remove(keys.size()-1);
    }
    static String normalize(String s){return s.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+"," ").trim();}
    static boolean matches(String text,String query){
        String hay=normalize(text), q=normalize(query);
        for(String word:q.split(" "))if(!hay.contains(word))return false;
        return true;
    }
    static String aliases(String key){
        switch(key){
            case "shape.round":return "circle circles dots halftone";
            case "shape.hexagon":return "hex honeycomb bee cells";
            case "shape.diamond":return "rhombus lozenge";
            case "shape.ellipse":return "oval";
            case "line.straight":case "line.variable_width":return "stripes ribbons halftone";
            case "line.wavy":return "waves curves undulating";
            case "multilayer.tonal":return "portrait silhouette stacked stencil";
            case "multilayer.fish_scales":return "scallop fish scale";
            case "multilayer.stained_glass":return "lead window mosaic";
            case "single.spiral":return "photo spiral swirl";
            case "multilayer.weighted_stipple":return "dots stippling portrait";
            case "art.torn_collage":return "paper collage portrait organic";
            case "art.banknote":return "money engraving currency hatching";
            default:return "";
        }
    }
}
