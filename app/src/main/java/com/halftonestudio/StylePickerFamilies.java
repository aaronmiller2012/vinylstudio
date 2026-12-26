package com.halftonestudio;

/** Presentation-only filters over stable thumbnail identities. The existing category,
 * saved style ID, favorites and recents are deliberately not migrated. */
final class StylePickerFamilies {
    static final String PRISMATIC="Prismatic", TEXTILE="Textile", CRAFT="Paper & craft", CAMO="Camouflage", MOSAIC="Mosaic",
        COMIC="Comic & paint", BOTANICAL="Botanical", RETRO="Retro & street", FOLK="Feather & folk",
        WILD="Wild & ocean", MODERN="Modern art", EARTH="Fire & stone";
    private StylePickerFamilies(){}
    static String family(String key){
        if(key==null)return "";
        if(key.startsWith("signature."))switch(key){
            case "signature.meadow":case "signature.blossom":case "signature.sunflower_spiral":case "signature.tree_rings":return BOTANICAL;
            case "signature.stripes":case "signature.echo":case "signature.sunburst":case "signature.drip":case "signature.stencil":
            case "signature.memphis_party":case "signature.pixel_arcade":return RETRO;
            case "signature.plumage":case "signature.peacock":case "signature.papel":
            case "signature.byzantine_mosaic":case "signature.talavera_tile":case "signature.mandala":case "signature.paisley":case "signature.mola":return FOLK;
            case "signature.dragon_scale":case "signature.leopard":case "signature.snakeskin":case "signature.sea_turtle":case "signature.tiger_stripe":case "signature.honeycomb":
            case "signature.macaw":case "signature.hummingbird":case "signature.jewel_beetle":case "signature.coral_reef":case "signature.ammonite":case "signature.water_ripples":return WILD;
            case "signature.art_deco_fans":case "signature.cubist_shards":case "signature.bauhaus_blocks":case "signature.op_art_bulge":case "signature.paper_cutouts":return MODERN;
            case "signature.wildfire":case "signature.agate_slice":case "signature.lava_flow":case "signature.gemstone":return EARTH;
            default:return COMIC;
        }
        if(key.startsWith("multilayer.prismatic_"))return PRISMATIC;
        if(key.startsWith("multilayer.confetti_")||key.equals("art.torn_collage")||
            key.equals("multilayer.quilling_ribbons")||key.equals("multilayer.marbled_ink")||key.equals("multilayer.quilled_marbling"))return CRAFT;
        if(key.equals("multilayer.camouflage")||key.startsWith("multilayer.camo_"))return CAMO;
        switch(key){
            case "multilayer.chainmail_linked":case "multilayer.fishnet":case "multilayer.crochet":case "art.woven_ribbon":return TEXTILE;
            case "multilayer.voronoi":case "multilayer.grid":case "multilayer.layered_cells":case "multilayer.offset_cells":
            case "multilayer.bottle_caps":case "multilayer.fish_scales":case "multilayer.low_poly":case "multilayer.stained_glass":
            case "multilayer.weighted_stipple":return MOSAIC;
            default:return key.startsWith("multilayer.overprint_")?MOSAIC:"";
        }
    }
    static boolean matches(String selected,String legacyCategory,String key){
        return "All".equals(selected)||selected.equals(legacyCategory)||selected.equals(family(key));
    }
    static String[] tabs(){return new String[]{"All","Favorites","Recent","Multilayer",WILD,COMIC,MODERN,RETRO,FOLK,EARTH,BOTANICAL,PRISMATIC,TEXTILE,CRAFT,CAMO,MOSAIC,
        "Tessellation","Geometric styles","Lines","Single Line","Art techniques"};}
}
