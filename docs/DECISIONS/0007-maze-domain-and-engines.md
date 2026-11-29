# ADR-0007: Maze styles generate inside the artwork domain, with one geometry path

Status: accepted (build 570)

## Context

Builds 567–569 had eight maze styles (IDs 53–60) that were one engine. `PerfectPortraitMaze` ran a
Kruskal spanning tree on a square grid, with a per-style edge bias and a cosmetic sine warp. The
puzzle could only be rectangular, so any not-allowed pixel made it refuse the render.

The editor marked pixels as not allowed for the 5 mm no-cut inset and for alpha < 128. That is why a
freshly captured, uncropped photo was refused with "Maze requires a rectangular opaque crop". 568
ignored the inset for mazes and 569 ignored alpha, but circle crops and Snips were still refused.

## Decision

1. **Two domains.**
   - Photo analysis (`MazeImageField`) uses normalised convolution over the visible pixels. A Snip
     edge, circle or transparent background never leaks false tone or edges into it.
   - The geometry domain is crop ∧ Snip ∧ alpha ≥ 128, cleaned by a close/open at the cutter's
     gap/width floors (at least one analysis pixel). It is stored as a signed distance field.
   - Transparent pixels are not artwork, neither black nor white tone.
2. **Generate inside, never clip.**
   - Lattice nodes and corridors are admitted only where a minimum-width passage still keeps a full
     wall to the domain edge. Square passages are checked by sampling their actual perimeter.
   - Each connected domain region gets its own perfect maze, with its own entrance and exit opening
     to the *outer* exterior, never into an internal Snip hole.
   - Regions too small for passages stay solid vinyl and are reported.
3. **Distinct algorithms per style; IDs and names are unchanged.** See the table below.
4. **One cut-geometry path.**
   - Every style is a signed distance field: passages are boxes or tapered capsules, and Voronoi walls
     are capsules. One oriented marching-squares tracer turns it into closed loops, solid on the left.
   - Preview, measurements, reference SVG, export, the base sheet and thumbnails all use those loops.
   - Clearances are enforced *before* tracing, as linear constraints on the tapered radii projected to
     feasibility:
     - non-adjacent corridors keep a wall;
     - corridors keep a wall to the edge;
     - corridors leaving one node keep an angle of at least 38°;
     - Voronoi walls keep a full passage between each other.
5. **Endpoints are geometry.**
   - The start mouth is a flared funnel and the finish a square notch, or the centre chamber for
     Vortex. Both are sized by marker size and capped by clearance.
   - START/FINISH labels, arrows and the solution are preview/reference only, never in a cut layer.
6. **Fail closed.** The engine verifies every component is a tree with one simple start→finish route
   and the expected number of openings. The adapter verifies the cut copy is the certified geometry.

| ID | Style | Lattice | Tree | Passages |
|---|---|---|---|---|
| 53 | Portrait | grid | Kruskal, edge-aware weights | square, tone width |
| 54 | Organic | density-adaptive CVT (Voronoi adjacency) | growing tree (88 % newest) with tonal/directional momentum | round, filleted |
| 55 | Hidden | grid (2×2 blocks) | dark-block backbone + Kruskal | square, uniform |
| 56 | Geometric | grid | edge-aware recursive division, reconnected in the domain | square, tone width |
| 57 | Contour | CVT | Kruskal weighted by isophote alignment (structure tensor) | round |
| 58 | Voronoi | CVT (Voronoi adjacency) | Kruskal | straight square-ended corridors (box inscribed in the certified capsule) |
| 59 | Vortex | twisted polar rings | Kruskal, arc-biased | round; finish = centre |
| 60 | Multilayer | grid | Kruskal, edge-aware | round, over a domain-shaped base |

## Consequences

- Saved projects keep style IDs and settings. The geometry is regenerated, so the golden signatures
  for 53–60 were re-recorded. `mazeContrast` and `mazeMarkerSize` are new optional keys; older
  projects get the defaults.
- Rendering is slower than 569's raster union, because it does far more work. 11 in renders take
  1.5–3 s on the host and run within a 150 MB heap.
- The legacy circular "Maze" (specialty 7, `MazePortraitEngine`) is unchanged. It is only reachable
  from old projects.
