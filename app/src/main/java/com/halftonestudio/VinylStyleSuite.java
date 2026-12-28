package com.halftonestudio;

import java.util.*;

/** Integration boundary for supported external generators. No Android APIs.
 * Guarantees <= 8 legacy layers or <= 9 for five new craft styles, with conservative silhouette containment
 * for the two planar mosaic styles. Legacy projects and engines are untouched.
 */
public final class VinylStyleSuite {
    private VinylStyleSuite() {}
    /** 588: physical cap on Stained Glass panes (the 587 maximum at Pane detail 100). */
    static final int GLASS_PANE_CAP=1160;
    static final float GLASS_BASE_SPACING_MM=2.4f;
    public static final int LOW_POLY=0, GLASS=1, TSP=2, LINOCUT=3,
        TRUCHET=4, TEXT=5, TOPOGRAPHIC=6, RIDGE=7, BANKNOTE=9, TESSELLATION_MOTIF=10,
        MARQUETRY=11, FINGERPRINT=12, CONNECTED_LACE=13, REDUCTION_WOODCUT=14,
        WOVEN_RIBBON=15, SCRATCHBOARD=16, DELAUNAY_WIREFRAME=17, CONTINUOUS_SCRIBBLE=18,
        STRING_ART=19, KINTSUGI=20, WOODGRAIN=21, CIRCUIT_TRACE=22, CELTIC_BRAID=23,
        TORN_COLLAGE=24, ARCHITECTURAL=25, PRISMATIC_DIAGONAL=26,
        CONFETTI=27, CHAINMAIL=28, SPIDER_WEB=29,
        CONFETTI_ROUND=30, CONFETTI_SQUARE=31, CONFETTI_PAPER=32,
        CONFETTI_STREAMER=33, CONFETTI_FALLEN=34,
        CAMOUFLAGE=35, LEAF_VEIN=36, FISHNET=37, LACE=38, CROCHET=39,
        CAMO_DESERT=40, CAMO_URBAN=41, CAMO_DIGITAL=42,
        QUILLING_RIBBONS=43, MARBLED_INK=44, QUILLED_MARBLING=45,
        POP_PANELS=46, POSTER_STENCIL=47,
        // Appended Prismatic ribbon family. Never reorder or reuse these IDs.
        PRISMATIC_CONTOUR_FLOW=48, PRISMATIC_TWILL=49, PRISMATIC_SILK=50,
        PRISMATIC_BRAIDED_FLOW=51, PRISMATIC_CHEVRON=52,
        PORTRAIT_MAZE=53, ORGANIC_MAZE=54, HIDDEN_MAZE=55, GEOMETRIC_MAZE=56,
        CONTOUR_MAZE=57, VORONOI_MAZE=58, VORTEX_MAZE=59, MULTILAYER_MAZE=60,
        // 590: appended Comic, Painted Strokes and Botanical looks. Never reorder.
        // 63, 64, 68-71, 73 and 75 were development-only looks: their IDs stay reserved.
        COMIC_INK=61, COMIC_POP_ART=62, PAINT_BRUSH=65, PAINT_KNIFE=66, PAINT_SWIRL=67,
        BOTANICAL_MEADOW=72, BOTANICAL_BLOSSOM=74,
        // 591: appended Watercolor, Feather, Retro, Graffiti and Folk Art looks (SignatureLooks).
        WASH_BLOOM=76, RAINBOW_SPLASH=77, PLUMAGE=78, PEACOCK=79, SUNSHINE_STRIPES=80, GROOVY_ECHO=81,
        SUPERGRAPHIC_SUNBURST=82, DRIP_PIECE=83, STENCIL_SPRAY=84, PAPEL_PICADO=85,
        // 592: appended looks (WildLooks, WaterLooks, PlantLooks, CraftLooks, ArtLooks, ElementLooks). Nine were retired in 593.
        DRAGON_SCALE=86, LEOPARD=87, SNAKESKIN=88, SEA_TURTLE=89, HONEYCOMB=91, MACAW=92, HUMMINGBIRD=93, JEWEL_BEETLE=94, CORAL_REEF=95, WATER_RIPPLES=97, SUNFLOWER_SPIRAL=98, TREE_RINGS=99, BYZANTINE_MOSAIC=100, TALAVERA_TILE=101, MANDALA=102, PAISLEY=103, BAUHAUS_BLOCKS=107, OP_ART_BULGE=108, WILDFIRE=111, LAVA_FLOW=113, PIXEL_ARCADE=115,
        // 594: optical illusions, mandalas and Bauhaus (OpticalLooks, MandalaLooks, BauhausLooks).
        TWISTED_CORD=116, MOIRE_RINGS=117, WHIRLING_SQUARES=118, IMPOSSIBLE_TRIANGLES=119, BILLOWING_FOLDS=120, LOTUS_MANDALA=121, STAR_LATTICE=122, TEMPLE_MANDALA=123, WHIRL_MANDALA=124, DREAM_WEB=125, CIRCLE_OVERLAP=126, HALF_CIRCLES=127, DIAGONAL_BEAMS=128, TEXTILE_BLOCKS=129, BAUHAUS_POSTER=130,
        // 594: textile traditions (TextileLooks, ClothLooks).
        KENTE=131, KENTE_DIAMONDS=132, KENTE_ZIGZAG=133, IKAT=134, IKAT_BANDS=135, PATOLA=136, ANDEAN_STEPS=137, ANDEAN_STRIPES=138, ANDEAN_WAVES=139, SUZANI_ROUNDS=140, SUZANI_VINES=141, SUZANI_MOONS=142, PERSIAN_CARPET=143, TURKISH_KILIM=144, GARDEN_CARPET=145, BATIK_CLOUDS=146, BATIK_CRACKLE=147, BATIK_DOTS=148, KUBA_CLOTH=149, KUBA_MAZE=150, KUBA_PATCHES=151, PHULKARI=152, PHULKARI_STARS=153, PHULKARI_WAVES=154, TARTAN=155, BIAS_PLAID=156, ARGYLE=157, EYE_DAZZLER=158, STAR_QUILT=159, PATCHWORK_BANDS=160,
        // 595: craft and flowing patterns (CraftPatternLooks, FlowPatternLooks).
        ZELLIGE=161, STAR_CROSS_TILE=162, IZNIK_TILE=163, SASHIKO=164, SEIGAIHA=165, KUMIKO=166, LOG_CABIN=167, WEDDING_RING=168, FLYING_GEESE=169, HERRINGBONE=170, CUBE_PARQUET=171, STONE_INLAY=172, COILED_BASKET=173, TWILL_BASKET=174, BEADWORK=175, PEBBLE_MOSAIC=176, BROKEN_TILE=177, MICRO_MOSAIC=178, DOT_RINGS=179, DOT_RIVERS=180, DOT_HILLS=181, MELTING_POSTER=182, LIQUID_SWIRL=183, ACID_BLOOM=184, CELTIC_PLAIT=185, CELTIC_RINGS=186, CELTIC_WAVES=187, ABALONE=188, MERMAID_SCALES=189, DRAGONFLY_WING=190,
        // 596: ornament, folds, dye and weaving (OrnamentLooks, FoldAndDyeLooks).
        FLAME_STITCH=191, FLORENTINE_WAVES=192, NEEDLEPOINT_DIAMONDS=193, CLOISONNE=194, MILLEFIORI=195, GLASS_RIBBONS=196, WHIPLASH_CURVES=197, IRON_SCROLLS=198, NOUVEAU_ARCHES=199, SECESSION_SQUARES=200, GOLD_SPIRALS=201, VIENNA_CHECKS=202, PENROSE=203, SHRINKING_CIRCLES=204, CURVED_SPACE=205, MIURA_FOLD=206, ORIGAMI_STARS=207, KNIFE_PLEATS=208, STORM_STRIPES=209, SPIDER_WEB_DYE=210, SPIRAL_TIE_DYE=211, NDEBELE_WALLS=212, MUD_CLOTH=213, ADIRE_INDIGO=214, SADU_BANDS=215, HMONG_SQUARES=216, NORDIC_KNIT=217, LIVING_STRIPES=218, FROST_CRYSTALS=219, CRACKED_EARTH=220,
        // 597: more styles in the classes of 594 to 596 (PiecedAndWovenLooks, GlazeAndLineLooks).
        KENTE_CHECKS=221, KENTE_LADDERS=222, KENTE_HOURGLASS=223, DRUNKARDS_PATH=224, PINWHEEL=225, BEAR_PAW=226, BARGELLO_RIBBONS=227, BARGELLO_MEDALLION=228, BARGELLO_STEPS=229, SERAPE_STRIPES=230, BALTIC_STARS=231, FINNISH_BANDS=232, TWIST_FOLD=233, ACCORDION_FOLD=234, BOX_PLEATS=235, ASANOHA=236, SHIPPO_CIRCLES=237, ARROW_FEATHER=238, AZULEJO=239, VICTORIAN_FLOOR=240, MOORISH_STAR=241, KEY_PATTERN=242, TRIPLE_SPIRAL=243, CELTIC_LATTICE=244, FUSED_GLASS=245, MURANO_TWIST=246, ENAMEL_SCROLLS=247, LAVA_LAMP=248, WAVY_CHECKER=249, ECHO_BLOOM=250,
        // 597: ten more cultures (SilkAndStoneLooks, StitchAndBeadLooks).
        RUYI_CLOUDS=251, SILK_MEDALLION=252, SILK_WAVES=253, JOGAKBO=254, DANCHEONG=255, SAEKDONG=256, LOTUS_BORDER=257, FAIENCE_COLLAR=258, NILE_BORDERS=259, GREEK_MEANDER=260, WAVE_SCROLL=261, GREEK_PALMETTE=262, PYSANKA_STARS=263, VYSHYVANKA=264, PYSANKA_BANDS=265, TATREEZ_CYPRESS=266, TATREEZ_STARS=267, TATREEZ_TENTS=268, LEHERIYA=269, AJRAKH=270, MIRROR_WORK=271, HUIPIL_BANDS=272, HUIPIL_DIAMONDS=273, CORTE_STRIPES=274, BINAKUL=275, YAKAN_DIAMONDS=276, BANIG_MAT=277, MAASAI_COLLAR=278, ZULU_TRIANGLES=279, SHWESHWE=280,
        // 597: ten vibrant classes (FestivalLooks, PlaygroundLooks).
        RANGOLI_PETALS=281, RANGOLI_STARS=282, KOLAM_LOOPS=283, LOLLIPOP_SWIRL=284, RIBBON_CANDY=285, CANDY_STICKS=286, HARLEQUIN=287, BIG_TOP=288, PINATA_FRINGE=289, FIREWORK_BURSTS=290, AURORA_CURTAINS=291, SUNSET_DUNES=292, FAN_PALM=293, CROTON_LEAVES=294, BANANA_LEAF=295, BRACELET_CHEVRONS=296, BRACELET_DIAMONDS=297, BRACELET_WAVES=298, KALEIDOSCOPE_GLASS=299, KALEIDOSCOPE_STARS=300, KALEIDOSCOPE_BLOOM=301, PAINT_POUR=302, SPIN_ART=303, SQUEEGEE_PULL=304, DISCO_FLOOR=305, DISCO_BALL=306, ROLLER_RINK=307, STACKED_ARCHES=308, RAINBOW_TRACKS=309, TANGRAM=310;
    /** The looks of builds 590 and 591 (SignatureStylesEngine, SignatureLooks; kind = ID - 61), in ID order. */
    static final int[] SIGNATURE_STYLES={COMIC_INK,COMIC_POP_ART,PAINT_BRUSH,PAINT_KNIFE,PAINT_SWIRL,BOTANICAL_MEADOW,BOTANICAL_BLOSSOM,
        WASH_BLOOM,RAINBOW_SPLASH,PLUMAGE,PEACOCK,SUNSHINE_STRIPES,GROOVY_ECHO,SUPERGRAPHIC_SUNBURST,DRIP_PIECE,STENCIL_SPRAY,PAPEL_PICADO,
        DRAGON_SCALE,LEOPARD,SNAKESKIN,SEA_TURTLE,HONEYCOMB,MACAW,HUMMINGBIRD,JEWEL_BEETLE,CORAL_REEF,WATER_RIPPLES,SUNFLOWER_SPIRAL,TREE_RINGS,BYZANTINE_MOSAIC,TALAVERA_TILE,MANDALA,PAISLEY,BAUHAUS_BLOCKS,OP_ART_BULGE,WILDFIRE,LAVA_FLOW,PIXEL_ARCADE,
        TWISTED_CORD,MOIRE_RINGS,WHIRLING_SQUARES,IMPOSSIBLE_TRIANGLES,BILLOWING_FOLDS,LOTUS_MANDALA,STAR_LATTICE,TEMPLE_MANDALA,WHIRL_MANDALA,DREAM_WEB,CIRCLE_OVERLAP,HALF_CIRCLES,DIAGONAL_BEAMS,TEXTILE_BLOCKS,BAUHAUS_POSTER,
        KENTE,KENTE_DIAMONDS,KENTE_ZIGZAG,IKAT,IKAT_BANDS,PATOLA,ANDEAN_STEPS,ANDEAN_STRIPES,ANDEAN_WAVES,SUZANI_ROUNDS,SUZANI_VINES,SUZANI_MOONS,PERSIAN_CARPET,TURKISH_KILIM,GARDEN_CARPET,BATIK_CLOUDS,BATIK_CRACKLE,BATIK_DOTS,KUBA_CLOTH,KUBA_MAZE,KUBA_PATCHES,PHULKARI,PHULKARI_STARS,PHULKARI_WAVES,TARTAN,BIAS_PLAID,ARGYLE,EYE_DAZZLER,STAR_QUILT,PATCHWORK_BANDS,
        ZELLIGE,STAR_CROSS_TILE,IZNIK_TILE,SASHIKO,SEIGAIHA,KUMIKO,LOG_CABIN,WEDDING_RING,FLYING_GEESE,HERRINGBONE,CUBE_PARQUET,STONE_INLAY,COILED_BASKET,TWILL_BASKET,BEADWORK,PEBBLE_MOSAIC,BROKEN_TILE,MICRO_MOSAIC,DOT_RINGS,DOT_RIVERS,DOT_HILLS,MELTING_POSTER,LIQUID_SWIRL,ACID_BLOOM,CELTIC_PLAIT,CELTIC_RINGS,CELTIC_WAVES,ABALONE,MERMAID_SCALES,DRAGONFLY_WING,
        FLAME_STITCH,FLORENTINE_WAVES,NEEDLEPOINT_DIAMONDS,CLOISONNE,MILLEFIORI,GLASS_RIBBONS,WHIPLASH_CURVES,IRON_SCROLLS,NOUVEAU_ARCHES,SECESSION_SQUARES,GOLD_SPIRALS,VIENNA_CHECKS,PENROSE,SHRINKING_CIRCLES,CURVED_SPACE,MIURA_FOLD,ORIGAMI_STARS,KNIFE_PLEATS,STORM_STRIPES,SPIDER_WEB_DYE,SPIRAL_TIE_DYE,NDEBELE_WALLS,MUD_CLOTH,ADIRE_INDIGO,SADU_BANDS,HMONG_SQUARES,NORDIC_KNIT,LIVING_STRIPES,FROST_CRYSTALS,CRACKED_EARTH,
        KENTE_CHECKS,KENTE_LADDERS,KENTE_HOURGLASS,DRUNKARDS_PATH,PINWHEEL,BEAR_PAW,BARGELLO_RIBBONS,BARGELLO_MEDALLION,BARGELLO_STEPS,SERAPE_STRIPES,BALTIC_STARS,FINNISH_BANDS,TWIST_FOLD,ACCORDION_FOLD,BOX_PLEATS,ASANOHA,SHIPPO_CIRCLES,ARROW_FEATHER,AZULEJO,VICTORIAN_FLOOR,MOORISH_STAR,KEY_PATTERN,TRIPLE_SPIRAL,CELTIC_LATTICE,FUSED_GLASS,MURANO_TWIST,ENAMEL_SCROLLS,LAVA_LAMP,WAVY_CHECKER,ECHO_BLOOM,
        RUYI_CLOUDS,SILK_MEDALLION,SILK_WAVES,JOGAKBO,DANCHEONG,SAEKDONG,LOTUS_BORDER,FAIENCE_COLLAR,NILE_BORDERS,GREEK_MEANDER,WAVE_SCROLL,GREEK_PALMETTE,PYSANKA_STARS,VYSHYVANKA,PYSANKA_BANDS,TATREEZ_CYPRESS,TATREEZ_STARS,TATREEZ_TENTS,LEHERIYA,AJRAKH,MIRROR_WORK,HUIPIL_BANDS,HUIPIL_DIAMONDS,CORTE_STRIPES,BINAKUL,YAKAN_DIAMONDS,BANIG_MAT,MAASAI_COLLAR,ZULU_TRIANGLES,SHWESHWE,
        RANGOLI_PETALS,RANGOLI_STARS,KOLAM_LOOPS,LOLLIPOP_SWIRL,RIBBON_CANDY,CANDY_STICKS,HARLEQUIN,BIG_TOP,PINATA_FRINGE,FIREWORK_BURSTS,AURORA_CURTAINS,SUNSET_DUNES,FAN_PALM,CROTON_LEAVES,BANANA_LEAF,BRACELET_CHEVRONS,BRACELET_DIAMONDS,BRACELET_WAVES,KALEIDOSCOPE_GLASS,KALEIDOSCOPE_STARS,KALEIDOSCOPE_BLOOM,PAINT_POUR,SPIN_ART,SQUEEGEE_PULL,DISCO_FLOOR,DISCO_BALL,ROLLER_RINK,STACKED_ARCHES,RAINBOW_TRACKS,TANGRAM};
    /** Signature looks whose sheets overlap from the lowest to the topmost (dark) vinyl; the rest are separate motifs. */
    static boolean isNestedSignature(int style){return isSignature(style)&&!SignatureStylesEngine.botanical(style-COMIC_INK);}
    public static boolean isSignature(int style){for(int id:SIGNATURE_STYLES)if(id==style)return true;return false;}
    static int signatureKind(int style){if(!isSignature(style))throw new IllegalArgumentException("Not a signature style: "+style);return style-COMIC_INK;}
    public static boolean isMaze(int style){return style>=PORTRAIT_MAZE&&style<=MULTILAYER_MAZE;}
    // Reserved historical IDs. Never reuse them for another style.
    public static final int RETIRED_STYLE_ID=8;
    public static final String[] NAMES={"Low-poly Delaunay","Stained Glass","TSP Single Line",
        "Linocut / Woodcut","Truchet Tiles","Multilayer Text Portrait","Topographic Layers","(retired style 7)",
        "(retired style 8)","Banknote Engraving","Tessellation Portrait",
        "Organic Marquetry Portrait","Fingerprint Portrait","(retired style 13)",
        "Reduction Woodcut","Woven Ribbon Portrait","(retired style 16)",
        "(retired style 17)","(retired style 18)","(retired style 19)",
        "(retired style 20)","Flowing Woodgrain Portrait","(retired style 22)",
        "(retired style 23)","Torn-Paper Collage","(retired style 25)","Prismatic Diagonal Portrait",
        "Mixed Confetti Portrait","Chainmail Portrait","(retired style 29)",
        "Round Confetti Portrait","Square Confetti Portrait","Paper Confetti Portrait",
        "Streamer Confetti Portrait","Fallen Confetti Portrait",
        "Woodland Camo Portrait","(retired style 36)","Fishnet Portrait",
        "(retired style 38)","Crochet Portrait","Desert Camo Portrait",
        "Urban Camo Portrait","Digital Camo Portrait",
        "Quilling Ribbons","Marbled Ink","Quilled Marbling",
        "(retired style 46)","Poster Stencil",
        "Prismatic Contour Flow","Prismatic Twill","Prismatic Silk",
        "Prismatic Braided Flow","Prismatic Chevron",
        "Portrait Maze","Organic Maze","Hidden Portrait Maze","Geometric Maze",
        "Contour Maze","Voronoi-inspired Maze","Vortex Maze","Multilayer Maze",
        "Comic Ink","Pop Art Comic","(retired style 63)","(retired style 64)",
        "Brush Strokes","Palette Knife","Swirl Strokes",
        "(retired style 68)","(retired style 69)","(retired style 70)","(retired style 71)",
        "Meadow Botanical","(retired style 73)","Blossom Botanical","(retired style 75)",
        "Wash & Bloom","Rainbow Splash","Plumage","Peacock","Sunshine Stripes","Groovy Echo",
        "Supergraphic Sunburst","Drip Piece","Stencil & Spray","Papel Picado",
        "Dragon Scale","Leopard","Snakeskin","Sea Turtle","(retired style 90)","Honeycomb","Macaw","Hummingbird","Jewel Beetle","Coral Reef","(retired style 96)","Water Ripples","Sunflower Spiral","Tree Rings","Byzantine Mosaic","Talavera Tile","Mandala","Paisley","(retired style 104)","(retired style 105)","(retired style 106)","Bauhaus Blocks","Op Art Bulge","(retired style 109)","(retired style 110)","Wildfire","(retired style 112)","Lava Flow","(retired style 114)","Pixel Arcade",
        "Twisted Cord","Moire Rings","Whirling Squares","Impossible Triangles","Billowing Folds","Lotus Mandala","Star Lattice","Temple Mandala","Whirl Mandala","Dream Web","Circle Overlap","Half Circles","Diagonal Beams","Textile Blocks","Bauhaus Poster",
        "Kente","Kente Diamonds","Kente Zigzag","Ikat","Ikat Bands","Patola","Andean Steps","Andean Stripes","Andean Waves","Suzani Rounds","Suzani Vines","Suzani Moons","Persian Carpet","Turkish Kilim","Garden Carpet","Batik Clouds","Batik Crackle","Batik Dots","Kuba Cloth","Kuba Maze","Kuba Patches","Phulkari","Phulkari Stars","Phulkari Waves","Tartan","Bias Plaid","Argyle","Eye Dazzler","Star Quilt","Patchwork Bands",
        "Zellige","Star Cross Tile","Iznik Tile","Sashiko","Seigaiha","Kumiko","Log Cabin","Wedding Ring","Flying Geese","Herringbone","Cube Parquet","Stone Inlay","Coiled Basket","Twill Basket","Beadwork","Pebble Mosaic","Broken Tile","Micro Mosaic","Dot Rings","Dot Rivers","Dot Hills","Melting Poster","Liquid Swirl","Acid Bloom","Celtic Plait","Celtic Rings","Celtic Waves","Abalone","Mermaid Scales","Dragonfly Wing",
        "Flame Stitch","Florentine Waves","Needlepoint Diamonds","Cloisonne","Millefiori","Glass Ribbons","Whiplash Curves","Iron Scrolls","Nouveau Arches","Secession Squares","Gold Spirals","Vienna Checks","Penrose","Shrinking Circles","Curved Space","Miura Fold","Origami Stars","Knife Pleats","Storm Stripes","Spider Web Dye","Spiral Tie Dye","Ndebele Walls","Mud Cloth","Adire Indigo","Sadu Bands","Hmong Squares","Nordic Knit","Living Stripes","Frost Crystals","Cracked Earth",
        "Kente Checks","Kente Ladders","Kente Hourglass","Drunkard's Path","Pinwheel","Bear Paw","Bargello Ribbons","Bargello Medallion","Bargello Steps","Serape Stripes","Baltic Stars","Finnish Bands","Twist Fold","Accordion Fold","Box Pleats","Asanoha","Shippo Circles","Arrow Feather","Azulejo","Victorian Floor","Moorish Star","Key Pattern","Triple Spiral","Celtic Lattice","Fused Glass","Murano Twist","Enamel Scrolls","Lava Lamp","Wavy Checker","Echo Bloom",
        "Ruyi Clouds","Silk Medallion","Silk Waves","Jogakbo","Dancheong","Saekdong","Lotus Border","Faience Collar","Nile Borders","Greek Meander","Wave Scroll","Greek Palmette","Pysanka Stars","Vyshyvanka","Pysanka Bands","Tatreez Cypress","Tatreez Stars","Tatreez Tents","Leheriya","Ajrakh","Mirror Work","Huipil Bands","Huipil Diamonds","Corte Stripes","Binakul","Yakan Diamonds","Banig Mat","Maasai Collar","Zulu Triangles","Shweshwe",
        "Rangoli Petals","Rangoli Stars","Kolam Loops","Lollipop Swirl","Ribbon Candy","Candy Sticks","Harlequin","Big Top","Pinata Fringe","Firework Bursts","Aurora Curtains","Sunset Dunes","Fan Palm","Croton Leaves","Banana Leaf","Bracelet Chevrons","Bracelet Diamonds","Bracelet Waves","Kaleidoscope Glass","Kaleidoscope Stars","Kaleidoscope Bloom","Paint Pour","Spin Art","Squeegee Pull","Disco Floor","Disco Ball","Roller Rink","Stacked Arches","Rainbow Tracks","Tangram"};
    public static boolean isRetiredStyleId(int id){
        switch(id){
            case RIDGE:case 8:case CONNECTED_LACE:case SCRATCHBOARD:case DELAUNAY_WIREFRAME:
            case CONTINUOUS_SCRIBBLE:case STRING_ART:case KINTSUGI:case CIRCUIT_TRACE:
            case CELTIC_BRAID:case ARCHITECTURAL:case SPIDER_WEB:
            case 63:case 64:case 68:case 69:case 70:case 71:case 73:case 75:
            case 90:case 96:case 104:case 105:case 106:case 109:case 110:case 112:case 114: // 593
            case LEAF_VEIN:case LACE:case POP_PANELS:return true;
            default:return false;
        }
    }
    /** Retired projects reopen in photo mode with their original photo and Snip retained. */
    public static int restoredStyleId(int savedId) {
        return !isRetiredStyleId(savedId) && savedId >= 0 && savedId < NAMES.length ? savedId : -1;
    }
    /** The original saved Confetti ID 27 remains mixed; new IDs are append-only. */
    public static boolean isConfetti(int style) {
        return style==CONFETTI || (style>=CONFETTI_ROUND&&style<=CONFETTI_FALLEN);
    }
    public static int confettiShapeMode(int style) {
        switch(style){
            case CONFETTI_ROUND:return FallenConfettiEngine.MODE_ROUND;
            case CONFETTI_SQUARE:return FallenConfettiEngine.MODE_SQUARE;
            case CONFETTI_PAPER:return FallenConfettiEngine.MODE_PAPER;
            case CONFETTI_STREAMER:return FallenConfettiEngine.MODE_STREAMER;
            case CONFETTI_FALLEN:return FallenConfettiEngine.MODE_FALLEN;
            default:return FallenConfettiEngine.MODE_MIXED;
        }
    }
    public static boolean isCraft(int style){return style>=CAMOUFLAGE&&style<=CAMO_DIGITAL;}
    public static boolean isOrganicFlow(int style){return style>=QUILLING_RIBBONS&&style<=QUILLED_MARBLING;}
    public static boolean isPopPoster(int style){return style==POP_PANELS||style==POSTER_STENCIL;}
    /** The five appended ribbon siblings of Prismatic Diagonal (not Diagonal itself). */
    public static boolean isPrismaticRibbon(int style){return style>=PRISMATIC_CONTOUR_FLOW&&style<=PRISMATIC_CHEVRON;}
    /** Diagonal plus its ribbon siblings: shared slot, foundation, palette and locked-vector policy. */
    public static boolean isPrismaticFamily(int style){return style==PRISMATIC_DIAGONAL||isPrismaticRibbon(style);}
    public static PrismaticRibbonPortraitEngine.Mode ribbonMode(int style){
        switch(style){
            case PRISMATIC_CONTOUR_FLOW:return PrismaticRibbonPortraitEngine.Mode.CONTOUR_FLOW;
            case PRISMATIC_TWILL:return PrismaticRibbonPortraitEngine.Mode.TWILL;
            case PRISMATIC_SILK:return PrismaticRibbonPortraitEngine.Mode.SILK;
            case PRISMATIC_BRAIDED_FLOW:return PrismaticRibbonPortraitEngine.Mode.BRAIDED_FLOW;
            case PRISMATIC_CHEVRON:return PrismaticRibbonPortraitEngine.Mode.CHEVRON;
            default:throw new IllegalArgumentException("Not a Prismatic ribbon style: "+style);
        }
    }
    public static final class Config {
        public int style=LOW_POLY, variant=0, detail=55, colorCount=6, motifFamily=0;
        public boolean draft=false;
        public float widthMm=152.4f, leadMm=1.4f, weightMm=0.7f, minimumMm=0.4f;
        /** "Minimum gap / bridge": weed-waste floor between pieces on one sheet. */
        public float gapMm=0.5f;
        public int[] palette=null;
        public int leadColor=0xff1f242b, paper=0xfffaf9f5;
        public float prismaticGapMm=.32f;
        public float flowStrength=1f;
        public int organicSmoothing=OrganicFlowCutSmoother.DEFAULT;
        public float trioSpacingMm=.40f;
        public int trioOrganic=50;
        public int prismaticIrregularity=43, prismaticRoundness=52, prismaticFeature=76, prismaticTone=65;
        /** Internal A/B switch: no persisted settings change or new UI control. */
        public boolean prismaticAdaptivePhotoDetail=false;
        public String words="VINYL STUDIO";
        public boolean[] allowed=null;
        /** Maze styles (build 570): local-contrast / feature emphasis 0..100 and start/finish marker size 0..3. */
        public int mazeContrast=60,mazeMarkers=2;
        /** M10: manual maze start / finish in normalised artwork coordinates; NaN = automatic (default). */
        public double mazeStartX=Double.NaN,mazeStartY=Double.NaN,mazeFinishX=Double.NaN,mazeFinishY=Double.NaN;
        public PopPosterEngine.Options popPoster=null;
        /** 590: area a designed backdrop may cover (crop shape); null = the subject only. */
        public boolean[] frame=null;
        /** 592: the palette is a designed theme; photo tones are shared out over all of its colours. */
        public boolean themeTones=false;
        public Config copy(){Config c=new Config(); c.style=style;c.variant=variant;c.detail=detail;
            c.colorCount=colorCount;c.motifFamily=motifFamily;c.draft=draft;c.widthMm=widthMm;c.leadMm=leadMm;c.weightMm=weightMm;
            c.minimumMm=minimumMm;c.gapMm=gapMm;c.prismaticGapMm=prismaticGapMm;
            c.trioSpacingMm=trioSpacingMm;c.trioOrganic=trioOrganic;c.flowStrength=flowStrength;
            c.organicSmoothing=organicSmoothing;
            c.prismaticIrregularity=prismaticIrregularity;c.prismaticRoundness=prismaticRoundness;
            c.prismaticFeature=prismaticFeature;c.prismaticTone=prismaticTone;c.prismaticAdaptivePhotoDetail=prismaticAdaptivePhotoDetail;c.palette=palette==null?null:palette.clone();
            c.leadColor=leadColor;c.paper=paper;c.words=words;c.allowed=allowed==null?null:allowed.clone();
            c.popPoster=popPoster==null?null:popPoster.copy();c.mazeContrast=mazeContrast;c.mazeMarkers=mazeMarkers;
            c.mazeStartX=mazeStartX;c.mazeStartY=mazeStartY;c.mazeFinishX=mazeFinishX;c.mazeFinishY=mazeFinishY;
            c.frame=frame==null?null:frame.clone();c.themeTones=themeTones;
            return c;}
    }
    public static StyleKit.Result generate(int[] pixels,int width,int height,Config c){
        if(c==null||c.style<0||c.style>=NAMES.length||isRetiredStyleId(c.style))throw new IllegalArgumentException("Invalid or retired style");
        if(c.colorCount<2||c.colorCount>((isCraft(c.style)||c.style==POSTER_STENCIL)?9:8))
            throw new IllegalArgumentException("Invalid layer count for selected style");
        if(c.palette!=null&&(c.palette.length<1||c.palette.length>((isCraft(c.style)||c.style==POSTER_STENCIL)?9:8)))
            throw new IllegalArgumentException("Invalid swatch count");
        if(c.themeTones&&c.palette!=null&&ThemeTones.applies(c.style))pixels=ThemeTones.apply(pixels,c.allowed,c.palette);
        // Legacy projects may store two layers for GLASS even though lead +
        // two glass colors requires three physical slots. Canonicalize the
        // count without changing the saved values of unrelated styles.
        final int d=Math.max(0,Math.min(100,c.detail));
        final float f=d/100f;
        final float w=c.widthMm;
        final int[] colors=c.palette==null?null:c.palette.clone();
        final float min=Math.max(VinylEngine.MINIMUM_CUT_WIDTH_MM,
            Float.isFinite(c.minimumMm)?c.minimumMm:VinylEngine.MINIMUM_CUT_WIDTH_MM);
        final StyleKit.Result result;
        if(isMaze(c.style))return PortraitMazeSuiteAdapter.generate(pixels,width,height,c,min);
        if(isSignature(c.style)){
            SignatureStylesEngine.Options o=new SignatureStylesEngine.Options();
            o.kind=signatureKind(c.style);o.detail=d;o.colorCount=c.colorCount;o.widthMm=w;o.minCutMm=min;
            o.gapMm=StyleCutGeometryPreflight.exportGapMm(c.gapMm,min);o.draft=c.draft;o.palette=colors;o.even=c.themeTones&&colors!=null;
            o.paperArgb=c.paper;o.allowed=c.allowed;o.frame=c.frame;
            result=SignatureStylesEngine.generate(pixels,width,height,o);
        }else if(isPopPoster(c.style)){
            PopPosterEngine.Options options=c.popPoster==null?new PopPosterEngine.Options():c.popPoster.copy();
            options.style=c.style==POP_PANELS?PopPosterEngine.POP:PopPosterEngine.POSTER;
            options.widthMm=w;options.minCutMm=min;
            options.gapMm=StyleCutGeometryPreflight.exportGapMm(c.gapMm,min);
            options.draft=c.draft;options.allowed=c.allowed;options.detail=d;
            if(c.style==POSTER_STENCIL){
                // One physical swatch slot per tone. Shared Colors/Layers state is
                // authoritative; preset names never silently overwrite manual edits.
                options.toneCount=c.colorCount;
                options.includeBase=true;
                options.posterColors=colors==null?
                    PopPosterEngine.photoTonePalette(pixels,width,height,c.allowed,c.colorCount,
                        PopPosterEngine.posterPalette(options.posterPalette,c.colorCount)):
                    Arrays.copyOf(colors,c.colorCount);
            }
            result=PopPosterEngine.generate(pixels,width,height,options);
            if(c.style==POSTER_STENCIL)result.paperArgb=c.paper;
        }else if(isOrganicFlow(c.style)){
            OrganicFlowPortraitEngine.Options o=new OrganicFlowPortraitEngine.Options();
            o.mode=c.style-QUILLING_RIBBONS;o.widthMm=w;o.detail=d;o.layers=c.colorCount;
            o.minCutMm=min;o.gapMm=StyleCutGeometryPreflight.exportGapMm(c.gapMm,min);
            o.flow=StyleKit.clampF(c.flowStrength,.25f,2.5f);o.draft=c.draft;
            o.smoothing=StyleKit.clampI(c.organicSmoothing,0,100);
            o.paperArgb=c.paper;o.palette=colors;o.allowed=c.allowed;
            result=OrganicFlowPortraitEngine.generate(pixels,width,height,o);
        }else if(isCraft(c.style)){
            NineLayerCraftPatternEngine.Options o=new NineLayerCraftPatternEngine.Options();
            o.pattern=c.style-CAMOUFLAGE;o.detail=d;o.layers=c.colorCount;
            // Craft meshes are drawn on a raster surface: aim above the cut
            // minimum so grid rounding cannot leave sub-minimum strands.
            o.widthMm=w;o.minCutMm=Math.min(4f,min*1.12f+.04f);o.draft=c.draft;o.paperArgb=c.paper;
            o.gapMm=StyleCutGeometryPreflight.exportGapMm(c.gapMm,min);
            o.palette=colors;o.allowed=c.allowed;
            result=NineLayerCraftPatternEngine.generate(pixels,width,height,o);
        }else if(isConfetti(c.style)||c.style==CHAINMAIL){
            PatternPortraitTrioEngine.Options o=new PatternPortraitTrioEngine.Options();
            o.kind=isConfetti(c.style)?PatternPortraitTrioEngine.CONFETTI:
                PatternPortraitTrioEngine.CHAINMAIL;
            o.confettiMode=confettiShapeMode(c.style);
            o.widthMm=w;o.detail=d;o.layers=c.colorCount;
            o.minCutMm=min;o.spacingMm=c.trioSpacingMm;o.organic=c.trioOrganic;o.draft=c.draft;
            o.gapMm=StyleCutGeometryPreflight.exportGapMm(c.gapMm,min);
            o.palette=colors;o.paperArgb=c.paper;o.allowed=c.allowed;
            result=PatternPortraitTrioEngine.generate(pixels,width,height,o);
        }else if(c.style==PRISMATIC_DIAGONAL){
            PrismaticDiagonalPortraitEngine.Options o=new PrismaticDiagonalPortraitEngine.Options();
            o.detail=d;o.layers=c.colorCount;o.widthMm=w;o.minCutMm=min;o.draft=c.draft;
            o.gapMm=c.prismaticGapMm;o.irregularity=c.prismaticIrregularity;
            // M5: layout keeps its historical spacing; the final sheets are conditioned to the
            // export weed gap so the cut file no longer carries ~300 near-touching ribbon ends.
            o.conditionGapMm=Math.max(c.prismaticGapMm,StyleCutGeometryPreflight.exportGapMm(c.gapMm,min));
            // M5 (product decision 2026-11-25): Diagonal adopts the siblings' size-aware pitch above 6 in
            // (8 photos at 11 in: tone 0.848 -> 0.908, SSIM 0.63 -> 0.77). The 559 engine pin runs the
            // engine directly with this option off.
            o.sizeAwarePitch=true;
            o.roundness=c.prismaticRoundness;o.featureEmphasis=c.prismaticFeature;
            o.adaptivePhotoDetail=c.prismaticAdaptivePhotoDetail;
            o.toneBalance=c.prismaticTone;
            o.palette=colors;o.paperArgb=c.paper;o.allowed=c.allowed;
            result=PrismaticDiagonalPortraitEngine.generate(pixels,width,height,o);
        }else if(isPrismaticRibbon(c.style)){
            if(colors!=null&&colors.length!=c.colorCount)
                throw new IllegalArgumentException("Prismatic palette must match the physical layer count");
            PrismaticRibbonPortraitEngine.Options o=new PrismaticRibbonPortraitEngine.Options();
            o.mode=ribbonMode(c.style);
            o.detail=d;o.layers=c.colorCount;o.widthMm=w;o.minCutMm=min;o.draft=c.draft;
            // New styles honour both the Prismatic spacing slider and the M4 weed-gap
            // contract. Diagonal keeps its historical spacing-only wiring.
            o.gapMm=Math.max(c.prismaticGapMm,StyleCutGeometryPreflight.exportGapMm(c.gapMm,min));
            o.irregularity=c.prismaticIrregularity;
            o.roundness=c.prismaticRoundness;o.featureEmphasis=c.prismaticFeature;
            o.adaptivePhotoDetail=c.prismaticAdaptivePhotoDetail;
            o.toneBalance=c.prismaticTone;
            o.palette=colors;o.paperArgb=c.paper;o.allowed=c.allowed;
            result=PrismaticRibbonPortraitEngine.generate(pixels,width,height,o);
        }else if(c.style>=MARQUETRY&&c.style<=ARCHITECTURAL){
            ExpandedPortraitStylesEngine.Options o=new ExpandedPortraitStylesEngine.Options();
            o.style=c.style-MARQUETRY;o.variant=c.variant;o.detail=d;o.colorCount=c.colorCount;
            // These styles draw ribbons on the photo's pixel grid. Aim one grid
            // pixel above the cut minimum and weed gap so pixel rounding can
            // never leave a ribbon or gap below the physical limits.
            final int fold=Math.max(1,(int)Math.ceil(Math.max(width,height)/(double)StyleKit.Source.MAX_SIDE));
            final float gridMm=w/((width+fold-1)/fold);
            final float gap=StyleCutGeometryPreflight.exportGapMm(c.gapMm,min);
            o.widthMm=w;o.minimumMm=Math.min(4f,min+gridMm);
            o.gapMm=Math.min(4f,Math.max(Math.max(.18f,min*.70f),gap+gridMm));
            o.weightMm=Math.max(o.minimumMm,Float.isFinite(c.weightMm)?c.weightMm:.7f);
            o.palette=colors;o.paperArgb=c.paper;o.allowed=c.allowed;
            result=ExpandedPortraitStylesEngine.generate(pixels,width,height,o);
        }else switch(c.style){
            case LOW_POLY:{
                LowPolyDelaunayEngine.Options o=new LowPolyDelaunayEngine.Options();
                o.widthMm=w;o.layerCount=c.colorCount;o.palette=colors;o.paperArgb=c.paper;o.allowed=c.allowed;
                o.minSpacingMm=3.2f-1.6f*f;o.maxSpacingMm=15f-8f*f;
                o.maxPoints=300+(int)(2400*f);
                // Facets are inset by half the gap each: keep a full weed gap.
                o.gapMm=Math.max(Math.max(.20f,min*.45f),StyleCutGeometryPreflight.exportGapMm(c.gapMm,min)+.06f);
                o.mergeSameColor=false;result=LowPolyDelaunayEngine.generate(pixels,width,height,o);break;
            }
            case GLASS:{
                StainedGlassEngine.Options o=new StainedGlassEngine.Options();
                o.widthMm=w;o.glassColors=colors==null?Math.max(2,c.colorCount-1):colors.length;
                if(o.glassColors>7)throw new IllegalArgumentException("Lead plus glass exceeds eight layers");
                o.palette=colors;o.paperArgb=c.paper;o.allowed=c.allowed;
                // 588: Pane detail cuts one image-aware segmentation hierarchy (StainedGlassEngine);
                // the slider no longer sets the pane budget or base spacing directly. The spacing is
                // the smallest base pane pitch; GLASS_PANE_CAP bounds the physical pane count.
                o.glazed=true;o.detail=f;o.minSpacingMm=GLASS_BASE_SPACING_MM;
                o.maxPieces=GLASS_PANE_CAP;o.leadMm=Math.max(.60f,c.leadMm);
                o.leadMode=StainedGlassEngine.LeadMode.UNDERLAY;
                o.leadArgb=c.leadColor;o.saturationBoost=0f;
                o.minPieceAreaMm2=Math.max(3f,min*min*5f);o.minNeckMm=min;
                o.minGapMm=StyleCutGeometryPreflight.exportGapMm(c.gapMm,min);
                result=StainedGlassEngine.generate(pixels,width,height,o);break;
            }
            case TSP:{
                TspArtEngine.Options o=new TspArtEngine.Options();o.widthMm=w;
                o.pointCount=600+(int)(5300*f);o.timeBudgetMs=2500;
                // A cut-material profile may demand a wider line than the UI default.
                // Reconcile the requested stroke to that floor; never lower the floor.
                o.minStrokeMm=min;
                o.strokeMm=Math.max(min,Math.max(.5f,Float.isFinite(c.weightMm)?c.weightMm:.7f));
                o.ribbon=c.variant!=0;
                o.inkArgb=colors!=null?colors[0]:0xff111111;
                o.paperArgb=c.paper;o.allowed=c.allowed;
                result=TspArtEngine.generate(pixels,width,height,o);break;
            }
            case LINOCUT:{
                LinocutEngine.Options o=new LinocutEngine.Options();o.widthMm=w;
                o.gapMm=StyleCutGeometryPreflight.exportGapMm(c.gapMm,min);
                o.minWidthMm=min+.08f; // ribbon sampling margin above the cut minimum
                o.pitchMm=Math.max(Math.max(Math.max(min*2.2f, 1.0f),o.minWidthMm+o.gapMm*1.6f),3.35f-2.35f*f);
                // The Adjust > Line weight slider must change cut geometry,
                // subject to the selected minimum cut width and spacing.
                o.maxWidthFraction=StyleKit.clampF(.47f+.24f*c.weightMm,.28f,.86f);
                o.flowSmoothMm=Math.max(2.1f,4.2f-1.6f*f);
                o.cutoff=0.11f;
                o.minLengthMm=2.1f;
                // M5 relief polarity: solid carved shadows, halo-free balanced stroke spacing.
                o.shadowCarve=true;o.balancedSpacing=true;o.featureContrast=.8f;
                o.crossPass=c.variant!=0;
                o.inkArgb=colors!=null?colors[0]:0xff15151a;
                o.crossArgb=colors!=null&&colors.length>1?colors[1]:o.inkArgb;
                o.paperArgb=c.paper;o.allowed=c.allowed;
                result=LinocutEngine.generate(pixels,width,height,o);break;
            }
            case TRUCHET:{
                TruchetTilesEngine.Options o=new TruchetTilesEngine.Options();o.widthMm=w;
                o.cellMm=11f-7f*f;o.minWidthMm=min;
                o.weedGapMm=StyleCutGeometryPreflight.exportGapMm(c.gapMm,min); // M10
                o.pattern=TruchetTilesEngine.Pattern.values()[Math.min(Math.max(0,c.variant),TruchetTilesEngine.Pattern.values().length-1)];
                o.inkArgb=colors!=null?colors[0]:0xff17181d;
                o.paperArgb=c.paper;o.allowed=c.allowed;
                result=TruchetTilesEngine.generate(pixels,width,height,o);break;
            }
            case TEXT:{
                TextHalftoneEngine.Options o=new TextHalftoneEngine.Options();o.widthMm=w;
                // 5x7 vinyl characters need >= minStroke for each square-pixel stroke.
                // Keep the grid dense enough to recognize faces but physically weedable.
                // M10: a 5x7 font pixel is also the width of the counters between strokes (weed waste):
                // keep it at least the weed gap, and keep glyph rows a full weed gap apart.
                final float textGap=StyleCutGeometryPreflight.exportGapMm(c.gapMm,min);
                o.cellMm=Math.max(Math.max(Math.max(3.35f, 6.7f-3.35f*f), min*7f/.92f*1.03f),(textGap+.03f)*7f/.92f*1.03f);
                o.minStrokeMm=min;o.gapMm=textGap;
                o.mode=c.variant==0?TextHalftoneEngine.Mode.RAMP:TextHalftoneEngine.Mode.WORDS;
                // Append-only variant 2: new Knockout. Older saved Word variant 1
                // remains Mosaic, ASCII variant 0 remains loadable.
                o.wordStyle=c.variant==2?TextHalftoneEngine.WordStyle.KNOCKOUT:
                    TextHalftoneEngine.WordStyle.MOSAIC;
                o.text=c.words==null||c.words.trim().isEmpty()?"VINYL STUDIO":c.words;
                o.edgeAware=true;o.orderedDither=true;
                o.silhouetteUnderlay=true; // slot 1 is the filled Snip/crop underlay; total slots remain 2..8
                o.palette=colors;o.colorLayers=colors==null?c.colorCount:colors.length;
                o.paperArgb=c.paper;o.allowed=c.allowed;
                result=TextHalftoneEngine.generate(pixels,width,height,o);break;
            }
            case TOPOGRAPHIC:{
                TopographicLayersEngine.Options o=new TopographicLayersEngine.Options();o.widthMm=w;
                o.mode=c.variant==0?TopographicLayersEngine.Mode.LAYERS:TopographicLayersEngine.Mode.LINES;
                o.levels=Math.min(c.colorCount,8);o.smoothMm=2.0f-1.2f*f;
                o.minAreaMm2=Math.max(3f,min*min*6f);
                // Contour ribbons must clear the cut minimum.
                o.ribbon=true;o.lineMm=Math.max(Math.max(.5f,min+.1f),c.weightMm);o.indexLineMm=o.lineMm;
                o.paperArgb=c.paper;o.allowed=c.allowed;
                if(colors!=null){
                    if(colors.length!=o.levels)throw new IllegalArgumentException("Topographic palette count mismatch");
                    o.palette=colors.clone();
                }
                result=TopographicLayersEngine.generate(pixels,width,height,o);break;
            }
            case RIDGE:{
                RidgeLinesEngine.Options o=new RidgeLinesEngine.Options();o.widthMm=w;
                o.mode=c.variant==0?RidgeLinesEngine.Mode.RIDGE:RidgeLinesEngine.Mode.SINE;
                // Ribbons must clear the cut minimum, and the hidden-line
                // clearance is vertical, so allow for sloped ridges.
                final float ridgeGap=StyleCutGeometryPreflight.exportGapMm(c.gapMm,min);
                o.ribbonMm=Math.min(3f,Math.max(Math.max(.5f,min+.1f),c.weightMm));
                o.gapMm=Math.max(Math.max(.2f,min*.5f),ridgeGap*1.6f+.05f);
                float ridgeHeight=w*height/(float)width-8f;
                int fitLines=(int)Math.floor(ridgeHeight/(o.ribbonMm+o.gapMm+.25f));
                o.lineCount=Math.max(10,Math.min(24+(int)(100*f),fitLines));
                o.inkArgb=colors!=null?colors[0]:0xff0e0e12;
                o.paperArgb=c.paper;o.allowed=c.allowed;
                result=RidgeLinesEngine.generate(pixels,width,height,o);break;
            }
            case BANKNOTE:{
                BanknoteEngravingEngine.Options o=new BanknoteEngravingEngine.Options();
                o.widthMm=w;o.variant=c.variant;
                if(o.variant<0||o.variant>=BanknoteEngravingEngine.VARIANTS.length)
                    throw new IllegalArgumentException("Unknown banknote variant");
                // Detail maps to line density, constrained by the physical minimum and weed gap.
                float diagonal=(float)Math.hypot(w,w*height/(float)width);
                o.pitchMm=Math.max(min+0.35f,diagonal/(55f+95f*f));
                o.minMm=Math.max(.254f,Float.isFinite(c.minimumMm)?c.minimumMm:.254f);
                // M10: the waste between two engraved lines is weeded, so it is held to the material's
                // weed gap (570 used 0.24 mm: ~9,400 sub-gap findings per 6 in artwork at the default).
                o.gapMm=Math.max(Math.max(.24f,min*.70f),StyleCutGeometryPreflight.exportGapMm(c.gapMm,min)+.02f);
                o.pitchMm=Math.max(o.pitchMm,o.minMm+o.gapMm+.24f);
                o.warpMm=.18f*o.pitchMm;o.weightMm=Math.max(min,Float.isFinite(c.weightMm)?c.weightMm:.7f);
                o.angleDeg=35f;o.stepMm=.4f;o.minRunMm=Math.max(1.4f,o.minMm*3f);
                o.crossEtch=c.variant==BanknoteEngravingEngine.CROSS_ETCH||
                    c.variant==BanknoteEngravingEngine.TWO_INK;
                o.vignette=c.variant==BanknoteEngravingEngine.VIGNETTE;
                o.dashHighlights=c.variant==BanknoteEngravingEngine.HIGHLIGHT_DASH;
                o.inkArgb=colors!=null?colors[0]:0xff204438;
                o.crossArgb=colors!=null&&colors.length>1?colors[1]:0xff151515;
                o.paperArgb=c.paper;o.allowed=c.allowed;
                result=BanknoteEngravingEngine.generate(pixels,width,height,o);break;
            }
            case TESSELLATION_MOTIF:{
                TessellationMotifEngine.Options o=new TessellationMotifEngine.Options();
                o.widthMm=w;o.minimumMm=min;
                // Tiles are inset by half the gap on each side: keep a full
                // weed gap (plus rounding margin) between neighbouring tiles.
                o.gapMm=Math.max(Math.max(.18f,min*.60f),StyleCutGeometryPreflight.exportGapMm(c.gapMm,min)+.06f);
                o.pattern=c.variant;o.detail=d;
                o.extraMotifs=false; // no hidden motif-overlay sheet
                o.layerCount=colors==null?c.colorCount:colors.length;
                if(colors!=null)o.palette=colors;
                o.paperArgb=c.paper;o.allowed=c.allowed;
                result=TessellationMotifEngine.generate(pixels,width,height,o);break;
            }
            default:throw new IllegalArgumentException("Unknown style");
        }
        if(c.style==TSP){
            if(c.variant!=0){
                boolean cutReady=false;
                for(StyleKit.Layer layer:result.layers)if(!layer.loops.isEmpty())cutReady=true;
                if(!cutReady)throw new IllegalArgumentException("TSP vinyl ribbon could not be made cut-safe. Choose Pen output or reduce Detail.");
                // The centerline must not be exported onto a separate blade-cut sheet.
                for(StyleKit.Layer layer:result.layers)layer.lines.clear();
            }else{
                for(StyleKit.Layer layer:result.layers)layer.loops.clear();
            }
        }
        if(c.style==TOPOGRAPHIC && colors!=null){
            for(int i=0;i<result.layers.size();i++){
                int slot=NewStyleColorSlots.slot(c.style,result.layers.get(i).name,i);
                result.layers.get(i).color=colors[Math.min(colors.length-1,slot)];
            }
        }
        if(c.style==LOW_POLY||c.style==GLASS){
            StyleKit.Source src=new StyleKit.Source(pixels,width,height,c.allowed,c.widthMm);
            boolean restricted=false;for(boolean b:src.valid)if(!b){restricted=true;break;}
            if(restricted){
                if(c.style==GLASS && !result.layers.isEmpty()){
                    // Replace full-rectangle lead with subject silhouette, including holes.
                    StyleKit.Layer lead=result.layers.get(0);lead.loops.clear();
                    lead.loops.addAll(subjectLoops(src));
                }
                // Clip ONLY boundary-crossing facets; do not discard all of a valid pane.
                // This is a raster-mask intersection reconstructed as closed, subpixel
                // isolines, including disconnected pieces and holes. The original exact
                // polygons are retained wherever entirely inside the allowed silhouette.
                // M10: the editor's default mask is just the no-cut inset rectangle. Re-tracing every
                // crossing facet on the photo pixel grid there left sub-gap slivers between neighbouring
                // facets (Low Poly 6 in: 48 findings, 5.5 s cut-ready on the host, 14 s on the SM-T510).
                // A rectangular mask is clipped exactly instead; any other mask keeps the raster path.
                final float[] rect=validRectangle(src);
                for(StyleKit.Layer layer:result.layers){
                    if(c.style==GLASS&&layer==result.layers.get(0))continue;
                    ArrayList<float[]> clipped=new ArrayList<>();
                    for(float[] poly:layer.loops){
                        StyleKit.checkCancelled();
                        // 588: Glass panes are traced inside the engine's own validity grid, inset by half the
                        // lead, with any excluded interior as hole loops. Their outer contour enclosing such a
                        // hole is not a crossing; re-tracing it on the photo grid left sub-gap slivers far from
                        // the mask edge (transparent PNG 8 in: 10 findings). Only a pane whose outline meets an
                        // excluded pixel is clipped.
                        if(c.style==GLASS?edgesInside(poly,src):fullyInside(poly,src))clipped.add(poly);
                        else if(rect!=null){float[] q=clipToRect(poly,rect);if(q!=null)clipped.add(q);}
                        else clipped.addAll(MaskedFacetClipper.intersect(poly,src));
                    }
                    layer.loops.clear();layer.loops.addAll(clipped);
                }
            }
        }
        if(c.style!=TSP&&c.style!=TEXT&&!organicCutGeometry(c.style)){
            // Exact geometric styles: a facet, tile or clipped edge piece
            // narrower than the cut minimum can be neither cut nor weeded.
            for(StyleKit.Layer layer:result.layers){
                if(c.style==GLASS&&"lead".equals(layer.name))continue;
                // A locked Prismatic sheet has already been filtered as a
                // complete polygon with its holes. Removing individual loops
                // here could fill a hole or change the validated topology.
                if(isPrismaticFamily(c.style)&&layer.vectorGeometryLocked)continue;
                layer.loops.removeIf(loop->VinylEngine.tinyPiece(loop,min));
            }
        }
        result.layers.removeIf(layer->layer.loops.isEmpty()&&layer.lines.isEmpty());
        if(c.style==GLASS){
            int actualPanes=0;
            for(StyleKit.Layer layer:result.layers)
                if(!"lead".equals(layer.name))actualPanes+=layer.loops.size();
            if(actualPanes==0||actualPanes>GLASS_PANE_CAP)
                throw new IllegalArgumentException("Glass panel count is not cuttable ("+actualPanes+"); reduce Detail or Lead thickness, or enlarge artwork");
        }
        if(result.layers.size()>(c.style==POP_PANELS?36:(isCraft(c.style)||c.style==POSTER_STENCIL)?9:8))
            throw new IllegalStateException("Exceeded style-specific physical layer capacity");
        for(StyleKit.Layer layer:result.layers){
            if(layer.loops.size()>5000)throw new IllegalStateException("Layer "+layer.name+" exceeds 5000 cut pieces");
            for(float[] poly:layer.loops){
                if(poly.length<6 || (poly.length&1)!=0)throw new IllegalStateException("Malformed polygon");
                for(float v:poly)if(!Float.isFinite(v))throw new IllegalStateException("Non-finite polygon coordinate");
            }
        }
        return result;
    }
    /**
     * Physical cut preparation for export. Returns a copy whose sheets pass the
     * export inspector wherever a local repair can achieve it: sheets with no
     * finding are shared unchanged; raster-derived organic sheets are repaired
     * whole; exact geometric sheets only around flagged pieces. Pen-only
     * output (TSP line) is never altered. The preview Result is not modified.
     */
    /**
     * M4 gap contract: the one weed-gap value for a suite artwork. It is passed to
     * generation ({@link Config#gapMm}) and used by the cut-ready stage and the export
     * inspection. Engines that read Config.gapMm design to it; some keep their own
     * spacing rules (Banknote, Prismatic, Truchet, Text, Topographic, TSP, Glass,
     * Torn Collage, Crochet, Confetti) and are still held to it by the cut-ready stage.
     * Build 558 generated every suite style at a fixed 0.5 mm while the cut-ready
     * stage and export used the material's bridge (0.25-0.45 mm presets, or a custom
     * value), so non-default materials were designed to one gap and repaired to another.
     */
    public static float generationGapMm(float bridgeMm,float minimumMm){
        return StyleCutGeometryPreflight.exportGapMm(bridgeMm,cutMinimumMm(minimumMm));
    }
    static float cutMinimumMm(float minimumMm){
        return Math.max(VinylEngine.MINIMUM_CUT_WIDTH_MM,Float.isFinite(minimumMm)?minimumMm:VinylEngine.MINIMUM_CUT_WIDTH_MM);
    }
    public static StyleKit.Result prepareForCutting(StyleKit.Result source,int style,float minimumMm,float bridgeMm){
        return prepareForCutting(source,style,minimumMm,bridgeMm,PREPARE_BUDGET_WORK);
    }
    /** Diagnostics of the last prepareForCutting on this thread's call (VinylPerf only). */
    static volatile int lastPrepareLayers,lastPrepareAccepted;static final long[] lastPrepareNanos=new long[1];
    static StyleKit.Result prepareForCutting(StyleKit.Result source,int style,float minimumMm,float bridgeMm,long workBudget){
        if(source==null)return null;
        lastPrepareLayers=0;lastPrepareAccepted=0;lastPrepareNanos[0]=0;lastWindowedWork=0;
        final float min=cutMinimumMm(minimumMm);
        final float gap=generationGapMm(bridgeMm,minimumMm);
        StyleKit.Result out=new StyleKit.Result(source.widthMm,source.heightMm);
        out.paperArgb=source.paperArgb;out.summary=source.summary;out.maze=source.maze;
        final boolean organic=organicCutGeometry(style);
        // 586: Topographic sheets are traced contours spanning the artwork, beyond the raster repair
        // grid (2.5 M cells at 0.039 mm). Like organic sheets, they may now take the bounded windowed
        // vector repair; 585 left their sub-gap saddles (8 width findings at 8 in) to the export review.
        final boolean windowed=organic||windowedRepairEligible(style);
        // M5: the budget is workload (vertices submitted to conditioning), never wall clock, so a
        // fast and a slow device prepare exactly the same sheets and produce identical artwork.
        long preparedWork=0;
        ArrayList<StyleKit.Layer> deferred=new ArrayList<>();
        for(StyleKit.Layer layer:source.layers){
            StyleKit.checkCancelled();
            StyleKit.Layer copy=new StyleKit.Layer(layer.name,layer.color);
            copy.strokeMm=layer.strokeMm;copy.vectorGeometryLocked=layer.vectorGeometryLocked;
            copy.loops.addAll(layer.loops);copy.lines.addAll(layer.lines);
            boolean leadSheet=style==GLASS&&"lead".equals(layer.name);
            // Past the work budget, remaining sheets keep their generated
            // geometry; the export review still reports any finding.
            if(!leadSheet&&!copy.vectorGeometryLocked&&copy.lines.isEmpty()&&preparedWork<workBudget){
                preparedWork+=layerWork(copy.loops);
                long t0=System.nanoTime();
                conditionForCutting(out,copy,min,gap,!organic,windowed?deferred:null);
                lastPrepareLayers++;lastPrepareNanos[0]+=System.nanoTime()-t0;
                if(!copy.loops.equals(layer.loops))lastPrepareAccepted++;
            }
            out.layers.add(copy);
        }
        if(!deferred.isEmpty())windowedRepairs(out,deferred,min,gap,style==TOPOGRAPHIC?TOPOGRAPHIC_REPAIR_WORK:WINDOWED_REPAIR_WORK);
        return out;
    }
    /** Upper bound on export-time cut preparation for one artwork, in vertices (plus a per-loop
     *  overhead) submitted to conditioning. Deterministic: depends only on the generated geometry.
     *  Replaces the old 45 s wall-clock cap; it is a runaway bound that
     *  realistic artwork (layers over 2000 loops are skipped anyway) does not reach. */
    static final long PREPARE_BUDGET_WORK=2_500_000L;
    static long layerWork(List<float[]> loops){
        long w=0;for(float[] l:loops)w+=l.length/2+8;return w;
    }
    /** Non-organic styles whose sheets are smooth traced contours with no designed corners, so a
     *  warning-centred vector conditioning changes nothing a user drew (586). */
    static boolean windowedRepairEligible(int style){return style==TOPOGRAPHIC;}
    /** Styles whose pieces are traced from photo rasters (no exact motif geometry). */
    static boolean organicCutGeometry(int style){
        return isConfetti(style)||style==CHAINMAIL||isCraft(style)||isOrganicFlow(style)||isPopPoster(style)||
            (style>=MARQUETRY&&style<=TORN_COLLAGE);
    }
    /** Replaces a sheet's loops with the conditioned equivalent when the
     * classified export inspection finds a vinyl neck, speck or weed gap. */
    static void conditionForCutting(StyleKit.Result result,StyleKit.Layer layer,float minimumMm,float gapMm){
        conditionForCutting(result,layer,minimumMm,gapMm,false);
    }
    static void conditionForCutting(StyleKit.Result result,StyleKit.Layer layer,float minimumMm,float gapMm,boolean local){
        conditionForCutting(result,layer,minimumMm,gapMm,local,null);
    }
    /** @param deferred receives layers whose raster repair is infeasible (over budget) and unchanged;
     *  the caller may then spend the bounded windowed-repair budget on them. Pass null for exact
     *  geometric styles, which keep their sharp corners and are never vector-conditioned. */
    static void conditionForCutting(StyleKit.Result result,StyleKit.Layer layer,float minimumMm,float gapMm,boolean local,
                                    List<StyleKit.Layer> deferred){
        if(layer.loops.isEmpty())return;
        // A very dense layer should retain source geometry and surface its
        // existing cut-review warnings rather than trigger expensive N^2 area
        // comparisons and potentially exceed the Android heap.
        if(layer.loops.size()>2000)return;
        List<StyleCutGeometryPreflight.Warning> found;
        try{found=inspectLayer(result,layer.loops,minimumMm,gapMm,local?5000:1);}
        catch(IllegalArgumentException bad){
            // Invalid/self-crossing source paths are not safe inputs for a
            // raster repair. Preserve them for the final fail-closed review.
            return;
        }
        if(found.isEmpty())return;
        if(local&&!incomplete(found)){
            ArrayList<float[]> keep=new ArrayList<>(),repair=new ArrayList<>();
            splitAroundFindings(layer.loops,found,2f*Math.max(minimumMm,gapMm),keep,repair);
            ArrayList<float[]> fixedPart;
            try{fixedPart=CutGeometryConditioner.condition(repair,result.widthMm,result.heightMm,minimumMm,gapMm);}
            catch(CutGeometryConditioner.BudgetExceededException budget){
                // deferred is non-null only for sheets eligible for windowed vector repair.
                if(!repairBySeparatedGroups(result,layer,minimumMm,gapMm)&&deferred!=null)deferred.add(layer);
                return;
            }
            if(!preservesArtwork(repair,fixedPart))return; // keep original; export review reports it
            ArrayList<float[]> merged=new ArrayList<>(keep);
            merged.addAll(fixedPart);
            boolean clean;
            try{clean=inspectLayer(result,merged,minimumMm,gapMm,1).isEmpty();}
            catch(IllegalArgumentException bad){clean=false;}
            if(clean){layer.loops.clear();layer.loops.addAll(merged);return;}
        }
        ArrayList<float[]> repaired;
        try{repaired=CutGeometryConditioner.condition(layer.loops,result.widthMm,result.heightMm,minimumMm,gapMm);}
        catch(CutGeometryConditioner.BudgetExceededException budget){
            // Only organic (raster-traced) sheets: exact geometric styles keep their sharp corners.
            if(!repairBySeparatedGroups(result,layer,minimumMm,gapMm)&&deferred!=null)deferred.add(layer);
            return;
        }
        if(!preservesArtwork(layer.loops,repaired))return; // keep original; export review reports it
        layer.loops.clear();layer.loops.addAll(repaired);
    }
    /** A global repair grid can be too large even when the actual defects are small and far apart.
     * Preserve every independent clean group byte-for-byte; repair only defective groups, then
     * inspect the whole merged candidate. Nested and nearby contours always stay together.
     * No partial mutation or coarsening when a group cannot be repaired within the budget. */
    /** M8 C2b: per-artwork work budget for windowed repair, in vertices submitted to the Boolean
     * backend (deterministic; never wall clock). Calibrated on the SM-T510, where windowed JTS repair
     * costs ~0.7 ms per vertex (~14x a desktop JVM): 40k added 15-30 s per artwork there. */
    static final long WINDOWED_REPAIR_WORK=8_000L;
    /** 592: Topographic opens at full Detail with eight sheets; its few long contours need more vertices per window. */
    static final long TOPOGRAPHIC_REPAIR_WORK=40_000L;
    /** Bounded windowed vector repair of sheets whose raster repair is infeasible (a defective group
     * exceeds the grid budget), most findings first. Rounds of warning-centred core tiles (<= 72,
     * <= 4% of the sheet); each round touches only the nesting trees that reach its windows and runs
     * only if those vertices fit the remaining budget. A round is kept only if classified findings
     * strictly drop and the sheet keeps >= 90% of its original vinyl with <= 15% changed. Remaining
     * findings stay in the export review; nothing is suppressed. */
    static void windowedRepairs(StyleKit.Result result,List<StyleKit.Layer> layers,float minimumMm,float gapMm,long budget){
        VectorBooleanEngine.Backend b=VectorBooleanEngine.backend();
        if(b==null)return;
        final int n=layers.size();
        final int[] counts=new int[n];
        final ArrayList<List<StyleCutGeometryPreflight.Warning>> found=new ArrayList<>(n);
        for(int i=0;i<n;i++){
            StyleKit.checkCancelled();
            List<StyleCutGeometryPreflight.Warning> f;
            try{f=inspectLayer(result,layers.get(i).loops,minimumMm,gapMm,ConfettiVectorRepair.LIMIT);}
            catch(IllegalArgumentException bad){f=java.util.Collections.emptyList();}
            found.add(f);counts[i]=ConfettiVectorRepair.count(f);
        }
        Integer[] order=new Integer[n];for(int i=0;i<n;i++)order[i]=i;
        java.util.Arrays.sort(order,(x,y)->{int c=Integer.compare(counts[y],counts[x]);return c!=0?c:Integer.compare(x,y);});
        long[] left={budget};
        for(int i:order){
            // A count at the inspection cap cannot show improvement; do not spend budget on it.
            if(counts[i]<=0||counts[i]>=ConfettiVectorRepair.LIMIT||left[0]<=0)continue;
            windowedRepair(result,layers.get(i),minimumMm,gapMm,found.get(i),counts[i],left);
        }
        lastWindowedWork=budget-left[0];
    }
    /** Work spent by the last windowedRepairs call on this artwork (tests, VinylPerf). */
    static volatile long lastWindowedWork;
    /** Contacts, crossings and overlaps: findings no repair may add. */
    static int critical(List<StyleCutGeometryPreflight.Warning> found){
        int n=0;for(StyleCutGeometryPreflight.Warning w:found){StyleCutGeometryPreflight.Category c=w.category;
            if(c==StyleCutGeometryPreflight.Category.CONTACT||c==StyleCutGeometryPreflight.Category.INTERSECTION||c==StyleCutGeometryPreflight.Category.OVERLAP)n++;}
        return n;
    }
    private static void windowedRepair(StyleKit.Result result,StyleKit.Layer layer,float minimumMm,float gapMm,
                                       List<StyleCutGeometryPreflight.Warning> found,int current,long[] left){
        VectorBooleanEngine.Backend b=VectorBooleanEngine.backend();
        final float w=result.widthMm,h=result.heightMm,closeR=gapMm*.5f+.03f,openR=minimumMm*.5f+.03f;
        final List<float[]> original=new ArrayList<>(layer.loops);
        List<float[]> best=original;
        Object clip=b.clipPath(new float[][]{{0,0,w,0,w,h,0,h}});
        for(int round=0;round<3&&current>0;round++){
            StyleKit.checkCancelled();
            List<float[]> windows=ConfettiVectorRepair.windows(found,w,h,minimumMm,gapMm);
            if(windows.isEmpty())break;
            ArrayList<float[]> touched=new ArrayList<>(),untouched=new ArrayList<>();
            CutRepairPartitions.splitNestingTrees(best,windows,8f*(closeR+openR)+.2f,touched,untouched);
            if(touched.isEmpty())break;
            long work=ConfettiVectorRepair.points(touched);
            if(work>left[0])break;
            left[0]-=work;
            ArrayList<float[]> patched;
            try{patched=b.localizedCondition(b.clipPath(touched.toArray(new float[0][])),clip,touched,windows,closeR,openR,.02f);}
            catch(java.util.concurrent.CancellationException c){throw c;}catch(RuntimeException failed){break;}
            if(patched==null)break;
            ArrayList<float[]> candidate=new ArrayList<>(untouched);candidate.addAll(patched);
            if(candidate.isEmpty()||!ConfettiVectorRepair.retainsCoverage(original,candidate,w,h,minimumMm))break;
            List<StyleCutGeometryPreflight.Warning> next;
            try{next=inspectLayer(result,candidate,minimumMm,gapMm,ConfettiVectorRepair.LIMIT);}catch(IllegalArgumentException bad){break;}
            int count=ConfettiVectorRepair.count(next);
            // Fewer findings in total, and never more contacts / crossings / overlaps.
            if(count<0||count>=current||critical(next)>critical(found))break;
            best=candidate;found=next;current=count;
        }
        if(best==original)return;
        layer.loops.clear();layer.loops.addAll(best);
    }
    private static boolean repairBySeparatedGroups(StyleKit.Result result,StyleKit.Layer layer,float minimumMm,float gapMm){
        List<List<float[]>> groups=CutRepairPartitions.group(layer.loops,2f*Math.max(minimumMm,gapMm));
        if(groups.size()<2||groups.size()>64)return false;
        ArrayList<float[]> merged=new ArrayList<>(layer.loops.size());
        try{
            // M8 C2: decide feasibility BEFORE conditioning anything. Every early exit of the repair
            // below leaves the layer unchanged, and these exits depend only on the inspection of each
            // group and on the conditioner's deterministic budget. On Camo/Urban Camo one defective
            // group per sheet exceeds the grid budget, so the old loop conditioned the groups before it
            // (seconds per sheet) and then discarded everything. Same outcome, no wasted work.
            ArrayList<List<StyleCutGeometryPreflight.Warning>> found=new ArrayList<>(groups.size());
            int defective=0;
            for(List<float[]> group:groups){
                StyleKit.checkCancelled();
                List<StyleCutGeometryPreflight.Warning> findings=inspectLayer(result,group,minimumMm,gapMm,5000);
                found.add(findings);
                if(findings.isEmpty())continue;
                if(incomplete(findings)||++defective>8)return false;
                if(!CutGeometryConditioner.withinBudget(group,result.widthMm,result.heightMm,minimumMm,gapMm))return false;
            }
            if(defective==0)return false;
            for(int i=0;i<groups.size();i++){
                List<float[]> group=groups.get(i);
                if(found.get(i).isEmpty()){merged.addAll(group);continue;}
                StyleKit.checkCancelled();
                ArrayList<float[]> fixed=CutGeometryConditioner.condition(group,result.widthMm,result.heightMm,minimumMm,gapMm);
                if(!preservesArtwork(group,fixed))return false;
                merged.addAll(fixed);
            }
            if(!preservesArtwork(layer.loops,merged)||
                !inspectLayer(result,merged,minimumMm,gapMm,1).isEmpty())return false;
        }catch(CutGeometryConditioner.BudgetExceededException|IllegalArgumentException cannotRepair){return false;}
        layer.loops.clear();layer.loops.addAll(merged);return true;
    }
    /** Conditioning repairs local defects. If it would erase a quarter of the
     * vinyl, the style itself is too fine for the chosen cut settings; keep
     * the artwork and let the export review explain, never silently erase. */
    static boolean preservesArtwork(List<float[]> before,List<float[]> after){
        double a=evenOddArea(before),b=evenOddArea(after);
        // Both extensive removal and excessive filling are material changes
        // to the artist's layer; do not silently accept either. Export review
        // remains available for the unmodified source geometry.
        return Double.isFinite(a)&&Double.isFinite(b)&&a>0&&b>0
            &&b>=a*.75&&b<=a*1.25;
    }
    static double evenOddArea(List<float[]> loops){
        // Loops are simple and non-crossing; nesting depth alternates sign.
        int n=loops.size();float[][] box=new float[n][];
        for(int i=0;i<n;i++){
            float[] p=loops.get(i);float a=Float.POSITIVE_INFINITY,c=a,b2=Float.NEGATIVE_INFINITY,d=b2;
            for(int k=0;k+1<p.length;k+=2){a=Math.min(a,p[k]);b2=Math.max(b2,p[k]);c=Math.min(c,p[k+1]);d=Math.max(d,p[k+1]);}
            box[i]=new float[]{a,c,b2,d};
        }
        double total=0;
        for(int i=0;i<n;i++){
            if((i&63)==0)StyleKit.checkCancelled();
            float[] p=loops.get(i);float x=p[0],y=p[1];
            int depth=0;
            for(int j=0;j<n;j++){
                if(j==i||x<box[j][0]||x>box[j][2]||y<box[j][1]||y>box[j][3])continue;
                if(MaskedFacetClipper.inside(loops.get(j),x,y))depth++;
            }
            total+=(depth%2==0?1:-1)*Math.abs(StyleKit.signedArea(p));
        }
        return total;
    }
    private static List<StyleCutGeometryPreflight.Warning> inspectLayer(StyleKit.Result result,List<float[]> loops,float minimumMm,float gapMm,int limit){
        StyleKit.Result one=new StyleKit.Result(result.widthMm,result.heightMm);
        StyleKit.Layer copy=new StyleKit.Layer("inspect",0xff000000);
        copy.loops.addAll(loops);one.layers.add(copy);
        return StyleCutGeometryPreflight.inspect(one,minimumMm,gapMm,limit);
    }
    private static boolean incomplete(List<StyleCutGeometryPreflight.Warning> found){
        for(StyleCutGeometryPreflight.Warning w:found)
            if(w.reason.contains("not verified")||w.reason.contains("complexity"))return true;
        return found.size()>=5000;
    }
    /** Loops whose padded bounds contain a finding, plus every loop whose
     * bounds come within {@code pad} of those (neighbours across a gap, and
     * outlines enclosing a flagged hole), go to {@code repair}. */
    private static void splitAroundFindings(List<float[]> loops,List<StyleCutGeometryPreflight.Warning> found,float pad,
                                            List<float[]> keep,List<float[]> repair){
        int n=loops.size();float[][] box=new float[n][];
        for(int i=0;i<n;i++){
            float[] p=loops.get(i);float a=Float.POSITIVE_INFINITY,b=a,c2=Float.NEGATIVE_INFINITY,d2=c2;
            for(int k=0;k+1<p.length;k+=2){a=Math.min(a,p[k]);c2=Math.max(c2,p[k]);b=Math.min(b,p[k+1]);d2=Math.max(d2,p[k+1]);}
            box[i]=new float[]{a,b,c2,d2};
        }
        boolean[] hit=new boolean[n];
        for(StyleCutGeometryPreflight.Warning w:found){
            float x=w.midXMm,y=w.midYMm;
            for(int i=0;i<n;i++)
                if(x>=box[i][0]-pad&&x<=box[i][2]+pad&&y>=box[i][1]-pad&&y<=box[i][3]+pad)hit[i]=true;
        }
        boolean[] take=hit.clone();
        for(int i=0;i<n;i++){
            if(!hit[i])continue;
            for(int j=0;j<n;j++){
                if(take[j])continue;
                if(box[j][0]<=box[i][2]+pad&&box[i][0]<=box[j][2]+pad&&box[j][1]<=box[i][3]+pad&&box[i][1]<=box[j][3]+pad)take[j]=true;
            }
        }
        // Keep nesting families together: an outline enclosing any taken loop.
        for(int i=0;i<n;i++){
            if(take[i])continue;
            for(int j=0;j<n;j++)if(take[j]&&box[i][0]<=box[j][0]&&box[i][1]<=box[j][1]&&box[i][2]>=box[j][2]&&box[i][3]>=box[j][3]){take[i]=true;break;}
        }
        for(int i=0;i<n;i++)(take[i]?repair:keep).add(loops.get(i));
    }
    static ArrayList<float[]> subjectLoops(StyleKit.Source src){
        int w=src.w,h=src.h,pw=w+2,ph=h+2;
        float[] field=new float[pw*ph];Arrays.fill(field,-1f);
        for(int y=0;y<h;y++)for(int x=0;x<w;x++)if(src.valid[y*w+x])field[(y+1)*pw+x+1]=1f;
        return TopographicLayersEngine.contours(field,pw,ph,0f,src.mmPerPx);
    }
    /** The valid region as an exact mm rectangle [x0,y0,x1,y1] (pixel-square edges) when it is one
     *  full axis-aligned block of pixels, else null. */
    static float[] validRectangle(StyleKit.Source src){
        int x0=src.w,y0=src.h,x1=-1,y1=-1;
        for(int y=0;y<src.h;y++)for(int x=0;x<src.w;x++)if(src.valid[y*src.w+x]){if(x<x0)x0=x;if(x>x1)x1=x;if(y<y0)y0=y;if(y>y1)y1=y;}
        if(x1<0)return null;
        for(int y=y0;y<=y1;y++)for(int x=x0;x<=x1;x++)if(!src.valid[y*src.w+x])return null;
        float m=src.mmPerPx;
        return new float[]{x0*m,y0*m,(x1+1)*m,(y1+1)*m};
    }
    /** Sutherland-Hodgman clip of a polygon to an axis-aligned rectangle; null when nothing remains. */
    static float[] clipToRect(float[] poly,float[] r){
        float[] cur=poly;
        for(int edge=0;edge<4&&cur!=null;edge++){
            int n=cur.length/2;if(n<3){cur=null;break;}
            float[] out=new float[(n+4)*4];int m=0;
            for(int i=0;i<n;i++){
                float ax=cur[2*i],ay=cur[2*i+1],bx=cur[2*((i+1)%n)],by=cur[2*((i+1)%n)+1];
                boolean ina=inside(ax,ay,edge,r),inb=inside(bx,by,edge,r);
                if(ina){out[m++]=ax;out[m++]=ay;}
                if(ina!=inb){float t=cross(ax,ay,bx,by,edge,r);out[m++]=ax+(bx-ax)*t;out[m++]=ay+(by-ay)*t;}
            }
            cur=m>=6?java.util.Arrays.copyOf(out,m):null;
        }
        if(cur==null)return null;
        cur=StyleKit.removeCollinear(cur,1e-5f);
        return cur.length>=6&&Math.abs(StyleKit.signedArea(cur))>1e-6?cur:null;
    }
    private static boolean inside(float x,float y,int edge,float[] r){
        switch(edge){case 0:return x>=r[0];case 1:return x<=r[2];case 2:return y>=r[1];default:return y<=r[3];}
    }
    private static float cross(float ax,float ay,float bx,float by,int edge,float[] r){
        switch(edge){case 0:return (r[0]-ax)/(bx-ax);case 1:return (r[2]-ax)/(bx-ax);case 2:return (r[1]-ay)/(by-ay);default:return (r[3]-ay)/(by-ay);}
    }
    /** Every point of the outline (sampled at 0.4 px) lies on an allowed pixel. */
    static boolean edgesInside(float[] poly,StyleKit.Source src){
        if(poly.length<6)return false;
        int n=poly.length/2;float px=src.mmPerPx;
        for(int i=0;i<n;i++){
            float ax=poly[2*i],ay=poly[2*i+1],bx=poly[2*((i+1)%n)],by=poly[2*((i+1)%n)+1];
            float len=(float)Math.hypot(bx-ax,by-ay);
            int steps=Math.max(1,(int)Math.ceil(len/Math.max(.01f,px*.40f)));
            for(int s=0;s<=steps;s++){
                float t=s/(float)steps;
                if(!src.validAt(ax+(bx-ax)*t,ay+(by-ay)*t))return false;
            }
        }
        return true;
    }
    static boolean fullyInside(float[] poly,StyleKit.Source src){
        if(poly.length<6)return false;
        // Vertices and densely sampled edges check against subject exclusion,
        // including small notches smaller than the polygon bounding region.
        int n=poly.length/2;float px=src.mmPerPx;
        for(int i=0;i<n;i++){
            float ax=poly[2*i],ay=poly[2*i+1],bx=poly[2*((i+1)%n)],by=poly[2*((i+1)%n)+1];
            float len=(float)Math.hypot(bx-ax,by-ay);
            int steps=Math.max(1,(int)Math.ceil(len/Math.max(.01f,px*.40f)));
            for(int s=0;s<=steps;s++){
                float t=s/(float)steps;
                if(!src.validAt(ax+(bx-ax)*t,ay+(by-ay)*t))return false;
            }
        }
        float minX=Float.POSITIVE_INFINITY,minY=Float.POSITIVE_INFINITY,maxX=Float.NEGATIVE_INFINITY,maxY=Float.NEGATIVE_INFINITY;
        for(int i=0;i<poly.length;i+=2){minX=Math.min(minX,poly[i]);maxX=Math.max(maxX,poly[i]);minY=Math.min(minY,poly[i+1]);maxY=Math.max(maxY,poly[i+1]);}
        int x0=Math.max(0,(int)Math.floor(minX/px)),x1=Math.min(src.w-1,(int)Math.ceil(maxX/px));
        int y0=Math.max(0,(int)Math.floor(minY/px)),y1=Math.min(src.h-1,(int)Math.ceil(maxY/px));
        for(int y=y0;y<=y1;y++){
            if((y&31)==0)StyleKit.checkCancelled();
            for(int x=x0;x<=x1;x++)if(!src.valid[y*src.w+x]){
                float xx=(x+.5f)*px,yy=(y+.5f)*px;
                if(pointInPolygon(poly,xx,yy))return false;
            }
        }
        return true;
    }
    private static boolean pointInPolygon(float[] p,float x,float y){
        int n=p.length/2;boolean inside=false;
        for(int i=0,j=n-1;i<n;j=i++){
            float ax=p[2*i],ay=p[2*i+1],bx=p[2*j],by=p[2*j+1];
            if((ay>y)!=(by>y)&&x<(bx-ax)*(y-ay)/(by-ay)+ax)inside=!inside;
        }
        return inside;
    }
}
