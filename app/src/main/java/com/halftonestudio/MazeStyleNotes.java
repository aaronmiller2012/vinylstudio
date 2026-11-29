package com.halftonestudio;

/** One-line descriptions of each maze style's visual language (picker subtitle and style panel). */
final class MazeStyleNotes {
    private MazeStyleNotes(){}
    static String picker(int style){
        switch(style){
            case VinylStyleSuite.ORGANIC_MAZE:return "Flowing rounded corridors · adaptive cells";
            case VinylStyleSuite.HIDDEN_MAZE:return "The solution path draws the portrait";
            case VinylStyleSuite.GEOMETRIC_MAZE:return "Long architectural walls on photo edges";
            case VinylStyleSuite.CONTOUR_MAZE:return "Corridors follow the photo's contours";
            case VinylStyleSuite.VORONOI_MAZE:return "Irregular polygon cells · straight angular corridors";
            case VinylStyleSuite.VORTEX_MAZE:return "Spiral rings · finish at the centre";
            case VinylStyleSuite.MULTILAYER_MAZE:return "Rounded walls over a shaped base sheet";
            default:return "Orthogonal photo maze · edge-aware walls";
        }
    }
    static String note(int style){
        switch(style){
            case VinylStyleSuite.ORGANIC_MAZE:return "Organic: growing-tree corridors on a density-adaptive cell lattice; filleted round turns; finer cells on facial edges.";
            case VinylStyleSuite.HIDDEN_MAZE:return "Hidden portrait: uniform walls; the unique solution visits every dark region, so solving it reveals the picture.";
            case VinylStyleSuite.GEOMETRIC_MAZE:return "Geometric: edge-aware recursive division; long straight walls are placed along the photograph's edges.";
            case VinylStyleSuite.CONTOUR_MAZE:return "Contour: corridors are routed along the photograph's isophotes (structure-tensor flow field).";
            case VinylStyleSuite.VORONOI_MAZE:return "Voronoi: straight, square-ended corridors between irregular Voronoi cells; passage width follows tone.";
            case VinylStyleSuite.VORTEX_MAZE:return "Vortex: twisted polar rings around the artwork's centre; enter at the edge, finish in the centre chamber.";
            case VinylStyleSuite.MULTILAYER_MAZE:return "Multilayer: rounded photographic maze walls on a base sheet cut to the artwork's shape.";
            default:return "Portrait: orthogonal maze; passage width follows tone and walls prefer photographic edges.";
        }
    }
}
