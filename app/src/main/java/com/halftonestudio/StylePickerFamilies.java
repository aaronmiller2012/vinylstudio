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
            case "signature.kente_checks":case "signature.kente_ladders":case "signature.kente_hourglass":case "signature.drunkards_path":case "signature.pinwheel":case "signature.bear_paw":case "signature.bargello_ribbons":case "signature.bargello_medallion":case "signature.bargello_steps":case "signature.serape_stripes":case "signature.baltic_stars":case "signature.finnish_bands":case "signature.asanoha":case "signature.shippo_circles":case "signature.arrow_feather":return TEXTILE;
            case "signature.twist_fold":case "signature.accordion_fold":case "signature.box_pleats":return CRAFT;
            case "signature.azulejo":case "signature.victorian_floor":case "signature.moorish_star":case "signature.enamel_scrolls":return MOSAIC;
            case "signature.key_pattern":case "signature.triple_spiral":case "signature.celtic_lattice":return FOLK;
            case "signature.fused_glass":case "signature.murano_twist":return MODERN;
            case "signature.lava_lamp":case "signature.wavy_checker":case "signature.echo_bloom":return RETRO;
            case "signature.ruyi_clouds":case "signature.silk_medallion":case "signature.silk_waves":case "signature.jogakbo":case "signature.saekdong":case "signature.vyshyvanka":case "signature.tatreez_cypress":case "signature.tatreez_stars":case "signature.tatreez_tents":case "signature.leheriya":case "signature.ajrakh":case "signature.mirror_work":case "signature.huipil_bands":case "signature.huipil_diamonds":case "signature.corte_stripes":case "signature.binakul":case "signature.yakan_diamonds":case "signature.banig_mat":case "signature.maasai_collar":case "signature.zulu_triangles":case "signature.shweshwe":return TEXTILE;
            case "signature.dancheong":case "signature.pysanka_stars":case "signature.pysanka_bands":return FOLK;
            case "signature.lotus_border":case "signature.faience_collar":case "signature.nile_borders":case "signature.greek_meander":case "signature.wave_scroll":case "signature.greek_palmette":return MOSAIC;
            case "signature.rangoli_petals":case "signature.rangoli_stars":case "signature.kolam_loops":case "signature.pinata_fringe":return FOLK;
            case "signature.lollipop_swirl":case "signature.ribbon_candy":case "signature.candy_sticks":case "signature.big_top":case "signature.firework_bursts":case "signature.paint_pour":case "signature.spin_art":case "signature.disco_floor":case "signature.disco_ball":case "signature.roller_rink":return RETRO;
            case "signature.harlequin":case "signature.kaleidoscope_glass":case "signature.kaleidoscope_stars":case "signature.kaleidoscope_bloom":case "signature.squeegee_pull":case "signature.stacked_arches":case "signature.rainbow_tracks":case "signature.tangram":return MODERN;
            case "signature.aurora_curtains":case "signature.sunset_dunes":return EARTH;
            case "signature.fan_palm":case "signature.croton_leaves":case "signature.banana_leaf":return WILD;
            case "signature.bracelet_chevrons":case "signature.bracelet_diamonds":case "signature.bracelet_waves":return TEXTILE;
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
