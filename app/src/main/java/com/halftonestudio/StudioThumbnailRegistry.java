package com.halftonestudio;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/** Stable UI-only artwork identity. Never use these keys as persisted style IDs. */
public final class StudioThumbnailRegistry {
    private StudioThumbnailRegistry() { }

    public static final String[] MULTILAYER = {
        "multilayer.tonal", "multilayer.voronoi", "multilayer.grid",
        "multilayer.layered_cells", "multilayer.offset_cells", "multilayer.bottle_caps",
        "multilayer.fish_scales", "multilayer.weighted_stipple", "multilayer.low_poly",
        "multilayer.stained_glass", "multilayer.topographic", "multilayer.tessellation",
        "multilayer.prismatic_diagonal", "multilayer.confetti_mixed",
        "multilayer.chainmail_linked", "multilayer.confetti_round",
        "multilayer.confetti_square", "multilayer.confetti_paper",
        "multilayer.confetti_streamer", "multilayer.confetti_fallen",
        "multilayer.camouflage", "multilayer.fishnet",
        "multilayer.crochet",
        "multilayer.camo_desert", "multilayer.camo_urban", "multilayer.camo_digital",
        "multilayer.quilling_ribbons", "multilayer.marbled_ink", "multilayer.quilled_marbling",
        "multilayer.pop_panels", "multilayer.poster_stencil",
        "multilayer.overprint_orbits", "multilayer.overprint_lozenge",
        "multilayer.overprint_diamonds", "multilayer.overprint_mixed",
        "multilayer.prismatic_contour_flow", "multilayer.prismatic_twill",
        "multilayer.prismatic_silk", "multilayer.prismatic_braided_flow",
        "multilayer.prismatic_chevron"
    };
    public static final String[] SHAPES = {
        "shape.round", "shape.square", "shape.ellipse", "shape.diamond", "shape.hexagon",
        "shape.star", "shape.cross", "shape.triangle", "shape.octagon",
        "shape.rounded_square", "shape.teardrop", "shape.heart", "shape.capsule",
        "shape.dash", "shape.ascii"
    };
    public static final String[] LINES = {
        "line.variable_width", "line.straight", "line.contour", "line.wavy",
        "line.engraving_hatches", "line.crosshatch", "line.zigzag", "line.broken",
        "line.spider_web"
    };
    public static final String[] SINGLE = {
        "single.spiral"
    };
    /** Build 584: identities of the retired Single Line styles. They are never offered again;
     * stored favorites/recents naming them are ignored. Never reuse these keys. */
    public static final Set<String> RETIRED_SINGLE = StyleDiscovery.RETIRED_KEYS;
    public static final String[] ART = {
        "art.tsp", "art.linocut", "art.truchet", "art.banknote",
        "art.marquetry", "art.fingerprint", "art.reduction_woodcut",
        "art.woven_ribbon", "art.woodgrain", "art.torn_collage"
    };
    public static final String[] MAZE={"maze.portrait","maze.organic","maze.hidden","maze.geometric","maze.contour","maze.voronoi","maze.vortex","maze.multilayer"};
    /** 590 and 591 looks, in VinylStyleSuite.SIGNATURE_STYLES order. */
    public static final String[] SIGNATURE={"signature.comic_ink","signature.pop_art","signature.brush","signature.knife","signature.swirl","signature.meadow","signature.blossom",
        "signature.wash","signature.splash","signature.plumage","signature.peacock","signature.stripes","signature.echo","signature.sunburst","signature.drip","signature.stencil","signature.papel",
        "signature.dragon_scale","signature.leopard","signature.snakeskin","signature.sea_turtle","signature.honeycomb","signature.macaw","signature.hummingbird","signature.jewel_beetle","signature.coral_reef","signature.water_ripples","signature.sunflower_spiral","signature.tree_rings","signature.byzantine_mosaic","signature.talavera_tile","signature.mandala","signature.paisley","signature.bauhaus_blocks","signature.op_art_bulge","signature.wildfire","signature.lava_flow","signature.pixel_arcade",
        "signature.twisted_cord","signature.moire_rings","signature.whirling_squares","signature.impossible_triangles","signature.billowing_folds","signature.lotus_mandala","signature.star_lattice","signature.temple_mandala","signature.whirl_mandala","signature.dream_web","signature.circle_overlap","signature.half_circles","signature.diagonal_beams","signature.textile_blocks","signature.bauhaus_poster",
        "signature.kente","signature.kente_diamonds","signature.kente_zigzag","signature.ikat","signature.ikat_bands","signature.patola","signature.andean_steps","signature.andean_stripes","signature.andean_waves","signature.suzani_rounds","signature.suzani_vines","signature.suzani_moons","signature.persian_carpet","signature.turkish_kilim","signature.garden_carpet","signature.batik_clouds","signature.batik_crackle","signature.batik_dots","signature.kuba_cloth","signature.kuba_maze","signature.kuba_patches","signature.phulkari","signature.phulkari_stars","signature.phulkari_waves","signature.tartan","signature.bias_plaid","signature.argyle","signature.eye_dazzler","signature.star_quilt","signature.patchwork_bands",
        "signature.zellige","signature.star_cross_tile","signature.iznik_tile","signature.sashiko","signature.seigaiha","signature.kumiko","signature.log_cabin","signature.wedding_ring","signature.flying_geese","signature.herringbone","signature.cube_parquet","signature.stone_inlay","signature.coiled_basket","signature.twill_basket","signature.beadwork","signature.pebble_mosaic","signature.broken_tile","signature.micro_mosaic","signature.dot_rings","signature.dot_rivers","signature.dot_hills","signature.melting_poster","signature.liquid_swirl","signature.acid_bloom","signature.celtic_plait","signature.celtic_rings","signature.celtic_waves","signature.abalone","signature.mermaid_scales","signature.dragonfly_wing",
        "signature.flame_stitch","signature.florentine_waves","signature.needlepoint_diamonds","signature.cloisonne","signature.millefiori","signature.glass_ribbons","signature.whiplash_curves","signature.iron_scrolls","signature.nouveau_arches","signature.secession_squares","signature.gold_spirals","signature.vienna_checks","signature.penrose","signature.shrinking_circles","signature.curved_space","signature.miura_fold","signature.origami_stars","signature.knife_pleats","signature.storm_stripes","signature.spider_web_dye","signature.spiral_tie_dye","signature.ndebele_walls","signature.mud_cloth","signature.adire_indigo","signature.sadu_bands","signature.hmong_squares","signature.nordic_knit","signature.living_stripes","signature.frost_crystals","signature.cracked_earth",
        "signature.kente_checks","signature.kente_ladders","signature.kente_hourglass","signature.drunkards_path","signature.pinwheel","signature.bear_paw","signature.bargello_ribbons","signature.bargello_medallion","signature.bargello_steps","signature.serape_stripes","signature.baltic_stars","signature.finnish_bands","signature.twist_fold","signature.accordion_fold","signature.box_pleats","signature.asanoha","signature.shippo_circles","signature.arrow_feather","signature.azulejo","signature.victorian_floor","signature.moorish_star","signature.key_pattern","signature.triple_spiral","signature.celtic_lattice","signature.fused_glass","signature.murano_twist","signature.enamel_scrolls","signature.lava_lamp","signature.wavy_checker","signature.echo_bloom",
        "signature.ruyi_clouds","signature.silk_medallion","signature.silk_waves","signature.jogakbo","signature.dancheong","signature.saekdong","signature.lotus_border","signature.faience_collar","signature.nile_borders","signature.greek_meander","signature.wave_scroll","signature.greek_palmette","signature.pysanka_stars","signature.vyshyvanka","signature.pysanka_bands","signature.tatreez_cypress","signature.tatreez_stars","signature.tatreez_tents","signature.leheriya","signature.ajrakh","signature.mirror_work","signature.huipil_bands","signature.huipil_diamonds","signature.corte_stripes","signature.binakul","signature.yakan_diamonds","signature.banig_mat","signature.maasai_collar","signature.zulu_triangles","signature.shweshwe",
        "signature.rangoli_petals","signature.rangoli_stars","signature.kolam_loops","signature.lollipop_swirl","signature.ribbon_candy","signature.candy_sticks","signature.harlequin","signature.big_top","signature.pinata_fringe","signature.firework_bursts","signature.aurora_curtains","signature.sunset_dunes","signature.fan_palm","signature.croton_leaves","signature.banana_leaf","signature.bracelet_chevrons","signature.bracelet_diamonds","signature.bracelet_waves","signature.kaleidoscope_glass","signature.kaleidoscope_stars","signature.kaleidoscope_bloom","signature.paint_pour","signature.spin_art","signature.squeegee_pull","signature.disco_floor","signature.disco_ball","signature.roller_rink","signature.stacked_arches","signature.rainbow_tracks","signature.tangram"};
    public static final int TOP_LEVEL_COUNT = 316, TESSELLATION_COUNT = 22;
    private static final Set<String> KEYS;
    static {
        HashSet<String> keys = new HashSet<>();
        for (String[] family : new String[][]{MULTILAYER, SHAPES, LINES, SINGLE, ART, MAZE, SIGNATURE}) {
            for (String key : family) {
                if (RETIRED_SINGLE.contains(key)) throw new IllegalStateException("Retired thumbnail key: " + key);
                if (!keys.add(key)) throw new IllegalStateException("Duplicate thumbnail key: " + key);
            }
        }
        for (int i=0; i<TessellationMotifEngine.PATTERN_SLOT_COUNT; ++i) {
            if (!TessellationMotifEngine.selectablePattern(i))continue;
            if (!keys.add(tessellationKey(i))) throw new IllegalStateException("Duplicate tessellation key");
        }
        if (keys.size()!=TOP_LEVEL_COUNT+TESSELLATION_COUNT)
            throw new IllegalStateException("Incomplete thumbnail registry: " + keys.size());
        KEYS=Collections.unmodifiableSet(keys);
    }
    public static Set<String> allKeys() { return KEYS; }
    public static boolean isKnown(String key) { return KEYS.contains(key); }
    public static String tessellationKey(int variant) {
        if (!TessellationMotifEngine.selectablePattern(variant)) throw new IllegalArgumentException("Unknown tessellation " + variant);
        return "tess.variant."+(variant<10?"0":"")+variant;
    }
    public static int tessellationVariant(String key) {
        if (key==null || !key.matches("tess\\.variant\\.[0-9]{2}")) return -1;
        int id=Integer.parseInt(key.substring(13));
        return TessellationMotifEngine.selectablePattern(id) ? id : -1;
    }
    public static String specialty(int id) {
        switch (id) {
            case 6:return MULTILAYER[0]; case 8:return MULTILAYER[1];
            case 9:return MULTILAYER[2]; case 10:return MULTILAYER[3];
            case 19:return MULTILAYER[4]; case 20:return MULTILAYER[5];
            case 21:return MULTILAYER[6]; case 18:return MULTILAYER[7];
            case 22:return MULTILAYER[31]; case 23:return MULTILAYER[32];
            case 24:return MULTILAYER[33]; case 25:return MULTILAYER[34];
            default:throw new IllegalArgumentException("Unknown multilayer specialty "+id);
        }
    }
    public static String newStyle(int id) {
        for(int i=0;i<SIGNATURE.length;i++)if(VinylStyleSuite.SIGNATURE_STYLES[i]==id)return SIGNATURE[i];
        if(VinylStyleSuite.isMaze(id))return MAZE[id-VinylStyleSuite.PORTRAIT_MAZE];
        switch (id) {
            case VinylStyleSuite.LOW_POLY:return MULTILAYER[8];
            case VinylStyleSuite.GLASS:return MULTILAYER[9];
            case VinylStyleSuite.TOPOGRAPHIC:return MULTILAYER[10];
            case VinylStyleSuite.TESSELLATION_MOTIF:return MULTILAYER[11];
            case VinylStyleSuite.TSP:return ART[0];
            case VinylStyleSuite.LINOCUT:return ART[1];
            case VinylStyleSuite.TRUCHET:return ART[2];
            case VinylStyleSuite.BANKNOTE:return ART[3];
            case VinylStyleSuite.MARQUETRY:return ART[4];
            case VinylStyleSuite.FINGERPRINT:return ART[5];
            case VinylStyleSuite.REDUCTION_WOODCUT:return ART[6];
            case VinylStyleSuite.WOVEN_RIBBON:return ART[7];
            case VinylStyleSuite.WOODGRAIN:return ART[8];
            case VinylStyleSuite.TORN_COLLAGE:return ART[9];
            case VinylStyleSuite.PRISMATIC_DIAGONAL:return MULTILAYER[12];
            case VinylStyleSuite.PRISMATIC_CONTOUR_FLOW:return MULTILAYER[35];
            case VinylStyleSuite.PRISMATIC_TWILL:return MULTILAYER[36];
            case VinylStyleSuite.PRISMATIC_SILK:return MULTILAYER[37];
            case VinylStyleSuite.PRISMATIC_BRAIDED_FLOW:return MULTILAYER[38];
            case VinylStyleSuite.PRISMATIC_CHEVRON:return MULTILAYER[39];
            case VinylStyleSuite.CONFETTI:return MULTILAYER[13];
            case VinylStyleSuite.CHAINMAIL:return MULTILAYER[14];
            case VinylStyleSuite.CONFETTI_ROUND:return MULTILAYER[15];
            case VinylStyleSuite.CONFETTI_SQUARE:return MULTILAYER[16];
            case VinylStyleSuite.CONFETTI_PAPER:return MULTILAYER[17];
            case VinylStyleSuite.CONFETTI_STREAMER:return MULTILAYER[18];
            case VinylStyleSuite.CONFETTI_FALLEN:return MULTILAYER[19];
            case VinylStyleSuite.CAMOUFLAGE:return MULTILAYER[20];
            case VinylStyleSuite.FISHNET:return MULTILAYER[21];
            case VinylStyleSuite.CROCHET:return MULTILAYER[22];
            case VinylStyleSuite.CAMO_DESERT:return MULTILAYER[23];
            case VinylStyleSuite.CAMO_URBAN:return MULTILAYER[24];
            case VinylStyleSuite.CAMO_DIGITAL:return MULTILAYER[25];
            case VinylStyleSuite.QUILLING_RIBBONS:return MULTILAYER[26];
            case VinylStyleSuite.MARBLED_INK:return MULTILAYER[27];
            case VinylStyleSuite.QUILLED_MARBLING:return MULTILAYER[28];
            case VinylStyleSuite.POP_PANELS:return MULTILAYER[29];
            case VinylStyleSuite.POSTER_STENCIL:return MULTILAYER[30];
            case VinylStyleSuite.SPIDER_WEB:return LINES[8];
            default:throw new IllegalArgumentException("Unknown new style "+id);
        }
    }
    public static String shape(int id) {
        switch (id) {
            case VinylEngine.ROUND:return SHAPES[0]; case VinylEngine.SQUARE:return SHAPES[1];
            case VinylEngine.ELLIPSE:return SHAPES[2];case VinylEngine.DIAMOND:return SHAPES[3];
            case VinylEngine.HEX:return SHAPES[4];case VinylEngine.STAR:return SHAPES[5];
            case VinylEngine.CROSS:return SHAPES[6];case VinylEngine.TRIANGLE:return SHAPES[7];
            case VinylEngine.OCTAGON:return SHAPES[8];case VinylEngine.ROUNDED_SQUARE:return SHAPES[9];
            case VinylEngine.TEARDROP:return SHAPES[10];case VinylEngine.HEART:return SHAPES[11];
            case VinylEngine.CAPSULE:return SHAPES[12];case VinylEngine.DASH:return SHAPES[13];
            case VinylEngine.ASCII:return SHAPES[14];
            default:throw new IllegalArgumentException("Unknown shape style "+id);
        }
    }
    public static String line(int id) {
        switch (id) {
            case VinylEngine.LINE:return LINES[0]; case VinylEngine.STRAIGHT:return LINES[1];
            case VinylEngine.CONTOUR:return LINES[2];case VinylEngine.WAVE:return LINES[3];
            case VinylEngine.HATCH:return LINES[4];case VinylEngine.CROSSHATCH:return LINES[5];
            case VinylEngine.ZIGZAG:return LINES[6];case VinylEngine.BROKEN:return LINES[7];
            default:throw new IllegalArgumentException("Unknown line style "+id);
        }
    }
    public static String single(ContinuousLineModes.LineStyle style) {
        switch (style) {
            case SPIRAL:return SINGLE[0];
            default:throw new IllegalArgumentException("Unknown single-line style "+style);
        }
    }
}
