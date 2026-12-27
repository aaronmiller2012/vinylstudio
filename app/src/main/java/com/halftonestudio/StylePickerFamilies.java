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
            case "signature.pixel_arcade":return RETRO;
            case "signature.plumage":case "signature.peacock":case "signature.papel":
            case "signature.byzantine_mosaic":case "signature.talavera_tile":case "signature.lotus_mandala":case "signature.star_lattice":case "signature.temple_mandala":case "signature.whirl_mandala":case "signature.dream_web":
            case "signature.mandala":case "signature.paisley":return FOLK;
            case "signature.dragon_scale":case "signature.leopard":case "signature.snakeskin":case "signature.sea_turtle":case "signature.honeycomb":
            case "signature.macaw":case "signature.hummingbird":case "signature.jewel_beetle":case "signature.coral_reef":case "signature.water_ripples":return WILD;
            case "signature.twisted_cord":case "signature.moire_rings":case "signature.whirling_squares":case "signature.impossible_triangles":case "signature.billowing_folds":case "signature.circle_overlap":case "signature.half_circles":case "signature.diagonal_beams":case "signature.textile_blocks":case "signature.bauhaus_poster":
            case "signature.bauhaus_blocks":case "signature.op_art_bulge":return MODERN;
            case "signature.kente":case "signature.kente_diamonds":case "signature.kente_zigzag":case "signature.ikat":case "signature.ikat_bands":case "signature.patola":
            case "signature.andean_steps":case "signature.andean_stripes":case "signature.andean_waves":case "signature.suzani_rounds":case "signature.suzani_vines":case "signature.suzani_moons":
            case "signature.persian_carpet":case "signature.turkish_kilim":case "signature.garden_carpet":case "signature.batik_clouds":case "signature.batik_crackle":case "signature.batik_dots":
            case "signature.kuba_cloth":case "signature.kuba_maze":case "signature.kuba_patches":case "signature.phulkari":case "signature.phulkari_stars":case "signature.phulkari_waves":
            case "signature.tartan":case "signature.bias_plaid":case "signature.argyle":case "signature.eye_dazzler":case "signature.star_quilt":case "signature.patchwork_bands":return TEXTILE;
            case "signature.zellige":case "signature.star_cross_tile":case "signature.iznik_tile":case "signature.stone_inlay":case "signature.pebble_mosaic":case "signature.broken_tile":case "signature.micro_mosaic":return MOSAIC;
            case "signature.sashiko":case "signature.seigaiha":case "signature.kumiko":case "signature.log_cabin":case "signature.wedding_ring":case "signature.flying_geese":case "signature.coiled_basket":case "signature.twill_basket":case "signature.beadwork":return TEXTILE;
            case "signature.herringbone":case "signature.cube_parquet":return MODERN;
            case "signature.dot_rings":case "signature.dot_rivers":case "signature.dot_hills":case "signature.celtic_plait":case "signature.celtic_rings":case "signature.celtic_waves":return FOLK;
            case "signature.melting_poster":case "signature.liquid_swirl":case "signature.acid_bloom":return RETRO;
            case "signature.abalone":case "signature.mermaid_scales":case "signature.dragonfly_wing":return WILD;
            case "signature.flame_stitch":case "signature.florentine_waves":case "signature.needlepoint_diamonds":case "signature.storm_stripes":case "signature.spider_web_dye":case "signature.mud_cloth":case "signature.adire_indigo":case "signature.sadu_bands":case "signature.hmong_squares":case "signature.nordic_knit":return TEXTILE;
            case "signature.cloisonne":case "signature.millefiori":case "signature.penrose":return MOSAIC;
            case "signature.glass_ribbons":case "signature.whiplash_curves":case "signature.iron_scrolls":case "signature.nouveau_arches":case "signature.secession_squares":case "signature.gold_spirals":case "signature.vienna_checks":case "signature.shrinking_circles":case "signature.curved_space":return MODERN;
            case "signature.miura_fold":case "signature.origami_stars":case "signature.knife_pleats":return CRAFT;
            case "signature.spiral_tie_dye":return RETRO;
            case "signature.ndebele_walls":return FOLK;
            case "signature.living_stripes":return WILD;
            case "signature.frost_crystals":case "signature.cracked_earth":return EARTH;
            case "signature.wildfire":case "signature.lava_flow":return EARTH;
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
