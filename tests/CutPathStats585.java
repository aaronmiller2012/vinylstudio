package com.halftonestudio;

import java.io.File;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Build 585 cut-path redundancy census (host, public fixtures). For each case it renders the
 * cut-ready sheets through the editor-equivalent path of {@link ArtworkBench584} and counts
 * geometry that a cutter traverses without changing the cut shape:
 *  - collinear vertices: interior vertices whose removal moves the outline by < tolMm;
 *  - zero-length edges: consecutive duplicate vertices;
 *  - duplicate contours on one sheet (same vertex multiset after rounding to 1 um);
 *  - tiny contours: |area| < 1 mm^2 (reported, never "optimized" here).
 * It is a measurement tool only; it does not alter geometry.
 *
 * Usage: java ... CutPathStats585 photo.png tolMm case@sizeIn [...]
 */
public final class CutPathStats585 {
    public static void main(String[] a) throws Exception {
        try { VectorBooleanEngine.install(new JtsVectorBooleanBackend()); }
        catch (Throwable t) { System.out.println("JTS unavailable: " + t); }
        ArtworkBench584.Photo p = ArtworkBench584.load(new File(a[0]), 850, "none");
        float tol = Float.parseFloat(a[1]);
        System.out.println("CUTSTATS\tcase\tsize\tsheets\tcontours\tvertices\tcollinear\tzeroEdges\tdupContours\ttiny\tcut_m\tmaxSheetContours");
        for (int i = 2; i < a.length; i++) {
            String[] cs = a[i].split("@");
            float inches = Float.parseFloat(cs[1]);
            ArtworkBench584.Render r = ArtworkBench584.render(cs[0], p, inches * 25.4f, "app", 8, "default");
            long contours = 0, vertices = 0, collinear = 0, zero = 0, dup = 0, tiny = 0, maxSheet = 0;
            double cut = 0;
            for (ArtworkBench584.Sheet sh : r.sheets) {
                maxSheet = Math.max(maxSheet, sh.loops.size());
                Map<String, Integer> seen = new HashMap<>();
                for (float[] l : sh.loops) {
                    contours++;
                    int n = l.length / 2;
                    vertices += n;
                    cut += M4ArtBench.perimeter(l, true);
                    if (Math.abs(StyleKit.signedArea(l)) < 1.0) tiny++;
                    for (int v = 0; v < n; v++) {
                        int pv = (v + n - 1) % n, nx = (v + 1) % n;
                        float ax = l[2 * pv], ay = l[2 * pv + 1], bx = l[2 * v], by = l[2 * v + 1], cx = l[2 * nx], cy = l[2 * nx + 1];
                        if (ax == bx && ay == by) { zero++; continue; }
                        double dx = cx - ax, dy = cy - ay, len = Math.hypot(dx, dy);
                        if (len <= 0) continue;
                        double dist = Math.abs((bx - ax) * dy - (by - ay) * dx) / len;
                        double t = ((bx - ax) * dx + (by - ay) * dy) / (len * len);
                        if (dist < tol && t > 0 && t < 1) collinear++;
                    }
                    String key = signature(l);
                    if (seen.merge(key, 1, Integer::sum) > 1) dup++;
                }
            }
            System.out.println(String.format(Locale.US, "CUTSTATS\t%s\t%.2f\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%.2f\t%d",
                cs[0], inches, r.sheets.size(), contours, vertices, collinear, zero, dup, tiny, cut / 1000.0, maxSheet));
        }
    }

    static String signature(float[] l) {
        long sx = 0, sy = 0, sxy = 0;
        for (int i = 0; i < l.length; i += 2) {
            long x = Math.round(l[i] * 1000), y = Math.round(l[i + 1] * 1000);
            sx += x; sy += y; sxy += x * 31 + y * 17 + x * y;
        }
        return (l.length / 2) + ":" + sx + ":" + sy + ":" + sxy;
    }
}
